package com.mecburiders

import android.app.Application
import com.mecburiders.data.local.AppDatabase
import com.mecburiders.data.local.SettingsDataStore
import com.mecburiders.data.repository.SessionRepository

class AppContainer(application: Application) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val sessionRepository: SessionRepository by lazy { SessionRepository(database.sessionDao()) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(application) }
}

class MecburiDersApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
