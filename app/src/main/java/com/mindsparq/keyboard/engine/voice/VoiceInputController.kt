package com.mindsparq.keyboard.engine.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

sealed interface VoiceCommand {
    data object DeleteLastWord : VoiceCommand
    data object DeleteLastSentence : VoiceCommand
    data object NewParagraph : VoiceCommand
    data object AddComma : VoiceCommand
    data object AddFullStop : VoiceCommand
    data object MakeProfessional : VoiceCommand
    data object TranslateToEnglish : VoiceCommand
}

data class VoiceUiState(
    val isListening: Boolean = false,
    val isPaused: Boolean = false,
    val partialText: String = "",
    val finalText: String = "",
    val rmsDb: Float = 0f,
    val errorMessage: String? = null,
    val hasMicPermission: Boolean = false,
    val isRecognitionAvailable: Boolean = false,
    val isOnDeviceAvailable: Boolean = false,
    val activeLanguageTag: String = AUTO_LANGUAGE_TAG,
    val detectedLocaleLabel: String = "Auto (NE / HI / EN)",
    val needsSystemVoiceFallback: Boolean = false
) {
    companion object {
        const val AUTO_LANGUAGE_TAG = "auto"
    }
}

/**
 * Multilingual Voice Dictation Engine supporting Automatic Language Switching
 * across Nepali (ne-NP), Hindi (hi-IN), and English (en-US / en-IN),
 * with Android 14+ live language detection & automatic locale fallback for older devices.
 */
class VoiceInputController(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow(VoiceUiState())
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    init {
        refreshCapabilities(VoiceUiState.AUTO_LANGUAGE_TAG)
    }

    fun refreshCapabilities(languageTag: String = _state.value.activeLanguageTag): VoiceUiState {
        val hasMic = runCatching {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val recAvailable = runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
        val onDevice = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }.getOrDefault(false)
        } else {
            false
        }
        val next = _state.value.copy(
            hasMicPermission = hasMic,
            isRecognitionAvailable = recAvailable,
            isOnDeviceAvailable = onDevice,
            activeLanguageTag = languageTag,
            detectedLocaleLabel = displayLabelForTag(languageTag)
        )
        _state.value = next
        return next
    }

    fun startListening(
        languageTag: String = VoiceUiState.AUTO_LANGUAGE_TAG,
        keyboardLanguageHint: String = "ne",
        onTranscriptReady: (String) -> Unit,
        onVoiceCommand: (VoiceCommand) -> Unit,
        onRequestSystemFallback: (() -> Unit)? = null
    ) {
        val caps = refreshCapabilities(languageTag)
        if (!caps.hasMicPermission) {
            _state.value = caps.copy(
                errorMessage = "Microphone permission is required for voice typing.",
                needsSystemVoiceFallback = false
            )
            return
        }
        if (!caps.isRecognitionAvailable) {
            if (onRequestSystemFallback != null) {
                _state.value = caps.copy(errorMessage = null, needsSystemVoiceFallback = true)
                onRequestSystemFallback()
                return
            }
            _state.value = caps.copy(
                errorMessage = "Android speech recognition service is unavailable on this device.",
                needsSystemVoiceFallback = true
            )
            return
        }

        val isAuto = languageTag.equals(VoiceUiState.AUTO_LANGUAGE_TAG, ignoreCase = true)
        val candidateQueue = ArrayDeque<Pair<String, Boolean>>()
        if (isAuto) {
            val primary = when {
                keyboardLanguageHint.startsWith("hi", ignoreCase = true) -> "hi-IN"
                else -> "ne-NP"
            }
            val locales = listOf(primary, "hi-IN", "ne-NP", "en-IN", "en-US").distinct()
            locales.forEach { loc -> candidateQueue.addLast(loc to false) }
        } else {
            candidateQueue.addLast(languageTag to false)
        }

        startAttempt(
            requestedMode = languageTag,
            isAutoMode = isAuto,
            attempts = candidateQueue,
            onTranscriptReady = onTranscriptReady,
            onVoiceCommand = onVoiceCommand,
            onRequestSystemFallback = onRequestSystemFallback
        )
    }

    private fun startAttempt(
        requestedMode: String,
        isAutoMode: Boolean,
        attempts: ArrayDeque<Pair<String, Boolean>>,
        onTranscriptReady: (String) -> Unit,
        onVoiceCommand: (VoiceCommand) -> Unit,
        onRequestSystemFallback: (() -> Unit)? = null
    ) {
        if (attempts.isEmpty()) return
        val (targetLocale, offlineFlag) = attempts.removeFirst()

        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                speechRecognizer = recognizer

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _state.value = _state.value.copy(
                            isListening = true,
                            isPaused = false,
                            errorMessage = null,
                            needsSystemVoiceFallback = false,
                            activeLanguageTag = requestedMode,
                            detectedLocaleLabel = if (isAutoMode) {
                                "Auto (NE•HI•EN) • ${displayLabelForTag(targetLocale)}"
                            } else {
                                displayLabelForTag(targetLocale)
                            }
                        )
                    }

                    override fun onBeginningOfSpeech() {}

                    override fun onRmsChanged(rmsdB: Float) {
                        _state.value = _state.value.copy(rmsDb = rmsdB.coerceIn(0f, 12f))
                    }

                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        _state.value = _state.value.copy(isListening = false, rmsDb = 0f)
                    }

                    override fun onError(error: Int) {
                        val canRetryLocale = attempts.isNotEmpty() && (
                            error == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED ||
                                error == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ||
                                error == SpeechRecognizer.ERROR_SERVER_DISCONNECTED ||
                                (offlineFlag && error == SpeechRecognizer.ERROR_NETWORK)
                            )
                        if (canRetryLocale) {
                            startAttempt(requestedMode, isAutoMode, attempts, onTranscriptReady, onVoiceCommand, onRequestSystemFallback)
                            return
                        }
                        val hasGrantedMic = runCatching {
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                        }.getOrDefault(false)
                        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS && hasGrantedMic) {
                            _state.value = _state.value.copy(
                                isListening = false,
                                rmsDb = 0f,
                                needsSystemVoiceFallback = true,
                                errorMessage = "Inline speech blocked by device voice service — opening system voice dialog."
                            )
                            onRequestSystemFallback?.invoke()
                            return
                        }
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required"
                            SpeechRecognizer.ERROR_NETWORK -> "Network needed for Nepali/Hindi cloud speech"
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech network timeout"
                            SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized; try speaking clearly"
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer busy; tap mic again"
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out"
                            SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                            SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "Speech pack for $targetLocale unavailable; install Google Speech language pack"
                            else -> "Speech recognition error ($error)"
                        }
                        _state.value = _state.value.copy(
                            isListening = false,
                            rmsDb = 0f,
                            needsSystemVoiceFallback = false,
                            errorMessage = msg
                        )
                    }

                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                        val spoken = selectBestMultilingualTranscript(matches, isAutoMode)
                        _state.value = _state.value.copy(
                            isListening = false,
                            partialText = "",
                            finalText = spoken,
                            rmsDb = 0f,
                            detectedLocaleLabel = detectScriptLabel(spoken) ?: _state.value.detectedLocaleLabel
                        )
                        if (spoken.isNotEmpty()) {
                            val command = parseVoiceCommand(spoken)
                            if (command != null) {
                                onVoiceCommand(command)
                            } else {
                                onTranscriptReady(applyBasicPunctuation(spoken))
                            }
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                        val partial = selectBestMultilingualTranscript(matches, isAutoMode)
                        if (partial.isNotEmpty()) {
                            _state.value = _state.value.copy(
                                partialText = partial,
                                detectedLocaleLabel = detectScriptLabel(partial) ?: _state.value.detectedLocaleLabel
                            )
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })

                val intent = buildRecognizerIntent(
                    targetLocale = targetLocale,
                    isAutoMode = isAutoMode
                )
                recognizer.startListening(intent)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isListening = false,
                    errorMessage = e.localizedMessage ?: "Failed to start voice recognition."
                )
            }
        }
    }

    private fun buildRecognizerIntent(
        targetLocale: String,
        isAutoMode: Boolean
    ): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, targetLocale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, targetLocale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            // Keep false in Auto mode so Nepali, Hindi, and English utterances all surface cleanly
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, !isAutoMode)
            putStringArrayListExtra(
                RecognizerIntent.EXTRA_SUPPORTED_LANGUAGES,
                arrayListOf("ne-NP", "hi-IN", "en-US", "en-IN")
            )
            if (isAutoMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val multiLocales = arrayListOf("ne-NP", "hi-IN", "en-US", "en-IN")
                putExtra(RecognizerIntent.EXTRA_ENABLE_LANGUAGE_DETECTION, true)
                putStringArrayListExtra(RecognizerIntent.EXTRA_LANGUAGE_DETECTION_ALLOWED_LANGUAGES, multiLocales)
                putExtra(
                    RecognizerIntent.EXTRA_ENABLE_LANGUAGE_SWITCH,
                    RecognizerIntent.LANGUAGE_SWITCH_QUICK_RESPONSE
                )
                putStringArrayListExtra(RecognizerIntent.EXTRA_LANGUAGE_SWITCH_ALLOWED_LANGUAGES, multiLocales)
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
            _state.value = _state.value.copy(isListening = false, rmsDb = 0f)
        }
    }

    fun destroy() {
        mainHandler.post {
            runCatching { speechRecognizer?.destroy() }
            speechRecognizer = null
        }
    }

    companion object {
        private val DEVANAGARI_RANGE_REGEX = Regex("[\\u0900-\\u097F]")

        fun displayLabelForTag(tag: String): String = when (tag.lowercase(Locale.US)) {
            "auto" -> "Auto (NE•HI•EN)"
            "ne-np" -> "नेपाली (ne-NP)"
            "hi-in" -> "हिन्दी (hi-IN)"
            "en-in" -> "English (IN)"
            "en-us" -> "English (US)"
            else -> tag
        }

        fun detectScriptLabel(text: String): String? {
            if (text.isBlank()) return null
            val hasDevanagari = DEVANAGARI_RANGE_REGEX.containsMatchIn(text)
            val hasLatin = text.any { it in 'A'..'Z' || it in 'a'..'z' }
            return when {
                hasDevanagari && hasLatin -> "Mixed (NE/HI + EN)"
                hasDevanagari -> "Devanagari (NE / HI)"
                hasLatin -> "English"
                else -> null
            }
        }

        fun selectBestMultilingualTranscript(matches: List<String>, isAutoMode: Boolean): String {
            val cleaned = matches.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleaned.isEmpty()) return ""
            if (!isAutoMode) return cleaned.first()
            return cleaned.first()
        }

        fun parseVoiceCommand(spoken: String): VoiceCommand? {
            return when (spoken.trim().lowercase(Locale.US)) {
                "delete last word", "remove last word", "अन्तिम शब्द मेटाऊ", "शब्द मेटाऊ", "आखिरी शब्द हटाओ" ->
                    VoiceCommand.DeleteLastWord
                "delete last sentence", "remove last sentence", "अन्तिम वाक्य मेटाऊ", "वाक्य मेटाऊ" ->
                    VoiceCommand.DeleteLastSentence
                "new paragraph", "next paragraph", "नयाँ अनुच्छेद", "नया पैराग्राफ" ->
                    VoiceCommand.NewParagraph
                "add comma", "comma", "अल्पविराम" ->
                    VoiceCommand.AddComma
                "add full stop", "add period", "full stop", "period", "पूर्णविराम", "पूर्ण विराम" ->
                    VoiceCommand.AddFullStop
                "make this professional", "make professional" ->
                    VoiceCommand.MakeProfessional
                "translate into english", "translate to english" ->
                    VoiceCommand.TranslateToEnglish
                else -> null
            }
        }

        fun fullStopForContext(
            voiceLanguageTag: String,
            activeLanguageCode: String,
            lastTranscript: String = ""
        ): String {
            val tag = voiceLanguageTag.lowercase(Locale.US)
            val active = activeLanguageCode.lowercase(Locale.US)
            val useDanda = when {
                tag.startsWith("ne") || tag.startsWith("hi") -> true
                tag == VoiceUiState.AUTO_LANGUAGE_TAG -> {
                    DEVANAGARI_RANGE_REGEX.containsMatchIn(lastTranscript) ||
                        active.startsWith("ne") || active.startsWith("hi")
                }
                else -> false
            }
            return if (useDanda) "। " else ". "
        }

        fun applyBasicPunctuation(text: String): String {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return ""
            val firstChar = trimmed.first()
            // Preserve Devanagari/non-ASCII exactly as spoken; capitalize initial ASCII letter cleanly
            return if (firstChar in 'a'..'z') {
                firstChar.uppercaseChar() + trimmed.substring(1)
            } else {
                trimmed
            }
        }
    }
}
