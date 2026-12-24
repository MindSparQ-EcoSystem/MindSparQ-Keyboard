package com.mindsparq.keyboard

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.mindsparq.keyboard.core.security.PrivacyGuard
import com.mindsparq.keyboard.core.data.DayNightMode
import com.mindsparq.keyboard.core.data.DeveloperInfo
import com.mindsparq.keyboard.core.data.FancyFontStyle
import com.mindsparq.keyboard.core.data.FontChoice
import com.mindsparq.keyboard.core.data.InputLanguageMode
import com.mindsparq.keyboard.core.data.KeySoundProfile
import com.mindsparq.keyboard.core.data.KeyboardConfigState
import com.mindsparq.keyboard.core.data.TextSnippetEntity
import com.mindsparq.keyboard.core.data.ThemePresetId
import com.mindsparq.keyboard.core.data.ToolbarActionId
import com.mindsparq.keyboard.core.update.AppUpdateCoordinator
import com.mindsparq.keyboard.engine.clipboard.DecryptedClipItem
import com.mindsparq.keyboard.engine.clipboard.SmartClipboardManager
import com.mindsparq.keyboard.engine.emoji.AnimatedStickerGifGenerator
import com.mindsparq.keyboard.engine.handwriting.HandwritingPoint
import com.mindsparq.keyboard.engine.handwriting.HandwritingRecognitionEngine
import com.mindsparq.keyboard.engine.handwriting.HandwritingScriptMode
import com.mindsparq.keyboard.engine.handwriting.HandwritingStroke
import com.mindsparq.keyboard.engine.handwriting.InkGesture
import com.mindsparq.keyboard.engine.nepali.FancyFontEngine
import com.mindsparq.keyboard.engine.nepali.NepaliUnicodeUtils
import com.mindsparq.keyboard.engine.nepali.RomanNepaliTransliterator
import com.mindsparq.keyboard.engine.voice.VoiceCommand
import com.mindsparq.keyboard.engine.voice.VoiceInputController
import com.mindsparq.keyboard.engine.voice.VoiceUiState
import com.mindsparq.keyboard.ime.KeyboardGeometryEngine
import com.mindsparq.keyboard.ime.KeyboardLayer
import com.mindsparq.keyboard.ime.KeyboardLayouts
import com.mindsparq.keyboard.ime.PreviewInputBridge
import com.mindsparq.keyboard.ime.QuickMathEvaluator
import com.mindsparq.keyboard.ime.TraditionalQuickMatraItems
import com.mindsparq.keyboard.ui.theme.resolveIsDarkTheme
import com.mindsparq.keyboard.ui.theme.resolveKeyboardPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class NepaliEngineUnitTest {

    @Test
    fun romanizedNepaliTransliteratesWordsAndMixedSentences() {
        assertEquals("नमस्ते", RomanNepaliTransliterator.transliterateCandidates("namaste").first().text)
        assertEquals("मेरो", RomanNepaliTransliterator.transliterateCandidates("mero").first().text)
        assertEquals("नाम", RomanNepaliTransliterator.transliterateCandidates("naam").first().text)
        assertEquals("तपाईंलाई", RomanNepaliTransliterator.transliterateCandidates("tapailai").first().text)
        assertEquals("कस्तो", RomanNepaliTransliterator.transliterateCandidates("kasto").first().text)
        assertEquals("छ", RomanNepaliTransliterator.transliterateCandidates("chha").first().text)

        val mixed = RomanNepaliTransliterator.transliterateSentence("ma school jadai chhu today", mixedEnglishMode = true)
        assertTrue(mixed.contains("म"))
        assertTrue(mixed.contains("जाँदै"))
        assertTrue(mixed.contains("छु"))
        assertTrue(mixed.endsWith("today"))
    }

    @Test
    fun devanagariGraphemeClusterDeletionPreservesConjuncts() {
        val sample = "कक्ष"
        val deleted = NepaliUnicodeUtils.deleteLastGraphemeCluster(sample)
        assertEquals("क", deleted)

        val matraWord = "कि"
        assertEquals("", NepaliUnicodeUtils.deleteLastGraphemeCluster(matraWord))

        val digits = NepaliUnicodeUtils.toNepaliDigits("2082-01-01")
        assertEquals("२०८२-०१-०१", digits)
        assertEquals("2082-01-01", NepaliUnicodeUtils.toLatinDigits(digits))
    }

    @Test
    fun bikramSambatEpochAndDateConversionMatches() {
        val cal = Calendar.getInstance().apply {
            clear()
            set(2018, Calendar.APRIL, 14)
        }
        val (np, en) = NepaliUnicodeUtils.toBikramSambat(cal)
        assertEquals("२०७५ वैशाख १", np)
        assertEquals("2075 Baishakh 1 BS", en)
    }

    @Test
    fun privacyGuardFiltersSensitiveFieldsAndOtps() {
        val passwordEditor = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val normalEditor = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_NORMAL
        }
        assertTrue(PrivacyGuard.isSensitiveInputField(passwordEditor))
        assertFalse(PrivacyGuard.isSensitiveInputField(normalEditor))

        assertTrue(PrivacyGuard.isSensitiveClipboardText("Your verification OTP is 492811"))
        assertTrue(PrivacyGuard.isSensitiveClipboardText("sk-or-v1-1234567890abcdef1234567890"))
        assertFalse(PrivacyGuard.isSensitiveClipboardText("Kathmandu meeting at 4 PM"))
    }

    @Test
    fun previewInputBridgeHandlesCommitDeleteAndUndo() {
        val bridge = PreviewInputBridge("")
        bridge.commitText("नमस्ते")
        assertEquals("नमस्ते", bridge.textFieldValue.value.text)

        bridge.deleteLastGrapheme()
        assertEquals("नम", bridge.textFieldValue.value.text)

        assertTrue(bridge.canUndo())
        bridge.undo()
        assertEquals("नमस्ते", bridge.textFieldValue.value.text)
    }

    @Test
    fun voiceCommandParserRecognizesEnglishAndNepaliCommands() {
        assertEquals(VoiceCommand.DeleteLastWord, VoiceInputController.parseVoiceCommand("delete last word"))
        assertEquals(VoiceCommand.DeleteLastWord, VoiceInputController.parseVoiceCommand("अन्तिम शब्द मेटाऊ"))
        assertEquals(VoiceCommand.NewParagraph, VoiceInputController.parseVoiceCommand("new paragraph"))
        assertEquals(VoiceCommand.MakeProfessional, VoiceInputController.parseVoiceCommand("make this professional"))
    }

    @Test
    fun fancyFontEngineAndQuickMathWorkAsExpected() {
        assertEquals("MindSparQ", FancyFontEngine.stylize("MindSparQ", FancyFontStyle.NORMAL))
        assertEquals("𝐌𝐢𝐧𝐝𝐒𝐩𝐚𝐫𝐐", FancyFontEngine.stylize("MindSparQ", FancyFontStyle.BOLD))
        assertEquals("𝕄𝕚𝕟𝕕", FancyFontEngine.stylize("Mind", FancyFontStyle.DOUBLE_STRUCK))
        assertEquals("🅼", FancyFontEngine.stylize("M", FancyFontStyle.SQUARED))
        assertEquals("🅼", FancyFontEngine.stylize("M", FancyFontStyle.SQUARED))
        assertEquals("🅜", FancyFontEngine.stylize("M", FancyFontStyle.NEGATIVE_CIRCLED))
        assertEquals("⒨", FancyFontEngine.stylize("M", FancyFontStyle.PARENTHESIZED))
        assertEquals("A B", FancyFontEngine.stylize("AB", FancyFontStyle.WIDE_SPACED))
        assertTrue(FancyFontEngine.stylize("Mind", FancyFontStyle.SPARKLE).startsWith("✨ "))
        assertTrue(FancyFontEngine.logoAndSymbolPacks.size >= 4)
        assertTrue(FontChoice.entries.size >= 20)
        assertEquals(4, KeySoundProfile.entries.size)

        assertEquals("40", QuickMathEvaluator.tryEvaluate("25 + 15 ="))
        assertEquals("12.5", QuickMathEvaluator.tryEvaluate("25 / 2 ="))
        assertNull(QuickMathEvaluator.tryEvaluate("25 / 0 ="))
        assertNull(QuickMathEvaluator.tryEvaluate("hello world"))

        assertTrue(AnimatedStickerGifGenerator.trendingPresets.size >= 8)
    }

    @Test
    fun securityHardeningGuardsWorkAsExpected() {
        // HTTPS & SSRF guard
        assertEquals("https://openrouter.ai/api/v1", PrivacyGuard.validatePublicHttpsUrl("https://openrouter.ai/api/v1/"))
        assertTrue(PrivacyGuard.isOfficialOpenRouterHost("https://openrouter.ai/api/v1"))
        assertFalse(PrivacyGuard.isOfficialOpenRouterHost("https://evil.example/openrouter.ai"))

        val blockedUrls = listOf(
            "http://openrouter.ai/api/v1",
            "https://localhost/v1",
            "https://127.0.0.1:8080/v1",
            "https://10.0.0.5/v1",
            "https://172.16.10.4/v1",
            "https://192.168.1.1/v1",
            "https://169.254.169.254/latest/meta-data",
            "https://[::1]/v1",
            "https://user:pass@openrouter.ai/api/v1"
        )
        blockedUrls.forEach { bad ->
            val rejected = runCatching { PrivacyGuard.validatePublicHttpsUrl(bad) }.isFailure
            assertTrue("Expected blocked URL: $bad", rejected)
        }

        // Expanded sensitive clipboard token filtering
        assertTrue(PrivacyGuard.isSensitiveClipboardText("Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.payload.signature"))
        assertTrue(PrivacyGuard.isSensitiveClipboardText("AKIAIOSFODNN7EXAMPLE"))
        assertTrue(PrivacyGuard.isSensitiveClipboardText("sk-proj-abcdefghijklmnopqrstuvwxyz123456"))

        // Secret redaction in error strings
        val rawErr = "Failed GET https://example.com?key=AIzaSySecret12345678901234567890 with Bearer mySecretBearerTokenValue123"
        val safeErr = PrivacyGuard.redactSecrets(rawErr)
        assertFalse(safeErr.contains("AIzaSySecret"))
        assertFalse(safeErr.contains("mySecretBearerTokenValue123"))
        assertTrue(safeErr.contains("[REDACTED]"))
    }

    @Test
    fun multilingualAutoVoiceAndDefaultsAreConfigured() {
        assertEquals("Auto (NE•HI•EN)", VoiceInputController.displayLabelForTag(VoiceUiState.AUTO_LANGUAGE_TAG))
        assertEquals("Devanagari (NE / HI)", VoiceInputController.detectScriptLabel("नमस्ते साथी"))
        assertEquals("English", VoiceInputController.detectScriptLabel("Hello MindSparQ"))
        assertEquals("Mixed (NE/HI + EN)", VoiceInputController.detectScriptLabel("नमस्ते everyone"))

        // Devanagari preserved verbatim, English lowercase gets initial cap
        assertEquals("मेरो नाम के हो", VoiceInputController.applyBasicPunctuation("मेरो नाम के हो"))
        assertEquals("Hello world", VoiceInputController.applyBasicPunctuation("hello world"))

        // Hindi & Nepali spoken commands
        assertEquals(VoiceCommand.DeleteLastWord, VoiceInputController.parseVoiceCommand("आखिरी शब्द हटाओ"))
        assertEquals(VoiceCommand.NewParagraph, VoiceInputController.parseVoiceCommand("नया पैराग्राफ"))
        assertEquals(VoiceCommand.AddFullStop, VoiceInputController.parseVoiceCommand("पूर्णविराम"))

        val defaultConfig = KeyboardConfigState()
        assertEquals("auto", defaultConfig.voiceLanguageTag)
        assertEquals("GEMINI_BYOK", defaultConfig.preferredAiProvider)
        assertTrue(defaultConfig.enabledToolbarActions.contains(ToolbarActionId.HANDWRITING))
    }

    @Test
    fun handwritingRecognitionAndStylusGesturesWorkOffline() {
        // Horizontal left swipe -> Backspace gesture
        val leftSwipe = HandwritingStroke(
            points = listOf(
                HandwritingPoint(260f, 90f, 0L, 0.7f),
                HandwritingPoint(200f, 92f, 10L, 0.7f),
                HandwritingPoint(140f, 91f, 20L, 0.7f),
                HandwritingPoint(80f, 90f, 30L, 0.7f)
            )
        )
        assertEquals(InkGesture.Backspace, HandwritingRecognitionEngine.detectQuickGesture(listOf(leftSwipe)))

        // Horizontal right swipe -> Space gesture
        val rightSwipe = HandwritingStroke(
            points = listOf(
                HandwritingPoint(40f, 90f, 0L, 0.6f),
                HandwritingPoint(110f, 91f, 10L, 0.6f),
                HandwritingPoint(180f, 90f, 20L, 0.6f),
                HandwritingPoint(240f, 92f, 30L, 0.6f)
            )
        )
        assertEquals(InkGesture.Space, HandwritingRecognitionEngine.detectQuickGesture(listOf(rightSwipe)))

        // Closed loop stroke -> 'O' or '0' candidate
        val loopPoints = (0..16).map { i ->
            val angle = (i / 16.0) * Math.PI * 2.0
            HandwritingPoint(
                x = 120f + (50f * kotlin.math.cos(angle)).toFloat(),
                y = 120f + (60f * kotlin.math.sin(angle)).toFloat(),
                t = i * 10L,
                pressure = 0.6f
            )
        }
        val loopCandidates = HandwritingRecognitionEngine.recognizeCandidates(
            strokes = listOf(HandwritingStroke(loopPoints)),
            scriptMode = HandwritingScriptMode.ENGLISH_NUMBERS
        )
        assertTrue(loopCandidates.isNotEmpty())
        assertTrue(loopCandidates.any { it.text in setOf("O", "0", "Q", "o") })

        // Vertical + top bar stroke in Nepali mode yields Devanagari candidates
        val nepaliShiro = HandwritingStroke(
            points = listOf(
                HandwritingPoint(60f, 50f),
                HandwritingPoint(180f, 50f)
            )
        )
        val nepaliStem = HandwritingStroke(
            points = listOf(
                HandwritingPoint(120f, 50f),
                HandwritingPoint(120f, 160f),
                HandwritingPoint(90f, 120f),
                HandwritingPoint(150f, 130f)
            )
        )
        val devCandidates = HandwritingRecognitionEngine.recognizeCandidates(
            strokes = listOf(nepaliShiro, nepaliStem),
            scriptMode = HandwritingScriptMode.NEPALI_DEVANAGARI
        )
        assertNotNull(devCandidates.firstOrNull())
        assertTrue(devCandidates.any { it.isNepaliCandidate() })
    }

    @Test
    fun developerDetailsAnd24HourAutoUpdateRulesAreValid() {
        assertEquals("MindSparQ Education and Technology", DeveloperInfo.ORGANIZATION)
        assertEquals("Samay Budhathoki Chhetri", DeveloperInfo.FOUNDER)
        assertEquals("Butwal-11, Kalikanagar, Nepal", DeveloperInfo.LOCATION)
        assertEquals("+977 9857058666", DeveloperInfo.ESEWA_NUMBER)
        assertEquals("merokhoj@gmail.com", DeveloperInfo.EMAIL)
        assertEquals("https://mindsparqeducation.com.np", DeveloperInfo.WEBSITE_URL)
        assertEquals("Let's Learn. Innovate. Create.", DeveloperInfo.MOTTO)
        assertEquals(5, DeveloperInfo.SERVICES.size)

        val now = 1_800_000_000_000L
        assertTrue(AppUpdateCoordinator.isCheckDue(0L, now))
        assertFalse(AppUpdateCoordinator.isCheckDue(now - (12L * 60L * 60L * 1000L), now))
        assertTrue(AppUpdateCoordinator.isCheckDue(now - AppUpdateCoordinator.UPDATE_INTERVAL_MS, now))

        assertTrue(AppUpdateCoordinator.isNewerVersion(2, 1))
        assertFalse(AppUpdateCoordinator.isNewerVersion(1, 1))
        assertFalse(AppUpdateCoordinator.isNewerVersion(0, 1))

        val parsed = AppUpdateCoordinator.parseVersionManifestJson(
            """{"versionCode": 2, "versionName": "1.1.0", "releaseNotes": "Voice improvements", "playStoreUrl": "https://play.google.com/store/apps/details?id=com.mindsparq.keyboard"}"""
        )
        assertNotNull(parsed)
        assertEquals(2, parsed!!.versionCode)
        assertEquals("1.1.0", parsed.versionName)
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.mindsparq.keyboard",
            AppUpdateCoordinator.sanitizeStoreUrl(parsed.storeUrl, "com.mindsparq.keyboard")
        )
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.mindsparq.keyboard",
            AppUpdateCoordinator.sanitizeStoreUrl("https://evil.example/update.apk", "com.mindsparq.keyboard")
        )
    }

    @Test
    fun keyboardGeometryEngineResolvesKeyHeightAndWidthIndependently() {
        val baseConfig = KeyboardConfigState(
            showNumberRow = false,
            keyboardHeightDp = 290f,
            keyHeightDp = 54f,
            keyWidthScale = 1.0f,
            keyFontSizeSp = 22f,
            subLabelFontSizeSp = 11f,
            actionIconSizeDp = 24f
        )
        val baseResolved = KeyboardGeometryEngine.resolve(
            config = baseConfig,
            rowCount = 4,
            availableWindowWidthDp = 400f
        )

        // 1. Changing keyboardHeightDp scales container/rows without mutating keyHeightDp
        val tallerBoard = KeyboardGeometryEngine.resolve(
            config = baseConfig.copy(keyboardHeightDp = 390f),
            rowCount = 4,
            availableWindowWidthDp = 400f
        )
        assertTrue(tallerBoard.totalBoardHeightDp > baseResolved.totalBoardHeightDp)
        assertTrue(tallerBoard.rowSlotHeightDp > baseResolved.rowSlotHeightDp)

        // 2. Changing keyHeightDp independently shrinks or grows keyRowHeightDp inside the container
        val shorterKeys = KeyboardGeometryEngine.resolve(
            config = baseConfig.copy(keyHeightDp = 42f),
            rowCount = 4,
            availableWindowWidthDp = 400f
        )
        val tallerKeys = KeyboardGeometryEngine.resolve(
            config = baseConfig.copy(keyHeightDp = 66f),
            rowCount = 4,
            availableWindowWidthDp = 400f
        )
        assertTrue(shorterKeys.keyRowHeightDp < baseResolved.keyRowHeightDp)
        assertTrue(shorterKeys.keyRowHeightDp < shorterKeys.rowSlotHeightDp)
        assertTrue(tallerKeys.keyRowHeightDp > baseResolved.keyRowHeightDp)
        assertEquals(22f, baseResolved.alphabetFontSizeSp, 0.1f)
        assertEquals(11f, baseResolved.subLabelFontSizeSp, 0.1f)
        assertEquals(24f, baseResolved.actionIconSizeDp, 0.1f)

        // 3. Uniform key widths across 10-key, 9-key, and 7-char+Shift+Backspace rows
        val hGap = baseResolved.horizontalSpacingDp
        val tenRowSpan = (10f * baseResolved.unitKeyWidthDp) + (9f * hGap)
        val nineRowSpan = (9f * baseResolved.unitKeyWidthDp) + (8f * hGap) + (2f * baseResolved.nineKeyRowSideInsetDp)
        val sevenActionSpan = (2f * baseResolved.sevenKeySideActionWidthDp) + (7f * baseResolved.unitKeyWidthDp) + (8f * hGap)
        assertEquals(tenRowSpan, nineRowSpan, 0.05f)
        assertEquals(tenRowSpan, sevenActionSpan, 0.05f)

        // 4. Standard row weights sum to 10.0 across English QWERTY
        val enRows = KeyboardLayouts.getRows(InputLanguageMode.ENGLISH, KeyboardLayer.ALPHA, useNepaliDigits = false, splitTablet = false)
        assertEquals(10f, enRows[0].sumOf { it.weight.toDouble() }.toFloat(), 0.05f)
        assertEquals(10f, enRows[2].sumOf { it.weight.toDouble() }.toFloat(), 0.05f)
        assertEquals(10f, enRows[3].sumOf { it.weight.toDouble() }.toFloat(), 0.05f)
    }

    @Test
    fun dayNightThemeResolutionWorksAcrossModes() {
        val dayForced = KeyboardConfigState(themePreset = ThemePresetId.PROFESSIONAL_DARK, dayNightMode = DayNightMode.DAY)
        assertFalse(resolveIsDarkTheme(dayForced, systemDark = true))
        val dayPalette = resolveKeyboardPalette(dayForced, systemDark = true)
        assertTrue(dayPalette.boardBackground != androidx.compose.ui.graphics.Color(0xFF11161C))

        val nightForced = KeyboardConfigState(themePreset = ThemePresetId.OCEAN_BLUE, dayNightMode = DayNightMode.NIGHT)
        assertTrue(resolveIsDarkTheme(nightForced, systemDark = false))
        val nightPalette = resolveKeyboardPalette(nightForced, systemDark = false)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF11161C), nightPalette.boardBackground)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF60A5FA), nightPalette.accent)

        val systemAuto = KeyboardConfigState(themePreset = ThemePresetId.PROFESSIONAL_TEAL, dayNightMode = DayNightMode.SYSTEM)
        assertFalse(resolveIsDarkTheme(systemAuto, systemDark = false))
        assertTrue(resolveIsDarkTheme(systemAuto, systemDark = true))
    }

    @Test
    fun smartClipboardFiltersSortPinnedToTopAndSnippetCategories() {
        val clips = listOf(
            DecryptedClipItem(1L, "Normal newer note", "TEXT", isPinned = false, isFavorite = false, createdAt = 300L, expiresAt = null),
            DecryptedClipItem(2L, "Pinned older address", "TEXT", isPinned = true, isFavorite = false, createdAt = 100L, expiresAt = null),
            DecryptedClipItem(3L, "https://mindsparqeducation.com.np", "URL", isPinned = false, isFavorite = true, createdAt = 200L, expiresAt = null)
        )
        val sortedAll = SmartClipboardManager.filterAndSortClips(clips, query = "", category = "ALL")
        assertEquals(listOf(2L, 1L, 3L), sortedAll.map { it.id })

        val pinnedOnly = SmartClipboardManager.filterAndSortClips(clips, query = "", category = "PINNED")
        assertEquals(listOf(2L), pinnedOnly.map { it.id })

        val urlSearch = SmartClipboardManager.filterAndSortClips(clips, query = "mindsparq", category = "URL")
        assertEquals(listOf(3L), urlSearch.map { it.id })

        val snippets = listOf(
            TextSnippetEntity(1L, "/biz", "Business Intro", "MindSparQ Tech", "Business"),
            TextSnippetEntity(2L, "/np", "Namaste", "नमस्ते!", "Nepali"),
            TextSnippetEntity(3L, "/code", "Composable", "@Composable fun Box()", "Coding")
        )
        assertEquals(listOf("Business", "Nepali", "Personal", "Coding", "Greeting"), SmartClipboardManager.SNIPPET_CATEGORIES)
        assertEquals(listOf(1L), SmartClipboardManager.filterSnippets(snippets, category = "Business").map { it.id })
        assertEquals(listOf(2L), SmartClipboardManager.filterSnippets(snippets, category = "Nepali").map { it.id })
        assertEquals(listOf(3L), SmartClipboardManager.filterSnippets(snippets, category = "All", query = "Composable").map { it.id })
    }

    @Test
    fun traditionalNepaliLayoutHasAuthenticRemingtonDualGlyphsAndQuickMatras() {
        val rows = KeyboardLayouts.getRows(
            language = InputLanguageMode.TRADITIONAL_NEPALI,
            layer = KeyboardLayer.ALPHA,
            useNepaliDigits = true,
            splitTablet = false
        )
        assertEquals(4, rows.size)
        val allKeys = rows.flatten()
        val charKeys = allKeys.filter { it.type == com.mindsparq.keyboard.ime.KeyType.CHAR }
        assertTrue(charKeys.isNotEmpty())
        assertTrue(charKeys.all { !it.subLabel.isNullOrBlank() })

        val kaKey = charKeys.first { it.label == "क" }
        assertEquals("ख", kaKey.shiftLabel)
        assertEquals("ख", kaKey.subLabel)
        assertTrue(kaKey.alternates.contains("क्ष"))

        val halantaKey = charKeys.first { it.label == "्" }
        assertEquals("क्ष", halantaKey.shiftLabel)
        assertTrue(halantaKey.alternates.containsAll(listOf("क्ष", "त्र", "ज्ञ")))

        assertTrue(TraditionalQuickMatraItems.containsAll(listOf("्", "ा", "ि", "ी", "क्ष", "त्र", "ज्ञ", "।")))
    }

    private fun com.mindsparq.keyboard.engine.handwriting.InkCandidate.isNepaliCandidate(): Boolean =
        text.any { it in '\u0900'..'\u097F' }
}
