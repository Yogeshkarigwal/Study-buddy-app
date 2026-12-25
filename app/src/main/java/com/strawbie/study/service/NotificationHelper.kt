package com.strawbie.study.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.strawbie.study.R

object NotificationHelper {
    const val TIMER_CHANNEL_ID = "strawbie_focus_timer"
    const val ALERT_CHANNEL_ID = "strawbie_alerts"
    const val RADIO_CHANNEL_ID = "strawbie_radio"

    const val TIMER_NOTIFICATION_ID = 1001
    const val ALERT_NOTIFICATION_ID = 1002
    const val TASK_REMINDER_BASE_ID = 2000

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val timerChannel = NotificationChannel(
                TIMER_CHANNEL_ID,
                context.getString(R.string.timer_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.timer_channel_desc)
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }

            val alertChannel = NotificationChannel(
                ALERT_CHANNEL_ID,
                context.getString(R.string.alert_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.alert_channel_desc)
                enableVibration(true)
            }

            val radioChannel = NotificationChannel(
                RADIO_CHANNEL_ID,
                context.getString(R.string.radio_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.radio_channel_desc)
                setShowBadge(false)
                setSound(null, null)
            }

            nm.createNotificationChannels(listOf(timerChannel, alertChannel, radioChannel))
        }
    }
}
