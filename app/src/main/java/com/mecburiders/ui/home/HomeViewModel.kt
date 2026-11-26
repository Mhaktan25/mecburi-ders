package com.mecburiders.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mecburiders.data.local.SettingsDataStore
import com.mecburiders.data.local.entity.StudySessionEntity
import com.mecburiders.data.repository.SessionRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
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
    val consecutiveFailures: Int = 0
)

class HomeViewModel(
    private val repository: SessionRepository,
    settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val tickerFlow = flow {
        while (true) {
            emit(LocalDateTime.now())
            delay(1000L)
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeAllSessions(),
        settingsDataStore.settingsFlow,
        tickerFlow
    ) { allSessions, settings, now ->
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

        HomeUiState(
            todaySessions = todayList,
            otherSessions = otherList,
            nextSession = nextInfo,
            currentStreak = settings.currentStreak,
            consecutiveFailures = settings.consecutiveFailures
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
            settingsDataStore: SettingsDataStore
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HomeViewModel(repository, settingsDataStore) as T
            }
        }
    }
}
