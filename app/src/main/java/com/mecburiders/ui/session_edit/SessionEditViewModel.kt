package com.mecburiders.ui.session_edit

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mecburiders.data.local.entity.StudySessionEntity
import com.mecburiders.data.repository.SessionRepository
import com.mecburiders.domain.PdfPageExtractor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class SessionEditUiState(
    val sessionId: Long = 0L,
    val topicName: String = "",
    val startHour: Int = LocalTime.now().plusMinutes(2).hour,
    val startMinute: Int = LocalTime.now().plusMinutes(2).minute,
    val durationMinutes: Int = 45,
    val repeatDaysMask: Int = 0,
    val pdfUri: String? = null,
    val pdfName: String? = null,
    val pdfTotalPages: Int? = null,
    val pdfStartPageText: String = "1",
    val pdfEndPageText: String = "10",
    val isInspectingPdf: Boolean = false,
    val enableAppLock: Boolean = true,
    val enableFileDeletion: Boolean = false,
    val enableShameSms: Boolean = false,
    val lightThresholdText: String = "",
    val heavyThresholdText: String = "",
    val errorMessage: String? = null,
    val isEditing: Boolean = false,
    val existingEntity: StudySessionEntity? = null
)

class SessionEditViewModel(
    private val repository: SessionRepository,
    private val pdfPageExtractor: PdfPageExtractor,
    sessionId: Long?
) : ViewModel() {

    private val _uiState = MutableStateFlow(SessionEditUiState())
    val uiState: StateFlow<SessionEditUiState> = _uiState.asStateFlow()

    init {
        if (sessionId != null && sessionId > 0L) {
            viewModelScope.launch {
                repository.getById(sessionId)?.let { session ->
                    _uiState.value = SessionEditUiState(
                        sessionId = session.id,
                        topicName = session.topicName,
                        startHour = session.startHour,
                        startMinute = session.startMinute,
                        durationMinutes = session.durationMinutes,
                        repeatDaysMask = session.repeatDaysMask,
                        pdfUri = session.pdfUri,
                        pdfName = session.pdfName,
                        pdfStartPageText = (session.pdfStartPage ?: 1).toString(),
                        pdfEndPageText = (session.pdfEndPage ?: 10).toString(),
                        enableAppLock = session.enableAppLock,
                        enableFileDeletion = session.enableFileDeletion,
                        enableShameSms = session.enableShameSms,
                        lightThresholdText = session.lightThresholdOverride?.toString().orEmpty(),
                        heavyThresholdText = session.heavyThresholdOverride?.toString().orEmpty(),
                        isEditing = true,
                        existingEntity = session
                    )
                }
            }
        }
    }

    fun updateTopic(value: String) = _uiState.update { it.copy(topicName = value, errorMessage = null) }
    fun updateTime(hour: Int, minute: Int) = _uiState.update { it.copy(startHour = hour, startMinute = minute) }
    fun updateDuration(minutes: Int) = _uiState.update { it.copy(durationMinutes = minutes.coerceIn(1, 360)) }

    fun toggleRepeatDay(dayIndex: Int) {
        val bit = 1 shl dayIndex
        _uiState.update { it.copy(repeatDaysMask = it.repeatDaysMask xor bit) }
    }

    fun onPdfSelected(uri: Uri) {
        _uiState.update { it.copy(isInspectingPdf = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val meta = pdfPageExtractor.inspectPdf(uri)
                _uiState.update {
                    it.copy(
                        pdfUri = uri.toString(),
                        pdfName = meta.displayName,
                        pdfTotalPages = meta.totalPages,
                        pdfStartPageText = "1",
                        pdfEndPageText = meta.totalPages.coerceAtMost(20).toString(),
                        isInspectingPdf = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isInspectingPdf = false,
                        errorMessage = "PDF okunamadı: ${e.message ?: "Bilinmeyen hata"}"
                    )
                }
            }
        }
    }

    fun clearPdf() {
        _uiState.update {
            it.copy(pdfUri = null, pdfName = null, pdfTotalPages = null)
        }
    }

    fun updatePdfStartPage(text: String) = _uiState.update {
        it.copy(pdfStartPageText = text.filter { c -> c.isDigit() }.take(4), errorMessage = null)
    }

    fun updatePdfEndPage(text: String) = _uiState.update {
        it.copy(pdfEndPageText = text.filter { c -> c.isDigit() }.take(4), errorMessage = null)
    }

    fun setAppLock(enabled: Boolean) = _uiState.update { it.copy(enableAppLock = enabled) }
    fun setFileDeletion(enabled: Boolean) = _uiState.update { it.copy(enableFileDeletion = enabled) }
    fun setShameSms(enabled: Boolean) = _uiState.update { it.copy(enableShameSms = enabled) }
    fun updateLightThreshold(text: String) = _uiState.update { it.copy(lightThresholdText = text.filter { c -> c.isDigit() }.take(3)) }
    fun updateHeavyThreshold(text: String) = _uiState.update { it.copy(heavyThresholdText = text.filter { c -> c.isDigit() }.take(3)) }

    fun saveSession(onSaved: () -> Unit) {
        val state = _uiState.value
        val trimmedTopic = state.topicName.trim()
        if (trimmedTopic.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Konu adı boş bırakılamaz.") }
            return
        }

        var startPage: Int? = null
        var endPage: Int? = null
        if (!state.pdfUri.isNullOrBlank()) {
            val s = state.pdfStartPageText.toIntOrNull()
            val e = state.pdfEndPageText.toIntOrNull()
            if (s == null || e == null || s < 1 || e < s) {
                _uiState.update { it.copy(errorMessage = "Geçerli bir PDF sayfa aralığı gir (örn. 1 - 15).") }
                return
            }
            if (e - s > 40) {
                _uiState.update { it.copy(errorMessage = "Tek seferde en fazla 40 sayfa aralığı seçebilirsin.") }
                return
            }
            startPage = s
            endPage = e
        }

        val lightOverride = state.lightThresholdText.toIntOrNull()?.coerceIn(1, 100)
        val heavyOverride = state.heavyThresholdText.toIntOrNull()?.coerceIn(1, 100)
        if (lightOverride != null && heavyOverride != null && heavyOverride >= lightOverride) {
            _uiState.update { it.copy(errorMessage = "Ağır ceza eşiği hafif ceza eşiğinden küçük olmalı.") }
            return
        }

        val oneTimeEpochDay = if (state.repeatDaysMask == 0) {
            val selectedTime = LocalTime.of(state.startHour, state.startMinute)
            val today = LocalDate.now()
            if (selectedTime.isAfter(LocalTime.now())) today.toEpochDay() else today.plusDays(1).toEpochDay()
        } else {
            null
        }

        val entity = StudySessionEntity(
            id = state.sessionId,
            topicName = trimmedTopic,
            startHour = state.startHour,
            startMinute = state.startMinute,
            durationMinutes = state.durationMinutes,
            repeatDaysMask = state.repeatDaysMask,
            oneTimeDateEpochDay = oneTimeEpochDay,
            isActive = state.existingEntity?.isActive ?: true,
            pdfUri = state.pdfUri,
            pdfName = state.pdfName,
            pdfStartPage = startPage,
            pdfEndPage = endPage,
            enableAppLock = state.enableAppLock,
            enableFileDeletion = state.enableFileDeletion,
            enableShameSms = state.enableShameSms,
            lightThresholdOverride = lightOverride,
            heavyThresholdOverride = heavyOverride
        )

        viewModelScope.launch {
            repository.save(entity)
            onSaved()
        }
    }

    fun deleteSession(onDeleted: () -> Unit) {
        val existing = _uiState.value.existingEntity ?: return
        viewModelScope.launch {
            repository.delete(existing)
            onDeleted()
        }
    }

    companion object {
        fun factory(
            repository: SessionRepository,
            pdfPageExtractor: PdfPageExtractor,
            sessionId: Long?
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SessionEditViewModel(repository, pdfPageExtractor, sessionId) as T
            }
        }
    }
}
