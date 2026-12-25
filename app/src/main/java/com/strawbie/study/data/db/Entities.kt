package com.strawbie.study.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val emoji: String = "⚡",
    val isCompleted: Boolean = false,
    val dayKey: String,
    val reminderMinutesOfDay: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val rewardGranted: Boolean = false,
    val todoistId: String? = null,
    val ownerEmail: String = "guest",
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayKey: String,
    /** "POMODORO" or "OPEN" */
    val mode: String,
    val targetMinutes: Int,
    val completedSeconds: Long,
    val finishedCleanly: Boolean,
    val startedAt: Long,
    val endedAt: Long,
    val rewardGranted: Boolean,
)

@Entity(tableName = "radio_tracks")
data class RadioTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val mood: String,
    val bpm: Int,
    val rawResName: String,
    val durationSec: Int,
    val isUnlocked: Boolean,
    val likes: Int = 0,
    val skips: Int = 0,
    val playedInCycle: Boolean = false,
    val lastPlayedAt: Long = 0L,
)

@Entity(tableName = "local_audio_tracks")
data class LocalAudioTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String = "Local Library",
    val uriString: String,
    val durationMs: Long = 0L,
    val likes: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "youtube_queue")
data class YouTubeQueueItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val videoId: String? = null,
    val playlistId: String? = null,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
    @PrimaryKey val email: String,
    val displayName: String,
    val passwordHash: String,
    val salt: String,
    /** "EMAIL" or "GOOGLE" */
    val provider: String = "EMAIL",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "shop_items")
data class ShopItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** "DESK", "CHARM", "SONG", "ROOM" */
    val category: String,
    val description: String,
    val flavorText: String,
    val iconEmoji: String,
    val costStrawberries: Int,
    /** "COZY", "SWEET", "RARE", "DREAMY" */
    val rarity: String,
    val isFeatured: Boolean = false,
    val isOwned: Boolean = false,
    val isEquipped: Boolean = false,
    /** Normalized anchor (0..1) inside the 16:9 landscape room inspector */
    val anchorX: Float = 0.5f,
    val anchorY: Float = 0.5f,
    val linkedTrackId: String? = null,
    val linkedRoomTheme: String? = null,
)

@Entity(tableName = "daily_economy")
data class DailyEconomyEntity(
    @PrimaryKey val dayKey: String,
    val strawberriesEarned: Int = 0,
    val tasksCompleted: Int = 0,
    val focusSessionsCompleted: Int = 0,
    val focusMinutes: Int = 0,
    val streakBonusGranted: Boolean = false,
)

@Entity(tableName = "milestone_badges")
data class MilestoneBadgeEntity(
    @PrimaryKey val milestoneDays: Int,
    val title: String,
    val subtitle: String,
    val bonusStrawberries: Int,
    val iconEmoji: String,
    val unlockedAt: Long? = null,
    val celebrated: Boolean = false,
)

@Entity(tableName = "memory_notes")
data class MemoryNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val category: String = "Study",
    val ownerEmail: String = "guest",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** "USER" or "ASSISTANT" */
    val role: String,
    val text: String,
    /** Optional attachment metadata label (e.g., "Photo attached" or "circuit.pdf") */
    val attachmentLabel: String? = null,
    /** Optional tool action badge (e.g., "Started 25m timer") */
    val toolActionLabel: String? = null,
    val ownerEmail: String = "guest",
    val createdAt: Long = System.currentTimeMillis(),
)
