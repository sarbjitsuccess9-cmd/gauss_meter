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
import com.example.ui.theme.LocalInstrumentPalette
import com.example.ui.theme.ScrewMetal
import com.example.ui.theme.ScrewSlot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Realistic recessed slotted hardware screw for skeuomorphic bezel polish. */
@Composable
fun CornerScrew(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(10.dp)) {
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
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Tactile backlit hardware pushbutton with beveled metallic casing, top indicator strip,
 * >= 48dp touch target, and semantic label.
 */
@Composable
fun TactileHardwareButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    accentColor: Color = LocalInstrumentPalette.current.traceAccent,
    subLabel: String? = null
) {
    val palette = LocalInstrumentPalette.current
    val borderColor = if (isActive) accentColor else palette.bezelHighlight
    val bgBrush = if (isActive) {
        Brush.verticalGradient(
            listOf(accentColor.copy(alpha = 0.22f), palette.panelSurface)
        )
    } else {
        Brush.verticalGradient(
            listOf(palette.panelElevated, palette.panelSurface)
        )
    }

    Column(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgBrush)
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = borderColor.copy(alpha = if (isActive) 0.95f else 0.7f),
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
            .semantics {
                contentDescription = if (subLabel != null) "$label $subLabel" else label
            }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Backlit LED strip along top edge of button
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (isActive) accentColor else palette.bezelShadow)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isActive) accentColor else palette.textPrimary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp
            ),
            color = if (isActive) accentColor else palette.textPrimary,
            maxLines = 1
        )
        if (subLabel != null) {
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = palette.textSecondary,
                maxLines = 1
            )
        }
    }
}

/**
 * Tactile brushed-metal rotary sensitivity selector knob (x1, x2, x5, x10, x50).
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

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.panelSurface)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .clickable(onClick = onCycle)
            .pointerInput(selectedIndex) {
                detectHorizontalDragGestures(
                    onDragEnd = { dragAccum = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                        if (dragAccum > 28f) {
                            dragAccum = 0f
                            val nextIdx = (selectedIndex + 1).coerceAtMost(entries.lastIndex)
                            if (nextIdx != selectedIndex) onSelect(entries[nextIdx])
                        } else if (dragAccum < -28f) {
                            dragAccum = 0f
                            val prevIdx = (selectedIndex - 1).coerceAtLeast(0)
                            if (prevIdx != selectedIndex) onSelect(entries[prevIdx])
                        }
                    }
                )
            }
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("rotary_sensitivity_knob")
            .semantics {
                contentDescription = "Sensitivity rotary knob set to ${sensitivity.label}. Tap or drag to adjust."
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "GAIN",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Canvas(modifier = Modifier.size(54.dp)) {
            val r = size.minDimension / 2f
            val knobR = r * 0.68f
            val startAngleDeg = -215f
            val sweepDeg = 250f

            // Detent LED dots around bezel
            entries.forEachIndexed { idx, _ ->
                val frac = idx.toFloat() / (entries.size - 1).toFloat()
                val deg = startAngleDeg + frac * sweepDeg
                val rad = deg * PI / 180.0
                val dotX = center.x + (cos(rad) * r * 0.88f).toFloat()
                val dotY = center.y + (sin(rad) * r * 0.88f).toFloat()
                drawCircle(
                    color = if (idx <= selectedIndex) palette.traceAccent else palette.bezelHighlight,
                    radius = if (idx == selectedIndex) 3.4f else 2.2f,
                    center = Offset(dotX, dotY)
                )
            }

            // Metallic knurled knob body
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
                style = Stroke(width = 1.6f)
            )

            // Active pointer groove on knob cap
            val pointerDeg = startAngleDeg + (selectedIndex.toFloat() / (entries.size - 1)) * sweepDeg
            val pRad = pointerDeg * PI / 180.0
            drawLine(
                color = palette.traceAccent,
                start = Offset(
                    center.x + (cos(pRad) * knobR * 0.25f).toFloat(),
                    center.y + (sin(pRad) * knobR * 0.25f).toFloat()
                ),
                end = Offset(
                    center.x + (cos(pRad) * knobR * 0.84f).toFloat(),
                    center.y + (sin(pRad) * knobR * 0.84f).toFloat()
                ),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
        }
        Text(
            text = sensitivity.label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = palette.traceAccent
        )
    }
}

/**
 * Min / Max / Average tabular stats bar since last CLEAR.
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
            .clip(RoundedCornerShape(8.dp))
            .background(palette.panelSurface)
            .border(1.dp, palette.bezelHighlight.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("stats_strip"),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        StatCell("MIN", "$minText $unitSymbol", palette.textPrimary)
        StatCell("AVG", "$avgText $unitSymbol", palette.traceAccent)
        StatCell("MAX", "$maxText $unitSymbol", palette.warningAmber)
    }
}

@Composable
private fun StatCell(label: String, value: String, valueColor: Color) {
    val palette = LocalInstrumentPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor
        )
    }
}
