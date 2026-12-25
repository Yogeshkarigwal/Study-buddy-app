package com.strawbie.study.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.strawbie.study.MainActivity
import com.strawbie.study.StrawbieApplication
import com.strawbie.study.data.prefs.UserPrefs
import com.strawbie.study.service.FocusTimerService
import com.strawbie.study.service.TimerMode
import com.strawbie.study.service.TimerStatus
import com.strawbie.study.ui.components.GlassCard
import com.strawbie.study.ui.components.RoomBackdrop
import com.strawbie.study.ui.theme.LocalStrawbieColors
import com.strawbie.study.ui.theme.StrawbieTheme
import com.strawbie.study.util.DayKeyHelper
import kotlinx.coroutines.launch

/**
 * Full-screen focus shield displayed whenever Locket intercepts a blocked app.
 * Early unlock costs 1 Spark (◈) if the user has one (never permanently locks you out).
 */
class LocketShieldActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val blockedLabel = intent.getStringExtra(EXTRA_BLOCKED_LABEL) ?: "this app"
        val blockedPkg = intent.getStringExtra(EXTRA_BLOCKED_PACKAGE) ?: ""
        val app = application as StrawbieApplication

        setContent {
            val prefs by app.preferences.prefsFlow.collectAsState(initial = UserPrefs())
            val timer by FocusTimerService.state.collectAsState()
            val scope = rememberCoroutineScope()

            StrawbieTheme(
                isChillMode = prefs.isChillMode,
                sceneId = prefs.selectedSceneId,
                autoSceneByMode = prefs.autoSceneByMode,
            ) {
                val c = LocalStrawbieColors.current
                Box(modifier = Modifier.fillMaxSize()) {
                    RoomBackdrop(
                        isChillMode = true,
                        roomTheme = prefs.activeRoomTheme,
                        selectedSceneId = prefs.selectedSceneId,
                        autoSceneByMode = prefs.autoSceneByMode,
                        liveAnimationEnabled = prefs.liveAnimationEnabled,
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        GlassCard(
                            strong = true,
                            shape = RoundedCornerShape(30.dp),
                            contentPadding = PaddingValues(26.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = c.accentMuted,
                                    modifier = Modifier.size(64.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Lock,
                                            contentDescription = "Locked",
                                            tint = c.accent,
                                            modifier = Modifier.size(32.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = "$blockedLabel is locked",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = c.textPrimary,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(6.dp))
                                val statusLine = when {
                                    prefs.locketMode == "INDEFINITE" ->
                                        "Indefinite Locket is active until you unlock it."
                                    timer.status == TimerStatus.RUNNING && timer.mode == TimerMode.OPEN ->
                                        "Open Focus active (${DayKeyHelper.formatDuration(timer.elapsedSeconds)} elapsed)"
                                    timer.status == TimerStatus.RUNNING ->
                                        "Focus block remaining: ${DayKeyHelper.formatDuration(timer.remainingSeconds)}"
                                    else -> "Stay in your flow — Locket is keeping distractions paused."
                                }
                                Text(
                                    text = statusLine,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Your balance: ◈ ${prefs.strawberryBalance} Sparks",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.accent,
                                )
                                Spacer(Modifier.height(20.dp))

                                Button(
                                    onClick = {
                                        startActivity(
                                            Intent(this@LocketShieldActivity, MainActivity::class.java).apply {
                                                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                            }
                                        )
                                        finish()
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                                    modifier = Modifier.fillMaxWidth().height(50.dp),
                                ) {
                                    Text("Back to Focus Lab", fontWeight = FontWeight.SemiBold)
                                }

                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            if (prefs.strawberryBalance > 0) {
                                                app.preferences.spendStrawberries(1)
                                            }
                                            if (prefs.locketMode == "INDEFINITE") {
                                                app.preferences.setLocketEnabled(false)
                                            } else {
                                                // Temporary 15-minute early unlock pass for current focus session
                                                app.preferences.setLocketTempUnlockedUntil(
                                                    System.currentTimeMillis() + 15 * 60_000L
                                                )
                                            }
                                            if (blockedPkg.isNotBlank()) {
                                                packageManager.getLaunchIntentForPackage(blockedPkg)?.let { launch ->
                                                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    startActivity(launch)
                                                }
                                            }
                                            finish()
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = if (prefs.strawberryBalance > 0) "Unlock Early (Cost: 1 ◈ Spark)"
                                        else "Unlock Early (0 ◈ left)",
                                        color = c.textSecondary,
                                        fontSize = 13.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_BLOCKED_LABEL = "extra_blocked_label"
        const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"
    }
}
