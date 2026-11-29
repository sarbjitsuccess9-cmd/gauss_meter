package com.example.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.domain.SensorAccuracyState
import com.example.domain.SensorHardwareInfo

data class RawMagneticSample(
    val xUt: Float,
    val yUt: Float,
    val zUt: Float,
    val timestampNanos: Long,
    val accuracy: SensorAccuracyState,
    val isUncalibrated: Boolean
)

class MagneticSensorManager(
    context: Context,
    private val onSample: (RawMagneticSample) -> Unit,
    private val onAccuracyChange: (SensorAccuracyState) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val calibratedSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val uncalibratedSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED)

    private var activeSensor: Sensor? = null
    private var isRegistered = false
    private var lastAccuracy = SensorAccuracyState.MEDIUM

    val hardwareInfo: SensorHardwareInfo = SensorHardwareInfo(
        hasMagnetometer = calibratedSensor != null || uncalibratedSensor != null,
        hasUncalibratedMagnetometer = uncalibratedSensor != null,
        sensorName = calibratedSensor?.name ?: uncalibratedSensor?.name ?: "Unavailable",
        sensorVendor = calibratedSensor?.vendor ?: uncalibratedSensor?.vendor ?: "N/A",
        maxRangeUt = (calibratedSensor?.maximumRange ?: uncalibratedSensor?.maximumRange ?: 2000f)
            .coerceAtLeast(100f),
        resolutionUt = calibratedSensor?.resolution ?: uncalibratedSensor?.resolution ?: 0.1f
    )

    fun start(useUncalibrated: Boolean, highRateAcMode: Boolean, samplingPeriodUs: Int = 20_000) {
        stop()
        val chosen = if (useUncalibrated && uncalibratedSensor != null) {
            uncalibratedSensor
        } else {
            calibratedSensor ?: uncalibratedSensor
        }

        if (chosen == null) {
            onAccuracyChange(SensorAccuracyState.NO_SENSOR)
            return
        }

        activeSensor = chosen
        val delay = if (highRateAcMode) {
            SensorManager.SENSOR_DELAY_FASTEST
        } else {
            samplingPeriodUs.coerceIn(5_000, 200_000)
        }

        val ok = runCatching {
            sensorManager.registerListener(this, chosen, delay)
        }.getOrDefault(false)

        if (!ok && highRateAcMode) {
            // Fallback to SENSOR_DELAY_GAME if device restricts fastest sampling rate
            isRegistered = runCatching {
                sensorManager.registerListener(this, chosen, SensorManager.SENSOR_DELAY_GAME)
            }.getOrDefault(false)
        } else {
            isRegistered = ok
        }
    }

    fun stop() {
        if (isRegistered) {
            runCatching { sensorManager.unregisterListener(this) }
            isRegistered = false
        }
        activeSensor = null
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.values.size < 3) return
        val isUncal = event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED
        val acc = mapAccuracy(event.accuracy)
        lastAccuracy = acc
        onSample(
            RawMagneticSample(
                xUt = event.values[0],
                yUt = event.values[1],
                zUt = event.values[2],
                timestampNanos = event.timestamp,
                accuracy = acc,
                isUncalibrated = isUncal
            )
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        val mapped = mapAccuracy(accuracy)
        lastAccuracy = mapped
        onAccuracyChange(mapped)
    }

    private fun mapAccuracy(androidAccuracy: Int): SensorAccuracyState = when (androidAccuracy) {
        SensorManager.SENSOR_STATUS_UNRELIABLE -> SensorAccuracyState.UNRELIABLE
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> SensorAccuracyState.LOW
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> SensorAccuracyState.MEDIUM
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> SensorAccuracyState.HIGH
        else -> SensorAccuracyState.UNRELIABLE
    }
}
