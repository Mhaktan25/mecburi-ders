package com.mecburiders.domain

import com.mecburiders.data.local.AppSettings
import com.mecburiders.data.local.entity.StudySessionEntity

enum class FailureReason {
    NO_SHOW,
    LEFT_APP,
    QUIZ_FAILED
}

enum class PenaltyTier {
    NONE,
    LIGHT,
    HEAVY
}

data class PenaltyDecision(
    val tier: PenaltyTier,
    val shouldLockApps: Boolean,
    val lockDurationMinutes: Int,
    val shouldSendShameSmsStage5: Boolean,
    val escalationMultiplier: Int,
    val summaryText: String
)

object PenaltyEngine {

    fun evaluate(
        reason: FailureReason,
        scorePercent: Int?,
        session: StudySessionEntity?,
        settings: AppSettings,
        consecutiveFailures: Int
    ): PenaltyDecision {
        val lightThreshold = session?.lightThresholdOverride ?: settings.defaultLightThreshold
        val heavyThreshold = session?.heavyThresholdOverride ?: settings.defaultHeavyThreshold

        // 1. Kademeli ceza belirleme
        val baseTier = when (reason) {
            FailureReason.NO_SHOW -> PenaltyTier.HEAVY
            FailureReason.LEFT_APP -> PenaltyTier.HEAVY
            FailureReason.QUIZ_FAILED -> {
                val score = scorePercent ?: 0
                when {
                    score >= lightThreshold -> PenaltyTier.NONE
                    score < heavyThreshold -> PenaltyTier.HEAVY
                    else -> PenaltyTier.LIGHT
                }
            }
        }

        if (baseTier == PenaltyTier.NONE) {
            return PenaltyDecision(
                tier = PenaltyTier.NONE,
                shouldLockApps = false,
                lockDurationMinutes = 0,
                shouldSendShameSmsStage5 = false,
                escalationMultiplier = 1,
                summaryText = "Baraj geçildi, ceza uygulanmadı."
            )
        }

        // 2. Artan ceza mantığı (üst üste başarısızlık sayısına göre)
        val effectiveTier = if (consecutiveFailures >= 3) PenaltyTier.HEAVY else baseTier
        val multiplier = when {
            consecutiveFailures >= 3 -> 3
            consecutiveFailures == 2 -> 2
            effectiveTier == PenaltyTier.HEAVY -> 2
            else -> 1
        }

        val appLockEnabled = session?.enableAppLock ?: true
        val smsEnabled = session?.enableShameSms ?: false
        val lockMinutes = if (appLockEnabled) settings.defaultLockDurationMinutes * multiplier else 0
        val triggerSms = (effectiveTier == PenaltyTier.HEAVY) && smsEnabled

        val parts = mutableListOf<String>()
        if (appLockEnabled) {
            parts.add("Uygulama Kilidi (${formatDuration(lockMinutes)}, ${multiplier}x)")
        }
        if (triggerSms) {
            parts.add("Utandırıcı SMS (Aşama 5'te aktifleşecek)")
        }
        if (parts.isEmpty()) {
            parts.add("Bu oturumda aktif ceza seçilmemiş")
        }

        val tierLabel = if (effectiveTier == PenaltyTier.HEAVY) "Ağır Ceza" else "Hafif Ceza"
        val summary = "$tierLabel • Üst üste $consecutiveFailures. hata: ${parts.joinToString(" + ")}"

        return PenaltyDecision(
            tier = effectiveTier,
            shouldLockApps = appLockEnabled,
            lockDurationMinutes = lockMinutes,
            shouldSendShameSmsStage5 = triggerSms,
            escalationMultiplier = multiplier,
            summaryText = summary
        )
    }

    fun formatDuration(minutes: Int): String {
        return when {
            minutes >= 1440 && minutes % 1440 == 0 -> "${minutes / 1440} gün"
            minutes >= 60 && minutes % 60 == 0 -> "${minutes / 60} saat"
            minutes >= 60 -> "${minutes / 60} sa ${minutes % 60} dk"
            else -> "$minutes dk"
        }
    }
}
