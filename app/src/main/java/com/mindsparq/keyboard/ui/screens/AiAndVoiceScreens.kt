package com.mindsparq.keyboard.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindsparq.keyboard.core.data.InputLanguageMode
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.data.LocalAppStrings
import com.mindsparq.keyboard.engine.ai.TonePreset
import com.mindsparq.keyboard.engine.ai.WritingAction
import com.mindsparq.keyboard.engine.nepali.RomanNepaliTransliterator
import com.mindsparq.keyboard.ui.AiUiState
import com.mindsparq.keyboard.ui.MindSparQViewModel
import kotlin.math.roundToInt

@Composable
fun AiVoiceHubScreen(
    config: KeyboardConfigState,
    onNavigate: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.aiHubTitle, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${config.preferredAiProvider} • ${config.preferredGeminiModel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                QuickModuleTile(
                    Icons.Default.AutoAwesome,
                    strings.modAiTitle,
                    strings.modAiSub,
                    Modifier.fillMaxWidth().testTag("hub_ai_assistant_tile")
                ) { onNavigate(AppRoutes.AI_ASSISTANT) }

                QuickModuleTile(
                    Icons.Default.Settings,
                    strings.modApiKeysTitle,
                    "${config.preferredAiProvider} • ${config.geminiByokModel}",
                    Modifier.fillMaxWidth().testTag("hub_ai_providers_tile")
                ) { onNavigate(AppRoutes.AI_PROVIDERS) }

                QuickModuleTile(
                    Icons.Default.Mic,
                    strings.modVoiceTitle,
                    com.mindsparq.keyboard.engine.voice.VoiceInputController.displayLabelForTag(config.voiceLanguageTag),
                    Modifier.fillMaxWidth().testTag("hub_voice_tile")
                ) { onNavigate(AppRoutes.VOICE_SETTINGS) }

                QuickModuleTile(
                    Icons.Default.Book,
                    strings.modDictTitle,
                    strings.modDictSub,
                    Modifier.fillMaxWidth().testTag("hub_dictionary_tile")
                ) { onNavigate(AppRoutes.DICTIONARY) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    viewModel: MindSparQViewModel,
    config: KeyboardConfigState,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    val aiState by viewModel.aiState.collectAsState()
    val templates by viewModel.promptTemplates.collectAsState()
    val playgroundState by viewModel.previewBridge.textFieldValue.collectAsState()
    val voiceState by viewModel.voiceState.collectAsState()
    val hasAnyUserApiKey by viewModel.hasAnyUserApiKey.collectAsState()

    var inputText by remember { mutableStateOf("") }
    var selectedAction by remember { mutableStateOf<WritingAction?>(WritingAction.FIX_GRAMMAR) }
    var selectedTone by remember { mutableStateOf(TonePreset.PROFESSIONAL) }
    var showAddPrompt by remember { mutableStateOf(false) }
    var newPromptTitle by remember { mutableStateOf("") }
    var newPromptInstruction by remember { mutableStateOf("") }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.voiceController.refreshCapabilities(config.voiceLanguageTag)
        if (granted) {
            viewModel.voiceController.startListening(
                languageTag = config.voiceLanguageTag,
                keyboardLanguageHint = config.activeLanguage.code,
                onTranscriptReady = { transcript ->
                    inputText = if (inputText.isBlank()) transcript else "$inputText $transcript"
                },
                onVoiceCommand = {}
            )
        }
    }

    val systemVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS).orEmpty()
        val spoken = com.mindsparq.keyboard.engine.voice.VoiceInputController
            .selectBestMultilingualTranscript(matches, isAutoMode = config.voiceLanguageTag == "auto")
        if (spoken.isNotBlank()) {
            val formatted = com.mindsparq.keyboard.engine.voice.VoiceInputController.applyBasicPunctuation(spoken)
            inputText = if (inputText.isBlank()) formatted else "$inputText $formatted"
        }
    }

    val launchSystemVoiceFallback: () -> Unit = {
        val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(
                android.speech.RecognizerIntent.EXTRA_LANGUAGE,
                if (config.voiceLanguageTag == "auto") "ne-NP" else config.voiceLanguageTag
            )
            putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Speak Nepali, Hindi, or English...")
        }
        runCatching { systemVoiceLauncher.launch(intent) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AI & Grammar Studio") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ai_studio_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!hasAnyUserApiKey) {
                item {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Personal API Key Required (BYOK)", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                "To protect usage and keep your privacy under your own control, cloud AI features stay locked until you add your own Gemini, OpenRouter, or custom API key. Normal typing, Nepali, Auto Voice, and S-Pen stay 100% free.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = { onNavigate(AppRoutes.AI_PROVIDERS) },
                                modifier = Modifier.testTag("ai_studio_add_key_button")
                            ) {
                                Text("Add Your API Key")
                            }
                        }
                    }
                }
            }

            if (!config.aiCloudConsentGranted) {
                item {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Explicit AI Cloud Consent Required", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "MindSparQ keeps normal keystrokes offline. Cloud AI requests send only the text you enter here using your own API key when you tap Generate.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = { viewModel.updateConfig { it.copy(aiCloudConsentGranted = true) } },
                                modifier = Modifier.testTag("grant_ai_consent_button")
                            ) {
                                Text("Enable AI Cloud Requests")
                            }
                        }
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Input Draft or Prompt", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        if (!voiceState.hasMicPermission) {
                                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else if (voiceState.isListening) {
                                            viewModel.voiceController.stopListening()
                                        } else {
                                            viewModel.voiceController.startListening(
                                                languageTag = config.voiceLanguageTag,
                                                keyboardLanguageHint = config.activeLanguage.code,
                                                onTranscriptReady = { transcript ->
                                                    inputText = if (inputText.isBlank()) transcript else "$inputText $transcript"
                                                },
                                                onVoiceCommand = {},
                                                onRequestSystemFallback = launchSystemVoiceFallback
                                            )
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("ai_voice_dictate_btn")
                                ) {
                                    Icon(if (voiceState.isListening) Icons.Default.Stop else Icons.Default.Mic, contentDescription = "Dictate")
                                    Text(if (voiceState.isListening) " Stop" else " Speak")
                                }
                                OutlinedButton(
                                    onClick = { inputText = playgroundState.text },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("load_from_playground_button")
                                ) {
                                    Text("Use Text")
                                }
                                OutlinedButton(
                                    onClick = { inputText = "" },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Clear")
                                }
                            }
                        }
                        if (voiceState.isListening && voiceState.partialText.isNotEmpty()) {
                            Text(
                                text = "Listening: ${voiceState.partialText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            label = { Text("Enter English, Romanized Nepali, or Devanagari text") },
                            minLines = 3,
                            maxLines = 7,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_input_field")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("High Thinking Mode", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Uses latest Gemini Pro / Argon–Helium model for deep reasoning",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = config.highThinkingEnabled,
                                onCheckedChange = { enabled ->
                                    viewModel.updateConfig { it.copy(highThinkingEnabled = enabled) }
                                },
                                modifier = Modifier.testTag("high_thinking_switch")
                            )
                        }
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Writing Action", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = selectedAction == null,
                                onClick = { selectedAction = null },
                                label = { Text("Free Prompt") },
                                modifier = Modifier.testTag("writing_action_FREE")
                            )
                            WritingAction.entries.forEach { action ->
                                FilterChip(
                                    selected = selectedAction == action,
                                    onClick = { selectedAction = action },
                                    label = { Text(action.shortLabel) },
                                    modifier = Modifier.testTag("writing_action_${action.name}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Tone Preset", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TonePreset.entries.forEach { tone ->
                                FilterChip(
                                    selected = selectedTone == tone,
                                    onClick = { selectedTone = tone },
                                    label = { Text(tone.label) }
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    statusNotice = null
                                    viewModel.runAiWriting(
                                        inputText = inputText,
                                        action = selectedAction,
                                        tone = selectedTone,
                                        forceHighThinking = config.highThinkingEnabled
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_generate_button")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                Text(" Generate", fontWeight = FontWeight.SemiBold)
                            }
                            if (aiState is AiUiState.Loading || aiState is AiUiState.Streaming) {
                                OutlinedButton(
                                    onClick = { viewModel.stopAi() },
                                    modifier = Modifier.testTag("ai_stop_button")
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = null)
                                    Text(" Stop")
                                }
                            }
                        }
                    }
                }
            }

            // Roomy Output Card with Large Adjustable Font
            if (aiState !is AiUiState.Idle) {
                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Grammar & AI Output", style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.updateConfig { it.copy(aiOutputFontSizeSp = (it.aiOutputFontSizeSp - 2f).coerceIn(13f, 24f)) }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("ai_font_decrease_btn")
                                    ) {
                                        Text("A-")
                                    }
                                    Text("${config.aiOutputFontSizeSp.roundToInt()}sp", style = MaterialTheme.typography.labelMedium)
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.updateConfig { it.copy(aiOutputFontSizeSp = (it.aiOutputFontSizeSp + 2f).coerceIn(13f, 24f)) }
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("ai_font_increase_btn")
                                    ) {
                                        Text("A+")
                                    }
                                }
                            }

                            when (val state = aiState) {
                                is AiUiState.Loading -> {
                                    Text("Generating response...", style = MaterialTheme.typography.titleMedium)
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                }
                                is AiUiState.Streaming -> {
                                    Text("Streaming • ${state.modelUsed}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp)
                                    ) {
                                        Text(
                                            text = state.text,
                                            fontSize = config.aiOutputFontSizeSp.sp,
                                            lineHeight = (config.aiOutputFontSizeSp * 1.45f).sp,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                                is AiUiState.Success -> {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            "${state.modelUsed} • ${state.latencyMs}ms",
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp)
                                    ) {
                                        Text(
                                            text = state.text,
                                            fontSize = config.aiOutputFontSizeSp.sp,
                                            lineHeight = (config.aiOutputFontSizeSp * 1.45f).sp,
                                            modifier = Modifier
                                                .padding(14.dp)
                                                .testTag("ai_result_text")
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(
                                            onClick = {
                                                viewModel.container.clipboardManager.copyToSystemClipboard(state.text)
                                                statusNotice = "Copied result to clipboard."
                                            },
                                            modifier = Modifier.testTag("ai_copy_result_button")
                                        ) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null)
                                            Text(" Copy")
                                        }
                                        Button(
                                            onClick = {
                                                viewModel.previewBridge.commitText(state.text)
                                                statusNotice = "Inserted into Live Playground."
                                            },
                                            modifier = Modifier.testTag("ai_insert_playground_button")
                                        ) {
                                            Text("Insert to Playground")
                                        }
                                    }
                                    statusNotice?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                is AiUiState.Error -> {
                                    Text("AI Request Notice", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                                    Text(state.message, fontSize = config.aiOutputFontSizeSp.sp)
                                }
                                AiUiState.Idle -> Unit
                            }
                        }
                    }
                }
            }

            // Reusable Prompt Templates
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Saved Prompt Templates", style = MaterialTheme.typography.titleMedium)
                            FilledTonalButton(onClick = { showAddPrompt = !showAddPrompt }) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Text(if (showAddPrompt) " Close" else " New")
                            }
                        }
                        if (showAddPrompt) {
                            OutlinedTextField(
                                value = newPromptTitle,
                                onValueChange = { newPromptTitle = it },
                                label = { Text("Template Title") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = newPromptInstruction,
                                onValueChange = { newPromptInstruction = it },
                                label = { Text("Prompt Instruction") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(onClick = {
                                viewModel.savePromptTemplate(newPromptTitle, newPromptInstruction, "Custom")
                                newPromptTitle = ""
                                newPromptInstruction = ""
                                showAddPrompt = false
                            }) {
                                Text("Save Prompt Template")
                            }
                        }
                        templates.forEach { tpl ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedAction = null
                                        inputText = if (inputText.isBlank()) tpl.instruction else "${tpl.instruction}\n\n${inputText}"
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${tpl.title} (${tpl.category})", fontWeight = FontWeight.SemiBold)
                                        Text(tpl.instruction, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { viewModel.deletePromptTemplate(tpl.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete template")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiProvidersScreen(
    viewModel: MindSparQViewModel,
    config: KeyboardConfigState,
    onBack: () -> Unit
) {
    val providers by viewModel.providers.collectAsState()
    val cachedModels by viewModel.cachedModels.collectAsState()
    val usageRecords by viewModel.usageRecords.collectAsState()
    val validationMessage by viewModel.validationMessage.collectAsState()
    val isBusy by viewModel.isBusyCatalog.collectAsState()
    val hasGeminiKey by viewModel.hasGeminiByokKey.collectAsState()
    val hasOpenRouterKey by viewModel.hasOpenRouterKey.collectAsState()

    var geminiKeyInput by remember { mutableStateOf("") }
    var showGeminiKey by remember { mutableStateOf(false) }
    var showLegacyGemini by remember { mutableStateOf(false) }

    var openRouterKey by remember { mutableStateOf("") }
    var showOpenRouterKey by remember { mutableStateOf(false) }
    var openRouterBaseUrl by remember { mutableStateOf("https://openrouter.ai/api/v1") }
    var modelSearch by remember { mutableStateOf("") }
    var freeOnly by remember { mutableStateOf(true) }

    var showCustomDialog by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("https://api.openai.com/v1") }
    var customKey by remember { mutableStateOf("") }
    var customModel by remember { mutableStateOf("gpt-4o-mini") }
    val hasAnyKey by viewModel.hasAnyUserApiKey.collectAsState()

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.syncModelsOnScreenOpen()
    }

    val lastCatalogSyncText = remember(config.lastModelCatalogSyncAtMs) {
        if (config.lastModelCatalogSyncAtMs <= 0L) {
            "Pending first online sync"
        } else {
            val fmt = java.text.SimpleDateFormat("dd MMM, hh:mm a", java.util.Locale.getDefault())
            fmt.format(java.util.Date(config.lastModelCatalogSyncAtMs))
        }
    }

    val geminiCachedRaw = remember(cachedModels) {
        cachedModels.filter { it.providerId == "GEMINI_BYOK" }
    }
    val hasLegacyGemini = remember(geminiCachedRaw) {
        geminiCachedRaw.any { !com.mindsparq.keyboard.engine.ai.AiModelCatalogRanker.isGeminiModernOrNamed(it) }
    }
    val geminiByokModels = remember(geminiCachedRaw, showLegacyGemini) {
        val ranked = com.mindsparq.keyboard.engine.ai.AiModelCatalogRanker.rankGeminiModels(
            models = geminiCachedRaw,
            includeLegacy = showLegacyGemini
        )
        if (ranked.isNotEmpty()) {
            ranked
        } else {
            listOf(
                com.mindsparq.keyboard.core.data.AiModelCacheEntity("GEMINI_BYOK:gemini-4-helium", "GEMINI_BYOK", "gemini-4-helium", "Gemini 4 Helium", 2_000_000, false, true, "Next-gen Helium"),
                com.mindsparq.keyboard.core.data.AiModelCacheEntity("GEMINI_BYOK:gemini-4-hydrogen", "GEMINI_BYOK", "gemini-4-hydrogen", "Gemini 4 Hydrogen", 2_000_000, false, true, "Next-gen Hydrogen"),
                com.mindsparq.keyboard.core.data.AiModelCacheEntity("GEMINI_BYOK:gemini-4-neon", "GEMINI_BYOK", "gemini-4-neon", "Gemini 4 Neon", 2_000_000, false, true, "Next-gen Neon"),
                com.mindsparq.keyboard.core.data.AiModelCacheEntity("GEMINI_BYOK:gemini-4-carbon", "GEMINI_BYOK", "gemini-4-carbon", "Gemini 4 Carbon", 2_000_000, false, true, "Next-gen Carbon"),
                com.mindsparq.keyboard.core.data.AiModelCacheEntity("GEMINI_BYOK:gemini-4-argon", "GEMINI_BYOK", "gemini-4-argon", "Gemini 4 Argon", 2_000_000, false, true, "Next-gen Argon"),
                com.mindsparq.keyboard.core.data.AiModelCacheEntity("GEMINI_BYOK:gemini-3.8-pro", "GEMINI_BYOK", "gemini-3.8-pro", "Gemini 3.8 Pro", 2_000_000, false, true, "Gemini 3.8 Pro"),
                com.mindsparq.keyboard.core.data.AiModelCacheEntity("GEMINI_BYOK:gemini-3.5-pro", "GEMINI_BYOK", "gemini-3.5-pro", "Gemini 3.5 Pro", 2_000_000, false, true, "Gemini 3.5 Pro"),
                com.mindsparq.keyboard.core.data.AiModelCacheEntity("GEMINI_BYOK:gemini-3.5-flash", "GEMINI_BYOK", "gemini-3.5-flash", "Gemini 3.5 Flash", 1_048_576, true, true, "Gemini 3.5 Flash")
            )
        }
    }

    val openRouterRankedAll = remember(cachedModels) {
        com.mindsparq.keyboard.engine.ai.AiModelCatalogRanker.rankOpenRouterModels(
            cachedModels.filter { it.providerId == "OPENROUTER" }
        )
    }
    val openRouterLatestThreshold = remember(openRouterRankedAll) {
        com.mindsparq.keyboard.engine.ai.AiModelCatalogRanker.latestThresholdEpochSec(openRouterRankedAll)
    }
    val filteredOpenRouterModels = remember(openRouterRankedAll, modelSearch, freeOnly) {
        openRouterRankedAll.filter { m ->
            (!freeOnly || m.isFree) &&
                (modelSearch.isBlank() || m.displayName.contains(modelSearch, ignoreCase = true) || m.modelId.contains(modelSearch, ignoreCase = true))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("API Keys & AI Models") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ai_providers_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isBusy || !validationMessage.isNullOrBlank()) {
                item {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isBusy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            validationMessage?.let { Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium) }
                        }
                    }
                }
            }

            if (!hasAnyKey) {
                item {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Bring Your Own API Key (BYOK)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "AI features stay off until you enter your own Gemini, OpenRouter, or Custom OpenAI-compatible API key below. Keys are encrypted on-device via Android Keystore.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Active AI Provider", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            providers.filter { it.providerId != "GEMINI_AI_LOGIC" }.forEach { provider ->
                                FilterChip(
                                    selected = config.preferredAiProvider == provider.providerId,
                                    onClick = {
                                        viewModel.updateConfig { it.copy(preferredAiProvider = provider.providerId) }
                                    },
                                    label = { Text(provider.displayName) }
                                )
                            }
                        }
                    }
                }
            }

            // Gemini Direct API Key (BYOK) Section
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Gemini API Key (Direct & Latest Models)", style = MaterialTheme.typography.titleMedium)
                            if (hasGeminiKey) {
                                Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                    Text("Key Saved", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                        }
                        Text(
                            "Paste your Google AI Studio Gemini API key to validate it live and sync the latest Gemini models (encrypted via Android Keystore).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = geminiKeyInput,
                            onValueChange = { geminiKeyInput = it },
                            label = { Text(if (hasGeminiKey) "Replace Gemini API Key (AIza...)" else "Enter Gemini API Key (AIza...)") },
                            visualTransformation = if (showGeminiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                                    Icon(
                                        if (showGeminiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle Gemini key visibility"
                                    )
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gemini_key_input")
                        )
                        Text(
                            "Auto-syncs daily when online • Last sync: $lastCatalogSyncText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.saveAndTestGeminiKey(geminiKeyInput) },
                                modifier = Modifier.testTag("save_test_gemini_key_button")
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null)
                                Text(" Save & Validate Key")
                            }
                            if (hasGeminiKey) {
                                FilledTonalButton(
                                    onClick = { viewModel.refreshGeminiModels() },
                                    modifier = Modifier.testTag("sync_gemini_models_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                    Text(" Sync")
                                }
                                OutlinedButton(
                                    onClick = {
                                        geminiKeyInput = ""
                                        viewModel.clearGeminiKey()
                                    },
                                    modifier = Modifier.testTag("clear_gemini_key_button")
                                ) {
                                    Text("Clear")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Latest Gemini Models (3.5+ / Argon–Helium)", style = MaterialTheme.typography.labelLarge)
                            if (hasLegacyGemini) {
                                FilterChip(
                                    selected = showLegacyGemini,
                                    onClick = { showLegacyGemini = !showLegacyGemini },
                                    label = { Text("Show <3.5") },
                                    modifier = Modifier.testTag("gemini_toggle_legacy_chip")
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            geminiByokModels.take(30).forEach { model ->
                                val selected = config.preferredAiProvider == "GEMINI_BYOK" && config.geminiByokModel == model.modelId
                                val tokBadge = com.mindsparq.keyboard.engine.ai.AiModelCatalogRanker.formatContextTokens(model.contextLength)
                                val baseLabel = if (model.displayName != model.modelId && model.displayName.length < 28) model.displayName else model.modelId
                                FilterChip(
                                    selected = selected,
                                    onClick = { viewModel.selectAiModel("GEMINI_BYOK", model.modelId) },
                                    label = { Text("$baseLabel • $tokBadge") }
                                )
                            }
                        }
                    }
                }
            }

            // Strictly BYOK-only: Built-in keyless cloud quota removed so end users always use their own key.

            // OpenRouter Section
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("OpenRouter API Key & Latest Models", style = MaterialTheme.typography.titleMedium)
                            if (hasOpenRouterKey) {
                                Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                    Text("Key Saved", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                        }
                        Text(
                            "Browse the live OpenRouter catalogue, or save and validate your own encrypted API key.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = openRouterBaseUrl,
                            onValueChange = { openRouterBaseUrl = it },
                            label = { Text("Base URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = openRouterKey,
                            onValueChange = { openRouterKey = it },
                            label = { Text(if (hasOpenRouterKey) "Replace OpenRouter API Key (sk-or-...)" else "OpenRouter API Key (sk-or-...)") },
                            visualTransformation = if (showOpenRouterKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showOpenRouterKey = !showOpenRouterKey }) {
                                    Icon(
                                        if (showOpenRouterKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle OpenRouter key visibility"
                                    )
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("openrouter_key_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.saveAndTestOpenRouterKey(openRouterKey, openRouterBaseUrl) },
                                modifier = Modifier.testTag("save_test_openrouter_button")
                            ) {
                                Text("Save & Validate")
                            }
                            FilledTonalButton(
                                onClick = { viewModel.refreshOpenRouterModels() },
                                modifier = Modifier.testTag("sync_openrouter_models_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Text(" Sync Latest")
                            }
                            if (hasOpenRouterKey) {
                                OutlinedButton(
                                    onClick = {
                                        openRouterKey = ""
                                        viewModel.clearOpenRouterKey()
                                    },
                                    modifier = Modifier.testTag("clear_openrouter_key_button")
                                ) {
                                    Text("Clear")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = modelSearch,
                            onValueChange = { modelSearch = it },
                            label = { Text("Filter models (${filteredOpenRouterModels.size})") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FilterChip(
                            selected = freeOnly,
                            onClick = { freeOnly = !freeOnly },
                            label = { Text("Free Models Only") },
                            modifier = Modifier.testTag("openrouter_free_only_chip")
                        )
                        Text(
                            "Ranked: FREE first → LATEST releases → Highest token context down",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        filteredOpenRouterModels.take(40).forEach { model ->
                            val isSelected = config.openRouterModel == model.modelId && config.preferredAiProvider == "OPENROUTER"
                            val isLatest = com.mindsparq.keyboard.engine.ai.AiModelCatalogRanker.isOpenRouterLatest(model, openRouterLatestThreshold)
                            val tokBadge = com.mindsparq.keyboard.engine.ai.AiModelCatalogRanker.formatContextTokens(model.contextLength)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectAiModel("OPENROUTER", model.modelId) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(model.displayName, fontWeight = FontWeight.SemiBold)
                                        Text("${model.modelId} • $tokBadge", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (isLatest) {
                                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                                                Text("LATEST", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                        }
                                        if (model.isFree) {
                                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                                Text("FREE", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Custom OpenAI-Compatible Provider
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Custom OpenAI-Compatible Endpoint", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = { showCustomDialog = !showCustomDialog }) {
                                Text(if (showCustomDialog) "Hide" else "Add")
                            }
                        }
                        if (showCustomDialog) {
                            OutlinedTextField(value = customName, onValueChange = { customName = it }, label = { Text("Provider Name") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = customUrl, onValueChange = { customUrl = it }, label = { Text("Base URL") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = customModel, onValueChange = { customModel = it }, label = { Text("Default Model ID") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(
                                value = customKey,
                                onValueChange = { customKey = it },
                                label = { Text("API Key (encrypted via Keystore)") },
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(onClick = {
                                if (customName.isNotBlank() && customUrl.isNotBlank()) {
                                    viewModel.addCustomProvider(customName, customUrl, customKey, customModel)
                                    showCustomDialog = false
                                }
                            }) {
                                Text("Save Custom Provider")
                            }
                        }
                    }
                }
            }

            // Usage Records
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent AI Requests (${usageRecords.size})", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = { viewModel.clearAiUsage() }) {
                                Text("Clear Log")
                            }
                        }
                        if (usageRecords.isEmpty()) {
                            Text("No AI requests recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            usageRecords.take(8).forEach { rec ->
                                Text(
                                    "• ${rec.modelId} (${rec.taskType}) — ${rec.latencyMs}ms — ${if (rec.success) "OK" else "Failed"}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VoiceSettingsScreen(
    viewModel: MindSparQViewModel,
    config: KeyboardConfigState,
    onBack: () -> Unit
) {
    val voiceState by viewModel.voiceState.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.voiceController.refreshCapabilities(config.voiceLanguageTag)
    }

    val systemVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS).orEmpty()
        val spoken = com.mindsparq.keyboard.engine.voice.VoiceInputController
            .selectBestMultilingualTranscript(matches, isAutoMode = config.voiceLanguageTag == "auto")
        if (spoken.isNotBlank()) {
            val formatted = com.mindsparq.keyboard.engine.voice.VoiceInputController.applyBasicPunctuation(spoken)
            viewModel.previewBridge.commitText("$formatted ")
        }
    }

    val launchSystemVoiceFallback: () -> Unit = {
        val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(
                android.speech.RecognizerIntent.EXTRA_LANGUAGE,
                if (config.voiceLanguageTag == "auto") "ne-NP" else config.voiceLanguageTag
            )
            putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Speak Nepali, Hindi, or English...")
        }
        runCatching { systemVoiceLauncher.launch(intent) }
    }

    val voiceLanguages = listOf(
        com.mindsparq.keyboard.engine.voice.VoiceUiState.AUTO_LANGUAGE_TAG to "Auto (NE • HI • EN)",
        "ne-NP" to "Nepali (नेपाली)",
        "hi-IN" to "Hindi (हिन्दी)",
        "en-US" to "English (US)",
        "en-IN" to "English (India)"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Voice Engine & Auto Detection") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("voice_settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Voice Permission & Status", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Microphone for Voice Typing", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (voiceState.hasMicPermission) "Granted • Ready for dictation" else "Turn ON to grant microphone access immediately",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = voiceState.hasMicPermission,
                                onCheckedChange = { enable ->
                                    if (enable) {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        runCatching {
                                            context.startActivity(
                                                android.content.Intent(
                                                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    android.net.Uri.parse("package:${context.packageName}")
                                                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("voice_mic_permission_switch")
                            )
                        }
                        Text("Active Voice Mode: ${voiceState.detectedLocaleLabel}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Speech Service: ${if (voiceState.isRecognitionAvailable) "Ready" else "Using System Dialog Fallback"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Voice Language & Auto Switch", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Auto mode detects Nepali (नेपाली), Hindi (हिन्दी), and English automatically as you speak.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            voiceLanguages.forEach { (tag, label) ->
                                FilterChip(
                                    selected = config.voiceLanguageTag == tag,
                                    onClick = {
                                        viewModel.updateConfig { it.copy(voiceLanguageTag = tag) }
                                        viewModel.voiceController.refreshCapabilities(tag)
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (!voiceState.hasMicPermission) {
                                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else if (voiceState.isListening) {
                                        viewModel.voiceController.stopListening()
                                    } else {
                                        viewModel.voiceController.startListening(
                                            languageTag = config.voiceLanguageTag,
                                            keyboardLanguageHint = config.activeLanguage.code,
                                            onTranscriptReady = { viewModel.previewBridge.commitText("$it ") },
                                            onVoiceCommand = {},
                                            onRequestSystemFallback = launchSystemVoiceFallback
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("voice_test_button")
                            ) {
                                Icon(if (voiceState.isListening) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                                Text(if (voiceState.isListening) " Stop Listening" else " Test Mic Dictation")
                            }
                            if (voiceState.hasMicPermission) {
                                OutlinedButton(onClick = launchSystemVoiceFallback) {
                                    Text("System Mic")
                                }
                            }
                        }

                        if (voiceState.isListening) {
                            LinearProgressIndicator(
                                progress = { (voiceState.rmsDb / 12f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (voiceState.partialText.isNotEmpty()) {
                            Text("Listening: ${voiceState.partialText}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (voiceState.finalText.isNotEmpty()) {
                            Text("Last Transcript: ${voiceState.finalText}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                        voiceState.errorMessage?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Spoken Voice Commands", style = MaterialTheme.typography.titleMedium)
                        listOf(
                            "\"delete last word\" / \"अन्तिम शब्द मेटाऊ\" / \"आखिरी शब्द हटाओ\"",
                            "\"delete last sentence\" / \"अन्तिम वाक्य मेटाऊ\"",
                            "\"new paragraph\" / \"नयाँ अनुच्छेद\" / \"नया पैराग्राफ\"",
                            "\"add comma\" / \"अल्पविराम\" • \"add full stop\" / \"पूर्णविराम\"",
                            "\"make this professional\" • \"translate into english\""
                        ).forEach { cmd ->
                            Text("• $cmd", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionaryScreen(
    viewModel: MindSparQViewModel,
    config: KeyboardConfigState,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    val personalWords by viewModel.personalWords.collectAsState()
    val aiState by viewModel.aiState.collectAsState()
    val hasAnyUserApiKey by viewModel.hasAnyUserApiKey.collectAsState()
    var query by remember { mutableStateOf("") }
    var newWord by remember { mutableStateOf("") }

    val localHits = remember(query) {
        viewModel.container.dictionaryEngine.lookupLocalDictionary(query)
    }
    val romanCandidates = remember(query) {
        if (query.isNotBlank() && query.all { it.isLetter() }) {
            RomanNepaliTransliterator.transliterateCandidates(query, mixedEnglishMode = false).take(3)
        } else {
            emptyList()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bilingual Dictionary & Personal Words") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("dictionary_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Search English, Nepali, or Romanized word") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dictionary_search_input")
                        )
                        if (romanCandidates.isNotEmpty()) {
                            Text(
                                "Nepali Phonetic Match: " + romanCandidates.joinToString(" • ") { it.text },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (query.isNotBlank()) {
                            if (hasAnyUserApiKey) {
                                FilledTonalButton(
                                    onClick = {
                                        viewModel.runAiWriting(query, WritingAction.EXPLAIN_SIMPLE, TonePreset.CASUAL)
                                    },
                                    modifier = Modifier.testTag("ask_ai_dictionary_button")
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                    Text(" Ask AI Deep Context")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onNavigate(AppRoutes.AI_PROVIDERS) },
                                    modifier = Modifier.testTag("dictionary_add_key_button")
                                ) {
                                    Icon(Icons.Default.Key, contentDescription = null)
                                    Text(" Add Your API Key for AI Context")
                                }
                            }
                        }
                    }
                }
            }

            if (aiState is AiUiState.Success || aiState is AiUiState.Streaming || aiState is AiUiState.Error) {
                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("AI Generated Context", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            when (val st = aiState) {
                                is AiUiState.Streaming -> Text(st.text)
                                is AiUiState.Success -> Text(st.text)
                                is AiUiState.Error -> Text(st.message, color = MaterialTheme.colorScheme.error)
                                else -> Unit
                            }
                        }
                    }
                }
            }

            items(localHits, key = { it.word }) { entry ->
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${entry.word}  ${entry.ipa}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                                    Text("Verified Local", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Text("${entry.language} • ${entry.partOfSpeech}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("English: ${entry.meaningEn}", style = MaterialTheme.typography.bodyMedium)
                        Text("नेपाली: ${entry.meaningNe}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        if (entry.synonyms.isNotEmpty()) {
                            Text("Synonyms: ${entry.synonyms.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (entry.antonyms.isNotEmpty()) {
                            Text("Antonyms: ${entry.antonyms.joinToString(", ")}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Example: ${entry.example}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Personal Learned Words (${personalWords.size})", style = MaterialTheme.typography.titleMedium)
                            if (personalWords.isNotEmpty()) {
                                OutlinedButton(onClick = { viewModel.clearPersonalDictionary() }) {
                                    Text("Clear")
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newWord,
                                onValueChange = { newWord = it },
                                label = { Text("Add custom word") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = {
                                viewModel.addPersonalWord(newWord, config.activeLanguage)
                                newWord = ""
                            }) {
                                Text("Add")
                            }
                        }
                        personalWords.take(20).forEach { pw ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${pw.word} (${pw.language} • used ${pw.frequency}x)")
                                IconButton(onClick = { viewModel.deletePersonalWord(pw.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete word")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
