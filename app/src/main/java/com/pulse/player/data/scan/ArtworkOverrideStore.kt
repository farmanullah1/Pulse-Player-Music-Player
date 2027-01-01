package com.pulse.player.data.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Manages user-selected cover art overrides stored privately in app filesDir.
 * Downsamples images to <= 768px JPEG and writes both URI and Track ID keys so
 * custom artwork is resolved consistently across track rows, Now Playing, and widgets.
 */
object ArtworkOverrideStore {
    private const val DIR_NAME = "custom_art"
    private const val MAX_DIM_PX = 768
    private val SAFE_KEY_REGEX = Regex("[^a-zA-Z0-9._-]")

    fun safeKey(raw: String): String = raw.replace(SAFE_KEY_REGEX, "_")

    fun customArtDir(ctx: Context): File = File(ctx.filesDir, DIR_NAME).apply {
        if (!exists()) mkdirs()
    }

    fun hasOverride(ctx: Context, trackId: String, trackUri: String): Boolean {
        val dir = File(ctx.filesDir, DIR_NAME)
        if (!dir.exists()) return false
        val byUri = File(dir, "${safeKey(trackUri)}.jpg")
        val byId = File(dir, "${safeKey(trackId)}.jpg")
        return (byUri.exists() && byUri.length() > 0L) || (byId.exists() && byId.length() > 0L)
    }

    fun countOverrides(ctx: Context): Int {
        val dir = File(ctx.filesDir, DIR_NAME)
        if (!dir.exists()) return 0
        return dir.listFiles()?.count { it.isFile && it.name.endsWith(".jpg") && it.length() > 0L } ?: 0
    }

    suspend fun clearAllOverrides(ctx: Context) = withContext(Dispatchers.IO) {
        val dir = File(ctx.filesDir, DIR_NAME)
        if (dir.exists()) {
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.name.endsWith(".jpg")) {
                    runCatching { file.delete() }
                }
            }
        }
        ArtworkLoader.clearDiskCache(ctx)
    }

    suspend fun saveOverride(
        ctx: Context,
        trackId: String,
        trackUri: String,
        imageUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(imageUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: throw IllegalStateException("Cannot open selected image")

            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIM_PX, MAX_DIM_PX)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = ctx.contentResolver.openInputStream(imageUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: throw IllegalStateException("Unable to decode selected cover art")

            saveDecodedBitmap(ctx, trackId, trackUri, decoded)
        }
    }

    suspend fun saveOverrideBytes(
        ctx: Context,
        trackId: String,
        trackUri: String,
        imageBytes: ByteArray
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(imageBytes.isNotEmpty()) { "Generated artwork image is empty" }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, bounds)
            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIM_PX, MAX_DIM_PX)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, decodeOpts)
                ?: throw IllegalStateException("Unable to decode generated cover art")
            saveDecodedBitmap(ctx, trackId, trackUri, decoded)
        }
    }

    private fun saveDecodedBitmap(
        ctx: Context,
        trackId: String,
        trackUri: String,
        decoded: Bitmap
    ) {
        val finalBmp = scaleDownIfNeeded(decoded, MAX_DIM_PX)
        try {
            val dir = customArtDir(ctx)
            val keys = listOf(safeKey(trackUri), safeKey(trackId)).distinct().filter { it.isNotBlank() }
            for (key in keys) {
                val target = File(dir, "$key.jpg")
                val tmp = File(dir, "$key.jpg.tmp")
                FileOutputStream(tmp).use { out ->
                    finalBmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
            }
        } finally {
            if (finalBmp !== decoded) decoded.recycle()
            finalBmp.recycle()
        }
        ArtworkLoader.invalidateArtwork(ctx, trackId = trackId, trackUri = trackUri)
    }

    suspend fun clearOverride(
        ctx: Context,
        trackId: String,
        trackUri: String
    ) = withContext(Dispatchers.IO) {
        val dir = File(ctx.filesDir, DIR_NAME)
        if (dir.exists()) {
            listOf(safeKey(trackUri), safeKey(trackId)).distinct().forEach { key ->
                runCatching { File(dir, "$key.jpg").delete() }
            }
        }
        ArtworkLoader.invalidateArtwork(ctx, trackId = trackId, trackUri = trackUri)
    }

    private fun computeInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(bmp: Bitmap, maxDim: Int): Bitmap {
        val w = bmp.width
        val h = bmp.height
        if (w <= maxDim && h <= maxDim) return bmp
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bmp, newW, newH, true)
    }
}
