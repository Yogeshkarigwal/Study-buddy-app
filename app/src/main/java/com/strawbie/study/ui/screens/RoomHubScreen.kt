package com.strawbie.study.ui.screens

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
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.strawbie.study.R
import com.strawbie.study.data.db.DailyEconomyEntity
import com.strawbie.study.data.db.RadioTrackEntity
import com.strawbie.study.data.db.TaskEntity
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
import com.strawbie.study.ui.theme.LocalStrawbieColors
import com.strawbie.study.ui.theme.MatchaSage
import com.strawbie.study.ui.theme.StrawberryBlush
import com.strawbie.study.util.DayKeyHelper
import java.util.Calendar

private val taskEmojis = listOf("🍓", "📚", "📝", "⏳", "💻", "🎧", "☕", "🎨", "🧠", "✨")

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
    greetingLine: String,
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
    onToggleRadioPlay: () -> Unit,
    onPlayTrack: (String) -> Unit,
    onNextSmartTrack: () -> Unit,
    onLikeCurrentTrack: () -> Unit,
    onOpenRoomInspector: () -> Unit,
    onSelectScene: (String) -> Unit,
    onNextScene: () -> Unit,
    onToggleAutoScene: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = LocalStrawbieColors.current
    var showTaskSheet by remember { mutableStateOf(false) }
    var showCustomTimerDialog by remember { mutableStateOf(false) }
    var showOfflineChatSheet by remember { mutableStateOf(false) }
    var showPlaylist by remember { mutableStateOf(false) }
    var showLocketPreview by remember { mutableStateOf(false) }
    var showSceneSheet by remember { mutableStateOf(false) }

    val earnedToday = todayEconomy?.strawberriesEarned ?: 0
    val pendingTasks = tasks.filter { !it.isCompleted }
    val completedCount = tasks.count { it.isCompleted }

    val unlockedTracks = tracks.filter { it.isUnlocked }
    val playedInCycle = unlockedTracks.count { it.playedInCycle }

    val greetingPrefix = remember(userPrefs.displayName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timeWord = when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            hour < 21 -> "Cozy evening"
            else -> "Late night"
        }
        if (userPrefs.displayName.isNotBlank()) "$timeWord, ${userPrefs.displayName}" else timeWord
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // TOP STATUS BAR: Greeting + Mode toggle + Economy & Streak pills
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
                    contentDescription = "Strawbie",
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
                        text = if (userPrefs.isChillMode) "Chill Mode · Dimmed room" else "Study Mode · Offline ready",
                        style = MaterialTheme.typography.labelSmall,
                        color = c.textSecondary,
                    )
                }
            }

            // Study / Chill Toggle Pill
            Surface(
                shape = RoundedCornerShape(50),
                color = c.chipFill,
                border = BorderStroke(1.dp, c.borderGlass),
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ModeMiniChip(
                        selected = !userPrefs.isChillMode,
                        icon = Icons.Rounded.WbSunny,
                        contentDesc = "Study Mode",
                        onClick = { onSetChillMode(false) },
                    )
                    ModeMiniChip(
                        selected = userPrefs.isChillMode,
                        icon = Icons.Rounded.NightsStay,
                        contentDesc = "Chill Mode",
                        onClick = { onSetChillMode(true) },
                    )
                }
            }
        }

        // Economy, Streak, & Locket preview strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GlassPill(
                leadingEmoji = "🍓",
                text = "${userPrefs.strawberryBalance} · $earnedToday/$DAILY_STRAWBERRY_CAP today",
            )
            GlassPill(
                leadingEmoji = "🔥",
                text = "${streak.currentStreak}d streak",
            )
            GlassPill(
                leadingEmoji = "🎨",
                text = "Scene · ${com.strawbie.study.data.model.LabScenes.byId(userPrefs.selectedSceneId).title}",
                onClick = { showSceneSheet = true },
            )
            GlassPill(
                leadingEmoji = "🔒",
                text = "Locket (Phase 4)",
                onClick = { showLocketPreview = true },
            )
        }

        // COMPACT "MY LIST" OVERLAY CARD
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
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = c.accentMuted,
                        ) {
                            Text(
                                text = "$completedCount/${tasks.size}",
                                color = if (c.isDark) Color(0xFFFFB7C1) else Color(0xFFB33849),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    val previewText = when {
                        tasks.isEmpty() -> "Tap to add today's focus tasks (resets 4:00 AM)"
                        pendingTasks.isEmpty() -> "All done for today! Strawbie is proud of you 🎉"
                        else -> "${pendingTasks.first().emoji} ${pendingTasks.first().title}"
                    }
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = "Open My List",
                    tint = c.textSecondary,
                )
            }
        }

        // CENTER GLASS FOCUS TIMER CARD (hidden/softened in Chill Mode)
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
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = "🌙", fontSize = 28.sp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chill Mode is on",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                        )
                        Text(
                            text = "Timer tucked away. Enjoy soft twilight lighting & lo-fi beats.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary,
                        )
                    }
                    TextButton(onClick = { onSetChillMode(false) }) {
                        Text("Study", color = StrawberryBlush, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // SINGLE-CARD STRAWBIE RADIO PLAYER
        GlassRadioCard(
            radioState = radioState,
            playedInCycle = playedInCycle,
            totalUnlocked = unlockedTracks.size,
            showPlaylist = showPlaylist,
            unlockedTracks = unlockedTracks,
            onTogglePlaylist = { showPlaylist = !showPlaylist },
            onTogglePlay = onToggleRadioPlay,
            onNextSmart = onNextSmartTrack,
            onLike = onLikeCurrentTrack,
            onSelectTrack = { onPlayTrack(it.id) },
        )

        // Small breathing room so Strawbie at her desk peeks nicely behind the glass!
        Spacer(Modifier.height(6.dp))

        // BOTTOM CHAT / VOICE BAR (Offline quick actions + Phase 3 AI preview)
        GlassCard(
            shape = RoundedCornerShape(28.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            onClick = { showOfflineChatSheet = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(
                    onClick = { showOfflineChatSheet = true },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Attachments", tint = c.textSecondary)
                }
                Text(
                    text = "Ask Strawbie (offline actions ready)...",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { showOfflineChatSheet = true },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Voice dictation", tint = c.textSecondary)
                }
                Surface(
                    shape = CircleShape,
                    color = StrawberryBlush,
                    modifier = Modifier
                        .size(36.dp)
                        .clickable { showOfflineChatSheet = true },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = "Voice call preview",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
    }

    // Full "My List" Bottom Sheet
    if (showTaskSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showTaskSheet = false },
            sheetState = sheetState,
            containerColor = if (c.isDark) Color(0xFF211C3A) else Color(0xFFFFF8F3),
        ) {
            MyListSheetContent(
                greetingLine = greetingLine,
                tasks = tasks,
                onAddTask = onAddTask,
                onToggleTask = onToggleTask,
                onDeleteTask = onDeleteTask,
                onClose = { showTaskSheet = false },
            )
        }
    }

    // Custom Focus/Break duration dialog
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

    // Scene Gallery Bottom Sheet (Shift between all 6 custom scenes!)
    if (showSceneSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSceneSheet = false },
            containerColor = if (c.isDark) Color(0xFF1A1E30) else Color(0xFFFFF8F3),
        ) {
            com.strawbie.study.ui.components.SceneGallerySheetContent(
                selectedSceneId = userPrefs.selectedSceneId,
                autoSceneByMode = userPrefs.autoSceneByMode,
                onSelectScene = {
                    onSelectScene(it.id)
                    showSceneSheet = false
                },
                onNextScene = { onNextScene() },
                onToggleAutoMode = onToggleAutoScene,
            )
        }
    }

    // Offline Quick Actions / Phase 3 AI Preview sheet
    if (showOfflineChatSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOfflineChatSheet = false },
            containerColor = if (c.isDark) Color(0xFF211C3A) else Color(0xFFFFF8F3),
        ) {
            OfflineAssistantSheet(
                onStart25 = {
                    onSetChillMode(false)
                    onStartTimer(TimerMode.POMODORO, 25, 5)
                    showOfflineChatSheet = false
                },
                onToggleRadio = {
                    onToggleRadioPlay()
                    showOfflineChatSheet = false
                },
                onOpenTasks = {
                    showOfflineChatSheet = false
                    showTaskSheet = true
                },
                onToggleChill = {
                    onSetChillMode(!userPrefs.isChillMode)
                    showOfflineChatSheet = false
                },
            )
        }
    }

    if (showLocketPreview) {
        AlertDialog(
            onDismissRequest = { showLocketPreview = false },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = StrawberryBlush) },
            title = { Text("Locket App Blocker") },
            text = {
                Text(
                    "Locket locks distracting apps during focus blocks (with the 1 🍓 early-unlock penalty) " +
                        "using Android UsageStats + AccessibilityService. It is scheduled for Phase 4 right after " +
                        "the Gemini AI Companion in Phase 3."
                )
            },
            confirmButton = {
                TextButton(onClick = { showLocketPreview = false }) {
                    Text("Got it", color = StrawberryBlush)
                }
            },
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
    Surface(
        shape = CircleShape,
        color = if (selected) StrawberryBlush else Color.Transparent,
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = if (selected) Color.White else LocalStrawbieColors.current.textSecondary,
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
        displayMode == TimerMode.OPEN -> "OPEN STUDY"
        timerState.phase == TimerPhase.BREAK -> "COZY BREAK"
        else -> "FOCUS BLOCK"
    }

    val arcColor = if (timerState.phase == TimerPhase.BREAK) MatchaSage else StrawberryBlush

    GlassCard(
        shape = RoundedCornerShape(28.dp),
        strong = false,
        contentPadding = PaddingValues(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            // Mode switch: Pomodoro | Open
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SmallSegmentChip(
                    label = "Pomodoro",
                    selected = displayMode == TimerMode.POMODORO,
                    enabled = timerState.status == TimerStatus.IDLE,
                    onClick = { selectedMode = TimerMode.POMODORO },
                )
                SmallSegmentChip(
                    label = "Open-Ended",
                    selected = displayMode == TimerMode.OPEN,
                    enabled = timerState.status == TimerStatus.IDLE,
                    onClick = { selectedMode = TimerMode.OPEN },
                )
            }

            Spacer(Modifier.height(14.dp))

            // Circular glass progress timer dial
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(168.dp),
            ) {
                val trackColor = c.borderGlass
                val progress = if (timerState.status == TimerStatus.IDLE) 0f else timerState.progressFraction
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke,
                    )
                    drawArc(
                        color = arcColor,
                        startAngle = -90f,
                        sweepAngle = progress * 360f,
                        useCenter = false,
                        style = stroke,
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = phaseLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = if (timerState.phase == TimerPhase.BREAK) MatchaSage else c.textSecondary,
                    )
                    Text(
                        text = DayKeyHelper.formatDuration(displaySeconds),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp),
                        color = c.textPrimary,
                    )
                    if (displayMode == TimerMode.POMODORO) {
                        Text(
                            text = "${if (timerState.status == TimerStatus.IDLE) focusPreset else timerState.focusTargetMinutes}m focus · ${if (timerState.status == TimerStatus.IDLE) breakPreset else timerState.breakTargetMinutes}m break",
                            fontSize = 11.sp,
                            color = c.textSecondary,
                        )
                    } else {
                        Text(
                            text = "Counts up until stopped",
                            fontSize = 11.sp,
                            color = c.textSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Preset chips (when Pomodoro & Idle)
            if (displayMode == TimerMode.POMODORO && timerState.status == TimerStatus.IDLE) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    listOf(15 to 3, 25 to 5, 50 to 10).forEach { (f, b) ->
                        val active = f == focusPreset && b == breakPreset
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) StrawberryBlush else c.chipFill,
                            border = BorderStroke(1.dp, if (active) StrawberryBlush else c.borderGlass),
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
                Spacer(Modifier.height(12.dp))
            }

            // Playback controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (timerState.status == TimerStatus.IDLE) {
                    Button(
                        onClick = { onStartTimer(displayMode, focusPreset, breakPreset) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StrawberryBlush,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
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
                        modifier = Modifier.size(46.dp),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = "Stop timer", tint = c.textPrimary)
                    }
                    Button(
                        onClick = {
                            if (timerState.status == TimerStatus.RUNNING) onPause() else onResume()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = arcColor,
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(56.dp),
                    ) {
                        Icon(
                            imageVector = if (timerState.status == TimerStatus.RUNNING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Pause or resume",
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    if (timerState.mode == TimerMode.POMODORO) {
                        OutlinedButton(
                            onClick = onSkipPhase,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, c.borderGlass),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(46.dp),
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
private fun SmallSegmentChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val c = LocalStrawbieColors.current
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) c.accentMuted else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) StrawberryBlush else c.borderGlass),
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
    showPlaylist: Boolean,
    unlockedTracks: List<RadioTrackEntity>,
    onTogglePlaylist: () -> Unit,
    onTogglePlay: () -> Unit,
    onNextSmart: () -> Unit,
    onLike: () -> Unit,
    onSelectTrack: (RadioTrackEntity) -> Unit,
) {
    val c = LocalStrawbieColors.current
    val infinite = rememberInfiniteTransition(label = "vinyl_spin")
    val spinAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "vinyl_angle",
    )

    GlassCard(
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Spinning mini vinyl icon
            Surface(
                shape = CircleShape,
                color = Color(0xFF2B2233),
                border = BorderStroke(2.dp, StrawberryBlush.copy(alpha = 0.7f)),
                modifier = Modifier
                    .size(44.dp)
                    .rotate(if (radioState.isPlaying) spinAngle else 0f)
                    .clickable(onClick = onTogglePlaylist),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = "🍓", fontSize = 17.sp)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onTogglePlaylist),
            ) {
                Text(
                    text = radioState.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${radioState.mood} · ${radioState.bpm} BPM · Shuffle $playedInCycle/$totalUnlocked",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onLike,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Like track",
                    tint = StrawberryBlush,
                    modifier = Modifier.size(19.dp),
                )
            }

            Surface(
                shape = CircleShape,
                color = StrawberryBlush,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTogglePlay),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (radioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or pause radio",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            IconButton(
                onClick = onNextSmart,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next smart shuffle track",
                    tint = c.textPrimary,
                )
            }
        }

        AnimatedVisibility(visible = showPlaylist) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                unlockedTracks.forEach { track ->
                    val current = track.id == radioState.currentTrackId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (current) c.accentMuted else c.chipFill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectTrack(track) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    fontSize = 13.sp,
                                    fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                                    color = c.textPrimary,
                                )
                                Text(
                                    text = "${track.mood} · ${track.bpm} BPM · ♥ ${track.likes}",
                                    fontSize = 11.sp,
                                    color = c.textSecondary,
                                )
                            }
                            if (track.playedInCycle) {
                                Text(
                                    text = "Played",
                                    fontSize = 10.sp,
                                    color = c.textSecondary,
                                )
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
    onAddTask: (String, String, Int?) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onClose: () -> Unit,
) {
    val c = LocalStrawbieColors.current
    var newTitle by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("🍓") }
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
                Text(
                    text = "Today's Focus · My List",
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.textPrimary,
                )
                Text(
                    text = "Resets gently at 4:00 AM local time",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                )
            }
            TextButton(onClick = onClose) {
                Text("Done", color = StrawberryBlush)
            }
        }

        // Warm greeting note from Strawbie
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = c.accentMuted,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.strawbie_avatar),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape),
                )
                Text(
                    text = greetingLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textPrimary,
                )
            }
        }

        // Add new task row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = newTitle,
                onValueChange = { if (it.length <= 80) newTitle = it },
                placeholder = { Text("Add a study task...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    if (newTitle.isNotBlank()) {
                        onAddTask(newTitle, selectedEmoji, reminderOffsetMin)
                        newTitle = ""
                        reminderOffsetMin = null
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StrawberryBlush),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add task", tint = Color.White)
            }
        }

        // Emoji picker strip
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            taskEmojis.forEach { emoji ->
                Surface(
                    shape = CircleShape,
                    color = if (selectedEmoji == emoji) c.accentMuted else Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (selectedEmoji == emoji) StrawberryBlush else c.borderGlass,
                    ),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { selectedEmoji = emoji },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(emoji, fontSize = 16.sp)
                    }
                }
            }
        }

        // Optional quick reminder chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.horizontalScroll(rememberScrollState()),
        ) {
            Icon(
                Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = c.textSecondary,
                modifier = Modifier.size(16.dp),
            )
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
                    color = if (selected) StrawberryBlush else c.chipFill,
                    border = BorderStroke(1.dp, if (selected) StrawberryBlush else c.borderGlass),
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

        // Task list
        if (tasks.isEmpty()) {
            Text(
                text = "Your list is calm and clear right now. Add a small task to earn +1 🍓!",
                style = MaterialTheme.typography.bodyMedium,
                color = c.textSecondary,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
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
                            tint = if (task.isCompleted) MatchaSage else StrawberryBlush,
                        )
                        Text(text = task.emoji, fontSize = 18.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (task.isCompleted) c.textSecondary else c.textPrimary,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            )
                            val meta = buildString {
                                if (task.reminderMinutesOfDay != null) {
                                    append("⏰ ${DayKeyHelper.formatReminderTime(task.reminderMinutesOfDay)}")
                                }
                                if (task.rewardGranted) {
                                    if (isNotEmpty()) append(" · ")
                                    append("+1 🍓 earned")
                                }
                            }
                            if (meta.isNotEmpty()) {
                                Text(text = meta, fontSize = 11.sp, color = c.textSecondary)
                            }
                        }
                        IconButton(
                            onClick = { onDeleteTask(task) },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete task",
                                tint = c.textSecondary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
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
                    colors = SliderDefaults.colors(thumbColor = StrawberryBlush, activeTrackColor = StrawberryBlush),
                )
                Text("Break: $breakMin minutes", fontWeight = FontWeight.SemiBold)
                Slider(
                    value = breakMin.toFloat(),
                    onValueChange = { breakMin = it.toInt() },
                    valueRange = 1f..30f,
                    colors = SliderDefaults.colors(thumbColor = MatchaSage, activeTrackColor = MatchaSage),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = { onApplyAndStart(focusMin, breakMin) },
                colors = ButtonDefaults.buttonColors(containerColor = StrawberryBlush),
            ) {
                Text("Start $focusMin/$breakMin")
            }
        },
    )
}

@Composable
private fun OfflineAssistantSheet(
    onStart25: () -> Unit,
    onToggleRadio: () -> Unit,
    onOpenTasks: () -> Unit,
    onToggleChill: () -> Unit,
) {
    val c = LocalStrawbieColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Strawbie Quick Actions (Offline)",
            style = MaterialTheme.typography.headlineSmall,
            color = c.textPrimary,
        )
        Text(
            text = "Full Gemini Multimodal chat, homework photo help (`+`), persistent memory, and real-time voice-to-voice calls arrive in Phase 3. Right now, while you're offline, these instant actions work locally:",
            style = MaterialTheme.typography.bodySmall,
            color = c.textSecondary,
        )
        Spacer(Modifier.height(4.dp))
        QuickActionChip("⏳  Start a 25-minute focus timer", onStart25)
        QuickActionChip("🎧  Play / Pause Strawbie Radio", onToggleRadio)
        QuickActionChip("📝  Open My List (add or check off tasks)", onOpenTasks)
        QuickActionChip("🌙  Switch between Study & Chill Mode", onToggleChill)
    }
}

@Composable
private fun QuickActionChip(label: String, onClick: () -> Unit) {
    val c = LocalStrawbieColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = c.surfaceGlassStrong,
        border = BorderStroke(1.dp, c.borderGlass),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            color = c.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
        )
    }
}
