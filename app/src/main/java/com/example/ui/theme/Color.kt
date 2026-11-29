package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.domain.FieldLevel

// Hardware Instrument Chassis Palette (Brushed Dark Gunmetal)
val ChassisDark = Color(0xFF0C100F)
val ChassisSurface = Color(0xFF151B19)
val ChassisElevated = Color(0xFF1F2725)
val ChassisBezelLight = Color(0xFF394441)
val ChassisBezelDark = Color(0xFF070A09)
val ScrewMetal = Color(0xFF5A6562)
val ScrewSlot = Color(0xFF1A201E)

// Phosphor CRT Screen Colors
val CrtScreenBg = Color(0xFF040D08)
val CrtGridMajor = Color(0xFF123622)
val CrtGridMinor = Color(0xFF0A2014)
val PhosphorGreen = Color(0xFF00FF6A)
val PhosphorGreenDim = Color(0xFF0E4022)
val PhosphorGreenGlow = Color(0x6600FF6A)

// Amber CRT Alternate Theme
val AmberCrtBg = Color(0xFF110B03)
val AmberCrtGridMajor = Color(0xFF3A270B)
val AmberCrtGridMinor = Color(0xFF211606)
val AmberPrimary = Color(0xFFFFB830)
val AmberDim = Color(0xFF47300A)

// High Contrast Alternate Theme
val HighContrastBg = Color(0xFF000000)
val HighContrastSurface = Color(0xFF121212)
val HighContrastAccent = Color(0xFF40FF90)

// Signal Strength Scale (Weak = Red -> Low = Amber -> Medium = Yellow -> High = Light Green -> Strong = Bright Green)
val LedRed = Color(0xFFFF3B30)
val LedAmber = Color(0xFFFF9100)
val LedYellow = Color(0xFFFFEA00)
val LedLightGreen = Color(0xFF8CE640)
val LedGreen = Color(0xFF00FF6A)
val LedOff = Color(0xFF1D2422)

// Scope Axis Colors (color + line style differentiated for color-blind accessibility)
val ScopeAxisX = Color(0xFF00E5FF)
val ScopeAxisY = Color(0xFFFFD54F)
val ScopeAxisZ = Color(0xFFFF5286)

// Text Colors
val TextPrimary = Color(0xFFE7F0EC)
val TextSecondary = Color(0xFF93A69E)
val TextLabelEngraved = Color(0xFFB3C4BC)

/**
 * UI-only reversed colour scale: weak magnetic field = red, strong magnetic field = bright green.
 */
fun fieldLevelColor(level: FieldLevel): Color = when (level) {
    FieldLevel.NORMAL -> LedRed
    FieldLevel.LOW -> LedAmber
    FieldLevel.MEDIUM -> LedYellow
    FieldLevel.HIGH -> LedLightGreen
    FieldLevel.DANGER -> LedGreen
    FieldLevel.OVERLOAD -> LedGreen
}

/**
 * Map a normalized bar/spectrum position [0f..1f] along the reversed scale:
 * Red -> Amber -> Yellow -> Light Green -> Bright Green.
 */
fun strengthScaleColor(fraction: Float): Color = when {
    fraction <= 0.20f -> LedRed
    fraction <= 0.40f -> LedAmber
    fraction <= 0.60f -> LedYellow
    fraction <= 0.80f -> LedLightGreen
    else -> LedGreen
}

/**
 * UI-only display label mapping (keeps underlying FieldLevel enum names untouched for Room & tests).
 */
fun fieldLevelDisplayLabel(level: FieldLevel): String = when (level) {
    FieldLevel.NORMAL -> "WEAK"
    FieldLevel.LOW -> "LOW"
    FieldLevel.MEDIUM -> "MEDIUM"
    FieldLevel.HIGH -> "HIGH"
    FieldLevel.DANGER -> "STRONG"
    FieldLevel.OVERLOAD -> "MAX FIELD"
}

/**
 * Map a stored Room enum name string to its UI display label.
 */
fun levelNameToDisplayLabel(levelName: String): String = when (levelName) {
    "NORMAL" -> "WEAK"
    "LOW" -> "LOW"
    "MEDIUM" -> "MEDIUM"
    "HIGH" -> "HIGH"
    "DANGER" -> "STRONG"
    "OVERLOAD" -> "MAX FIELD"
    else -> levelName
}

/**
 * Map a stored Room enum name string to its reversed colour.
 */
fun levelNameToColor(levelName: String): Color = when (levelName) {
    "NORMAL" -> LedRed
    "LOW" -> LedAmber
    "MEDIUM" -> LedYellow
    "HIGH" -> LedLightGreen
    "DANGER", "OVERLOAD" -> LedGreen
    else -> LedRed
}

/**
 * TalkBack announcement matching the reversed magnetic field strength wording.
 */
fun fieldLevelTalkBackAnnouncement(level: FieldLevel): String = when (level) {
    FieldLevel.NORMAL -> "Magnetic field strength weak"
    FieldLevel.LOW -> "Magnetic field strength low"
    FieldLevel.MEDIUM -> "Magnetic field strength medium"
    FieldLevel.HIGH -> "Magnetic field strength high"
    FieldLevel.DANGER -> "Magnetic field strength strong"
    FieldLevel.OVERLOAD -> "Magnetic field at max field range"
}
