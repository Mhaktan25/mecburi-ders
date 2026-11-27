package com.mecburiders.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mecburiders.data.local.SecureKeyStorage
import com.mecburiders.data.local.SettingsDataStore
import com.mecburiders.ui.theme.ClayButton
import com.mecburiders.ui.theme.ClayCanvas
import com.mecburiders.ui.theme.ClayCard
import com.mecburiders.ui.theme.ClayIndigo
import com.mecburiders.ui.theme.ClayLavender
import com.mecburiders.ui.theme.ClaySurface
import com.mecburiders.ui.theme.ClayTextPrimary
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settingsDataStore: SettingsDataStore,
    secureKeyStorage: SecureKeyStorage,
    onBack: () -> Unit
) {
    val settings by settingsDataStore.settingsFlow.collectAsStateWithLifecycle(initialValue = null)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var apiKey by remember { mutableStateOf(secureKeyStorage.getGeminiApiKey()) }
    var showKey by remember { mutableStateOf(false) }
    var modelName by remember { mutableStateOf("gemini-4-hydrogen") }
    var questionCount by remember { mutableStateOf("5") }
    var secondsPerQuestion by remember { mutableStateOf("45") }
    var lightThreshold by remember { mutableStateOf("60") }
    var heavyThreshold by remember { mutableStateOf("30") }
    var lockDurationMin by remember { mutableIntStateOf(1440) }
    var initialized by remember { mutableStateOf(false) }

    val modelPresets = listOf(
        "gemini-4-hydrogen" to "4 Hydrogen",
        "gemini-3.8-flash" to "3.8 Flash",
        "gemini-4-carbon" to "4 Carbon",
        "gemini-3.5-flash-lite" to "3.5 Flash-Lite"
    )

    val lockDurationPresets = listOf(
        2 to "2 dk (Test)",
        60 to "1 saat",
        720 to "12 saat",
        1440 to "24 saat"
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White.copy(alpha = 0.85f),
        unfocusedContainerColor = Color.White.copy(alpha = 0.85f),
        focusedBorderColor = ClayIndigo,
        unfocusedBorderColor = Color.Transparent
    )

    LaunchedEffect(settings) {
        val s = settings ?: return@LaunchedEffect
        if (!initialized) {
            modelName = s.geminiModelName
            questionCount = s.quizQuestionCount.toString()
            secondsPerQuestion = s.quizSecondsPerQuestion.toString()
            lightThreshold = s.defaultLightThreshold.toString()
            heavyThreshold = s.defaultHeavyThreshold.toString()
            lockDurationMin = s.defaultLockDurationMinutes
            initialized = true
        }
    }

    Scaffold(
        containerColor = ClayCanvas,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                Text("Ayarlar & Gemini", style = MaterialTheme.typography.headlineMedium)
            }

            ClayCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = ClayLavender,
                shadowColor = Color(0x3D8B5CF6)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Gemini API Anahtarı", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Anahtarın Android Keystore (AES-256) ile şifreli saklanır. Yoğunluk olursa otomatik yedek modele geçilir.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("Gemini API Key") },
                        placeholder = { Text("AIza...") },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        colors = fieldColors,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Hızlı Model Seçimi", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        modelPresets.forEach { (id, label) ->
                            FilterChip(
                                selected = modelName.trim() == id,
                                onClick = { modelName = id },
                                shape = CircleShape,
                                border = null,
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.White.copy(alpha = 0.75f),
                                    selectedContainerColor = ClayIndigo,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = modelName,
                        onValueChange = { modelName = it },
                        label = { Text("Gemini Model Adı") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            ClayCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Sınav ve Ceza Parametreleri", style = MaterialTheme.typography.titleLarge)

                    Text("Varsayılan Uygulama Kilidi Süresi (1x)", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        lockDurationPresets.forEach { (mins, label) ->
                            FilterChip(
                                selected = lockDurationMin == mins,
                                onClick = { lockDurationMin = mins },
                                shape = CircleShape,
                                border = null,
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ClayCanvas,
                                    selectedContainerColor = ClayIndigo,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = questionCount,
                            onValueChange = { questionCount = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Soru Sayısı") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = secondsPerQuestion,
                            onValueChange = { secondsPerQuestion = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Süre (sn)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = lightThreshold,
                            onValueChange = { lightThreshold = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Hafif Ceza (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heavyThreshold,
                            onValueChange = { heavyThreshold = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Ağır Ceza (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            ClayButton(
                text = "Ayarları Kaydet",
                onClick = {
                    secureKeyStorage.saveGeminiApiKey(apiKey)
                    scope.launch {
                        settingsDataStore.updateQuizAndAiSettings(
                            geminiModel = modelName,
                            questionCount = questionCount.toIntOrNull() ?: 5,
                            secondsPerQuestion = secondsPerQuestion.toIntOrNull() ?: 45,
                            lightThreshold = lightThreshold.toIntOrNull() ?: 60,
                            heavyThreshold = heavyThreshold.toIntOrNull() ?: 30,
                            lockDurationMinutes = lockDurationMin
                        )
                        snackbarHostState.showSnackbar("Ayarlar şifreli olarak kaydedildi.")
                    }
                },
                containerColor = ClayIndigo,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
