package com.mecburiders.service

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.mecburiders.MecburiDersApp
import com.mecburiders.data.local.entity.SessionLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val sessionId = intent?.getLongExtra(EXTRA_SESSION_ID, -1L) ?: -1L
        val topicName = intent?.getStringExtra(EXTRA_TOPIC_NAME) ?: "Çalışma Oturumu"
        val durationMinutes = intent?.getIntExtra(EXTRA_DURATION_MIN, 25) ?: 25
        val scheduledAtMillis = intent?.getLongExtra(EXTRA_SCHEDULED_AT, System.currentTimeMillis())
            ?: System.currentTimeMillis()

        val app = application as MecburiDersApp
        val startedAtMillis = System.currentTimeMillis()

        timerJob?.cancel()
        timerJob = serviceScope.launch {
            val settings = app.container.settingsDataStore.getCurrentSettings()
            val totalSeconds = (durationMinutes * 60).coerceAtLeast(10)
            val leaveTolerance = settings.leaveAppToleranceSeconds

            FocusStateHolder.markAlarmSessionStarted(sessionId, scheduledAtMillis)
            app.container.alarmScheduler.cancelNoShowDeadline(sessionId)
            NotificationHelper.cancelAlarmNotification(this@FocusForegroundService)

            FocusStateHolder.startFocus(
                sessionId = sessionId,
                topicName = topicName,
                totalSeconds = totalSeconds,
                leaveToleranceSeconds = leaveTolerance
            )

            val initialNotif = NotificationHelper.buildFocusNotification(
                context = this@FocusForegroundService,
                topicName = topicName,
                remainingText = formatSeconds(totalSeconds),
                leftSeconds = 0,
                leaveTolerance = leaveTolerance
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NotificationHelper.NOTIF_ID_FOCUS,
                    initialNotif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NotificationHelper.NOTIF_ID_FOCUS, initialNotif)
            }

            var remaining = totalSeconds
            var leftSeconds = 0
            val notifManager = getSystemService(NotificationManager::class.java)

            while (isActive && remaining > 0) {
                delay(1000L)
                val inForeground = FocusStateHolder.state.value.isAppInForeground
                if (inForeground) {
                    remaining -= 1
                } else {
                    leftSeconds += 1
                    val leftRemaining = (leaveTolerance - leftSeconds).coerceAtLeast(0)
                    NotificationHelper.showLeaveWarning(this@FocusForegroundService, leftRemaining)

                    if (leftSeconds >= leaveTolerance) {
                        NotificationHelper.cancelLeaveWarning(this@FocusForegroundService)
                        val failStreak = app.container.settingsDataStore.recordSessionFailure()
                        app.container.database.sessionLogDao().insertLog(
                            SessionLogEntity(
                                sessionId = sessionId,
                                topicName = topicName,
                                scheduledAtMillis = scheduledAtMillis,
                                startedAtMillis = startedAtMillis,
                                endedAtMillis = System.currentTimeMillis(),
                                status = "FAILED_LEFT_APP",
                                leftAppSeconds = leftSeconds,
                                failureStreakAtTime = failStreak,
                                appliedPenaltiesSummary = "Aşama 4'te ceza motoru bağlanacak"
                            )
                        )
                        val msg = "Uygulamadan ayrılma süresi ($leaveTolerance sn) aşıldı. Oturum BAŞARISIZ sayıldı."
                        FocusStateHolder.finishFailedLeftApp(msg)
                        NotificationHelper.showSessionResultNotification(
                            this@FocusForegroundService,
                            "OTURUM BAŞARISIZ!",
                            msg
                        )
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        return@launch
                    }
                }

                FocusStateHolder.tick(remaining, leftSeconds)
                notifManager?.notify(
                    NotificationHelper.NOTIF_ID_FOCUS,
                    NotificationHelper.buildFocusNotification(
                        context = this@FocusForegroundService,
                        topicName = topicName,
                        remainingText = formatSeconds(remaining),
                        leftSeconds = leftSeconds,
                        leaveTolerance = leaveTolerance
                    )
                )
            }

            // Süre başarıyla tamamlandı (Aşama 3'te buradan doğrulama sınavına geçilecek)
            if (isActive && remaining <= 0) {
                NotificationHelper.cancelLeaveWarning(this@FocusForegroundService)
                app.container.settingsDataStore.recordSessionSuccess()
                app.container.database.sessionLogDao().insertLog(
                    SessionLogEntity(
                        sessionId = sessionId,
                        topicName = topicName,
                        scheduledAtMillis = scheduledAtMillis,
                        startedAtMillis = startedAtMillis,
                        endedAtMillis = System.currentTimeMillis(),
                        status = "PASSED",
                        leftAppSeconds = leftSeconds
                    )
                )
                val msg = "'$topicName' odak süresi tamamlandı! (Aşama 3'te burada yapay zeka doğrulama sınavı başlayacak.)"
                FocusStateHolder.finishSuccess(msg)
                NotificationHelper.showSessionResultNotification(
                    this@FocusForegroundService,
                    "Odak Süresi Tamamlandı",
                    msg
                )
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        timerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun formatSeconds(total: Int): String {
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val seconds = total % 60
        return if (hours > 0) {
            "%02d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }

    companion object {
        const val ACTION_START = "com.mecburiders.ACTION_START_FOCUS"
        const val ACTION_STOP = "com.mecburiders.ACTION_STOP_FOCUS"
        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_TOPIC_NAME = "extra_topic_name"
        const val EXTRA_DURATION_MIN = "extra_duration_min"
        const val EXTRA_SCHEDULED_AT = "extra_scheduled_at"

        fun start(
            context: Context,
            sessionId: Long,
            topicName: String,
            durationMinutes: Int,
            scheduledAtMillis: Long = System.currentTimeMillis()
        ) {
            val intent = Intent(context, FocusForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SESSION_ID, sessionId)
                putExtra(EXTRA_TOPIC_NAME, topicName)
                putExtra(EXTRA_DURATION_MIN, durationMinutes)
                putExtra(EXTRA_SCHEDULED_AT, scheduledAtMillis)
            }
            context.startForegroundService(intent)
        }
    }
}
