package com.mecburiders

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.PowerManager
import com.mecburiders.data.local.AppDatabase
import com.mecburiders.data.local.SettingsDataStore
import com.mecburiders.data.repository.SessionRepository
import com.mecburiders.service.FocusStateHolder
import com.mecburiders.service.NotificationHelper
import com.mecburiders.service.SessionAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val alarmScheduler: SessionAlarmScheduler by lazy { SessionAlarmScheduler(application) }
    val sessionRepository: SessionRepository by lazy {
        SessionRepository(database.sessionDao(), alarmScheduler)
    }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(application) }
}

class MecburiDersApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var startedActivityCount = 0

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.createChannels(this)

        // Uygulama açıldığında aktif alarmları senkronize et
        appScope.launch {
            val activeSessions = container.database.sessionDao().getAllActiveSessions()
            container.alarmScheduler.scheduleAllActiveSessions(activeSessions)
        }

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                startedActivityCount++
                FocusStateHolder.setAppInForeground(true)
                NotificationHelper.cancelLeaveWarning(this@MecburiDersApp)
            }

            override fun onActivityStopped(activity: Activity) {
                startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
                if (startedActivityCount == 0 && !activity.isChangingConfigurations) {
                    val pm = getSystemService(PowerManager::class.java)
                    val screenIsOn = pm?.isInteractive ?: true
                    // Kullanıcı sadece ekranı kilitlediyse başka uygulamaya geçmiş sayılmaz
                    if (screenIsOn) {
                        FocusStateHolder.setAppInForeground(false)
                    }
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }
}
