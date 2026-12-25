package com.strawbie.study.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.strawbie.study.StrawbieApplication
import com.strawbie.study.data.db.DailyEconomyEntity
import com.strawbie.study.data.db.MilestoneBadgeEntity
import com.strawbie.study.data.db.RadioTrackEntity
import com.strawbie.study.data.db.SeedCatalog
import com.strawbie.study.data.db.ShopItemEntity
import com.strawbie.study.data.db.TaskEntity
import com.strawbie.study.data.prefs.UserPrefs
import com.strawbie.study.data.repository.PurchaseResult
import com.strawbie.study.data.repository.StreakSummary
import com.strawbie.study.service.FocusTimerService
import com.strawbie.study.service.FocusTimerState
import com.strawbie.study.service.RadioPlaybackState
import com.strawbie.study.service.StrawbieRadioService
import com.strawbie.study.service.TaskReminderScheduler
import com.strawbie.study.service.TimerEvent
import com.strawbie.study.service.TimerMode
import com.strawbie.study.util.DayKeyHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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

    val todayTasks: StateFlow<List<TaskEntity>> = _currentDayKey
        .flatMapLatest { dayKey -> repo.observeTodayTasks(dayKey) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayEconomy: StateFlow<DailyEconomyEntity?> = _currentDayKey
        .flatMapLatest { dayKey -> repo.observeTodayEconomy(dayKey) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val todayFocusSeconds: StateFlow<Long> = _currentDayKey
        .flatMapLatest { dayKey -> repo.observeTodayFocusSeconds(dayKey) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val totalFocusSeconds: StateFlow<Long> = repo.totalFocusSeconds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val totalTasksCompleted: StateFlow<Int> = repo.totalTasksCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val streakSummary: StateFlow<StreakSummary> = repo.streakSummary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StreakSummary())

    val allTracks: StateFlow<List<RadioTrackEntity>> = repo.allTracks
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

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
        // Automatically roll over day key at 4:00 AM even while the app stays open.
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
        // Listen for timer completion events to show celebration & milestone popup.
        viewModelScope.launch {
            FocusTimerService.events.collect { event ->
                when (event) {
                    is TimerEvent.FocusCompleted -> {
                        _celebrationTrigger.value = System.currentTimeMillis()
                        val msg = buildString {
                            append("Focus complete!")
                            if (event.strawberriesAdded > 0) append(" +${event.strawberriesAdded} 🍓")
                            if (event.streakBonus > 0) append(" +${event.streakBonus} streak 🍓")
                            if (event.capReached) append(" (Daily cap 20/20 reached)")
                        }
                        _toastEvents.emit(ToastEvent(msg))
                        if (event.milestoneDays != null) {
                            val badge = milestoneBadges.value.firstOrNull { it.milestoneDays == event.milestoneDays }
                            if (badge != null) _milestoneDialog.value = badge
                        }
                    }
                    TimerEvent.BreakCompleted -> {
                        _toastEvents.emit(ToastEvent("Break finished — welcome back to your desk ☕"))
                    }
                    is TimerEvent.OpenSaved -> {
                        _celebrationTrigger.value = System.currentTimeMillis()
                        val mins = (event.seconds / 60L).coerceAtLeast(1)
                        val bonus = event.strawberriesAdded + event.streakBonus
                        _toastEvents.emit(
                            ToastEvent("Saved ${mins}m open session${if (bonus > 0) " · +$bonus 🍓" else ""}")
                        )
                    }
                }
            }
        }
    }

    fun refreshGreeting() {
        val next = SeedCatalog.warmGreetings[Random.nextInt(SeedCatalog.warmGreetings.size)]
        _greetingLine.value = next
    }

    fun completeOnboarding(name: String, language: String, ageConfirmed: Boolean) {
        viewModelScope.launch {
            repo.prefs.completeOnboarding(name, language, ageConfirmed)
            refreshGreeting()
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch { repo.prefs.setDisplayName(name) }
    }

    fun updateLanguage(language: String) {
        viewModelScope.launch { repo.prefs.setLanguage(language) }
    }

    fun setChillMode(chill: Boolean) {
        viewModelScope.launch { repo.prefs.setChillMode(chill) }
    }

    fun selectScene(sceneId: String) {
        viewModelScope.launch {
            repo.prefs.setSelectedScene(sceneId)
            repo.prefs.setAutoSceneByMode(false)
            val scene = com.strawbie.study.data.model.LabScenes.byId(sceneId)
            _toastEvents.emit(ToastEvent("Switched art to ${scene.title}"))
        }
    }

    fun cycleNextScene() {
        viewModelScope.launch {
            val next = com.strawbie.study.data.model.LabScenes.nextAfter(userPrefs.value.selectedSceneId)
            repo.prefs.setSelectedScene(next.id)
            repo.prefs.setAutoSceneByMode(false)
            _toastEvents.emit(ToastEvent("Scene: ${next.title}"))
        }
    }

    fun setAutoSceneByMode(enabled: Boolean) {
        viewModelScope.launch {
            repo.prefs.setAutoSceneByMode(enabled)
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
        val fMin = focusMin ?: p.focusPresetMinutes
        val bMin = breakMin ?: p.breakPresetMinutes
        FocusTimerService.start(app, mode, fMin, bMin)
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
            _toastEvents.emit(ToastEvent("Added to My List ${saved.emoji}"))
        }
    }

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch {
            val feedback = repo.toggleTaskCompleted(task)
            if (!task.isCompleted) {
                _celebrationTrigger.value = System.currentTimeMillis()
                TaskReminderScheduler.cancel(app, task.id)
                val msg = buildString {
                    append("Nice work!")
                    if (feedback.strawberriesAdded > 0) append(" +${feedback.strawberriesAdded} 🍓")
                    if (feedback.streakBonusAdded > 0) append(" +${feedback.streakBonusAdded} streak bonus 🍓")
                    if (feedback.capReached) append(" (20/20 daily cap)")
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
                TaskReminderScheduler.schedule(
                    app,
                    task.id,
                    task.title,
                    task.emoji,
                    task.reminderMinutesOfDay,
                )
            }
        }
    }

    fun toggleRadioPlay() = StrawbieRadioService.togglePlay(app)
    fun playRadioTrack(trackId: String) = StrawbieRadioService.playTrack(app, trackId)
    fun nextSmartRadioTrack() = StrawbieRadioService.nextSmart(app)

    fun likeCurrentTrack() {
        val currentId = radioState.value.currentTrackId
        viewModelScope.launch {
            val updated = repo.toggleLikeTrack(currentId)
            if (updated != null) {
                _toastEvents.emit(ToastEvent("Liked \"${updated.title}\" — Smart Shuffle learned your vibe ♥"))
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
                    val extra = when (result.item.category) {
                        "SONG" -> "Unlocked in Strawbie Radio!"
                        "ROOM" -> "Applied to your room!"
                        else -> "Placed in your room!"
                    }
                    _toastEvents.emit(ToastEvent("Got ${result.item.iconEmoji} ${result.item.name}! $extra"))
                }
                is PurchaseResult.InsufficientStrawberries -> {
                    _toastEvents.emit(
                        ToastEvent("Need ${result.needed} 🍓 (you have ${result.have}). Finish a task or focus block!")
                    )
                }
                PurchaseResult.AlreadyOwned -> _toastEvents.emit(ToastEvent("Already in your inventory"))
                PurchaseResult.NotFound -> Unit
            }
        }
    }

    fun toggleEquipItem(item: ShopItemEntity) {
        viewModelScope.launch {
            repo.toggleEquipItem(item)
            val msg = when {
                item.category == "ROOM" -> "Switched room to ${item.name}"
                item.isEquipped -> "Stored ${item.name} in Inventory"
                else -> "Placed ${item.name} in your room"
            }
            _toastEvents.emit(ToastEvent(msg))
        }
    }

    fun openMilestoneCard(badge: MilestoneBadgeEntity) {
        _milestoneDialog.value = badge
    }

    fun dismissMilestoneDialog() {
        val shown = _milestoneDialog.value
        _milestoneDialog.value = null
        if (shown != null && shown.unlockedAt != null && !shown.celebrated) {
            viewModelScope.launch {
                repo.markMilestoneCelebrated(shown.milestoneDays)
            }
        }
    }
}
