package com.ecodrive.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ecodrive.app.R

/**
 * Refined matte dark automotive palette inspired by Polestar, Porsche Track Precision, and Whoop.
 * True OLED obsidian base, restrained single signal accent (Signal Mint), hairline elevation.
 */
object EcoColors {
    val VoidBlack = Color(0xFF07080A)       // OLED canvas
    val Surface = Color(0xFF101217)         // Graphite primary card
    val SurfaceElevated = Color(0xFF171A21) // Subtle lift / interactive
    val SurfaceGlass = Color(0xE6101217)    // Floating dock / pill overlay
    val Hairline = Color(0xFF20252F)        // Crisp 1dp divider
    val HairlineStrong = Color(0xFF2D3442)  // Focused / active border

    val Mint = Color(0xFF2EE59D)            // Primary signal accent
    val MintSoft = Color(0x1F2EE59D)        // Subtle 12% tint
    val Amber = Color(0xFFFFB547)           // Rival chase / caution
    val Coral = Color(0xFFFF5566)           // Harsh brake / spike launch

    // Aliases for clean readability
    val TextPrimary = Color(0xFFF6F7F9)
    val TextSecondary = Color(0xFFA0A8B8)
    val TextMuted = Color(0xFF667085)

    // Restrained podium tints
    val Gold = Color(0xFFE7C777)
    val Silver = Color(0xFFC4CCD6)
    val Bronze = Color(0xFFC6936B)
}

object EcoFonts {
    val Display = FontFamily(
        Font(R.font.space_grotesk_bold, FontWeight.Medium),
        Font(R.font.space_grotesk_bold, FontWeight.SemiBold),
        Font(R.font.space_grotesk_bold, FontWeight.Bold)
    )
    val Sans = FontFamily(
        Font(R.font.inter_variable, FontWeight.Normal),
        Font(R.font.inter_variable, FontWeight.Medium),
        Font(R.font.inter_variable, FontWeight.SemiBold),
        Font(R.font.inter_variable, FontWeight.Bold)
    )
    val Mono = FontFamily(
        Font(R.font.jetbrains_mono_variable, FontWeight.Medium),
        Font(R.font.jetbrains_mono_variable, FontWeight.SemiBold),
        Font(R.font.jetbrains_mono_variable, FontWeight.Bold)
    )
}

object EcoType {
    val DisplayHero = TextStyle(
        fontFamily = EcoFonts.Display,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    )
    val TelemetryValue = TextStyle(
        fontFamily = EcoFonts.Mono,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum",
        letterSpacing = (-0.8).sp
    )
    val Label = TextStyle(
        fontFamily = EcoFonts.Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp
    )
    val Body = TextStyle(
        fontFamily = EcoFonts.Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp
    )
}

private val EcoDarkScheme = darkColorScheme(
    primary = EcoColors.Mint,
    onPrimary = EcoColors.VoidBlack,
    secondary = EcoColors.Mint,
    onSecondary = EcoColors.VoidBlack,
    tertiary = EcoColors.Amber,
    background = EcoColors.VoidBlack,
    onBackground = EcoColors.TextPrimary,
    surface = EcoColors.Surface,
    onSurface = EcoColors.TextPrimary,
    surfaceVariant = EcoColors.SurfaceElevated,
    onSurfaceVariant = EcoColors.TextSecondary,
    error = EcoColors.Coral,
    outline = EcoColors.Hairline
)

private val EcoMaterialTypography = Typography(
    displayLarge = EcoType.DisplayHero.copy(fontSize = 40.sp),
    headlineMedium = EcoType.DisplayHero.copy(fontSize = 24.sp),
    titleMedium = TextStyle(fontFamily = EcoFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyMedium = EcoType.Body,
    labelSmall = EcoType.Label
)

@Composable
fun EcoDriveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EcoDarkScheme,
        typography = EcoMaterialTypography,
        content = content
    )
}
