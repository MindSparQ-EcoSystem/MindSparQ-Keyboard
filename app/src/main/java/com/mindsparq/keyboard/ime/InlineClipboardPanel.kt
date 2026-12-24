package com.mindsparq.keyboard.ime

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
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
import androidx.compose.material3.TextButton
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

    var tab by remember { mutableIntStateOf(0) } // 0 = Clips, 1 = Snippets
    var query by remember { mutableStateOf("") }
    var clipCategory by remember { mutableStateOf("ALL") }
    var snippetCategory by remember { mutableStateOf("All") }
    var showNewSnippetForm by remember { mutableStateOf(false) }

    var newShortcut by remember { mutableStateOf("/") }
    var newTitle by remember { mutableStateOf("") }
    var newContent by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf("Business") }
    var panelNotice by remember { mutableStateOf<String?>(null) }

    val filteredClips = remember(clips, query, clipCategory) {
        SmartClipboardManager.filterAndSortClips(
            clips = clips,
            query = query,
            category = clipCategory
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
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Header Row: Back + Tabs + Capture / Clear / Resize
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
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        tint = palette.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(strings.back, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
                }
            }

            listOf(
                0 to "Clips (${clips.size})",
                1 to "Snippets (${snippets.size})"
            ).forEach { (idx, title) ->
                val active = tab == idx
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = if (active) palette.accent else palette.specialKeyBackground,
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { tab = idx }
                        .testTag("inline_clip_tab_$idx")
                ) {
                    Text(
                        text = title,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) palette.onAccent else palette.keyText,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            if (tab == 0) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.accent.copy(alpha = 0.16f),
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
                                    "Incognito active: capture paused"
                                } else {
                                    "Checked system clipboard"
                                }
                            }
                        }
                        .testTag("inline_clip_capture_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Default.ContentPaste,
                            contentDescription = "Capture clipboard",
                            tint = palette.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text("Capture", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
                    }
                }
                if (clips.isNotEmpty()) {
                    TextButton(
                        onClick = { scope.launch { clipboardManager.clearAllClips() } },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(strings.clear, fontSize = 10.5.sp, color = palette.keySubText)
                    }
                }
            } else if (!isInSystemIme) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (showNewSnippetForm) palette.accent else palette.accent.copy(alpha = 0.16f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showNewSnippetForm = !showNewSnippetForm }
                        .testTag("inline_snippet_new_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "New snippet",
                            tint = if (showNewSnippetForm) palette.onAccent else palette.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (showNewSnippetForm) "Hide" else "New",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (showNewSnippetForm) palette.onAccent else palette.accent
                        )
                    }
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
                        if (tab == 0) "Search encrypted clips..." else "Search snippets or /shortcut...",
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
                color = palette.accent,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (tab == 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SmartClipboardManager.CLIP_FILTER_CATEGORIES.forEach { cat ->
                    val count = when (cat) {
                        "ALL" -> clips.size
                        "PINNED" -> clips.count { it.isPinned }
                        else -> clips.count { it.category.equals(cat, ignoreCase = true) }
                    }
                    FilterChip(
                        selected = clipCategory == cat,
                        onClick = { clipCategory = cat },
                        label = { Text("$cat ($count)", fontSize = 10.sp) },
                        modifier = Modifier.testTag("inline_clip_filter_$cat")
                    )
                }
            }

            if (filteredClips.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = when {
                            config.incognitoMode -> "Incognito Mode active — new clips won't be auto-saved."
                            clipCategory == "PINNED" -> "No pinned clips yet. Tap the pin icon on any clip to keep it at the top."
                            else -> "Encrypted clipboard is empty. Copy text or tap Capture."
                        },
                        color = palette.keySubText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredClips, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = if (item.isPinned) {
                                palette.accent.copy(alpha = 0.11f)
                            } else {
                                palette.keyBackground
                            },
                            border = BorderStroke(
                                width = if (item.isPinned) 1.dp else 0.5.dp,
                                color = if (item.isPinned) palette.accent.copy(alpha = 0.45f) else palette.keySubText.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { bridge.commitText(item.text) }
                                .testTag("inline_clip_item_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = palette.specialKeyBackground
                                        ) {
                                            Text(
                                                text = item.category,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.keySubText,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                        if (item.isPinned) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = palette.accent.copy(alpha = 0.18f)
                                            ) {
                                                Text(
                                                    text = "PINNED",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = palette.accent,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = item.text,
                                        color = palette.keyText,
                                        fontSize = 12.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { scope.launch { clipboardManager.togglePin(item) } },
                                    modifier = Modifier.size(34.dp).testTag("inline_clip_pin_${item.id}")
                                ) {
                                    Icon(
                                        Icons.Default.PushPin,
                                        contentDescription = "Pin clip to top",
                                        tint = if (item.isPinned) palette.accent else palette.keySubText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboardManager.copyToSystemClipboard(item.text)
                                        panelNotice = "Copied to system clipboard"
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = "Copy clip",
                                        tint = palette.keySubText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { scope.launch { clipboardManager.deleteClip(item.id) } },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete clip",
                                        tint = palette.keySubText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Snippets Tab with Categories + Inline Creation (in-app)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                (listOf("All") + SmartClipboardManager.SNIPPET_CATEGORIES).forEach { cat ->
                    val count = if (cat == "All") snippets.size else snippets.count { it.category.equals(cat, ignoreCase = true) }
                    FilterChip(
                        selected = snippetCategory == cat,
                        onClick = { snippetCategory = cat },
                        label = { Text("$cat ($count)", fontSize = 10.sp) },
                        modifier = Modifier.testTag("inline_snippet_cat_$cat")
                    )
                }
            }

            if (showNewSnippetForm && !isInSystemIme) {
                val bsToday = remember { NepaliUnicodeUtils.toBikramSambat().first }
                Surface(
                    shape = RoundedCornerShape(11.dp),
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            SmartClipboardManager.SNIPPET_CATEGORIES.forEach { cat ->
                                FilterChip(
                                    selected = newCategory == cat,
                                    onClick = { newCategory = cat },
                                    label = { Text(cat, fontSize = 10.sp) }
                                )
                            }
                        }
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
                                            panelNotice = "Saved snippet in $newCategory"
                                        }
                                    }
                                }
                            ) {
                                Text("Save Snippet", fontSize = 11.sp)
                            }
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
                        text = "No snippets in $snippetCategory. Type /shortcut while typing or add one in Vault.",
                        color = palette.keySubText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp)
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
                            border = BorderStroke(0.5.dp, palette.keySubText.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { bridge.commitText(resolved) }
                                .testTag("inline_snippet_item_${snippet.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = snippet.shortcut,
                                            color = palette.accent,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp
                                        )
                                        Text(
                                            text = snippet.title,
                                            color = palette.keyText,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = palette.specialKeyBackground
                                        ) {
                                            Text(
                                                text = snippet.category,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.keySubText,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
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
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete snippet",
                                        tint = palette.keySubText,
                                        modifier = Modifier.size(15.dp)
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
