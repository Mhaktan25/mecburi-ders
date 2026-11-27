package com.mecburiders.ui.penalty

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mecburiders.MainActivity
import com.mecburiders.ui.theme.ClayButton
import com.mecburiders.ui.theme.ClayCanvas
import com.mecburiders.ui.theme.ClayCard
import com.mecburiders.ui.theme.ClayCoral
import com.mecburiders.ui.theme.ClayIndigo
import com.mecburiders.ui.theme.ClayLavender
import com.mecburiders.ui.theme.ClayTextPrimary
import com.mecburiders.ui.theme.ClayTextSecondary
import com.mecburiders.ui.theme.MecburiDersTheme
import kotlinx.coroutines.delay

class AppLockOverlayActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goHomeScreen()
            }
        })

        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: "Bu Uygulama"
        val lockedUntil = intent.getLongExtra(EXTRA_LOCKED_UNTIL, System.currentTimeMillis() + 60_000L)

        setContent {
            MecburiDersTheme {
                LockOverlayUi(
                    appName = appName,
                    lockedUntilMillis = lockedUntil,
                    onGoHome = { goHomeScreen() },
                    onOpenMecburiDers = {
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }
                        )
                        finish()
                    },
                    onUnlocked = { finish() }
                )
            }
        }
    }

    private fun goHomeScreen() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    companion object {
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_LOCKED_UNTIL = "extra_locked_until"
    }
}

@Composable
private fun LockOverlayUi(
    appName: String,
    lockedUntilMillis: Long,
    onGoHome: () -> Unit,
    onOpenMecburiDers: () -> Unit,
    onUnlocked: () -> Unit
) {
    var remainingSec by remember {
        mutableLongStateOf(((lockedUntilMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L))
    }

    LaunchedEffect(lockedUntilMillis) {
        while (remainingSec > 0L) {
            delay(1000L)
            remainingSec = ((lockedUntilMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
        }
        onUnlocked()
    }

    val hours = remainingSec / 3600
    val minutes = (remainingSec % 3600) / 60
    val seconds = remainingSec % 60
    val countdown = if (hours > 0) "%02d:%02d:%02d".format(hours, minutes, seconds) else "%02d:%02d".format(minutes, seconds)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ClayCanvas)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(ClayCoral.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = ClayCoral,
                modifier = Modifier.size(44.dp)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "UYGULAMA KİLİTLİ",
            style = MaterialTheme.typography.labelMedium,
            color = ClayCoral,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "$appName şu an erişime kapalı",
            style = MaterialTheme.typography.headlineMedium,
            color = ClayTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Başarısız çalışma oturumu nedeniyle otomatik ceza uygulanıyor.",
            style = MaterialTheme.typography.bodyLarge,
            color = ClayTextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        ClayCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = ClayLavender,
            shadowColor = Color(0x408B5CF6)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "KİLİDİN AÇILMASINA KALAN SÜRE",
                    style = MaterialTheme.typography.labelMedium,
                    color = ClayTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = countdown,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ClayTextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        ClayButton(
            text = "Mecburi Ders'e Dön",
            onClick = onOpenMecburiDers,
            containerColor = ClayIndigo,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        ClayButton(
            text = "Ana Ekrana Çık",
            onClick = onGoHome,
            containerColor = ClayCoral,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
