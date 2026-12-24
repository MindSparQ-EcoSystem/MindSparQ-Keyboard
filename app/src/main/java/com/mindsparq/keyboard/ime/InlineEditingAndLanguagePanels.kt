package com.mindsparq.keyboard.ime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.LastPage
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindsparq.keyboard.core.data.AppLanguage
import com.mindsparq.keyboard.core.data.AppStrings
import com.mindsparq.keyboard.core.data.InputLanguageMode
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.di.AppContainer
import com.mindsparq.keyboard.engine.nepali.NepaliUnicodeUtils
import com.mindsparq.keyboard.ui.theme.KeyboardPalette
import kotlinx.coroutines.launch

@Composable
internal fun InlineEditingPanel(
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
                    scope.launch {
                        container.preferences.update {
                            val enable = !it.floatingModeEnabled
                            it.copy(
                                floatingModeEnabled = enable,
                                floatingOffsetXDp = if (!enable) 0f else it.floatingOffsetXDp,
                                floatingOffsetYDp = if (!enable) 0f else it.floatingOffsetYDp
                            )
                        }
                    }
                },
                leadingIcon = { Icon(Icons.Default.CloseFullscreen, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = { Text(strings.floatingMode, fontSize = 10.sp) }
            )
        }

        // Row 1: Selection & Clipboard
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EditingActionTile(strings.selectAll, Icons.Default.SelectAll, palette, Modifier.weight(1f)) { bridge.selectAll() }
            EditingActionTile(strings.cut, Icons.Default.ContentCut, palette, Modifier.weight(1f)) { bridge.cutSelected() }
            EditingActionTile(strings.copy, Icons.Default.ContentCopy, palette, Modifier.weight(1f)) { bridge.copySelected() }
            EditingActionTile(strings.paste, Icons.Default.ContentPaste, palette, Modifier.weight(1f)) { bridge.pasteText() }
        }

        // Row 2: Precision Cursor Navigation (Line Start / Prev / Next / Line End)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EditingActionTile("⇤", Icons.Default.FirstPage, palette, Modifier.weight(1f)) { bridge.moveCursorToLineStart() }
            EditingActionTile("←", Icons.AutoMirrored.Filled.KeyboardArrowLeft, palette, Modifier.weight(1f)) { bridge.moveCursorBy(-1) }
            EditingActionTile("→", Icons.AutoMirrored.Filled.KeyboardArrowRight, palette, Modifier.weight(1f)) { bridge.moveCursorBy(1) }
            EditingActionTile("⇥", Icons.AutoMirrored.Filled.LastPage, palette, Modifier.weight(1f)) { bridge.moveCursorToLineEnd() }
        }

        // Row 3: Word Jump, Undo, Redo & Forward Delete
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EditingActionTile("Word", Icons.Default.FastRewind, palette, Modifier.weight(1f)) { bridge.moveCursorByWord(-1) }
            EditingActionTile("Word", Icons.Default.FastForward, palette, Modifier.weight(1f)) { bridge.moveCursorByWord(1) }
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
        }

        // Row 4: Smart Deletion & Date Quick Insert
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EditingActionTile("⌦", Icons.Default.DeleteOutline, palette, Modifier.weight(0.9f)) { bridge.deleteForwardGrapheme() }
            EditingActionTile(strings.deleteWord, Icons.AutoMirrored.Filled.Backspace, palette, Modifier.weight(1.1f)) { bridge.deleteLastWord() }
            EditingActionTile(strings.deleteSentence, Icons.Default.DeleteSweep, palette, Modifier.weight(1.1f)) { bridge.deleteLastSentence() }
            EditingActionTile(
                label = "BS Date",
                icon = Icons.Default.CalendarToday,
                palette = palette,
                modifier = Modifier.weight(0.9f)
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
    icon: ImageVector,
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
internal fun InlineLanguagePickerPanel(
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

internal fun mapInputModeToAppLanguage(mode: InputLanguageMode, currentAppLang: AppLanguage): AppLanguage {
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
        InputLanguageMode.AI_ASSISTANT -> AppLanguage.ENGLISH
    }
}
