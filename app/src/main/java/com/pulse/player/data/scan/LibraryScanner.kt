package com.pulse.player.data.scan

import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import androidx.room.withTransaction
import com.pulse.player.data.ErrorCategory
import com.pulse.player.data.ErrorDispatcher
import com.pulse.player.data.db.IdentityModel
import com.pulse.player.data.db.PulseDb
import com.pulse.player.data.db.ScanSeenEntity
import com.pulse.player.data.db.TrackEntity
import com.pulse.player.data.settings.SettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

enum class PartialReason {
    PermissionRevoked,
    Cancelled,
    QueryFailed,
    EmptyResultSuspicious,
    StorageUnavailable
}

sealed interface ScanState {
    data object Idle : ScanState
    data class Scanning(val found: Int) : ScanState
    data object Reconciling : ScanState
    data class Success(val atMs: Long, val total: Int) : ScanState
    data class Partial(val reason: PartialReason, val lastGoodAtMs: Long?) : ScanState
    data class Failed(val message: String) : ScanState
}

fun audioPermission(): String = if (Build.VERSION.SDK_INT >= 33) {
    android.Manifest.permission.READ_MEDIA_AUDIO
} else {
    android.Manifest.permission.READ_EXTERNAL_STORAGE
}

class LibraryScanner(
    private val ctx: Context,
    private val db: PulseDb,
    private val settings: SettingsStore
) {
    private val _state = MutableStateFlow<ScanState>(ScanState.Idle)
    val state = _state.asStateFlow()

    val scanning = _state.map { it is ScanState.Scanning || it is ScanState.Reconciling }
    val progress = _state.map { if (it is ScanState.Scanning) it.found else 0 }

    private val mutex = Mutex()

    suspend fun scanDevice(
        excluded: Set<String>,
        minDurationMs: Long = 0L,
        minSizeBytes: Long = 0L
    ): ScanState = withContext(Dispatchers.IO) {
        val lastGood = settings.lastGoodScanAt()
        fun partial(r: PartialReason, details: String? = null) = ScanState.Partial(r, lastGood).also {
            _state.value = it
            ErrorDispatcher.post(
                category = ErrorCategory.SCAN,
                title = when (r) {
                    PartialReason.PermissionRevoked -> "Storage Permission Required"
                    PartialReason.Cancelled -> "Scan Cancelled"
                    PartialReason.QueryFailed -> "Media Scan Failed"
                    PartialReason.EmptyResultSuspicious -> "Empty MediaScan Warning"
                    PartialReason.StorageUnavailable -> "Storage Volume Unavailable"
                },
                message = when (r) {
                    PartialReason.PermissionRevoked -> "Audio permission was not granted. Cannot scan music files."
                    PartialReason.Cancelled -> "Media scan was cancelled."
                    PartialReason.QueryFailed -> "Failed to query Android MediaStore."
                    PartialReason.EmptyResultSuspicious -> "Scan found 0 tracks while tracks were previously present. Previous state retained."
                    PartialReason.StorageUnavailable -> "External storage is not currently accessible."
                },
                technicalDetails = details
            )
        }

        if (ContextCompat.checkSelfPermission(ctx, audioPermission()) != PackageManager.PERMISSION_GRANTED) {
            return@withContext partial(PartialReason.PermissionRevoked)
        }
        if (!mutex.tryLock()) return@withContext _state.value

        try {
            _state.value = ScanState.Scanning(0)
            db.scan().clearSeen()

            val uri = if (Build.VERSION.SDK_INT >= 29) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

            val durFloor = minDurationMs.coerceAtLeast(1L)
            val sizeFloor = minSizeBytes.coerceAtLeast(1L)
            val sel = "${MediaStore.Audio.Media.DURATION} >= $durFloor AND ${MediaStore.Audio.Media.SIZE} >= $sizeFloor AND " +
                    "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND ${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND " +
                    "${MediaStore.Audio.Media.IS_ALARM} = 0"

            val p = if (Build.VERSION.SDK_INT >= 29) {
                arrayOf(
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.ALBUM,
                    MediaStore.Audio.Media.DURATION,
                    MediaStore.Audio.Media.SIZE,
                    MediaStore.Audio.Media.MIME_TYPE,
                    MediaStore.Audio.Media.DISPLAY_NAME,
                    MediaStore.Audio.Media.DATE_ADDED,
                    MediaStore.Audio.Media.DATE_MODIFIED,
                    MediaStore.Audio.Media.TRACK,
                    MediaStore.Audio.Media.YEAR,
                    MediaStore.Audio.Media.RELATIVE_PATH,
                    MediaStore.Audio.Media.DATA,
                    MediaStore.Audio.Media.VOLUME_NAME
                )
            } else {
                arrayOf(
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.ALBUM,
                    MediaStore.Audio.Media.DURATION,
                    MediaStore.Audio.Media.SIZE,
                    MediaStore.Audio.Media.MIME_TYPE,
                    MediaStore.Audio.Media.DISPLAY_NAME,
                    MediaStore.Audio.Media.DATE_ADDED,
                    MediaStore.Audio.Media.DATE_MODIFIED,
                    MediaStore.Audio.Media.TRACK,
                    MediaStore.Audio.Media.YEAR,
                    MediaStore.Audio.Media.DATA
                )
            }

            val cursor = ctx.contentResolver.query(uri, p, sel, null, null)
                ?: return@withContext partial(PartialReason.QueryFailed)

            val existingMeta = db.tracks().mediaStoreScanMeta().associateBy { it.id }

            var found = 0
            val rows = ArrayList<TrackEntity>(500)
            val seen = ArrayList<ScanSeenEntity>(500)

            cursor.use { c ->
                val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val iT = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val iAr = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val iAl = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val iD = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val iS = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val iM = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val iN = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val iDa = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val iDm = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
                val iTr = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val iY = c.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                val iR = if (Build.VERSION.SDK_INT >= 29) c.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH) else -1
                val iData = c.getColumnIndex(MediaStore.Audio.Media.DATA)
                val iVol = if (Build.VERSION.SDK_INT >= 29) c.getColumnIndex(MediaStore.Audio.Media.VOLUME_NAME) else -1

                while (c.moveToNext()) {
                    ensureActive()
                    val id = c.getLong(iId)
                    val duration = c.getLong(iD)
                    val size = c.getLong(iS)
                    if (duration < durFloor || size < sizeFloor) continue

                    val folder = if (iR >= 0) c.getString(iR).orEmpty().trimEnd('/') else "Music"
                    if (excluded.any { isFolderExcluded(folder, it) }) continue

                    val trackId = IdentityModel.mediaStoreId(id)
                    val dateModifiedMs = c.getLong(iDm) * 1000
                    seen += ScanSeenEntity(trackId)
                    found++

                    val existing = existingMeta[trackId]
                    if (existing == null || existing.sizeBytes != size || existing.dateModifiedMs != dateModifiedMs) {
                        val displayName = c.getString(iN).orEmpty()
                        val title = c.getString(iT).orEmpty().ifBlank {
                            displayName.substringBeforeLast('.')
                        }
                        val artist = c.getString(iAr).orEmpty().let {
                            if (it == "<unknown>" || it.isBlank()) "Unknown artist" else it
                        }
                        val album = c.getString(iAl).orEmpty().ifBlank { "Unknown album" }

                        val rawData = if (iData >= 0) c.getString(iData) else null
                        val dataPath = if (!rawData.isNullOrBlank()) {
                            rawData
                        } else {
                            val rel = if (iR >= 0) c.getString(iR).orEmpty().trim('/') else ""
                            if (rel.isNotBlank()) "/storage/emulated/0/$rel/$displayName" else "/storage/emulated/0/$displayName"
                        }

                        val volumeName = if (iVol >= 0) c.getString(iVol).orEmpty().ifBlank { "external_primary" } else "external_primary"
                        val trackContentUri = ContentUris.withAppendedId(uri, id)

                        rows += TrackEntity(
                            id = trackId,
                            uri = trackContentUri.toString(),
                            displayName = displayName,
                            title = title,
                            artist = artist,
                            album = album,
                            albumArtist = null,
                            durationMs = duration,
                            sizeBytes = size,
                            mimeType = c.getString(iM),
                            folderPath = folder,
                            dateAddedMs = c.getLong(iDa) * 1000,
                            dateModifiedMs = dateModifiedMs,
                            trackNumber = (c.getInt(iTr) % 1000).coerceAtLeast(0),
                            year = c.getInt(iY),
                            normTitle = norm(title),
                            normArtist = norm(artist),
                            normAlbum = norm(album),
                            available = true,
                            dataPath = dataPath,
                            scanGen = 0,
                            sourceType = "MEDIASTORE",
                            stableId = id.toString(),
                            volumeId = volumeName,
                            folderUri = null,
                            genre = "",
                            genresRaw = "",
                            albumArtistNorm = "",
                            bitrate = 0,
                            sampleRate = 0,
                            bitDepth = 0,
                            codec = c.getString(iM)?.let { guessCodecFromMime(it) } ?: "",
                            replayGainTrackDb = 0f,
                            replayGainAlbumDb = 0f,
                            bpm = 0f,
                            language = "",
                            hasEmbeddedLyrics = false
                        )
                    }

                    if (rows.size >= 500 || seen.size >= 500) {
                        val rowsBatch = if (rows.isNotEmpty()) rows.toList().also { rows.clear() } else emptyList()
                        val seenBatch = if (seen.isNotEmpty()) seen.toList().also { seen.clear() } else emptyList()
                        db.withTransaction {
                            if (rowsBatch.isNotEmpty()) db.tracks().upsertAll(rowsBatch)
                            if (seenBatch.isNotEmpty()) db.scan().seen(seenBatch)
                        }
                        _state.value = ScanState.Scanning(found)
                    }
                }
            }

            if (rows.isNotEmpty() || seen.isNotEmpty()) {
                db.withTransaction {
                    if (rows.isNotEmpty()) db.tracks().upsertAll(rows)
                    if (seen.isNotEmpty()) db.scan().seen(seen)
                }
            }

            _state.value = ScanState.Reconciling
            if (found == 0 && db.scan().availableMediaStore() > 0) {
                return@withContext partial(PartialReason.EmptyResultSuspicious)
            }

            db.withTransaction {
                db.scan().markSeenAvailable()
                db.scan().markUnseenUnavailable()
            }

            val now = System.currentTimeMillis()
            settings.setLastGoodScanAt(now)
            ScanState.Success(now, found).also { _state.value = it }
        } catch (e: CancellationException) {
            partial(PartialReason.Cancelled, e.message)
            throw e
        } catch (e: SecurityException) {
            partial(PartialReason.PermissionRevoked, e.message)
        } catch (e: Exception) {
            Log.w("LibraryScanner", "Scan failed", e)
            partial(PartialReason.QueryFailed, e.message)
        } finally {
            withContext(NonCancellable) {
                db.scan().clearSeen()
            }
            mutex.unlock()
        }
    }

    suspend fun scanMediaStore(
        minDurationMs: Long,
        excluded: Set<String>,
        minSizeBytes: Long = 0L
    ): Int {
        val result = scanDevice(excluded, minDurationMs, minSizeBytes)
        return if (result is ScanState.Success) result.total else 0
    }

    suspend fun scanSafTree(
        treeUri: Uri,
        minDurationMs: Long,
        minSizeBytes: Long = 0L
    ): Int = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(ctx, treeUri) ?: run {
            ErrorDispatcher.post(
                category = ErrorCategory.STORAGE,
                title = "Folder Inaccessible",
                message = "Could not open selected folder. Access may be revoked.",
                technicalDetails = "TreeUri: $treeUri"
            )
            return@withContext 0
        }
        val effectiveMinBytes = maxOf(1024L, minSizeBytes.coerceAtLeast(0L))
        val existingMeta = db.tracks().safScanMeta(treeUri.toString()).associateBy { it.id }
        val seenIds = HashSet<String>()
        var count = 0
        val batch = ArrayList<TrackEntity>(500)

        suspend fun scanDir(dir: DocumentFile, path: String) {
            if (!dir.exists()) return
            val children = try {
                dir.listFiles()
            } catch (sec: SecurityException) {
                throw sec
            } catch (_: Throwable) {
                emptyArray()
            }
            children.forEach { file ->
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                if (file.isDirectory) {
                    scanDir(file, "$path/${file.name.orEmpty()}")
                } else if (file.type?.startsWith("audio/") == true ||
                    file.name?.endsWith(".mp3", true) == true ||
                    file.name?.endsWith(".m4a", true) == true ||
                    file.name?.endsWith(".flac", true) == true ||
                    file.name?.endsWith(".wav", true) == true ||
                    file.name?.endsWith(".ogg", true) == true
                ) {
                    val size = file.length()
                    if (size < effectiveMinBytes) return@forEach

                    val docId = DocumentsContract.getDocumentId(file.uri)
                    val id = IdentityModel.safId(treeUri.toString(), docId)
                    val lastModified = file.lastModified()
                    seenIds.add(id)
                    count++

                    val existing = existingMeta[id]
                    if (existing != null && existing.sizeBytes == size && existing.dateModifiedMs == lastModified) {
                        return@forEach
                    }

                    val name = file.name.orEmpty()
                    val title = name.substringBeforeLast('.')
                    val cleanPath = path.ifBlank { "Music" }.trim('/')
                    val dataPath = "/storage/emulated/0/$cleanPath/$name"

                    batch += TrackEntity(
                        id = id,
                        uri = file.uri.toString(),
                        displayName = name,
                        title = title,
                        artist = "Unknown artist",
                        album = cleanPath,
                        albumArtist = null,
                        durationMs = 0L,
                        sizeBytes = size,
                        mimeType = file.type,
                        folderPath = cleanPath,
                        dateAddedMs = lastModified,
                        dateModifiedMs = lastModified,
                        trackNumber = 0,
                        year = 0,
                        normTitle = norm(title),
                        normArtist = norm("Unknown artist"),
                        normAlbum = norm(cleanPath),
                        available = true,
                        dataPath = dataPath,
                        scanGen = 0,
                        sourceType = "SAF",
                        stableId = docId,
                        volumeId = "external_primary",
                        folderUri = treeUri.toString(),
                        genre = "", genresRaw = "", albumArtistNorm = "",
                        bitrate = 0, sampleRate = 0, bitDepth = 0,
                        codec = file.type?.let { guessCodecFromMime(it) } ?: "",
                        replayGainTrackDb = 0f, replayGainAlbumDb = 0f,
                        bpm = 0f, language = "", hasEmbeddedLyrics = false
                    )
                    if (batch.size >= 500) {
                        val toWrite = batch.toList()
                        batch.clear()
                        db.withTransaction { db.tracks().upsertAll(toWrite) }
                    }
                }
            }
        }

        try {
            scanDir(root, root.name.orEmpty().ifBlank { "Music" })
            val missingIds = existingMeta.keys.filter { it !in seenIds }
            db.withTransaction {
                if (batch.isNotEmpty()) db.tracks().upsertAll(batch)
                if (missingIds.isNotEmpty()) db.tracks().markUnavailableBatch(missingIds)
            }
            count
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            ErrorDispatcher.post(
                category = ErrorCategory.STORAGE,
                title = "Folder Permission Revoked",
                message = "Access to the selected folder was revoked or is no longer available.",
                technicalDetails = e.message
            )
            0
        } catch (e: Exception) {
            Log.w("LibraryScanner", "SAF folder scan failed", e)
            ErrorDispatcher.post(
                category = ErrorCategory.STORAGE,
                title = "Folder Scan Failed",
                message = "Could not finish scanning the selected folder.",
                technicalDetails = e.message
            )
            0
        }
    }
}

/** Best-effort codec name from a MIME type without opening the file. */
internal fun guessCodecFromMime(mime: String): String = when {
    mime.contains("flac",  ignoreCase = true) -> "FLAC"
    mime.contains("mp3",   ignoreCase = true) -> "MP3"
    mime.contains("mpeg",  ignoreCase = true) -> "MP3"
    mime.contains("m4a",   ignoreCase = true) -> "AAC"
    mime.contains("mp4",   ignoreCase = true) -> "AAC"
    mime.contains("aac",   ignoreCase = true) -> "AAC"
    mime.contains("ogg",   ignoreCase = true) -> "OGG"
    mime.contains("opus",  ignoreCase = true) -> "OPUS"
    mime.contains("wav",   ignoreCase = true) -> "WAV"
    mime.contains("x-ms-wma") -> "WMA"
    mime.contains("aiff",  ignoreCase = true) -> "AIFF"
    mime.contains("alac",  ignoreCase = true) -> "ALAC"
    else -> ""
}

internal fun isFolderExcluded(folderPath: String, excludedPrefix: String): Boolean {
    val cleanPrefix = excludedPrefix.trimEnd('/')
    if (cleanPrefix.isEmpty()) return false
    val cleanFolder = folderPath.trimEnd('/')
    return cleanFolder.equals(cleanPrefix, ignoreCase = true) ||
        cleanFolder.startsWith("$cleanPrefix/", ignoreCase = true)
}
