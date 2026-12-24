package com.mindsparq.keyboard.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mindsparq.keyboard.BuildConfig
import com.mindsparq.keyboard.R
import com.mindsparq.keyboard.core.data.DeveloperInfo
import com.mindsparq.keyboard.core.data.FontChoice
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.data.LocalAppStrings
import com.mindsparq.keyboard.engine.ai.TonePreset
import com.mindsparq.keyboard.engine.ai.WritingAction
import com.mindsparq.keyboard.engine.clipboard.SmartClipboardManager
import com.mindsparq.keyboard.engine.nepali.NepaliUnicodeUtils
import com.mindsparq.keyboard.ui.AiUiState
import com.mindsparq.keyboard.ui.ImeStatus
import com.mindsparq.keyboard.ui.MindSparQViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VaultPrivacyHubScreen(
    config: KeyboardConfigState,
    clipsCount: Int,
    snippetsCount: Int,
    onNavigate: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(strings.vaultHubTitle, style = MaterialTheme.typography.headlineMedium)
                Text(
                    strings.vaultHubSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                QuickModuleTile(
                    Icons.Default.ContentPaste,
                    strings.modClipTitle,
                    "$clipsCount • $snippetsCount",
                    Modifier.fillMaxWidth().testTag("hub_clipboard_tile")
                ) { onNavigate(AppRoutes.CLIPBOARD_MANAGER) }

                QuickModuleTile(
                    Icons.Default.Security,
                    strings.modPrivacyTitle,
                    if (config.incognitoMode) strings.modPrivacyIncognito else strings.modPrivacyShield,
                    Modifier.fillMaxWidth().testTag("hub_privacy_tile")
                ) { onNavigate(AppRoutes.PRIVACY_DASHBOARD) }

                QuickModuleTile(
                    Icons.Default.SystemUpdate,
                    strings.modDevUpdateTitle,
                    strings.modDevUpdateSub,
                    Modifier.fillMaxWidth().testTag("hub_backup_tile")
                ) { onNavigate(AppRoutes.BACKUP_ABOUT) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClipboardManagerScreen(
    viewModel: MindSparQViewModel,
    config: KeyboardConfigState,
    onBack: () -> Unit
) {
    val clips by viewModel.clips.collectAsState()
    val snippets by viewModel.snippets.collectAsState()
    val aiState by viewModel.aiState.collectAsState()
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var manualClipText by remember { mutableStateOf("") }

    var shortcutInput by remember { mutableStateOf("/greet") }
    var titleInput by remember { mutableStateOf("") }
    var contentInput by remember { mutableStateOf("") }
    var snippetCategoryInput by remember { mutableStateOf("Business") }
    var selectedSnippetCategory by remember { mutableStateOf("All") }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val filteredClips = remember(clips, search, selectedCategory) {
        SmartClipboardManager.filterAndSortClips(
            clips = clips,
            query = search,
            category = selectedCategory
        )
    }

    val filteredSnippets = remember(snippets, selectedSnippetCategory, search) {
        SmartClipboardManager.filterSnippets(
            snippets = snippets,
            category = selectedSnippetCategory,
            query = search
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Encrypted Clipboard & Snippets") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("clipboard_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Clipboard (${clips.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Snippets (${snippets.size})") })
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = search,
                                    onValueChange = { search = it },
                                    label = { Text("Search encrypted clips") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("clipboard_search_input")
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SmartClipboardManager.CLIP_FILTER_CATEGORIES.forEach { cat ->
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat },
                                            label = { Text(cat) },
                                            modifier = Modifier.testTag("vault_clip_filter_$cat")
                                        )
                                    }
                                }
                                Text("Retention Auto-Expiry", style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(24 to "24h", 72 to "72h", 168 to "7d").forEach { (hours, label) ->
                                        FilterChip(
                                            selected = config.clipboardRetentionHours == hours,
                                            onClick = { viewModel.updateConfig { it.copy(clipboardRetentionHours = hours) } },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = manualClipText,
                                        onValueChange = { manualClipText = it },
                                        label = { Text("Add note to encrypted vault") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(onClick = {
                                        if (manualClipText.isNotBlank()) {
                                            viewModel.saveClipManual(manualClipText)
                                            manualClipText = ""
                                        }
                                    }) { Text("Save") }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(onClick = {
                                        scope.launch {
                                            viewModel.container.clipboardManager.captureSystemClipboardIfAllowed(
                                                autoCaptureEnabled = true,
                                                incognitoMode = config.incognitoMode,
                                                retentionHours = config.clipboardRetentionHours
                                            )
                                            statusNotice = "Checked system clipboard (OTPs & sensitive items filtered)."
                                        }
                                    }) {
                                        Text("Capture System Clipboard")
                                    }
                                    if (clips.isNotEmpty()) {
                                        OutlinedButton(onClick = { viewModel.clearAllClips() }) {
                                            Text("Clear All")
                                        }
                                    }
                                }
                                statusNotice?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    if (aiState is AiUiState.Streaming || aiState is AiUiState.Success || aiState is AiUiState.Error) {
                        item {
                            ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Clip AI Transform Result", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    when (val st = aiState) {
                                        is AiUiState.Streaming -> Text(st.text)
                                        is AiUiState.Success -> {
                                            Text(st.text)
                                            FilledTonalButton(onClick = {
                                                viewModel.saveClipManual(st.text)
                                                statusNotice = "Saved AI output as new clip."
                                            }) {
                                                Text("Save Output as Clip")
                                            }
                                        }
                                        is AiUiState.Error -> Text(st.message, color = MaterialTheme.colorScheme.error)
                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }

                    items(filteredClips, key = { it.id }) { item ->
                        ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                        Text(
                                            "${item.category}${if (item.isPinned) " • PINNED" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Row {
                                        IconButton(onClick = { viewModel.toggleClipPin(item) }) {
                                            Icon(Icons.Default.PushPin, contentDescription = "Pin clip", tint = if (item.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { viewModel.toggleClipFavorite(item) }) {
                                            Icon(
                                                if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                contentDescription = "Favorite clip",
                                                tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = {
                                            viewModel.container.clipboardManager.copyToSystemClipboard(item.text)
                                            statusNotice = "Copied clip to system clipboard."
                                        }) {
                                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy clip")
                                        }
                                        IconButton(onClick = { viewModel.deleteClip(item.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete clip")
                                        }
                                    }
                                }
                                Text(item.text, style = MaterialTheme.typography.bodyMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        WritingAction.SUMMARIZE to "Summarize",
                                        WritingAction.TRANSLATE_TO_NEPALI to "→ नेपाली",
                                        WritingAction.REWRITE to "Rewrite",
                                        WritingAction.BULLET_CHECKLIST to "Checklist"
                                    ).forEach { (action, label) ->
                                        FilterChip(
                                            selected = false,
                                            onClick = { viewModel.runAiWriting(item.text, action, TonePreset.PROFESSIONAL) },
                                            label = { Text(label) },
                                            leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Snippets Tab
                val bsPreview = remember { NepaliUnicodeUtils.toBikramSambat() }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item {
                        ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Create Text Snippet (/shortcut)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Variables supported: {{date}}, {{time}}, {{bs_date}} (Today: ${bsPreview.first})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = shortcutInput,
                                    onValueChange = { shortcutInput = it },
                                    label = { Text("Shortcut (e.g. /sig)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = titleInput,
                                    onValueChange = { titleInput = it },
                                    label = { Text("Title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = contentInput,
                                    onValueChange = { contentInput = it },
                                    label = { Text("Template Content") },
                                    minLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("Category", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SmartClipboardManager.SNIPPET_CATEGORIES.forEach { cat ->
                                        FilterChip(
                                            selected = snippetCategoryInput == cat,
                                            onClick = { snippetCategoryInput = cat },
                                            label = { Text(cat) },
                                            modifier = Modifier.testTag("vault_snippet_create_cat_$cat")
                                        )
                                    }
                                }
                                Button(onClick = {
                                    if (shortcutInput.isNotBlank() && contentInput.isNotBlank()) {
                                        viewModel.upsertSnippet(shortcutInput, titleInput, contentInput, snippetCategoryInput)
                                        shortcutInput = "/"
                                        titleInput = ""
                                        contentInput = ""
                                    }
                                }) {
                                    Text("Save Snippet")
                                }
                            }
                        }
                    }

                    item {
                        ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Filter Snippets by Category", style = MaterialTheme.typography.titleSmall)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    (listOf("All") + SmartClipboardManager.SNIPPET_CATEGORIES).forEach { cat ->
                                        FilterChip(
                                            selected = selectedSnippetCategory == cat,
                                            onClick = { selectedSnippetCategory = cat },
                                            label = { Text(cat) },
                                            modifier = Modifier.testTag("vault_snippet_filter_$cat")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(filteredSnippets, key = { it.id }) { snippet ->
                        val resolved = viewModel.container.clipboardManager.resolveTemplateVariables(snippet.content)
                        ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                            Text(
                                                text = snippet.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text("${snippet.shortcut} — ${snippet.title}", fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(onClick = { viewModel.deleteSnippet(snippet.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete snippet")
                                    }
                                }
                                Text(resolved, style = MaterialTheme.typography.bodyMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(onClick = { viewModel.previewBridge.commitText(resolved) }) {
                                        Text("Insert to Playground")
                                    }
                                    OutlinedButton(onClick = { viewModel.container.clipboardManager.copyToSystemClipboard(resolved) }) {
                                        Text("Copy")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyDashboardScreen(
    viewModel: MindSparQViewModel,
    config: KeyboardConfigState,
    imeStatus: ImeStatus,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val voiceState by viewModel.voiceState.collectAsState()
    val hasKeystore = remember { viewModel.container.cryptoManager.isHardwareKeystoreAvailable() }
    var wipeNotice by remember { mutableStateOf<String?>(null) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.voiceController.refreshCapabilities(config.voiceLanguageTag)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Privacy Dashboard & Permissions") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("privacy_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = null)
                            Text("Zero-Trust Local Security", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Android Keystore AES-256-GCM: ${if (hasKeystore) "Hardware Active" else "Software Fallback"}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "Password, PIN, OTP, payment card patterns, and IME_FLAG_NO_PERSONALIZED_LEARNING fields are automatically shielded from prediction learning and clipboard capture.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Privacy Controls", style = MaterialTheme.typography.titleMedium)
                        PrivacySwitchRow(
                            title = "Incognito Keyboard Mode",
                            subtitle = "Pauses personal word learning and clipboard auto-capture",
                            checked = config.incognitoMode,
                            tag = "privacy_incognito_switch"
                        ) { v -> viewModel.updateConfig { it.copy(incognitoMode = v) } }

                        PrivacySwitchRow(
                            title = "Explicit AI Cloud Consent",
                            subtitle = "Allows sending text only when tapping an AI action",
                            checked = config.aiCloudConsentGranted,
                            tag = "privacy_ai_consent_switch"
                        ) { v -> viewModel.updateConfig { it.copy(aiCloudConsentGranted = v) } }

                        PrivacySwitchRow(
                            title = "Clipboard Auto-Capture",
                            subtitle = "Encrypts non-sensitive copied clips locally",
                            checked = config.clipboardAutoCapture,
                            tag = "privacy_clipboard_capture_switch"
                        ) { v -> viewModel.updateConfig { it.copy(clipboardAutoCapture = v) } }
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Permissions & System Integration", style = MaterialTheme.typography.titleMedium)
                        Text("Keyboard Enabled in Android: ${if (imeStatus.isEnabled) "Yes" else "No"}")
                        Text("Default System Keyboard: ${if (imeStatus.isDefault) "Yes" else "No"}")
                        Text("Microphone (RECORD_AUDIO): ${if (voiceState.hasMicPermission) "Granted" else "Not Granted"}")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { openAndroidKeyboardSettings(context) }) { Text("IME Settings") }
                            OutlinedButton(onClick = { showSystemInputMethodPicker(context) }) { Text("Switch IME") }
                            if (!voiceState.hasMicPermission) {
                                Button(onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }) { Text("Grant Mic") }
                            }
                        }
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Granular Data Wipe", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                viewModel.clearAllClips()
                                wipeNotice = "Cleared encrypted clipboard history."
                            }) { Text("Clear Clipboard") }
                            OutlinedButton(onClick = {
                                viewModel.clearPersonalDictionary()
                                wipeNotice = "Cleared personal dictionary."
                            }) { Text("Clear Dictionary") }
                        }
                        Button(
                            onClick = {
                                viewModel.clearAllLocalData()
                                wipeNotice = "Wiped clipboard, personal words, AI log, and recent emoji."
                            },
                            modifier = Modifier.testTag("wipe_all_data_button")
                        ) {
                            Text("Wipe All Local User Data")
                        }
                        wipeNotice?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(tag))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BackupAboutScreen(
    viewModel: MindSparQViewModel,
    onBack: () -> Unit,
    onTriggerUpdate: () -> Unit = {}
) {
    val context = LocalContext.current
    val config by viewModel.config.collectAsState()
    val featureFlags by viewModel.featureFlags.collectAsState()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
    val updateDownloadedReady by viewModel.updateDownloadedReady.collectAsState()
    var exportedJson by remember { mutableStateOf("") }
    var importJson by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf<String?>(null) }
    var developerActionNotice by remember { mutableStateOf<String?>(null) }
    var donationNotice by remember { mutableStateOf<String?>(null) }
    var selectedDonationAmount by remember { mutableStateOf<Int?>(250) }
    var selectedInquiryTopic by remember { mutableStateOf(DeveloperInfo.INQUIRY_TOPICS.first()) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }

    val formattedLastCheck = remember(config.lastUpdateCheckAtMs) {
        if (config.lastUpdateCheckAtMs <= 0L) {
            "Pending first online check"
        } else {
            val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            fmt.format(Date(config.lastUpdateCheckAtMs))
        }
    }

    if (showPrivacyPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicyDialog = false },
            icon = { Icon(Icons.Default.Policy, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Privacy Policy & Security") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "1. Zero Keystroke Tracking: MindSparQ Keyboard never uploads, logs, or sells what you type. All core typing, Nepali Unicode, gestures, handwriting, and personal dictionaries stay 100% on your device.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "2. Hardware Encryption: Clipboard vault items and optional personal AI API keys are encrypted with Android Keystore AES-256-GCM and excluded from cloud backups.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "3. Sensitive Field Shield: Password, PIN, OTP, payment card patterns, and incognito fields automatically disable predictions, learning, clipboard capture, and AI actions.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "4. Optional Cloud AI (BYOK): Text is sent over HTTPS only when you explicitly tap an AI action with your own Gemini, OpenRouter, or custom API key.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "5. Zero Ads or Third-Party Trackers: Contains no advertising SDKs, analytics trackers, or hidden third-party binaries. Update checks only fetch public version metadata from Google Play or official GitHub Releases.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "6. Microphone Permission (RECORD_AUDIO): Used strictly when you tap the mic button for voice dictation.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    showPrivacyPolicyDialog = false
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(DeveloperInfo.PRIVACY_POLICY_URL)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    }
                }) {
                    Text("Open Online")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPrivacyPolicyDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings, About & Support") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("backup_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Automatic 24-Hour Network-Aware App Update Card
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.SystemUpdate,
                                    contentDescription = "App Updates",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text("App Auto-Update (24h Online)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (config.updateAvailable || updateDownloadedReady) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            ) {
                                Text(
                                    text = if (config.updateAvailable || updateDownloadedReady) "Update Ready" else "Latest",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        PrivacySwitchRow(
                            title = "Auto-Check When Online",
                            subtitle = "Checks Google Play & official GitHub Releases automatically as soon as you go online (plus every 24h)",
                            checked = config.autoUpdateCheckEnabled,
                            tag = "auto_update_switch"
                        ) { enabled ->
                            viewModel.toggleAutoUpdateCheck(enabled)
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = config.lastUpdateStatus,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Last checked: $formattedLastCheck",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (config.updateReleaseNotes.isNotBlank()) {
                                    Text(
                                        text = config.updateReleaseNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { viewModel.checkForAppUpdatesNow() },
                                enabled = !isCheckingUpdate,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("check_updates_now_button")
                            ) {
                                if (isCheckingUpdate) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(" Checking...")
                                } else {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(" Check Now")
                                }
                            }
                            if (config.updateAvailable || updateDownloadedReady) {
                                Button(
                                    onClick = onTriggerUpdate,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("install_update_now_button")
                                ) {
                                    Text(if (updateDownloadedReady) "Restart & Install" else "Update Now")
                                }
                            }
                        }
                    }
                }
            }

            // 2. Easy Donation & Support Card (eSewa)
            if (BuildConfig.ENABLE_EXTERNAL_DONATIONS) {
                item {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF60BB46).copy(alpha = 0.18f)
                                ) {
                                    Icon(
                                        Icons.Default.Favorite,
                                        contentDescription = "Support MindSparQ",
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.padding(10.dp).size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        "Support & Donate (eSewa)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Keep MindSparQ Keyboard free, ad-free & actively updated",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text("Choose a voluntary support amount (NPR):", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DeveloperInfo.DONATION_PRESET_AMOUNTS_NPR.forEach { amount ->
                                    FilterChip(
                                        selected = selectedDonationAmount == amount,
                                        onClick = { selectedDonationAmount = amount },
                                        label = { Text("Rs. $amount") },
                                        modifier = Modifier.testTag("donate_amount_$amount")
                                    )
                                }
                                FilterChip(
                                    selected = selectedDonationAmount == null,
                                    onClick = { selectedDonationAmount = null },
                                    label = { Text("Custom") },
                                    modifier = Modifier.testTag("donate_amount_custom")
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "eSewa ID: ${DeveloperInfo.ESEWA_RAW_ID}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Phone: ${DeveloperInfo.ESEWA_NUMBER}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "${DeveloperInfo.FOUNDER} — ${DeveloperInfo.ORGANIZATION}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.container.clipboardManager.copyToSystemClipboard(DeveloperInfo.ESEWA_RAW_ID)
                                        val launched = runCatching {
                                            val launchIntent = context.packageManager.getLaunchIntentForPackage(DeveloperInfo.ESEWA_PACKAGE)
                                            if (launchIntent != null) {
                                                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                context.startActivity(launchIntent)
                                                true
                                            } else {
                                                false
                                            }
                                        }.getOrDefault(false)
                                        if (!launched) {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(DeveloperInfo.ESEWA_PLAY_STORE_URL)).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                )
                                            }
                                            donationNotice = "Copied eSewa ID (${DeveloperInfo.ESEWA_RAW_ID}). Opening eSewa on Play Store."
                                        } else {
                                            donationNotice = "Copied eSewa ID (${DeveloperInfo.ESEWA_RAW_ID}). Paste inside eSewa Send Money!"
                                        }
                                    },
                                    modifier = Modifier.testTag("dev_open_esewa_button")
                                ) {
                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" Copy & Open eSewa")
                                }
                                FilledTonalButton(
                                    onClick = {
                                        viewModel.container.clipboardManager.copyToSystemClipboard(DeveloperInfo.ESEWA_RAW_ID)
                                        donationNotice = "Copied eSewa ID: ${DeveloperInfo.ESEWA_RAW_ID}"
                                    },
                                    modifier = Modifier.testTag("dev_copy_esewa_button")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" Copy ID")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val shareText = DeveloperInfo.buildDonationShareText(selectedDonationAmount)
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Support MindSparQ AI Keyboard")
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        runCatching {
                                            context.startActivity(
                                                Intent.createChooser(sendIntent, "Share Donation Details").apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }.onFailure {
                                            viewModel.container.clipboardManager.copyToSystemClipboard(shareText)
                                            donationNotice = "Copied donation details to clipboard."
                                        }
                                    },
                                    modifier = Modifier.testTag("dev_share_donation_button")
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" Share")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val url = DeveloperInfo.buildDonationWhatsAppUrl(selectedDonationAmount)
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }.onFailure {
                                            donationNotice = "WhatsApp / Browser unavailable."
                                        }
                                    },
                                    modifier = Modifier.testTag("dev_whatsapp_donate_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" Notify on WhatsApp")
                                }
                            }

                            donationNotice?.let { notice ->
                                Text(
                                    text = notice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // 3. Developed & Supported By — MindSparQ Education and Technology
            item {
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF063A3D), Color(0xFF0E2A3F))
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_mindsparq_logo),
                                    contentDescription = "MindSparQ Developer Emblem",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Developed & Supported By",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFBDF5EE)
                                    )
                                    Text(
                                        text = DeveloperInfo.ORGANIZATION,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = DeveloperInfo.TAGLINE,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontStyle = FontStyle.Italic,
                                        color = Color(0xFFD3F2EF)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Person, contentDescription = "Founder", tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Founder: ${DeveloperInfo.FOUNDER}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.LocationOn, contentDescription = "Location", tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = DeveloperInfo.LOCATION,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Text(
                                text = DeveloperInfo.BIO,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            HorizontalDivider()

                            Text("Our Services", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                DeveloperInfo.SERVICES.forEach { service ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(service, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }

                            HorizontalDivider()

                            Text("Quick Query & Contact", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DeveloperInfo.INQUIRY_TOPICS.forEach { topic ->
                                    FilterChip(
                                        selected = selectedInquiryTopic == topic,
                                        onClick = { selectedInquiryTopic = topic },
                                        label = { Text(topic) }
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Call / WhatsApp: ${DeveloperInfo.PHONE_DISPLAY}", fontWeight = FontWeight.SemiBold)
                                    Text("eSewa: ${DeveloperInfo.ESEWA_NUMBER}", style = MaterialTheme.typography.bodyMedium)
                                    Text("Email: ${DeveloperInfo.EMAIL}", style = MaterialTheme.typography.bodyMedium)
                                    Text("Website: ${DeveloperInfo.WEBSITE_URL}", style = MaterialTheme.typography.bodyMedium)
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_DIAL, Uri.parse(DeveloperInfo.PHONE_DIAL_URI)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }.onFailure {
                                            viewModel.container.clipboardManager.copyToSystemClipboard(DeveloperInfo.PHONE_DISPLAY)
                                            developerActionNotice = "Copied phone: ${DeveloperInfo.PHONE_DISPLAY}"
                                        }
                                    },
                                    modifier = Modifier.testTag("dev_call_button")
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" Call")
                                }
                                FilledTonalButton(
                                    onClick = {
                                        val waUrl = DeveloperInfo.buildWhatsAppInquiryUrl(selectedInquiryTopic)
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }.onFailure {
                                            developerActionNotice = "No browser/WhatsApp handler found."
                                        }
                                    },
                                    modifier = Modifier.testTag("dev_whatsapp_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" WhatsApp Query")
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${DeveloperInfo.EMAIL}")).apply {
                                                    putExtra(Intent.EXTRA_SUBJECT, "MindSparQ Keyboard — $selectedInquiryTopic")
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }.onFailure {
                                            viewModel.container.clipboardManager.copyToSystemClipboard(DeveloperInfo.EMAIL)
                                            developerActionNotice = "Copied email: ${DeveloperInfo.EMAIL}"
                                        }
                                    },
                                    modifier = Modifier.testTag("dev_email_button")
                                ) {
                                    Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" Email")
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(DeveloperInfo.WEBSITE_URL)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }.onFailure {
                                            developerActionNotice = "No browser found to open website."
                                        }
                                    },
                                    modifier = Modifier.testTag("dev_website_button")
                                ) {
                                    Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" Website")
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(DeveloperInfo.GITHUB_RELEASES_URL)).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }.onFailure {
                                            developerActionNotice = "No browser found to open GitHub."
                                        }
                                    },
                                    modifier = Modifier.testTag("dev_github_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" GitHub")
                                }
                            }

                            developerActionNotice?.let { notice ->
                                Text(
                                    text = notice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Text(
                                text = DeveloperInfo.CONTACT_NOTE,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = DeveloperInfo.MOTTO,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Privacy Policy & Security Compliance
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Policy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Privacy Policy & Play Store Compliance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Zero keystroke tracking • Zero ads or analytics SDKs • Android Keystore AES-256-GCM encryption • Password/OTP auto-shield • Optional BYOK AI over HTTPS.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = { showPrivacyPolicyDialog = true },
                                modifier = Modifier.testTag("view_privacy_policy_button")
                            ) {
                                Text("View Policy")
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(DeveloperInfo.PRIVACY_POLICY_URL)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                        )
                                    }
                                }
                            ) {
                                Text("Online Policy")
                            }
                        }
                    }
                }
            }

            // 5. Settings Backup & Restore (JSON)
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Settings Backup & Restore (JSON)", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    exportedJson = viewModel.exportConfigJson()
                                    viewModel.container.clipboardManager.copyToSystemClipboard(exportedJson)
                                    statusText = "Exported configuration JSON and copied to clipboard."
                                },
                                modifier = Modifier.testTag("export_json_button")
                            ) { Text("Export & Copy JSON") }
                        }
                        if (exportedJson.isNotEmpty()) {
                            Text(exportedJson, style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedTextField(
                            value = importJson,
                            onValueChange = { importJson = it },
                            label = { Text("Paste JSON configuration to restore") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("import_json_input")
                        )
                        FilledTonalButton(
                            onClick = {
                                val res = viewModel.importConfigJson(importJson)
                                statusText = res.fold(
                                    onSuccess = { "Restored settings from JSON." },
                                    onFailure = { "Invalid JSON: ${it.localizedMessage}" }
                                )
                            },
                            modifier = Modifier.testTag("import_json_button")
                        ) { Text("Import JSON") }
                        statusText?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Core vs Optional Pro Feature Flags", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Core typing, Nepali Unicode, encrypted clipboard, and privacy controls remain unlocked forever.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        featureFlags.forEach { flag ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${flag.title} (${flag.tier})", fontWeight = FontWeight.SemiBold)
                                    Text(flag.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = flag.enabled,
                                    onCheckedChange = { enabled -> viewModel.setFeatureFlagEnabled(flag.flagKey, enabled) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("About MindSparQ AI Keyboard & Font Licenses", style = MaterialTheme.typography.titleMedium)
                        Text("Tagline: Type Smarter. Speak Faster. Create Anything.", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "System Keyboard Scope: Native Android InputMethodService + Jetpack Compose engine. Cross-platform desktop/iOS targets require platform-native IME host extensions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FontChoice.entries.forEach { font ->
                            Text("• ${font.displayName} — ${font.license}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
