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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.ui.theme.LedLightGreen
import com.example.ui.theme.LedOff
import com.example.ui.theme.LedRed
import com.example.ui.theme.LedYellow
import com.example.ui.theme.LocalInstrumentPalette
import com.example.ui.theme.TabularReadoutStyle
import com.example.ui.theme.fieldLevelColor
import com.example.ui.theme.fieldLevelDisplayLabel
import com.example.ui.theme.strengthScaleColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Compact 18-segment LED bar graph filling along the reversed scale:
 * Red (weak) -> Amber -> Yellow -> Light Green -> Bright Green (strong),
 * plus a lingering Peak-Hold LED coloured by its position.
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(palette.crtBg)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.6f), RoundedCornerShape(7.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("led_bar_graph")
            .semantics {
                contentDescription = "Magnetic strength LED bar at ${(normalizedLevel * 100).toInt()} percent, peak ${(peakHoldNormalized * 100).toInt()} percent"
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(13.dp)
        ) {
            val gap = 3.dp.toPx()
            val segW = (size.width - gap * (segmentCount - 1)) / segmentCount
            val segH = size.height

            for (i in 0 until segmentCount) {
                val frac = (i + 1f) / segmentCount
                val segColor = strengthScaleColor(frac)
                val isLit = i < activeSegments
                val isPeak = i == peakIndex && peakIndex >= 0

                val left = i * (segW + gap)
                if (isLit || isPeak) {
                    drawRoundRect(
                        color = segColor.copy(alpha = 0.34f),
                        topLeft = Offset(left - 1.2f, -1.2f),
                        size = Size(segW + 2.4f, segH + 2.4f),
                        cornerRadius = CornerRadius(3.5f, 3.5f)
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
                    cornerRadius = CornerRadius(2f, 2f)
                )
                if (isLit || isPeak) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = if (isPeak && !isLit) 0.65f else 0.25f),
                        topLeft = Offset(left + segW * 0.2f, 1.5f),
                        size = Size(segW * 0.6f, segH * 0.26f),
                        cornerRadius = CornerRadius(1.2f, 1.2f)
                    )
                }
            }
        }
    }
}

/**
 * Compact physical Level Lamps with reversed scale and wording:
 * WEAK (red), LOW (amber), MEDIUM (yellow), HIGH (light green), STRONG (bright green).
 */
@Composable
fun LevelLampStrip(
    activeLevel: FieldLevel,
    modifier: Modifier = Modifier
) {
    val lamps = listOf(
        Triple(FieldLevel.NORMAL, "WEAK", LedRed),
        Triple(FieldLevel.LOW, "LOW", LedAmber),
        Triple(FieldLevel.MEDIUM, "MEDIUM", LedYellow),
        Triple(FieldLevel.HIGH, "HIGH", LedLightGreen),
        Triple(FieldLevel.DANGER, "STRONG", LedGreen)
    )
    val effectiveActive = if (activeLevel == FieldLevel.OVERLOAD) FieldLevel.DANGER else activeLevel

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("level_lamp_strip")
            .semantics {
                contentDescription = "Field strength level ${fieldLevelDisplayLabel(activeLevel)}"
            },
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        lamps.forEach { (level, label, color) ->
            val lit = effectiveActive == level
            val palette = LocalInstrumentPalette.current
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(5.dp))
                    .background(if (lit) color.copy(alpha = 0.20f) else palette.panelSurface)
                    .border(
                        width = if (lit) 1.25.dp else 0.75.dp,
                        color = if (lit) color else palette.bezelHighlight.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(5.dp)
                    )
                    .padding(vertical = 3.dp, horizontal = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LedDome(color = color, isOn = lit, size = 6.5.dp)
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (lit) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 7.5.sp
                    ),
                    color = if (lit) color else palette.textSecondary.copy(alpha = 0.7f),
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Compact Instrument Status Lamp Header (~25% slimmer):
 * SENSOR, CAL, HOLD, MUTE, AC + green strong-field ALERT lamp (never a red error strobe).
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
            .clip(RoundedCornerShape(8.dp))
            .background(palette.panelSurface)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp)
            .testTag("status_lamp_header"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusMicroLamp("SNSR", sensorOk, LedGreen)
            StatusMicroLamp("CAL", isCalibrated, Color(0xFF00E5FF))
            StatusMicroLamp("HOLD", isHeld, LedAmber)
            StatusMicroLamp("MUTE", isMuted, LedAmber)
            StatusMicroLamp("AC", meterMode == MeterMode.AC, Color(0xFF7C8CFF))
        }

        Spacer(modifier = Modifier.width(5.dp))

        // Strong-field alert beacon (healthy bright green)
        val alertLit = isAlarmActive && alarmBlinkOn
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (alertLit) LedGreen.copy(alpha = 0.24f) else palette.crtBg)
                .border(
                    width = 1.dp,
                    color = if (isAlarmActive) LedGreen else palette.bezelHighlight.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 6.dp, vertical = 3.dp)
                .testTag("alarm_beacon")
                .semantics {
                    contentDescription = if (isAlarmActive) "Strong-field alert active" else "Strong-field alert standby"
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LedDome(color = LedGreen, isOn = alertLit, size = 9.dp)
            Text(
                text = "ALERT",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp
                ),
                color = if (isAlarmActive) LedGreen else palette.textSecondary.copy(alpha = 0.65f)
            )
        }
    }
}

@Composable
private fun StatusMicroLamp(label: String, isOn: Boolean, color: Color) {
    val palette = LocalInstrumentPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        LedDome(color = color, isOn = isOn, size = 5.5.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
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
 * Compact brushed-metal compass direction dial with a purely decorative outward-rippling
 * pulse ring whose speed and colour follow magnetic field strength (respecting reduceMotion).
 */
@Composable
fun FieldDirectionCompass(
    headingDegrees: Float,
    fieldLevel: FieldLevel,
    normalizedLevel: Float,
    pulseState: State<Float>,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalInstrumentPalette.current
    val cardinal = MagneticMath.compassCardinal(headingDegrees)
    val levelColor = fieldLevelColor(fieldLevel)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.panelSurface)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("field_compass")
            .semantics {
                contentDescription = "Magnetic vector direction ${headingDegrees.toInt()} degrees $cardinal. Strength ${fieldLevelDisplayLabel(fieldLevel)}."
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(modifier = Modifier.size(38.dp)) {
            val r = size.minDimension / 2f - 2f
            val strength = normalizedLevel.coerceIn(0f, 1f)
            val p = pulseState.value

            // Dial housing
            drawCircle(color = palette.crtBg, radius = r)

            // Decorative outward ripple ring from dial center (static soft glow when reduceMotion = true)
            if (reduceMotion) {
                drawCircle(
                    color = levelColor.copy(alpha = 0.16f + strength * 0.25f),
                    radius = r * 0.88f,
                    style = Stroke(width = 1.6f)
                )
            } else {
                val rippleR = r * (0.32f + p * 0.72f)
                val rippleAlpha = ((1f - p) * (0.25f + strength * 0.65f)).coerceIn(0f, 0.85f)
                drawCircle(
                    color = levelColor.copy(alpha = rippleAlpha),
                    radius = rippleR,
                    style = Stroke(width = 2.0f)
                )
            }

            drawCircle(
                color = palette.bezelHighlight,
                radius = r,
                style = Stroke(width = 1.6f)
            )

            // 8 tick marks around rim
            for (i in 0 until 8) {
                val angleRad = (i * 45.0 - 90.0) * PI / 180.0
                val innerR = if (i % 2 == 0) r * 0.72f else r * 0.83f
                drawLine(
                    color = if (i == 0) levelColor else palette.textSecondary.copy(alpha = 0.5f),
                    start = Offset(
                        center.x + (cos(angleRad) * innerR).toFloat(),
                        center.y + (sin(angleRad) * innerR).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(angleRad) * r * 0.94f).toFloat(),
                        center.y + (sin(angleRad) * r * 0.94f).toFloat()
                    ),
                    strokeWidth = if (i % 2 == 0) 1.6f else 1.0f,
                    cap = StrokeCap.Round
                )
            }

            // Direction needle pointing along X/Y field vector
            val rad = ((headingDegrees - 90f) * PI / 180.0)
            val tipX = center.x + (cos(rad) * r * 0.72f).toFloat()
            val tipY = center.y + (sin(rad) * r * 0.72f).toFloat()
            val tailX = center.x - (cos(rad) * r * 0.40f).toFloat()
            val tailY = center.y - (sin(rad) * r * 0.40f).toFloat()

            val perpRad = rad + PI / 2.0
            val sideX = (cos(perpRad) * 3.8f).toFloat()
            val sideY = (sin(perpRad) * 3.8f).toFloat()

            val headPath = Path().apply {
                moveTo(tipX, tipY)
                lineTo(center.x + sideX, center.y + sideY)
                lineTo(center.x - sideX, center.y - sideY)
                close()
            }
            drawPath(headPath, color = levelColor)
            drawLine(
                color = palette.textSecondary.copy(alpha = 0.6f),
                start = center,
                end = Offset(tailX, tailY),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color.White, radius = 2f, center = center)
        }

        Column {
            Text(
                text = "DIR",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                color = palette.textSecondary
            )
            Text(
                text = "${headingDegrees.roundToInt().toString().padStart(3, '0')}° $cardinal",
                style = TabularReadoutStyle.copy(fontSize = 12.sp),
                color = levelColor
            )
        }
    }
}
