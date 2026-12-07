package com.pulse.player.data.errorlog

import com.pulse.player.data.ErrorCategory

data class CauseClassification(
    val cause: LikelyCause,
    val reason: String
)

/**
 * Deterministic, 100% offline rule-based classifier assigning likely root cause
 * across App, Device, Network, Third-Party Service, or Unknown.
 */
object CauseClassifier {
    fun classify(
        category: ErrorCategory,
        title: String,
        message: String,
        stackTrace: String? = null,
        technicalDetails: String? = null,
        isFatal: Boolean = false
    ): CauseClassification {
        val combined = buildString {
            append(title).append('\n')
            append(message).append('\n')
            if (!technicalDetails.isNullOrBlank()) append(technicalDetails).append('\n')
            if (!stackTrace.isNullOrBlank()) append(stackTrace)
        }
        val lower = combined.lowercase()
        val stackLines = stackTrace.orEmpty().lineSequence().map { it.trim() }.toList()
        val firstFrame = stackLines.firstOrNull { it.startsWith("at ") }
        val hasAppFrame = stackLines.any { it.startsWith("at com.pulse.player.") }

        // 1. Network faults
        if (
            category == ErrorCategory.NETWORK ||
            lower.contains("unknownhostexception") ||
            lower.contains("sockettimeoutexception") ||
            lower.contains("connectexception") ||
            lower.contains("sslexception") ||
            lower.contains("sslhandshakeexception") ||
            lower.contains("cleartext http") ||
            lower.contains("network is unreachable") ||
            lower.contains("failed to connect to") ||
            lower.contains("offline-only")
        ) {
            return if (
                lower.contains("generativelanguage") ||
                lower.contains("http 401") ||
                lower.contains("http 403") ||
                lower.contains("http 429") ||
                lower.contains("http 5") ||
                lower.contains("quota") ||
                lower.contains("api key")
            ) {
                CauseClassification(
                    LikelyCause.THIRD_PARTY,
                    "External API endpoint returned an authorization, quota, or server error."
                )
            } else {
                CauseClassification(
                    LikelyCause.NETWORK,
                    "Network connectivity, DNS resolution, TLS handshake, or timeout occurred."
                )
            }
        }

        // 2. Device / Hardware / OS Permissions / Storage faults
        if (
            lower.contains("outofmemoryerror") ||
            lower.contains("enospc") ||
            lower.contains("no space left") ||
            lower.contains("disk full") ||
            lower.contains("deadobjectexception") ||
            lower.contains("transactiontoolargeexception")
        ) {
            return CauseClassification(
                LikelyCause.DEVICE,
                "Device memory, binder transaction, or storage space constraint."
            )
        }

        if (
            lower.contains("securityexception") ||
            lower.contains("error_code_io_no_permission") ||
            lower.contains("permission revoked") ||
            lower.contains("permission denied") ||
            lower.contains("read_media_audio") ||
            lower.contains("saf") && lower.contains("unavailable")
        ) {
            return CauseClassification(
                LikelyCause.DEVICE,
                "Device permission, SAF grant, or external storage access was denied or revoked."
            )
        }

        if (
            category == ErrorCategory.AUDIO_FX ||
            lower.contains("audio HAL", ignoreCase = true) ||
            lower.contains("audioeffect") ||
            lower.contains("error_code_decoder_init_failed") ||
            lower.contains("error_code_decoding_format_unsupported") ||
            lower.contains("mediacodec")
        ) {
            return CauseClassification(
                LikelyCause.DEVICE,
                "Device audio HAL, DSP effect engine, or hardware codec reported an incompatibility."
            )
        }

        if (
            category == ErrorCategory.STORAGE &&
            (lower.contains("file_not_found") || lower.contains("unmounted") || lower.contains("read-only"))
        ) {
            return CauseClassification(
                LikelyCause.DEVICE,
                "Device storage volume or local audio file is unavailable or read-only."
            )
        }

        // 3. Third-party library / SDK / external service attribution
        val thirdPartyFrame = firstFrame?.takeIf { frame ->
            !frame.startsWith("at com.pulse.player.") && (
                frame.startsWith("at androidx.media3.") ||
                    frame.startsWith("at com.google.") ||
                    frame.startsWith("at okhttp3.") ||
                    frame.startsWith("at androidx.room.") ||
                    frame.startsWith("at androidx.sqlite.") ||
                    frame.startsWith("at androidx.glance.")
                )
        }

        if (thirdPartyFrame != null) {
            val lib = when {
                thirdPartyFrame.startsWith("at androidx.media3.") -> "Media3 / ExoPlayer"
                thirdPartyFrame.startsWith("at okhttp3.") -> "OkHttp network client"
                thirdPartyFrame.startsWith("at androidx.room.") || thirdPartyFrame.startsWith("at androidx.sqlite.") -> "Room / SQLite layer"
                thirdPartyFrame.startsWith("at androidx.glance.") -> "Jetpack Glance widget runtime"
                else -> "External SDK library"
            }
            return CauseClassification(
                LikelyCause.THIRD_PARTY,
                "Exception originated inside $lib."
            )
        }

        // 4. App logic / state
        if (hasAppFrame || category == ErrorCategory.CRASH || isFatal) {
            return CauseClassification(
                LikelyCause.APP,
                "Failure triggered within Pulse Music Player application logic."
            )
        }

        if (
            category == ErrorCategory.PLAYBACK ||
            category == ErrorCategory.SCAN ||
            category == ErrorCategory.BACKUP
        ) {
            return CauseClassification(
                LikelyCause.APP,
                "Failure occurred during ${category.name.lowercase()} pipeline execution."
            )
        }

        // 5. Fallback
        if (stackTrace.isNullOrBlank() && technicalDetails.isNullOrBlank() && category == ErrorCategory.GENERAL) {
            return CauseClassification(
                LikelyCause.UNKNOWN,
                "Insufficient diagnostic context to attribute root cause."
            )
        }

        return CauseClassification(
            LikelyCause.UNKNOWN,
            "Root cause could not be definitively attributed."
        )
    }
}
