package com.pulse.player.core.flags

import android.content.Context
import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.EnvironmentalReverb
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import com.pulse.player.BuildConfig

/**
 * Runtime capabilities registry.
 *
 * Every settings row and every feature gate consults this object before rendering
 * a control. This ensures no dead buttons and no false capability claims.
 *
 * States:
 * - [CapabilityState.Available]       — supported, enabled, ready to use.
 * - [CapabilityState.NeedsPermission] — supported but requires a runtime permission.
 * - [CapabilityState.NeedsOnlineSwitch] — requires the online features master switch to be ON.
 * - [CapabilityState.Unsupported]     — device/API/driver does not support this feature.
 * - [CapabilityState.Experimental]   — implemented but not production-quality.
 * - [CapabilityState.NotInBuild]      — excluded from this build flavor.
 *
 * Implements SEC-03 and Annex A §5.3.
 */

sealed interface CapabilityState {
    /** Feature is available and can be used immediately. */
    data object Available : CapabilityState

    /** Feature needs a runtime permission before it can be used. */
    data class NeedsPermission(val permission: String, val rationale: String) : CapabilityState

    /** Feature needs the user to turn on the online-features master switch. */
    data object NeedsOnlineSwitch : CapabilityState

    /** Feature is not supported on this device/API level. */
    data class Unsupported(val reason: String) : CapabilityState

    /** Feature exists but is labelled experimental. */
    data class Experimental(val caveats: String) : CapabilityState

    /** Feature is not included in this build flavor. */
    data class NotInBuild(val flavor: String = "offline") : CapabilityState
}

/** Whether a [CapabilityState] means the feature should be shown as usable. */
val CapabilityState.isUsable: Boolean
    get() = this is CapabilityState.Available || this is CapabilityState.Experimental

/** Human-readable explanation for unavailable features. */
val CapabilityState.unavailableReason: String?
    get() = when (this) {
        is CapabilityState.Available          -> null
        is CapabilityState.NeedsPermission    -> "Requires permission: ${rationale}"
        is CapabilityState.NeedsOnlineSwitch  -> "Enable Online features in Settings → Privacy"
        is CapabilityState.Unsupported        -> reason
        is CapabilityState.Experimental       -> "Experimental: $caveats"
        is CapabilityState.NotInBuild         -> "Not available in the $flavor build"
    }

/**
 * Evaluate all runtime capabilities.
 * Call once at app start and update on permission changes.
 */
class Capabilities(ctx: Context) {

    /** Whether the platform AudioEffect subsystem is available. */
    val audioFxAvailable: CapabilityState = runCatching {
        val effects = AudioEffect.queryEffects()
        if (effects.isNullOrEmpty()) CapabilityState.Unsupported("No audio effects supported on this device")
        else CapabilityState.Available
    }.getOrDefault(CapabilityState.Unsupported("Audio effect query failed"))

    /** Equalizer availability (DynamicsProcessing on API 28+ or legacy Equalizer). */
    val equalizerAvailable: CapabilityState = checkAudioFx(
        effectType = AudioEffect.EFFECT_TYPE_EQUALIZER,
        alternateType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) DYNAMICS_PROCESSING_UUID else null,
        label = "Hardware equalizer"
    )

    /** Bass boost availability. */
    val bassBoostAvailable: CapabilityState = checkAudioFx(
        effectType = AudioEffect.EFFECT_TYPE_BASS_BOOST,
        label = "Bass boost"
    )

    /** Virtualizer / surround availability. */
    val virtualizerAvailable: CapabilityState = checkAudioFx(
        effectType = AudioEffect.EFFECT_TYPE_VIRTUALIZER,
        label = "Virtualizer"
    )

    /** Reverb availability. */
    val reverbAvailable: CapabilityState = checkAudioFx(
        effectType = AudioEffect.EFFECT_TYPE_PRESET_REVERB,
        alternateType = AudioEffect.EFFECT_TYPE_ENV_REVERB,
        label = "Reverb"
    )

    /** Loudness enhancer availability. */
    val loudnessEnhancerAvailable: CapabilityState = checkAudioFx(
        effectType = AudioEffect.EFFECT_TYPE_LOUDNESS_ENHANCER,
        label = "Loudness enhancer"
    )

    /** Material You dynamic colors (API 31+). */
    val materialYouAvailable: CapabilityState =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) CapabilityState.Available
        else CapabilityState.Unsupported("Requires Android 12 (API 31) or later")

    /** Waveform seekbar (PCM decode pipeline). */
    val waveformSeekbarAvailable: CapabilityState = CapabilityState.Available

    /**
     * Online features capability.
     * Always returns [CapabilityState.NotInBuild] in the `offline` flavor.
     * Returns [CapabilityState.NeedsOnlineSwitch] in the `full` flavor when the master switch is OFF.
     */
    val onlineFeaturesAvailable: CapabilityState
        get() = if (BuildConfig.NETWORK_FEATURES_INCLUDED) {
            CapabilityState.NeedsOnlineSwitch
        } else {
            CapabilityState.NotInBuild("offline")
        }

    /** Evaluate the online gate for a particular settings snapshot. */
    fun onlineFeaturesState(onlineEnabled: Boolean, offlineOnly: Boolean): CapabilityState = when {
        !BuildConfig.NETWORK_FEATURES_INCLUDED -> CapabilityState.NotInBuild("offline")
        offlineOnly -> CapabilityState.Unsupported("Offline-only mode is enabled")
        !onlineEnabled -> CapabilityState.NeedsOnlineSwitch
        else -> CapabilityState.Available
    }

    /** Crossfade engine — experimental, default OFF. */
    val crossfadeAvailable: CapabilityState =
        CapabilityState.Experimental("Crossfade is experimental and may not work on all devices and codecs")

    /** Tag editing — requires platform write support. */
    val tagEditorAvailable: CapabilityState =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            CapabilityState.NeedsPermission(
                "MediaStore.createWriteRequest",
                "Editing file tags requires permission to modify this audio file"
            )
        } else {
            CapabilityState.NeedsPermission(
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE,
                "Editing file tags requires write access to external storage"
            )
        }

    /** Android Auto — requires automotive dependency and platform. */
    val androidAutoAvailable: CapabilityState =
        CapabilityState.Unsupported("Android Auto integration is not yet implemented")

    /** Google Cast — requires Play Services and full flavor. */
    val castAvailable: CapabilityState = if (BuildConfig.NETWORK_FEATURES_INCLUDED) {
        CapabilityState.Unsupported("Cast integration is not yet implemented")
    } else {
        CapabilityState.NotInBuild("offline")
    }

    private fun checkAudioFx(
        effectType: java.util.UUID,
        alternateType: java.util.UUID? = null,
        label: String
    ): CapabilityState {
        val types = runCatching {
            AudioEffect.queryEffects()?.mapNotNull { it.type }?.toSet()
        }.getOrNull()
        return evaluateAudioFx(types, effectType, alternateType, label)
    }

    companion object {
        // Android standard AudioEffect.EFFECT_TYPE_DYNAMICS_PROCESSING UUID
        internal val DYNAMICS_PROCESSING_UUID: java.util.UUID =
            java.util.UUID.fromString("7261676f-6d75-7369-6364-28e2fd3ac39e")

        fun evaluateAudioFx(
            availableTypes: Set<java.util.UUID>?,
            targetType: java.util.UUID,
            alternateType: java.util.UUID? = null,
            label: String = "Audio effect"
        ): CapabilityState {
            if (availableTypes == null) {
                return CapabilityState.Unsupported("$label query unavailable on this device")
            }
            if (availableTypes.isEmpty()) {
                return CapabilityState.Unsupported("No hardware audio effects reported by audio HAL")
            }
            val supported = targetType in availableTypes || (alternateType != null && alternateType in availableTypes)
            return if (supported) {
                CapabilityState.Available
            } else {
                CapabilityState.Unsupported("$label is not supported by this device's audio HAL")
            }
        }
    }
}
