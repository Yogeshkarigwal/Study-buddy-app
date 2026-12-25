package com.strawbie.study.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.strawbie.study.BuildConfig
import com.strawbie.study.R
import com.strawbie.study.data.prefs.UserPrefs
import com.strawbie.study.ui.components.GlassCard
import com.strawbie.study.ui.theme.LocalStrawbieColors
import com.strawbie.study.ui.theme.MatchaSage
import com.strawbie.study.ui.theme.StrawberryBlush

@SuppressLint("BatteryLife")
@Composable
fun SettingsScreen(
    userPrefs: UserPrefs,
    totalFocusSeconds: Long,
    totalTasksCompleted: Int,
    onUpdateName: (String) -> Unit,
    onUpdateAlerts: (timer: Boolean, breakAlert: Boolean, vibrate: Boolean, reminders: Boolean) -> Unit,
    onResetSmartShuffle: () -> Unit,
    onSelectScene: (String) -> Unit,
    onToggleAutoScene: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalStrawbieColors.current
    val context = LocalContext.current
    var nameDraft by remember(userPrefs.displayName) { mutableStateOf(userPrefs.displayName) }

    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { notifGranted = it }

    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val batteryUnrestricted = pm.isIgnoringBatteryOptimizations(context.packageName)

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val exactAlarmAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        alarmManager.canScheduleExactAlarms()
    } else true

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Profile & Settings",
            style = MaterialTheme.typography.headlineSmall,
            color = c.textPrimary,
        )

        // Profile summary card
        GlassCard(
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.strawbie_avatar),
                    contentDescription = "Studio avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userPrefs.displayName.ifBlank { "Builder" },
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                    )
                    val totalMins = (totalFocusSeconds / 60L).toInt()
                    Text(
                        text = "$totalMins min focused · $totalTasksCompleted tasks · ${userPrefs.language}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { if (it.length <= 24) nameDraft = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { onUpdateName(nameDraft) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StrawberryBlush),
                ) {
                    Text("Save")
                }
            }
        }

        // Studio Art Backdrop gallery switcher
        GlassCard(
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Studio Backdrop Art",
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
            )
            Text(
                text = "Shift anytime between all 6 custom conceptual scenes.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(10.dp))
            com.strawbie.study.ui.components.SceneThumbnailStrip(
                selectedSceneId = userPrefs.selectedSceneId,
                onSelectScene = { onSelectScene(it.id) },
            )
            Spacer(Modifier.height(6.dp))
            ToggleRow(
                label = "Auto-match Study / Chill lighting",
                checked = userPrefs.autoSceneByMode,
                onChange = onToggleAutoScene,
            )
        }

        // Permissions & Background Reliability (great for Samsung One UI 8.5 / Android 16)
        GlassCard(
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Permissions & Always-On Background",
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
            )
            Text(
                text = "Android requires your one-time tap to keep timer alerts, reminders, and Strawbie Radio running smoothly on Samsung One UI 8.5 / Android 16.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(12.dp))

            PermissionRow(
                title = "Notifications & Live Timer",
                granted = notifGranted,
                buttonLabel = "Allow",
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                        )
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            PermissionRow(
                title = "Exact Task Reminders",
                granted = exactAlarmAllowed,
                buttonLabel = "Open",
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                        )
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            PermissionRow(
                title = "Unrestricted Battery (One UI)",
                granted = batteryUnrestricted,
                buttonLabel = "Allow All",
                onAction = {
                    try {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                        )
                    } catch (_: Exception) {
                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                },
            )
        }

        // Notification & Timer Alert toggles
        GlassCard(
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Alerts & Study Rhythm",
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
            )
            Spacer(Modifier.height(6.dp))
            ToggleRow(
                label = "Focus block completion alert",
                checked = userPrefs.timerCompletionAlert,
                onChange = {
                    onUpdateAlerts(it, userPrefs.breakCompletionAlert, userPrefs.vibrateOnComplete, userPrefs.taskRemindersEnabled)
                },
            )
            ToggleRow(
                label = "Break completion alert",
                checked = userPrefs.breakCompletionAlert,
                onChange = {
                    onUpdateAlerts(userPrefs.timerCompletionAlert, it, userPrefs.vibrateOnComplete, userPrefs.taskRemindersEnabled)
                },
            )
            ToggleRow(
                label = "Gentle vibration",
                checked = userPrefs.vibrateOnComplete,
                onChange = {
                    onUpdateAlerts(userPrefs.timerCompletionAlert, userPrefs.breakCompletionAlert, it, userPrefs.taskRemindersEnabled)
                },
            )
            ToggleRow(
                label = "Task reminder notifications",
                checked = userPrefs.taskRemindersEnabled,
                onChange = {
                    onUpdateAlerts(userPrefs.timerCompletionAlert, userPrefs.breakCompletionAlert, userPrefs.vibrateOnComplete, it)
                },
            )
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onResetSmartShuffle,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Refresh Smart Shuffle Cycle", color = c.textPrimary)
            }
        }

        // Upcoming Roadmap + Offline Privacy Notice
        GlassCard(
            shape = RoundedCornerShape(24.dp),
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Build Status & Privacy",
                style = MaterialTheme.typography.titleMedium,
                color = c.textPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "• Phase 1 & 2 Active: Room UI, Glass Timer + live notification, 4:00 AM My List, offline Strawbie Radio (6 lo-fi tracks), Strawberry Economy, Streaks, Milestones, Shop & Landscape Room Inspector.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "• Coming next — Phase 3: Gemini Multimodal chat, homework photo help, persistent Memory manager, and real-time voice-to-voice.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "• Coming later — Phase 4: Locket App Blocker (1 🍓 unlock penalty), Jetpack Glance widgets, optional Google Sign-In cloud sync.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "100% Offline Build · No internet permission requested\nVersion ${BuildConfig.VERSION_NAME} (Android 16 / Samsung One UI 8.5 ready)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MatchaSage,
            )
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    buttonLabel: String,
    onAction: () -> Unit,
) {
    val c = LocalStrawbieColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
            Text(
                text = if (granted) "Allowed ✓" else "Tap to enable for best background reliability",
                fontSize = 11.sp,
                color = if (granted) MatchaSage else StrawberryBlush,
            )
        }
        if (!granted) {
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StrawberryBlush),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(buttonLabel, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val c = LocalStrawbieColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = StrawberryBlush, checkedThumbColor = Color.White),
        )
    }
}
