package com.strawbie.study.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        FocusSessionEntity::class,
        RadioTrackEntity::class,
        LocalAudioTrackEntity::class,
        YouTubeQueueItemEntity::class,
        UserAccountEntity::class,
        ShopItemEntity::class,
        DailyEconomyEntity::class,
        MilestoneBadgeEntity::class,
        MemoryNoteEntity::class,
        ChatMessageEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class StrawbieDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun radioTrackDao(): RadioTrackDao
    abstract fun localAudioTrackDao(): LocalAudioTrackDao
    abstract fun youTubeQueueDao(): YouTubeQueueDao
    abstract fun userAccountDao(): UserAccountDao
    abstract fun shopItemDao(): ShopItemDao
    abstract fun dailyEconomyDao(): DailyEconomyDao
    abstract fun milestoneBadgeDao(): MilestoneBadgeDao
    abstract fun memoryNoteDao(): MemoryNoteDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile
        private var INSTANCE: StrawbieDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN todoistId TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN ownerEmail TEXT NOT NULL DEFAULT 'guest'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS local_audio_tracks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        artist TEXT NOT NULL,
                        uriString TEXT NOT NULL,
                        durationMs INTEGER NOT NULL,
                        likes INTEGER NOT NULL,
                        addedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS youtube_queue (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        url TEXT NOT NULL,
                        videoId TEXT,
                        playlistId TEXT,
                        addedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_accounts (
                        email TEXT PRIMARY KEY NOT NULL,
                        displayName TEXT NOT NULL,
                        passwordHash TEXT NOT NULL,
                        salt TEXT NOT NULL,
                        provider TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /** Safe v2 -> v3 migration adding Phase 3 AI Memory Notes and Multimodal Chat History. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS memory_notes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        content TEXT NOT NULL,
                        category TEXT NOT NULL,
                        ownerEmail TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS chat_messages (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        role TEXT NOT NULL,
                        text TEXT NOT NULL,
                        attachmentLabel TEXT,
                        toolActionLabel TEXT,
                        ownerEmail TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): StrawbieDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StrawbieDatabase::class.java,
                    "strawbie_local.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
