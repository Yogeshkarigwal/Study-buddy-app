package com.strawbie.study.data.model

import androidx.annotation.DrawableRes
import com.strawbie.study.R

data class LabScene(
    val id: String,
    val title: String,
    val subtitle: String,
    @DrawableRes val drawableRes: Int,
    val isNight: Boolean,
)

object LabScenes {
    val all: List<LabScene> = listOf(
        LabScene(
            id = "BRICK_DAWN",
            title = "Brick Loft Dawn",
            subtitle = "Morning studio · STM32 loupe",
            drawableRes = R.drawable.scene_brick_dawn,
            isNight = false,
        ),
        LabScene(
            id = "WHITEBOARD",
            title = "Whiteboard Sprint",
            subtitle = "Architecture · Night city",
            drawableRes = R.drawable.scene_whiteboard,
            isNight = false,
        ),
        LabScene(
            id = "PROBING",
            title = "Midnight Lab",
            subtitle = "Breadboard test · Lamp glow",
            drawableRes = R.drawable.scene_probing,
            isNight = true,
        ),
        LabScene(
            id = "COFFEE_CITY",
            title = "City Lights Focus",
            subtitle = "Coffee & LOQ · Skyline",
            drawableRes = R.drawable.scene_coffee_city,
            isNight = true,
        ),
        LabScene(
            id = "SKETCH_LEFT",
            title = "Blueprint Dusk",
            subtitle = "Schematic desk · Left window",
            drawableRes = R.drawable.scene_sketch_left,
            isNight = true,
        ),
        LabScene(
            id = "SKETCH_RIGHT",
            title = "Firmware Night",
            subtitle = "Schematic desk · Starry window",
            drawableRes = R.drawable.scene_sketch_right,
            isNight = true,
        ),
    )

    fun byId(id: String): LabScene = all.firstOrNull { it.id == id } ?: all.first()

    fun nextAfter(id: String): LabScene {
        val idx = all.indexOfFirst { it.id == id }.takeIf { it >= 0 } ?: 0
        return all[(idx + 1) % all.size]
    }
}
