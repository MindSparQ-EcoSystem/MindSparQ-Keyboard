package com.mindsparq.keyboard.ime

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindsparq.keyboard.core.data.AppStrings
import com.mindsparq.keyboard.core.data.FancyFontStyle
import com.mindsparq.keyboard.core.data.InputLanguageMode
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.data.LocalAppStrings
import com.mindsparq.keyboard.core.data.ToolbarActionId
import com.mindsparq.keyboard.engine.nepali.WordRelations
import com.mindsparq.keyboard.engine.nepali.WordSuggestion
import com.mindsparq.keyboard.ui.theme.KeyboardPalette

@Composable
internal fun FloatingKeyboardDragBar(
    palette: KeyboardPalette,
    strings: AppStrings,
    onDragDeltaPx: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onDoubleTapReset: () -> Unit,
    onDock: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .background(palette.toolbarBackground.copy(alpha = 0.96f))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = strings.dragToMoveHint,
            fontSize = 9.5.sp,
            color = palette.keySubText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .width(76.dp)
                .height(24.dp)
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { onDoubleTapReset() })
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = { onDragEnd() },
                        onDragCancel = { onDragEnd() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            onDragDeltaPx(dragAmount.x, dragAmount.y)
                        }
                    )
                }
                .testTag("floating_drag_handle"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.65f))
            )
        }
        Row(
            modifier = Modifier
                .weight(1f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = palette.accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onDock)
                    .testTag("floating_dock_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = strings.dockKeyboard,
                        tint = palette.accent,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = strings.dockKeyboard,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent
                    )
                }
            }
        }
    }
}

@Composable
internal fun SmartToolbarRow(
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
                    val enabled = !(isSensitiveField && (
                        action == ToolbarActionId.AI_ASSISTANT ||
                            action == ToolbarActionId.WRITING_TOOLS ||
                            action == ToolbarActionId.TRANSLATE ||
                            action == ToolbarActionId.VOICE ||
                            action == ToolbarActionId.CLIPBOARD
                        ))
                    Box(
                        modifier = Modifier
                            .height(chipHeight)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) palette.accent.copy(alpha = 0.20f) else palette.toolbarBackground)
                            .clickable(enabled = enabled) { onAction(action) }
                            .padding(horizontal = if (selected) chipPadH else (chipPadH * 0.9f).coerceAtLeast(8.dp))
                            .testTag("toolbar_${action.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = icon,
                                contentDescription = actionLabel,
                                tint = if (!enabled) palette.keySubText.copy(alpha = 0.35f)
                                else if (selected) palette.accent else palette.keyText.copy(alpha = 0.88f),
                                modifier = Modifier.size(iconSize)
                            )
                            if (selected) {
                                Text(
                                    text = actionLabel,
                                    fontSize = labelSize,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.accent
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
internal fun PredictionStrip(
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
    recentClipText: String? = null,
    sentencePredictions: List<String> = emptyList(),
    wordRelations: WordRelations? = null,
    canRunAiPredict: Boolean = false,
    isLoadingAiPredict: Boolean = false,
    onRequestAiPredict: () -> Unit = {},
    onSelectSentencePrediction: (String) -> Unit = {},
    onReplaceWithRelatedWord: (String) -> Unit = {},
    onPasteRecentClip: () -> Unit = {},
    onDismissRecentClip: () -> Unit = {},
    onOpenLanguagePicker: () -> Unit,
    onOpenFancyFonts: () -> Unit,
    onSelectContextChip: (String) -> Unit,
    onSelectMath: (String) -> Unit,
    onSelectSuggestion: (WordSuggestion) -> Unit,
    onSelectEmojiCombo: (String) -> Unit
) {
    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.boardBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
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
                            .background(palette.accent.copy(alpha = 0.14f))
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
                        if (!recentClipText.isNullOrBlank()) {
                            item(key = "smart_paste_pill") {
                                val preview = recentClipText.replace('\n', ' ').trim().let {
                                    if (it.length > 22) it.take(22) + "…" else it
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.accent.copy(alpha = 0.18f))
                                        .clickable(onClick = onPasteRecentClip)
                                        .padding(start = 8.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                                        .testTag("smart_paste_suggestion_pill"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentPaste,
                                        contentDescription = "Paste recent clip",
                                        tint = palette.accent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = preview,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "×",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accent.copy(alpha = 0.78f),
                                        modifier = Modifier
                                            .clickable(onClick = onDismissRecentClip)
                                            .padding(horizontal = 3.dp)
                                    )
                                }
                            }
                        }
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
                        items(sentencePredictions) { phrase ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.accent.copy(alpha = 0.14f))
                                    .clickable { onSelectSentencePrediction(phrase) }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                                    .testTag("sentence_prediction_chip"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = phrase,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.keyText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (canRunAiPredict) {
                            item(key = "ai_predict_btn") {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.accent)
                                        .clickable(enabled = !isLoadingAiPredict, onClick = onRequestAiPredict)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("ai_sentence_predict_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "Predict sentence with AI",
                                        tint = palette.onAccent,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = if (isLoadingAiPredict) "…" else "AI",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.onAccent
                                    )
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
                        items(suggestions.take(3)) { sug ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (sug.isAutocorrect) palette.accent.copy(alpha = 0.20f)
                                        else palette.keyBackground.copy(alpha = 0.9f)
                                    )
                                    .clickable { onSelectSuggestion(sug) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = sug.word,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (sug.isAutocorrect) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (sug.isAutocorrect) palette.accent else palette.keyText
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact secondary Synonym (≈) & Antonym (≠) bar shown only when the user typed a known word
        if (!isPasswordField && !isSensitiveField && !incognitoMode && wordRelations != null) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(27.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(wordRelations.synonyms.take(3)) { syn ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.accent.copy(alpha = 0.12f))
                            .clickable { onReplaceWithRelatedWord(syn) }
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                            .testTag("synonym_chip_$syn")
                    ) {
                        Text(
                            text = "≈ $syn",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.accent,
                            maxLines = 1
                        )
                    }
                }
                items(wordRelations.antonyms.take(2)) { ant ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.specialKeyBackground.copy(alpha = 0.9f))
                            .clickable { onReplaceWithRelatedWord(ant) }
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                            .testTag("antonym_chip_$ant")
                    ) {
                        Text(
                            text = "≠ $ant",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.keySubText,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PanelBackHeader(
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
