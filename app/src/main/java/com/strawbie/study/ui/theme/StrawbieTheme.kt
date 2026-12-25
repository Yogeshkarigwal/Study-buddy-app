package com.strawbie.study.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val StrawberryBlush = Color(0xFFFF7B89)
val StrawberryDeep = Color(0xFFD94F62)
val StrawberrySoft = Color(0xFFFFD6DC)
val WarmCream = Color(0xFFFFF6EE)
val EspressoInk = Color(0xFF3A262A)
val SoftCocoa = Color(0xFF6B4F55)
val MatchaSage = Color(0xFF7CB28A)
val HoneyGold = Color(0xFFF6C26B)
val TwilightIndigo = Color(0xFF1A1730)
val LavenderMist = Color(0xFFB9A8EA)

data class StrawbieGlassColors(
    val isDark: Boolean,
    val surfaceGlass: Color,
    val surfaceGlassStrong: Color,
    val borderGlass: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentMuted: Color,
    val chipFill: Color,
    val navBarFill: Color,
    val roomTint: Color,
)

private val StudyGlassColors = StrawbieGlassColors(
    isDark = false,
    surfaceGlass = Color(0xCCFFF8F3),
    surfaceGlassStrong = Color(0xEBFFFDFB),
    borderGlass = Color(0x88FFFFFF),
    textPrimary = Color(0xFF3A262A),
    textSecondary = Color(0xFF72555B),
    accent = StrawberryBlush,
    accentMuted = Color(0x38FF7B89),
    chipFill = Color(0xB8FFFFFF),
    navBarFill = Color(0xE0FFF7F1),
    roomTint = Color(0x18FFE0C4),
)

private val ChillGlassColors = StrawbieGlassColors(
    isDark = true,
    surfaceGlass = Color(0xBD1E1A36),
    surfaceGlassStrong = Color(0xE6251F42),
    borderGlass = Color(0x45D6CCFF),
    textPrimary = Color(0xFFF8F2FF),
    textSecondary = Color(0xFFCBBEE6),
    accent = StrawberryBlush,
    accentMuted = Color(0x44FF7B89),
    chipFill = Color(0x40332C59),
    navBarFill = Color(0xDF1B1730),
    roomTint = Color(0x4816112E),
)

val LocalStrawbieColors = staticCompositionLocalOf { StudyGlassColors }

private val StrawbieTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 46.sp,
        lineHeight = 52.sp,
        letterSpacing = (-1.0).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
    ),
)

@Composable
fun StrawbieTheme(
    isChillMode: Boolean,
    content: @Composable () -> Unit,
) {
    val glass = if (isChillMode) ChillGlassColors else StudyGlassColors
    val colorScheme = if (isChillMode) {
        darkColorScheme(
            primary = StrawberryBlush,
            onPrimary = Color.White,
            secondary = LavenderMist,
            background = TwilightIndigo,
            surface = Color(0xFF231E3D),
            onBackground = Color(0xFFF8F2FF),
            onSurface = Color(0xFFF8F2FF),
        )
    } else {
        lightColorScheme(
            primary = StrawberryBlush,
            onPrimary = Color.White,
            secondary = MatchaSage,
            background = WarmCream,
            surface = Color(0xFFFFFBF7),
            onBackground = EspressoInk,
            onSurface = EspressoInk,
        )
    }

    CompositionLocalProvider(LocalStrawbieColors provides glass) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StrawbieTypography,
            content = content,
        )
    }
}
