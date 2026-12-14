package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.HelpOutline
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
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.data.KeyboardConfigState
import com.example.engine.voice.VoiceInputController
import com.example.ime.MindSparQKeyboardSurface
import com.example.ui.ImeStatus
import com.example.ui.MindSparQViewModel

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
    val stepTitle: String,
    val nepaliTitle: String,
    val englishHint: String,
    val nepaliHint: String,
    val tips: List<String>,
    val icon: ImageVector
)

@Composable
fun WelcomeOnboardingScreen(
    imeStatus: ImeStatus,
    onRefreshStatus: () -> Unit,
    onFinishOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val steps = remember {
        listOf(
            StartupGuideStep(
                stepTitle = "Step 1: Activate MindSparQ Keyboard",
                nepaliTitle = "चरण १: पहिला किबोर्ड अन (Enable) र डिफल्ट छान्नुहोस्",
                englishHint = "Enable MindSparQ in Android Keyboard Settings, then switch your default input method.",
                nepaliHint = "सबै एपमा किबोर्ड चलाउन पहिला तलको बटनबाट MindSparQ अन गर्नुहोस्, अनि डिफल्ट किबोर्डमा छान्नुहोस्।",
                tips = listOf(
                    "1. Tap 'Open Keyboard Settings' and switch ON MindSparQ.",
                    "2. Tap 'Choose Input Method' and select MindSparQ AI.",
                    "तपाईं चाहनुहुन्छ भने माथिको 'Skip' थिचेर सिधै अगाडि बढ्न सक्नुहुन्छ।"
                ),
                icon = Icons.Default.Keyboard
            ),
            StartupGuideStep(
                stepTitle = "Step 2: Nepali, Romanized & English Typing",
                nepaliTitle = "चरण २: नेपाली र English सहजै टाइप गर्नुहोस्",
                englishHint = "Switch between English (EN), Romanized Nepali (ने), and Devanagari (नेपाली) in one tap.",
                nepaliHint = "किबोर्डको भाषा बटन थिचेर EN, Romanized (namaste → नमस्ते), वा नेपाली लेआउटमा स्विच गर्नुहोस्।",
                tips = listOf(
                    "Romanized Nepali: 'namaste' लेख्दा 'नमस्ते', 'kasto chha' लेख्दा 'कस्तो छ' बन्छ।",
                    "Swipe Spacebar left/right to move cursor accurately.",
                    "Long-press keys for extra symbols, Nepali numbers & accents."
                ),
                icon = Icons.Default.Language
            ),
            StartupGuideStep(
                stepTitle = "Step 3: Automatic Voice Typing (NE • HI • EN)",
                nepaliTitle = "चरण ३: नेपाली, हिन्दी र English अटो भ्वाइस टाइपिङ",
                englishHint = "Tap the Mic icon in the toolbar. Auto mode recognizes Nepali, Hindi, or English naturally.",
                nepaliHint = "माइक आइकन थिचेर नेपाली, हिन्दी वा English जे बोले पनि अटोमेटिक बुझेर त्यही भाषामा लेख्छ।",
                tips = listOf(
                    "Default mode is 'Auto' — no need to switch languages before speaking!",
                    "Voice commands: 'नयाँ अनुच्छेद', 'अन्तिम शब्द मेटाऊ', 'New paragraph'.",
                    "Switch to 'S-Pen Pad' directly inside the Voice panel anytime."
                ),
                icon = Icons.Default.Mic
            ),
            StartupGuideStep(
                stepTitle = "Step 4: S-Pen & Handwriting Pad",
                nepaliTitle = "चरण ४: S-Pen र हातले लेख्ने (Handwriting) सुविधा",
                englishHint = "Tap 'S-Pen' on the keyboard toolbar to draw English, numbers, or नेपाली with stylus pressure.",
                nepaliHint = "टूलबारमा रहेको 'S-Pen' थिच्नुहोस् र स्टाइलस वा औंलाले कोरेर सीधा टाइप गर्नुहोस्।",
                tips = listOf(
                    "S-Pen Only (Palm Rejection): हत्केला स्क्रिनमा राख्दा पनि S-Pen ले मात्र लेख्छ।",
                    "Air Hover & Pressure Calligraphy: पेनको चाप अनुसार अक्षर पातलो/मोटो बन्छ।",
                    "S-Pen Side Button / Tail Eraser वा Swipe ← Delete र Swipe → Space।"
                ),
                icon = Icons.Default.Draw
            ),
            StartupGuideStep(
                stepTitle = "Step 5: Personal API Key (BYOK) & Privacy",
                nepaliTitle = "चरण ५: आफ्नो API Key राख्नुहोस् र गोपनीयता सुरक्षित राख्नुहोस्",
                englishHint = "Normal typing, Nepali, Auto Voice, S-Pen & Emoji are 100% free. Cloud AI uses only your own key.",
                nepaliHint = "सामान्य टाइपिङ, नेपाली, भ्वाइस र S-Pen बिना API Key नै नि:शुल्क चल्छ। AI फिचर चलाउन आफ्नो Gemini वा OpenRouter Key हाल्नुहोस्।",
                tips = listOf(
                    "Go to 'API Keys' on Home to save your own Gemini or OpenRouter key.",
                    "Keys are encrypted inside Android Keystore on your phone only.",
                    "Password र OTP फिल्डमा किबोर्ड डेटा कहिल्यै सेभ हुँदैन।"
                ),
                icon = Icons.Default.Key
            )
        )
    }

    var currentStep by remember { mutableIntStateOf(0) }
    val step = steps[currentStep]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Header with MindSparQ Logo + Always-Visible Skip Button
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
                    contentDescription = "MindSparQ Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                )
                Column {
                    Text("MindSparQ Guide", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Step ${currentStep + 1} of ${steps.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            TextButton(
                onClick = onFinishOnboarding,
                modifier = Modifier.testTag("skip_onboarding_button")
            ) {
                Text("Skip / स्किप", fontWeight = FontWeight.SemiBold)
            }
        }

        // Scrollable Interactive Step Body
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.height(148.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_keyboard_hero),
                            contentDescription = "MindSparQ AI Keyboard visual artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0x5506282B), Color(0xDD06282B))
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
                                    text = step.stepTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = step.nepaliTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFFD3F2EF),
                                    fontWeight = FontWeight.Medium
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
                        Text(step.nepaliHint, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(step.englishHint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        title = "Enable MindSparQ in Android Settings",
                        subtitle = "Registers the native system-wide InputMethodService for all apps.",
                        completed = imeStatus.isEnabled,
                        buttonLabel = if (imeStatus.isEnabled) "Enabled" else "Open Keyboard Settings",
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
                        title = "Switch Default Keyboard to MindSparQ",
                        subtitle = "Select English, Romanized Nepali, or Devanagari Unicode.",
                        completed = imeStatus.isDefault,
                        buttonLabel = if (imeStatus.isDefault) "Selected as Default" else "Choose Input Method",
                        testTag = "select_default_keyboard_button",
                        onClick = {
                            showSystemInputMethodPicker(context)
                            onRefreshStatus()
                        }
                    )
                }
            }
        }

        // Bottom Progress Dots + Back / Next / Finish Controls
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
                        Text(" Back")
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
                        Text("Next / अर्को ")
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
                        Text("Start Using MindSparQ")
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
                        Icon(Icons.Default.CheckCircle, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(20.dp))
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
    val textFieldState by viewModel.previewBridge.textFieldValue.collectAsState()
    val voiceState by viewModel.voiceState.collectAsState()
    val hasAnyKey by viewModel.hasAnyUserApiKey.collectAsState()
    val updateDownloadedReady by viewModel.updateDownloadedReady.collectAsState()
    var showEmbeddedKeyboard by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                ) {
                    Box(modifier = Modifier.height(152.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.img_keyboard_hero),
                            contentDescription = "MindSparQ Header",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xE0063A3D), Color(0x990B1E2E))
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
                                        contentDescription = "MindSparQ App Emblem",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Column {
                                        Text(
                                            text = "MindSparQ AI",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Active: ${config.activeLanguage.label} • S-Pen",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color(0xFFBDF5EE),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilledTonalButton(
                                        onClick = { onNavigate(AppRoutes.AI_PROVIDERS) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("home_api_keys_header_btn")
                                    ) {
                                        Text("API Keys")
                                    }
                                    OutlinedButton(
                                        onClick = { onNavigate(AppRoutes.CUSTOMIZE_HUB) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("home_settings_header_btn")
                                    ) {
                                        Text("Settings", color = Color.White)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(
                                        text = if (imeStatus.isEnabled) "IME On" else "Enable IME",
                                        active = imeStatus.isEnabled
                                    )
                                    StatusPill(
                                        text = if (imeStatus.isDefault) "Default" else "Pick Default",
                                        active = imeStatus.isDefault
                                    )
                                    StatusPill(
                                        text = if (hasAnyKey) "BYOK Ready" else "Add API Key",
                                        active = hasAnyKey
                                    )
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
                                    Icon(Icons.Default.HelpOutline, contentDescription = null, tint = Color(0xFFBDF5EE), modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Guide",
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
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (updateDownloadedReady) "Update Downloaded & Ready" else "New MindSparQ Update Available",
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
                                    Text(if (updateDownloadedReady) "Restart & Install" else "Update Now")
                                }
                                FilledTonalButton(
                                    onClick = { onNavigate(AppRoutes.BACKUP_ABOUT) },
                                    modifier = Modifier.testTag("home_update_details_button")
                                ) {
                                    Text("Release & Dev Info")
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
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(
                                    text = if (!imeStatus.isEnabled) "Step 1: Enable MindSparQ in System Settings"
                                    else "Step 2: Select MindSparQ as Default Keyboard",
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
                                        Text("Enable Keyboard")
                                    }
                                }
                                FilledTonalButton(
                                    onClick = {
                                        showSystemInputMethodPicker(context)
                                        viewModel.refreshImeStatus()
                                    },
                                    modifier = Modifier.testTag("home_pick_ime_btn")
                                ) {
                                    Text("Switch Keyboard")
                                }
                            }
                        }
                    }
                }
            }

            // Live Interactive Keyboard Playground (collapsed by default so Home scrolls smoothly!)
            item {
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Keyboard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Live Keyboard Playground", style = MaterialTheme.typography.titleMedium)
                            }
                            FilledTonalButton(
                                onClick = { showEmbeddedKeyboard = !showEmbeddedKeyboard },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("toggle_playground_keyboard_btn")
                            ) {
                                Text(if (showEmbeddedKeyboard) "Hide Keyboard" else "Test Keyboard")
                            }
                        }
                        OutlinedTextField(
                            value = textFieldState,
                            onValueChange = { viewModel.previewBridge.updateFromExternalField(it) },
                            readOnly = showEmbeddedKeyboard,
                            label = {
                                Text(
                                    if (showEmbeddedKeyboard) "Tap keys below to test MindSparQ live"
                                    else "Tap 'Test Keyboard' above or type with active keyboard"
                                )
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

            // Quick Module Shortcuts Grid
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("All Modules", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickModuleTile(
                            Icons.Default.Settings,
                            "API Keys & Models",
                            if (hasAnyKey) "Keys Saved • Validate" else "Add Gemini / OpenRouter Key",
                            Modifier.weight(1f).testTag("home_tile_api_keys")
                        ) {
                            onNavigate(AppRoutes.AI_PROVIDERS)
                        }
                        QuickModuleTile(
                            Icons.Default.Palette,
                            "Wallpapers & Themes",
                            "${config.backgroundPreset.label} • Photo",
                            Modifier.weight(1f).testTag("home_tile_wallpapers")
                        ) {
                            onNavigate(AppRoutes.THEME_MANAGER)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickModuleTile(
                            Icons.Default.Tune,
                            "Size, Vibrate & Sound",
                            "${config.keyboardHeightDp.toInt()}dp • ${if (config.vibrationEnabled) "Vibrate ON" else "Silent"}",
                            Modifier.weight(1f).testTag("home_tile_customize")
                        ) {
                            onNavigate(AppRoutes.CUSTOMIZATION_STUDIO)
                        }
                        QuickModuleTile(
                            Icons.Default.FontDownload,
                            "Multi-Fonts & Styles",
                            "${config.fontChoice.displayName}",
                            Modifier.weight(1f).testTag("home_tile_fonts")
                        ) {
                            onNavigate(AppRoutes.FONT_MANAGER)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickModuleTile(
                            Icons.Default.AutoAwesome,
                            "AI & Grammar Studio",
                            "Large Output • Thinking",
                            Modifier.weight(1f)
                        ) {
                            onNavigate(AppRoutes.AI_ASSISTANT)
                        }
                        QuickModuleTile(
                            Icons.Default.Mic,
                            "Voice-to-Text (Auto)",
                            VoiceInputController.displayLabelForTag(config.voiceLanguageTag),
                            Modifier.weight(1f)
                        ) {
                            onNavigate(AppRoutes.VOICE_SETTINGS)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickModuleTile(
                            Icons.Default.Language,
                            "Nepali & Languages",
                            "नेपाली + Romanized",
                            Modifier.weight(1f)
                        ) {
                            onNavigate(AppRoutes.LANGUAGE_NEPALI)
                        }
                        QuickModuleTile(
                            Icons.Default.Book,
                            "Dictionary",
                            "EN-NE Word Intel",
                            Modifier.weight(1f)
                        ) {
                            onNavigate(AppRoutes.DICTIONARY)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickModuleTile(
                            Icons.Default.ContentPaste,
                            "Clipboard Vault",
                            "Encrypted & Snippets",
                            Modifier.weight(1f)
                        ) {
                            onNavigate(AppRoutes.CLIPBOARD_MANAGER)
                        }
                        QuickModuleTile(
                            Icons.Default.EmojiEmotions,
                            "Haptics & Emoji",
                            "Vibration, Sound & Tone",
                            Modifier.weight(1f)
                        ) {
                            onNavigate(AppRoutes.ACCESSIBILITY_EMOJI)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickModuleTile(
                            Icons.Default.SystemUpdate,
                            "Developer & Updates",
                            "MindSparQ • Auto-Update 24h",
                            Modifier.weight(1f).testTag("home_tile_developer_updates")
                        ) {
                            onNavigate(AppRoutes.BACKUP_ABOUT)
                        }
                        QuickModuleTile(
                            Icons.Default.Security,
                            "Privacy & Permissions",
                            if (config.incognitoMode) "Incognito Active" else "Keystore Shield",
                            Modifier.weight(1f).testTag("home_tile_privacy")
                        ) {
                            onNavigate(AppRoutes.PRIVACY_DASHBOARD)
                        }
                    }
                }
            }
        }

        if (showEmbeddedKeyboard) {
            MindSparQKeyboardSurface(
                container = viewModel.container,
                config = config,
                bridge = viewModel.previewBridge,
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
