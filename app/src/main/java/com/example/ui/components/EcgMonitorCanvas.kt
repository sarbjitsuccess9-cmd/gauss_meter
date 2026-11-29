package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.domain.MagneticMath
import com.example.domain.MagneticUnit
import com.example.domain.MeterMode
import com.example.domain.SensitivityMultiplier
import com.example.domain.TimeGraphSpeed
import com.example.domain.TimePoint
import com.example.domain.XyzSample
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedGreen
import com.example.ui.theme.LedRed
import com.example.ui.theme.LedYellow
import com.example.ui.theme.LocalInstrumentPalette
import com.example.ui.theme.ScopeAxisX
import com.example.ui.theme.ScopeAxisY
import com.example.ui.theme.ScopeAxisZ
import com.example.ui.theme.TabularReadoutStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/**
 * Recessed CRT hardware oscilloscope monitor supporting:
 * 1. ECG mode (60 fps left-to-right phosphor sweep PQRST heartbeat trace + live BPM readout)
 * 2. XYZ Scope mode (3-channel magnetic vector scope)
 * 3. Time Graph mode (scrolling magnitude chart with 3 speeds: 5s / 15s / 60s)
 * 4. AC Mode FFT & per-axis RMS overlay (for indication only)
 */
@Composable
fun EcgMonitorPanel(
    ecgFrame: EcgFrameSnapshot,
    fieldLevel: FieldLevel,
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
    alarmBlinkOn: Boolean,
    onCycleDisplayMode: () -> Unit,
    onCycleGraphSpeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalInstrumentPalette.current
    val isOverload = ecgFrame.isOverload
    val isLowBad = fieldLevel == FieldLevel.NORMAL || fieldLevel == FieldLevel.LOW
    val activeTraceColor = when (fieldLevel) {
        FieldLevel.NORMAL -> LedRed
        FieldLevel.LOW -> LedAmber
        FieldLevel.MEDIUM -> LedYellow
        FieldLevel.HIGH, FieldLevel.DANGER, FieldLevel.OVERLOAD -> palette.traceAccent
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.panelElevated, palette.panelSurface)
                )
            )
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(palette.bezelHighlight, palette.bezelShadow, palette.bezelHighlight)
                ),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(8.dp)
            .testTag("ecg_monitor_panel")
            .semantics {
                contentDescription = when {
                    meterMode == MeterMode.AC ->
                        "AC Spectrum monitor. Dominant frequency ${acAnalysis.dominantFreqHz.toInt()} Hz. For indication only."
                    displayMode == DisplayTraceMode.ECG ->
                        "ECG magnetic monitor. Rate ${ecgFrame.bpm.toInt()} beats per minute. ${if (isOverload) "Overload warning" else ""}"
                    displayMode == DisplayTraceMode.XYZ_SCOPE ->
                        "Three axis magnetic scope display"
                    else ->
                        "Magnetic field time graph over ${timeGraphSpeed.label}"
                }
            }
    ) {
        // 4 corner screws on bezel frame
        CornerScrew(modifier = Modifier.align(Alignment.TopStart).size(8.dp))
        CornerScrew(modifier = Modifier.align(Alignment.TopEnd).size(8.dp))
        CornerScrew(modifier = Modifier.align(Alignment.BottomStart).size(8.dp))
        CornerScrew(modifier = Modifier.align(Alignment.BottomEnd).size(8.dp))

        // Inner recessed CRT screen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (isLowBad) {
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF1F0909), Color(0xFF0E0404))
                        )
                    } else {
                        Brush.radialGradient(
                            colors = listOf(palette.crtBg.copy(alpha = 0.92f), palette.crtBg)
                        )
                    }
                )
                .border(
                    width = 1.5.dp,
                    color = if (isLowBad) LedRed.copy(alpha = 0.55f) else palette.bezelShadow,
                    shape = RoundedCornerShape(10.dp)
                )
        ) {
            // Main Waveform Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 28.dp, bottom = 22.dp, start = 6.dp, end = 6.dp)
            ) {
                drawOscilloscopeGrid(
                    majorColor = if (isLowBad) Color(0xFF361414) else palette.crtGridMajor,
                    minorColor = if (isLowBad) Color(0xFF1F0A0A) else palette.crtGridMinor
                )

                when {
                    meterMode == MeterMode.AC -> {
                        drawAcSpectrumBars(
                            bins = acAnalysis.spectrumBins,
                            accent = if (acAnalysis.mainsHumDetected) LedAmber else activeTraceColor
                        )
                    }
                    displayMode == DisplayTraceMode.ECG -> {
                        drawEcgSweepTrace(
                            frame = ecgFrame,
                            traceColor = activeTraceColor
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

            // Top overlay bar inside CRT: Label + Mode switch + Live BPM + Overload Tag
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Screen title badge (tappable to cycle trace mode)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(activeTraceColor.copy(alpha = 0.16f))
                            .border(1.dp, activeTraceColor.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                            .clickable(onClick = onCycleDisplayMode)
                            .testTag("crt_mode_chip")
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (meterMode == MeterMode.AC) "AC SPECTRUM" else displayMode.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = activeTraceColor
                        )
                    }

                    // Sensitivity tag
                    Text(
                        text = sensitivity.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )

                    // Time graph speed switcher when in TIME_GRAPH
                    if (meterMode == MeterMode.DC && displayMode == DisplayTraceMode.TIME_GRAPH) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.warningAmber.copy(alpha = 0.18f))
                                .border(0.75.dp, palette.warningAmber.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                .clickable(onClick = onCycleGraphSpeed)
                                .testTag("graph_speed_chip")
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "WIN ${timeGraphSpeed.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.warningAmber
                            )
                        }
                    }

                    if (isHeld) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(LedAmber.copy(alpha = 0.25f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "HOLD",
                                style = MaterialTheme.typography.labelSmall,
                                color = LedAmber
                            )
                        }
                    }
                }

                // Right side: Flashing OVERLOAD tag OR Live BPM-style pulse readout
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isOverload) {
                        val badgeAlpha = if (alarmBlinkOn) 1f else 0.35f
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(LedRed.copy(alpha = badgeAlpha))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("overload_badge"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "Sensor overload",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "OVERLOAD",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }

                    if (meterMode == MeterMode.AC) {
                        Text(
                            text = String.format(Locale.US, "PEAK %.0f Hz", acAnalysis.dominantFreqHz),
                            style = TabularReadoutStyle.copy(fontSize = 12.sp),
                            color = if (acAnalysis.mainsHumDetected) LedAmber else activeTraceColor
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.testTag("bpm_readout")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = "Pulse rate",
                                tint = if (ecgFrame.bpm > 0f) activeTraceColor else palette.textSecondary.copy(alpha = 0.4f),
                                modifier = Modifier.size(12.dp)
                            )
                            val bpmText = if (ecgFrame.bpm <= 0f) "---" else String.format(Locale.US, "%3d", ecgFrame.bpm.toInt())
                            Text(
                                text = "$bpmText BPM",
                                style = TabularReadoutStyle.copy(fontSize = 13.sp),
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
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (meterMode == MeterMode.AC) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "RMS X:%.1f Y:%.1f Z:%.1f µT  (Fs:%.0fHz)",
                            acAnalysis.rmsXUt,
                            acAnalysis.rmsYUt,
                            acAnalysis.rmsZUt,
                            acAnalysis.sampleRateHz
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = activeTraceColor
                    )
                    Text(
                        text = if (acAnalysis.mainsHumDetected) "50/60Hz HUM · INDICATION ONLY" else "INDICATION ONLY",
                        style = MaterialTheme.typography.labelSmall,
                        color = LedAmber
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AxisInlineLabel("X", calXUt, ScopeAxisX)
                        AxisInlineLabel("Y", calYUt, ScopeAxisY)
                        AxisInlineLabel("Z", calZUt, ScopeAxisZ)
                    }
                    Text(
                        text = "UNIT ${unit.symbol}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun AxisInlineLabel(axis: String, valueUt: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = String.format(Locale.US, "%s:%+6.1f", axis, valueUt),
            style = MaterialTheme.typography.labelSmall,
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

    // Minor subdivisions
    for (c in 0..(cols * 2)) {
        val x = w * c / (cols * 2f)
        drawLine(
            color = if (c % 2 == 0) majorColor else minorColor,
            start = Offset(x, 0f),
            end = Offset(x, h),
            strokeWidth = if (c % 2 == 0) 1.1f else 0.6f
        )
    }
    for (r in 0..(rows * 2)) {
        val y = h * r / (rows * 2f)
        drawLine(
            color = if (r % 2 == 0) majorColor else minorColor,
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = if (r == rows) 1.4f else if (r % 2 == 0) 1.0f else 0.6f
        )
    }
}

/**
 * Draws the classic left-to-right sweeping medical/oscilloscope ECG beam with
 * blanking gap ahead of the write head, phosphor persistence fading tail,
 * multi-pass neon glow, and bright leading dot.
 */
private fun DrawScope.drawEcgSweepTrace(
    frame: EcgFrameSnapshot,
    traceColor: Color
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

    // Draw line segments individually with age-based alpha persistence tail
    for (i in 0 until n - 1) {
        // Compute how far behind the sweep head index i is
        val age = ((head - i) + n) % n
        val nextAge = ((head - (i + 1)) + n) % n

        // Skip the blanking erasure bar right in front of the sweeping phosphor beam
        if (age > n - gapSlots || nextAge > n - gapSlots || i == head) continue

        val freshness = (1f - (age.toFloat() / (n - gapSlots).toFloat())).coerceIn(0.08f, 1f)
        val alpha = freshness * freshness * 0.92f + 0.08f

        val x1 = i * dx
        val y1 = (baselineY - samples[i] * verticalGain).coerceIn(3f, h - 3f)
        val x2 = (i + 1) * dx
        val y2 = (baselineY - samples[i + 1] * verticalGain).coerceIn(3f, h - 3f)

        // Outer phosphor glow pass
        drawLine(
            color = traceColor.copy(alpha = alpha * 0.28f),
            start = Offset(x1, y1),
            end = Offset(x2, y2),
            strokeWidth = 7.5f,
            cap = StrokeCap.Round
        )
        // Core crisp beam pass
        drawLine(
            color = traceColor.copy(alpha = alpha),
            start = Offset(x1, y1),
            end = Offset(x2, y2),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
    }

    // Bright hot phosphor head dot
    val headX = head * dx
    val headY = (baselineY - samples[head] * verticalGain).coerceIn(3f, h - 3f)
    drawCircle(
        color = traceColor.copy(alpha = 0.45f),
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

    // X solid, Y long-dashed, Z short-dotted for accessibility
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

private fun DrawScope.drawAcSpectrumBars(
    bins: List<Float>,
    accent: Color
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
        val barColor = when {
            clamped < 0.30f -> LedRed
            clamped < 0.55f -> LedAmber
            clamped < 0.75f -> LedYellow
            else -> LedGreen
        }
        drawRoundRect(
            color = barColor.copy(alpha = 0.88f),
            topLeft = Offset(x, y),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }
}
