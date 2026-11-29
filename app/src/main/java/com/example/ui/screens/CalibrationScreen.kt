package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.AxisCalibration
import com.example.domain.SensorAccuracyState
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedGreen
import com.example.ui.theme.LedRed
import com.example.ui.theme.LocalInstrumentPalette
import com.example.ui.theme.ScopeAxisX
import com.example.ui.theme.ScopeAxisY
import com.example.ui.theme.ScopeAxisZ
import com.example.viewmodel.MeterUiState
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalibrationScreen(
    uiState: MeterUiState,
    calibration: AxisCalibration,
    onApplyOnePoint: (Float, Float, Float) -> Unit,
    onApplyTwoPoint: (
        Float, Float, Float,
        Float, Float, Float,
        Float, Float, Float,
        Float, Float, Float
    ) -> Unit,
    onResetCalibration: () -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalInstrumentPalette.current

    // 1-point reference fields
    var ref1X by remember { mutableStateOf("0.0") }
    var ref1Y by remember { mutableStateOf("0.0") }
    var ref1Z by remember { mutableStateOf("0.0") }

    // 2-point captured Point 1 + Reference 2 fields
    var pt1Captured by remember { mutableStateOf<Triple<Float, Float, Float>?>(null) }
    var ref2X by remember { mutableStateOf("50.0") }
    var ref2Y by remember { mutableStateOf("50.0") }
    var ref2Z by remember { mutableStateOf("50.0") }

    Scaffold(
        containerColor = palette.chassisBg,
        topBar = {
            TopAppBar(
                title = { Text("Sensor Calibration", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("cal_back_btn")) {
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
            // Section 1: Figure-8 Calibration Guide + Live Accuracy Status
            SectionCard(title = "FIGURE-8 COMPASS CALIBRATION") {
                Text(
                    text = "Slowly rotate your phone through a smooth 3D figure-8 pattern in the air away from metal desks or magnets until sensor accuracy reaches HIGH.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                FigureEightDiagram(
                    reduceMotion = uiState.reduceMotion,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                val accColor = when (uiState.sensorAccuracy) {
                    SensorAccuracyState.HIGH -> LedGreen
                    SensorAccuracyState.MEDIUM -> palette.traceAccent
                    SensorAccuracyState.LOW -> LedAmber
                    else -> LedRed
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SENSOR ACCURACY",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                    Text(
                        text = uiState.sensorAccuracy.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = accColor
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { uiState.sensorAccuracy.qualityFraction },
                    color = accColor,
                    trackColor = palette.bezelHighlight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            // Section 2: Live Raw vs Calibrated Per-Axis Readout
            SectionCard(title = "LIVE AXIS TELEMETRY (µT)") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    AxisCalReadout("X", uiState.rawXUt, uiState.calXUt, ScopeAxisX)
                    AxisCalReadout("Y", uiState.rawYUt, uiState.calYUt, ScopeAxisY)
                    AxisCalReadout("Z", uiState.rawZUt, uiState.calZUt, ScopeAxisZ)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (calibration.isCalibrated) {
                        String.format(
                            Locale.US,
                            "Active Offset: (%.1f, %.1f, %.1f) µT · Gain: (%.2f, %.2f, %.2f)",
                            calibration.offsetX, calibration.offsetY, calibration.offsetZ,
                            calibration.scaleX, calibration.scaleY, calibration.scaleZ
                        )
                    } else {
                        "Factory Default (Offset 0.0 µT, Gain 1.00×)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.traceAccent
                )
            }

            // Section 3: 1-Point Calibration
            SectionCard(title = "1-POINT OFFSET CALIBRATION") {
                Text(
                    text = "Place the phone in a known reference field (e.g. 0 µT shielded box or known Earth axis reference) and enter target values in µT.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AxisInputField("Ref X (µT)", ref1X, { ref1X = it }, Modifier.weight(1f))
                    AxisInputField("Ref Y (µT)", ref1Y, { ref1Y = it }, Modifier.weight(1f))
                    AxisInputField("Ref Z (µT)", ref1Z, { ref1Z = it }, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onApplyOnePoint(
                            ref1X.toFloatOrNull() ?: 0f,
                            ref1Y.toFloatOrNull() ?: 0f,
                            ref1Z.toFloatOrNull() ?: 0f
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_apply_one_point")
                ) {
                    Text("Capture & Save 1-Point Calibration")
                }
            }

            // Section 4: 2-Point Calibration (Offset + Gain)
            SectionCard(title = "2-POINT OFFSET & GAIN CALIBRATION") {
                Text(
                    text = "Step 1: Capture Point 1 using Reference 1 values above. Step 2: Move to Reference 2 field and apply 2-point fit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        pt1Captured = Triple(uiState.rawXUt, uiState.rawYUt, uiState.rawZUt)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_capture_pt1")
                ) {
                    Text(
                        if (pt1Captured == null) {
                            "Step 1: Capture Point 1 Live Sample"
                        } else {
                            String.format(
                                Locale.US,
                                "Point 1 Captured (%.1f, %.1f, %.1f) — Recapture",
                                pt1Captured!!.first, pt1Captured!!.second, pt1Captured!!.third
                            )
                        }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AxisInputField("Ref2 X", ref2X, { ref2X = it }, Modifier.weight(1f))
                    AxisInputField("Ref2 Y", ref2Y, { ref2Y = it }, Modifier.weight(1f))
                    AxisInputField("Ref2 Z", ref2Z, { ref2Z = it }, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    enabled = pt1Captured != null,
                    onClick = {
                        val p1 = pt1Captured ?: return@Button
                        onApplyTwoPoint(
                            p1.first, p1.second, p1.third,
                            ref1X.toFloatOrNull() ?: 0f,
                            ref1Y.toFloatOrNull() ?: 0f,
                            ref1Z.toFloatOrNull() ?: 0f,
                            uiState.rawXUt, uiState.rawYUt, uiState.rawZUt,
                            ref2X.toFloatOrNull() ?: 50f,
                            ref2Y.toFloatOrNull() ?: 50f,
                            ref2Z.toFloatOrNull() ?: 50f
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_apply_two_point")
                ) {
                    Text("Step 2: Capture Point 2 & Save 2-Point Calibration")
                }
            }

            // Reset button
            OutlinedButton(
                onClick = {
                    pt1Captured = null
                    onResetCalibration()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_reset_calibration")
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text("Reset Per-Axis Calibration to Default")
            }
        }
    }
}

@Composable
private fun FigureEightDiagram(
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalInstrumentPalette.current
    val transition = rememberInfiniteTransition(label = "fig8")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val tDot = if (reduceMotion) 0.8f else phase

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.crtBg)
            .border(1.dp, palette.bezelHighlight, RoundedCornerShape(10.dp))
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width * 0.36f
        val ry = size.height * 0.34f

        val path = Path()
        val steps = 80
        for (i in 0..steps) {
            val t = (i.toFloat() / steps) * (2.0 * PI).toFloat()
            val x = cx + rx * sin(t)
            val y = cy + ry * sin(2f * t)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = palette.traceAccent.copy(alpha = 0.45f),
            style = Stroke(width = 4f, cap = StrokeCap.Round)
        )

        val dotX = cx + rx * sin(tDot)
        val dotY = cy + ry * sin(2f * tDot)
        drawCircle(
            color = palette.traceAccent.copy(alpha = 0.35f),
            radius = 14f,
            center = Offset(dotX, dotY)
        )
        drawCircle(
            color = palette.traceAccent,
            radius = 6.5f,
            center = Offset(dotX, dotY)
        )
    }
}

@Composable
private fun AxisCalReadout(axis: String, raw: Float, cal: Float, color: androidx.compose.ui.graphics.Color) {
    val palette = LocalInstrumentPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(axis, style = MaterialTheme.typography.labelLarge, color = color)
        Text(
            text = String.format(Locale.US, "Raw %+.1f", raw),
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )
        Text(
            text = String.format(Locale.US, "Cal %+.1f", cal),
            style = MaterialTheme.typography.labelMedium,
            color = palette.textPrimary
        )
    }
}

@Composable
private fun AxisInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

@Composable
internal fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = LocalInstrumentPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.panelSurface)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = palette.traceAccent
        )
        Spacer(modifier = Modifier.height(8.dp))
        content()
    }
}
