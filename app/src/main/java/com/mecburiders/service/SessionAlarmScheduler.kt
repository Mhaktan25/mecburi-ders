package com.mecburiders.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mecburiders.MainActivity
import com.mecburiders.data.local.entity.StudySessionEntity
import java.time.ZoneId

class SessionAlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun scheduleSession(session: StudySessionEntity) {
        if (!session.isActive) {
            cancelSessionAlarms(session.id)
            return
        }
        val nextTime = session.nextOccurrence() ?: return
        val triggerAtMillis = nextTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val intent = Intent(context, SessionAlarmReceiver::class.java).apply {
            action = SessionAlarmReceiver.ACTION_SESSION_START
            putExtra(SessionAlarmReceiver.EXTRA_SESSION_ID, session.id)
            putExtra(SessionAlarmReceiver.EXTRA_SCHEDULED_AT, triggerAtMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            startRequestCode(session.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            session.id.toInt(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canScheduleExact()) {
            val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
            alarmManager?.setAlarmClock(clockInfo, pendingIntent)
        } else {
            alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    fun scheduleNoShowDeadline(
        sessionId: Long,
        scheduledAtMillis: Long,
        deadlineMillis: Long
    ) {
        val intent = Intent(context, SessionAlarmReceiver::class.java).apply {
            action = SessionAlarmReceiver.ACTION_SESSION_NO_SHOW
            putExtra(SessionAlarmReceiver.EXTRA_SESSION_ID, sessionId)
            putExtra(SessionAlarmReceiver.EXTRA_SCHEDULED_AT, scheduledAtMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            noShowRequestCode(sessionId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canScheduleExact()) {
            alarmManager?.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, deadlineMillis, pendingIntent)
        } else {
            alarmManager?.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, deadlineMillis, pendingIntent)
        }
    }

    fun cancelNoShowDeadline(sessionId: Long) {
        val intent = Intent(context, SessionAlarmReceiver::class.java).apply {
            action = SessionAlarmReceiver.ACTION_SESSION_NO_SHOW
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            noShowRequestCode(sessionId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager?.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun cancelSessionAlarms(sessionId: Long) {
        val startIntent = Intent(context, SessionAlarmReceiver::class.java).apply {
            action = SessionAlarmReceiver.ACTION_SESSION_START
        }
        val startPi = PendingIntent.getBroadcast(
            context,
            startRequestCode(sessionId),
            startIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (startPi != null) {
            alarmManager?.cancel(startPi)
            startPi.cancel()
        }
        cancelNoShowDeadline(sessionId)
    }

    fun scheduleAllActiveSessions(sessions: List<StudySessionEntity>) {
        sessions.forEach { scheduleSession(it) }
    }

    private fun canScheduleExact(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    private fun startRequestCode(sessionId: Long): Int = (sessionId.toInt() * 10) + 1
    private fun noShowRequestCode(sessionId: Long): Int = (sessionId.toInt() * 10) + 2
}
