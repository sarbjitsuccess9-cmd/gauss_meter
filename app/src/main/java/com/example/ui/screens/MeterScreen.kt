package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import com.example.data.UserSettings
import com.example.domain.DisplayTraceMode
import com.example.domain.MagneticMath
import com.example.domain.MagneticUnit
import com.example.domain.MeterMode
import com.example.domain.SensitivityMultiplier
import com.example.domain.SoundMode
import com.example.ui.components.CompactIconHardwareButton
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
import com.example.ui.theme.LedGreen
import com.example.ui.theme.LedRed
import com.example.ui.theme.LocalInstrumentPalette
import com.example.ui.theme.fieldLevelDisplayLabel
import com.example.ui.theme.pulseTierFor
import com.example.ui.theme.rememberFieldPulseState
import com.example.viewmodel.MeterUiState

@OptIn(ExperimentalMaterial3Api::class)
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
    onSelectSoundMode: (SoundMode) -> Unit,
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
    var showToolsSheet by remember { mutableStateOf(false) }

    val formattedMain = MagneticMath.formatReading(uiState.displayValueUt, settings.unit)
    val formattedMin = MagneticMath.formatReading(uiState.minUt, settings.unit)
    val formattedMax = MagneticMath.formatReading(uiState.maxUt, settings.unit)
    val formattedAvg = MagneticMath.formatReading(uiState.avgUt, settings.unit)
    val formattedBase = MagneticMath.formatReading(uiState.baselineUt, MagneticUnit.MICROTESLA)

    val uiLevelLabel = fieldLevelDisplayLabel(uiState.fieldLevel)
    val copyString = "$formattedMain ${settings.unit.symbol} (${uiState.meterMode.label}, $uiLevelLabel)"

    // Single decorative GPU-friendly infiniteTransition pulse state shared across ECG, Gauss readout & compass
    val pulseTier = pulseTierFor(uiState.fieldLevel, uiState.normalizedLevel)
    val pulseState = rememberFieldPulseState(
        speedTier = pulseTier,
        reduceMotion = uiState.reduceMotion
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.chassisBg, palette.panelSurface.copy(alpha = 0.65f), palette.chassisBg)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isWideLandscape = maxWidth >= 600.dp

        if (isWideLandscape) {
            // Landscape / Tablet: ECG hero fills left ~65%, compact controls on right ~35%
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.85f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (!uiState.hardwareInfo.hasMagnetometer) {
                        NoMagnetometerBanner()
                    }
                    EcgMonitorPanel(
                        ecgFrame = uiState.ecgFrame,
                        fieldLevel = uiState.fieldLevel,
                        normalizedLevel = uiState.normalizedLevel,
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
                        pulseState = pulseState,
                        reduceMotion = uiState.reduceMotion,
                        onCycleDisplayMode = onCycleDisplayTraceMode,
                        onCycleGraphSpeed = onCycleTimeGraphSpeed,
                        bottomDock = {
                            GaussPowerReadoutPanel(
                                formattedValue = formattedMain,
                                unit = settings.unit,
                                fieldLevel = uiState.fieldLevel,
                                normalizedLevel = uiState.normalizedLevel,
                                meterMode = uiState.meterMode,
                                rawAbsoluteMode = settings.rawAbsoluteMode,
                                baselineFormatted = formattedBase,
                                pulseState = pulseState,
                                reduceMotion = uiState.reduceMotion,
                                onLongPressCopy = { onCopyReading(copyString) },
                                onTapUnit = onCycleUnit,
                                digitHeight = 32.dp
                            )
                        },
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
                    StatusLampHeader(
                        sensorOk = uiState.hardwareInfo.hasMagnetometer && uiState.isSensorActive,
                        isCalibrated = settings.calibration.isCalibrated,
                        isHeld = uiState.isHeld,
                        isMuted = settings.isMuted,
                        isAlarmActive = uiState.isAlarmActive,
                        alarmBlinkOn = uiState.alarmBlinkOn,
                        meterMode = uiState.meterMode
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FieldDirectionCompass(
                            headingDegrees = uiState.headingDegrees,
                            fieldLevel = uiState.fieldLevel,
                            normalizedLevel = uiState.normalizedLevel,
                            pulseState = pulseState,
                            reduceMotion = uiState.reduceMotion,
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
                    PrimaryControlRow(
                        uiState = uiState,
                        settings = settings,
                        onToggleHold = onToggleHold,
                        onSetBaseline = onSetBaseline,
                        onToggleMute = onToggleMute,
                        onRequestSave = { showSaveDialog = true }
                    )
                    SecondaryCompactIconRow(
                        uiState = uiState,
                        settings = settings,
                        onCycleUnit = onCycleUnit,
                        onCycleDisplayTraceMode = onCycleDisplayTraceMode,
                        onOpenToolsSheet = { showToolsSheet = true },
                        onOpenHistory = onOpenHistory,
                        onOpenSettings = onOpenSettings,
                        onOpenInfo = onOpenInfo
                    )
                }
            }
        } else {
            // Portrait: ECG hero + integrated Gauss value takes ~48-50% of screen height!
            val heroHeight = (maxHeight * 0.49f).coerceIn(250.dp, 460.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 5.dp),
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

                // Hero ECG Monitor with integrated 7-segment Gauss Power readout directly underneath
                EcgMonitorPanel(
                    ecgFrame = uiState.ecgFrame,
                    fieldLevel = uiState.fieldLevel,
                    normalizedLevel = uiState.normalizedLevel,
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
                    pulseState = pulseState,
                    reduceMotion = uiState.reduceMotion,
                    onCycleDisplayMode = onCycleDisplayTraceMode,
                    onCycleGraphSpeed = onCycleTimeGraphSpeed,
                    bottomDock = {
                        GaussPowerReadoutPanel(
                            formattedValue = formattedMain,
                            unit = settings.unit,
                            fieldLevel = uiState.fieldLevel,
                            normalizedLevel = uiState.normalizedLevel,
                            meterMode = uiState.meterMode,
                            rawAbsoluteMode = settings.rawAbsoluteMode,
                            baselineFormatted = formattedBase,
                            pulseState = pulseState,
                            reduceMotion = uiState.reduceMotion,
                            onLongPressCopy = { onCopyReading(copyString) },
                            onTapUnit = onCycleUnit,
                            digitHeight = 36.dp
                        )
                    },
                    modifier = Modifier.height(heroHeight)
                )

                // Compact Reversed LED Bar & Level Lamps
                LedBarGraph(
                    normalizedLevel = uiState.normalizedLevel,
                    peakHoldNormalized = uiState.peakHoldNormalized
                )
                LevelLampStrip(activeLevel = uiState.fieldLevel)

                // Single Compact Telemetry Row: Rippling Compass + Min/Avg/Max + Rotary Gain Knob
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FieldDirectionCompass(
                        headingDegrees = uiState.headingDegrees,
                        fieldLevel = uiState.fieldLevel,
                        normalizedLevel = uiState.normalizedLevel,
                        pulseState = pulseState,
                        reduceMotion = uiState.reduceMotion,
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

                // Compact 4-button Primary Row
                PrimaryControlRow(
                    uiState = uiState,
                    settings = settings,
                    onToggleHold = onToggleHold,
                    onSetBaseline = onSetBaseline,
                    onToggleMute = onToggleMute,
                    onRequestSave = { showSaveDialog = true }
                )

                // Collapsed Single Compact Row of Secondary Icon Buttons (40dp+ targets)
                SecondaryCompactIconRow(
                    uiState = uiState,
                    settings = settings,
                    onCycleUnit = onCycleUnit,
                    onCycleDisplayTraceMode = onCycleDisplayTraceMode,
                    onOpenToolsSheet = { showToolsSheet = true },
                    onOpenHistory = onOpenHistory,
                    onOpenSettings = onOpenSettings,
                    onOpenInfo = onOpenInfo
                )

                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }

    if (showToolsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showToolsSheet = false },
            sheetState = sheetState,
            containerColor = palette.panelSurface
        ) {
            MeterToolsSheetContent(
                uiState = uiState,
                settings = settings,
                onCycleUnit = onCycleUnit,
                onSelectSensitivity = onSelectSensitivity,
                onToggleMeterMode = onToggleMeterMode,
                onCycleDisplayTraceMode = onCycleDisplayTraceMode,
                onCycleTimeGraphSpeed = onCycleTimeGraphSpeed,
                onSelectSoundMode = onSelectSoundMode,
                onVolumeChange = onVolumeChange,
                onClearStats = {
                    onClearStats()
                    showToolsSheet = false
                },
                onOpenCalibration = {
                    showToolsSheet = false
                    onOpenCalibration()
                },
                onOpenHistory = {
                    showToolsSheet = false
                    onOpenHistory()
                }
            )
        }
    }

    if (showSaveDialog) {
        SaveReadingDialog(
            readingSummary = "$formattedMain ${settings.unit.symbol} (${uiState.meterMode.label}, $uiLevelLabel)",
            onDismiss = { showSaveDialog = false },
            onConfirm = { note ->
                showSaveDialog = false
                onSaveReading(note)
            }
        )
    }
}

@Composable
private fun PrimaryControlRow(
    uiState: MeterUiState,
    settings: UserSettings,
    onToggleHold: () -> Unit,
    onSetBaseline: () -> Unit,
    onToggleMute: () -> Unit,
    onRequestSave: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        TactileHardwareButton(
            label = if (uiState.isHeld) "LIVE" else "HOLD",
            icon = if (uiState.isHeld) Icons.Filled.PlayArrow else Icons.Filled.Pause,
            isActive = uiState.isHeld,
            accentColor = LedAmber,
            onClick = onToggleHold,
            testTag = "btn_hold",
            modifier = Modifier.weight(1f)
        )
        TactileHardwareButton(
            label = "BASE",
            icon = Icons.Filled.CenterFocusStrong,
            isActive = !settings.rawAbsoluteMode && uiState.hasBaseline,
            accentColor = LedGreen,
            onClick = onSetBaseline,
            testTag = "btn_baseline",
            modifier = Modifier.weight(1f)
        )
        TactileHardwareButton(
            label = if (settings.isMuted) "MUTED" else "SOUND",
            icon = if (settings.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
            isActive = !settings.isMuted,
            accentColor = LedGreen,
            onClick = onToggleMute,
            testTag = "btn_mute",
            modifier = Modifier.weight(1f)
        )
        TactileHardwareButton(
            label = "SAVE",
            icon = Icons.Filled.BookmarkAdd,
            onClick = onRequestSave,
            testTag = "btn_save",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SecondaryCompactIconRow(
    uiState: MeterUiState,
    settings: UserSettings,
    onCycleUnit: () -> Unit,
    onCycleDisplayTraceMode: () -> Unit,
    onOpenToolsSheet: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenInfo: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        CompactIconHardwareButton(
            label = "UNIT",
            badgeText = settings.unit.symbol,
            icon = Icons.Filled.Straighten,
            onClick = onCycleUnit,
            testTag = "btn_unit",
            modifier = Modifier.weight(1f)
        )
        CompactIconHardwareButton(
            label = "GRAPH",
            badgeText = when (uiState.displayTraceMode) {
                DisplayTraceMode.ECG -> "ECG"
                DisplayTraceMode.XYZ_SCOPE -> "XYZ"
                DisplayTraceMode.TIME_GRAPH -> "TIME"
            },
            icon = Icons.Filled.ShowChart,
            isActive = uiState.displayTraceMode != DisplayTraceMode.ECG,
            onClick = onCycleDisplayTraceMode,
            testTag = "btn_graph",
            modifier = Modifier.weight(1f)
        )
        CompactIconHardwareButton(
            label = "TOOLS",
            icon = Icons.Filled.Tune,
            isActive = uiState.meterMode == MeterMode.AC,
            accentColor = if (uiState.meterMode == MeterMode.AC) LedAmber else LedGreen,
            onClick = onOpenToolsSheet,
            testTag = "btn_tools_sheet",
            modifier = Modifier.weight(1f)
        )
        CompactIconHardwareButton(
            label = "LOG",
            icon = Icons.Filled.History,
            onClick = onOpenHistory,
            testTag = "btn_history",
            modifier = Modifier.weight(1f)
        )
        CompactIconHardwareButton(
            label = "SET",
            icon = Icons.Filled.Settings,
            onClick = onOpenSettings,
            testTag = "btn_settings",
            modifier = Modifier.weight(1f)
        )
        CompactIconHardwareButton(
            label = "INFO",
            icon = Icons.Filled.Info,
            onClick = onOpenInfo,
            testTag = "btn_info",
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MeterToolsSheetContent(
    uiState: MeterUiState,
    settings: UserSettings,
    onCycleUnit: () -> Unit,
    onSelectSensitivity: (SensitivityMultiplier) -> Unit,
    onToggleMeterMode: () -> Unit,
    onCycleDisplayTraceMode: () -> Unit,
    onCycleTimeGraphSpeed: () -> Unit,
    onSelectSoundMode: (SoundMode) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onClearStats: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val palette = LocalInstrumentPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "INSTRUMENT CONTROLS",
            style = MaterialTheme.typography.titleMedium,
            color = LedGreen
        )

        // Sound mode & volume
        Text("Sound Mode", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SoundMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.soundMode == mode,
                    onClick = { onSelectSoundMode(mode) },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Volume", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            Slider(
                value = settings.volume,
                onValueChange = onVolumeChange,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = LedGreen,
                    activeTrackColor = LedGreen
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("volume_slider")
            )
            Text("${(settings.volume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = LedGreen)
        }

        HorizontalDivider(color = palette.bezelHighlight.copy(alpha = 0.4f))

        // Sensitivity & Mode / Graph speed
        Text("Sensitivity Multiplier", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SensitivityMultiplier.entries.forEach { sens ->
                FilterChip(
                    selected = settings.sensitivity == sens,
                    onClick = { onSelectSensitivity(sens) },
                    label = { Text(sens.label.uppercase(), style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onToggleMeterMode, modifier = Modifier.testTag("btn_mode")) {
                Text("Mode: ${uiState.meterMode.label}")
            }
            OutlinedButton(onClick = onCycleUnit) {
                Text("Unit: ${settings.unit.symbol}")
            }
            OutlinedButton(onClick = onCycleDisplayTraceMode) {
                Text("Trace: ${uiState.displayTraceMode.label}")
            }
            OutlinedButton(onClick = onCycleTimeGraphSpeed) {
                Text("Speed: ${uiState.timeGraphSpeed.label}")
            }
        }

        HorizontalDivider(color = palette.bezelHighlight.copy(alpha = 0.4f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onClearStats,
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_clear")
            ) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("Clear Stats")
            }
            Button(
                onClick = onOpenCalibration,
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_cal")
            ) {
                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("Calibrate")
            }
        }

        OutlinedButton(
            onClick = onOpenHistory,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text("Open Saved Readings Log")
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun NoMagnetometerBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(LedRed.copy(alpha = 0.22f))
            .border(1.25.dp, LedRed, RoundedCornerShape(8.dp))
            .padding(8.dp)
            .testTag("no_magnetometer_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = "No magnetometer",
            tint = LedRed,
            modifier = Modifier.size(20.dp)
        )
        Column {
            Text(
                text = "MAGNETOMETER UNAVAILABLE",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
            Text(
                text = "This device does not report a magnetic field sensor (TYPE_MAGNETIC_FIELD).",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.9f)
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
