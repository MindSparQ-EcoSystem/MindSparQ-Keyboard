package com.mindsparq.keyboard.ui

import android.app.Application
import android.content.Context
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mindsparq.keyboard.core.data.AiModelCacheEntity
import com.mindsparq.keyboard.core.data.AiProviderConfigEntity
import com.mindsparq.keyboard.core.data.AiUsageRecordEntity
import com.mindsparq.keyboard.core.data.FeatureFlagEntity
import com.mindsparq.keyboard.core.data.FontChoice
import com.mindsparq.keyboard.core.data.InputLanguageMode
import com.mindsparq.keyboard.core.data.KeyboardAlignment
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.data.OfflineModelEntity
import com.mindsparq.keyboard.core.data.OneHandedMode
import com.mindsparq.keyboard.core.data.PersonalWordEntity
import com.mindsparq.keyboard.core.data.PromptTemplateEntity
import com.mindsparq.keyboard.core.data.TextSnippetEntity
import com.mindsparq.keyboard.core.data.ThemeConfigEntity
import com.mindsparq.keyboard.core.data.ThemePresetId
import com.mindsparq.keyboard.core.di.AppContainer
import com.mindsparq.keyboard.engine.ai.AiStreamEvent
import com.mindsparq.keyboard.engine.ai.TonePreset
import com.mindsparq.keyboard.engine.ai.WritingAction
import com.mindsparq.keyboard.engine.clipboard.DecryptedClipItem
import com.mindsparq.keyboard.engine.voice.VoiceInputController
import com.mindsparq.keyboard.engine.voice.VoiceUiState
import com.mindsparq.keyboard.ime.PreviewInputBridge
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String, val modelUsed: String) : AiUiState
    data class Success(val text: String, val modelUsed: String, val latencyMs: Long) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class ImeStatus(
    val isEnabled: Boolean = false,
    val isDefault: Boolean = false
)

class MindSparQViewModel(application: Application) : AndroidViewModel(application) {

    val container: AppContainer = AppContainer.get(application)
    val previewBridge = PreviewInputBridge()
    val voiceController = VoiceInputController(application)

    val config: StateFlow<KeyboardConfigState> = container.preferences.configFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KeyboardConfigState())

    val clips: StateFlow<List<DecryptedClipItem>> = container.clipboardManager.clipsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val snippets: StateFlow<List<TextSnippetEntity>> = container.clipboardManager.snippetsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val personalWords: StateFlow<List<PersonalWordEntity>> = container.database.personalDictionaryDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedThemes: StateFlow<List<ThemeConfigEntity>> = container.database.themeConfigDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val providers: StateFlow<List<AiProviderConfigEntity>> = container.aiGateway.providersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cachedModels: StateFlow<List<AiModelCacheEntity>> = container.aiGateway.allModelsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val usageRecords: StateFlow<List<AiUsageRecordEntity>> = container.aiGateway.usageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val promptTemplates: StateFlow<List<PromptTemplateEntity>> = container.database.promptTemplateDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val offlineModels: StateFlow<List<OfflineModelEntity>> = container.database.offlineModelDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val featureFlags: StateFlow<List<FeatureFlagEntity>> = container.database.featureFlagDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val voiceState: StateFlow<VoiceUiState> = voiceController.state

    private val _imeStatus = MutableStateFlow(ImeStatus())
    val imeStatus: StateFlow<ImeStatus> = _imeStatus.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _validationMessage = MutableStateFlow<String?>(null)
    val validationMessage: StateFlow<String?> = _validationMessage.asStateFlow()

    private val _isBusyCatalog = MutableStateFlow(false)
    val isBusyCatalog: StateFlow<Boolean> = _isBusyCatalog.asStateFlow()

    private val _hasGeminiByokKey = MutableStateFlow(container.aiGateway.hasGeminiByokKey())
    val hasGeminiByokKey: StateFlow<Boolean> = _hasGeminiByokKey.asStateFlow()

    private val _hasOpenRouterKey = MutableStateFlow(container.aiGateway.hasOpenRouterKey())
    val hasOpenRouterKey: StateFlow<Boolean> = _hasOpenRouterKey.asStateFlow()

    private val _hasAnyUserApiKey = MutableStateFlow(
        container.aiGateway.hasGeminiByokKey() || container.aiGateway.hasOpenRouterKey()
    )
    val hasAnyUserApiKey: StateFlow<Boolean> = _hasAnyUserApiKey.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateDownloadedReady = MutableStateFlow(false)
    val updateDownloadedReady: StateFlow<Boolean> = _updateDownloadedReady.asStateFlow()

    private val _showUpdatePromptDialog = MutableStateFlow(false)
    val showUpdatePromptDialog: StateFlow<Boolean> = _showUpdatePromptDialog.asStateFlow()

    private var activeAiJob: Job? = null

    init {
        refreshImeStatus()
        refreshApiKeyStates()
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { container.clipboardManager.purgeExpired() }
            runCatching {
                val cfg = container.preferences.configFlow.first()
                if (cfg.autoUpdateCheckEnabled) {
                    container.updateCoordinator.schedulePeriodic24HourCheck()
                    val outcome = container.updateCoordinator.checkIfDueOnLaunchOrWorker()
                    if (outcome.updateAvailable) {
                        maybeShowUpdatePrompt(outcome.availableVersionName, outcome.availableVersionCode)
                    }
                }
            }
            runCatching {
                container.aiGateway.syncAllCatalogsIfDue(container.preferences, force = false)
            }
        }
        // Reactively check for updates & daily AI model updates as soon as the device comes online
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            container.updateCoordinator.observeOnlineEvents().collectLatest { isOnline ->
                if (!isOnline) return@collectLatest
                runCatching {
                    val cfg = container.preferences.configFlow.first()
                    if (cfg.autoUpdateCheckEnabled) {
                        val outcome = container.updateCoordinator.checkOnBecameOnline()
                        if (outcome.updateAvailable) {
                            maybeShowUpdatePrompt(outcome.availableVersionName, outcome.availableVersionCode)
                        }
                    }
                }
                runCatching {
                    container.aiGateway.syncAllCatalogsIfDue(container.preferences, force = false)
                }
            }
        }
    }

    private suspend fun maybeShowUpdatePrompt(versionName: String, versionCode: Int, force: Boolean = false) {
        val versionKey = versionName.ifBlank { versionCode.toString() }
        val cfg = container.preferences.configFlow.first()
        if (force || cfg.dismissedUpdateVersion != versionKey) {
            _showUpdatePromptDialog.value = true
        }
    }

    fun dismissUpdatePrompt(remindLater: Boolean = true) {
        _showUpdatePromptDialog.value = false
        if (remindLater) {
            val cfg = config.value
            val versionKey = cfg.availableVersionName.ifBlank { cfg.availableVersionCode.toString() }
            if (versionKey.isNotBlank() && versionKey != "0") {
                viewModelScope.launch {
                    container.preferences.update { it.copy(dismissedUpdateVersion = versionKey) }
                }
            }
        }
    }

    fun refreshApiKeyStates() {
        _hasGeminiByokKey.value = container.aiGateway.hasGeminiByokKey()
        _hasOpenRouterKey.value = container.aiGateway.hasOpenRouterKey()
        viewModelScope.launch {
            _hasAnyUserApiKey.value = container.aiGateway.hasAnyUserApiKey()
        }
    }

    fun refreshImeStatus() {
        val ctx = getApplication<Application>()
        val pkg = ctx.packageName
        val imm = runCatching {
            ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        }.getOrNull()
        val enabledByImm = runCatching {
            imm?.enabledInputMethodList?.any { it.packageName == pkg } ?: false
        }.getOrDefault(false)
        val enabledBySettings = runCatching {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_INPUT_METHODS)
                ?.contains(pkg) == true
        }.getOrDefault(false)
        val defaultIme = runCatching {
            Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        }.getOrNull().orEmpty()
        _imeStatus.value = ImeStatus(
            isEnabled = enabledByImm || enabledBySettings,
            isDefault = defaultIme.startsWith(pkg)
        )
        voiceController.refreshCapabilities(config.value.voiceLanguageTag)
    }

    fun updateConfig(transform: (KeyboardConfigState) -> KeyboardConfigState) {
        viewModelScope.launch { container.preferences.update(transform) }
    }

    fun checkForAppUpdatesNow() {
        if (_isCheckingUpdate.value) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            runCatching {
                val outcome = container.updateCoordinator.checkNow(manualTrigger = true)
                if (outcome.updateAvailable) {
                    maybeShowUpdatePrompt(outcome.availableVersionName, outcome.availableVersionCode, force = true)
                }
            }
            _isCheckingUpdate.value = false
        }
    }

    fun checkUpdatesOnResumeIfDue() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val cfg = container.preferences.configFlow.first()
                if (!cfg.autoUpdateCheckEnabled) return@runCatching
                val outcome = container.updateCoordinator.checkOnBecameOnline()
                if (outcome.updateAvailable) {
                    maybeShowUpdatePrompt(outcome.availableVersionName, outcome.availableVersionCode)
                }
            }
        }
    }

    fun toggleAutoUpdateCheck(enabled: Boolean) {
        viewModelScope.launch {
            container.preferences.update { it.copy(autoUpdateCheckEnabled = enabled) }
            if (enabled) {
                container.updateCoordinator.schedulePeriodic24HourCheck()
                checkForAppUpdatesNow()
            } else {
                container.updateCoordinator.cancelPeriodicCheck()
            }
        }
    }

    fun setUpdateDownloadedReady(ready: Boolean) {
        _updateDownloadedReady.value = ready
        if (ready) {
            _showUpdatePromptDialog.value = true
        }
    }

    fun resetCustomization() {
        viewModelScope.launch { container.preferences.resetAllCustomization() }
    }

    fun saveCustomBackgroundPhoto(uri: android.net.Uri) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val ctx = getApplication<Application>()
                val outFile = java.io.File(ctx.filesDir, "keyboard_bg_${System.currentTimeMillis()}.jpg")
                // Clean old background photos
                ctx.filesDir.listFiles { f -> f.name.startsWith("keyboard_bg_") }?.forEach { it.delete() }
                val bounds = android.graphics.BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                ctx.contentResolver.openInputStream(uri)?.use { probe ->
                    android.graphics.BitmapFactory.decodeStream(probe, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching
                var sampleSize = 1
                while ((bounds.outWidth / sampleSize) > 2560 || (bounds.outHeight / sampleSize) > 2560) {
                    sampleSize *= 2
                }
                val decodeOpts = android.graphics.BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                }
                ctx.contentResolver.openInputStream(uri)?.use { input ->
                    val raw = android.graphics.BitmapFactory.decodeStream(input, null, decodeOpts) ?: return@use
                    val maxW = 1280f
                    val scale = if (raw.width > maxW) maxW / raw.width else 1f
                    val scaled = if (scale < 1f) {
                        android.graphics.Bitmap.createScaledBitmap(
                            raw,
                            (raw.width * scale).toInt().coerceAtLeast(1),
                            (raw.height * scale).toInt().coerceAtLeast(1),
                            true
                        )
                    } else {
                        raw
                    }
                    java.io.FileOutputStream(outFile).use { fos ->
                        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, fos)
                    }
                    if (scaled !== raw) scaled.recycle()
                    raw.recycle()
                }
                if (outFile.exists() && outFile.length() > 0L) {
                    container.preferences.update {
                        it.copy(
                            backgroundPreset = com.mindsparq.keyboard.core.data.BackgroundPresetId.CUSTOM_PHOTO,
                            customBgImagePath = outFile.absolutePath,
                            keyboardTransparency = it.keyboardTransparency.coerceAtMost(0.88f)
                        )
                    }
                }
            }
        }
    }

    fun runAiWriting(
        inputText: String,
        action: WritingAction?,
        tone: TonePreset,
        forceHighThinking: Boolean = false
    ) {
        if (!config.value.aiCloudConsentGranted) {
            _aiState.value = AiUiState.Error("Please enable explicit AI cloud consent before sending text to an AI provider.")
            return
        }
        val clean = inputText.trim()
        if (clean.isEmpty()) {
            _aiState.value = AiUiState.Error("Please enter text or a prompt first.")
            return
        }
        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            if (!container.aiGateway.hasAnyUserApiKey()) {
                _hasAnyUserApiKey.value = false
                _aiState.value = AiUiState.Error(
                    "API Key Required: Add your own Gemini or OpenRouter API key in API Keys settings to activate AI features."
                )
                return@launch
            }
            _aiState.value = AiUiState.Loading
            val cfg = config.value
            val useHigh = forceHighThinking || cfg.highThinkingEnabled || action == WritingAction.DEEP_REASONING
            val flow = if (action != null) {
                container.aiGateway.runWritingAction(
                    inputText = clean,
                    action = action,
                    tone = tone,
                    providerId = cfg.preferredAiProvider,
                    preferredGeminiModel = cfg.preferredGeminiModel,
                    geminiByokModel = cfg.geminiByokModel,
                    openRouterModel = cfg.openRouterModel,
                    highThinking = useHigh
                )
            } else {
                container.aiGateway.streamPrompt(
                    prompt = clean,
                    providerId = cfg.preferredAiProvider,
                    preferredGeminiModel = cfg.preferredGeminiModel,
                    geminiByokModel = cfg.geminiByokModel,
                    openRouterModel = cfg.openRouterModel,
                    highThinking = useHigh,
                    taskType = if (useHigh) "HIGH_THINKING_CHAT" else "COMPANION_CHAT"
                )
            }
            flow.collectLatest { event ->
                when (event) {
                    is AiStreamEvent.Chunk -> _aiState.value = AiUiState.Streaming(event.accumulatedText, event.modelUsed)
                    is AiStreamEvent.Completed -> _aiState.value = AiUiState.Success(event.fullText, event.modelUsed, event.latencyMs)
                    is AiStreamEvent.Error -> _aiState.value = AiUiState.Error(event.message)
                }
            }
        }
    }

    fun stopAi() {
        activeAiJob?.cancel()
        val current = _aiState.value
        if (current is AiUiState.Streaming && current.text.isNotBlank()) {
            _aiState.value = AiUiState.Success(current.text, current.modelUsed, 0L)
        } else {
            _aiState.value = AiUiState.Idle
        }
    }

    fun validateGemini(modelId: String) {
        viewModelScope.launch {
            _isBusyCatalog.value = true
            _validationMessage.value = "Testing $modelId via Gemini API..."
            val (ok, msg) = container.aiGateway.validateGeminiConnection(modelId)
            _validationMessage.value = if (ok) "PASS: $msg" else "FAIL: $msg"
            _isBusyCatalog.value = false
        }
    }

    fun saveAndTestGeminiKey(apiKey: String) {
        viewModelScope.launch {
            _isBusyCatalog.value = true
            _validationMessage.value = "Validating Gemini API key & syncing latest 3.5+/named models..."
            val res = container.aiGateway.saveAndValidateGeminiByokKey(apiKey)
            refreshApiKeyStates()
            if (res.ok) {
                val rankedModern = com.mindsparq.keyboard.engine.ai.AiModelCatalogRanker.rankGeminiModels(
                    res.models,
                    includeLegacy = false
                )
                val topModel = rankedModern.firstOrNull()?.modelId
                    ?: res.models.firstOrNull()?.modelId
                    ?: config.value.geminiByokModel
                container.preferences.update {
                    it.copy(
                        preferredAiProvider = "GEMINI_BYOK",
                        geminiByokModel = topModel,
                        preferredGeminiModel = topModel,
                        lastModelCatalogSyncAtMs = System.currentTimeMillis()
                    )
                }
            }
            _validationMessage.value = (if (res.ok) "PASS: " else "FAIL: ") + res.message
            _isBusyCatalog.value = false
        }
    }

    fun refreshGeminiModels() {
        viewModelScope.launch {
            _isBusyCatalog.value = true
            _validationMessage.value = "Syncing latest Gemini models (3.5+, 3.8, 4, 6, Argon/Carbon/Neon/Hydrogen/Helium)..."
            val res = container.aiGateway.refreshGeminiModels()
            _validationMessage.value = res.fold(
                onSuccess = { count ->
                    viewModelScope.launch {
                        container.preferences.update { it.copy(lastModelCatalogSyncAtMs = System.currentTimeMillis()) }
                    }
                    "Synced $count live Gemini models (ranked latest & highest-token first)."
                },
                onFailure = { err -> "Gemini sync failed: ${err.localizedMessage}" }
            )
            _isBusyCatalog.value = false
        }
    }

    fun syncModelsOnScreenOpen() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val openRouterCount = runCatching {
                container.database.aiRegistryDao().getModelsForProviderOnce("OPENROUTER").size
            }.getOrDefault(0)
            val forceRefresh = openRouterCount <= 1
            runCatching {
                container.aiGateway.syncAllCatalogsIfDue(container.preferences, force = forceRefresh)
            }
        }
    }

    fun clearGeminiKey() {
        container.aiGateway.clearGeminiByokKey()
        refreshApiKeyStates()
        _validationMessage.value = "Removed stored Gemini API key."
    }

    fun refreshOpenRouterModels() {
        viewModelScope.launch {
            _isBusyCatalog.value = true
            _validationMessage.value = "Fetching live catalogue from openrouter.ai/api/v1/models (FREE + LATEST + highest tokens first)..."
            val res = container.aiGateway.refreshOpenRouterCatalogue()
            _validationMessage.value = res.fold(
                onSuccess = { count ->
                    val now = System.currentTimeMillis()
                    val topModel = runCatching {
                        val cached = container.database.aiRegistryDao().getModelsForProviderOnce("OPENROUTER")
                        com.mindsparq.keyboard.engine.ai.AiModelCatalogRanker.rankOpenRouterModels(cached).firstOrNull()?.modelId
                    }.getOrNull()
                    viewModelScope.launch {
                        container.preferences.update { cur ->
                            cur.copy(
                                lastModelCatalogSyncAtMs = now,
                                openRouterModel = if (topModel != null && (cur.openRouterModel.isBlank() || cur.openRouterModel == "openrouter/free")) {
                                    topModel
                                } else {
                                    cur.openRouterModel
                                }
                            )
                        }
                    }
                    "Synced $count OpenRouter models (Free • Latest • Highest-token first)."
                },
                onFailure = { err -> "Failed to fetch models: ${err.localizedMessage}" }
            )
            _isBusyCatalog.value = false
        }
    }

    fun saveAndTestOpenRouterKey(apiKey: String, baseUrl: String) {
        viewModelScope.launch {
            _isBusyCatalog.value = true
            _validationMessage.value = "Validating OpenRouter key & syncing latest models..."
            val res = container.aiGateway.saveAndValidateOpenRouterKey(apiKey, baseUrl)
            refreshApiKeyStates()
            if (res.ok) {
                val topModel = runCatching {
                    val cached = container.database.aiRegistryDao().getModelsForProviderOnce("OPENROUTER")
                    com.mindsparq.keyboard.engine.ai.AiModelCatalogRanker.rankOpenRouterModels(cached).firstOrNull()?.modelId
                }.getOrNull()
                container.preferences.update { cur ->
                    cur.copy(
                        preferredAiProvider = "OPENROUTER",
                        openRouterModel = topModel ?: cur.openRouterModel,
                        lastModelCatalogSyncAtMs = System.currentTimeMillis()
                    )
                }
            }
            val syncSuffix = if (res.ok) " • Live OpenRouter catalog updated (Free • Latest • Max tokens first)." else ""
            _validationMessage.value = (if (res.ok) "PASS: " else "FAIL: ") + res.message + syncSuffix
            _isBusyCatalog.value = false
        }
    }

    fun clearOpenRouterKey() {
        container.aiGateway.clearOpenRouterKey()
        refreshApiKeyStates()
        _validationMessage.value = "Removed stored OpenRouter API key."
    }

    fun addCustomProvider(name: String, baseUrl: String, apiKey: String, modelId: String) {
        viewModelScope.launch {
            runCatching {
                container.aiGateway.addOrUpdateCustomProvider(name, baseUrl, apiKey, modelId)
            }.onSuccess {
                refreshApiKeyStates()
                _validationMessage.value = "Saved custom provider ${name.trim()}."
            }.onFailure { err ->
                _validationMessage.value = "FAIL: ${err.message ?: "Invalid provider configuration."}"
            }
        }
    }

    fun selectAiModel(providerId: String, modelId: String) {
        viewModelScope.launch {
            container.aiGateway.selectProviderModel(providerId, modelId)
            container.preferences.update { cfg ->
                when (providerId) {
                    "GEMINI_AI_LOGIC" -> cfg.copy(preferredAiProvider = providerId, preferredGeminiModel = modelId)
                    "GEMINI_BYOK" -> cfg.copy(preferredAiProvider = providerId, geminiByokModel = modelId)
                    "OPENROUTER" -> cfg.copy(preferredAiProvider = providerId, openRouterModel = modelId)
                    else -> cfg.copy(preferredAiProvider = providerId)
                }
            }
        }
    }

    fun saveCustomTheme(name: String) {
        viewModelScope.launch {
            val cfg = config.value
            container.database.themeConfigDao().upsert(
                ThemeConfigEntity(
                    name = name.trim().ifEmpty { "My Custom Theme" },
                    isDark = cfg.themePreset.isDark,
                    bgColor = cfg.customBgColor,
                    keyBgColor = cfg.customKeyBgColor,
                    keyTextColor = cfg.customKeyTextColor,
                    accentColor = cfg.customAccentColor,
                    keyRadiusDp = cfg.keyRadiusDp,
                    transparency = cfg.keyboardTransparency
                )
            )
        }
    }

    fun applySavedTheme(theme: ThemeConfigEntity) {
        updateConfig {
            it.copy(
                themePreset = ThemePresetId.CUSTOM,
                customBgColor = theme.bgColor,
                customKeyBgColor = theme.keyBgColor,
                customKeyTextColor = theme.keyTextColor,
                customAccentColor = theme.accentColor,
                keyRadiusDp = theme.keyRadiusDp,
                keyboardTransparency = theme.transparency
            )
        }
    }

    fun deleteSavedTheme(id: Long) {
        viewModelScope.launch { container.database.themeConfigDao().deleteById(id) }
    }

    fun saveClipManual(text: String) {
        viewModelScope.launch {
            container.clipboardManager.saveClip(text, config.value.clipboardRetentionHours)
        }
    }

    fun toggleClipPin(item: DecryptedClipItem) {
        viewModelScope.launch { container.clipboardManager.togglePin(item) }
    }

    fun toggleClipFavorite(item: DecryptedClipItem) {
        viewModelScope.launch { container.clipboardManager.toggleFavorite(item) }
    }

    fun deleteClip(id: Long) {
        viewModelScope.launch { container.clipboardManager.deleteClip(id) }
    }

    fun clearAllClips() {
        viewModelScope.launch { container.clipboardManager.clearAllClips() }
    }

    fun upsertSnippet(shortcut: String, title: String, content: String, category: String) {
        viewModelScope.launch { container.clipboardManager.upsertSnippet(shortcut, title, content, category) }
    }

    fun deleteSnippet(id: Long) {
        viewModelScope.launch { container.clipboardManager.deleteSnippet(id) }
    }

    fun addPersonalWord(word: String, language: InputLanguageMode) {
        val clean = word.trim()
        if (clean.length < 2) return
        viewModelScope.launch {
            container.dictionaryEngine.learnWord(clean, language, isSensitiveField = false)
        }
    }

    fun deletePersonalWord(id: Long) {
        viewModelScope.launch { container.database.personalDictionaryDao().deleteById(id) }
    }

    fun savePromptTemplate(title: String, instruction: String, category: String) {
        if (title.isBlank() || instruction.isBlank()) return
        viewModelScope.launch {
            container.database.promptTemplateDao().upsert(
                PromptTemplateEntity(
                    title = title.trim(),
                    instruction = instruction.trim(),
                    category = category.trim().ifEmpty { "Custom" },
                    isFavorite = true
                )
            )
        }
    }

    fun deletePromptTemplate(id: Long) {
        viewModelScope.launch { container.database.promptTemplateDao().deleteById(id) }
    }

    fun setFeatureFlagEnabled(flagKey: String, enabled: Boolean) {
        viewModelScope.launch { container.database.featureFlagDao().setEnabled(flagKey, enabled) }
    }

    fun clearPersonalDictionary() {
        viewModelScope.launch { container.database.personalDictionaryDao().clearAll() }
    }

    fun clearAiUsage() {
        viewModelScope.launch { container.aiGateway.clearUsageHistory() }
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            container.clipboardManager.clearAllClips()
            container.database.personalDictionaryDao().clearAll()
            container.aiGateway.clearUsageHistory()
            container.emojiRepository.clearRecent()
        }
    }

    fun exportConfigJson(): String {
        val c = config.value
        return JSONObject().apply {
            put("app", "MindSparQ AI Keyboard")
            put("version", 1)
            put("activeLanguage", c.activeLanguage.code)
            put("themePreset", c.themePreset.id)
            put("fontChoice", c.fontChoice.id)
            put("keyboardHeightDp", c.keyboardHeightDp.toDouble())
            put("keyboardWidthPercent", c.keyboardWidthPercent.toDouble())
            put("alignment", c.alignment.code)
            put("keyHeightDp", c.keyHeightDp.toDouble())
            put("keySpacingDp", c.keySpacingDp.toDouble())
            put("keyRadiusDp", c.keyRadiusDp.toDouble())
            put("keyboardRadiusDp", c.keyboardRadiusDp.toDouble())
            put("keyFontSizeSp", c.keyFontSizeSp.toDouble())
            put("transparency", c.keyboardTransparency.toDouble())
            put("showNumberRow", c.showNumberRow)
            put("mixedNepaliEnglish", c.mixedNepaliEnglish)
        }.toString(2)
    }

    fun importConfigJson(jsonText: String): Result<Unit> = runCatching {
        require(jsonText.length <= 32_768) { "Config payload is too large." }
        val obj = JSONObject(jsonText)
        updateConfig { cur ->
            cur.copy(
                activeLanguage = InputLanguageMode.entries.find { it.code == obj.optString("activeLanguage") } ?: cur.activeLanguage,
                themePreset = ThemePresetId.entries.find { it.id == obj.optString("themePreset") } ?: cur.themePreset,
                fontChoice = FontChoice.entries.find { it.id == obj.optString("fontChoice") } ?: cur.fontChoice,
                keyboardHeightDp = obj.optDouble("keyboardHeightDp", cur.keyboardHeightDp.toDouble()).toFloat().coerceIn(220f, 440f),
                keyboardWidthPercent = obj.optDouble("keyboardWidthPercent", cur.keyboardWidthPercent.toDouble()).toFloat().coerceIn(72f, 100f),
                alignment = KeyboardAlignment.entries.find { it.code == obj.optString("alignment") } ?: cur.alignment,
                keyHeightDp = obj.optDouble("keyHeightDp", cur.keyHeightDp.toDouble()).toFloat().coerceIn(38f, 68f),
                keySpacingDp = obj.optDouble("keySpacingDp", cur.keySpacingDp.toDouble()).toFloat().coerceIn(2f, 10f),
                keyRadiusDp = obj.optDouble("keyRadiusDp", cur.keyRadiusDp.toDouble()).toFloat().coerceIn(0f, 22f),
                keyboardRadiusDp = obj.optDouble("keyboardRadiusDp", cur.keyboardRadiusDp.toDouble()).toFloat().coerceIn(0f, 28f),
                keyFontSizeSp = obj.optDouble("keyFontSizeSp", cur.keyFontSizeSp.toDouble()).toFloat().coerceIn(13f, 26f),
                keyboardTransparency = obj.optDouble("transparency", cur.keyboardTransparency.toDouble()).toFloat().coerceIn(0.35f, 1.0f),
                showNumberRow = obj.optBoolean("showNumberRow", cur.showNumberRow),
                mixedNepaliEnglish = obj.optBoolean("mixedNepaliEnglish", cur.mixedNepaliEnglish),
                oneHandedMode = OneHandedMode.OFF
            )
        }
    }

    override fun onCleared() {
        voiceController.destroy()
        super.onCleared()
    }
}
