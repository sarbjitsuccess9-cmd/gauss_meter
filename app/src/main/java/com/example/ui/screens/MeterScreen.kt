package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserSettings
import com.example.domain.MagneticMath
import com.example.domain.MagneticUnit
import com.example.domain.MeterMode
import com.example.domain.SensitivityMultiplier
import com.example.ui.components.EcgMonitorPanel
import com.example.ui.components.FieldDirectionCompass
import com.example.ui.components.GaussPowerReadoutPanel
import com.example.ui.components.LedBarGraph
import com.example.ui.components.LevelLampStrip
import com.example.ui.components.MinMaxAvgStrip
import com.example.ui.components.RotarySensitivityKnob
import com.example.ui.components.StatusLampHeader
import com.example.ui.components.TactileHardwareButton
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedRed
import com.example.ui.theme.LocalInstrumentPalette
import com.example.viewmodel.MeterUiState

@Composable
fun MeterScreen(
    uiState: MeterUiState,
    settings: UserSettings,
    onClearStats: () -> Unit,
    onToggleHold: () -> Unit,
    onToggleMute: () -> Unit,
    onSetBaseline: () -> Unit,
    onCycleUnit: () -> Unit,
    onSelectSensitivity: (SensitivityMultiplier) -> Unit,
    onCycleSensitivity: () -> Unit,
    onToggleMeterMode: () -> Unit,
    onCycleDisplayTraceMode: () -> Unit,
    onCycleTimeGraphSpeed: () -> Unit,
    onCycleSoundMode: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onCopyReading: (String) -> Unit,
    onSaveReading: (String) -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalInstrumentPalette.current
    var showSaveDialog by remember { mutableStateOf(false) }

    val formattedMain = MagneticMath.formatReading(uiState.displayValueUt, settings.unit)
    val formattedMin = MagneticMath.formatReading(uiState.minUt, settings.unit)
    val formattedMax = MagneticMath.formatReading(uiState.maxUt, settings.unit)
    val formattedAvg = MagneticMath.formatReading(uiState.avgUt, settings.unit)
    val formattedBase = MagneticMath.formatReading(uiState.baselineUt, MagneticUnit.MICROTESLA)

    val copyString = "$formattedMain ${settings.unit.symbol} (${uiState.meterMode.label}, ${uiState.fieldLevel.label})"

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.chassisBg, palette.panelSurface.copy(alpha = 0.7f), palette.chassisBg)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWideLandscape = maxWidth >= 600.dp

        if (isWideLandscape) {
            // Wide benchtop instrument layout: ECG monitor goes extra wide on the left, controls & 7-seg on right
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.72f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!uiState.hardwareInfo.hasMagnetometer) {
                        NoMagnetometerBanner()
                    }
                    StatusLampHeader(
                        sensorOk = uiState.hardwareInfo.hasMagnetometer && uiState.isSensorActive,
                        isCalibrated = settings.calibration.isCalibrated,
                        isHeld = uiState.isHeld,
                        isMuted = settings.isMuted,
                        isAlarmActive = uiState.isAlarmActive,
                        alarmBlinkOn = uiState.alarmBlinkOn,
                        meterMode = uiState.meterMode
                    )
                    EcgMonitorPanel(
                        ecgFrame = uiState.ecgFrame,
                        fieldLevel = uiState.fieldLevel,
                        displayMode = uiState.displayTraceMode,
                        meterMode = uiState.meterMode,
                        timeGraphSpeed = uiState.timeGraphSpeed,
                        sensitivity = settings.sensitivity,
                        unit = settings.unit,
                        xyzTrace = uiState.xyzTrace,
                        timeGraphPoints = uiState.timeGraphPoints,
                        acAnalysis = uiState.acAnalysis,
                        calXUt = uiState.calXUt,
                        calYUt = uiState.calYUt,
                        calZUt = uiState.calZUt,
                        isHeld = uiState.isHeld,
                        alarmBlinkOn = uiState.alarmBlinkOn,
                        onCycleDisplayMode = onCycleDisplayTraceMode,
                        onCycleGraphSpeed = onCycleTimeGraphSpeed,
                        modifier = Modifier.weight(1f)
                    )
                    LedBarGraph(
                        normalizedLevel = uiState.normalizedLevel,
                        peakHoldNormalized = uiState.peakHoldNormalized
                    )
                    LevelLampStrip(activeLevel = uiState.fieldLevel)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GaussPowerReadoutPanel(
                        formattedValue = formattedMain,
                        unit = settings.unit,
                        fieldLevel = uiState.fieldLevel,
                        meterMode = uiState.meterMode,
                        rawAbsoluteMode = settings.rawAbsoluteMode,
                        baselineFormatted = formattedBase,
                        onLongPressCopy = { onCopyReading(copyString) },
                        onTapUnit = onCycleUnit,
                        digitHeight = 36.dp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FieldDirectionCompass(
                            headingDegrees = uiState.headingDegrees,
                            signalUt = uiState.signalUt,
                            modifier = Modifier.weight(1f)
                        )
                        RotarySensitivityKnob(
                            sensitivity = settings.sensitivity,
                            onSelect = onSelectSensitivity,
                            onCycle = onCycleSensitivity
                        )
                    }
                    MinMaxAvgStrip(
                        minText = formattedMin,
                        maxText = formattedMax,
                        avgText = formattedAvg,
                        unitSymbol = settings.unit.symbol
                    )
                    AudioQuickStrip(
                        settings = settings,
                        onCycleSoundMode = onCycleSoundMode,
                        onVolumeChange = onVolumeChange
                    )
                    HardwareFunctionDeck(
                        uiState = uiState,
                        settings = settings,
                        onClearStats = onClearStats,
                        onToggleHold = onToggleHold,
                        onToggleMute = onToggleMute,
                        onSetBaseline = onSetBaseline,
                        onCycleUnit = onCycleUnit,
                        onToggleMeterMode = onToggleMeterMode,
                        onCycleDisplayTraceMode = onCycleDisplayTraceMode,
                        onOpenCalibration = onOpenCalibration,
                        onRequestSave = { showSaveDialog = true },
                        onOpenHistory = onOpenHistory,
                        onOpenSettings = onOpenSettings,
                        onOpenInfo = onOpenInfo
                    )
                }
            }
        } else {
            // Handheld vertical instrument layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!uiState.hardwareInfo.hasMagnetometer) {
                    NoMagnetometerBanner()
                }

                StatusLampHeader(
                    sensorOk = uiState.hardwareInfo.hasMagnetometer && uiState.isSensorActive,
                    isCalibrated = settings.calibration.isCalibrated,
                    isHeld = uiState.isHeld,
                    isMuted = settings.isMuted,
                    isAlarmActive = uiState.isAlarmActive,
                    alarmBlinkOn = uiState.alarmBlinkOn,
                    meterMode = uiState.meterMode
                )

                // Headline 7-Segment GAUSS POWER Display
                GaussPowerReadoutPanel(
                    formattedValue = formattedMain,
                    unit = settings.unit,
                    fieldLevel = uiState.fieldLevel,
                    meterMode = uiState.meterMode,
                    rawAbsoluteMode = settings.rawAbsoluteMode,
                    baselineFormatted = formattedBase,
                    onLongPressCopy = { onCopyReading(copyString) },
                    onTapUnit = onCycleUnit,
                    digitHeight = 44.dp
                )

                // Extra-Large Recessed CRT ECG / Scope / Time Graph / AC Spectrum Monitor
                EcgMonitorPanel(
                    ecgFrame = uiState.ecgFrame,
                    fieldLevel = uiState.fieldLevel,
                    displayMode = uiState.displayTraceMode,
                    meterMode = uiState.meterMode,
                    timeGraphSpeed = uiState.timeGraphSpeed,
                    sensitivity = settings.sensitivity,
                    unit = settings.unit,
                    xyzTrace = uiState.xyzTrace,
                    timeGraphPoints = uiState.timeGraphPoints,
                    acAnalysis = uiState.acAnalysis,
                    calXUt = uiState.calXUt,
                    calYUt = uiState.calYUt,
                    calZUt = uiState.calZUt,
                    isHeld = uiState.isHeld,
                    alarmBlinkOn = uiState.alarmBlinkOn,
                    onCycleDisplayMode = onCycleDisplayTraceMode,
                    onCycleGraphSpeed = onCycleTimeGraphSpeed,
                    modifier = Modifier.height(320.dp)
                )

                // 18-Segment LED Bar Graph with Peak-Hold
                LedBarGraph(
                    normalizedLevel = uiState.normalizedLevel,
                    peakHoldNormalized = uiState.peakHoldNormalized
                )

                // 5 Level Lamps (NORMAL -> DANGER)
                LevelLampStrip(activeLevel = uiState.fieldLevel)

                // Telemetry & Rotary Sensitivity Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FieldDirectionCompass(
                            headingDegrees = uiState.headingDegrees,
                            signalUt = uiState.signalUt,
                            modifier = Modifier.fillMaxWidth()
                        )
                        MinMaxAvgStrip(
                            minText = formattedMin,
                            maxText = formattedMax,
                            avgText = formattedAvg,
                            unitSymbol = settings.unit.symbol
                        )
                    }
                    RotarySensitivityKnob(
                        sensitivity = settings.sensitivity,
                        onSelect = onSelectSensitivity,
                        onCycle = onCycleSensitivity
                    )
                }

                // Audio mode & volume quick strip
                AudioQuickStrip(
                    settings = settings,
                    onCycleSoundMode = onCycleSoundMode,
                    onVolumeChange = onVolumeChange
                )

                // 12-Button Tactile Hardware Control Deck
                HardwareFunctionDeck(
                    uiState = uiState,
                    settings = settings,
                    onClearStats = onClearStats,
                    onToggleHold = onToggleHold,
                    onToggleMute = onToggleMute,
                    onSetBaseline = onSetBaseline,
                    onCycleUnit = onCycleUnit,
                    onToggleMeterMode = onToggleMeterMode,
                    onCycleDisplayTraceMode = onCycleDisplayTraceMode,
                    onOpenCalibration = onOpenCalibration,
                    onRequestSave = { showSaveDialog = true },
                    onOpenHistory = onOpenHistory,
                    onOpenSettings = onOpenSettings,
                    onOpenInfo = onOpenInfo
                )

                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }

    if (showSaveDialog) {
        SaveReadingDialog(
            readingSummary = "$formattedMain ${settings.unit.symbol} (${uiState.meterMode.label})",
            onDismiss = { showSaveDialog = false },
            onConfirm = { note ->
                showSaveDialog = false
                onSaveReading(note)
            }
        )
    }
}

@Composable
private fun NoMagnetometerBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(LedRed.copy(alpha = 0.22f))
            .border(1.5.dp, LedRed, RoundedCornerShape(10.dp))
            .padding(10.dp)
            .testTag("no_magnetometer_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = "No magnetometer",
            tint = LedRed,
            modifier = Modifier.size(24.dp)
        )
        Column {
            Text(
                text = "MAGNETOMETER UNAVAILABLE",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
            Text(
                text = "This device does not have a hardware magnetic field sensor (TYPE_MAGNETIC_FIELD). Live detection cannot run on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
private fun AudioQuickStrip(
    settings: UserSettings,
    onCycleSoundMode: () -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    val palette = LocalInstrumentPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.panelSurface)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TactileHardwareButton(
            label = "TONE",
            subLabel = when (settings.soundMode) {
                com.example.domain.SoundMode.CONTINUOUS -> "GLIDE"
                com.example.domain.SoundMode.HEARTBEAT_BEEP -> "BEEP"
                com.example.domain.SoundMode.GEIGER_TICK -> "GEIGER"
                com.example.domain.SoundMode.OFF -> "OFF"
            },
            icon = Icons.Filled.GraphicEq,
            isActive = !settings.isMuted && settings.soundMode != com.example.domain.SoundMode.OFF,
            onClick = onCycleSoundMode,
            testTag = "btn_sound_mode",
            modifier = Modifier.width(68.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "AUDIO GAIN",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Text(
                    text = "${(settings.volume * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.traceAccent
                )
            }
            Slider(
                value = settings.volume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.traceAccent,
                    activeTrackColor = palette.traceAccent,
                    inactiveTrackColor = palette.bezelHighlight
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("volume_slider")
            )
        }
    }
}

@Composable
private fun HardwareFunctionDeck(
    uiState: MeterUiState,
    settings: UserSettings,
    onClearStats: () -> Unit,
    onToggleHold: () -> Unit,
    onToggleMute: () -> Unit,
    onSetBaseline: () -> Unit,
    onCycleUnit: () -> Unit,
    onToggleMeterMode: () -> Unit,
    onCycleDisplayTraceMode: () -> Unit,
    onOpenCalibration: () -> Unit,
    onRequestSave: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: () -> Unit
) {
    val palette = LocalInstrumentPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.panelSurface.copy(alpha = 0.85f))
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: Primary measurement actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TactileHardwareButton(
                label = "CLEAR",
                icon = Icons.Filled.DeleteSweep,
                onClick = onClearStats,
                testTag = "btn_clear",
                modifier = Modifier.weight(1f)
            )
            TactileHardwareButton(
                label = if (uiState.isHeld) "RESUME" else "HOLD",
                icon = if (uiState.isHeld) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                isActive = uiState.isHeld,
                accentColor = LedAmber,
                onClick = onToggleHold,
                testTag = "btn_hold",
                modifier = Modifier.weight(1f)
            )
            TactileHardwareButton(
                label = if (settings.isMuted) "MUTED" else "MUTE",
                icon = if (settings.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                isActive = settings.isMuted,
                accentColor = LedAmber,
                onClick = onToggleMute,
                testTag = "btn_mute",
                modifier = Modifier.weight(1f)
            )
            TactileHardwareButton(
                label = "BASELINE",
                icon = Icons.Filled.CenterFocusStrong,
                isActive = !settings.rawAbsoluteMode && uiState.hasBaseline,
                onClick = onSetBaseline,
                testTag = "btn_baseline",
                modifier = Modifier.weight(1f)
            )
        }

        // Row 2: Range, Mode, Graph, Calibration
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TactileHardwareButton(
                label = "UNIT",
                subLabel = settings.unit.symbol,
                icon = Icons.Filled.Straighten,
                onClick = onCycleUnit,
                testTag = "btn_unit",
                modifier = Modifier.weight(1f)
            )
            TactileHardwareButton(
                label = "MODE",
                subLabel = uiState.meterMode.label,
                icon = Icons.Filled.Waves,
                isActive = uiState.meterMode == MeterMode.AC,
                accentColor = LedAmber,
                onClick = onToggleMeterMode,
                testTag = "btn_mode",
                modifier = Modifier.weight(1f)
            )
            TactileHardwareButton(
                label = "GRAPH",
                subLabel = when (uiState.displayTraceMode) {
                    com.example.domain.DisplayTraceMode.ECG -> "ECG"
                    com.example.domain.DisplayTraceMode.XYZ_SCOPE -> "XYZ"
                    com.example.domain.DisplayTraceMode.TIME_GRAPH -> "TIME"
                },
                icon = Icons.Filled.ShowChart,
                isActive = uiState.displayTraceMode != com.example.domain.DisplayTraceMode.ECG,
                onClick = onCycleDisplayTraceMode,
                testTag = "btn_graph",
                modifier = Modifier.weight(1f)
            )
            TactileHardwareButton(
                label = "CAL",
                subLabel = if (settings.calibration.isCalibrated) "ON" else "STD",
                icon = Icons.Filled.Tune,
                isActive = settings.calibration.isCalibrated,
                onClick = onOpenCalibration,
                testTag = "btn_cal",
                modifier = Modifier.weight(1f)
            )
        }

        // Row 3: Logging, Settings, Info
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TactileHardwareButton(
                label = "SAVE",
                icon = Icons.Filled.BookmarkAdd,
                onClick = onRequestSave,
                testTag = "btn_save",
                modifier = Modifier.weight(1f)
            )
            TactileHardwareButton(
                label = "LOG",
                icon = Icons.Filled.History,
                onClick = onOpenHistory,
                testTag = "btn_history",
                modifier = Modifier.weight(1f)
            )
            TactileHardwareButton(
                label = "SETTINGS",
                icon = Icons.Filled.Settings,
                onClick = onOpenSettings,
                testTag = "btn_settings",
                modifier = Modifier.weight(1f)
            )
            TactileHardwareButton(
                label = "INFO",
                icon = Icons.Filled.Info,
                onClick = onOpenInfo,
                testTag = "btn_info",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SaveReadingDialog(
    readingSummary: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Save Reading Locally",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Snapshot: $readingSummary",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Optional Note") },
                    placeholder = { Text("e.g. speaker coil, desk corner") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(note) },
                modifier = Modifier.testTag("confirm_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
