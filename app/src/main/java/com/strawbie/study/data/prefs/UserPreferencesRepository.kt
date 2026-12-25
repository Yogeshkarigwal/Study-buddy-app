package com.strawbie.study.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "strawbie_prefs")

data class UserPrefs(
    val onboardingDone: Boolean = false,
    val displayName: String = "",
    val language: String = "English",
    val ageConfirmed13Plus: Boolean = false,
    val strawberryBalance: Int = 5, // Welcoming gift of 5 strawberries!
    val lifetimeStrawberriesEarned: Int = 5,
    val bestStreak: Int = 0,
    val isChillMode: Boolean = false,
    val activeRoomTheme: String = "GOLDEN",
    val selectedSceneId: String = "BRICK_DAWN",
    val autoSceneByMode: Boolean = false,
    val focusPresetMinutes: Int = 25,
    val breakPresetMinutes: Int = 5,
    val timerCompletionAlert: Boolean = true,
    val breakCompletionAlert: Boolean = true,
    val vibrateOnComplete: Boolean = true,
    val taskRemindersEnabled: Boolean = true,
    val lastRadioTrackId: String = "golden_window",
    val seeded: Boolean = false,
    val lastDayKeySeen: String = "",
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val LANGUAGE = stringPreferencesKey("language")
        val AGE_CONFIRMED = booleanPreferencesKey("age_confirmed_13_plus")
        val STRAWBERRY_BALANCE = intPreferencesKey("strawberry_balance")
        val LIFETIME_EARNED = intPreferencesKey("lifetime_earned")
        val BEST_STREAK = intPreferencesKey("best_streak")
        val IS_CHILL_MODE = booleanPreferencesKey("is_chill_mode")
        val ACTIVE_ROOM_THEME = stringPreferencesKey("active_room_theme")
        val SELECTED_SCENE_ID = stringPreferencesKey("selected_scene_id")
        val AUTO_SCENE_BY_MODE = booleanPreferencesKey("auto_scene_by_mode")
        val FOCUS_PRESET_MIN = intPreferencesKey("focus_preset_min")
        val BREAK_PRESET_MIN = intPreferencesKey("break_preset_min")
        val TIMER_ALERT = booleanPreferencesKey("timer_completion_alert")
        val BREAK_ALERT = booleanPreferencesKey("break_completion_alert")
        val VIBRATE_ON_COMPLETE = booleanPreferencesKey("vibrate_on_complete")
        val TASK_REMINDERS = booleanPreferencesKey("task_reminders_enabled")
        val LAST_RADIO_TRACK = stringPreferencesKey("last_radio_track_id")
        val SEEDED = booleanPreferencesKey("seeded")
        val LAST_DAY_KEY = stringPreferencesKey("last_day_key_seen")
    }

    val prefsFlow: Flow<UserPrefs> = context.dataStore.data.map { p ->
        UserPrefs(
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            displayName = p[Keys.DISPLAY_NAME] ?: "",
            language = p[Keys.LANGUAGE] ?: "English",
            ageConfirmed13Plus = p[Keys.AGE_CONFIRMED] ?: false,
            strawberryBalance = p[Keys.STRAWBERRY_BALANCE] ?: 5,
            lifetimeStrawberriesEarned = p[Keys.LIFETIME_EARNED] ?: 5,
            bestStreak = p[Keys.BEST_STREAK] ?: 0,
            isChillMode = p[Keys.IS_CHILL_MODE] ?: false,
            activeRoomTheme = p[Keys.ACTIVE_ROOM_THEME] ?: "GOLDEN",
            selectedSceneId = p[Keys.SELECTED_SCENE_ID] ?: "BRICK_DAWN",
            autoSceneByMode = p[Keys.AUTO_SCENE_BY_MODE] ?: false,
            focusPresetMinutes = p[Keys.FOCUS_PRESET_MIN] ?: 25,
            breakPresetMinutes = p[Keys.BREAK_PRESET_MIN] ?: 5,
            timerCompletionAlert = p[Keys.TIMER_ALERT] ?: true,
            breakCompletionAlert = p[Keys.BREAK_ALERT] ?: true,
            vibrateOnComplete = p[Keys.VIBRATE_ON_COMPLETE] ?: true,
            taskRemindersEnabled = p[Keys.TASK_REMINDERS] ?: true,
            lastRadioTrackId = p[Keys.LAST_RADIO_TRACK] ?: "golden_window",
            seeded = p[Keys.SEEDED] ?: false,
            lastDayKeySeen = p[Keys.LAST_DAY_KEY] ?: "",
        )
    }

    suspend fun completeOnboarding(name: String, language: String, ageConfirmed: Boolean) {
        context.dataStore.edit { p ->
            p[Keys.ONBOARDING_DONE] = true
            p[Keys.DISPLAY_NAME] = name.trim()
            p[Keys.LANGUAGE] = language
            p[Keys.AGE_CONFIRMED] = ageConfirmed
        }
    }

    suspend fun setSeeded(dayKey: String) {
        context.dataStore.edit { p ->
            p[Keys.SEEDED] = true
            p[Keys.LAST_DAY_KEY] = dayKey
        }
    }

    suspend fun setLastDayKey(dayKey: String) {
        context.dataStore.edit { p -> p[Keys.LAST_DAY_KEY] = dayKey }
    }

    suspend fun setDisplayName(name: String) {
        context.dataStore.edit { p -> p[Keys.DISPLAY_NAME] = name.trim() }
    }

    suspend fun setLanguage(language: String) {
        context.dataStore.edit { p -> p[Keys.LANGUAGE] = language }
    }

    suspend fun setChillMode(chill: Boolean) {
        context.dataStore.edit { p -> p[Keys.IS_CHILL_MODE] = chill }
    }

    suspend fun setActiveRoomTheme(theme: String) {
        context.dataStore.edit { p -> p[Keys.ACTIVE_ROOM_THEME] = theme }
    }

    suspend fun setSelectedScene(sceneId: String) {
        context.dataStore.edit { p -> p[Keys.SELECTED_SCENE_ID] = sceneId }
    }

    suspend fun setAutoSceneByMode(enabled: Boolean) {
        context.dataStore.edit { p -> p[Keys.AUTO_SCENE_BY_MODE] = enabled }
    }

    suspend fun setTimerPresets(focusMin: Int, breakMin: Int) {
        context.dataStore.edit { p ->
            p[Keys.FOCUS_PRESET_MIN] = focusMin.coerceIn(1, 180)
            p[Keys.BREAK_PRESET_MIN] = breakMin.coerceIn(1, 60)
        }
    }

    suspend fun setAlertPreferences(
        timerAlert: Boolean,
        breakAlert: Boolean,
        vibrate: Boolean,
        taskReminders: Boolean,
    ) {
        context.dataStore.edit { p ->
            p[Keys.TIMER_ALERT] = timerAlert
            p[Keys.BREAK_ALERT] = breakAlert
            p[Keys.VIBRATE_ON_COMPLETE] = vibrate
            p[Keys.TASK_REMINDERS] = taskReminders
        }
    }

    suspend fun setLastRadioTrackId(trackId: String) {
        context.dataStore.edit { p -> p[Keys.LAST_RADIO_TRACK] = trackId }
    }

    suspend fun addStrawberries(amount: Int) {
        if (amount <= 0) return
        context.dataStore.edit { p ->
            val current = p[Keys.STRAWBERRY_BALANCE] ?: 5
            val lifetime = p[Keys.LIFETIME_EARNED] ?: 5
            p[Keys.STRAWBERRY_BALANCE] = current + amount
            p[Keys.LIFETIME_EARNED] = lifetime + amount
        }
    }

    suspend fun spendStrawberries(amount: Int): Boolean {
        var success = false
        context.dataStore.edit { p ->
            val current = p[Keys.STRAWBERRY_BALANCE] ?: 5
            if (current >= amount) {
                p[Keys.STRAWBERRY_BALANCE] = current - amount
                success = true
            }
        }
        return success
    }

    suspend fun updateBestStreak(candidate: Int) {
        context.dataStore.edit { p ->
            val best = p[Keys.BEST_STREAK] ?: 0
            if (candidate > best) {
                p[Keys.BEST_STREAK] = candidate
            }
        }
    }
}
