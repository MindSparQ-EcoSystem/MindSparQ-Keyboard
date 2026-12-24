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

data class GeminiKeyValidationResult(
    val ok: Boolean,
    val message: String,
    val models: List<AiModelCacheEntity> = emptyList(),
    val latencyMs: Long = 0L
)

/**
 * Optional end-user BYOK client for Google Gemini REST API (v1beta).
 * Uses x-goog-api-key header (never query string), disables cross-host redirects,
 * and scrubs secrets from any error surface.
 */
class GeminiByokClient {

    companion object {
        private val MODEL_ID_REGEX = Regex("^[A-Za-z0-9._:-]{2,120}$")
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    suspend fun validateAndFetchModels(apiKey: String): GeminiKeyValidationResult =
        withContext(Dispatchers.IO) {
            val trimmed = apiKey.trim()
            if (trimmed.isEmpty()) {
                return@withContext GeminiKeyValidationResult(
                    ok = false,
                    message = "Please paste a Google Gemini API key first."
                )
            }
            val start = System.currentTimeMillis()
            try {
                val parsed = mutableListOf<AiModelCacheEntity>()
                val seenIds = mutableSetOf<String>()
                var pageToken = ""
                var pageCount = 0

                while (pageCount < 10) {
                    val url = buildString {
                        append("https://generativelanguage.googleapis.com/v1beta/models?pageSize=100")
                        if (pageToken.isNotBlank()) {
                            append("&pageToken=")
                            append(java.net.URLEncoder.encode(pageToken, Charsets.UTF_8.name()))
                        }
                    }
                    val req = Request.Builder()
                        .url(url)
                        .get()
                        .header("Accept", "application/json")
                        .header("x-goog-api-key", trimmed)
                        .build()

                    val nextToken = client.newCall(req).execute().use { resp ->
                        val body = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            val elapsed = System.currentTimeMillis() - start
                            val rawErr = runCatching {
                                JSONObject(body).optJSONObject("error")?.optString("message")
                            }.getOrNull().orEmpty().ifBlank { body.take(180) }
                            val safeErr = PrivacyGuard.redactSecrets(rawErr)
                            return@withContext GeminiKeyValidationResult(
                                ok = false,
                                message = "Invalid key or error (HTTP ${resp.code}): $safeErr",
                                latencyMs = elapsed
                            )
                        }

                        val json = JSONObject(body)
                        val arr = json.optJSONArray("models") ?: JSONArray()
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val fullName = obj.optString("name") // e.g. "models/gemini-3.5-pro"
                            val modelId = fullName.removePrefix("models/").trim()
                            if (modelId.isBlank() || !seenIds.add(modelId)) continue
                            if (!AiModelCatalogRanker.isSupportedGeminiGenerationModel(modelId)) continue
                            val methods = obj.optJSONArray("supportedGenerationMethods")
                            var supportsGenerate = false
                            if (methods != null) {
                                for (m in 0 until methods.length()) {
                                    if (methods.optString(m) == "generateContent") {
                                        supportsGenerate = true
                                        break
                                    }
                                }
                            }
                            if (!supportsGenerate) continue
                            val displayName = obj.optString("displayName", modelId)
                            val inputLimit = obj.optInt("inputTokenLimit", 1_048_576)
                            val description = obj.optString("description", "Gemini REST model")
                            val lowerId = modelId.lowercase()
                            val isFreeTierHint = lowerId.contains("flash") || lowerId.contains("lite")
                            parsed.add(
                                AiModelCacheEntity(
                                    compositeId = "GEMINI_BYOK:$modelId",
                                    providerId = "GEMINI_BYOK",
                                    modelId = modelId,
                                    displayName = displayName,
                                    contextLength = inputLimit,
                                    isFree = isFreeTierHint,
                                    supportsStreaming = true,
                                    capabilities = description.take(90)
                                )
                            )
                        }
                        json.optString("nextPageToken", "")
                    }
                    pageCount++
                    if (nextToken.isBlank()) break
                    pageToken = nextToken
                }

                val elapsed = System.currentTimeMillis() - start
                val sortedAll = AiModelCatalogRanker.rankGeminiModels(parsed, includeLegacy = true)
                val modernCount = sortedAll.count { AiModelCatalogRanker.isGeminiModernOrNamed(it) }

                GeminiKeyValidationResult(
                    ok = true,
                    message = "Gemini API Key verified in ${elapsed}ms • ${sortedAll.size} live models synced ($modernCount modern 3.5+/named).",
                    models = sortedAll,
                    latencyMs = elapsed
                )
            } catch (e: Exception) {
                GeminiKeyValidationResult(
                    ok = false,
                    message = PrivacyGuard.redactSecrets(
                        e.localizedMessage ?: "Network error while validating Gemini API key."
                    )
                )
            }
        }

    fun streamGenerateContent(
        apiKey: String,
        modelId: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int = 2048
    ): Flow<String> = flow {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            throw IllegalStateException("Gemini API key is not configured.")
        }
        val cleanModel = modelId.removePrefix("models/").trim().ifBlank { "gemini-2.5-flash" }
        require(MODEL_ID_REGEX.matches(cleanModel)) { "Invalid Gemini model identifier." }

        val payload = JSONObject().apply {
            if (systemPrompt.isNotBlank()) {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", systemPrompt) })
                    })
                })
            }
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", userPrompt) })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("maxOutputTokens", maxTokens.coerceIn(256, 8192))
            })
        }

        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:streamGenerateContent?alt=sse")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "text/event-stream")
            .header("x-goog-api-key", trimmed)
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = PrivacyGuard.redactSecrets(resp.body?.string().orEmpty().take(240))
                throw IllegalStateException("Gemini API HTTP ${resp.code}: $errBody")
            }
            val body = resp.body ?: throw IllegalStateException("Empty Gemini response stream.")
            BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val dataStr = line.removePrefix("data:").trim()
                    if (dataStr.isEmpty() || dataStr == "[DONE]") continue
                    val chunk = runCatching { JSONObject(dataStr) }.getOrNull() ?: continue
                    val candidates = chunk.optJSONArray("candidates") ?: continue
                    if (candidates.length() == 0) continue
                    val parts = candidates.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts") ?: continue
                    val sb = StringBuilder()
                    for (p in 0 until parts.length()) {
                        val txt = parts.optJSONObject(p)?.optString("text").orEmpty()
                        if (txt.isNotEmpty()) sb.append(txt)
                    }
                    if (sb.isNotEmpty()) {
                        emit(sb.toString())
                    }
                }
            }
        }
    }.flowOn(Dispatchers.IO)
}
