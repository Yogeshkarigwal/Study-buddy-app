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
import com.strawbie.study.data.model.LabScenes
import com.strawbie.study.data.model.ScenePalette

val DefaultAccent = Color(0xFFD07A42)
val StudioSage = Color(0xFF6B9E78)
val StudioAmber = Color(0xFFE8B45E)

// Kept as alias names so older references stay clean & dynamically colored.
val StrawberryBlush = DefaultAccent
val MatchaSage = StudioSage
val HoneyGold = StudioAmber

data class StrawbieGlassColors(
    val isDark: Boolean,
    val surfaceGlass: Color,
    val surfaceGlassStrong: Color,
    val borderGlass: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentMuted: Color,
    val secondary: Color,
    val chipFill: Color,
    val navBarFill: Color,
    val roomTint: Color,
)

private fun ScenePalette.toGlassColors(forceDark: Boolean): StrawbieGlassColors {
    val dark = forceDark || isDark
    return if (forceDark && !isDark) {
        StrawbieGlassColors(
            isDark = true,
            surfaceGlass = Color(0xC2181E2B),
            surfaceGlassStrong = Color(0xE81E2636),
            borderGlass = accent.copy(alpha = 0.42f),
            textPrimary = Color(0xFFF3F6FA),
            textSecondary = Color(0xFFB5C1D0),
            accent = accent,
            accentDeep = accentDeep,
            accentMuted = accent.copy(alpha = 0.28f),
            secondary = secondary,
            chipFill = Color(0x66222C3D),
            navBarFill = Color(0xE3141A26),
            roomTint = Color(0x400E1320),
        )
    } else {
        StrawbieGlassColors(
            isDark = dark,
            surfaceGlass = surfaceGlass,
            surfaceGlassStrong = surfaceGlassStrong,
            borderGlass = borderGlass,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            accent = accent,
            accentDeep = accentDeep,
            accentMuted = accent.copy(alpha = if (dark) 0.28f else 0.19f),
            secondary = secondary,
            chipFill = chipFill,
            navBarFill = navBarFill,
            roomTint = if (dark) Color(0x280D111D) else Color(0x10FFE2C2),
        )
    }
}

val LocalStrawbieColors = staticCompositionLocalOf {
    LabScenes.all.first().palette.toGlassColors(forceDark = false)
}

private val StudioTypography = Typography(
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
    sceneId: String = "BRICK_DAWN",
    autoSceneByMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val effectiveSceneId = if (autoSceneByMode) {
        if (isChillMode) "PROBING" else "BRICK_DAWN"
    } else {
        sceneId
    }
    val scene = LabScenes.byId(effectiveSceneId)
    val glass = scene.palette.toGlassColors(forceDark = isChillMode)

    val colorScheme = if (glass.isDark) {
        darkColorScheme(
            primary = glass.accent,
            onPrimary = Color.White,
            secondary = glass.secondary,
            background = Color(0xFF121722),
            surface = Color(0xFF192130),
            onBackground = glass.textPrimary,
            onSurface = glass.textPrimary,
        )
    } else {
        lightColorScheme(
            primary = glass.accent,
            onPrimary = Color.White,
            secondary = glass.secondary,
            background = Color(0xFFF9F3EC),
            surface = Color(0xFFFFFCF8),
            onBackground = glass.textPrimary,
            onSurface = glass.textPrimary,
        )
    }

    CompositionLocalProvider(LocalStrawbieColors provides glass) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StudioTypography,
            content = content,
        )
    }
}
