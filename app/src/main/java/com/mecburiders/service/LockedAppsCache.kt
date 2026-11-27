package com.mecburiders.service

import com.mecburiders.data.local.entity.LockedAppEntity
import java.util.concurrent.ConcurrentHashMap

object LockedAppsCache {
    private val locks = ConcurrentHashMap<String, LockedAppEntity>()

    fun update(activeLocks: List<LockedAppEntity>) {
        locks.clear()
        activeLocks.forEach { locks[it.packageName] = it }
    }

    fun getActiveLock(packageName: String): LockedAppEntity? {
        val entry = locks[packageName] ?: return null
        return if (System.currentTimeMillis() < entry.lockedUntilMillis) {
            entry
        } else {
            locks.remove(packageName)
            null
        }
    }

    fun activeLockCount(): Int {
        val now = System.currentTimeMillis()
        return locks.values.count { it.lockedUntilMillis > now }
    }
}
