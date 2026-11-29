package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.data.GaussDatabase
import com.example.data.ReadingRepository
import com.example.data.SavedReadingEntity
import com.example.data.SettingsRepository
import com.example.data.UserSettings
import com.example.domain.AcAnalysisSnapshot
import com.example.domain.AcSpectrumAnalyzer
import com.example.domain.AppLanguage
import com.example.domain.AxisCalibration
import com.example.domain.DisplayTraceMode
import com.example.domain.EcgFrameSnapshot
import com.example.domain.EcgWaveformEngine
import com.example.domain.FieldLevel
import com.example.domain.InstrumentTheme
import com.example.domain.MagneticMath
import com.example.domain.MagneticUnit
import com.example.domain.MeterMode
import com.example.domain.RunningStats
import com.example.domain.SensitivityMultiplier
import com.example.domain.SensorAccuracyState
import com.example.domain.SensorHardwareInfo
import com.example.domain.SoundMode
import com.example.domain.TimeGraphSpeed
import com.example.domain.TimePoint
import com.example.domain.XyzSample
import com.example.hardware.FeedbackController
import com.example.hardware.MagneticSensorManager
import com.example.hardware.RawMagneticSample
import com.example.hardware.SoundSynthEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlin.math.abs

data class MeterUiState(
    val hardwareInfo: SensorHardwareInfo = SensorHardwareInfo(),
    val sensorAccuracy: SensorAccuracyState = SensorAccuracyState.MEDIUM,
    val isSensorActive: Boolean = false,
    val isHeld: Boolean = false,
    val meterMode: MeterMode = MeterMode.DC,
    val displayTraceMode: DisplayTraceMode = DisplayTraceMode.ECG,
    val timeGraphSpeed: TimeGraphSpeed = TimeGraphSpeed.MEDIUM,
    val rawXUt: Float = 0f,
    val rawYUt: Float = 0f,
    val rawZUt: Float = 0f,
    val calXUt: Float = 0f,
    val calYUt: Float = 0f,
    val calZUt: Float = 0f,
    val magnitudeUt: Float = 0f,
    val baselineUt: Float = 0f,
    val hasBaseline: Boolean = false,
    val signalUt: Float = 0f,
    val displayValueUt: Float = 0f,
    val minUt: Float = 0f,
    val maxUt: Float = 0f,
    val avgUt: Float = 0f,
    val normalizedLevel: Float = 0f,
    val peakHoldNormalized: Float = 0f,
    val fieldLevel: FieldLevel = FieldLevel.NORMAL,
    val isAlarmActive: Boolean = false,
    val alarmBlinkOn: Boolean = false,
    val headingDegrees: Float = 0f,
    val pitchHz: Float = 150f,
    val ecgFrame: EcgFrameSnapshot = EcgFrameSnapshot(),
    val xyzTrace: List<XyzSample> = emptyList(),
    val timeGraphPoints: List<TimePoint> = emptyList(),
    val acAnalysis: AcAnalysisSnapshot = AcAnalysisSnapshot(),
    val isFlashlightAvailable: Boolean = false,
    val reduceMotion: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class GaussMeterViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val settingsRepo = SettingsRepository(appContext)
    private val database = GaussDatabase.getInstance(appContext)
    private val readingRepo = ReadingRepository(database.savedReadingDao())
    private val soundEngine = SoundSynthEngine(appContext)
    private val feedback = FeedbackController(appContext)

    private val ecgEngine = EcgWaveformEngine(bufferSize = 240)
    private val acAnalyzer = AcSpectrumAnalyzer(windowSize = 128)
    private val runningStats = RunningStats()

    private val xyzBuffer = ArrayDeque<XyzSample>(160)
    private val timeBuffer = ArrayDeque<TimePoint>(1200)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings()
    )

    val savedReadings: StateFlow<List<SavedReadingEntity>> = _searchQuery
        .flatMapLatest { q -> readingRepo.searchReadings(q) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _announcements = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val announcements: SharedFlow<String> = _announcements.asSharedFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    // Volatile latest sensor sample bridged from sensor callback thread
    @Volatile private var latestRawSample: RawMagneticSample? = null
    @Volatile private var hasPendingSample = false

    private var filteredSignalUt = 0f
    private var lastFilterTimestampMs = 0L
    private var lastDisplayUpdateMs = 0L
    private var peakHoldValue = 0f
    private var peakHoldTimestampMs = 0L
    private var lastAlarmPulseMs = 0L
    private var lastLevelAnnounced: FieldLevel = FieldLevel.NORMAL
    private var baselineAutoSamples = 0
    private var baselineAutoSum = 0.0

    private var isResumed = false
    private var renderJob: Job? = null

    private val sensorManager: MagneticSensorManager = MagneticSensorManager(
        context = appContext,
        onSample = { sample -> onRawSensorSample(sample) },
        onAccuracyChange = { acc ->
            _uiState.update { it.copy(sensorAccuracy = acc) }
        }
    )

    private val _uiState: MutableStateFlow<MeterUiState> = MutableStateFlow(
        MeterUiState(
            hardwareInfo = sensorManager.hardwareInfo,
            sensorAccuracy = if (sensorManager.hardwareInfo.hasMagnetometer) {
                SensorAccuracyState.MEDIUM
            } else {
                SensorAccuracyState.NO_SENSOR
            },
            isHeld = savedStateHandle[KEY_HELD] ?: false,
            meterMode = savedStateHandle.get<String>(KEY_METER_MODE)
                ?.let { runCatching { MeterMode.valueOf(it) }.getOrNull() } ?: MeterMode.DC,
            displayTraceMode = savedStateHandle.get<String>(KEY_TRACE_MODE)
                ?.let { runCatching { DisplayTraceMode.valueOf(it) }.getOrNull() } ?: DisplayTraceMode.ECG,
            timeGraphSpeed = savedStateHandle.get<String>(KEY_GRAPH_SPEED)
                ?.let { runCatching { TimeGraphSpeed.valueOf(it) }.getOrNull() } ?: TimeGraphSpeed.MEDIUM,
            baselineUt = savedStateHandle[KEY_BASELINE] ?: 0f,
            hasBaseline = savedStateHandle[KEY_HAS_BASELINE] ?: false,
            isFlashlightAvailable = feedback.isFlashlightAvailable,
            reduceMotion = isReduceMotionEnabled(appContext)
        )
    )
    val uiState: StateFlow<MeterUiState> = _uiState.asStateFlow()

    init {
        // Re-register sensor automatically if user toggles uncalibrated mode
        viewModelScope.launch {
            var lastUncal = settings.value.useUncalibratedSensor
            var lastInterval = settings.value.updateIntervalMs
            settings.collect { s ->
                if (isResumed && (s.useUncalibratedSensor != lastUncal || s.updateIntervalMs != lastInterval)) {
                    lastUncal = s.useUncalibratedSensor
                    lastInterval = s.updateIntervalMs
                    restartSensor()
                }
            }
        }
    }

    fun onAppResumed() {
        isResumed = true
        _uiState.update { it.copy(reduceMotion = isReduceMotionEnabled(appContext)) }
        restartSensor()
        soundEngine.resume()
        startRenderLoop()
    }

    fun onAppPaused() {
        isResumed = false
        renderJob?.cancel()
        renderJob = null
        sensorManager.stop()
        soundEngine.pause()
        feedback.turnOffTorch()
        _uiState.update { it.copy(isSensorActive = false, alarmBlinkOn = false) }
    }

    private fun restartSensor() {
        if (!sensorManager.hardwareInfo.hasMagnetometer) {
            _uiState.update {
                it.copy(
                    isSensorActive = false,
                    sensorAccuracy = SensorAccuracyState.NO_SENSOR
                )
            }
            return
        }
        val s = settings.value
        val acMode = _uiState.value.meterMode == MeterMode.AC
        sensorManager.start(
            useUncalibrated = s.useUncalibratedSensor,
            highRateAcMode = acMode,
            samplingPeriodUs = (s.updateIntervalMs * 1000).coerceIn(5_000, 100_000)
        )
        _uiState.update { it.copy(isSensorActive = true) }
    }

    private fun onRawSensorSample(sample: RawMagneticSample) {
        val currentSettings = settings.value
        val (cx, cy, cz) = MagneticMath.applyAxisCalibration(
            sample.xUt,
            sample.yUt,
            sample.zUt,
            currentSettings.calibration
        )
        synchronized(acAnalyzer) {
            acAnalyzer.addSample(cx, cy, cz, sample.timestampNanos)
        }
        latestRawSample = sample
        hasPendingSample = true
    }

    private fun startRenderLoop() {
        renderJob?.cancel()
        renderJob = viewModelScope.launch {
            var lastTickMs = SystemClock.elapsedRealtime()
            var acTickCounter = 0

            while (isActive) {
                val nowMs = SystemClock.elapsedRealtime()
                val dtSec = ((nowMs - lastTickMs).coerceIn(8L, 100L)) / 1000f
                lastTickMs = nowMs

                val currentState = _uiState.value
                val currentSettings = settings.value
                val held = currentState.isHeld

                val sample = latestRawSample
                if (sample != null && !held) {
                    val (calX, calY, calZ) = MagneticMath.applyAxisCalibration(
                        sample.xUt,
                        sample.yUt,
                        sample.zUt,
                        currentSettings.calibration
                    )
                    val magUt = MagneticMath.magnitude(calX, calY, calZ)

                    // Automatically capture initial local Earth baseline (~25-65 µT) from first 6 samples
                    var baselineUt = currentState.baselineUt
                    var hasBaseline = currentState.hasBaseline
                    if (!hasBaseline) {
                        baselineAutoSum += magUt.toDouble()
                        baselineAutoSamples++
                        baselineUt = (baselineAutoSum / baselineAutoSamples).toFloat()
                        if (baselineAutoSamples >= 6) {
                            hasBaseline = true
                            savedStateHandle[KEY_BASELINE] = baselineUt
                            savedStateHandle[KEY_HAS_BASELINE] = true
                        }
                    }

                    val dcSignalUt = MagneticMath.computeSignal(
                        magnitudeUt = magUt,
                        baselineUt = baselineUt,
                        rawAbsoluteMode = currentSettings.rawAbsoluteMode
                    )

                    // Periodic AC FFT calculation (every ~6 frames = ~10 Hz)
                    acTickCounter++
                    val acSnap = if (currentState.meterMode == MeterMode.AC && acTickCounter % 6 == 0) {
                        synchronized(acAnalyzer) { acAnalyzer.analyze() }
                    } else {
                        currentState.acAnalysis
                    }

                    val activeRawSignal = if (currentState.meterMode == MeterMode.AC) {
                        acSnap.rmsTotalUt
                    } else {
                        dcSignalUt
                    }

                    // Adjustable low-pass filter
                    val filterDt = if (lastFilterTimestampMs == 0L) {
                        dtSec
                    } else {
                        ((nowMs - lastFilterTimestampMs).coerceIn(1L, 500L)) / 1000f
                    }
                    lastFilterTimestampMs = nowMs
                    filteredSignalUt = MagneticMath.lowPassFilter(
                        previous = filteredSignalUt,
                        current = activeRawSignal,
                        dtSeconds = filterDt,
                        timeConstantSeconds = currentSettings.timeConstantSec
                    )

                    runningStats.record(filteredSignalUt)

                    val norm = MagneticMath.mapStrengthToNormalized(
                        signalUt = filteredSignalUt,
                        sensitivity = currentSettings.sensitivity
                    )

                    // Peak hold LED holds max for 3.2 seconds then decays gently
                    if (norm >= peakHoldValue) {
                        peakHoldValue = norm
                        peakHoldTimestampMs = nowMs
                    } else if (nowMs - peakHoldTimestampMs > 3200L) {
                        peakHoldValue = (peakHoldValue - dtSec * 0.45f).coerceAtLeast(norm)
                    }

                    val level = MagneticMath.classifyLevel(
                        signalUt = filteredSignalUt,
                        rawMagnitudeUt = magUt,
                        sensitivity = currentSettings.sensitivity,
                        alarmThresholdUt = currentSettings.alarmThresholdUt,
                        sensorMaxRangeUt = currentState.hardwareInfo.maxRangeUt
                    )

                    if (level != lastLevelAnnounced) {
                        lastLevelAnnounced = level
                        _announcements.tryEmit(level.announcement)
                    }

                    val isOverload = level == FieldLevel.OVERLOAD
                    val isAlarm = level == FieldLevel.DANGER || level == FieldLevel.OVERLOAD ||
                        filteredSignalUt >= currentSettings.alarmThresholdUt

                    val pitchHz = MagneticMath.mapStrengthToPitchHz(
                        signalUt = filteredSignalUt,
                        sensitivity = currentSettings.sensitivity
                    )
                    val geigerRate = MagneticMath.mapStrengthToGeigerRateHz(
                        signalUt = filteredSignalUt,
                        sensitivity = currentSettings.sensitivity
                    )

                    // Advance 60 fps ECG waveform and fire R-peak beep trigger
                    val ecgFrame = ecgEngine.step(
                        dtSeconds = dtSec,
                        signalUt = filteredSignalUt,
                        sensitivity = currentSettings.sensitivity,
                        isOverload = isOverload,
                        reduceMotion = currentState.reduceMotion,
                        onRPeak = {
                            soundEngine.triggerHeartbeatBeep(pitchHz)
                        }
                    )

                    // Update audio synthesizer parameters
                    val aboveSoundFloor = filteredSignalUt >= currentSettings.soundThresholdUt
                    soundEngine.updateParameters(
                        soundMode = currentSettings.soundMode,
                        muted = currentSettings.isMuted,
                        held = false,
                        masterVolume = currentSettings.volume,
                        signalAboveThreshold = aboveSoundFloor,
                        pitchHz = pitchHz,
                        geigerClicksPerSec = geigerRate,
                        isAlarm = isAlarm
                    )

                    // Alarm blink, flashlight blink, and vibration pulse
                    val blinkPhaseOn = if (isAlarm) {
                        if (currentState.reduceMotion) true else ((nowMs / 260L) % 2L == 0L)
                    } else {
                        false
                    }
                    if (isAlarm && currentSettings.flashlightAlarm && !currentState.reduceMotion) {
                        feedback.setTorchState(blinkPhaseOn)
                    } else {
                        feedback.turnOffTorch()
                    }
                    if (isAlarm && currentSettings.vibrationAlarm && (nowMs - lastAlarmPulseMs) > 680L) {
                        lastAlarmPulseMs = nowMs
                        feedback.alarmVibrationPulse()
                    }

                    // Update XYZ & time-history buffers
                    if (hasPendingSample) {
                        hasPendingSample = false
                        if (xyzBuffer.size >= 150) xyzBuffer.removeFirst()
                        xyzBuffer.addLast(XyzSample(calX, calY, calZ))
                    }

                    val wallNow = System.currentTimeMillis()
                    if (timeBuffer.isEmpty() || (wallNow - timeBuffer.last().timestampMillis) >= 60L) {
                        timeBuffer.addLast(TimePoint(wallNow, filteredSignalUt))
                        val cutoff = wallNow - 62_000L
                        while (timeBuffer.isNotEmpty() && timeBuffer.first().timestampMillis < cutoff) {
                            timeBuffer.removeFirst()
                        }
                    }

                    // Respect adjustable numeric display update interval so digits stay steady and readable
                    val shouldRefreshDisplayDigits =
                        (nowMs - lastDisplayUpdateMs) >= currentSettings.updateIntervalMs
                    val shownDigitValue = if (shouldRefreshDisplayDigits) {
                        lastDisplayUpdateMs = nowMs
                        filteredSignalUt
                    } else {
                        currentState.displayValueUt
                    }

                    val heading = MagneticMath.computeHeadingDegrees(calX, calY)

                    _uiState.update {
                        it.copy(
                            sensorAccuracy = sample.accuracy,
                            rawXUt = sample.xUt,
                            rawYUt = sample.yUt,
                            rawZUt = sample.zUt,
                            calXUt = calX,
                            calYUt = calY,
                            calZUt = calZ,
                            magnitudeUt = magUt,
                            baselineUt = baselineUt,
                            hasBaseline = hasBaseline,
                            signalUt = filteredSignalUt,
                            displayValueUt = shownDigitValue,
                            minUt = runningStats.minUt,
                            maxUt = runningStats.maxUt,
                            avgUt = runningStats.averageUt,
                            normalizedLevel = norm,
                            peakHoldNormalized = peakHoldValue,
                            fieldLevel = level,
                            isAlarmActive = isAlarm,
                            alarmBlinkOn = blinkPhaseOn,
                            headingDegrees = heading,
                            pitchHz = pitchHz,
                            ecgFrame = ecgFrame,
                            xyzTrace = xyzBuffer.toList(),
                            timeGraphPoints = timeBuffer.toList(),
                            acAnalysis = acSnap
                        )
                    }
                } else if (sample == null && !held) {
                    // Keep subtle flat baseline sweep alive while awaiting first hardware event
                    val ecgFrame = ecgEngine.step(
                        dtSeconds = dtSec,
                        signalUt = 0f,
                        sensitivity = currentSettings.sensitivity,
                        isOverload = false,
                        reduceMotion = currentState.reduceMotion
                    )
                    soundEngine.updateParameters(
                        soundMode = currentSettings.soundMode,
                        muted = currentSettings.isMuted,
                        held = false,
                        masterVolume = currentSettings.volume,
                        signalAboveThreshold = false,
                        pitchHz = 150f,
                        geigerClicksPerSec = 0f,
                        isAlarm = false
                    )
                    _uiState.update { it.copy(ecgFrame = ecgFrame) }
                } else {
                    // Held state: silence audio and turn off torch
                    soundEngine.updateParameters(
                        soundMode = currentSettings.soundMode,
                        muted = true,
                        held = true,
                        masterVolume = 0f,
                        signalAboveThreshold = false,
                        pitchHz = 150f,
                        geigerClicksPerSec = 0f,
                        isAlarm = false
                    )
                    feedback.turnOffTorch()
                }

                // Target 60 fps (~16 ms), slower if reduce motion enabled
                delay(if (currentState.reduceMotion) 33L else 16L)
            }
        }
    }

    // --- Hardware Function Button Actions ---

    fun triggerClickHaptic() {
        feedback.clickHaptic()
    }

    fun onClearStats() {
        feedback.clickHaptic()
        runningStats.clear()
        peakHoldValue = _uiState.value.normalizedLevel
        peakHoldTimestampMs = SystemClock.elapsedRealtime()
        timeBuffer.clear()
        _uiState.update {
            it.copy(
                minUt = it.signalUt,
                maxUt = it.signalUt,
                avgUt = it.signalUt,
                timeGraphPoints = emptyList()
            )
        }
        _toastMessages.tryEmit("Stats cleared")
    }

    fun onToggleHold() {
        feedback.clickHaptic()
        val next = !_uiState.value.isHeld
        savedStateHandle[KEY_HELD] = next
        _uiState.update { it.copy(isHeld = next) }
    }

    fun onToggleMute() {
        feedback.clickHaptic()
        viewModelScope.launch {
            settingsRepo.updateMuted(!settings.value.isMuted)
        }
    }

    fun onSetBaseline() {
        feedback.clickHaptic()
        val currentMag = _uiState.value.magnitudeUt
        savedStateHandle[KEY_BASELINE] = currentMag
        savedStateHandle[KEY_HAS_BASELINE] = true
        baselineAutoSamples = 6
        filteredSignalUt = 0f
        runningStats.clear()
        _uiState.update {
            it.copy(
                baselineUt = currentMag,
                hasBaseline = true,
                signalUt = 0f,
                displayValueUt = 0f,
                minUt = 0f,
                maxUt = 0f,
                avgUt = 0f
            )
        }
        viewModelScope.launch {
            if (settings.value.rawAbsoluteMode) {
                settingsRepo.updateRawAbsoluteMode(false)
            }
        }
        _toastMessages.tryEmit("Baseline set to ${MagneticMath.formatReading(currentMag, MagneticUnit.MICROTESLA)} µT")
    }

    fun onCycleUnit() {
        feedback.clickHaptic()
        viewModelScope.launch {
            settingsRepo.updateUnit(settings.value.unit.next())
        }
    }

    fun onSelectUnit(unit: MagneticUnit) {
        feedback.clickHaptic()
        viewModelScope.launch { settingsRepo.updateUnit(unit) }
    }

    fun onCycleSensitivity() {
        feedback.clickHaptic()
        viewModelScope.launch {
            settingsRepo.updateSensitivity(settings.value.sensitivity.next())
        }
    }

    fun onSelectSensitivity(sensitivity: SensitivityMultiplier) {
        feedback.clickHaptic()
        viewModelScope.launch { settingsRepo.updateSensitivity(sensitivity) }
    }

    fun onToggleMeterMode() {
        feedback.clickHaptic()
        val next = _uiState.value.meterMode.toggle()
        savedStateHandle[KEY_METER_MODE] = next.name
        filteredSignalUt = 0f
        runningStats.clear()
        synchronized(acAnalyzer) { acAnalyzer.clear() }
        _uiState.update { it.copy(meterMode = next) }
        if (isResumed) restartSensor()
    }

    fun onCycleDisplayTraceMode() {
        feedback.clickHaptic()
        val next = _uiState.value.displayTraceMode.next()
        savedStateHandle[KEY_TRACE_MODE] = next.name
        _uiState.update { it.copy(displayTraceMode = next) }
    }

    fun onSelectDisplayTraceMode(mode: DisplayTraceMode) {
        feedback.clickHaptic()
        savedStateHandle[KEY_TRACE_MODE] = mode.name
        _uiState.update { it.copy(displayTraceMode = mode) }
    }

    fun onCycleTimeGraphSpeed() {
        feedback.clickHaptic()
        val next = _uiState.value.timeGraphSpeed.next()
        savedStateHandle[KEY_GRAPH_SPEED] = next.name
        _uiState.update { it.copy(timeGraphSpeed = next) }
    }

    fun onCycleSoundMode() {
        feedback.clickHaptic()
        viewModelScope.launch {
            settingsRepo.updateSoundMode(settings.value.soundMode.next())
        }
    }

    // --- Settings Persistence ---

    fun updateTimeConstant(sec: Float) = viewModelScope.launch { settingsRepo.updateTimeConstant(sec) }
    fun updateIntervalMs(ms: Int) = viewModelScope.launch { settingsRepo.updateIntervalMs(ms) }
    fun updateTheme(theme: InstrumentTheme) = viewModelScope.launch { settingsRepo.updateTheme(theme) }
    fun updateSoundMode(mode: SoundMode) = viewModelScope.launch { settingsRepo.updateSoundMode(mode) }
    fun updateVolume(vol: Float) = viewModelScope.launch { settingsRepo.updateVolume(vol) }
    fun updateSoundThresholdUt(ut: Float) = viewModelScope.launch { settingsRepo.updateSoundThresholdUt(ut) }
    fun updateAlarmThresholdUt(ut: Float) = viewModelScope.launch { settingsRepo.updateAlarmThresholdUt(ut) }
    fun updateKeepScreenOn(keep: Boolean) = viewModelScope.launch { settingsRepo.updateKeepScreenOn(keep) }
    fun updateFlashlightAlarm(enabled: Boolean) = viewModelScope.launch {
        settingsRepo.updateFlashlightAlarm(enabled)
        if (!enabled) feedback.turnOffTorch()
    }
    fun updateVibrationAlarm(enabled: Boolean) = viewModelScope.launch { settingsRepo.updateVibrationAlarm(enabled) }
    fun updateRawAbsoluteMode(raw: Boolean) = viewModelScope.launch { settingsRepo.updateRawAbsoluteMode(raw) }
    fun updateUseUncalibrated(uncal: Boolean) = viewModelScope.launch { settingsRepo.updateUseUncalibrated(uncal) }
    fun updateLanguage(lang: AppLanguage) = viewModelScope.launch { settingsRepo.updateLanguage(lang) }

    // --- Calibration ---

    fun applyOnePointCalibration(refX: Float, refY: Float, refZ: Float) {
        feedback.clickHaptic()
        val s = _uiState.value
        val cal = AxisCalibration(
            offsetX = MagneticMath.computeOnePointOffset(s.rawXUt, refX),
            offsetY = MagneticMath.computeOnePointOffset(s.rawYUt, refY),
            offsetZ = MagneticMath.computeOnePointOffset(s.rawZUt, refZ),
            scaleX = 1f,
            scaleY = 1f,
            scaleZ = 1f,
            isCalibrated = true
        )
        viewModelScope.launch {
            settingsRepo.saveCalibration(cal)
            _toastMessages.tryEmit("1-point calibration saved")
        }
    }

    fun applyTwoPointCalibration(
        m1X: Float, m1Y: Float, m1Z: Float,
        r1X: Float, r1Y: Float, r1Z: Float,
        m2X: Float, m2Y: Float, m2Z: Float,
        r2X: Float, r2Y: Float, r2Z: Float
    ) {
        feedback.clickHaptic()
        val (ox, sx) = MagneticMath.computeTwoPointAxisCalibration(m1X, r1X, m2X, r2X)
        val (oy, sy) = MagneticMath.computeTwoPointAxisCalibration(m1Y, r1Y, m2Y, r2Y)
        val (oz, sz) = MagneticMath.computeTwoPointAxisCalibration(m1Z, r1Z, m2Z, r2Z)
        val cal = AxisCalibration(
            offsetX = ox, offsetY = oy, offsetZ = oz,
            scaleX = sx, scaleY = sy, scaleZ = sz,
            isCalibrated = true
        )
        viewModelScope.launch {
            settingsRepo.saveCalibration(cal)
            _toastMessages.tryEmit("2-point calibration saved")
        }
    }

    fun resetCalibration() {
        feedback.clickHaptic()
        viewModelScope.launch {
            settingsRepo.resetCalibration()
            _toastMessages.tryEmit("Calibration reset to factory defaults")
        }
    }

    // --- Room History & CSV Export ---

    fun saveCurrentReading(note: String) {
        feedback.clickHaptic()
        val state = _uiState.value
        val currentSettings = settings.value
        viewModelScope.launch {
            readingRepo.saveReading(
                SavedReadingEntity(
                    timestampMillis = System.currentTimeMillis(),
                    magnitudeUt = state.magnitudeUt,
                    signalUt = state.signalUt,
                    baselineUt = state.baselineUt,
                    xUt = state.calXUt,
                    yUt = state.calYUt,
                    zUt = state.calZUt,
                    acRmsUt = state.acAnalysis.rmsTotalUt,
                    unitName = currentSettings.unit.name,
                    modeName = state.meterMode.name,
                    levelName = state.fieldLevel.name,
                    note = note.trim()
                )
            )
            _toastMessages.tryEmit("Reading saved")
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun deleteReading(id: Long) {
        feedback.clickHaptic()
        viewModelScope.launch { readingRepo.deleteById(id) }
    }

    fun deleteAllReadings() {
        feedback.clickHaptic()
        viewModelScope.launch {
            readingRepo.deleteAll()
            _toastMessages.tryEmit("All saved readings deleted")
        }
    }

    fun exportCsv(onReady: (Uri) -> Unit) {
        val list = savedReadings.value
        if (list.isEmpty()) {
            _toastMessages.tryEmit("No saved readings to export")
            return
        }
        viewModelScope.launch {
            val uri = readingRepo.exportReadingsToCsvUri(appContext, list)
            onReady(uri)
        }
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager.stop()
        soundEngine.release()
        feedback.turnOffTorch()
    }

    private fun isReduceMotionEnabled(context: Context): Boolean {
        return runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }

    companion object {
        private const val KEY_HELD = "held"
        private const val KEY_METER_MODE = "meter_mode"
        private const val KEY_TRACE_MODE = "trace_mode"
        private const val KEY_GRAPH_SPEED = "graph_speed"
        private const val KEY_BASELINE = "baseline_ut"
        private const val KEY_HAS_BASELINE = "has_baseline"
    }
}
