package com.mindsparq.keyboard.core.di

import android.content.Context
import com.mindsparq.keyboard.core.data.KeyboardPreferencesRepository
import com.mindsparq.keyboard.core.data.MindSparQDatabase
import com.mindsparq.keyboard.core.security.KeystoreCryptoManager
import com.mindsparq.keyboard.core.update.AppUpdateCoordinator
import com.mindsparq.keyboard.engine.ai.AiGateway
import com.mindsparq.keyboard.engine.ai.OpenRouterClient
import com.mindsparq.keyboard.engine.clipboard.SmartClipboardManager
import com.mindsparq.keyboard.engine.emoji.EmojiRepository
import com.mindsparq.keyboard.engine.nepali.NepaliDictionaryEngine
import com.mindsparq.keyboard.ime.KeyboardSoundEngine

class AppContainer private constructor(context: Context) {

    val appContext: Context = context.applicationContext
    val database: MindSparQDatabase by lazy { MindSparQDatabase.getInstance(appContext) }
    val preferences: KeyboardPreferencesRepository by lazy { KeyboardPreferencesRepository(appContext) }
    val cryptoManager: KeystoreCryptoManager by lazy { KeystoreCryptoManager(appContext) }
    val soundEngine: KeyboardSoundEngine by lazy { KeyboardSoundEngine(appContext) }
    val updateCoordinator: AppUpdateCoordinator by lazy {
        AppUpdateCoordinator(appContext = appContext, preferences = preferences)
    }
    val dictionaryEngine: NepaliDictionaryEngine by lazy {
        NepaliDictionaryEngine(database.personalDictionaryDao())
    }
    val emojiRepository: EmojiRepository by lazy {
        EmojiRepository(database.emojiStatDao())
    }
    val clipboardManager: SmartClipboardManager by lazy {
        SmartClipboardManager(
            context = appContext,
            clipboardDao = database.clipboardDao(),
            snippetDao = database.snippetDao(),
            cryptoManager = cryptoManager
        )
    }
    val openRouterClient: OpenRouterClient by lazy { OpenRouterClient() }
    val aiGateway: AiGateway by lazy {
        AiGateway(
            aiDao = database.aiRegistryDao(),
            cryptoManager = cryptoManager,
            openRouterClient = openRouterClient
        )
    }

    companion object {
        @Volatile
        private var INSTANCE: AppContainer? = null

        fun get(context: Context): AppContainer {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppContainer(context).also { INSTANCE = it }
            }
        }
    }
}
