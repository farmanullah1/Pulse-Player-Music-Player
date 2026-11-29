package com.pulse.player.data.backup.classic

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.documentfile.provider.DocumentFile
import androidx.room.withTransaction
import com.pulse.player.data.backup.common.BackupKind
import com.pulse.player.data.backup.common.BackupSniffer
import com.pulse.player.data.backup.common.LimitedStream
import com.pulse.player.data.db.FavoriteEntity
import com.pulse.player.data.db.PulseDb
import com.pulse.player.data.db.TrackEntity
import com.pulse.player.data.scan.SafScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream

class FavoritesRepository(private val ctx: Context, private val db: PulseDb) {
    private val storage = PortableFavoritesStorage(ctx, db)

    companion object {
        const val PORTABLE_FOLDER_NAME = "Pulse"
        const val LEGACY_PORTABLE_FOLDER_NAME = "Pulse Player"
        const val PORTABLE_JSON_NAME = "pulseplayer.favorites.json"

        /** Best-effort creation/readiness of the default Download/Pulse directory. */
        fun ensureDefaultPulseFolder(ctx: Context): Boolean = runCatching {
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val pulseDir = File(downloads, PORTABLE_FOLDER_NAME)
            if (pulseDir.exists() && pulseDir.isDirectory) return@runCatching true
            if (pulseDir.mkdirs()) return@runCatching true
            pulseDir.exists()
        }.getOrDefault(false)
    }

    data class PortableExportResult(
        val favorites: Int,
        val copied: Int,
        val reused: Int,
        val failed: List<String>,
        val location: String
    )

    suspend fun export(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val tracks = db.favorites().allTracksOnce()
            if (tracks.isEmpty()) error("You have no favourites to export yet.")
            val added = db.favorites().addedAtList().associate { it.trackId to it.addedAtMs }
            val json = FavoritesCodec.encode(tracks, added)
            val outStream = ctx.contentResolver.openOutputStream(uri, "wt")
                ?: error("Unable to open the selected export destination.")
            outStream.use {
                it.write(json.toByteArray(Charsets.UTF_8))
                it.flush()
            }
            tracks.size
        }
    }

    /** Creates the portable Download/Pulse backup without changing v1 JSON. */
    suspend fun exportToPortableFolder(
        customTreeUri: Uri? = null,
        onProgress: ((current: Int, total: Int, title: String, fraction: Float) -> Unit)? = null
    ): Result<PortableExportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val tracks = db.favorites().allTracksOnce()
            if (tracks.isEmpty()) error("You have no favourites to back up yet.")
            val added = db.favorites().addedAtList().associate { it.trackId to it.addedAtMs }
            val json = FavoritesCodec.encode(tracks, added)
            if (customTreeUri != null) {
                storage.exportToCustomSafTree(customTreeUri, tracks, json, onProgress)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                storage.exportToMediaStore(tracks, json, onProgress)
            } else {
                storage.exportToLegacyDownloadFolder(tracks, json, onProgress)
            }
        }
    }

    /** Auto-detects and previews a classic backup in Download/Pulse (with legacy Download/Pulse Player fallback). */
    suspend fun previewDownloadFolder(): Result<Preview> = withContext(Dispatchers.IO) {
        runCatching {
            val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val primaryDir = File(downloads, PORTABLE_FOLDER_NAME)
            val legacyDir = File(downloads, LEGACY_PORTABLE_FOLDER_NAME)
            val activeDir = if (primaryDir.exists()) primaryDir else legacyDir
            var jsonBytes: ByteArray? = null
            var jsonFileName = PORTABLE_JSON_NAME

            for (dir in listOf(primaryDir, legacyDir)) {
                if (!dir.exists()) continue
                val directFile = File(dir, PORTABLE_JSON_NAME)
                if (directFile.exists() && directFile.canRead()) {
                    jsonBytes = directFile.readBytes()
                    break
                } else {
                    val candidate = dir.listFiles()?.firstOrNull { f ->
                        val lower = f.name.lowercase()
                        lower.endsWith(".json") && (lower.contains("favorite") || lower.contains("pulseplayer"))
                    }
                    if (candidate != null && candidate.canRead()) {
                        jsonBytes = candidate.readBytes()
                        jsonFileName = candidate.name
                        break
                    }
                }
            }

            if (jsonBytes == null) {
                val jsonUri = storage.findMediaStoreFile(
                    ctx.contentResolver,
                    PORTABLE_JSON_NAME,
                    PortableFavoritesStorage.PORTABLE_RELATIVE_PATH
                ) ?: storage.findMediaStoreFile(
                    ctx.contentResolver,
                    PORTABLE_JSON_NAME,
                    PortableFavoritesStorage.LEGACY_PORTABLE_RELATIVE_PATH
                )
                if (jsonUri != null) {
                    ctx.contentResolver.openInputStream(jsonUri)?.use { stream ->
                        jsonBytes = readLimited(stream, FavoritesCodec.MAX_BYTES)
                    }
                }
            }

            val resolvedBytes = jsonBytes ?: error(
                "No $PORTABLE_JSON_NAME found in Download/$PORTABLE_FOLDER_NAME. Please ensure your backup files are placed in Download/$PORTABLE_FOLDER_NAME, or use the Folder Picker."
            )

            if (activeDir.exists() && activeDir.isDirectory) {
                storage.scanDirectoryAudioFiles(activeDir)
            }

            val sniffed = BackupSniffer.sniff(resolvedBytes)
            if (sniffed == BackupKind.Full) {
                error("This looks like a Full backup — open the Full backup importer?")
            }
            if (sniffed == BackupKind.RealWav) {
                error("This is an audio WAV file, not a Pulse Music Player favorites backup.")
            }
            when (val d = FavoritesCodec.decode(resolvedBytes.toString(Charsets.UTF_8))) {
                is FavoritesCodec.Decoded.Fail -> error(d.reason)
                is FavoritesCodec.Decoded.Ok -> {
                    val lib = db.tracks().allOnce().filter { it.available }
                    val favIds = db.favorites().observeIds().first().toSet()
                    Preview(jsonFileName, d.exportedAt, FavoritesMatcher(lib, favIds).match(d.items), d.skipped)
                }
            }
        }
    }

    data class Preview(
        val fileName: String,
        val exportedAt: String?,
        val results: List<MatchResult>,
        val invalid: Int
    )

    suspend fun preview(uri: Uri, fileName: String): Result<Preview> = withContext(Dispatchers.IO) {
        runCatching {
            val inStream = ctx.contentResolver.openInputStream(uri)
                ?: error("Unable to open the selected backup file.")
            val bytes = inStream.use {
                readLimited(it, FavoritesCodec.MAX_BYTES)
            }
            val sniffed = BackupSniffer.sniff(bytes)
            if (sniffed == BackupKind.Full) {
                error("This looks like a Full backup — open the Full backup importer?")
            }
            if (sniffed == BackupKind.RealWav) {
                error("This is an audio WAV file, not a Pulse Player favorites backup.")
            }
            when (val d = FavoritesCodec.decode(bytes.toString(Charsets.UTF_8))) {
                is FavoritesCodec.Decoded.Fail -> error(d.reason)
                is FavoritesCodec.Decoded.Ok -> {
                    val lib = db.tracks().allOnce().filter { it.available }
                    val favIds = db.favorites().observeIds().first().toSet()
                    Preview(fileName, d.exportedAt, FavoritesMatcher(lib, favIds).match(d.items), d.skipped)
                }
            }
        }
    }

    /** Indexes pasted audio in a selected Pulse Player folder before fuzzy matching its JSON. */
    suspend fun previewPortableFolder(treeUri: Uri): Result<Preview> = withContext(Dispatchers.IO) {
        runCatching {
            val root = DocumentFile.fromTreeUri(ctx, treeUri)
                ?: error("That folder is no longer accessible.")
            val jsonFile = root.listFiles().firstOrNull { file ->
                val name = file.name.orEmpty().lowercase()
                !file.isDirectory && (
                    name == PORTABLE_JSON_NAME.lowercase() ||
                        (name.endsWith(".json") && name.contains("favorite"))
                    )
            } ?: error("No pulseplayer.favorites JSON file was found in this folder.")

            val scan = SafScanner.scanTree(ctx, db, treeUri)
            if (scan is com.pulse.player.data.scan.ScanState.Partial) {
                error("Couldn't read the folder. Grant Pulse Player access and try again.")
            }
            preview(jsonFile.uri, jsonFile.name ?: PORTABLE_JSON_NAME).getOrThrow()
        }
    }

    /** Applies only confident matches + user-resolved ambiguous picks. Atomic and idempotent. */
    suspend fun apply(preview: Preview, resolved: Map<FavItem, TrackEntity>, replace: Boolean): Int =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val ids = preview.results.mapNotNull { (it as? MatchResult.Matched)?.track?.id } +
                    resolved.values.map { it.id }
            val distinctIds = ids.distinct()
            db.withTransaction {
                if (replace) db.favorites().clear()
                db.favorites().addAll(distinctIds.map { FavoriteEntity(it, now) })
            }
            distinctIds.size
        }

    private fun readLimited(i: InputStream, max: Long): ByteArray {
        val o = ByteArrayOutputStream()
        LimitedStream(i, max).use { limited ->
            val b = ByteArray(8192)
            var n: Int
            while (limited.read(b).also { n = it } > 0) {
                o.write(b, 0, n)
            }
        }
        return o.toByteArray()
    }
}
