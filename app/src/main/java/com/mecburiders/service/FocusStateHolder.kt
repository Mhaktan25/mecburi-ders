package com.mecburiders.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class FocusPhase {
    IDLE,
    RUNNING,
    COMPLETED_SUCCESS,
    FAILED_LEFT_APP
}

data class FocusUiState(
    val phase: FocusPhase = FocusPhase.IDLE,
    val sessionId: Long = 0L,
    val topicName: String = "",
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val leftAppSeconds: Int = 0,
    val leaveToleranceSeconds: Int = 60,
    val isAppInForeground: Boolean = true,
    val resultMessage: String = ""
)

object FocusStateHolder {
    private val _state = MutableStateFlow(FocusUiState())
    val state: StateFlow<FocusUiState> = _state.asStateFlow()

    @Volatile
    private var startedSessionKey: String? = null

    fun markAlarmSessionStarted(sessionId: Long, scheduledAtMillis: Long) {
        startedSessionKey = "${sessionId}_${scheduledAtMillis}"
    }

    fun wasAlarmSessionStarted(sessionId: Long, scheduledAtMillis: Long): Boolean {
        return startedSessionKey == "${sessionId}_${scheduledAtMillis}"
    }

    fun startFocus(
        sessionId: Long,
        topicName: String,
        totalSeconds: Int,
        leaveToleranceSeconds: Int
    ) {
        _state.value = FocusUiState(
            phase = FocusPhase.RUNNING,
            sessionId = sessionId,
            topicName = topicName,
            totalSeconds = totalSeconds,
            remainingSeconds = totalSeconds,
            leftAppSeconds = 0,
            leaveToleranceSeconds = leaveToleranceSeconds,
            isAppInForeground = true,
            resultMessage = ""
        )
    }

    fun setAppInForeground(inForeground: Boolean) {
        _state.update { it.copy(isAppInForeground = inForeground) }
    }

    fun tick(remainingSeconds: Int, leftAppSeconds: Int) {
        _state.update {
            it.copy(
                remainingSeconds = remainingSeconds,
                leftAppSeconds = leftAppSeconds
            )
        }
    }

    fun finishSuccess(message: String) {
        _state.update {
            it.copy(
                phase = FocusPhase.COMPLETED_SUCCESS,
                remainingSeconds = 0,
                resultMessage = message
            )
        }
    }

    fun finishFailedLeftApp(message: String) {
        _state.update {
            it.copy(
                phase = FocusPhase.FAILED_LEFT_APP,
                resultMessage = message
            )
        }
    }

    fun resetToIdle() {
        _state.value = FocusUiState()
    }
}
