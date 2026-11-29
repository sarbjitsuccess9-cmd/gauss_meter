package com.example.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.domain.FieldLevel
import com.example.domain.InstrumentTheme

@Immutable
data class InstrumentPalette(
    val chassisBg: Color,
    val panelSurface: Color,
    val panelElevated: Color,
    val bezelHighlight: Color,
    val bezelShadow: Color,
    val crtBg: Color,
    val crtGridMajor: Color,
    val crtGridMinor: Color,
    val traceAccent: Color,
    val traceDim: Color,
    val warningAmber: Color,
    val dangerRed: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

val PhosphorDarkPalette = InstrumentPalette(
    chassisBg = ChassisDark,
    panelSurface = ChassisSurface,
    panelElevated = ChassisElevated,
    bezelHighlight = ChassisBezelLight,
    bezelShadow = ChassisBezelDark,
    crtBg = CrtScreenBg,
    crtGridMajor = CrtGridMajor,
    crtGridMinor = CrtGridMinor,
    traceAccent = PhosphorGreen,
    traceDim = PhosphorGreenDim,
    warningAmber = LedAmber,
    dangerRed = LedRed,
    textPrimary = TextPrimary,
    textSecondary = TextSecondary
)

val AmberCrtPalette = InstrumentPalette(
    chassisBg = Color(0xFF100E0C),
    panelSurface = Color(0xFF1B1714),
    panelElevated = Color(0xFF27211C),
    bezelHighlight = Color(0xFF473D34),
    bezelShadow = Color(0xFF080706),
    crtBg = AmberCrtBg,
    crtGridMajor = AmberCrtGridMajor,
    crtGridMinor = AmberCrtGridMinor,
    traceAccent = AmberPrimary,
    traceDim = AmberDim,
    warningAmber = Color(0xFFFFD54F),
    dangerRed = LedRed,
    textPrimary = Color(0xFFF6ECE0),
    textSecondary = Color(0xFFB3A08C)
)

val HighContrastPalette = InstrumentPalette(
    chassisBg = HighContrastBg,
    panelSurface = HighContrastSurface,
    panelElevated = Color(0xFF1F1F1F),
    bezelHighlight = Color(0xFF707070),
    bezelShadow = Color(0xFF000000),
    crtBg = Color(0xFF000000),
    crtGridMajor = Color(0xFF2A4D38),
    crtGridMinor = Color(0xFF15291D),
    traceAccent = HighContrastAccent,
    traceDim = Color(0xFF194228),
    warningAmber = Color(0xFFFFD600),
    dangerRed = Color(0xFFFF4040),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFD0D8D4)
)

val LocalInstrumentPalette = staticCompositionLocalOf { PhosphorDarkPalette }

/**
 * Coarse speed bucket for the decorative heartbeat-style pulse animation so
 * rememberInfiniteTransition does not restart on every sensor tick.
 */
enum class PulseSpeedTier(val durationMillis: Int, val baseIntensity: Float) {
    WEAK_SLOW(2400, 0.22f),
    MEDIUM_STEADY(1350, 0.48f),
    STRONG_BRISK(720, 0.82f)
}

fun pulseTierFor(level: FieldLevel, normalizedLevel: Float): PulseSpeedTier = when {
    level == FieldLevel.OVERLOAD || level == FieldLevel.DANGER || level == FieldLevel.HIGH || normalizedLevel >= 0.65f ->
        PulseSpeedTier.STRONG_BRISK
    level == FieldLevel.MEDIUM || level == FieldLevel.LOW || normalizedLevel >= 0.22f ->
        PulseSpeedTier.MEDIUM_STEADY
    else -> PulseSpeedTier.WEAK_SLOW
}

/**
 * Returns a GPU-friendly animated pulse State<Float> in [0f..1f] backed by
 * rememberInfiniteTransition. Read inside drawBehind/Canvas only to avoid recomposition.
 * When reduceMotion is true, returns a static steady glow state (0.35f).
 */
@Composable
fun rememberFieldPulseState(
    speedTier: PulseSpeedTier,
    reduceMotion: Boolean
): State<Float> {
    if (reduceMotion) {
        return remember { mutableFloatStateOf(0.35f) }
    }
    val transition = rememberInfiniteTransition(label = "field_pulse_${speedTier.name}")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = speedTier.durationMillis,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_progress"
    )
}

@Composable
fun GaussPowerTheme(
    instrumentTheme: InstrumentTheme = InstrumentTheme.PHOSPHOR_DARK,
    content: @Composable () -> Unit
) {
    val palette = when (instrumentTheme) {
        InstrumentTheme.PHOSPHOR_DARK -> PhosphorDarkPalette
        InstrumentTheme.AMBER_CRT -> AmberCrtPalette
        InstrumentTheme.HIGH_CONTRAST -> HighContrastPalette
    }

    val colorScheme = darkColorScheme(
        primary = palette.traceAccent,
        onPrimary = Color(0xFF03140A),
        primaryContainer = palette.traceDim,
        onPrimaryContainer = palette.traceAccent,
        secondary = palette.warningAmber,
        onSecondary = Color(0xFF1A1000),
        error = palette.dangerRed,
        onError = Color.White,
        background = palette.chassisBg,
        onBackground = palette.textPrimary,
        surface = palette.panelSurface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.panelElevated,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.bezelHighlight
    )

    CompositionLocalProvider(LocalInstrumentPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
