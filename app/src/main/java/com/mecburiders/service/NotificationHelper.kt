package com.mecburiders.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import com.mecburiders.MainActivity
import com.mecburiders.ui.focus.SessionAlarmActivity

object NotificationHelper {
    const val CHANNEL_ALARM = "mecburi_alarm_channel"
    const val CHANNEL_FOCUS = "mecburi_focus_channel"
    const val CHANNEL_ALERTS = "mecburi_alerts_channel"

    const val NOTIF_ID_ALARM = 1001
    const val NOTIF_ID_FOCUS = 1002
    const val NOTIF_ID_LEAVE_WARNING = 1003
    const val NOTIF_ID_RESULT = 1004

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM,
            "Oturum Başlangıç Alarmı",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Planlanan çalışma saati geldiğinde tam ekran alarm gösterir."
            setSound(
                alarmSound,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 300, 500)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val focusChannel = NotificationChannel(
            CHANNEL_FOCUS,
            "Aktif Odak Sayacı",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Çalışma oturumu sırasında geri sayımı gösterir."
            setShowBadge(false)
        }

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Uyarı ve Sonuç Bildirimleri",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Uygulamadan çıkış uyarısı ve oturum bildirimleri."
            enableVibration(true)
        }

        manager.createNotificationChannel(alarmChannel)
        manager.createNotificationChannel(focusChannel)
        manager.createNotificationChannel(alertsChannel)
    }

    fun showSessionStartAlarmNotification(
        context: Context,
        sessionId: Long,
        topicName: String,
        durationMinutes: Int,
        scheduledAtMillis: Long,
        deadlineMillis: Long
    ) {
        val fullScreenIntent = Intent(context, SessionAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(SessionAlarmActivity.EXTRA_SESSION_ID, sessionId)
            putExtra(SessionAlarmActivity.EXTRA_TOPIC_NAME, topicName)
            putExtra(SessionAlarmActivity.EXTRA_DURATION_MIN, durationMinutes)
            putExtra(SessionAlarmActivity.EXTRA_SCHEDULED_AT, scheduledAtMillis)
            putExtra(SessionAlarmActivity.EXTRA_DEADLINE_MILLIS, deadlineMillis)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            sessionId.toInt() * 10 + 5,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("MECBURİ DERS BAŞLIYOR")
            .setContentText("$topicName ($durationMinutes dk) — Başlatmak için dokun")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .build()

        context.getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID_ALARM, notification)
    }

    fun cancelAlarmNotification(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID_ALARM)
    }

    fun buildFocusNotification(
        context: Context,
        topicName: String,
        remainingText: String,
        leftSeconds: Int,
        leaveTolerance: Int
    ): Notification {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_FOCUS, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subText = if (leftSeconds > 0) {
            "Kalan: $remainingText • Ayrılma: ${leftSeconds}/${leaveTolerance} sn"
        } else {
            "Kalan süre: $remainingText"
        }

        return NotificationCompat.Builder(context, CHANNEL_FOCUS)
            .setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setContentTitle("Odak Aktif: $topicName")
            .setContentText(subText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    fun showLeaveWarning(context: Context, remainingToleranceSec: Int) {
        val returnIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_FOCUS, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2002,
            returnIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setContentTitle("UYGULAMADAN ÇIKTIN!")
            .setContentText("Hemen geri dön! $remainingToleranceSec sn içinde oturum başarısız sayılacak.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()

        context.getSystemService(NotificationManager::class.java)
            ?.notify(NOTIF_ID_LEAVE_WARNING, notification)
    }

    fun cancelLeaveWarning(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID_LEAVE_WARNING)
    }

    fun showSessionResultNotification(context: Context, title: String, message: String, openFocus: Boolean = false) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_FOCUS, openFocus)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2003,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        context.getSystemService(NotificationManager::class.java)
            ?.notify(NOTIF_ID_RESULT, notification)
    }
}
