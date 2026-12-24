package com.mindsparq.keyboard.engine.nepali

import java.util.Locale

data class TransliterationCandidate(
    val text: String,
    val isNepali: Boolean,
    val confidence: Float
)

/**
 * Phonetic Roman-to-Devanagari transliterator & Devanagari-to-Roman converter
 * built specifically for Nepali typing and mixed Nepali-English sentences.
 */
object RomanNepaliTransliterator {

    // High-frequency curated Nepali words & irregular phonetic spellings
    private val LEXICON: Map<String, List<String>> = mapOf(
        "namaste" to listOf("नमस्ते"),
        "namaskar" to listOf("नमस्कार"),
        "mero" to listOf("मेरो"),
        "hamro" to listOf("हाम्रो"),
        "timro" to listOf("तिम्रो"),
        "tapai" to listOf("तपाईं", "तपाइँ"),
        "tapaiko" to listOf("तपाईंको"),
        "tapailai" to listOf("तपाईंलाई"),
        "naam" to listOf("नाम"),
        "nam" to listOf("नाम"),
        "kasto" to listOf("कस्तो"),
        "chha" to listOf("छ"),
        "cha" to listOf("छ", "च"),
        "chhu" to listOf("छु"),
        "chu" to listOf("छु"),
        "chhan" to listOf("छन्"),
        "chhau" to listOf("छौ"),
        "chhaina" to listOf("छैन"),
        "ma" to listOf("म", "मा"),
        "maa" to listOf("मा"),
        "school" to listOf("स्कूल", "स्कुल"),
        "office" to listOf("अफिस"),
        "jadai" to listOf("जाँदै", "जदै"),
        "audai" to listOf("आउँदै"),
        "gardai" to listOf("गर्दै"),
        "padhdai" to listOf("पढ्दै"),
        "nepal" to listOf("नेपाल"),
        "nepali" to listOf("नेपाली"),
        "kathmandu" to listOf("काठमाडौँ", "काठमाडौं"),
        "pokhara" to listOf("पोखरा"),
        "lalitpur" to listOf("ललितपुर"),
        "bhaktapur" to listOf("भक्तपुर"),
        "dhanyabad" to listOf("धन्यवाद"),
        "dhanyawad" to listOf("धन्यवाद"),
        "kripaya" to listOf("कृपया"),
        "ramro" to listOf("राम्रो"),
        "naramro" to listOf("नराम्रो"),
        "sanchai" to listOf("सञ्चै", "सन्चै"),
        "hunchha" to listOf("हुन्छ"),
        "huncha" to listOf("हुन्छ"),
        "ho" to listOf("हो"),
        "hoina" to listOf("होइन"),
        "ke" to listOf("के"),
        "k" to listOf("के"),
        "kina" to listOf("किन"),
        "kaha" to listOf("कहाँ"),
        "kahile" to listOf("कहिले"),
        "kasari" to listOf("कसरी"),
        "ko" to listOf("को"),
        "ra" to listOf("र"),
        "pani" to listOf("पनि", "पानी"),
        "paani" to listOf("पानी"),
        "khana" to listOf("खाना"),
        "ghar" to listOf("घर"),
        "kaam" to listOf("काम"),
        "samaya" to listOf("समय"),
        "manchhe" to listOf("मान्छे"),
        "sathi" to listOf("साथी"),
        "mitra" to listOf("मित्र"),
        "pariwar" to listOf("परिवार"),
        "aama" to listOf("आमा"),
        "ama" to listOf("आमा"),
        "buwa" to listOf("बुवा"),
        "baba" to listOf("बाबा"),
        "daju" to listOf("दाजु"),
        "bhai" to listOf("भाइ"),
        "didi" to listOf("दिदी"),
        "bahini" to listOf("बहिनी"),
        "shuva" to listOf("शुभ"),
        "shubha" to listOf("शुभ"),
        "subha" to listOf("शुभ"),
        "bihana" to listOf("बिहान"),
        "beluka" to listOf("बेलुका"),
        "rati" to listOf("राति"),
        "aaja" to listOf("आज"),
        "aja" to listOf("आज"),
        "bholi" to listOf("भोलि"),
        "hijo" to listOf("हिजो"),
        "gyan" to listOf("ज्ञान"),
        "kshama" to listOf("क्षमा"),
        "shree" to listOf("श्री"),
        "sri" to listOf("श्री"),
        "prem" to listOf("प्रेम"),
        "maya" to listOf("माया"),
        "khusi" to listOf("खुसी", "खुशी"),
        "dukha" to listOf("दुःख"),
        "sukha" to listOf("सुख"),
        "sapana" to listOf("सपना"),
        "subhakamana" to listOf("शुभकामना"),
        "shubhakamana" to listOf("शुभकामना"),
        "badhai" to listOf("बधाई"),
        "desh" to listOf("देश"),
        "himal" to listOf("हिमाल"),
        "sagarmatha" to listOf("सगरमाथा"),
        "swagat" to listOf("स्वागत"),
        "swagatam" to listOf("स्वागतम्"),
        "vidyalaya" to listOf("विद्यालय"),
        "shiksha" to listOf("शिक्षा"),
        "swasthya" to listOf("स्वास्थ्य"),
        "bikas" to listOf("विकास"),
        "sarkar" to listOf("सरकार"),
        "pradesh" to listOf("प्रदेश"),
        "jilla" to listOf("जिल्ला"),
        "hajur" to listOf("हजुर"),
        "ji" to listOf("जी"),
        "malai" to listOf("मलाई"),
        "timilai" to listOf("तिमीलाई"),
        "unilai" to listOf("उनीलाई"),
        "hamilai" to listOf("हामीलाई"),
        "yo" to listOf("यो"),
        "tyo" to listOf("त्यो"),
        "yahaa" to listOf("यहाँ"),
        "yaha" to listOf("यहाँ"),
        "tyaha" to listOf("त्यहाँ"),
        "thikai" to listOf("ठिकै", "ठीकै"),
        "thik" to listOf("ठिक", "ठीक"),
        "dherai" to listOf("धेरै"),
        "thorai" to listOf("थोरै"),
        "ahile" to listOf("अहिले"),
        "pachhi" to listOf("पछि"),
        "pahile" to listOf("पहिले"),
        "sabai" to listOf("सबै"),
        "ekdam" to listOf("एकदम"),
        "lagbhag" to listOf("लगभग"),
        "pariksha" to listOf("परीक्षा"),
        "prashna" to listOf("प्रश्न"),
        "uttar" to listOf("उत्तर"),
        "miti" to listOf("मिति"),
        "bhasha" to listOf("भाषा"),
        "shabda" to listOf("शब्द"),
        "vakya" to listOf("वाक्य"),
        "pustak" to listOf("पुस्तक"),
        "kitab" to listOf("किताब"),
        "kalam" to listOf("कलम"),
        "patra" to listOf("पत्र")
    )

    private val COMMON_ENGLISH_KEEP_WORDS = setOf(
        "today", "tomorrow", "yesterday", "office", "meeting", "email", "phone",
        "app", "android", "keyboard", "hello", "hi", "ok", "okay", "yes", "no",
        "thanks", "thank", "please", "sorry", "good", "morning", "night", "message",
        "call", "home", "work", "time", "update", "project", "file", "link", "send"
    )

    private val CONSONANTS: LinkedHashMap<String, String> = linkedMapOf(
        "ksh" to "क्ष",
        "chh" to "छ",
        "gy" to "ज्ञ",
        "tr" to "त्र",
        "kh" to "ख",
        "gh" to "घ",
        "ng" to "ङ",
        "ch" to "च",
        "jh" to "झ",
        "yn" to "ञ",
        "Th" to "ठ",
        "Dh" to "ढ",
        "th" to "थ",
        "dh" to "ध",
        "ph" to "फ",
        "bh" to "भ",
        "sh" to "श",
        "Sh" to "ष",
        "T" to "ट",
        "D" to "ड",
        "N" to "ण",
        "k" to "क",
        "g" to "ग",
        "c" to "च",
        "j" to "ज",
        "t" to "त",
        "d" to "द",
        "n" to "न",
        "p" to "प",
        "f" to "फ",
        "b" to "ब",
        "m" to "म",
        "y" to "य",
        "r" to "र",
        "l" to "ल",
        "w" to "व",
        "v" to "व",
        "s" to "स",
        "h" to "ह"
    )

    private val INDEPENDENT_VOWELS: LinkedHashMap<String, String> = linkedMapOf(
        "aa" to "आ",
        "ai" to "ऐ",
        "au" to "औ",
        "ee" to "ई",
        "oo" to "ऊ",
        "ri" to "ऋ",
        "a" to "अ",
        "i" to "इ",
        "u" to "उ",
        "e" to "ए",
        "o" to "ओ"
    )

    private val MATRAS: LinkedHashMap<String, String> = linkedMapOf(
        "aa" to "ा",
        "ai" to "ै",
        "au" to "ौ",
        "ee" to "ी",
        "oo" to "ू",
        "ri" to "ृ",
        "a" to "",
        "i" to "ि",
        "u" to "ु",
        "e" to "े",
        "o" to "ो"
    )

    private const val HALANT = "्"

    fun transliterateCandidates(romanInput: String, mixedEnglishMode: Boolean = true): List<TransliterationCandidate> {
        val raw = romanInput.trim()
        if (raw.isEmpty()) return emptyList()
        val lower = raw.lowercase(Locale.US)

        val candidates = mutableListOf<TransliterationCandidate>()
        val seen = HashSet<String>()

        fun add(text: String, isNepali: Boolean, confidence: Float) {
            val norm = NepaliUnicodeUtils.normalizeNfc(text)
            if (norm.isNotEmpty() && seen.add(norm)) {
                candidates.add(TransliterationCandidate(norm, isNepali, confidence))
            }
        }

        // Exact lexicon hit
        LEXICON[lower]?.forEachIndexed { idx, word ->
            add(word, isNepali = true, confidence = 0.98f - idx * 0.04f)
        }

        // Algorithmic phonetic transliteration
        val phonetic = transliteratePhoneticWord(raw)
        if (phonetic.isNotEmpty()) {
            add(phonetic, isNepali = true, confidence = 0.88f)
        }

        // Alternate long-vowel variant (e.g., ending i -> ी, ending u -> ू)
        if (lower.endsWith("i") && phonetic.endsWith("ि")) {
            add(phonetic.dropLast(1) + "ी", isNepali = true, confidence = 0.80f)
        }
        if (lower.endsWith("u") && phonetic.endsWith("ु")) {
            add(phonetic.dropLast(1) + "ू", isNepali = true, confidence = 0.78f)
        }

        // Prefix lexicon completions
        if (lower.length >= 2) {
            LEXICON.entries
                .asSequence()
                .filter { it.key.startsWith(lower) && it.key != lower }
                .take(3)
                .forEach { entry ->
                    add(entry.value.first(), isNepali = true, confidence = 0.72f)
                }
        }

        // Preserve English word option if mixed mode is active
        if (mixedEnglishMode) {
            val englishScore = if (lower in COMMON_ENGLISH_KEEP_WORDS) 0.99f else 0.55f
            add(raw, isNepali = false, confidence = englishScore)
        }

        return candidates.sortedByDescending { it.confidence }
    }

    /**
     * Transliterates a full Romanized Nepali sentence (preserving spaces, punctuation,
     * and common English words when mixedEnglishMode = true).
     */
    fun transliterateSentence(sentence: String, mixedEnglishMode: Boolean = true): String {
        val tokens = Regex("([A-Za-z]+|[^A-Za-z]+)").findAll(sentence)
        val sb = StringBuilder()
        for (match in tokens) {
            val token = match.value
            if (token.firstOrNull()?.isLetter() == true) {
                val lower = token.lowercase(Locale.US)
                if (mixedEnglishMode && lower in COMMON_ENGLISH_KEEP_WORDS) {
                    sb.append(token)
                } else {
                    val best = transliterateCandidates(token, mixedEnglishMode = false)
                        .firstOrNull()?.text ?: token
                    sb.append(best)
                }
            } else {
                sb.append(token)
            }
        }
        return NepaliUnicodeUtils.normalizeNfc(sb.toString())
    }

    fun transliteratePhoneticWord(input: String): String {
        if (input.isBlank()) return ""
        val sb = StringBuilder()
        var i = 0
        val n = input.length

        while (i < n) {
            val ch = input[i]
            if (!ch.isLetter()) {
                sb.append(ch)
                i++
                continue
            }

            // Check special nasalization markers: ~ or ^ or explicit n/m before consonant
            val consMatch = matchPrefix(input, i, CONSONANTS)
            if (consMatch != null) {
                val (romCons, devaCons) = consMatch
                i += romCons.length
                sb.append(devaCons)

                // Check for following vowel/matra
                val matraMatch = matchPrefixIgnoreCase(input, i, MATRAS)
                if (matraMatch != null) {
                    val (romV, devaMatra) = matraMatch
                    i += romV.length
                    sb.append(devaMatra)

                    // Check nasal 'n' or 'm' followed by consonant or end-of-word after vowel
                    if (i < n && (input[i] == 'n' || input[i] == 'N') &&
                        (i + 1 == n || matchPrefix(input, i + 1, CONSONANTS) != null)
                    ) {
                        // Only convert to anusvara/chandrabindu when followed by non-vowel consonant
                        if (i + 1 < n && (input[i + 1] == 'g' || input[i + 1] == 'k' ||
                                    input[i + 1] == 'd' || input[i + 1] == 't' || input[i + 1] == 'c' ||
                                    input[i + 1] == 'j')
                        ) {
                            sb.append("ं")
                            i++
                        }
                    }
                } else if (i < n && input[i].isLetter()) {
                    // Consonant immediately followed by another consonant -> halant conjunct
                    sb.append(HALANT)
                }
            } else {
                val vowelMatch = matchPrefixIgnoreCase(input, i, INDEPENDENT_VOWELS)
                if (vowelMatch != null) {
                    val (romV, devaV) = vowelMatch
                    i += romV.length
                    sb.append(devaV)
                } else {
                    sb.append(ch)
                    i++
                }
            }
        }
        return NepaliUnicodeUtils.normalizeNfc(sb.toString())
    }

    private fun matchPrefix(input: String, index: Int, table: Map<String, String>): Pair<String, String>? {
        for ((key, value) in table) {
            if (index + key.length <= input.length) {
                val sub = input.substring(index, index + key.length)
                if (sub == key || sub.lowercase(Locale.US) == key) {
                    return key to value
                }
            }
        }
        return null
    }

    private fun matchPrefixIgnoreCase(input: String, index: Int, table: Map<String, String>): Pair<String, String>? {
        for ((key, value) in table) {
            if (index + key.length <= input.length &&
                input.regionMatches(index, key, 0, key.length, ignoreCase = true)
            ) {
                return key to value
            }
        }
        return null
    }

    private val DEVA_TO_ROMAN: Map<Char, String> = mapOf(
        'अ' to "a", 'आ' to "aa", 'इ' to "i", 'ई' to "ee", 'उ' to "u", 'ऊ' to "oo",
        'ऋ' to "ri", 'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au",
        'क' to "ka", 'ख' to "kha", 'ग' to "ga", 'घ' to "gha", 'ङ' to "nga",
        'च' to "cha", 'छ' to "chha", 'ज' to "ja", 'झ' to "jha", 'ञ' to "yna",
        'ट' to "ta", 'ठ' to "tha", 'ड' to "da", 'ढ' to "dha", 'ण' to "na",
        'त' to "ta", 'थ' to "tha", 'द' to "da", 'ध' to "dha", 'न' to "na",
        'प' to "pa", 'फ' to "pha", 'ब' to "ba", 'भ' to "bha", 'म' to "ma",
        'य' to "ya", 'र' to "ra", 'ल' to "la", 'व' to "wa", 'श' to "sha",
        'ष' to "sha", 'स' to "sa", 'ह' to "ha",
        'ा' to "aa", 'ि' to "i", 'ी' to "ee", 'ु' to "u", 'ू' to "oo",
        'ृ' to "ri", 'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au",
        'ं' to "n", 'ँ' to "n", 'ः' to "h", '्' to "", '।' to "."
    )

    fun devanagariToRoman(devanagari: String): String {
        val nfc = NepaliUnicodeUtils.normalizeNfc(devanagari)
        val out = StringBuilder()
        for (i in nfc.indices) {
            val ch = nfc[i]
            val mapped = DEVA_TO_ROMAN[ch]
            if (mapped != null) {
                val next = nfc.getOrNull(i + 1)
                val isConsonant = ch in '\u0915'..'\u0939'
                if (isConsonant && next != null && next in listOf('ा', 'ि', 'ी', 'ु', 'ू', 'ृ', 'े', 'ै', 'ो', 'ौ', '्')) {
                    // Strip trailing implicit 'a' before matra or halant
                    out.append(mapped.dropLast(1))
                } else {
                    out.append(mapped)
                }
            } else {
                out.append(ch)
            }
        }
        return out.toString()
    }
}
