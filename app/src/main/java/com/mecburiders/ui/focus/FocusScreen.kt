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
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.mecburiders.ui.theme.AccentAmber
import com.mecburiders.ui.theme.BentoCard
import com.mecburiders.ui.theme.CanvasBone
import com.mecburiders.ui.theme.DangerCrimson
import com.mecburiders.ui.theme.DangerSoftBg
import com.mecburiders.ui.theme.EditorialSans
import com.mecburiders.ui.theme.EditorialSerif
import com.mecburiders.ui.theme.TextEspresso
import com.mecburiders.ui.theme.TextStone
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
        containerColor = CanvasBone
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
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
                        Icon(
                            imageVector = Icons.Default.LockClock,
                            contentDescription = null,
                            tint = AccentAmber,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "ODAK MODU AKTİF",
                            style = MaterialTheme.typography.labelMedium,
                            color = AccentAmber,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = state.topicName,
                            fontFamily = EditorialSerif,
                            fontSize = 28.sp,
                            color = TextEspresso,
                            textAlign = TextAlign.Center
                        )

                        BentoCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = formatTimer(state.remainingSeconds),
                                    fontFamily = EditorialSans,
                                    fontSize = 60.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextEspresso
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                LinearProgressIndicator(
                                    progress = { progress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = AccentAmber,
                                    trackColor = CanvasBone
                                )
                            }
                        }

                        if (state.leftAppSeconds > 0) {
                            BentoCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(DangerSoftBg)
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = DangerCrimson)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "Ayrılma Süresi: ${state.leftAppSeconds} / ${state.leaveToleranceSeconds} sn",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DangerCrimson
                                    )
                                    Text(
                                        text = "Süre dolarsa oturum otomatik BAŞARISIZ sayılır.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DangerCrimson,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Başka uygulamaya geçersen ayrılma sayacı başlar.\nEkranı kilitleyerek notlarından çalışabilirsin.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextStone,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                FocusPhase.READY_FOR_QUIZ -> {
                    Text(
                        text = "Doğrulama sınavı hazırlanıyor...",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextEspresso
                    )
                }

                FocusPhase.FAILED_LEFT_APP -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = null,
                            tint = DangerCrimson,
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Oturum Başarısız",
                            fontFamily = EditorialSerif,
                            fontSize = 30.sp,
                            color = DangerCrimson
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = state.resultMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(28.dp))
                        Button(
                            onClick = {
                                FocusStateHolder.resetToIdle()
                                onFinishToHome()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentAmber,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Ana Ekrana Dön")
                        }
                    }
                }

                FocusPhase.IDLE -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Aktif odak oturumu yok.",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextStone
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onFinishToHome,
                            colors = ButtonDefaults.buttonColors(containerColor = AccentAmber, contentColor = Color.White)
                        ) {
                            Text("Ana Ekrana Dön")
                        }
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
