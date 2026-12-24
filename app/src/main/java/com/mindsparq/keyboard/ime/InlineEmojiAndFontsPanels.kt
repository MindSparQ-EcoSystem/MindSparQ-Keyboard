package com.mindsparq.keyboard.ime

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindsparq.keyboard.core.data.FancyFontStyle
import com.mindsparq.keyboard.core.data.FontChoice
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.di.AppContainer
import com.mindsparq.keyboard.engine.emoji.AnimatedStickerGifGenerator
import com.mindsparq.keyboard.engine.emoji.EmojiItem
import com.mindsparq.keyboard.engine.emoji.SkinTone
import com.mindsparq.keyboard.engine.nepali.FancyFontEngine
import com.mindsparq.keyboard.ui.theme.KeyboardPalette
import com.mindsparq.keyboard.ui.theme.fontFamilyForChoice
import kotlinx.coroutines.launch

@Composable
internal fun InlineEmojiGifLogoPanel(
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
    var activeTab by remember { mutableIntStateOf(0) }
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
internal fun InlineFancyFontsPanel(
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
