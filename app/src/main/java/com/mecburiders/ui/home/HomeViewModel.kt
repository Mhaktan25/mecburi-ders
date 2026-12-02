package com.mecburiders.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mecburiders.data.local.SecureKeyStorage
import com.mecburiders.data.local.SettingsDataStore
import com.mecburiders.data.local.dao.LockedAppDao
import com.mecburiders.data.local.dao.ShameMessageDao
import com.mecburiders.data.local.entity.StudySessionEntity
import com.mecburiders.data.repository.QuizRepository
import com.mecburiders.data.repository.SessionRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime

data class NextSessionInfo(
    val session: StudySessionEntity,
    val countdownText: String
)

data class HomeUiState(
    val todaySessions: List<StudySessionEntity> = emptyList(),
    val otherSessions: List<StudySessionEntity> = emptyList(),
    val nextSession: NextSessionInfo? = null,
    val currentStreak: Int = 0,
    val consecutiveFailures: Int = 0,
    val totalPoolQuestions: Int = 0,
    val targetLockedAppCount: Int = 0,
    val activeLockedAppCount: Int = 0,
    val activeSmsTemplateCount: Int = 0,
    val isTestMode: Boolean = true,
    val hasGeminiKey: Boolean = false,
    val greeting: String = "İyi çalışmalar"
)

class HomeViewModel(
    private val repository: SessionRepository,
    quizRepository: QuizRepository,
    lockedAppDao: LockedAppDao,
    shameMessageDao: ShameMessageDao,
    settingsDataStore: SettingsDataStore,
    private val secureKeyStorage: SecureKeyStorage
) : ViewModel() {

    private val tickerFlow = flow {
        while (true) {
            emit(LocalDateTime.now())
            delay(1000L)
        }
    }

    private val penaltyCountsFlow = combine(
        lockedAppDao.observeAll(),
        shameMessageDao.observeAll()
    ) { locked, messages -> locked to messages }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeAllSessions(),
        settingsDataStore.settingsFlow,
        quizRepository.observeTotalQuestionCount(),
        penaltyCountsFlow,
        tickerFlow
    ) { allSessions, settings, poolCount, penaltyPair, now ->
        val (lockedApps, messages) = penaltyPair
        val today = now.toLocalDate()
        val todayList = allSessions.filter { it.isScheduledForDate(today) }
        val otherList = allSessions.filterNot { it.isScheduledForDate(today) }

        val nextEntry = allSessions
            .mapNotNull { session -> session.nextOccurrence(now)?.let { session to it } }
            .minByOrNull { it.second }

        val nextInfo = nextEntry?.let { (session, targetTime) ->
            val duration = Duration.between(now, targetTime)
            NextSessionInfo(
                session = session,
                countdownText = formatDuration(duration)
            )
        }

        val greeting = when (now.hour) {
            in 5..11 -> "Günaydın"
            in 12..17 -> "İyi günler"
            in 18..22 -> "İyi akşamlar"
            else -> "Gece mesaisi"
        }

        val nowMillis = System.currentTimeMillis()
        HomeUiState(
            todaySessions = todayList,
            otherSessions = otherList,
            nextSession = nextInfo,
            currentStreak = settings.currentStreak,
            consecutiveFailures = settings.consecutiveFailures,
            totalPoolQuestions = poolCount,
            targetLockedAppCount = lockedApps.count { it.isPenaltyTarget },
            activeLockedAppCount = lockedApps.count { it.lockedUntilMillis > nowMillis },
            activeSmsTemplateCount = messages.count { it.isActive },
            isTestMode = settings.isTestMode,
            hasGeminiKey = secureKeyStorage.hasGeminiApiKey(),
            greeting = greeting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    fun toggleSession(session: StudySessionEntity, isActive: Boolean) {
        viewModelScope.launch {
            repository.toggleActive(session.id, isActive)
        }
    }

    private fun formatDuration(duration: Duration): String {
        val totalSeconds = duration.seconds.coerceAtLeast(0)
        val days = totalSeconds / 86400
        val hours = (totalSeconds % 86400) / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return when {
            days > 0 -> "${days}g ${hours}sa ${minutes}dk"
            hours > 0 -> "${hours}sa ${minutes}dk ${seconds}sn"
            else -> "%02d:%02d".format(minutes, seconds)
        }
    }

    companion object {
        fun factory(
            repository: SessionRepository,
            quizRepository: QuizRepository,
            lockedAppDao: LockedAppDao,
            shameMessageDao: ShameMessageDao,
            settingsDataStore: SettingsDataStore,
            secureKeyStorage: SecureKeyStorage
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HomeViewModel(
                    repository,
                    quizRepository,
                    lockedAppDao,
                    shameMessageDao,
                    settingsDataStore,
                    secureKeyStorage
                ) as T
            }
        }
    }
}
