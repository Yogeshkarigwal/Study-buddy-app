package com.strawbie.study.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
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
    val strawberryBalance: Int = 5,
    val lifetimeStrawberriesEarned: Int = 5,
    val bestStreak: Int = 0,
    val isChillMode: Boolean = false,
    val activeRoomTheme: String = "GOLDEN",
    val selectedSceneId: String = "BRICK_DAWN",
    val autoSceneByMode: Boolean = false,
    val liveAnimationEnabled: Boolean = true,
    val minimalModeEnabled: Boolean = false,
    val minimalSideRight: Boolean = true,
    val focusPresetMinutes: Int = 25,
    val breakPresetMinutes: Int = 5,
    val timerCompletionAlert: Boolean = true,
    val breakCompletionAlert: Boolean = true,
    val vibrateOnComplete: Boolean = true,
    val taskRemindersEnabled: Boolean = true,
    val lastRadioTrackId: String = "golden_window",
    val seeded: Boolean = false,
    val lastDayKeySeen: String = "",
    // Account & Todoist two-way sync
    val activeUserEmail: String = "guest",
    val activeUserProvider: String = "GUEST",
    val todoistApiToken: String = "",
    val todoistLastSyncAt: Long = 0L,
    // Firebase Cloud Sync
    val firebaseUid: String = "",
    val firebaseIdToken: String = "",
    val firebaseRefreshToken: String = "",
    val cloudLastSyncAt: Long = 0L,
    // Phase 3 AI Companion & Memory
    val geminiApiKey: String = "",
    val aiMemoryEnabled: Boolean = true,
    val aiCheckInsEnabled: Boolean = false,
    val aiVoiceAutoSpeak: Boolean = true,
    // Phase 4 Locket App Blocker
    val locketEnabled: Boolean = false,
    val locketMode: String = "FOCUS_BLOCK",
    val locketBlockedPackages: Set<String> = emptySet(),
    val locketTempUnlockedUntilMillis: Long = 0L,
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
        val LIVE_ANIMATION = booleanPreferencesKey("live_animation_enabled")
        val MINIMAL_MODE = booleanPreferencesKey("minimal_mode_enabled")
        val MINIMAL_SIDE_RIGHT = booleanPreferencesKey("minimal_side_right")
        val FOCUS_PRESET_MIN = intPreferencesKey("focus_preset_min")
        val BREAK_PRESET_MIN = intPreferencesKey("break_preset_min")
        val TIMER_ALERT = booleanPreferencesKey("timer_completion_alert")
        val BREAK_ALERT = booleanPreferencesKey("break_completion_alert")
        val VIBRATE_ON_COMPLETE = booleanPreferencesKey("vibrate_on_complete")
        val TASK_REMINDERS = booleanPreferencesKey("task_reminders_enabled")
        val LAST_RADIO_TRACK = stringPreferencesKey("last_radio_track_id")
        val SEEDED = booleanPreferencesKey("seeded")
        val LAST_DAY_KEY = stringPreferencesKey("last_day_key_seen")
        val ACTIVE_USER_EMAIL = stringPreferencesKey("active_user_email")
        val ACTIVE_USER_PROVIDER = stringPreferencesKey("active_user_provider")
        val TODOIST_API_TOKEN = stringPreferencesKey("todoist_api_token")
        val TODOIST_LAST_SYNC = longPreferencesKey("todoist_last_sync_at")
        val FIREBASE_UID = stringPreferencesKey("firebase_uid")
        val FIREBASE_ID_TOKEN = stringPreferencesKey("firebase_id_token")
        val FIREBASE_REFRESH_TOKEN = stringPreferencesKey("firebase_refresh_token")
        val CLOUD_LAST_SYNC = longPreferencesKey("cloud_last_sync_at")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val AI_MEMORY_ENABLED = booleanPreferencesKey("ai_memory_enabled")
        val AI_CHECKINS_ENABLED = booleanPreferencesKey("ai_checkins_enabled")
        val AI_VOICE_AUTO_SPEAK = booleanPreferencesKey("ai_voice_auto_speak")
        val LOCKET_ENABLED = booleanPreferencesKey("locket_enabled")
        val LOCKET_MODE = stringPreferencesKey("locket_mode")
        val LOCKET_BLOCKED_PACKAGES = androidx.datastore.preferences.core.stringSetPreferencesKey("locket_blocked_packages")
        val LOCKET_TEMP_UNLOCKED_UNTIL = longPreferencesKey("locket_temp_unlocked_until")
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
            liveAnimationEnabled = p[Keys.LIVE_ANIMATION] ?: true,
            minimalModeEnabled = p[Keys.MINIMAL_MODE] ?: false,
            minimalSideRight = p[Keys.MINIMAL_SIDE_RIGHT] ?: true,
            focusPresetMinutes = p[Keys.FOCUS_PRESET_MIN] ?: 25,
            breakPresetMinutes = p[Keys.BREAK_PRESET_MIN] ?: 5,
            timerCompletionAlert = p[Keys.TIMER_ALERT] ?: true,
            breakCompletionAlert = p[Keys.BREAK_ALERT] ?: true,
            vibrateOnComplete = p[Keys.VIBRATE_ON_COMPLETE] ?: true,
            taskRemindersEnabled = p[Keys.TASK_REMINDERS] ?: true,
            lastRadioTrackId = p[Keys.LAST_RADIO_TRACK] ?: "golden_window",
            seeded = p[Keys.SEEDED] ?: false,
            lastDayKeySeen = p[Keys.LAST_DAY_KEY] ?: "",
            activeUserEmail = p[Keys.ACTIVE_USER_EMAIL] ?: "guest",
            activeUserProvider = p[Keys.ACTIVE_USER_PROVIDER] ?: "GUEST",
            todoistApiToken = p[Keys.TODOIST_API_TOKEN] ?: "",
            todoistLastSyncAt = p[Keys.TODOIST_LAST_SYNC] ?: 0L,
            firebaseUid = p[Keys.FIREBASE_UID] ?: "",
            firebaseIdToken = p[Keys.FIREBASE_ID_TOKEN] ?: "",
            firebaseRefreshToken = p[Keys.FIREBASE_REFRESH_TOKEN] ?: "",
            cloudLastSyncAt = p[Keys.CLOUD_LAST_SYNC] ?: 0L,
            geminiApiKey = p[Keys.GEMINI_API_KEY] ?: "",
            aiMemoryEnabled = p[Keys.AI_MEMORY_ENABLED] ?: true,
            aiCheckInsEnabled = p[Keys.AI_CHECKINS_ENABLED] ?: false,
            aiVoiceAutoSpeak = p[Keys.AI_VOICE_AUTO_SPEAK] ?: true,
            locketEnabled = p[Keys.LOCKET_ENABLED] ?: false,
            locketMode = p[Keys.LOCKET_MODE] ?: "FOCUS_BLOCK",
            locketBlockedPackages = p[Keys.LOCKET_BLOCKED_PACKAGES] ?: emptySet(),
            locketTempUnlockedUntilMillis = p[Keys.LOCKET_TEMP_UNLOCKED_UNTIL] ?: 0L,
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

    suspend fun setActiveAccount(email: String, displayName: String, provider: String) {
        context.dataStore.edit { p ->
            p[Keys.ACTIVE_USER_EMAIL] = email.trim().lowercase()
            p[Keys.ACTIVE_USER_PROVIDER] = provider
            if (displayName.isNotBlank()) {
                p[Keys.DISPLAY_NAME] = displayName.trim()
            }
            p[Keys.ONBOARDING_DONE] = true
        }
    }

    suspend fun setFirebaseSession(uid: String, idToken: String, refreshToken: String) {
        context.dataStore.edit { p ->
            p[Keys.FIREBASE_UID] = uid
            p[Keys.FIREBASE_ID_TOKEN] = idToken
            p[Keys.FIREBASE_REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun setCloudLastSyncAt(epochMillis: Long) {
        context.dataStore.edit { p -> p[Keys.CLOUD_LAST_SYNC] = epochMillis }
    }

    suspend fun setGeminiApiKey(key: String) {
        context.dataStore.edit { p -> p[Keys.GEMINI_API_KEY] = key.trim() }
    }

    suspend fun setAiMemoryEnabled(enabled: Boolean) {
        context.dataStore.edit { p -> p[Keys.AI_MEMORY_ENABLED] = enabled }
    }

    suspend fun setAiCheckInsEnabled(enabled: Boolean) {
        context.dataStore.edit { p -> p[Keys.AI_CHECKINS_ENABLED] = enabled }
    }

    suspend fun setAiVoiceAutoSpeak(enabled: Boolean) {
        context.dataStore.edit { p -> p[Keys.AI_VOICE_AUTO_SPEAK] = enabled }
    }

    suspend fun setLocketEnabled(enabled: Boolean) {
        context.dataStore.edit { p ->
            p[Keys.LOCKET_ENABLED] = enabled
            if (enabled) p[Keys.LOCKET_TEMP_UNLOCKED_UNTIL] = 0L
        }
    }

    suspend fun setLocketMode(mode: String) {
        context.dataStore.edit { p -> p[Keys.LOCKET_MODE] = mode }
    }

    suspend fun setLocketBlockedPackages(packages: Set<String>) {
        context.dataStore.edit { p -> p[Keys.LOCKET_BLOCKED_PACKAGES] = packages }
    }

    suspend fun setLocketTempUnlockedUntil(epochMillis: Long) {
        context.dataStore.edit { p -> p[Keys.LOCKET_TEMP_UNLOCKED_UNTIL] = epochMillis }
    }

    suspend fun signOutToLogin() {
        context.dataStore.edit { p ->
            p[Keys.ACTIVE_USER_EMAIL] = "guest"
            p[Keys.ACTIVE_USER_PROVIDER] = "GUEST"
            p[Keys.FIREBASE_UID] = ""
            p[Keys.FIREBASE_ID_TOKEN] = ""
            p[Keys.FIREBASE_REFRESH_TOKEN] = ""
            p[Keys.ONBOARDING_DONE] = false
        }
    }

    suspend fun setTodoistToken(token: String) {
        context.dataStore.edit { p ->
            p[Keys.TODOIST_API_TOKEN] = token.trim()
        }
    }

    suspend fun setTodoistLastSyncAt(epochMillis: Long) {
        context.dataStore.edit { p -> p[Keys.TODOIST_LAST_SYNC] = epochMillis }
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

    suspend fun setLiveAnimationEnabled(enabled: Boolean) {
        context.dataStore.edit { p -> p[Keys.LIVE_ANIMATION] = enabled }
    }

    suspend fun setMinimalMode(enabled: Boolean) {
        context.dataStore.edit { p -> p[Keys.MINIMAL_MODE] = enabled }
    }

    suspend fun setMinimalSideRight(rightSide: Boolean) {
        context.dataStore.edit { p -> p[Keys.MINIMAL_SIDE_RIGHT] = rightSide }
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
