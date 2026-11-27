package com.mecburiders.ui.settings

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mecburiders.data.local.SecureKeyStorage
import com.mecburiders.data.local.SettingsDataStore
import com.mecburiders.ui.theme.AccentAmber
import com.mecburiders.ui.theme.BentoCard
import com.mecburiders.ui.theme.CanvasBone
import com.mecburiders.ui.theme.EditorialSerif
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    var initialized by remember { mutableStateOf(false) }

    val modelPresets = listOf(
        "gemini-4-hydrogen" to "4 Hydrogen (Önerilen)",
        "gemini-3.8-flash" to "3.8 Flash",
        "gemini-4-carbon" to "4 Carbon",
        "gemini-3.5-flash-lite" to "3.5 Flash-Lite"
    )

    LaunchedEffect(settings) {
        val s = settings ?: return@LaunchedEffect
        if (!initialized) {
            modelName = s.geminiModelName
            questionCount = s.quizQuestionCount.toString()
            secondsPerQuestion = s.quizSecondsPerQuestion.toString()
            lightThreshold = s.defaultLightThreshold.toString()
            heavyThreshold = s.defaultHeavyThreshold.toString()
            initialized = true
        }
    }

    Scaffold(
        containerColor = CanvasBone,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Ayarlar & Gemini",
                        fontFamily = EditorialSerif,
                        fontSize = 24.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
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
            BentoCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Gemini API Anahtarı", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Anahtarın Android Keystore (AES-256) ile şifreli saklanır. Seçili modelde yoğunluk olursa uygulama otomatik yedek modele geçer.",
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
                                    imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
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
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentAmber,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = modelName,
                        onValueChange = { modelName = it },
                        label = { Text("Gemini Model Adı") },
                        placeholder = { Text("gemini-4-hydrogen") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            BentoCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Sınav ve Ceza Eşikleri", style = MaterialTheme.typography.titleLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = questionCount,
                            onValueChange = { questionCount = it.filter { c -> c.isDigit() }.take(2) },
                            label = { Text("Soru Sayısı (3-10)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = secondsPerQuestion,
                            onValueChange = { secondsPerQuestion = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Soru Süresi (sn)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = lightThreshold,
                            onValueChange = { lightThreshold = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Hafif Ceza Eşiği (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = heavyThreshold,
                            onValueChange = { heavyThreshold = it.filter { c -> c.isDigit() }.take(3) },
                            label = { Text("Ağır Ceza Eşiği (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    secureKeyStorage.saveGeminiApiKey(apiKey)
                    scope.launch {
                        settingsDataStore.updateQuizAndAiSettings(
                            geminiModel = modelName,
                            questionCount = questionCount.toIntOrNull() ?: 5,
                            secondsPerQuestion = secondsPerQuestion.toIntOrNull() ?: 45,
                            lightThreshold = lightThreshold.toIntOrNull() ?: 60,
                            heavyThreshold = heavyThreshold.toIntOrNull() ?: 30
                        )
                        snackbarHostState.showSnackbar("Ayarlar şifreli olarak kaydedildi.")
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentAmber,
                    contentColor = Color.White
                )
            ) {
                Text("Ayarları Kaydet", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
