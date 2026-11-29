package com.example

import com.example.domain.AcSpectrumAnalyzer
import com.example.domain.AxisCalibration
import com.example.domain.EcgWaveformEngine
import com.example.domain.FieldLevel
import com.example.domain.MagneticMath
import com.example.domain.MagneticUnit
import com.example.domain.RunningStats
import com.example.domain.SensitivityMultiplier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class MagneticMathTest {

    @Test
    fun `magnitude computes 3D Euclidean norm in microtesla`() {
        // 3-4-12 => sqrt(9 + 16 + 144) = 13
        assertEquals(13f, MagneticMath.magnitude(3f, -4f, 12f), 0.001f)
        assertEquals(0f, MagneticMath.magnitude(0f, 0f, 0f), 0.001f)
    }

    @Test
    fun `unit conversions satisfy 1 Gauss = 100 uT and 1 mG = 0_1 uT`() {
        assertEquals(1.0f, MagneticMath.convertFromMicroTesla(100f, MagneticUnit.GAUSS), 0.0001f)
        assertEquals(1000.0f, MagneticMath.convertFromMicroTesla(100f, MagneticUnit.MILLIGAUSS), 0.001f)
        assertEquals(100.0f, MagneticMath.convertFromMicroTesla(100f, MagneticUnit.MICROTESLA), 0.0001f)

        // Reverse conversion
        assertEquals(100f, MagneticMath.convertToMicroTesla(1f, MagneticUnit.GAUSS), 0.0001f)
        assertEquals(0.1f, MagneticMath.convertToMicroTesla(1f, MagneticUnit.MILLIGAUSS), 0.0001f)
    }

    @Test
    fun `baseline subtraction and raw absolute mode work correctly`() {
        // Earth baseline ~48 uT, measured 73 uT -> signal = 25 uT
        assertEquals(25f, MagneticMath.computeSignal(73f, 48f, rawAbsoluteMode = false), 0.001f)
        // Below baseline still produces positive absolute delta
        assertEquals(18f, MagneticMath.computeSignal(30f, 48f, rawAbsoluteMode = false), 0.001f)
        // Raw absolute mode returns full magnitude
        assertEquals(73f, MagneticMath.computeSignal(73f, 48f, rawAbsoluteMode = true), 0.001f)
    }

    @Test
    fun `low-pass smoothing respects time constant tau`() {
        // tau = 0 passes current directly
        assertEquals(100f, MagneticMath.lowPassFilter(0f, 100f, dtSeconds = 0.05f, timeConstantSeconds = 0f), 0.001f)
        // tau = dt => alpha = 0.5
        assertEquals(50f, MagneticMath.lowPassFilter(0f, 100f, dtSeconds = 0.1f, timeConstantSeconds = 0.1f), 0.001f)
        // Larger tau smooths more strongly
        val fast = MagneticMath.lowPassFilter(0f, 100f, dtSeconds = 0.05f, timeConstantSeconds = 0.05f)
        val slow = MagneticMath.lowPassFilter(0f, 100f, dtSeconds = 0.05f, timeConstantSeconds = 0.50f)
        assertTrue(slow < fast)
    }

    @Test
    fun `running stats tracks min max average and resets cleanly on clear`() {
        val stats = RunningStats()
        stats.record(10f)
        stats.record(50f)
        stats.record(30f)
        assertEquals(10f, stats.minUt, 0.001f)
        assertEquals(50f, stats.maxUt, 0.001f)
        assertEquals(30f, stats.averageUt, 0.001f)
        assertEquals(3L, stats.sampleCount)

        stats.clear()
        assertEquals(0L, stats.sampleCount)
        assertEquals(0f, stats.minUt, 0.001f)
        assertEquals(0f, stats.maxUt, 0.001f)
    }

    @Test
    fun `level classification transitions smoothly from NORMAL to OVERLOAD`() {
        assertEquals(
            FieldLevel.NORMAL,
            MagneticMath.classifyLevel(5f, 50f, SensitivityMultiplier.X1, alarmThresholdUt = 400f)
        )
        assertEquals(
            FieldLevel.LOW,
            MagneticMath.classifyLevel(25f, 70f, SensitivityMultiplier.X1, alarmThresholdUt = 400f)
        )
        assertEquals(
            FieldLevel.MEDIUM,
            MagneticMath.classifyLevel(100f, 145f, SensitivityMultiplier.X1, alarmThresholdUt = 400f)
        )
        assertEquals(
            FieldLevel.HIGH,
            MagneticMath.classifyLevel(280f, 320f, SensitivityMultiplier.X1, alarmThresholdUt = 400f)
        )
        assertEquals(
            FieldLevel.DANGER,
            MagneticMath.classifyLevel(450f, 490f, SensitivityMultiplier.X1, alarmThresholdUt = 400f)
        )
        assertEquals(
            FieldLevel.OVERLOAD,
            MagneticMath.classifyLevel(1900f, 1950f, SensitivityMultiplier.X1, alarmThresholdUt = 400f)
        )
    }

    @Test
    fun `strength to BPM, amplitude, and pitch mapping rises monotonically on log curve`() {
        // Near-zero signal yields 0 BPM and 0 amplitude
        assertEquals(0f, MagneticMath.mapStrengthToBpm(0.2f, SensitivityMultiplier.X1), 0.001f)
        assertEquals(0f, MagneticMath.mapStrengthToAmplitude(0.2f, SensitivityMultiplier.X1), 0.001f)

        val bpmWeak = MagneticMath.mapStrengthToBpm(5f, SensitivityMultiplier.X1)
        val bpmMed = MagneticMath.mapStrengthToBpm(80f, SensitivityMultiplier.X1)
        val bpmStrong = MagneticMath.mapStrengthToBpm(1000f, SensitivityMultiplier.X1)

        assertTrue(bpmWeak in 40f..90f)
        assertTrue(bpmMed > bpmWeak)
        assertTrue(bpmStrong > bpmMed && bpmStrong <= 220f)

        val ampWeak = MagneticMath.mapStrengthToAmplitude(5f, SensitivityMultiplier.X1)
        val ampStrong = MagneticMath.mapStrengthToAmplitude(1500f, SensitivityMultiplier.X1)
        assertTrue(ampWeak in 0.14f..0.6f)
        assertTrue(ampStrong > 1.0f) // clips near overload

        val pitchWeak = MagneticMath.mapStrengthToPitchHz(5f, SensitivityMultiplier.X1)
        val pitchStrong = MagneticMath.mapStrengthToPitchHz(1200f, SensitivityMultiplier.X1)
        assertTrue(pitchWeak in 150f..600f)
        assertTrue(pitchStrong in 2000f..3000f)
        assertTrue(pitchStrong > pitchWeak)
    }

    @Test
    fun `sensitivity multiplier scales effective signal response`() {
        val bpmX1 = MagneticMath.mapStrengthToBpm(10f, SensitivityMultiplier.X1)
        val bpmX10 = MagneticMath.mapStrengthToBpm(10f, SensitivityMultiplier.X10)
        assertTrue(bpmX10 > bpmX1)
    }

    @Test
    fun `one-point and two-point calibration reproduce reference points`() {
        val off = MagneticMath.computeOnePointOffset(measuredUt = 14.5f, referenceUt = 0f)
        val (cx, _, _) = MagneticMath.applyAxisCalibration(
            14.5f, 0f, 0f,
            AxisCalibration(offsetX = off, isCalibrated = true)
        )
        assertEquals(0f, cx, 0.001f)

        val (offset2, scale2) = MagneticMath.computeTwoPointAxisCalibration(
            measured1 = 10f, reference1 = 0f,
            measured2 = 60f, reference2 = 100f
        )
        val cal = AxisCalibration(offsetX = offset2, scaleX = scale2, isCalibrated = true)
        assertEquals(0f, MagneticMath.applyAxisCalibration(10f, 0f, 0f, cal).first, 0.01f)
        assertEquals(100f, MagneticMath.applyAxisCalibration(60f, 0f, 0f, cal).first, 0.01f)
    }

    @Test
    fun `ECG waveform engine triggers R-peak callbacks under field and stays calm at zero`() {
        val engine = EcgWaveformEngine()
        var rPeaks = 0
        // Simulate 1.5 seconds of 0 uT -> zero R-peaks
        repeat(90) {
            engine.step(1f / 60f, 0f, SensitivityMultiplier.X1, isOverload = false) { rPeaks++ }
        }
        assertEquals(0, rPeaks)

        // Simulate 2 seconds of moderate field -> at least 2 R-peaks
        repeat(120) {
            engine.step(1f / 60f, 120f, SensitivityMultiplier.X1, isOverload = false) { rPeaks++ }
        }
        assertTrue("Expected >= 2 R-peaks in 2 seconds, got $rPeaks", rPeaks >= 2)
    }

    @Test
    fun `AC spectrum analyzer detects synthetic 50 Hz sine wave`() {
        val analyzer = AcSpectrumAnalyzer(windowSize = 128)
        val fs = 200.0 // 200 Hz sampling rate -> Nyquist 100 Hz
        val dtNanos = (1_000_000_000.0 / fs).toLong()
        for (i in 0 until 128) {
            val t = i / fs
            val x = (45.0 + 20.0 * sin(2.0 * PI * 50.0 * t)).toFloat()
            analyzer.addSample(x, 0f, 0f, i * dtNanos)
        }
        val res = analyzer.analyze()
        assertEquals(14.14f, res.rmsXUt, 1.0f) // RMS of 20 * sin = 20 / sqrt(2) ~= 14.14
        assertEquals(50f, res.dominantFreqHz, 3.5f)
        assertTrue(res.mainsHumDetected)
    }
}
