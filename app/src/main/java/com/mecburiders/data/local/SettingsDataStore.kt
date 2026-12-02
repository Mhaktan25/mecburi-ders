package com.mecburiders.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mecburi_settings")

data class AppSettings(
    val currentStreak: Int = 0,
    val consecutiveFailures: Int = 0,
    val defaultLightThreshold: Int = 60,
    val defaultHeavyThreshold: Int = 30,
    val startToleranceMinutes: Int = 10,
    val leaveAppToleranceSeconds: Int = 60,
    val defaultLockDurationMinutes: Int = 1440,
    val quizQuestionCount: Int = 5,
    val quizSecondsPerQuestion: Int = 45,
    val geminiModelName: String = "gemini-4-hydrogen",
    val shameSmsRecipientName: String = "",
    val shameSmsRecipientPhone: String = "",
    val shameSmsTestPhone: String = "",
    val isTestMode: Boolean = true
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val CURRENT_STREAK = intPreferencesKey("current_streak")
        val CONSECUTIVE_FAILURES = intPreferencesKey("consecutive_failures")
        val LIGHT_THRESHOLD = intPreferencesKey("light_threshold")
        val HEAVY_THRESHOLD = intPreferencesKey("heavy_threshold")
        val START_TOLERANCE_MIN = intPreferencesKey("start_tolerance_min")
        val LEAVE_TOLERANCE_SEC = intPreferencesKey("leave_tolerance_sec")
        val LOCK_DURATION_MIN = intPreferencesKey("lock_duration_min")
        val QUIZ_QUESTION_COUNT = intPreferencesKey("quiz_question_count")
        val QUIZ_SEC_PER_QUESTION = intPreferencesKey("quiz_sec_per_question")
        val GEMINI_MODEL_NAME = stringPreferencesKey("gemini_model_name")
        val SMS_RECIPIENT_NAME = stringPreferencesKey("sms_recipient_name")
        val SMS_RECIPIENT_PHONE = stringPreferencesKey("sms_recipient_phone")
        val SMS_TEST_PHONE = stringPreferencesKey("sms_test_phone")
        val IS_TEST_MODE = booleanPreferencesKey("is_test_mode")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            currentStreak = prefs[Keys.CURRENT_STREAK] ?: 0,
            consecutiveFailures = prefs[Keys.CONSECUTIVE_FAILURES] ?: 0,
            defaultLightThreshold = prefs[Keys.LIGHT_THRESHOLD] ?: 60,
            defaultHeavyThreshold = prefs[Keys.HEAVY_THRESHOLD] ?: 30,
            startToleranceMinutes = prefs[Keys.START_TOLERANCE_MIN] ?: 10,
            leaveAppToleranceSeconds = prefs[Keys.LEAVE_TOLERANCE_SEC] ?: 60,
            defaultLockDurationMinutes = prefs[Keys.LOCK_DURATION_MIN] ?: 1440,
            quizQuestionCount = prefs[Keys.QUIZ_QUESTION_COUNT] ?: 5,
            quizSecondsPerQuestion = prefs[Keys.QUIZ_SEC_PER_QUESTION] ?: 45,
            geminiModelName = prefs[Keys.GEMINI_MODEL_NAME] ?: "gemini-4-hydrogen",
            shameSmsRecipientName = prefs[Keys.SMS_RECIPIENT_NAME].orEmpty(),
            shameSmsRecipientPhone = prefs[Keys.SMS_RECIPIENT_PHONE].orEmpty(),
            shameSmsTestPhone = prefs[Keys.SMS_TEST_PHONE].orEmpty(),
            isTestMode = prefs[Keys.IS_TEST_MODE] ?: true
        )
    }

    suspend fun getCurrentSettings(): AppSettings = settingsFlow.first()

    suspend fun updateQuizAndAiSettings(
        geminiModel: String,
        questionCount: Int,
        secondsPerQuestion: Int,
        lightThreshold: Int,
        heavyThreshold: Int,
        lockDurationMinutes: Int
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.GEMINI_MODEL_NAME] = geminiModel.trim().ifEmpty { "gemini-4-hydrogen" }
            prefs[Keys.QUIZ_QUESTION_COUNT] = questionCount.coerceIn(3, 10)
            prefs[Keys.QUIZ_SEC_PER_QUESTION] = secondsPerQuestion.coerceIn(15, 180)
            prefs[Keys.LIGHT_THRESHOLD] = lightThreshold.coerceIn(10, 100)
            prefs[Keys.HEAVY_THRESHOLD] = heavyThreshold.coerceIn(1, 95)
            prefs[Keys.LOCK_DURATION_MIN] = lockDurationMinutes.coerceIn(1, 10080)
        }
    }

    suspend fun updateSmsSettings(
        recipientName: String,
        recipientPhone: String,
        testPhone: String,
        isTestMode: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SMS_RECIPIENT_NAME] = recipientName.trim()
            prefs[Keys.SMS_RECIPIENT_PHONE] = recipientPhone.trim()
            prefs[Keys.SMS_TEST_PHONE] = testPhone.trim()
            prefs[Keys.IS_TEST_MODE] = isTestMode
        }
    }

    suspend fun recordSessionSuccess() {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CURRENT_STREAK] ?: 0
            prefs[Keys.CURRENT_STREAK] = current + 1
            prefs[Keys.CONSECUTIVE_FAILURES] = 0
        }
    }

    suspend fun recordSessionFailure(): Int {
        var newFailureCount = 1
        context.dataStore.edit { prefs ->
            val currentFailures = prefs[Keys.CONSECUTIVE_FAILURES] ?: 0
            newFailureCount = currentFailures + 1
            prefs[Keys.CONSECUTIVE_FAILURES] = newFailureCount
            prefs[Keys.CURRENT_STREAK] = 0
        }
        return newFailureCount
    }
}
