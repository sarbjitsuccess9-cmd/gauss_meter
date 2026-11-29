package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserSettings
import com.example.domain.AppLanguage
import com.example.domain.InstrumentTheme
import com.example.domain.MagneticUnit
import com.example.domain.SensitivityMultiplier
import com.example.domain.SoundMode
import com.example.ui.theme.LedGreen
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

    var expandMeasurement by rememberSaveable { mutableStateOf(true) }
    var expandAudioAlert by rememberSaveable { mutableStateOf(true) }
    var expandDisplay by rememberSaveable { mutableStateOf(false) }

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
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Section 1: Measurement & Smoothing (collapsible)
            CollapsibleSettingsSection(
                title = "MEASUREMENT & SMOOTHING",
                summary = "${settings.unit.symbol} · ${settings.sensitivity.label.uppercase()} · τ ${String.format(Locale.US, "%.2fs", settings.timeConstantSec)}",
                expanded = expandMeasurement,
                onToggle = { expandMeasurement = !expandMeasurement },
                testTag = "section_measurement"
            ) {
                CompactChipGroupRow(label = "Unit") {
                    MagneticUnit.entries.forEach { u ->
                        FilterChip(
                            selected = settings.unit == u,
                            onClick = { onSelectUnit(u) },
                            label = { Text(u.symbol, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.height(34.dp)
                        )
                    }
                }
                CompactChipGroupRow(label = "Sensitivity") {
                    SensitivityMultiplier.entries.forEach { s ->
                        FilterChip(
                            selected = settings.sensitivity == s,
                            onClick = { onSelectSensitivity(s) },
                            label = { Text(s.label.uppercase(), style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.height(34.dp)
                        )
                    }
                }
                CompactSliderRow(
                    title = "Smoothing (τ)",
                    valueLabel = String.format(Locale.US, "%.2f s", settings.timeConstantSec),
                    value = settings.timeConstantSec,
                    range = 0f..1.5f,
                    onValueChange = onTimeConstantChange
                )
                CompactChipGroupRow(label = "Refresh") {
                    listOf(20, 50, 100, 250).forEach { ms ->
                        FilterChip(
                            selected = settings.updateIntervalMs == ms,
                            onClick = { onUpdateIntervalChange(ms) },
                            label = { Text("${ms}ms", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.height(34.dp)
                        )
                    }
                }
                CompactSwitchRow(
                    title = "Raw absolute magnitude",
                    subtitle = "Total magnitude instead of |magnitude − baseline|",
                    checked = settings.rawAbsoluteMode,
                    onCheckedChange = onRawAbsoluteChange
                )
                CompactSwitchRow(
                    title = "Uncalibrated magnetometer",
                    subtitle = if (hasUncalibratedSensor) "TYPE_MAGNETIC_FIELD_UNCALIBRATED" else "Unsupported on device",
                    checked = settings.useUncalibratedSensor,
                    enabled = hasUncalibratedSensor,
                    onCheckedChange = onUncalibratedSensorChange
                )
            }

            // Section 2: Audio & Strong-field alert (collapsible)
            CollapsibleSettingsSection(
                title = "AUDIO & STRONG-FIELD ALERT",
                summary = "${settings.soundMode.label} · Alert ${settings.alarmThresholdUt.toInt()} µT",
                expanded = expandAudioAlert,
                onToggle = { expandAudioAlert = !expandAudioAlert },
                testTag = "section_audio_alert"
            ) {
                CompactChipGroupRow(label = "Tone") {
                    SoundMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.soundMode == mode,
                            onClick = { onSoundModeChange(mode) },
                            label = {
                                Text(
                                    when (mode) {
                                        SoundMode.CONTINUOUS -> "Glide"
                                        SoundMode.HEARTBEAT_BEEP -> "Beep"
                                        SoundMode.GEIGER_TICK -> "Geiger"
                                        SoundMode.OFF -> "Off"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.height(34.dp)
                        )
                    }
                }
                CompactSliderRow(
                    title = "Volume",
                    valueLabel = "${(settings.volume * 100).toInt()}%",
                    value = settings.volume,
                    range = 0f..1f,
                    onValueChange = onVolumeChange
                )
                CompactSliderRow(
                    title = "Silence floor",
                    valueLabel = String.format(Locale.US, "%.1f µT", settings.soundThresholdUt),
                    value = settings.soundThresholdUt,
                    range = 0f..50f,
                    onValueChange = onSoundThresholdChange
                )
                CompactSliderRow(
                    title = "Strong-field alert limit",
                    valueLabel = String.format(Locale.US, "%.0f µT (%.2f G)", settings.alarmThresholdUt, settings.alarmThresholdUt / 100f),
                    value = settings.alarmThresholdUt,
                    range = 40f..1500f,
                    onValueChange = onAlarmThresholdChange
                )
                CompactSwitchRow(
                    title = "Strong-field alert vibration",
                    subtitle = "Pulse vibrator when field exceeds alert limit",
                    checked = settings.vibrationAlarm,
                    onCheckedChange = onVibrationAlarmChange
                )
                CompactSwitchRow(
                    title = "Strong-field alert flashlight",
                    subtitle = if (isFlashlightAvailable) "Torch blink (zero camera permission)" else "No flash hardware detected",
                    checked = settings.flashlightAlarm,
                    enabled = isFlashlightAvailable,
                    onCheckedChange = onFlashlightAlarmChange
                )
            }

            // Section 3: Display, Theme & Language (collapsible)
            CollapsibleSettingsSection(
                title = "DISPLAY & PREFERENCES",
                summary = "${settings.theme.label} · ${settings.language.label}",
                expanded = expandDisplay,
                onToggle = { expandDisplay = !expandDisplay },
                testTag = "section_display"
            ) {
                CompactSwitchRow(
                    title = "Keep screen on",
                    subtitle = "Prevent sleep while monitoring",
                    checked = settings.keepScreenOn,
                    onCheckedChange = onKeepScreenOnChange
                )
                CompactChipGroupRow(label = "Theme") {
                    InstrumentTheme.entries.forEach { t ->
                        FilterChip(
                            selected = settings.theme == t,
                            onClick = { onThemeChange(t) },
                            label = { Text(t.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.height(34.dp)
                        )
                    }
                }
                CompactChipGroupRow(label = "Language") {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.height(34.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsibleSettingsSection(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val palette = LocalInstrumentPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.panelSurface)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 44.dp)
                .clickable(role = Role.Button, onClick = onToggle)
                .testTag(testTag)
                .semantics {
                    contentDescription = "$title section, ${if (expanded) "expanded" else "collapsed"}. $summary"
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                    color = LedGreen
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                    color = palette.textSecondary
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = palette.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HorizontalDivider(color = palette.bezelHighlight.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(2.dp))
                content()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactChipGroupRow(
    label: String,
    chips: @Composable () -> Unit
) {
    val palette = LocalInstrumentPalette.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = palette.textSecondary
        )
        Spacer(modifier = Modifier.height(3.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            chips()
        }
    }
}

@Composable
private fun CompactSliderRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val palette = LocalInstrumentPalette.current
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), color = palette.textPrimary)
            Text(valueLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = LedGreen)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.height(30.dp)
        )
    }
}

@Composable
private fun CompactSwitchRow(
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
            .defaultMinSize(minHeight = 40.dp)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = palette.textSecondary)
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange
        )
    }
}
