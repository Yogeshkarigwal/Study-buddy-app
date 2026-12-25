package com.strawbie.study.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE dayKey = :dayKey ORDER BY isCompleted ASC, createdAt DESC")
    fun observeTasksForDay(dayKey: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE dayKey = :dayKey AND (ownerEmail = :ownerEmail OR ownerEmail = 'guest') ORDER BY isCompleted ASC, createdAt DESC")
    fun observeTasksForUserAndDay(dayKey: String, ownerEmail: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY createdAt DESC")
    suspend fun getAllTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE todoistId = :todoistId LIMIT 1")
    suspend fun findByTodoistId(todoistId: String): TaskEntity?

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<TaskEntity>)

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("SELECT COUNT(*) FROM tasks WHERE isCompleted = 1")
    fun observeTotalCompleted(): Flow<Int>

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun countAll(): Int
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY endedAt DESC LIMIT 50")
    fun observeRecentSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY endedAt DESC")
    suspend fun getAllSessions(): List<FocusSessionEntity>

    @Query("SELECT COALESCE(SUM(completedSeconds), 0) FROM focus_sessions WHERE dayKey = :dayKey")
    fun observeSecondsForDay(dayKey: String): Flow<Long>

    @Query("SELECT COALESCE(SUM(completedSeconds), 0) FROM focus_sessions")
    fun observeTotalSeconds(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSessionEntity): Long
}

@Dao
interface RadioTrackDao {
    @Query("SELECT * FROM radio_tracks ORDER BY isUnlocked DESC, id ASC")
    fun observeAll(): Flow<List<RadioTrackEntity>>

    @Query("SELECT * FROM radio_tracks WHERE isUnlocked = 1 ORDER BY id ASC")
    suspend fun getUnlocked(): List<RadioTrackEntity>

    @Query("SELECT * FROM radio_tracks WHERE id = :id")
    suspend fun getById(id: String): RadioTrackEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(tracks: List<RadioTrackEntity>)

    @Update
    suspend fun update(track: RadioTrackEntity)

    @Query("UPDATE radio_tracks SET playedInCycle = 0 WHERE isUnlocked = 1")
    suspend fun resetShuffleCycle()

    @Query("UPDATE radio_tracks SET isUnlocked = 1 WHERE id = :trackId")
    suspend fun unlockTrack(trackId: String)

    @Query("SELECT COUNT(*) FROM radio_tracks")
    suspend fun countAll(): Int
}

@Dao
interface LocalAudioTrackDao {
    @Query("SELECT * FROM local_audio_tracks ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<LocalAudioTrackEntity>>

    @Query("SELECT * FROM local_audio_tracks WHERE id = :id")
    suspend fun getById(id: Long): LocalAudioTrackEntity?

    @Query("SELECT * FROM local_audio_tracks WHERE uriString = :uri LIMIT 1")
    suspend fun findByUri(uri: String): LocalAudioTrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(track: LocalAudioTrackEntity): Long

    @Update
    suspend fun update(track: LocalAudioTrackEntity)

    @Delete
    suspend fun delete(track: LocalAudioTrackEntity)
}

@Dao
interface YouTubeQueueDao {
    @Query("SELECT * FROM youtube_queue ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<YouTubeQueueItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: YouTubeQueueItemEntity): Long

    @Delete
    suspend fun delete(item: YouTubeQueueItemEntity)
}

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM user_accounts WHERE email = :email LIMIT 1")
    suspend fun getByEmail(email: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<UserAccountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: UserAccountEntity)
}

@Dao
interface ShopItemDao {
    @Query("SELECT * FROM shop_items ORDER BY isFeatured DESC, isOwned ASC, costStrawberries ASC")
    fun observeAll(): Flow<List<ShopItemEntity>>

    @Query("SELECT * FROM shop_items WHERE isOwned = 1 AND isEquipped = 1 ORDER BY category ASC, name ASC")
    fun observeEquipped(): Flow<List<ShopItemEntity>>

    @Query("SELECT * FROM shop_items WHERE id = :id")
    suspend fun getById(id: String): ShopItemEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<ShopItemEntity>)

    @Update
    suspend fun update(item: ShopItemEntity)

    @Query("UPDATE shop_items SET isEquipped = 0 WHERE category = 'ROOM' AND id != :selectedId")
    suspend fun unequipOtherRooms(selectedId: String)

    @Query("SELECT COUNT(*) FROM shop_items")
    suspend fun countAll(): Int
}

@Dao
interface DailyEconomyDao {
    @Query("SELECT * FROM daily_economy ORDER BY dayKey ASC")
    fun observeAllDays(): Flow<List<DailyEconomyEntity>>

    @Query("SELECT * FROM daily_economy WHERE dayKey = :dayKey")
    fun observeDay(dayKey: String): Flow<DailyEconomyEntity?>

    @Query("SELECT * FROM daily_economy WHERE dayKey = :dayKey")
    suspend fun getDay(dayKey: String): DailyEconomyEntity?

    @Query("SELECT * FROM daily_economy ORDER BY dayKey ASC")
    suspend fun getAllDays(): List<DailyEconomyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DailyEconomyEntity)
}

@Dao
interface MilestoneBadgeDao {
    @Query("SELECT * FROM milestone_badges ORDER BY milestoneDays ASC")
    fun observeAll(): Flow<List<MilestoneBadgeEntity>>

    @Query("SELECT * FROM milestone_badges WHERE milestoneDays = :days")
    suspend fun getByDays(days: Int): MilestoneBadgeEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(badges: List<MilestoneBadgeEntity>)

    @Update
    suspend fun update(badge: MilestoneBadgeEntity)

    @Query("SELECT COUNT(*) FROM milestone_badges")
    suspend fun countAll(): Int
}

@Dao
interface MemoryNoteDao {
    @Query("SELECT * FROM memory_notes WHERE ownerEmail = :ownerEmail OR ownerEmail = 'guest' ORDER BY createdAt DESC")
    fun observeForUser(ownerEmail: String): Flow<List<MemoryNoteEntity>>

    @Query("SELECT * FROM memory_notes WHERE ownerEmail = :ownerEmail OR ownerEmail = 'guest' ORDER BY createdAt DESC LIMIT 30")
    suspend fun getRecentForUser(ownerEmail: String): List<MemoryNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: MemoryNoteEntity): Long

    @Delete
    suspend fun delete(note: MemoryNoteEntity)

    @Query("DELETE FROM memory_notes WHERE ownerEmail = :ownerEmail OR ownerEmail = 'guest'")
    suspend fun clearAllForUser(ownerEmail: String)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE ownerEmail = :ownerEmail OR ownerEmail = 'guest' ORDER BY createdAt ASC")
    fun observeForUser(ownerEmail: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE ownerEmail = :ownerEmail OR ownerEmail = 'guest' ORDER BY createdAt DESC LIMIT 16")
    suspend fun getRecentForContext(ownerEmail: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE ownerEmail = :ownerEmail OR ownerEmail = 'guest'")
    suspend fun clearForUser(ownerEmail: String)
}
