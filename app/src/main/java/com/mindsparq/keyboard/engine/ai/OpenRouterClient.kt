package com.mindsparq.keyboard.engine.ai

import com.mindsparq.keyboard.core.data.AiModelCacheEntity
import com.mindsparq.keyboard.core.security.PrivacyGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

data class OpenRouterValidationResult(
    val ok: Boolean,
    val message: String,
    val isFreeTierOrKeyValid: Boolean = false,
    val label: String = ""
)

class OpenRouterClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    /**
     * Fetches the live OpenRouter / OpenAI-compatible model catalogue over validated HTTPS.
     */
    suspend fun fetchModels(baseUrl: String = "https://openrouter.ai/api/v1", apiKey: String = ""): Result<List<AiModelCacheEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanBase = PrivacyGuard.validatePublicHttpsUrl(baseUrl)
                val reqBuilder = Request.Builder()
                    .url("$cleanBase/models")
                    .get()
                    .header("Accept", "application/json")
                if (apiKey.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
                }
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        error("HTTP ${resp.code}: ${PrivacyGuard.redactSecrets(resp.message)}")
                    }
                    val body = resp.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val data = json.optJSONArray("data") ?: JSONArray()
                    val models = mutableListOf<AiModelCacheEntity>()
                    if (PrivacyGuard.isOfficialOpenRouterHost(cleanBase)) {
                        models.add(
                            AiModelCacheEntity(
                                compositeId = "OPENROUTER:openrouter/free",
                                providerId = "OPENROUTER",
                                modelId = "openrouter/free",
                                displayName = "OpenRouter Free Auto-Router",
                                contextLength = 128_000,
                                isFree = true,
                                supportsStreaming = true,
                                capabilities = "Dynamic free-model router"
                            )
                        )
                    }
                    for (i in 0 until data.length()) {
                        val obj = data.optJSONObject(i) ?: continue
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val name = obj.optString("name", id)
                        val contextLen = obj.optInt("context_length", 8192)
                        val pricing = obj.optJSONObject("pricing")
                        val promptPrice = pricing?.optString("prompt")?.toDoubleOrNull() ?: -1.0
                        val compPrice = pricing?.optString("completion")?.toDoubleOrNull() ?: -1.0
                        val isFree = id.endsWith(":free") || id == "openrouter/free" || (promptPrice == 0.0 && compPrice == 0.0)
                        val arch = obj.optJSONObject("architecture")
                        val modality = arch?.optString("modality", "text->text").orEmpty()
                        val createdSec = obj.optLong("created", 0L).coerceAtLeast(0L)
                        models.add(
                            AiModelCacheEntity(
                                compositeId = "OPENROUTER:$id",
                                providerId = "OPENROUTER",
                                modelId = id,
                                displayName = name,
                                contextLength = contextLen,
                                isFree = isFree,
                                supportsStreaming = true,
                                capabilities = modality.ifBlank { "text->text" },
                                releasedAtEpoch = createdSec
                            )
                        )
                    }
                    AiModelCatalogRanker.rankOpenRouterModels(models)
                }
            }
        }

    suspend fun validateKey(baseUrl: String = "https://openrouter.ai/api/v1", apiKey: String): OpenRouterValidationResult =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                return@withContext OpenRouterValidationResult(
                    ok = false,
                    message = "No API key entered. Public model browsing works without a key, while completions require an OpenRouter key."
                )
            }
            try {
                val cleanBase = PrivacyGuard.validatePublicHttpsUrl(baseUrl)
                val endpoint = if (PrivacyGuard.isOfficialOpenRouterHost(cleanBase)) {
                    "$cleanBase/auth/key"
                } else {
                    "$cleanBase/models"
                }
                val request = Request.Builder()
                    .url(endpoint)
                    .get()
                    .header("Authorization", "Bearer ${apiKey.trim()}")
                    .build()
                client.newCall(request).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val safeBody = PrivacyGuard.redactSecrets(body.take(180))
                        return@withContext OpenRouterValidationResult(
                            ok = false,
                            message = "Validation failed (HTTP ${resp.code}): $safeBody"
                        )
                    }
                    val json = runCatching { JSONObject(body) }.getOrNull()
                    val data = json?.optJSONObject("data")
                    val label = data?.optString("label").orEmpty()
                    val isFreeTier = data?.optBoolean("is_free_tier", true) ?: true
                    OpenRouterValidationResult(
                        ok = true,
                        message = "Connected successfully${if (label.isNotBlank()) " ($label)" else ""}.",
                        isFreeTierOrKeyValid = isFreeTier,
                        label = label
                    )
                }
            } catch (e: Exception) {
                OpenRouterValidationResult(
                    ok = false,
                    message = PrivacyGuard.redactSecrets(
                        e.localizedMessage ?: "Network error while validating key."
                    )
                )
            }
        }

    fun streamChatCompletion(
        baseUrl: String,
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int
    ): Flow<String> = flow {
        if (apiKey.isBlank()) {
            throw IllegalStateException("OpenRouter / OpenAI-compatible API key is not configured.")
        }
        val cleanBase = PrivacyGuard.validatePublicHttpsUrl(baseUrl)
        val payload = JSONObject().apply {
            put("model", modelId)
            put("stream", true)
            put("max_tokens", maxTokens.coerceIn(128, 4096))
            put(
                "messages",
                JSONArray().apply {
                    if (systemPrompt.isNotBlank()) {
                        put(JSONObject().apply {
                            put("role", "system")
                            put("content", systemPrompt)
                        })
                    }
                    put(JSONObject().apply {
                        put("role", "user")
                        put("content", userPrompt)
                    })
                }
            )
        }

        val request = Request.Builder()
            .url("$cleanBase/chat/completions")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Authorization", "Bearer ${apiKey.trim()}")
            .header("HTTP-Referer", "https://mindsparqeducation.com.np")
            .header("X-Title", "MindSparQ AI Keyboard")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = PrivacyGuard.redactSecrets(resp.body?.string().orEmpty().take(240))
                throw IllegalStateException("OpenRouter HTTP ${resp.code}: $errBody")
            }
            val body = resp.body ?: throw IllegalStateException("Empty response body.")
            BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val dataStr = line.removePrefix("data:").trim()
                    if (dataStr == "[DONE]") break
                    val chunkJson = runCatching { JSONObject(dataStr) }.getOrNull() ?: continue
                    val choices = chunkJson.optJSONArray("choices") ?: continue
                    if (choices.length() == 0) continue
                    val delta = choices.optJSONObject(0)?.optJSONObject("delta")
                    val content = delta?.optString("content").orEmpty()
                    if (content.isNotEmpty()) {
                        emit(content)
                    }
                }
            }
        }
    }.flowOn(Dispatchers.IO)
}
