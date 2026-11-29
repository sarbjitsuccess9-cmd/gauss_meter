package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.UserSettings
import com.example.domain.AppLanguage
import com.example.domain.InstrumentTheme
import com.example.domain.MagneticUnit
import com.example.domain.SensitivityMultiplier
import com.example.domain.SoundMode
import com.example.ui.theme.LocalInstrumentPalette
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    hasUncalibratedSensor: Boolean,
    isFlashlightAvailable: Boolean,
    onSelectUnit: (MagneticUnit) -> Unit,
    onSelectSensitivity: (SensitivityMultiplier) -> Unit,
    onTimeConstantChange: (Float) -> Unit,
    onUpdateIntervalChange: (Int) -> Unit,
    onRawAbsoluteChange: (Boolean) -> Unit,
    onUncalibratedSensorChange: (Boolean) -> Unit,
    onSoundModeChange: (SoundMode) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSoundThresholdChange: (Float) -> Unit,
    onAlarmThresholdChange: (Float) -> Unit,
    onVibrationAlarmChange: (Boolean) -> Unit,
    onFlashlightAlarmChange: (Boolean) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onThemeChange: (InstrumentTheme) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalInstrumentPalette.current

    Scaffold(
        containerColor = palette.chassisBg,
        topBar = {
            TopAppBar(
                title = { Text("Instrument Settings", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.panelSurface,
                    titleContentColor = palette.textPrimary,
                    navigationIconContentColor = palette.textPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Measurement & Signal Processing
            SectionCard(title = "MEASUREMENT & SMOOTHING") {
                Text("Display Unit", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MagneticUnit.entries.forEach { u ->
                        FilterChip(
                            selected = settings.unit == u,
                            onClick = { onSelectUnit(u) },
                            label = { Text(u.displayName) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("ECG Sensitivity Multiplier", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SensitivityMultiplier.entries.forEach { s ->
                        FilterChip(
                            selected = settings.sensitivity == s,
                            onClick = { onSelectSensitivity(s) },
                            label = { Text(s.label.uppercase()) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                SliderRow(
                    title = "Low-Pass Filter Time Constant (τ)",
                    valueLabel = String.format(Locale.US, "%.2f s", settings.timeConstantSec),
                    value = settings.timeConstantSec,
                    range = 0f..1.5f,
                    onValueChange = onTimeConstantChange
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text("Numeric Readout Update Interval", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(20, 50, 100, 250).forEach { ms ->
                        FilterChip(
                            selected = settings.updateIntervalMs == ms,
                            onClick = { onUpdateIntervalChange(ms) },
                            label = { Text("${ms} ms") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                SettingSwitchRow(
                    title = "Raw Absolute Magnitude",
                    subtitle = "Show total field magnitude instead of |magnitude - baseline|",
                    checked = settings.rawAbsoluteMode,
                    onCheckedChange = onRawAbsoluteChange
                )
                SettingSwitchRow(
                    title = "Uncalibrated Magnetometer (Raw Sensor)",
                    subtitle = if (hasUncalibratedSensor) {
                        "Use TYPE_MAGNETIC_FIELD_UNCALIBRATED without hard-iron bias subtraction"
                    } else {
                        "Not supported by this device hardware"
                    },
                    checked = settings.useUncalibratedSensor,
                    enabled = hasUncalibratedSensor,
                    onCheckedChange = onUncalibratedSensorChange
                )
            }

            // Sound Synthesizer & Alarms
            SectionCard(title = "AUDIO SYNTHESIZER & ALARMS") {
                Text("Tone Mode", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SoundMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.soundMode == mode,
                            onClick = { onSoundModeChange(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                SliderRow(
                    title = "Synthesizer Volume",
                    valueLabel = "${(settings.volume * 100).toInt()}%",
                    value = settings.volume,
                    range = 0f..1f,
                    onValueChange = onVolumeChange
                )
                SliderRow(
                    title = "Silence Floor Threshold",
                    valueLabel = String.format(Locale.US, "%.1f µT", settings.soundThresholdUt),
                    value = settings.soundThresholdUt,
                    range = 0f..50f,
                    onValueChange = onSoundThresholdChange
                )
                SliderRow(
                    title = "Alarm Limit Threshold",
                    valueLabel = String.format(Locale.US, "%.0f µT (%.2f G)", settings.alarmThresholdUt, settings.alarmThresholdUt / 100f),
                    value = settings.alarmThresholdUt,
                    range = 40f..1500f,
                    onValueChange = onAlarmThresholdChange
                )
                SettingSwitchRow(
                    title = "Vibration Pulses on Alarm",
                    subtitle = "Pulse device vibrator when field crosses alarm limit",
                    checked = settings.vibrationAlarm,
                    onCheckedChange = onVibrationAlarmChange
                )
                SettingSwitchRow(
                    title = "Flashlight Blink on Alarm",
                    subtitle = if (isFlashlightAvailable) {
                        "Uses CameraManager torch API (no camera permission needed)"
                    } else {
                        "Camera flash hardware not detected on this device"
                    },
                    checked = settings.flashlightAlarm,
                    enabled = isFlashlightAvailable,
                    onCheckedChange = onFlashlightAlarmChange
                )
            }

            // Display, Theme & Language
            SectionCard(title = "DISPLAY & PREFERENCES") {
                SettingSwitchRow(
                    title = "Keep Screen On",
                    subtitle = "Prevent screen sleep while actively monitoring magnetic fields",
                    checked = settings.keepScreenOn,
                    onCheckedChange = onKeepScreenOnChange
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text("Instrument Theme", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InstrumentTheme.entries.forEach { t ->
                        FilterChip(
                            selected = settings.theme == t,
                            onClick = { onThemeChange(t) },
                            label = { Text(t.label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Preferred Language", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.label) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val palette = LocalInstrumentPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = palette.traceAccent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    val palette = LocalInstrumentPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}
