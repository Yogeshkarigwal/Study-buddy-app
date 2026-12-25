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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.strawbie.study.BuildConfig
import com.strawbie.study.R
import com.strawbie.study.data.prefs.UserPrefs
import com.strawbie.study.ui.components.GlassCard
import com.strawbie.study.ui.components.SceneThumbnailStrip
import com.strawbie.study.ui.theme.LocalStrawbieColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@SuppressLint("BatteryLife")
@Composable
fun SettingsScreen(
    userPrefs: UserPrefs,
    totalFocusSeconds: Long,
    totalTasksCompleted: Int,
    syncInProgress: Boolean,
    cloudSyncInProgress: Boolean,
    onUpdateName: (String) -> Unit,
    onUpdateAlerts: (timer: Boolean, breakAlert: Boolean, vibrate: Boolean, reminders: Boolean) -> Unit,
    onResetSmartShuffle: () -> Unit,
    onSelectScene: (String) -> Unit,
    onToggleAutoScene: (Boolean) -> Unit,
    onToggleLiveAnimation: (Boolean) -> Unit,
    onSaveTodoistToken: (String) -> Unit,
    onSyncTodoist: () -> Unit,
    onSyncCloudNow: () -> Unit,
    onExportCsv: (Context) -> Unit,
    onSignOut: () -> Unit,
    memories: List<com.strawbie.study.data.db.MemoryNoteEntity>,
    onSaveGeminiKey: (String) -> Unit,
    onToggleAiMemory: (Boolean) -> Unit,
    onToggleAiCheckIns: (Boolean) -> Unit,
    onToggleAiVoiceAutoSpeak: (Boolean) -> Unit,
    onAddManualMemory: (String) -> Unit,
    onDeleteMemory: (com.strawbie.study.data.db.MemoryNoteEntity) -> Unit,
    onClearAllMemories: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalStrawbieColors.current
    val context = LocalContext.current
    var nameDraft by remember(userPrefs.displayName) { mutableStateOf(userPrefs.displayName) }
    var todoistDraft by remember(userPrefs.todoistApiToken) { mutableStateOf(userPrefs.todoistApiToken) }
    var geminiDraft by remember(userPrefs.geminiApiKey) { mutableStateOf(userPrefs.geminiApiKey) }
    var memoryDraft by remember { mutableStateOf("") }

    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifGranted = it }
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val batteryUnrestricted = pm.isIgnoringBatteryOptimizations(context.packageName)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val exactAlarmAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) alarmManager.canScheduleExactAlarms() else true

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Profile & Studio", style = MaterialTheme.typography.headlineSmall, color = c.textPrimary)

        // Account & Spreadsheet Export
        GlassCard(shape = RoundedCornerShape(24.dp), contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Image(
                    painter = painterResource(R.drawable.strawbie_avatar),
                    contentDescription = "Studio avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp).clip(CircleShape),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(userPrefs.displayName.ifBlank { "Builder" }, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    val totalMins = (totalFocusSeconds / 60L).toInt()
                    Text(
                        "${userPrefs.activeUserEmail} · ${userPrefs.activeUserProvider}\n$totalMins min focused · $totalTasksCompleted tasks done",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                ) { Text("Save") }
            }

            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onExportCsv(context) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Export CSV Sheet", color = c.textPrimary, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Switch Account", color = c.accent, fontSize = 12.sp)
                }
            }
        }

        // Google Cloud / Firebase Firestore Sync Card
        GlassCard(shape = RoundedCornerShape(24.dp), contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
            Text("Firebase Cloud Sync", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Text(
                "Project: brilliant-deployment-v3zd3 · DB: focus-lab-db (asia-south1)\nOwner-only security rules active (score 4/5).",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onSyncCloudNow,
                enabled = !cloudSyncInProgress,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    when {
                        cloudSyncInProgress -> "Syncing to Firestore..."
                        userPrefs.firebaseUid.isNotBlank() -> "Sync Cloud Now"
                        else -> "Sign in with Email to Enable Cloud Sync"
                    }
                )
            }
            if (userPrefs.cloudLastSyncAt > 0L) {
                Spacer(Modifier.height(4.dp))
                val ts = SimpleDateFormat("h:mm a, MMM d", Locale.getDefault()).format(Date(userPrefs.cloudLastSyncAt))
                Text("Last cloud sync: $ts", fontSize = 11.sp, color = c.secondary)
            }
        }

        // Phase 3: AI Tutor (Gemini) & What AI Remembers
        GlassCard(shape = RoundedCornerShape(24.dp), contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
            Text("AI Tutor (Gemini) & Memory", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Text(
                "Paste your free Gemini API key (Google AI Studio) for full Q&A, camera/PDF homework help, and smart tool-calling. Stored locally on your phone only.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = geminiDraft,
                onValueChange = { geminiDraft = it },
                label = { Text("Gemini API Key (optional)") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onSaveGeminiKey(geminiDraft) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (userPrefs.geminiApiKey.isNotBlank()) "Update Gemini Key" else "Save Gemini Key")
            }

            Spacer(Modifier.height(8.dp))
            ToggleRow("Remember notes across chats", userPrefs.aiMemoryEnabled, onToggleAiMemory)
            ToggleRow("Speak tutor replies aloud (with Stop/barge-in)", userPrefs.aiVoiceAutoSpeak, onToggleAiVoiceAutoSpeak)
            ToggleRow("Proactive check-ins (18+ optional)", userPrefs.aiCheckInsEnabled, onToggleAiCheckIns)

            Spacer(Modifier.height(10.dp))
            Text("What AI Remembers (${memories.size})", style = MaterialTheme.typography.titleSmall, color = c.textPrimary)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = memoryDraft,
                    onValueChange = { if (it.length <= 200) memoryDraft = it },
                    label = { Text("Add a study note...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        if (memoryDraft.isNotBlank()) {
                            onAddManualMemory(memoryDraft)
                            memoryDraft = ""
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                ) { Text("Add") }
            }
            if (memories.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                memories.take(12).forEach { note ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(note.content, style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                            Text(note.category, fontSize = 10.sp, color = c.textSecondary)
                        }
                        androidx.compose.material3.TextButton(onClick = { onDeleteMemory(note) }) {
                            Text("Delete", color = c.accent, fontSize = 11.sp)
                        }
                    }
                }
                OutlinedButton(
                    onClick = onClearAllMemories,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Clear All Memory Notes", color = c.textSecondary, fontSize = 12.sp)
                }
            }
        }

        // Todoist Two-Way Sync Card
        GlassCard(shape = RoundedCornerShape(24.dp), contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
            Text("Todoist Two-Way Sync", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Text(
                "Paste your Todoist API Token (Todoist Settings → Integrations → Developer). Creating, completing, or deleting tasks updates both apps automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = todoistDraft,
                onValueChange = { todoistDraft = it },
                label = { Text("Todoist API Token") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSaveTodoistToken(todoistDraft) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                    modifier = Modifier.weight(1f),
                ) { Text("Save & Connect") }
                if (userPrefs.todoistApiToken.isNotBlank()) {
                    OutlinedButton(
                        onClick = onSyncTodoist,
                        enabled = !syncInProgress,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                    ) { Text(if (syncInProgress) "Syncing..." else "Sync Now", color = c.textPrimary) }
                }
            }
            if (userPrefs.todoistLastSyncAt > 0L) {
                Spacer(Modifier.height(4.dp))
                val ts = SimpleDateFormat("h:mm a, MMM d", Locale.getDefault()).format(Date(userPrefs.todoistLastSyncAt))
                Text("Last synced: $ts", fontSize = 11.sp, color = c.secondary)
            }
        }

        // Studio Backdrop Art & Living Animation Engine
        GlassCard(shape = RoundedCornerShape(24.dp), contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
            Text("Studio Backdrop & Theme", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Text(
                "All UI colors, buttons, and glass accents automatically adapt to your selected photo.",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
            )
            Spacer(Modifier.height(10.dp))
            SceneThumbnailStrip(
                selectedSceneId = userPrefs.selectedSceneId,
                onSelectScene = { onSelectScene(it.id) },
            )
            Spacer(Modifier.height(6.dp))
            ToggleRow("Live animations (pen twirl, laptop tabs, steam & LEDs)", userPrefs.liveAnimationEnabled, onToggleLiveAnimation)
            ToggleRow("Auto-match Study / Chill lighting", userPrefs.autoSceneByMode, onToggleAutoScene)
        }

        // Permissions & Always-On Background
        GlassCard(shape = RoundedCornerShape(24.dp), contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
            Text("Permissions & Background (One UI 8.5)", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            Spacer(Modifier.height(8.dp))
            PermissionRow("Notifications & Live Timer", notifGranted, "Allow") {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            Spacer(Modifier.height(8.dp))
            PermissionRow("Exact Task Reminders", exactAlarmAllowed, "Open") {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = Uri.parse("package:${context.packageName}")
                    })
                }
            }
            Spacer(Modifier.height(8.dp))
            PermissionRow("Unrestricted Battery", batteryUnrestricted, "Allow All") {
                try {
                    context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    })
                } catch (_: Exception) {
                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            }
        }

        // Alerts & Radio
        GlassCard(shape = RoundedCornerShape(24.dp), contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
            Text("Alerts & Audio", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
            ToggleRow("Focus block completion alert", userPrefs.timerCompletionAlert) {
                onUpdateAlerts(it, userPrefs.breakCompletionAlert, userPrefs.vibrateOnComplete, userPrefs.taskRemindersEnabled)
            }
            ToggleRow("Break completion alert", userPrefs.breakCompletionAlert) {
                onUpdateAlerts(userPrefs.timerCompletionAlert, it, userPrefs.vibrateOnComplete, userPrefs.taskRemindersEnabled)
            }
            ToggleRow("Gentle vibration", userPrefs.vibrateOnComplete) {
                onUpdateAlerts(userPrefs.timerCompletionAlert, userPrefs.breakCompletionAlert, it, userPrefs.taskRemindersEnabled)
            }
            ToggleRow("Task reminder notifications", userPrefs.taskRemindersEnabled) {
                onUpdateAlerts(userPrefs.timerCompletionAlert, userPrefs.breakCompletionAlert, userPrefs.vibrateOnComplete, it)
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = onResetSmartShuffle, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Text("Refresh Smart Shuffle Cycle", color = c.textPrimary)
            }
        }

        Text(
            text = "Focus Lab v${BuildConfig.VERSION_NAME} · Auto-rotate Landscape ready · Seamless In-Place Updates",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = c.textSecondary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun PermissionRow(title: String, granted: Boolean, buttonLabel: String, onAction: () -> Unit) {
    val c = LocalStrawbieColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
            Text(
                if (granted) "Allowed ✓" else "Tap to enable",
                fontSize = 11.sp,
                color = if (granted) c.secondary else c.accent,
            )
        }
        if (!granted) {
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) { Text(buttonLabel, fontSize = 12.sp) }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalStrawbieColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = Color.White),
        )
    }
}
