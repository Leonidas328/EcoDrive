package com.ecodrive.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object EcoColors {
    val VoidBlack = Color(0xFF05070C)
    val Obsidian = Color(0xFF080C14)
    val Surface = Color(0xFF0F1623)
    val SurfaceGlass = Color(0xD9111927)
    val SurfaceElevated = Color(0xFF162033)
    val Border = Color(0xFF22324A)
    val BorderBright = Color(0xFF334C6F)

    val Cyan = Color(0xFF00E5FF)
    val Emerald = Color(0xFF00F08A)
    val Amber = Color(0xFFFFB300)
    val Coral = Color(0xFFFF3B5C)

    val Gold = Color(0xFFFFD54F)
    val Silver = Color(0xFFCFD8DC)
    val Bronze = Color(0xFFE0915B)

    val TextPrimary = Color(0xFFF5F9FF)
    val TextSecondary = Color(0xFFB5C4DA)
    val TextMuted = Color(0xFF7B90AD)
}

object EcoType {
    val DisplayNumeric = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontFeatureSettings = "tnum",
        letterSpacing = (-1).sp
    )
    val LabelTrack = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.6.sp
    )
}

private val EcoDarkScheme = darkColorScheme(
    primary = EcoColors.Cyan,
    onPrimary = EcoColors.VoidBlack,
    secondary = EcoColors.Emerald,
    onSecondary = EcoColors.VoidBlack,
    tertiary = EcoColors.Amber,
    background = EcoColors.Obsidian,
    onBackground = EcoColors.TextPrimary,
    surface = EcoColors.Surface,
    onSurface = EcoColors.TextPrimary,
    surfaceVariant = EcoColors.SurfaceElevated,
    onSurfaceVariant = EcoColors.TextMuted,
    error = EcoColors.Coral,
    outline = EcoColors.Border
)

@Composable
fun EcoDriveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EcoDarkScheme,
        typography = Typography(),
        content = content
    )
}
