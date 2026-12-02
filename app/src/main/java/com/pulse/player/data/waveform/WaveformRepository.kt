package com.pulse.player.data.waveform

import android.content.Context
import android.util.Log
import com.pulse.player.data.db.WaveformDao
import com.pulse.player.data.db.WaveformEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * Local-only cache & extractor for per-track PCM waveform peaks.
 * Stores 68-byte binary peak blobs under `filesDir/waveforms/` indexed by `WaveformDao`.
 */
class WaveformRepository(
    private val context: Context,
    private val waveformDao: WaveformDao
) {
    companion object {
        private const val TAG = "WaveformRepository"
        private const val MEMORY_CACHE_LIMIT = 64
        private const val MAX_DISK_CACHE_FILES = 1500
    }

    private val memoryLock = Any()
    private val memoryCache = object : LinkedHashMap<String, FloatArray>(MEMORY_CACHE_LIMIT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, FloatArray>?): Boolean =
            size > MEMORY_CACHE_LIMIT
    }

    private val inFlightMutex = Mutex()
    private val inFlight = HashMap<String, Deferred<FloatArray?>>()
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val waveformsDir: File by lazy {
        File(context.filesDir, "waveforms").apply { mkdirs() }
    }

    suspend fun getOrExtract(trackKey: String, uriString: String): FloatArray? {
        if (trackKey.isBlank() || uriString.isBlank()) return null

        synchronized(memoryLock) {
            memoryCache[trackKey]?.let { return it }
        }

        val existing = withContext(Dispatchers.IO) {
            readCachedFromDisk(trackKey)
        }
        if (existing != null) {
            synchronized(memoryLock) { memoryCache[trackKey] = existing }
            return existing
        }

        val deferred = inFlightMutex.withLock {
            inFlight[trackKey] ?: repoScope.async {
                try {
                    extractAndPersist(trackKey, uriString)
                } finally {
                    inFlightMutex.withLock { inFlight.remove(trackKey) }
                }
            }.also { inFlight[trackKey] = it }
        }

        return try {
            deferred.await()
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Log.w(TAG, "Waveform load failed for $trackKey", t)
            null
        }
    }

    fun clearMemoryCache() {
        synchronized(memoryLock) { memoryCache.clear() }
    }

    suspend fun clearAllCache() = withContext(Dispatchers.IO) {
        clearMemoryCache()
        runCatching { waveformDao.clearAll() }
        runCatching {
            waveformsDir.listFiles()?.forEach { it.delete() }
        }
    }

    suspend fun cachedFileCount(): Int = withContext(Dispatchers.IO) {
        waveformsDir.listFiles { f -> f.isFile && f.name.endsWith(".wf") }?.size ?: 0
    }

    private suspend fun readCachedFromDisk(trackKey: String): FloatArray? {
        val entity = runCatching { waveformDao.get(trackKey) }.getOrNull() ?: return null
        if (entity.version != WaveformExtractor.WAVEFORM_VERSION) {
            runCatching { waveformDao.remove(trackKey) }
            runCatching { File(entity.peaksBlobPath).delete() }
            return null
        }
        val file = File(entity.peaksBlobPath)
        if (!file.exists() || !file.isFile) {
            runCatching { waveformDao.remove(trackKey) }
            return null
        }
        val decoded = runCatching { WaveformExtractor.decodePeaks(file.readBytes()) }.getOrNull()
        if (decoded == null) {
            runCatching { waveformDao.remove(trackKey) }
            runCatching { file.delete() }
            return null
        }
        return decoded
    }

    private suspend fun extractAndPersist(trackKey: String, uriString: String): FloatArray? {
        val peaks = WaveformExtractor.extractFromUri(context, uriString, WaveformExtractor.DEFAULT_BAR_COUNT)
            ?: return null
        val encoded = WaveformExtractor.encodePeaks(peaks)
        val fileName = "${sha1Hex(trackKey)}.wf"
        val finalFile = File(waveformsDir, fileName)
        val tmpFile = File(waveformsDir, "$fileName.tmp")

        runCatching {
            tmpFile.writeBytes(encoded)
            if (finalFile.exists()) finalFile.delete()
            if (!tmpFile.renameTo(finalFile)) {
                tmpFile.copyTo(finalFile, overwrite = true)
                tmpFile.delete()
            }
            waveformDao.upsert(
                WaveformEntity(
                    trackKey = trackKey,
                    peaksBlobPath = finalFile.absolutePath,
                    version = WaveformExtractor.WAVEFORM_VERSION
                )
            )
            pruneOverflowFilesIfNeeded()
        }.onFailure { err ->
            Log.w(TAG, "Failed to persist waveform blob", err)
            runCatching { tmpFile.delete() }
        }

        synchronized(memoryLock) { memoryCache[trackKey] = peaks }
        return peaks
    }

    private fun pruneOverflowFilesIfNeeded() {
        val files = waveformsDir.listFiles { f -> f.isFile && f.name.endsWith(".wf") } ?: return
        if (files.size <= MAX_DISK_CACHE_FILES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_DISK_CACHE_FILES)
            .forEach { runCatching { it.delete() } }
    }

    private fun sha1Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
