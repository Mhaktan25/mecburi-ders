package com.mecburiders.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mecburiders.data.local.entity.QuestionEntity
import com.mecburiders.data.repository.QuizLoadResult
import com.mecburiders.data.repository.QuizRepository
import com.mecburiders.service.FocusStateHolder
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShuffledQuestion(
    val entity: QuestionEntity,
    val shuffledOptions: List<String>,
    val correctShuffledIndex: Int
)

data class AnswerReview(
    val questionText: String,
    val selectedOptionText: String?,
    val correctOptionText: String,
    val isCorrect: Boolean,
    val sourcePageNumber: Int,
    val sourceSnippet: String
)

enum class QuizStage {
    LOADING,
    ACTIVE,
    RESULT,
    OFFLINE_COMPLETED
}

data class QuizUiState(
    val stage: QuizStage = QuizStage.LOADING,
    val loadingStatus: String = "Seçilen PDF sayfaları inceleniyor...",
    val topicName: String = "",
    val fromCache: Boolean = false,
    val questions: List<ShuffledQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val secondsPerQuestion: Int = 45,
    val remainingSeconds: Int = 45,
    val lightThreshold: Int = 60,
    val heavyThreshold: Int = 30,
    val reviews: List<AnswerReview> = emptyList(),
    val scorePercent: Int = 0,
    val passed: Boolean = false,
    val penaltyTierNotice: String = "",
    val offlineReason: String = ""
)

class QuizViewModel(
    private val quizRepository: QuizRepository,
    private val sessionId: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var questionTimerJob: Job? = null

    init {
        loadQuiz()
    }

    private fun loadQuiz() {
        viewModelScope.launch {
            val focusSnapshot = FocusStateHolder.state.value
            val result = quizRepository.prepareQuizForSession(
                sessionId = sessionId,
                onProgress = { status ->
                    _uiState.update { it.copy(loadingStatus = status) }
                }
            )

            when (result) {
                is QuizLoadResult.OfflineNoPool -> {
                    quizRepository.recordQuizOutcome(
                        sessionId = sessionId,
                        topicName = result.topicName,
                        scheduledAtMillis = focusSnapshot.scheduledAtMillis.takeIf { it > 0 } ?: System.currentTimeMillis(),
                        startedAtMillis = focusSnapshot.startedAtMillis.takeIf { it > 0 },
                        leftAppSeconds = focusSnapshot.leftAppSeconds,
                        status = "COMPLETED_OFFLINE",
                        scorePercent = null,
                        penaltySummary = null
                    )
                    FocusStateHolder.resetToIdle()
                    _uiState.value = QuizUiState(
                        stage = QuizStage.OFFLINE_COMPLETED,
                        topicName = result.topicName,
                        offlineReason = result.reason
                    )
                }

                is QuizLoadResult.Ready -> {
                    val shuffled = result.questions.map { q ->
                        val indexed = listOf(q.optionA, q.optionB, q.optionC, q.optionD).mapIndexed { idx, text ->
                            idx to text
                        }.shuffled()
                        val newCorrectIdx = indexed.indexOfFirst { it.first == q.correctIndex }.coerceAtLeast(0)
                        ShuffledQuestion(
                            entity = q,
                            shuffledOptions = indexed.map { it.second },
                            correctShuffledIndex = newCorrectIdx
                        )
                    }

                    _uiState.value = QuizUiState(
                        stage = QuizStage.ACTIVE,
                        topicName = result.session.topicName,
                        fromCache = result.fromCache,
                        questions = shuffled,
                        currentIndex = 0,
                        secondsPerQuestion = result.secondsPerQuestion,
                        remainingSeconds = result.secondsPerQuestion,
                        lightThreshold = result.lightThreshold,
                        heavyThreshold = result.heavyThreshold
                    )
                    startQuestionTimer()
                }
            }
        }
    }

    private fun startQuestionTimer() {
        questionTimerJob?.cancel()
        val total = _uiState.value.secondsPerQuestion
        _uiState.update { it.copy(remainingSeconds = total) }

        questionTimerJob = viewModelScope.launch {
            var left = total
            while (left > 0) {
                delay(1000L)
                left -= 1
                _uiState.update { it.copy(remainingSeconds = left) }
            }
            submitAnswer(selectedOptionIndex = null)
        }
    }

    fun submitAnswer(selectedOptionIndex: Int?) {
        val current = _uiState.value
        if (current.stage != QuizStage.ACTIVE) return
        questionTimerJob?.cancel()

        val q = current.questions.getOrNull(current.currentIndex) ?: return
        val isCorrect = selectedOptionIndex == q.correctShuffledIndex
        val review = AnswerReview(
            questionText = q.entity.questionText,
            selectedOptionText = selectedOptionIndex?.let { q.shuffledOptions.getOrNull(it) },
            correctOptionText = q.shuffledOptions[q.correctShuffledIndex],
            isCorrect = isCorrect,
            sourcePageNumber = q.entity.sourcePageNumber,
            sourceSnippet = q.entity.sourceSnippet
        )

        val updatedReviews = current.reviews + review
        val nextIdx = current.currentIndex + 1

        if (nextIdx < current.questions.size) {
            _uiState.update {
                it.copy(
                    currentIndex = nextIdx,
                    reviews = updatedReviews
                )
            }
            startQuestionTimer()
        } else {
            finalizeQuiz(updatedReviews, current)
        }
    }

    private fun finalizeQuiz(reviews: List<AnswerReview>, snapshot: QuizUiState) {
        val correctCount = reviews.count { it.isCorrect }
        val total = reviews.size.coerceAtLeast(1)
        val scorePercent = ((correctCount * 100.0) / total).toInt()
        val passed = scorePercent >= snapshot.lightThreshold

        val penaltyNotice = when {
            passed -> "Tebrikler! Barajı geçtin, ceza uygulanmadı."
            scorePercent < snapshot.heavyThreshold ->
                "Ağır Ceza Eşiği Altı (%${snapshot.heavyThreshold} altı) — Aşama 4-5'te ağır cezalar otomatik tetiklenecek."
            else ->
                "Hafif Ceza Eşiği Altı (%${snapshot.lightThreshold} altı) — Aşama 4'te uygulama kilidi otomatik tetiklenecek."
        }

        val focusSnapshot = FocusStateHolder.state.value
        viewModelScope.launch {
            quizRepository.recordQuizOutcome(
                sessionId = sessionId,
                topicName = snapshot.topicName,
                scheduledAtMillis = focusSnapshot.scheduledAtMillis.takeIf { it > 0 } ?: System.currentTimeMillis(),
                startedAtMillis = focusSnapshot.startedAtMillis.takeIf { it > 0 },
                leftAppSeconds = focusSnapshot.leftAppSeconds,
                status = if (passed) "PASSED" else "FAILED_QUIZ",
                scorePercent = scorePercent,
                penaltySummary = if (passed) null else penaltyNotice
            )
            FocusStateHolder.resetToIdle()
            _uiState.update {
                it.copy(
                    stage = QuizStage.RESULT,
                    reviews = reviews,
                    scorePercent = scorePercent,
                    passed = passed,
                    penaltyTierNotice = penaltyNotice
                )
            }
        }
    }

    override fun onCleared() {
        questionTimerJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun factory(
            quizRepository: QuizRepository,
            sessionId: Long
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return QuizViewModel(quizRepository, sessionId) as T
            }
        }
    }
}
