package com.strawbie.study.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.strawbie.study.R
import com.strawbie.study.data.db.ShopItemEntity
import com.strawbie.study.data.prefs.UserPrefs
import com.strawbie.study.ui.components.GlassCard
import com.strawbie.study.ui.theme.StrawberryBlush
import kotlin.math.roundToInt

/**
 * Full-screen landscape room inspector: rotates to landscape automatically
 * so the user can view the entire room and tap any placed item for details.
 */
@Composable
fun RoomInspectorScreen(
    userPrefs: UserPrefs,
    placedItems: List<ShopItemEntity>,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity

    DisposableEffect(Unit) {
        val previous = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            // Keep clean portrait default on return
            if (previous != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED &&
                previous != ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            ) {
                activity?.requestedOrientation = previous
            }
        }
    }

    var selectedItem by remember { mutableStateOf<ShopItemEntity?>(null) }
    val useNight = userPrefs.isChillMode || userPrefs.activeRoomTheme == "MIDNIGHT"
    val themeTint = when {
        userPrefs.isChillMode -> Color(0x30120E28)
        userPrefs.activeRoomTheme == "SAKURA" -> Color(0x22FFB2C4)
        userPrefs.activeRoomTheme == "MATCHA" -> Color(0x20A8D5B2)
        else -> Color.Transparent
    }

    val infinite = rememberInfiniteTransition(label = "hotspot_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        Image(
            painter = painterResource(
                if (useNight) R.drawable.room_chill_landscape else R.drawable.room_study_landscape
            ),
            contentDescription = "Interactive landscape room view",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clickable { selectedItem = null },
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(themeTint)
        )

        // Placed interactive room item pins
        placedItems
            .filter { it.category == "DESK" || it.category == "CHARM" }
            .forEach { item ->
                val isSelected = selectedItem?.id == item.id
                val pinSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { 42.dp.toPx() }
                val x = (item.anchorX * widthPx - pinSizePx / 2f).roundToInt()
                val y = (item.anchorY * heightPx - pinSizePx / 2f).roundToInt()

                Surface(
                    shape = CircleShape,
                    color = if (isSelected) StrawberryBlush else Color(0xCCFFF8F2),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.5.dp,
                        color = if (isSelected) Color.White else StrawberryBlush,
                    ),
                    modifier = Modifier
                        .offset { IntOffset(x, y) }
                        .size(42.dp)
                        .scale(if (isSelected) 1.15f else pulse)
                        .clip(CircleShape)
                        .clickable { selectedItem = item },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(item.iconEmoji, fontSize = 18.sp)
                    }
                }
            }

        // Top overlay header & Exit button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xAA1F1622),
            ) {
                Text(
                    text = "⚡ Hardware Studio · Tap any glowing item (${placedItems.count { it.category == "DESK" || it.category == "CHARM" }} placed)",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }

            Surface(
                shape = CircleShape,
                color = Color(0xAA1F1622),
            ) {
                IconButton(onClick = onExit) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Exit landscape room inspector",
                        tint = Color.White,
                    )
                }
            }
        }

        // Detail card when user taps an item
        AnimatedVisibility(
            visible = selectedItem != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(16.dp),
        ) {
            selectedItem?.let { item ->
                GlassCard(
                    strong = true,
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth(0.75f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = StrawberryBlush.copy(alpha = 0.2f),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(item.iconEmoji, fontSize = 24.sp)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = StrawberryBlush,
                                ) {
                                    Text(
                                        text = "${item.category} · ${item.rarity}",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "\"${item.flavorText}\"",
                                fontSize = 11.sp,
                                color = StrawberryBlush,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}
