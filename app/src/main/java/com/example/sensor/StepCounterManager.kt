package com.example.sensor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

sealed interface StepSensorState {
    data object Unavailable : StepSensorState
    data object PermissionRequired : StepSensorState
    data object Listening : StepSensorState
    data class Reading(val cumulativeSinceBoot: Long) : StepSensorState
}

class StepCounterManager(private val context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    val isHardwareSensorAvailable: Boolean
        get() = stepSensor != null

    fun hasActivityPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun observeStepSensor(): Flow<StepSensorState> = callbackFlow {
        val sensor = stepSensor
        val manager = sensorManager
        if (sensor == null || manager == null) {
            trySend(StepSensorState.Unavailable)
            close()
            return@callbackFlow
        }
        if (!hasActivityPermission()) {
            trySend(StepSensorState.PermissionRequired)
            close()
            return@callbackFlow
        }

        trySend(StepSensorState.Listening)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val raw = event?.values?.firstOrNull()?.toLong() ?: return
                trySend(StepSensorState.Reading(raw))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val registered = manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        if (!registered) {
            trySend(StepSensorState.Unavailable)
        }

        awaitClose {
            manager.unregisterListener(listener)
        }
    }
}
