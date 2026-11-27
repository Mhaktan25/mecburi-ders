package com.mecburiders.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topicName: String,
    val startHour: Int,
    val startMinute: Int,
    val durationMinutes: Int,
    val repeatDaysMask: Int = 0,
    val oneTimeDateEpochDay: Long? = null,
    val isActive: Boolean = true,

    // PDF ve sayfa aralığı
    val pdfUri: String? = null,
    val pdfName: String? = null,
    val useFullPdf: Boolean = true,
    val pdfStartPage: Int? = null,
    val pdfEndPage: Int? = null,

    // Oturum bazlı ceza anahtarları
    val enableAppLock: Boolean = true,
    val enableFileDeletion: Boolean = false,
    val enableShameSms: Boolean = false,

    // Oturum bazlı opsiyonel eşikler
    val lightThresholdOverride: Int? = null,
    val heavyThresholdOverride: Int? = null,

    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun formattedTime(): String = "%02d:%02d".format(startHour, startMinute)

    fun hasPdf(): Boolean = !pdfUri.isNullOrBlank()

    fun questionSourceKey(): String? {
        val uri = pdfUri ?: return null
        return if (useFullPdf) {
            "${uri.hashCode()}_FULL_${pdfEndPage ?: 0}"
        } else {
            val start = pdfStartPage ?: 1
            val end = pdfEndPage ?: start
            "${uri.hashCode()}_${start}_${end}"
        }
    }

    fun formatPdfSummary(): String {
        val name = pdfName ?: "PDF"
        return if (useFullPdf) {
            val total = pdfEndPage
            if (total != null && total > 0) "$name (Tüm PDF • $total s.)" else "$name (Tüm PDF)"
        } else {
            "$name (s. ${pdfStartPage ?: 1}-${pdfEndPage ?: 1})"
        }
    }

    fun isScheduledForDate(date: LocalDate): Boolean {
        if (repeatDaysMask == 0) {
            return oneTimeDateEpochDay == date.toEpochDay()
        }
        val bit = dayOfWeekToBit(date.dayOfWeek)
        return (repeatDaysMask and bit) != 0
    }

    fun nextOccurrence(now: LocalDateTime = LocalDateTime.now()): LocalDateTime? {
        if (!isActive) return null
        val sessionTime = LocalTime.of(startHour, startMinute)

        if (repeatDaysMask == 0) {
            val targetDate = oneTimeDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: return null
            val dt = LocalDateTime.of(targetDate, sessionTime)
            return if (dt.isAfter(now)) dt else null
        }

        for (offset in 0L..7L) {
            val candidateDate = now.toLocalDate().plusDays(offset)
            val bit = dayOfWeekToBit(candidateDate.dayOfWeek)
            if ((repeatDaysMask and bit) != 0) {
                val candidateDateTime = LocalDateTime.of(candidateDate, sessionTime)
                if (candidateDateTime.isAfter(now)) {
                    return candidateDateTime
                }
            }
        }
        return null
    }

    fun formatRepeatSummary(): String {
        if (repeatDaysMask == 0) {
            val date = oneTimeDateEpochDay?.let { LocalDate.ofEpochDay(it) }
            val today = LocalDate.now()
            return when (date) {
                today -> "Bugün • Tek sefer"
                today.plusDays(1) -> "Yarın • Tek sefer"
                else -> "Tek seferlik"
            }
        }
        if (repeatDaysMask == ALL_DAYS_MASK) return "Her gün"
        if (repeatDaysMask == WEEKDAYS_MASK) return "Hafta içi"
        if (repeatDaysMask == WEEKEND_MASK) return "Hafta sonu"

        return DAY_LABELS.mapIndexedNotNull { index, label ->
            if ((repeatDaysMask and (1 shl index)) != 0) label else null
        }.joinToString(", ")
    }

    companion object {
        const val ALL_DAYS_MASK = 0b1111111
        const val WEEKDAYS_MASK = 0b0011111
        const val WEEKEND_MASK = 0b1100000
        val DAY_LABELS = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")

        fun dayOfWeekToBit(day: DayOfWeek): Int = 1 shl (day.value - 1)
    }
}
