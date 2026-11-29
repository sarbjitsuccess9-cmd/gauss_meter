package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.SensitivityMultiplier
import com.example.ui.theme.LedGreen
import com.example.ui.theme.LocalInstrumentPalette
import com.example.ui.theme.ScrewMetal
import com.example.ui.theme.ScrewSlot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Realistic recessed slotted hardware screw for bezel polish. */
@Composable
fun CornerScrew(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(8.dp)) {
        val r = size.minDimension / 2f
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(ScrewMetal, Color(0xFF28302E))
            ),
            radius = r
        )
        drawLine(
            color = ScrewSlot,
            start = Offset(center.x - r * 0.6f, center.y - r * 0.45f),
            end = Offset(center.x + r * 0.6f, center.y + r * 0.45f),
            strokeWidth = 1.4f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Compact (~25% smaller) tactile backlit hardware pushbutton with >= 40dp touch target.
 */
@Composable
fun TactileHardwareButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    accentColor: Color = LedGreen,
    subLabel: String? = null
) {
    val palette = LocalInstrumentPalette.current
    val borderColor = if (isActive) accentColor else palette.bezelHighlight
    val bgBrush = if (isActive) {
        Brush.verticalGradient(
            listOf(accentColor.copy(alpha = 0.20f), palette.panelSurface)
        )
    } else {
        Brush.verticalGradient(
            listOf(palette.panelElevated, palette.panelSurface)
        )
    }

    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 40.dp, minHeight = 42.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(bgBrush)
            .border(
                width = if (isActive) 1.25.dp else 0.9.dp,
                color = borderColor.copy(alpha = if (isActive) 0.95f else 0.65f),
                shape = RoundedCornerShape(7.dp)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
            .semantics {
                contentDescription = if (subLabel != null) "$label $subLabel" else label
            }
            .padding(horizontal = 3.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(2.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (isActive) accentColor else palette.bezelShadow)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isActive) accentColor else palette.textPrimary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp
                ),
                color = if (isActive) accentColor else palette.textPrimary,
                maxLines = 1
            )
        }
        if (subLabel != null) {
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                color = palette.textSecondary,
                maxLines = 1
            )
        }
    }
}

/**
 * Compact 40dp secondary icon button for the single collapsed utility row.
 */
@Composable
fun CompactIconHardwareButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    accentColor: Color = LedGreen,
    badgeText: String? = null
) {
    val palette = LocalInstrumentPalette.current
    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (isActive) accentColor.copy(alpha = 0.16f) else palette.panelSurface)
            .border(
                width = if (isActive) 1.dp else 0.75.dp,
                color = if (isActive) accentColor else palette.bezelHighlight.copy(alpha = 0.55f),
                shape = RoundedCornerShape(7.dp)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
            .semantics {
                contentDescription = if (badgeText != null) "$label $badgeText" else label
            }
            .padding(horizontal = 3.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isActive) accentColor else palette.textSecondary,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = badgeText ?: label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 7.5.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (isActive) accentColor else palette.textPrimary,
            maxLines = 1
        )
    }
}

/**
 * Compact (~25% smaller) brushed-metal rotary sensitivity selector knob (x1, x2, x5, x10, x50).
 * Tap to cycle or drag horizontally to turn detents.
 */
@Composable
fun RotarySensitivityKnob(
    sensitivity: SensitivityMultiplier,
    onSelect: (SensitivityMultiplier) -> Unit,
    onCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalInstrumentPalette.current
    val entries = SensitivityMultiplier.entries
    val selectedIndex = entries.indexOf(sensitivity).coerceAtLeast(0)
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(palette.panelSurface)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .clickable(onClick = onCycle)
            .pointerInput(selectedIndex) {
                detectHorizontalDragGestures(
                    onDragEnd = { dragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                        if (dragAccum > 24f) {
                            dragAccum = 0f
                            val nextIdx = (selectedIndex + 1).coerceAtMost(entries.lastIndex)
                            if (nextIdx != selectedIndex) onSelect(entries[nextIdx])
                        } else if (dragAccum < -24f) {
                            dragAccum = 0f
                            val prevIdx = (selectedIndex - 1).coerceAtLeast(0)
                            if (prevIdx != selectedIndex) onSelect(entries[prevIdx])
                        }
                    }
                )
            }
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("rotary_sensitivity_knob")
            .semantics {
                contentDescription = "Sensitivity rotary knob set to ${sensitivity.label}. Tap or drag to adjust."
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Canvas(modifier = Modifier.size(36.dp)) {
            val r = size.minDimension / 2f
            val knobR = r * 0.66f
            val startAngleDeg = -215f
            val sweepDeg = 250f

            entries.forEachIndexed { idx, _ ->
                val frac = idx.toFloat() / (entries.size - 1).toFloat()
                val deg = startAngleDeg + frac * sweepDeg
                val rad = deg * PI / 180.0
                val dotX = center.x + (cos(rad) * r * 0.88f).toFloat()
                val dotY = center.y + (sin(rad) * r * 0.88f).toFloat()
                drawCircle(
                    color = if (idx <= selectedIndex) LedGreen else palette.bezelHighlight,
                    radius = if (idx == selectedIndex) 2.6f else 1.7f,
                    center = Offset(dotX, dotY)
                )
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF3A4441), Color(0xFF1A201E), Color(0xFF0C100F)),
                    center = Offset(center.x - knobR * 0.25f, center.y - knobR * 0.25f),
                    radius = knobR * 1.4f
                ),
                radius = knobR
            )
            drawCircle(
                color = palette.bezelHighlight,
                radius = knobR,
                style = Stroke(width = 1.3f)
            )

            val pointerDeg = startAngleDeg + (selectedIndex.toFloat() / (entries.size - 1)) * sweepDeg
            val pRad = pointerDeg * PI / 180.0
            drawLine(
                color = LedGreen,
                start = Offset(
                    center.x + (cos(pRad) * knobR * 0.22f).toFloat(),
                    center.y + (sin(pRad) * knobR * 0.22f).toFloat()
                ),
                end = Offset(
                    center.x + (cos(pRad) * knobR * 0.84f).toFloat(),
                    center.y + (sin(pRad) * knobR * 0.84f).toFloat()
                ),
                strokeWidth = 2.6f,
                cap = StrokeCap.Round
            )
        }
        Column {
            Text(
                text = "GAIN",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
                color = palette.textSecondary
            )
            Text(
                text = sensitivity.label.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                color = LedGreen
            )
        }
    }
}

/**
 * Compact Min / Avg / Max tabular stats bar since last CLEAR.
 */
@Composable
fun MinMaxAvgStrip(
    minText: String,
    maxText: String,
    avgText: String,
    unitSymbol: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalInstrumentPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(palette.panelSurface)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("stats_strip"),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        StatCell("MIN", "$minText $unitSymbol", palette.textSecondary)
        StatCell("AVG", "$avgText $unitSymbol", palette.textPrimary)
        StatCell("MAX", "$maxText $unitSymbol", LedGreen)
    }
}

@Composable
private fun StatCell(label: String, value: String, valueColor: Color) {
    val palette = LocalInstrumentPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.5.sp),
            color = palette.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp
            ),
            color = valueColor
        )
    }
}
