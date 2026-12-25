package com.strawbie.study.data.repository

import com.strawbie.study.data.db.DailyEconomyEntity
import com.strawbie.study.data.db.FocusSessionEntity
import com.strawbie.study.data.db.MilestoneBadgeEntity
import com.strawbie.study.data.db.RadioTrackEntity
import com.strawbie.study.data.db.SeedCatalog
import com.strawbie.study.data.db.ShopItemEntity
import com.strawbie.study.data.db.StrawbieDatabase
import com.strawbie.study.data.db.TaskEntity
import com.strawbie.study.data.prefs.UserPreferencesRepository
import com.strawbie.study.data.prefs.UserPrefs
import com.strawbie.study.util.DayKeyHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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
    private val shopDao = db.shopItemDao()
    private val economyDao = db.dailyEconomyDao()
    private val badgeDao = db.milestoneBadgeDao()

    val userPrefs: Flow<UserPrefs> = prefs.prefsFlow
    val allTracks: Flow<List<RadioTrackEntity>> = radioDao.observeAll()
    val allShopItems: Flow<List<ShopItemEntity>> = shopDao.observeAll()
    val equippedItems: Flow<List<ShopItemEntity>> = shopDao.observeEquipped()
    val milestoneBadges: Flow<List<MilestoneBadgeEntity>> = badgeDao.observeAll()
    val recentSessions: Flow<List<FocusSessionEntity>> = focusDao.observeRecentSessions()
    val totalFocusSeconds: Flow<Long> = focusDao.observeTotalSeconds()
    val totalTasksCompleted: Flow<Int> = taskDao.observeTotalCompleted()

    fun observeTodayTasks(dayKey: String): Flow<List<TaskEntity>> = taskDao.observeTasksForDay(dayKey)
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

    suspend fun addTask(
        title: String,
        emoji: String,
        reminderMinutesOfDay: Int? = null,
    ): TaskEntity {
        val cleanTitle = title.trim()
        val task = TaskEntity(
            title = cleanTitle,
            emoji = emoji.ifBlank { "🍓" },
            dayKey = DayKeyHelper.currentDayKey(),
            reminderMinutesOfDay = reminderMinutesOfDay,
        )
        val id = taskDao.upsert(task)
        return task.copy(id = id)
    }

    suspend fun deleteTask(task: TaskEntity) {
        taskDao.delete(task)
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
            return CompletionFeedback(
                strawberriesAdded = 0,
                capReached = false,
                streakBonusAdded = 0,
                unlockedMilestone = null,
            )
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

        // Award +1 streak strawberry the first time today qualifies (respecting 20/day cap).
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

        // Update best streak & check milestone unlocks (7, 30, 100, 365).
        val allDays = economyDao.getAllDays()
        val currentPrefs = prefs.prefsFlow.first()
        val summary = computeStreakSummary(allDays, currentPrefs.bestStreak)
        prefs.updateBestStreak(summary.currentStreak)

        val unlocked = checkAndUnlockMilestones(summary.currentStreak)

        return CompletionFeedback(
            strawberriesAdded = activityReward,
            capReached = capReached,
            streakBonusAdded = streakBonus,
            unlockedMilestone = unlocked,
        )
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
        if (!badge.celebrated) {
            badgeDao.update(badge.copy(celebrated = true))
        }
    }

    suspend fun purchaseShopItem(itemId: String): PurchaseResult {
        val item = shopDao.getById(itemId) ?: return PurchaseResult.NotFound
        if (item.isOwned) return PurchaseResult.AlreadyOwned

        val currentPrefs = prefs.prefsFlow.first()
        if (currentPrefs.strawberryBalance < item.costStrawberries) {
            return PurchaseResult.InsufficientStrawberries(
                needed = item.costStrawberries,
                have = currentPrefs.strawberryBalance,
            )
        }

        val spent = prefs.spendStrawberries(item.costStrawberries)
        if (!spent) {
            return PurchaseResult.InsufficientStrawberries(
                needed = item.costStrawberries,
                have = currentPrefs.strawberryBalance,
            )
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

    /**
     * Smart Shuffle: Guarantees every unlocked track plays once before repeating,
     * weighted slightly by user like/skip preferences.
     */
    suspend fun pickNextTrack(currentTrackId: String?): RadioTrackEntity? {
        val unlocked = radioDao.getUnlocked()
        if (unlocked.isEmpty()) return null

        var candidates = unlocked.filter { !it.playedInCycle && it.id != currentTrackId }
        if (candidates.isEmpty()) {
            // Every track has been played in this cycle — start a fresh cycle!
            radioDao.resetShuffleCycle()
            candidates = unlocked.filter { it.id != currentTrackId }.ifEmpty { unlocked }
        }

        // Preference weighting: likes boost weight, skips reduce weight (floor = 1).
        val weighted = candidates.map { track ->
            val weight = (3 + track.likes * 2 - track.skips).coerceIn(1, 12)
            track to weight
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
        radioDao.update(
            picked.copy(
                playedInCycle = true,
                lastPlayedAt = System.currentTimeMillis(),
            )
        )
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
        // Walk backward from today (or yesterday if today isn't completed yet).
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
