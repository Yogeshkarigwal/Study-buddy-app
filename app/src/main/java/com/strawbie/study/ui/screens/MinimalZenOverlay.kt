package com.strawbie.study.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.strawbie.study.service.FocusTimerState
import com.strawbie.study.service.TimerMode
import com.strawbie.study.service.TimerPhase
import com.strawbie.study.service.TimerStatus
import com.strawbie.study.ui.components.GlassCard
import com.strawbie.study.ui.theme.LocalStrawbieColors
import com.strawbie.study.util.DayKeyHelper
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Minimal Zen Mode:
 * Shows ONLY the full-bleed animated background scene and a sleek floating
 * clock/timer positioned neatly on the side. Tap timer to Play/Pause or swap sides.
 */
@Composable
fun MinimalZenOverlay(
    timerState: FocusTimerState,
    sideRight: Boolean,
    sceneTitle: String,
    onSwapSide: () -> Unit,
    onToggleTimer: () -> Unit,
    onExitMinimal: () -> Unit,
) {
    val c = LocalStrawbieColors.current
    var currentClock by remember { mutableStateOf(formatNowClock()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentClock = formatNowClock()
            delay(15_000L)
        }
    }

    val timerRunning = timerState.status == TimerStatus.RUNNING
    val showCountdown = timerState.status != TimerStatus.IDLE
    val bigText = if (showCountdown) {
        if (timerState.mode == TimerMode.OPEN) DayKeyHelper.formatDuration(timerState.elapsedSeconds)
        else DayKeyHelper.formatDuration(timerState.remainingSeconds)
    } else {
        currentClock
    }
    val labelText = when {
        showCountdown && timerState.mode == TimerMode.OPEN -> "OPEN FOCUS"
        showCountdown && timerState.phase == TimerPhase.BREAK -> "BREAK"
        showCountdown -> "FOCUS TIMER"
        else -> sceneTitle.uppercase()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(18.dp),
    ) {
        // Discreet top corner controls
        Row(
            modifier = Modifier
                .align(if (sideRight) Alignment.TopStart else Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = c.surfaceGlass,
                border = BorderStroke(1.dp, c.borderGlass),
            ) {
                IconButton(onClick = onSwapSide, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Rounded.SwapHoriz,
                        contentDescription = "Move clock side",
                        tint = c.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = c.surfaceGlass,
                border = BorderStroke(1.dp, c.borderGlass),
            ) {
                IconButton(onClick = onExitMinimal, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Rounded.FullscreenExit,
                        contentDescription = "Exit Minimal Mode",
                        tint = c.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // Sleek floating side clock / live focus timer
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(
                if (sideRight) Alignment.CenterEnd else Alignment.CenterStart
            ),
        ) {
            GlassCard(
                shape = RoundedCornerShape(26.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                onClick = onToggleTimer,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = labelText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = c.accent,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = bigText,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp),
                        color = c.textPrimary,
                    )
                    if (showCountdown) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = currentClock,
                            fontSize = 12.sp,
                            color = c.textSecondary,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = CircleShape,
                        color = c.accent,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Play or pause",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatNowClock(): String {
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
}
