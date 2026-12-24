package com.mindsparq.keyboard.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mindsparq.keyboard.R
import com.mindsparq.keyboard.core.data.AppLanguage
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.data.LocalAppStrings
import com.mindsparq.keyboard.engine.voice.VoiceInputController
import com.mindsparq.keyboard.ime.InputContextEngine
import com.mindsparq.keyboard.ime.InputContextKind
import com.mindsparq.keyboard.ime.MindSparQKeyboardSurface
import com.mindsparq.keyboard.ui.ImeStatus
import com.mindsparq.keyboard.ui.MindSparQViewModel

object AppRoutes {
    const val WELCOME = "welcome"
    const val HOME = "home"
    const val CUSTOMIZE_HUB = "customize_hub"
    const val CUSTOMIZATION_STUDIO = "customization_studio"
    const val THEME_MANAGER = "theme_manager"
    const val FONT_MANAGER = "font_manager"
    const val LANGUAGE_NEPALI = "language_nepali"
    const val ACCESSIBILITY_EMOJI = "accessibility_emoji"
    const val AI_HUB = "ai_hub"
    const val AI_ASSISTANT = "ai_assistant"
    const val AI_PROVIDERS = "ai_providers"
    const val VOICE_SETTINGS = "voice_settings"
    const val DICTIONARY = "dictionary"
    const val VAULT_HUB = "vault_hub"
    const val CLIPBOARD_MANAGER = "clipboard_manager"
    const val PRIVACY_DASHBOARD = "privacy_dashboard"
    const val BACKUP_ABOUT = "backup_about"
}

fun openAndroidKeyboardSettings(context: Context) {
    runCatching {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        runCatching {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }
}

fun showSystemInputMethodPicker(context: Context) {
    runCatching {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }
}

private data class StartupGuideStep(
    val title: String,
    val body: String,
    val tips: List<String>,
    val icon: ImageVector
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeOnboardingScreen(
    selectedAppLanguage: AppLanguage,
    imeStatus: ImeStatus,
    onSelectAppLanguage: (AppLanguage) -> Unit,
    onRefreshStatus: () -> Unit,
    onFinishOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val steps = remember(strings) {
        listOf(
            StartupGuideStep(strings.step1Title, strings.step1Body, strings.step1Tips, Icons.Default.Keyboard),
            StartupGuideStep(strings.step2Title, strings.step2Body, strings.step2Tips, Icons.Default.Language),
            StartupGuideStep(strings.step3Title, strings.step3Body, strings.step3Tips, Icons.Default.Mic),
            StartupGuideStep(strings.step4Title, strings.step4Body, strings.step4Tips, Icons.Default.Draw),
            StartupGuideStep(strings.step5Title, strings.step5Body, strings.step5Tips, Icons.Default.Key)
        )
    }

    var currentStep by remember { mutableIntStateOf(0) }
    val step = steps[currentStep]
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        onRefreshStatus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Header with Logo + Strict Single-Language Skip Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_mindsparq_logo),
                    contentDescription = strings.appBrandTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                )
                Column {
                    Text(strings.guideTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = String.format(strings.stepFormat, currentStep + 1, steps.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            TextButton(
                onClick = onFinishOnboarding,
                modifier = Modifier.testTag("skip_onboarding_button")
            ) {
                Text(strings.skip, fontWeight = FontWeight.SemiBold)
            }
        }

        // Scrollable Step Content
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Multilingual Picker right at the start of onboarding
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(strings.chooseLanguageTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(strings.chooseLanguageSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = selectedAppLanguage == lang
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectAppLanguage(lang) },
                                    leadingIcon = if (selected) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    label = { Text(lang.nativeName) },
                                    modifier = Modifier.testTag("onboarding_lang_${lang.code}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.height(140.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_keyboard_hero),
                            contentDescription = step.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x5506282B), Color(0xE006282B))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0x33FFFFFF)
                            ) {
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .padding(10.dp)
                                        .size(28.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                ElevatedCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(step.body, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        step.tips.forEach { tip ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "• $tip",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (currentStep == 0) {
                item {
                    StepSetupCard(
                        stepNumber = "1",
                        title = strings.enableCardTitle,
                        subtitle = strings.enableCardSubtitle,
                        completed = imeStatus.isEnabled,
                        buttonLabel = if (imeStatus.isEnabled) strings.enabledLabel else strings.openKeyboardSettings,
                        testTag = "enable_keyboard_button",
                        onClick = {
                            openAndroidKeyboardSettings(context)
                            onRefreshStatus()
                        }
                    )
                }
                item {
                    StepSetupCard(
                        stepNumber = "2",
                        title = strings.switchDefaultTitle,
                        subtitle = strings.switchDefaultSubtitle,
                        completed = imeStatus.isDefault,
                        buttonLabel = if (imeStatus.isDefault) strings.selectedAsDefault else strings.chooseInputMethod,
                        testTag = "select_default_keyboard_button",
                        onClick = {
                            showSystemInputMethodPicker(context)
                            onRefreshStatus()
                        }
                    )
                }
                item {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (hasMicPermission) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Mic,
                                        contentDescription = null,
                                        tint = if (hasMicPermission) Color.White else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Microphone Permission", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (hasMicPermission) "Allowed • Voice typing ready" else "Switch ON now for voice dictation",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = hasMicPermission,
                                onCheckedChange = { enable ->
                                    if (enable) {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                modifier = Modifier.testTag("onboarding_mic_permission_switch")
                            )
                        }
                    }
                }
            }
        }

        // Bottom Progress Dots + Back / Next / Start Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                steps.indices.forEach { idx ->
                    Box(
                        modifier = Modifier
                            .size(width = if (idx == currentStep) 22.dp else 8.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx == currentStep) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                            .clickable { currentStep = idx }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (currentStep > 0) {
                    OutlinedButton(
                        onClick = { currentStep-- },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("guide_prev_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                        Text(" ${strings.back}")
                    }
                }
                if (currentStep < steps.lastIndex) {
                    Button(
                        onClick = { currentStep++ },
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("guide_next_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("${strings.next} ")
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                } else {
                    Button(
                        onClick = onFinishOnboarding,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("continue_to_dashboard_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(strings.startUsing)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepSetupCard(
    stepNumber: String,
    title: String,
    subtitle: String,
    completed: Boolean,
    buttonLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (completed) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (completed) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    } else {
                        Text(stepNumber, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            FilledTonalButton(
                onClick = onClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            ) {
                Text(buttonLabel)
            }
        }
    }
}

@Composable
fun HomeDashboardScreen(
    viewModel: MindSparQViewModel,
    config: KeyboardConfigState,
    imeStatus: ImeStatus,
    onNavigate: (String) -> Unit,
    onTriggerUpdate: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val textFieldState by viewModel.previewBridge.textFieldValue.collectAsState()
    val voiceState by viewModel.voiceState.collectAsState()
    val hasAnyKey by viewModel.hasAnyUserApiKey.collectAsState()
    val updateDownloadedReady by viewModel.updateDownloadedReady.collectAsState()
    var showEmbeddedKeyboard by remember { mutableStateOf(false) }
    var showLanguageMenu by remember { mutableStateOf(false) }
    var previewContextKind by remember { mutableStateOf(InputContextKind.NORMAL) }
    val previewFieldContext = remember(previewContextKind) {
        InputContextEngine.forPlaygroundPreview(previewContextKind)
    }

    val playgroundModes = remember {
        listOf(
            InputContextKind.NORMAL,
            InputContextKind.EMAIL,
            InputContextKind.PHONE,
            InputContextKind.PASSWORD,
            InputContextKind.DECIMAL,
            InputContextKind.URL,
            InputContextKind.OTP
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                ) {
                    Box(modifier = Modifier.height(164.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_keyboard_hero),
                            contentDescription = strings.appBrandTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xE80F172A), Color(0xCC1D4ED8))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_mindsparq_logo),
                                        contentDescription = strings.appBrandTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Column {
                                        Text(
                                            text = strings.appBrandTitle,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${strings.activePrefix}: ${config.activeLanguage.label}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFFBDF5EE),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color(0x33FFFFFF),
                                            border = BorderStroke(1.dp, Color(0x55FFFFFF)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { showLanguageMenu = true }
                                                .testTag("home_language_switcher")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.Language, contentDescription = strings.switchLanguage, tint = Color.White, modifier = Modifier.size(15.dp))
                                                Text(config.appLanguage.nativeName, color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showLanguageMenu,
                                            onDismissRequest = { showLanguageMenu = false }
                                        ) {
                                            AppLanguage.entries.forEach { lang ->
                                                DropdownMenuItem(
                                                    text = { Text(lang.nativeName) },
                                                    leadingIcon = if (config.appLanguage == lang) {
                                                        { Icon(Icons.Default.Check, contentDescription = null) }
                                                    } else null,
                                                    onClick = {
                                                        showLanguageMenu = false
                                                        viewModel.updateConfig {
                                                            it.copy(
                                                                appLanguage = lang,
                                                                activeLanguage = lang.defaultInputMode
                                                            )
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = { onNavigate(AppRoutes.AI_PROVIDERS) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("home_api_keys_header_btn")
                                    ) {
                                        Text(strings.apiKeys)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val ready = imeStatus.isEnabled && imeStatus.isDefault
                                    StatusPill(
                                        text = if (ready) "Keyboard Ready" else "Setup Needed",
                                        active = ready
                                    )
                                    if (hasAnyKey) {
                                        StatusPill(
                                            text = "AI Ready",
                                            active = true
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onNavigate(AppRoutes.WELCOME) }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("home_open_guide_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = Color(0xFFBDF5EE), modifier = Modifier.size(14.dp))
                                    Text(
                                        text = strings.guide,
                                        color = Color(0xFFBDF5EE),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (config.updateAvailable || updateDownloadedReady) {
                item {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (updateDownloadedReady) strings.updateDownloadedReady else strings.newUpdateAvailable,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = config.lastUpdateStatus,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onTriggerUpdate,
                                    modifier = Modifier.testTag("home_update_now_button")
                                ) {
                                    Text(if (updateDownloadedReady) strings.restartAndInstall else strings.updateNow)
                                }
                                FilledTonalButton(
                                    onClick = { onNavigate(AppRoutes.BACKUP_ABOUT) },
                                    modifier = Modifier.testTag("home_update_details_button")
                                ) {
                                    Text(strings.releaseAndDevInfo)
                                }
                            }
                        }
                    }
                }
            }

            if (!imeStatus.isEnabled || !imeStatus.isDefault) {
                item {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(
                                    text = if (!imeStatus.isEnabled) strings.step1SystemTitle else strings.step2DefaultTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!imeStatus.isEnabled) {
                                    Button(
                                        onClick = {
                                            openAndroidKeyboardSettings(context)
                                            viewModel.refreshImeStatus()
                                        },
                                        modifier = Modifier.testTag("home_enable_ime_btn")
                                    ) {
                                        Text(strings.enableKeyboard)
                                    }
                                }
                                FilledTonalButton(
                                    onClick = {
                                        showSystemInputMethodPicker(context)
                                        viewModel.refreshImeStatus()
                                    },
                                    modifier = Modifier.testTag("home_pick_ime_btn")
                                ) {
                                    Text(strings.switchKeyboard)
                                }
                            }
                        }
                    }
                }
            }

            // Live Interactive Keyboard Playground with Contextual Field Selector
            item {
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Keyboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(strings.livePlayground, style = MaterialTheme.typography.titleMedium)
                            }
                            FilledTonalButton(
                                onClick = { showEmbeddedKeyboard = !showEmbeddedKeyboard },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("toggle_playground_keyboard_btn")
                            ) {
                                Text(if (showEmbeddedKeyboard) strings.hideKeyboard else strings.testKeyboard)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.fieldContextLabel}:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            playgroundModes.forEach { kind ->
                                FilterChip(
                                    selected = previewContextKind == kind,
                                    onClick = {
                                        previewContextKind = kind
                                        showEmbeddedKeyboard = true
                                    },
                                    label = { Text(kind.label) },
                                    modifier = Modifier.testTag("playground_context_${kind.id}")
                                )
                            }
                        }
                        OutlinedTextField(
                            value = textFieldState,
                            onValueChange = { viewModel.previewBridge.updateFromExternalField(it) },
                            readOnly = showEmbeddedKeyboard,
                            visualTransformation = if (previewFieldContext.isPasswordField) PasswordVisualTransformation() else VisualTransformation.None,
                            label = {
                                Text(if (showEmbeddedKeyboard) strings.tapKeysHint else strings.tapTestHint)
                            },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!showEmbeddedKeyboard) showEmbeddedKeyboard = true
                                }
                                .testTag("playground_text_field")
                        )
                    }
                }
            }

            // Clean Minimal Quick Actions Grid (no duplicate module clutter)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(strings.allModules, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickModuleTile(
                            Icons.Default.Tune,
                            strings.modSizeTitle,
                            "${config.keyboardHeightDp.toInt()}dp",
                            Modifier.weight(1f).testTag("home_tile_customize")
                        ) { onNavigate(AppRoutes.CUSTOMIZATION_STUDIO) }
                        QuickModuleTile(
                            Icons.Default.Language,
                            strings.modLangTitle,
                            config.activeLanguage.label,
                            Modifier.weight(1f).testTag("home_tile_language")
                        ) { onNavigate(AppRoutes.LANGUAGE_NEPALI) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickModuleTile(
                            Icons.Default.Palette,
                            strings.modThemesTitle,
                            config.backgroundPreset.label,
                            Modifier.weight(1f).testTag("home_tile_wallpapers")
                        ) { onNavigate(AppRoutes.THEME_MANAGER) }
                        QuickModuleTile(
                            Icons.Default.Security,
                            strings.modPrivacyTitle,
                            if (config.incognitoMode) strings.modPrivacyIncognito else strings.modPrivacyShield,
                            Modifier.weight(1f).testTag("home_tile_privacy")
                        ) { onNavigate(AppRoutes.PRIVACY_DASHBOARD) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickModuleTile(
                            Icons.Default.ContentPaste,
                            strings.modClipTitle,
                            strings.modClipSub,
                            Modifier.weight(1f).testTag("home_tile_clipboard")
                        ) { onNavigate(AppRoutes.CLIPBOARD_MANAGER) }
                        QuickModuleTile(
                            Icons.Default.SystemUpdate,
                            strings.modDevUpdateTitle,
                            strings.modDevUpdateSub,
                            Modifier.weight(1f).testTag("home_tile_about_donate")
                        ) { onNavigate(AppRoutes.BACKUP_ABOUT) }
                    }
                }
            }
        }

        if (showEmbeddedKeyboard) {
            MindSparQKeyboardSurface(
                container = viewModel.container,
                config = config,
                bridge = viewModel.previewBridge,
                fieldContext = previewFieldContext,
                isSensitiveField = previewFieldContext.isSecureField,
                isPasswordField = previewFieldContext.isPasswordField,
                applySystemNavBarPadding = false,
                voiceController = viewModel.voiceController,
                voiceState = voiceState,
                onOpenSettingsApp = { route -> onNavigate(route) },
                onSwitchSystemIme = { showSystemInputMethodPicker(context) }
            )
        }
    }
}

@Composable
private fun StatusPill(text: String, active: Boolean) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) Color(0x334ADE80) else Color(0x33FBBF24)
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun QuickModuleTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
