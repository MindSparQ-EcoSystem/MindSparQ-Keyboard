package com.mindsparq.keyboard.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ClipboardEntryEntity::class,
        TextSnippetEntity::class,
        PersonalWordEntity::class,
        EmojiStatEntity::class,
        ThemeConfigEntity::class,
        AiProviderConfigEntity::class,
        AiModelCacheEntity::class,
        AiUsageRecordEntity::class,
        PromptTemplateEntity::class,
        OfflineModelEntity::class,
        FeatureFlagEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class MindSparQDatabase : RoomDatabase() {

    abstract fun clipboardDao(): ClipboardDao
    abstract fun snippetDao(): SnippetDao
    abstract fun personalDictionaryDao(): PersonalDictionaryDao
    abstract fun emojiStatDao(): EmojiStatDao
    abstract fun themeConfigDao(): ThemeConfigDao
    abstract fun aiRegistryDao(): AiRegistryDao
    abstract fun promptTemplateDao(): PromptTemplateDao
    abstract fun offlineModelDao(): OfflineModelDao
    abstract fun featureFlagDao(): FeatureFlagDao

    companion object {
        @Volatile
        private var INSTANCE: MindSparQDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE ai_models_cache ADD COLUMN releasedAtEpoch INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): MindSparQDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MindSparQDatabase::class.java,
                    "mindsparq_keyboard.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(SeedCallback())
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private class SeedCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching {
                        INSTANCE?.let { seedDefaults(it) }
                    }
                }
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                runCatching {
                    db.execSQL("DELETE FROM ai_providers WHERE providerId = 'GEMINI_AI_LOGIC'")
                    db.execSQL("DELETE FROM ai_models_cache WHERE providerId = 'GEMINI_AI_LOGIC'")
                }
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching {
                        INSTANCE?.let { instance ->
                            val aiDao = instance.aiRegistryDao()
                            val existing = aiDao.getProvider("GEMINI_BYOK")
                            if (existing == null) {
                                seedGeminiByokProvider(aiDao)
                            } else if (existing.lastCheckedAt == 0L) {
                                val cached = aiDao.getModelsForProviderOnce("GEMINI_BYOK")
                                val hasOnlyLegacy = cached.isEmpty() || cached.none {
                                    com.mindsparq.keyboard.engine.ai.AiModelCatalogRanker.isGeminiModernOrNamed(it)
                                }
                                if (hasOnlyLegacy) {
                                    aiDao.clearModelsForProvider("GEMINI_BYOK")
                                    seedGeminiByokProvider(aiDao)
                                }
                            }
                        }
                    }
                }
            }
        }

        private suspend fun seedGeminiByokProvider(aiDao: AiRegistryDao) {
            aiDao.upsertProvider(
                AiProviderConfigEntity(
                    providerId = "GEMINI_BYOK",
                    displayName = "Gemini API Key (Direct)",
                    baseUrl = "https://generativelanguage.googleapis.com/v1beta",
                    credentialAlias = "gemini_byok_key",
                    selectedModelId = "gemini-3.5-pro",
                    fallbackModelId = "gemini-3.5-flash",
                    freeOnly = false,
                    maxOutputTokens = 8192,
                    timeoutMs = 30_000L,
                    enabled = true,
                    lastStatus = "Enter your Gemini API key & tap Save & Validate to sync latest models"
                )
            )
            aiDao.upsertModels(
                listOf(
                    AiModelCacheEntity(
                        compositeId = "GEMINI_BYOK:gemini-4-helium",
                        providerId = "GEMINI_BYOK",
                        modelId = "gemini-4-helium",
                        displayName = "Gemini 4 Helium",
                        contextLength = 2_000_000,
                        isFree = false,
                        supportsStreaming = true,
                        capabilities = "Next-gen Helium generation flagship model",
                        releasedAtEpoch = 1_766_000_000L
                    ),
                    AiModelCacheEntity(
                        compositeId = "GEMINI_BYOK:gemini-4-hydrogen",
                        providerId = "GEMINI_BYOK",
                        modelId = "gemini-4-hydrogen",
                        displayName = "Gemini 4 Hydrogen",
                        contextLength = 2_000_000,
                        isFree = false,
                        supportsStreaming = true,
                        capabilities = "Next-gen Hydrogen generation high-speed reasoning",
                        releasedAtEpoch = 1_765_500_000L
                    ),
                    AiModelCacheEntity(
                        compositeId = "GEMINI_BYOK:gemini-4-neon",
                        providerId = "GEMINI_BYOK",
                        modelId = "gemini-4-neon",
                        displayName = "Gemini 4 Neon",
                        contextLength = 2_000_000,
                        isFree = false,
                        supportsStreaming = true,
                        capabilities = "Next-gen Neon generation flagship reasoning",
                        releasedAtEpoch = 1_765_000_000L
                    ),
                    AiModelCacheEntity(
                        compositeId = "GEMINI_BYOK:gemini-4-carbon",
                        providerId = "GEMINI_BYOK",
                        modelId = "gemini-4-carbon",
                        displayName = "Gemini 4 Carbon",
                        contextLength = 2_000_000,
                        isFree = false,
                        supportsStreaming = true,
                        capabilities = "Next-gen Carbon generation deep reasoning",
                        releasedAtEpoch = 1_764_500_000L
                    ),
                    AiModelCacheEntity(
                        compositeId = "GEMINI_BYOK:gemini-4-argon",
                        providerId = "GEMINI_BYOK",
                        modelId = "gemini-4-argon",
                        displayName = "Gemini 4 Argon",
                        contextLength = 2_000_000,
                        isFree = false,
                        supportsStreaming = true,
                        capabilities = "Next-gen Argon generation balanced intelligence",
                        releasedAtEpoch = 1_764_000_000L
                    ),
                    AiModelCacheEntity(
                        compositeId = "GEMINI_BYOK:gemini-3.8-pro",
                        providerId = "GEMINI_BYOK",
                        modelId = "gemini-3.8-pro",
                        displayName = "Gemini 3.8 Pro",
                        contextLength = 2_000_000,
                        isFree = false,
                        supportsStreaming = true,
                        capabilities = "Advanced Gemini 3.8 Pro reasoning & writing",
                        releasedAtEpoch = 1_763_000_000L
                    ),
                    AiModelCacheEntity(
                        compositeId = "GEMINI_BYOK:gemini-3.5-pro",
                        providerId = "GEMINI_BYOK",
                        modelId = "gemini-3.5-pro",
                        displayName = "Gemini 3.5 Pro",
                        contextLength = 2_000_000,
                        isFree = false,
                        supportsStreaming = true,
                        capabilities = "Gemini 3.5 Pro high-context reasoning",
                        releasedAtEpoch = 1_762_000_000L
                    ),
                    AiModelCacheEntity(
                        compositeId = "GEMINI_BYOK:gemini-3.5-flash",
                        providerId = "GEMINI_BYOK",
                        modelId = "gemini-3.5-flash",
                        displayName = "Gemini 3.5 Flash",
                        contextLength = 1_048_576,
                        isFree = true,
                        supportsStreaming = true,
                        capabilities = "Fast Gemini 3.5 Flash writing & translation",
                        releasedAtEpoch = 1_761_500_000L
                    )
                )
            )
        }

        suspend fun seedDefaults(db: MindSparQDatabase) {
            val snippetDao = db.snippetDao()
            listOf(
                TextSnippetEntity(
                    shortcut = "/thanks",
                    title = "Polite Thanks",
                    content = "Thank you very much for your prompt response. Please let me know if you need anything else.",
                    category = "Business"
                ),
                TextSnippetEntity(
                    shortcut = "/namaste",
                    title = "Nepali Greeting",
                    content = "नमस्ते! तपाईंलाई कस्तो छ? आशा छ तपाईं सन्चै हुनुहुन्छ।",
                    category = "Nepali"
                ),
                TextSnippetEntity(
                    shortcut = "/bsdate",
                    title = "Today's BS Date",
                    content = "{{bs_date}}",
                    category = "Nepali"
                ),
                TextSnippetEntity(
                    shortcut = "/email",
                    title = "Professional Sign-off",
                    content = "Best regards,\nMindSparQ User\nSent on {{date}}",
                    category = "Business"
                ),
                TextSnippetEntity(
                    shortcut = "/address",
                    title = "Sample Address Template",
                    content = "Kathmandu, Bagmati Province, Nepal",
                    category = "Personal"
                )
            ).forEach { snippetDao.upsert(it) }

            val aiDao = db.aiRegistryDao()
            seedGeminiByokProvider(aiDao)
            aiDao.upsertProvider(
                AiProviderConfigEntity(
                    providerId = "OPENROUTER",
                    displayName = "OpenRouter API (BYOK)",
                    baseUrl = "https://openrouter.ai/api/v1",
                    credentialAlias = "openrouter_byok_key",
                    selectedModelId = "openrouter/free",
                    fallbackModelId = "openrouter/free",
                    freeOnly = true,
                    maxOutputTokens = 2048,
                    timeoutMs = 30_000L,
                    enabled = true,
                    lastStatus = "Enter your OpenRouter API key to activate"
                )
            )

            aiDao.upsertModels(
                listOf(
                    AiModelCacheEntity(
                        compositeId = "OPENROUTER:openrouter/free",
                        providerId = "OPENROUTER",
                        modelId = "openrouter/free",
                        displayName = "OpenRouter Free Auto-Router",
                        contextLength = 128_000,
                        isFree = true,
                        supportsStreaming = true,
                        capabilities = "Dynamic routing across active free OpenRouter models (requires your API key)"
                    )
                )
            )

            val promptDao = db.promptTemplateDao()
            listOf(
                PromptTemplateEntity(
                    title = "Fix Grammar & Polish",
                    instruction = "Fix grammar, spelling, and punctuation while keeping the original meaning.",
                    category = "Writing",
                    isFavorite = true
                ),
                PromptTemplateEntity(
                    title = "Formal Nepali Email",
                    instruction = "Write a polite, formal Nepali email or application based on the user's draft.",
                    category = "Nepali",
                    isFavorite = true
                ),
                PromptTemplateEntity(
                    title = "Translate Nepali ↔ English",
                    instruction = "Translate naturally between Nepali and English, preserving tone and idioms.",
                    category = "Translate",
                    isFavorite = true
                ),
                PromptTemplateEntity(
                    title = "Convert to Action Checklist",
                    instruction = "Convert the text into a clear, actionable bulleted checklist.",
                    category = "Productivity",
                    isFavorite = false
                )
            ).forEach { promptDao.upsert(it) }

            val offlineDao = db.offlineModelDao()
            offlineDao.upsertAll(
                listOf(
                    OfflineModelEntity(
                        modelId = "dict_ne_en_core",
                        name = "Nepali + English Core Lexicon",
                        language = "Nepali / English",
                        engineType = "DICTIONARY",
                        sizeMb = 2,
                        status = "READY_BUNDLED",
                        notes = "Bundled offline Nepali Devanagari, Romanized Nepali, and English vocabulary."
                    ),
                    OfflineModelEntity(
                        modelId = "translit_ne_phonetic",
                        name = "Romanized Nepali Phonetic Engine",
                        language = "ne-Latn -> ne-Deva",
                        engineType = "TRANSLITERATION",
                        sizeMb = 1,
                        status = "READY_BUNDLED",
                        notes = "Zero-latency offline transliteration with conjunct and matra support."
                    ),
                    OfflineModelEntity(
                        modelId = "android_ondevice_speech",
                        name = "Android System On-Device Speech",
                        language = "Device-dependent (en-US / ne-NP)",
                        engineType = "SPEECH_RECOGNITION",
                        sizeMb = 0,
                        status = "SYSTEM_SUPPORTED",
                        notes = "Uses Android SpeechRecognizer EXTRA_PREFER_OFFLINE when supported by device."
                    ),
                    OfflineModelEntity(
                        modelId = "sherpa_onnx_ne_eval",
                        name = "sherpa-onnx Nepali Evaluation Pack",
                        language = "ne-NP",
                        engineType = "SPEECH_RECOGNITION",
                        sizeMb = 48,
                        status = "NOT_DOWNLOADED",
                        notes = "Experimental offline Nepali ASR pack; requires device benchmark validation before production use."
                    )
                )
            )

            val flagDao = db.featureFlagDao()
            flagDao.upsertAll(
                listOf(
                    FeatureFlagEntity("core_keyboard", "Native System Keyboard Engine", "CORE", true, "Always free QWERTY, Devanagari, Romanized Nepali & Layouts"),
                    FeatureFlagEntity("core_nepali_unicode", "Nepali Unicode & Transliteration", "CORE", true, "Always free grapheme-safe Devanagari + Romanized input"),
                    FeatureFlagEntity("core_emoji_clipboard", "Emoji & Encrypted Clipboard", "CORE", true, "Always free Unicode emoji browser & AES-GCM local clipboard"),
                    FeatureFlagEntity("core_privacy", "Privacy Guard & Incognito", "CORE", true, "Always free password protection & local-first processing"),
                    FeatureFlagEntity("pro_multi_ai_routing", "Multi-Provider AI Routing", "PRO_OPTIONAL", true, "Gemini BYOK + OpenRouter + custom OpenAI endpoints"),
                    FeatureFlagEntity("pro_high_thinking", "Deep Reasoning Mode (Pro)", "PRO_OPTIONAL", true, "Gemini 2.5 Pro reasoning for complex drafts"),
                    FeatureFlagEntity("pro_business_snippets", "Business Templates & Macros", "PRO_OPTIONAL", true, "Dynamic date/BS variables and snippet workspace")
                )
            )
        }
    }
}
