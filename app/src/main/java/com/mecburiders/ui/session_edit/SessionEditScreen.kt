package com.mecburiders.ui.session_edit

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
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

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = ClayCanvas,
        unfocusedContainerColor = ClayCanvas,
        focusedBorderColor = ClayIndigo,
        unfocusedBorderColor = Color.Transparent
    )

    Scaffold(containerColor = ClayCanvas) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                    Text(
                        text = if (state.isEditing) "Oturumu Düzenle" else "Yeni Oturum",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }

                if (state.isEditing) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(ClayCoral.copy(alpha = 0.14f))
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Sil", tint = ClayCoral)
                    }
                }
            }

            // 1. Konu ve Saat Kartı
            ClayCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = state.topicName,
                        onValueChange = viewModel::updateTopic,
                        label = { Text("Ders / Konu Adı") },
                        placeholder = { Text("Örn: Kardiyoloji - EKG Temelleri") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(ClayLavender)
                            .clickable { showTimePicker = true }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Başlangıç Saati", style = MaterialTheme.typography.titleMedium)
                            Text("Değiştirmek için dokun", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            text = "%02d:%02d".format(state.startHour, state.startMinute),
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ClayIndigo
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
                                    shape = CircleShape,
                                    border = null,
                                    label = { Text(if (preset == 1) "1 dk (Test)" else "$preset dk") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = ClayCanvas,
                                        selectedContainerColor = ClayIndigo,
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
                                        .background(if (selected) ClayIndigo else ClayCanvas)
                                        .clickable { viewModel.toggleRepeatDay(index) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) Color.White else ClayTextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Ders Notu (PDF) Kartı
            ClayCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (state.pdfUri != null) ClayMint else ClaySurface,
                shadowColor = if (state.pdfUri != null) Color(0x3822C55E) else Color(0x4094A3B8)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Ders Notu (PDF) — Gemini Doğrulaması", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Slayt PDF'leri 15'er sayfalık bloklara bölünür; fotoğraflar ve metin kutuları taranarak tüm PDF'ten soru havuzu üretilir.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    if (state.isInspectingPdf) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ClayIndigo, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("PDF inceleniyor...", style = MaterialTheme.typography.bodyMedium)
                        }
                    } else if (state.pdfUri != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White.copy(alpha = 0.78f))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = Color(0xFF15803D))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = state.pdfName ?: "Secili_Not.pdf",
                                        style = MaterialTheme.typography.titleMedium,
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
                                        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF15803D))
                                    }
                                }
                            }
                            IconButton(onClick = viewModel::clearPdf) {
                                Icon(Icons.Rounded.Close, contentDescription = "Kaldır", tint = ClayTextSecondary)
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White.copy(alpha = 0.7f))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text("Tüm PDF'ten sorumlu tut", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (state.useFullPdf) "Baştan sona tüm slaytlar taranır." else "Özel sayfa aralığı taranır.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Switch(
                                checked = state.useFullPdf,
                                onCheckedChange = viewModel::setUseFullPdf,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = ClayIndigo,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = Color(0xFFCBD5E1),
                                    uncheckedBorderColor = Color.Transparent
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
                                    label = { Text("Başlangıç") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = state.pdfEndPageText,
                                    onValueChange = viewModel::updatePdfEndPage,
                                    label = { Text("Bitiş") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (state.isBuildingPool) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color.White.copy(alpha = 0.85f))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ClayIndigo, strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = state.poolBuildStatus ?: "Soru havuzu hazırlanıyor...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ClayTextPrimary
                                )
                            }
                        } else {
                            ClayButton(
                                text = if (state.existingPoolCount > 0) {
                                    "Havuzu Yenile (${state.existingPoolCount} soru)"
                                } else {
                                    "Soru Havuzunu Şimdi Hazırla"
                                },
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = viewModel::prebuildPoolNow,
                                containerColor = ClayIndigo,
                                modifier = Modifier.fillMaxWidth()
                            )
                            state.poolBuildStatus?.let { msg ->
                                Text(text = msg, style = MaterialTheme.typography.bodyMedium, color = Color(0xFF15803D))
                            }
                        }
                    }

                    ClayButton(
                        text = if (state.pdfUri != null) "Başka PDF Seç" else "Ders Notu (PDF) Seç",
                        icon = Icons.Rounded.UploadFile,
                        onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                        containerColor = if (state.pdfUri != null) Color(0xFF15803D) else ClayIndigo,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 3. Ceza Kuralları Kartı (Dosya silme kaldırıldı)
            ClayCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Aktif Cezalar (Onay Penceresiz)", style = MaterialTheme.typography.titleLarge)

                    PenaltyToggleRow(
                        title = "Uygulama Kilidi (Hafif + Artan)",
                        subtitle = "Seçilen uygulamaları kilitler; üst üste hatalarda süre katlanır.",
                        checked = state.enableAppLock,
                        isHeavy = false,
                        onCheckedChange = viewModel::setAppLock
                    )
                    PenaltyToggleRow(
                        title = "Utandırıcı SMS (Ağır Ceza)",
                        subtitle = "Ağır ceza kademesinde seçilen kişiye (veya Test Modunda sana) otomatik SMS gönderir.",
                        checked = state.enableShameSms,
                        isHeavy = true,
                        onCheckedChange = viewModel::setShameSms
                    )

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
                            colors = fieldColors,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.heavyThresholdText,
                            onValueChange = viewModel::updateHeavyThreshold,
                            label = { Text("Ağır (%)") },
                            placeholder = { Text("30") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            state.errorMessage?.let { error ->
                Text(text = error, color = ClayCoral, style = MaterialTheme.typography.bodyLarge)
            }

            ClayButton(
                text = if (state.isEditing) "Değişiklikleri Kaydet" else "Oturumu Planla",
                onClick = { viewModel.saveSession(onSaved = onBack) },
                enabled = !state.isBuildingPool,
                containerColor = ClayIndigo,
                modifier = Modifier.fillMaxWidth()
            )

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
            containerColor = ClaySurface,
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateTime(pickerState.hour, pickerState.minute)
                    showTimePicker = false
                }) {
                    Text("Tamam", color = ClayIndigo, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("İptal", color = ClayTextSecondary)
                }
            },
            text = { TimePicker(state = pickerState) }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ClaySurface,
            title = { Text("Oturumu Sil") },
            text = { Text("'${state.topicName}' oturumu silinsin mi?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.deleteSession(onDeleted = onBack)
                }) {
                    Text("Sil", color = ClayCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Vazgeç", color = ClayTextSecondary)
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
            .clip(RoundedCornerShape(20.dp))
            .background(if (checked && isHeavy) ClayCoral.copy(alpha = 0.08f) else ClayCanvas)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isHeavy && checked) ClayCoral else ClayTextPrimary
            )
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = if (isHeavy) ClayCoral else ClayIndigo,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFCBD5E1),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
