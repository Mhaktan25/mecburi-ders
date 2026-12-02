package com.mecburiders.domain

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.mecburiders.data.local.SettingsDataStore
import com.mecburiders.data.local.dao.LockedAppDao
import com.mecburiders.data.local.dao.ShameMessageDao
import com.mecburiders.data.local.entity.StudySessionEntity
import com.mecburiders.service.LockedAppsCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PenaltyExecutor(
    private val context: Context,
    private val lockedAppDao: LockedAppDao,
    private val shameMessageDao: ShameMessageDao,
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

        val extraNotes = mutableListOf<String>()

        if (decision.shouldLockApps && decision.lockDurationMinutes > 0) {
            val untilMillis = System.currentTimeMillis() + (decision.lockDurationMinutes * 60_000L)
            val updatedCount = lockedAppDao.lockAllTargetsUntil(untilMillis)
            refreshLockCache()
            if (updatedCount == 0) {
                extraNotes.add("Kilitlenecek uygulama seçilmemiş")
            }
        }

        if (decision.shouldSendShameSms) {
            val smsOutcome = sendShameSmsInternal(forceTestOnly = false)
            extraNotes.add(smsOutcome)
        }

        if (extraNotes.isEmpty()) {
            decision
        } else {
            decision.copy(summaryText = "${decision.summaryText} (${extraNotes.joinToString("; ")})")
        }
    }

    suspend fun sendTestSmsNow(): String = withContext(Dispatchers.IO) {
        sendShameSmsInternal(forceTestOnly = true)
    }

    private suspend fun sendShameSmsInternal(forceTestOnly: Boolean): String {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) {
            return "SMS gönderilemedi: SMS izni verilmemiş"
        }

        val settings = settingsDataStore.getCurrentSettings()
        val useTest = forceTestOnly || settings.isTestMode
        val targetPhone = if (useTest) settings.shameSmsTestPhone else settings.shameSmsRecipientPhone
        val cleanPhone = targetPhone.filter { it.isDigit() || it == '+' }

        if (cleanPhone.length < 7) {
            return if (useTest) {
                "SMS gönderilemedi: Test telefon numarası tanımlı değil"
            } else {
                "SMS gönderilemedi: Alıcı telefon numarası tanımlı değil"
            }
        }

        val activeTemplates = shameMessageDao.getActiveMessages()
        val chosenText = activeTemplates.randomOrNull()?.messageText?.trim()
        if (chosenText.isNullOrEmpty()) {
            return "SMS gönderilemedi: Aktif utandırıcı mesaj şablonu yok"
        }

        val finalBody = if (useTest) "[MECBURİ DERS TEST] $chosenText" else chosenText

        return try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            } ?: return "SMS gönderilemedi: Bu cihazda SMS servisi bulunmuyor"

            val parts = smsManager.divideMessage(finalBody)
            if (parts.size > 1) {
                smsManager.sendMultipartTextMessage(cleanPhone, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(cleanPhone, null, finalBody, null, null)
            }

            val masked = if (cleanPhone.length >= 4) "...${cleanPhone.takeLast(4)}" else cleanPhone
            if (useTest) {
                "Test SMS gönderildi ($masked)"
            } else {
                val label = settings.shameSmsRecipientName.ifBlank { masked }
                "Utandırıcı SMS gönderildi ($label)"
            }
        } catch (e: Exception) {
            "SMS hatası: ${e.message ?: "Gönderilemedi"}"
        }
    }

    suspend fun refreshLockCache() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val active = lockedAppDao.getCurrentlyLocked(now)
        LockedAppsCache.update(active)
    }
}
