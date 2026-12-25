package com.strawbie.study.data.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.strawbie.study.R

data class SceneFrame(
    @DrawableRes val drawableRes: Int,
    val activityLabel: String,
)

data class ScenePalette(
    val isDark: Boolean,
    val accent: Color,
    val accentDeep: Color,
    val secondary: Color,
    val surfaceGlass: Color,
    val surfaceGlassStrong: Color,
    val borderGlass: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val chipFill: Color,
    val navBarFill: Color,
    val gradientTop: Color,
    val gradientBottom: Color,
    val particleTint: Color,
)

data class LabScene(
    val id: String,
    val title: String,
    val subtitle: String,
    @DrawableRes val drawableRes: Int,
    val isNight: Boolean,
    val palette: ScenePalette,
    val frames: List<SceneFrame>,
    /** Normalized coffee mug steam anchor (0..1) */
    val steamOrigin: Pair<Float, Float>,
    /** Normalized STM32/breadboard LED blink positions (0..1) */
    val ledOrigins: List<Pair<Float, Float>>,
    /** Normalized laptop glow anchor (0..1) */
    val laptopGlowOrigin: Pair<Float, Float>,
)

object LabScenes {
    val all: List<LabScene> = listOf(
        LabScene(
            id = "BRICK_DAWN",
            title = "Brick Loft Dawn",
            subtitle = "Morning studio · Copper & sunlit brick",
            drawableRes = R.drawable.scene_brick_dawn,
            isNight = false,
            palette = ScenePalette(
                isDark = false,
                accent = Color(0xFFD07A42),
                accentDeep = Color(0xFF9F5323),
                secondary = Color(0xFF5D8AA8),
                surfaceGlass = Color(0xCCFDF6EE),
                surfaceGlassStrong = Color(0xEBFFFBF6),
                borderGlass = Color(0x99F3D2B6),
                textPrimary = Color(0xFF2B211B),
                textSecondary = Color(0xFF6B5346),
                chipFill = Color(0xC2FFF4E8),
                navBarFill = Color(0xE6FAF1E8),
                gradientTop = Color(0x6BFFF2E4),
                gradientBottom = Color(0x883A261B),
                particleTint = Color(0xFFFFE5BA),
            ),
            frames = listOf(
                SceneFrame(R.drawable.scene_brick_dawn, "Inspecting STM32"),
                SceneFrame(R.drawable.scene_brick_dawn_pen, "Thinking · pen"),
                SceneFrame(R.drawable.scene_brick_dawn_laptop, "Switching tabs"),
            ),
            steamOrigin = 0.87f to 0.65f,
            ledOrigins = listOf(0.60f to 0.72f, 0.66f to 0.72f, 0.70f to 0.71f),
            laptopGlowOrigin = 0.14f to 0.73f,
        ),
        LabScene(
            id = "WHITEBOARD",
            title = "Whiteboard Sprint",
            subtitle = "Olive sage · System architecture",
            drawableRes = R.drawable.scene_whiteboard,
            isNight = false,
            palette = ScenePalette(
                isDark = false,
                accent = Color(0xFF6A8458),
                accentDeep = Color(0xFF475C39),
                secondary = Color(0xFFD49A48),
                surfaceGlass = Color(0xCCF4F5EE),
                surfaceGlassStrong = Color(0xEBF8FAF4),
                borderGlass = Color(0x99C7D4BA),
                textPrimary = Color(0xFF232B20),
                textSecondary = Color(0xFF56634F),
                chipFill = Color(0xC0EEF2E8),
                navBarFill = Color(0xE6EEF1E8),
                gradientTop = Color(0x66EEF2E8),
                gradientBottom = Color(0x88242C22),
                particleTint = Color(0xFFFFE9BE),
            ),
            frames = listOf(
                SceneFrame(R.drawable.scene_whiteboard, "Planning architecture"),
            ),
            steamOrigin = 0.52f to 0.48f,
            ledOrigins = listOf(0.16f to 0.82f, 0.21f to 0.82f, 0.26f to 0.82f),
            laptopGlowOrigin = 0.72f to 0.72f,
        ),
        LabScene(
            id = "PROBING",
            title = "Midnight Lab",
            subtitle = "Slate blue · Lamp & breadboard",
            drawableRes = R.drawable.scene_probing,
            isNight = true,
            palette = ScenePalette(
                isDark = true,
                accent = Color(0xFF5BA4CF),
                accentDeep = Color(0xFF33739B),
                secondary = Color(0xFFF0B35E),
                surfaceGlass = Color(0xBD152030),
                surfaceGlassStrong = Color(0xE31B283C),
                borderGlass = Color(0x5282B8D9),
                textPrimary = Color(0xFFF0F6FC),
                textSecondary = Color(0xFFAEC3D6),
                chipFill = Color(0x55223348),
                navBarFill = Color(0xE0131D2B),
                gradientTop = Color(0x9E0E1520),
                gradientBottom = Color(0xB80A1019),
                particleTint = Color(0xFFFFD88A),
            ),
            frames = listOf(
                SceneFrame(R.drawable.scene_probing, "Probing circuit"),
            ),
            steamOrigin = 0.92f to 0.80f,
            ledOrigins = listOf(0.67f to 0.62f, 0.71f to 0.63f, 0.75f to 0.61f),
            laptopGlowOrigin = 0.77f to 0.66f,
        ),
        LabScene(
            id = "COFFEE_CITY",
            title = "City Lights Focus",
            subtitle = "Crimson rust · Twilight skyline",
            drawableRes = R.drawable.scene_coffee_city,
            isNight = true,
            palette = ScenePalette(
                isDark = true,
                accent = Color(0xFFD97254),
                accentDeep = Color(0xFFA64B32),
                secondary = Color(0xFF7CA4DE),
                surfaceGlass = Color(0xBD191F32),
                surfaceGlassStrong = Color(0xE3212840),
                borderGlass = Color(0x52C98A74),
                textPrimary = Color(0xFFF9F3EF),
                textSecondary = Color(0xFFC5B8C0),
                chipFill = Color(0x552B2B44),
                navBarFill = Color(0xE014192A),
                gradientTop = Color(0x9C101526),
                gradientBottom = Color(0xBA0C101E),
                particleTint = Color(0xFFFFD3B5),
            ),
            frames = listOf(
                SceneFrame(R.drawable.scene_coffee_city, "Coffee break"),
                SceneFrame(R.drawable.scene_coffee_city_pen, "Thinking · pen"),
                SceneFrame(R.drawable.scene_coffee_city_laptop, "Switching tabs"),
            ),
            steamOrigin = 0.49f to 0.36f,
            ledOrigins = listOf(0.66f to 0.73f, 0.71f to 0.72f, 0.76f to 0.73f),
            laptopGlowOrigin = 0.24f to 0.68f,
        ),
        LabScene(
            id = "SKETCH_LEFT",
            title = "Blueprint Dusk",
            subtitle = "Sage teal · Dusk schematics",
            drawableRes = R.drawable.scene_sketch_left,
            isNight = true,
            palette = ScenePalette(
                isDark = true,
                accent = Color(0xFF6EA99B),
                accentDeep = Color(0xFF427A6E),
                secondary = Color(0xFFE3B368),
                surfaceGlass = Color(0xBD1B232D),
                surfaceGlassStrong = Color(0xE3222C38),
                borderGlass = Color(0x528FC7B9),
                textPrimary = Color(0xFFF2F7F6),
                textSecondary = Color(0xFFB3C7C3),
                chipFill = Color(0x55283540),
                navBarFill = Color(0xE0161D26),
                gradientTop = Color(0x99121922),
                gradientBottom = Color(0xB80E141C),
                particleTint = Color(0xFFFFE4AE),
            ),
            frames = listOf(
                SceneFrame(R.drawable.scene_sketch_left, "Drafting roadmap"),
            ),
            steamOrigin = 0.20f to 0.56f,
            ledOrigins = listOf(0.82f to 0.75f, 0.87f to 0.74f, 0.91f to 0.76f),
            laptopGlowOrigin = 0.16f to 0.70f,
        ),
        LabScene(
            id = "SKETCH_RIGHT",
            title = "Firmware Night",
            subtitle = "Circuit cyan · Starry night",
            drawableRes = R.drawable.scene_sketch_right,
            isNight = true,
            palette = ScenePalette(
                isDark = true,
                accent = Color(0xFF56B6C2),
                accentDeep = Color(0xFF2D8591),
                secondary = Color(0xFFE5C07B),
                surfaceGlass = Color(0xBD141D2B),
                surfaceGlassStrong = Color(0xE31B2637),
                borderGlass = Color(0x527CD4DE),
                textPrimary = Color(0xFFEFF7FA),
                textSecondary = Color(0xFFAABFCF),
                chipFill = Color(0x551F2E40),
                navBarFill = Color(0xE0101824),
                gradientTop = Color(0xA00D1420),
                gradientBottom = Color(0xBB090F18),
                particleTint = Color(0xFFCDEEF2),
            ),
            frames = listOf(
                SceneFrame(R.drawable.scene_sketch_right, "Writing firmware"),
            ),
            steamOrigin = 0.20f to 0.56f,
            ledOrigins = listOf(0.82f to 0.75f, 0.87f to 0.74f, 0.91f to 0.76f),
            laptopGlowOrigin = 0.16f to 0.70f,
        ),
    )

    fun byId(id: String): LabScene = all.firstOrNull { it.id == id } ?: all.first()

    fun nextAfter(id: String): LabScene {
        val idx = all.indexOfFirst { it.id == id }.takeIf { it >= 0 } ?: 0
        return all[(idx + 1) % all.size]
    }
}
