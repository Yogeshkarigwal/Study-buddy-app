package com.strawbie.study.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.strawbie.study.StrawbieApplication
import com.strawbie.study.data.db.DailyEconomyEntity
import com.strawbie.study.data.db.LocalAudioTrackEntity
import com.strawbie.study.data.db.MilestoneBadgeEntity
import com.strawbie.study.data.db.RadioTrackEntity
import com.strawbie.study.data.db.SeedCatalog
import com.strawbie.study.data.db.ShopItemEntity
import com.strawbie.study.data.db.TaskEntity
import com.strawbie.study.data.db.YouTubeQueueItemEntity
import com.strawbie.study.data.model.LabScenes
import com.strawbie.study.data.prefs.UserPrefs
import com.strawbie.study.data.repository.AuthResult
import com.strawbie.study.data.repository.PurchaseResult
import com.strawbie.study.data.repository.StreakSummary
import com.strawbie.study.service.FocusTimerService
import com.strawbie.study.service.FocusTimerState
import com.strawbie.study.service.RadioPlaybackState
import com.strawbie.study.service.SpreadsheetExportHelper
import com.strawbie.study.service.StrawbieRadioService
import com.strawbie.study.service.TaskReminderScheduler
import com.strawbie.study.service.TimerEvent
import com.strawbie.study.service.TimerMode
import com.strawbie.study.ui.components.YouTubeUrlParser
import com.strawbie.study.util.DayKeyHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

data class ToastEvent(
    val message: String,
    val undoTask: TaskEntity? = null,
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as StrawbieApplication
    private val repo = app.repository

    private val _currentDayKey = MutableStateFlow(DayKeyHelper.currentDayKey())
    val currentDayKey: StateFlow<String> = _currentDayKey.asStateFlow()

    val userPrefs: StateFlow<UserPrefs> = repo.userPrefs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserPrefs(),
    )

    val todayTasks: StateFlow<List<TaskEntity>> = combine(_currentDayKey, userPrefs) { day, p ->
        day to p.activeUserEmail
    }.flatMapLatest { (dayKey, email) ->
        repo.observeTodayTasks(dayKey, email)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayEconomy: StateFlow<DailyEconomyEntity?> = _currentDayKey
        .flatMapLatest { dayKey -> repo.observeTodayEconomy(dayKey) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val totalFocusSeconds: StateFlow<Long> = repo.totalFocusSeconds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val totalTasksCompleted: StateFlow<Int> = repo.totalTasksCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val streakSummary: StateFlow<StreakSummary> = repo.streakSummary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StreakSummary())

    val allTracks: StateFlow<List<RadioTrackEntity>> = repo.allTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val localTracks: StateFlow<List<LocalAudioTrackEntity>> = repo.localTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val youTubeQueue: StateFlow<List<YouTubeQueueItemEntity>> = repo.youTubeQueue
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allShopItems: StateFlow<List<ShopItemEntity>> = repo.allShopItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val equippedItems: StateFlow<List<ShopItemEntity>> = repo.equippedItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val milestoneBadges: StateFlow<List<MilestoneBadgeEntity>> = repo.milestoneBadges
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val timerState: StateFlow<FocusTimerState> = FocusTimerService.state
    val radioState: StateFlow<RadioPlaybackState> = StrawbieRadioService.state

    private val _celebrationTrigger = MutableStateFlow(0L)
    val celebrationTrigger: StateFlow<Long> = _celebrationTrigger.asStateFlow()

    private val _milestoneDialog = MutableStateFlow<MilestoneBadgeEntity?>(null)
    val milestoneDialog: StateFlow<MilestoneBadgeEntity?> = _milestoneDialog.asStateFlow()

    private val _toastEvents = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<ToastEvent> = _toastEvents.asSharedFlow()

    private val _greetingLine = MutableStateFlow(SeedCatalog.warmGreetings.first())
    val greetingLine: StateFlow<String> = _greetingLine.asStateFlow()

    private val _syncInProgress = MutableStateFlow(false)
    val syncInProgress: StateFlow<Boolean> = _syncInProgress.asStateFlow()

    private val _cloudSyncInProgress = MutableStateFlow(false)
    val cloudSyncInProgress: StateFlow<Boolean> = _cloudSyncInProgress.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            delay(800L)
            if (userPrefs.value.todoistApiToken.isNotBlank()) {
                syncTodoist(silent = true)
            }
            if (userPrefs.value.firebaseUid.isNotBlank()) {
                syncCloudNow(silent = true)
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                val latest = DayKeyHelper.currentDayKey()
                if (latest != _currentDayKey.value) {
                    _currentDayKey.value = latest
                    repo.prefs.setLastDayKey(latest)
                }
            }
        }
        viewModelScope.launch {
            FocusTimerService.events.collect { event ->
                when (event) {
                    is TimerEvent.FocusCompleted -> {
                        _celebrationTrigger.value = System.currentTimeMillis()
                        val msg = buildString {
                            append("Focus complete!")
                            if (event.strawberriesAdded > 0) append(" +${event.strawberriesAdded} ◈")
                            if (event.streakBonus > 0) append(" +${event.streakBonus} streak ◈")
                            if (event.capReached) append(" (Daily cap 20/20)")
                        }
                        _toastEvents.emit(ToastEvent(msg))
                        event.milestoneDays?.let { days ->
                            milestoneBadges.value.firstOrNull { it.milestoneDays == days }
                                ?.let { _milestoneDialog.value = it }
                        }
                    }
                    TimerEvent.BreakCompleted -> {
                        _toastEvents.emit(ToastEvent("Break finished — back to your desk"))
                    }
                    is TimerEvent.OpenSaved -> {
                        _celebrationTrigger.value = System.currentTimeMillis()
                        val mins = (event.seconds / 60L).coerceAtLeast(1)
                        val bonus = event.strawberriesAdded + event.streakBonus
                        _toastEvents.emit(
                            ToastEvent("Saved ${mins}m open session${if (bonus > 0) " · +$bonus ◈" else ""}")
                        )
                    }
                }
            }
        }
    }

    fun refreshGreeting() {
        _greetingLine.value = SeedCatalog.warmGreetings[Random.nextInt(SeedCatalog.warmGreetings.size)]
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun signUpEmail(name: String, email: String, password: String) {
        viewModelScope.launch {
            when (val res = repo.registerEmailAccount(name, email, password)) {
                is AuthResult.Success -> {
                    _authError.value = null
                    val cloudNote = if (res.account.provider == "FIREBASE") " (cloud connected)" else " (offline mode)"
                    _toastEvents.emit(ToastEvent("Welcome, ${res.account.displayName}$cloudNote"))
                }
                is AuthResult.Error -> _authError.value = res.message
            }
        }
    }

    fun signInEmail(email: String, password: String) {
        viewModelScope.launch {
            when (val res = repo.signInEmailAccount(email, password)) {
                is AuthResult.Success -> {
                    _authError.value = null
                    val cloudNote = if (res.account.provider == "FIREBASE") " (cloud synced)" else " (offline)"
                    _toastEvents.emit(ToastEvent("Signed in as ${res.account.displayName}$cloudNote"))
                }
                is AuthResult.Error -> _authError.value = res.message
            }
        }
    }

    fun syncCloudNow(silent: Boolean = false) {
        if (_cloudSyncInProgress.value) return
        viewModelScope.launch {
            _cloudSyncInProgress.value = true
            val res = repo.syncWithFirestoreCloud()
            _cloudSyncInProgress.value = false
            if (!silent || !res.success) {
                val msg = if (res.errorInfoJson != null) "${res.message}" else res.message
                _toastEvents.emit(ToastEvent(msg))
            }
        }
    }

    fun continueAsGuest(displayName: String) {
        viewModelScope.launch {
            _authError.value = null
            repo.continueAsGuest(displayName)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repo.signOut()
            _toastEvents.emit(ToastEvent("Signed out"))
        }
    }

    fun exportSpreadsheetCsv(context: Context) {
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) { repo.exportSpreadsheetCsv(context) }
                SpreadsheetExportHelper.shareCsv(context, file)
            } catch (e: Exception) {
                _toastEvents.emit(ToastEvent("Export failed: ${e.message}"))
            }
        }
    }

    fun saveTodoistToken(token: String) {
        viewModelScope.launch {
            repo.prefs.setTodoistToken(token)
            if (token.isNotBlank()) {
                syncTodoist(silent = false)
            } else {
                _toastEvents.emit(ToastEvent("Todoist disconnected"))
            }
        }
    }

    fun syncTodoist(silent: Boolean = false) {
        if (_syncInProgress.value) return
        viewModelScope.launch {
            _syncInProgress.value = true
            val res = repo.syncWithTodoist()
            _syncInProgress.value = false
            if (!silent || !res.success) {
                _toastEvents.emit(ToastEvent(res.message))
            }
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch { repo.prefs.setDisplayName(name) }
    }

    fun setChillMode(chill: Boolean) {
        viewModelScope.launch { repo.prefs.setChillMode(chill) }
    }

    fun selectScene(sceneId: String) {
        viewModelScope.launch {
            repo.prefs.setSelectedScene(sceneId)
            repo.prefs.setAutoSceneByMode(false)
            _toastEvents.emit(ToastEvent("Theme & art: ${LabScenes.byId(sceneId).title}"))
        }
    }

    fun cycleNextScene() {
        viewModelScope.launch {
            val next = LabScenes.nextAfter(userPrefs.value.selectedSceneId)
            repo.prefs.setSelectedScene(next.id)
            repo.prefs.setAutoSceneByMode(false)
            _toastEvents.emit(ToastEvent("Theme & art: ${next.title}"))
        }
    }

    fun setAutoSceneByMode(enabled: Boolean) {
        viewModelScope.launch { repo.prefs.setAutoSceneByMode(enabled) }
    }

    fun setLiveAnimationEnabled(enabled: Boolean) {
        viewModelScope.launch { repo.prefs.setLiveAnimationEnabled(enabled) }
    }

    fun setMinimalMode(enabled: Boolean) {
        viewModelScope.launch { repo.prefs.setMinimalMode(enabled) }
    }

    fun toggleMinimalSide() {
        viewModelScope.launch {
            repo.prefs.setMinimalSideRight(!userPrefs.value.minimalSideRight)
        }
    }

    fun setTimerPresets(focusMin: Int, breakMin: Int) {
        viewModelScope.launch { repo.prefs.setTimerPresets(focusMin, breakMin) }
    }

    fun updateAlertPrefs(timerAlert: Boolean, breakAlert: Boolean, vibrate: Boolean, taskReminders: Boolean) {
        viewModelScope.launch {
            repo.prefs.setAlertPreferences(timerAlert, breakAlert, vibrate, taskReminders)
        }
    }

    fun startFocusTimer(mode: TimerMode, focusMin: Int? = null, breakMin: Int? = null) {
        val p = userPrefs.value
        FocusTimerService.start(app, mode, focusMin ?: p.focusPresetMinutes, breakMin ?: p.breakPresetMinutes)
    }

    fun pauseTimer() = FocusTimerService.pause(app)
    fun resumeTimer() = FocusTimerService.resume(app)
    fun stopTimer() = FocusTimerService.stop(app)
    fun skipTimerPhase() = FocusTimerService.skipPhase(app)

    fun addTask(title: String, emoji: String, reminderMinutesOfDay: Int?) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val saved = repo.addTask(title, emoji, reminderMinutesOfDay)
            if (reminderMinutesOfDay != null && userPrefs.value.taskRemindersEnabled) {
                TaskReminderScheduler.schedule(app, saved.id, saved.title, saved.emoji, reminderMinutesOfDay)
            }
            val syncNote = if (saved.todoistId != null) " (synced to Todoist)" else ""
            _toastEvents.emit(ToastEvent("Task added$syncNote"))
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch {
            val feedback = repo.toggleTaskCompleted(task)
            if (!task.isCompleted) {
                _celebrationTrigger.value = System.currentTimeMillis()
                TaskReminderScheduler.cancel(app, task.id)
                val msg = buildString {
                    append("Completed!")
                    if (feedback.strawberriesAdded > 0) append(" +${feedback.strawberriesAdded} ◈")
                    if (feedback.streakBonusAdded > 0) append(" +${feedback.streakBonusAdded} streak ◈")
                    if (feedback.capReached) append(" (20/20 cap)")
                }
                _toastEvents.emit(ToastEvent(msg))
                feedback.unlockedMilestone?.let { _milestoneDialog.value = it }
            }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            TaskReminderScheduler.cancel(app, task.id)
            repo.deleteTask(task)
            _toastEvents.emit(ToastEvent("Removed \"${task.title}\"", undoTask = task))
        }
    }

    fun restoreTask(task: TaskEntity) {
        viewModelScope.launch {
            repo.restoreTask(task)
            if (task.reminderMinutesOfDay != null && userPrefs.value.taskRemindersEnabled) {
                TaskReminderScheduler.schedule(app, task.id, task.title, task.emoji, task.reminderMinutesOfDay)
            }
        }
    }

    // ---------------- Audio Library & YouTube Queue ----------------

    fun toggleRadioPlay() = StrawbieRadioService.togglePlay(app)
    fun playRadioTrack(trackId: String) = StrawbieRadioService.playTrack(app, trackId)
    fun nextSmartRadioTrack() = StrawbieRadioService.nextSmart(app)

    fun playLocalTrack(track: LocalAudioTrackEntity) {
        StrawbieRadioService.playLocalUri(app, track.uriString, track.title, track.artist)
    }

    fun importLocalAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var added = 0
            var firstAdded: LocalAudioTrackEntity? = null
            withContext(Dispatchers.IO) {
                uris.forEach { uri ->
                    try {
                        app.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                        )
                    } catch (_: Exception) {
                    }
                    val (title, artist, durationMs) = readAudioMetadata(uri)
                    val track = repo.addLocalTrack(title, artist, uri.toString(), durationMs)
                    if (firstAdded == null) firstAdded = track
                    added++
                }
            }
            _toastEvents.emit(ToastEvent("Added $added song${if (added == 1) "" else "s"} from your library"))
            firstAdded?.let { playLocalTrack(it) }
        }
    }

    fun deleteLocalTrack(track: LocalAudioTrackEntity) {
        viewModelScope.launch {
            repo.deleteLocalTrack(track)
            _toastEvents.emit(ToastEvent("Removed \"${track.title}\""))
        }
    }

    fun addYouTubeLink(url: String, customTitle: String) {
        val cleanUrl = url.trim()
        val videoId = YouTubeUrlParser.extractVideoId(cleanUrl)
        val playlistId = YouTubeUrlParser.extractPlaylistId(cleanUrl)
        if (videoId == null && playlistId == null) {
            viewModelScope.launch {
                _toastEvents.emit(ToastEvent("Please paste a valid YouTube video or playlist link"))
            }
            return
        }
        viewModelScope.launch {
            repo.addYouTubeItem(
                title = customTitle.trim(),
                url = cleanUrl,
                videoId = videoId,
                playlistId = playlistId,
            )
            _toastEvents.emit(
                ToastEvent(if (playlistId != null) "YouTube playlist saved" else "YouTube track saved")
            )
        }
    }

    fun deleteYouTubeItem(item: YouTubeQueueItemEntity) {
        viewModelScope.launch { repo.deleteYouTubeItem(item) }
    }

    private fun readAudioMetadata(uri: Uri): Triple<String, String, Long> {
        var displayName = "Local Track"
        app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    displayName = c.getString(idx)?.substringBeforeLast(".") ?: displayName
                }
            }
        }
        var title = displayName
        var artist = "My Library"
        var duration = 0L
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(app, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }?.let {
                title = it
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }?.let {
                artist = it
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let {
                duration = it
            }
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
        return Triple(title, artist, duration)
    }

    fun likeCurrentTrack() {
        val currentId = radioState.value.currentTrackId
        if (currentId.startsWith("local:")) return
        viewModelScope.launch {
            val updated = repo.toggleLikeTrack(currentId)
            if (updated != null) {
                _toastEvents.emit(ToastEvent("Liked \"${updated.title}\" — shuffle updated"))
            }
        }
    }

    fun resetSmartShuffle() {
        viewModelScope.launch {
            repo.resetSmartShuffle()
            _toastEvents.emit(ToastEvent("Smart Shuffle cycle refreshed"))
        }
    }

    fun purchaseItem(item: ShopItemEntity) {
        viewModelScope.launch {
            when (val result = repo.purchaseShopItem(item.id)) {
                is PurchaseResult.Success -> {
                    _celebrationTrigger.value = System.currentTimeMillis()
                    _toastEvents.emit(ToastEvent("Unlocked ${result.item.iconEmoji} ${result.item.name}!"))
                }
                is PurchaseResult.InsufficientStrawberries -> {
                    _toastEvents.emit(ToastEvent("Need ${result.needed} ◈ (you have ${result.have})"))
                }
                PurchaseResult.AlreadyOwned -> _toastEvents.emit(ToastEvent("Already owned"))
                PurchaseResult.NotFound -> Unit
            }
        }
    }

    fun toggleEquipItem(item: ShopItemEntity) {
        viewModelScope.launch {
            repo.toggleEquipItem(item)
            _toastEvents.emit(
                ToastEvent(
                    when {
                        item.category == "ROOM" -> "Applied theme: ${item.name}"
                        item.isEquipped -> "Stored ${item.name}"
                        else -> "Placed ${item.name}"
                    }
                )
            )
        }
    }

    fun openMilestoneCard(badge: MilestoneBadgeEntity) {
        _milestoneDialog.value = badge
    }

    fun dismissMilestoneDialog() {
        val shown = _milestoneDialog.value
        _milestoneDialog.value = null
        if (shown != null && shown.unlockedAt != null && !shown.celebrated) {
            viewModelScope.launch { repo.markMilestoneCelebrated(shown.milestoneDays) }
        }
    }
}
