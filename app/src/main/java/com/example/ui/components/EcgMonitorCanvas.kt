package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AcAnalysisSnapshot
import com.example.domain.DisplayTraceMode
import com.example.domain.EcgFrameSnapshot
import com.example.domain.FieldLevel
import com.example.domain.MagneticUnit
import com.example.domain.MeterMode
import com.example.domain.SensitivityMultiplier
import com.example.domain.TimeGraphSpeed
import com.example.domain.TimePoint
import com.example.domain.XyzSample
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedGreen
import com.example.ui.theme.LocalInstrumentPalette
import com.example.ui.theme.ScopeAxisX
import com.example.ui.theme.ScopeAxisY
import com.example.ui.theme.ScopeAxisZ
import com.example.ui.theme.TabularReadoutStyle
import com.example.ui.theme.fieldLevelColor
import com.example.ui.theme.fieldLevelDisplayLabel
import com.example.ui.theme.strengthScaleColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/**
 * Hero recessed CRT hardware monitor supporting:
 * 1. ECG mode (60 fps left-to-right phosphor sweep driven by magnetic field strength)
 * 2. XYZ Scope mode (3-channel magnetic vector scope)
 * 3. Time Graph mode (scrolling magnitude chart with 3 speeds: 5s / 15s / 60s)
 * 4. AC Mode FFT & per-axis RMS overlay (for indication only)
 *
 * Colour scale (weak -> strong): Red -> Amber -> Yellow -> Light Green -> Bright Green.
 * Strong/Max fields display a healthy green check badge ("MAX FIELD"), never a red error.
 */
@Composable
fun EcgMonitorPanel(
    ecgFrame: EcgFrameSnapshot,
    fieldLevel: FieldLevel,
    normalizedLevel: Float,
    displayMode: DisplayTraceMode,
    meterMode: MeterMode,
    timeGraphSpeed: TimeGraphSpeed,
    sensitivity: SensitivityMultiplier,
    unit: MagneticUnit,
    xyzTrace: List<XyzSample>,
    timeGraphPoints: List<TimePoint>,
    acAnalysis: AcAnalysisSnapshot,
    calXUt: Float,
    calYUt: Float,
    calZUt: Float,
    isHeld: Boolean,
    pulseState: State<Float>,
    reduceMotion: Boolean,
    onCycleDisplayMode: () -> Unit,
    onCycleGraphSpeed: () -> Unit,
    modifier: Modifier = Modifier,
    bottomDock: @Composable (() -> Unit)? = null
) {
    val palette = LocalInstrumentPalette.current
    val isMaxField = ecgFrame.isOverload || fieldLevel == FieldLevel.OVERLOAD
    val activeTraceColor = fieldLevelColor(fieldLevel)
    val levelLabel = fieldLevelDisplayLabel(fieldLevel)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.panelElevated, palette.panelSurface)
                )
            )
            .border(
                width = 1.75.dp,
                brush = Brush.linearGradient(
                    colors = listOf(palette.bezelHighlight, palette.bezelShadow, palette.bezelHighlight)
                ),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(6.dp)
            .testTag("ecg_monitor_panel")
            .semantics {
                contentDescription = when {
                    meterMode == MeterMode.AC ->
                        "AC Spectrum monitor. Magnetic field strength $levelLabel. Peak ${acAnalysis.dominantFreqHz.toInt()} Hz. For indication only."
                    displayMode == DisplayTraceMode.ECG ->
                        "Magnetic field ECG trace. Strength $levelLabel. Rate ${ecgFrame.bpm.toInt()} pulses per minute."
                    displayMode == DisplayTraceMode.XYZ_SCOPE ->
                        "Three axis magnetic scope display. Strength $levelLabel."
                    else ->
                        "Magnetic field time graph over ${timeGraphSpeed.label}. Strength $levelLabel."
                }
            },
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Inner recessed CRT screen (takes all remaining height in the hero panel)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(9.dp))
                .background(
                    if (isMaxField) {
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF062514), palette.crtBg)
                        )
                    } else {
                        Brush.radialGradient(
                            colors = listOf(palette.crtBg.copy(alpha = 0.94f), palette.crtBg)
                        )
                    }
                )
                .border(
                    width = 1.25.dp,
                    color = if (isMaxField) LedGreen.copy(alpha = 0.72f) else palette.bezelShadow,
                    shape = RoundedCornerShape(9.dp)
                )
        ) {
            // Subtle decorative corner screws on outer CRT bezel
            CornerScrew(modifier = Modifier.align(Alignment.TopStart).padding(3.dp).size(6.dp))
            CornerScrew(modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).size(6.dp))

            // Main Waveform Canvas + Decorative Expanding Heartbeat-Ripple Glow
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 26.dp, bottom = 20.dp, start = 6.dp, end = 6.dp)
            ) {
                // Decorative pulse glow expanding & fading softly behind the waveform
                drawDecorativePulseGlow(
                    pulseProgress = pulseState.value,
                    glowColor = activeTraceColor,
                    normalizedStrength = normalizedLevel,
                    reduceMotion = reduceMotion
                )

                drawOscilloscopeGrid(
                    majorColor = if (isMaxField) Color(0xFF15472B) else palette.crtGridMajor,
                    minorColor = if (isMaxField) Color(0xFF0B2918) else palette.crtGridMinor
                )

                when {
                    meterMode == MeterMode.AC -> {
                        drawAcSpectrumBars(bins = acAnalysis.spectrumBins)
                    }
                    displayMode == DisplayTraceMode.ECG -> {
                        drawEcgSweepTrace(
                            frame = ecgFrame,
                            traceColor = activeTraceColor,
                            normalizedStrength = normalizedLevel
                        )
                    }
                    displayMode == DisplayTraceMode.XYZ_SCOPE -> {
                        drawXyzScopeTraces(
                            samples = xyzTrace,
                            sensitivity = sensitivity
                        )
                    }
                    displayMode == DisplayTraceMode.TIME_GRAPH -> {
                        drawTimeHistoryGraph(
                            points = timeGraphPoints,
                            windowSeconds = timeGraphSpeed.windowSeconds,
                            traceColor = activeTraceColor
                        )
                    }
                }
            }

            // Top overlay bar inside CRT: Mode chip + Sensitivity + MAX FIELD check badge + BPM rate
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(activeTraceColor.copy(alpha = 0.16f))
                            .border(1.dp, activeTraceColor.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                            .clickable(onClick = onCycleDisplayMode)
                            .testTag("crt_mode_chip")
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (meterMode == MeterMode.AC) "AC SPECTRUM" else displayMode.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = activeTraceColor
                        )
                    }

                    Text(
                        text = sensitivity.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )

                    if (meterMode == MeterMode.DC && displayMode == DisplayTraceMode.TIME_GRAPH) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(activeTraceColor.copy(alpha = 0.15f))
                                .border(0.75.dp, activeTraceColor.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                .clickable(onClick = onCycleGraphSpeed)
                                .testTag("graph_speed_chip")
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = timeGraphSpeed.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = activeTraceColor
                            )
                        }
                    }

                    if (isHeld) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(LedAmber.copy(alpha = 0.25f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "HOLD",
                                style = MaterialTheme.typography.labelSmall,
                                color = LedAmber
                            )
                        }
                    }
                }

                // Right side: Green MAX FIELD check badge (never red error!) + pulse rate readout
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isMaxField) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(LedGreen.copy(alpha = 0.22f))
                                .border(1.dp, LedGreen, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("max_field_badge"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Max field reached",
                                tint = LedGreen,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "MAX FIELD",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = LedGreen
                            )
                        }
                    }

                    if (meterMode == MeterMode.AC) {
                        Text(
                            text = String.format(Locale.US, "PEAK %.0f Hz", acAnalysis.dominantFreqHz),
                            style = TabularReadoutStyle.copy(fontSize = 11.sp),
                            color = activeTraceColor
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.testTag("bpm_readout")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = "Signal pulse rate",
                                tint = activeTraceColor,
                                modifier = Modifier.size(12.dp)
                            )
                            val bpmText = if (ecgFrame.bpm <= 0f) "---" else String.format(Locale.US, "%3d", ecgFrame.bpm.toInt())
                            Text(
                                text = "$bpmText BPM",
                                style = TabularReadoutStyle.copy(fontSize = 12.sp),
                                color = activeTraceColor
                            )
                        }
                    }
                }
            }

            // Bottom overlay bar inside CRT: X/Y/Z axis telemetry OR AC RMS + Indication disclaimer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (meterMode == MeterMode.AC) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "RMS X:%.1f Y:%.1f Z:%.1f µT (%.0fHz)",
                            acAnalysis.rmsXUt,
                            acAnalysis.rmsYUt,
                            acAnalysis.rmsZUt,
                            acAnalysis.sampleRateHz
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = activeTraceColor
                    )
                    Text(
                        text = if (acAnalysis.mainsHumDetected) "50/60Hz · INDICATION" else "INDICATION ONLY",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                        color = palette.textSecondary
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AxisInlineLabel("X", calXUt, ScopeAxisX)
                        AxisInlineLabel("Y", calYUt, ScopeAxisY)
                        AxisInlineLabel("Z", calZUt, ScopeAxisZ)
                    }
                    Text(
                        text = unit.symbol,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        // Integrated Gauss Power 7-segment dock right underneath the CRT screen inside the hero bezel
        if (bottomDock != null) {
            bottomDock()
        }
    }
}

private fun DrawScope.drawDecorativePulseGlow(
    pulseProgress: Float,
    glowColor: Color,
    normalizedStrength: Float,
    reduceMotion: Boolean
) {
    val strength = normalizedStrength.coerceIn(0f, 1f)
    val baseAlpha = 0.08f + strength * 0.24f
    val c = Offset(size.width * 0.5f, size.height * 0.56f)

    if (reduceMotion) {
        val staticR = size.maxDimension * (0.36f + strength * 0.22f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = baseAlpha * 0.85f), Color.Transparent),
                center = c,
                radius = staticR.coerceAtLeast(1f)
            ),
            radius = staticR.coerceAtLeast(1f),
            center = c
        )
        return
    }

    // Soft ambient core glow + outward expanding & fading ripple wave
    val expandR = size.maxDimension * (0.18f + pulseProgress * (0.48f + strength * 0.24f))
    val rippleAlpha = ((1f - pulseProgress) * baseAlpha * 1.15f).coerceIn(0f, 0.36f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                glowColor.copy(alpha = rippleAlpha),
                glowColor.copy(alpha = rippleAlpha * 0.35f),
                Color.Transparent
            ),
            center = c,
            radius = expandR.coerceAtLeast(1f)
        ),
        radius = expandR.coerceAtLeast(1f),
        center = c
    )
}

@Composable
private fun AxisInlineLabel(axis: String, valueUt: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = String.format(Locale.US, "%s:%+5.1f", axis, valueUt),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
            color = color
        )
    }
}

private fun DrawScope.drawOscilloscopeGrid(
    majorColor: Color,
    minorColor: Color
) {
    val w = size.width
    val h = size.height
    val cols = 10
    val rows = 6

    for (c in 0..(cols * 2)) {
        val x = w * c / (cols * 2f)
        drawLine(
            color = if (c % 2 == 0) majorColor else minorColor,
            start = Offset(x, 0f),
            end = Offset(x, h),
            strokeWidth = if (c % 2 == 0) 1.0f else 0.55f
        )
    }
    for (r in 0..(rows * 2)) {
        val y = h * r / (rows * 2f)
        drawLine(
            color = if (r % 2 == 0) majorColor else minorColor,
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = if (r == rows) 1.3f else if (r % 2 == 0) 0.95f else 0.55f
        )
    }
}

private fun DrawScope.drawEcgSweepTrace(
    frame: EcgFrameSnapshot,
    traceColor: Color,
    normalizedStrength: Float
) {
    val samples = frame.samples
    val n = samples.size
    if (n < 2) return

    val w = size.width
    val h = size.height
    val baselineY = h * 0.62f
    val verticalGain = h * 0.52f
    val dx = w / (n - 1).toFloat()

    val head = ((frame.writeIndex - 1) + n) % n
    val gapSlots = 12
    val glowStrokeWidth = 6.5f + normalizedStrength.coerceIn(0f, 1f) * 5.0f
    val glowAlphaFactor = 0.24f + normalizedStrength.coerceIn(0f, 1f) * 0.22f

    for (i in 0 until n - 1) {
        val age = ((head - i) + n) % n
        val nextAge = ((head - (i + 1)) + n) % n
        if (age > n - gapSlots || nextAge > n - gapSlots || i == head) continue

        val freshness = (1f - (age.toFloat() / (n - gapSlots).toFloat())).coerceIn(0.08f, 1f)
        val alpha = freshness * freshness * 0.92f + 0.08f

        val x1 = i * dx
        val y1 = (baselineY - samples[i] * verticalGain).coerceIn(3f, h - 3f)
        val x2 = (i + 1) * dx
        val y2 = (baselineY - samples[i + 1] * verticalGain).coerceIn(3f, h - 3f)

        drawLine(
            color = traceColor.copy(alpha = alpha * glowAlphaFactor),
            start = Offset(x1, y1),
            end = Offset(x2, y2),
            strokeWidth = glowStrokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = traceColor.copy(alpha = alpha),
            start = Offset(x1, y1),
            end = Offset(x2, y2),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
    }

    val headX = head * dx
    val headY = (baselineY - samples[head] * verticalGain).coerceIn(3f, h - 3f)
    drawCircle(
        color = traceColor.copy(alpha = 0.48f),
        radius = 10f,
        center = Offset(headX, headY)
    )
    drawCircle(
        color = Color.White,
        radius = 3.5f,
        center = Offset(headX, headY)
    )
}

private fun DrawScope.drawXyzScopeTraces(
    samples: List<XyzSample>,
    sensitivity: SensitivityMultiplier
) {
    if (samples.size < 2) return
    val w = size.width
    val h = size.height
    val midY = h * 0.5f
    val maxScaleUt = (350f / sensitivity.factor).coerceAtLeast(15f)
    val dx = w / (samples.size - 1).coerceAtLeast(1)

    fun buildPath(selector: (XyzSample) -> Float): Path {
        val path = Path()
        samples.forEachIndexed { idx, s ->
            val x = idx * dx
            val norm = (selector(s) / maxScaleUt).coerceIn(-1f, 1f)
            val y = (midY - norm * (h * 0.45f)).coerceIn(3f, h - 3f)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        return path
    }

    drawPath(
        path = buildPath { it.xUt },
        color = ScopeAxisX,
        style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = buildPath { it.yUt },
        color = ScopeAxisY,
        style = Stroke(
            width = 2.4f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f))
        )
    )
    drawPath(
        path = buildPath { it.zUt },
        color = ScopeAxisZ,
        style = Stroke(
            width = 2.4f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 5f))
        )
    )
}

private fun DrawScope.drawTimeHistoryGraph(
    points: List<TimePoint>,
    windowSeconds: Float,
    traceColor: Color
) {
    if (points.size < 2) return
    val now = points.last().timestampMillis
    val windowMs = (windowSeconds * 1000f).toLong()
    val cutoff = now - windowMs
    val visible = points.filter { it.timestampMillis >= cutoff }
    if (visible.size < 2) return

    val w = size.width
    val h = size.height
    val maxVal = max(25f, visible.maxOf { abs(it.valueUt) } * 1.15f)

    val linePath = Path()
    val fillPath = Path()

    visible.forEachIndexed { index, pt ->
        val fracX = ((pt.timestampMillis - cutoff).toFloat() / windowMs.toFloat()).coerceIn(0f, 1f)
        val x = fracX * w
        val fracY = (pt.valueUt / maxVal).coerceIn(0f, 1f)
        val y = (h - 4f) - fracY * (h - 10f)
        if (index == 0) {
            linePath.moveTo(x, y)
            fillPath.moveTo(x, h)
            fillPath.lineTo(x, y)
        } else {
            linePath.lineTo(x, y)
            fillPath.lineTo(x, y)
        }
    }
    fillPath.lineTo(w, h)
    fillPath.close()

    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(traceColor.copy(alpha = 0.28f), traceColor.copy(alpha = 0.02f))
        )
    )
    drawPath(
        path = linePath,
        color = traceColor.copy(alpha = 0.35f),
        style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = linePath,
        color = traceColor,
        style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * Spectrum bars use the reversed strength colour ramp: weak bars = red/amber, strong bars = bright green.
 */
private fun DrawScope.drawAcSpectrumBars(
    bins: List<Float>
) {
    if (bins.isEmpty()) return
    val w = size.width
    val h = size.height
    val count = bins.size
    val gap = 3f
    val barW = ((w - gap * (count - 1)) / count).coerceAtLeast(2f)

    bins.forEachIndexed { idx, mag ->
        val clamped = mag.coerceIn(0f, 1f)
        val barH = (clamped * (h - 6f)).coerceAtLeast(2f)
        val x = idx * (barW + gap)
        val y = h - barH
        val barColor = strengthScaleColor(clamped)
        drawRoundRect(
            color = barColor.copy(alpha = 0.88f),
            topLeft = Offset(x, y),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }
}
