package com.mindsparq.keyboard.ime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.di.AppContainer
import com.mindsparq.keyboard.engine.ai.AiStreamEvent
import com.mindsparq.keyboard.engine.ai.TonePreset
import com.mindsparq.keyboard.engine.ai.WritingAction
import com.mindsparq.keyboard.engine.nepali.DictionaryEntry
import com.mindsparq.keyboard.ui.theme.KeyboardPalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
internal fun InlineAiWritingPanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    isSensitiveField: Boolean,
    isInSystemIme: Boolean,
    onGrantConsent: () -> Unit,
    onOpenSettingsApp: (String) -> Unit,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var customPrompt by remember { mutableStateOf("") }
    var selectedTone by remember { mutableStateOf(TonePreset.PROFESSIONAL) }
    var isStreaming by remember { mutableStateOf(false) }
    var outputText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var modelLabel by remember {
        mutableStateOf(
            when (config.preferredAiProvider) {
                "GEMINI_BYOK" -> config.geminiByokModel
                "OPENROUTER" -> config.openRouterModel
                else -> config.preferredGeminiModel
            }
        )
    }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    var hasUserApiKey by remember {
        mutableStateOf(
            container.aiGateway.hasGeminiByokKey() || container.aiGateway.hasOpenRouterKey()
        )
    }
    LaunchedEffect(config.preferredAiProvider) {
        hasUserApiKey = container.aiGateway.hasAnyUserApiKey()
    }

    fun runAction(action: WritingAction?, rawPrompt: String? = null) {
        if (!hasUserApiKey) {
            errorMsg = "API Key Required: Add your own Gemini or OpenRouter API key first."
            return
        }
        val targetText = rawPrompt?.takeIf { it.isNotBlank() } ?: bridge.getSelectedOrCurrentText().trim()
        if (targetText.isBlank()) {
            errorMsg = "Type or select text first, or enter a prompt."
            return
        }
        activeJob?.cancel()
        activeJob = scope.launch {
            isStreaming = true
            errorMsg = null
            outputText = ""
            val flow = if (action != null) {
                container.aiGateway.runWritingAction(
                    inputText = targetText,
                    action = action,
                    tone = selectedTone,
                    providerId = config.preferredAiProvider,
                    preferredGeminiModel = config.preferredGeminiModel,
                    geminiByokModel = config.geminiByokModel,
                    openRouterModel = config.openRouterModel,
                    highThinking = config.highThinkingEnabled
                )
            } else {
                container.aiGateway.streamPrompt(
                    prompt = targetText,
                    providerId = config.preferredAiProvider,
                    preferredGeminiModel = config.preferredGeminiModel,
                    geminiByokModel = config.geminiByokModel,
                    openRouterModel = config.openRouterModel,
                    highThinking = config.highThinkingEnabled,
                    taskType = "INLINE_CHAT"
                )
            }
            flow.collectLatest { event ->
                when (event) {
                    is AiStreamEvent.Chunk -> {
                        outputText = event.accumulatedText
                        modelLabel = event.modelUsed
                    }
                    is AiStreamEvent.Completed -> {
                        outputText = event.fullText
                        modelLabel = event.modelUsed
                        isStreaming = false
                    }
                    is AiStreamEvent.Error -> {
                        errorMsg = event.message
                        isStreaming = false
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        PanelBackHeader(
            title = "AI & Grammar ($modelLabel)",
            palette = palette,
            onBack = { activeJob?.cancel(); onClose() },
            onResizePanel = onResizePanel
        ) {
            OutlinedButton(
                onClick = { onOpenSettingsApp("ai_providers") },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(26.dp)
            ) {
                Text("API Keys", fontSize = 10.sp, color = palette.accent)
            }
        }

        if (isSensitiveField) {
            Text("Disabled on password/sensitive fields for privacy.", fontSize = 13.sp, color = palette.keySubText)
            return
        }

        if (!hasUserApiKey) {
            Surface(
                color = palette.keyBackground,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text("Your Own API Key Required", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.keyText)
                    }
                    Text(
                        "Cloud AI features require your own Gemini, OpenRouter, or custom API key. Normal keyboard, Nepali typing, Voice & S-Pen work free without a key.",
                        fontSize = 12.sp,
                        color = palette.keySubText
                    )
                    Button(
                        onClick = { onOpenSettingsApp("ai_providers") },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("inline_ai_add_key_btn")
                    ) {
                        Text("Add Your API Key", fontSize = 12.sp, color = palette.onAccent)
                    }
                }
            }
            return
        }

        if (!config.aiCloudConsentGranted) {
            Surface(
                color = palette.keyBackground,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Explicit AI Consent: Text is sent using your API key only when you tap an AI action.",
                        fontSize = 13.sp,
                        color = palette.keyText
                    )
                    Button(
                        onClick = onGrantConsent,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Allow Explicit AI Requests", fontSize = 13.sp, color = palette.onAccent)
                    }
                }
            }
            return
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(
                listOf(
                    WritingAction.FIX_GRAMMAR,
                    WritingAction.PROFESSIONALIZE,
                    WritingAction.REWRITE,
                    WritingAction.TRANSLATE_TO_NEPALI,
                    WritingAction.TRANSLATE_TO_ENGLISH,
                    WritingAction.SUMMARIZE,
                    WritingAction.DEEP_REASONING
                )
            ) { action ->
                FilterChip(
                    selected = false,
                    onClick = { runAction(action) },
                    label = { Text(action.shortLabel, fontSize = 11.sp) }
                )
            }
        }

        if (!isInSystemIme && outputText.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(
                    value = customPrompt,
                    onValueChange = { customPrompt = it },
                    placeholder = { Text("Ask AI or tap Grammar chip above...", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                )
                IconButton(
                    onClick = {
                        if (isStreaming) {
                            activeJob?.cancel()
                            isStreaming = false
                        } else {
                            runAction(null, customPrompt)
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (isStreaming) Icons.Default.Stop else Icons.AutoMirrored.Filled.Send,
                        contentDescription = if (isStreaming) "Stop" else "Send",
                        tint = palette.accent
                    )
                }
            }
        }

        if (isStreaming && outputText.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.accent)
                Text("Generating with $modelLabel...", fontSize = 12.sp, color = palette.keySubText)
            }
        }
        errorMsg?.let { err ->
            Text(err, fontSize = 12.sp, color = Color(0xFFDC2626), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }

        Surface(
            color = palette.keyBackground,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    item {
                        Text(
                            text = outputText.ifBlank {
                                "Tap Grammar, Rewrite, or Translate above to polish your text cleanly in large readable text."
                            },
                            fontSize = config.aiOutputFontSizeSp.sp,
                            lineHeight = (config.aiOutputFontSizeSp + 6f).sp,
                            color = if (outputText.isBlank()) palette.keySubText else palette.keyText
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (outputText.isNotEmpty()) {
                            Button(
                                onClick = { bridge.commitText(outputText) },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("Insert", fontSize = 11.sp, color = palette.onAccent)
                            }
                            OutlinedButton(
                                onClick = { bridge.replaceSelectedOrComposing(outputText, replaceWholeSentenceIfNone = true) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("Replace", fontSize = 11.sp, color = palette.keyText)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onOpenSettingsApp("ai_assistant") },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("Full AI Studio", fontSize = 11.sp, color = palette.accent)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    container.preferences.update { it.copy(aiOutputFontSizeSp = (it.aiOutputFontSizeSp - 2f).coerceAtLeast(13f)) }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) { Text("A-", fontSize = 11.sp, color = palette.keyText) }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    container.preferences.update { it.copy(aiOutputFontSizeSp = (it.aiOutputFontSizeSp + 2f).coerceAtMost(24f)) }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) { Text("A+", fontSize = 11.sp, color = palette.keyText) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun InlineTranslatePanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    isSensitiveField: Boolean,
    isInSystemIme: Boolean,
    onGrantConsent: () -> Unit,
    onOpenSettingsApp: (String) -> Unit,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var targetLang by remember { mutableStateOf("Nepali") }
    var sourceInput by remember { mutableStateOf(bridge.getSelectedOrCurrentText().trim()) }
    var translated by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var hasUserApiKey by remember {
        mutableStateOf(
            container.aiGateway.hasGeminiByokKey() || container.aiGateway.hasOpenRouterKey()
        )
    }
    LaunchedEffect(config.preferredAiProvider) {
        hasUserApiKey = container.aiGateway.hasAnyUserApiKey()
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PanelBackHeader(title = "Translate", palette = palette, onBack = onClose, onResizePanel = onResizePanel) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Nepali", "English", "Hindi").forEach { lang ->
                    FilterChip(
                        selected = targetLang == lang,
                        onClick = { targetLang = lang },
                        label = { Text("→ $lang", fontSize = 10.sp) }
                    )
                }
            }
        }

        if (isSensitiveField) {
            Text("Disabled on password/sensitive fields for privacy.", fontSize = 13.sp, color = palette.keySubText)
            return
        }

        if (!hasUserApiKey) {
            Surface(
                color = palette.keyBackground,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("API Key Required for AI Translation", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.keyText)
                    Text(
                        "Add your own Gemini or OpenRouter API key to unlock AI translation.",
                        fontSize = 12.sp,
                        color = palette.keySubText
                    )
                    Button(
                        onClick = { onOpenSettingsApp("ai_providers") },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.testTag("inline_translate_add_key_btn")
                    ) {
                        Text("Add Your API Key", fontSize = 12.sp, color = palette.onAccent)
                    }
                }
            }
            return
        }

        if (!config.aiCloudConsentGranted) {
            Button(onClick = onGrantConsent, colors = ButtonDefaults.buttonColors(containerColor = palette.accent)) {
                Text("Allow Explicit AI Translation", fontSize = 12.sp, color = palette.onAccent)
            }
            return
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (isInSystemIme) {
                Text(
                    text = if (sourceInput.isBlank()) "Type text in app first to translate" else sourceInput,
                    fontSize = 12.sp,
                    color = palette.keyText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            } else {
                OutlinedTextField(
                    value = sourceInput,
                    onValueChange = { sourceInput = it },
                    placeholder = { Text("Text to translate...", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).height(44.dp)
                )
            }
            Button(
                onClick = {
                    val toTranslate = if (isInSystemIme) bridge.getSelectedOrCurrentText().trim().ifEmpty { sourceInput } else sourceInput
                    if (toTranslate.isBlank()) return@Button
                    sourceInput = toTranslate
                    scope.launch {
                        loading = true
                        error = null
                        val action = when (targetLang) {
                            "Nepali" -> WritingAction.TRANSLATE_TO_NEPALI
                            "Hindi" -> WritingAction.TRANSLATE_TO_HINDI
                            else -> WritingAction.TRANSLATE_TO_ENGLISH
                        }
                        container.aiGateway.runWritingAction(
                            inputText = toTranslate,
                            action = action,
                            providerId = config.preferredAiProvider,
                            preferredGeminiModel = config.preferredGeminiModel,
                            geminiByokModel = config.geminiByokModel,
                            openRouterModel = config.openRouterModel
                        ).collectLatest { ev ->
                            when (ev) {
                                is AiStreamEvent.Chunk -> translated = ev.accumulatedText
                                is AiStreamEvent.Completed -> { translated = ev.fullText; loading = false }
                                is AiStreamEvent.Error -> { error = ev.message; loading = false }
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Text(if (loading) "..." else "Go", fontSize = 12.sp, color = palette.onAccent)
            }
        }
        error?.let { Text(it, fontSize = 12.sp, color = Color(0xFFDC2626)) }
        Surface(
            color = palette.keyBackground,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    item {
                        Text(
                            text = translated.ifBlank { "Translation appears here in large readable text." },
                            fontSize = config.aiOutputFontSizeSp.sp,
                            lineHeight = (config.aiOutputFontSizeSp + 6f).sp,
                            color = if (translated.isBlank()) palette.keySubText else palette.keyText
                        )
                    }
                }
                if (translated.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { bridge.commitText(translated) }, modifier = Modifier.height(30.dp), contentPadding = PaddingValues(horizontal = 10.dp)) {
                            Text("Insert", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { bridge.replaceSelectedOrComposing(translated, true) }, modifier = Modifier.height(30.dp), contentPadding = PaddingValues(horizontal = 10.dp)) {
                            Text("Replace", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun InlineDictionaryPanel(
    container: AppContainer,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    isInSystemIme: Boolean,
    onOpenSettingsApp: (String) -> Unit,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    var query by remember {
        mutableStateOf(
            bridge.getSelectedOrCurrentText()
                .trim()
                .split(Regex("\\s+"))
                .lastOrNull()
                .orEmpty()
        )
    }
    val matches = remember(query) { container.dictionaryEngine.lookupLocalDictionary(query) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PanelBackHeader(
            title = if (isInSystemIme) (if (query.isBlank()) "Dictionary (EN/NE)" else "Word: $query") else "Dictionary",
            palette = palette,
            onBack = onClose,
            onResizePanel = onResizePanel
        ) {
            OutlinedButton(
                onClick = { onOpenSettingsApp("dictionary") },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(26.dp)
            ) {
                Text("Search All", fontSize = 10.sp, color = palette.accent)
            }
        }
        if (!isInSystemIme) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Word Intelligence (EN/NE)...", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().height(44.dp)
            )
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (matches.isEmpty()) {
                item {
                    Text(
                        "No exact local entry for \"$query\". Tap Search All for full AI dictionary.",
                        fontSize = 13.sp,
                        color = palette.keySubText,
                        modifier = Modifier.padding(6.dp)
                    )
                }
            } else {
                items(matches) { entry: DictionaryEntry ->
                    Surface(color = palette.keyBackground, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("${entry.word}  ${entry.ipa}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                                Text("Verified Local", fontSize = 10.sp, color = Color(0xFF15803D))
                            }
                            Text("नेपाली: ${entry.meaningNe}", fontSize = 12.sp, color = palette.keyText)
                            Text(entry.meaningEn, fontSize = 12.sp, color = palette.keySubText)
                            if (entry.synonyms.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    entry.synonyms.forEach { syn ->
                                        Text(
                                            text = syn,
                                            fontSize = 11.sp,
                                            color = palette.accent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(palette.accent.copy(alpha = 0.12f))
                                                .clickable { bridge.commitText("$syn ") }
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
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
