package com.mecburiders.ui.session_edit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mecburiders.data.local.entity.StudySessionEntity
import com.mecburiders.ui.theme.AccentAmber
import com.mecburiders.ui.theme.CardElevated
import com.mecburiders.ui.theme.DangerRed
import com.mecburiders.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionEditScreen(
    viewModel: SessionEditViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (state.isEditing) "Oturumu Düzenle" else "Yeni Oturum")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (state.isEditing) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Sil", tint = DangerRed)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Konu Adı
            OutlinedTextField(
                value = state.topicName,
                onValueChange = viewModel::updateTopic,
                label = { Text("Ders / Konu Adı") },
                placeholder = { Text("Örn: Kardiyoloji - EKG Temelleri") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // 2. Başlangıç Saati
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showTimePicker = true },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardElevated)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Başlangıç Saati", style = MaterialTheme.typography.titleMedium)
                        Text("Değiştirmek için dokun", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Text(
                        text = "%02d:%02d".format(state.startHour, state.startMinute),
                        style = MaterialTheme.typography.headlineLarge,
                        color = AccentAmber
                    )
                }
            }

            // 3. Çalışma Süresi
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Çalışma Süresi: ${state.durationMinutes} dakika", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(25, 45, 60, 90, 120).forEach { preset ->
                        FilterChip(
                            selected = state.durationMinutes == preset,
                            onClick = { viewModel.updateDuration(preset) },
                            label = { Text("$preset dk") }
                        )
                    }
                }
            }

            // 4. Tekrar Günleri
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tekrar Günleri", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Hiçbiri seçilmezse tek seferlik (bugün veya yarın) planlanır.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    StudySessionEntity.DAY_LABELS.forEachIndexed { index, label ->
                        val selected = (state.repeatDaysMask and (1 shl index)) != 0
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (selected) AccentAmber else CardElevated)
                                .clickable { viewModel.toggleRepeatDay(index) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color(0xFF1A1200) else Color.White
                            )
                        }
                    }
                }
            }

            // 5. PDF Alanı (Aşama 3 yer tutucu)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Ders Notu (PDF) ve Sayfa Aralığı", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "PDF seçimi ve Claude soru havuzu Aşama 3'te eklenecek.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // 6. Ceza Kuralları
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Aktif Cezalar (Onay Penceresiz)", style = MaterialTheme.typography.titleMedium)

                PenaltyToggleRow(
                    title = "Uygulama Kilidi (Hafif Ceza)",
                    subtitle = "Sosyal medya ve oyunları 24 saat kilitler.",
                    checked = state.enableAppLock,
                    isHeavy = false,
                    onCheckedChange = viewModel::setAppLock
                )
                PenaltyToggleRow(
                    title = "Rehin Dosya Silme (Ağır Ceza)",
                    subtitle = "Rehin klasöründen bir dosyayı kalıcı olarak siler.",
                    checked = state.enableFileDeletion,
                    isHeavy = true,
                    onCheckedChange = viewModel::setFileDeletion
                )
                PenaltyToggleRow(
                    title = "Utandırıcı SMS (Ağır Ceza)",
                    subtitle = "Seçilen kişiye şablon mesajı otomatik gönderir.",
                    checked = state.enableShameSms,
                    isHeavy = true,
                    onCheckedChange = viewModel::setShameSms
                )
            }

            // 7. Özel Eşikler
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Özel Sınav Eşikleri (Boş bırakılırsa %60 / %30)", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = state.lightThresholdText,
                        onValueChange = viewModel::updateLightThreshold,
                        label = { Text("Hafif Ceza (%)") },
                        placeholder = { Text("60") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.heavyThresholdText,
                        onValueChange = viewModel::updateHeavyThreshold,
                        label = { Text("Ağır Ceza (%)") },
                        placeholder = { Text("30") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            state.errorMessage?.let { error ->
                Text(text = error, color = DangerRed, style = MaterialTheme.typography.bodyLarge)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = { viewModel.saveSession(onSaved = onBack) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentAmber,
                    contentColor = Color(0xFF1A1200)
                )
            ) {
                Text(
                    text = if (state.isEditing) "Değişiklikleri Kaydet" else "Oturumu Planla",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = state.startHour,
            initialMinute = state.startMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateTime(pickerState.hour, pickerState.minute)
                    showTimePicker = false
                }) {
                    Text("Tamam", color = AccentAmber)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("İptal")
                }
            },
            text = { TimePicker(state = pickerState) }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Oturumu Sil") },
            text = { Text(""${state.topicName}" oturumu silinsin mi?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.deleteSession(onDeleted = onBack)
                }) {
                    Text("Sil", color = DangerRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Vazgeç")
                }
            }
        )
    }
}

@Composable
private fun PenaltyToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    isHeavy: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val borderColor = if (checked && isHeavy) DangerRed else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isHeavy && checked) DangerRed else MaterialTheme.colorScheme.onSurface
            )
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
