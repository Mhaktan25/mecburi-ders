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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.mecburiders.ui.penalty.isAccessibilityServiceEnabled
import com.mecburiders.ui.theme.ClayButton
import com.mecburiders.ui.theme.ClayCanvas
import com.mecburiders.ui.theme.ClayCard
import com.mecburiders.ui.theme.ClayCoral
import com.mecburiders.ui.theme.ClayIndigo
import com.mecburiders.ui.theme.ClayLavender
import com.mecburiders.ui.theme.ClayMint
import com.mecburiders.ui.theme.ClayMintSoft
import com.mecburiders.ui.theme.ClayPinkSoft
import com.mecburiders.ui.theme.ClayShadowMint
import com.mecburiders.ui.theme.ClayShadowPink
import com.mecburiders.ui.theme.ClaySurface
import com.mecburiders.ui.theme.ClayTextPrimary
import com.mecburiders.ui.theme.ClayTextSecondary

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddSessionClick: () -> Unit,
    onEditSessionClick: (Long) -> Unit,
    onOpenFocusScreen: () -> Unit,
    onOpenQuizScreen: (Long) -> Unit,
    onOpenPenaltySetup: () -> Unit,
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
        checkAllPermissions(context)
    }

    Scaffold(containerColor = ClayCanvas) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header + 3D Kabarık Pastel Pembe Profil Avatarı
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = state.greeting.uppercase(),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "Mecburi Ders",
                            style = MaterialTheme.typography.displaySmall
                        )
                    }

                    ClayCard(
                        modifier = Modifier.size(54.dp),
                        containerColor = ClayLavender,
                        shadowColor = ClayShadowPink,
                        cornerRadius = 27.dp,
                        onClick = onOpenSettingsClick
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Ayarlar",
                                tint = ClayCoral,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            if (focusState.phase == FocusPhase.RUNNING || focusState.phase == FocusPhase.READY_FOR_QUIZ) {
                item {
                    ClayButton(
                        text = if (focusState.phase == FocusPhase.READY_FOR_QUIZ) {
                            "Doğrulama Sınavına Gir (${focusState.topicName})"
                        } else {
                            "Aktif Odak Oturumuna Dön (${focusState.topicName})"
                        },
                        onClick = onOpenFocusScreen,
                        containerColor = ClayCoral,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 2. BENTO ROW 1 (col-span-2): Yoğun Pastel Pembe Hero Kartı
            item {
                NextSessionHeroCard(nextSession = state.nextSession)
            }

            // 3. BENTO ROW 2 (2 x col-span-1): Pastel Mint & Pastel Pembe Kare Veri Kartları
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Sol Kart: Pastel Mint -> Seri & Soru Havuzu
                    ClayCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        containerColor = ClayMint,
                        shadowColor = ClayShadowMint
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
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
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(ClayPinkSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = ClayCoral,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "${state.currentStreak}",
                                fontSize = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ClayTextPrimary
                            )
                            Text(
                                text = if (state.consecutiveFailures > 0) {
                                    "Üst üste ${state.consecutiveFailures} hata"
                                } else {
                                    "${state.totalPoolQuestions} hazır soru"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (state.consecutiveFailures > 0) ClayCoral else ClayTextSecondary
                            )
                        }
                    }

                    // Sağ Kart: Pastel Pembe -> Ceza Kurulumu (Kilit + SMS)
                    ClayCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        containerColor = ClayLavender,
                        shadowColor = ClayShadowPink,
                        onClick = onOpenPenaltySetup
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("CEZALAR", style = MaterialTheme.typography.labelMedium)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(ClayMintSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Gavel,
                                        contentDescription = null,
                                        tint = ClayIndigo,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (state.activeLockedAppCount > 0) {
                                    "${state.activeLockedAppCount}"
                                } else {
                                    "${state.targetLockedAppCount}+${state.activeSmsTemplateCount}"
                                },
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ClayTextPrimary
                            )
                            Text(
                                text = if (state.activeLockedAppCount > 0) {
                                    "Uygulama kilitli!"
                                } else {
                                    "Kilit & SMS kur"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (state.activeLockedAppCount > 0) ClayCoral else ClayIndigo
                            )
                        }
                    }
                }
            }

            // 4. BENTO ROW 3 (col-span-2): Pastel Mint Yatay Aksiyon Kartı
            item {
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = ClayMintSoft,
                    shadowColor = ClayShadowMint
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Yeni Oturum Planla", style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Saat, PDF ve ceza kurallarını belirle",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        ClayButton(
                            text = "Ekle",
                            icon = Icons.Rounded.Add,
                            onClick = onAddSessionClick,
                            containerColor = ClayCoral
                        )
                    }
                }
            }

            if (missingPermissions.isNotEmpty()) {
                item {
                    PermissionsClayBanner(
                        missing = missingPermissions,
                        onGrantClick = { perm ->
                            when (perm) {
                                Stage4Permission.NOTIFICATIONS -> {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                Stage4Permission.EXACT_ALARM -> {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        context.startActivity(
                                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                        )
                                    }
                                }
                                Stage4Permission.FULL_SCREEN_INTENT -> {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                        context.startActivity(
                                            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                        )
                                    }
                                }
                                Stage4Permission.BATTERY_OPTIMIZATION -> {
                                    @SuppressLint("BatteryLife")
                                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                }
                                Stage4Permission.ACCESSIBILITY -> {
                                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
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
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (state.todaySessions.isEmpty()) {
                item {
                    ClayCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Bugün için planlanmış oturum yok. Yukarıdan yeni bir oturum ekle.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = ClayTextSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(state.todaySessions, key = { it.id }) { session ->
                    SessionClayCard(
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
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(state.otherSessions, key = { it.id }) { session ->
                    SessionClayCard(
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
    ClayCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = ClayLavender,
        shadowColor = ClayShadowPink
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "SIRADAKİ OTURUM",
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (nextSession != null) {
                Text(
                    text = nextSession.countdownText,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ClayTextPrimary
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
private fun SessionClayCard(
    session: StudySessionEntity,
    onClick: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onStartNow: () -> Unit,
    onQuickQuizTest: () -> Unit
) {
    ClayCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = ClaySurface,
        shadowColor = ClayShadowPink,
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = session.formattedTime(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (session.isActive) ClayTextPrimary else ClayTextSecondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${session.durationMinutes} dk",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = session.topicName, style = MaterialTheme.typography.titleLarge)
                    Text(text = session.formatRepeatSummary(), style = MaterialTheme.typography.bodyMedium)
                }

                Switch(
                    checked = session.isActive,
                    onCheckedChange = onToggleActive,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ClayIndigo,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = ClayCoral.copy(alpha = 0.35f),
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }

            if (session.hasPdf()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ClayMint)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = ClayIndigo,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = session.formatPdfSummary(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ClayIndigo,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (session.enableAppLock) {
                    PenaltyPill(icon = Icons.Rounded.Lock, label = "Uygulama Kilidi", isHeavy = false)
                }
                if (session.enableShameSms) {
                    PenaltyPill(icon = Icons.Rounded.Sms, label = "Utandırıcı SMS", isHeavy = true)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ClayButton(
                    text = "Odak Başlat",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onStartNow,
                    containerColor = ClayIndigo,
                    modifier = Modifier.weight(1f)
                )

                if (session.hasPdf()) {
                    ClayButton(
                        text = "Sınav",
                        icon = Icons.Rounded.Quiz,
                        onClick = onQuickQuizTest,
                        containerColor = ClayCoral
                    )
                }
            }
        }
    }
}

@Composable
private fun PenaltyPill(icon: ImageVector, label: String, isHeavy: Boolean) {
    val bg = if (isHeavy) ClayCoral.copy(alpha = 0.16f) else ClayMintSoft
    val fg = if (isHeavy) ClayCoral else ClayIndigo
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

private enum class Stage4Permission(val title: String, val desc: String) {
    NOTIFICATIONS("Bildirim İzni", "Alarm ve çıkış uyarıları için."),
    EXACT_ALARM("Tam Zamanlı Alarm", "Oturumun tam dakikasında başlaması için."),
    FULL_SCREEN_INTENT("Tam Ekran Alarm", "Kilit ekranında alarm açılması için."),
    BATTERY_OPTIMIZATION("Pil Muafiyeti", "Sayacın arka planda kapanmaması için."),
    ACCESSIBILITY("Uygulama Kilidi Servisi", "Cezalı uygulamaları anlık kilitlemek için.")
}

private fun checkAllPermissions(context: Context): List<Stage4Permission> {
    val missing = mutableListOf<Stage4Permission>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) missing.add(Stage4Permission.NOTIFICATIONS)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val am = context.getSystemService(AlarmManager::class.java)
        if (am?.canScheduleExactAlarms() != true) {
            missing.add(Stage4Permission.EXACT_ALARM)
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm?.canUseFullScreenIntent() != true) {
            missing.add(Stage4Permission.FULL_SCREEN_INTENT)
        }
    }
    val pm = context.getSystemService(PowerManager::class.java)
    if (pm?.isIgnoringBatteryOptimizations(context.packageName) != true) {
        missing.add(Stage4Permission.BATTERY_OPTIMIZATION)
    }
    if (!isAccessibilityServiceEnabled(context)) {
        missing.add(Stage4Permission.ACCESSIBILITY)
    }
    return missing
}

@Composable
private fun PermissionsClayBanner(
    missing: List<Stage4Permission>,
    onGrantClick: (Stage4Permission) -> Unit
) {
    ClayCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = ClayLavender,
        shadowColor = ClayShadowPink
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = ClayCoral)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Eksik İzinler (${missing.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = ClayCoral
                )
            }
            missing.forEach { perm ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(perm.title, style = MaterialTheme.typography.titleMedium)
                        Text(perm.desc, style = MaterialTheme.typography.bodyMedium)
                    }
                    ClayButton(
                        text = "Aç",
                        onClick = { onGrantClick(perm) },
                        containerColor = ClayCoral
                    )
                }
            }
        }
    }
}
