package com.pulse.player.playback

import com.pulse.player.data.settings.ReplayGainMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

data class ReplayGainAdjustment(
    val volumeScale: Float,
    val loudnessBoostMb: Int,
    val appliedDb: Float
)

data class CrossfadeGains(
    val outgoing: Float,
    val incoming: Float
)

object ReplayGainCalculator {
    private val gainNumberRegex = Regex("""([+-]?\d+(?:[.,]\d+)?)""")

    fun parseGainDb(raw: String?): Float? {
        if (raw.isNullOrBlank()) return null
        val match = gainNumberRegex.find(raw) ?: return null
        val normalized = match.groupValues[1].replace(',', '.')
        val value = normalized.toFloatOrNull() ?: return null
        if (value.isNaN() || value.isInfinite()) return null
        return value.coerceIn(-24f, 24f)
    }

    private fun Float.finiteOrZero(): Float = if (isFinite()) this else 0f

    fun compute(
        mode: ReplayGainMode,
        trackGainDb: Float,
        albumGainDb: Float,
        preampDb: Float,
        trackTrimDb: Float = 0f
    ): ReplayGainAdjustment {
        val safeTrackGain = trackGainDb.finiteOrZero()
        val safeAlbumGain = albumGainDb.finiteOrZero()
        val safePreamp = preampDb.finiteOrZero()
        val safeTrim = trackTrimDb.finiteOrZero()
        val baseDb = when (mode) {
            ReplayGainMode.TRACK -> if (safeTrackGain != 0f) safeTrackGain else safeAlbumGain
            ReplayGainMode.ALBUM -> if (safeAlbumGain != 0f) safeAlbumGain else safeTrackGain
            ReplayGainMode.OFF -> 0f
        }
        val effectivePreamp = if (mode == ReplayGainMode.OFF) 0f else safePreamp
        if (baseDb == 0f && effectivePreamp == 0f && safeTrim == 0f) {
            return ReplayGainAdjustment(volumeScale = 1f, loudnessBoostMb = 0, appliedDb = 0f)
        }
        val rawEffective = (baseDb + effectivePreamp + safeTrim).finiteOrZero()
        val effectiveDb = rawEffective.coerceIn(-18f, 6f)
        return if (effectiveDb <= 0f) {
            val rawScale = 10f.pow(effectiveDb / 20f)
            val scale = if (rawScale.isFinite()) rawScale.coerceIn(0.05f, 1f) else 1f
            ReplayGainAdjustment(
                volumeScale = scale,
                loudnessBoostMb = 0,
                appliedDb = effectiveDb
            )
        } else {
            // Positive gain uses hardware LoudnessEnhancer millibels with limiter headroom cap
            val boostMb = (effectiveDb * 100f).roundToInt().coerceIn(0, 600)
            ReplayGainAdjustment(
                volumeScale = 1f,
                loudnessBoostMb = boostMb,
                appliedDb = boostMb / 100f
            )
        }
    }

    fun crossfadeGains(progress: Float, equalPower: Boolean = true): CrossfadeGains {
        val safeProgress = if (progress.isFinite()) progress else 0f
        val t = safeProgress.coerceIn(0f, 1f)
        return if (equalPower) {
            val angle = t * (PI / 2.0)
            val rawOutgoing = cos(angle).toFloat()
            val rawIncoming = sin(angle).toFloat()
            CrossfadeGains(
                outgoing = if (rawOutgoing.isFinite()) rawOutgoing.coerceIn(0f, 1f) else 1f,
                incoming = if (rawIncoming.isFinite()) rawIncoming.coerceIn(0f, 1f) else 0f
            )
        } else {
            CrossfadeGains(
                outgoing = (1f - t).coerceIn(0f, 1f),
                incoming = t.coerceIn(0f, 1f)
            )
        }
    }
}
