package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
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
