package com.mindsparq.keyboard.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mindsparq.keyboard.R
import com.mindsparq.keyboard.core.data.AppLanguage
import com.mindsparq.keyboard.core.data.BackgroundPresetId
import com.mindsparq.keyboard.core.data.DayNightMode
import com.mindsparq.keyboard.core.data.FancyFontStyle
import com.mindsparq.keyboard.core.data.FontChoice
import com.mindsparq.keyboard.core.data.InputLanguageMode
import com.mindsparq.keyboard.core.data.KeySoundProfile
import com.mindsparq.keyboard.core.data.KeyboardAlignment
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.data.LocalAppStrings
import com.mindsparq.keyboard.core.data.OneHandedMode
import com.mindsparq.keyboard.core.data.ThemePresetId
import com.mindsparq.keyboard.core.data.ToolbarActionId
import com.mindsparq.keyboard.engine.emoji.SkinTone
import com.mindsparq.keyboard.engine.nepali.FancyFontEngine
import com.mindsparq.keyboard.engine.nepali.NepaliUnicodeUtils
import com.mindsparq.keyboard.engine.nepali.RomanNepaliTransliterator
import com.mindsparq.keyboard.ime.MindSparQKeyboardSurface
import com.mindsparq.keyboard.ime.TraditionalNepaliLayoutPreviewCard
import com.mindsparq.keyboard.ui.MindSparQViewModel
import com.mindsparq.keyboard.ui.theme.fontFamilyForChoice
import com.mindsparq.keyboard.ui.theme.resolveIsDarkTheme
import java.io.File
import kotlin.math.roundToInt

@Composable
fun CustomizationHubScreen(
    config: KeyboardConfigState,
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
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(strings.customizeHubTitle, style = MaterialTheme.typography.headlineMedium)
                Text(
                    strings.customizeHubSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                QuickModuleTile(
                    Icons.Default.Tune,
                    strings.modSizeTitle,
                    "${config.keyboardHeightDp.roundToInt()}dp • ${config.keyFontSizeSp.roundToInt()}sp",
                    Modifier.fillMaxWidth()
                ) {
                    onNavigate(AppRoutes.CUSTOMIZATION_STUDIO)
                }
                QuickModuleTile(
                    Icons.Default.Palette,
                    strings.modThemesTitle,
                    "${config.backgroundPreset.label} • ${config.themePreset.label}",
                    Modifier.fillMaxWidth()
                ) {
                    onNavigate(AppRoutes.THEME_MANAGER)
                }
                QuickModuleTile(
                    Icons.Default.FontDownload,
                    strings.modFontsTitle,
                    "${config.fontChoice.displayName} • ${config.fancyFontStyle.label}",
                    Modifier.fillMaxWidth()
                ) {
                    onNavigate(AppRoutes.FONT_MANAGER)
                }
                QuickModuleTile(Icons.Default.Language, strings.modLangTitle, config.activeLanguage.label, Modifier.fillMaxWidth()) {
                    onNavigate(AppRoutes.LANGUAGE_NEPALI)
                }
                QuickModuleTile(Icons.Default.EmojiEmotions, strings.modAccessTitle, strings.modAccessSub, Modifier.fillMaxWidth()) {
                    onNavigate(AppRoutes.ACCESSIBILITY_EMOJI)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomizationStudioScreen(
    viewModel: MindSparQViewModel,
    config: KeyboardConfigState,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    val voiceState by viewModel.voiceState.collectAsState()
    val strings = LocalAppStrings.current
    var showPreview by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.sizeLayoutTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("customization_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    TextButton(
                        onClick = { showPreview = !showPreview },
                        modifier = Modifier.testTag("toggle_studio_preview_btn")
                    ) {
                        Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(if (showPreview) " ${strings.hide}" else " ${strings.preview}")
                    }
                    IconButton(onClick = { viewModel.resetCustomization() }, modifier = Modifier.testTag("reset_customization_btn")) {
                        Icon(Icons.Default.RestartAlt, contentDescription = strings.resetAll)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Popup, Vibration, Sound & Feel", style = MaterialTheme.typography.titleMedium)
                            SwitchRow("iOS-Style Keypress Popup", config.keyPreviewPopupEnabled) { v ->
                                viewModel.updateConfig { it.copy(keyPreviewPopupEnabled = v) }
                            }
                            SwitchRow("Key Vibration (Haptics)", config.vibrationEnabled) { v ->
                                viewModel.updateConfig { it.copy(vibrationEnabled = v) }
                            }
                            if (config.vibrationEnabled) {
                                LabeledSlider("Vibration Strength", "${(config.hapticIntensity * 100).roundToInt()}%", config.hapticIntensity, 0.1f..1f) { v ->
                                    viewModel.updateConfig { it.copy(hapticIntensity = v) }
                                }
                            }
                            SwitchRow("Key Click Sound", config.keySoundEnabled) { v ->
                                viewModel.updateConfig { it.copy(keySoundEnabled = v) }
                            }
                            if (config.keySoundEnabled) {
                                Text("Key Sound Profile", style = MaterialTheme.typography.labelMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    KeySoundProfile.entries.forEach { profile ->
                                        FilterChip(
                                            selected = config.keySoundProfile == profile,
                                            onClick = {
                                                viewModel.container.soundEngine.playKey(profile, config.soundVolume, isSpecialKey = false)
                                                viewModel.updateConfig { it.copy(keySoundProfile = profile) }
                                            },
                                            label = { Text(profile.label) }
                                        )
                                    }
                                }
                                LabeledSlider("Sound Volume", "${(config.soundVolume * 100).roundToInt()}%", config.soundVolume, 0.1f..1f) { v ->
                                    viewModel.updateConfig { it.copy(soundVolume = v) }
                                }
                            }
                            SwitchRow("Bold Key Labels", config.boldKeyLabels) { v ->
                                viewModel.updateConfig { it.copy(boldKeyLabels = v) }
                            }
                        }
                    }
                }

                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Dimensions, Wide Keys & Container Sizing", style = MaterialTheme.typography.titleMedium)
                            LabeledSlider("Keyboard Height", "${config.keyboardHeightDp.roundToInt()} dp", config.keyboardHeightDp, 190f..460f) { v ->
                                viewModel.updateConfig { it.copy(keyboardHeightDp = v) }
                            }
                            LabeledSlider("Key Height (C, D, E, F)", "${config.keyHeightDp.roundToInt()} dp", config.keyHeightDp, 34f..76f) { v ->
                                viewModel.updateConfig { it.copy(keyHeightDp = v) }
                            }
                            LabeledSlider("Key Width Scale", "${(config.keyWidthScale * 100).roundToInt()}%", config.keyWidthScale, 0.78f..1.18f) { v ->
                                viewModel.updateConfig { it.copy(keyWidthScale = v) }
                            }
                            LabeledSlider("Key Font Size", "${config.keyFontSizeSp.roundToInt()} sp", config.keyFontSizeSp, 13f..34f) { v ->
                                viewModel.updateConfig { it.copy(keyFontSizeSp = v) }
                            }
                            LabeledSlider("Sub-Label Font Size", "${config.subLabelFontSizeSp.roundToInt()} sp", config.subLabelFontSizeSp, 7f..14f) { v ->
                                viewModel.updateConfig { it.copy(subLabelFontSizeSp = v) }
                            }
                            LabeledSlider("Action Icon Size (⇧ ⌫ ↵)", "${config.actionIconSizeDp.roundToInt()} dp", config.actionIconSizeDp, 16f..30f) { v ->
                                viewModel.updateConfig { it.copy(actionIconSizeDp = v) }
                            }
                            LabeledSlider("Toolbar Container Height", "${config.toolbarHeightDp.roundToInt()} dp", config.toolbarHeightDp, 36f..68f) { v ->
                                viewModel.updateConfig { it.copy(toolbarHeightDp = v) }
                            }
                            LabeledSlider("Toolbar Icon Size", "${config.toolbarIconSizeDp.roundToInt()} dp", config.toolbarIconSizeDp, 16f..28f) { v ->
                                viewModel.updateConfig { it.copy(toolbarIconSizeDp = v) }
                            }
                            LabeledSlider("Inline Panel Extra Height", "${config.panelExtraHeightDp.roundToInt()} dp", config.panelExtraHeightDp, -40f..120f) { v ->
                                viewModel.updateConfig { it.copy(panelExtraHeightDp = v) }
                            }
                            LabeledSlider("Grammar / AI Result Size", "${config.aiOutputFontSizeSp.roundToInt()} sp", config.aiOutputFontSizeSp, 13f..24f) { v ->
                                viewModel.updateConfig { it.copy(aiOutputFontSizeSp = v) }
                            }
                            LabeledSlider("Keyboard Width", "${(config.keyboardWidthPercent * 100).roundToInt()}%", config.keyboardWidthPercent, 0.65f..1.0f) { v ->
                                viewModel.updateConfig { it.copy(keyboardWidthPercent = v) }
                            }
                            LabeledSlider("Horizontal Margin", "${config.horizontalMarginDp.roundToInt()} dp", config.horizontalMarginDp, 0f..24f) { v ->
                                viewModel.updateConfig { it.copy(horizontalMarginDp = v) }
                            }
                            LabeledSlider("Key Spacing (Smaller = Wider)", "${config.keySpacingDp.roundToInt()} dp", config.keySpacingDp, 1f..10f) { v ->
                                viewModel.updateConfig { it.copy(keySpacingDp = v) }
                            }
                            LabeledSlider("Vertical Row Spacing", "${config.verticalSpacingDp.roundToInt()} dp", config.verticalSpacingDp, 1f..10f) { v ->
                                viewModel.updateConfig { it.copy(verticalSpacingDp = v) }
                            }
                            LabeledSlider("Key Corner Radius", "${config.keyRadiusDp.roundToInt()} dp", config.keyRadiusDp, 0f..20f) { v ->
                                viewModel.updateConfig { it.copy(keyRadiusDp = v) }
                            }
                            LabeledSlider("Board Corner Radius", "${config.keyboardRadiusDp.roundToInt()} dp", config.keyboardRadiusDp, 0f..28f) { v ->
                                viewModel.updateConfig { it.copy(keyboardRadiusDp = v) }
                            }
                            LabeledSlider("Key Opacity", "${(config.keyboardTransparency * 100).roundToInt()}%", config.keyboardTransparency, 0.45f..1.0f) { v ->
                                viewModel.updateConfig { it.copy(keyboardTransparency = v) }
                            }
                        }
                    }
                }

                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Alignment, One-Handed & Layout", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KeyboardAlignment.entries.forEach { align ->
                                    FilterChip(
                                        selected = config.alignment == align,
                                        onClick = { viewModel.updateConfig { it.copy(alignment = align) } },
                                        label = { Text(align.label) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OneHandedMode.entries.forEach { oh ->
                                    FilterChip(
                                        selected = config.oneHandedMode == oh,
                                        onClick = { viewModel.updateConfig { it.copy(oneHandedMode = oh) } },
                                        label = { Text(oh.label) }
                                    )
                                }
                            }
                            SwitchRow("Show Number Row", config.showNumberRow) { v ->
                                viewModel.updateConfig { it.copy(showNumberRow = v) }
                            }
                            SwitchRow("Split Tablet Layout", config.splitTabletLayout) { v ->
                                viewModel.updateConfig { it.copy(splitTabletLayout = v) }
                            }
                            SwitchRow(strings.floatingMode, config.floatingModeEnabled) { v ->
                                viewModel.updateConfig {
                                    it.copy(
                                        floatingModeEnabled = v,
                                        floatingOffsetXDp = if (!v) 0f else it.floatingOffsetXDp,
                                        floatingOffsetYDp = if (!v) 0f else it.floatingOffsetYDp
                                    )
                                }
                            }
                            if (config.floatingModeEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.dragToMoveHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            viewModel.updateConfig {
                                                it.copy(
                                                    floatingModeEnabled = false,
                                                    floatingOffsetXDp = 0f,
                                                    floatingOffsetYDp = 0f
                                                )
                                            }
                                        }
                                    ) {
                                        Text(strings.dockKeyboard)
                                    }
                                }
                            }
                            SwitchRow("Smart Field Layouts (Email/Phone/URL/OTP)", config.smartContextLayoutsEnabled) { v ->
                                viewModel.updateConfig { it.copy(smartContextLayoutsEnabled = v) }
                            }
                            SwitchRow("Backspace Swipe Left Deletes Word", config.backspaceSwipeWordDelete) { v ->
                                viewModel.updateConfig { it.copy(backspaceSwipeWordDelete = v) }
                            }
                            LabeledSlider(
                                "Backspace Repeat Interval",
                                "${config.backspaceRepeatIntervalMs} ms",
                                config.backspaceRepeatIntervalMs.toFloat(),
                                30f..110f
                            ) { v ->
                                viewModel.updateConfig { it.copy(backspaceRepeatIntervalMs = v.roundToInt()) }
                            }
                            SwitchRow("Key Shadows", config.keyShadowsEnabled) { v ->
                                viewModel.updateConfig { it.copy(keyShadowsEnabled = v) }
                            }
                        }
                    }
                }

                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Toolbar Shortcuts", style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val currentIds = config.enabledToolbarActions.toSet()
                                ToolbarActionId.entries
                                    .filterNot { it == ToolbarActionId.SETTINGS || it == ToolbarActionId.WRITING_TOOLS }
                                    .forEach { action ->
                                        val selected = action in currentIds
                                        FilterChip(
                                            selected = selected,
                                            onClick = {
                                                val next = if (selected && currentIds.size > 2) {
                                                    currentIds - action
                                                } else {
                                                    currentIds + action
                                                }
                                                viewModel.updateConfig {
                                                    it.copy(toolbarActionsCsv = next.joinToString(",") { a -> a.id })
                                                }
                                            },
                                            label = { Text(strings.toolbarLabels[action] ?: action.label) }
                                        )
                                    }
                            }
                        }
                    }
                }
            }

            if (showPreview) {
                MindSparQKeyboardSurface(
                    container = viewModel.container,
                    config = config,
                    bridge = viewModel.previewBridge,
                    applySystemNavBarPadding = false,
                    voiceController = viewModel.voiceController,
                    voiceState = voiceState,
                    onOpenSettingsApp = { route -> onNavigate(route) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemeManagerScreen(
    viewModel: MindSparQViewModel,
    config: KeyboardConfigState,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    val savedThemes by viewModel.savedThemes.collectAsState()
    val voiceState by viewModel.voiceState.collectAsState()
    var customName by remember { mutableStateOf("My Studio Theme") }
    var showPreview by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.saveCustomBackgroundPhoto(uri)
        }
    }

    val customPhotoBitmap = remember(config.customBgImagePath) {
        if (config.customBgImagePath.isNotBlank()) {
            val file = File(config.customBgImagePath)
            if (file.exists()) runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull() else null
        } else null
    }

    val strings = LocalAppStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.wallpapersThemesTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("theme_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    TextButton(
                        onClick = { showPreview = !showPreview },
                        modifier = Modifier.testTag("toggle_theme_preview_btn")
                    ) {
                        Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(if (showPreview) " ${strings.hide}" else " ${strings.preview}")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Trending Keyboard Wallpapers & Photo", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Set a trending backdrop or pick any photo from your gallery as your keyboard background.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.weight(1f).testTag("pick_keyboard_photo_btn")
                                ) {
                                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(" Pick Gallery Photo")
                                }
                                if (config.backgroundPreset != BackgroundPresetId.NONE) {
                                    OutlinedButton(
                                        onClick = { viewModel.updateConfig { it.copy(backgroundPreset = BackgroundPresetId.NONE, keyboardTransparency = 1.0f) } },
                                        modifier = Modifier.testTag("clear_wallpaper_btn")
                                    ) {
                                        Text("Remove")
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BackgroundPresetId.entries.forEach { preset ->
                                    if (preset == BackgroundPresetId.CUSTOM_PHOTO && customPhotoBitmap == null) return@forEach
                                    val selected = config.backgroundPreset == preset
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(96.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                viewModel.updateConfig {
                                                    it.copy(
                                                        backgroundPreset = preset,
                                                        keyboardTransparency = if (preset == BackgroundPresetId.NONE) 1.0f else it.keyboardTransparency.coerceAtMost(0.88f)
                                                    )
                                                }
                                            }
                                            .padding(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(58.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                        ) {
                                            when (preset) {
                                                BackgroundPresetId.HIMALAYA_AURORA -> Image(
                                                    painter = painterResource(id = R.drawable.img_bg_himalaya_aurora),
                                                    contentDescription = preset.label,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                BackgroundPresetId.CYBER_NEON -> Image(
                                                    painter = painterResource(id = R.drawable.img_bg_cyber_neon),
                                                    contentDescription = preset.label,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                BackgroundPresetId.WARM_SILK -> Image(
                                                    painter = painterResource(id = R.drawable.img_bg_warm_silk),
                                                    contentDescription = preset.label,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                BackgroundPresetId.GRADIENT_OCEAN -> Box(
                                                    modifier = Modifier.fillMaxSize().background(
                                                        Brush.linearGradient(listOf(Color(0xFF0A3D62), Color(0xFF0B7A75)))
                                                    )
                                                )
                                                BackgroundPresetId.GRADIENT_SUNSET -> Box(
                                                    modifier = Modifier.fillMaxSize().background(
                                                        Brush.linearGradient(listOf(Color(0xFF881337), Color(0xFFD97706)))
                                                    )
                                                )
                                                BackgroundPresetId.CUSTOM_PHOTO -> customPhotoBitmap?.let { bmp ->
                                                    Image(
                                                        bitmap = bmp.asImageBitmap(),
                                                        contentDescription = preset.label,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                BackgroundPresetId.NONE -> Box(
                                                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text("Solid", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }
                            }

                            if (config.backgroundPreset != BackgroundPresetId.NONE) {
                                LabeledSlider(
                                    "Background Dark Dim",
                                    "${(config.backgroundDimAlpha * 100).roundToInt()}%",
                                    config.backgroundDimAlpha,
                                    0f..0.75f
                                ) { v ->
                                    viewModel.updateConfig { it.copy(backgroundDimAlpha = v) }
                                }
                                LabeledSlider(
                                    "Key Cap Opacity",
                                    "${(config.keyboardTransparency * 100).roundToInt()}%",
                                    config.keyboardTransparency,
                                    0.45f..1.0f
                                ) { v ->
                                    viewModel.updateConfig { it.copy(keyboardTransparency = v) }
                                }
                            }
                        }
                    }
                }

                item {
                    val isDarkActive = resolveIsDarkTheme(config, isSystemInDarkTheme())
                    ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.dayNightSectionTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (isDarkActive) strings.activeNightLabel else strings.activeDayLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DayNightMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = config.dayNightMode == mode,
                                        onClick = { viewModel.updateConfig { it.copy(dayNightMode = mode) } },
                                        label = { Text(mode.label) },
                                        modifier = Modifier.testTag("day_night_mode_${mode.id}")
                                    )
                                }
                            }
                            Text("Preset Color Themes", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemePresetId.entries.forEach { preset ->
                                    FilterChip(
                                        selected = config.themePreset == preset,
                                        onClick = { viewModel.updateConfig { it.copy(themePreset = preset) } },
                                        label = { Text(preset.label) }
                                    )
                                }
                            }
                            SwitchRow("Auto-switch Dark Theme at Night", config.dayNightAutoSwitch) { v ->
                                viewModel.updateConfig { it.copy(dayNightAutoSwitch = v) }
                            }
                        }
                    }
                }

                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Custom Theme Builder", style = MaterialTheme.typography.titleMedium)
                            val accentSwatches = listOf(0xFF0B7A75, 0xFF15803D, 0xFF1D6FE8, 0xFF7C3AED, 0xFFE11D48, 0xFFD97706)
                            Text("Accent Color", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                accentSwatches.forEach { hex ->
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .border(
                                                width = if (config.customAccentColor == hex) 3.dp else 1.dp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                viewModel.updateConfig {
                                                    it.copy(themePreset = ThemePresetId.CUSTOM, customAccentColor = hex)
                                                }
                                            }
                                    )
                                }
                            }

                            val bgSwatches = listOf(0xFFF3F7F8, 0xFFFFFFFF, 0xFF0F1923, 0xFF000000, 0xFFE8F4EC)
                            Text("Board & Key Surface", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                bgSwatches.forEach { hex ->
                                    val isDarkBg = hex == 0xFF0F1923 || hex == 0xFF000000
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            .clickable {
                                                viewModel.updateConfig {
                                                    it.copy(
                                                        themePreset = ThemePresetId.CUSTOM,
                                                        customBgColor = hex,
                                                        customKeyBgColor = if (isDarkBg) 0xFF1E2D3B else 0xFFFFFFFF,
                                                        customKeyTextColor = if (isDarkBg) 0xFFEAF3F6 else 0xFF0E2A2F
                                                    )
                                                }
                                            }
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = customName,
                                    onValueChange = { customName = it },
                                    label = { Text("Theme Name") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(onClick = { viewModel.saveCustomTheme(customName) }) {
                                    Text("Save")
                                }
                            }
                        }
                    }
                }

                if (savedThemes.isNotEmpty()) {
                    items(savedThemes, key = { it.id }) { theme ->
                        ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(theme.name, style = MaterialTheme.typography.titleMedium)
                                    Text("Radius ${theme.keyRadiusDp.roundToInt()}dp", style = MaterialTheme.typography.bodyMedium)
                                }
                                Row {
                                    OutlinedButton(onClick = { viewModel.applySavedTheme(theme) }) { Text("Apply") }
                                    IconButton(onClick = { viewModel.deleteSavedTheme(theme.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Theme")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showPreview) {
                MindSparQKeyboardSurface(
                    container = viewModel.container,
                    config = config,
                    bridge = viewModel.previewBridge,
                    applySystemNavBarPadding = false,
                    voiceController = viewModel.voiceController,
                    voiceState = voiceState,
                    onOpenSettingsApp = { route -> onNavigate(route) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FontManagerScreen(
    viewModel: MindSparQViewModel,
    config: KeyboardConfigState,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    val voiceState by viewModel.voiceState.collectAsState()
    val strings = LocalAppStrings.current
    var showPreview by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.fontsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("font_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    TextButton(
                        onClick = { showPreview = !showPreview },
                        modifier = Modifier.testTag("toggle_font_preview_btn")
                    ) {
                        Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(if (showPreview) " ${strings.hide}" else " ${strings.preview}")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Typography & Size (${config.fontChoice.displayName})", style = MaterialTheme.typography.titleMedium)
                            val ff = fontFamilyForChoice(config.fontChoice)
                            Text(
                                text = "नमस्ते! ${FancyFontEngine.stylize("MindSparQ AI Keyboard", config.fancyFontStyle)} — तपाईंलाई कस्तो छ?",
                                fontFamily = ff,
                                fontSize = config.keyFontSizeSp.sp,
                                fontWeight = if (config.boldKeyLabels) FontWeight.Bold else FontWeight.Normal
                            )
                            LabeledSlider("Key Label Size", "${config.keyFontSizeSp.roundToInt()} sp", config.keyFontSizeSp, 13f..34f) { v ->
                                viewModel.updateConfig { it.copy(keyFontSizeSp = v) }
                            }
                            LabeledSlider("AI / Grammar Result Size", "${config.aiOutputFontSizeSp.roundToInt()} sp", config.aiOutputFontSizeSp, 13f..24f) { v ->
                                viewModel.updateConfig { it.copy(aiOutputFontSizeSp = v) }
                            }
                            SwitchRow("Bold Key Labels", config.boldKeyLabels) { v ->
                                viewModel.updateConfig { it.copy(boldKeyLabels = v) }
                            }
                        }
                    }
                }

                item {
                    ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Designer Typing Fonts (WhatsApp / Instagram / Facebook)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Active style transforms typed English letters live in any app. You can also switch directly from the 'Fonts' button on the keyboard toolbar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FancyFontStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = config.fancyFontStyle == style,
                                        onClick = { viewModel.updateConfig { it.copy(fancyFontStyle = style) } },
                                        label = { Text("${style.label}: ${style.sample}") },
                                        modifier = Modifier.testTag("fancy_font_${style.id}")
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        "${FontChoice.entries.size} Keycap & UI Fonts",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)
                    )
                }

                items(FontChoice.entries) { font ->
                    val selected = config.fontChoice == font
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .clickable { viewModel.updateConfig { it.copy(fontChoice = font) } }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(font.displayName, fontFamily = fontFamilyForChoice(font), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Sample: नमस्ते Abc • ${if (font.supportsDevanagari) "Devanagari + Latin" else "Latin / Designer"}",
                                    fontFamily = fontFamilyForChoice(font),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilterChip(selected = selected, onClick = { viewModel.updateConfig { it.copy(fontChoice = font) } }, label = {
                                Text(if (selected) "Active" else "Select")
                            })
                        }
                    }
                }
            }

            if (showPreview) {
                MindSparQKeyboardSurface(
                    container = viewModel.container,
                    config = config,
                    bridge = viewModel.previewBridge,
                    applySystemNavBarPadding = false,
                    voiceController = viewModel.voiceController,
                    voiceState = voiceState,
                    onOpenSettingsApp = { route -> onNavigate(route) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LanguageNepaliSettingsScreen(
    viewModel: MindSparQViewModel,
    config: KeyboardConfigState,
    onBack: () -> Unit
) {
    val personalWords by viewModel.personalWords.collectAsState()
    val strings = LocalAppStrings.current
    var romanSample by remember { mutableStateOf("namaste tapailai kasto chha ma office jadai chhu today") }
    val transliterated = remember(romanSample, config.mixedNepaliEnglish) {
        RomanNepaliTransliterator.transliterateSentence(romanSample, config.mixedNepaliEnglish)
    }
    val (bsNp, bsEn) = remember { NepaliUnicodeUtils.toBikramSambat() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.languagesSettingsTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back) }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.chooseLanguageTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            strings.chooseLanguageSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = config.appLanguage == lang,
                                    onClick = {
                                        viewModel.updateConfig {
                                            it.copy(
                                                appLanguage = lang,
                                                activeLanguage = lang.defaultInputMode
                                            )
                                        }
                                    },
                                    label = { Text(lang.nativeName) }
                                )
                            }
                        }
                        SwitchRow(strings.syncUiWithKeyboardLabel, config.syncUiWithKeyboardLanguage) { v ->
                            viewModel.updateConfig { it.copy(syncUiWithKeyboardLanguage = v) }
                        }
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.switchLanguage, style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            InputLanguageMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = config.activeLanguage == mode,
                                    onClick = { viewModel.updateConfig { it.copy(activeLanguage = mode) } },
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                        SwitchRow("Mixed Nepali + English Typing", config.mixedNepaliEnglish) { v ->
                            viewModel.updateConfig { it.copy(mixedNepaliEnglish = v) }
                        }
                        SwitchRow("Nepali Numerals (०–९) in Devanagari", config.useNepaliNumeralsInDevanagari) { v ->
                            viewModel.updateConfig { it.copy(useNepaliNumeralsInDevanagari = v) }
                        }
                        Text("Today's Bikram Sambat (/bsdate): $bsNp ($bsEn)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            item {
                TraditionalNepaliLayoutPreviewCard(
                    useNepaliDigits = config.useNepaliNumeralsInDevanagari,
                    showNumberRow = config.showNumberRow,
                    isActiveMode = config.activeLanguage == InputLanguageMode.TRADITIONAL_NEPALI,
                    onActivateLayout = {
                        viewModel.updateConfig { it.copy(activeLanguage = InputLanguageMode.TRADITIONAL_NEPALI) }
                    }
                )
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Live Romanized Nepali Tester", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = romanSample,
                            onValueChange = { romanSample = it },
                            label = { Text("Romanized input") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Devanagari Output:", style = MaterialTheme.typography.labelMedium)
                        Text(transliterated, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Typing Intelligence", style = MaterialTheme.typography.titleMedium)
                        SwitchRow("Auto-Capitalization", config.autoCapitalization) { v -> viewModel.updateConfig { it.copy(autoCapitalization = v) } }
                        SwitchRow("Auto-Punctuation (Double Space)", config.autoPunctuation) { v -> viewModel.updateConfig { it.copy(autoPunctuation = v) } }
                        SwitchRow("Auto-Correction", config.autoCorrection) { v -> viewModel.updateConfig { it.copy(autoCorrection = v) } }
                        SwitchRow("Word & Next-Word Predictions", config.showPredictions) { v -> viewModel.updateConfig { it.copy(showPredictions = v) } }
                        SwitchRow("Glide / Swipe Typing", config.swipeTypingEnabled) { v -> viewModel.updateConfig { it.copy(swipeTypingEnabled = v) } }
                        SwitchRow("Spacebar Cursor Drag", config.spacebarCursorControl) { v -> viewModel.updateConfig { it.copy(spacebarCursorControl = v) } }
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Personal Dictionary (${personalWords.size})", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = { viewModel.clearPersonalDictionary() }) { Text("Clear") }
                        }
                        if (personalWords.isEmpty()) {
                            Text("Words you type outside sensitive fields are learned locally here.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                personalWords.take(24).forEach { w ->
                                    FilterChip(selected = false, onClick = {}, label = { Text("${w.word} (${w.frequency})") })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccessibilityEmojiScreen(
    viewModel: MindSparQViewModel,
    config: KeyboardConfigState,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.accessEmojiTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back) }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Popup, Vibration, Sound & Contrast", style = MaterialTheme.typography.titleMedium)
                        SwitchRow("iOS-Style Keypress Popup", config.keyPreviewPopupEnabled) { v -> viewModel.updateConfig { it.copy(keyPreviewPopupEnabled = v) } }
                        SwitchRow("Key Vibration (Haptics)", config.vibrationEnabled) { v -> viewModel.updateConfig { it.copy(vibrationEnabled = v) } }
                        if (config.vibrationEnabled) {
                            LabeledSlider("Haptic Intensity", "${(config.hapticIntensity * 100).roundToInt()}%", config.hapticIntensity, 0.1f..1f) { v ->
                                viewModel.updateConfig { it.copy(hapticIntensity = v) }
                            }
                        }
                        SwitchRow("Key Click Sound", config.keySoundEnabled) { v -> viewModel.updateConfig { it.copy(keySoundEnabled = v) } }
                        if (config.keySoundEnabled) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                KeySoundProfile.entries.forEach { profile ->
                                    FilterChip(
                                        selected = config.keySoundProfile == profile,
                                        onClick = {
                                            viewModel.container.soundEngine.playKey(profile, config.soundVolume, isSpecialKey = false)
                                            viewModel.updateConfig { it.copy(keySoundProfile = profile) }
                                        },
                                        label = { Text(profile.label) }
                                    )
                                }
                            }
                        }
                        SwitchRow("High Contrast Key Borders", config.highContrastKeys) { v -> viewModel.updateConfig { it.copy(highContrastKeys = v) } }
                        SwitchRow("Reduced Motion", config.reducedMotion) { v -> viewModel.updateConfig { it.copy(reducedMotion = v) } }
                    }
                }
            }

            item {
                ElevatedCard(modifier = Modifier.fillMaxWidth().widthIn(max = 680.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Default Emoji Skin Tone", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SkinTone.entries.forEach { tone ->
                                FilterChip(
                                    selected = config.defaultSkinTone == tone.modifier,
                                    onClick = { viewModel.updateConfig { it.copy(defaultSkinTone = tone.modifier) } },
                                    label = { Text("${if (tone == SkinTone.NONE) "✋" else "✋${tone.modifier}"} ${tone.label}") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
