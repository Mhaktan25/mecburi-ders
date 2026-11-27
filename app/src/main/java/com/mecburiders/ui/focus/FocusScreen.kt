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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.mecburiders.ui.theme.ClayButton
import com.mecburiders.ui.theme.ClayCanvas
import com.mecburiders.ui.theme.ClayCard
import com.mecburiders.ui.theme.ClayCoral
import com.mecburiders.ui.theme.ClayIndigo
import com.mecburiders.ui.theme.ClayLavender
import com.mecburiders.ui.theme.ClayTextPrimary
import com.mecburiders.ui.theme.ClayTextSecondary
import kotlinx.coroutines.launch

@Composable
fun FocusScreen(
    onProceedToQuiz: (Long) -> Unit,
    onFinishToHome: () -> Unit
) {
    val state by FocusStateHolder.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.phase, state.sessionId) {
        if (state.phase == FocusPhase.READY_FOR_QUIZ && state.sessionId > 0L) {
            onProceedToQuiz(state.sessionId)
        }
    }

    BackHandler(enabled = state.phase == FocusPhase.RUNNING) {
        scope.launch {
            snackbarHostState.showSnackbar("Odak oturumu aktif! Uygulamadan çıkarsan ceza sayacı başlar.")
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = ClayCanvas
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(22.dp),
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
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(ClayLavender),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockClock,
                                contentDescription = null,
                                tint = ClayIndigo,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Text("ODAK MODU AKTİF", style = MaterialTheme.typography.labelMedium, color = ClayIndigo)
                        Text(
                            text = state.topicName,
                            style = MaterialTheme.typography.headlineLarge,
                            textAlign = TextAlign.Center
                        )

                        ClayCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = ClayLavender,
                            shadowColor = Color(0x3D8B5CF6)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = formatTimer(state.remainingSeconds),
                                    fontSize = 60.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ClayTextPrimary
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                LinearProgressIndicator(
                                    progress = { progress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(CircleShape),
                                    color = ClayIndigo,
                                    trackColor = Color.White.copy(alpha = 0.7f)
                                )
                            }
                        }

                        if (state.leftAppSeconds > 0) {
                            ClayCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = Color(0xFFFFF1F2),
                                shadowColor = Color(0x33F43F5E)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = ClayCoral)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Ayrılma Süresi: ${state.leftAppSeconds} / ${state.leaveToleranceSeconds} sn",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ClayCoral
                                    )
                                    Text(
                                        text = "Süre dolarsa oturum otomatik BAŞARISIZ sayılır ve ceza uygulanır.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ClayCoral,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Başka uygulamaya geçersen ayrılma sayacı başlar.\nEkranı kilitleyerek notlarından çalışabilirsin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ClayTextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                FocusPhase.READY_FOR_QUIZ -> {
                    Text("Doğrulama sınavı hazırlanıyor...", style = MaterialTheme.typography.titleLarge)
                }

                FocusPhase.FAILED_LEFT_APP -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Error,
                            contentDescription = null,
                            tint = ClayCoral,
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Oturum Başarısız", style = MaterialTheme.typography.headlineLarge, color = ClayCoral)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = state.resultMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(28.dp))
                        ClayButton(
                            text = "Ana Ekrana Dön",
                            onClick = {
                                FocusStateHolder.resetToIdle()
                                onFinishToHome()
                            },
                            containerColor = ClayIndigo,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                FocusPhase.IDLE -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Aktif odak oturumu yok.", style = MaterialTheme.typography.titleLarge, color = ClayTextSecondary)
                        Spacer(modifier = Modifier.height(18.dp))
                        ClayButton(
                            text = "Ana Ekrana Dön",
                            onClick = onFinishToHome,
                            containerColor = ClayIndigo
                        )
                    }
                }
            }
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
