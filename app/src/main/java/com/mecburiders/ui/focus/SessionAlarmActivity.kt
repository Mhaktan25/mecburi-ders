package com.mecburiders.ui.focus

import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mecburiders.MainActivity
import com.mecburiders.service.FocusForegroundService
import com.mecburiders.ui.theme.AccentAmber
import com.mecburiders.ui.theme.BentoCard
import com.mecburiders.ui.theme.CanvasBone
import com.mecburiders.ui.theme.DangerCrimson
import com.mecburiders.ui.theme.EditorialSans
import com.mecburiders.ui.theme.EditorialSerif
import com.mecburiders.ui.theme.MecburiDersTheme
import com.mecburiders.ui.theme.TextEspresso
import com.mecburiders.ui.theme.TextStone
import kotlinx.coroutines.delay

class SessionAlarmActivity : ComponentActivity() {

    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
        val topicName = intent.getStringExtra(EXTRA_TOPIC_NAME) ?: "Çalışma Oturumu"
        val durationMinutes = intent.getIntExtra(EXTRA_DURATION_MIN, 25)
        val scheduledAtMillis = intent.getLongExtra(EXTRA_SCHEDULED_AT, System.currentTimeMillis())
        val deadlineMillis = intent.getLongExtra(EXTRA_DEADLINE_MILLIS, System.currentTimeMillis() + 600_000L)

        startAlarmSoundAndVibration()

        setContent {
            MecburiDersTheme {
                AlarmFullScreenUi(
                    topicName = topicName,
                    durationMinutes = durationMinutes,
                    deadlineMillis = deadlineMillis,
                    onStartClick = {
                        stopAlarmSoundAndVibration()
                        FocusForegroundService.start(
                            context = this,
                            sessionId = sessionId,
                            topicName = topicName,
                            durationMinutes = durationMinutes,
                            scheduledAtMillis = scheduledAtMillis
                        )
                        val openMain = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(MainActivity.EXTRA_OPEN_FOCUS, true)
                        }
                        startActivity(openMain)
                        finish()
                    },
                    onExpired = {
                        stopAlarmSoundAndVibration()
                        finish()
                    }
                )
            }
        }
    }

    private fun startAlarmSoundAndVibration() {
        try {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(this, alarmUri)?.apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    isLooping = true
                }
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                play()
            }
        } catch (_: Exception) {
        }

        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0)
            )
        } catch (_: Exception) {
        }
    }

    private fun stopAlarmSoundAndVibration() {
        try {
            ringtone?.stop()
            vibrator?.cancel()
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        stopAlarmSoundAndVibration()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_TOPIC_NAME = "extra_topic_name"
        const val EXTRA_DURATION_MIN = "extra_duration_min"
        const val EXTRA_SCHEDULED_AT = "extra_scheduled_at"
        const val EXTRA_DEADLINE_MILLIS = "extra_deadline_millis"
    }
}

@Composable
private fun AlarmFullScreenUi(
    topicName: String,
    durationMinutes: Int,
    deadlineMillis: Long,
    onStartClick: () -> Unit,
    onExpired: () -> Unit
) {
    var remainingSec by remember {
        mutableLongStateOf(((deadlineMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L))
    }

    LaunchedEffect(deadlineMillis) {
        while (remainingSec > 0L) {
            delay(1000L)
            remainingSec = ((deadlineMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
        }
        onExpired()
    }

    val min = remainingSec / 60
    val sec = remainingSec % 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasBone)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Alarm,
            contentDescription = null,
            tint = DangerCrimson,
            modifier = Modifier.size(60.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "MECBURİ DERS VAKTİ",
            style = MaterialTheme.typography.labelMedium,
            color = DangerCrimson,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = topicName,
            fontFamily = EditorialSerif,
            fontSize = 32.sp,
            color = TextEspresso,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Hedef Süre: $durationMinutes dakika",
            style = MaterialTheme.typography.bodyLarge,
            color = TextStone
        )
        Spacer(modifier = Modifier.height(28.dp))

        BentoCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "BAŞLATMAK İÇİN KALAN TOLERANS",
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "%02d:%02d".format(min, sec),
                    fontFamily = EditorialSans,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextEspresso
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onStartClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentAmber,
                contentColor = Color.White
            )
        ) {
            Text(
                text = "OTURUMU BAŞLAT",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
