package com.mecburiders.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import com.mecburiders.data.local.SecureKeyStorage
import com.mecburiders.data.local.SettingsDataStore
import com.mecburiders.data.local.dao.QuestionDao
import com.mecburiders.data.local.dao.SessionDao
import com.mecburiders.data.local.dao.SessionLogDao
import com.mecburiders.data.local.entity.QuestionEntity
import com.mecburiders.data.local.entity.SessionLogEntity
import com.mecburiders.data.local.entity.StudySessionEntity
import com.mecburiders.data.remote.GeminiApiClient
import com.mecburiders.domain.FailureReason
import com.mecburiders.domain.PdfPageExtractor
import com.mecburiders.domain.PenaltyExecutor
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

sealed class PoolBuildResult {
    data class Success(val totalQuestions: Int) : PoolBuildResult()
    data class Failure(val reason: String) : PoolBuildResult()
}

class QuizRepository(
    private val context: Context,
    private val questionDao: QuestionDao,
    private val sessionDao: SessionDao,
    private val sessionLogDao: SessionLogDao,
    private val settingsDataStore: SettingsDataStore,
    private val secureKeyStorage: SecureKeyStorage,
    private val pdfPageExtractor: PdfPageExtractor,
    private val geminiApiClient: GeminiApiClient,
    private val penaltyExecutor: PenaltyExecutor
) {
    fun observeTotalQuestionCount(): Flow<Int> = questionDao.observeTotalQuestionCount()

    suspend fun countPoolForKey(sourceKey: String): Int {
        return questionDao.countQuestionsForSource(sourceKey)
    }

    suspend fun prebuildQuestionPool(
        pdfUriStr: String,
        topicName: String,
        useFullPdf: Boolean,
        startPageInput: Int,
        endPageInput: Int,
        sourceKey: String,
        onProgress: (String) -> Unit
    ): PoolBuildResult {
        if (!isOnline()) {
            return PoolBuildResult.Failure("İnternet bağlantısı yok.")
        }
        val apiKey = secureKeyStorage.getGeminiApiKey()
        if (apiKey.isBlank()) {
            return PoolBuildResult.Failure("Önce Ayarlar ekranından Gemini API anahtarını gir.")
        }
        return try {
            val settings = settingsDataStore.getCurrentSettings()
            val generated = generateFullChunkedPool(
                apiKey = apiKey,
                preferredModel = settings.geminiModelName,
                pdfUri = Uri.parse(pdfUriStr),
                topicName = topicName.ifBlank { "Ders Notu" },
                useFullPdf = useFullPdf,
                startPageInput = startPageInput,
                endPageInput = endPageInput,
                sourceKey = sourceKey,
                onProgress = onProgress
            )
            questionDao.deleteForSource(sourceKey)
            questionDao.insertAll(generated)
            PoolBuildResult.Success(generated.size)
        } catch (e: Exception) {
            PoolBuildResult.Failure(e.message ?: "Bilinmeyen hata")
        }
    }

    suspend fun prepareQuizForSession(
        sessionId: Long,
        forceRegenerate: Boolean = false,
        onProgress: (String) -> Unit = {}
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

        // 1. Önce yerel soru havuzuna bak
        val cachedPool = if (!forceRegenerate) {
            questionDao.getQuestionsForSource(sourceKey)
        } else {
            emptyList()
        }

        if (cachedPool.isNotEmpty()) {
            val selected = selectStratifiedQuestions(
                pool = cachedPool,
                count = settings.quizQuestionCount.coerceIn(3, cachedPool.size)
            )
            return QuizLoadResult.Ready(
                session = session,
                questions = selected,
                fromCache = true,
                secondsPerQuestion = settings.quizSecondsPerQuestion,
                lightThreshold = lightThreshold,
                heavyThreshold = heavyThreshold
            )
        }

        // 2. Havuz boşsa internet ve API anahtarı kontrolü yap
        if (!isOnline()) {
            return QuizLoadResult.OfflineNoPool(
                topicName = session.topicName,
                reason = "İnternet bağlantısı yok ve bu PDF için yerel soru havuzu henüz oluşturulmamış. Oturum sınavsız tamamlandı."
            )
        }

        val apiKey = secureKeyStorage.getGeminiApiKey()
        if (apiKey.isBlank()) {
            return QuizLoadResult.OfflineNoPool(
                topicName = session.topicName,
                reason = "Gemini API anahtarı Ayarlar'dan henüz girilmemiş. Oturum sınavsız tamamlandı."
            )
        }

        // 3. PDF'i bloklara bölerek tüm sayfalardan havuz üret
        return try {
            val generatedPool = generateFullChunkedPool(
                apiKey = apiKey,
                preferredModel = settings.geminiModelName,
                pdfUri = Uri.parse(pdfUriStr),
                topicName = session.topicName,
                useFullPdf = session.useFullPdf,
                startPageInput = session.pdfStartPage ?: 1,
                endPageInput = session.pdfEndPage ?: 1,
                sourceKey = sourceKey,
                onProgress = onProgress
            )

            questionDao.deleteForSource(sourceKey)
            questionDao.insertAll(generatedPool)

            val selected = selectStratifiedQuestions(
                pool = generatedPool,
                count = settings.quizQuestionCount.coerceIn(3, generatedPool.size)
            )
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

    private suspend fun generateFullChunkedPool(
        apiKey: String,
        preferredModel: String,
        pdfUri: Uri,
        topicName: String,
        useFullPdf: Boolean,
        startPageInput: Int,
        endPageInput: Int,
        sourceKey: String,
        onProgress: (String) -> Unit
    ): List<QuestionEntity> {
        onProgress("PDF sayfaları okunuyor...")
        val meta = pdfPageExtractor.inspectPdf(pdfUri)
        val totalDocPages = meta.totalPages.coerceAtLeast(1)

        val actualStart = if (useFullPdf) 1 else startPageInput.coerceIn(1, totalDocPages)
        val actualEnd = if (useFullPdf) totalDocPages else endPageInput.coerceIn(actualStart, totalDocPages)

        // PDF'i 15 sayfalık dengeli bloklara böl (büyük PDF'lerde baştan sona eşit kapsama)
        val chunks = mutableListOf<IntRange>()
        var cursor = actualStart
        while (cursor <= actualEnd) {
            val blockEnd = (cursor + CHUNK_SIZE_PAGES - 1).coerceAtMost(actualEnd)
            chunks.add(cursor..blockEnd)
            cursor = blockEnd + 1
        }

        // Her bloktan orantılı soru sayısı (toplam 16-36 arası dengeli havuz)
        val perChunkCount = when (chunks.size) {
            1 -> 16
            2 -> 9
            3 -> 7
            4 -> 6
            else -> (30 / chunks.size).coerceIn(4, 6)
        }

        val allQuestions = mutableListOf<QuestionEntity>()
        chunks.forEachIndexed { index, range ->
            val chunkLabel = "Bölüm ${index + 1}/${chunks.size} inceleniyor (s. ${range.first}-${range.last})..."
            onProgress(chunkLabel)

            val chunkBytes = pdfPageExtractor.extractPageRangeBytes(
                uri = pdfUri,
                startPage = range.first,
                endPage = range.last
            )
            val chunkQuestions = geminiApiClient.generateQuestionsFromPdfChunk(
                apiKey = apiKey,
                preferredModel = preferredModel,
                pdfBytes = chunkBytes,
                sourceKey = sourceKey,
                topicName = topicName,
                chunkStartPage = range.first,
                chunkEndPage = range.last,
                targetCount = perChunkCount,
                onStatus = { status -> onProgress("Bölüm ${index + 1}/${chunks.size}: $status") }
            )
            allQuestions.addAll(chunkQuestions)
        }

        return allQuestions
    }

    /**
     * Havuzdaki soruları sayfa numarasına göre dilimlere ayırır ve her bölümden
     * en az bir soru seçerek PDF'in başı, ortası ve sonundan dengeli sınav oluşturur.
     */
    private fun selectStratifiedQuestions(
        pool: List<QuestionEntity>,
        count: Int
    ): List<QuestionEntity> {
        if (pool.size <= count) return pool.shuffled()

        val sorted = pool.sortedBy { it.sourcePageNumber }
        val selected = mutableListOf<QuestionEntity>()
        val usedIds = mutableSetOf<Long>()

        for (i in 0 until count) {
            val fromIdx = (i * sorted.size) / count
            val toIdx = (((i + 1) * sorted.size) / count).coerceAtLeast(fromIdx + 1).coerceAtMost(sorted.size)
            val slice = sorted.subList(fromIdx, toIdx).filter { it.id !in usedIds }
            val pick = slice.randomOrNull()
            if (pick != null) {
                selected.add(pick)
                usedIds.add(pick.id)
            }
        }

        if (selected.size < count) {
            val remaining = sorted.filter { it.id !in usedIds }.shuffled()
            selected.addAll(remaining.take(count - selected.size))
        }

        return selected.shuffled()
    }

    suspend fun recordQuizOutcomeAndApplyPenalty(
        sessionId: Long,
        topicName: String,
        scheduledAtMillis: Long,
        startedAtMillis: Long?,
        leftAppSeconds: Int,
        status: String,
        scorePercent: Int?
    ): String {
        val session = sessionDao.getSessionById(sessionId)
        val failureStreak: Int
        val appliedSummary: String?

        if (status == "FAILED_QUIZ") {
            failureStreak = settingsDataStore.recordSessionFailure()
            val decision = penaltyExecutor.evaluateAndExecute(
                reason = FailureReason.QUIZ_FAILED,
                scorePercent = scorePercent,
                session = session,
                consecutiveFailures = failureStreak
            )
            appliedSummary = decision.summaryText
        } else {
            settingsDataStore.recordSessionSuccess()
            failureStreak = 0
            appliedSummary = null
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
                appliedPenaltiesSummary = appliedSummary,
                failureStreakAtTime = failureStreak
            )
        )
        return appliedSummary ?: "Tebrikler! Barajı geçtin, ceza uygulanmadı."
    }

    private fun isOnline(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    companion object {
        private const val CHUNK_SIZE_PAGES = 15
    }
}
