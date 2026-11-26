package com.mecburiders.ui.home

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mecburiders.data.local.entity.StudySessionEntity
import com.mecburiders.service.FocusForegroundService
import com.mecburiders.service.FocusPhase
import com.mecburiders.service.FocusStateHolder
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
    onEditSessionClick: (Long) -> Unit,
    onOpenFocusScreen: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusState by FocusStateHolder.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var permissionRefreshTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        permissionRefreshTick++
    }

    val missingPermissions = remember(permissionRefreshTick) {
        checkStage2Permissions(context)
    }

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
            if (focusState.phase == FocusPhase.RUNNING) {
                item {
                    Button(
                        onClick = onOpenFocusScreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                    ) {
                        Text("Aktif Odak Oturumuna Dön (${focusState.topicName})", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (missingPermissions.isNotEmpty()) {
                item {
                    PermissionsBanner(
                        missing = missingPermissions,
                        onGrantClick = { perm ->
                            when (perm) {
                                Stage2Permission.NOTIFICATIONS -> {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                Stage2Permission.EXACT_ALARM -> {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        context.startActivity(
                                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                        )
                                    }
                                }
                                Stage2Permission.FULL_SCREEN_INTENT -> {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                        context.startActivity(
                                            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                        )
                                    }
                                }
                                Stage2Permission.BATTERY_OPTIMIZATION -> {
                                    @SuppressLint("BatteryLife")
                                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                }
                            }
                        }
                    )
                }
            }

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
                        onToggleActive = { viewModel.toggleSession(session, it) },
                        onStartNow = {
                            FocusForegroundService.start(
                                context = context,
                                sessionId = session.id,
                                topicName = session.topicName,
                                durationMinutes = session.durationMinutes
                            )
                            onOpenFocusScreen()
                        }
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
                        onToggleActive = { viewModel.toggleSession(session, it) },
                        onStartNow = {
                            FocusForegroundService.start(
                                context = context,
                                sessionId = session.id,
                                topicName = session.topicName,
                                durationMinutes = session.durationMinutes
                            )
                            onOpenFocusScreen()
                        }
                    )
                }
            }
        }
    }
}

private enum class Stage2Permission(val title: String, val desc: String) {
    NOTIFICATIONS("Bildirim İzni", "Alarm ve uygulamadan çıkış uyarıları için gerekli."),
    EXACT_ALARM("Tam Zamanlı Alarm", "Oturumun tam dakikasında başlaması için gerekli."),
    FULL_SCREEN_INTENT("Tam Ekran Alarm", "Ekran kilitliyken alarm ekranının açılması için gerekli."),
    BATTERY_OPTIMIZATION("Pil Optimizasyonu Muafiyeti", "Arka planda sayacın durdurulmaması için gerekli.")
}

private fun checkStage2Permissions(context: Context): List<Stage2Permission> {
    val missing = mutableListOf<Stage2Permission>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) missing.add(Stage2Permission.NOTIFICATIONS)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val am = context.getSystemService(AlarmManager::class.java)
        if (am?.canScheduleExactAlarms() != true) {
            missing.add(Stage2Permission.EXACT_ALARM)
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm?.canUseFullScreenIntent() != true) {
            missing.add(Stage2Permission.FULL_SCREEN_INTENT)
        }
    }
    val pm = context.getSystemService(PowerManager::class.java)
    if (pm?.isIgnoringBatteryOptimizations(context.packageName) != true) {
        missing.add(Stage2Permission.BATTERY_OPTIMIZATION)
    }
    return missing
}

@Composable
private fun PermissionsBanner(
    missing: List<Stage2Permission>,
    onGrantClick: (Stage2Permission) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DangerSurface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = DangerRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Eksik İzinler (${missing.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = DangerRed
                )
            }
            missing.forEach { perm ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(perm.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        Text(perm.desc, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFFB4B5))
                    }
                    OutlinedButton(onClick = { onGrantClick(perm) }) {
                        Text("İzin Ver", color = AccentAmber)
                    }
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
    onToggleActive: (Boolean) -> Unit,
    onStartNow: () -> Unit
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (session.enableAppLock) {
                        PenaltyTag(icon = Icons.Default.Lock, label = "Kilit", isHeavy = false)
                    }
                    if (session.enableFileDeletion) {
                        PenaltyTag(icon = Icons.Default.DeleteForever, label = "Silme", isHeavy = true)
                    }
                    if (session.enableShameSms) {
                        PenaltyTag(icon = Icons.Default.Sms, label = "SMS", isHeavy = true)
                    }
                }

                OutlinedButton(
                    onClick = onStartNow,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Şimdi Başlat", color = AccentAmber)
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
