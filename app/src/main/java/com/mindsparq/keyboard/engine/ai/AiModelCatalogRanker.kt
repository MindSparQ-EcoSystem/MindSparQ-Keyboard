package com.mindsparq.keyboard.engine.ai

import com.mindsparq.keyboard.core.data.AiModelCacheEntity
import java.util.Locale

/**
 * Ranks Gemini BYOK and OpenRouter AI models consistently across background sync,
 * API validation, and UI display:
 *
 * - Gemini: prioritizes 3.5+, 3.8, 4, 6, and next-gen named families (Helium, Hydrogen,
 *   Neon, Carbon, Argon), highest token context first, hiding legacy <3.5 models by default
 *   whenever modern/named models are available.
 * - OpenRouter: Free ALWAYS first, Latest releases above older ones, then strictly by
 *   highest context token length descending (1M > 256K > 128K > 32K > 8K).
 */
object AiModelCatalogRanker {

    const val DAILY_SYNC_INTERVAL_MS = 24L * 60L * 60L * 1000L
    private const val RECENT_WINDOW_SEC = 180L * 24L * 60L * 60L
    private const val RELATIVE_RECENT_SPAN_SEC = 120L * 24L * 60L * 60L

    private val GEMINI_VERSION_REGEX = Regex("(?:gemini[-_\\s]*)(\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)
    private val GENERIC_VERSION_REGEX = Regex("(?:^|[-_\\s])(\\d+\\.\\d+)(?:$|[-_\\s])")

    private val NAMED_GENERATION_BOOSTS = listOf(
        "helium" to 0.50,
        "hydrogen" to 0.45,
        "neon" to 0.40,
        "carbon" to 0.35,
        "argon" to 0.30
    )

    private val EXCLUDED_GEMINI_KEYWORDS = listOf(
        "embedding",
        "text-embedding",
        "aqa",
        "imagen",
        "veo",
        "lyria"
    )

    fun isModelSyncDue(lastSyncedAtMs: Long, nowMs: Long): Boolean {
        if (lastSyncedAtMs <= 0L) return true
        return (nowMs - lastSyncedAtMs) >= DAILY_SYNC_INTERVAL_MS
    }

    fun formatContextTokens(tokens: Int): String {
        if (tokens <= 0) return "—"
        return when {
            tokens >= 1_000_000 -> {
                val m = tokens / 1_000_000.0
                if (m % 1.0 == 0.0) "${m.toInt()}M tok"
                else String.format(Locale.US, "%.1fM tok", m)
            }
            tokens >= 1_000 -> {
                val k = tokens / 1_000
                "${k}K tok"
            }
            else -> "$tokens tok"
        }
    }

    fun isSupportedGeminiGenerationModel(modelId: String): Boolean {
        val lower = modelId.lowercase(Locale.US)
        if (EXCLUDED_GEMINI_KEYWORDS.any { lower.contains(it) }) return false
        return lower.contains("gemini") || NAMED_GENERATION_BOOSTS.any { lower.contains(it.first) }
    }

    fun hasNamedGenerationFamily(modelId: String, displayName: String = ""): Boolean {
        val combined = "$modelId $displayName".lowercase(Locale.US)
        return NAMED_GENERATION_BOOSTS.any { combined.contains(it.first) }
    }

    fun extractGeminiVersionScore(modelId: String, displayName: String = ""): Double {
        val combined = "$modelId $displayName".lowercase(Locale.US)
        val numericMatch = GEMINI_VERSION_REGEX.find(combined)
            ?: GENERIC_VERSION_REGEX.find(combined)
        val parsedNumeric = numericMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull()

        val codenameBoost = NAMED_GENERATION_BOOSTS.firstOrNull { (name, _) ->
            combined.contains(name)
        }?.second

        return when {
            codenameBoost != null && parsedNumeric != null -> maxOf(parsedNumeric, 4.0) + codenameBoost
            codenameBoost != null -> 4.0 + codenameBoost
            parsedNumeric != null -> parsedNumeric
            else -> 0.0
        }
    }

    fun isGeminiModernOrNamed(model: AiModelCacheEntity): Boolean {
        if (hasNamedGenerationFamily(model.modelId, model.displayName)) return true
        return extractGeminiVersionScore(model.modelId, model.displayName) >= 3.5
    }

    private fun geminiTierScore(modelId: String, displayName: String): Int {
        val combined = "$modelId $displayName".lowercase(Locale.US)
        return when {
            combined.contains("ultra") -> 5
            combined.contains("thinking") || combined.contains("deep") -> 4
            combined.contains("pro") -> 3
            combined.contains("flash-lite") || combined.contains("lite") -> 1
            combined.contains("flash") -> 2
            else -> 2
        }
    }

    fun rankGeminiModels(
        models: List<AiModelCacheEntity>,
        includeLegacy: Boolean = false
    ): List<AiModelCacheEntity> {
        if (models.isEmpty()) return emptyList()
        val modern = models.filter { isGeminiModernOrNamed(it) }
        val pool = if (!includeLegacy && modern.isNotEmpty()) modern else models
        return pool.sortedWith(
            compareByDescending<AiModelCacheEntity> {
                extractGeminiVersionScore(it.modelId, it.displayName)
            }
                .thenByDescending { it.contextLength }
                .thenByDescending { it.releasedAtEpoch }
                .thenByDescending { geminiTierScore(it.modelId, it.displayName) }
                .thenByDescending { it.modelId }
        )
    }

    fun latestThresholdEpochSec(
        models: List<AiModelCacheEntity>,
        nowEpochSec: Long = System.currentTimeMillis() / 1000L
    ): Long {
        val maxCreated = models.maxOfOrNull { it.releasedAtEpoch } ?: 0L
        if (maxCreated <= 0L) return Long.MAX_VALUE
        val calendarCutoff = nowEpochSec - RECENT_WINDOW_SEC
        val relativeCutoff = maxCreated - RELATIVE_RECENT_SPAN_SEC
        return maxOf(calendarCutoff, relativeCutoff)
    }

    fun isOpenRouterLatest(
        model: AiModelCacheEntity,
        latestThresholdSec: Long
    ): Boolean {
        return model.releasedAtEpoch > 0L && model.releasedAtEpoch >= latestThresholdSec
    }

    fun rankOpenRouterModels(
        models: List<AiModelCacheEntity>,
        nowEpochSec: Long = System.currentTimeMillis() / 1000L
    ): List<AiModelCacheEntity> {
        if (models.isEmpty()) return emptyList()
        val threshold = latestThresholdEpochSec(models, nowEpochSec)
        return models.sortedWith(
            compareByDescending<AiModelCacheEntity> { it.isFree }
                .thenByDescending { isOpenRouterLatest(it, threshold) }
                .thenByDescending { it.contextLength }
                .thenByDescending { it.releasedAtEpoch }
                .thenBy { it.displayName.lowercase(Locale.US) }
        )
    }
}
