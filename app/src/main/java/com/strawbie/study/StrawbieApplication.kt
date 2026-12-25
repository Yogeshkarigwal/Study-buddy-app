package com.strawbie.study

import android.app.Application
import com.strawbie.study.data.db.StrawbieDatabase
import com.strawbie.study.data.prefs.UserPreferencesRepository
import com.strawbie.study.data.repository.StrawbieRepository
import com.strawbie.study.service.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class StrawbieApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: StrawbieDatabase by lazy { StrawbieDatabase.getInstance(this) }
    val preferences: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val repository: StrawbieRepository by lazy { StrawbieRepository(database, preferences) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        applicationScope.launch {
            repository.ensureSeeded()
        }
    }
}
