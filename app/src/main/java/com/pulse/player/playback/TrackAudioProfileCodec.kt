package com.pulse.player.playback

import com.pulse.player.data.db.TrackAudioProfileEntity
import kotlin.math.abs
import kotlin.math.pow

data class GlobalAudioBaseline(
    val speed: Float = 1.0f,
    val pitchLocked: Boolean = true,
    val pitchSemitones: Float = 0f,
    val eqBands: List<Int> = emptyList()
)

data class TrackPlaybackParamSync(
    val version: Long,
    val trackId: String?,
    val speed: Float,
    val pitchLocked: Boolean,
    val pitchSemitones: Float
)

/**
 * Pure-Kotlin codec & math helpers for per-track audio profiles (speed, pitch, gain trim, EQ bands).
 */
object TrackAudioProfileCodec {

    fun encodeEqBands(levels: List<Int>): String {
        if (levels.isEmpty() || levels.all { it == 0 }) return ""
        return levels.joinToString(prefix = "[", postfix = "]", separator = ",")
    }

    fun decodeEqBands(raw: String?): List<Int> {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return emptyList()
        val body = trimmed.removePrefix("[").removeSuffix("]").trim()
        if (body.isEmpty()) return emptyList()
        val parsed = body.split(',').mapNotNull { token -> token.trim().toIntOrNull() }
        return if (parsed.isEmpty() || parsed.all { it == 0 }) emptyList() else parsed
    }

    fun computePitchFactor(speed: Float, pitchLocked: Boolean, pitchSemitones: Float): Float {
        val safeSpeed = speed.coerceIn(0.5f, 2.0f)
        val safeSemi = pitchSemitones.coerceIn(-6f, 6f)
        val semiFactor = 2.0.pow(safeSemi.toDouble() / 12.0).toFloat()
        val basePitch = if (pitchLocked) 1f else safeSpeed
        return (basePitch * semiFactor).coerceIn(0.4f, 2.5f)
    }

    fun hasCustomSettings(
        speed: Float,
        pitchSemitones: Float,
        gainDb: Float,
        eqBands: List<Int>,
        presetId: String = ""
    ): Boolean {
        if (abs(speed - 1.0f) >= 0.01f) return true
        if (abs(pitchSemitones) >= 0.1f) return true
        if (abs(gainDb) >= 0.1f) return true
        if (eqBands.any { it != 0 }) return true
        if (presetId.isNotBlank()) return true
        return false
    }

    fun formatSummary(profile: TrackAudioProfileEntity): String {
        val parts = ArrayList<String>(4)
        if (abs(profile.speed - 1.0f) >= 0.01f) {
            parts.add("%.2fx".format(profile.speed))
        }
        if (abs(profile.pitchSemitones) >= 0.1f) {
            parts.add("%+.0f st".format(profile.pitchSemitones))
        }
        if (abs(profile.gainDb) >= 0.1f) {
            parts.add("%+.1f dB".format(profile.gainDb))
        }
        if (decodeEqBands(profile.eqJson).isNotEmpty()) {
            parts.add("Custom EQ")
        }
        return if (parts.isEmpty()) "Default (1.00x)" else parts.joinToString(" · ")
    }
}
