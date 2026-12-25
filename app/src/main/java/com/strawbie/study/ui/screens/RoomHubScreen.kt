package com.strawbie.study.ui.screens

import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.strawbie.study.R
import com.strawbie.study.data.db.DailyEconomyEntity
import com.strawbie.study.data.db.LocalAudioTrackEntity
import com.strawbie.study.data.db.RadioTrackEntity
import com.strawbie.study.data.db.TaskEntity
import com.strawbie.study.data.db.YouTubeQueueItemEntity
import com.strawbie.study.data.model.LabScenes
import com.strawbie.study.data.prefs.UserPrefs
import com.strawbie.study.data.repository.DAILY_STRAWBERRY_CAP
import com.strawbie.study.data.repository.StreakSummary
import com.strawbie.study.service.FocusTimerState
import com.strawbie.study.service.RadioPlaybackState
import com.strawbie.study.service.TimerMode
import com.strawbie.study.service.TimerPhase
import com.strawbie.study.service.TimerStatus
import com.strawbie.study.ui.components.GlassCard
import com.strawbie.study.ui.components.GlassPill
import com.strawbie.study.ui.components.SceneGallerySheetContent
import com.strawbie.study.ui.components.YouTubeEmbedDialog
import com.strawbie.study.ui.theme.LocalStrawbieColors
import com.strawbie.study.util.DayKeyHelper
import java.util.Calendar

private val taskIcons = listOf("◈", "⚡", "📚", "💻", "🔧", "📝", "⏳", "🎧", "☕", "🚀")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomHubScreen(
    userPrefs: UserPrefs,
    tasks: List<TaskEntity>,
    todayEconomy: DailyEconomyEntity?,
    streak: StreakSummary,
    timerState: FocusTimerState,
    radioState: RadioPlaybackState,
    tracks: List<RadioTrackEntity>,
    localTracks: List<LocalAudioTrackEntity>,
    youTubeQueue: List<YouTubeQueueItemEntity>,
    greetingLine: String,
    syncInProgress: Boolean,
    onRefreshGreeting: () -> Unit,
    onSetChillMode: (Boolean) -> Unit,
    onSetTimerPresets: (focusMin: Int, breakMin: Int) -> Unit,
    onStartTimer: (TimerMode, Int?, Int?) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onSkipTimerPhase: () -> Unit,
    onAddTask: (title: String, emoji: String, reminderMin: Int?) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onSyncTodoist: () -> Unit,
    onToggleRadioPlay: () -> Unit,
    onPlayTrack: (String) -> Unit,
    onPlayLocalTrack: (LocalAudioTrackEntity) -> Unit,
    onImportLocalUris: (List<Uri>) -> Unit,
    onDeleteLocalTrack: (LocalAudioTrackEntity) -> Unit,
    onAddYouTubeLink: (url: String, title: String) -> Unit,
    onDeleteYouTubeItem: (YouTubeQueueItemEntity) -> Unit,
    onNextSmartTrack: () -> Unit,
    onLikeCurrentTrack: () -> Unit,
    onOpenRoomInspector: () -> Unit,
    onSelectScene: (String) -> Unit,
    onNextScene: () -> Unit,
    onToggleAutoScene: (Boolean) -> Unit,
    onEnterMinimalMode: () -> Unit,
    chatMessages: List<com.strawbie.study.data.db.ChatMessageEntity>,
    aiThinking: Boolean,
    aiSpeaking: Boolean,
    memoryCount: Int,
    onSendTutorMessage: (String, Uri?, String?, String?) -> Unit,
    onStopTutorVoice: () -> Unit,
    onClearTutorChat: () -> Unit,
    onSetLocketEnabled: (Boolean) -> Unit,
    onSetLocketMode: (String) -> Unit,
    onToggleLocketPackage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalStrawbieColors.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    var showTaskSheet by remember { mutableStateOf(false) }
    var showCustomTimerDialog by remember { mutableStateOf(false) }
    var showSceneSheet by remember { mutableStateOf(false) }
    var showLibrarySheet by remember { mutableStateOf(false) }
    var showAiTutorSheet by remember { mutableStateOf(false) }
    var showLocketSheet by remember { mutableStateOf(false) }
    var playingYouTubeItem by remember { mutableStateOf<YouTubeQueueItemEntity?>(null) }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImportLocalUris(uris)
    }

    val earnedToday = todayEconomy?.strawberriesEarned ?: 0
    val pendingTasks = tasks.filter { !it.isCompleted }
    val completedCount = tasks.count { it.isCompleted }
    val unlockedTracks = tracks.filter { it.isUnlocked }
    val playedInCycle = unlockedTracks.count { it.playedInCycle }
    val activeScene = LabScenes.byId(userPrefs.selectedSceneId)

    val greetingPrefix = remember(userPrefs.displayName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val word = when {
            hour < 12 -> "Morning"
            hour < 17 -> "Afternoon"
            hour < 21 -> "Evening"
            else -> "Late Night"
        }
        if (userPrefs.displayName.isNotBlank()) "$word, ${userPrefs.displayName}" else "$word Lab"
    }

    val headerBlock: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Image(
                        painter = painterResource(R.drawable.strawbie_avatar),
                        contentDescription = "Studio avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { onOpenRoomInspector() },
                    )
                    Column {
                        Text(
                            text = greetingPrefix,
                            style = MaterialTheme.typography.titleSmall,
                            color = c.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = activeScene.title + if (userPrefs.liveAnimationEnabled) " · Live" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Minimal Zen Mode Button
                    Surface(
                        shape = CircleShape,
                        color = c.chipFill,
                        border = BorderStroke(1.dp, c.borderGlass),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onEnterMinimalMode),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Fullscreen,
                                contentDescription = "Minimal Zen Mode",
                                tint = c.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    // Study / Chill Toggle Pill
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = c.chipFill,
                        border = BorderStroke(1.dp, c.borderGlass),
                    ) {
                        Row(modifier = Modifier.padding(3.dp)) {
                            ModeMiniChip(!userPrefs.isChillMode, Icons.Rounded.WbSunny, "Study") {
                                onSetChillMode(false)
                            }
                            ModeMiniChip(userPrefs.isChillMode, Icons.Rounded.NightsStay, "Chill") {
                                onSetChillMode(true)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassPill(leadingEmoji = "◈", text = "${userPrefs.strawberryBalance} · $earnedToday/$DAILY_STRAWBERRY_CAP")
                GlassPill(leadingEmoji = "🔥", text = "${streak.currentStreak}d streak")
                GlassPill(
                    leadingEmoji = "🎨",
                    text = "Scene",
                    onClick = { showSceneSheet = true },
                )
                GlassPill(
                    leadingEmoji = "🎵",
                    text = "Library & YT",
                    onClick = { showLibrarySheet = true },
                )
                GlassPill(
                    leadingEmoji = "✨",
                    text = "AI Tutor",
                    onClick = { showAiTutorSheet = true },
                )
                GlassPill(
                    leadingEmoji = if (userPrefs.locketEnabled) "🔐" else "🔓",
                    text = if (userPrefs.locketEnabled) "Locket ON" else "Locket",
                    onClick = { showLocketSheet = true },
                )
                if (userPrefs.todoistApiToken.isNotBlank()) {
                    GlassPill(
                        leadingEmoji = if (syncInProgress) "⏳" else "🔄",
                        text = "Todoist",
                        onClick = onSyncTodoist,
                    )
                }
            }
        }
    }

    val taskCardBlock: @Composable () -> Unit = {
        GlassCard(
            shape = RoundedCornerShape(22.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            onClick = {
                onRefreshGreeting()
                showTaskSheet = true
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "My List",
                            style = MaterialTheme.typography.titleSmall,
                            color = c.textPrimary,
                        )
                        Surface(shape = RoundedCornerShape(50), color = c.accentMuted) {
                            Text(
                                text = "$completedCount/${tasks.size}",
                                color = c.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    val preview = when {
                        tasks.isEmpty() -> "Tap to add tasks (resets 4:00 AM)"
                        pendingTasks.isEmpty() -> "All tasks cleared for today"
                        else -> "${pendingTasks.first().emoji} ${pendingTasks.first().title}"
                    }
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(Icons.Rounded.ExpandMore, contentDescription = "Open tasks", tint = c.textSecondary)
            }
        }
    }

    val timerCardBlock: @Composable () -> Unit = {
        if (!userPrefs.isChillMode) {
            GlassFocusTimerCard(
                timerState = timerState,
                focusPreset = userPrefs.focusPresetMinutes,
                breakPreset = userPrefs.breakPresetMinutes,
                onSelectPreset = { f, b ->
                    onSetTimerPresets(f, b)
                    if (timerState.status == TimerStatus.IDLE) {
                        onStartTimer(TimerMode.POMODORO, f, b)
                    }
                },
                onOpenCustomDialog = { showCustomTimerDialog = true },
                onStartTimer = onStartTimer,
                onPause = onPauseTimer,
                onResume = onResumeTimer,
                onStop = onStopTimer,
                onSkipPhase = onSkipTimerPhase,
            )
        } else {
            GlassCard(
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = "🌙", fontSize = 26.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Chill Mode", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text(
                            "Dimmed studio lighting with background audio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                        )
                    }
                    TextButton(onClick = { onSetChillMode(false) }) {
                        Text("Study", color = c.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    val radioCardBlock: @Composable () -> Unit = {
        GlassRadioCard(
            radioState = radioState,
            playedInCycle = playedInCycle,
            totalUnlocked = unlockedTracks.size,
            localCount = localTracks.size,
            ytCount = youTubeQueue.size,
            onOpenLibrary = { showLibrarySheet = true },
            onTogglePlay = onToggleRadioPlay,
            onNextSmart = onNextSmartTrack,
            onLike = onLikeCurrentTrack,
        )
    }

    if (isLandscape) {
        // Two-pane responsive LANDSCAPE layout: left pane preserves your animated scene!
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Left pane: header & open view of the living animated studio!
            Column(
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                headerBlock()
                Spacer(Modifier.weight(1f))
                radioCardBlock()
            }

            // Right pane: Timer & My List cleanly scrollable
            Column(
                modifier = Modifier
                    .weight(0.50f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                taskCardBlock()
                timerCardBlock()
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            headerBlock()
            taskCardBlock()
            timerCardBlock()
            radioCardBlock()
            Spacer(Modifier.height(6.dp))
        }
    }

    // ---------------- Modal Sheets & Dialogs ----------------

    if (showTaskSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTaskSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.surfaceGlassStrong,
        ) {
            MyListSheetContent(
                greetingLine = greetingLine,
                tasks = tasks,
                todoistConnected = userPrefs.todoistApiToken.isNotBlank(),
                syncInProgress = syncInProgress,
                onSyncTodoist = onSyncTodoist,
                onAddTask = onAddTask,
                onToggleTask = onToggleTask,
                onDeleteTask = onDeleteTask,
                onClose = { showTaskSheet = false },
            )
        }
    }

    if (showSceneSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSceneSheet = false },
            containerColor = c.surfaceGlassStrong,
        ) {
            SceneGallerySheetContent(
                selectedSceneId = userPrefs.selectedSceneId,
                autoSceneByMode = userPrefs.autoSceneByMode,
                onSelectScene = {
                    onSelectScene(it.id)
                    showSceneSheet = false
                },
                onNextScene = onNextScene,
                onToggleAutoMode = onToggleAutoScene,
            )
        }
    }

    if (showLibrarySheet) {
        ModalBottomSheet(
            onDismissRequest = { showLibrarySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.surfaceGlassStrong,
        ) {
            AudioLibrarySheetContent(
                bundledTracks = unlockedTracks,
                localTracks = localTracks,
                youTubeQueue = youTubeQueue,
                currentTrackId = radioState.currentTrackId,
                onPickLocalFiles = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                onPlayBundled = {
                    onPlayTrack(it.id)
                    showLibrarySheet = false
                },
                onPlayLocal = {
                    onPlayLocalTrack(it)
                    showLibrarySheet = false
                },
                onDeleteLocal = onDeleteLocalTrack,
                onAddYouTube = onAddYouTubeLink,
                onPlayYouTube = {
                    showLibrarySheet = false
                    playingYouTubeItem = it
                },
                onDeleteYouTube = onDeleteYouTubeItem,
            )
        }
    }

    if (showAiTutorSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                onStopTutorVoice()
                showAiTutorSheet = false
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.surfaceGlassStrong,
        ) {
            AiTutorSheetContent(
                messages = chatMessages,
                isThinking = aiThinking,
                isSpeaking = aiSpeaking,
                hasGeminiKey = userPrefs.geminiApiKey.isNotBlank(),
                memoryEnabled = userPrefs.aiMemoryEnabled,
                memoryCount = memoryCount,
                onSendMessage = onSendTutorMessage,
                onStopSpeaking = onStopTutorVoice,
                onClearChat = onClearTutorChat,
                onClose = {
                    onStopTutorVoice()
                    showAiTutorSheet = false
                },
            )
        }
    }

    if (showLocketSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLocketSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.surfaceGlassStrong,
        ) {
            LocketSheetContent(
                userPrefs = userPrefs,
                onSetEnabled = onSetLocketEnabled,
                onSetMode = onSetLocketMode,
                onToggleBlockedPackage = onToggleLocketPackage,
                onClose = { showLocketSheet = false },
            )
        }
    }

    if (showCustomTimerDialog) {
        CustomTimerDialog(
            initialFocus = userPrefs.focusPresetMinutes,
            initialBreak = userPrefs.breakPresetMinutes,
            onDismiss = { showCustomTimerDialog = false },
            onApplyAndStart = { f, b ->
                onSetTimerPresets(f, b)
                onStartTimer(TimerMode.POMODORO, f, b)
                showCustomTimerDialog = false
            },
        )
    }

    playingYouTubeItem?.let { item ->
        YouTubeEmbedDialog(
            item = item,
            onDismiss = { playingYouTubeItem = null },
        )
    }
}

@Composable
private fun ModeMiniChip(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    onClick: () -> Unit,
) {
    val c = LocalStrawbieColors.current
    Surface(
        shape = CircleShape,
        color = if (selected) c.accent else Color.Transparent,
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (selected) Color.White else c.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun GlassFocusTimerCard(
    timerState: FocusTimerState,
    focusPreset: Int,
    breakPreset: Int,
    onSelectPreset: (Int, Int) -> Unit,
    onOpenCustomDialog: () -> Unit,
    onStartTimer: (TimerMode, Int?, Int?) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onSkipPhase: () -> Unit,
) {
    val c = LocalStrawbieColors.current
    var selectedMode by remember { mutableStateOf(timerState.mode) }
    val displayMode = if (timerState.status == TimerStatus.IDLE) selectedMode else timerState.mode

    val displaySeconds = when {
        displayMode == TimerMode.OPEN -> if (timerState.status == TimerStatus.IDLE) 0L else timerState.elapsedSeconds
        timerState.status == TimerStatus.IDLE -> focusPreset * 60L
        else -> timerState.remainingSeconds
    }

    val phaseLabel = when {
        displayMode == TimerMode.OPEN -> "OPEN FOCUS"
        timerState.phase == TimerPhase.BREAK -> "BREAK"
        else -> "FOCUS BLOCK"
    }

    val arcColor = if (timerState.phase == TimerPhase.BREAK) c.secondary else c.accent

    GlassCard(
        shape = RoundedCornerShape(26.dp),
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallSegmentChip("Pomodoro", displayMode == TimerMode.POMODORO, timerState.status == TimerStatus.IDLE) {
                    selectedMode = TimerMode.POMODORO
                }
                SmallSegmentChip("Open-Ended", displayMode == TimerMode.OPEN, timerState.status == TimerStatus.IDLE) {
                    selectedMode = TimerMode.OPEN
                }
            }

            Spacer(Modifier.height(12.dp))

            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(156.dp)) {
                val trackColor = c.borderGlass
                val progress = if (timerState.status == TimerStatus.IDLE) 0f else timerState.progressFraction
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(color = trackColor, startAngle = 0f, sweepAngle = 360f, useCenter = false, style = stroke)
                    drawArc(color = arcColor, startAngle = -90f, sweepAngle = progress * 360f, useCenter = false, style = stroke)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = phaseLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = arcColor,
                    )
                    Text(
                        text = DayKeyHelper.formatDuration(displaySeconds),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                        color = c.textPrimary,
                    )
                    Text(
                        text = if (displayMode == TimerMode.POMODORO) {
                            "${if (timerState.status == TimerStatus.IDLE) focusPreset else timerState.focusTargetMinutes}m / ${if (timerState.status == TimerStatus.IDLE) breakPreset else timerState.breakTargetMinutes}m"
                        } else "Counts up",
                        fontSize = 11.sp,
                        color = c.textSecondary,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (displayMode == TimerMode.POMODORO && timerState.status == TimerStatus.IDLE) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    listOf(15 to 3, 25 to 5, 50 to 10).forEach { (f, b) ->
                        val active = f == focusPreset && b == breakPreset
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) c.accent else c.chipFill,
                            border = BorderStroke(1.dp, if (active) c.accent else c.borderGlass),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onSelectPreset(f, b) },
                        ) {
                            Text(
                                text = "$f/$b",
                                color = if (active) Color.White else c.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = c.chipFill,
                        border = BorderStroke(1.dp, c.borderGlass),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenCustomDialog),
                    ) {
                        Text(
                            text = "Custom",
                            color = c.textPrimary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (timerState.status == TimerStatus.IDLE) {
                    Button(
                        onClick = { onStartTimer(displayMode, focusPreset, breakPreset) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 26.dp, vertical = 11.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Start Focus", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    OutlinedButton(
                        onClick = onStop,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, c.borderGlass),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop timer", tint = c.textPrimary)
                    }
                    Button(
                        onClick = { if (timerState.status == TimerStatus.RUNNING) onPause() else onResume() },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = arcColor, contentColor = Color.White),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(
                            imageVector = if (timerState.status == TimerStatus.RUNNING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Pause or resume",
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    if (timerState.mode == TimerMode.POMODORO) {
                        OutlinedButton(
                            onClick = onSkipPhase,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, c.borderGlass),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Switch phase", tint = c.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallSegmentChip(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val c = LocalStrawbieColors.current
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) c.accentMuted else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) c.accent else c.borderGlass),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Text(
            text = label,
            color = if (selected) c.textPrimary else c.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun GlassRadioCard(
    radioState: RadioPlaybackState,
    playedInCycle: Int,
    totalUnlocked: Int,
    localCount: Int,
    ytCount: Int,
    onOpenLibrary: () -> Unit,
    onTogglePlay: () -> Unit,
    onNextSmart: () -> Unit,
    onLike: () -> Unit,
) {
    val c = LocalStrawbieColors.current
    val infinite = rememberInfiniteTransition(label = "vinyl_spin")
    val spinAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(7000, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "vinyl_angle",
    )

    GlassCard(
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF1A202E),
                border = BorderStroke(2.dp, c.accent),
                modifier = Modifier
                    .size(42.dp)
                    .rotate(if (radioState.isPlaying) spinAngle else 0f)
                    .clickable(onClick = onOpenLibrary),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = c.accent, modifier = Modifier.size(19.dp))
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenLibrary),
            ) {
                Text(
                    text = radioState.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (radioState.isLocalLibrary) {
                        "Local Library · ${radioState.mood}"
                    } else {
                        "${radioState.mood} · $playedInCycle/$totalUnlocked · +$localCount local · +$ytCount YT"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (!radioState.isLocalLibrary) {
                IconButton(onClick = onLike, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Favorite, contentDescription = "Like track", tint = c.accent, modifier = Modifier.size(18.dp))
                }
            }

            Surface(
                shape = CircleShape,
                color = c.accent,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTogglePlay),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (radioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or pause",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            IconButton(onClick = onNextSmart, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = c.textPrimary)
            }
        }
    }
}

@Composable
private fun AudioLibrarySheetContent(
    bundledTracks: List<RadioTrackEntity>,
    localTracks: List<LocalAudioTrackEntity>,
    youTubeQueue: List<YouTubeQueueItemEntity>,
    currentTrackId: String,
    onPickLocalFiles: () -> Unit,
    onPlayBundled: (RadioTrackEntity) -> Unit,
    onPlayLocal: (LocalAudioTrackEntity) -> Unit,
    onDeleteLocal: (LocalAudioTrackEntity) -> Unit,
    onAddYouTube: (url: String, title: String) -> Unit,
    onPlayYouTube: (YouTubeQueueItemEntity) -> Unit,
    onDeleteYouTube: (YouTubeQueueItemEntity) -> Unit,
) {
    val c = LocalStrawbieColors.current
    var tab by remember { mutableStateOf("LOCAL") }
    var ytUrl by remember { mutableStateOf("") }
    var ytTitle by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Audio Library & YouTube", style = MaterialTheme.typography.headlineSmall, color = c.textPrimary)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("LOCAL" to "My Songs", "YOUTUBE" to "YouTube", "STUDIO" to "Lo-Fi Radio").forEach { (key, label) ->
                val active = tab == key
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) c.accent else c.chipFill,
                    border = BorderStroke(1.dp, if (active) c.accent else c.borderGlass),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .clickable { tab = key },
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(label, color = if (active) Color.White else c.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        when (tab) {
            "LOCAL" -> {
                Button(
                    onClick = onPickLocalFiles,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add Songs from Phone Storage (MP3 / M4A / FLAC)")
                }
                if (localTracks.isEmpty()) {
                    Text(
                        "No local songs added yet. Tap above to pick songs directly from your phone — plays 100% offline with zero ads!",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                    )
                } else {
                    localTracks.forEach { track ->
                        val active = currentTrackId == "local:${track.uriString}"
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) c.accentMuted else c.chipFill,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onPlayLocal(track) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, color = c.textPrimary, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, fontSize = 13.sp)
                                    Text(track.artist, color = c.textSecondary, fontSize = 11.sp)
                                }
                                IconButton(onClick = { onDeleteLocal(track) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = c.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
            "YOUTUBE" -> {
                OutlinedTextField(
                    value = ytUrl,
                    onValueChange = { ytUrl = it },
                    label = { Text("Paste YouTube video or playlist URL") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = ytTitle,
                    onValueChange = { ytTitle = it },
                    label = { Text("Label (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onAddYouTube(ytUrl, ytTitle)
                        ytUrl = ""
                        ytTitle = ""
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save to YouTube Queue")
                }
                Text(
                    "Plays through YouTube's official privacy-enhanced embed player. We cannot strip YouTube ads — use YouTube Premium or your offline My Songs library for guaranteed ad-free playback.",
                    fontSize = 11.sp,
                    color = c.textSecondary,
                )
                youTubeQueue.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = c.chipFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPlayYouTube(item) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = c.accent)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, color = c.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    if (item.playlistId != null) "Playlist" else "Video",
                                    color = c.textSecondary,
                                    fontSize = 11.sp,
                                )
                            }
                            IconButton(onClick = { onDeleteYouTube(item) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = c.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            else -> {
                bundledTracks.forEach { track ->
                    val active = track.id == currentTrackId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) c.accentMuted else c.chipFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPlayBundled(track) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, color = c.textPrimary, fontSize = 13.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                                Text("${track.mood} · ${track.bpm} BPM · Offline", color = c.textSecondary, fontSize = 11.sp)
                            }
                            if (track.playedInCycle) {
                                Text("Played", color = c.textSecondary, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MyListSheetContent(
    greetingLine: String,
    tasks: List<TaskEntity>,
    todoistConnected: Boolean,
    syncInProgress: Boolean,
    onSyncTodoist: () -> Unit,
    onAddTask: (String, String, Int?) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onClose: () -> Unit,
) {
    val c = LocalStrawbieColors.current
    var newTitle by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("◈") }
    var reminderOffsetMin by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Today's Focus", style = MaterialTheme.typography.headlineSmall, color = c.textPrimary)
                Text(
                    if (todoistConnected) "Two-way Todoist sync active · resets 4:00 AM"
                    else "Resets at 4:00 AM local time",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                )
            }
            Row {
                if (todoistConnected) {
                    IconButton(onClick = onSyncTodoist) {
                        Icon(
                            Icons.Rounded.Sync,
                            contentDescription = "Sync Todoist",
                            tint = if (syncInProgress) c.secondary else c.accent,
                        )
                    }
                }
                TextButton(onClick = onClose) { Text("Done", color = c.accent) }
            }
        }

        Surface(shape = RoundedCornerShape(14.dp), color = c.accentMuted, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = greetingLine,
                style = MaterialTheme.typography.bodySmall,
                color = c.textPrimary,
                modifier = Modifier.padding(12.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = newTitle,
                onValueChange = { if (it.length <= 80) newTitle = it },
                placeholder = { Text("Add a task...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    if (newTitle.isNotBlank()) {
                        onAddTask(newTitle, selectedIcon, reminderOffsetMin)
                        newTitle = ""
                        reminderOffsetMin = null
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add task")
            }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            taskIcons.forEach { icon ->
                Surface(
                    shape = CircleShape,
                    color = if (selectedIcon == icon) c.accentMuted else Color.Transparent,
                    border = BorderStroke(1.dp, if (selectedIcon == icon) c.accent else c.borderGlass),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { selectedIcon = icon },
                ) {
                    Box(contentAlignment = Alignment.Center) { Text(icon, fontSize = 15.sp, color = c.textPrimary) }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = c.textSecondary, modifier = Modifier.size(16.dp))
            listOf(null to "No reminder", 30 to "+30m", 60 to "+1h", 120 to "+2h").forEach { (offset, label) ->
                val minutesVal = offset?.let {
                    val cal = Calendar.getInstance()
                    cal.add(Calendar.MINUTE, it)
                    cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
                }
                val selected = (offset == null && reminderOffsetMin == null) ||
                    (offset != null && reminderOffsetMin != null && kotlin.math.abs(reminderOffsetMin!! - (minutesVal ?: 0)) <= 2)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) c.accent else c.chipFill,
                    border = BorderStroke(1.dp, if (selected) c.accent else c.borderGlass),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { reminderOffsetMin = minutesVal },
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        color = if (selected) Color.White else c.textPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }

        tasks.forEach { task ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = c.surfaceGlassStrong,
                border = BorderStroke(1.dp, c.borderGlass),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleTask(task) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "Complete task",
                        tint = if (task.isCompleted) c.secondary else c.accent,
                    )
                    Text(task.emoji, fontSize = 17.sp, color = c.textPrimary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = task.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (task.isCompleted) c.textSecondary else c.textPrimary,
                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        )
                        val meta = buildString {
                            if (task.todoistId != null) append("Todoist synced")
                            if (task.reminderMinutesOfDay != null) {
                                if (isNotEmpty()) append(" · ")
                                append("⏰ ${DayKeyHelper.formatReminderTime(task.reminderMinutesOfDay)}")
                            }
                            if (task.rewardGranted) {
                                if (isNotEmpty()) append(" · ")
                                append("+1 ◈")
                            }
                        }
                        if (meta.isNotEmpty()) {
                            Text(meta, fontSize = 11.sp, color = c.textSecondary)
                        }
                    }
                    IconButton(onClick = { onDeleteTask(task) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = c.textSecondary, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomTimerDialog(
    initialFocus: Int,
    initialBreak: Int,
    onDismiss: () -> Unit,
    onApplyAndStart: (Int, Int) -> Unit,
) {
    val c = LocalStrawbieColors.current
    var focusMin by remember { mutableIntStateOf(initialFocus) }
    var breakMin by remember { mutableIntStateOf(initialBreak) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Focus Block") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Focus: $focusMin minutes", fontWeight = FontWeight.SemiBold)
                Slider(
                    value = focusMin.toFloat(),
                    onValueChange = { focusMin = it.toInt() },
                    valueRange = 5f..120f,
                    colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent),
                )
                Text("Break: $breakMin minutes", fontWeight = FontWeight.SemiBold)
                Slider(
                    value = breakMin.toFloat(),
                    onValueChange = { breakMin = it.toInt() },
                    valueRange = 1f..30f,
                    colors = SliderDefaults.colors(thumbColor = c.secondary, activeTrackColor = c.secondary),
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                onClick = { onApplyAndStart(focusMin, breakMin) },
                colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
            ) { Text("Start $focusMin/$breakMin") }
        },
    )
}
