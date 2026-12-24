package com.mindsparq.keyboard.ime

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import com.mindsparq.keyboard.R
import com.mindsparq.keyboard.core.data.AppStrings
import com.mindsparq.keyboard.core.data.BackgroundPresetId
import com.mindsparq.keyboard.core.data.FancyFontStyle
import com.mindsparq.keyboard.core.data.InputLanguageMode
import com.mindsparq.keyboard.core.data.KeyboardAlignment
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.data.LocalAppStrings
import com.mindsparq.keyboard.core.data.OneHandedMode
import com.mindsparq.keyboard.core.data.ToolbarActionId
import com.mindsparq.keyboard.core.di.AppContainer
import com.mindsparq.keyboard.engine.nepali.FancyFontEngine
import com.mindsparq.keyboard.engine.nepali.NepaliUnicodeUtils
import com.mindsparq.keyboard.engine.nepali.RomanNepaliTransliterator
import com.mindsparq.keyboard.engine.nepali.SentencePredictionEngine
import com.mindsparq.keyboard.engine.nepali.WordRelations
import com.mindsparq.keyboard.engine.nepali.WordSuggestion
import com.mindsparq.keyboard.engine.voice.VoiceInputController
import com.mindsparq.keyboard.engine.voice.VoiceUiState
import com.mindsparq.keyboard.ui.theme.KeyboardPalette
import com.mindsparq.keyboard.ui.theme.fontFamilyForChoice
import com.mindsparq.keyboard.ui.theme.resolveKeyboardPalette
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class KeyboardPanel {
    NONE,
    AI_WRITING,
    EMOJI,
    FANCY_FONTS,
    CLIPBOARD,
    EDITING,
    QUICK_TUNE,
    VOICE,
    HANDWRITING,
    TRANSLATE,
    DICTIONARY,
    LANGUAGE_PICKER
}

object QuickMathEvaluator {
    private val exprRegex = Regex("(\\d+(?:\\.\\d+)?)\\s*([+\\-*/×÷])\\s*(\\d+(?:\\.\\d+)?)\\s*=\\s*$")

    fun tryEvaluate(textBeforeCursor: String): String? {
        val m = exprRegex.find(textBeforeCursor) ?: return null
        val a = m.groupValues[1].toDoubleOrNull() ?: return null
        val op = m.groupValues[2]
        val b = m.groupValues[3].toDoubleOrNull() ?: return null
        val res = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*", "×" -> a * b
            "/", "÷" -> if (b == 0.0) return null else a / b
            else -> return null
        }
        return if (res % 1.0 == 0.0 && abs(res) < 1e12) {
            res.toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", res).trimEnd('0').trimEnd('.')
        }
    }
}

/**
 * Returns true if every char in [token] belongs to a word-composing sequence:
 * letters, Devanagari/Indic combining marks (matras, halanta, chandrabindu, anusvara),
 * or ZWJ/ZWNJ joiners used in conjuncts.
 */
internal fun isComposingWordToken(token: String): Boolean {
    if (token.isEmpty()) return false
    return token.all { ch ->
        if (ch.isLetter()) return@all true
        if (ch == '\u200C' || ch == '\u200D') return@all true
        val type = Character.getType(ch)
        type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.COMBINING_SPACING_MARK.toInt() ||
            type == Character.ENCLOSING_MARK.toInt()
    }
}

private const val FLOATING_MIN_X_DP = -120f
private const val FLOATING_MAX_X_DP = 120f
private const val FLOATING_MIN_Y_DP = -220f
private const val FLOATING_MAX_Y_DP = 0f

@Composable
fun MindSparQKeyboardSurface(
    container: AppContainer,
    config: KeyboardConfigState,
    bridge: KeyboardActionBridge,
    fieldContext: InputFieldContext = InputFieldContext.DEFAULT,
    isSensitiveField: Boolean = false,
    isPasswordField: Boolean = false,
    isInSystemIme: Boolean = false,
    inputSessionKey: Int = 0,
    applySystemNavBarPadding: Boolean = true,
    voiceController: VoiceInputController? = null,
    voiceState: VoiceUiState = VoiceUiState(),
    onOpenSettingsApp: (route: String) -> Unit = {},
    onSwitchSystemIme: () -> Unit = {},
    onKeyFeedback: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val hapticFallback = LocalHapticFeedback.current
    val strings = LocalAppStrings.current
    val systemDark = isSystemInDarkTheme()
    val palette = remember(config, systemDark) { resolveKeyboardPalette(config, systemDark) }
    val keyFontFamily = remember(config.fontChoice) { fontFamilyForChoice(config.fontChoice) }

    var layer by remember { mutableStateOf(KeyboardLayer.ALPHA) }
    var shiftState by remember { mutableStateOf(ShiftState.OFF) }
    var composingBuffer by remember { mutableStateOf("") }
    var activePanel by remember { mutableStateOf(KeyboardPanel.NONE) }
    var suggestions by remember { mutableStateOf<List<WordSuggestion>>(emptyList()) }
    var glideAlternatives by remember { mutableStateOf<List<WordSuggestion>>(emptyList()) }
    var lastGlideCommittedWord by remember { mutableStateOf<String?>(null) }
    var emojiCombos by remember { mutableStateOf<List<String>>(emptyList()) }
    var mathResult by remember { mutableStateOf<String?>(null) }
    var sentencePredictions by remember { mutableStateOf<List<String>>(emptyList()) }
    var aiSentencePredictions by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoadingAiPredict by remember { mutableStateOf(false) }
    var wordRelations by remember { mutableStateOf<WordRelations?>(null) }
    var activeLongPressKey by remember { mutableStateOf<KeySpec?>(null) }
    var hasUserAiKey by remember {
        mutableStateOf(
            container.aiGateway.hasGeminiByokKey() || container.aiGateway.hasOpenRouterKey()
        )
    }
    LaunchedEffect(config.preferredAiProvider, config.aiCloudConsentGranted) {
        hasUserAiKey = container.aiGateway.hasAnyUserApiKey()
    }

    var dragOffsetX by remember(config.floatingOffsetXDp) { mutableFloatStateOf(config.floatingOffsetXDp) }
    var dragOffsetY by remember(config.floatingOffsetYDp) { mutableFloatStateOf(config.floatingOffsetYDp) }

    fun triggerFeedback(isSpecial: Boolean = false) {
        if (config.keySoundEnabled) {
            container.soundEngine.playKey(
                profile = config.keySoundProfile,
                volume = config.soundVolume,
                isSpecialKey = isSpecial
            )
        }
        if (isInSystemIme) {
            onKeyFeedback()
        } else if (config.vibrationEnabled && config.hapticIntensity > 0.05f) {
            hapticFallback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val surfaceContext = LocalContext.current
    val customBitmap = remember(config.customBgImagePath, config.backgroundPreset) {
        if (config.backgroundPreset == BackgroundPresetId.CUSTOM_PHOTO && config.customBgImagePath.isNotBlank()) {
            runCatching {
                val baseDir = surfaceContext.filesDir.canonicalFile
                val targetFile = java.io.File(config.customBgImagePath).canonicalFile
                val allowedPrefix = baseDir.canonicalPath + java.io.File.separator
                if (targetFile.isFile && targetFile.canonicalPath.startsWith(allowedPrefix)) {
                    BitmapFactory.decodeFile(targetFile.canonicalPath)?.asImageBitmap()
                } else {
                    null
                }
            }.getOrNull()
        } else {
            null
        }
    }

    val keyBounds = remember { mutableMapOf<String, Rect>() }
    val swipeVisited = remember { mutableStateListOf<String>() }
    val swipeTrailPoints = remember { mutableStateListOf<Offset>() }

    fun clearGlideState() {
        glideAlternatives = emptyList()
        lastGlideCommittedWord = null
    }

    val clips by container.clipboardManager.clipsFlow.collectAsState(initial = emptyList())
    var dismissedRecentClipId by remember { mutableStateOf<Long?>(null) }

    val selectionReset by bridge.selectionResetSignal.collectAsState()

    LaunchedEffect(isSensitiveField) {
        if (isSensitiveField && activePanel in setOf(
                KeyboardPanel.AI_WRITING,
                KeyboardPanel.TRANSLATE,
                KeyboardPanel.VOICE,
                KeyboardPanel.CLIPBOARD
            )
        ) {
            activePanel = KeyboardPanel.NONE
        }
    }

    LaunchedEffect(inputSessionKey, selectionReset) {
        composingBuffer = ""
        activeLongPressKey = null
        swipeVisited.clear()
        swipeTrailPoints.clear()
        clearGlideState()
    }

    LaunchedEffect(
        layer,
        config.activeLanguage,
        config.keyboardWidthPercent,
        config.splitTabletLayout,
        config.keyHeightDp,
        config.keyboardHeightDp,
        config.keySpacingDp,
        config.verticalSpacingDp,
        config.keyWidthScale,
        config.showNumberRow
    ) {
        keyBounds.clear()
    }

    LaunchedEffect(composingBuffer, config.activeLanguage, isSensitiveField, inputSessionKey) {
        if (isSensitiveField || !config.showPredictions) {
            suggestions = emptyList()
            emojiCombos = emptyList()
            mathResult = null
            sentencePredictions = emptyList()
            aiSentencePredictions = emptyList()
            wordRelations = null
        } else {
            if (composingBuffer.isNotEmpty()) {
                kotlinx.coroutines.delay(35L)
            }
            val before = bridge.getTextBeforeCursor(80)
            mathResult = QuickMathEvaluator.tryEvaluate(before)
            val prevWord = if (composingBuffer.isNotEmpty()) {
                val trimmed = before.trimEnd()
                val lastSpace = trimmed.lastIndexOfAny(charArrayOf(' ', '\n', '\t'))
                if (lastSpace > 0) trimmed.substring(0, lastSpace).trimEnd().split(Regex("\\s+")).lastOrNull() else null
            } else {
                before.trimEnd().split(Regex("\\s+")).lastOrNull()
            }
            suggestions = container.dictionaryEngine.getSuggestions(
                currentWord = composingBuffer,
                previousWord = prevWord,
                languageMode = config.activeLanguage,
                mixedNepaliEnglish = config.mixedNepaliEnglish
            )
            // Full-sentence continuation predictions (only after real typed content)
            sentencePredictions = if (composingBuffer.isEmpty() && before.isNotBlank()) {
                SentencePredictionEngine.predictSentenceContinuations(before, config.activeLanguage)
            } else {
                emptyList()
            }
            if (composingBuffer.isNotEmpty()) {
                aiSentencePredictions = emptyList()
            }
            // Bilingual Synonym (≈) & Antonym (≠) lookup for active or just-typed word
            val targetRelationWord = composingBuffer.ifBlank { prevWord.orEmpty() }
            wordRelations = SentencePredictionEngine.lookupWordRelations(targetRelationWord)
            emojiCombos = if (before.isBlank() && composingBuffer.isBlank()) {
                emptyList()
            } else {
                container.emojiRepository.suggestCombosForText(
                    (before + " " + composingBuffer).takeLast(50)
                )
            }
        }
    }

    fun selectLanguage(next: InputLanguageMode) {
        composingBuffer = ""
        clearGlideState()
        bridge.finishComposingText()
        scope.launch {
            container.preferences.update { cur ->
                val syncedAppLang = if (cur.syncUiWithKeyboardLanguage) {
                    mapInputModeToAppLanguage(next, cur.appLanguage)
                } else {
                    cur.appLanguage
                }
                cur.copy(activeLanguage = next, appLanguage = syncedAppLang)
            }
        }
    }

    fun cycleLanguage() {
        val entries = InputLanguageMode.entries
        val next = entries[(entries.indexOf(config.activeLanguage) + 1) % entries.size]
        selectLanguage(next)
    }

    fun commitWordAndReset(word: String, trailingSpace: Boolean, fromGlide: Boolean = false) {
        val normalized = NepaliUnicodeUtils.normalizeNfc(word)
        val shouldLearn = !isSensitiveField && !config.incognitoMode
        val prevWord = if (shouldLearn) {
            val rawBefore = bridge.getTextBeforeCursor(60)
            if (composingBuffer.isNotEmpty()) {
                val trimmed = rawBefore.trimEnd()
                val lastSpace = trimmed.lastIndexOfAny(charArrayOf(' ', '\n', '\t'))
                if (lastSpace > 0) trimmed.substring(0, lastSpace).trimEnd().split(Regex("\\s+")).lastOrNull() else null
            } else {
                rawBefore.trimEnd().split(Regex("\\s+")).lastOrNull()
            }
        } else {
            null
        }
        val styled = if (config.activeLanguage == InputLanguageMode.ENGLISH &&
            config.fancyFontStyle != FancyFontStyle.NORMAL
        ) {
            FancyFontEngine.stylize(normalized, config.fancyFontStyle)
        } else {
            normalized
        }
        bridge.commitText(if (trailingSpace) "$styled " else styled)
        if (shouldLearn) {
            if (!prevWord.isNullOrBlank() && !prevWord.equals(normalized, ignoreCase = true)) {
                container.dictionaryEngine.learnBigram(
                    previousWord = prevWord,
                    currentWord = normalized,
                    language = config.activeLanguage,
                    isSensitiveField = false
                )
            }
            scope.launch {
                container.dictionaryEngine.learnWord(normalized, config.activeLanguage, isSensitiveField = false)
            }
        }
        composingBuffer = ""
        if (!fromGlide) {
            clearGlideState()
        }
        if (shiftState == ShiftState.ON) shiftState = ShiftState.OFF
    }

    fun persistFloatingOffsets(xDp: Float, yDp: Float) {
        val clampedX = xDp.coerceIn(FLOATING_MIN_X_DP, FLOATING_MAX_X_DP)
        val clampedY = yDp.coerceIn(FLOATING_MIN_Y_DP, FLOATING_MAX_Y_DP)
        scope.launch {
            container.preferences.update { cur ->
                cur.copy(floatingOffsetXDp = clampedX, floatingOffsetYDp = clampedY)
            }
        }
    }

    fun handleKeyTap(spec: KeySpec) {
        clearGlideState()
        when (spec.type) {
            KeyType.SPACER -> Unit
            KeyType.SHIFT -> {
                shiftState = when (shiftState) {
                    ShiftState.OFF -> ShiftState.ON
                    ShiftState.ON -> ShiftState.CAPS_LOCK
                    ShiftState.CAPS_LOCK -> ShiftState.OFF
                }
            }
            KeyType.BACKSPACE -> {
                if (composingBuffer.isNotEmpty()) {
                    composingBuffer = NepaliUnicodeUtils.deleteLastGraphemeCluster(composingBuffer)
                    if (composingBuffer.isEmpty()) {
                        bridge.commitText("")
                    } else if (config.activeLanguage == InputLanguageMode.ROMANIZED_NEPALI) {
                        val preview = RomanNepaliTransliterator
                            .transliterateCandidates(composingBuffer, config.mixedNepaliEnglish)
                            .firstOrNull()?.text ?: composingBuffer
                        bridge.setComposingText(preview)
                    } else {
                        val preview = if (config.activeLanguage == InputLanguageMode.ENGLISH) {
                            FancyFontEngine.stylize(composingBuffer, config.fancyFontStyle)
                        } else composingBuffer
                        bridge.setComposingText(preview)
                    }
                } else {
                    bridge.deleteLastGrapheme()
                }
            }
            KeyType.MODE_SYMBOLS -> {
                composingBuffer = ""
                bridge.finishComposingText()
                layer = if (layer == KeyboardLayer.SYMBOLS_1) KeyboardLayer.SYMBOLS_2 else KeyboardLayer.SYMBOLS_1
            }
            KeyType.MODE_ALPHA -> {
                layer = KeyboardLayer.ALPHA
            }
            KeyType.EMOJI_KEY -> {
                activePanel = if (activePanel == KeyboardPanel.EMOJI) KeyboardPanel.NONE else KeyboardPanel.EMOJI
            }
            KeyType.LANGUAGE_SWITCH -> cycleLanguage()
            KeyType.SPACE -> {
                scope.launch {
                    val before = bridge.getTextBeforeCursor(40)
                    val lastToken = before.split(Regex("\\s+")).lastOrNull().orEmpty()
                    if (lastToken.startsWith("/") && lastToken.length >= 2) {
                        val expanded = container.clipboardManager.expandSnippetIfMatched(lastToken)
                        if (expanded != null) {
                            repeat(lastToken.length) { bridge.deleteLastGrapheme() }
                            bridge.commitText("$expanded ")
                            composingBuffer = ""
                            return@launch
                        }
                    }

                    if (composingBuffer.isNotEmpty()) {
                        val replacement = when {
                            config.activeLanguage == InputLanguageMode.ROMANIZED_NEPALI -> {
                                RomanNepaliTransliterator
                                    .transliterateCandidates(composingBuffer, config.mixedNepaliEnglish)
                                    .firstOrNull()?.text ?: composingBuffer
                            }
                            config.autoCorrection && !isSensitiveField && config.fancyFontStyle == FancyFontStyle.NORMAL -> {
                                suggestions.firstOrNull { it.isAutocorrect }?.word ?: composingBuffer
                            }
                            else -> composingBuffer
                        }
                        commitWordAndReset(replacement, trailingSpace = true)
                    } else {
                        if (config.autoPunctuation && before.endsWith(" ") && before.length >= 2 && before[before.length - 2].isLetterOrDigit()) {
                            bridge.deleteLastGrapheme()
                            val punc = if (config.activeLanguage == InputLanguageMode.DEVANAGARI_UNICODE ||
                                config.activeLanguage == InputLanguageMode.TRADITIONAL_NEPALI ||
                                config.activeLanguage == InputLanguageMode.HINDI
                            ) "। " else ". "
                            bridge.commitText(punc)
                        } else {
                            bridge.commitText(" ")
                        }
                        if (config.autoCapitalization && (before.isEmpty() || before.endsWith(". ") || before.endsWith("। ") || before.endsWith("\n"))) {
                            shiftState = ShiftState.ON
                        }
                    }
                }
            }
            KeyType.ENTER -> {
                if (composingBuffer.isNotEmpty()) {
                    val word = if (config.activeLanguage == InputLanguageMode.ROMANIZED_NEPALI) {
                        RomanNepaliTransliterator.transliterateCandidates(composingBuffer, config.mixedNepaliEnglish)
                            .firstOrNull()?.text ?: composingBuffer
                    } else composingBuffer
                    commitWordAndReset(word, trailingSpace = false)
                }
                bridge.sendEnter(fieldContext.enterAction)
                if (config.autoCapitalization && config.activeLanguage == InputLanguageMode.ENGLISH) {
                    shiftState = ShiftState.ON
                }
            }
            KeyType.COMMA, KeyType.PERIOD -> {
                if (composingBuffer.isNotEmpty()) {
                    val word = if (config.activeLanguage == InputLanguageMode.ROMANIZED_NEPALI) {
                        RomanNepaliTransliterator.transliterateCandidates(composingBuffer, config.mixedNepaliEnglish)
                            .firstOrNull()?.text ?: composingBuffer
                    } else composingBuffer
                    commitWordAndReset(word, trailingSpace = false)
                }
                val ch = if (shiftState != ShiftState.OFF) spec.shiftOutput else spec.output
                bridge.commitText(ch)
                if (spec.type == KeyType.PERIOD && config.autoCapitalization) {
                    shiftState = ShiftState.ON
                }
            }
            KeyType.CHAR -> {
                val rawOut = if (shiftState != ShiftState.OFF) spec.shiftOutput else spec.output
                val insertingMidWord = composingBuffer.isEmpty() &&
                    bridge.getTextAfterCursor(1).firstOrNull()?.isLetterOrDigit() == true
                if (layer == KeyboardLayer.ALPHA && isComposingWordToken(rawOut) && !insertingMidWord) {
                    composingBuffer += rawOut
                    if (config.activeLanguage == InputLanguageMode.ROMANIZED_NEPALI) {
                        val preview = RomanNepaliTransliterator
                            .transliterateCandidates(composingBuffer, config.mixedNepaliEnglish)
                            .firstOrNull()?.text ?: composingBuffer
                        bridge.setComposingText(preview)
                    } else if (config.activeLanguage == InputLanguageMode.ENGLISH && config.fancyFontStyle != FancyFontStyle.NORMAL) {
                        bridge.setComposingText(FancyFontEngine.stylize(composingBuffer, config.fancyFontStyle))
                    } else if (!isSensitiveField && config.showPredictions) {
                        bridge.setComposingText(composingBuffer)
                    } else {
                        bridge.commitText(rawOut)
                        composingBuffer = ""
                    }
                    if (shiftState == ShiftState.ON) shiftState = ShiftState.OFF
                } else {
                    if (composingBuffer.isNotEmpty() && !insertingMidWord) {
                        commitWordAndReset(composingBuffer, trailingSpace = false)
                    }
                    val finalChar = if (config.activeLanguage == InputLanguageMode.ENGLISH &&
                        config.fancyFontStyle != FancyFontStyle.NORMAL
                    ) {
                        FancyFontEngine.stylize(rawOut, config.fancyFontStyle)
                    } else rawOut
                    bridge.commitText(finalChar)
                    if (shiftState == ShiftState.ON) shiftState = ShiftState.OFF
                }
            }
        }
    }

    val containerAlignment = when {
        config.floatingModeEnabled -> Alignment.BottomCenter
        config.oneHandedMode == OneHandedMode.LEFT -> Alignment.BottomStart
        config.oneHandedMode == OneHandedMode.RIGHT -> Alignment.BottomEnd
        config.alignment == KeyboardAlignment.LEFT -> Alignment.BottomStart
        config.alignment == KeyboardAlignment.RIGHT -> Alignment.BottomEnd
        else -> Alignment.BottomCenter
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (applySystemNavBarPadding) Modifier.navigationBarsPadding() else Modifier)
            .background(Color.Transparent),
        contentAlignment = containerAlignment
    ) {
        val effectiveContext = if (config.smartContextLayoutsEnabled) {
            fieldContext
        } else {
            fieldContext.copy(kind = InputContextKind.NORMAL, quickContextChips = emptyList())
        }
        val showNumberStrip = config.showNumberRow &&
            layer == KeyboardLayer.ALPHA &&
            !effectiveContext.usesNumericKeypad
        val numberRowPreview = if (showNumberStrip) {
            KeyboardLayouts.numberRow(
                nepaliDigits = config.useNepaliNumeralsInDevanagari &&
                    (config.activeLanguage == InputLanguageMode.DEVANAGARI_UNICODE ||
                        config.activeLanguage == InputLanguageMode.TRADITIONAL_NEPALI ||
                        config.activeLanguage == InputLanguageMode.HINDI)
            )
        } else null
        val rowsPreview = remember(
            layer,
            config.activeLanguage,
            config.useNepaliNumeralsInDevanagari,
            config.splitTabletLayout,
            effectiveContext,
            strings.spaceLabel
        ) {
            KeyboardLayouts.getRowsForContext(
                language = config.activeLanguage,
                layer = layer,
                fieldContext = effectiveContext,
                useNepaliDigits = config.useNepaliNumeralsInDevanagari,
                splitTablet = config.splitTabletLayout,
                spaceLabel = strings.spaceLabel
            )
        }
        val activeRows = if (numberRowPreview != null) listOf(numberRowPreview) + rowsPreview else rowsPreview
        val showTraditionalQuickBar = config.activeLanguage == InputLanguageMode.TRADITIONAL_NEPALI &&
            layer == KeyboardLayer.ALPHA &&
            activePanel == KeyboardPanel.NONE &&
            !effectiveContext.usesNumericKeypad
        val geometry = remember(config, activeRows.size, maxWidth, showTraditionalQuickBar) {
            KeyboardGeometryEngine.resolve(
                config = config,
                rowCount = activeRows.size,
                availableWindowWidthDp = maxWidth.value,
                extraQuickStripDp = if (showTraditionalQuickBar) 30f else 0f
            )
        }
        val boardShape = if (config.floatingModeEnabled) {
            RoundedCornerShape(config.keyboardRadiusDp.coerceAtLeast(16f).dp)
        } else {
            RoundedCornerShape(topStart = config.keyboardRadiusDp.dp, topEnd = config.keyboardRadiusDp.dp)
        }
        val floatingMaxX = ((maxWidth.value - geometry.boardWidthDp) * 0.5f).coerceAtLeast(0f)
            .coerceAtMost(FLOATING_MAX_X_DP)

        Surface(
            modifier = Modifier
                .then(
                    if (config.floatingModeEnabled) {
                        Modifier.offset {
                            IntOffset(
                                x = with(density) { dragOffsetX.coerceIn(-floatingMaxX, floatingMaxX).dp.roundToPx() },
                                y = with(density) { dragOffsetY.coerceIn(FLOATING_MIN_Y_DP, FLOATING_MAX_Y_DP).dp.roundToPx() }
                            )
                        }
                    } else Modifier
                )
                .width(geometry.boardWidthDp.dp)
                .padding(
                    start = config.horizontalMarginDp.dp,
                    end = config.horizontalMarginDp.dp,
                    bottom = if (config.floatingModeEnabled) 10.dp else 0.dp
                )
                .then(if (config.floatingModeEnabled) Modifier.shadow(10.dp, boardShape) else Modifier)
                .clip(boardShape)
                .then(
                    if (config.floatingModeEnabled) {
                        Modifier.border(1.dp, palette.accent.copy(alpha = 0.28f), boardShape)
                    } else Modifier
                )
                .testTag("mindsparq_keyboard_surface"),
            color = palette.boardBackground,
            shape = boardShape
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Wallpaper / Custom Gallery Photo Backdrop Layer
                if (config.backgroundPreset != BackgroundPresetId.NONE) {
                    when (config.backgroundPreset) {
                        BackgroundPresetId.CUSTOM_PHOTO -> {
                            if (customBitmap != null) {
                                Image(
                                    bitmap = customBitmap,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                        }
                        BackgroundPresetId.HIMALAYA_AURORA -> Image(
                            painter = painterResource(id = R.drawable.img_bg_himalaya_aurora),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        BackgroundPresetId.CYBER_NEON -> Image(
                            painter = painterResource(id = R.drawable.img_bg_cyber_neon),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        BackgroundPresetId.WARM_SILK -> Image(
                            painter = painterResource(id = R.drawable.img_bg_warm_silk),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        BackgroundPresetId.GRADIENT_OCEAN -> Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF062E3A), Color(0xFF0B5263), Color(0xFF1A2A6C))
                                    )
                                )
                        )
                        BackgroundPresetId.GRADIENT_SUNSET -> Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF2B1055), Color(0xFF833AB4), Color(0xFFFD1D1D))
                                    )
                                )
                        )
                        BackgroundPresetId.NONE -> Unit
                    }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color.Black.copy(alpha = config.backgroundDimAlpha.coerceIn(0f, 0.75f)))
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                ) {
                    // 0. Draggable Floating Handle Bar (only shown in Floating Mode)
                    if (config.floatingModeEnabled) {
                        FloatingKeyboardDragBar(
                            palette = palette,
                            strings = strings,
                            onDragDeltaPx = { dxPx, dyPx ->
                                val dxDp = dxPx / density.density
                                val dyDp = dyPx / density.density
                                val maxXBound = floatingMaxX.coerceAtLeast(FLOATING_MAX_X_DP)
                                dragOffsetX = (dragOffsetX + dxDp).coerceIn(-maxXBound, maxXBound)
                                dragOffsetY = (dragOffsetY + dyDp).coerceIn(FLOATING_MIN_Y_DP, FLOATING_MAX_Y_DP)
                            },
                            onDragEnd = {
                                persistFloatingOffsets(dragOffsetX, dragOffsetY)
                            },
                            onDoubleTapReset = {
                                triggerFeedback(isSpecial = true)
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                                persistFloatingOffsets(0f, 0f)
                            },
                            onDock = {
                                triggerFeedback(isSpecial = true)
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                                scope.launch {
                                    container.preferences.update { cur ->
                                        cur.copy(
                                            floatingModeEnabled = false,
                                            floatingOffsetXDp = 0f,
                                            floatingOffsetYDp = 0f
                                        )
                                    }
                                }
                            }
                        )
                    }

                    // 1. Smart Toolbar with pinned Settings & Incognito
                    SmartToolbarRow(
                        config = config,
                        palette = palette,
                        strings = strings,
                        activePanel = activePanel,
                        isSensitiveField = isSensitiveField,
                        canUndo = bridge.canUndo(),
                        onAction = { action ->
                            triggerFeedback(isSpecial = true)
                            when (action) {
                                ToolbarActionId.AI_ASSISTANT, ToolbarActionId.WRITING_TOOLS -> activePanel =
                                    if (activePanel == KeyboardPanel.AI_WRITING) KeyboardPanel.NONE else KeyboardPanel.AI_WRITING
                                ToolbarActionId.VOICE -> activePanel =
                                    if (activePanel == KeyboardPanel.VOICE) KeyboardPanel.NONE else KeyboardPanel.VOICE
                                ToolbarActionId.HANDWRITING -> activePanel =
                                    if (activePanel == KeyboardPanel.HANDWRITING) KeyboardPanel.NONE else KeyboardPanel.HANDWRITING
                                ToolbarActionId.EMOJI -> activePanel =
                                    if (activePanel == KeyboardPanel.EMOJI) KeyboardPanel.NONE else KeyboardPanel.EMOJI
                                ToolbarActionId.FANCY_FONTS -> activePanel =
                                    if (activePanel == KeyboardPanel.FANCY_FONTS) KeyboardPanel.NONE else KeyboardPanel.FANCY_FONTS
                                ToolbarActionId.CLIPBOARD -> activePanel =
                                    if (activePanel == KeyboardPanel.CLIPBOARD) KeyboardPanel.NONE else KeyboardPanel.CLIPBOARD
                                ToolbarActionId.EDITING -> activePanel =
                                    if (activePanel == KeyboardPanel.EDITING) KeyboardPanel.NONE else KeyboardPanel.EDITING
                                ToolbarActionId.QUICK_TUNE -> activePanel =
                                    if (activePanel == KeyboardPanel.QUICK_TUNE) KeyboardPanel.NONE else KeyboardPanel.QUICK_TUNE
                                ToolbarActionId.TRANSLATE -> activePanel =
                                    if (activePanel == KeyboardPanel.TRANSLATE) KeyboardPanel.NONE else KeyboardPanel.TRANSLATE
                                ToolbarActionId.DICTIONARY -> activePanel =
                                    if (activePanel == KeyboardPanel.DICTIONARY) KeyboardPanel.NONE else KeyboardPanel.DICTIONARY
                                ToolbarActionId.SETTINGS -> onOpenSettingsApp("customize_hub")
                            }
                        },
                        onToggleIncognito = {
                            triggerFeedback(isSpecial = true)
                            scope.launch {
                                container.preferences.update { it.copy(incognitoMode = !it.incognitoMode) }
                            }
                        },
                        onUndo = {
                            triggerFeedback(isSpecial = true)
                            clearGlideState()
                            bridge.undo()
                        },
                        onOpenSettings = {
                            triggerFeedback(isSpecial = true)
                            onOpenSettingsApp("customize_hub")
                        }
                    )

                    // 2. Prediction / Glide Alternatives / 1-Tap Smart Paste / Context Chips / Quick Math / Privacy Strip
                    val displaySuggestions = if (glideAlternatives.isNotEmpty()) glideAlternatives else suggestions
                    val recentClipToSuggest = remember(
                        clips,
                        isSensitiveField,
                        isPasswordField,
                        config.incognitoMode,
                        config.clipboardAutoCapture,
                        composingBuffer,
                        dismissedRecentClipId
                    ) {
                        if (isSensitiveField || isPasswordField || config.incognitoMode ||
                            !config.clipboardAutoCapture || composingBuffer.isNotEmpty()
                        ) {
                            null
                        } else {
                            val nowMs = System.currentTimeMillis()
                            clips.firstOrNull { clip ->
                                clip.id != dismissedRecentClipId &&
                                    (nowMs - clip.createdAt) in 0L..120_000L
                            }
                        }
                    }
                    val combinedSentencePredictions = (aiSentencePredictions + sentencePredictions).distinct().take(2)
                    val canRunAiPredict = hasUserAiKey &&
                        config.aiCloudConsentGranted &&
                        !isSensitiveField &&
                        !isPasswordField &&
                        !config.incognitoMode &&
                        composingBuffer.isEmpty() &&
                        bridge.getTextBeforeCursor(80).trim().length >= 4
                    PredictionStrip(
                        palette = palette,
                        strings = strings,
                        isPasswordField = isPasswordField,
                        isSensitiveField = isSensitiveField,
                        incognitoMode = config.incognitoMode,
                        suggestions = displaySuggestions,
                        emojiCombos = emojiCombos,
                        contextChips = effectiveContext.quickContextChips,
                        mathResult = mathResult,
                        activeLanguage = config.activeLanguage,
                        fancyFontStyle = config.fancyFontStyle,
                        recentClipText = recentClipToSuggest?.text,
                        sentencePredictions = combinedSentencePredictions,
                        wordRelations = wordRelations,
                        canRunAiPredict = canRunAiPredict,
                        isLoadingAiPredict = isLoadingAiPredict,
                        onRequestAiPredict = {
                            val ctx = bridge.getTextBeforeCursor(160).trim()
                            if (ctx.isBlank() || isLoadingAiPredict) return@PredictionStrip
                            scope.launch {
                                isLoadingAiPredict = true
                                val prompt = SentencePredictionEngine.buildAiSentencePredictionPrompt(ctx, config.activeLanguage)
                                container.aiGateway.streamPrompt(
                                    prompt = prompt,
                                    providerId = config.preferredAiProvider,
                                    preferredGeminiModel = config.preferredGeminiModel,
                                    geminiByokModel = config.geminiByokModel,
                                    openRouterModel = config.openRouterModel,
                                    taskType = "SENTENCE_PREDICT"
                                ).collect { ev ->
                                    when (ev) {
                                        is com.mindsparq.keyboard.engine.ai.AiStreamEvent.Completed -> {
                                            aiSentencePredictions = SentencePredictionEngine.parseAiSentencePredictions(ev.fullText)
                                            isLoadingAiPredict = false
                                        }
                                        is com.mindsparq.keyboard.engine.ai.AiStreamEvent.Error -> {
                                            isLoadingAiPredict = false
                                        }
                                        is com.mindsparq.keyboard.engine.ai.AiStreamEvent.Chunk -> Unit
                                    }
                                }
                                isLoadingAiPredict = false
                            }
                        },
                        onSelectSentencePrediction = { phrase ->
                            triggerFeedback(isSpecial = false)
                            clearGlideState()
                            val before = bridge.getTextBeforeCursor(12)
                            val prefixSpace = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
                            bridge.commitText("$prefixSpace$phrase ")
                            aiSentencePredictions = emptyList()
                            sentencePredictions = emptyList()
                        },
                        onReplaceWithRelatedWord = { replacement ->
                            triggerFeedback(isSpecial = false)
                            clearGlideState()
                            if (composingBuffer.isNotEmpty()) {
                                commitWordAndReset(replacement, trailingSpace = true)
                            } else {
                                bridge.deleteLastWord()
                                bridge.commitText("$replacement ")
                            }
                            wordRelations = SentencePredictionEngine.lookupWordRelations(replacement)
                        },
                        onPasteRecentClip = {
                            val clip = recentClipToSuggest ?: return@PredictionStrip
                            triggerFeedback(isSpecial = false)
                            clearGlideState()
                            bridge.commitText(clip.text)
                            dismissedRecentClipId = clip.id
                        },
                        onDismissRecentClip = {
                            val clip = recentClipToSuggest ?: return@PredictionStrip
                            dismissedRecentClipId = clip.id
                        },
                        onOpenLanguagePicker = {
                            triggerFeedback(isSpecial = true)
                            activePanel = if (activePanel == KeyboardPanel.LANGUAGE_PICKER) KeyboardPanel.NONE else KeyboardPanel.LANGUAGE_PICKER
                        },
                        onOpenFancyFonts = {
                            triggerFeedback(isSpecial = true)
                            activePanel = if (activePanel == KeyboardPanel.FANCY_FONTS) KeyboardPanel.NONE else KeyboardPanel.FANCY_FONTS
                        },
                        onSelectContextChip = { token ->
                            triggerFeedback(isSpecial = false)
                            clearGlideState()
                            if (composingBuffer.isNotEmpty()) {
                                commitWordAndReset(composingBuffer, trailingSpace = false)
                            }
                            bridge.commitText(token)
                        },
                        onSelectMath = { ans ->
                            triggerFeedback(isSpecial = false)
                            clearGlideState()
                            bridge.commitText("$ans ")
                        },
                        onSelectSuggestion = { sug ->
                            triggerFeedback(isSpecial = false)
                            val prevGlide = lastGlideCommittedWord
                            if (prevGlide != null && glideAlternatives.any { it.word == sug.word }) {
                                val charsToDelete = NepaliUnicodeUtils.deleteLengthWithSpace(prevGlide)
                                repeat(charsToDelete) { bridge.deleteLastGrapheme() }
                                clearGlideState()
                                commitWordAndReset(sug.word, trailingSpace = true)
                            } else {
                                clearGlideState()
                                commitWordAndReset(sug.word, trailingSpace = true)
                            }
                        },
                        onSelectEmojiCombo = { combo ->
                            triggerFeedback(isSpecial = false)
                            clearGlideState()
                            bridge.commitText("$combo ")
                        }
                    )

                    // 3. Expandable Inline Panels
                    AnimatedVisibility(visible = activePanel != KeyboardPanel.NONE) {
                        InlineKeyboardPanel(
                            panel = activePanel,
                            container = container,
                            config = config,
                            palette = palette,
                            strings = strings,
                            bridge = bridge,
                            isSensitiveField = isSensitiveField,
                            isInSystemIme = isInSystemIme,
                            voiceController = voiceController,
                            voiceState = voiceState,
                            onSelectLanguage = { mode ->
                                selectLanguage(mode)
                                activePanel = KeyboardPanel.NONE
                            },
                            onSwitchSystemIme = onSwitchSystemIme,
                            onClose = { activePanel = KeyboardPanel.NONE },
                            onSwitchPanel = { next -> activePanel = next },
                            onOpenSettingsApp = onOpenSettingsApp,
                            onGrantAiConsent = {
                                scope.launch {
                                    container.preferences.update { it.copy(aiCloudConsentGranted = true) }
                                }
                            }
                        )
                    }

                    // 4. Core Key Grid with Dictionary-Backed Glide Typing + Smooth Trail Overlay
                    if (activePanel == KeyboardPanel.NONE) {
                        if (showTraditionalQuickBar) {
                            TraditionalNepaliQuickBar(
                                isShifted = shiftState != ShiftState.OFF,
                                accentColor = palette.accent,
                                keyBgColor = palette.keyBackground,
                                keyTextColor = palette.keyText,
                                subTextColor = palette.keySubText,
                                onToggleShift = {
                                    triggerFeedback(isSpecial = true)
                                    shiftState = when (shiftState) {
                                        ShiftState.OFF -> ShiftState.ON
                                        ShiftState.ON -> ShiftState.CAPS_LOCK
                                        ShiftState.CAPS_LOCK -> ShiftState.OFF
                                    }
                                },
                                onInsertGlyph = { glyph ->
                                    triggerFeedback(isSpecial = false)
                                    clearGlideState()
                                    bridge.commitText(glyph)
                                    if (shiftState == ShiftState.ON) shiftState = ShiftState.OFF
                                }
                            )
                        }

                        var gridCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
                        val hSpacing = geometry.horizontalSpacingDp.dp
                        val vSpacing = geometry.verticalSpacingDp.dp

                        Box(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = (hSpacing.value + geometry.rowSideInsetDp).dp,
                                        vertical = 4.dp
                                    )
                                    .onGloballyPositioned { gridCoordinates = it }
                                    .then(
                                        if (config.swipeTypingEnabled &&
                                            layer == KeyboardLayer.ALPHA &&
                                            !isSensitiveField &&
                                            !effectiveContext.usesNumericKeypad
                                        ) {
                                            Modifier.pointerInput(
                                                config.activeLanguage,
                                                config.mixedNepaliEnglish,
                                                layer,
                                                config.showNumberRow,
                                                config.keyboardWidthPercent,
                                                config.keyWidthScale
                                            ) {
                                                detectDragGestures(
                                                    onDragStart = { startOffset ->
                                                        swipeVisited.clear()
                                                        swipeTrailPoints.clear()
                                                        swipeTrailPoints.add(startOffset)
                                                        val startHit = keyBounds.entries.firstOrNull { it.value.contains(startOffset) }?.key
                                                        if (startHit != null && startHit.length == 1 && Character.isLetter(startHit[0].code)) {
                                                            swipeVisited.add(startHit)
                                                        }
                                                    },
                                                    onDrag = { change, _ ->
                                                        val pos = change.position
                                                        swipeTrailPoints.add(pos)
                                                        if (swipeTrailPoints.size > 48) {
                                                            swipeTrailPoints.removeAt(0)
                                                        }
                                                        val hit = keyBounds.entries.firstOrNull { it.value.contains(pos) }?.key
                                                        if (hit != null && hit.length == 1 && Character.isLetter(hit[0].code) && swipeVisited.lastOrNull() != hit) {
                                                            swipeVisited.add(hit)
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        val visitedSnapshot = swipeVisited.toList()
                                                        swipeVisited.clear()
                                                        swipeTrailPoints.clear()
                                                        if (visitedSnapshot.size >= 2) {
                                                            scope.launch {
                                                                val glideMatches = container.dictionaryEngine.resolveGlideCandidates(
                                                                    visitedKeys = visitedSnapshot,
                                                                    languageMode = config.activeLanguage,
                                                                    mixedNepaliEnglish = config.mixedNepaliEnglish
                                                                )
                                                                val bestWord = when {
                                                                    glideMatches.isNotEmpty() -> glideMatches.first().word
                                                                    config.activeLanguage == InputLanguageMode.ROMANIZED_NEPALI -> {
                                                                        val rawSwipe = visitedSnapshot.joinToString("")
                                                                        RomanNepaliTransliterator.transliterateCandidates(rawSwipe, config.mixedNepaliEnglish)
                                                                            .firstOrNull()?.text ?: rawSwipe
                                                                    }
                                                                    else -> visitedSnapshot.joinToString("")
                                                                }
                                                                if (bestWord.isNotBlank()) {
                                                                    triggerFeedback(isSpecial = false)
                                                                    val alternatives = glideMatches.drop(1)
                                                                    commitWordAndReset(bestWord, trailingSpace = true, fromGlide = alternatives.isNotEmpty())
                                                                    if (alternatives.isNotEmpty()) {
                                                                        lastGlideCommittedWord = bestWord
                                                                        glideAlternatives = alternatives
                                                                    } else {
                                                                        clearGlideState()
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onDragCancel = {
                                                        swipeVisited.clear()
                                                        swipeTrailPoints.clear()
                                                    }
                                                )
                                            }
                                        } else Modifier
                                    ),
                                verticalArrangement = Arrangement.spacedBy(vSpacing)
                            ) {
                                activeRows.forEach { row ->
                                    val isNineCharRow = !config.splitTabletLayout &&
                                        row.size == 9 &&
                                        row.all { it.type == KeyType.CHAR }
                                    val isSevenCharActionRow = !config.splitTabletLayout &&
                                        row.size == 9 &&
                                        (row.first().type == KeyType.SHIFT || row.first().type == KeyType.MODE_SYMBOLS) &&
                                        row.last().type == KeyType.BACKSPACE

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(geometry.rowSlotHeightDp.dp)
                                            .then(
                                                if (isNineCharRow) {
                                                    Modifier.padding(horizontal = geometry.nineKeyRowSideInsetDp.dp)
                                                } else Modifier
                                            ),
                                        horizontalArrangement = Arrangement.spacedBy(hSpacing),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        row.forEachIndexed { index, spec ->
                                            if (spec.type == KeyType.SPACER) {
                                                Spacer(modifier = Modifier.weight(spec.weight))
                                            } else {
                                                val widthModifier = if (isSevenCharActionRow && (index == 0 || index == row.lastIndex)) {
                                                    Modifier.width(geometry.sevenKeySideActionWidthDp.dp)
                                                } else if (isNineCharRow || isSevenCharActionRow) {
                                                    Modifier.weight(1f)
                                                } else {
                                                    Modifier.weight(spec.weight)
                                                }
                                                val enterActionText = if (spec.type == KeyType.ENTER && effectiveContext.enterAction != ImeEnterAction.ENTER) {
                                                    strings.enterLabels[effectiveContext.enterAction.name]
                                                } else null
                                                val isNumericKeypadActive = layer == KeyboardLayer.ALPHA && effectiveContext.usesNumericKeypad
                                                KeyboardKeyItem(
                                                    spec = spec,
                                                    shiftState = shiftState,
                                                    palette = palette,
                                                    keyFontFamily = keyFontFamily,
                                                    config = config,
                                                    geometry = geometry,
                                                    enterActionLabel = enterActionText,
                                                    isNumericKeypad = isNumericKeypadActive,
                                                    modifier = widthModifier
                                                        .onGloballyPositioned { coords ->
                                                            if (spec.type == KeyType.CHAR && spec.label.length == 1) {
                                                                val containerCoords = gridCoordinates
                                                                    ?: coords.parentLayoutCoordinates?.parentLayoutCoordinates
                                                                val localBox = if (containerCoords != null && containerCoords.isAttached && coords.isAttached) {
                                                                    runCatching { containerCoords.localBoundingBoxOf(coords, clipBounds = false) }.getOrNull()
                                                                } else null
                                                                if (localBox != null) {
                                                                    keyBounds[spec.label] = localBox
                                                                } else {
                                                                    keyBounds[spec.label] = coords.boundsInParent()
                                                                }
                                                            }
                                                        },
                                                    onPressDown = {
                                                        val isSpecial = spec.type != KeyType.CHAR && spec.type != KeyType.COMMA && spec.type != KeyType.PERIOD
                                                        triggerFeedback(isSpecial = isSpecial)
                                                    },
                                                    onTap = { handleKeyTap(spec) },
                                                    onLongPress = {
                                                        clearGlideState()
                                                        if (spec.alternates.isNotEmpty()) {
                                                            activeLongPressKey = spec
                                                        } else if (spec.type == KeyType.LANGUAGE_SWITCH) {
                                                            activePanel = KeyboardPanel.LANGUAGE_PICKER
                                                        } else if (spec.type == KeyType.BACKSPACE) {
                                                            if (composingBuffer.isNotEmpty()) {
                                                                handleKeyTap(spec)
                                                            } else {
                                                                bridge.deleteLastGrapheme()
                                                            }
                                                        }
                                                    },
                                                    onBackspaceSwipeWordDelete = {
                                                        triggerFeedback(isSpecial = true)
                                                        clearGlideState()
                                                        if (composingBuffer.isNotEmpty()) {
                                                            composingBuffer = ""
                                                            bridge.commitText("")
                                                        } else {
                                                            bridge.deleteLastWord()
                                                        }
                                                    },
                                                    onSpaceDragDelta = { chars ->
                                                        if (config.spacebarCursorControl) {
                                                            composingBuffer = ""
                                                            clearGlideState()
                                                            bridge.moveCursorBy(chars)
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (swipeTrailPoints.size >= 2) {
                                val trailColor = palette.accent
                                val trailPaddingPx = with(density) { (hSpacing.value + geometry.rowSideInsetDp).dp.toPx() }
                                val trailTopPx = with(density) { 4.dp.toPx() }
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val path = Path().apply {
                                        val first = swipeTrailPoints.first()
                                        moveTo(first.x + trailPaddingPx, first.y + trailTopPx)
                                        for (i in 1 until swipeTrailPoints.size) {
                                            val pt = swipeTrailPoints[i]
                                            lineTo(pt.x + trailPaddingPx, pt.y + trailTopPx)
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = trailColor.copy(alpha = 0.28f),
                                        style = Stroke(
                                            width = 14.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                    drawPath(
                                        path = path,
                                        color = trailColor.copy(alpha = 0.85f),
                                        style = Stroke(
                                            width = 4.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            activeLongPressKey?.let { keySpec ->
                Popup(
                    alignment = Alignment.Center,
                    onDismissRequest = { activeLongPressKey = null }
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.toolbarBackground,
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            keySpec.alternates.forEach { alt ->
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.keyBackground)
                                        .clickable {
                                            triggerFeedback(isSpecial = false)
                                            bridge.commitText(alt)
                                            activeLongPressKey = null
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = alt,
                                        color = palette.keyText,
                                        fontFamily = keyFontFamily,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun NepaliUnicodeUtils.deleteLengthWithSpace(word: String): Int {
    // Count grapheme clusters plus the trailing space added on glide commit
    var remaining = "$word "
    var count = 0
    while (remaining.isNotEmpty()) {
        val next = deleteLastGraphemeCluster(remaining)
        if (next.length == remaining.length) break
        remaining = next
        count++
    }
    return count
}

@Composable
private fun InlineKeyboardPanel(
    panel: KeyboardPanel,
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    strings: AppStrings,
    bridge: KeyboardActionBridge,
    isSensitiveField: Boolean,
    isInSystemIme: Boolean,
    voiceController: VoiceInputController?,
    voiceState: VoiceUiState,
    onSelectLanguage: (InputLanguageMode) -> Unit,
    onSwitchSystemIme: () -> Unit,
    onClose: () -> Unit,
    onSwitchPanel: (KeyboardPanel) -> Unit,
    onOpenSettingsApp: (String) -> Unit,
    onGrantAiConsent: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val panelHeight = (config.keyboardHeightDp + 86f + config.panelExtraHeightDp).coerceIn(280f, 540f).dp
    val cyclePanelSize: () -> Unit = {
        scope.launch {
            container.preferences.update { cur ->
                val nextExtra = when {
                    cur.panelExtraHeightDp < 40f -> 85f
                    cur.panelExtraHeightDp >= 40f -> -35f
                    else -> 0f
                }
                cur.copy(panelExtraHeightDp = nextExtra)
            }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(palette.boardBackground)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        when (panel) {
            KeyboardPanel.AI_WRITING -> InlineAiWritingPanel(
                container = container,
                config = config,
                palette = palette,
                bridge = bridge,
                isSensitiveField = isSensitiveField,
                isInSystemIme = isInSystemIme,
                onGrantConsent = onGrantAiConsent,
                onOpenSettingsApp = onOpenSettingsApp,
                onResizePanel = cyclePanelSize,
                onClose = onClose
            )
            KeyboardPanel.EMOJI -> InlineEmojiGifLogoPanel(
                container = container,
                config = config,
                palette = palette,
                bridge = bridge,
                isInSystemIme = isInSystemIme,
                onResizePanel = cyclePanelSize,
                onClose = onClose
            )
            KeyboardPanel.FANCY_FONTS -> InlineFancyFontsPanel(
                container = container,
                config = config,
                palette = palette,
                bridge = bridge,
                onOpenSettingsApp = onOpenSettingsApp,
                onResizePanel = cyclePanelSize,
                onClose = onClose
            )
            KeyboardPanel.CLIPBOARD -> InlineClipboardPanel(
                container = container,
                config = config,
                palette = palette,
                bridge = bridge,
                isInSystemIme = isInSystemIme,
                onResizePanel = cyclePanelSize,
                onClose = onClose
            )
            KeyboardPanel.EDITING -> InlineEditingPanel(
                container = container,
                config = config,
                palette = palette,
                strings = strings,
                bridge = bridge,
                onResizePanel = cyclePanelSize,
                onClose = onClose
            )
            KeyboardPanel.QUICK_TUNE -> InlineQuickTunePanel(
                container = container,
                config = config,
                palette = palette,
                bridge = bridge,
                onOpenSettingsApp = onOpenSettingsApp,
                onClose = onClose
            )
            KeyboardPanel.VOICE -> InlineVoicePanel(
                container = container,
                config = config,
                palette = palette,
                bridge = bridge,
                voiceController = voiceController,
                voiceState = voiceState,
                onOpenSettingsApp = onOpenSettingsApp,
                onSwitchToAi = { onSwitchPanel(KeyboardPanel.AI_WRITING) },
                onSwitchToHandwriting = { onSwitchPanel(KeyboardPanel.HANDWRITING) },
                onResizePanel = cyclePanelSize,
                onClose = onClose
            )
            KeyboardPanel.HANDWRITING -> InlineHandwritingPanel(
                container = container,
                config = config,
                palette = palette,
                bridge = bridge,
                onSwitchToVoice = { onSwitchPanel(KeyboardPanel.VOICE) },
                onResizePanel = cyclePanelSize,
                onClose = onClose
            )
            KeyboardPanel.TRANSLATE -> InlineTranslatePanel(
                container = container,
                config = config,
                palette = palette,
                bridge = bridge,
                isSensitiveField = isSensitiveField,
                isInSystemIme = isInSystemIme,
                onGrantConsent = onGrantAiConsent,
                onOpenSettingsApp = onOpenSettingsApp,
                onResizePanel = cyclePanelSize,
                onClose = onClose
            )
            KeyboardPanel.DICTIONARY -> InlineDictionaryPanel(
                container = container,
                palette = palette,
                bridge = bridge,
                isInSystemIme = isInSystemIme,
                onOpenSettingsApp = onOpenSettingsApp,
                onResizePanel = cyclePanelSize,
                onClose = onClose
            )
            KeyboardPanel.LANGUAGE_PICKER -> InlineLanguagePickerPanel(
                config = config,
                palette = palette,
                strings = strings,
                isInSystemIme = isInSystemIme,
                onSelectLanguage = onSelectLanguage,
                onSwitchSystemIme = onSwitchSystemIme,
                onOpenSettingsApp = onOpenSettingsApp,
                onResizePanel = cyclePanelSize,
                onClose = onClose
            )
            KeyboardPanel.NONE -> Unit
        }
    }
}
