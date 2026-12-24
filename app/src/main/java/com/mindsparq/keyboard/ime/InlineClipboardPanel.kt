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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.data.LocalAppStrings
import com.mindsparq.keyboard.core.data.TextSnippetEntity
import com.mindsparq.keyboard.core.di.AppContainer
import com.mindsparq.keyboard.engine.clipboard.DecryptedClipItem
import com.mindsparq.keyboard.engine.clipboard.SmartClipboardManager
import com.mindsparq.keyboard.engine.nepali.NepaliUnicodeUtils
import com.mindsparq.keyboard.ui.theme.KeyboardPalette
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private fun formatRelativeAge(createdAtMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - createdAtMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86_400L -> "${diffSec / 3600L}h ago"
        else -> "${diffSec / 86_400L}d ago"
    }
}

private fun categoryAccentColor(category: String): Color = when (category.uppercase()) {
    "URL" -> Color(0xFF2563EB)
    "EMAIL" -> Color(0xFF0284C7)
    "PHONE" -> Color(0xFF16A34A)
    "CODE" -> Color(0xFF7C3AED)
    else -> Color(0xFF64748B)
}

@Composable
fun InlineClipboardPanel(
    container: AppContainer,
    config: KeyboardConfigState,
    palette: KeyboardPalette,
    bridge: KeyboardActionBridge,
    isInSystemIme: Boolean,
    onResizePanel: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val clipboardManager = container.clipboardManager
    var clips by remember { mutableStateOf<List<DecryptedClipItem>>(emptyList()) }
    var snippets by remember { mutableStateOf<List<TextSnippetEntity>>(emptyList()) }

    LaunchedEffect(Unit) {
        clipboardManager.clipsFlow.collectLatest { clips = it }
    }
    LaunchedEffect(Unit) {
        clipboardManager.snippetsFlow.collectLatest { snippets = it }
    }

    // 0 = Recent, 1 = Snippets, 2 = Pinned
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var snippetCategory by remember { mutableStateOf("All") }
    var showNewSnippetForm by remember { mutableStateOf(false) }

    var newShortcut by remember { mutableStateOf("/") }
    var newTitle by remember { mutableStateOf("") }
    var newContent by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf("Business") }
    var panelNotice by remember { mutableStateOf<String?>(null) }

    val displayedClips = remember(clips, query, tab) {
        SmartClipboardManager.filterAndSortClips(
            clips = clips,
            query = query,
            category = if (tab == 2) "PINNED" else "ALL"
        )
    }

    val filteredSnippets = remember(snippets, snippetCategory, query) {
        SmartClipboardManager.filterSnippets(
            snippets = snippets,
            category = snippetCategory,
            query = query
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("inline_clipboard_panel"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Sleek Studio Header: Back + Recent / Pinned / Snippets + Capture + Resize
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Surface(
                color = palette.keyBackground,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClose)
                    .testTag("inline_clipboard_close")
            ) {
                Box(modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            val tabs = listOf(
                Triple(0, "Recent", "inline_clip_tab_0"),
                Triple(2, "Pinned", "inline_clip_tab_pinned"),
                Triple(1, "Snippets", "inline_clip_tab_1")
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.specialKeyBackground.copy(alpha = 0.7f))
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                tabs.forEach { (idx, label, tag) ->
                    val active = tab == idx
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) palette.accent else Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { tab = idx }
                            .testTag(tag)
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) palette.onAccent else palette.keyText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (tab != 1) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.accent.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            scope.launch {
                                clipboardManager.captureSystemClipboardIfAllowed(
                                    autoCaptureEnabled = true,
                                    incognitoMode = config.incognitoMode,
                                    retentionHours = config.clipboardRetentionHours
                                )
                                panelNotice = if (config.incognitoMode) {
                                    "Incognito active"
                                } else {
                                    "Clipboard synced"
                                }
                            }
                        }
                        .testTag("inline_clip_capture_btn")
                ) {
                    Icon(
                        Icons.Default.ContentPaste,
                        contentDescription = "Capture clipboard",
                        tint = palette.accent,
                        modifier = Modifier.padding(6.dp).size(15.dp)
                    )
                }
            } else if (!isInSystemIme) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (showNewSnippetForm) palette.accent else palette.accent.copy(alpha = 0.14f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showNewSnippetForm = !showNewSnippetForm }
                        .testTag("inline_snippet_new_toggle")
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "New snippet",
                        tint = if (showNewSnippetForm) palette.onAccent else palette.accent,
                        modifier = Modifier.padding(6.dp).size(15.dp)
                    )
                }
            }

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

        if (!isInSystemIme) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        if (tab == 1) "Search snippets or /shortcut…" else "Search saved clips…",
                        fontSize = 11.5.sp
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_clip_search")
            )
        }

        panelNotice?.let { notice ->
            Text(
                text = notice,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = palette.accent,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (tab == 0 || tab == 2) {
            if (displayedClips.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = when {
                            config.incognitoMode -> "Incognito active — clips are not saved."
                            tab == 2 -> "Pin important items to keep them handy here."
                            else -> "Copy any text to save it securely in your vault."
                        },
                        color = palette.keySubText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(displayedClips, key = { it.id }) { item ->
                        val dotColor = categoryAccentColor(item.category)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.keyBackground,
                            border = BorderStroke(
                                width = if (item.isPinned) 1.2.dp else 0.7.dp,
                                color = if (item.isPinned) palette.accent.copy(alpha = 0.65f) else palette.keySubText.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(94.dp)
                                .clickable { bridge.commitText(item.text) }
                                .testTag("inline_clip_item_${item.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = item.text,
                                    color = palette.keyText,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                        Text(
                                            text = formatRelativeAge(item.createdAt),
                                            fontSize = 9.5.sp,
                                            color = palette.keySubText,
                                            maxLines = 1
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { scope.launch { clipboardManager.togglePin(item) } },
                                            modifier = Modifier.size(24.dp).testTag("inline_clip_pin_${item.id}")
                                        ) {
                                            Icon(
                                                Icons.Default.PushPin,
                                                contentDescription = "Pin clip",
                                                tint = if (item.isPinned) palette.accent else palette.keySubText.copy(alpha = 0.6f),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { scope.launch { clipboardManager.deleteClip(item.id) } },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete clip",
                                                tint = palette.keySubText.copy(alpha = 0.6f),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Snippets Tab with clean category chips & inline creation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                (listOf("All") + SmartClipboardManager.SNIPPET_CATEGORIES).forEach { cat ->
                    FilterChip(
                        selected = snippetCategory == cat,
                        onClick = { snippetCategory = cat },
                        label = { Text(cat, fontSize = 10.sp) },
                        modifier = Modifier.testTag("inline_snippet_cat_$cat")
                    )
                }
            }

            if (showNewSnippetForm && !isInSystemIme) {
                val bsToday = remember { NepaliUnicodeUtils.toBikramSambat().first }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.keyBackground,
                    border = BorderStroke(0.8.dp, palette.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = newShortcut,
                                onValueChange = { newShortcut = it },
                                label = { Text("/shortcut", fontSize = 10.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(0.42f)
                            )
                            OutlinedTextField(
                                value = newTitle,
                                onValueChange = { newTitle = it },
                                label = { Text("Title", fontSize = 10.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(0.58f)
                            )
                        }
                        OutlinedTextField(
                            value = newContent,
                            onValueChange = { newContent = it },
                            label = { Text("Text ({{date}}, {{time}}, {{bs_date}} = $bsToday)", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (newShortcut.isNotBlank() && newContent.isNotBlank()) {
                                        scope.launch {
                                            clipboardManager.upsertSnippet(
                                                shortcut = newShortcut,
                                                title = newTitle,
                                                content = newContent,
                                                category = newCategory
                                            )
                                            newShortcut = "/"
                                            newTitle = ""
                                            newContent = ""
                                            showNewSnippetForm = false
                                            panelNotice = "Snippet saved"
                                        }
                                    }
                                }
                            ) { Text("Save", fontSize = 11.sp) }
                            OutlinedButton(onClick = { showNewSnippetForm = false }) {
                                Text("Cancel", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            if (filteredSnippets.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No snippets yet. Add shortcuts like /email or /namaste.",
                        color = palette.keySubText,
                        fontSize = 12.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredSnippets, key = { it.id }) { snippet ->
                        val resolved = clipboardManager.resolveTemplateVariables(snippet.content)
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = palette.keyBackground,
                            border = BorderStroke(0.6.dp, palette.keySubText.copy(alpha = 0.16f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { bridge.commitText(resolved) }
                                .testTag("inline_snippet_item_${snippet.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(snippet.shortcut, color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                        Text(
                                            snippet.title,
                                            color = palette.keyText,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = resolved,
                                        color = palette.keySubText,
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { scope.launch { clipboardManager.deleteSnippet(snippet.id) } },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete snippet", tint = palette.keySubText, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
