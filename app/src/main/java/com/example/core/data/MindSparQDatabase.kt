package com.example.core.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
    version = 1,
    exportSchema = false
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

        fun getInstance(context: Context): MindSparQDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MindSparQDatabase::class.java,
                    "mindsparq_keyboard.db"
                )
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
                            if (instance.aiRegistryDao().getProvider("GEMINI_BYOK") == null) {
                                seedGeminiByokProvider(instance.aiRegistryDao())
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
                    selectedModelId = "gemini-2.5-flash",
                    fallbackModelId = "gemini-2.5-flash-lite",
                    freeOnly = false,
                    maxOutputTokens = 4096,
                    timeoutMs = 30_000L,
                    enabled = true,
                    lastStatus = "Enter your Gemini API key & tap Validate"
                )
            )
            aiDao.upsertModels(
                listOf(
                    AiModelCacheEntity(
                        compositeId = "GEMINI_BYOK:gemini-2.5-flash",
                        providerId = "GEMINI_BYOK",
                        modelId = "gemini-2.5-flash",
                        displayName = "Gemini 2.5 Flash",
                        contextLength = 1_048_576,
                        isFree = true,
                        supportsStreaming = true,
                        capabilities = "Fast, intelligent direct Gemini API model"
                    ),
                    AiModelCacheEntity(
                        compositeId = "GEMINI_BYOK:gemini-2.5-pro",
                        providerId = "GEMINI_BYOK",
                        modelId = "gemini-2.5-pro",
                        displayName = "Gemini 2.5 Pro",
                        contextLength = 1_048_576,
                        isFree = false,
                        supportsStreaming = true,
                        capabilities = "Deep reasoning & complex writing via Gemini API key"
                    ),
                    AiModelCacheEntity(
                        compositeId = "GEMINI_BYOK:gemini-2.5-flash-lite",
                        providerId = "GEMINI_BYOK",
                        modelId = "gemini-2.5-flash-lite",
                        displayName = "Gemini 2.5 Flash-Lite",
                        contextLength = 1_048_576,
                        isFree = true,
                        supportsStreaming = true,
                        capabilities = "Ultra-low latency grammar & translation"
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
                    FeatureFlagEntity("pro_multi_ai_routing", "Multi-Provider AI Routing", "PRO_OPTIONAL", true, "Gemini AI Logic + OpenRouter + custom OpenAI endpoints"),
                    FeatureFlagEntity("pro_high_thinking", "Deep Reasoning Mode (Carbon High)", "PRO_OPTIONAL", true, "Gemini 4 Carbon with ThinkingLevel.HIGH for complex drafts"),
                    FeatureFlagEntity("pro_business_snippets", "Business Templates & Macros", "PRO_OPTIONAL", true, "Dynamic date/BS variables and snippet workspace")
                )
            )
        }
    }
}
