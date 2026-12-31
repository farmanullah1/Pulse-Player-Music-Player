package com.pulse.player.playback

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.pulse.player.data.settings.ShakeSensitivity
import kotlin.math.sqrt

/**
 * Pure accelerometer shake detector with a low-pass gravity filter and cooldown debounce.
 */
class ShakeDetectorMath(
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS,
    private val alpha: Float = DEFAULT_ALPHA
) {
    private var gravityX = 0f
    private var gravityY = 0f
    private var gravityZ = 0f
    private var initialized = false
    private var lastTriggerMs = -cooldownMs

    fun reset() {
        gravityX = 0f
        gravityY = 0f
        gravityZ = 0f
        initialized = false
        lastTriggerMs = -cooldownMs
    }

    fun onSample(
        x: Float,
        y: Float,
        z: Float,
        timestampMs: Long,
        sensitivity: ShakeSensitivity
    ): Boolean {
        if (sensitivity == ShakeSensitivity.OFF) return false
        if (!initialized) {
            gravityX = x
            gravityY = y
            gravityZ = z
            initialized = true
            return false
        }

        gravityX = alpha * gravityX + (1f - alpha) * x
        gravityY = alpha * gravityY + (1f - alpha) * y
        gravityZ = alpha * gravityZ + (1f - alpha) * z

        val linearX = x - gravityX
        val linearY = y - gravityY
        val linearZ = z - gravityZ

        val gForce = sqrt(linearX * linearX + linearY * linearY + linearZ * linearZ) / EARTH_GRAVITY
        if (gForce < sensitivity.thresholdG) return false
        if (timestampMs - lastTriggerMs < cooldownMs) return false

        lastTriggerMs = timestampMs
        return true
    }

    companion object {
        const val EARTH_GRAVITY = 9.80665f
        const val DEFAULT_COOLDOWN_MS = 1200L
        const val DEFAULT_ALPHA = 0.8f
    }
}

/**
 * Foreground-only SensorManager listener that triggers shake-to-shuffle when enabled.
 */
class ShakeShuffleController(
    context: Context,
    private val onShake: () -> Unit
) : SensorEventListener {
    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val math = ShakeDetectorMath()
    private var sensitivity: ShakeSensitivity = ShakeSensitivity.OFF
    private var registered = false

    val isSensorAvailable: Boolean get() = accelerometer != null

    fun setSensitivity(newSensitivity: ShakeSensitivity, isForeground: Boolean) {
        sensitivity = newSensitivity
        updateRegistration(isForeground)
    }

    fun updateRegistration(isForeground: Boolean) {
        val shouldListen = isForeground && sensitivity != ShakeSensitivity.OFF && accelerometer != null
        if (shouldListen && !registered) {
            math.reset()
            registered = sensorManager?.registerListener(
                this,
                accelerometer,
                SensorManager.SENSOR_DELAY_UI
            ) == true
        } else if (!shouldListen && registered) {
            sensorManager?.unregisterListener(this)
            registered = false
        }
    }

    fun release() {
        if (registered) {
            sensorManager?.unregisterListener(this)
            registered = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val triggered = math.onSample(
            x = event.values[0],
            y = event.values[1],
            z = event.values[2],
            timestampMs = System.currentTimeMillis(),
            sensitivity = sensitivity
        )
        if (triggered) {
            onShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
