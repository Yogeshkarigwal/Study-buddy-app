package com.strawbie.study

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.strawbie.study.data.model.LabScenes
import com.strawbie.study.service.TimerMode
import com.strawbie.study.service.TimerStatus
import com.strawbie.study.ui.MainViewModel
import com.strawbie.study.ui.components.CelebrationBurstOverlay
import com.strawbie.study.ui.components.RoomBackdrop
import com.strawbie.study.ui.screens.LoginScreen
import com.strawbie.study.ui.screens.MinimalZenOverlay
import com.strawbie.study.ui.screens.RewardsScreen
import com.strawbie.study.ui.screens.RoomHubScreen
import com.strawbie.study.ui.screens.RoomInspectorScreen
import com.strawbie.study.ui.screens.SettingsScreen
import com.strawbie.study.ui.theme.LocalStrawbieColors
import com.strawbie.study.ui.theme.StrawbieTheme

private enum class AppTab(val label: String, val icon: ImageVector) {
    ROOM("Studio", Icons.Rounded.Home),
    REWARDS("Progress", Icons.Rounded.AutoAwesome),
    PROFILE("Profile", Icons.Rounded.Person),
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FocusLabRootApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun FocusLabRootApp(viewModel: MainViewModel) {
    val prefs by viewModel.userPrefs.collectAsState()
    val tasks by viewModel.todayTasks.collectAsState()
    val todayEconomy by viewModel.todayEconomy.collectAsState()
    val streak by viewModel.streakSummary.collectAsState()
    val timerState by viewModel.timerState.collectAsState()
    val radioState by viewModel.radioState.collectAsState()
    val tracks by viewModel.allTracks.collectAsState()
    val localTracks by viewModel.localTracks.collectAsState()
    val ytQueue by viewModel.youTubeQueue.collectAsState()
    val shopItems by viewModel.allShopItems.collectAsState()
    val equippedItems by viewModel.equippedItems.collectAsState()
    val badges by viewModel.milestoneBadges.collectAsState()
    val totalFocusSec by viewModel.totalFocusSeconds.collectAsState()
    val totalTasksDone by viewModel.totalTasksCompleted.collectAsState()
    val greeting by viewModel.greetingLine.collectAsState()
    val celebrationId by viewModel.celebrationTrigger.collectAsState()
    val milestoneDialog by viewModel.milestoneDialog.collectAsState()
    val syncInProgress by viewModel.syncInProgress.collectAsState()
    val cloudSyncInProgress by viewModel.cloudSyncInProgress.collectAsState()
    val memories by viewModel.memories.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val aiThinking by viewModel.aiThinking.collectAsState()
    val aiSpeaking by viewModel.aiSpeaking.collectAsState()
    val authError by viewModel.authError.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by remember { mutableStateOf(AppTab.ROOM) }
    var inspectingRoom by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.undoTask != null) "Undo" else null,
                duration = if (event.undoTask != null) SnackbarDuration.Long else SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed && event.undoTask != null) {
                viewModel.restoreTask(event.undoTask)
            }
        }
    }

    StrawbieTheme(
        isChillMode = prefs.isChillMode,
        sceneId = prefs.selectedSceneId,
        autoSceneByMode = prefs.autoSceneByMode,
    ) {
        val c = LocalStrawbieColors.current

        if (!prefs.onboardingDone) {
            LoginScreen(
                authError = authError,
                onClearError = viewModel::clearAuthError,
                onSignInEmail = viewModel::signInEmail,
                onSignUpEmail = viewModel::signUpEmail,
                onContinueGuest = viewModel::continueAsGuest,
            )
        } else if (inspectingRoom) {
            RoomInspectorScreen(
                userPrefs = prefs,
                placedItems = equippedItems,
                onExit = { inspectingRoom = false },
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                RoomBackdrop(
                    isChillMode = prefs.isChillMode,
                    roomTheme = prefs.activeRoomTheme,
                    selectedSceneId = prefs.selectedSceneId,
                    autoSceneByMode = prefs.autoSceneByMode,
                    liveAnimationEnabled = prefs.liveAnimationEnabled,
                )

                if (prefs.minimalModeEnabled) {
                    MinimalZenOverlay(
                        timerState = timerState,
                        sideRight = prefs.minimalSideRight,
                        sceneTitle = LabScenes.byId(prefs.selectedSceneId).title,
                        onSwapSide = viewModel::toggleMinimalSide,
                        onToggleTimer = {
                            when (timerState.status) {
                                TimerStatus.RUNNING -> viewModel.pauseTimer()
                                TimerStatus.PAUSED -> viewModel.resumeTimer()
                                TimerStatus.IDLE -> viewModel.startFocusTimer(TimerMode.POMODORO)
                            }
                        },
                        onExitMinimal = { viewModel.setMinimalMode(false) },
                    )
                } else {
                    Scaffold(
                        containerColor = Color.Transparent,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            FloatingGlassNavBar(
                                currentTab = currentTab,
                                onSelect = { currentTab = it },
                            )
                        },
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .padding(bottom = innerPadding.calculateBottomPadding()),
                        ) {
                            when (currentTab) {
                                AppTab.ROOM -> RoomHubScreen(
                                    userPrefs = prefs,
                                    tasks = tasks,
                                    todayEconomy = todayEconomy,
                                    streak = streak,
                                    timerState = timerState,
                                    radioState = radioState,
                                    tracks = tracks,
                                    localTracks = localTracks,
                                    youTubeQueue = ytQueue,
                                    greetingLine = greeting,
                                    syncInProgress = syncInProgress,
                                    onRefreshGreeting = viewModel::refreshGreeting,
                                    onSetChillMode = viewModel::setChillMode,
                                    onSetTimerPresets = viewModel::setTimerPresets,
                                    onStartTimer = viewModel::startFocusTimer,
                                    onPauseTimer = viewModel::pauseTimer,
                                    onResumeTimer = viewModel::resumeTimer,
                                    onStopTimer = viewModel::stopTimer,
                                    onSkipTimerPhase = viewModel::skipTimerPhase,
                                    onAddTask = viewModel::addTask,
                                    onToggleTask = viewModel::toggleTaskCompleted,
                                    onDeleteTask = viewModel::deleteTask,
                                    onSyncTodoist = { viewModel.syncTodoist(silent = false) },
                                    onToggleRadioPlay = viewModel::toggleRadioPlay,
                                    onPlayTrack = viewModel::playRadioTrack,
                                    onPlayLocalTrack = viewModel::playLocalTrack,
                                    onImportLocalUris = viewModel::importLocalAudioUris,
                                    onDeleteLocalTrack = viewModel::deleteLocalTrack,
                                    onAddYouTubeLink = viewModel::addYouTubeLink,
                                    onDeleteYouTubeItem = viewModel::deleteYouTubeItem,
                                    onNextSmartTrack = viewModel::nextSmartRadioTrack,
                                    onLikeCurrentTrack = viewModel::likeCurrentTrack,
                                    onOpenRoomInspector = { inspectingRoom = true },
                                    onSelectScene = viewModel::selectScene,
                                    onNextScene = viewModel::cycleNextScene,
                                    onToggleAutoScene = viewModel::setAutoSceneByMode,
                                    onEnterMinimalMode = { viewModel.setMinimalMode(true) },
                                    chatMessages = chatMessages,
                                    aiThinking = aiThinking,
                                    aiSpeaking = aiSpeaking,
                                    memoryCount = memories.size,
                                    onSendTutorMessage = viewModel::sendTutorMessage,
                                    onStopTutorVoice = viewModel::stopTutorVoice,
                                    onClearTutorChat = viewModel::clearChatHistory,
                                    onSetLocketEnabled = viewModel::setLocketEnabled,
                                    onSetLocketMode = viewModel::setLocketMode,
                                    onToggleLocketPackage = viewModel::toggleLocketPackage,
                                )
                                AppTab.REWARDS -> RewardsScreen(
                                    userPrefs = prefs,
                                    todayEconomy = todayEconomy,
                                    streak = streak,
                                    shopItems = shopItems,
                                    badges = badges,
                                    onPurchaseItem = viewModel::purchaseItem,
                                    onToggleEquip = viewModel::toggleEquipItem,
                                    onOpenRoomInspector = { inspectingRoom = true },
                                    onOpenMilestoneCard = viewModel::openMilestoneCard,
                                    onSelectScene = viewModel::selectScene,
                                )
                                AppTab.PROFILE -> SettingsScreen(
                                    userPrefs = prefs,
                                    totalFocusSeconds = totalFocusSec,
                                    totalTasksCompleted = totalTasksDone,
                                    syncInProgress = syncInProgress,
                                    cloudSyncInProgress = cloudSyncInProgress,
                                    onUpdateName = viewModel::updateDisplayName,
                                    onUpdateAlerts = viewModel::updateAlertPrefs,
                                    onResetSmartShuffle = viewModel::resetSmartShuffle,
                                    onSelectScene = viewModel::selectScene,
                                    onToggleAutoScene = viewModel::setAutoSceneByMode,
                                    onToggleLiveAnimation = viewModel::setLiveAnimationEnabled,
                                    onSaveTodoistToken = viewModel::saveTodoistToken,
                                    onSyncTodoist = { viewModel.syncTodoist(silent = false) },
                                    onSyncCloudNow = { viewModel.syncCloudNow(silent = false) },
                                    onExportCsv = viewModel::exportSpreadsheetCsv,
                                    onSignOut = viewModel::signOut,
                                    memories = memories,
                                    onSaveGeminiKey = viewModel::saveGeminiApiKey,
                                    onToggleAiMemory = viewModel::setAiMemoryEnabled,
                                    onToggleAiCheckIns = viewModel::setAiCheckInsEnabled,
                                    onToggleAiVoiceAutoSpeak = viewModel::setAiVoiceAutoSpeak,
                                    onAddManualMemory = viewModel::addManualMemory,
                                    onDeleteMemory = viewModel::deleteMemory,
                                    onClearAllMemories = viewModel::clearAllMemories,
                                )
                            }
                        }
                    }

                    CelebrationBurstOverlay(triggerId = celebrationId)

                    milestoneDialog?.let { badge ->
                        val unlocked = badge.unlockedAt != null
                        AlertDialog(
                            onDismissRequest = viewModel::dismissMilestoneDialog,
                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    Text(badge.iconEmoji, fontSize = 42.sp)
                                    Spacer(Modifier.height(6.dp))
                                    Text(badge.title, textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineSmall)
                                }
                            },
                            text = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    Text(badge.subtitle, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(10.dp))
                                    Surface(shape = RoundedCornerShape(50), color = c.accentMuted) {
                                        Text(
                                            text = if (unlocked) "Unlocked! +${badge.bonusStrawberries} ◈ Bonus"
                                            else "Reach ${badge.milestoneDays}-day streak for +${badge.bonusStrawberries} ◈",
                                            color = c.accent,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = viewModel::dismissMilestoneDialog,
                                    colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = Color.White),
                                ) { Text("Close") }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingGlassNavBar(currentTab: AppTab, onSelect: (AppTab) -> Unit) {
    val c = LocalStrawbieColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = c.navBarFill,
            border = BorderStroke(1.dp, c.borderGlass),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) c.accentMuted else Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelect(tab) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) c.accent else c.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = tab.label,
                                color = if (selected) c.textPrimary else c.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }
    }
}
