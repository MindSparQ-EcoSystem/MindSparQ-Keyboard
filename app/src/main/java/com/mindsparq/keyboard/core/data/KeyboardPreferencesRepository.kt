package com.mindsparq.keyboard.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.keyboardDataStore: DataStore<Preferences> by preferencesDataStore(name = "mindsparq_prefs")

enum class InputLanguageMode(val code: String, val label: String, val shortLabel: String) {
    ENGLISH("en", "English", "EN"),
    // MindSparQ AI keyboard mode
    AI_ASSISTANT("ai", "MindSparQ AI", "AI"),
    // Nepali variants below English US in the input method list
    DEVANAGARI_UNICODE("ne_dev", "नेपाली युनिकोड", "नेपाली"),
    ROMANIZED_NEPALI("ne_roman", "नेपाली (रोमानाइज्ड)", "ने-R"),
    TRADITIONAL_NEPALI("ne_trad", "परम्परागत नेपाली", "परम्परा"),
    HINDI("hi", "हिन्दी", "हिन्दी"),
    SPANISH("es", "Español", "ES"),
    FRENCH("fr", "Français", "FR"),
    GERMAN("de", "Deutsch", "DE"),
    ARABIC("ar", "العربية", "ع")
}

enum class KeyboardAlignment(val code: String, val label: String) {
    LEFT("left", "Left"),
    CENTER("center", "Center"),
    RIGHT("right", "Right")
}

enum class OneHandedMode(val code: String, val label: String) {
    OFF("off", "Off"),
    LEFT("left", "Left-Handed"),
    RIGHT("right", "Right-Handed")
}

enum class ThemePresetId(val id: String, val label: String, val isDark: Boolean) {
    PROFESSIONAL_TEAL("professional_teal", "Professional Teal", false),
    PURE_WHITE("pure_white", "Pure White", false),
    PROFESSIONAL_DARK("professional_dark", "Midnight Navy", true),
    AMOLED_BLACK("amoled_black", "AMOLED Black", true),
    OCEAN_BLUE("ocean_blue", "Ocean Blue", false),
    FOREST_GREEN("forest_green", "Forest Green", false),
    MINIMAL_GREY("minimal_grey", "Minimal Grey", false),
    HIGH_CONTRAST("high_contrast", "High Contrast", true),
    CUSTOM("custom", "Custom Theme", false)
}

enum class DayNightMode(val id: String, val label: String) {
    SYSTEM("system", "Auto (System)"),
    DAY("day", "Day (Light)"),
    NIGHT("night", "Night (Dark)")
}

enum class BackgroundPresetId(val id: String, val label: String, val isDarkOverlayRecommended: Boolean) {
    NONE("none", "Clean Color", false),
    HIMALAYA_AURORA("himalaya_aurora", "Himalaya Aurora", true),
    CYBER_NEON("cyber_neon", "Cyber Liquid Neon", true),
    WARM_SILK("warm_silk", "Luxury Silk", false),
    GRADIENT_OCEAN("grad_ocean", "Ocean Glass", true),
    GRADIENT_SUNSET("grad_sunset", "Kathmandu Sunset", true),
    CUSTOM_PHOTO("custom_photo", "My Gallery Photo", true)
}

enum class KeySoundProfile(val id: String, val label: String) {
    IOS_POP("ios_pop", "iOS Pop"),
    MECHANICAL("mechanical", "Mechanical"),
    WATER_DROP("water_drop", "Water Drop"),
    TYPEWRITER("typewriter", "Typewriter")
}

enum class FontChoice(val id: String, val displayName: String, val license: String, val supportsDevanagari: Boolean) {
    NOTO_SANS_DEVANAGARI("noto_sans_dev", "Noto Sans Devanagari", "SIL OFL 1.1", true),
    NOTO_SERIF_DEVANAGARI("noto_serif_dev", "Noto Serif Devanagari", "SIL OFL 1.1", true),
    MUKTA("mukta", "Mukta", "SIL OFL 1.1", true),
    HIND("hind", "Hind", "SIL OFL 1.1", true),
    KALAM("kalam", "Kalam Handwriting", "SIL OFL 1.1", true),
    ROZHA_ONE("rozha_one", "Rozha One Display", "SIL OFL 1.1", true),
    TEKO("teko", "Teko Bold", "SIL OFL 1.1", true),
    POPPINS("poppins", "Poppins Modern", "SIL OFL 1.1", false),
    MONTSERRAT("montserrat", "Montserrat", "SIL OFL 1.1", false),
    OUTFIT("outfit", "Outfit Rounded", "SIL OFL 1.1", false),
    PLUS_JAKARTA_SANS("plus_jakarta", "Plus Jakarta Sans", "SIL OFL 1.1", false),
    INTER("inter", "Inter Clean", "SIL OFL 1.1", false),
    SPACE_GROTESK("space_grotesk", "Space Grotesk", "SIL OFL 1.1", false),
    PLAYFAIR_DISPLAY("playfair", "Playfair Serif", "SIL OFL 1.1", false),
    CINZEL("cinzel", "Cinzel Royal", "SIL OFL 1.1", false),
    PACIFICO("pacifico", "Pacifico Script", "SIL OFL 1.1", false),
    CAVEAT("caveat", "Caveat Handwritten", "SIL OFL 1.1", false),
    DANCING_SCRIPT("dancing_script", "Dancing Calligraphy", "SIL OFL 1.1", false),
    ORBITRON("orbitron", "Orbitron Sci-Fi", "SIL OFL 1.1", false),
    FREDOKA("fredoka", "Fredoka Bubbly", "SIL OFL 1.1", false),
    JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono", "SIL OFL 1.1", false),
    SYSTEM_DEFAULT("system", "System Sans", "Apache 2.0", true)
}

enum class FancyFontStyle(val id: String, val label: String, val sample: String) {
    NORMAL("normal", "Normal", "MindSparQ"),
    BOLD("bold", "Bold", "𝐌𝐢𝐧𝐝𝐒𝐩𝐚𝐫𝐐"),
    ITALIC("italic", "Italic", "𝑀𝑖𝑛𝑑𝑆𝑝𝑎𝑟𝑄"),
    BOLD_ITALIC("bold_italic", "Bold Italic", "𝑴𝒊𝒏𝒅𝑺𝒑𝒂𝒓𝑸"),
    SCRIPT("script", "Cursive", "𝓜𝓲𝓷𝓭𝓢𝓹𝓪𝓻𝓠"),
    FRAKTUR("fraktur", "Gothic", "𝔐𝔦𝔫𝔡𝔖𝔭𝔞𝔯𝔔"),
    DOUBLE_STRUCK("double_struck", "Outline", "𝕄𝕚𝕟𝕕𝕊𝕡𝕒𝕣ℚ"),
    MONOSPACE("monospace", "Typewriter", "𝙼𝚒𝚗𝚍𝚂𝚙𝚊𝚛𝚀"),
    SMALL_CAPS("small_caps", "Small Caps", "ᴍɪɴᴅꜱᴘᴀʀǫ"),
    CIRCLED("circled", "Circled", "ⓂⓘⓝⓓⓈⓟⓐⓡⓆ"),
    NEGATIVE_CIRCLED("neg_circled", "Filled Bubble", "🅜🅘🅝🅓"),
    SQUARED("squared", "Boxed", "🅼🅸🅽🅳🆂🅿🅰🆁🆀"),
    PARENTHESIZED("parenthesized", "Parens", "⒨⒤⒩⒟"),
    FULLWIDTH("fullwidth", "Wide", "ＭｉｎｄＳｐａｒＱ"),
    WIDE_SPACED("wide_spaced", "Spaced", "M i n d S p a r Q"),
    STRIKETHROUGH("strike", "Strike", "M̶i̶n̶d̶S̶p̶a̶r̶Q̶"),
    UNDERLINE("underline", "Underline", "M̲i̲n̲d̲S̲p̲a̲r̲Q̲"),
    SPARKLE("sparkle", "Sparkle", "✨ 𝑀𝑖𝑛𝑑 ✨")
}

enum class ToolbarActionId(val id: String, val label: String) {
    AI_ASSISTANT("ai", "AI"),
    VOICE("voice", "Voice"),
    HANDWRITING("handwriting", "S-Pen"),
    EMOJI("emoji", "Emoji"),
    CLIPBOARD("clipboard", "Clip"),
    EDITING("editing", "Edit"),
    QUICK_TUNE("tune", "Size"),
    FANCY_FONTS("fonts", "Fonts"),
    TRANSLATE("translate", "Translate"),
    WRITING_TOOLS("writing", "Grammar"),
    DICTIONARY("dict", "Dict"),
    SETTINGS("settings", "Settings")
}

data class KeyboardConfigState(
    val onboardingCompleted: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val syncUiWithKeyboardLanguage: Boolean = true,
    val activeLanguage: InputLanguageMode = InputLanguageMode.ENGLISH,
    val mixedNepaliEnglish: Boolean = true,
    val useNepaliNumeralsInDevanagari: Boolean = false,
    val autoCapitalization: Boolean = true,
    val autoPunctuation: Boolean = true,
    val autoCorrection: Boolean = true,
    val showPredictions: Boolean = true,
    val showNumberRow: Boolean = true,
    val swipeTypingEnabled: Boolean = true,
    val spacebarCursorControl: Boolean = true,
    val backspaceSwipeWordDelete: Boolean = true,
    val backspaceRepeatIntervalMs: Int = 55,
    val smartContextLayoutsEnabled: Boolean = true,
    val floatingModeEnabled: Boolean = false,
    val floatingOffsetXDp: Float = 0f,
    val floatingOffsetYDp: Float = 0f,
    val splitTabletLayout: Boolean = false,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    // Live geometry customization (wide, large, crisp defaults with resizable icon/panel containers)
    val keyboardHeightDp: Float = 322f,
    val keyboardWidthPercent: Float = 1.0f,
    val alignment: KeyboardAlignment = KeyboardAlignment.CENTER,
    val horizontalMarginDp: Float = 0f,
    val keyHeightDp: Float = 54f,
    val keySpacingDp: Float = 2.5f,
    val verticalSpacingDp: Float = 4f,
    val keyWidthScale: Float = 1.0f,
    val keyRadiusDp: Float = 7f,
    val keyboardRadiusDp: Float = 12f,
    val toolbarHeightDp: Float = 48f,
    val toolbarIconSizeDp: Float = 20f,
    val actionIconSizeDp: Float = 21f,
    val panelExtraHeightDp: Float = 0f,
    // Typography & visuals
    val fontChoice: FontChoice = FontChoice.NOTO_SANS_DEVANAGARI,
    val fancyFontStyle: FancyFontStyle = FancyFontStyle.NORMAL,
    val keyFontSizeSp: Float = 23f,
    val subLabelFontSizeSp: Float = 9f,
    val aiOutputFontSizeSp: Float = 17f,
    val boldKeyLabels: Boolean = true,
    val themePreset: ThemePresetId = ThemePresetId.PROFESSIONAL_TEAL,
    val backgroundPreset: BackgroundPresetId = BackgroundPresetId.NONE,
    val customBgImagePath: String = "",
    val backgroundDimAlpha: Float = 0.28f,
    val customBgColor: Long = 0xFFF3F7F8,
    val customKeyBgColor: Long = 0xFFFFFFFF,
    val customKeyTextColor: Long = 0xFF0E2A2F,
    val customAccentColor: Long = 0xFF0B7A75,
    val keyboardTransparency: Float = 1.0f,
    val keyShadowsEnabled: Boolean = true,
    val animationSpeed: Float = 1.0f,
    val dayNightAutoSwitch: Boolean = true,
    val dayNightMode: DayNightMode = DayNightMode.SYSTEM,
    // Feedback, iOS popup, sound & accessibility
    val keyPreviewPopupEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val hapticIntensity: Float = 0.6f,
    val keySoundEnabled: Boolean = true,
    val keySoundProfile: KeySoundProfile = KeySoundProfile.IOS_POP,
    val soundVolume: Float = 0.75f,
    val reducedMotion: Boolean = false,
    val highContrastKeys: Boolean = false,
    // Privacy & AI
    val incognitoMode: Boolean = false,
    val aiCloudConsentGranted: Boolean = false,
    val clipboardAutoCapture: Boolean = true,
    val clipboardRetentionHours: Int = 72,
    val preferredAiProvider: String = "GEMINI_BYOK",
    val preferredGeminiModel: String = "gemini-3.5-pro",
    val geminiByokModel: String = "gemini-3.5-pro",
    val openRouterModel: String = "openrouter/free",
    val lastModelCatalogSyncAtMs: Long = 0L,
    val highThinkingEnabled: Boolean = false,
    val voiceLanguageTag: String = "auto",
    val handwritingPalmRejection: Boolean = false,
    val handwritingPenStyle: String = "FOUNTAIN",
    val handwritingStrokeWidthDp: Float = 4.2f,
    val handwritingGuideMode: String = "LINED",
    val handwritingScriptMode: String = "AUTO_MIXED",
    val defaultSkinTone: String = "",
    val toolbarActionsCsv: String = "ai,voice,handwriting,emoji,editing,clipboard,translate",
    // Automatic 24-hour network-aware app update checker
    val autoUpdateCheckEnabled: Boolean = true,
    val lastUpdateCheckAtMs: Long = 0L,
    val lastUpdateStatus: String = "Auto-checks every 24h when internet is available",
    val updateAvailable: Boolean = false,
    val availableVersionName: String = "",
    val availableVersionCode: Int = 0,
    val updateStoreUrl: String = "",
    val updateReleaseNotes: String = "",
    val updateSource: String = "none",
    val dismissedUpdateVersion: String = ""
) {
    val enabledToolbarActions: List<ToolbarActionId>
        get() {
            val defaultEssentials = listOf(
                ToolbarActionId.AI_ASSISTANT,
                ToolbarActionId.VOICE,
                ToolbarActionId.HANDWRITING,
                ToolbarActionId.EMOJI,
                ToolbarActionId.EDITING,
                ToolbarActionId.CLIPBOARD,
                ToolbarActionId.TRANSLATE
            )
            // Migrate old bloated default CSVs cleanly to the minimal essentials set
            val isLegacyDefault = toolbarActionsCsv == "ai,voice,emoji,fonts,clipboard,tune,translate,dict,settings" ||
                toolbarActionsCsv == "ai,voice,handwriting,emoji,fonts,clipboard,tune,translate,dict,settings" ||
                toolbarActionsCsv == "ai,voice,handwriting,emoji,editing,clipboard,fonts,tune,translate,dict,settings"
            val parsed = if (isLegacyDefault) {
                defaultEssentials
            } else {
                toolbarActionsCsv.split(",")
                    .mapNotNull { id -> ToolbarActionId.entries.find { it.id == id } }
                    .ifEmpty { defaultEssentials }
            }
            // Remove duplicate/pinned actions (SETTINGS is always pinned; WRITING_TOOLS duplicates AI_ASSISTANT)
            return parsed
                .filterNot { it == ToolbarActionId.SETTINGS || it == ToolbarActionId.WRITING_TOOLS }
                .distinct()
                .ifEmpty { defaultEssentials }
        }
}

class KeyboardPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val SYNC_UI_WITH_KB = booleanPreferencesKey("sync_ui_with_kb")
        val ACTIVE_LANGUAGE = stringPreferencesKey("active_language")
        val AI_ASSISTANT = stringPreferencesKey("ai_assistant_mode")
        val MIXED_NEPALI_ENGLISH = booleanPreferencesKey("mixed_nepali_english")
        val USE_NEPALI_NUMERALS = booleanPreferencesKey("use_nepali_numerals")
        val AUTO_CAP = booleanPreferencesKey("auto_cap")
        val AUTO_PUNCT = booleanPreferencesKey("auto_punct")
        val AUTO_CORRECT = booleanPreferencesKey("auto_correct")
        val SHOW_PREDICTIONS = booleanPreferencesKey("show_predictions")
        val SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val SWIPE_TYPING = booleanPreferencesKey("swipe_typing")
        val SPACEBAR_CURSOR = booleanPreferencesKey("spacebar_cursor")
        val BACKSPACE_SWIPE_WORD = booleanPreferencesKey("backspace_swipe_word")
        val BACKSPACE_REPEAT_MS = intPreferencesKey("backspace_repeat_ms")
        val SMART_CONTEXT_LAYOUTS = booleanPreferencesKey("smart_context_layouts")
        val FLOATING_MODE = booleanPreferencesKey("floating_mode")
        val FLOATING_OFFSET_X_DP = floatPreferencesKey("floating_offset_x_dp")
        val FLOATING_OFFSET_Y_DP = floatPreferencesKey("floating_offset_y_dp")
        val SPLIT_TABLET = booleanPreferencesKey("split_tablet")
        val ONE_HANDED_MODE = stringPreferencesKey("one_handed_mode")
        val KB_HEIGHT_DP = floatPreferencesKey("kb_height_dp")
        val KB_WIDTH_PCT = floatPreferencesKey("kb_width_pct")
        val ALIGNMENT = stringPreferencesKey("alignment")
        val H_MARGIN_DP = floatPreferencesKey("h_margin_dp")
        val KEY_HEIGHT_DP = floatPreferencesKey("key_height_dp")
        val KEY_SPACING_DP = floatPreferencesKey("key_spacing_dp")
        val VERTICAL_SPACING_DP = floatPreferencesKey("vertical_spacing_dp")
        val KEY_WIDTH_SCALE = floatPreferencesKey("key_width_scale")
        val KEY_RADIUS_DP = floatPreferencesKey("key_radius_dp")
        val KB_RADIUS_DP = floatPreferencesKey("kb_radius_dp")
        val TOOLBAR_HEIGHT_DP = floatPreferencesKey("toolbar_height_dp")
        val TOOLBAR_ICON_SIZE_DP = floatPreferencesKey("toolbar_icon_size_dp")
        val ACTION_ICON_SIZE_DP = floatPreferencesKey("action_icon_size_dp")
        val PANEL_EXTRA_HEIGHT_DP = floatPreferencesKey("panel_extra_height_dp")
        val FONT_CHOICE = stringPreferencesKey("font_choice")
        val FANCY_FONT_STYLE = stringPreferencesKey("fancy_font_style")
        val KEY_FONT_SIZE_SP = floatPreferencesKey("key_font_size_sp")
        val SUB_LABEL_FONT_SIZE_SP = floatPreferencesKey("sub_label_font_size_sp")
        val AI_OUTPUT_FONT_SIZE_SP = floatPreferencesKey("ai_output_font_size_sp")
        val BOLD_KEY_LABELS = booleanPreferencesKey("bold_key_labels")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val BG_PRESET = stringPreferencesKey("bg_preset")
        val CUSTOM_BG_IMAGE_PATH = stringPreferencesKey("custom_bg_image_path")
        val BG_DIM_ALPHA = floatPreferencesKey("bg_dim_alpha")
        val CUSTOM_BG_COLOR = longPreferencesKey("custom_bg_color")
        val CUSTOM_KEY_BG_COLOR = longPreferencesKey("custom_key_bg_color")
        val CUSTOM_KEY_TEXT_COLOR = longPreferencesKey("custom_key_text_color")
        val CUSTOM_ACCENT_COLOR = longPreferencesKey("custom_accent_color")
        val TRANSPARENCY = floatPreferencesKey("transparency")
        val KEY_SHADOWS = booleanPreferencesKey("key_shadows")
        val ANIMATION_SPEED = floatPreferencesKey("animation_speed")
        val DAY_NIGHT_AUTO = booleanPreferencesKey("day_night_auto")
        val DAY_NIGHT_MODE = stringPreferencesKey("day_night_mode")
        val KEY_PREVIEW_POPUP = booleanPreferencesKey("key_preview_popup")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val HAPTIC_INTENSITY = floatPreferencesKey("haptic_intensity")
        val KEY_SOUND = booleanPreferencesKey("key_sound")
        val KEY_SOUND_PROFILE = stringPreferencesKey("key_sound_profile")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val INCOGNITO_MODE = booleanPreferencesKey("incognito_mode")
        val AI_CLOUD_CONSENT = booleanPreferencesKey("ai_cloud_consent")
        val CLIPBOARD_AUTO_CAPTURE = booleanPreferencesKey("clipboard_auto_capture")
        val CLIPBOARD_RETENTION_HOURS = intPreferencesKey("clipboard_retention_hours")
        val PREFERRED_AI_PROVIDER = stringPreferencesKey("preferred_ai_provider")
        val PREFERRED_GEMINI_MODEL = stringPreferencesKey("preferred_gemini_model")
        val GEMINI_BYOK_MODEL = stringPreferencesKey("gemini_byok_model")
        val OPENROUTER_MODEL = stringPreferencesKey("openrouter_model")
        val LAST_MODEL_CATALOG_SYNC_AT_MS = longPreferencesKey("last_model_catalog_sync_at_ms")
        val HIGH_THINKING_ENABLED = booleanPreferencesKey("high_thinking_enabled")
        val VOICE_LANG_TAG = stringPreferencesKey("voice_lang_tag")
        val HW_PALM_REJECTION = booleanPreferencesKey("hw_palm_rejection")
        val HW_PEN_STYLE = stringPreferencesKey("hw_pen_style")
        val HW_STROKE_WIDTH_DP = floatPreferencesKey("hw_stroke_width_dp")
        val HW_GUIDE_MODE = stringPreferencesKey("hw_guide_mode")
        val HW_SCRIPT_MODE = stringPreferencesKey("hw_script_mode")
        val DEFAULT_SKIN_TONE = stringPreferencesKey("default_skin_tone")
        val TOOLBAR_ACTIONS_CSV = stringPreferencesKey("toolbar_actions_csv")
        val AUTO_UPDATE_CHECK_ENABLED = booleanPreferencesKey("auto_update_check_enabled")
        val LAST_UPDATE_CHECK_AT_MS = longPreferencesKey("last_update_check_at_ms")
        val LAST_UPDATE_STATUS = stringPreferencesKey("last_update_status")
        val UPDATE_AVAILABLE = booleanPreferencesKey("update_available")
        val AVAILABLE_VERSION_NAME = stringPreferencesKey("available_version_name")
        val AVAILABLE_VERSION_CODE = intPreferencesKey("available_version_code")
        val UPDATE_STORE_URL = stringPreferencesKey("update_store_url")
        val UPDATE_RELEASE_NOTES = stringPreferencesKey("update_release_notes")
        val UPDATE_SOURCE = stringPreferencesKey("update_source")
        val DISMISSED_UPDATE_VERSION = stringPreferencesKey("dismissed_update_version")
    }

    private fun decodeConfig(prefs: Preferences): KeyboardConfigState = KeyboardConfigState(
        onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        appLanguage = AppLanguage.entries.find { it.code == prefs[Keys.APP_LANGUAGE] }
            ?: AppLanguage.ENGLISH,
        syncUiWithKeyboardLanguage = prefs[Keys.SYNC_UI_WITH_KB] ?: true,
        activeLanguage = prefs[Keys.ACTIVE_LANGUAGE].let { code ->
            InputLanguageMode.entries.find { it.code == code }
                ?: InputLanguageMode.AI_ASSISTANT
        },
        mixedNepaliEnglish = prefs[Keys.MIXED_NEPALI_ENGLISH] ?: true,
        useNepaliNumeralsInDevanagari = prefs[Keys.USE_NEPALI_NUMERALS] ?: false,
        autoCapitalization = prefs[Keys.AUTO_CAP] ?: true,
        autoPunctuation = prefs[Keys.AUTO_PUNCT] ?: true,
        autoCorrection = prefs[Keys.AUTO_CORRECT] ?: true,
        showPredictions = prefs[Keys.SHOW_PREDICTIONS] ?: true,
        showNumberRow = prefs[Keys.SHOW_NUMBER_ROW] ?: true,
        swipeTypingEnabled = prefs[Keys.SWIPE_TYPING] ?: true,
        spacebarCursorControl = prefs[Keys.SPACEBAR_CURSOR] ?: true,
        backspaceSwipeWordDelete = prefs[Keys.BACKSPACE_SWIPE_WORD] ?: true,
        backspaceRepeatIntervalMs = (prefs[Keys.BACKSPACE_REPEAT_MS] ?: 55).coerceIn(30, 110),
        smartContextLayoutsEnabled = prefs[Keys.SMART_CONTEXT_LAYOUTS] ?: true,
        floatingModeEnabled = prefs[Keys.FLOATING_MODE] ?: false,
        floatingOffsetXDp = (prefs[Keys.FLOATING_OFFSET_X_DP] ?: 0f).coerceIn(-120f, 120f),
        floatingOffsetYDp = (prefs[Keys.FLOATING_OFFSET_Y_DP] ?: 0f).coerceIn(-220f, 0f),
        splitTabletLayout = prefs[Keys.SPLIT_TABLET] ?: false,
        oneHandedMode = OneHandedMode.entries.find { it.code == prefs[Keys.ONE_HANDED_MODE] }
            ?: OneHandedMode.OFF,
        keyboardHeightDp = prefs[Keys.KB_HEIGHT_DP] ?: 322f,
        keyboardWidthPercent = prefs[Keys.KB_WIDTH_PCT] ?: 1.0f,
        alignment = KeyboardAlignment.entries.find { it.code == prefs[Keys.ALIGNMENT] }
            ?: KeyboardAlignment.CENTER,
        horizontalMarginDp = prefs[Keys.H_MARGIN_DP] ?: 0f,
        keyHeightDp = prefs[Keys.KEY_HEIGHT_DP] ?: 54f,
        keySpacingDp = prefs[Keys.KEY_SPACING_DP] ?: 2.5f,
        verticalSpacingDp = prefs[Keys.VERTICAL_SPACING_DP] ?: 4f,
        keyWidthScale = prefs[Keys.KEY_WIDTH_SCALE] ?: 1.0f,
        keyRadiusDp = prefs[Keys.KEY_RADIUS_DP] ?: 7f,
        keyboardRadiusDp = prefs[Keys.KB_RADIUS_DP] ?: 12f,
        toolbarHeightDp = prefs[Keys.TOOLBAR_HEIGHT_DP] ?: 48f,
        toolbarIconSizeDp = prefs[Keys.TOOLBAR_ICON_SIZE_DP] ?: 20f,
        actionIconSizeDp = prefs[Keys.ACTION_ICON_SIZE_DP] ?: 21f,
        panelExtraHeightDp = prefs[Keys.PANEL_EXTRA_HEIGHT_DP] ?: 0f,
        fontChoice = FontChoice.entries.find { it.id == prefs[Keys.FONT_CHOICE] }
            ?: FontChoice.NOTO_SANS_DEVANAGARI,
        fancyFontStyle = FancyFontStyle.entries.find { it.id == prefs[Keys.FANCY_FONT_STYLE] }
            ?: FancyFontStyle.NORMAL,
        keyFontSizeSp = prefs[Keys.KEY_FONT_SIZE_SP] ?: 23f,
        subLabelFontSizeSp = prefs[Keys.SUB_LABEL_FONT_SIZE_SP] ?: 9f,
        aiOutputFontSizeSp = prefs[Keys.AI_OUTPUT_FONT_SIZE_SP] ?: 17f,
        boldKeyLabels = prefs[Keys.BOLD_KEY_LABELS] ?: true,
        themePreset = ThemePresetId.entries.find { it.id == prefs[Keys.THEME_PRESET] }
            ?: ThemePresetId.PROFESSIONAL_TEAL,
        backgroundPreset = BackgroundPresetId.entries.find { it.id == prefs[Keys.BG_PRESET] }
            ?: BackgroundPresetId.NONE,
        customBgImagePath = prefs[Keys.CUSTOM_BG_IMAGE_PATH] ?: "",
        backgroundDimAlpha = prefs[Keys.BG_DIM_ALPHA] ?: 0.28f,
        customBgColor = prefs[Keys.CUSTOM_BG_COLOR] ?: 0xFFF3F7F8,
        customKeyBgColor = prefs[Keys.CUSTOM_KEY_BG_COLOR] ?: 0xFFFFFFFF,
        customKeyTextColor = prefs[Keys.CUSTOM_KEY_TEXT_COLOR] ?: 0xFF0E2A2F,
        customAccentColor = prefs[Keys.CUSTOM_ACCENT_COLOR] ?: 0xFF0B7A75,
        keyboardTransparency = prefs[Keys.TRANSPARENCY] ?: 1.0f,
        keyShadowsEnabled = prefs[Keys.KEY_SHADOWS] ?: true,
        animationSpeed = prefs[Keys.ANIMATION_SPEED] ?: 1.0f,
        dayNightAutoSwitch = prefs[Keys.DAY_NIGHT_AUTO] ?: true,
        dayNightMode = DayNightMode.entries.find { it.id == prefs[Keys.DAY_NIGHT_MODE] }
            ?: DayNightMode.SYSTEM,
        keyPreviewPopupEnabled = prefs[Keys.KEY_PREVIEW_POPUP] ?: true,
        vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
        hapticIntensity = prefs[Keys.HAPTIC_INTENSITY] ?: 0.6f,
        keySoundEnabled = prefs[Keys.KEY_SOUND] ?: true,
        keySoundProfile = KeySoundProfile.entries.find { it.id == prefs[Keys.KEY_SOUND_PROFILE] }
            ?: KeySoundProfile.IOS_POP,
        soundVolume = prefs[Keys.SOUND_VOLUME] ?: 0.75f,
        reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
        highContrastKeys = prefs[Keys.HIGH_CONTRAST] ?: false,
        incognitoMode = prefs[Keys.INCOGNITO_MODE] ?: false,
        aiCloudConsentGranted = prefs[Keys.AI_CLOUD_CONSENT] ?: false,
        clipboardAutoCapture = prefs[Keys.CLIPBOARD_AUTO_CAPTURE] ?: true,
        clipboardRetentionHours = prefs[Keys.CLIPBOARD_RETENTION_HOURS] ?: 72,
        preferredAiProvider = prefs[Keys.PREFERRED_AI_PROVIDER]
            ?.takeUnless { it == "GEMINI_AI_LOGIC" } ?: "GEMINI_BYOK",
        preferredGeminiModel = prefs[Keys.PREFERRED_GEMINI_MODEL] ?: "gemini-3.5-pro",
        geminiByokModel = prefs[Keys.GEMINI_BYOK_MODEL] ?: "gemini-3.5-pro",
        openRouterModel = prefs[Keys.OPENROUTER_MODEL] ?: "openrouter/free",
        lastModelCatalogSyncAtMs = prefs[Keys.LAST_MODEL_CATALOG_SYNC_AT_MS] ?: 0L,
        highThinkingEnabled = prefs[Keys.HIGH_THINKING_ENABLED] ?: false,
        voiceLanguageTag = prefs[Keys.VOICE_LANG_TAG] ?: "auto",
        handwritingPalmRejection = prefs[Keys.HW_PALM_REJECTION] ?: false,
        handwritingPenStyle = prefs[Keys.HW_PEN_STYLE] ?: "FOUNTAIN",
        handwritingStrokeWidthDp = prefs[Keys.HW_STROKE_WIDTH_DP] ?: 4.2f,
        handwritingGuideMode = prefs[Keys.HW_GUIDE_MODE] ?: "LINED",
        handwritingScriptMode = prefs[Keys.HW_SCRIPT_MODE] ?: "AUTO_MIXED",
        defaultSkinTone = prefs[Keys.DEFAULT_SKIN_TONE] ?: "",
        toolbarActionsCsv = prefs[Keys.TOOLBAR_ACTIONS_CSV]
            ?: "ai,voice,handwriting,emoji,fonts,clipboard,tune,translate,dict,settings",
        autoUpdateCheckEnabled = prefs[Keys.AUTO_UPDATE_CHECK_ENABLED] ?: true,
        lastUpdateCheckAtMs = prefs[Keys.LAST_UPDATE_CHECK_AT_MS] ?: 0L,
        lastUpdateStatus = prefs[Keys.LAST_UPDATE_STATUS]
            ?: "Auto-checks every 24h when internet is available",
        updateAvailable = prefs[Keys.UPDATE_AVAILABLE] ?: false,
        availableVersionName = prefs[Keys.AVAILABLE_VERSION_NAME] ?: "",
        availableVersionCode = prefs[Keys.AVAILABLE_VERSION_CODE] ?: 0,
        updateStoreUrl = prefs[Keys.UPDATE_STORE_URL] ?: "",
        updateReleaseNotes = prefs[Keys.UPDATE_RELEASE_NOTES] ?: "",
        updateSource = prefs[Keys.UPDATE_SOURCE] ?: "none",
        dismissedUpdateVersion = prefs[Keys.DISMISSED_UPDATE_VERSION] ?: ""
    )

    val configFlow: Flow<KeyboardConfigState> = context.keyboardDataStore.data.map { decodeConfig(it) }

    suspend fun update(transform: (KeyboardConfigState) -> KeyboardConfigState) {
        context.keyboardDataStore.edit { prefs ->
            val current = decodeConfig(prefs)
            val next = transform(current)
            prefs[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
            prefs[Keys.APP_LANGUAGE] = next.appLanguage.code
            prefs[Keys.SYNC_UI_WITH_KB] = next.syncUiWithKeyboardLanguage
            prefs[Keys.ACTIVE_LANGUAGE] = next.activeLanguage.code
            prefs[Keys.AI_ASSISTANT] = next.activeLanguage.code
            prefs[Keys.MIXED_NEPALI_ENGLISH] = next.mixedNepaliEnglish
            prefs[Keys.USE_NEPALI_NUMERALS] = next.useNepaliNumeralsInDevanagari
            prefs[Keys.AUTO_CAP] = next.autoCapitalization
            prefs[Keys.AUTO_PUNCT] = next.autoPunctuation
            prefs[Keys.AUTO_CORRECT] = next.autoCorrection
            prefs[Keys.SHOW_PREDICTIONS] = next.showPredictions
            prefs[Keys.SHOW_NUMBER_ROW] = next.showNumberRow
            prefs[Keys.SWIPE_TYPING] = next.swipeTypingEnabled
            prefs[Keys.SPACEBAR_CURSOR] = next.spacebarCursorControl
            prefs[Keys.BACKSPACE_SWIPE_WORD] = next.backspaceSwipeWordDelete
            prefs[Keys.BACKSPACE_REPEAT_MS] = next.backspaceRepeatIntervalMs.coerceIn(30, 110)
            prefs[Keys.SMART_CONTEXT_LAYOUTS] = next.smartContextLayoutsEnabled
            prefs[Keys.FLOATING_MODE] = next.floatingModeEnabled
            prefs[Keys.FLOATING_OFFSET_X_DP] = next.floatingOffsetXDp.coerceIn(-120f, 120f)
            prefs[Keys.FLOATING_OFFSET_Y_DP] = next.floatingOffsetYDp.coerceIn(-220f, 0f)
            prefs[Keys.SPLIT_TABLET] = next.splitTabletLayout
            prefs[Keys.ONE_HANDED_MODE] = next.oneHandedMode.code
            prefs[Keys.KB_HEIGHT_DP] = next.keyboardHeightDp.coerceIn(190f, 460f)
            prefs[Keys.KB_WIDTH_PCT] = next.keyboardWidthPercent.coerceIn(0.65f, 1.0f)
            prefs[Keys.ALIGNMENT] = next.alignment.code
            prefs[Keys.H_MARGIN_DP] = next.horizontalMarginDp.coerceIn(0f, 24f)
            prefs[Keys.KEY_HEIGHT_DP] = next.keyHeightDp.coerceIn(34f, 76f)
            prefs[Keys.KEY_SPACING_DP] = next.keySpacingDp.coerceIn(1f, 10f)
            prefs[Keys.VERTICAL_SPACING_DP] = next.verticalSpacingDp.coerceIn(1f, 10f)
            prefs[Keys.KEY_WIDTH_SCALE] = next.keyWidthScale.coerceIn(0.78f, 1.18f)
            prefs[Keys.KEY_RADIUS_DP] = next.keyRadiusDp.coerceIn(0f, 20f)
            prefs[Keys.KB_RADIUS_DP] = next.keyboardRadiusDp.coerceIn(0f, 28f)
            prefs[Keys.TOOLBAR_HEIGHT_DP] = next.toolbarHeightDp.coerceIn(36f, 68f)
            prefs[Keys.TOOLBAR_ICON_SIZE_DP] = next.toolbarIconSizeDp.coerceIn(16f, 28f)
            prefs[Keys.ACTION_ICON_SIZE_DP] = next.actionIconSizeDp.coerceIn(16f, 30f)
            prefs[Keys.PANEL_EXTRA_HEIGHT_DP] = next.panelExtraHeightDp.coerceIn(-40f, 120f)
            prefs[Keys.FONT_CHOICE] = next.fontChoice.id
            prefs[Keys.FANCY_FONT_STYLE] = next.fancyFontStyle.id
            prefs[Keys.KEY_FONT_SIZE_SP] = next.keyFontSizeSp.coerceIn(13f, 34f)
            prefs[Keys.SUB_LABEL_FONT_SIZE_SP] = next.subLabelFontSizeSp.coerceIn(7f, 14f)
            prefs[Keys.AI_OUTPUT_FONT_SIZE_SP] = next.aiOutputFontSizeSp.coerceIn(13f, 24f)
            prefs[Keys.BOLD_KEY_LABELS] = next.boldKeyLabels
            prefs[Keys.THEME_PRESET] = next.themePreset.id
            prefs[Keys.BG_PRESET] = next.backgroundPreset.id
            prefs[Keys.CUSTOM_BG_IMAGE_PATH] = next.customBgImagePath
            prefs[Keys.BG_DIM_ALPHA] = next.backgroundDimAlpha.coerceIn(0f, 0.75f)
            prefs[Keys.CUSTOM_BG_COLOR] = next.customBgColor
            prefs[Keys.CUSTOM_KEY_BG_COLOR] = next.customKeyBgColor
            prefs[Keys.CUSTOM_KEY_TEXT_COLOR] = next.customKeyTextColor
            prefs[Keys.CUSTOM_ACCENT_COLOR] = next.customAccentColor
            prefs[Keys.TRANSPARENCY] = next.keyboardTransparency.coerceIn(0.45f, 1.0f)
            prefs[Keys.KEY_SHADOWS] = next.keyShadowsEnabled
            prefs[Keys.ANIMATION_SPEED] = next.animationSpeed.coerceIn(0.25f, 2.0f)
            prefs[Keys.DAY_NIGHT_AUTO] = next.dayNightAutoSwitch
            prefs[Keys.DAY_NIGHT_MODE] = next.dayNightMode.id
            prefs[Keys.KEY_PREVIEW_POPUP] = next.keyPreviewPopupEnabled
            prefs[Keys.VIBRATION_ENABLED] = next.vibrationEnabled
            prefs[Keys.HAPTIC_INTENSITY] = next.hapticIntensity.coerceIn(0f, 1.0f)
            prefs[Keys.KEY_SOUND] = next.keySoundEnabled
            prefs[Keys.KEY_SOUND_PROFILE] = next.keySoundProfile.id
            prefs[Keys.SOUND_VOLUME] = next.soundVolume.coerceIn(0.1f, 1.0f)
            prefs[Keys.REDUCED_MOTION] = next.reducedMotion
            prefs[Keys.HIGH_CONTRAST] = next.highContrastKeys
            prefs[Keys.INCOGNITO_MODE] = next.incognitoMode
            prefs[Keys.AI_CLOUD_CONSENT] = next.aiCloudConsentGranted
            prefs[Keys.CLIPBOARD_AUTO_CAPTURE] = next.clipboardAutoCapture
            prefs[Keys.CLIPBOARD_RETENTION_HOURS] = next.clipboardRetentionHours
            prefs[Keys.PREFERRED_AI_PROVIDER] = next.preferredAiProvider
            prefs[Keys.PREFERRED_GEMINI_MODEL] = next.preferredGeminiModel
            prefs[Keys.GEMINI_BYOK_MODEL] = next.geminiByokModel
            prefs[Keys.OPENROUTER_MODEL] = next.openRouterModel
            prefs[Keys.LAST_MODEL_CATALOG_SYNC_AT_MS] = next.lastModelCatalogSyncAtMs
            prefs[Keys.HIGH_THINKING_ENABLED] = next.highThinkingEnabled
            prefs[Keys.VOICE_LANG_TAG] = next.voiceLanguageTag
            prefs[Keys.HW_PALM_REJECTION] = next.handwritingPalmRejection
            prefs[Keys.HW_PEN_STYLE] = next.handwritingPenStyle
            prefs[Keys.HW_STROKE_WIDTH_DP] = next.handwritingStrokeWidthDp.coerceIn(2f, 10f)
            prefs[Keys.HW_GUIDE_MODE] = next.handwritingGuideMode
            prefs[Keys.HW_SCRIPT_MODE] = next.handwritingScriptMode
            prefs[Keys.DEFAULT_SKIN_TONE] = next.defaultSkinTone
            prefs[Keys.TOOLBAR_ACTIONS_CSV] = next.toolbarActionsCsv
            prefs[Keys.AUTO_UPDATE_CHECK_ENABLED] = next.autoUpdateCheckEnabled
            prefs[Keys.LAST_UPDATE_CHECK_AT_MS] = next.lastUpdateCheckAtMs
            prefs[Keys.LAST_UPDATE_STATUS] = next.lastUpdateStatus
            prefs[Keys.UPDATE_AVAILABLE] = next.updateAvailable
            prefs[Keys.AVAILABLE_VERSION_NAME] = next.availableVersionName
            prefs[Keys.AVAILABLE_VERSION_CODE] = next.availableVersionCode
            prefs[Keys.UPDATE_STORE_URL] = next.updateStoreUrl
            prefs[Keys.UPDATE_RELEASE_NOTES] = next.updateReleaseNotes
            prefs[Keys.UPDATE_SOURCE] = next.updateSource
            prefs[Keys.DISMISSED_UPDATE_VERSION] = next.dismissedUpdateVersion
        }
    }

    suspend fun resetAllCustomization() {
        update { current ->
            KeyboardConfigState(
                onboardingCompleted = current.onboardingCompleted,
                aiCloudConsentGranted = current.aiCloudConsentGranted,
                preferredAiProvider = current.preferredAiProvider,
                preferredGeminiModel = current.preferredGeminiModel,
                geminiByokModel = current.geminiByokModel,
                openRouterModel = current.openRouterModel,
                lastModelCatalogSyncAtMs = current.lastModelCatalogSyncAtMs,
                autoUpdateCheckEnabled = current.autoUpdateCheckEnabled,
                lastUpdateCheckAtMs = current.lastUpdateCheckAtMs,
                lastUpdateStatus = current.lastUpdateStatus,
                updateAvailable = current.updateAvailable,
                availableVersionName = current.availableVersionName,
                availableVersionCode = current.availableVersionCode,
                updateStoreUrl = current.updateStoreUrl,
                updateReleaseNotes = current.updateReleaseNotes,
                updateSource = current.updateSource,
                dismissedUpdateVersion = current.dismissedUpdateVersion
            )
        }
    }
}
