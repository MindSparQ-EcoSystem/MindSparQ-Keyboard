package com.mindsparq.keyboard.core.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "clipboard_entries")
data class ClipboardEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val encryptedText: String,
    val contentHash: String,
    val category: String, // TEXT, URL, EMAIL, PHONE, CODE
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long? = null
)

@Entity(tableName = "text_snippets")
data class TextSnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val shortcut: String, // e.g. /email, /address, /thanks, /bsdate
    val title: String,
    val content: String,
    val category: String = "Personal",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "personal_dictionary")
data class PersonalWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val romanEquivalent: String = "",
    val language: String, // EN, NE, ROMAN_NE
    val frequency: Int = 1,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "emoji_stats")
data class EmojiStatEntity(
    @PrimaryKey val emoji: String,
    val name: String,
    val category: String,
    val isFavorite: Boolean = false,
    val useCount: Int = 0,
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "theme_configurations")
data class ThemeConfigEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isDark: Boolean,
    val bgColor: Long,
    val keyBgColor: Long,
    val keyTextColor: Long,
    val accentColor: Long,
    val keyRadiusDp: Float = 8f,
    val transparency: Float = 1.0f,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ai_providers")
data class AiProviderConfigEntity(
    @PrimaryKey val providerId: String, // GEMINI_BYOK, OPENROUTER, CUSTOM_OPENAI
    val displayName: String,
    val baseUrl: String,
    val credentialAlias: String, // Reference key in KeystoreCryptoManager; never plaintext key
    val selectedModelId: String,
    val fallbackModelId: String,
    val freeOnly: Boolean = true,
    val maxOutputTokens: Int = 2048,
    val timeoutMs: Long = 25_000L,
    val enabled: Boolean = true,
    val lastStatus: String = "Configured",
    val lastCheckedAt: Long = 0L
)

@Entity(tableName = "ai_models_cache")
data class AiModelCacheEntity(
    @PrimaryKey val compositeId: String, // providerId + ":" + modelId
    val providerId: String,
    val modelId: String,
    val displayName: String,
    val contextLength: Int,
    val isFree: Boolean,
    val supportsStreaming: Boolean,
    val capabilities: String,
    val isAvailable: Boolean = true,
    val refreshedAt: Long = System.currentTimeMillis(),
    val releasedAtEpoch: Long = 0L
)

@Entity(tableName = "ai_usage_records")
data class AiUsageRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerId: String,
    val modelId: String,
    val taskType: String,
    val inputChars: Int,
    val outputChars: Int,
    val latencyMs: Long,
    val success: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "prompt_templates")
data class PromptTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val instruction: String,
    val category: String,
    val isFavorite: Boolean = false
)

@Entity(tableName = "offline_models")
data class OfflineModelEntity(
    @PrimaryKey val modelId: String,
    val name: String,
    val language: String,
    val engineType: String, // SPEECH_RECOGNITION, TRANSLITERATION, DICTIONARY
    val sizeMb: Int,
    val status: String, // READY_BUNDLED, SYSTEM_SUPPORTED, NOT_DOWNLOADED
    val notes: String
)

@Entity(tableName = "feature_flags")
data class FeatureFlagEntity(
    @PrimaryKey val flagKey: String,
    val title: String,
    val tier: String, // CORE or PRO_OPTIONAL
    val enabled: Boolean,
    val description: String
)
