package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.data.FontChoice
import com.example.core.data.KeyboardConfigState
import com.example.engine.ai.TonePreset
import com.example.engine.ai.WritingAction
import com.example.engine.nepali.NepaliUnicodeUtils
import com.example.ui.AiUiState
import com.example.ui.ImeStatus
import com.example.ui.MindSparQViewModel
import kotlinx.coroutines.launch

@Composable
fun VaultPrivacyHubScreen(
    config: KeyboardConfigState,
    clipsCount: Int,
    snippetsCount: Int,
    onNavigate: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Vault, Privacy & Backup", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Encrypted local clipboard, dynamic snippets, privacy controls, and JSON backup.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                QuickModuleTile(
                    Icons.Default.ContentPaste,
                    "Smart Clipboard & Snippets",
                    "$clipsCount encrypted clips • $snippetsCount shortcuts",
                    Modifier.fillMaxWidth().testTag("hub_clipboard_tile")
                ) { onNavigate(AppRoutes.CLIPBOARD_MANAGER) }

                QuickModuleTile(
                    Icons.Default.Security,
                    "Privacy & Permissions",
                    if (config.incognitoMode) "Incognito Active" else "Hardware Keystore Shield",
                    Modifier.fillMaxWidth().testTag("hub_privacy_tile")
                ) { onNavigate(AppRoutes.PRIVACY_DASHBOARD) }

                QuickModuleTile(
                    Icons.Default.Backup,
                    "Backup, Pro Flags & Licenses",
                    "Export/Import JSON • SIL OFL Font Credits",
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
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val filteredClips = remember(clips, search, selectedCategory) {
        clips.filter { item ->
            (selectedCategory == "ALL" || item.category == selectedCategory) &&
                (search.isBlank() || item.text.contains(search, ignoreCase = true))
        }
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
                                    listOf("ALL", "TEXT", "URL", "EMAIL", "PHONE", "CODE").forEach { cat ->
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat },
                                            label = { Text(cat) }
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
                                Button(onClick = {
                                    if (shortcutInput.isNotBlank() && contentInput.isNotBlank()) {
                                        viewModel.upsertSnippet(shortcutInput, titleInput, contentInput, "Personal")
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

                    items(snippets, key = { it.id }) { snippet ->
                        val resolved = viewModel.container.clipboardManager.resolveTemplateVariables(snippet.content)
                        ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${snippet.shortcut} — ${snippet.title}", fontWeight = FontWeight.Bold)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupAboutScreen(
    viewModel: MindSparQViewModel,
    onBack: () -> Unit
) {
    val featureFlags by viewModel.featureFlags.collectAsState()
    var exportedJson by remember { mutableStateOf("") }
    var importJson by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Backup, Feature Flags & Licenses") },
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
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
