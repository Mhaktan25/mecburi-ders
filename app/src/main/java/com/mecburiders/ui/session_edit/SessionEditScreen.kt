package com.mecburiders.ui.session_edit

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mecburiders.data.local.entity.StudySessionEntity
import com.mecburiders.ui.theme.AccentAmber
import com.mecburiders.ui.theme.AccentForest
import com.mecburiders.ui.theme.BentoCard
import com.mecburiders.ui.theme.BorderWarm
import com.mecburiders.ui.theme.CanvasBone
import com.mecburiders.ui.theme.DangerCrimson
import com.mecburiders.ui.theme.EditorialSans
import com.mecburiders.ui.theme.EditorialSerif
import com.mecburiders.ui.theme.ForestSoftBg
import com.mecburiders.ui.theme.HighlightSand
import com.mecburiders.ui.theme.SurfaceOffWhite
import com.mecburiders.ui.theme.TextEspresso
import com.mecburiders.ui.theme.TextStone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SessionEditScreen(
    viewModel: SessionEditViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            viewModel.onPdfSelected(uri)
        }
    }

    Scaffold(
        containerColor = CanvasBone,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isEditing) "Oturumu Düzenle" else "Yeni Oturum",
                        fontFamily = EditorialSerif,
                        fontSize = 24.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                    }
                },
                actions = {
                    if (state.isEditing) {
                        IconButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Sil", tint = DangerCrimson)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CanvasBone)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Konu ve Saat Kartı
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = state.topicName,
                        onValueChange = viewModel::updateTopic,
                        label = { Text("Ders / Konu Adı") },
                        placeholder = { Text("Örn: Kardiyoloji - EKG Temelleri") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(HighlightSand)
                            .border(1.dp, BorderWarm, RoundedCornerShape(16.dp))
                            .clickable { showTimePicker = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Başlangıç Saati", style = MaterialTheme.typography.titleMedium)
                            Text("Değiştirmek için dokun", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            text = "%02d:%02d".format(state.startHour, state.startMinute),
                            fontFamily = EditorialSans,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextEspresso
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Çalışma Süresi: ${state.durationMinutes} dk", style = MaterialTheme.typography.titleMedium)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1, 25, 45, 60, 90, 120).forEach { preset ->
                                FilterChip(
                                    selected = state.durationMinutes == preset,
                                    onClick = { viewModel.updateDuration(preset) },
                                    label = { Text(if (preset == 1) "1 dk (Test)" else "$preset dk") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AccentAmber,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tekrar Günleri", style = MaterialTheme.typography.titleMedium)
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
                                        .background(if (selected) AccentAmber else HighlightSand)
                                        .border(1.dp, if (selected) AccentAmber else BorderWarm, CircleShape)
                                        .clickable { viewModel.toggleRepeatDay(index) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else TextEspresso
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Ders Notu (PDF) ve Otomatik Dilimlemeli Gemini Doğrulaması
            BentoCard(modifier = Modifier.fillMaxWidth(), highlighted = state.pdfUri != null) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Ders Notu (PDF) — Gemini Doğrulaması", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Büyük slayt PDF'leri otomatik 15'er sayfalık bloklara bölünür; fotoğraf ve metin kutuları taranarak tüm PDF'ten dengeli havuz oluşturulur.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    if (state.isInspectingPdf) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = AccentAmber, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("PDF inceleniyor...", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else if (state.pdfUri != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ForestSoftBg)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = AccentForest)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = state.pdfName ?: "Secili_Not.pdf",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AccentForest,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subtitle = buildString {
                                        state.pdfTotalPages?.let { append("Toplam $it sayfa") }
                                        if (state.existingPoolCount > 0) {
                                            if (isNotEmpty()) append(" • ")
                                            append("${state.existingPoolCount} hazır soru")
                                        }
                                    }
                                    if (subtitle.isNotEmpty()) {
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = AccentForest
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = viewModel::clearPdf, modifier = Modifier.size(44.dp)) {
                                Icon(Icons.Default.Close, contentDescription = "PDF Kaldır", tint = AccentForest)
                            }
                        }

                        // Tüm PDF'ten sorumlu tut anahtarı
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceOffWhite)
                                .border(1.dp, BorderWarm, RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text("Tüm PDF'ten sorumlu tut", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (state.useFullPdf) {
                                        "Baştan sona tüm slaytlar blok blok taranır."
                                    } else {
                                        "Sadece aşağıda girdiğin sayfa aralığı taranır."
                                    },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Switch(
                                checked = state.useFullPdf,
                                onCheckedChange = viewModel::setUseFullPdf,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = AccentAmber,
                                    uncheckedThumbColor = TextStone,
                                    uncheckedTrackColor = HighlightSand,
                                    uncheckedBorderColor = BorderWarm
                                )
                            )
                        }

                        if (!state.useFullPdf) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.pdfStartPageText,
                                    onValueChange = viewModel::updatePdfStartPage,
                                    label = { Text("Başlangıç Sayfası") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                OutlinedTextField(
                                    value = state.pdfEndPageText,
                                    onValueChange = viewModel::updatePdfEndPage,
                                    label = { Text("Bitiş Sayfası") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                        }

                        // Önceden Havuz Hazırla butonu
                        if (state.isBuildingPool) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(SurfaceOffWhite)
                                    .border(1.dp, BorderWarm, RoundedCornerShape(14.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = AccentAmber,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = state.poolBuildStatus ?: "Soru havuzu hazırlanıyor...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextEspresso
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = viewModel::prebuildPoolNow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AccentAmber)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AccentAmber)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (state.existingPoolCount > 0) {
                                        "Soru Havuzunu Yenile (${state.existingPoolCount} soru hazır)"
                                    } else {
                                        "Soru Havuzunu Şimdi Hazırla"
                                    },
                                    color = AccentAmber,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            state.poolBuildStatus?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AccentForest,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = TextEspresso)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.pdfUri != null) "Başka PDF Seç" else "Ders Notu (PDF) Seç",
                            color = TextEspresso
                        )
                    }
                }
            }

            // 3. Ceza Kuralları ve Eşikler Kartı
            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Aktif Cezalar", style = MaterialTheme.typography.titleLarge)

                    PenaltyToggleRow(
                        title = "Uygulama Kilidi (Hafif)",
                        subtitle = "Sosyal medya ve oyunları 24 saat kilitler.",
                        checked = state.enableAppLock,
                        isHeavy = false,
                        onCheckedChange = viewModel::setAppLock
                    )
                    PenaltyToggleRow(
                        title = "Rehin Dosya Silme (Ağır)",
                        subtitle = "Rehin klasöründen bir dosyayı kalıcı siler.",
                        checked = state.enableFileDeletion,
                        isHeavy = true,
                        onCheckedChange = viewModel::setFileDeletion
                    )
                    PenaltyToggleRow(
                        title = "Utandırıcı SMS (Ağır)",
                        subtitle = "Seçilen kişiye otomatik SMS gönderir.",
                        checked = state.enableShameSms,
                        isHeavy = true,
                        onCheckedChange = viewModel::setShameSms
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Özel Sınav Eşikleri (Varsayılan %60 / %30)", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = state.lightThresholdText,
                            onValueChange = viewModel::updateLightThreshold,
                            label = { Text("Hafif (%)") },
                            placeholder = { Text("60") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = state.heavyThresholdText,
                            onValueChange = viewModel::updateHeavyThreshold,
                            label = { Text("Ağır (%)") },
                            placeholder = { Text("30") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            }

            state.errorMessage?.let { error ->
                Text(text = error, color = DangerCrimson, style = MaterialTheme.typography.bodyLarge)
            }

            Button(
                onClick = { viewModel.saveSession(onSaved = onBack) },
                enabled = !state.isBuildingPool,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentAmber,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = if (state.isEditing) "Değişiklikleri Kaydet" else "Oturumu Planla",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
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
            containerColor = SurfaceOffWhite,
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
                    Text("İptal", color = TextStone)
                }
            },
            text = { TimePicker(state = pickerState) }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = SurfaceOffWhite,
            title = { Text("Oturumu Sil") },
            text = { Text("'${state.topicName}' oturumu silinsin mi?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.deleteSession(onDeleted = onBack)
                }) {
                    Text("Sil", color = DangerCrimson)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Vazgeç", color = TextStone)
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CanvasBone)
            .border(1.dp, if (checked && isHeavy) DangerCrimson else BorderWarm, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isHeavy && checked) DangerCrimson else TextEspresso
            )
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = if (isHeavy) DangerCrimson else AccentAmber,
                uncheckedThumbColor = TextStone,
                uncheckedTrackColor = HighlightSand,
                uncheckedBorderColor = BorderWarm
            )
        )
    }
}
