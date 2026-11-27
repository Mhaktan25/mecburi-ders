package com.mecburiders.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mecburiders.MecburiDersApp
import com.mecburiders.data.local.entity.SessionLogEntity
import com.mecburiders.domain.FailureReason
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SessionAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
        val scheduledAtMillis = intent.getLongExtra(EXTRA_SCHEDULED_AT, System.currentTimeMillis())
        if (sessionId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as MecburiDersApp
        val container = app.container

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_SESSION_START -> {
                        val session = container.database.sessionDao().getSessionById(sessionId)
                        if (session == null || !session.isActive) return@launch

                        val settings = container.settingsDataStore.getCurrentSettings()
                        val toleranceMillis = settings.startToleranceMinutes * 60_000L
                        val deadlineMillis = System.currentTimeMillis() + toleranceMillis

                        container.alarmScheduler.scheduleNoShowDeadline(
                            sessionId = session.id,
                            scheduledAtMillis = scheduledAtMillis,
                            deadlineMillis = deadlineMillis
                        )

                        if (session.repeatDaysMask != 0) {
                            container.alarmScheduler.scheduleSession(session)
                        }

                        NotificationHelper.showSessionStartAlarmNotification(
                            context = context,
                            sessionId = session.id,
                            topicName = session.topicName,
                            durationMinutes = session.durationMinutes,
                            scheduledAtMillis = scheduledAtMillis,
                            deadlineMillis = deadlineMillis
                        )
                    }

                    ACTION_SESSION_NO_SHOW -> {
                        if (FocusStateHolder.wasAlarmSessionStarted(sessionId, scheduledAtMillis)) {
                            return@launch
                        }
                        val session = container.database.sessionDao().getSessionById(sessionId)
                        val topicName = session?.topicName ?: "Planlanan Oturum"

                        NotificationHelper.cancelAlarmNotification(context)
                        val failureStreak = container.settingsDataStore.recordSessionFailure()
                        val decision = container.penaltyExecutor.evaluateAndExecute(
                            reason = FailureReason.NO_SHOW,
                            scorePercent = null,
                            session = session,
                            consecutiveFailures = failureStreak
                        )

                        container.database.sessionLogDao().insertLog(
                            SessionLogEntity(
                                sessionId = sessionId,
                                topicName = topicName,
                                scheduledAtMillis = scheduledAtMillis,
                                startedAtMillis = null,
                                endedAtMillis = System.currentTimeMillis(),
                                status = "FAILED_NO_SHOW",
                                failureStreakAtTime = failureStreak,
                                appliedPenaltiesSummary = decision.summaryText
                            )
                        )

                        NotificationHelper.showSessionResultNotification(
                            context = context,
                            title = "OTURUM KAÇIRILDI — CEZA UYGULANDI",
                            message = "'$topicName' başlatılmadı. ${decision.summaryText}"
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SESSION_START = "com.mecburiders.ACTION_SESSION_START"
        const val ACTION_SESSION_NO_SHOW = "com.mecburiders.ACTION_SESSION_NO_SHOW"
        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_SCHEDULED_AT = "extra_scheduled_at"
    }
}
