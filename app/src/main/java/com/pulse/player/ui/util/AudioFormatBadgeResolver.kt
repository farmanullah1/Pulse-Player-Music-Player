package com.pulse.player.ui.util

import androidx.compose.runtime.Immutable
import com.pulse.player.playback.Track

@Immutable
data class AudioFormatBadge(
    val tierLabel: String,
    val codecLabel: String,
    val isHiRes: Boolean,
    val isLossless: Boolean,
    val estimatedKbps: Int?,
    val detailSummary: String
)

object AudioFormatBadgeResolver {
    fun resolve(track: Track): AudioFormatBadge {
        val fileBytes = if (track.dataPath.isNotBlank()) {
            runCatching { java.io.File(track.dataPath).takeIf { it.isFile }?.length() ?: 0L }.getOrDefault(0L)
        } else 0L
        return resolve(
            mimeType = track.mimeType,
            fileName = track.dataPath.ifBlank { track.uri }.substringAfterLast('/').ifBlank { track.title },
            durationMs = track.durationMs,
            sizeBytes = fileBytes,
            codecHint = track.codec
        )
    }

    fun resolve(
        mimeType: String?,
        fileName: String,
        durationMs: Long,
        sizeBytes: Long,
        codecHint: String = ""
    ): AudioFormatBadge {
        val mime = mimeType.orEmpty().lowercase()
        val hint = codecHint.trim().lowercase()
        val ext = fileName.substringAfterLast('.', "").substringBefore('?').lowercase()

        val codec = when {
            "flac" in mime || "flac" in hint || ext == "flac" -> "FLAC"
            "alac" in mime || "alac" in hint || ext == "alac" -> "ALAC"
            "wav" in mime || "x-wav" in mime || "wav" in hint || "pcm" in hint || ext == "wav" -> "WAV"
            "ogg" in mime || "vorbis" in mime || "vorbis" in hint || "ogg" in hint || ext == "ogg" -> "OGG"
            "opus" in mime || "opus" in hint || ext == "opus" -> "OPUS"
            "mp4" in mime || "aac" in mime || "aac" in hint || "m4a" in hint || ext == "m4a" || ext == "aac" -> "AAC"
            "mpeg" in mime || "mp3" in mime || "mp3" in hint || ext == "mp3" -> "MP3"
            hint.isNotBlank() && hint.length <= 6 -> hint.uppercase()
            else -> "AUDIO"
        }

        val kbps = if (durationMs >= 1_000L && sizeBytes > 0L) {
            ((sizeBytes * 8L) / durationMs).toInt().coerceIn(16, 12_000)
        } else null

        val isLossless = codec in setOf("FLAC", "ALAC", "WAV")
        val isHiRes = isLossless && (kbps == null && codec == "WAV" && sizeBytes > 40_000_000L || (kbps != null && kbps >= 1_100))

        val tierLabel = when {
            isHiRes -> "Hi-Res"
            isLossless -> "Lossless"
            kbps != null && kbps >= 256 -> "HQ"
            else -> "Standard"
        }

        val summary = buildString {
            append(codec)
            if (kbps != null) {
                append(" · ")
                append(if (kbps >= 1000) "${"%.1f".format(kbps / 1000f)} Mbps" else "$kbps kbps")
            }
            if (sizeBytes > 0L) {
                append(" · ")
                append("%.1f MB".format(sizeBytes / (1024f * 1024f)))
            }
        }

        return AudioFormatBadge(
            tierLabel = tierLabel,
            codecLabel = codec,
            isHiRes = isHiRes,
            isLossless = isLossless,
            estimatedKbps = kbps,
            detailSummary = summary
        )
    }
}
