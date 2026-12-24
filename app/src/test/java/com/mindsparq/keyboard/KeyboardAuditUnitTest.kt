package com.mindsparq.keyboard

import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.mindsparq.keyboard.core.data.AppLanguage
import com.mindsparq.keyboard.core.data.InputLanguageMode
import com.mindsparq.keyboard.core.data.PersonalDictionaryDao
import com.mindsparq.keyboard.core.data.PersonalWordEntity
import com.mindsparq.keyboard.core.data.resolveAppStrings
import com.mindsparq.keyboard.engine.nepali.GlideTypingEngine
import com.mindsparq.keyboard.engine.nepali.MultilingualLexicon
import com.mindsparq.keyboard.engine.nepali.NepaliDictionaryEngine
import com.mindsparq.keyboard.ime.BackspaceGestureAction
import com.mindsparq.keyboard.ime.GestureRecognitionEngine
import com.mindsparq.keyboard.ime.ImeEnterAction
import com.mindsparq.keyboard.ime.InputContextEngine
import com.mindsparq.keyboard.ime.InputContextKind
import com.mindsparq.keyboard.ime.KeyType
import com.mindsparq.keyboard.ime.KeyboardGeometryEngine
import com.mindsparq.keyboard.ime.KeyboardLayer
import com.mindsparq.keyboard.ime.KeyboardLayouts
import com.mindsparq.keyboard.ime.PreviewInputBridge
import com.mindsparq.keyboard.ime.TextEditingEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardAuditUnitTest {

    private class FakePersonalDictionaryDao : PersonalDictionaryDao {
        private val items = mutableListOf<PersonalWordEntity>()

        override fun observeAll(): Flow<List<PersonalWordEntity>> = flowOf(items.toList())

        override suspend fun searchByPrefix(prefix: String): List<PersonalWordEntity> =
            items.filter { it.word.startsWith(prefix, ignoreCase = true) }

        override suspend fun findExact(word: String, language: String): PersonalWordEntity? =
            items.firstOrNull { it.word == word && it.language == language }

        override suspend fun upsert(entity: PersonalWordEntity): Long {
            items.removeAll { it.word == entity.word && it.language == entity.language }
            items.add(entity)
            return 1L
        }

        override suspend fun deleteById(id: Long) {
            items.removeAll { it.id == id }
        }

        override suspend fun clearAll() {
            items.clear()
        }
    }

    @Test
    fun textEditingEngineAcceleratesRepeatDelayMonotonicallyWithinBounds() {
        val d0 = TextEditingEngine.repeatDelayMs(baseIntervalMs = 60, repeatCount = 0)
        val d6 = TextEditingEngine.repeatDelayMs(baseIntervalMs = 60, repeatCount = 6)
        val d18 = TextEditingEngine.repeatDelayMs(baseIntervalMs = 60, repeatCount = 18)
        val d35 = TextEditingEngine.repeatDelayMs(baseIntervalMs = 60, repeatCount = 35)

        assertTrue(d0 >= d6)
        assertTrue(d6 >= d18)
        assertTrue(d18 >= d35)
        assertTrue(d35 in 18L..110L)

        // Clamps out-of-range base intervals safely
        assertTrue(TextEditingEngine.repeatDelayMs(baseIntervalMs = 5, repeatCount = 50) >= 18L)
        assertTrue(TextEditingEngine.repeatDelayMs(baseIntervalMs = 500, repeatCount = 0) <= 110L)
    }

    @Test
    fun textEditingEngineDeletesGraphemesWordsAndSentencesSafely() {
        // Devanagari conjunct/matra single grapheme ("स्ते" is a conjunct cluster)
        val matraText = "नमस्ते"
        val graphemeLen = TextEditingEngine.singleGraphemeDeleteLength(matraText)
        assertEquals("नम", matraText.dropLast(graphemeLen))

        // Word deletion in English & Nepali including trailing spaces
        val enText = "hello world   "
        val enWordLen = TextEditingEngine.lastWordDeleteLength(enText)
        assertEquals("hello ", enText.dropLast(enWordLen))

        val neText = "नमस्ते नेपाल "
        val neWordLen = TextEditingEngine.lastWordDeleteLength(neText)
        assertEquals("नमस्ते ", neText.dropLast(neWordLen))

        // Newline deletes only newline
        assertEquals(1, TextEditingEngine.lastWordDeleteLength("hello\n"))

        // Sentence deletion in English & Nepali (purna biram)
        val enMulti = "First sentence. Second sentence"
        val enSentenceLen = TextEditingEngine.lastSentenceDeleteLength(enMulti)
        assertEquals("First sentence.", enMulti.dropLast(enSentenceLen))

        val neMulti = "पहिलो वाक्य। दोस्रो वाक्य"
        val neSentenceLen = TextEditingEngine.lastSentenceDeleteLength(neMulti)
        assertEquals("पहिलो वाक्य।", neMulti.dropLast(neSentenceLen))
    }

    @Test
    fun inputContextEngineDetectsFieldsAndProtectsSecureInputs() {
        val emailInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            imeOptions = EditorInfo.IME_ACTION_NEXT
        }
        val emailCtx = InputContextEngine.analyze(emailInfo, smartContextEnabled = true)
        assertEquals(InputContextKind.EMAIL, emailCtx.kind)
        assertEquals(ImeEnterAction.NEXT, emailCtx.enterAction)
        assertTrue(emailCtx.quickContextChips.contains("@"))
        assertTrue(emailCtx.quickContextChips.contains(".com"))
        assertFalse(emailCtx.isPasswordField)

        val passwordInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            imeOptions = EditorInfo.IME_ACTION_DONE
        }
        val passwordCtx = InputContextEngine.analyze(passwordInfo, smartContextEnabled = true)
        assertEquals(InputContextKind.PASSWORD, passwordCtx.kind)
        assertEquals(ImeEnterAction.DONE, passwordCtx.enterAction)
        assertTrue(passwordCtx.isPasswordField)
        assertTrue(passwordCtx.isSecureField)
        assertTrue(passwordCtx.disableLearning)
        assertTrue(passwordCtx.disablePredictions)

        val phoneInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_PHONE
        }
        val phoneCtx = InputContextEngine.analyze(phoneInfo, smartContextEnabled = true)
        assertEquals(InputContextKind.PHONE, phoneCtx.kind)
        assertTrue(phoneCtx.usesNumericKeypad)

        val decimalInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val decimalCtx = InputContextEngine.analyze(decimalInfo, smartContextEnabled = true)
        assertEquals(InputContextKind.DECIMAL, decimalCtx.kind)
        assertTrue(decimalCtx.usesNumericKeypad)

        val urlInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
        }
        val urlCtx = InputContextEngine.analyze(urlInfo, smartContextEnabled = true)
        assertEquals(InputContextKind.URL, urlCtx.kind)
        assertEquals(ImeEnterAction.GO, urlCtx.enterAction)
        assertTrue(urlCtx.quickContextChips.contains("https://"))

        val searchInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_NORMAL
            imeOptions = EditorInfo.IME_ACTION_SEARCH
        }
        val searchCtx = InputContextEngine.analyze(searchInfo, smartContextEnabled = true)
        assertEquals(InputContextKind.SEARCH, searchCtx.kind)
        assertEquals(ImeEnterAction.SEARCH, searchCtx.enterAction)

        val incognitoInfo = EditorInfo().apply {
            inputType = InputType.TYPE_CLASS_TEXT
            imeOptions = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
        val incognitoCtx = InputContextEngine.analyze(incognitoInfo, smartContextEnabled = true)
        assertTrue(incognitoCtx.isSecureField)
        assertTrue(incognitoCtx.disableLearning)

        val otpPreview = InputContextEngine.forPlaygroundPreview(InputContextKind.OTP)
        assertEquals(InputContextKind.OTP, otpPreview.kind)
        assertTrue(otpPreview.usesNumericKeypad)
        assertTrue(otpPreview.disableLearning)
    }

    @Test
    fun keyboardLayoutsAdaptToContextAndProvideAllNineLanguages() {
        val phoneRows = KeyboardLayouts.getRowsForContext(
            language = InputLanguageMode.ENGLISH,
            layer = KeyboardLayer.ALPHA,
            fieldContext = InputContextEngine.forPlaygroundPreview(InputContextKind.PHONE),
            useNepaliDigits = false,
            splitTablet = false
        )
        assertEquals(4, phoneRows.size)
        assertTrue(phoneRows.flatten().any { it.output == "+" })
        assertTrue(phoneRows.flatten().any { it.output == "*" })
        assertTrue(phoneRows.flatten().any { it.output == "#" })

        val emailRows = KeyboardLayouts.getRowsForContext(
            language = InputLanguageMode.ENGLISH,
            layer = KeyboardLayer.ALPHA,
            fieldContext = InputContextEngine.forPlaygroundPreview(InputContextKind.EMAIL),
            useNepaliDigits = false,
            splitTablet = false
        )
        assertTrue(emailRows.last().any { it.output == "@" })

        val urlRows = KeyboardLayouts.getRowsForContext(
            language = InputLanguageMode.ENGLISH,
            layer = KeyboardLayer.ALPHA,
            fieldContext = InputContextEngine.forPlaygroundPreview(InputContextKind.URL),
            useNepaliDigits = false,
            splitTablet = false
        )
        assertTrue(urlRows.last().any { it.output == "/" })

        // Verify all 9 InputLanguageMode layouts produce non-empty alpha rows with space + enter
        for (mode in InputLanguageMode.entries) {
            val rows = KeyboardLayouts.getRows(
                language = mode,
                layer = KeyboardLayer.ALPHA,
                useNepaliDigits = false,
                splitTablet = false
            )
            assertTrue("Expected >=4 rows for $mode", rows.size >= 4)
            assertTrue(rows.last().any { it.type == KeyType.SPACE })
            assertTrue(rows.last().any { it.type == KeyType.ENTER })
        }

        // Check French AZERTY starts with 'a' and German QWERTZ has 'z' on top row
        val frenchTop = KeyboardLayouts.getRows(InputLanguageMode.FRENCH, KeyboardLayer.ALPHA, false, false).first()
        assertEquals("a", frenchTop.first().label)
        val germanTop = KeyboardLayouts.getRows(InputLanguageMode.GERMAN, KeyboardLayer.ALPHA, false, false).first()
        assertEquals("z", germanTop[5].label)
    }

    @Test
    fun gestureRecognitionEngineClassifiesBackspaceSwipeAndSpacebarSteps() {
        assertEquals(
            BackspaceGestureAction.SWIPE_WORD_DELETE,
            GestureRecognitionEngine.classifyBackspaceDrag(
                dxPx = -60f,
                dyPx = 5f,
                touchSlopPx = 16f,
                swipeWordDeleteEnabled = true
            )
        )
        assertEquals(
            BackspaceGestureAction.NONE,
            GestureRecognitionEngine.classifyBackspaceDrag(
                dxPx = -60f,
                dyPx = 5f,
                touchSlopPx = 16f,
                swipeWordDeleteEnabled = false
            )
        )
        assertEquals(
            BackspaceGestureAction.NONE,
            GestureRecognitionEngine.classifyBackspaceDrag(
                dxPx = -20f,
                dyPx = 40f,
                touchSlopPx = 16f,
                swipeWordDeleteEnabled = true
            )
        )

        val (steps, rem) = GestureRecognitionEngine.computeSpacebarCursorSteps(
            deltaXPx = 60f,
            accumPx = 0f,
            stepThresholdPx = 26f
        )
        assertEquals(2, steps)
        assertEquals(8f, rem, 0.01f)
    }

    @Test
    fun previewInputBridgeSupportsSelectCutCopyPasteDeleteWordAndRedo() {
        val bridge = PreviewInputBridge("Hello MindSparQ world")
        bridge.deleteLastWord()
        assertEquals("Hello MindSparQ ", bridge.textFieldValue.value.text)

        bridge.undo()
        assertEquals("Hello MindSparQ world", bridge.textFieldValue.value.text)
        assertTrue(bridge.canRedo())

        bridge.redo()
        assertEquals("Hello MindSparQ ", bridge.textFieldValue.value.text)

        bridge.selectAll()
        bridge.cutSelected()
        assertEquals("", bridge.textFieldValue.value.text)

        bridge.pasteText()
        assertEquals("Hello MindSparQ ", bridge.textFieldValue.value.text)

        bridge.commitText("First sentence. Second sentence")
        bridge.deleteLastSentence()
        assertTrue(bridge.textFieldValue.value.text.endsWith("First sentence."))
    }

    @Test
    fun appLocalizationFollowsStrictSingleLanguageRuleAcrossAllNineLanguages() {
        val nativeNames = AppLanguage.entries.map { it.nativeName }.toSet()
        assertEquals(AppLanguage.entries.size, nativeNames.size)

        for (lang in AppLanguage.entries) {
            val strings = resolveAppStrings(lang)
            assertEquals(lang, strings.language)
            assertTrue(strings.navHome.isNotBlank())
            assertTrue(strings.next.isNotBlank())
            assertTrue(strings.skip.isNotBlank())
            assertTrue(strings.startUsing.isNotBlank())
            assertTrue(strings.chooseLanguageTitle.isNotBlank())
            assertTrue(strings.toolbarLabels.isNotEmpty())
            assertTrue(strings.enterLabels.containsKey("SEARCH"))

            // Ensure no old bilingual "X / Y" duplication remains
            assertFalse(strings.navHome.contains(" / "))
            assertFalse(strings.next.contains(" / "))
            assertFalse(strings.skip.contains(" / "))
            assertFalse(strings.startUsing.contains(" / "))
        }
    }

    @Test
    fun keyboardGeometryEngineConstrainsFloatingModeWidth() {
        val standard = KeyboardGeometryEngine.resolve(
            config = com.mindsparq.keyboard.core.data.KeyboardConfigState(
                keyboardWidthPercent = 1.0f,
                floatingModeEnabled = false
            ),
            rowCount = 4,
            availableWindowWidthDp = 420f
        )
        val floating = KeyboardGeometryEngine.resolve(
            config = com.mindsparq.keyboard.core.data.KeyboardConfigState(
                keyboardWidthPercent = 1.0f,
                floatingModeEnabled = true
            ),
            rowCount = 4,
            availableWindowWidthDp = 420f
        )
        assertTrue(floating.boardWidthDp < standard.boardWidthDp)
        assertTrue(floating.boardWidthDp <= 372f)
    }

    @Test
    fun dictionaryEngineProvidesStarterSuggestionsForMultilingualLayouts() = runBlocking {
        val engine = NepaliDictionaryEngine(FakePersonalDictionaryDao())

        val hi = engine.getSuggestions("नम", null, InputLanguageMode.HINDI, mixedNepaliEnglish = false)
        assertTrue(hi.any { it.word == "नमस्ते" })

        val es = engine.getSuggestions("hol", null, InputLanguageMode.SPANISH, mixedNepaliEnglish = false)
        assertTrue(es.any { it.word == "hola" })

        val fr = engine.getSuggestions("bon", null, InputLanguageMode.FRENCH, mixedNepaliEnglish = false)
        assertTrue(fr.any { it.word == "bonjour" })

        val de = engine.getSuggestions("hal", null, InputLanguageMode.GERMAN, mixedNepaliEnglish = false)
        assertTrue(de.any { it.word == "hallo" })

        val ar = engine.getSuggestions("مر", null, InputLanguageMode.ARABIC, mixedNepaliEnglish = false)
        assertTrue(ar.any { it.word == "مرحبا" })
    }

    @Test
    fun glideTypingEngineMatchesWordsAndComputesTranspositionDistance() {
        assertEquals(1, GlideTypingEngine.damerauLevenshtein("teh", "the"))
        assertEquals(1, GlideTypingEngine.damerauLevenshtein("form", "from"))
        assertEquals(0, GlideTypingEngine.damerauLevenshtein("hello", "hello"))

        val vocab = MultilingualLexicon.englishWords
        val helloMatches = GlideTypingEngine.matchCandidates(
            visitedKeys = listOf("h", "e", "l", "o"),
            vocabulary = vocab,
            maxResults = 4
        )
        assertTrue("Expected 'hello' in $helloMatches", helloMatches.contains("hello"))

        val thankMatches = GlideTypingEngine.matchCandidates(
            visitedKeys = listOf("t", "h", "a", "n", "k"),
            vocabulary = vocab,
            maxResults = 4
        )
        assertTrue("Expected 'thank' in $thankMatches", thankMatches.contains("thank"))

        // Personal word gets boosted to the top when matching the swipe path
        val boosted = GlideTypingEngine.matchCandidates(
            visitedKeys = listOf("k", "a", "t", "h", "m", "a", "n", "d", "u"),
            vocabulary = vocab,
            personalWords = listOf("Kathmandu"),
            maxResults = 4
        )
        assertEquals("Kathmandu", boosted.firstOrNull())
    }

    @Test
    fun dictionaryEngineHandlesTranspositionAutocorrectCasePreservationAndLearnedBigrams() = runBlocking {
        val engine = NepaliDictionaryEngine(FakePersonalDictionaryDao())

        // Transposition autocorrect in English
        val lowerFix = engine.getSuggestions("teh", null, InputLanguageMode.ENGLISH, mixedNepaliEnglish = false)
        assertTrue("Expected autocorrect 'the' for 'teh' in $lowerFix", lowerFix.any { it.word == "the" && it.isAutocorrect })

        // Case preservation on autocorrect
        val capFix = engine.getSuggestions("Teh", null, InputLanguageMode.ENGLISH, mixedNepaliEnglish = false)
        assertTrue("Expected autocorrect 'The' for 'Teh' in $capFix", capFix.any { it.word == "The" && it.isAutocorrect })

        // Next-word bigrams across languages
        val esNext = engine.getSuggestions("", "buenos", InputLanguageMode.SPANISH, mixedNepaliEnglish = false)
        assertTrue("Expected Spanish next-word prediction in $esNext", esNext.any { it.word == "días" })

        val frNext = engine.getSuggestions("", "merci", InputLanguageMode.FRENCH, mixedNepaliEnglish = false)
        assertTrue("Expected French next-word prediction in $frNext", frNext.any { it.word == "beaucoup" })

        val deNext = engine.getSuggestions("", "guten", InputLanguageMode.GERMAN, mixedNepaliEnglish = false)
        assertTrue("Expected German next-word prediction in $deNext", deNext.any { it.word == "Morgen" })

        val hiNext = engine.getSuggestions("", "आप", InputLanguageMode.HINDI, mixedNepaliEnglish = false)
        assertTrue("Expected Hindi next-word prediction in $hiNext", hiNext.isNotEmpty())

        // Learned session bigrams take top priority and respect sensitive-field block
        engine.learnBigram("MindSparQ", "Keyboard", InputLanguageMode.ENGLISH, isSensitiveField = false)
        val afterLearn = engine.getSuggestions("", "MindSparQ", InputLanguageMode.ENGLISH, mixedNepaliEnglish = false)
        assertEquals("Keyboard", afterLearn.firstOrNull()?.word)

        engine.learnBigram("secret", "pin123", InputLanguageMode.ENGLISH, isSensitiveField = true)
        val afterSensitive = engine.getSuggestions("", "secret", InputLanguageMode.ENGLISH, mixedNepaliEnglish = false)
        assertFalse(afterSensitive.any { it.word == "pin123" })

        // Dictionary-backed glide candidates in English & Spanish
        val enGlide = engine.resolveGlideCandidates(listOf("w", "o", "r", "l", "d"), InputLanguageMode.ENGLISH, false)
        assertTrue("Expected 'world' in $enGlide", enGlide.any { it.word == "world" })
    }

    @Test
    fun allNineAppLanguagesHaveCompleteLocalizedStringsWithoutEnglishFallback() {
        val en = resolveAppStrings(AppLanguage.ENGLISH)
        val distinctStep1Titles = mutableSetOf<String>()
        val distinctDockLabels = mutableSetOf<String>()

        for (lang in AppLanguage.entries) {
            val s = resolveAppStrings(lang)
            distinctStep1Titles.add(s.step1Title)
            distinctDockLabels.add(s.dockKeyboard)

            assertTrue("dockKeyboard blank for $lang", s.dockKeyboard.isNotBlank())
            assertTrue("dragToMoveHint blank for $lang", s.dragToMoveHint.isNotBlank())
            assertTrue("step1Tips empty for $lang", s.step1Tips.isNotEmpty())
            assertFalse("Bilingual slash found in step1Title for $lang", s.step1Title.contains(" / "))
            assertFalse("Bilingual slash found in customizeHubSubtitle for $lang", s.customizeHubSubtitle.contains(" / "))
            assertFalse("Bilingual slash found in dockKeyboard for $lang", s.dockKeyboard.contains(" / "))

            if (lang != AppLanguage.ENGLISH) {
                assertFalse("step1Title leaked English for $lang", s.step1Title == en.step1Title)
                assertFalse("customizeHubSubtitle leaked English for $lang", s.customizeHubSubtitle == en.customizeHubSubtitle)
                assertFalse("step1Tips leaked English for $lang", s.step1Tips == en.step1Tips)
                assertFalse("dragToMoveHint leaked English for $lang", s.dragToMoveHint == en.dragToMoveHint)
            }
        }

        assertEquals(AppLanguage.entries.size, distinctStep1Titles.size)
        assertTrue("Expected localized dockKeyboard strings", distinctDockLabels.size >= AppLanguage.entries.size - 1)
    }

    @Test
    fun previewBridgeEditsAndDeletesStrictlyAtMiddleCursorWithoutJumpingToEnd() {
        val bridge = PreviewInputBridge("")
        bridge.setComposingText("hello")
        bridge.commitText("hello ")
        bridge.setComposingText("world")
        assertEquals("hello world", bridge.textFieldValue.value.text)

        val signalBefore = bridge.selectionResetSignal.value
        // Simulate user tapping between 'e' and 'l' (index 2) while "world" was still composing
        val tappedMiddle = bridge.textFieldValue.value.copy(
            selection = androidx.compose.ui.text.TextRange(2)
        )
        bridge.updateFromExternalField(tappedMiddle)
        assertTrue("Expected selectionResetSignal increment on external tap", bridge.selectionResetSignal.value > signalBefore)

        // Pressing delete must remove 'e' at index 1->2, NOT 'd' from "world" at the end
        bridge.deleteLastGrapheme()
        assertEquals("hllo world", bridge.textFieldValue.value.text)
        assertEquals(1, bridge.textFieldValue.value.selection.start)

        // Typing 'a' must insert right at cursor index 1, NOT jump to the end
        bridge.commitText("a")
        assertEquals("hallo world", bridge.textFieldValue.value.text)
        assertEquals(2, bridge.textFieldValue.value.selection.start)

        // Forward delete removes the next character ('l') at index 2 without moving cursor
        bridge.deleteForwardGrapheme()
        assertEquals("halo world", bridge.textFieldValue.value.text)
        assertEquals(2, bridge.textFieldValue.value.selection.start)
    }

    @Test
    fun cursorWordJumpAndLineBoundariesAndForwardGraphemeWorkOnMultilingualText() {
        assertEquals(2, TextEditingEngine.singleForwardGraphemeDeleteLength("काठमाडौँ"))
        assertEquals(-5, TextEditingEngine.previousWordBoundaryOffset("hello world"))
        assertEquals(5, TextEditingEngine.nextWordBoundaryOffset("world today"))
        assertEquals(-5, TextEditingEngine.lineStartOffset("line1\nhello"))
        assertEquals(5, TextEditingEngine.lineEndOffset("world\nline3"))

        val bridge = PreviewInputBridge("first line\nsecond word third")
        bridge.moveCursorToLineStart()
        assertEquals("first line\n".length, bridge.textFieldValue.value.selection.start)

        bridge.moveCursorByWord(1)
        assertEquals("first line\nsecond".length, bridge.textFieldValue.value.selection.start)

        bridge.moveCursorToLineEnd()
        assertEquals(bridge.textFieldValue.value.text.length, bridge.textFieldValue.value.selection.start)

        bridge.moveCursorByWord(-1)
        assertEquals("first line\nsecond word ".length, bridge.textFieldValue.value.selection.start)
    }

    @Test
    fun toolbarDefaultsAreMinimalAndDeduplicated() {
        val defaultConfig = com.mindsparq.keyboard.core.data.KeyboardConfigState()
        val actions = defaultConfig.enabledToolbarActions
        assertEquals(actions.size, actions.distinct().size)
        assertFalse(actions.contains(com.mindsparq.keyboard.core.data.ToolbarActionId.SETTINGS))
        assertFalse(actions.contains(com.mindsparq.keyboard.core.data.ToolbarActionId.WRITING_TOOLS))
        assertTrue("Expected streamlined default toolbar (<= 7 icons), got ${actions.size}", actions.size <= 7)

        // Legacy bloated CSV migrates cleanly to the minimal essentials set
        val legacy = com.mindsparq.keyboard.core.data.KeyboardConfigState(
            toolbarActionsCsv = "ai,voice,handwriting,emoji,editing,clipboard,fonts,tune,translate,dict,settings"
        )
        assertEquals(actions, legacy.enabledToolbarActions)
    }

    @Test
    fun keyboardGeometryEngineScalesNumericDialpadDigitsLargerThanAlphabets() {
        val geometry = KeyboardGeometryEngine.resolve(
            config = com.mindsparq.keyboard.core.data.KeyboardConfigState(),
            rowCount = 4,
            availableWindowWidthDp = 400f
        )
        assertTrue(
            "Expected numeric pad font (${geometry.numericPadFontSizeSp}) > alphabet font (${geometry.alphabetFontSizeSp})",
            geometry.numericPadFontSizeSp > geometry.alphabetFontSizeSp
        )
        assertTrue(geometry.numericPadFontSizeSp in 28f..42f)
        assertTrue(geometry.numericPadSubLabelFontSizeSp >= 10f)
    }
}


