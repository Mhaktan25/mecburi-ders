package com.mecburiders.ui.penalty

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.text.TextUtils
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mecburiders.data.local.SettingsDataStore
import com.mecburiders.data.local.dao.LockedAppDao
import com.mecburiders.data.local.dao.ShameMessageDao
import com.mecburiders.data.local.entity.LockedAppEntity
import com.mecburiders.data.local.entity.ShameMessageEntity
import com.mecburiders.domain.PenaltyExecutor
import com.mecburiders.service.AppMonitorAccessibilityService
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class InstalledAppItem(
    val packageName: String,
    val appName: String
)

fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expected = "${context.packageName}/${AppMonitorAccessibilityService::class.java.name}"
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val splitter = TextUtils.SimpleStringSplitter(':')
    splitter.setString(enabledServices)
    while (splitter.hasNext()) {
        if (splitter.next().equals(expected, ignoreCase = true)) return true
    }
    return false
}

@Composable
fun PenaltySetupScreen(
    lockedAppDao: LockedAppDao,
    shameMessageDao: ShameMessageDao,
    settingsDataStore: SettingsDataStore,
    penaltyExecutor: PenaltyExecutor,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Kilit, 1 = SMS

    val savedLockedApps by lockedAppDao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val savedMap = remember(savedLockedApps) { savedLockedApps.associateBy { it.packageName } }
    val shameMessages by shameMessageDao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val settings by settingsDataStore.settingsFlow.collectAsStateWithLifecycle(initialValue = null)

    var installedApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var refreshTick by remember { mutableIntStateOf(0) }

    // SMS Form State
    var recipientName by remember { mutableStateOf("") }
    var recipientPhone by remember { mutableStateOf("") }
    var testPhone by remember { mutableStateOf("") }
    var isTestMode by remember { mutableStateOf(true) }
    var newTemplateText by remember { mutableStateOf("") }
    var smsInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(settings) {
        val s = settings ?: return@LaunchedEffect
        if (!smsInitialized) {
            recipientName = s.shameSmsRecipientName
            recipientPhone = s.shameSmsRecipientPhone
            testPhone = s.shameSmsTestPhone
            isTestMode = s.isTestMode
            smsInitialized = true
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val smsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    val accessibilityEnabled = remember(refreshTick) { isAccessibilityServiceEnabled(context) }
    val smsPermGranted = remember(refreshTick) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        installedApps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                    if (label.isEmpty()) null else InstalledAppItem(pkg, label)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.appName.lowercase() }
        }
    }

    val filteredApps = remember(installedApps, searchQuery, savedMap) {
        val q = searchQuery.trim().lowercase()
        installedApps
            .filter { q.isEmpty() || it.appName.lowercase().contains(q) }
            .sortedByDescending { savedMap[it.packageName]?.isPenaltyTarget == true }
    }

    val now = System.currentTimeMillis()
    val activeLocksCount = savedLockedApps.count { it.lockedUntilMillis > now }
    val selectedTargetsCount = savedLockedApps.count { it.isPenaltyTarget }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ClayPinkSoft,
        unfocusedContainerColor = ClayPinkSoft,
        focusedBorderColor = ClayCoral,
        unfocusedBorderColor = Color.Transparent
    )

    Scaffold(
        containerColor = ClayCanvas,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ClaySurface)
                    ) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Geri", tint = ClayTextPrimary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Ceza Kurulumu", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "$selectedTargetsCount kilitli hedef • ${shameMessages.count { it.isActive }} SMS şablonu",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // 2 Pastel Sekme (Uygulama Kilidi / Utandırıcı SMS)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ClayCard(
                        modifier = Modifier.weight(1f),
                        containerColor = if (selectedTab == 0) ClayIndigo else ClayMint,
                        shadowColor = ClayShadowMint,
                        cornerRadius = 22.dp,
                        onClick = { selectedTab = 0 }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (selectedTab == 0) Color.White else ClayTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Uygulama Kilidi",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == 0) Color.White else ClayTextPrimary
                            )
                        }
                    }

                    ClayCard(
                        modifier = Modifier.weight(1f),
                        containerColor = if (selectedTab == 1) ClayCoral else ClayLavender,
                        shadowColor = ClayShadowPink,
                        cornerRadius = 22.dp,
                        onClick = { selectedTab = 1 }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Sms,
                                contentDescription = null,
                                tint = if (selectedTab == 1) Color.White else ClayTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Utandırıcı SMS",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == 1) Color.White else ClayTextPrimary
                            )
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                // === TAB 0: UYGULAMA KİLİDİ ===
                item {
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (accessibilityEnabled) ClayMint else ClayLavender,
                        shadowColor = if (accessibilityEnabled) ClayShadowMint else ClayShadowPink
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (accessibilityEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = if (accessibilityEnabled) ClayIndigo else ClayCoral,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (accessibilityEnabled) "Kilit Servisi Aktif" else "Erişilebilirlik İzni Gerekli",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                            Text(
                                text = if (accessibilityEnabled) {
                                    "Seçtiğin uygulamalar ceza anında anlık olarak kilitlenecek."
                                } else {
                                    "Ayarlar > Erişilebilirlik > Yüklü Uygulamalar > Mecburi Ders Uygulama Kilidi servisini aç."
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (!accessibilityEnabled) {
                                ClayButton(
                                    text = "Erişilebilirlik Ayarını Aç",
                                    onClick = {
                                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                    },
                                    containerColor = ClayIndigo,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                if (activeLocksCount > 0) {
                    item {
                        ClayCard(modifier = Modifier.fillMaxWidth(), containerColor = ClayLavender) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = ClayCoral)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "$activeLocksCount uygulama şu an kilitli!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ClayCoral
                                    )
                                }
                                ClayButton(
                                    text = "Test Kilidini Kaldır (Geliştirme)",
                                    onClick = {
                                        scope.launch {
                                            lockedAppDao.clearAllLocks()
                                            penaltyExecutor.refreshLockCache()
                                            snackbarHostState.showSnackbar("Aktif kilitler temizlendi.")
                                        }
                                    },
                                    containerColor = ClayCoral,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Uygulama ara (Instagram, YouTube...)") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ClayTextSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ClayMintSoft,
                            unfocusedContainerColor = ClayMintSoft,
                            focusedBorderColor = ClayIndigo,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                items(filteredApps, key = { it.packageName }) { app ->
                    val saved = savedMap[app.packageName]
                    val isSelected = saved?.isPenaltyTarget == true
                    val isCurrentlyLocked = (saved?.lockedUntilMillis ?: 0L) > now

                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (isSelected) ClayMint else ClaySurface,
                        shadowColor = if (isSelected) ClayShadowMint else ClayShadowPink
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(text = app.appName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (isCurrentlyLocked) "Şu an kilitli" else app.packageName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isCurrentlyLocked) ClayCoral else ClayTextSecondary
                                )
                            }
                            Switch(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    scope.launch {
                                        if (checked) {
                                            lockedAppDao.upsert(
                                                LockedAppEntity(
                                                    packageName = app.packageName,
                                                    appName = app.appName,
                                                    isPenaltyTarget = true,
                                                    lockedUntilMillis = saved?.lockedUntilMillis ?: 0L
                                                )
                                            )
                                        } else if (!isCurrentlyLocked) {
                                            lockedAppDao.deleteByPackage(app.packageName)
                                        }
                                        penaltyExecutor.refreshLockCache()
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = ClayIndigo,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = ClayCoral.copy(alpha = 0.35f),
                                    uncheckedBorderColor = Color.Transparent
                                )
                            )
                        }
                    }
                }
            } else {
                // === TAB 1: UTANDIRICI SMS ===
                item {
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (smsPermGranted) ClayMint else ClayLavender,
                        shadowColor = if (smsPermGranted) ClayShadowMint else ClayShadowPink
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (smsPermGranted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = if (smsPermGranted) ClayIndigo else ClayCoral,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (smsPermGranted) "SMS Gönderme İzni Verildi" else "SMS İzni Gerekli",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                            Text(
                                text = if (smsPermGranted) {
                                    "Ağır ceza kademesinde (onay penceresi olmadan) otomatik SMS gönderilebilir."
                                } else {
                                    "Otomatik utandırıcı SMS cezası için SIM kartlı cihazda SMS izni vermelisin."
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (!smsPermGranted) {
                                ClayButton(
                                    text = "SMS İznini Ver",
                                    onClick = { smsPermLauncher.launch(Manifest.permission.SEND_SMS) },
                                    containerColor = ClayCoral,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }

                // Alıcı ve Güvenli Test Modu Kartı
                item {
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = ClaySurface,
                        shadowColor = ClayShadowPink
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Alıcı ve Test Ayarları", style = MaterialTheme.typography.titleLarge)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isTestMode) ClayMint else ClayLavender)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text("Güvenli Test Modu", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (isTestMode) {
                                            "Açık: Ceza SMS'leri yalnızca Test Numarana gider."
                                        } else {
                                            "Kapalı: Gerçek alıcıya otomatik SMS gider!"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isTestMode) ClayIndigo else ClayCoral
                                    )
                                }
                                Switch(
                                    checked = isTestMode,
                                    onCheckedChange = { isTestMode = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = ClayIndigo,
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = ClayCoral,
                                        uncheckedBorderColor = Color.Transparent
                                    )
                                )
                            }

                            OutlinedTextField(
                                value = testPhone,
                                onValueChange = { testPhone = it },
                                label = { Text("Test Telefon Numarası (Kendi numaran)") },
                                placeholder = { Text("05XX XXX XX XX") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = recipientName,
                                onValueChange = { recipientName = it },
                                label = { Text("Gerçek Alıcı Adı") },
                                placeholder = { Text("Örn: Ahmet (Sınıf arkadaşı)") },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = recipientPhone,
                                onValueChange = { recipientPhone = it },
                                label = { Text("Gerçek Alıcı Telefonu") },
                                placeholder = { Text("05XX XXX XX XX") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ClayButton(
                                    text = "Kaydet",
                                    onClick = {
                                        scope.launch {
                                            settingsDataStore.updateSmsSettings(
                                                recipientName = recipientName,
                                                recipientPhone = recipientPhone,
                                                testPhone = testPhone,
                                                isTestMode = isTestMode
                                            )
                                            snackbarHostState.showSnackbar("SMS alıcı ayarları kaydedildi.")
                                        }
                                    },
                                    containerColor = ClayIndigo,
                                    modifier = Modifier.weight(1f)
                                )
                                ClayButton(
                                    text = "Test SMS",
                                    icon = Icons.Rounded.Send,
                                    onClick = {
                                        scope.launch {
                                            settingsDataStore.updateSmsSettings(
                                                recipientName = recipientName,
                                                recipientPhone = recipientPhone,
                                                testPhone = testPhone,
                                                isTestMode = isTestMode
                                            )
                                            val result = penaltyExecutor.sendTestSmsNow()
                                            snackbarHostState.showSnackbar(result)
                                        }
                                    },
                                    containerColor = ClayCoral,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Mesaj Şablonları Ekleme Kartı
                item {
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = ClayMint,
                        shadowColor = ClayShadowMint
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Utandırıcı Mesaj Şablonları", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Birden fazla şablon eklersen ceza anında aktif olanlardan biri rastgele seçilir.",
                                style = MaterialTheme.typography.bodyMedium
                            )

                            OutlinedTextField(
                                value = newTemplateText,
                                onValueChange = { newTemplateText = it },
                                label = { Text("Yeni Mesaj Şablonu") },
                                placeholder = { Text("Örn: Yine ders çalışmadım, kahveler benden...") },
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = ClayMintSoft,
                                    unfocusedContainerColor = ClayMintSoft,
                                    focusedBorderColor = ClayIndigo,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ClayButton(
                                    text = "Şablon Ekle",
                                    icon = Icons.Rounded.Add,
                                    onClick = {
                                        val trimmed = newTemplateText.trim()
                                        if (trimmed.isNotEmpty()) {
                                            scope.launch {
                                                shameMessageDao.insert(ShameMessageEntity(messageText = trimmed))
                                                newTemplateText = ""
                                                snackbarHostState.showSnackbar("Mesaj şablonu eklendi.")
                                            }
                                        }
                                    },
                                    containerColor = ClayIndigo,
                                    modifier = Modifier.weight(1f)
                                )

                                ClayButton(
                                    text = "Örnek Ekle",
                                    onClick = {
                                        scope.launch {
                                            shameMessageDao.insert(
                                                ShameMessageEntity(
                                                    messageText = "Planladığım tıp dersine yine çalışmadım ve doğrulama sınavından kaldım. Yarın kahveler benden!"
                                                )
                                            )
                                            snackbarHostState.showSnackbar("Örnek şablon eklendi.")
                                        }
                                    },
                                    containerColor = ClayCoral
                                )
                            }
                        }
                    }
                }

                // Kayıtlı Şablonlar Listesi
                items(shameMessages, key = { it.id }) { msg ->
                    ClayCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (msg.isActive) ClaySurface else ClayPinkSoft,
                        shadowColor = ClayShadowPink
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = msg.messageText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (msg.isActive) ClayTextPrimary else ClayTextSecondary,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Switch(
                                checked = msg.isActive,
                                onCheckedChange = { active ->
                                    scope.launch { shameMessageDao.setActive(msg.id, active) }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = ClayCoral,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = ClayIndigo.copy(alpha = 0.25f),
                                    uncheckedBorderColor = Color.Transparent
                                )
                            )
                            IconButton(
                                onClick = {
                                    scope.launch { shameMessageDao.delete(msg) }
                                }
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Sil", tint = ClayCoral)
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
