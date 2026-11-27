package com.mecburiders.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "session_logs")
data class SessionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val topicName: String,
    val scheduledAtMillis: Long,
    val startedAtMillis: Long? = null,
    val endedAtMillis: Long = System.currentTimeMillis(),
    /** PASSED, FAILED_NO_SHOW, FAILED_LEFT_APP, FAILED_QUIZ, EXCUSED_MERCY, COMPLETED_OFFLINE */
    val status: String,
    val scorePercent: Int? = null,
    val leftAppSeconds: Int = 0,
    val appliedPenaltiesSummary: String? = null,
    val failureStreakAtTime: Int = 0
)

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceKey: String,
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val sourcePageNumber: Int,
    val sourceSnippet: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "shame_messages")
data class ShameMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val messageText: String,
    val isActive: Boolean = true
)

@Entity(tableName = "locked_apps")
data class LockedAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isPenaltyTarget: Boolean = true,
    val lockedUntilMillis: Long = 0L
)
