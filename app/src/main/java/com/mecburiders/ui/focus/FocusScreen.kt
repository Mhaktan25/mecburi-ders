package com.mecburiders.ui.focus

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mecburiders.service.FocusPhase
import com.mecburiders.service.FocusStateHolder
import com.mecburiders.ui.theme.AccentAmber
import com.mecburiders.ui.theme.CardElevated
import com.mecburiders.ui.theme.DangerRed
import com.mecburiders.ui.theme.DangerSurface
import com.mecburiders.ui.theme.PureBlack
import com.mecburiders.ui.theme.SuccessGreen
import com.mecburiders.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun FocusScreen(
    onFinishToHome: () -> Unit
) {
    val state by FocusStateHolder.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Odak aktifken geri tuşuyla çıkışı engelle
    BackHandler(enabled = state.phase == FocusPhase.RUNNING) {
        scope.launch {
            snackbarHostState.showSnackbar("Odak oturumu aktif! Uygulamadan çıkarsan ceza sayacı başlar.")
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = PureBlack
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            when (state.phase) {
                FocusPhase.RUNNING -> {
                    val progress = if (state.totalSeconds > 0) {
                        1f - (state.remainingSeconds.toFloat() / state.totalSeconds.toFloat())
                    } else 0f

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LockClock,
                            contentDescription = null,
                            tint = AccentAmber,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "ODAK MODU AKTİF",
                            style = MaterialTheme.typography.labelLarge,
                            color = AccentAmber
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.topicName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(36.dp))

                        Text(
                            text = formatTimer(state.remainingSeconds),
                            fontSize = 64.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = AccentAmber,
                            trackColor = CardElevated
                        )

                        Spacer(modifier = Modifier.height(32.dp))

                        if (state.leftAppSeconds > 0) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = DangerSurface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = DangerRed
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Uygulamadan Ayrılma Süresi: ${state.leftAppSeconds} / ${state.leaveToleranceSeconds} sn",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DangerRed,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Süre dolarsa oturum otomatik BAŞARISIZ sayılır.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFFFB4B5),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Başka bir uygulamaya geçersen ayrılma sayacı başlar.\nEkranı kilitleyerek notlarından çalışabilirsin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                FocusPhase.COMPLETED_SUCCESS -> {
                    ResultContent(
                        isSuccess = true,
                        title = "OTURUM TAMAMLANDI",
                        message = state.resultMessage,
                        onBackHome = {
                            FocusStateHolder.resetToIdle()
                            onFinishToHome()
                        }
                    )
                }

                FocusPhase.FAILED_LEFT_APP -> {
                    ResultContent(
                        isSuccess = false,
                        title = "OTURUM BAŞARISIZ",
                        message = state.resultMessage,
                        onBackHome = {
                            FocusStateHolder.resetToIdle()
                            onFinishToHome()
                        }
                    )
                }

                FocusPhase.IDLE -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Aktif odak oturumu bulunmuyor.",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(onClick = onFinishToHome) {
                            Text("Ana Ekrana Dön")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultContent(
    isSuccess: Boolean,
    title: String,
    message: String,
    onBackHome: () -> Unit
) {
    val accent = if (isSuccess) SuccessGreen else DangerRed
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(80.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = accent
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(36.dp))
        Button(
            onClick = onBackHome,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentAmber,
                contentColor = Color(0xFF1A1200)
            )
        ) {
            Text("Ana Ekrana Dön", style = MaterialTheme.typography.labelLarge)
        }
    }
}

private fun formatTimer(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val hours = safe / 3600
    val minutes = (safe % 3600) / 60
    val seconds = safe % 60
    return if (hours > 0) {
        "%02d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
