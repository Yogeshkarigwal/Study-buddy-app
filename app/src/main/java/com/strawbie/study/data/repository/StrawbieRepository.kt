package com.strawbie.study.data.repository

import android.content.Context
import com.strawbie.study.data.db.DailyEconomyEntity
import com.strawbie.study.data.db.FocusSessionEntity
import com.strawbie.study.data.db.LocalAudioTrackEntity
import com.strawbie.study.data.db.MilestoneBadgeEntity
import com.strawbie.study.data.db.RadioTrackEntity
import com.strawbie.study.data.db.SeedCatalog
import com.strawbie.study.data.db.ShopItemEntity
import com.strawbie.study.data.db.StrawbieDatabase
import com.strawbie.study.data.db.TaskEntity
import com.strawbie.study.data.db.UserAccountEntity
import com.strawbie.study.data.db.YouTubeQueueItemEntity
import com.strawbie.study.data.prefs.UserPreferencesRepository
import com.strawbie.study.data.prefs.UserPrefs
import com.strawbie.study.service.AuthSecurityHelper
import com.strawbie.study.service.SpreadsheetExportHelper
import com.strawbie.study.service.TodoistSyncResult
import com.strawbie.study.service.TodoistSyncService
import com.strawbie.study.util.DayKeyHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.io.File
import kotlin.random.Random

const val DAILY_STRAWBERRY_CAP = 20

data class WeekDayActivity(
    val dayKey: String,
    val label: String,
    val qualified: Boolean,
    val isToday: Boolean,
    val tasksDone: Int,
    val focusMinutes: Int,
)

data class StreakSummary(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val qualifiedToday: Boolean = false,
    val weekActivity: List<WeekDayActivity> = emptyList(),
    val nextMilestoneDays: Int = 7,
)

sealed interface PurchaseResult {
    data class Success(val item: ShopItemEntity) : PurchaseResult
    data class InsufficientStrawberries(val needed: Int, val have: Int) : PurchaseResult
    data object AlreadyOwned : PurchaseResult
    data object NotFound : PurchaseResult
}

sealed interface AuthResult {
    data class Success(val account: UserAccountEntity) : AuthResult
    data class Error(val message: String) : AuthResult
}

data class CompletionFeedback(
    val strawberriesAdded: Int,
    val capReached: Boolean,
    val streakBonusAdded: Int,
    val unlockedMilestone: MilestoneBadgeEntity?,
)

class StrawbieRepository(
    private val db: StrawbieDatabase,
    val prefs: UserPreferencesRepository,
) {
    private val taskDao = db.taskDao()
    private val focusDao = db.focusSessionDao()
    private val radioDao = db.radioTrackDao()
    private val localAudioDao = db.localAudioTrackDao()
    private val youTubeDao = db.youTubeQueueDao()
    private val accountDao = db.userAccountDao()
    private val shopDao = db.shopItemDao()
    private val economyDao = db.dailyEconomyDao()
    private val badgeDao = db.milestoneBadgeDao()
    private val memoryDao = db.memoryNoteDao()
    private val chatDao = db.chatMessageDao()

    val userPrefs: Flow<UserPrefs> = prefs.prefsFlow
    val allTracks: Flow<List<RadioTrackEntity>> = radioDao.observeAll()
    val localTracks: Flow<List<LocalAudioTrackEntity>> = localAudioDao.observeAll()
    val youTubeQueue: Flow<List<YouTubeQueueItemEntity>> = youTubeDao.observeAll()
    val allShopItems: Flow<List<ShopItemEntity>> = shopDao.observeAll()
    val equippedItems: Flow<List<ShopItemEntity>> = shopDao.observeEquipped()
    val milestoneBadges: Flow<List<MilestoneBadgeEntity>> = badgeDao.observeAll()
    val recentSessions: Flow<List<FocusSessionEntity>> = focusDao.observeRecentSessions()
    val totalFocusSeconds: Flow<Long> = focusDao.observeTotalSeconds()
    val totalTasksCompleted: Flow<Int> = taskDao.observeTotalCompleted()

    fun observeMemories(ownerEmail: String) = memoryDao.observeForUser(ownerEmail)
    fun observeChatMessages(ownerEmail: String) = chatDao.observeForUser(ownerEmail)
    suspend fun getRecentMemories(ownerEmail: String) = memoryDao.getRecentForUser(ownerEmail)
    suspend fun getRecentChatContext(ownerEmail: String) = chatDao.getRecentForContext(ownerEmail)

    suspend fun addMemoryNote(content: String, category: String = "Study") {
        val email = prefs.prefsFlow.first().activeUserEmail
        val entity = com.strawbie.study.data.db.MemoryNoteEntity(
            content = content.trim().take(240),
            category = category.trim().ifBlank { "Study" }.take(30),
            ownerEmail = email,
        )
        memoryDao.insert(entity)
    }

    suspend fun deleteMemoryNote(note: com.strawbie.study.data.db.MemoryNoteEntity) {
        memoryDao.delete(note)
    }

    suspend fun clearAllMemories() {
        memoryDao.clearAllForUser(prefs.prefsFlow.first().activeUserEmail)
    }

    suspend fun saveChatMessage(
        role: String,
        text: String,
        attachmentLabel: String? = null,
        toolActionLabel: String? = null,
    ) {
        val email = prefs.prefsFlow.first().activeUserEmail
        val entity = com.strawbie.study.data.db.ChatMessageEntity(
            role = role,
            text = text.trim(),
            attachmentLabel = attachmentLabel,
            toolActionLabel = toolActionLabel,
            ownerEmail = email,
        )
        chatDao.insert(entity)
    }

    suspend fun clearChatHistory() {
        chatDao.clearForUser(prefs.prefsFlow.first().activeUserEmail)
    }

    fun observeTodayTasks(dayKey: String, ownerEmail: String): Flow<List<TaskEntity>> =
        taskDao.observeTasksForUserAndDay(dayKey, ownerEmail)

    fun observeTodayEconomy(dayKey: String): Flow<DailyEconomyEntity?> = economyDao.observeDay(dayKey)
    fun observeTodayFocusSeconds(dayKey: String): Flow<Long> = focusDao.observeSecondsForDay(dayKey)

    val streakSummary: Flow<StreakSummary> = combine(
        economyDao.observeAllDays(),
        prefs.prefsFlow,
    ) { allDays, userPrefs ->
        computeStreakSummary(allDays, userPrefs.bestStreak)
    }

    suspend fun ensureSeeded() {
        val currentPrefs = prefs.prefsFlow.first()
        val today = DayKeyHelper.currentDayKey()

        if (radioDao.countAll() == 0) {
            radioDao.insertAll(SeedCatalog.tracks)
        }
        if (shopDao.countAll() == 0) {
            shopDao.insertAll(SeedCatalog.shopItems)
        }
        if (badgeDao.countAll() == 0) {
            badgeDao.insertAll(SeedCatalog.milestoneBadges)
        }
        if (!currentPrefs.seeded) {
            if (taskDao.countAll() == 0) {
                taskDao.insertAll(SeedCatalog.starterTasks())
            }
            prefs.setSeeded(today)
        } else if (currentPrefs.lastDayKeySeen != today) {
            prefs.setLastDayKey(today)
        }
    }

    // ---------------- Accounts (Firebase Auth Cloud + Offline Fallback) ----------------

    suspend fun registerEmailAccount(name: String, email: String, password: String): AuthResult {
        val cleanEmail = email.trim().lowercase()
        if (!AuthSecurityHelper.isValidEmail(cleanEmail)) {
            return AuthResult.Error("Please enter a valid email address.")
        }
        if (password.length < 6) {
            return AuthResult.Error("Password must be at least 6 characters for cloud sync.")
        }
        val cleanName = name.trim().ifBlank { cleanEmail.substringBefore("@") }

        // Try live Firebase Auth first; gracefully fall back to local salted SHA-256 when offline!
        val cloudRes = com.strawbie.study.service.FirebaseCloudService.signUpEmail(cleanName, cleanEmail, password)
        val cloudSession = cloudRes.getOrNull()
        val provider = if (cloudSession != null) "FIREBASE" else "EMAIL"

        val existing = accountDao.getByEmail(cleanEmail)
        if (existing == null) {
            val salt = AuthSecurityHelper.generateSalt()
            val hash = AuthSecurityHelper.hashPassword(password, salt)
            accountDao.upsert(
                UserAccountEntity(
                    email = cleanEmail,
                    displayName = cleanName,
                    passwordHash = hash,
                    salt = salt,
                    provider = provider,
                )
            )
        }
        prefs.setActiveAccount(cleanEmail, cleanName, provider)
        if (cloudSession != null) {
            prefs.setFirebaseSession(cloudSession.uid, cloudSession.idToken, cloudSession.refreshToken)
            runCatching { syncWithFirestoreCloud() }
        }
        return AuthResult.Success(
            UserAccountEntity(cleanEmail, cleanName, "", "", provider = provider)
        )
    }

    suspend fun signInEmailAccount(email: String, password: String): AuthResult {
        val cleanEmail = email.trim().lowercase()
        if (!AuthSecurityHelper.isValidEmail(cleanEmail)) {
            return AuthResult.Error("Please enter a valid email address.")
        }

        // Try live Firebase Auth first when online!
        val cloudRes = com.strawbie.study.service.FirebaseCloudService.signInEmail(cleanEmail, password)
        val cloudSession = cloudRes.getOrNull()
        if (cloudSession != null) {
            val salt = AuthSecurityHelper.generateSalt()
            val hash = AuthSecurityHelper.hashPassword(password, salt)
            val acct = UserAccountEntity(
                email = cleanEmail,
                displayName = cloudSession.displayName.ifBlank { cleanEmail.substringBefore("@") },
                passwordHash = hash,
                salt = salt,
                provider = "FIREBASE",
            )
            accountDao.upsert(acct)
            prefs.setActiveAccount(acct.email, acct.displayName, "FIREBASE")
            prefs.setFirebaseSession(cloudSession.uid, cloudSession.idToken, cloudSession.refreshToken)
            runCatching { syncWithFirestoreCloud() }
            return AuthResult.Success(acct)
        }

        // Offline fallback using local salted SHA-256 credentials
        val account = accountDao.getByEmail(cleanEmail)
            ?: return AuthResult.Error("Sign-in failed (offline or invalid account). Try Sign Up first.")
        val candidateHash = AuthSecurityHelper.hashPassword(password, account.salt)
        if (candidateHash != account.passwordHash) {
            return AuthResult.Error("Incorrect password.")
        }
        prefs.setActiveAccount(account.email, account.displayName, account.provider)
        return AuthResult.Success(account)
    }

    suspend fun syncWithFirestoreCloud(): com.strawbie.study.service.CloudSyncResult {
        val p = prefs.prefsFlow.first()
        if (p.firebaseUid.isBlank() || p.firebaseRefreshToken.isBlank()) {
            return com.strawbie.study.service.CloudSyncResult(
                success = false,
                message = "Sign in with Email to enable Firestore cloud sync",
            )
        }
        var token = p.firebaseIdToken
        // Refresh ID token cleanly if available
        com.strawbie.study.service.FirebaseCloudService.refreshIdToken(p.firebaseRefreshToken)
            .getOrNull()
            ?.let { (newId, newRefresh) ->
                token = newId
                prefs.setFirebaseSession(p.firebaseUid, newId, newRefresh)
            }
        val res = com.strawbie.study.service.FirebaseCloudService.syncUserWorkspace(
            uid = p.firebaseUid,
            idToken = token,
            displayName = p.displayName,
            email = p.activeUserEmail,
            selectedSceneId = p.selectedSceneId,
            sparksBalance = p.strawberryBalance,
            bestStreak = p.bestStreak,
            ownerEmail = p.activeUserEmail,
            taskDao = taskDao,
            recentSessions = focusDao.getAllSessions(),
        )
        if (res.success) {
            prefs.setCloudLastSyncAt(System.currentTimeMillis())
        }
        return res
    }

    suspend fun continueAsGuest(displayName: String) {
        prefs.setActiveAccount("guest", displayName.ifBlank { "Builder" }, "GUEST")
    }

    suspend fun signOut() {
        prefs.signOutToLogin()
    }

    suspend fun exportSpreadsheetCsv(context: Context): File {
        val p = prefs.prefsFlow.first()
        return SpreadsheetExportHelper.exportStudyLogCsv(
            context = context,
            ownerEmail = p.activeUserEmail,
            tasks = taskDao.getAllTasks(),
            sessions = focusDao.getAllSessions(),
            economyDays = economyDao.getAllDays(),
        )
    }

    // ---------------- Tasks + Todoist Two-Way Sync ----------------

    suspend fun addTask(
        title: String,
        emoji: String,
        reminderMinutesOfDay: Int? = null,
    ): TaskEntity {
        val p = prefs.prefsFlow.first()
        val cleanTitle = title.trim()
        var todoistId: String? = null
        if (p.todoistApiToken.isNotBlank()) {
            try {
                todoistId = TodoistSyncService.createTask(p.todoistApiToken, cleanTitle)
            } catch (_: Exception) {
                // Works offline seamlessly; next Sync pushes it automatically.
            }
        }
        val task = TaskEntity(
            title = cleanTitle,
            emoji = emoji.ifBlank { "◈" },
            dayKey = DayKeyHelper.currentDayKey(),
            reminderMinutesOfDay = reminderMinutesOfDay,
            todoistId = todoistId,
            ownerEmail = p.activeUserEmail,
        )
        val id = taskDao.upsert(task)
        return task.copy(id = id)
    }

    suspend fun deleteTask(task: TaskEntity) {
        taskDao.delete(task)
        val token = prefs.prefsFlow.first().todoistApiToken
        if (token.isNotBlank() && !task.todoistId.isNullOrBlank()) {
            try {
                TodoistSyncService.deleteTask(token, task.todoistId)
            } catch (_: Exception) {
            }
        }
    }

    suspend fun restoreTask(task: TaskEntity) {
        taskDao.upsert(task)
    }

    suspend fun toggleTaskCompleted(task: TaskEntity): CompletionFeedback {
        val nowCompleted = !task.isCompleted
        val shouldGrantReward = nowCompleted && !task.rewardGranted
        val updated = task.copy(
            isCompleted = nowCompleted,
            completedAt = if (nowCompleted) System.currentTimeMillis() else null,
            rewardGranted = task.rewardGranted || shouldGrantReward,
        )
        taskDao.update(updated)

        val token = prefs.prefsFlow.first().todoistApiToken
        if (token.isNotBlank() && !task.todoistId.isNullOrBlank()) {
            try {
                TodoistSyncService.setTaskCompleted(token, task.todoistId, nowCompleted)
            } catch (_: Exception) {
            }
        }

        if (!shouldGrantReward) {
            return CompletionFeedback(
                strawberriesAdded = 0,
                capReached = false,
                streakBonusAdded = 0,
                unlockedMilestone = null,
            )
        }
        return awardDailyActivity(isTask = true, focusMinutesAdded = 0)
    }

    suspend fun syncWithTodoist(): TodoistSyncResult {
        val p = prefs.prefsFlow.first()
        val result = TodoistSyncService.syncTwoWay(
            token = p.todoistApiToken,
            taskDao = taskDao,
            ownerEmail = p.activeUserEmail,
        )
        if (result.success) {
            prefs.setTodoistLastSyncAt(System.currentTimeMillis())
        }
        return result
    }

    // ---------------- Local Music Library & YouTube Queue ----------------

    suspend fun addLocalTrack(title: String, artist: String, uriString: String, durationMs: Long): LocalAudioTrackEntity {
        val existing = localAudioDao.findByUri(uriString)
        if (existing != null) return existing
        val item = LocalAudioTrackEntity(
            title = title.ifBlank { "My Song" },
            artist = artist.ifBlank { "My Library" },
            uriString = uriString,
            durationMs = durationMs,
        )
        val id = localAudioDao.insert(item)
        return item.copy(id = id)
    }

    suspend fun deleteLocalTrack(track: LocalAudioTrackEntity) {
        localAudioDao.delete(track)
    }

    suspend fun addYouTubeItem(title: String, url: String, videoId: String?, playlistId: String?): YouTubeQueueItemEntity {
        val item = YouTubeQueueItemEntity(
            title = title.ifBlank {
                if (playlistId != null) "YouTube Playlist" else "YouTube Track"
            },
            url = url.trim(),
            videoId = videoId,
            playlistId = playlistId,
        )
        val id = youTubeDao.insert(item)
        return item.copy(id = id)
    }

    suspend fun deleteYouTubeItem(item: YouTubeQueueItemEntity) {
        youTubeDao.delete(item)
    }

    // ---------------- Focus Sessions, Sparks Economy & Streaks ----------------

    suspend fun recordFocusSession(
        mode: String,
        targetMinutes: Int,
        completedSeconds: Long,
        finishedCleanly: Boolean,
        startedAt: Long,
    ): CompletionFeedback {
        val qualifiesForReward = finishedCleanly || completedSeconds >= 60L
        val session = FocusSessionEntity(
            dayKey = DayKeyHelper.currentDayKey(),
            mode = mode,
            targetMinutes = targetMinutes,
            completedSeconds = completedSeconds,
            finishedCleanly = finishedCleanly,
            startedAt = startedAt,
            endedAt = System.currentTimeMillis(),
            rewardGranted = qualifiesForReward,
        )
        focusDao.insert(session)

        if (!qualifiesForReward) {
            return CompletionFeedback(0, false, 0, null)
        }
        val minutes = (completedSeconds / 60L).toInt().coerceAtLeast(1)
        return awardDailyActivity(isTask = false, focusMinutesAdded = minutes)
    }

    private suspend fun awardDailyActivity(
        isTask: Boolean,
        focusMinutesAdded: Int,
    ): CompletionFeedback {
        val today = DayKeyHelper.currentDayKey()
        val existing = economyDao.getDay(today) ?: DailyEconomyEntity(dayKey = today)

        val remainingCap = (DAILY_STRAWBERRY_CAP - existing.strawberriesEarned).coerceAtLeast(0)
        val activityReward = if (remainingCap > 0) 1 else 0
        val capReached = activityReward == 0

        val afterActivityEarned = existing.strawberriesEarned + activityReward
        var streakBonus = 0
        var streakBonusGranted = existing.streakBonusGranted

        if (!streakBonusGranted) {
            streakBonusGranted = true
            val capLeftForStreak = (DAILY_STRAWBERRY_CAP - afterActivityEarned).coerceAtLeast(0)
            if (capLeftForStreak > 0) {
                streakBonus = 1
            }
        }

        val newEntry = existing.copy(
            strawberriesEarned = afterActivityEarned + streakBonus,
            tasksCompleted = existing.tasksCompleted + if (isTask) 1 else 0,
            focusSessionsCompleted = existing.focusSessionsCompleted + if (isTask) 0 else 1,
            focusMinutes = existing.focusMinutes + focusMinutesAdded,
            streakBonusGranted = streakBonusGranted,
        )
        economyDao.upsert(newEntry)

        val totalAddedNow = activityReward + streakBonus
        if (totalAddedNow > 0) {
            prefs.addStrawberries(totalAddedNow)
        }

        val allDays = economyDao.getAllDays()
        val currentPrefs = prefs.prefsFlow.first()
        val summary = computeStreakSummary(allDays, currentPrefs.bestStreak)
        prefs.updateBestStreak(summary.currentStreak)

        val unlocked = checkAndUnlockMilestones(summary.currentStreak)

        return CompletionFeedback(activityReward, capReached, streakBonus, unlocked)
    }

    private suspend fun checkAndUnlockMilestones(currentStreak: Int): MilestoneBadgeEntity? {
        var newestUnlocked: MilestoneBadgeEntity? = null
        for (targetDays in listOf(7, 30, 100, 365)) {
            if (currentStreak >= targetDays) {
                val badge = badgeDao.getByDays(targetDays)
                if (badge != null && badge.unlockedAt == null) {
                    val unlocked = badge.copy(unlockedAt = System.currentTimeMillis())
                    badgeDao.update(unlocked)
                    prefs.addStrawberries(badge.bonusStrawberries)
                    newestUnlocked = unlocked
                }
            }
        }
        return newestUnlocked
    }

    suspend fun markMilestoneCelebrated(days: Int) {
        val badge = badgeDao.getByDays(days) ?: return
        if (!badge.celebrated) badgeDao.update(badge.copy(celebrated = true))
    }

    suspend fun purchaseShopItem(itemId: String): PurchaseResult {
        val item = shopDao.getById(itemId) ?: return PurchaseResult.NotFound
        if (item.isOwned) return PurchaseResult.AlreadyOwned

        val currentPrefs = prefs.prefsFlow.first()
        if (currentPrefs.strawberryBalance < item.costStrawberries) {
            return PurchaseResult.InsufficientStrawberries(item.costStrawberries, currentPrefs.strawberryBalance)
        }
        if (!prefs.spendStrawberries(item.costStrawberries)) {
            return PurchaseResult.InsufficientStrawberries(item.costStrawberries, currentPrefs.strawberryBalance)
        }

        val autoEquip = item.category == "DESK" || item.category == "CHARM"
        val updated = item.copy(isOwned = true, isEquipped = autoEquip)
        shopDao.update(updated)

        if (item.category == "SONG" && item.linkedTrackId != null) {
            radioDao.unlockTrack(item.linkedTrackId)
        }
        if (item.category == "ROOM" && item.linkedRoomTheme != null) {
            shopDao.unequipOtherRooms(item.id)
            shopDao.update(updated.copy(isEquipped = true))
            prefs.setActiveRoomTheme(item.linkedRoomTheme)
        }
        return PurchaseResult.Success(updated)
    }

    suspend fun toggleEquipItem(item: ShopItemEntity) {
        if (!item.isOwned) return
        if (item.category == "ROOM" && item.linkedRoomTheme != null) {
            shopDao.unequipOtherRooms(item.id)
            shopDao.update(item.copy(isEquipped = true))
            prefs.setActiveRoomTheme(item.linkedRoomTheme)
        } else if (item.category == "DESK" || item.category == "CHARM") {
            shopDao.update(item.copy(isEquipped = !item.isEquipped))
        }
    }

    suspend fun pickNextTrack(currentTrackId: String?): RadioTrackEntity? {
        val unlocked = radioDao.getUnlocked()
        if (unlocked.isEmpty()) return null

        var candidates = unlocked.filter { !it.playedInCycle && it.id != currentTrackId }
        if (candidates.isEmpty()) {
            radioDao.resetShuffleCycle()
            candidates = unlocked.filter { it.id != currentTrackId }.ifEmpty { unlocked }
        }

        val weighted = candidates.map { track ->
            track to (3 + track.likes * 2 - track.skips).coerceIn(1, 12)
        }
        val totalWeight = weighted.sumOf { it.second }
        var roll = Random.nextInt(totalWeight)
        var picked = weighted.first().first
        for ((track, w) in weighted) {
            roll -= w
            if (roll < 0) {
                picked = track
                break
            }
        }
        radioDao.update(picked.copy(playedInCycle = true, lastPlayedAt = System.currentTimeMillis()))
        prefs.setLastRadioTrackId(picked.id)
        return picked
    }

    suspend fun markTrackPlayed(trackId: String) {
        val track = radioDao.getById(trackId) ?: return
        radioDao.update(track.copy(playedInCycle = true, lastPlayedAt = System.currentTimeMillis()))
        prefs.setLastRadioTrackId(trackId)
    }

    suspend fun toggleLikeTrack(trackId: String): RadioTrackEntity? {
        val track = radioDao.getById(trackId) ?: return null
        val updated = track.copy(likes = track.likes + 1)
        radioDao.update(updated)
        return updated
    }

    suspend fun recordSkipTrack(trackId: String) {
        val track = radioDao.getById(trackId) ?: return
        radioDao.update(track.copy(skips = track.skips + 1))
    }

    suspend fun resetSmartShuffle() {
        radioDao.resetShuffleCycle()
    }

    private fun computeStreakSummary(
        allDays: List<DailyEconomyEntity>,
        storedBest: Int,
    ): StreakSummary {
        val byKey = allDays.associateBy { it.dayKey }
        val today = DayKeyHelper.currentStudyDate()
        val todayKey = DayKeyHelper.dayKeyFromDate(today)

        fun isQualified(key: String): Boolean {
            val e = byKey[key] ?: return false
            return e.tasksCompleted > 0 || e.focusSessionsCompleted > 0
        }

        val qualifiedToday = isQualified(todayKey)
        var cursor = if (qualifiedToday) today else today.minusDays(1)
        var currentStreak = 0
        while (isQualified(DayKeyHelper.dayKeyFromDate(cursor))) {
            currentStreak++
            cursor = cursor.minusDays(1)
        }

        val weekDays = DayKeyHelper.lastSevenDays(today).map { date ->
            val key = DayKeyHelper.dayKeyFromDate(date)
            val entry = byKey[key]
            WeekDayActivity(
                dayKey = key,
                label = DayKeyHelper.shortWeekday(date),
                qualified = isQualified(key),
                isToday = date == today,
                tasksDone = entry?.tasksCompleted ?: 0,
                focusMinutes = entry?.focusMinutes ?: 0,
            )
        }

        val bestStreak = maxOf(storedBest, currentStreak)
        val nextMilestone = listOf(7, 30, 100, 365).firstOrNull { it > currentStreak } ?: 365

        return StreakSummary(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            qualifiedToday = qualifiedToday,
            weekActivity = weekDays,
            nextMilestoneDays = nextMilestone,
        )
    }
}
