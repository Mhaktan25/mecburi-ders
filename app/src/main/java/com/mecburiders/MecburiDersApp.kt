package com.mecburiders

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.PowerManager
import com.mecburiders.data.local.AppDatabase
import com.mecburiders.data.local.SecureKeyStorage
import com.mecburiders.data.local.SettingsDataStore
import com.mecburiders.data.remote.GeminiApiClient
import com.mecburiders.data.repository.QuizRepository
import com.mecburiders.data.repository.SessionRepository
import com.mecburiders.domain.PdfPageExtractor
import com.mecburiders.domain.PenaltyExecutor
import com.mecburiders.service.FocusStateHolder
import com.mecburiders.service.NotificationHelper
import com.mecburiders.service.SessionAlarmScheduler
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val alarmScheduler: SessionAlarmScheduler by lazy { SessionAlarmScheduler(application) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(application) }
    val secureKeyStorage: SecureKeyStorage by lazy { SecureKeyStorage(application) }
    val pdfPageExtractor: PdfPageExtractor by lazy { PdfPageExtractor(application) }
    val geminiApiClient: GeminiApiClient by lazy { GeminiApiClient() }
    val penaltyExecutor: PenaltyExecutor by lazy {
        PenaltyExecutor(application, database.lockedAppDao(), database.shameMessageDao(), settingsDataStore)
    }

    val sessionRepository: SessionRepository by lazy {
        SessionRepository(database.sessionDao(), alarmScheduler)
    }

    val quizRepository: QuizRepository by lazy {
        QuizRepository(
            context = application,
            questionDao = database.questionDao(),
            sessionDao = database.sessionDao(),
            sessionLogDao = database.sessionLogDao(),
            settingsDataStore = settingsDataStore,
            secureKeyStorage = secureKeyStorage,
            pdfPageExtractor = pdfPageExtractor,
            geminiApiClient = geminiApiClient,
            penaltyExecutor = penaltyExecutor
        )
    }
}

class MecburiDersApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var startedActivityCount = 0

    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        container = AppContainer(this)
        NotificationHelper.createChannels(this)

        appScope.launch {
            val activeSessions = container.database.sessionDao().getAllActiveSessions()
            container.alarmScheduler.scheduleAllActiveSessions(activeSessions)
            container.penaltyExecutor.refreshLockCache()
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
