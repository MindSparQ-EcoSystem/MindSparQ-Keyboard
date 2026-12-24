package com.example.engine.nepali

import com.example.core.data.InputLanguageMode
import com.example.core.data.PersonalDictionaryDao
import java.util.Locale

data class WordSuggestion(
    val word: String,
    val isAutocorrect: Boolean = false,
    val isPersonal: Boolean = false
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

    private val commonEnglishWords = listOf(
        "the", "and", "that", "have", "for", "not", "with", "you", "this", "but",
        "his", "from", "they", "will", "would", "there", "their", "what", "about",
        "which", "when", "make", "like", "time", "just", "know", "take", "people",
        "into", "year", "your", "good", "some", "could", "them", "than", "then",
        "look", "only", "come", "over", "think", "also", "back", "after", "work",
        "first", "well", "even", "want", "because", "these", "give", "most",
        "hello", "hi", "how", "are", "thank", "thanks", "please", "sorry",
        "morning", "evening", "night", "today", "tomorrow", "yesterday", "minutes",
        "hours", "meeting", "email", "message", "reply", "beautiful", "awesome",
        "great", "happy", "project", "keyboard", "nepali", "english", "translate",
        "schedule", "confirm", "update", "report", "important", "friend", "family"
    )

    private val commonNepaliWords = listOf(
        "नमस्ते", "तपाईंलाई", "कस्तो", "छ", "मेरो", "नाम", "नेपाल", "नेपाली",
        "धन्यवाद", "कृपया", "राम्रो", "सञ्चै", "हुन्छ", "होइन", "आज", "भोलि",
        "हिजो", "बिहान", "बेलुका", "राति", "घर", "काम", "समय", "साथी", "परिवार",
        "शुभकामना", "बधाई", "स्वागत", "हजुर", "मलाई", "तिमीलाई", "हामी",
        "तपाईं", "जाँदै", "आउँदै", "गर्दै", "छु", "छौ", "छन्", "पनि", "पानी",
        "खाना", "किताब", "स्कूल", "अफिस", "काठमाडौँ", "पोखरा", "ललितपुर", "भक्तपुर"
    )

    private val englishNextWordBigrams: Map<String, List<String>> = mapOf(
        "i" to listOf("am", "will", "have", "think"),
        "will" to listOf("be", "send", "check", "update"),
        "be" to listOf("there", "back", "ready", "happy"),
        "there" to listOf("in", "soon", "today", "now"),
        "in" to listOf("5 minutes", "10 minutes", "a few minutes", "Nepal"),
        "how" to listOf("are", "is", "about", "much"),
        "are" to listOf("you", "we", "they"),
        "thank" to listOf("you", "you so much", "you for"),
        "good" to listOf("morning", "afternoon", "evening", "night"),
        "please" to listOf("let me know", "check", "send", "confirm"),
        "see" to listOf("you", "you soon", "you tomorrow")
    )

    private val nepaliNextWordBigrams: Map<String, List<String>> = mapOf(
        "नमस्ते" to listOf("तपाईंलाई", "हजुर", "सञ्चै"),
        "तपाईंलाई" to listOf("कस्तो", "धेरै", "धन्यवाद"),
        "कस्तो" to listOf("छ", "छौ", "रहेछ"),
        "मेरो" to listOf("नाम", "घर", "काम", "साथी"),
        "म" to listOf("घर", "अफिस", "स्कूल", "ठीक"),
        "शुभ" to listOf("बिहानी", "रात्रि", "प्रभात", "दिन"),
        "धेरै" to listOf("धन्यवाद", "राम्रो", "खुसी")
    )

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
                results.add(WordSuggestion(word, isAutocorrect, isPersonal))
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
        if (languageMode == InputLanguageMode.ENGLISH ||
            (languageMode == InputLanguageMode.ROMANIZED_NEPALI && mixedNepaliEnglish)
        ) {
            commonEnglishWords
                .filter { it.startsWith(lower) }
                .take(4)
                .forEach { add(it) }

            // Edit-distance 1 autocorrect for English typos >= 3 chars
            if (lower.length >= 3 && results.none { it.word.equals(lower, ignoreCase = true) }) {
                val close = commonEnglishWords.firstOrNull { editDistance1(lower, it) }
                if (close != null) add(close, isAutocorrect = true)
            }
        }

        if (languageMode == InputLanguageMode.DEVANAGARI_UNICODE || languageMode == InputLanguageMode.TRADITIONAL_NEPALI) {
            commonNepaliWords
                .filter { it.startsWith(trimmed) }
                .take(5)
                .forEach { add(it) }
        }

        multilingualSeedWords(languageMode)
            .filter { it.startsWith(trimmed, ignoreCase = true) }
            .take(5)
            .forEach { add(it) }

        return results.take(5)
    }

    private fun multilingualSeedWords(languageMode: InputLanguageMode): List<String> = when (languageMode) {
        InputLanguageMode.HINDI -> listOf("नमस्ते", "धन्यवाद", "कृपया", "कैसे", "अच्छा", "भारत", "हिंदी", "सुप्रभात", "शुभ", "मित्र")
        InputLanguageMode.SPANISH -> listOf("hola", "gracias", "por favor", "buenos", "días", "cómo", "estás", "bien", "amigo", "español")
        InputLanguageMode.FRENCH -> listOf("bonjour", "merci", "s'il vous plaît", "comment", "très", "bien", "ami", "français", "salut", "demain")
        InputLanguageMode.GERMAN -> listOf("hallo", "danke", "bitte", "guten", "morgen", "wie", "geht", "gut", "freund", "deutsch")
        InputLanguageMode.ARABIC -> listOf("مرحبا", "شكرا", "من فضلك", "كيف", "بخير", "صباح", "الخير", "صديقي", "نعم", "العربية")
        else -> emptyList()
    }

    private fun getNextWordPredictions(
        previousWord: String?,
        languageMode: InputLanguageMode
    ): List<WordSuggestion> {
        val prev = previousWord?.trim().orEmpty()
        if (prev.isEmpty()) {
            return when (languageMode) {
                InputLanguageMode.ENGLISH -> listOf("Hello", "I", "Thanks").map { WordSuggestion(it) }
                InputLanguageMode.HINDI -> listOf("नमस्ते", "आप", "धन्यवाद").map { WordSuggestion(it) }
                InputLanguageMode.SPANISH -> listOf("Hola", "Gracias", "Buenos").map { WordSuggestion(it) }
                InputLanguageMode.FRENCH -> listOf("Bonjour", "Merci", "Salut").map { WordSuggestion(it) }
                InputLanguageMode.GERMAN -> listOf("Hallo", "Danke", "Guten").map { WordSuggestion(it) }
                InputLanguageMode.ARABIC -> listOf("مرحبا", "شكرا", "كيف").map { WordSuggestion(it) }
                else -> listOf("नमस्ते", "तपाईंलाई", "मेरो").map { WordSuggestion(it) }
            }
        }
        val nepaliHits = nepaliNextWordBigrams[prev]
        if (nepaliHits != null) return nepaliHits.take(4).map { WordSuggestion(it) }
        val enHits = englishNextWordBigrams[prev.lowercase(Locale.US)]
        if (enHits != null) return enHits.take(4).map { WordSuggestion(it) }
        return emptyList()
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
                com.example.core.data.PersonalWordEntity(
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

    private fun editDistance1(a: String, b: String): Boolean {
        if (kotlin.math.abs(a.length - b.length) > 1) return false
        var i = 0
        var j = 0
        var diffs = 0
        while (i < a.length && j < b.length) {
            if (a[i] == b[j]) {
                i++
                j++
            } else {
                diffs++
                if (diffs > 1) return false
                when {
                    a.length > b.length -> i++
                    b.length > a.length -> j++
                    else -> {
                        i++
                        j++
                    }
                }
            }
        }
        if (i < a.length || j < b.length) diffs++
        return diffs == 1
    }
}
