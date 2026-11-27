package com.mecburiders.ui.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mecburiders.ui.theme.ClayButton
import com.mecburiders.ui.theme.ClayCanvas
import com.mecburiders.ui.theme.ClayCard
import com.mecburiders.ui.theme.ClayCoral
import com.mecburiders.ui.theme.ClayIndigo
import com.mecburiders.ui.theme.ClayLavender
import com.mecburiders.ui.theme.ClayMint
import com.mecburiders.ui.theme.ClayTextPrimary
import com.mecburiders.ui.theme.ClayTextSecondary

@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    onDone: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = state.stage == QuizStage.ACTIVE || state.stage == QuizStage.LOADING) {}

    Scaffold(containerColor = ClayCanvas) { innerPadding ->
        when (state.stage) {
            QuizStage.LOADING -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = ClayLavender,
                        shadowColor = Color(0x3D8B5CF6)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = ClayIndigo, strokeWidth = 3.dp)
                            Spacer(modifier = Modifier.height(20.dp))
                            Text("Gemini Notları İnceliyor", style = MaterialTheme.typography.headlineMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = state.loadingStatus,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            QuizStage.ACTIVE -> {
                val question = state.questions.getOrNull(state.currentIndex) ?: return@Scaffold
                val timeProgress = (state.remainingSeconds.toFloat() / state.secondsPerQuestion.coerceAtLeast(1).toFloat())
                    .coerceIn(0f, 1f)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(bottom = innerPadding.calculateBottomPadding())
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "DOĞRULAMA SINAVI • ${state.currentIndex + 1} / ${state.questions.size}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(text = state.topicName, style = MaterialTheme.typography.headlineMedium)
                        }

                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (state.remainingSeconds <= 10) ClayCoral.copy(alpha = 0.16f) else ClayLavender)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = if (state.remainingSeconds <= 10) ClayCoral else ClayIndigo,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${state.remainingSeconds} sn",
                                fontWeight = FontWeight.Bold,
                                color = if (state.remainingSeconds <= 10) ClayCoral else ClayIndigo
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { timeProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = if (state.remainingSeconds <= 10) ClayCoral else ClayIndigo,
                        trackColor = Color.White.copy(alpha = 0.7f)
                    )

                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = ClayLavender,
                        shadowColor = Color(0x3D8B5CF6)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = if (state.fromCache) "YEREL HAVUZDAN" else "GEMİNİ İLE ÜRETİLDİ",
                                style = MaterialTheme.typography.labelMedium,
                                color = ClayIndigo
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = question.entity.questionText,
                                style = MaterialTheme.typography.titleLarge,
                                lineHeight = 26.sp
                            )
                        }
                    }

                    val labels = listOf("A", "B", "C", "D")
                    question.shuffledOptions.forEachIndexed { idx, optionText ->
                        ClayCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { viewModel.submitAnswer(idx) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(ClayLavender),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = labels.getOrElse(idx) { "" },
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ClayIndigo
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = optionText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            QuizStage.RESULT -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(bottom = innerPadding.calculateBottomPadding()),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        ClayCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = if (state.passed) ClayMint else Color(0xFFFFF1F2),
                            shadowColor = if (state.passed) Color(0x3822C55E) else Color(0x38F43F5E)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = if (state.passed) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                                    contentDescription = null,
                                    tint = if (state.passed) Color(0xFF15803D) else ClayCoral,
                                    modifier = Modifier.size(60.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "%${state.scorePercent}",
                                    fontSize = 46.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ClayTextPrimary
                                )
                                Text(
                                    text = if (state.passed) "Doğrulama Geçildi" else "Doğrulama Başarısız",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = if (state.passed) Color(0xFF15803D) else ClayCoral
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = state.penaltyTierNotice,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    color = if (state.passed) Color(0xFF15803D) else ClayCoral
                                )
                            }
                        }
                    }

                    item {
                        Text("Soru Özeti ve Slayt Kaynakları", style = MaterialTheme.typography.headlineMedium)
                    }

                    itemsIndexed(state.reviews) { index, review ->
                        ClayCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("SORU ${index + 1}", style = MaterialTheme.typography.labelMedium)
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (review.isCorrect) ClayMint else ClayCoral.copy(alpha = 0.14f))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Sayfa ${review.sourcePageNumber}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (review.isCorrect) Color(0xFF15803D) else ClayCoral
                                        )
                                    }
                                }
                                Text(text = review.questionText, style = MaterialTheme.typography.titleMedium)
                                if (!review.isCorrect) {
                                    Text(
                                        text = "Senin cevabın: ${review.selectedOptionText ?: "Süre doldu"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ClayCoral
                                    )
                                }
                                Text(
                                    text = "Doğru cevap: ${review.correctOptionText}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF15803D),
                                    fontWeight = FontWeight.Bold
                                )
                                if (review.sourceSnippet.isNotBlank()) {
                                    Text(
                                        text = "Slayt kanıtı: ${review.sourceSnippet}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ClayTextSecondary
                                    )
                                }
                            }
                        }
                    }

                    item {
                        ClayButton(
                            text = "Ana Ekrana Dön",
                            onClick = onDone,
                            containerColor = ClayIndigo,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            QuizStage.OFFLINE_COMPLETED -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ClayCard(modifier = Modifier.fillMaxWidth(), containerColor = ClayLavender) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = ClayIndigo,
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text("Sınavsız Tamamlandı", style = MaterialTheme.typography.headlineMedium)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = state.offlineReason,
                                style = MaterialTheme.typography.bodyLarge,
                                color = ClayTextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            ClayButton(
                                text = "Ana Ekrana Dön",
                                onClick = onDone,
                                containerColor = ClayIndigo,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
