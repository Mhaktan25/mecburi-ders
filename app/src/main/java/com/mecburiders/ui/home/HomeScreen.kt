package com.mecburiders.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mecburiders.data.local.entity.StudySessionEntity
import com.mecburiders.ui.theme.AccentAmber
import com.mecburiders.ui.theme.CardElevated
import com.mecburiders.ui.theme.DangerRed
import com.mecburiders.ui.theme.DangerSurface
import com.mecburiders.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddSessionClick: () -> Unit,
    onEditSessionClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Mecburi Ders",
                        style = MaterialTheme.typography.headlineMedium
                    )
                },
                actions = {
                    StreakBadge(streak = state.currentStreak)
                    Spacer(modifier = Modifier.width(12.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddSessionClick,
                containerColor = AccentAmber,
                contentColor = Color(0xFF1A1200),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Oturum Ekle", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                NextSessionHeroCard(nextSession = state.nextSession)
            }

            item {
                Text(
                    text = "Bugünün Oturumları (${state.todaySessions.size})",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (state.todaySessions.isEmpty()) {
                item {
                    EmptyStateCard(
                        text = "Bugün için planlanmış oturum yok. Sağ alttan yeni oturum ekle."
                    )
                }
            } else {
                items(state.todaySessions, key = { it.id }) { session ->
                    SessionCard(
                        session = session,
                        onClick = { onEditSessionClick(session.id) },
                        onToggleActive = { viewModel.toggleSession(session, it) }
                    )
                }
            }

            if (state.otherSessions.isNotEmpty()) {
                item {
                    Text(
                        text = "Diğer Günler (${state.otherSessions.size})",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                items(state.otherSessions, key = { it.id }) { session ->
                    SessionCard(
                        session = session,
                        onClick = { onEditSessionClick(session.id) },
                        onToggleActive = { viewModel.toggleSession(session, it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakBadge(streak: Int) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(CardElevated)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.LocalFireDepartment,
            contentDescription = "Seri",
            tint = AccentAmber,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "$streak Seri",
            style = MaterialTheme.typography.titleMedium,
            color = AccentAmber
        )
    }
}

@Composable
private fun NextSessionHeroCard(nextSession: NextSessionInfo?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardElevated)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = AccentAmber,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "SIRADAKİ OTURUM",
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentAmber
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (nextSession != null) {
                Text(
                    text = nextSession.countdownText,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${nextSession.session.topicName} • ${nextSession.session.formattedTime()} (${nextSession.session.durationMinutes} dk)",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )
            } else {
                Text(
                    text = "Aktif oturum planlanmadı",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Disiplini başlatmak için ilk mecburi çalışma saatini ekle.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: StudySessionEntity,
    onClick: () -> Unit,
    onToggleActive: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = session.formattedTime(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (session.isActive) AccentAmber else TextSecondary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${session.durationMinutes} dk",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = session.topicName,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = session.formatRepeatSummary(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                Switch(
                    checked = session.isActive,
                    onCheckedChange = onToggleActive
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (session.enableAppLock) {
                    PenaltyTag(icon = Icons.Default.Lock, label = "Kilit", isHeavy = false)
                }
                if (session.enableFileDeletion) {
                    PenaltyTag(icon = Icons.Default.DeleteForever, label = "Dosya Silme", isHeavy = true)
                }
                if (session.enableShameSms) {
                    PenaltyTag(icon = Icons.Default.Sms, label = "SMS", isHeavy = true)
                }
                if (!session.enableAppLock && !session.enableFileDeletion && !session.enableShameSms) {
                    Text(
                        text = "Ceza kapalı",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PenaltyTag(icon: ImageVector, label: String, isHeavy: Boolean) {
    val bg = if (isHeavy) DangerSurface else CardElevated
    val fg = if (isHeavy) DangerRed else AccentAmber
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = fg, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EmptyStateCard(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(20.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
    }
}
