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
    ],
    version = 2,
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

    companion object {
        @Volatile
        private var INSTANCE: StrawbieDatabase? = null

        /** Preserves all existing tasks, streaks, focus history, and shop items on Update! */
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

        fun getInstance(context: Context): StrawbieDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StrawbieDatabase::class.java,
                    "strawbie_local.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
