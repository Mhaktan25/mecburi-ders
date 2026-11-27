package com.mecburiders.ui.penalty

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.provider.Settings
import android.text.TextUtils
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mecburiders.data.local.dao.LockedAppDao
import com.mecburiders.data.local.entity.LockedAppEntity
import com.mecburiders.domain.PenaltyExecutor
import com.mecburiders.service.AppMonitorAccessibilityService
import com.mecburiders.ui.theme.ClayButton
import com.mecburiders.ui.theme.ClayCanvas
import com.mecburiders.ui.theme.ClayCard
import com.mecburiders.ui.theme.ClayCoral
import com.mecburiders.ui.theme.ClayIndigo
import com.mecburiders.ui.theme.ClayLavender
import com.mecburiders.ui.theme.ClayMint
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
fun AppLockSetupScreen(
    lockedAppDao: LockedAppDao,
    penaltyExecutor: PenaltyExecutor,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedLockedApps by lockedAppDao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val savedMap = remember(savedLockedApps) { savedLockedApps.associateBy { it.packageName } }

    var installedApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var refreshTick by remember { mutableIntStateOf(0) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val accessibilityEnabled = remember(refreshTick) { isAccessibilityServiceEnabled(context) }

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

    Scaffold(containerColor = ClayCanvas) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
                        Text("Uygulama Kilidi", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "$selectedTargetsCount hedef uygulama seçili",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Erişilebilirlik Servisi Durum Kartı
            item {
                ClayCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = if (accessibilityEnabled) ClayMint else ClayLavender,
                    shadowColor = if (accessibilityEnabled) Color(0x3822C55E) else Color(0x388B5CF6)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (accessibilityEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = if (accessibilityEnabled) Color(0xFF15803D) else ClayCoral,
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
                                "Kilitli uygulamaları açıldığı anda yakalamak için Ayarlar > Erişilebilirlik > Yüklü Uygulamalar > Mecburi Ders seçeneğini aç."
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

            // Aktif kilit varsa bilgi + geliştirme/test için kilit açma
            if (activeLocksCount > 0) {
                item {
                    ClayCard(modifier = Modifier.fillMaxWidth(), containerColor = ClaySurface) {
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
                                    }
                                },
                                containerColor = ClayCoral,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Arama Kutusu
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Uygulama ara (Instagram, YouTube...)") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ClayTextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ClaySurface,
                        unfocusedContainerColor = ClaySurface,
                        focusedBorderColor = ClayIndigo,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Yüklü Uygulamalar Listesi
            items(filteredApps, key = { it.packageName }) { app ->
                val saved = savedMap[app.packageName]
                val isSelected = saved?.isPenaltyTarget == true
                val isCurrentlyLocked = (saved?.lockedUntilMillis ?: 0L) > now

                ClayCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.titleMedium
                            )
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
                                uncheckedTrackColor = Color(0xFFCBD5E1),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }
    }
}
