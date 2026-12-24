package com.mindsparq.keyboard.engine.nepali

import com.mindsparq.keyboard.core.data.InputLanguageMode
import com.mindsparq.keyboard.core.data.PersonalDictionaryDao
import java.util.Locale

data class WordSuggestion(
    val word: String,
    val isAutocorrect: Boolean = false,
    val isPersonal: Boolean = false,
    val synonyms: List<String> = emptyList(),
    val antonyms: List<String> = emptyList()
)

data class DictionaryEntry(
    val word: String,
    val language: String,
    val partOfSpeech: String,
    val ipa: String,
    val meaningEn: String,
    val meaningNe: String,
    val synonyms: List<String>,
    val antonyms: List<String>,
    val example: String,
    val isVerifiedLocal: Boolean = true
)

/**
 * Offline-first dictionary, autocorrect, next-word prediction, and bilingual
 * English-Nepali Word Intelligence engine.
 */
class NepaliDictionaryEngine(private val personalDao: PersonalDictionaryDao) {

    private val sessionBigrams = HashMap<String, LinkedHashMap<String, Int>>()

    private val localDictionaryEntries: List<DictionaryEntry> = listOf(
        DictionaryEntry(
            word = "Beautiful",
            language = "English",
            partOfSpeech = "Adjective",
            ipa = "/ˈbjuː.tɪ.fəl/",
            meaningEn = "Pleasing the senses or mind aesthetically.",
            meaningNe = "सुन्दर, मनमोहक, आकर्षक।",
            synonyms = listOf("Attractive", "Gorgeous", "Lovely", "Radiant"),
            antonyms = listOf("Ugly", "Unattractive", "Plain"),
            example = "She has a beautiful smile. (उनको मुस्कान सुन्दर छ।)"
        ),
        DictionaryEntry(
            word = "Namaste",
            language = "Nepali / Sanskrit",
            partOfSpeech = "Interjection / Noun",
            ipa = "/ˈnʌm.ə.steɪ/",
            meaningEn = "A respectful traditional Nepali greeting meaning 'I bow to the divine in you'.",
            meaningNe = "अभिवादन वा सम्मान प्रकट गर्ने नेपाली शब्द (नमस्कार)।",
            synonyms = listOf("Namaskar", "Pranam", "Greetings"),
            antonyms = listOf("Farewell"),
            example = "Namaste, tapailai kasto chha? (नमस्ते, तपाईंलाई कस्तो छ?)"
        ),
        DictionaryEntry(
            word = "नमस्ते",
            language = "Nepali",
            partOfSpeech = "नाम / विस्मयादिबोधक",
            ipa = "/nəməste/",
            meaningEn = "Respectful greeting used when meeting or parting.",
            meaningNe = "अभिवादन, नमस्कार वा आदरपूर्वक गरिने प्रणाम।",
            synonyms = listOf("नमस्कार", "प्रणाम", "अभिवादन"),
            antonyms = listOf("बिदाइ"),
            example = "बिहान उठेर आमाबुबालाई नमस्ते गरियो।"
        ),
        DictionaryEntry(
            word = "Productive",
            language = "English",
            partOfSpeech = "Adjective",
            ipa = "/prəˈdʌk.tɪv/",
            meaningEn = "Achieving or producing a significant amount of useful results.",
            meaningNe = "उत्पादनशील, फलदायी, उपयोगी नतिजा दिने।",
            synonyms = listOf("Effective", "Fruitful", "Efficient", "Constructive"),
            antonyms = listOf("Unproductive", "Idle", "Ineffective"),
            example = "We had a very productive morning meeting."
        ),
        DictionaryEntry(
            word = "Resilient",
            language = "English",
            partOfSpeech = "Adjective",
            ipa = "/rɪˈzɪl.jənt/",
            meaningEn = "Able to withstand or recover quickly from difficult conditions.",
            meaningNe = "लचिलो, कठिन परिस्थितिबाट छिट्टै उत्रन सक्ने।",
            synonyms = listOf("Adaptable", "Strong", "Tough", "Flexible"),
            antonyms = listOf("Fragile", "Brittle", "Weak"),
            example = "Mountain communities are remarkably resilient."
        ),
        DictionaryEntry(
            word = "धन्यवाद",
            language = "Nepali",
            partOfSpeech = "नाम / उद्गार",
            ipa = "/d̪ʱʌnjʌbɑːd̪/",
            meaningEn = "Thank you; an expression of gratitude.",
            meaningNe = "कृतज्ञता वा आभार प्रकट गर्ने शब्द।",
            synonyms = listOf("आभार", "कृतज्ञता", "शुक्रिया"),
            antonyms = listOf("अकृतज्ञता"),
            example = "तपाईंको सहयोगको लागि धेरै धन्यवाद।"
        ),
        DictionaryEntry(
            word = "शिक्षा",
            language = "Nepali",
            partOfSpeech = "नाम",
            ipa = "/ɕɪkʂɑː/",
            meaningEn = "Education, learning, and the acquisition of knowledge.",
            meaningNe = "ज्ञान, सीप र संस्कार सिक्ने तथा सिकाउने प्रक्रिया।",
            synonyms = listOf("विद्या", "ज्ञान", "पढाइ"),
            antonyms = listOf("अज्ञान"),
            example = "गुणस्तरीय शिक्षा सबैको अधिकार हो।"
        ),
        DictionaryEntry(
            word = "सगरमाथा",
            language = "Nepali",
            partOfSpeech = "व्यक्तिवाचक नाम",
            ipa = "/sʌɡʌrmɑːt̪ʰɑː/",
            meaningEn = "Mount Everest, the highest peak on Earth (8,848.86 m), located in Nepal.",
            meaningNe = "विश्वको सर्वोच्च शिखर (८,८४८.८६ मिटर), नेपालमा अवस्थित।",
            synonyms = listOf("चोमोलुङ्मा", "एभरेष्ट"),
            antonyms = emptyList(),
            example = "सगरमाथा नेपालको गौरव हो।"
        ),
        DictionaryEntry(
            word = "Knowledge",
            language = "English",
            partOfSpeech = "Noun",
            ipa = "/ˈnɒl.ɪdʒ/",
            meaningEn = "Facts, information, and skills acquired through experience or education.",
            meaningNe = "ज्ञान, बोध, अनुभव वा अध्ययनबाट प्राप्त जानकारी।",
            synonyms = listOf("Wisdom", "Understanding", "Insight", "Learning"),
            antonyms = listOf("Ignorance"),
            example = "Knowledge grows when shared."
        ),
        DictionaryEntry(
            word = "Gratitude",
            language = "English",
            partOfSpeech = "Noun",
            ipa = "/ˈɡræt.ɪ.tjuːd/",
            meaningEn = "The quality of being thankful and appreciative.",
            meaningNe = "कृतज्ञता, आभार, धन्यवाद भाव।",
            synonyms = listOf("Thankfulness", "Appreciation", "Gratefulness"),
            antonyms = listOf("Ingratitude"),
            example = "Express gratitude every day."
        )
    )

    suspend fun getSuggestions(
        currentWord: String,
        previousWord: String?,
        languageMode: InputLanguageMode,
        mixedNepaliEnglish: Boolean
    ): List<WordSuggestion> {
        val trimmed = currentWord.trim()
        if (trimmed.isEmpty()) {
            return getNextWordPredictions(previousWord, languageMode)
        }

        val results = mutableListOf<WordSuggestion>()
        val seen = HashSet<String>()

        fun add(word: String, isAutocorrect: Boolean = false, isPersonal: Boolean = false) {
            if (word.isNotBlank() && seen.add(word)) {
                // Look up synonyms and antonyms from local dictionary
                val dictEntries = lookupLocalDictionary(word)
                val dictEntry = dictEntries.firstOrNull()
                val syns = dictEntry?.synonyms?.take(3)?.toList() ?: emptyList()
                val ants = dictEntry?.antonyms?.take(3)?.toList() ?: emptyList()
                results.add(WordSuggestion(word, isAutocorrect, isPersonal, syns, ants))
            }
        }

        if (languageMode == InputLanguageMode.ROMANIZED_NEPALI) {
            val translit = RomanNepaliTransliterator.transliterateCandidates(trimmed, mixedNepaliEnglish)
            translit.take(4).forEach { cand ->
                add(cand.text, isAutocorrect = cand.isNepali && cand.confidence >= 0.90f)
            }
        }

        // Personal dictionary hits
        val personalHits = runCatching { personalDao.searchByPrefix(trimmed) }.getOrDefault(emptyList())
        personalHits.take(2).forEach { add(it.word, isPersonal = true) }

        val lower = trimmed.lowercase(Locale.US)
        val activeVocab = MultilingualLexicon.vocabularyFor(languageMode)

        if (languageMode == InputLanguageMode.ENGLISH ||
            (languageMode == InputLanguageMode.ROMANIZED_NEPALI && mixedNepaliEnglish)
        ) {
            val englishHits = MultilingualLexicon.englishWords
                .filter { it.startsWith(lower) }
                .take(4)
            englishHits.forEach { add(applyCaseTemplate(it, trimmed)) }
        } else if (languageMode != InputLanguageMode.ROMANIZED_NEPALI) {
            activeVocab
                .filter { it.startsWith(trimmed, ignoreCase = true) }
                .take(4)
                .forEach { add(applyCaseTemplate(it, trimmed)) }
        }

        // Smart Damerau-Levenshtein autocorrect across all languages (handles transpositions, typos)
        val shouldAutocorrect = lower.length >= 3 &&
            languageMode != InputLanguageMode.ROMANIZED_NEPALI &&
            activeVocab.none { it.equals(trimmed, ignoreCase = true) } &&
            personalHits.none { it.word.equals(trimmed, ignoreCase = true) }

        if (shouldAutocorrect) {
            val maxDist = if (lower.length >= 5) 2 else 1
            val bestCorrection = activeVocab
                .asSequence()
                .map { candidate ->
                    val dist = GlideTypingEngine.damerauLevenshtein(
                        lower,
                        candidate.lowercase(Locale.US),
                        maxDist = maxDist
                    )
                    candidate to dist
                }
                .filter { it.second in 1..maxDist }
                .sortedWith(
                    compareBy<Pair<String, Int>> { it.second }
                        .thenByDescending { it.first.first().equals(lower.first(), ignoreCase = true) }
                )
                .firstOrNull()
                ?.first

            if (bestCorrection != null) {
                val cased = applyCaseTemplate(bestCorrection, trimmed)
                results.removeAll { it.word.equals(cased, ignoreCase = true) }
                results.add(0, WordSuggestion(cased, isAutocorrect = true))
            }
        }

        return results.take(5)
    }

    suspend fun resolveGlideCandidates(
        visitedKeys: List<String>,
        languageMode: InputLanguageMode,
        mixedNepaliEnglish: Boolean
    ): List<WordSuggestion> {
        if (visitedKeys.size < 2) return emptyList()
        val rawPath = visitedKeys.joinToString("")
        val personalWords = runCatching {
            personalDao.searchByPrefix(visitedKeys.first()).map { it.word }
        }.getOrDefault(emptyList())

        val vocab = if (languageMode == InputLanguageMode.ROMANIZED_NEPALI) {
            MultilingualLexicon.englishWords
        } else {
            MultilingualLexicon.vocabularyFor(languageMode)
        }

        val matches = GlideTypingEngine.matchCandidates(
            visitedKeys = visitedKeys,
            vocabulary = vocab,
            personalWords = personalWords,
            maxResults = 4
        )

        if (languageMode == InputLanguageMode.ROMANIZED_NEPALI) {
            val translit = RomanNepaliTransliterator.transliterateCandidates(rawPath, mixedNepaliEnglish)
                .take(2)
                .map { WordSuggestion(it.text, isAutocorrect = it.isNepali && it.confidence >= 0.85f) }
            val englishMatches = if (mixedNepaliEnglish) {
                matches.map { WordSuggestion(it, isAutocorrect = false) }
            } else {
                emptyList()
            }
            return (translit + englishMatches).distinctBy { it.word }.take(4)
        }

        return matches.mapIndexed { index, word ->
            WordSuggestion(word = word, isAutocorrect = index == 0)
        }
    }

    private fun getNextWordPredictions(
        previousWord: String?,
        languageMode: InputLanguageMode
    ): List<WordSuggestion> {
        val prev = previousWord?.trim().orEmpty()
        // Never show random starter clutter ("I", "Hello", "Thanks") when the field is empty
        if (prev.isEmpty()) {
            return emptyList()
        }

        val results = mutableListOf<String>()
        val seen = HashSet<String>()

        fun add(word: String) {
            if (word.isNotBlank() && seen.add(word.lowercase(Locale.US))) {
                results.add(word)
            }
        }

        // Personal session bigrams take top priority
        val key = "${languageMode.code}:${prev.lowercase(Locale.US)}"
        sessionBigrams[key]
            ?.entries
            ?.sortedByDescending { it.value }
            ?.take(2)
            ?.forEach { add(it.key) }

        val langBigrams = MultilingualLexicon.nextWordBigrams[languageMode]
            ?: if (languageMode == InputLanguageMode.TRADITIONAL_NEPALI || languageMode == InputLanguageMode.ROMANIZED_NEPALI) {
                MultilingualLexicon.nextWordBigrams[InputLanguageMode.DEVANAGARI_UNICODE]
            } else null

        langBigrams?.get(prev)?.forEach { add(it) }
        langBigrams?.get(prev.lowercase(Locale.US))?.forEach { add(it) }

        // Cross-check Nepali & English bigrams for Romanized mixed mode
        if (languageMode == InputLanguageMode.ROMANIZED_NEPALI) {
            MultilingualLexicon.nextWordBigrams[InputLanguageMode.ENGLISH]
                ?.get(prev.lowercase(Locale.US))
                ?.forEach { add(it) }
        }

        return results.take(4).map { WordSuggestion(it) }
    }

    fun learnBigram(
        previousWord: String?,
        currentWord: String,
        language: InputLanguageMode,
        isSensitiveField: Boolean
    ) {
        if (isSensitiveField) return
        val prev = previousWord?.trim().orEmpty()
        val curr = currentWord.trim()
        if (prev.isEmpty() || curr.length < 2 || curr.length > 32) return
        val key = "${language.code}:${prev.lowercase(Locale.US)}"
        val followers = sessionBigrams.getOrPut(key) { LinkedHashMap() }
        followers[curr] = (followers[curr] ?: 0) + 1
    }

    suspend fun learnWord(word: String, language: InputLanguageMode, isSensitiveField: Boolean) {
        if (isSensitiveField) return
        val clean = word.trim()
        if (clean.length < 2 || clean.length > 40) return
        val langTag = language.code
        val existing = personalDao.findExact(clean, langTag)
        if (existing != null) {
            personalDao.upsert(existing.copy(frequency = existing.frequency + 1, lastUsedAt = System.currentTimeMillis()))
        } else {
            personalDao.upsert(
                com.mindsparq.keyboard.core.data.PersonalWordEntity(
                    word = clean,
                    language = langTag,
                    frequency = 1
                )
            )
        }
    }

    fun lookupLocalDictionary(query: String): List<DictionaryEntry> {
        val clean = query.trim()
        if (clean.isEmpty()) return localDictionaryEntries
        val lower = clean.lowercase(Locale.US)
        return localDictionaryEntries.filter { entry ->
            entry.word.lowercase(Locale.US).contains(lower) ||
                entry.meaningEn.lowercase(Locale.US).contains(lower) ||
                entry.meaningNe.contains(clean) ||
                entry.synonyms.any { it.lowercase(Locale.US).contains(lower) }
        }
    }

    private fun applyCaseTemplate(candidate: String, typed: String): String {
        if (typed.isEmpty()) return candidate
        if (typed.length > 1 && typed.all { !it.isLetter() || it.isUpperCase() }) {
            return candidate.uppercase(Locale.US)
        }
        if (typed[0].isUpperCase() && candidate[0].isLowerCase()) {
            return candidate.replaceFirstChar { it.titlecase(Locale.US) }
        }
        return candidate
    }
}
