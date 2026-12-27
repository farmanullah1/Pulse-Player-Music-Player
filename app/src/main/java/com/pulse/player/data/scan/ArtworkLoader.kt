package com.pulse.player.data.scan

import android.content.ComponentCallbacks2
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger

data class ArtRef(val stableKey: String, val uri: String, val modifiedMs: Long)

object ArtworkLoader {
    val sizes = intArrayOf(96, 192, 384, 768)
    const val DISK_CACHE_MAX_BYTES = 80L * 1024L * 1024L
    private const val DISK_CACHE_DIR = "art_cache"
    private val SAFE_KEY_REGEX = Regex("[^a-zA-Z0-9._-]")
    private val decodeSemaphore = Semaphore(4)
    private val diskWriteCounter = AtomicInteger(0)
    private val _artworkEpoch = MutableStateFlow(0)
    val artworkEpoch: StateFlow<Int> = _artworkEpoch.asStateFlow()

    fun bucket(px: Int): Int = sizes.firstOrNull { it >= px } ?: sizes.last()

    private val cache = object : LruCache<String, Bitmap>(
        maxOf(8 shl 20, (Runtime.getRuntime().maxMemory() / 16).toInt())
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            value.allocationByteCount.coerceAtLeast(1)
    }

    private val drawableCache = object : LruCache<String, Bitmap>(
        maxOf(4 shl 20, (Runtime.getRuntime().maxMemory() / 32).toInt())
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            value.allocationByteCount.coerceAtLeast(1)
    }

    private val noArtworkCache = LruCache<String, Boolean>(16_384)

    private val sha256Local = object : ThreadLocal<MessageDigest>() {
        override fun initialValue(): MessageDigest = MessageDigest.getInstance("SHA-256")
    }

    fun key(r: ArtRef, px: Int): String = "${r.stableKey}|${r.modifiedMs}|${bucket(px)}"

    private fun noArtKey(r: ArtRef): String = "${r.stableKey}|${r.modifiedMs}"

    internal fun diskCacheFileName(cacheKey: String): String {
        val md = sha256Local.get() ?: MessageDigest.getInstance("SHA-256")
        md.reset()
        val digest = md.digest(cacheKey.toByteArray(Charsets.UTF_8))
        val hex = StringBuilder(digest.size * 2)
        for (b in digest) {
            val v = b.toInt() and 0xFF
            hex.append(Character.forDigit(v ushr 4, 16))
            hex.append(Character.forDigit(v and 0x0F, 16))
        }
        return "$hex.jpg"
    }

    private fun diskCacheDir(ctx: Context): File = File(ctx.cacheDir, DISK_CACHE_DIR).apply {
        if (!exists()) mkdirs()
    }

    internal fun trimDiskCacheDir(dir: File, maxBytes: Long = DISK_CACHE_MAX_BYTES) {
        val files = dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
        var total = files.sumOf { it.length() }
        if (total <= maxBytes) return
        val target = (maxBytes * 85L) / 100L
        val sortedOldestFirst = files.sortedBy { it.lastModified() }
        for (f in sortedOldestFirst) {
            if (total <= target) break
            val len = f.length()
            if (f.delete()) {
                total -= len
            }
        }
    }

    fun trimDiskCacheOnStartup(ctx: Context) {
        val dir = File(ctx.cacheDir, DISK_CACHE_DIR)
        if (dir.exists()) {
            trimDiskCacheDir(dir)
        }
    }

    private fun readFromDiskCache(
        ctx: Context,
        cacheKey: String,
        preferredConfig: Bitmap.Config
    ): Bitmap? {
        val dir = File(ctx.cacheDir, DISK_CACHE_DIR)
        if (!dir.exists()) return null
        val file = File(dir, diskCacheFileName(cacheKey))
        if (!file.exists() || file.length() <= 0L) return null
        val opts = BitmapFactory.Options().apply { inPreferredConfig = preferredConfig }
        val bmp = runCatching { BitmapFactory.decodeFile(file.absolutePath, opts) }
            .getOrNull()
            ?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
        if (bmp != null) {
            runCatching { file.setLastModified(System.currentTimeMillis()) }
        } else {
            runCatching { file.delete() }
        }
        return bmp
    }

    private fun writeToDiskCache(ctx: Context, cacheKey: String, bmp: Bitmap) {
        runCatching {
            val dir = diskCacheDir(ctx)
            val target = File(dir, diskCacheFileName(cacheKey))
            val tmp = File(dir, "${target.name}.tmp")
            FileOutputStream(tmp).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            if (!tmp.renameTo(target)) {
                tmp.delete()
            } else if (diskWriteCounter.incrementAndGet() % 24 == 0) {
                trimDiskCacheDir(dir)
            }
        }
    }

    fun getCached(r: ArtRef, px: Int): Bitmap? = cache.get(key(r, px))

    fun getCached(uri: String, px: Int): Bitmap? = getCached(ArtRef(uri, uri, 0L), px)

    fun hasNoArtwork(r: ArtRef): Boolean = noArtworkCache.get(noArtKey(r)) == true

    fun hasNoArtwork(uri: String): Boolean = hasNoArtwork(ArtRef(uri, uri, 0L))

    fun getCachedDrawable(resId: Int, px: Int): Bitmap? =
        drawableCache.get("$resId|${bucket(px)}")?.takeIf { !it.isRecycled }

    suspend fun loadDrawable(ctx: Context, resId: Int, px: Int): Bitmap? = withContext(Dispatchers.IO) {
        val b = bucket(px)
        val dk = "$resId|$b"
        drawableCache.get(dk)?.takeIf { !it.isRecycled }?.let { return@withContext it }
        val res = ctx.applicationContext.resources
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeResource(res, resId, opts) }
        opts.inSampleSize = calculateInSampleSize(opts, b, b)
        opts.inPreferredConfig = if (b <= 384) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        opts.inJustDecodeBounds = false
        val bmp = runCatching { BitmapFactory.decodeResource(res, resId, opts) }
            .getOrNull()
            ?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
        if (bmp != null) {
            drawableCache.put(dk, bmp)
        }
        bmp
    }

    suspend fun load(ctx: Context, r: ArtRef, px: Int): Bitmap? = withContext(Dispatchers.IO) {
        val b = bucket(px)
        val k = key(r, px)
        val nk = noArtKey(r)
        cache.get(k)?.let { return@withContext it }
        if (noArtworkCache.get(nk) == true) return@withContext null

        ensureActive()
        val parsed = runCatching { Uri.parse(r.uri) }.getOrNull()
        if (parsed == null) {
            noArtworkCache.put(nk, true)
            return@withContext null
        }

        val preferredConfig = if (b <= 384) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888

        // Check user-attached custom cover art in app filesDir first so custom overrides are instant
        val customArtDir = File(ctx.filesDir, "custom_art")
        val candidateKeys = listOf(r.stableKey, r.uri).distinct()
        for (rawKey in candidateKeys) {
            val safeKey = rawKey.replace(SAFE_KEY_REGEX, "_")
            val customArtFile = File(customArtDir, "$safeKey.jpg")
            if (customArtFile.exists() && customArtFile.length() > 0) {
                val customBmp = runCatching {
                    decodeSampledBitmap(customArtFile.absolutePath, b, b, preferredConfig)
                }.getOrNull()
                if (customBmp != null) {
                    cache.put(k, customBmp)
                    return@withContext customBmp
                }
            }
        }

        // Fast disk LRU cache hit avoids expensive ContentResolver / MediaMetadataRetriever I/O
        readFromDiskCache(ctx, k, preferredConfig)?.let { diskBmp ->
            cache.put(k, diskBmp)
            return@withContext diskBmp
        }

        val filePath = when {
            parsed.scheme == "file" -> parsed.path
            parsed.path?.startsWith("/") == true -> parsed.path
            else -> null
        }

        if (filePath != null) {
            val file = File(filePath)
            val parent = file.parentFile
            val baseName = file.nameWithoutExtension

            val candidateCovers = if (parent != null) {
                listOf(
                    File(parent, "$baseName.jpg"),
                    File(parent, "$baseName.png"),
                    File(parent, "$baseName.jpeg"),
                    File(parent, "cover.jpg"),
                    File(parent, "cover.png"),
                    File(parent, "albumart.jpg"),
                    File(parent, "folder.jpg")
                )
            } else {
                emptyList()
            }

            for (candidate in candidateCovers) {
                ensureActive()
                if (candidate.exists() && candidate.length() > 0) {
                    val decoded = runCatching {
                        decodeSampledBitmap(candidate.absolutePath, b, b, preferredConfig)
                    }.getOrNull()
                    if (decoded != null) {
                        cache.put(k, decoded)
                        writeToDiskCache(ctx, k, decoded)
                        return@withContext decoded
                    }
                }
            }

            val ext = file.extension.lowercase()
            if (ext == "wav" || ext == "wave" || ext == "pcm") {
                noArtworkCache.put(nk, true)
                return@withContext null
            }
        }

        decodeSemaphore.withPermit {
            ensureActive()
            cache.get(k)?.let { return@withPermit it }

            // Try ContentResolver thumbnail
            val contentBmp = runCatching {
                if (Build.VERSION.SDK_INT >= 29 && parsed.scheme == "content") {
                    runCatching {
                        ctx.contentResolver.loadThumbnail(parsed, Size(b, b), null)
                    }.getOrNull()
                } else {
                    null
                }
            }.getOrNull()?.let { ensureSoftwareBitmap(it, preferredConfig) }

            if (contentBmp != null) {
                cache.put(k, contentBmp)
                writeToDiskCache(ctx, k, contentBmp)
                return@withPermit contentBmp
            }

            ensureActive()

            // Try MediaMetadataRetriever
            val retrievedBmp = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    if (filePath != null) {
                        retriever.setDataSource(filePath)
                    } else {
                        ctx.contentResolver.openFileDescriptor(parsed, "r")?.use { pfd ->
                            retriever.setDataSource(pfd.fileDescriptor)
                        }
                    }
                    val rawArt = retriever.embeddedPicture
                    if (rawArt != null && rawArt.isNotEmpty()) {
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(rawArt, 0, rawArt.size, opts)
                        opts.inSampleSize = calculateInSampleSize(opts, b, b)
                        opts.inPreferredConfig = preferredConfig
                        opts.inJustDecodeBounds = false
                        BitmapFactory.decodeByteArray(rawArt, 0, rawArt.size, opts)
                            ?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
                    } else null
                } finally {
                    retriever.release()
                }
            }.getOrNull()

            if (retrievedBmp != null) {
                cache.put(k, retrievedBmp)
                writeToDiskCache(ctx, k, retrievedBmp)
                retrievedBmp
            } else {
                noArtworkCache.put(nk, true)
                null
            }
        }
    }

    fun invalidateArtwork(ctx: Context, trackId: String? = null, trackUri: String? = null) {
        clearCache()
        val diskDir = File(ctx.cacheDir, DISK_CACHE_DIR)
        if (diskDir.exists()) {
            val refs = buildList {
                if (!trackUri.isNullOrBlank()) {
                    add(ArtRef(trackUri, trackUri, 0L))
                    if (!trackId.isNullOrBlank()) add(ArtRef(trackId, trackUri, 0L))
                }
            }
            refs.forEach { ref ->
                sizes.forEach { sz ->
                    runCatching { File(diskDir, diskCacheFileName(key(ref, sz))).delete() }
                }
            }
        }
        _artworkEpoch.value = _artworkEpoch.value + 1
    }

    fun clearCache() {
        cache.evictAll()
        drawableCache.evictAll()
        noArtworkCache.evictAll()
    }

    fun clearDiskCache(ctx: Context) {
        clearCache()
        runCatching {
            File(ctx.cacheDir, DISK_CACHE_DIR).deleteRecursively()
        }
        _artworkEpoch.value = _artworkEpoch.value + 1
    }

    // Compatibility method
    suspend fun load(ctx: Context, uri: String, px: Int): Bitmap? =
        load(ctx, ArtRef(uri, uri, 0L), px)

    fun trim(level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            cache.evictAll()
            drawableCache.evictAll()
            noArtworkCache.evictAll()
        } else if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            cache.trimToSize(cache.size() / 2)
            drawableCache.trimToSize(drawableCache.size() / 2)
        }
    }

    private fun decodeSampledBitmap(
        path: String,
        reqWidth: Int,
        reqHeight: Int,
        preferredConfig: Bitmap.Config = Bitmap.Config.RGB_565
    ): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
        options.inPreferredConfig = preferredConfig
        options.inJustDecodeBounds = false
        return BitmapFactory.decodeFile(path, options)
            ?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight: Int = height / 2
            val halfWidth: Int = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun ensureSoftwareBitmap(bmp: Bitmap, preferredConfig: Bitmap.Config): Bitmap? {
        if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bmp.config == Bitmap.Config.HARDWARE) {
            val targetConfig = if (preferredConfig == Bitmap.Config.HARDWARE) Bitmap.Config.ARGB_8888 else preferredConfig
            val copy = runCatching { bmp.copy(targetConfig, false) }.getOrNull()
                ?: runCatching { bmp.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
            runCatching { bmp.recycle() }
            return copy
        }
        return bmp
    }

    fun dominant(bmp: Bitmap): Int {
        if (bmp.isRecycled || bmp.width <= 0 || bmp.height <= 0) return 0xFF2A0826.toInt()
        var tempCopy: Bitmap? = null
        val readable = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bmp.config == Bitmap.Config.HARDWARE) {
                bmp.copy(Bitmap.Config.ARGB_8888, false)?.also { tempCopy = it } ?: return 0xFF2A0826.toInt()
            } else {
                bmp
            }
        } catch (_: Throwable) {
            return 0xFF2A0826.toInt()
        }
        return try {
            var rTotal = 0L
            var gTotal = 0L
            var bTotal = 0L
            var count = 0
            val stepX = maxOf(1, readable.width / 16)
            val stepY = maxOf(1, readable.height / 16)
            for (x in 0 until readable.width step stepX) {
                for (y in 0 until readable.height step stepY) {
                    val pixel = readable.getPixel(x, y)
                    rTotal += (pixel shr 16) and 0xFF
                    gTotal += (pixel shr 8) and 0xFF
                    bTotal += pixel and 0xFF
                    count++
                }
            }
            if (count == 0) return 0xFF2A0826.toInt()
            val r = (rTotal / count).toInt()
            val g = (gTotal / count).toInt()
            val b = (bTotal / count).toInt()
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        } catch (_: Throwable) {
            0xFF2A0826.toInt()
        } finally {
            runCatching { tempCopy?.recycle() }
        }
    }
}

