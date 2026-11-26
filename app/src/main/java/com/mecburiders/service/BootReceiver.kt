package com.mecburiders.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mecburiders.MecburiDersApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val pendingResult = goAsync()
        val app = context.applicationContext as MecburiDersApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val activeSessions = app.container.database.sessionDao().getAllActiveSessions()
                app.container.alarmScheduler.scheduleAllActiveSessions(activeSessions)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
