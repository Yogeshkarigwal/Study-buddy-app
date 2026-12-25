package com.strawbie.study.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.strawbie.study.MainActivity
import com.strawbie.study.R
import com.strawbie.study.StrawbieApplication
import com.strawbie.study.service.FocusTimerService
import com.strawbie.study.service.TimerMode
import com.strawbie.study.service.TimerPhase
import com.strawbie.study.service.TimerStatus
import com.strawbie.study.util.DayKeyHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object WidgetUpdater {
    fun refreshAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val timerIds = manager.getAppWidgetIds(ComponentName(context, FocusTimerWidgetProvider::class.java))
        if (timerIds.isNotEmpty()) {
            FocusTimerWidgetProvider.updateWidgets(context, manager, timerIds)
        }
        val listIds = manager.getAppWidgetIds(ComponentName(context, FocusListWidgetProvider::class.java))
        if (listIds.isNotEmpty()) {
            FocusListWidgetProvider.updateWidgets(context, manager, listIds)
        }
    }
}

class FocusTimerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_TOGGLE -> {
                val state = FocusTimerService.state.value
                when (state.status) {
                    TimerStatus.RUNNING -> FocusTimerService.pause(context)
                    TimerStatus.PAUSED -> FocusTimerService.resume(context)
                    TimerStatus.IDLE -> FocusTimerService.start(
                        context,
                        TimerMode.POMODORO,
                        state.focusTargetMinutes,
                        state.breakTargetMinutes,
                    )
                }
                WidgetUpdater.refreshAll(context)
            }
            ACTION_WIDGET_STOP -> {
                FocusTimerService.stop(context)
                WidgetUpdater.refreshAll(context)
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_TOGGLE = "com.strawbie.study.WIDGET_TIMER_TOGGLE"
        const val ACTION_WIDGET_STOP = "com.strawbie.study.WIDGET_TIMER_STOP"

        fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val state = FocusTimerService.state.value
            val phaseText = when {
                state.status == TimerStatus.IDLE -> "FOCUS LAB"
                state.mode == TimerMode.OPEN -> "OPEN FOCUS"
                state.phase == TimerPhase.BREAK -> "COZY BREAK"
                else -> "FOCUS BLOCK"
            }
            val timeText = when {
                state.mode == TimerMode.OPEN && state.status != TimerStatus.IDLE ->
                    DayKeyHelper.formatDuration(state.elapsedSeconds)
                state.status == TimerStatus.IDLE ->
                    DayKeyHelper.formatDuration(state.focusTargetMinutes * 60L)
                else -> DayKeyHelper.formatDuration(state.remainingSeconds)
            }
            val toggleLabel = when (state.status) {
                TimerStatus.RUNNING -> "Pause"
                TimerStatus.PAUSED -> "Resume"
                TimerStatus.IDLE -> "Start Focus"
            }
            val statusBadge = when (state.status) {
                TimerStatus.RUNNING -> "Live"
                TimerStatus.PAUSED -> "Paused"
                TimerStatus.IDLE -> "Ready"
            }

            val openIntent = PendingIntent.getActivity(
                context,
                301,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val toggleIntent = PendingIntent.getBroadcast(
                context,
                302,
                Intent(context, FocusTimerWidgetProvider::class.java).apply { action = ACTION_WIDGET_TOGGLE },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val stopIntent = PendingIntent.getBroadcast(
                context,
                303,
                Intent(context, FocusTimerWidgetProvider::class.java).apply { action = ACTION_WIDGET_STOP },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            ids.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_focus_timer).apply {
                    setTextViewText(R.id.widget_timer_phase, phaseText)
                    setTextViewText(R.id.widget_timer_value, timeText)
                    setTextViewText(R.id.widget_timer_toggle, toggleLabel)
                    setTextViewText(R.id.widget_timer_locket, statusBadge)
                    setOnClickPendingIntent(R.id.widget_timer_root, openIntent)
                    setOnClickPendingIntent(R.id.widget_timer_toggle, toggleIntent)
                    setOnClickPendingIntent(R.id.widget_timer_stop, stopIntent)
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}

class FocusListWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val openIntent = PendingIntent.getActivity(
                context,
                401,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            CoroutineScope(Dispatchers.IO).launch {
                val app = context.applicationContext as? StrawbieApplication ?: return@launch
                val prefs = app.preferences.prefsFlow.first()
                val today = DayKeyHelper.currentDayKey()
                val tasks = app.database.taskDao()
                    .getAllTasks()
                    .filter { it.dayKey == today && (it.ownerEmail == prefs.activeUserEmail || it.ownerEmail == "guest") }
                val done = tasks.count { it.isCompleted }
                val pending = tasks.filter { !it.isCompleted }
                val streak = app.repository.streakSummary.first()

                ids.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_focus_list).apply {
                        setTextViewText(R.id.widget_list_streak, "🔥 ${streak.currentStreak}d · ◈ ${prefs.strawberryBalance}")
                        setTextViewText(R.id.widget_list_progress, "$done/${tasks.size} completed today")
                        setTextViewText(
                            R.id.widget_list_item_1,
                            pending.getOrNull(0)?.let { "• ${it.emoji} ${it.title}" }
                                ?: if (tasks.isEmpty()) "• Tap to add today's focus tasks" else "✓ All tasks done today!",
                        )
                        setTextViewText(
                            R.id.widget_list_item_2,
                            pending.getOrNull(1)?.let { "• ${it.emoji} ${it.title}" } ?: "",
                        )
                        setTextViewText(
                            R.id.widget_list_item_3,
                            pending.getOrNull(2)?.let { "• ${it.emoji} ${it.title}" } ?: "",
                        )
                        setOnClickPendingIntent(R.id.widget_list_root, openIntent)
                    }
                    manager.updateAppWidget(widgetId, views)
                }
            }
        }
    }
}
