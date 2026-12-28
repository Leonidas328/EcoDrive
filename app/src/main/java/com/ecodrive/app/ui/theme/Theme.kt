package com.ecodrive.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object EcoColors {
    val Obsidian = Color(0xFF080B12)
    val Surface = Color(0xFF101724)
    val SurfaceElevated = Color(0xFF172235)
    val Border = Color(0xFF23344D)
    val Cyan = Color(0xFF00E5FF)
    val Emerald = Color(0xFF00E676)
    val Amber = Color(0xFFFFAB00)
    val Coral = Color(0xFFFF5252)
    val TextPrimary = Color(0xFFF5F9FF)
    val TextMuted = Color(0xFF8FA3BF)
}

private val EcoDarkScheme = darkColorScheme(
    primary = EcoColors.Cyan,
    onPrimary = EcoColors.Obsidian,
    secondary = EcoColors.Emerald,
    onSecondary = EcoColors.Obsidian,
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
        content = content
    )
}
