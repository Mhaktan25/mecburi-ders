package com.mecburiders.ui.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.mecburiders.ui.theme.AccentAmber
import com.mecburiders.ui.theme.AccentForest
import com.mecburiders.ui.theme.BentoCard
import com.mecburiders.ui.theme.BorderWarm
import com.mecburiders.ui.theme.CanvasBone
import com.mecburiders.ui.theme.DangerCrimson
import com.mecburiders.ui.theme.DangerSoftBg
import com.mecburiders.ui.theme.EditorialSans
import com.mecburiders.ui.theme.EditorialSerif
import com.mecburiders.ui.theme.ForestSoftBg
import com.mecburiders.ui.theme.HighlightSand
import com.mecburiders.ui.theme.SurfaceOffWhite
import com.mecburiders.ui.theme.TextEspresso
import com.mecburiders.ui.theme.TextStone

@Composable
fun QuizScreen(
    viewModel: QuizViewModel,
    onDone: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = state.stage == QuizStage.ACTIVE || state.stage == QuizStage.LOADING) {}

    Scaffold(containerColor = CanvasBone) { innerPadding ->
        when (state.stage) {
            QuizStage.LOADING -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = AccentAmber, strokeWidth = 3.dp)
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Gemini Notları İnceliyor",
                            fontFamily = EditorialSerif,
                            fontSize = 26.sp,
                            color = TextEspresso
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.loadingStatus,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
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
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "DOĞRULAMA SINAVI • ${state.currentIndex + 1} / ${state.questions.size}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            Text(
                                text = state.topicName,
                                fontFamily = EditorialSerif,
                                fontSize = 22.sp,
                                color = TextEspresso
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (state.remainingSeconds <= 10) DangerSoftBg else HighlightSand)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = if (state.remainingSeconds <= 10) DangerCrimson else TextEspresso,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${state.remainingSeconds} sn",
                                fontFamily = EditorialSans,
                                fontWeight = FontWeight.Bold,
                                color = if (state.remainingSeconds <= 10) DangerCrimson else TextEspresso
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { timeProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (state.remainingSeconds <= 10) DangerCrimson else AccentAmber,
                        trackColor = HighlightSand
                    )

                    BentoCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = if (state.fromCache) "YEREL HAVUZDAN" else "GEMİNİ İLE ÜRETİLDİ",
                                style = MaterialTheme.typography.labelMedium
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
                        OutlinedButton(
                            onClick = { viewModel.submitAnswer(idx) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 60.dp),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, BorderWarm),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = SurfaceOffWhite),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(HighlightSand),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = labels.getOrElse(idx) { "" },
                                        fontWeight = FontWeight.Bold,
                                        color = TextEspresso
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = optionText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextEspresso,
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
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        BentoCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = if (state.passed) Icons.Default.CheckCircle else Icons.Default.Error,
                                    contentDescription = null,
                                    tint = if (state.passed) AccentForest else DangerCrimson,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "%${state.scorePercent}",
                                    fontFamily = EditorialSans,
                                    fontSize = 44.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextEspresso
                                )
                                Text(
                                    text = if (state.passed) "Doğrulama Geçildi" else "Doğrulama Başarısız",
                                    fontFamily = EditorialSerif,
                                    fontSize = 24.sp,
                                    color = if (state.passed) AccentForest else DangerCrimson
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = state.penaltyTierNotice,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    color = if (state.passed) AccentForest else DangerCrimson
                                )
                            }
                        }
                    }

                    item {
                        Text("Soru Özeti ve PDF Sayfa Kaynakları", style = MaterialTheme.typography.headlineMedium)
                    }

                    itemsIndexed(state.reviews) { index, review ->
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "SORU ${index + 1}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (review.isCorrect) ForestSoftBg else DangerSoftBg)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "Kaynak: Sayfa ${review.sourcePageNumber}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (review.isCorrect) AccentForest else DangerCrimson
                                        )
                                    }
                                }
                                Text(text = review.questionText, style = MaterialTheme.typography.titleMedium)
                                if (!review.isCorrect) {
                                    Text(
                                        text = "Senin cevabın: ${review.selectedOptionText ?: "Süre doldu"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = DangerCrimson
                                    )
                                }
                                Text(
                                    text = "Doğru cevap: ${review.correctOptionText}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AccentForest,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (review.sourceSnippet.isNotBlank()) {
                                    Text(
                                        text = "Slayt kanıtı: ${review.sourceSnippet}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextStone
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = onDone,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentAmber,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Ana Ekrana Dön", style = MaterialTheme.typography.labelLarge)
                        }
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
                    BentoCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = TextStone,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Sınavsız Tamamlandı",
                                fontFamily = EditorialSerif,
                                fontSize = 26.sp,
                                color = TextEspresso
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = state.offlineReason,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextStone,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = onDone,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentAmber,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Ana Ekrana Dön")
                            }
                        }
                    }
                }
            }
        }
    }
}
