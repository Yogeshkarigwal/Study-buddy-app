package com.strawbie.study.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        FocusSessionEntity::class,
        RadioTrackEntity::class,
        ShopItemEntity::class,
        DailyEconomyEntity::class,
        MilestoneBadgeEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class StrawbieDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun radioTrackDao(): RadioTrackDao
    abstract fun shopItemDao(): ShopItemDao
    abstract fun dailyEconomyDao(): DailyEconomyDao
    abstract fun milestoneBadgeDao(): MilestoneBadgeDao

    companion object {
        @Volatile
        private var INSTANCE: StrawbieDatabase? = null

        fun getInstance(context: Context): StrawbieDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StrawbieDatabase::class.java,
                    "strawbie_local.db",
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
