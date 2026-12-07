package com.pulse.player.data.backup.classic

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import androidx.room.withTransaction
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.data.db.PulseDb
import com.pulse.player.data.db.TrackEntity
import com.pulse.player.data.scan.SafScanner
import com.pulse.player.data.scan.norm
import java.io.File
import java.io.FileOutputStream

internal class PortableFavoritesStorage(
    private val ctx: Context,
    private val db: PulseDb
) {
    private enum class CopyOutcome { COPIED, REUSED }

    fun exportToCustomSafTree(
        treeUri: Uri,
        tracks: List<TrackEntity>,
        json: String,
        onProgress: ((Int, Int, String, Float) -> Unit)?
    ): FavoritesRepository.PortableExportResult {
        val root = DocumentFile.fromTreeUri(ctx, treeUri)
            ?: error("Selected destination folder is not accessible.")
        val existingJson = root.findFile(FavoritesRepository.PORTABLE_JSON_NAME)
        val jsonDoc = existingJson ?: root.createFile("application/json", FavoritesRepository.PORTABLE_JSON_NAME)
            ?: error("Couldn't create ${FavoritesRepository.PORTABLE_JSON_NAME} in the chosen folder.")
        (ctx.contentResolver.openOutputStream(jsonDoc.uri, "wt")
            ?: ctx.contentResolver.openOutputStream(jsonDoc.uri, "w"))?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: error("Failed to write favorites metadata to destination folder.")

        var copied = 0
        var reused = 0
        val failed = mutableListOf<String>()

        tracks.forEachIndexed { index, track ->
            val fraction = (index.toFloat() / tracks.size.coerceAtLeast(1))
            val title = track.displayName.ifBlank { track.title }
            onProgress?.invoke(index + 1, tracks.size, title, fraction)
            try {
                val fileName = safeFileName(track.displayName.ifBlank { "${track.title}.mp3" })
                val existingDoc = root.findFile(fileName)
                if (existingDoc != null && track.sizeBytes > 0L && existingDoc.length() == track.sizeBytes) {
                    reused++
                } else {
                    val destDoc = existingDoc ?: root.createFile(track.mimeType ?: "audio/mpeg", fileName)
                        ?: error("Couldn't create file $fileName in folder")
                    ctx.contentResolver.openInputStream(Uri.parse(track.uri))?.use { input ->
                        (ctx.contentResolver.openOutputStream(destDoc.uri, "wt")
                            ?: ctx.contentResolver.openOutputStream(destDoc.uri, "w"))?.use { output ->
                            input.copyTo(output, 64 * 1024)
                            output.flush()
                        } ?: error("couldn't open destination stream")
                    } ?: error("source audio file unavailable")
                    copied++
                }
            } catch (e: Exception) {
                failed += "${track.displayName.ifBlank { track.title }}: ${e.message ?: "copy failed"}"
            }
        }
        onProgress?.invoke(tracks.size, tracks.size, "Complete", 1.0f)
        return FavoritesRepository.PortableExportResult(tracks.size, copied, reused, failed, root.name ?: "Custom Folder")
    }

    fun exportToMediaStore(
        tracks: List<TrackEntity>,
        json: String,
        onProgress: ((Int, Int, String, Float) -> Unit)?
    ): FavoritesRepository.PortableExportResult {
        val resolver = ctx.contentResolver
        writeMediaStoreJson(resolver, json)
        var copied = 0
        var reused = 0
        val failed = mutableListOf<String>()
        tracks.forEachIndexed { index, track ->
            val fraction = (index.toFloat() / tracks.size.coerceAtLeast(1))
            val title = track.displayName.ifBlank { track.title }
            onProgress?.invoke(index + 1, tracks.size, title, fraction)
            try {
                when (copyAudioToMediaStore(resolver, track)) {
                    CopyOutcome.COPIED -> copied++
                    CopyOutcome.REUSED -> reused++
                }
            } catch (e: Exception) {
                failed += "${track.displayName.ifBlank { track.title }}: ${e.message ?: "copy failed"}"
            }
        }
        onProgress?.invoke(tracks.size, tracks.size, "Complete", 1.0f)
        return FavoritesRepository.PortableExportResult(
            tracks.size,
            copied,
            reused,
            failed,
            "Download/${FavoritesRepository.PORTABLE_FOLDER_NAME}"
        )
    }

    fun exportToLegacyDownloadFolder(
        tracks: List<TrackEntity>,
        json: String,
        onProgress: ((Int, Int, String, Float) -> Unit)?
    ): FavoritesRepository.PortableExportResult {
        if (ctx.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            error("Storage write permission is required on Android 9 and older.")
        }
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            FavoritesRepository.PORTABLE_FOLDER_NAME
        )
        if (!dir.exists() && !dir.mkdirs()) error("Couldn't create Download/${FavoritesRepository.PORTABLE_FOLDER_NAME}.")
        File(dir, FavoritesRepository.PORTABLE_JSON_NAME).writeText(json, Charsets.UTF_8)

        var copied = 0
        var reused = 0
        val failed = mutableListOf<String>()
        tracks.forEachIndexed { index, track ->
            val fraction = (index.toFloat() / tracks.size.coerceAtLeast(1))
            val title = track.displayName.ifBlank { track.title }
            onProgress?.invoke(index + 1, tracks.size, title, fraction)
            try {
                val name = safeFileName(track.displayName.ifBlank { "${track.title}.mp3" })
                val destination = File(dir, name)
                if (destination.exists() && track.sizeBytes > 0 && destination.length() == track.sizeBytes) {
                    reused++
                } else {
                    ctx.contentResolver.openInputStream(Uri.parse(track.uri))?.use { input ->
                        FileOutputStream(destination).use { output -> input.copyTo(output, 64 * 1024) }
                    } ?: error("source file unavailable")
                    copied++
                }
            } catch (e: Exception) {
                failed += "${track.displayName.ifBlank { track.title }}: ${e.message ?: "copy failed"}"
            }
        }
        onProgress?.invoke(tracks.size, tracks.size, "Complete", 1.0f)
        return FavoritesRepository.PortableExportResult(tracks.size, copied, reused, failed, dir.path)
    }

    private fun copyAudioToMediaStore(resolver: ContentResolver, track: TrackEntity): CopyOutcome {
        val originalName = safeFileName(track.displayName.ifBlank { "${track.title}.mp3" })
        val existing = findMediaStoreFile(resolver, originalName)
        if (existing != null && track.sizeBytes > 0L && querySize(resolver, existing) == track.sizeBytes) {
            return CopyOutcome.REUSED
        }
        val name = uniqueMediaStoreName(resolver, originalName)
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, track.mimeType ?: "audio/mpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, PORTABLE_RELATIVE_PATH)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Downloads.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Files.getContentUri("external")
        }
        val uri = resolver.insert(collection, values)
            ?: resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("couldn't create $name in Download/${FavoritesRepository.PORTABLE_FOLDER_NAME}")
        try {
            resolver.openInputStream(Uri.parse(track.uri))?.use { input ->
                resolver.openOutputStream(uri)?.use { output -> input.copyTo(output, 64 * 1024) }
                    ?: error("couldn't open destination")
            } ?: error("source file unavailable")
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            return CopyOutcome.COPIED
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
    }

    private fun writeMediaStoreJson(resolver: ContentResolver, json: String) {
        findMediaStoreFile(resolver, FavoritesRepository.PORTABLE_JSON_NAME)?.let {
            runCatching { resolver.delete(it, null, null) }
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, FavoritesRepository.PORTABLE_JSON_NAME)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
            put(MediaStore.MediaColumns.RELATIVE_PATH, PORTABLE_RELATIVE_PATH)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Downloads.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Files.getContentUri("external")
        }
        val uri = resolver.insert(collection, values)
            ?: error("couldn't create ${FavoritesRepository.PORTABLE_JSON_NAME} in Download/${FavoritesRepository.PORTABLE_FOLDER_NAME}")
        try {
            resolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                ?: error("couldn't open backup file")
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw e
        }
    }

    fun findMediaStoreFile(
        resolver: ContentResolver,
        name: String,
        relativePath: String = PORTABLE_RELATIVE_PATH
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        resolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.RELATIVE_PATH}=? AND ${MediaStore.MediaColumns.DISPLAY_NAME}=?",
            arrayOf(relativePath, name),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) return ContentUris.withAppendedId(collection, cursor.getLong(0))
        }
        val files = MediaStore.Files.getContentUri("external")
        resolver.query(
            files,
            arrayOf(MediaStore.MediaColumns._ID),
            "${MediaStore.MediaColumns.RELATIVE_PATH}=? AND ${MediaStore.MediaColumns.DISPLAY_NAME}=?",
            arrayOf(relativePath, name),
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) return ContentUris.withAppendedId(files, cursor.getLong(0))
        }
        return null
    }

    private fun querySize(resolver: ContentResolver, uri: Uri): Long =
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else -1L
        } ?: -1L

    private fun uniqueMediaStoreName(resolver: ContentResolver, original: String): String {
        val dot = original.lastIndexOf('.')
        val stem = if (dot > 0) original.substring(0, dot) else original
        val ext = if (dot > 0) original.substring(dot) else ""
        var candidate = original
        var n = 1
        while (findMediaStoreFile(resolver, candidate) != null) {
            candidate = "$stem ($n)$ext"
            n++
        }
        return candidate
    }

    private fun safeFileName(name: String): String = name
        .replace(Regex("[\\\\/:*?\"<>|]"), "_")
        .trim()
        .ifBlank { "PulsePlayer_Track.mp3" }

    suspend fun scanDirectoryAudioFiles(dir: File) {
        try {
            val audioFiles = dir.listFiles()?.filter { file ->
                !file.isDirectory && SafScanner.isAudio(file.name, null)
            }.orEmpty()

            if (audioFiles.isEmpty()) return

            val mmr = MediaMetadataRetriever()
            val scanned = mutableListOf<TrackEntity>()
            val scanGen = System.currentTimeMillis()

            try {
                for (file in audioFiles) {
                    try {
                        val size = file.length()
                        if (size <= 0) continue
                        mmr.setDataSource(file.absolutePath)
                        val title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                            ?.ifBlank { null } ?: file.nameWithoutExtension
                        val artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                            ?.ifBlank { null } ?: "Unknown artist"
                        val album = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                            ?.ifBlank { null } ?: FavoritesRepository.PORTABLE_FOLDER_NAME
                        val albumArtist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
                        val durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                            ?.toLongOrNull() ?: 0L
                        val trackNumber = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)
                            ?.toIntOrNull() ?: 0
                        val year = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                            ?.toIntOrNull() ?: 0
                        val genre = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                            ?.ifBlank { "" } ?: ""

                        val fileUri = Uri.fromFile(file).toString()
                        val trackId = "file:" + file.absolutePath.hashCode()

                        scanned += TrackEntity(
                            id = trackId,
                            uri = fileUri,
                            displayName = file.name,
                            title = title,
                            artist = artist,
                            album = album,
                            albumArtist = albumArtist,
                            durationMs = durationMs,
                            sizeBytes = size,
                            mimeType = "audio/" + file.extension.lowercase(),
                            folderPath = dir.absolutePath,
                            dateAddedMs = file.lastModified(),
                            dateModifiedMs = file.lastModified(),
                            trackNumber = trackNumber,
                            year = year,
                            normTitle = norm(title),
                            normArtist = norm(artist),
                            normAlbum = norm(album),
                            available = true,
                            dataPath = file.absolutePath,
                            scanGen = scanGen,
                            sourceType = "FILE",
                            stableId = file.name,
                            volumeId = "download_primary",
                            genre = genre
                        )
                    } catch (e: Exception) {
                        android.util.Log.w("ClassicBackup", "Skipped audio metadata for ${file.name}", e)
                    }
                }
            } finally {
                runCatching { mmr.release() }
            }

            if (scanned.isNotEmpty()) {
                db.withTransaction {
                    db.tracks().upsertAll(scanned)
                }
            }
        } catch (e: Exception) {
            ErrorDispatcher.post(
                category = ErrorCategory.BACKUP,
                title = "Backup Folder Indexing Warning",
                message = "Some audio files in Download/${FavoritesRepository.PORTABLE_FOLDER_NAME} could not be indexed.",
                technicalDetails = e.message
            )
        }
    }

    companion object {
        const val PORTABLE_RELATIVE_PATH = "Download/${FavoritesRepository.PORTABLE_FOLDER_NAME}/"
        const val LEGACY_PORTABLE_RELATIVE_PATH = "Download/${FavoritesRepository.LEGACY_PORTABLE_FOLDER_NAME}/"
    }
}
