package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.FieldLevel
import com.example.domain.MagneticMath
import com.example.domain.MeterMode
import com.example.ui.theme.LedAmber
import com.example.ui.theme.LedGreen
import com.example.ui.theme.LedOff
import com.example.ui.theme.LedRed
import com.example.ui.theme.LedYellow
import com.example.ui.theme.LocalInstrumentPalette
import com.example.ui.theme.TabularReadoutStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 18-segment LED bar graph filling Red (LOW/BAD) -> Orange -> Yellow -> Green (HIGH/GOOD),
 * plus a lingering Peak-Hold LED indicator.
 */
@Composable
fun LedBarGraph(
    normalizedLevel: Float,
    peakHoldNormalized: Float,
    modifier: Modifier = Modifier,
    segmentCount: Int = 18
) {
    val palette = LocalInstrumentPalette.current
    val activeSegments = (normalizedLevel.coerceIn(0f, 1f) * segmentCount).roundToInt()
    val peakIndex = ((peakHoldNormalized.coerceIn(0f, 1f) * segmentCount).roundToInt() - 1)
        .coerceIn(-1, segmentCount - 1)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(palette.crtBg)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("led_bar_graph")
            .semantics {
                contentDescription = "LED bar graph at ${(normalizedLevel * 100).toInt()} percent, peak ${(peakHoldNormalized * 100).toInt()} percent. Low is bad, high is good."
            },
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
        ) {
            val gap = 4.dp.toPx()
            val segW = (size.width - gap * (segmentCount - 1)) / segmentCount
            val segH = size.height

            for (i in 0 until segmentCount) {
                val frac = (i + 1f) / segmentCount
                val segColor = when {
                    frac <= 0.22f -> LedRed
                    frac <= 0.42f -> LedAmber
                    frac <= 0.62f -> LedYellow
                    else -> LedGreen
                }
                val isLit = i < activeSegments
                val isPeak = i == peakIndex && peakIndex >= 0

                val left = i * (segW + gap)
                if (isLit || isPeak) {
                    drawRoundRect(
                        color = segColor.copy(alpha = 0.32f),
                        topLeft = Offset(left - 1.5f, -1.5f),
                        size = Size(segW + 3f, segH + 3f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
                drawRoundRect(
                    color = when {
                        isLit -> segColor
                        isPeak -> segColor.copy(alpha = 0.95f)
                        else -> LedOff
                    },
                    topLeft = Offset(left, 0f),
                    size = Size(segW, segH),
                    cornerRadius = CornerRadius(2.5f, 2.5f)
                )
                // Bright inner LED specular highlight for lit or peak segment
                if (isLit || isPeak) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = if (isPeak && !isLit) 0.65f else 0.25f),
                        topLeft = Offset(left + segW * 0.2f, 2f),
                        size = Size(segW * 0.6f, segH * 0.28f),
                        cornerRadius = CornerRadius(1.5f, 1.5f)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "LOW · BAD",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = LedRed
            )
            Text(
                text = "HIGH · GOOD",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                color = LedGreen
            )
        }
    }
}

/**
 * Physical Level Lamps: LOW = BAD (Red/Amber) -> MEDIUM (Yellow) -> HIGH = GOOD (Green).
 */
@Composable
fun LevelLampStrip(
    activeLevel: FieldLevel,
    modifier: Modifier = Modifier
) {
    val lamps = listOf(
        Triple(FieldLevel.NORMAL, "MIN·BAD", LedRed),
        Triple(FieldLevel.LOW, "LOW", LedAmber),
        Triple(FieldLevel.MEDIUM, "MEDIUM", LedYellow),
        Triple(FieldLevel.HIGH, "HIGH", Color(0xFF8CE640)),
        Triple(FieldLevel.DANGER, "MAX·GOOD", LedGreen)
    )
    val effectiveActive = if (activeLevel == FieldLevel.OVERLOAD) FieldLevel.DANGER else activeLevel

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("level_lamp_strip"),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        lamps.forEach { (level, label, color) ->
            val lit = effectiveActive == level
            val palette = LocalInstrumentPalette.current
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (lit) color.copy(alpha = 0.20f) else palette.panelSurface)
                    .border(
                        width = if (lit) 1.5.dp else 1.dp,
                        color = if (lit) color else palette.bezelHighlight.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .padding(vertical = 5.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                LedDome(color = color, isOn = lit, size = 9.dp)
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (lit) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 8.sp
                    ),
                    color = if (lit) color else palette.textSecondary.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Instrument Status Lamp Header:
 * SENSOR OK, CALIBRATED, HOLD, MUTED, ALARM, AC MODE + big blinking ALARM dome beacon.
 */
@Composable
fun StatusLampHeader(
    sensorOk: Boolean,
    isCalibrated: Boolean,
    isHeld: Boolean,
    isMuted: Boolean,
    isAlarmActive: Boolean,
    alarmBlinkOn: Boolean,
    meterMode: MeterMode,
    modifier: Modifier = Modifier
) {
    val palette = LocalInstrumentPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.panelSurface)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("status_lamp_header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusMicroLamp("SENSOR", sensorOk, LedGreen)
            StatusMicroLamp("CAL", isCalibrated, Color(0xFF00E5FF))
            StatusMicroLamp("HOLD", isHeld, LedAmber)
            StatusMicroLamp("MUTE", isMuted, LedAmber)
            StatusMicroLamp("AC", meterMode == MeterMode.AC, Color(0xFF7C8CFF))
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Prominent blinking ALARM beacon
        val alarmLit = isAlarmActive && alarmBlinkOn
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (alarmLit) LedRed.copy(alpha = 0.30f) else palette.crtBg)
                .border(
                    width = 1.5.dp,
                    color = if (isAlarmActive) LedRed else palette.bezelHighlight.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("alarm_beacon"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            LedDome(color = LedRed, isOn = alarmLit, size = 14.dp)
            Text(
                text = "ALARM",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isAlarmActive) LedRed else palette.textSecondary.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
private fun StatusMicroLamp(label: String, isOn: Boolean, color: Color) {
    val palette = LocalInstrumentPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        LedDome(color = color, isOn = isOn, size = 7.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = if (isOn) color else palette.textSecondary.copy(alpha = 0.55f),
            maxLines = 1
        )
    }
}

@Composable
fun LedDome(
    color: Color,
    isOn: Boolean,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        if (isOn) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.65f), Color.Transparent),
                    center = center,
                    radius = r * 1.9f
                ),
                radius = r * 1.9f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.85f), color),
                    center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
                    radius = r * 1.1f
                ),
                radius = r
            )
        } else {
            drawCircle(color = LedOff, radius = r)
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = r * 0.45f,
                center = Offset(center.x - r * 0.2f, center.y - r * 0.2f)
            )
        }
    }
}

/**
 * Brushed-metal compass direction dial showing the horizontal X/Y magnetic vector direction.
 */
@Composable
fun FieldDirectionCompass(
    headingDegrees: Float,
    signalUt: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalInstrumentPalette.current
    val cardinal = MagneticMath.compassCardinal(headingDegrees)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.panelSurface)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("field_compass")
            .semantics {
                contentDescription = "Magnetic vector direction ${headingDegrees.toInt()} degrees $cardinal"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(46.dp)) {
            val r = size.minDimension / 2f - 2f
            // Dial housing
            drawCircle(
                color = palette.crtBg,
                radius = r
            )
            drawCircle(
                color = palette.bezelHighlight,
                radius = r,
                style = Stroke(width = 2f)
            )
            // 8 tick marks around rim
            for (i in 0 until 8) {
                val angleRad = (i * 45.0 - 90.0) * PI / 180.0
                val innerR = if (i % 2 == 0) r * 0.70f else r * 0.82f
                drawLine(
                    color = if (i == 0) palette.warningAmber else palette.textSecondary.copy(alpha = 0.55f),
                    start = Offset(
                        center.x + (cos(angleRad) * innerR).toFloat(),
                        center.y + (sin(angleRad) * innerR).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(angleRad) * r * 0.94f).toFloat(),
                        center.y + (sin(angleRad) * r * 0.94f).toFloat()
                    ),
                    strokeWidth = if (i % 2 == 0) 2f else 1.2f,
                    cap = StrokeCap.Round
                )
            }

            // Direction needle pointing along X/Y field vector
            val rad = ((headingDegrees - 90f) * PI / 180.0)
            val tipX = center.x + (cos(rad) * r * 0.72f).toFloat()
            val tipY = center.y + (sin(rad) * r * 0.72f).toFloat()
            val tailX = center.x - (cos(rad) * r * 0.42f).toFloat()
            val tailY = center.y - (sin(rad) * r * 0.42f).toFloat()

            val perpRad = rad + PI / 2.0
            val sideX = (cos(perpRad) * 4.5f).toFloat()
            val sideY = (sin(perpRad) * 4.5f).toFloat()

            val needleColor = if (signalUt > 5f) palette.traceAccent else palette.textSecondary

            val headPath = Path().apply {
                moveTo(tipX, tipY)
                lineTo(center.x + sideX, center.y + sideY)
                lineTo(center.x - sideX, center.y - sideY)
                close()
            }
            drawPath(headPath, color = needleColor)
            drawLine(
                color = palette.textSecondary.copy(alpha = 0.6f),
                start = center,
                end = Offset(tailX, tailY),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color.White, radius = 2.5f, center = center)
        }

        Column {
            Text(
                text = "VECTOR",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )
            Text(
                text = "${headingDegrees.roundToInt().toString().padStart(3, '0')}° $cardinal",
                style = TabularReadoutStyle.copy(fontSize = 14.sp),
                color = palette.traceAccent
            )
        }
    }
}
