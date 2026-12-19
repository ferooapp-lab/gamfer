package com.example.steps

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StepDeltaUpdate(
    val dateKey: String,
    val minuteKey: String,
    val minuteStartMillis: Long,
    val addedSteps: Long,
    val sensorType: String,
    val updatedAtMillis: Long
)

enum class StepSensorKind(val code: String, val label: String) {
    STEP_COUNTER("STEP_COUNTER", "Donanım Adım Sayacı"),
    STEP_DETECTOR("STEP_DETECTOR", "Adım Algılayıcı"),
    NONE("NONE", "Sensör Yok")
}

class StepCounterTracker(private val context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val availableSensorKind: StepSensorKind
        get() = when {
            sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null -> StepSensorKind.STEP_COUNTER
            sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) != null -> StepSensorKind.STEP_DETECTOR
            else -> StepSensorKind.NONE
        }

    fun hasActivityRecognitionPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isHardwareSensorAvailable(): Boolean = availableSensorKind != StepSensorKind.NONE

    fun startForegroundUpdates(
        onStepUpdate: (StepDeltaUpdate) -> Unit
    ): () -> Unit {
        val manager = sensorManager ?: return {}
        if (!hasActivityRecognitionPermission()) return {}

        val kind = availableSensorKind
        val sensor = when (kind) {
            StepSensorKind.STEP_COUNTER -> manager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
            StepSensorKind.STEP_DETECTOR -> manager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
            StepSensorKind.NONE -> null
        } ?: return {}

        var pendingSteps = 0L
        var lastEmitTime = 0L
        var lastMinuteKey = ""

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val e = event ?: return
                val now = System.currentTimeMillis()
                val dateKey = todayDateKey(now)
                val minuteKey = minuteKeyOf(now)
                val minuteStart = (now / 60_000L) * 60_000L

                val delta = when (kind) {
                    StepSensorKind.STEP_COUNTER -> {
                        val rawTotal = e.values.firstOrNull()?.toLong() ?: return
                        val prevTotal = prefs.getLong(KEY_LAST_COUNTER_VALUE, -1L)
                        prefs.edit().putLong(KEY_LAST_COUNTER_VALUE, rawTotal).apply()
                        when {
                            prevTotal < 0L -> 0L // Initial baseline registration
                            rawTotal < prevTotal -> rawTotal // Device rebooted
                            else -> rawTotal - prevTotal
                        }
                    }
                    StepSensorKind.STEP_DETECTOR -> {
                        if ((e.values.firstOrNull() ?: 0f) >= 1f) 1L else 0L
                    }
                    StepSensorKind.NONE -> 0L
                }

                // If minute rolled over while steps were pending, flush previous minute first
                if (pendingSteps > 0L && lastMinuteKey.isNotEmpty() && lastMinuteKey != minuteKey) {
                    val prevNow = (lastEmitTime.takeIf { it > 0L } ?: (now - 1000L))
                    val prevMinuteStart = (prevNow / 60_000L) * 60_000L
                    onStepUpdate(
                        StepDeltaUpdate(
                            dateKey = todayDateKey(prevNow),
                            minuteKey = lastMinuteKey,
                            minuteStartMillis = prevMinuteStart,
                            addedSteps = pendingSteps,
                            sensorType = kind.code,
                            updatedAtMillis = prevNow
                        )
                    )
                    pendingSteps = 0L
                }

                pendingSteps += delta
                lastMinuteKey = minuteKey

                // Emit live every ~1.5s when moving, or immediately on first reading/baseline
                val shouldEmit = lastEmitTime == 0L || (pendingSteps > 0L && (now - lastEmitTime) >= 1_500L)
                if (shouldEmit && (pendingSteps > 0L || lastEmitTime == 0L)) {
                    val toEmit = pendingSteps
                    pendingSteps = 0L
                    lastEmitTime = now
                    onStepUpdate(
                        StepDeltaUpdate(
                            dateKey = dateKey,
                            minuteKey = minuteKey,
                            minuteStartMillis = minuteStart,
                            addedSteps = toEmit,
                            sensorType = kind.code,
                            updatedAtMillis = now
                        )
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val registered = runCatching {
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }.getOrDefault(false)

        if (!registered) return {}

        return {
            if (pendingSteps > 0L) {
                val now = System.currentTimeMillis()
                onStepUpdate(
                    StepDeltaUpdate(
                        dateKey = todayDateKey(now),
                        minuteKey = minuteKeyOf(now),
                        minuteStartMillis = (now / 60_000L) * 60_000L,
                        addedSteps = pendingSteps,
                        sensorType = kind.code,
                        updatedAtMillis = now
                    )
                )
                pendingSteps = 0L
            }
            runCatching { manager.unregisterListener(listener) }
        }
    }

    fun resetBaseline() {
        prefs.edit().remove(KEY_LAST_COUNTER_VALUE).apply()
    }

    companion object {
        private const val PREFS_NAME = "gamfer_step_tracker"
        private const val KEY_LAST_COUNTER_VALUE = "last_counter_value"

        fun todayDateKey(timeMillis: Long = System.currentTimeMillis()): String {
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timeMillis))
        }

        fun minuteKeyOf(timeMillis: Long = System.currentTimeMillis()): String {
            return SimpleDateFormat("HH:mm", Locale.US).format(Date(timeMillis))
        }
    }
}
