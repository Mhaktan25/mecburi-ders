package com.mecburiders.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.mecburiders.MecburiDersApp
import com.mecburiders.ui.penalty.AppLockOverlayActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AppMonitorAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastTriggerPackage: String? = null
    private var lastTriggerTime: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = application as? MecburiDersApp ?: return
        serviceScope.launch {
            app.container.penaltyExecutor.refreshLockCache()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val lockedEntry = LockedAppsCache.getActiveLock(pkg) ?: return
        val now = System.currentTimeMillis()
        if (pkg == lastTriggerPackage && now - lastTriggerTime < 800L) return

        lastTriggerPackage = pkg
        lastTriggerTime = now

        val intent = Intent(this, AppLockOverlayActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AppLockOverlayActivity.EXTRA_APP_NAME, lockedEntry.appName)
            putExtra(AppLockOverlayActivity.EXTRA_LOCKED_UNTIL, lockedEntry.lockedUntilMillis)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
