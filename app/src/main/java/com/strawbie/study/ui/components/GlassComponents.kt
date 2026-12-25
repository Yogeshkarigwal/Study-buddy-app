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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.strawbie.study.data.model.LabScenes
import com.strawbie.study.ui.theme.LocalStrawbieColors
import kotlinx.coroutines.delay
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

/**
 * Living animated studio backdrop:
 * - Cycles gently through multi-frame poses (thinking with pen, switching tabs on laptop, coffee/loupe)
 * - Subtle Ken Burns breathing motion
 * - Animated coffee steam wisps rising from the mug
 * - Realistic blinking STM32/breadboard LED status lights
 * - Laptop screen tab-switch glow pulse + palette-tinted ambient motes
 */
@Composable
fun RoomBackdrop(
    isChillMode: Boolean,
    roomTheme: String,
    selectedSceneId: String = "BRICK_DAWN",
    autoSceneByMode: Boolean = false,
    liveAnimationEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val effectiveSceneId = if (autoSceneByMode) {
        if (isChillMode || roomTheme == "MIDNIGHT") "PROBING" else "BRICK_DAWN"
    } else {
        selectedSceneId
    }
    val scene = LabScenes.byId(effectiveSceneId)
    val palette = scene.palette

    var frameIndex by remember(scene.id) { mutableIntStateOf(0) }
    LaunchedEffect(scene.id, liveAnimationEnabled) {
        if (!liveAnimationEnabled || scene.frames.size <= 1) {
            frameIndex = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(6500L)
            frameIndex = (frameIndex + 1) % scene.frames.size
        }
    }

    val currentFrame = scene.frames[frameIndex.coerceIn(0, scene.frames.lastIndex)]

    val infinite = rememberInfiniteTransition(label = "living_studio")
    val breatheScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = if (liveAnimationEnabled) 1.045f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ken_burns_scale",
    )
    val panX by infinite.animateFloat(
        initialValue = if (liveAnimationEnabled) -8f else 0f,
        targetValue = if (liveAnimationEnabled) 8f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ken_burns_pan",
    )
    val fxPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "fx_phase",
    )

    Box(modifier = modifier.fillMaxSize()) {
        Crossfade(
            targetState = currentFrame.drawableRes,
            animationSpec = tween(durationMillis = 1200),
            label = "pose_crossfade",
        ) { resId ->
            Image(
                painter = painterResource(id = resId),
                contentDescription = "${scene.title} — ${currentFrame.activityLabel}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = breatheScale
                        scaleY = breatheScale
                        translationX = panX
                    },
            )
        }

        // Dynamic living FX layer (coffee steam, STM32 LED blinks, laptop tab-switch shimmer, motes)
        if (liveAnimationEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // 1. Rising curling coffee steam wisps
                val sx = scene.steamOrigin.first * size.width
                val sy = scene.steamOrigin.second * size.height
                for (i in 0 until 3) {
                    val p = (fxPhase + i * 0.33f) % 1f
                    val driftX = sin(p * 2.0 * PI + i).toFloat() * 10f * density
                    val riseY = p * 54f * density
                    val alpha = (1f - p) * sin(p * PI).toFloat() * 0.38f
                    drawCircle(
                        color = Color.White.copy(alpha = alpha.coerceIn(0f, 0.35f)),
                        radius = (6f + p * 12f) * density,
                        center = Offset(sx + driftX, sy - riseY),
                    )
                }

                // 2. Blinking STM32 / breadboard status LEDs
                val ledColors = listOf(Color(0xFF4ADE80), Color(0xFF60A5FA), Color(0xFFFBBF24))
                scene.ledOrigins.forEachIndexed { idx, (lx, ly) ->
                    val pulse = ((sin((fxPhase * 2.0 * PI * (2 + idx)) + idx * 1.9) + 1.0) * 0.5).toFloat()
                    val ledColor = ledColors[idx % ledColors.size]
                    val center = Offset(lx * size.width, ly * size.height)
                    drawCircle(
                        color = ledColor.copy(alpha = 0.22f + pulse * 0.42f),
                        radius = (8f + pulse * 6f) * density,
                        center = center,
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.35f + pulse * 0.5f),
                        radius = 2.5f * density,
                        center = center,
                    )
                }

                // 3. Soft pulsing laptop screen glow (looks like switching tabs!)
                val tabPulse = ((sin(fxPhase * 2.0 * PI * 1.5) + 1.0) * 0.5).toFloat()
                val lgx = scene.laptopGlowOrigin.first * size.width
                val lgy = scene.laptopGlowOrigin.second * size.height
                drawCircle(
                    color = palette.secondary.copy(alpha = 0.05f + tabPulse * 0.14f),
                    radius = 78f * density,
                    center = Offset(lgx, lgy),
                )

                // 4. Subtle ambient dust motes tinted dynamically by scene palette
                val moteCount = 8
                for (i in 0 until moteCount) {
                    val mx = ((0.11f + i * 0.11f) + sin(fxPhase * 2.0 * PI + i).toFloat() * 0.03f) * size.width
                    val my = (((0.18f + (i * 0.17f) % 0.7f) - fxPhase * 0.22f + 1f) % 1f) * size.height
                    val ma = 0.20f + 0.36f * ((sin(fxPhase * 4.0 * PI + i * 1.3) + 1.0) * 0.5).toFloat()
                    drawCircle(
                        color = palette.particleTint.copy(alpha = ma),
                        radius = (2.0f + (i % 3) * 0.9f) * density,
                        center = Offset(mx, my),
                    )
                }
            }
        }

        // Chill / night dimming wash
        if (isChillMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x3D0B0F1A))
            )
        }

        // Atmospheric readability gradient top & bottom synced to scene palette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to palette.gradientTop,
                        0.32f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1.0f to palette.gradientBottom,
                    )
                )
        )
    }
}

@Composable
fun CelebrationBurstOverlay(
    triggerId: Long,
    modifier: Modifier = Modifier,
) {
    val c = LocalStrawbieColors.current
    val progress = remember { Animatable(1f) }
    LaunchedEffect(triggerId) {
        if (triggerId > 0L) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            )
        }
    }

    val p = progress.value
    if (p >= 0.99f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.45f
        val colors = listOf(c.accent, c.secondary, Color(0xFFFFD88A), Color.White)
        val count = 18
        for (i in 0 until count) {
            val angle = (i.toFloat() / count) * (2.0 * PI).toFloat()
            val speed = 125f + (i % 4) * 52f
            val radius = (1f - p) * (4.5f + (i % 3) * 2.5f) * density
            val x = cx + cos(angle) * speed * p * density
            val y = cy + sin(angle) * speed * p * density + (p * p * 110f * density)
            drawCircle(
                color = colors[i % colors.size].copy(alpha = (1f - p).coerceIn(0f, 1f)),
                radius = radius,
                center = Offset(x, y),
            )
        }
    }
}
