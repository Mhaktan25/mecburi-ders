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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddSessionClick: () -> Unit,
    onEditSessionClick: (Long) -> Unit,
    onOpenFocusScreen: () -> Unit,
    onOpenQuizScreen: (Long) -> Unit,
    onOpenSettingsClick: () -> Unit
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
        containerColor = CanvasBone
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Editorial Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = state.greeting.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextStone
                        )
                        Text(
                            text = "Mecburi Ders",
                            fontFamily = EditorialSerif,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Normal,
                            color = TextEspresso
                        )
                    }

                    IconButton(
                        onClick = onOpenSettingsClick,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SurfaceOffWhite)
                            .border(1.dp, BorderWarm, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ayarlar",
                            tint = TextEspresso
                        )
                    }
                }
            }

            // Aktif odak varsa üstte tek tık dönüş çubuğu
            if (focusState.phase == FocusPhase.RUNNING || focusState.phase == FocusPhase.READY_FOR_QUIZ) {
                item {
                    Button(
                        onClick = onOpenFocusScreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentAmber,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (focusState.phase == FocusPhase.READY_FOR_QUIZ) {
                                "Doğrulama Sınavına Gir (${focusState.topicName})"
                            } else {
                                "Aktif Odak Oturumuna Dön (${focusState.topicName})"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 2. BENTO ROW 1 (col-span-2): Highlight Hero Card (#EBE6DD)
            item {
                NextSessionHeroCard(nextSession = state.nextSession)
            }

            // 3. BENTO ROW 2 (2 x col-span-1): Yan yana 2 mikro veri kartı (gap = 12dp)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Sol Kart: Seri (Streak)
                    BentoCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("SERİ", style = MaterialTheme.typography.labelMedium)
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (state.currentStreak > 0) ForestSoftBg else HighlightSand)
                                        .padding(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = if (state.currentStreak > 0) AccentForest else TextStone,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "${state.currentStreak}",
                                fontFamily = EditorialSans,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextEspresso
                            )
                            Text(
                                text = if (state.consecutiveFailures > 0) {
                                    "Üst üste ${state.consecutiveFailures} hata"
                                } else {
                                    "Kesintisiz oturum"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (state.consecutiveFailures > 0) DangerCrimson else TextStone
                            )
                        }
                    }

                    // Sağ Kart: Gemini & Soru Havuzu
                    BentoCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = onOpenSettingsClick
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("HAVUZ", style = MaterialTheme.typography.labelMedium)
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (state.hasGeminiKey) ForestSoftBg else DangerSoftBg)
                                        .padding(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (state.hasGeminiKey) Icons.Default.CheckCircle else Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (state.hasGeminiKey) AccentForest else DangerCrimson,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "${state.totalPoolQuestions}",
                                fontFamily = EditorialSans,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextEspresso
                            )
                            Text(
                                text = if (state.hasGeminiKey) "Gemini hazır" else "API anahtarı gir",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (state.hasGeminiKey) AccentForest else DangerCrimson
                            )
                        }
                    }
                }
            }

            // 4. BENTO ROW 3 (col-span-2): Yatay Aksiyon Kartı
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Yeni Oturum Planla",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Saat, PDF aralığı ve ceza kurallarını belirle",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Button(
                            onClick = onAddSessionClick,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentAmber,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ekle")
                        }
                    }
                }
            }

            // Eksik izinler varsa kompakt editoryal uyarı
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

            // 5. Bugünün Oturumları
            item {
                Text(
                    text = "Bugünün Programı (${state.todaySessions.size})",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (state.todaySessions.isEmpty()) {
                item {
                    BentoCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Bugün için planlanmış oturum yok. Yukarıdan yeni bir oturum ekle.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextStone,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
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
                        },
                        onQuickQuizTest = { onOpenQuizScreen(session.id) }
                    )
                }
            }

            if (state.otherSessions.isNotEmpty()) {
                item {
                    Text(
                        text = "Diğer Günler (${state.otherSessions.size})",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(top = 8.dp)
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
                        },
                        onQuickQuizTest = { onOpenQuizScreen(session.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun NextSessionHeroCard(nextSession: NextSessionInfo?) {
    BentoCard(
        modifier = Modifier.fillMaxWidth(),
        highlighted = true
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "SIRADAKİ OTURUM",
                style = MaterialTheme.typography.labelMedium,
                color = TextStone
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (nextSession != null) {
                Text(
                    text = nextSession.countdownText,
                    fontFamily = EditorialSans,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextEspresso
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = nextSession.session.topicName,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${nextSession.session.formattedTime()} • ${nextSession.session.durationMinutes} dk" +
                        if (nextSession.session.hasPdf()) " • PDF bağlı" else " • PDF yok",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Text(
                    text = "Planlanmış oturum yok",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "İlk mecburi çalışma saatini eklediğinde geri sayım burada başlar.",
                    style = MaterialTheme.typography.bodyMedium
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
    onStartNow: () -> Unit,
    onQuickQuizTest: () -> Unit
) {
    BentoCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = session.formattedTime(),
                            fontFamily = EditorialSans,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (session.isActive) TextEspresso else TextStone
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${session.durationMinutes} dk",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = session.topicName,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = session.formatRepeatSummary(),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Switch(
                    checked = session.isActive,
                    onCheckedChange = onToggleActive,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AccentAmber,
                        uncheckedThumbColor = TextStone,
                        uncheckedTrackColor = HighlightSand,
                        uncheckedBorderColor = BorderWarm
                    )
                )
            }

            if (session.hasPdf()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ForestSoftBg)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = AccentForest,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${session.pdfName ?: "PDF"} (s. ${session.pdfStartPage ?: 1}-${session.pdfEndPage ?: 1})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AccentForest,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onStartNow,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentAmber,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Odak Başlat")
                }

                if (session.hasPdf()) {
                    OutlinedButton(
                        onClick = onQuickQuizTest,
                        modifier = Modifier.defaultMinSize(minHeight = 46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Icon(Icons.Default.Quiz, contentDescription = null, tint = TextEspresso, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Sınav Testi", color = TextEspresso)
                    }
                }
            }
        }
    }
}

@Composable
private fun PenaltyTag(icon: ImageVector, label: String, isHeavy: Boolean) {
    val bg = if (isHeavy) DangerSoftBg else HighlightSand
    val fg = if (isHeavy) DangerCrimson else TextStone
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

private enum class Stage2Permission(val title: String, val desc: String) {
    NOTIFICATIONS("Bildirim İzni", "Alarm ve çıkış uyarıları için gerekli."),
    EXACT_ALARM("Tam Zamanlı Alarm", "Oturumun tam dakikasında başlaması için."),
    FULL_SCREEN_INTENT("Tam Ekran Alarm", "Kilit ekranında alarm açılması için."),
    BATTERY_OPTIMIZATION("Pil Muafiyeti", "Sayacın arka planda kapanmaması için.")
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
    BentoCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DangerSoftBg)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = DangerCrimson)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Eksik İzinler (${missing.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = DangerCrimson
                )
            }
            missing.forEach { perm ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(perm.title, style = MaterialTheme.typography.titleMedium)
                        Text(perm.desc, style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(
                        onClick = { onGrantClick(perm) },
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DangerCrimson)
                    ) {
                        Text("İzin Ver", color = DangerCrimson)
                    }
                }
            }
        }
    }
}
