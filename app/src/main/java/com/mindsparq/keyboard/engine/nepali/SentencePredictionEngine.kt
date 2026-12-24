package com.mindsparq.keyboard.engine.nepali

import com.mindsparq.keyboard.core.data.InputLanguageMode
import java.util.Locale

data class WordRelations(
    val baseWord: String,
    val synonyms: List<String>,
    val antonyms: List<String>
)

/**
 * Intelligent full-sentence predictive engine & bilingual synonym/antonym thesaurus.
 *
 * - Produces ZERO clutter on empty fields (never shows random "I", "Hello", "Thanks").
 * - As soon as the user types a word or phrase, suggests complete natural sentence
 *   continuations plus clean Synonym (≈) / Antonym (≠) replacements for the active word.
 * - Also provides an optional BYOK AI prompt builder/parser for live AI sentence predictions.
 */
object SentencePredictionEngine {

    private data class PhraseRule(
        val trigger: String,
        val continuations: List<String>
    )

    private val englishRules: List<PhraseRule> = listOf(
        PhraseRule("thank you so much", listOf("for your time and support!", "for the quick help, really appreciate it.")),
        PhraseRule("thank you very much", listOf("for your prompt response.", "for your kind support.")),
        PhraseRule("thank you", listOf("for your time and help.", "for letting me know!")),
        PhraseRule("thanks for", listOf("reaching out to us.", "your patience and understanding.")),
        PhraseRule("please let me know", listOf("if you have any questions.", "what works best for you.")),
        PhraseRule("please share", listOf("the details when you get a moment.", "your feedback on this.")),
        PhraseRule("please send", listOf("me the updated file.", "your confirmation today.")),
        PhraseRule("good morning", listOf("hope you have a wonderful day!", "how can I help you today?")),
        PhraseRule("good afternoon", listOf("hope your day is going well!", "just checking in with you.")),
        PhraseRule("good evening", listOf("hope you are doing well.", "let's catch up soon.")),
        PhraseRule("how are you", listOf("doing today?", "hope everything is going great!")),
        PhraseRule("nice to meet", listOf("you! Looking forward to working together.", "you today.")),
        PhraseRule("i will", listOf("get back to you shortly.", "send you an update soon.")),
        PhraseRule("i am", listOf("working on it right now.", "on my way, see you soon!")),
        PhraseRule("i have", listOf("completed the task and shared the update.", "a quick question for you.")),
        PhraseRule("can you", listOf("please help me with this?", "share more details about it?")),
        PhraseRule("could you", listOf("please confirm if this works?", "send that over when ready?")),
        PhraseRule("would you like", listOf("to schedule a quick call?", "me to send the summary?")),
        PhraseRule("sorry for", listOf("the delay, I will handle it right away.", "the inconvenience caused.")),
        PhraseRule("looking forward to", listOf("hearing from you soon.", "working with you!")),
        PhraseRule("let me know", listOf("if you need anything else.", "when you are free to talk.")),
        PhraseRule("happy birthday", listOf("wishing you joy, health, and success!", "have an amazing year ahead!")),
        PhraseRule("congratulations", listOf("on your well-deserved achievement!", "wishing you continued success!")),
        PhraseRule("call me", listOf("when you get a moment.", "if anything urgent comes up.")),
        PhraseRule("see you", listOf("tomorrow at the meeting.", "soon! Take care.")),
        PhraseRule("please", listOf("let me know if you need anything else.", "review and confirm when ready.")),
        PhraseRule("sorry", listOf("for the late reply!", "I missed your call earlier.")),
        PhraseRule("we will", listOf("update you as soon as possible.", "review this and get back to you.")),
        PhraseRule("we are", listOf("happy to assist you with this.", "currently working on your request.")),
        PhraseRule("don't forget", listOf("to check the latest update.", "about our meeting today.")),
        PhraseRule("what time", listOf("works best for you today?", "should we meet tomorrow?")),
        PhraseRule("where are", listOf("you right now?", "we meeting today?")),
        PhraseRule("it was", listOf("great talking to you today!", "a pleasure working with you.")),
        PhraseRule("this is", listOf("a great update, thank you!", "working smoothly now.")),
        PhraseRule("best regards", listOf("MindSparQ Team", "looking forward to your reply."))
    )

    private val nepaliRules: List<PhraseRule> = listOf(
        PhraseRule("नमस्ते", listOf("तपाईंलाई कस्तो छ? आशा छ सन्चै हुनुहुन्छ।", "आज म तपाईंलाई कसरी सहयोग गर्न सक्छु?")),
        PhraseRule("नमस्कार", listOf("सन्चै हुनुहुन्छ? खबर कस्तो छ?", "तपाईंको दिन शुभ रहोस्।")),
        PhraseRule("धन्यवाद", listOf("तपाईंको सहयोगको लागि धेरै आभार!", "समय दिनुभएकोमा हार्दिक धन्यवाद।")),
        PhraseRule("शुभ बिहानी", listOf("तपाईंको आजको दिन शुभ र फलदायी रहोस्।", "सबै कार्य सफल हुन्।")),
        PhraseRule("शुभ रात्री", listOf("मीठो निद्रा लागोस्, भोलि भेटौंला।", "आराम गर्नुहोस्।")),
        PhraseRule("कृपया", listOf("थप विवरण पठाइदिनुहोला।", "फुर्सद हुँदा एकपटक हेरिदिनुहोस्।")),
        PhraseRule("माफ गर्नुहोला", listOf("ढिला जवाफ दिएकोमा क्षमाप्रार्थी छु।", "तुरुन्तै सुधार गर्नेछु।")),
        PhraseRule("म भोलि", listOf("समयमै आउनेछु।", "तपाईंलाई जानकारी गराउनेछु।")),
        PhraseRule("म अहिले", listOf("काम गर्दैछु, एकछिनमा फोन गर्छु।", "बाहिर छु, पछि कुरा गरौंला।")),
        PhraseRule("तपाईंलाई", listOf("कस्तो छ? सब ठिक छ?", "के सहयोग चाहिन्छ भन्नुहोला।")),
        PhraseRule("हार्दिक बधाई", listOf("उज्ज्वल भविष्यको शुभकामना!", "निरन्तर प्रगतिको कामना।")),
        PhraseRule("जन्मदिनको", listOf("हार्दिक शुभकामना! सुस्वास्थ्य र सफलता मिलोस्।", "धेरै धेरै शुभकामना!")),
        PhraseRule("तुरुन्तै", listOf("अपडेट गरेर पठाउँछु।", "सम्पर्क गर्नेछु।")),
        PhraseRule("धेरै राम्रो", listOf("काम गर्नुभएको छ, बधाई छ!", "विचार छ, यसलाई अगाडि बढाऔं।")),
        PhraseRule("भेटौंला", listOf("भोलि समयमै, ध्यान राख्नुहोला।", "छिट्टै कुरा गरौंला।")),
        PhraseRule("कहिले", listOf("भेट्ने समय मिल्छ?", "पठाउन सकिन्छ जानकारी दिनुहोला।"))
    )

    private val romanNepaliRules: List<PhraseRule> = listOf(
        PhraseRule("namaste", listOf("tapailai kasto chha?", "तपाईंलाई कस्तो छ?")),
        PhraseRule("dhanyabad", listOf("tapai ko sahayog ko lagi!", "धेरै धन्यवाद!")),
        PhraseRule("ma bholi", listOf("samayamai aunechhu.", "call garchhu.")),
        PhraseRule("ma ahile", listOf("kaam gardai chhu.", "baira chhu, pachi kura garaula.")),
        PhraseRule("kripaya", listOf("thap biwaran pathaidinuhola.", "ekpatak heridinuhola.")),
        PhraseRule("tapai", listOf("lai kasto chha?", "kaile free hunuhunchha?")),
        PhraseRule("subha bihani", listOf("aajako din subha rahos!", "शुभ बिहानी!")),
        PhraseRule("badhai", listOf("chha! Ajhai safalta milos.", "हार्दिक बधाई छ!"))
    )

    private val thesaurus: Map<String, WordRelations> = buildMap {
        fun add(base: String, syns: List<String>, ants: List<String>) {
            val rel = WordRelations(base, syns, ants)
            put(base.lowercase(Locale.US), rel)
        }
        // English high-frequency words
        add("good", listOf("great", "excellent", "wonderful", "solid"), listOf("bad", "poor"))
        add("great", listOf("awesome", "excellent", "fantastic", "superb"), listOf("terrible", "poor"))
        add("bad", listOf("poor", "awful", "weak", "negative"), listOf("good", "great"))
        add("happy", listOf("glad", "joyful", "delighted", "cheerful"), listOf("sad", "upset"))
        add("sad", listOf("unhappy", "down", "upset", "gloomy"), listOf("happy", "cheerful"))
        add("fast", listOf("quick", "rapid", "swift", "speedy"), listOf("slow", "sluggish"))
        add("quick", listOf("fast", "rapid", "prompt", "swift"), listOf("slow", "late"))
        add("slow", listOf("gradual", "steady", "delayed"), listOf("fast", "quick"))
        add("big", listOf("large", "huge", "major", "massive"), listOf("small", "tiny"))
        add("large", listOf("big", "spacious", "huge", "major"), listOf("small", "compact"))
        add("small", listOf("little", "compact", "tiny", "minor"), listOf("big", "large"))
        add("easy", listOf("simple", "smooth", "effortless"), listOf("hard", "difficult"))
        add("simple", listOf("easy", "clean", "clear", "plain"), listOf("complex", "hard"))
        add("hard", listOf("difficult", "tough", "challenging"), listOf("easy", "simple"))
        add("difficult", listOf("challenging", "complex", "tough"), listOf("easy", "simple"))
        add("important", listOf("essential", "crucial", "vital", "key"), listOf("minor", "trivial"))
        add("help", listOf("assist", "support", "guide", "aid"), listOf("hinder", "block"))
        add("support", listOf("assist", "help", "back", "encourage"), listOf("oppose", "ignore"))
        add("work", listOf("job", "project", "task", "effort"), listOf("rest", "idle"))
        add("beautiful", listOf("lovely", "stunning", "gorgeous", "elegant"), listOf("ugly", "plain"))
        add("smart", listOf("clever", "intelligent", "bright", "sharp"), listOf("dull", "slow"))
        add("strong", listOf("powerful", "solid", "robust", "firm"), listOf("weak", "fragile"))
        add("weak", listOf("fragile", "soft", "feeble"), listOf("strong", "robust"))
        add("new", listOf("fresh", "latest", "modern", "recent"), listOf("old", "outdated"))
        add("old", listOf("classic", "previous", "ancient", "aged"), listOf("new", "modern"))
        add("clean", listOf("neat", "tidy", "crisp", "pure"), listOf("dirty", "messy"))
        add("clear", listOf("obvious", "transparent", "sharp", "lucid"), listOf("unclear", "vague"))
        add("start", listOf("begin", "launch", "initiate", "open"), listOf("finish", "stop"))
        add("begin", listOf("start", "commence", "launch"), listOf("end", "finish"))
        add("finish", listOf("complete", "conclude", "finalize"), listOf("start", "begin"))
        add("complete", listOf("finish", "full", "entire", "total"), listOf("incomplete", "partial"))
        add("love", listOf("adore", "cherish", "appreciate"), listOf("hate", "dislike"))
        add("friend", listOf("buddy", "companion", "ally", "mate"), listOf("enemy", "rival"))
        add("thank", listOf("appreciate", "acknowledge", "credit"), listOf("ignore", "blame"))
        add("thanks", listOf("gratitude", "appreciation"), listOf("criticism"))
        add("sorry", listOf("apologize", "regretful", "pardon"), listOf("proud", "unapologetic"))
        add("best", listOf("finest", "top", "optimal", "premier"), listOf("worst", "weakest"))
        add("better", listOf("improved", "stronger", "superior"), listOf("worse", "weaker"))
        add("nice", listOf("pleasant", "kind", "lovely", "friendly"), listOf("rude", "harsh"))
        add("safe", listOf("secure", "protected", "reliable"), listOf("unsafe", "risky"))
        add("secure", listOf("safe", "protected", "encrypted"), listOf("insecure", "exposed"))
        add("send", listOf("share", "forward", "deliver", "transmit"), listOf("receive", "hold"))
        add("make", listOf("create", "build", "design", "produce"), listOf("break", "destroy"))
        add("create", listOf("build", "design", "craft", "develop"), listOf("destroy", "delete"))
        add("update", listOf("refresh", "upgrade", "revise", "improve"), listOf("revert", "freeze"))
        add("improve", listOf("enhance", "upgrade", "refine", "boost"), listOf("worsen", "degrade"))
        add("fix", listOf("resolve", "repair", "correct", "patch"), listOf("break", "damage"))
        add("problem", listOf("issue", "challenge", "error", "concern"), listOf("solution", "answer"))
        add("yes", listOf("sure", "certainly", "agreed", "definitely"), listOf("no", "never"))
        add("soon", listOf("shortly", "promptly", "immediately"), listOf("later", "never"))
        add("need", listOf("require", "want", "must"), listOf("ignore", "skip"))
        add("want", listOf("wish", "desire", "prefer", "hope"), listOf("reject", "refuse"))
        add("know", listOf("understand", "realize", "recognize"), listOf("ignore", "forget"))
        add("high", listOf("tall", "elevated", "top", "maximum"), listOf("low", "minimum"))
        add("low", listOf("small", "minimal", "reduced"), listOf("high", "maximum"))
        add("open", listOf("unlock", "launch", "start", "public"), listOf("close", "lock"))
        add("close", listOf("shut", "end", "near", "lock"), listOf("open", "far"))

        // Nepali Devanagari high-frequency words
        add("राम्रो", listOf("उत्कृष्ट", "असल", "सुन्दर", "बढिया"), listOf("नराम्रो", "खराब"))
        add("नराम्रो", listOf("खराब", "कमजोर", "असुन्दर"), listOf("राम्रो", "उत्कृष्ट"))
        add("खुसी", listOf("प्रसन्न", "आनन्दित", "हर्षित"), listOf("दुःखी", "उदास"))
        add("दुःखी", listOf("उदास", "खिन्न", "निराश"), listOf("खुसी", "प्रसन्न"))
        add("ठूलो", listOf("विशाल", "भव्य", "उच्च"), listOf("सानो", "सूक्ष्म"))
        add("सानो", listOf("थोरै", "कम", "सूक्ष्म"), listOf("ठूलो", "विशाल"))
        add("छिटो", listOf("शीघ्र", "तुरुन्त", "द्रुत"), listOf("ढिलो", "सुस्त"))
        add("ढिलो", listOf("सुस्त", "विलम्ब", "बिस्तारै"), listOf("छिटो", "शीघ्र"))
        add("सजिलो", listOf("सरल", "सहज", "सुगम"), listOf("कठिन", "गाह्रो"))
        add("कठिन", listOf("गाह्रो", "जटिल", "मुश्किल"), listOf("सजिलो", "सरल"))
        add("सुन्दर", listOf("आकर्षक", "मनमोहक", "राम्रो"), listOf("कुरुप", "असुन्दर"))
        add("नयाँ", listOf("नवीन", "ताजा", "आधुनिक"), listOf("पुरानो", "प्राचीन"))
        add("पुरानो", listOf("प्राचीन", "पूर्व", "पहिलेको"), listOf("नयाँ", "ताजा"))
        add("सफल", listOf("उत्कृष्ट", "विजयी", "फलदायी"), listOf("असफल", "विफल"))
        add("मित्र", listOf("साथी", "दोस्त", "हितैषी"), listOf("शत्रु", "दुश्मन"))
        add("धन्यवाद", listOf("आभार", "कृतज्ञता", "शुक्रिया"), listOf("अकृतज्ञता"))
        add("नमस्ते", listOf("नमस्कार", "प्रणाम", "अभिवादन"), listOf("बिदाइ"))
        add("शिक्षा", listOf("विद्या", "ज्ञान", "पढाइ"), listOf("अज्ञान"))
        add("बलियो", listOf("सबल", "शक्तिशाली", "मजबुत"), listOf("कमजोर", "दुर्बल"))
        add("सफा", listOf("स्वच्छ", "पवित्र", "सुग्घर"), listOf("फोहोर", "मैलो"))
        add("सत्य", listOf("साँचो", "वास्तविक", "यथार्थ"), listOf("असत्य", "झुटो"))
        add("सुरु", listOf("आरम्भ", "प्रारम्भ", "थालनी"), listOf("अन्त्य", "समाप्त"))
        add("सहायता", listOf("सहयोग", "मद्दत", "साथ"), listOf("अवरोध", "बाधा"))
    }

    fun predictSentenceContinuations(
        textBeforeCursor: String,
        languageMode: InputLanguageMode,
        maxResults: Int = 2
    ): List<String> {
        val trimmed = textBeforeCursor.trimEnd()
        if (trimmed.isEmpty()) return emptyList()

        // If user just ended a sentence, don't force unrelated text
        val lastChar = trimmed.last()
        if (lastChar == '.' || lastChar == '!' || lastChar == '?' || lastChar == '।') {
            return emptyList()
        }

        val normalized = trimmed.replace(Regex("\\s+"), " ")
        val lower = normalized.lowercase(Locale.US)
        val hasDevanagari = normalized.any { it in '\u0900'..'\u097F' }

        val ruleSets = when {
            hasDevanagari || languageMode == InputLanguageMode.DEVANAGARI_UNICODE || languageMode == InputLanguageMode.TRADITIONAL_NEPALI ->
                listOf(nepaliRules, englishRules)
            languageMode == InputLanguageMode.ROMANIZED_NEPALI ->
                listOf(romanNepaliRules, nepaliRules, englishRules)
            else ->
                listOf(englishRules, romanNepaliRules)
        }

        val matches = mutableListOf<String>()
        val seen = HashSet<String>()

        for (rules in ruleSets) {
            for (rule in rules) {
                val trig = rule.trigger.lowercase(Locale.US)
                val isSuffixMatch = lower == trig || lower.endsWith(" $trig")
                if (isSuffixMatch) {
                    rule.continuations.forEach { cont ->
                        if (seen.add(cont)) {
                            matches.add(cont)
                        }
                    }
                    if (matches.size >= maxResults) return matches.take(maxResults)
                }
            }
        }

        return matches.take(maxResults)
    }

    fun lookupWordRelations(rawWord: String): WordRelations? {
        val clean = rawWord.trim()
            .trim(',', '.', '!', '?', ';', ':', '"', '\'', '।', '(', ')')
        if (clean.length < 2) return null
        val key = clean.lowercase(Locale.US)
        return thesaurus[key] ?: thesaurus[clean]
    }

    fun buildAiSentencePredictionPrompt(contextText: String, languageMode: InputLanguageMode): String {
        val snippet = contextText.trim().takeLast(140)
        return """
            Complete the user's message naturally with 2 short continuation phrases (4-10 words each) in the exact same language (${languageMode.label}).
            Return ONLY the 2 continuations separated by | with no numbering, no quotes, and no extra text.
            Do NOT repeat the user's text.
            Text so far: $snippet
        """.trimIndent()
    }

    fun parseAiSentencePredictions(rawOutput: String, maxResults: Int = 2): List<String> {
        val leadingPrefixRegex = Regex("^(?:[-•*]+|\\d+[.)])\\s*")
        return rawOutput
            .replace("\n", "|")
            .split('|')
            .map { seg ->
                seg.trim()
                    .replace(leadingPrefixRegex, "")
                    .trim('"', '\'')
                    .trim()
            }
            .filter { it.length in 3..72 }
            .distinct()
            .take(maxResults)
    }
}
