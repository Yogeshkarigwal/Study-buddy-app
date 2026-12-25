package com.strawbie.study.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.strawbie.study.R
import com.strawbie.study.ui.theme.HoneyGold
import com.strawbie.study.ui.theme.LocalStrawbieColors
import com.strawbie.study.ui.theme.StrawberryBlush
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    strong: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalStrawbieColors.current
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = if (strong) c.surfaceGlassStrong else c.surfaceGlass,
        border = BorderStroke(1.dp, c.borderGlass),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun GlassPill(
    text: String,
    modifier: Modifier = Modifier,
    leadingEmoji: String? = null,
    backgroundColor: Color? = null,
    textColor: Color? = null,
    horizontalPadding: Dp = 12.dp,
    verticalPadding: Dp = 7.dp,
    onClick: (() -> Unit)? = null,
) {
    val c = LocalStrawbieColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(50),
        color = backgroundColor ?: c.chipFill,
        border = BorderStroke(1.dp, c.borderGlass),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (leadingEmoji != null) {
                Text(text = leadingEmoji, fontSize = 13.sp)
            }
            Text(
                text = text,
                color = textColor ?: c.textPrimary,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
fun RoomBackdrop(
    isChillMode: Boolean,
    roomTheme: String,
    selectedSceneId: String = "BRICK_DAWN",
    autoSceneByMode: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val effectiveSceneId = if (autoSceneByMode) {
        if (isChillMode || roomTheme == "MIDNIGHT") "PROBING" else "BRICK_DAWN"
    } else {
        selectedSceneId
    }
    val scene = com.strawbie.study.data.model.LabScenes.byId(effectiveSceneId)
    val useDarkOverlay = isChillMode || scene.isNight || roomTheme == "MIDNIGHT"
    val themeTint = when {
        isChillMode -> Color(0x36121426)
        roomTheme == "SAKURA" -> Color(0x22FFB2C4)
        roomTheme == "MATCHA" -> Color(0x20A8D5B2)
        roomTheme == "MIDNIGHT" -> Color(0x2C151830)
        else -> Color(0x10FFE2C2)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Crossfade(
            targetState = scene.drawableRes,
            animationSpec = tween(550),
            label = "scene_art_crossfade",
        ) { resId ->
            Image(
                painter = painterResource(id = resId),
                contentDescription = scene.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Theme color wash
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(themeTint)
        )

        // Subtle atmospheric readability gradient top/bottom so frosted glass UI pops cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to (if (useDarkOverlay) Color(0x9E121424) else Color(0x66FFF4EB)),
                        0.32f to Color.Transparent,
                        0.70f to Color.Transparent,
                        1.0f to (if (useDarkOverlay) Color(0xB30F1220) else Color(0x78FFF0E5)),
                    )
                )
        )

        // Ambient floating particles (subtle golden dust / studio sparks)
        AmbientRoomParticles(isNight = useDarkOverlay)
    }
}

@Composable
private fun AmbientRoomParticles(isNight: Boolean) {
    val infinite = rememberInfiniteTransition(label = "ambient_particles")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "particle_phase",
    )

    val seeds = remember {
        listOf(
            floatArrayOf(0.14f, 0.22f, 3.2f, 0.8f),
            floatArrayOf(0.32f, 0.14f, 2.4f, 1.3f),
            floatArrayOf(0.58f, 0.28f, 3.6f, 0.6f),
            floatArrayOf(0.81f, 0.18f, 2.8f, 1.1f),
            floatArrayOf(0.24f, 0.48f, 2.5f, 0.9f),
            floatArrayOf(0.76f, 0.44f, 3.1f, 1.4f),
            floatArrayOf(0.47f, 0.62f, 2.2f, 0.7f),
            floatArrayOf(0.89f, 0.66f, 2.7f, 1.0f),
            floatArrayOf(0.10f, 0.72f, 2.3f, 1.2f),
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val baseColor = if (isNight) Color(0xFFFFE6A8) else Color(0xFFFFFBF0)
        seeds.forEachIndexed { idx, s ->
            val driftY = (s[1] - phase * s[3] * 0.28f + 1f) % 1f
            val driftX = s[0] + sin((phase * 2.0 * PI) + idx).toFloat() * 0.025f
            val twinkle = 0.28f + 0.45f * ((sin(phase * 4.0 * PI + idx * 1.4) + 1.0) * 0.5).toFloat()
            drawCircle(
                color = baseColor.copy(alpha = twinkle),
                radius = s[2] * density,
                center = Offset(driftX * size.width, driftY * size.height),
            )
        }
    }
}

@Composable
fun CelebrationBurstOverlay(
    triggerId: Long,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(triggerId) {
        if (triggerId > 0L) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            )
        }
    }

    val p = progress.value
    if (p >= 0.99f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.45f
        val colors = listOf(StrawberryBlush, HoneyGold, Color(0xFFFFB7C5), Color(0xFF9DE0B5), Color.White)
        val count = 20
        for (i in 0 until count) {
            val angle = (i.toFloat() / count) * (2.0 * PI).toFloat()
            val speed = 130f + (i % 4) * 55f
            val radius = (1f - p) * (5f + (i % 3) * 3f) * density
            val x = cx + cos(angle) * speed * p * density
            val y = cy + sin(angle) * speed * p * density + (p * p * 120f * density)
            drawCircle(
                color = colors[i % colors.size].copy(alpha = (1f - p).coerceIn(0f, 1f)),
                radius = radius,
                center = Offset(x, y),
            )
        }
    }
}
