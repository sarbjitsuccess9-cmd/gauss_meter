package com.example.domain

enum class MagneticUnit(val symbol: String, val displayName: String) {
    GAUSS("G", "Gauss (G)"),
    MILLIGAUSS("mG", "Milligauss (mG)"),
    MICROTESLA("µT", "Microtesla (µT)");

    fun next(): MagneticUnit = entries[(ordinal + 1) % entries.size]
}

enum class FieldLevel(
    val label: String,
    val announcement: String,
    val shortCode: String
) {
    NORMAL("NORMAL", "Magnetic field level normal", "NRM"),
    LOW("LOW", "Magnetic field level low", "LOW"),
    MEDIUM("MEDIUM", "Magnetic field level medium", "MED"),
    HIGH("HIGH", "Magnetic field level high", "HI"),
    DANGER("DANGER", "Warning: magnetic field level danger", "DNG"),
    OVERLOAD("OVERLOAD", "Alert: sensor overload limit reached", "OVL")
}

enum class DisplayTraceMode(val label: String) {
    ECG("ECG"),
    XYZ_SCOPE("XYZ SCOPE"),
    TIME_GRAPH("TIME GRAPH");

    fun next(): DisplayTraceMode = entries[(ordinal + 1) % entries.size]
}

enum class TimeGraphSpeed(val label: String, val windowSeconds: Float) {
    FAST("5s", 5f),
    MEDIUM("15s", 15f),
    SLOW("60s", 60f);

    fun next(): TimeGraphSpeed = entries[(ordinal + 1) % entries.size]
}

enum class MeterMode(val label: String) {
    DC("DC"),
    AC("AC");

    fun toggle(): MeterMode = if (this == DC) AC else DC
}

enum class SoundMode(val label: String, val description: String) {
    CONTINUOUS("Continuous Tone", "Smooth pitch glide from 150 Hz to 3000 Hz"),
    HEARTBEAT_BEEP("Heartbeat Beep", "Short pitched beep on every ECG R-peak"),
    GEIGER_TICK("Geiger Tick", "Clicks whose rate rises with field strength"),
    OFF("Silent", "Audio synthesizer off");

    fun next(): SoundMode = entries[(ordinal + 1) % entries.size]
}

enum class SensitivityMultiplier(val factor: Float, val label: String) {
    X1(1f, "x1"),
    X2(2f, "x2"),
    X5(5f, "x5"),
    X10(10f, "x10"),
    X50(50f, "x50");

    fun next(): SensitivityMultiplier = entries[(ordinal + 1) % entries.size]
}

enum class InstrumentTheme(val label: String) {
    PHOSPHOR_DARK("Phosphor Green"),
    AMBER_CRT("Amber Bench"),
    HIGH_CONTRAST("High Contrast")
}

enum class AppLanguage(val label: String, val tag: String) {
    SYSTEM("System Default", ""),
    ENGLISH("English", "en"),
    SPANISH("Español", "es"),
    GERMAN("Deutsch", "de"),
    JAPANESE("日本語", "ja")
}

enum class SensorAccuracyState(val label: String, val qualityFraction: Float) {
    NO_SENSOR("NO SENSOR", 0f),
    UNRELIABLE("UNRELIABLE", 0.15f),
    LOW("LOW", 0.4f),
    MEDIUM("MEDIUM", 0.72f),
    HIGH("HIGH", 1.0f)
}

data class AxisCalibration(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val offsetZ: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val scaleZ: Float = 1f,
    val isCalibrated: Boolean = false
)

data class SensorHardwareInfo(
    val hasMagnetometer: Boolean = true,
    val hasUncalibratedMagnetometer: Boolean = false,
    val sensorName: String = "Hardware Magnetometer",
    val sensorVendor: String = "Device Sensor",
    val maxRangeUt: Float = 2000f,
    val resolutionUt: Float = 0.1f
)

data class AcAnalysisSnapshot(
    val rmsXUt: Float = 0f,
    val rmsYUt: Float = 0f,
    val rmsZUt: Float = 0f,
    val rmsTotalUt: Float = 0f,
    val dominantFreqHz: Float = 0f,
    val sampleRateHz: Float = 0f,
    val nyquistHz: Float = 0f,
    val mainsHumDetected: Boolean = false,
    val spectrumBins: List<Float> = emptyList()
)

data class TimePoint(
    val timestampMillis: Long,
    val valueUt: Float
)

data class XyzSample(
    val xUt: Float,
    val yUt: Float,
    val zUt: Float
)

data class EcgFrameSnapshot(
    val samples: FloatArray = FloatArray(240),
    val writeIndex: Int = 0,
    val bpm: Float = 0f,
    val amplitude: Float = 0f,
    val isOverload: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EcgFrameSnapshot) return false
        return writeIndex == other.writeIndex &&
            bpm == other.bpm &&
            amplitude == other.amplitude &&
            isOverload == other.isOverload &&
            samples.contentEquals(other.samples)
    }

    override fun hashCode(): Int {
        var result = samples.contentHashCode()
        result = 31 * result + writeIndex
        result = 31 * result + bpm.hashCode()
        result = 31 * result + amplitude.hashCode()
        result = 31 * result + isOverload.hashCode()
        return result
    }
}
