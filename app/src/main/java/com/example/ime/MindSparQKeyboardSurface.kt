package com.example.ime

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isSecondaryPressed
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.R
import com.example.core.data.AppLanguage
import com.example.core.data.AppStrings
import com.example.core.data.BackgroundPresetId
import com.example.core.data.FancyFontStyle
import com.example.core.data.FontChoice
import com.example.core.data.InputLanguageMode
import com.example.core.data.KeySoundProfile
import com.example.core.data.KeyboardAlignment
import com.example.core.data.KeyboardConfigState
import com.example.core.data.LocalAppStrings
import com.example.core.data.OneHandedMode
import com.example.core.data.ToolbarActionId
import com.example.core.di.AppContainer
import com.example.engine.ai.AiStreamEvent
import com.example.engine.ai.TonePreset
import com.example.engine.ai.WritingAction
import com.example.engine.clipboard.DecryptedClipItem
import com.example.engine.emoji.AnimatedStickerGifGenerator
import com.example.engine.emoji.EmojiItem
import com.example.engine.emoji.SkinTone
import com.example.engine.handwriting.HandwritingGuideMode
import com.example.engine.handwriting.HandwritingPenStyle
import com.example.engine.handwriting.HandwritingPoint
import com.example.engine.handwriting.HandwritingRecognitionEngine
import com.example.engine.handwriting.HandwritingScriptMode
import com.example.engine.handwriting.HandwritingStroke
import com.example.engine.handwriting.InkCandidate
import com.example.engine.handwriting.InkGesture
import com.example.engine.nepali.DictionaryEntry
import com.example.engine.nepali.FancyFontEngine
import com.example.engine.nepali.NepaliUnicodeUtils
import com.example.engine.nepali.RomanNepaliTransliterator
import com.example.engine.nepali.WordSuggestion
import com.example.engine.voice.VoiceCommand
import com.example.engine.voice.VoiceInputController
import com.example.engine.voice.VoiceUiState
import com.example.ui.theme.KeyboardPalette
import com.example.ui.theme.fontFamilyForChoice
import com.example.ui.theme.resolveKeyboardPalette
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.hypot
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

private enum class ShiftState { OFF, ON, CAPS_LOCK }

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
        return if (res % 1.0 == 0.0 && kotlin.math.abs(res) < 1e12) {
            res.toLong().toString()
        } else {
            String.format("%.2f", res).trimEnd('0').trimEnd('.')
        }
    }
}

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
    var emojiCombos by remember { mutableStateOf<List<String>>(emptyList()) }
    var mathResult by remember { mutableStateOf<String?>(null) }
    var activeLongPressKey by remember { mutableStateOf<KeySpec?>(null) }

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

    LaunchedEffect(inputSessionKey) {
        composingBuffer = ""
        activeLongPressKey = null
        swipeVisited.clear()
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
        } else {
            val before = bridge.getTextBeforeCursor(60)
            mathResult = QuickMathEvaluator.tryEvaluate(before)
            val prevWord = before.trim().split(Regex("\\s+")).lastOrNull()
            suggestions = container.dictionaryEngine.getSuggestions(
                currentWord = composingBuffer,
                previousWord = prevWord,
                languageMode = config.activeLanguage,
                mixedNepaliEnglish = config.mixedNepaliEnglish
            )
            emojiCombos = container.emojiRepository.suggestCombosForText(
                (before + " " + composingBuffer).takeLast(50)
            )
        }
    }

    fun selectLanguage(next: InputLanguageMode) {
        composingBuffer = ""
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

    fun commitWordAndReset(word: String, trailingSpace: Boolean) {
        val normalized = NepaliUnicodeUtils.normalizeNfc(word)
        val styled = if (config.activeLanguage == InputLanguageMode.ENGLISH &&
            config.fancyFontStyle != FancyFontStyle.NORMAL
        ) {
            FancyFontEngine.stylize(normalized, config.fancyFontStyle)
        } else {
            normalized
        }
        bridge.commitText(if (trailingSpace) "$styled " else styled)
        val shouldLearn = !isSensitiveField && !config.incognitoMode
        if (shouldLearn) {
            scope.launch {
                container.dictionaryEngine.learnWord(normalized, config.activeLanguage, isSensitiveField)
            }
        }
        composingBuffer = ""
        if (shiftState == ShiftState.ON) shiftState = ShiftState.OFF
    }

    fun handleKeyTap(spec: KeySpec) {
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
                if (layer == KeyboardLayer.ALPHA && rawOut.length == 1 && rawOut[0].isLetter()) {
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
                    if (composingBuffer.isNotEmpty()) {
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

        Surface(
            modifier = Modifier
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
                    // 1. Smart Toolbar with pinned Settings & Incognito so Settings ALWAYS works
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
                            bridge.undo()
                        },
                        onOpenSettings = {
                            triggerFeedback(isSpecial = true)
                            onOpenSettingsApp("customize_hub")
                        }
                    )

                    // 2. Prediction / Context Chips / Quick Math / Active Fancy Font / Privacy Strip
                    PredictionStrip(
                        palette = palette,
                        strings = strings,
                        isPasswordField = isPasswordField,
                        isSensitiveField = isSensitiveField,
                        incognitoMode = config.incognitoMode,
                        suggestions = suggestions,
                        emojiCombos = emojiCombos,
                        contextChips = effectiveContext.quickContextChips,
                        mathResult = mathResult,
                        activeLanguage = config.activeLanguage,
                        fancyFontStyle = config.fancyFontStyle,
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
                            if (composingBuffer.isNotEmpty()) {
                                commitWordAndReset(composingBuffer, trailingSpace = false)
                            }
                            bridge.commitText(token)
                        },
                        onSelectMath = { ans ->
                            triggerFeedback(isSpecial = false)
                            bridge.commitText("$ans ")
                        },
                        onSelectSuggestion = { sug ->
                            triggerFeedback(isSpecial = false)
                            commitWordAndReset(sug.word, trailingSpace = true)
                        },
                        onSelectEmojiCombo = { combo ->
                            triggerFeedback(isSpecial = false)
                            bridge.commitText("$combo ")
                        }
                    )

                    // 3. Spacious Expandable Inline Panels (with clear Back button)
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

                    // 4. Core Key Grid (Unified KeyboardGeometryEngine + Traditional Nepali Quick Bar)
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
                                    bridge.commitText(glyph)
                                    if (shiftState == ShiftState.ON) shiftState = ShiftState.OFF
                                }
                            )
                        }

                        var gridCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
                        val hSpacing = geometry.horizontalSpacingDp.dp
                        val vSpacing = geometry.verticalSpacingDp.dp

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = (hSpacing.value + geometry.rowSideInsetDp).dp,
                                    vertical = 4.dp
                                )
                                .onGloballyPositioned { gridCoordinates = it }
                                .then(
                                    if (config.swipeTypingEnabled && layer == KeyboardLayer.ALPHA && !isSensitiveField) {
                                        Modifier.pointerInput(
                                            config.activeLanguage,
                                            layer,
                                            config.showNumberRow,
                                            config.keyboardWidthPercent,
                                            config.keyWidthScale
                                        ) {
                                            detectDragGestures(
                                                onDragStart = { swipeVisited.clear() },
                                                onDrag = { change, _ ->
                                                    val pos = change.position
                                                    val hit = keyBounds.entries.firstOrNull { it.value.contains(pos) }?.key
                                                    if (hit != null && hit.length == 1 && Character.isLetter(hit[0].code) && swipeVisited.lastOrNull() != hit) {
                                                        swipeVisited.add(hit)
                                                    }
                                                },
                                                onDragEnd = {
                                                    if (swipeVisited.size >= 2) {
                                                        val rawSwipe = swipeVisited.joinToString("")
                                                        val candidate = if (config.activeLanguage == InputLanguageMode.ROMANIZED_NEPALI) {
                                                            RomanNepaliTransliterator.transliterateCandidates(rawSwipe, config.mixedNepaliEnglish)
                                                                .firstOrNull()?.text ?: rawSwipe
                                                        } else {
                                                            rawSwipe
                                                        }
                                                        triggerFeedback(isSpecial = false)
                                                        commitWordAndReset(candidate, trailingSpace = true)
                                                    }
                                                    swipeVisited.clear()
                                                },
                                                onDragCancel = { swipeVisited.clear() }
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
                                            KeyboardKeyItem(
                                                spec = spec,
                                                shiftState = shiftState,
                                                palette = palette,
                                                keyFontFamily = keyFontFamily,
                                                config = config,
                                                geometry = geometry,
                                                enterActionLabel = enterActionText,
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
                                                    if (composingBuffer.isNotEmpty()) {
                                                        composingBuffer = ""
                                                        bridge.commitText("")
                                                    } else {
                                                        bridge.deleteLastWord()
                                                    }
                                                },
                                                onSpaceDragDelta = { chars ->
                                                    if (config.spacebarCursorControl) {
                                                        bridge.moveCursorBy(chars)
                                                    }
                                                }
                                            )
                                        }
                                    }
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

@Composable
private fun SmartToolbarRow(
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    strings: AppStrings,
    activePanel: KeyboardPanel,
    isSensitiveField: Boolean,
    canUndo: Boolean,
    onAction: (ToolbarActionId) -> Unit,
    onToggleIncognito: () -> Unit,
    onUndo: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val chipHeight = (config.toolbarHeightDp - 8f).coerceIn(28f, 58f).dp
    val iconSize = config.toolbarIconSizeDp.coerceIn(16f, 28f).dp
    val labelSize = (config.toolbarIconSizeDp * 0.56f).coerceIn(10f, 15f).sp
    val chipPadH = (config.toolbarIconSizeDp * 0.45f).coerceIn(7f, 14f).dp
    val trailingSize = (config.toolbarHeightDp - 6f).coerceIn(32f, 56f).dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(config.toolbarHeightDp.dp)
            .background(palette.toolbarBackground)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((config.toolbarIconSizeDp * 0.2f).coerceIn(3f, 7f).dp)
        ) {
            config.enabledToolbarActions
                .filter { it != ToolbarActionId.SETTINGS }
                .forEach { action ->
                    val actionLabel = strings.toolbarLabels[action] ?: action.label
                    val selected = when (action) {
                        ToolbarActionId.AI_ASSISTANT, ToolbarActionId.WRITING_TOOLS -> activePanel == KeyboardPanel.AI_WRITING
                        ToolbarActionId.VOICE -> activePanel == KeyboardPanel.VOICE
                        ToolbarActionId.HANDWRITING -> activePanel == KeyboardPanel.HANDWRITING
                        ToolbarActionId.EMOJI -> activePanel == KeyboardPanel.EMOJI
                        ToolbarActionId.FANCY_FONTS -> activePanel == KeyboardPanel.FANCY_FONTS
                        ToolbarActionId.CLIPBOARD -> activePanel == KeyboardPanel.CLIPBOARD
                        ToolbarActionId.EDITING -> activePanel == KeyboardPanel.EDITING
                        ToolbarActionId.QUICK_TUNE -> activePanel == KeyboardPanel.QUICK_TUNE
                        ToolbarActionId.TRANSLATE -> activePanel == KeyboardPanel.TRANSLATE
                        ToolbarActionId.DICTIONARY -> activePanel == KeyboardPanel.DICTIONARY
                        ToolbarActionId.SETTINGS -> false
                    }
                    val icon = when (action) {
                        ToolbarActionId.AI_ASSISTANT -> Icons.Default.AutoAwesome
                        ToolbarActionId.VOICE -> Icons.Default.Mic
                        ToolbarActionId.HANDWRITING -> Icons.Default.Draw
                        ToolbarActionId.EMOJI -> Icons.Default.EmojiEmotions
                        ToolbarActionId.FANCY_FONTS -> Icons.Default.TextFields
                        ToolbarActionId.CLIPBOARD -> Icons.Default.ContentPaste
                        ToolbarActionId.EDITING -> Icons.Default.OpenWith
                        ToolbarActionId.QUICK_TUNE -> Icons.Default.FormatSize
                        ToolbarActionId.TRANSLATE -> Icons.Default.Translate
                        ToolbarActionId.WRITING_TOOLS -> Icons.Default.EditNote
                        ToolbarActionId.DICTIONARY -> Icons.Default.Book
                        ToolbarActionId.SETTINGS -> Icons.Default.Settings
                    }
                    val enabled = !(isSensitiveField && (action == ToolbarActionId.AI_ASSISTANT || action == ToolbarActionId.WRITING_TOOLS))
                    Box(
                        modifier = Modifier
                            .height(chipHeight)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) palette.accent.copy(alpha = 0.22f) else palette.keyBackground.copy(alpha = 0.35f))
                            .clickable(enabled = enabled) { onAction(action) }
                            .padding(horizontal = chipPadH)
                            .testTag("toolbar_${action.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = icon,
                                contentDescription = actionLabel,
                                tint = if (!enabled) palette.keySubText.copy(alpha = 0.35f)
                                else if (selected) palette.accent else palette.keyText,
                                modifier = Modifier.size(iconSize)
                            )
                            if (selected || action == ToolbarActionId.AI_ASSISTANT || action == ToolbarActionId.QUICK_TUNE || action == ToolbarActionId.EDITING || action == ToolbarActionId.HANDWRITING) {
                                Text(
                                    text = actionLabel,
                                    fontSize = labelSize,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) palette.accent else palette.keySubText
                                )
                            }
                        }
                    }
                }
        }

        if (canUndo) {
            IconButton(onClick = onUndo, modifier = Modifier.size(trailingSize)) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = strings.undo, tint = palette.accent, modifier = Modifier.size(iconSize))
            }
        }

        IconButton(
            onClick = onToggleIncognito,
            modifier = Modifier
                .size(trailingSize)
                .testTag("toolbar_incognito")
        ) {
            Icon(
                imageVector = Icons.Default.VisibilityOff,
                contentDescription = "Incognito",
                tint = if (config.incognitoMode) palette.accent else palette.keySubText,
                modifier = Modifier.size(iconSize)
            )
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(trailingSize)
                .testTag("toolbar_settings")
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = strings.settings,
                tint = palette.accent,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
private fun PredictionStrip(
    palette: KeyboardPalette,
    strings: AppStrings,
    isPasswordField: Boolean,
    isSensitiveField: Boolean,
    incognitoMode: Boolean,
    suggestions: List<WordSuggestion>,
    emojiCombos: List<String>,
    contextChips: List<String>,
    mathResult: String?,
    activeLanguage: InputLanguageMode,
    fancyFontStyle: FancyFontStyle,
    onOpenLanguagePicker: () -> Unit,
    onOpenFancyFonts: () -> Unit,
    onSelectContextChip: (String) -> Unit,
    onSelectMath: (String) -> Unit,
    onSelectSuggestion: (WordSuggestion) -> Unit,
    onSelectEmojiCombo: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .background(palette.boardBackground)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        when {
            isPasswordField || isSensitiveField -> {
                Icon(Icons.Default.Lock, contentDescription = strings.protectedFieldBanner, tint = palette.accent, modifier = Modifier.size(14.dp))
                Text(
                    text = strings.protectedFieldBanner,
                    fontSize = 11.sp,
                    color = palette.keySubText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            incognitoMode -> {
                Icon(Icons.Default.VisibilityOff, contentDescription = strings.incognitoFieldBanner, tint = palette.accent, modifier = Modifier.size(14.dp))
                Text(
                    text = strings.incognitoFieldBanner,
                    fontSize = 11.sp,
                    color = palette.keySubText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(palette.accent.copy(alpha = 0.16f))
                        .clickable { onOpenLanguagePicker() }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("prediction_lang_badge")
                ) {
                    Text(
                        text = activeLanguage.shortLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent
                    )
                }
                if (fancyFontStyle != FancyFontStyle.NORMAL) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.accent.copy(alpha = 0.22f))
                            .clickable { onOpenFancyFonts() }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = fancyFontStyle.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent
                        )
                    }
                }
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(contextChips) { chipToken ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.accent.copy(alpha = 0.16f))
                                .clickable { onSelectContextChip(chipToken) }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                .testTag("context_chip_$chipToken")
                        ) {
                            Text(
                                text = chipToken,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                        }
                    }
                    if (mathResult != null) {
                        item {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.accent)
                                    .clickable { onSelectMath(mathResult) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("= $mathResult", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.onAccent)
                            }
                        }
                    }
                    items(emojiCombos) { combo ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.accent.copy(alpha = 0.14f))
                                .clickable { onSelectEmojiCombo(combo) }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(text = combo, fontSize = 13.sp)
                        }
                    }
                    items(suggestions) { sug ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (sug.isAutocorrect) palette.accent.copy(alpha = 0.20f)
                                    else palette.keyBackground.copy(alpha = 0.85f)
                                )
                                .clickable { onSelectSuggestion(sug) }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = sug.word,
                                fontSize = 14.sp,
                                fontWeight = if (sug.isAutocorrect) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (sug.isAutocorrect) palette.accent else palette.keyText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardKeyItem(
    spec: KeySpec,
    shiftState: ShiftState,
    palette: KeyboardPalette,
    keyFontFamily: androidx.compose.ui.text.font.FontFamily,
    config: KeyboardConfigState,
    geometry: ResolvedKeyboardGeometry,
    enterActionLabel: String? = null,
    modifier: Modifier = Modifier,
    onPressDown: () -> Unit,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onBackspaceSwipeWordDelete: () -> Unit = {},
    onSpaceDragDelta: (Int) -> Unit
) {
    val density = LocalDensity.current
    var isPressed by remember { mutableStateOf(false) }

    val isActionKey = spec.type != KeyType.CHAR && spec.type != KeyType.SPACE && spec.type != KeyType.COMMA && spec.type != KeyType.PERIOD
    val baseBgColor = when {
        spec.type == KeyType.ENTER -> palette.accent
        spec.type == KeyType.SHIFT && shiftState != ShiftState.OFF -> palette.accent.copy(alpha = 0.28f)
        isActionKey -> palette.specialKeyBackground
        else -> palette.keyBackground
    }
    val bgColor = if (isPressed) {
        if (spec.type == KeyType.ENTER) palette.accent.copy(alpha = 0.85f)
        else palette.accent.copy(alpha = 0.18f)
    } else {
        baseBgColor
    }
    val textColor = when {
        spec.type == KeyType.ENTER -> palette.onAccent
        spec.type == KeyType.SHIFT && shiftState != ShiftState.OFF -> palette.accent
        isPressed -> palette.accent
        else -> palette.keyText
    }
    val rawDisplay = if (shiftState != ShiftState.OFF) spec.shiftLabel else spec.label
    val displayText = if (spec.type == KeyType.CHAR &&
        config.activeLanguage == InputLanguageMode.ENGLISH &&
        config.fancyFontStyle != FancyFontStyle.NORMAL
    ) {
        FancyFontEngine.stylize(rawDisplay, config.fancyFontStyle)
    } else {
        rawDisplay
    }
    val activeSubLabel = when {
        spec.type != KeyType.CHAR -> spec.subLabel
        shiftState != ShiftState.OFF && spec.subLabel != null && spec.shiftLabel != spec.label -> spec.label
        else -> spec.subLabel
    }
    val shape = RoundedCornerShape(config.keyRadiusDp.dp)
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !config.reducedMotion) 0.94f else 1f,
        animationSpec = spring(stiffness = 750f),
        label = "key_press_scale"
    )

    BoxWithConstraints(
        modifier = modifier
            .height(geometry.keyRowHeightDp.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (config.keyShadowsEnabled && palette.keyShadow != Color.Transparent) {
                    Modifier.shadow(2.dp, shape, ambientColor = palette.keyShadow, spotColor = palette.keyShadow)
                } else Modifier
            )
            .clip(shape)
            .background(bgColor)
            .then(
                when {
                    config.highContrastKeys -> Modifier.border(1.dp, palette.keyText.copy(alpha = 0.55f), shape)
                    isPressed -> Modifier.border(1.dp, palette.accent.copy(alpha = 0.55f), shape)
                    palette.keyText.luminance() > 0.5f -> Modifier.border(0.75.dp, Color.White.copy(alpha = 0.08f), shape)
                    else -> Modifier.border(0.75.dp, palette.keyShadow.copy(alpha = 0.25f), shape)
                }
            )
            .pointerInput(
                spec,
                shiftState,
                config.spacebarCursorControl,
                config.backspaceSwipeWordDelete,
                config.backspaceRepeatIntervalMs
            ) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    onPressDown()

                    val longPressTimeoutMs = if (spec.type == KeyType.BACKSPACE) 320L else 420L
                    val startTime = System.currentTimeMillis()
                    var longPressFired = false
                    var cancelledByDrag = false
                    var spaceDragAccum = 0f
                    var lastX = down.position.x

                    while (true) {
                        val elapsed = System.currentTimeMillis() - startTime
                        val remaining = (longPressTimeoutMs - elapsed).coerceAtLeast(1L)
                        val event = withTimeoutOrNull(remaining) { awaitPointerEvent() }
                        if (event == null) {
                            longPressFired = true
                            isPressed = false
                            onLongPress()
                            if (spec.type == KeyType.BACKSPACE) {
                                var repeatCount = 0
                                while (true) {
                                    val delayMs = TextEditingEngine.repeatDelayMs(
                                        baseIntervalMs = config.backspaceRepeatIntervalMs,
                                        repeatCount = repeatCount
                                    )
                                    val rep = withTimeoutOrNull(delayMs) { awaitPointerEvent() }
                                    if (rep == null) {
                                        repeatCount++
                                        onPressDown()
                                        onLongPress()
                                    } else {
                                        val ch = rep.changes.firstOrNull { it.id == down.id } ?: rep.changes.firstOrNull()
                                        if (ch == null || !ch.pressed) break
                                    }
                                }
                            } else {
                                while (true) {
                                    val upEv = awaitPointerEvent()
                                    val ch = upEv.changes.firstOrNull { it.id == down.id } ?: upEv.changes.firstOrNull()
                                    if (ch == null || !ch.pressed) break
                                }
                            }
                            break
                        }

                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed) {
                            isPressed = false
                            if (!longPressFired && !cancelledByDrag) {
                                onTap()
                            }
                            break
                        }

                        val totalDist = (change.position - down.position).getDistance()
                        if (spec.type == KeyType.SPACE && config.spacebarCursorControl) {
                            val dx = change.position.x - lastX
                            lastX = change.position.x
                            if (totalDist > viewConfiguration.touchSlop * 1.15f) {
                                cancelledByDrag = true
                                isPressed = false
                                change.consume()
                                val (steps, rem) = GestureRecognitionEngine.computeSpacebarCursorSteps(dx, spaceDragAccum)
                                spaceDragAccum = rem
                                if (steps != 0) {
                                    onSpaceDragDelta(steps)
                                }
                            }
                        } else if (spec.type == KeyType.BACKSPACE && config.backspaceSwipeWordDelete) {
                            val delta = change.position - down.position
                            val action = GestureRecognitionEngine.classifyBackspaceDrag(
                                dxPx = delta.x,
                                dyPx = delta.y,
                                touchSlopPx = viewConfiguration.touchSlop,
                                swipeWordDeleteEnabled = true
                            )
                            if (action == BackspaceGestureAction.SWIPE_WORD_DELETE) {
                                cancelledByDrag = true
                                isPressed = false
                                change.consume()
                                onBackspaceSwipeWordDelete()
                                while (true) {
                                    val upEv = awaitPointerEvent()
                                    val ch = upEv.changes.firstOrNull { it.id == down.id } ?: upEv.changes.firstOrNull()
                                    if (ch == null || !ch.pressed) break
                                }
                                break
                            }
                        } else if (totalDist > viewConfiguration.touchSlop * 1.4f) {
                            cancelledByDrag = true
                            isPressed = false
                            break
                        }
                    }
                }
            }
            .testTag("key_${spec.type.name}_${spec.label}"),
        contentAlignment = Alignment.Center
    ) {
        if (isPressed && config.keyPreviewPopupEnabled && (spec.type == KeyType.CHAR || spec.type == KeyType.COMMA || spec.type == KeyType.PERIOD)) {
            val popupOffsetY = -with(density) { 64.dp.roundToPx() }
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, popupOffsetY),
                properties = PopupProperties(focusable = false, clippingEnabled = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.keyBackground,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.2.dp, palette.accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .widthIn(min = 56.dp)
                        .height(66.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = displayText,
                            color = palette.accent,
                            fontFamily = keyFontFamily,
                            fontSize = (geometry.alphabetFontSizeSp + 12f).coerceIn(26f, 42f).sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (!activeSubLabel.isNullOrBlank()) {
                            Text(
                                text = activeSubLabel,
                                fontSize = (geometry.subLabelFontSizeSp + 1f).coerceIn(9f, 13f).sp,
                                color = palette.keySubText,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        val actionIconDp = geometry.actionIconSizeDp.dp
        when (spec.type) {
            KeyType.BACKSPACE -> Icon(
                Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Backspace",
                tint = textColor,
                modifier = Modifier.size(actionIconDp)
            )
            KeyType.ENTER -> {
                if (!enterActionLabel.isNullOrBlank()) {
                    Text(
                        text = enterActionLabel,
                        color = textColor,
                        fontFamily = keyFontFamily,
                        fontSize = (geometry.actionLabelFontSizeSp * 0.96f).coerceIn(10.5f, 15f).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                } else {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardReturn,
                        contentDescription = "Enter",
                        tint = textColor,
                        modifier = Modifier.size(actionIconDp)
                    )
                }
            }
            KeyType.SHIFT -> Icon(
                Icons.Default.KeyboardCapslock,
                contentDescription = "Shift",
                tint = textColor,
                modifier = Modifier.size(actionIconDp)
            )
            KeyType.LANGUAGE_SWITCH -> Icon(
                Icons.Default.Language,
                contentDescription = "Switch Language",
                tint = textColor,
                modifier = Modifier.size((geometry.actionIconSizeDp * 0.92f).coerceIn(15f, 26f).dp)
            )
            else -> {
                val isActionText = spec.type == KeyType.SPACE || spec.type == KeyType.MODE_SYMBOLS || spec.type == KeyType.MODE_ALPHA
                val baseFontSp = if (isActionText) geometry.actionLabelFontSizeSp else geometry.alphabetFontSizeSp
                val fittedFontSp = when {
                    !isActionText && displayText.length >= 2 -> (baseFontSp * 0.82f).coerceAtLeast(11.5f)
                    isActionText && displayText.length >= 4 && maxWidth < 46.dp -> baseFontSp.coerceAtMost(11.5f)
                    else -> baseFontSp
                }

                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp)) {
                    if (!activeSubLabel.isNullOrBlank()) {
                        Text(
                            text = activeSubLabel,
                            fontSize = geometry.subLabelFontSizeSp.sp,
                            color = palette.keySubText.copy(alpha = 0.82f),
                            lineHeight = (geometry.subLabelFontSizeSp + 1f).sp,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 1.5.dp, end = 2.dp)
                        )
                    }
                    Text(
                        text = displayText,
                        color = textColor,
                        fontFamily = keyFontFamily,
                        fontSize = fittedFontSp.sp,
                        fontWeight = if (config.boldKeyLabels) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelBackHeader(
    title: String,
    palette: KeyboardPalette,
    onBack: () -> Unit,
    onResizePanel: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            color = palette.accent.copy(alpha = 0.16f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onBack)
                .testTag("panel_back_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = LocalAppStrings.current.back,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(LocalAppStrings.current.back, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
            }
        }
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.keyText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        trailing()
        if (onResizePanel != null) {
            Surface(
                color = palette.keyBackground,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onResizePanel)
                    .testTag("panel_resize_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.OpenInFull,
                        contentDescription = "Resize panel height",
                        tint = palette.accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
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

@Composable
private fun InlineAiWritingPanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    isSensitiveField: Boolean,
    isInSystemIme: Boolean,
    onGrantConsent: () -> Unit,
    onOpenSettingsApp: (String) -> Unit,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var customPrompt by remember { mutableStateOf("") }
    var selectedTone by remember { mutableStateOf(TonePreset.PROFESSIONAL) }
    var isStreaming by remember { mutableStateOf(false) }
    var outputText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var modelLabel by remember {
        mutableStateOf(
            when (config.preferredAiProvider) {
                "GEMINI_BYOK" -> config.geminiByokModel
                "OPENROUTER" -> config.openRouterModel
                else -> config.preferredGeminiModel
            }
        )
    }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    var hasUserApiKey by remember {
        mutableStateOf(
            container.aiGateway.hasGeminiByokKey() || container.aiGateway.hasOpenRouterKey()
        )
    }
    LaunchedEffect(config.preferredAiProvider) {
        hasUserApiKey = container.aiGateway.hasAnyUserApiKey()
    }

    fun runAction(action: WritingAction?, rawPrompt: String? = null) {
        if (!hasUserApiKey) {
            errorMsg = "API Key Required: Add your own Gemini or OpenRouter API key first."
            return
        }
        val targetText = rawPrompt?.takeIf { it.isNotBlank() } ?: bridge.getSelectedOrCurrentText().trim()
        if (targetText.isBlank()) {
            errorMsg = "Type or select text first, or enter a prompt."
            return
        }
        activeJob?.cancel()
        activeJob = scope.launch {
            isStreaming = true
            errorMsg = null
            outputText = ""
            val flow = if (action != null) {
                container.aiGateway.runWritingAction(
                    inputText = targetText,
                    action = action,
                    tone = selectedTone,
                    providerId = config.preferredAiProvider,
                    preferredGeminiModel = config.preferredGeminiModel,
                    geminiByokModel = config.geminiByokModel,
                    openRouterModel = config.openRouterModel,
                    highThinking = config.highThinkingEnabled
                )
            } else {
                container.aiGateway.streamPrompt(
                    prompt = targetText,
                    providerId = config.preferredAiProvider,
                    preferredGeminiModel = config.preferredGeminiModel,
                    geminiByokModel = config.geminiByokModel,
                    openRouterModel = config.openRouterModel,
                    highThinking = config.highThinkingEnabled,
                    taskType = "INLINE_CHAT"
                )
            }
            flow.collectLatest { event ->
                when (event) {
                    is AiStreamEvent.Chunk -> {
                        outputText = event.accumulatedText
                        modelLabel = event.modelUsed
                    }
                    is AiStreamEvent.Completed -> {
                        outputText = event.fullText
                        modelLabel = event.modelUsed
                        isStreaming = false
                    }
                    is AiStreamEvent.Error -> {
                        errorMsg = event.message
                        isStreaming = false
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        PanelBackHeader(
            title = "AI & Grammar ($modelLabel)",
            palette = palette,
            onBack = { activeJob?.cancel(); onClose() },
            onResizePanel = onResizePanel
        ) {
            OutlinedButton(
                onClick = { onOpenSettingsApp("ai_providers") },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(26.dp)
            ) {
                Text("API Keys", fontSize = 10.sp, color = palette.accent)
            }
        }

        if (isSensitiveField) {
            Text("Disabled on password/sensitive fields for privacy.", fontSize = 13.sp, color = palette.keySubText)
            return
        }

        if (!hasUserApiKey) {
            Surface(
                color = palette.keyBackground,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text("Your Own API Key Required", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.keyText)
                    }
                    Text(
                        "Cloud AI features require your own Gemini, OpenRouter, or custom API key. Normal keyboard, Nepali typing, Voice & S-Pen work free without a key.",
                        fontSize = 12.sp,
                        color = palette.keySubText
                    )
                    Button(
                        onClick = { onOpenSettingsApp("ai_providers") },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("inline_ai_add_key_btn")
                    ) {
                        Text("Add Your API Key", fontSize = 12.sp, color = palette.onAccent)
                    }
                }
            }
            return
        }

        if (!config.aiCloudConsentGranted) {
            Surface(
                color = palette.keyBackground,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Explicit AI Consent: Text is sent using your API key only when you tap an AI action.",
                        fontSize = 13.sp,
                        color = palette.keyText
                    )
                    Button(
                        onClick = onGrantConsent,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Allow Explicit AI Requests", fontSize = 13.sp, color = palette.onAccent)
                    }
                }
            }
            return
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(
                listOf(
                    WritingAction.FIX_GRAMMAR,
                    WritingAction.PROFESSIONALIZE,
                    WritingAction.REWRITE,
                    WritingAction.TRANSLATE_TO_NEPALI,
                    WritingAction.TRANSLATE_TO_ENGLISH,
                    WritingAction.SUMMARIZE,
                    WritingAction.DEEP_REASONING
                )
            ) { action ->
                FilterChip(
                    selected = false,
                    onClick = { runAction(action) },
                    label = { Text(action.shortLabel, fontSize = 11.sp) }
                )
            }
        }

        if (!isInSystemIme && outputText.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(
                    value = customPrompt,
                    onValueChange = { customPrompt = it },
                    placeholder = { Text("Ask AI or tap Grammar chip above...", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                )
                IconButton(
                    onClick = {
                        if (isStreaming) {
                            activeJob?.cancel()
                            isStreaming = false
                        } else {
                            runAction(null, customPrompt)
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (isStreaming) Icons.Default.Stop else Icons.AutoMirrored.Filled.Send,
                        contentDescription = if (isStreaming) "Stop" else "Send",
                        tint = palette.accent
                    )
                }
            }
        }

        if (isStreaming && outputText.isEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.accent)
                Text("Generating with $modelLabel...", fontSize = 12.sp, color = palette.keySubText)
            }
        }
        errorMsg?.let { err ->
            Text(err, fontSize = 12.sp, color = Color(0xFFDC2626), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }

        // Spacious, low-gap, readable output container with live A-/A+ text zoom
        Surface(
            color = palette.keyBackground,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    item {
                        Text(
                            text = outputText.ifBlank {
                                "Tap Grammar, Rewrite, or Translate above to polish your text cleanly in large readable text."
                            },
                            fontSize = config.aiOutputFontSizeSp.sp,
                            lineHeight = (config.aiOutputFontSizeSp + 6f).sp,
                            color = if (outputText.isBlank()) palette.keySubText else palette.keyText
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (outputText.isNotEmpty()) {
                            Button(
                                onClick = { bridge.commitText(outputText) },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("Insert", fontSize = 11.sp, color = palette.onAccent)
                            }
                            OutlinedButton(
                                onClick = { bridge.replaceSelectedOrComposing(outputText, replaceWholeSentenceIfNone = true) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("Replace", fontSize = 11.sp, color = palette.keyText)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onOpenSettingsApp("ai_assistant") },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("Full AI Studio", fontSize = 11.sp, color = palette.accent)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    container.preferences.update { it.copy(aiOutputFontSizeSp = (it.aiOutputFontSizeSp - 2f).coerceAtLeast(13f)) }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) { Text("A-", fontSize = 11.sp, color = palette.keyText) }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    container.preferences.update { it.copy(aiOutputFontSizeSp = (it.aiOutputFontSizeSp + 2f).coerceAtMost(24f)) }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp)
                        ) { Text("A+", fontSize = 11.sp, color = palette.keyText) }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineEmojiGifLogoPanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    isInSystemIme: Boolean,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Emoji, 1 = GIFs, 2 = Logos & Art
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var skinTone by remember {
        mutableStateOf(SkinTone.entries.find { it.modifier == config.defaultSkinTone } ?: SkinTone.NONE)
    }
    var gifNotice by remember { mutableStateOf<String?>(null) }

    val items = remember(query, selectedCategory, skinTone) {
        container.emojiRepository.search(query, selectedCategory, skinTone)
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        PanelBackHeader(
            title = "",
            palette = palette,
            onBack = onClose,
            onResizePanel = onResizePanel
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf("Emoji", "GIFs", "Logos").forEachIndexed { idx, label ->
                    val sel = activeTab == idx
                    Surface(
                        color = if (sel) palette.accent else palette.keyBackground,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { activeTab = idx }
                            .testTag("emoji_tab_$label")
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sel) palette.onAccent else palette.keyText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (activeTab == 0) {
                    IconButton(onClick = {
                        val nextIdx = (SkinTone.entries.indexOf(skinTone) + 1) % SkinTone.entries.size
                        skinTone = SkinTone.entries[nextIdx]
                    }, modifier = Modifier.size(30.dp)) {
                        Text(if (skinTone == SkinTone.NONE) "✋" else "✋${skinTone.modifier}", fontSize = 15.sp)
                    }
                }
            }
        }

        when (activeTab) {
            0 -> {
                if (!isInSystemIme) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search emoji...", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All", fontSize = 10.sp) }
                        )
                    }
                    items(container.emojiRepository.categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat, fontSize = 10.sp) }
                        )
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 44.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(items) { item: EmojiItem ->
                        Box(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.keyBackground.copy(alpha = 0.85f))
                                .clickable {
                                    bridge.commitText(item.char)
                                    scope.launch { container.emojiRepository.recordUsage(item) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.char,
                                fontSize = if (item.category == "Kaomoji") 11.sp else 22.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            1 -> {
                gifNotice?.let {
                    Text(it, fontSize = 11.sp, color = palette.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(AnimatedStickerGifGenerator.trendingPresets) { preset ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    scope.launch {
                                        if (bridge.editorAcceptsGif()) {
                                            val uri = AnimatedStickerGifGenerator.getOrCreateGifUri(context, preset)
                                            val ok = bridge.commitGifUri(uri, preset.title)
                                            gifNotice = if (ok) "Sent animated GIF: ${preset.title}" else null
                                            if (!ok) bridge.commitText(preset.fallbackText)
                                        } else {
                                            bridge.commitText(preset.fallbackText)
                                            gifNotice = "Inserted sticker text (current field is text-only)"
                                        }
                                    }
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(preset.startColor), Color(preset.endColor))
                                        )
                                    )
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(preset.emoji, fontSize = 24.sp)
                                    Column {
                                        Text(preset.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("${preset.subtitle} • GIF", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(FancyFontEngine.logoAndSymbolPacks) { pack ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(pack.title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                items(pack.items) { sym ->
                                    Surface(
                                        color = palette.keyBackground,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { bridge.commitText("$sym ") }
                                    ) {
                                        Text(
                                            text = sym,
                                            fontSize = 14.sp,
                                            color = palette.keyText,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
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
}

@Composable
private fun InlineFancyFontsPanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    onOpenSettingsApp: (String) -> Unit,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PanelBackHeader(
            title = "Designer Fonts & Keycap Faces",
            palette = palette,
            onBack = onClose,
            onResizePanel = onResizePanel
        ) {
            OutlinedButton(
                onClick = { onOpenSettingsApp("font_manager") },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(26.dp)
            ) {
                Text("All Fonts", fontSize = 10.sp, color = palette.accent)
            }
        }

        Text("Live Fancy Typing Style (works in WhatsApp/Social):", fontSize = 11.sp, color = palette.keySubText)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items(FancyFontStyle.entries) { style ->
                val selected = config.fancyFontStyle == style
                Surface(
                    color = if (selected) palette.accent.copy(alpha = 0.22f) else palette.keyBackground,
                    shape = RoundedCornerShape(10.dp),
                    border = if (selected) BorderStroke(1.5.dp, palette.accent) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            scope.launch { container.preferences.update { it.copy(fancyFontStyle = style) } }
                        }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(style.label, fontSize = 10.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                        Text(style.sample, fontSize = 14.sp, color = palette.keyText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            FontChoice.entries.forEach { font ->
                val sel = config.fontChoice == font
                FilterChip(
                    selected = sel,
                    onClick = { scope.launch { container.preferences.update { it.copy(fontChoice = font) } } },
                    label = { Text(font.displayName, fontSize = 10.sp, fontFamily = fontFamilyForChoice(font)) }
                )
            }
        }
    }
}

@Composable
private fun InlineQuickTunePanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    onOpenSettingsApp: (String) -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PanelBackHeader(
            title = "Size, Sound, Icons & Flexibility",
            palette = palette,
            onBack = onClose,
            onResizePanel = {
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
        ) {
            OutlinedButton(
                onClick = { onOpenSettingsApp("theme_manager") },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(26.dp)
            ) {
                Icon(Icons.Default.Palette, contentDescription = null, tint = palette.accent, modifier = Modifier.size(13.dp))
                Text(" Wallpapers", fontSize = 10.sp, color = palette.accent)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = config.keyPreviewPopupEnabled,
                        onClick = { scope.launch { container.preferences.update { it.copy(keyPreviewPopupEnabled = !it.keyPreviewPopupEnabled) } } },
                        label = { Text("iOS Popup", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = config.keySoundEnabled,
                        onClick = { scope.launch { container.preferences.update { it.copy(keySoundEnabled = !it.keySoundEnabled) } } },
                        leadingIcon = { Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(if (config.keySoundEnabled) "Sound ON" else "Sound OFF", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = config.vibrationEnabled,
                        onClick = { scope.launch { container.preferences.update { it.copy(vibrationEnabled = !it.vibrationEnabled) } } },
                        leadingIcon = { Icon(Icons.Default.Vibration, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text(if (config.vibrationEnabled) "Vibrate ON" else "Vibrate OFF", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = config.boldKeyLabels,
                        onClick = { scope.launch { container.preferences.update { it.copy(boldKeyLabels = !it.boldKeyLabels) } } },
                        label = { Text("Bold Keys", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = config.showNumberRow,
                        onClick = { scope.launch { container.preferences.update { it.copy(showNumberRow = !it.showNumberRow) } } },
                        label = { Text("1-9 Row", fontSize = 11.sp) }
                    )
                }
            }
            if (config.keySoundEnabled) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Sound:", fontSize = 11.sp, color = palette.keySubText, fontWeight = FontWeight.SemiBold)
                        KeySoundProfile.entries.forEach { profile ->
                            FilterChip(
                                selected = config.keySoundProfile == profile,
                                onClick = {
                                    container.soundEngine.playKey(profile, config.soundVolume, isSpecialKey = false)
                                    scope.launch { container.preferences.update { it.copy(keySoundProfile = profile) } }
                                },
                                label = { Text(profile.label, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
            item {
                StepperRow(
                    label = "Letter Font Size",
                    valueText = "${config.keyFontSizeSp.roundToInt()} sp",
                    palette = palette,
                    onMinus = {
                        scope.launch { container.preferences.update { it.copy(keyFontSizeSp = (it.keyFontSizeSp - 1.5f).coerceAtLeast(13f)) } }
                    },
                    onPlus = {
                        scope.launch { container.preferences.update { it.copy(keyFontSizeSp = (it.keyFontSizeSp + 1.5f).coerceAtMost(34f)) } }
                    }
                )
            }
            item {
                StepperRow(
                    label = "Key Button Height (C, D, E, F)",
                    valueText = "${config.keyHeightDp.roundToInt()} dp",
                    palette = palette,
                    onMinus = {
                        scope.launch {
                            container.preferences.update { cur ->
                                cur.copy(
                                    keyHeightDp = (cur.keyHeightDp - 3f).coerceIn(
                                        KeyboardGeometryEngine.MIN_ROW_HEIGHT_DP,
                                        KeyboardGeometryEngine.MAX_ROW_HEIGHT_DP
                                    )
                                )
                            }
                        }
                    },
                    onPlus = {
                        scope.launch {
                            container.preferences.update { cur ->
                                cur.copy(
                                    keyHeightDp = (cur.keyHeightDp + 3f).coerceIn(
                                        KeyboardGeometryEngine.MIN_ROW_HEIGHT_DP,
                                        KeyboardGeometryEngine.MAX_ROW_HEIGHT_DP
                                    )
                                )
                            }
                        }
                    }
                )
            }
            item {
                StepperRow(
                    label = "Keyboard Height",
                    valueText = "${config.keyboardHeightDp.roundToInt()} dp",
                    palette = palette,
                    onMinus = {
                        scope.launch {
                            container.preferences.update { cur ->
                                cur.copy(
                                    keyboardHeightDp = (cur.keyboardHeightDp - 18f).coerceIn(
                                        KeyboardGeometryEngine.MIN_BOARD_HEIGHT_DP,
                                        460f
                                    )
                                )
                            }
                        }
                    },
                    onPlus = {
                        scope.launch {
                            container.preferences.update { cur ->
                                cur.copy(
                                    keyboardHeightDp = (cur.keyboardHeightDp + 18f).coerceIn(
                                        KeyboardGeometryEngine.MIN_BOARD_HEIGHT_DP,
                                        460f
                                    )
                                )
                            }
                        }
                    }
                )
            }
            item {
                StepperRow(
                    label = "Key Width Scale",
                    valueText = "${(config.keyWidthScale * 100).roundToInt()}%",
                    palette = palette,
                    onMinus = {
                        scope.launch { container.preferences.update { it.copy(keyWidthScale = (it.keyWidthScale - 0.04f).coerceAtLeast(0.78f)) } }
                    },
                    onPlus = {
                        scope.launch { container.preferences.update { it.copy(keyWidthScale = (it.keyWidthScale + 0.04f).coerceAtMost(1.18f)) } }
                    }
                )
            }
            item {
                StepperRow(
                    label = "Sub-Label Size",
                    valueText = "${config.subLabelFontSizeSp.roundToInt()} sp",
                    palette = palette,
                    onMinus = {
                        scope.launch { container.preferences.update { it.copy(subLabelFontSizeSp = (it.subLabelFontSizeSp - 1f).coerceAtLeast(7f)) } }
                    },
                    onPlus = {
                        scope.launch { container.preferences.update { it.copy(subLabelFontSizeSp = (it.subLabelFontSizeSp + 1f).coerceAtMost(14f)) } }
                    }
                )
            }
            item {
                StepperRow(
                    label = "Button Gap (Smaller = Wider Keys)",
                    valueText = "${config.keySpacingDp} dp",
                    palette = palette,
                    onMinus = {
                        scope.launch { container.preferences.update { it.copy(keySpacingDp = (it.keySpacingDp - 1f).coerceAtLeast(1f)) } }
                    },
                    onPlus = {
                        scope.launch { container.preferences.update { it.copy(keySpacingDp = (it.keySpacingDp + 1f).coerceAtMost(10f)) } }
                    }
                )
            }
            item {
                StepperRow(
                    label = "Toolbar Container Height",
                    valueText = "${config.toolbarHeightDp.roundToInt()} dp",
                    palette = palette,
                    onMinus = {
                        scope.launch { container.preferences.update { it.copy(toolbarHeightDp = (it.toolbarHeightDp - 3f).coerceAtLeast(36f)) } }
                    },
                    onPlus = {
                        scope.launch { container.preferences.update { it.copy(toolbarHeightDp = (it.toolbarHeightDp + 3f).coerceAtMost(68f)) } }
                    }
                )
            }
            item {
                StepperRow(
                    label = "Toolbar Icon Size",
                    valueText = "${config.toolbarIconSizeDp.roundToInt()} dp",
                    palette = palette,
                    onMinus = {
                        scope.launch { container.preferences.update { it.copy(toolbarIconSizeDp = (it.toolbarIconSizeDp - 2f).coerceAtLeast(16f)) } }
                    },
                    onPlus = {
                        scope.launch { container.preferences.update { it.copy(toolbarIconSizeDp = (it.toolbarIconSizeDp + 2f).coerceAtMost(28f)) } }
                    }
                )
            }
            item {
                StepperRow(
                    label = "Panel Container Extra Height",
                    valueText = "${config.panelExtraHeightDp.roundToInt()} dp",
                    palette = palette,
                    onMinus = {
                        scope.launch { container.preferences.update { it.copy(panelExtraHeightDp = (it.panelExtraHeightDp - 20f).coerceAtLeast(-40f)) } }
                    },
                    onPlus = {
                        scope.launch { container.preferences.update { it.copy(panelExtraHeightDp = (it.panelExtraHeightDp + 20f).coerceAtMost(120f)) } }
                    }
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = false,
                        onClick = { bridge.moveCursorBy(-1) },
                        leadingIcon = { Icon(Icons.Default.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Cursor", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { bridge.moveCursorBy(1) },
                        leadingIcon = { Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Cursor", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { bridge.selectAll() },
                        leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("Select All", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { bridge.undo() },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("Undo", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            val (bsDateNp, _) = NepaliUnicodeUtils.toBikramSambat()
                            bridge.commitText("$bsDateNp ")
                        },
                        leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        label = { Text("BS Date", fontSize = 11.sp) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    palette: KeyboardPalette,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Surface(
        color = palette.keyBackground,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.keyText)
                Text(valueText, fontSize = 11.sp, color = palette.accent, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = palette.specialKeyBackground,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onMinus)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease $label", tint = palette.keyText, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    color = palette.accent,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onPlus)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, contentDescription = "Increase $label", tint = palette.onAccent, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}


@Composable
private fun InlineVoicePanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    voiceController: VoiceInputController?,
    voiceState: VoiceUiState,
    onOpenSettingsApp: (String) -> Unit,
    onSwitchToAi: () -> Unit,
    onSwitchToHandwriting: () -> Unit,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val voiceLangs = listOf(
        VoiceUiState.AUTO_LANGUAGE_TAG to "Auto",
        "ne-NP" to "नेपाली",
        "hi-IN" to "हिन्दी",
        "en-US" to "EN"
    )
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PanelBackHeader(
            title = if (config.voiceLanguageTag == VoiceUiState.AUTO_LANGUAGE_TAG) "Auto Voice" else "Voice",
            palette = palette,
            onBack = { voiceController?.stopListening(); onClose() },
            onResizePanel = onResizePanel
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                voiceLangs.forEach { (tag, label) ->
                    val sel = config.voiceLanguageTag == tag
                    Surface(
                        color = if (sel) palette.accent else palette.keyBackground,
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .clickable {
                                scope.launch { container.preferences.update { it.copy(voiceLanguageTag = tag) } }
                                voiceController?.refreshCapabilities(tag)
                            }
                            .testTag("voice_lang_chip_$tag")
                    ) {
                        Text(
                            label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sel) palette.onAccent else palette.keyText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                color = palette.accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = voiceState.detectedLocaleLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
            val activeScale = if (voiceState.isListening) (62 + (voiceState.rmsDb * 2.5f)).dp else 62.dp
            Box(
                modifier = Modifier
                    .size(activeScale)
                    .clip(CircleShape)
                    .background(if (voiceState.isListening) Color(0xFFDC2626) else palette.accent)
                    .clickable {
                        if (voiceController == null) return@clickable
                        if (!voiceState.hasMicPermission) {
                            onOpenSettingsApp("voice_settings")
                            return@clickable
                        }
                        if (voiceState.isListening) {
                            voiceController.stopListening()
                        } else {
                            voiceController.startListening(
                                languageTag = config.voiceLanguageTag,
                                preferOffline = config.preferOfflineVoice,
                                keyboardLanguageHint = config.activeLanguage.code,
                                onTranscriptReady = { text -> bridge.commitText("$text ") },
                                onVoiceCommand = { cmd ->
                                    when (cmd) {
                                        VoiceCommand.DeleteLastWord -> {
                                            val before = bridge.getTextBeforeCursor(80).trimEnd()
                                            val lastWord = before.split(Regex("\\s+")).lastOrNull().orEmpty()
                                            repeat((lastWord.length + 1).coerceAtMost(before.length)) {
                                                bridge.deleteLastGrapheme()
                                            }
                                        }
                                        VoiceCommand.DeleteLastSentence -> {
                                            val before = bridge.getTextBeforeCursor(240)
                                            val idx = before.trimEnd().lastIndexOfAny(charArrayOf('.', '।', '!', '?'))
                                            val delCount = if (idx >= 0) before.length - idx - 1 else before.length.coerceAtMost(80)
                                            repeat(delCount) { bridge.deleteLastGrapheme() }
                                        }
                                        VoiceCommand.NewParagraph -> bridge.commitText("\n\n")
                                        VoiceCommand.AddComma -> bridge.commitText(", ")
                                        VoiceCommand.AddFullStop -> bridge.commitText("। ")
                                        VoiceCommand.MakeProfessional, VoiceCommand.TranslateToEnglish -> onSwitchToAi()
                                    }
                                }
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (voiceState.isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = "Voice Mic",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }

            Text(
                text = when {
                    voiceController == null -> "Tap Voice Settings to grant mic & test dictation."
                    !voiceState.hasMicPermission -> "Tap Mic button to grant Microphone permission in Voice Settings."
                    voiceState.isListening -> voiceState.partialText.ifBlank { "Speak Nepali, Hindi, or English..." }
                    voiceState.errorMessage != null -> voiceState.errorMessage
                    voiceState.finalText.isNotBlank() -> "Heard: \"${voiceState.finalText}\""
                    else -> "Speak naturally in नेपाली, हिन्दी, or English — auto-detected!"
                },
                fontSize = 12.sp,
                color = palette.keyText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!voiceState.hasMicPermission) {
                Button(
                    onClick = { onOpenSettingsApp("voice_settings") },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text("Grant Mic Permission", fontSize = 11.sp, color = palette.onAccent)
                }
            } else {
                OutlinedButton(
                    onClick = onSwitchToHandwriting,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Default.Draw, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Text(" S-Pen Pad", fontSize = 11.sp, color = palette.accent)
                }
                OutlinedButton(
                    onClick = onSwitchToAi,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Text("Polish w/ AI", fontSize = 11.sp, color = palette.accent)
                }
            }
        }
    }
}

@Composable
private fun InlineHandwritingPanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    onSwitchToVoice: () -> Unit,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val strokes = remember { mutableStateListOf<HandwritingStroke>() }
    var currentPoints by remember { mutableStateOf<List<HandwritingPoint>>(emptyList()) }
    var hoverPosition by remember { mutableStateOf<Offset?>(null) }
    var candidates by remember { mutableStateOf<List<InkCandidate>>(emptyList()) }
    var eraserMode by remember { mutableStateOf(false) }
    var lastGestureBanner by remember { mutableStateOf<String?>(null) }

    val penColors = remember(palette.accent, palette.keyText) {
        listOf(
            palette.accent,
            palette.keyText,
            Color(0xFFE11D48),
            Color(0xFF2563EB),
            Color(0xFF059669),
            Color(0xFFD97706)
        )
    }
    var selectedColorIdx by remember { mutableIntStateOf(0) }
    val activeInkColor = penColors.getOrElse(selectedColorIdx) { palette.accent }
    var selectedColorArgb by remember { mutableLongStateOf(0xFF0B7A75L) }
    LaunchedEffect(activeInkColor) {
        selectedColorArgb = activeInkColor.value.toLong()
    }

    val penStyle = remember(config.handwritingPenStyle) {
        HandwritingPenStyle.entries.find { it.name == config.handwritingPenStyle } ?: HandwritingPenStyle.FOUNTAIN
    }
    val guideMode = remember(config.handwritingGuideMode) {
        HandwritingGuideMode.entries.find { it.name == config.handwritingGuideMode } ?: HandwritingGuideMode.LINED
    }
    val scriptMode = remember(config.handwritingScriptMode) {
        HandwritingScriptMode.entries.find { it.name == config.handwritingScriptMode } ?: HandwritingScriptMode.AUTO_MIXED
    }

    fun refreshCandidates() {
        candidates = if (strokes.isEmpty()) {
            emptyList()
        } else {
            HandwritingRecognitionEngine.recognizeCandidates(strokes.toList(), scriptMode, limit = 6)
        }
    }

    fun commitTopCandidateAndClear(trailingSpace: Boolean = false) {
        val top = candidates.firstOrNull()?.text
        if (!top.isNullOrEmpty()) {
            bridge.commitText(if (trailingSpace) "$top " else top)
        } else if (trailingSpace) {
            bridge.commitText(" ")
        }
        strokes.clear()
        currentPoints = emptyList()
        candidates = emptyList()
    }

    fun eraseAt(position: Offset) {
        val threshold = (config.handwritingStrokeWidthDp * 4.5f).coerceAtLeast(22f)
        val removed = strokes.removeAll { stroke ->
            stroke.points.any { pt -> hypot(pt.x - position.x, pt.y - position.y) <= threshold }
        }
        if (removed) {
            refreshCandidates()
        }
    }

    LaunchedEffect(scriptMode) {
        refreshCandidates()
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        PanelBackHeader(
            title = if (config.handwritingPalmRejection) "S-Pen Pad (Palm Reject ON)" else "S-Pen & Handwrite",
            palette = palette,
            onBack = onClose,
            onResizePanel = onResizePanel
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = palette.keyBackground,
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable(onClick = onSwitchToVoice)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Switch to Voice", tint = palette.accent, modifier = Modifier.size(13.dp))
                        Text("Voice", fontSize = 10.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    color = palette.accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable {
                            val next = when (scriptMode) {
                                HandwritingScriptMode.AUTO_MIXED -> HandwritingScriptMode.NEPALI_DEVANAGARI
                                HandwritingScriptMode.NEPALI_DEVANAGARI -> HandwritingScriptMode.ENGLISH_NUMBERS
                                HandwritingScriptMode.ENGLISH_NUMBERS -> HandwritingScriptMode.AUTO_MIXED
                            }
                            scope.launch { container.preferences.update { it.copy(handwritingScriptMode = next.name) } }
                        }
                ) {
                    Text(
                        text = when (scriptMode) {
                            HandwritingScriptMode.AUTO_MIXED -> "EN+ने"
                            HandwritingScriptMode.NEPALI_DEVANAGARI -> "नेपाली"
                            HandwritingScriptMode.ENGLISH_NUMBERS -> "EN/123"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Recognition candidate strip + quick ink controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (candidates.isEmpty()) {
                    item {
                        Text(
                            text = lastGestureBanner ?: "Draw with S-Pen or finger • ← Backspace • → Space",
                            fontSize = 11.sp,
                            color = palette.keySubText,
                            maxLines = 1
                        )
                    }
                } else {
                    items(candidates.indices.toList()) { idx ->
                        val cand = candidates[idx]
                        Surface(
                            color = if (idx == 0) palette.accent else palette.keyBackground,
                            shape = RoundedCornerShape(8.dp),
                            border = if (idx == 0) null else BorderStroke(1.dp, palette.accent.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    lastGestureBanner = null
                                    bridge.commitText(cand.text)
                                    strokes.clear()
                                    candidates = emptyList()
                                }
                                .testTag("handwriting_candidate_$idx")
                        ) {
                            Text(
                                text = cand.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (idx == 0) palette.onAccent else palette.keyText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = {
                    if (strokes.isNotEmpty()) {
                        strokes.removeAt(strokes.lastIndex)
                        refreshCandidates()
                    }
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo stroke", tint = palette.keyText, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = {
                    strokes.clear()
                    currentPoints = emptyList()
                    candidates = emptyList()
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear ink", tint = palette.keyText, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = {
                    if (strokes.isNotEmpty()) commitTopCandidateAndClear(trailingSpace = true)
                    else bridge.commitText(" ")
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.Default.SpaceBar, contentDescription = "Space", tint = palette.accent, modifier = Modifier.size(17.dp))
            }
            IconButton(
                onClick = {
                    if (strokes.isNotEmpty()) {
                        strokes.clear()
                        candidates = emptyList()
                    } else {
                        bridge.deleteLastGrapheme()
                    }
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", tint = palette.keyText, modifier = Modifier.size(16.dp))
            }
            IconButton(
                onClick = {
                    commitTopCandidateAndClear(trailingSpace = false)
                    bridge.sendEnter()
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardReturn, contentDescription = "Enter", tint = palette.accent, modifier = Modifier.size(16.dp))
            }
        }

        // Interactive Pressure-Sensitive S-Pen & Stylus Drawing Pad
        Surface(
            color = palette.keyBackground.copy(alpha = 0.94f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                width = 1.2.dp,
                color = if (eraserMode) Color(0xFFDC2626).copy(alpha = 0.65f) else palette.accent.copy(alpha = 0.4f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("handwriting_canvas_pad")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(
                            config.handwritingPalmRejection,
                            eraserMode,
                            penStyle,
                            config.handwritingStrokeWidthDp,
                            activeInkColor,
                            scriptMode
                        ) {
                            awaitEachGesture {
                                var activeStrokePoints: MutableList<HandwritingPoint>? = null
                                var pointerId: androidx.compose.ui.input.pointer.PointerId? = null
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = if (pointerId != null) {
                                        event.changes.firstOrNull { it.id == pointerId } ?: event.changes.firstOrNull()
                                    } else {
                                        event.changes.firstOrNull()
                                    } ?: break

                                    val isStylusOrEraser = change.type == PointerType.Stylus || change.type == PointerType.Eraser
                                    if (config.handwritingPalmRejection && change.type == PointerType.Touch) {
                                        if (event.type == PointerEventType.Release || event.type == PointerEventType.Exit) break
                                        continue
                                    }

                                    val shouldErase = eraserMode ||
                                        change.type == PointerType.Eraser ||
                                        event.buttons.isSecondaryPressed

                                    when (event.type) {
                                        PointerEventType.Move -> {
                                            if (!change.pressed && change.type == PointerType.Stylus) {
                                                hoverPosition = change.position
                                            } else if (change.pressed) {
                                                hoverPosition = null
                                                change.consume()
                                                if (shouldErase) {
                                                    eraseAt(change.position)
                                                } else if (activeStrokePoints != null) {
                                                    activeStrokePoints.add(
                                                        HandwritingPoint(
                                                            x = change.position.x,
                                                            y = change.position.y,
                                                            t = change.uptimeMillis,
                                                            pressure = change.pressure.coerceIn(0.15f, 1.0f)
                                                        )
                                                    )
                                                    currentPoints = activeStrokePoints.toList()
                                                }
                                            }
                                        }
                                        PointerEventType.Press -> {
                                            pointerId = change.id
                                            hoverPosition = null
                                            change.consume()
                                            if (shouldErase) {
                                                eraseAt(change.position)
                                            } else {
                                                lastGestureBanner = null
                                                activeStrokePoints = mutableListOf(
                                                    HandwritingPoint(
                                                        x = change.position.x,
                                                        y = change.position.y,
                                                        t = change.uptimeMillis,
                                                        pressure = change.pressure.coerceIn(0.15f, 1.0f)
                                                    )
                                                )
                                                currentPoints = activeStrokePoints.toList()
                                            }
                                        }
                                        PointerEventType.Release -> {
                                            change.consume()
                                            val pts = activeStrokePoints
                                            if (pts != null && pts.isNotEmpty()) {
                                                val finished = HandwritingStroke(
                                                    points = pts.toList(),
                                                    colorArgb = selectedColorArgb,
                                                    baseWidthDp = config.handwritingStrokeWidthDp,
                                                    penStyle = penStyle
                                                )
                                                val gesture = if (strokes.isEmpty()) {
                                                    HandwritingRecognitionEngine.detectQuickGesture(listOf(finished))
                                                } else null
                                                when (gesture) {
                                                    InkGesture.Backspace -> {
                                                        bridge.deleteLastGrapheme()
                                                        lastGestureBanner = "Gesture: Backspace ⌫"
                                                    }
                                                    InkGesture.Space -> {
                                                        bridge.commitText(" ")
                                                        lastGestureBanner = "Gesture: Space ␣"
                                                    }
                                                    null -> {
                                                        strokes.add(finished)
                                                        refreshCandidates()
                                                    }
                                                }
                                            }
                                            currentPoints = emptyList()
                                            activeStrokePoints = null
                                            break
                                        }
                                        PointerEventType.Exit -> {
                                            hoverPosition = null
                                            if (activeStrokePoints == null) break
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    // Draw Ruled / Grid / Blank background guide
                    val guideColor = palette.keySubText.copy(alpha = 0.22f)
                    when (guideMode) {
                        HandwritingGuideMode.LINED -> {
                            val topY = size.height * 0.26f
                            val midY = size.height * 0.54f
                            val baseY = size.height * 0.78f
                            drawLine(guideColor, Offset(12f, topY), Offset(size.width - 12f, topY), strokeWidth = 1.2f)
                            drawLine(
                                palette.accent.copy(alpha = 0.28f),
                                Offset(12f, midY),
                                Offset(size.width - 12f, midY),
                                strokeWidth = 1.2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                            )
                            drawLine(palette.accent.copy(alpha = 0.36f), Offset(12f, baseY), Offset(size.width - 12f, baseY), strokeWidth = 1.8f)
                        }
                        HandwritingGuideMode.GRID -> {
                            val step = 36.dp.toPx()
                            var x = step
                            while (x < size.width) {
                                drawLine(guideColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                                x += step
                            }
                            var y = step
                            while (y < size.height) {
                                drawLine(guideColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                y += step
                            }
                        }
                        HandwritingGuideMode.BLANK -> Unit
                    }

                    fun drawStyledStroke(pts: List<HandwritingPoint>, color: Color, widthDp: Float, style: HandwritingPenStyle) {
                        if (pts.isEmpty()) return
                        val basePx = widthDp.dp.toPx()
                        if (pts.size == 1) {
                            drawCircle(color = color, radius = basePx * 0.6f, center = Offset(pts[0].x, pts[0].y))
                            return
                        }
                        for (i in 1 until pts.size) {
                            val p0 = pts[i - 1]
                            val p1 = pts[i]
                            val pressureFactor = when (style) {
                                HandwritingPenStyle.FOUNTAIN -> 0.45f + ((p0.pressure + p1.pressure) * 0.5f) * 1.15f
                                HandwritingPenStyle.BALLPOINT -> 0.9f
                                HandwritingPenStyle.BRUSH -> 0.85f + ((p0.pressure + p1.pressure) * 0.5f) * 1.55f
                            }
                            drawLine(
                                color = if (style == HandwritingPenStyle.BRUSH) color.copy(alpha = 0.86f) else color,
                                start = Offset(p0.x, p0.y),
                                end = Offset(p1.x, p1.y),
                                strokeWidth = (basePx * pressureFactor).coerceIn(1.5f, 28f),
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    strokes.forEach { st ->
                        val stColor = Color(st.colorArgb.toULong())
                        drawStyledStroke(st.points, stColor, st.baseWidthDp, st.penStyle)
                    }
                    if (currentPoints.isNotEmpty()) {
                        drawStyledStroke(currentPoints, activeInkColor, config.handwritingStrokeWidthDp, penStyle)
                    }

                    // S-Pen Air-Hover Nib Preview Cursor
                    hoverPosition?.let { hover ->
                        val nibColor = if (eraserMode) Color(0xFFDC2626) else palette.accent
                        drawCircle(
                            color = nibColor.copy(alpha = 0.20f),
                            radius = (config.handwritingStrokeWidthDp * 2.2f).dp.toPx(),
                            center = hover
                        )
                        drawCircle(
                            color = nibColor,
                            radius = (config.handwritingStrokeWidthDp * 2.2f).dp.toPx(),
                            center = hover,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        drawCircle(color = nibColor, radius = 2.5.dp.toPx(), center = hover)
                    }
                }
            }
        }

        // Compact S-Pen Hardware Controls Strip (Palm Rejection, Eraser, Pen Style, Guide, Ink Color, Thickness)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = config.handwritingPalmRejection,
                onClick = {
                    scope.launch { container.preferences.update { it.copy(handwritingPalmRejection = !it.handwritingPalmRejection) } }
                },
                leadingIcon = { Icon(Icons.Default.PanTool, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text("S-Pen Only", fontSize = 10.sp) },
                modifier = Modifier.testTag("handwriting_palm_rejection_chip")
            )
            FilterChip(
                selected = eraserMode,
                onClick = { eraserMode = !eraserMode },
                leadingIcon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text("Eraser", fontSize = 10.sp) },
                modifier = Modifier.testTag("handwriting_eraser_chip")
            )
            FilterChip(
                selected = false,
                onClick = {
                    val entries = HandwritingPenStyle.entries
                    val next = entries[(entries.indexOf(penStyle) + 1) % entries.size]
                    scope.launch { container.preferences.update { it.copy(handwritingPenStyle = next.name) } }
                },
                leadingIcon = { Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text(penStyle.label.substringBefore(" "), fontSize = 10.sp) }
            )
            FilterChip(
                selected = false,
                onClick = {
                    val entries = HandwritingGuideMode.entries
                    val next = entries[(entries.indexOf(guideMode) + 1) % entries.size]
                    scope.launch { container.preferences.update { it.copy(handwritingGuideMode = next.name) } }
                },
                leadingIcon = { Icon(Icons.Default.GridOn, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text(guideMode.label.substringBefore(" "), fontSize = 10.sp) }
            )
            FilterChip(
                selected = false,
                onClick = {
                    val nextWidth = when {
                        config.handwritingStrokeWidthDp < 3.5f -> 4.2f
                        config.handwritingStrokeWidthDp < 6.5f -> 7.5f
                        else -> 2.4f
                    }
                    scope.launch { container.preferences.update { it.copy(handwritingStrokeWidthDp = nextWidth) } }
                },
                label = { Text("${config.handwritingStrokeWidthDp.roundToInt()}px", fontSize = 10.sp) }
            )
            penColors.forEachIndexed { idx, color ->
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (idx == selectedColorIdx) 2.5.dp else 1.dp,
                            color = if (idx == selectedColorIdx) palette.accent else palette.keySubText.copy(alpha = 0.4f),
                            shape = CircleShape
                        )
                        .clickable {
                            eraserMode = false
                            selectedColorIdx = idx
                        }
                )
            }
        }
    }
}

@Composable
private fun InlineTranslatePanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    isInSystemIme: Boolean,
    onGrantConsent: () -> Unit,
    onOpenSettingsApp: (String) -> Unit,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var targetLang by remember { mutableStateOf("Nepali") }
    var sourceInput by remember { mutableStateOf(bridge.getSelectedOrCurrentText().trim()) }
    var translated by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var hasUserApiKey by remember {
        mutableStateOf(
            container.aiGateway.hasGeminiByokKey() || container.aiGateway.hasOpenRouterKey()
        )
    }
    LaunchedEffect(config.preferredAiProvider) {
        hasUserApiKey = container.aiGateway.hasAnyUserApiKey()
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PanelBackHeader(title = "Translate", palette = palette, onBack = onClose, onResizePanel = onResizePanel) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Nepali", "English", "Hindi").forEach { lang ->
                    FilterChip(
                        selected = targetLang == lang,
                        onClick = { targetLang = lang },
                        label = { Text("→ $lang", fontSize = 10.sp) }
                    )
                }
            }
        }

        if (!hasUserApiKey) {
            Surface(
                color = palette.keyBackground,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("API Key Required for AI Translation", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.keyText)
                    Text(
                        "Add your own Gemini or OpenRouter API key to unlock AI translation.",
                        fontSize = 12.sp,
                        color = palette.keySubText
                    )
                    Button(
                        onClick = { onOpenSettingsApp("ai_providers") },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.testTag("inline_translate_add_key_btn")
                    ) {
                        Text("Add Your API Key", fontSize = 12.sp, color = palette.onAccent)
                    }
                }
            }
            return
        }

        if (!config.aiCloudConsentGranted) {
            Button(onClick = onGrantConsent, colors = ButtonDefaults.buttonColors(containerColor = palette.accent)) {
                Text("Allow Explicit AI Translation", fontSize = 12.sp, color = palette.onAccent)
            }
            return
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (isInSystemIme) {
                Text(
                    text = if (sourceInput.isBlank()) "Type text in app first to translate" else sourceInput,
                    fontSize = 12.sp,
                    color = palette.keyText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            } else {
                OutlinedTextField(
                    value = sourceInput,
                    onValueChange = { sourceInput = it },
                    placeholder = { Text("Text to translate...", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).height(44.dp)
                )
            }
            Button(
                onClick = {
                    val toTranslate = if (isInSystemIme) bridge.getSelectedOrCurrentText().trim().ifEmpty { sourceInput } else sourceInput
                    if (toTranslate.isBlank()) return@Button
                    sourceInput = toTranslate
                    scope.launch {
                        loading = true
                        error = null
                        val action = when (targetLang) {
                            "Nepali" -> WritingAction.TRANSLATE_TO_NEPALI
                            "Hindi" -> WritingAction.TRANSLATE_TO_HINDI
                            else -> WritingAction.TRANSLATE_TO_ENGLISH
                        }
                        container.aiGateway.runWritingAction(
                            inputText = toTranslate,
                            action = action,
                            providerId = config.preferredAiProvider,
                            preferredGeminiModel = config.preferredGeminiModel,
                            geminiByokModel = config.geminiByokModel,
                            openRouterModel = config.openRouterModel
                        ).collectLatest { ev ->
                            when (ev) {
                                is AiStreamEvent.Chunk -> translated = ev.accumulatedText
                                is AiStreamEvent.Completed -> { translated = ev.fullText; loading = false }
                                is AiStreamEvent.Error -> { error = ev.message; loading = false }
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Text(if (loading) "..." else "Go", fontSize = 12.sp, color = palette.onAccent)
            }
        }
        error?.let { Text(it, fontSize = 12.sp, color = Color(0xFFDC2626)) }
        Surface(
            color = palette.keyBackground,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    item {
                        Text(
                            text = translated.ifBlank { "Translation appears here in large readable text." },
                            fontSize = config.aiOutputFontSizeSp.sp,
                            lineHeight = (config.aiOutputFontSizeSp + 6f).sp,
                            color = if (translated.isBlank()) palette.keySubText else palette.keyText
                        )
                    }
                }
                if (translated.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { bridge.commitText(translated) }, modifier = Modifier.height(30.dp), contentPadding = PaddingValues(horizontal = 10.dp)) {
                            Text("Insert", fontSize = 11.sp)
                        }
                        OutlinedButton(onClick = { bridge.replaceSelectedOrComposing(translated, true) }, modifier = Modifier.height(30.dp), contentPadding = PaddingValues(horizontal = 10.dp)) {
                            Text("Replace", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineDictionaryPanel(
    container: AppContainer,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    isInSystemIme: Boolean,
    onOpenSettingsApp: (String) -> Unit,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    var query by remember {
        mutableStateOf(
            bridge.getSelectedOrCurrentText()
                .trim()
                .split(Regex("\\s+"))
                .lastOrNull()
                .orEmpty()
        )
    }
    val matches = remember(query) { container.dictionaryEngine.lookupLocalDictionary(query) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PanelBackHeader(
            title = if (isInSystemIme) (if (query.isBlank()) "Dictionary (EN/NE)" else "Word: $query") else "Dictionary",
            palette = palette,
            onBack = onClose,
            onResizePanel = onResizePanel
        ) {
            OutlinedButton(
                onClick = { onOpenSettingsApp("dictionary") },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(26.dp)
            ) {
                Text("Search All", fontSize = 10.sp, color = palette.accent)
            }
        }
        if (!isInSystemIme) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Word Intelligence (EN/NE)...", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().height(44.dp)
            )
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (matches.isEmpty()) {
                item {
                    Text(
                        "No exact local entry for \"$query\". Tap Search All for full AI dictionary.",
                        fontSize = 13.sp,
                        color = palette.keySubText,
                        modifier = Modifier.padding(6.dp)
                    )
                }
            } else {
                items(matches) { entry: DictionaryEntry ->
                    Surface(color = palette.keyBackground, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("${entry.word}  ${entry.ipa}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                                Text("Verified Local", fontSize = 10.sp, color = Color(0xFF15803D))
                            }
                            Text("नेपाली: ${entry.meaningNe}", fontSize = 12.sp, color = palette.keyText)
                            Text(entry.meaningEn, fontSize = 12.sp, color = palette.keySubText)
                            if (entry.synonyms.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    entry.synonyms.forEach { syn ->
                                        Text(
                                            text = syn,
                                            fontSize = 11.sp,
                                            color = palette.accent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(palette.accent.copy(alpha = 0.12f))
                                                .clickable { bridge.commitText("$syn ") }
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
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
}

@Composable
private fun InlineEditingPanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    strings: AppStrings,
    bridge: KeyboardActionBridge,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PanelBackHeader(
            title = strings.editingPanelTitle,
            palette = palette,
            onBack = onClose,
            onResizePanel = onResizePanel
        ) {
            FilterChip(
                selected = config.floatingModeEnabled,
                onClick = {
                    scope.launch { container.preferences.update { it.copy(floatingModeEnabled = !it.floatingModeEnabled) } }
                },
                leadingIcon = { Icon(Icons.Default.CloseFullscreen, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text(strings.floatingMode, fontSize = 10.sp) }
            )
        }

        // Row 1: Clipboard & Selection Operations
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EditingActionTile(strings.selectAll, Icons.Default.SelectAll, palette, Modifier.weight(1f)) { bridge.selectAll() }
            EditingActionTile(strings.cut, Icons.Default.ContentCut, palette, Modifier.weight(1f)) { bridge.cutSelected() }
            EditingActionTile(strings.copy, Icons.Default.ContentCopy, palette, Modifier.weight(1f)) { bridge.copySelected() }
            EditingActionTile(strings.paste, Icons.Default.ContentPaste, palette, Modifier.weight(1f)) { bridge.pasteText() }
        }

        // Row 2: Cursor Precision + Word/Sentence Deletion
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EditingActionTile("←", Icons.Default.KeyboardArrowLeft, palette, Modifier.weight(1f)) { bridge.moveCursorBy(-1) }
            EditingActionTile("→", Icons.Default.KeyboardArrowRight, palette, Modifier.weight(1f)) { bridge.moveCursorBy(1) }
            EditingActionTile(strings.deleteWord, Icons.AutoMirrored.Filled.Backspace, palette, Modifier.weight(1.2f)) { bridge.deleteLastWord() }
            EditingActionTile(strings.deleteSentence, Icons.Default.DeleteSweep, palette, Modifier.weight(1.2f)) { bridge.deleteLastSentence() }
        }

        // Row 3: History + Date Quick Insert
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EditingActionTile(
                label = strings.undo,
                icon = Icons.AutoMirrored.Filled.Undo,
                palette = palette,
                modifier = Modifier.weight(1f),
                enabled = bridge.canUndo()
            ) { bridge.undo() }
            EditingActionTile(
                label = strings.redo,
                icon = Icons.AutoMirrored.Filled.Redo,
                palette = palette,
                modifier = Modifier.weight(1f),
                enabled = bridge.canRedo()
            ) { bridge.redo() }
            EditingActionTile(
                label = "BS Date",
                icon = Icons.Default.CalendarToday,
                palette = palette,
                modifier = Modifier.weight(1f)
            ) {
                val (bsNp, _) = NepaliUnicodeUtils.toBikramSambat()
                bridge.commitText("$bsNp ")
            }
        }
    }
}

@Composable
private fun EditingActionTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    palette: KeyboardPalette,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        color = if (enabled) palette.keyBackground else palette.keyBackground.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.75.dp, palette.accent.copy(alpha = if (enabled) 0.28f else 0.10f)),
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) palette.accent else palette.keySubText.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) palette.keyText else palette.keySubText.copy(alpha = 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InlineLanguagePickerPanel(
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    strings: AppStrings,
    isInSystemIme: Boolean,
    onSelectLanguage: (InputLanguageMode) -> Unit,
    onSwitchSystemIme: () -> Unit,
    onOpenSettingsApp: (String) -> Unit,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PanelBackHeader(
            title = strings.switchLanguage,
            palette = palette,
            onBack = onClose,
            onResizePanel = onResizePanel
        ) {
            if (isInSystemIme) {
                OutlinedButton(
                    onClick = onSwitchSystemIme,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.height(26.dp)
                ) {
                    Text(strings.switchKeyboard, fontSize = 10.sp, color = palette.accent)
                }
            } else {
                OutlinedButton(
                    onClick = { onOpenSettingsApp("language_nepali") },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.height(26.dp)
                ) {
                    Text(strings.settings, fontSize = 10.sp, color = palette.accent)
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(InputLanguageMode.entries) { mode ->
                val selected = config.activeLanguage == mode
                Surface(
                    color = if (selected) palette.accent.copy(alpha = 0.22f) else palette.keyBackground,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 0.75.dp,
                        color = if (selected) palette.accent else palette.keySubText.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectLanguage(mode) }
                        .testTag("lang_picker_item_${mode.code}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mode.label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = palette.keyText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = mode.shortLabel,
                                fontSize = 10.sp,
                                color = palette.accent
                            )
                        }
                        if (selected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = strings.active,
                                tint = palette.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun mapInputModeToAppLanguage(mode: InputLanguageMode, currentAppLang: AppLanguage): AppLanguage {
    return when (mode) {
        InputLanguageMode.ENGLISH -> if (currentAppLang == AppLanguage.JAPANESE || currentAppLang == AppLanguage.KOREAN) {
            currentAppLang
        } else AppLanguage.ENGLISH
        InputLanguageMode.ROMANIZED_NEPALI,
        InputLanguageMode.DEVANAGARI_UNICODE,
        InputLanguageMode.TRADITIONAL_NEPALI -> AppLanguage.NEPALI
        InputLanguageMode.HINDI -> AppLanguage.HINDI
        InputLanguageMode.SPANISH -> AppLanguage.SPANISH
        InputLanguageMode.FRENCH -> AppLanguage.FRENCH
        InputLanguageMode.GERMAN -> AppLanguage.GERMAN
        InputLanguageMode.ARABIC -> AppLanguage.ARABIC
    }
}

