package com.pulse.player.data.settings

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

@Immutable
data class DeviceAudioProfile(
    val deviceKey: String,
    val deviceName: String,
    val channelBalance: Float = 0f,
    val monoMode: Boolean = false,
    val limiterEnabled: Boolean = true,
    val bassStrength: Int = 0,
    val virtualizerStrength: Int = 0,
    val reverbIndex: Int = 0,
    val autoApply: Boolean = true
)

object DeviceAudioProfileStore {
    private const val PREFS = "pulse_device_audio_profiles"
    private const val KEY_MAP = "profiles_v1"

    private var loaded = false
    private val _profiles = MutableStateFlow<Map<String, DeviceAudioProfile>>(emptyMap())
    val profiles: StateFlow<Map<String, DeviceAudioProfile>> = _profiles.asStateFlow()

    fun ensureLoaded(ctx: Context) {
        if (loaded) return
        loaded = true
        val raw = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MAP, null) ?: return
        runCatching {
            val root = JSONObject(raw)
            val map = LinkedHashMap<String, DeviceAudioProfile>()
            root.keys().forEach { key ->
                val obj = root.optJSONObject(key) ?: return@forEach
                map[key] = DeviceAudioProfile(
                    deviceKey = key,
                    deviceName = obj.optString("deviceName").ifBlank { key },
                    channelBalance = obj.optDouble("channelBalance", 0.0).toFloat().coerceIn(-1f, 1f),
                    monoMode = obj.optBoolean("monoMode", false),
                    limiterEnabled = obj.optBoolean("limiterEnabled", true),
                    bassStrength = obj.optInt("bassStrength", 0).coerceIn(0, 1000),
                    virtualizerStrength = obj.optInt("virtualizerStrength", 0).coerceIn(0, 1000),
                    reverbIndex = obj.optInt("reverbIndex", 0).coerceIn(0, 6),
                    autoApply = obj.optBoolean("autoApply", true)
                )
            }
            _profiles.value = map
        }
    }

    fun save(ctx: Context, profile: DeviceAudioProfile) {
        ensureLoaded(ctx)
        val next = _profiles.value.toMutableMap()
        next[profile.deviceKey] = profile
        _profiles.value = next
        persist(ctx, next)
    }

    fun delete(ctx: Context, deviceKey: String) {
        ensureLoaded(ctx)
        val next = _profiles.value.toMutableMap()
        next.remove(deviceKey)
        _profiles.value = next
        persist(ctx, next)
    }

    fun formatBalanceLabel(balance: Float): String {
        val pct = kotlin.math.abs((balance * 100f).toInt())
        return when {
            pct < 3 -> "Center"
            balance < 0f -> "L $pct%"
            else -> "R $pct%"
        }
    }

    private fun persist(ctx: Context, map: Map<String, DeviceAudioProfile>) {
        val root = JSONObject()
        map.forEach { (key, p) ->
            root.put(
                key,
                JSONObject().apply {
                    put("deviceName", p.deviceName)
                    put("channelBalance", p.channelBalance.toDouble())
                    put("monoMode", p.monoMode)
                    put("limiterEnabled", p.limiterEnabled)
                    put("bassStrength", p.bassStrength)
                    put("virtualizerStrength", p.virtualizerStrength)
                    put("reverbIndex", p.reverbIndex)
                    put("autoApply", p.autoApply)
                }
            )
        }
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_MAP, root.toString()).apply()
    }
}
