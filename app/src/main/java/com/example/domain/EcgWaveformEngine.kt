package com.example.domain

import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesizes a realistic medical-grade PQRST ECG waveform driven by magnetic field strength.
 *
 * - Near-zero field: flat baseline with tiny subtle sensor noise.
 * - Weak field: small, slow beats (~40–65 BPM).
 * - Strong field: tall, rapid beats up to 220 BPM.
 * - Very strong / overload: tall, rapid, jagged high-energy spikes clipping at ±1.0.
 */
class EcgWaveformEngine(
    private val bufferSize: Int = 240,
    private val random: Random = Random(42)
) {
    private val buffer = FloatArray(bufferSize)
    private var writeIndex = 0
    private var beatPhase = 0f
    private var rPeakTriggeredInCycle = false
    private var timeAccum = 0f

    /**
     * Evaluate normalized PQRST morphology for beat phase in [0f, 1f).
     * Returns value roughly in [-0.30f, +1.0f] before amplitude scaling.
     */
    fun evaluatePqrst(phase: Float, jaggedIntensity: Float = 0f): Float {
        val p = phase - phase.toInt().toFloat()
        // Summed Gaussian P, Q, R, S, T waves
        val pWave = 0.13f * gaussian(p, center = 0.16f, width = 0.032f)
        val qWave = -0.14f * gaussian(p, center = 0.275f, width = 0.011f)
        val rWave = 1.00f * gaussian(p, center = 0.315f, width = 0.014f)
        val sWave = -0.26f * gaussian(p, center = 0.355f, width = 0.013f)
        val tWave = 0.24f * gaussian(p, center = 0.56f, width = 0.055f)

        var value = pWave + qWave + rWave + sWave + tWave

        // Add sharp jagged harmonic spikes when approaching very strong / overload fields
        if (jaggedIntensity > 0.01f) {
            val harmonic = (
                sin(p * 68f) * 0.28f +
                    sin(p * 143f) * 0.22f
                ) * jaggedIntensity
            value += harmonic
        }
        return value
    }

    /**
     * Advance the ECG engine by dtSeconds (typically 1/60s), write one sweep point,
     * and invoke [onRPeak] whenever the R-peak crest crosses phase 0.315.
     */
    fun step(
        dtSeconds: Float,
        signalUt: Float,
        sensitivity: SensitivityMultiplier,
        isOverload: Boolean,
        reduceMotion: Boolean = false,
        onRPeak: () -> Unit = {}
    ): EcgFrameSnapshot {
        val dt = dtSeconds.coerceIn(0.001f, 0.1f)
        timeAccum += dt

        val bpm = MagneticMath.mapStrengthToBpm(signalUt, sensitivity)
        val amplitude = MagneticMath.mapStrengthToAmplitude(signalUt, sensitivity)
        val norm = MagneticMath.mapStrengthToNormalized(signalUt, sensitivity)

        val tinyNoise = if (reduceMotion) 0f else (random.nextFloat() - 0.5f) * 0.025f

        val sampleValue: Float = if (bpm <= 0f || amplitude <= 0.01f) {
            beatPhase = 0f
            rPeakTriggeredInCycle = false
            tinyNoise
        } else {
            val beatsPerSecond = bpm / 60f
            val previousPhase = beatPhase
            beatPhase += beatsPerSecond * dt
            if (beatPhase >= 1f) {
                beatPhase -= 1f
                rPeakTriggeredInCycle = false
            }

            // Fire R-peak callback right as phase crosses 0.315
            if (!rPeakTriggeredInCycle && (beatPhase >= 0.315f || (previousPhase < 0.315f && beatPhase < previousPhase))) {
                rPeakTriggeredInCycle = true
                onRPeak()
            }

            val jagged = when {
                isOverload -> 1.0f
                norm > 0.78f -> ((norm - 0.78f) / 0.22f).coerceIn(0f, 1f)
                else -> 0f
            }

            val raw = evaluatePqrst(beatPhase, jaggedIntensity = jagged) * amplitude
            val highFieldJitter = if (jagged > 0f && !reduceMotion) {
                (random.nextFloat() - 0.5f) * 0.24f * jagged
            } else {
                0f
            }
            (raw + tinyNoise + highFieldJitter).coerceIn(-1.05f, 1.05f)
        }

        buffer[writeIndex] = sampleValue
        writeIndex = (writeIndex + 1) % bufferSize

        return EcgFrameSnapshot(
            samples = buffer.copyOf(),
            writeIndex = writeIndex,
            bpm = bpm,
            amplitude = amplitude,
            isOverload = isOverload
        )
    }

    fun reset() {
        buffer.fill(0f)
        writeIndex = 0
        beatPhase = 0f
        rPeakTriggeredInCycle = false
    }

    private fun gaussian(x: Float, center: Float, width: Float): Float {
        val d = (x - center) / width
        return exp((-0.5f * d * d).toDouble()).toFloat()
    }
}
