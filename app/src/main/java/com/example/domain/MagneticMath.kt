package com.example.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import java.util.Locale

object MagneticMath {

    /** 1 Gauss = 100 µT; 1 mG = 0.1 µT */
    const val MICROTESLA_PER_GAUSS = 100f
    const val MILLIGAUSS_PER_MICROTESLA = 10f

    /** Consumer smartphone magnetometers typically saturate around ±2000 µT */
    const val DEFAULT_OVERLOAD_UT = 1850f

    /** Noise floor below which the ECG shows a calm baseline and BPM reads 0 */
    const val NOISE_FLOOR_UT = 1.2f

    /** Compute Euclidean vector magnitude in µT: sqrt(x² + y² + z²). */
    fun magnitude(xUt: Float, yUt: Float, zUt: Float): Float {
        val dx = xUt.toDouble()
        val dy = yUt.toDouble()
        val dz = zUt.toDouble()
        return sqrt(dx * dx + dy * dy + dz * dz).toFloat()
    }

    /** Convert microtesla (µT) to the requested display unit. */
    fun convertFromMicroTesla(valueUt: Float, unit: MagneticUnit): Float = when (unit) {
        MagneticUnit.GAUSS -> valueUt / MICROTESLA_PER_GAUSS
        MagneticUnit.MILLIGAUSS -> valueUt * MILLIGAUSS_PER_MICROTESLA
        MagneticUnit.MICROTESLA -> valueUt
    }

    /** Convert from a display unit back to microtesla (µT). */
    fun convertToMicroTesla(value: Float, unit: MagneticUnit): Float = when (unit) {
        MagneticUnit.GAUSS -> value * MICROTESLA_PER_GAUSS
        MagneticUnit.MILLIGAUSS -> value / MILLIGAUSS_PER_MICROTESLA
        MagneticUnit.MICROTESLA -> value
    }

    /** Format reading with stable decimal precision for non-jittering tabular / 7-segment display. */
    fun formatReading(valueUt: Float, unit: MagneticUnit): String {
        val converted = convertFromMicroTesla(valueUt, unit)
        return when (unit) {
            MagneticUnit.GAUSS -> when {
                abs(converted) >= 100f -> String.format(Locale.US, "%.1f", converted)
                abs(converted) >= 10f -> String.format(Locale.US, "%.2f", converted)
                else -> String.format(Locale.US, "%.3f", converted)
            }
            MagneticUnit.MILLIGAUSS -> when {
                abs(converted) >= 1000f -> String.format(Locale.US, "%.0f", converted)
                else -> String.format(Locale.US, "%.1f", converted)
            }
            MagneticUnit.MICROTESLA -> when {
                abs(converted) >= 1000f -> String.format(Locale.US, "%.0f", converted)
                else -> String.format(Locale.US, "%.1f", converted)
            }
        }
    }

    /**
     * Compute active signal strength in µT.
     * In baseline mode: |magnitude - baseline|.
     * In raw absolute mode: magnitude.
     */
    fun computeSignal(magnitudeUt: Float, baselineUt: Float, rawAbsoluteMode: Boolean): Float {
        return if (rawAbsoluteMode) {
            max(0f, magnitudeUt)
        } else {
            abs(magnitudeUt - baselineUt)
        }
    }

    /**
     * First-order exponential low-pass filter using time constant tau (seconds) and delta time dt (seconds).
     * alpha = dt / (tau + dt). When tau <= 0, returns current directly.
     */
    fun lowPassFilter(
        previous: Float,
        current: Float,
        dtSeconds: Float,
        timeConstantSeconds: Float
    ): Float {
        if (timeConstantSeconds <= 0.0001f || dtSeconds <= 0f) return current
        val alpha = (dtSeconds / (timeConstantSeconds + dtSeconds)).coerceIn(0f, 1f)
        return previous + alpha * (current - previous)
    }

    /** Apply per-axis offset and gain calibration: (raw - offset) * scale. */
    fun applyAxisCalibration(x: Float, y: Float, z: Float, cal: AxisCalibration): Triple<Float, Float, Float> {
        if (!cal.isCalibrated) return Triple(x, y, z)
        return Triple(
            (x - cal.offsetX) * cal.scaleX,
            (y - cal.offsetY) * cal.scaleY,
            (z - cal.offsetZ) * cal.scaleZ
        )
    }

    /**
     * 1-point per-axis calibration: computes offset so that measured matches reference with unit scale.
     * Calibrated = measured - offset = reference  =>  offset = measured - reference.
     */
    fun computeOnePointOffset(measuredUt: Float, referenceUt: Float): Float {
        return measuredUt - referenceUt
    }

    /**
     * 2-point per-axis calibration against two known references (m1 -> r1, m2 -> r2).
     * Returns Pair(offset, scale) such that (raw - offset) * scale reproduces r1 and r2.
     */
    fun computeTwoPointAxisCalibration(
        measured1: Float,
        reference1: Float,
        measured2: Float,
        reference2: Float
    ): Pair<Float, Float> {
        val dm = measured2 - measured1
        if (abs(dm) < 0.001f) {
            return Pair(computeOnePointOffset(measured1, reference1), 1f)
        }
        val scale = ((reference2 - reference1) / dm).coerceIn(0.1f, 10f)
        val offset = measured1 - (reference1 / scale)
        return Pair(offset, scale)
    }

    /**
     * Smooth logarithmic strength normalization in [0f, 1f] so both subtle fields (~2 µT)
     * and intense magnets (~1500 µT) remain expressive on the ECG and LED bar.
     */
    fun mapStrengthToNormalized(
        signalUt: Float,
        sensitivity: SensitivityMultiplier,
        referenceMaxUt: Float = 1200f
    ): Float {
        val effective = max(0f, signalUt) * sensitivity.factor
        if (effective <= 0.05f) return 0f
        val k = 12f
        val num = ln(1.0 + (effective / k).toDouble())
        val den = ln(1.0 + (referenceMaxUt / k).toDouble())
        return (num / den).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Map magnetic signal strength to an ECG heartbeat rate in BPM.
     * Returns 0 BPM when below noise floor; otherwise smoothly rises from 40 BPM to 220 BPM.
     */
    fun mapStrengthToBpm(
        signalUt: Float,
        sensitivity: SensitivityMultiplier
    ): Float {
        val effective = max(0f, signalUt) * sensitivity.factor
        if (effective < NOISE_FLOOR_UT) return 0f
        val norm = mapStrengthToNormalized(signalUt, sensitivity)
        return (40f + norm * 180f).coerceIn(40f, 220f)
    }

    /**
     * Map magnetic signal strength to ECG trace amplitude.
     * Returns 0 near zero field, rises smoothly through 0.15..1.0, and exceeds 1.0 (up to 1.45)
     * for very strong fields so spikes intentionally clip at the monitor rails.
     */
    fun mapStrengthToAmplitude(
        signalUt: Float,
        sensitivity: SensitivityMultiplier,
        overloadUt: Float = DEFAULT_OVERLOAD_UT
    ): Float {
        val effective = max(0f, signalUt) * sensitivity.factor
        if (effective < NOISE_FLOOR_UT) return 0f
        val norm = mapStrengthToNormalized(signalUt, sensitivity)
        val baseAmp = 0.14f + norm * 0.96f
        val overloadBoost = if (signalUt >= overloadUt * 0.75f || effective >= 1100f) 0.35f else 0f
        return (baseAmp + overloadBoost).coerceIn(0f, 1.45f)
    }

    /**
     * Map magnetic field strength to continuous audio tone frequency on a logarithmic pitch scale
     * from 150 Hz (very weak) up to 3000 Hz (very strong).
     */
    fun mapStrengthToPitchHz(
        signalUt: Float,
        sensitivity: SensitivityMultiplier,
        minHz: Float = 150f,
        maxHz: Float = 3000f
    ): Float {
        val norm = mapStrengthToNormalized(signalUt, sensitivity)
        // Exponential frequency mapping over normalized log-strength yields musical perceptual pitch steps
        val ratio = (maxHz / minHz).toDouble()
        return (minHz * Math.pow(ratio, norm.toDouble())).toFloat().coerceIn(minHz, maxHz)
    }

    /**
     * Map magnetic field strength to Geiger tick click rate (clicks per second, 0.5..48 Hz).
     */
    fun mapStrengthToGeigerRateHz(
        signalUt: Float,
        sensitivity: SensitivityMultiplier
    ): Float {
        val effective = max(0f, signalUt) * sensitivity.factor
        if (effective < NOISE_FLOOR_UT) return 0f
        val norm = mapStrengthToNormalized(signalUt, sensitivity)
        return (0.6f + norm * norm * 47.4f).coerceIn(0.6f, 48f)
    }

    /**
     * Classify field severity level considering effective signal, user alarm limit, and hardware sensor limit.
     */
    fun classifyLevel(
        signalUt: Float,
        rawMagnitudeUt: Float,
        sensitivity: SensitivityMultiplier,
        alarmThresholdUt: Float,
        sensorMaxRangeUt: Float = 2000f
    ): FieldLevel {
        val overloadLimit = min(sensorMaxRangeUt * 0.92f, DEFAULT_OVERLOAD_UT)
        if (rawMagnitudeUt >= overloadLimit || signalUt >= overloadLimit) {
            return FieldLevel.OVERLOAD
        }
        val effective = signalUt * sensitivity.factor
        return when {
            signalUt >= alarmThresholdUt || effective >= 600f -> FieldLevel.DANGER
            effective >= 220f -> FieldLevel.HIGH
            effective >= 75f -> FieldLevel.MEDIUM
            effective >= 15f -> FieldLevel.LOW
            else -> FieldLevel.NORMAL
        }
    }

    /**
     * Compute horizontal vector direction in degrees [0, 360) from X and Y field components.
     * 0° = +Y (top of phone), 90° = +X (right of phone).
     */
    fun computeHeadingDegrees(xUt: Float, yUt: Float): Float {
        if (abs(xUt) < 0.01f && abs(yUt) < 0.01f) return 0f
        val rad = atan2(xUt.toDouble(), yUt.toDouble())
        val deg = (rad * 180.0 / PI + 360.0) % 360.0
        return deg.toFloat()
    }

    fun compassCardinal(degrees: Float): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((degrees + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
        return dirs[idx]
    }
}

/** Mutable running statistics tracker since last CLEAR. */
class RunningStats {
    var minUt: Float = 0f
        private set
    var maxUt: Float = 0f
        private set
    var averageUt: Float = 0f
        private set
    var sampleCount: Long = 0L
        private set

    private var sumUt: Double = 0.0

    fun record(valueUt: Float) {
        if (sampleCount == 0L) {
            minUt = valueUt
            maxUt = valueUt
        } else {
            if (valueUt < minUt) minUt = valueUt
            if (valueUt > maxUt) maxUt = valueUt
        }
        sumUt += valueUt.toDouble()
        sampleCount++
        averageUt = (sumUt / sampleCount.toDouble()).toFloat()
    }

    fun clear() {
        minUt = 0f
        maxUt = 0f
        averageUt = 0f
        sampleCount = 0L
        sumUt = 0.0
    }
}
