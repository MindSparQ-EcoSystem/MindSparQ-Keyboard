package com.example

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.example.core.security.PrivacyGuard
import com.example.core.data.FancyFontStyle
import com.example.core.data.FontChoice
import com.example.core.data.KeySoundProfile
import com.example.core.data.KeyboardConfigState
import com.example.core.data.ToolbarActionId
import com.example.engine.emoji.AnimatedStickerGifGenerator
import com.example.engine.handwriting.HandwritingPoint
import com.example.engine.handwriting.HandwritingRecognitionEngine
import com.example.engine.handwriting.HandwritingScriptMode
import com.example.engine.handwriting.HandwritingStroke
import com.example.engine.handwriting.InkGesture
import com.example.engine.nepali.FancyFontEngine
import com.example.engine.nepali.NepaliUnicodeUtils
import com.example.engine.nepali.RomanNepaliTransliterator
import com.example.engine.voice.VoiceCommand
import com.example.engine.voice.VoiceInputController
import com.example.engine.voice.VoiceUiState
import com.example.ime.PreviewInputBridge
import com.example.ime.QuickMathEvaluator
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

    private fun com.example.engine.handwriting.InkCandidate.isNepaliCandidate(): Boolean =
        text.any { it in '\u0900'..'\u097F' }
}
