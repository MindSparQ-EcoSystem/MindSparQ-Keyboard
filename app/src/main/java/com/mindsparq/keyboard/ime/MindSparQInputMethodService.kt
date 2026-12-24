package com.mindsparq.keyboard.ime

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.mindsparq.keyboard.MainActivity
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.di.AppContainer
import com.mindsparq.keyboard.core.security.PrivacyGuard
import com.mindsparq.keyboard.engine.voice.VoiceInputController
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import com.mindsparq.keyboard.core.data.LocalAppStrings
import com.mindsparq.keyboard.core.data.resolveAppStrings
import com.mindsparq.keyboard.ui.theme.MindSparQTheme
import com.mindsparq.keyboard.ui.theme.resolveIsDarkTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Native system-wide Android InputMethodService powering MindSparQ AI Keyboard.
 * Hardened across Android 7 (API 24) through Android 16 (API 36) and OEM ROMs.
 */
class MindSparQInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var container: AppContainer
    private lateinit var voiceController: VoiceInputController
    private var activeBridge: ImeInputConnectionBridge? = null
    private var latestConfig: KeyboardConfigState = KeyboardConfigState()

    private var isSensitiveField by mutableStateOf(false)
    private var isPasswordField by mutableStateOf(false)
    private var fieldContext by mutableStateOf(InputFieldContext.DEFAULT)
    private var inputSessionKey by mutableIntStateOf(0)

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        serviceScope.launch {
            runCatching {
                container.clipboardManager.captureSystemClipboardIfAllowed(
                    autoCaptureEnabled = latestConfig.clipboardAutoCapture,
                    incognitoMode = latestConfig.incognitoMode,
                    retentionHours = latestConfig.clipboardRetentionHours
                )
            }
        }
    }

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private fun moveLifecycleTo(target: Lifecycle.State) {
        val current = lifecycleRegistry.currentState
        if (current == Lifecycle.State.DESTROYED) return
        if (target == Lifecycle.State.DESTROYED && !current.isAtLeast(Lifecycle.State.CREATED)) return
        runCatching { lifecycleRegistry.currentState = target }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        moveLifecycleTo(Lifecycle.State.CREATED)

        container = AppContainer.get(this)
        voiceController = VoiceInputController(this)

        serviceScope.launch {
            container.preferences.configFlow.collect { cfg ->
                latestConfig = cfg
            }
        }

        val cm = runCatching { getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager }.getOrNull()
        runCatching { cm?.addPrimaryClipChangedListener(clipboardListener) }
    }

    override fun onEvaluateFullscreenMode(): Boolean {
        // Keep host app visible in landscape/split-screen instead of blank ExtractEditText
        return false
    }

    override fun onCreateInputView(): View {
        val bridge = ImeInputConnectionBridge(
            context = this,
            inputConnectionProvider = { currentInputConnection },
            editorInfoProvider = { currentInputEditorInfo },
            onSwitchToNextIme = {
                val imm = runCatching {
                    getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                }.getOrNull()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val switched = runCatching { switchToNextInputMethod(false) }.getOrDefault(false)
                    if (!switched) {
                        runCatching { imm?.showInputMethodPicker() }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val switched = runCatching {
                        imm?.switchToNextInputMethod(window?.window?.attributes?.token, false) ?: false
                    }.getOrDefault(false)
                    if (!switched) {
                        runCatching { imm?.showInputMethodPicker() }
                    }
                }
            }
        )
        activeBridge = bridge

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val config by container.preferences.configFlow.collectAsState(initial = latestConfig)
                val voiceState by voiceController.state.collectAsState()
                val systemDark = isSystemInDarkTheme()
                val strings = resolveAppStrings(config.appLanguage)
                CompositionLocalProvider(LocalAppStrings provides strings) {
                    MindSparQTheme(darkTheme = resolveIsDarkTheme(config, systemDark)) {
                        MindSparQKeyboardSurface(
                            container = container,
                            config = config,
                            bridge = bridge,
                            fieldContext = fieldContext,
                            isSensitiveField = isSensitiveField || fieldContext.isSecureField,
                            isPasswordField = isPasswordField || fieldContext.isPasswordField,
                            isInSystemIme = true,
                            inputSessionKey = inputSessionKey,
                            applySystemNavBarPadding = true,
                            voiceController = voiceController,
                            voiceState = voiceState,
                            onOpenSettingsApp = { route ->
                                runCatching {
                                    val launch = Intent(this@MindSparQInputMethodService, MainActivity::class.java).apply {
                                        addFlags(
                                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                                        )
                                        putExtra("open_route", route)
                                    }
                                    startActivity(launch)
                                }
                            },
                            onSwitchSystemIme = { bridge.switchToNextSystemIme() },
                            onKeyFeedback = { performKeyFeedback(config) }
                        )
                    }
                }
            }
        }

        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }
        composeView.setViewTreeLifecycleOwner(this)
        composeView.setViewTreeViewModelStoreOwner(this)
        composeView.setViewTreeSavedStateRegistryOwner(this)

        moveLifecycleTo(Lifecycle.State.STARTED)
        return composeView
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        activeBridge?.resetSessionState()
        fieldContext = InputContextEngine.analyze(attribute, latestConfig.smartContextLayoutsEnabled)
        isPasswordField = PrivacyGuard.isPasswordField(attribute) || fieldContext.isPasswordField
        isSensitiveField = PrivacyGuard.isSensitiveInputField(attribute) || fieldContext.isSecureField
        inputSessionKey++
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        activeBridge?.resetSessionState()
        fieldContext = InputContextEngine.analyze(info, latestConfig.smartContextLayoutsEnabled)
        isPasswordField = PrivacyGuard.isPasswordField(info) || fieldContext.isPasswordField
        isSensitiveField = PrivacyGuard.isSensitiveInputField(info) || fieldContext.isSecureField
        inputSessionKey++
        voiceController.refreshCapabilities(latestConfig.voiceLanguageTag)
        moveLifecycleTo(Lifecycle.State.RESUMED)

        serviceScope.launch {
            runCatching {
                latestConfig = container.preferences.configFlow.first()
                fieldContext = InputContextEngine.analyze(info, latestConfig.smartContextLayoutsEnabled)
            }
        }
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        activeBridge?.onExternalSelectionChanged(
            oldSelStart = oldSelStart,
            oldSelEnd = oldSelEnd,
            newSelStart = newSelStart,
            newSelEnd = newSelEnd,
            candidatesStart = candidatesStart,
            candidatesEnd = candidatesEnd
        )
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        voiceController.stopListening()
        moveLifecycleTo(Lifecycle.State.STARTED)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        // Coexist cleanly with physical/hardware keyboards
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        val cm = runCatching { getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager }.getOrNull()
        runCatching { cm?.removePrimaryClipChangedListener(clipboardListener) }
        voiceController.destroy()
        moveLifecycleTo(Lifecycle.State.DESTROYED)
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun performKeyFeedback(config: KeyboardConfigState) {
        if (config.vibrationEnabled && config.hapticIntensity > 0.05f) {
            runCatching {
                val amplitude = (config.hapticIntensity * 180).roundToInt().coerceIn(1, 255)
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (vibrator?.hasVibrator() == true) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createOneShot(12L, amplitude))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(12L)
                    }
                }
            }
        }
    }
}
