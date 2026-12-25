package com.strawbie.study.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.strawbie.study.MainActivity
import com.strawbie.study.R
import com.strawbie.study.StrawbieApplication
import com.strawbie.study.util.DayKeyHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class TimerMode { POMODORO, OPEN }
enum class TimerPhase { FOCUS, BREAK }
enum class TimerStatus { IDLE, RUNNING, PAUSED }

data class FocusTimerState(
    val mode: TimerMode = TimerMode.POMODORO,
    val phase: TimerPhase = TimerPhase.FOCUS,
    val status: TimerStatus = TimerStatus.IDLE,
    val focusTargetMinutes: Int = 25,
    val breakTargetMinutes: Int = 5,
    val remainingSeconds: Long = 25 * 60L,
    val elapsedSeconds: Long = 0L,
    val sessionStartedAtMillis: Long = 0L,
    val completedCycles: Int = 0,
) {
    val totalPhaseSeconds: Long
        get() = when (phase) {
            TimerPhase.FOCUS -> focusTargetMinutes * 60L
            TimerPhase.BREAK -> breakTargetMinutes * 60L
        }.coerceAtLeast(60L)

    val progressFraction: Float
        get() = if (mode == TimerMode.OPEN) {
            ((elapsedSeconds % 3600L) / 3600f).coerceIn(0f, 1f)
        } else {
            (1f - remainingSeconds.toFloat() / totalPhaseSeconds.toFloat()).coerceIn(0f, 1f)
        }
}

sealed interface TimerEvent {
    data class FocusCompleted(val strawberriesAdded: Int, val streakBonus: Int, val capReached: Boolean, val milestoneDays: Int?) : TimerEvent
    data object BreakCompleted : TimerEvent
    data class OpenSaved(val seconds: Long, val strawberriesAdded: Int, val streakBonus: Int) : TimerEvent
}

class FocusTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var phaseAnchorElapsedRealtime: Long = 0L
    private var accumulatedElapsedSeconds: Long = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "strawbie:FocusTimerWake")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val modeName = intent.getStringExtra(EXTRA_MODE) ?: TimerMode.POMODORO.name
                val focusMin = intent.getIntExtra(EXTRA_FOCUS_MIN, 25).coerceIn(1, 180)
                val breakMin = intent.getIntExtra(EXTRA_BREAK_MIN, 5).coerceIn(1, 60)
                startNewSession(TimerMode.valueOf(modeName), focusMin, breakMin)
            }
            ACTION_PAUSE -> pauseTimer()
            ACTION_RESUME -> resumeTimer()
            ACTION_STOP -> stopAndResetTimer()
            ACTION_SKIP_PHASE -> skipPhase()
        }
        return START_STICKY
    }

    private fun startNewSession(mode: TimerMode, focusMin: Int, breakMin: Int) {
        accumulatedElapsedSeconds = 0L
        phaseAnchorElapsedRealtime = SystemClock.elapsedRealtime()
        _state.value = FocusTimerState(
            mode = mode,
            phase = TimerPhase.FOCUS,
            status = TimerStatus.RUNNING,
            focusTargetMinutes = focusMin,
            breakTargetMinutes = breakMin,
            remainingSeconds = focusMin * 60L,
            elapsedSeconds = 0L,
            sessionStartedAtMillis = System.currentTimeMillis(),
            completedCycles = _state.value.completedCycles,
        )
        startForegroundSafe(buildOngoingNotification(_state.value))
        acquireWakeLock(focusMin + 5L)
        startTickLoop()
    }

    private fun pauseTimer() {
        val current = _state.value
        if (current.status != TimerStatus.RUNNING) return
        tickJob?.cancel()
        val nowElapsed = (SystemClock.elapsedRealtime() - phaseAnchorElapsedRealtime) / 1000L
        accumulatedElapsedSeconds += nowElapsed.coerceAtLeast(0L)
        _state.value = current.copy(
            status = TimerStatus.PAUSED,
            elapsedSeconds = accumulatedElapsedSeconds,
            remainingSeconds = if (current.mode == TimerMode.POMODORO) {
                (current.totalPhaseSeconds - accumulatedElapsedSeconds).coerceAtLeast(0L)
            } else 0L,
        )
        releaseWakeLock()
        updateOngoingNotification(_state.value)
    }

    private fun resumeTimer() {
        val current = _state.value
        if (current.status != TimerStatus.PAUSED) return
        phaseAnchorElapsedRealtime = SystemClock.elapsedRealtime()
        _state.value = current.copy(status = TimerStatus.RUNNING)
        startForegroundSafe(buildOngoingNotification(_state.value))
        acquireWakeLock(current.focusTargetMinutes + 5L)
        startTickLoop()
    }

    private fun skipPhase() {
        val current = _state.value
        if (current.mode != TimerMode.POMODORO) return
        val nextPhase = if (current.phase == TimerPhase.FOCUS) TimerPhase.BREAK else TimerPhase.FOCUS
        accumulatedElapsedSeconds = 0L
        phaseAnchorElapsedRealtime = SystemClock.elapsedRealtime()
        val nextSeconds = if (nextPhase == TimerPhase.FOCUS) {
            current.focusTargetMinutes * 60L
        } else {
            current.breakTargetMinutes * 60L
        }
        _state.value = current.copy(
            phase = nextPhase,
            status = TimerStatus.RUNNING,
            remainingSeconds = nextSeconds,
            elapsedSeconds = 0L,
            sessionStartedAtMillis = System.currentTimeMillis(),
        )
        startForegroundSafe(buildOngoingNotification(_state.value))
        startTickLoop()
    }

    private fun stopAndResetTimer() {
        tickJob?.cancel()
        val current = _state.value
        val totalElapsed = if (current.status == TimerStatus.RUNNING) {
            accumulatedElapsedSeconds + ((SystemClock.elapsedRealtime() - phaseAnchorElapsedRealtime) / 1000L).coerceAtLeast(0L)
        } else {
            current.elapsedSeconds
        }

        // Save open-ended session if user studied for at least 1 minute!
        if (current.mode == TimerMode.OPEN && current.phase == TimerPhase.FOCUS && totalElapsed >= 60L) {
            val started = current.sessionStartedAtMillis
            serviceScope.launch {
                val repo = (application as StrawbieApplication).repository
                val feedback = repo.recordFocusSession(
                    mode = "OPEN",
                    targetMinutes = (totalElapsed / 60L).toInt().coerceAtLeast(1),
                    completedSeconds = totalElapsed,
                    finishedCleanly = true,
                    startedAt = started,
                )
                _events.emit(
                    TimerEvent.OpenSaved(
                        seconds = totalElapsed,
                        strawberriesAdded = feedback.strawberriesAdded,
                        streakBonus = feedback.streakBonusAdded,
                    )
                )
            }
        }

        accumulatedElapsedSeconds = 0L
        _state.value = current.copy(
            status = TimerStatus.IDLE,
            phase = TimerPhase.FOCUS,
            remainingSeconds = current.focusTargetMinutes * 60L,
            elapsedSeconds = 0L,
        )
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val current = _state.value
                if (current.status != TimerStatus.RUNNING) break

                val totalElapsed = accumulatedElapsedSeconds +
                    ((SystemClock.elapsedRealtime() - phaseAnchorElapsedRealtime) / 1000L).coerceAtLeast(0L)

                if (current.mode == TimerMode.OPEN) {
                    val updated = current.copy(elapsedSeconds = totalElapsed)
                    _state.value = updated
                    updateOngoingNotification(updated)
                } else {
                    val remaining = (current.totalPhaseSeconds - totalElapsed).coerceAtLeast(0L)
                    if (remaining <= 0L) {
                        handlePomodoroPhaseComplete(current, totalElapsed)
                        break
                    } else {
                        val updated = current.copy(
                            elapsedSeconds = totalElapsed,
                            remainingSeconds = remaining,
                        )
                        _state.value = updated
                        updateOngoingNotification(updated)
                    }
                }
            }
        }
    }

    private suspend fun handlePomodoroPhaseComplete(current: FocusTimerState, elapsed: Long) {
        val app = application as StrawbieApplication
        val userPrefs = app.repository.prefs.prefsFlow.first()

        if (current.phase == TimerPhase.FOCUS) {
            val feedback = app.repository.recordFocusSession(
                mode = "POMODORO",
                targetMinutes = current.focusTargetMinutes,
                completedSeconds = elapsed.coerceAtLeast(current.totalPhaseSeconds),
                finishedCleanly = true,
                startedAt = current.sessionStartedAtMillis,
            )
            if (userPrefs.vibrateOnComplete) triggerGentleVibration()
            if (userPrefs.timerCompletionAlert) {
                val rewardMsg = if (feedback.strawberriesAdded > 0) {
                    "+${feedback.strawberriesAdded} ◈ Spark earned! Time for a ${current.breakTargetMinutes}m break."
                } else {
                    "Focus block finished! Time for a ${current.breakTargetMinutes}m break."
                }
                showCompletionAlert("Focus Block Complete ◈", rewardMsg)
            }
            _events.emit(
                TimerEvent.FocusCompleted(
                    strawberriesAdded = feedback.strawberriesAdded,
                    streakBonus = feedback.streakBonusAdded,
                    capReached = feedback.capReached,
                    milestoneDays = feedback.unlockedMilestone?.milestoneDays,
                )
            )
            // Transition softly to paused Break so user decides when to rest/start.
            accumulatedElapsedSeconds = 0L
            _state.value = current.copy(
                phase = TimerPhase.BREAK,
                status = TimerStatus.PAUSED,
                remainingSeconds = current.breakTargetMinutes * 60L,
                elapsedSeconds = 0L,
                completedCycles = current.completedCycles + 1,
            )
            updateOngoingNotification(_state.value)
        } else {
            if (userPrefs.vibrateOnComplete) triggerGentleVibration()
            if (userPrefs.breakCompletionAlert) {
                showCompletionAlert(
                    "Break Complete ☕",
                    "Ready to jump back into Focus Lab?",
                )
            }
            _events.emit(TimerEvent.BreakCompleted)
            accumulatedElapsedSeconds = 0L
            _state.value = current.copy(
                phase = TimerPhase.FOCUS,
                status = TimerStatus.IDLE,
                remainingSeconds = current.focusTargetMinutes * 60L,
                elapsedSeconds = 0L,
            )
            releaseWakeLock()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun startForegroundSafe(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.TIMER_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NotificationHelper.TIMER_NOTIFICATION_ID, notification)
        }
    }

    private fun updateOngoingNotification(state: FocusTimerState) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NotificationHelper.TIMER_NOTIFICATION_ID, buildOngoingNotification(state))
        com.strawbie.study.widget.WidgetUpdater.refreshAll(this)
    }

    private fun buildOngoingNotification(state: FocusTimerState): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            10,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val toggleActionIntent = Intent(this, FocusTimerService::class.java).apply {
            action = if (state.status == TimerStatus.RUNNING) ACTION_PAUSE else ACTION_RESUME
        }
        val togglePi = PendingIntent.getService(
            this,
            11,
            toggleActionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, FocusTimerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            12,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val phaseLabel = when {
            state.mode == TimerMode.OPEN -> "Open Study"
            state.phase == TimerPhase.FOCUS -> "Focus Block"
            else -> "Cozy Break"
        }
        val timeText = if (state.mode == TimerMode.OPEN) {
            DayKeyHelper.formatDuration(state.elapsedSeconds)
        } else {
            DayKeyHelper.formatDuration(state.remainingSeconds)
        }
        val statusSuffix = if (state.status == TimerStatus.PAUSED) " · Paused" else ""

        return NotificationCompat.Builder(this, NotificationHelper.TIMER_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$phaseLabel · $timeText$statusSuffix")
            .setContentText("Strawbie is studying quietly with you")
            .setOngoing(state.status != TimerStatus.IDLE)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPi)
            .setProgress(
                1000,
                (state.progressFraction * 1000).toInt().coerceIn(0, 1000),
                state.mode == TimerMode.OPEN && state.status == TimerStatus.RUNNING,
            )
            .addAction(
                if (state.status == TimerStatus.RUNNING) android.R.drawable.ic_media_pause
                else android.R.drawable.ic_media_play,
                if (state.status == TimerStatus.RUNNING) "Pause" else "Resume",
                togglePi,
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Stop",
                stopPi,
            )
            .build()
    }

    private fun showCompletionAlert(title: String, body: String) {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            20,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, NotificationHelper.ALERT_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NotificationHelper.ALERT_NOTIFICATION_ID, notification)
    }

    private fun triggerGentleVibration() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 220), -1)
            )
        } catch (_: Exception) {
        }
    }

    private fun acquireWakeLock(timeoutMinutes: Long) {
        try {
            wakeLock?.let {
                if (!it.isHeld) {
                    it.acquire(timeoutMinutes * 60_000L)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) it.release()
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        tickJob?.cancel()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.strawbie.study.TIMER_START"
        const val ACTION_PAUSE = "com.strawbie.study.TIMER_PAUSE"
        const val ACTION_RESUME = "com.strawbie.study.TIMER_RESUME"
        const val ACTION_STOP = "com.strawbie.study.TIMER_STOP"
        const val ACTION_SKIP_PHASE = "com.strawbie.study.TIMER_SKIP_PHASE"

        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_FOCUS_MIN = "extra_focus_min"
        const val EXTRA_BREAK_MIN = "extra_break_min"

        private val _state = MutableStateFlow(FocusTimerState())
        val state: StateFlow<FocusTimerState> = _state.asStateFlow()

        private val _events = MutableSharedFlow<TimerEvent>(extraBufferCapacity = 8)
        val events: SharedFlow<TimerEvent> = _events.asSharedFlow()

        fun start(context: Context, mode: TimerMode, focusMin: Int, breakMin: Int) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MODE, mode.name)
                putExtra(EXTRA_FOCUS_MIN, focusMin)
                putExtra(EXTRA_BREAK_MIN, breakMin)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun pause(context: Context) {
            context.startService(
                Intent(context, FocusTimerService::class.java).apply { action = ACTION_PAUSE }
            )
        }

        fun resume(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply { action = ACTION_RESUME }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, FocusTimerService::class.java).apply { action = ACTION_STOP }
            )
        }

        fun skipPhase(context: Context) {
            context.startService(
                Intent(context, FocusTimerService::class.java).apply { action = ACTION_SKIP_PHASE }
            )
        }
    }
}
