package com.mecburiders.data.repository

import android.content.Context
import android.net.Uri
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.mecburiders.data.local.SecureKeyStorage
import com.mecburiders.data.local.SettingsDataStore
import com.mecburiders.data.local.dao.QuestionDao
import com.mecburiders.data.local.dao.SessionDao
import com.mecburiders.data.local.dao.SessionLogDao
import com.mecburiders.data.local.entity.QuestionEntity
import com.mecburiders.data.local.entity.SessionLogEntity
import com.mecburiders.data.local.entity.StudySessionEntity
import com.mecburiders.data.remote.GeminiApiClient
import com.mecburiders.domain.PdfPageExtractor
import kotlinx.coroutines.flow.Flow

sealed class QuizLoadResult {
    data class Ready(
        val session: StudySessionEntity,
        val questions: List<QuestionEntity>,
        val fromCache: Boolean,
        val secondsPerQuestion: Int,
        val lightThreshold: Int,
        val heavyThreshold: Int
    ) : QuizLoadResult()

    data class OfflineNoPool(
        val topicName: String,
        val reason: String
    ) : QuizLoadResult()
}

class QuizRepository(
    private val context: Context,
    private val questionDao: QuestionDao,
    private val sessionDao: SessionDao,
    private val sessionLogDao: SessionLogDao,
    private val settingsDataStore: SettingsDataStore,
    private val secureKeyStorage: SecureKeyStorage,
    private val pdfPageExtractor: PdfPageExtractor,
    private val geminiApiClient: GeminiApiClient
) {
    fun observeTotalQuestionCount(): Flow<Int> = questionDao.observeTotalQuestionCount()

    suspend fun countPoolForSession(session: StudySessionEntity): Int {
        val key = session.questionSourceKey() ?: return 0
        return questionDao.countQuestionsForSource(key)
    }

    suspend fun prepareQuizForSession(
        sessionId: Long,
        forceRegenerate: Boolean = false
    ): QuizLoadResult {
        val session = sessionDao.getSessionById(sessionId)
            ?: return QuizLoadResult.OfflineNoPool("Oturum", "Oturum kaydı bulunamadı.")

        val settings = settingsDataStore.getCurrentSettings()
        val lightThreshold = session.lightThresholdOverride ?: settings.defaultLightThreshold
        val heavyThreshold = session.heavyThresholdOverride ?: settings.defaultHeavyThreshold

        val pdfUriStr = session.pdfUri
        val sourceKey = session.questionSourceKey()
        if (pdfUriStr.isNullOrBlank() || sourceKey == null) {
            return QuizLoadResult.OfflineNoPool(
                topicName = session.topicName,
                reason = "Bu oturuma ders notu (PDF) eklenmediği için doğrulama sınavı olmadan tamamlandı."
            )
        }

        val cachedPool = if (!forceRegenerate) {
            questionDao.getQuestionsForSource(sourceKey)
        } else {
            emptyList()
        }

        if (cachedPool.isNotEmpty()) {
            val selected = cachedPool.shuffled().take(settings.quizQuestionCount.coerceIn(3, cachedPool.size))
            return QuizLoadResult.Ready(
                session = session,
                questions = selected,
                fromCache = true,
                secondsPerQuestion = settings.quizSecondsPerQuestion,
                lightThreshold = lightThreshold,
                heavyThreshold = heavyThreshold
            )
        }

        if (!isOnline()) {
            return QuizLoadResult.OfflineNoPool(
                topicName = session.topicName,
                reason = "İnternet bağlantısı yok ve bu PDF aralığı için yerel soru havuzu henüz oluşturulmamış. Oturum sınavsız tamamlandı."
            )
        }

        val apiKey = secureKeyStorage.getGeminiApiKey()
        if (apiKey.isBlank()) {
            return QuizLoadResult.OfflineNoPool(
                topicName = session.topicName,
                reason = "Gemini API anahtarı Ayarlar'dan henüz girilmemiş. Oturum sınavsız tamamlandı."
            )
        }

        return try {
            val startPage = session.pdfStartPage ?: 1
            val endPage = session.pdfEndPage ?: startPage
            val pdfBytes = pdfPageExtractor.extractPageRangeBytes(
                uri = Uri.parse(pdfUriStr),
                startPage = startPage,
                endPage = endPage
            )
            val generatedPool = geminiApiClient.generateQuestionsFromPdf(
                apiKey = apiKey,
                modelName = settings.geminiModelName,
                pdfBytes = pdfBytes,
                sourceKey = sourceKey,
                topicName = session.topicName,
                originalStartPage = startPage,
                originalEndPage = endPage,
                targetCount = 16
            )

            questionDao.deleteForSource(sourceKey)
            questionDao.insertAll(generatedPool)

            val selected = generatedPool.shuffled().take(settings.quizQuestionCount.coerceIn(3, generatedPool.size))
            QuizLoadResult.Ready(
                session = session,
                questions = selected,
                fromCache = false,
                secondsPerQuestion = settings.quizSecondsPerQuestion,
                lightThreshold = lightThreshold,
                heavyThreshold = heavyThreshold
            )
        } catch (e: Exception) {
            QuizLoadResult.OfflineNoPool(
                topicName = session.topicName,
                reason = "Soru havuzu oluşturulamadı (${e.message ?: "Bilinmeyen hata"}). Oturum sınavsız tamamlandı."
            )
        }
    }

    suspend fun recordQuizOutcome(
        sessionId: Long,
        topicName: String,
        scheduledAtMillis: Long,
        startedAtMillis: Long?,
        leftAppSeconds: Int,
        status: String,
        scorePercent: Int?,
        penaltySummary: String?
    ): Int {
        val failureStreak = if (status == "FAILED_QUIZ") {
            settingsDataStore.recordSessionFailure()
        } else {
            settingsDataStore.recordSessionSuccess()
            0
        }

        sessionLogDao.insertLog(
            SessionLogEntity(
                sessionId = sessionId,
                topicName = topicName,
                scheduledAtMillis = scheduledAtMillis,
                startedAtMillis = startedAtMillis,
                endedAtMillis = System.currentTimeMillis(),
                status = status,
                scorePercent = scorePercent,
                leftAppSeconds = leftAppSeconds,
                appliedPenaltiesSummary = penaltySummary,
                failureStreakAtTime = failureStreak
            )
        )
        return failureStreak
    }

    private fun isOnline(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
