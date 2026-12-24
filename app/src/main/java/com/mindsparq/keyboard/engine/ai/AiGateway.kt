package com.mindsparq.keyboard.engine.ai

import android.util.Log
import com.mindsparq.keyboard.core.data.AiModelCacheEntity
import com.mindsparq.keyboard.core.data.AiProviderConfigEntity
import com.mindsparq.keyboard.core.data.AiRegistryDao
import com.mindsparq.keyboard.core.data.AiUsageRecordEntity
import com.mindsparq.keyboard.core.data.KeyboardPreferencesRepository
import com.mindsparq.keyboard.core.security.KeystoreCryptoManager
import com.mindsparq.keyboard.core.security.PrivacyGuard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

enum class WritingAction(val label: String, val shortLabel: String, val instruction: String) {
    FIX_GRAMMAR("Fix Grammar & Spelling", "Grammar", "Correct all grammar, spelling, and punctuation errors while preserving the original meaning and language."),
    REWRITE("Rewrite Clearly", "Rewrite", "Rewrite this text to be clearer, smoother, and more engaging."),
    PARAPHRASE("Paraphrase", "Paraphrase", "Paraphrase this text using fresh phrasing while keeping the exact meaning."),
    PROFESSIONALIZE("Make Professional", "Professional", "Rewrite this text in a polished, professional business tone."),
    EXPAND("Expand Text", "Expand", "Expand this text with helpful detail and clear structure."),
    SHORTEN("Shorten Text", "Shorten", "Make this text concise while keeping every key point."),
    SUMMARIZE("Summarize", "Summary", "Summarize the main takeaways in 2–4 concise sentences or bullets."),
    TRANSLATE_TO_NEPALI("Translate to Nepali", "→ नेपाली", "Translate accurately and naturally into Nepali Devanagari script."),
    TRANSLATE_TO_ENGLISH("Translate to English", "→ English", "Translate accurately and naturally into clear English."),
    TRANSLATE_TO_HINDI("Translate to Hindi", "→ हिन्दी", "Translate accurately and naturally into Hindi Devanagari script."),
    EMAIL_DRAFT("Compose Email", "Email", "Turn these notes or prompt into a complete, well-structured email."),
    SMART_REPLY("Smart Reply Options", "Reply", "Generate 3 short, natural reply options (Polite, Friendly, Direct) for this message."),
    SOCIAL_CAPTION("Social Caption & Hashtags", "Caption", "Create an engaging social media caption with 5 relevant hashtags."),
    BULLET_CHECKLIST("Convert to Checklist", "Checklist", "Convert this text into a clean, actionable markdown checklist."),
    EXPLAIN_SIMPLE("Explain Simply", "Explain", "Explain this word, phrase, or paragraph simply, including Nepali meaning if helpful."),
    CONTINUE_WRITING("Continue Writing", "Continue", "Continue writing naturally from where the text ends."),
    DEEP_REASONING("Deep Analysis (High Thinking)", "Deep Think", "Analyze this complex query thoroughly and provide a structured, well-reasoned answer.")
}

enum class TonePreset(val label: String) {
    PROFESSIONAL("Professional"),
    FORMAL("Formal"),
    FRIENDLY("Friendly"),
    CASUAL("Casual"),
    ACADEMIC("Academic"),
    CREATIVE("Creative"),
    PERSUASIVE("Persuasive"),
    POLITE("Polite"),
    CONFIDENT("Confident"),
    CONCISE("Concise"),
    EMPATHETIC("Empathetic")
}

sealed interface AiStreamEvent {
    data class Chunk(val accumulatedText: String, val modelUsed: String) : AiStreamEvent
    data class Completed(val fullText: String, val modelUsed: String, val latencyMs: Long) : AiStreamEvent
    data class Error(val message: String) : AiStreamEvent
}

class AiGateway(
    private val aiDao: AiRegistryDao,
    private val cryptoManager: KeystoreCryptoManager,
    private val openRouterClient: OpenRouterClient = OpenRouterClient(),
    private val geminiByokClient: GeminiByokClient = GeminiByokClient()
) {
    companion object {
        private const val TAG = "AiGateway"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
    }

    val providersFlow: Flow<List<AiProviderConfigEntity>> = aiDao.observeProviders()
    val allModelsFlow: Flow<List<AiModelCacheEntity>> = aiDao.observeAllModels()
    val usageFlow: Flow<List<AiUsageRecordEntity>> = aiDao.observeUsageRecords()

    fun hasGeminiByokKey(): Boolean = cryptoManager.getSecret("gemini_byok_key").isNotBlank()
    fun hasOpenRouterKey(): Boolean = cryptoManager.getSecret("openrouter_byok_key").isNotBlank()

    suspend fun hasAnyUserApiKey(): Boolean {
        if (hasGeminiByokKey() || hasOpenRouterKey()) return true
        return aiDao.getProvidersOnce().any { p ->
            p.providerId.startsWith("CUSTOM_") && cryptoManager.getSecret(p.credentialAlias).isNotBlank()
        }
    }

    suspend fun hasConfiguredKeyForProvider(providerId: String): Boolean {
        return when {
            providerId == "GEMINI_BYOK" || providerId == "GEMINI_AI_LOGIC" -> hasGeminiByokKey()
            providerId == "OPENROUTER" -> hasOpenRouterKey()
            providerId.startsWith("CUSTOM_") -> {
                val p = aiDao.getProvider(providerId)
                p != null && cryptoManager.getSecret(p.credentialAlias).isNotBlank()
            }
            else -> hasAnyUserApiKey()
        }
    }

    fun streamPrompt(
        prompt: String,
        systemInstruction: String = "You are MindSparQ AI Keyboard Assistant, concise, accurate, and fluent in English, Nepali (Devanagari), and Romanized Nepali.",
        providerId: String = "GEMINI_BYOK",
        preferredGeminiModel: String = "gemini-2.5-flash",
        geminiByokModel: String = "gemini-2.5-flash",
        openRouterModel: String = "openrouter/free",
        highThinking: Boolean = false,
        taskType: String = "ASSISTANT"
    ): Flow<AiStreamEvent> = flow {
        val startMs = System.currentTimeMillis()
        // Strictly enforce end-user BYOK API keys: never fall back to any built-in developer quota
        val effectiveProviderId = if (providerId == "GEMINI_AI_LOGIC" || providerId.isBlank()) {
            when {
                hasGeminiByokKey() -> "GEMINI_BYOK"
                hasOpenRouterKey() -> "OPENROUTER"
                else -> "GEMINI_BYOK"
            }
        } else {
            providerId
        }
        try {
            if (effectiveProviderId == "GEMINI_BYOK") {
                val provider = aiDao.getProvider("GEMINI_BYOK")
                val key = cryptoManager.getSecret(provider?.credentialAlias ?: "gemini_byok_key")
                if (key.isBlank()) {
                    emit(
                        AiStreamEvent.Error(
                            "API Key Required: Please add your own Gemini or OpenRouter API key in API Keys settings to activate AI features."
                        )
                    )
                    return@flow
                }
                val modelToUse = geminiByokModel.ifBlank { provider?.selectedModelId ?: "gemini-2.5-flash" }
                val acc = StringBuilder()
                try {
                    withTimeout(PRIMARY_TIMEOUT_MS + FALLBACK_TIMEOUT_MS) {
                        geminiByokClient.streamGenerateContent(
                            apiKey = key,
                            modelId = modelToUse,
                            systemPrompt = systemInstruction,
                            userPrompt = prompt,
                            maxTokens = provider?.maxOutputTokens ?: 4096
                        ).collect { delta ->
                            acc.append(delta)
                            emit(AiStreamEvent.Chunk(acc.toString(), modelToUse))
                        }
                    }
                    val full = acc.toString().trim()
                    if (full.isEmpty()) {
                        emit(AiStreamEvent.Error("Gemini API returned an empty response."))
                    } else {
                        val elapsed = System.currentTimeMillis() - startMs
                        aiDao.insertUsage(
                            AiUsageRecordEntity(
                                providerId = "GEMINI_BYOK",
                                modelId = modelToUse,
                                taskType = taskType,
                                inputChars = prompt.length,
                                outputChars = full.length,
                                latencyMs = elapsed,
                                success = true
                            )
                        )
                        emit(AiStreamEvent.Completed(full, modelToUse, elapsed))
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val safeMsg = PrivacyGuard.redactSecrets(e.localizedMessage ?: "Gemini API key request failed.")
                    Log.e(TAG, "Gemini BYOK stream failed: $safeMsg")
                    aiDao.insertUsage(
                        AiUsageRecordEntity(
                            providerId = "GEMINI_BYOK",
                            modelId = modelToUse,
                            taskType = taskType,
                            inputChars = prompt.length,
                            outputChars = 0,
                            latencyMs = System.currentTimeMillis() - startMs,
                            success = false
                        )
                    )
                    emit(AiStreamEvent.Error(safeMsg))
                }
                return@flow
            }

            if (effectiveProviderId == "OPENROUTER" || effectiveProviderId.startsWith("CUSTOM_")) {
                val provider = aiDao.getProvider(effectiveProviderId)
                val baseUrl = provider?.baseUrl ?: "https://openrouter.ai/api/v1"
                val key = cryptoManager.getSecret(provider?.credentialAlias ?: "openrouter_byok_key")
                if (key.isBlank()) {
                    emit(
                        AiStreamEvent.Error(
                            "API Key Required: Please add your own API key in API Keys settings to activate AI features."
                        )
                    )
                    return@flow
                }
                val modelToUse = openRouterModel.ifBlank { provider?.selectedModelId ?: "openrouter/free" }
                val acc = StringBuilder()
                try {
                    withTimeout(PRIMARY_TIMEOUT_MS + FALLBACK_TIMEOUT_MS) {
                        openRouterClient.streamChatCompletion(
                            baseUrl = baseUrl,
                            apiKey = key,
                            modelId = modelToUse,
                            systemPrompt = systemInstruction,
                            userPrompt = prompt,
                            maxTokens = provider?.maxOutputTokens ?: 2048
                        ).collect { delta ->
                            acc.append(delta)
                            emit(AiStreamEvent.Chunk(acc.toString(), modelToUse))
                        }
                    }
                    val full = acc.toString().trim()
                    if (full.isEmpty()) {
                        emit(AiStreamEvent.Error("Provider returned an empty response."))
                    } else {
                        val elapsed = System.currentTimeMillis() - startMs
                        aiDao.insertUsage(
                            AiUsageRecordEntity(
                                providerId = effectiveProviderId,
                                modelId = modelToUse,
                                taskType = taskType,
                                inputChars = prompt.length,
                                outputChars = full.length,
                                latencyMs = elapsed,
                                success = true
                            )
                        )
                        emit(AiStreamEvent.Completed(full, modelToUse, elapsed))
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val safeMsg = PrivacyGuard.redactSecrets(e.localizedMessage ?: "OpenRouter request failed.")
                    Log.e(TAG, "OpenRouter/Custom stream failed: $safeMsg")
                    aiDao.insertUsage(
                        AiUsageRecordEntity(
                            providerId = effectiveProviderId,
                            modelId = modelToUse,
                            taskType = taskType,
                            inputChars = prompt.length,
                            outputChars = 0,
                            latencyMs = System.currentTimeMillis() - startMs,
                            success = false
                        )
                    )
                    emit(AiStreamEvent.Error(safeMsg))
                }
                return@flow
            }

            emit(
                AiStreamEvent.Error(
                    "API Key Required: Configure your own Gemini, OpenRouter, or Custom API key in API Keys settings."
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI generation timed out", e)
            emit(AiStreamEvent.Error("Generation timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val safeMsg = PrivacyGuard.redactSecrets(e.localizedMessage ?: "AI request failed.")
            Log.e(TAG, "AI generation failed: $safeMsg")
            emit(AiStreamEvent.Error(safeMsg))
        }
    }

    suspend fun runWritingAction(
        inputText: String,
        action: WritingAction,
        tone: TonePreset = TonePreset.PROFESSIONAL,
        providerId: String = "GEMINI_BYOK",
        preferredGeminiModel: String = "gemini-3.5-pro",
        geminiByokModel: String = "gemini-3.5-pro",
        openRouterModel: String = "openrouter/free",
        highThinking: Boolean = false
    ): Flow<AiStreamEvent> {
        val useHighThinking = highThinking || action == WritingAction.DEEP_REASONING
        val highThinkingModel = if (useHighThinking && providerId != "OPENROUTER") {
            val cached = runCatching { aiDao.getModelsForProviderOnce("GEMINI_BYOK") }.getOrDefault(emptyList())
            val ranked = AiModelCatalogRanker.rankGeminiModels(cached, includeLegacy = false)
            ranked.firstOrNull { m ->
                val l = m.modelId.lowercase()
                l.contains("pro") || AiModelCatalogRanker.hasNamedGenerationFamily(m.modelId, m.displayName)
            }?.modelId ?: ranked.firstOrNull()?.modelId ?: geminiByokModel
        } else {
            geminiByokModel
        }
        val prompt = buildString {
            append("Task: ${action.instruction}\n")
            append("Target tone: ${tone.label}\n")
            append("Return only the ready-to-insert result without unnecessary preamble unless explaining.\n\n")
            append("Text:\n$inputText")
        }
        return streamPrompt(
            prompt = prompt,
            providerId = providerId,
            preferredGeminiModel = highThinkingModel.ifBlank { preferredGeminiModel },
            geminiByokModel = highThinkingModel,
            openRouterModel = openRouterModel,
            highThinking = useHighThinking,
            taskType = action.name
        )
    }

    suspend fun saveAndValidateGeminiByokKey(apiKey: String): GeminiKeyValidationResult {
        val clean = apiKey.trim()
        if (clean.isEmpty()) {
            cryptoManager.deleteSecret("gemini_byok_key")
        } else {
            cryptoManager.saveSecret("gemini_byok_key", clean)
        }
        val res = geminiByokClient.validateAndFetchModels(clean)
        if (res.ok && res.models.isNotEmpty()) {
            aiDao.clearModelsForProvider("GEMINI_BYOK")
            aiDao.upsertModels(res.models)
        }
        val provider = aiDao.getProvider("GEMINI_BYOK")
        if (provider != null) {
            val rankedModern = AiModelCatalogRanker.rankGeminiModels(res.models, includeLegacy = false)
            val topModel = rankedModern.firstOrNull()?.modelId
                ?: res.models.firstOrNull()?.modelId
                ?: provider.selectedModelId
            aiDao.upsertProvider(
                provider.copy(
                    selectedModelId = topModel,
                    lastStatus = if (res.ok) res.message else "Key Error: ${res.message.take(70)}",
                    lastCheckedAt = System.currentTimeMillis()
                )
            )
        }
        return res
    }

    suspend fun refreshGeminiModels(): Result<Int> {
        val key = cryptoManager.getSecret("gemini_byok_key")
        if (key.isBlank()) {
            return Result.failure(IllegalStateException("Save your Gemini API key first to sync live models."))
        }
        val res = geminiByokClient.validateAndFetchModels(key)
        return if (res.ok) {
            if (res.models.isNotEmpty()) {
                aiDao.clearModelsForProvider("GEMINI_BYOK")
                aiDao.upsertModels(res.models)
            }
            val provider = aiDao.getProvider("GEMINI_BYOK")
            if (provider != null) {
                val rankedModern = AiModelCatalogRanker.rankGeminiModels(res.models, includeLegacy = false)
                val topModel = rankedModern.firstOrNull()?.modelId
                    ?: res.models.firstOrNull()?.modelId
                    ?: provider.selectedModelId
                aiDao.upsertProvider(
                    provider.copy(
                        selectedModelId = topModel,
                        lastStatus = res.message,
                        lastCheckedAt = System.currentTimeMillis()
                    )
                )
            }
            Result.success(res.models.size)
        } else {
            Result.failure(IllegalStateException(res.message))
        }
    }

    fun clearGeminiByokKey() {
        cryptoManager.deleteSecret("gemini_byok_key")
    }

    fun clearOpenRouterKey() {
        cryptoManager.deleteSecret("openrouter_byok_key")
    }

    suspend fun refreshOpenRouterCatalogue(): Result<Int> {
        val provider = aiDao.getProvider("OPENROUTER")
        val baseUrl = provider?.baseUrl ?: "https://openrouter.ai/api/v1"
        val apiKey = cryptoManager.getSecret(provider?.credentialAlias ?: "openrouter_byok_key")
        val result = openRouterClient.fetchModels(baseUrl, apiKey)
        return result.map { models ->
            aiDao.clearModelsForProvider("OPENROUTER")
            aiDao.upsertModels(models)
            if (provider != null) {
                aiDao.upsertProvider(
                    provider.copy(
                        lastStatus = "Synced ${models.size} models",
                        lastCheckedAt = System.currentTimeMillis()
                    )
                )
            }
            models.size
        }
    }

    suspend fun validateGeminiConnection(modelId: String = "gemini-2.5-flash"): Pair<Boolean, String> {
        val key = cryptoManager.getSecret("gemini_byok_key")
        if (key.isBlank()) {
            return false to "No personal Gemini API key saved yet. Enter your API key above to validate."
        }
        val res = saveAndValidateGeminiByokKey(key)
        return res.ok to res.message
    }

    suspend fun saveAndValidateOpenRouterKey(apiKey: String, baseUrl: String = "https://openrouter.ai/api/v1"): OpenRouterValidationResult {
        val cleanBase = runCatching { PrivacyGuard.validatePublicHttpsUrl(baseUrl) }
            .getOrElse { err ->
                return OpenRouterValidationResult(
                    ok = false,
                    message = err.message ?: "Invalid provider HTTPS endpoint."
                )
            }
        cryptoManager.saveSecret("openrouter_byok_key", apiKey)
        val res = openRouterClient.validateKey(cleanBase, apiKey)
        val provider = aiDao.getProvider("OPENROUTER")
        if (provider != null) {
            aiDao.upsertProvider(
                provider.copy(
                    baseUrl = cleanBase,
                    lastStatus = if (res.ok) res.message else "Key Error: ${res.message.take(60)}",
                    lastCheckedAt = System.currentTimeMillis()
                )
            )
        }
        // Automatically refresh live OpenRouter models right after saving & validating key
        if (res.ok) {
            runCatching { refreshOpenRouterCatalogue() }
        }
        return res
    }

    /**
     * Automatically syncs OpenRouter (and Gemini if a BYOK key is saved) once every 24h
     * when online, ensuring Free + Latest + Highest-Token models stay fresh daily.
     */
    suspend fun syncAllCatalogsIfDue(
        preferences: KeyboardPreferencesRepository,
        force: Boolean = false
    ): Boolean {
        val cfg = preferences.configFlow.first()
        val now = System.currentTimeMillis()
        if (!force && !AiModelCatalogRanker.isModelSyncDue(cfg.lastModelCatalogSyncAtMs, now)) {
            return false
        }
        var anySucceeded = false
        val openRouterRes = refreshOpenRouterCatalogue()
        if (openRouterRes.isSuccess) {
            anySucceeded = true
            val cached = aiDao.getModelsForProviderOnce("OPENROUTER")
            val topOpenRouter = AiModelCatalogRanker.rankOpenRouterModels(cached).firstOrNull()
            if (topOpenRouter != null && (cfg.openRouterModel.isBlank() || cfg.openRouterModel == "openrouter/free")) {
                preferences.update { it.copy(openRouterModel = topOpenRouter.modelId) }
            }
        }
        if (hasGeminiByokKey()) {
            val geminiRes = refreshGeminiModels()
            if (geminiRes.isSuccess) {
                anySucceeded = true
            }
        }
        if (anySucceeded) {
            preferences.update { it.copy(lastModelCatalogSyncAtMs = now) }
        }
        return anySucceeded
    }

    suspend fun addOrUpdateCustomProvider(
        displayName: String,
        baseUrl: String,
        apiKey: String,
        defaultModelId: String
    ) {
        val cleanBase = PrivacyGuard.validatePublicHttpsUrl(baseUrl)
        val id = "CUSTOM_" + displayName.uppercase().replace(Regex("[^A-Z0-9]"), "_").take(16)
        val alias = "custom_key_$id"
        if (apiKey.isNotBlank()) {
            cryptoManager.saveSecret(alias, apiKey)
        }
        aiDao.upsertProvider(
            AiProviderConfigEntity(
                providerId = id,
                displayName = displayName.trim(),
                baseUrl = cleanBase,
                credentialAlias = alias,
                selectedModelId = defaultModelId.trim(),
                fallbackModelId = defaultModelId.trim(),
                freeOnly = false,
                enabled = true,
                lastStatus = "Saved"
            )
        )
    }

    suspend fun selectProviderModel(providerId: String, modelId: String) {
        val current = aiDao.getProvider(providerId) ?: return
        aiDao.upsertProvider(current.copy(selectedModelId = modelId))
    }

    suspend fun clearUsageHistory() = aiDao.clearUsage()
}
