package com.mecburiders.domain

import com.mecburiders.data.local.SettingsDataStore
import com.mecburiders.data.local.dao.LockedAppDao
import com.mecburiders.data.local.entity.StudySessionEntity
import com.mecburiders.service.LockedAppsCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PenaltyExecutor(
    private val lockedAppDao: LockedAppDao,
    private val settingsDataStore: SettingsDataStore
) {

    suspend fun evaluateAndExecute(
        reason: FailureReason,
        scorePercent: Int?,
        session: StudySessionEntity?,
        consecutiveFailures: Int
    ): PenaltyDecision = withContext(Dispatchers.IO) {
        val settings = settingsDataStore.getCurrentSettings()
        val decision = PenaltyEngine.evaluate(
            reason = reason,
            scorePercent = scorePercent,
            session = session,
            settings = settings,
            consecutiveFailures = consecutiveFailures
        )

        if (decision.shouldLockApps && decision.lockDurationMinutes > 0) {
            val untilMillis = System.currentTimeMillis() + (decision.lockDurationMinutes * 60_000L)
            val updatedCount = lockedAppDao.lockAllTargetsUntil(untilMillis)
            refreshLockCache()
            if (updatedCount == 0) {
                return@withContext decision.copy(
                    summaryText = "${decision.summaryText} (Kilitlenecek uygulama henüz seçilmemiş!)"
                )
            }
        }

        decision
    }

    suspend fun refreshLockCache() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val active = lockedAppDao.getCurrentlyLocked(now)
        LockedAppsCache.update(active)
    }
}
