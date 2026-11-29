package com.example.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Computes per-axis AC RMS and a Hanning-windowed radix-2 FFT over a sliding sampling window
 * to indicate alternating fields such as 50/60 Hz mains hum (subject to hardware sample rate).
 *
 * FOR INDICATION ONLY.
 */
class AcSpectrumAnalyzer(
    private val windowSize: Int = 128
) {
    private val xRing = FloatArray(windowSize)
    private val yRing = FloatArray(windowSize)
    private val zRing = FloatArray(windowSize)
    private val timeNanosRing = LongArray(windowSize)
    private var cursor = 0
    private var count = 0

    fun addSample(xUt: Float, yUt: Float, zUt: Float, timestampNanos: Long) {
        xRing[cursor] = xUt
        yRing[cursor] = yUt
        zRing[cursor] = zUt
        timeNanosRing[cursor] = timestampNanos
        cursor = (cursor + 1) % windowSize
        if (count < windowSize) count++
    }

    fun clear() {
        cursor = 0
        count = 0
    }

    fun analyze(): AcAnalysisSnapshot {
        if (count < 16) {
            return AcAnalysisSnapshot()
        }

        // Extract ordered window
        val n = if (count >= windowSize) windowSize else highestPowerOfTwo(count)
        val xs = FloatArray(n)
        val ys = FloatArray(n)
        val zs = FloatArray(n)
        val ts = LongArray(n)

        val start = (cursor - n + windowSize) % windowSize
        for (i in 0 until n) {
            val idx = (start + i) % windowSize
            xs[i] = xRing[idx]
            ys[i] = yRing[idx]
            zs[i] = zRing[idx]
            ts[i] = timeNanosRing[idx]
        }

        val elapsedSec = ((ts[n - 1] - ts[0]).coerceAtLeast(1L)) / 1_000_000_000.0
        val sampleRateHz = ((n - 1) / elapsedSec).toFloat().coerceIn(1f, 2000f)
        val nyquistHz = sampleRateHz / 2f

        val rmsX = computeAcRms(xs)
        val rmsY = computeAcRms(ys)
        val rmsZ = computeAcRms(zs)
        val rmsTotal = sqrt((rmsX * rmsX + rmsY * rmsY + rmsZ * rmsZ).toDouble()).toFloat()

        // Build DC-removed combined AC signal for FFT magnitude spectrum
        val meanX = xs.average().toFloat()
        val meanY = ys.average().toFloat()
        val meanZ = zs.average().toFloat()

        // Use the axis with the largest AC variance for cleanest frequency peak estimation
        val dominantAxis = when {
            rmsX >= rmsY && rmsX >= rmsZ -> DoubleArray(n) { (xs[it] - meanX).toDouble() }
            rmsY >= rmsX && rmsY >= rmsZ -> DoubleArray(n) { (ys[it] - meanY).toDouble() }
            else -> DoubleArray(n) { (zs[it] - meanZ).toDouble() }
        }

        // Apply Hanning window to reduce spectral leakage
        val real = DoubleArray(n)
        val imag = DoubleArray(n)
        for (i in 0 until n) {
            val w = 0.5 * (1.0 - cos(2.0 * PI * i / (n - 1)))
            real[i] = dominantAxis[i] * w
        }

        fftRadix2(real, imag)

        val half = n / 2
        val rawMagnitudes = FloatArray(half)
        var maxMag = 0.0001f
        var peakBin = 0
        for (k in 1 until half) {
            val mag = (sqrt(real[k] * real[k] + imag[k] * imag[k]) * 2.0 / n).toFloat()
            rawMagnitudes[k] = mag
            if (mag > maxMag) {
                maxMag = mag
                peakBin = k
            }
        }

        val dominantFreqHz = if (rmsTotal < 0.25f) {
            0f
        } else {
            peakBin * sampleRateHz / n
        }

        // Normalize into 32 display bins
        val displayBinCount = 32
        val normalizedBins = MutableList(displayBinCount) { 0f }
        for (b in 0 until displayBinCount) {
            val srcStart = (b * half) / displayBinCount
            val srcEnd = (((b + 1) * half) / displayBinCount).coerceAtLeast(srcStart + 1).coerceAtMost(half)
            var peak = 0f
            for (k in srcStart until srcEnd) {
                if (rawMagnitudes[k] > peak) peak = rawMagnitudes[k]
            }
            normalizedBins[b] = if (rmsTotal < 0.15f) 0f else (peak / maxMag).coerceIn(0f, 1f)
        }

        val mainsHum = nyquistHz >= 50f &&
            rmsTotal >= 1.5f &&
            (dominantFreqHz in 46f..54f || dominantFreqHz in 56f..64f)

        return AcAnalysisSnapshot(
            rmsXUt = rmsX,
            rmsYUt = rmsY,
            rmsZUt = rmsZ,
            rmsTotalUt = rmsTotal,
            dominantFreqHz = dominantFreqHz,
            sampleRateHz = sampleRateHz,
            nyquistHz = nyquistHz,
            mainsHumDetected = mainsHum,
            spectrumBins = normalizedBins
        )
    }

    companion object {
        fun computeAcRms(values: FloatArray): Float {
            if (values.isEmpty()) return 0f
            var mean = 0.0
            for (v in values) mean += v
            mean /= values.size
            var sumSq = 0.0
            for (v in values) {
                val d = v - mean
                sumSq += d * d
            }
            return sqrt(sumSq / values.size).toFloat()
        }

        fun fftRadix2(real: DoubleArray, imag: DoubleArray) {
            val n = real.size
            if (n <= 1) return

            // Bit-reversal permutation
            var j = 0
            for (i in 1 until n) {
                var bit = n shr 1
                while (j and bit != 0) {
                    j = j xor bit
                    bit = bit shr 1
                }
                j = j xor bit
                if (i < j) {
                    val tr = real[i]; real[i] = real[j]; real[j] = tr
                    val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
                }
            }

            // Cooley-Tukey butterflies
            var len = 2
            while (len <= n) {
                val angle = -2.0 * PI / len
                val wLenR = cos(angle)
                val wLenI = sin(angle)
                var i = 0
                while (i < n) {
                    var wR = 1.0
                    var wI = 0.0
                    for (k in 0 until len / 2) {
                        val uR = real[i + k]
                        val uI = imag[i + k]
                        val vR = real[i + k + len / 2] * wR - imag[i + k + len / 2] * wI
                        val vI = real[i + k + len / 2] * wR + imag[i + k + len / 2] * wI
                        real[i + k] = uR + vR
                        imag[i + k] = uI + vI
                        real[i + k + len / 2] = uR - vR
                        imag[i + k + len / 2] = uI - vI
                        val nextWR = wR * wLenR - wI * wLenI
                        wI = wR * wLenI + wI * wLenR
                        wR = nextWR
                    }
                    i += len
                }
                len = len shl 1
            }
        }

        private fun highestPowerOfTwo(v: Int): Int {
            var p = 1
            while (p shl 1 <= v) p = p shl 1
            return p
        }
    }
}
