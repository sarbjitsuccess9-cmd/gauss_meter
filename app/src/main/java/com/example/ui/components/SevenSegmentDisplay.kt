package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.FieldLevel
import com.example.domain.MagneticUnit
import com.example.domain.MeterMode
import com.example.ui.theme.LocalInstrumentPalette
import com.example.ui.theme.TabularReadoutStyle

/**
 * Recessed 7-segment LED headline readout ("GAUSS POWER").
 * Long-pressing copies the current reading to the clipboard.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GaussPowerReadoutPanel(
    formattedValue: String,
    unit: MagneticUnit,
    fieldLevel: FieldLevel,
    meterMode: MeterMode,
    rawAbsoluteMode: Boolean,
    baselineFormatted: String,
    onLongPressCopy: () -> Unit,
    onTapUnit: () -> Unit,
    modifier: Modifier = Modifier,
    digitHeight: Dp = 44.dp
) {
    val palette = LocalInstrumentPalette.current
    val activeColor = when (fieldLevel) {
        FieldLevel.OVERLOAD, FieldLevel.DANGER, FieldLevel.HIGH -> com.example.ui.theme.LedGreen
        FieldLevel.MEDIUM -> com.example.ui.theme.LedYellow
        FieldLevel.LOW -> com.example.ui.theme.LedAmber
        FieldLevel.NORMAL -> com.example.ui.theme.LedRed
    }
    val dimColor = activeColor.copy(alpha = 0.11f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.crtBg, palette.crtBg.copy(alpha = 0.94f))
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.verticalGradient(
                    listOf(palette.bezelShadow, palette.bezelHighlight)
                ),
                shape = RoundedCornerShape(10.dp)
            )
            .combinedClickable(
                onClick = onTapUnit,
                onLongClick = onLongPressCopy
            )
            .semantics {
                contentDescription =
                    "Gauss Power reading $formattedValue ${unit.displayName}. Level ${fieldLevel.label}. Long press to copy."
            }
            .testTag("gauss_readout_panel")
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "GAUSS POWER",
                    style = MaterialTheme.typography.labelLarge.copy(
                        letterSpacing = 1.8.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = palette.textSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReadoutPillTag(
                        text = meterMode.label,
                        color = if (meterMode == MeterMode.AC) palette.warningAmber else palette.traceAccent
                    )
                    ReadoutPillTag(
                        text = if (rawAbsoluteMode) "RAW ABS" else "BASE $baselineFormatted µT",
                        color = palette.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SevenSegmentText(
                    text = formattedValue,
                    activeColor = activeColor,
                    dimColor = dimColor,
                    modifier = Modifier
                        .weight(1f)
                        .height(digitHeight)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = unit.symbol,
                        style = TabularReadoutStyle.copy(
                            fontSize = 24.sp,
                            lineHeight = 24.sp
                        ),
                        color = activeColor
                    )
                    Text(
                        text = "HOLD TO COPY",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadoutPillTag(
    text: String,
    color: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.12f))
            .border(0.75.dp, color.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

/**
 * Pure Jetpack Compose Canvas 7-segment LED renderer with beveled hexagonal segments,
 * subtle phosphor bloom, and unlit ghost segments so numerals never jitter in width.
 */
@Composable
fun SevenSegmentText(
    text: String,
    activeColor: Color,
    dimColor: Color,
    modifier: Modifier = Modifier
) {
    // Pad or display cleanly with fixed digit slots (always at least 5 character positions)
    val chars = text.take(7)

    Canvas(modifier = modifier) {
        val h = size.height
        val digitWidth = (h * 0.56f).coerceAtMost(size.width / 6.2f)
        val spacing = digitWidth * 0.24f
        val dotWidth = digitWidth * 0.28f
        val thickness = (digitWidth * 0.19f).coerceAtLeast(3f)

        var cursorX = 0f
        for (ch in chars) {
            if (ch == '.') {
                val r = thickness * 0.65f
                val cx = cursorX + dotWidth * 0.35f
                val cy = h - r * 1.3f
                drawCircle(color = activeColor.copy(alpha = 0.30f), radius = r * 2.1f, center = Offset(cx, cy))
                drawCircle(color = activeColor, radius = r, center = Offset(cx, cy))
                cursorX += dotWidth
            } else {
                val mask = segmentMaskFor(ch)
                drawSevenSegmentDigit(
                    x = cursorX,
                    y = 0f,
                    w = digitWidth,
                    h = h,
                    t = thickness,
                    mask = mask,
                    activeColor = activeColor,
                    dimColor = dimColor
                )
                cursorX += digitWidth + spacing
            }
        }
    }
}

private fun segmentMaskFor(ch: Char): Int = when (ch) {
    '0' -> 0b0111111
    '1' -> 0b0000110
    '2' -> 0b1011011
    '3' -> 0b1001111
    '4' -> 0b1100110
    '5' -> 0b1101101
    '6' -> 0b1111101
    '7' -> 0b0000111
    '8' -> 0b1111111
    '9' -> 0b1101111
    '-' -> 0b1000000
    else -> 0b0000000
}

private fun DrawScope.drawSevenSegmentDigit(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    t: Float,
    mask: Int,
    activeColor: Color,
    dimColor: Color
) {
    val halfH = h * 0.5f
    val pad = t * 0.55f
    val gap = t * 0.16f

    // Bit 0: A (top), 1: B (top-right), 2: C (bottom-right), 3: D (bottom),
    // 4: E (bottom-left), 5: F (top-left), 6: G (middle)
    fun drawSeg(bit: Int, path: Path) {
        val lit = (mask and (1 shl bit)) != 0
        if (lit) {
            drawPath(path = path, color = activeColor.copy(alpha = 0.25f))
            drawPath(path = path, color = activeColor)
        } else {
            drawPath(path = path, color = dimColor)
        }
    }

    // Horizontal helper
    fun hSeg(left: Float, right: Float, cy: Float): Path {
        val halfT = t * 0.48f
        return Path().apply {
            moveTo(left + halfT, cy - halfT)
            lineTo(right - halfT, cy - halfT)
            lineTo(right, cy)
            lineTo(right - halfT, cy + halfT)
            lineTo(left + halfT, cy + halfT)
            lineTo(left, cy)
            close()
        }
    }

    // Vertical helper
    fun vSeg(cx: Float, top: Float, bottom: Float): Path {
        val halfT = t * 0.48f
        return Path().apply {
            moveTo(cx, top)
            lineTo(cx + halfT, top + halfT)
            lineTo(cx + halfT, bottom - halfT)
            lineTo(cx, bottom)
            lineTo(cx - halfT, bottom - halfT)
            lineTo(cx - halfT, top + halfT)
            close()
        }
    }

    val leftX = x + pad
    val rightX = x + w - pad
    val topY = y + pad
    val midY = y + halfH
    val botY = y + h - pad

    // A (top)
    drawSeg(0, hSeg(leftX + gap, rightX - gap, topY))
    // B (top-right)
    drawSeg(1, vSeg(rightX, topY + gap, midY - gap))
    // C (bottom-right)
    drawSeg(2, vSeg(rightX, midY + gap, botY - gap))
    // D (bottom)
    drawSeg(3, hSeg(leftX + gap, rightX - gap, botY))
    // E (bottom-left)
    drawSeg(4, vSeg(leftX, midY + gap, botY - gap))
    // F (top-left)
    drawSeg(5, vSeg(leftX, topY + gap, midY - gap))
    // G (middle)
    drawSeg(6, hSeg(leftX + gap, rightX - gap, midY))
}
