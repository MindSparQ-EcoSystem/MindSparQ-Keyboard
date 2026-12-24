package com.mindsparq.keyboard.engine.nepali

import com.mindsparq.keyboard.core.data.InputLanguageMode

/**
 * Rich offline vocabulary and next-word bigram tables covering all supported
 * MindSparQ typing languages equally without requiring network access.
 */
object MultilingualLexicon {

    val englishWords: List<String> = listOf(
        // High-frequency core words
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "it",
        "for", "not", "on", "with", "he", "as", "you", "do", "at", "this",
        "but", "his", "by", "from", "they", "we", "say", "her", "she", "or",
        "an", "will", "my", "one", "all", "would", "there", "their", "what", "so",
        "up", "out", "if", "about", "who", "get", "which", "go", "me", "when",
        "make", "can", "like", "time", "no", "just", "him", "know", "take", "people",
        "into", "year", "your", "good", "some", "could", "them", "see", "other", "than",
        "then", "now", "look", "only", "come", "its", "over", "think", "also", "back",
        "after", "use", "two", "how", "our", "work", "first", "well", "way", "even",
        "new", "want", "because", "any", "these", "give", "day", "most", "us", "very",
        // Conversation, work & daily essentials
        "hello", "hi", "hey", "thanks", "thank", "please", "sorry", "excuse", "welcome", "goodbye",
        "morning", "afternoon", "evening", "night", "today", "tomorrow", "yesterday", "tonight",
        "week", "month", "minute", "minutes", "hour", "hours", "second", "later", "soon", "always",
        "never", "sometimes", "already", "still", "again", "maybe", "sure", "definitely", "really",
        "happy", "great", "awesome", "wonderful", "beautiful", "amazing", "perfect", "ready", "busy",
        "free", "available", "help", "need", "send", "sent", "share", "shared", "check", "checked",
        "confirm", "confirmed", "update", "updated", "reply", "message", "email", "phone", "call",
        "meeting", "schedule", "calendar", "project", "report", "document", "file", "link", "address",
        "location", "office", "home", "house", "room", "school", "college", "class", "exam", "study",
        "learn", "learning", "friend", "friends", "family", "mother", "father", "brother", "sister",
        "water", "food", "coffee", "tea", "dinner", "lunch", "breakfast", "hungry", "tired", "sleep",
        "travel", "trip", "flight", "ticket", "hotel", "weather", "rain", "sunny", "cold", "warm",
        "music", "movie", "photo", "video", "camera", "game", "book", "story", "news", "health",
        "money", "price", "payment", "order", "delivery", "question", "answer", "problem", "solution",
        "idea", "plan", "start", "finish", "done", "open", "close", "save", "delete", "copy", "paste",
        "write", "read", "speak", "listen", "watch", "remember", "forget", "understand", "agree",
        "believe", "important", "simple", "easy", "hard", "fast", "slow", "better", "best", "right",
        "wrong", "true", "false", "early", "late", "here", "where", "why", "everything", "nothing",
        "something", "anything", "everyone", "someone", "anyone", "together", "around", "before",
        "during", "without", "between", "through", "keyboard", "nepali", "english", "hindi",
        "spanish", "french", "german", "arabic", "language", "translate", "voice", "smart", "secure",
        "privacy", "offline", "search", "settings", "theme", "font", "size", "color", "support",
        "world", "love", "life", "feel", "place", "change", "keep", "point", "move", "live",
        "might", "must", "same", "long", "little", "own", "such", "next", "last", "show",
        "hear", "play", "run", "wait", "meet", "stay", "leave", "bring", "happen", "city",
        "country", "number", "name", "word", "text", "hope", "wish", "enjoy", "smile", "dream"
    )

    val nepaliWords: List<String> = listOf(
        "नमस्ते", "नमस्कार", "तपाईंलाई", "तपाईं", "तिमीलाई", "तिमी", "हामी", "हामीलाई", "मलाई", "म",
        "कस्तो", "सञ्चै", "ठीक", "राम्रो", "धेरै", "थोरै", "धन्यवाद", "कृपया", "माफ", "स्वागत",
        "बधाई", "शुभकामना", "शुभ", "बिहानी", "दिन", "साँझ", "राति", "बिहान", "बेलुका", "दिउँसो",
        "आज", "भोलि", "हिजो", "पर्सि", "अहिले", "फेरि", "चाँडै", "सधैं", "कहिले", "यहाँ", "त्यहाँ",
        "कहाँ", "किन", "के", "को", "कति", "कसरी", "हो", "होइन", "छ", "छु", "छौ", "छन्", "थियो",
        "हुनेछ", "हुन्छ", "हुँदैन", "गर्नुहोस्", "गरौं", "गर्दै", "जाँदै", "आउँदै", "खाँदै", "हेर्दै",
        "मेरो", "तिम्रो", "हाम्रो", "उहाँको", "नाम", "घर", "काम", "अफिस", "स्कूल", "कलेज",
        "कक्षा", "परीक्षा", "पढाइ", "किताब", "कलम", "कापी", "नेपाल", "नेपाली", "काठमाडौँ", "पोखरा",
        "ललितपुर", "भक्तपुर", "विराटनगर", "बुटवल", "धरान", "चितवन", "समय", "मिनेट", "घण्टा", "हप्ता",
        "महिना", "वर्ष", "साथी", "परिवार", "आमा", "बुबा", "दाइ", "दिदी", "भाइ", "बहिनी", "मान्छे",
        "कुरा", "समाचार", "सन्देश", "फोन", "इमेल", "बैठक", "योजना", "सहयोग", "समस्या", "समाधान",
        "जानकारी", "महत्त्वपूर्ण", "सजिलो", "गाह्रो", "छिटो", "ढिलो", "खुसी", "दुःख", "माया", "सम्मान",
        "पानी", "खाना", "चिया", "कफी", "बजार", "पसल", "बाटा", "सडक", "गाडी", "टिकट", "यात्रा",
        "मौसम", "घाम", "वर्षा", "जाडो", "गर्मी", "स्वास्थ्य", "अस्पताल", "औषधि", "पैसा", "मूल्य",
        "बैंक", "भुक्तानी", "अर्डर", "पठाउनुहोस्", "हेर्नुहोस्", "बुझें", "पक्का", "हजुर", "पनि", "तर",
        "र", "वा", "कि", "भने", "देखि", "सम्म", "लागि", "संग", "बिना", "माथि", "तल", "भित्र", "बाहिर",
        "अगाडि", "पछाडि", "नयाँ", "पुरानो", "ठूलो", "सानो", "सुन्दर", "उत्कृष्ट", "सुरक्षित", "भाषा"
    )

    val hindiWords: List<String> = listOf(
        "नमस्ते", "नमस्कार", "आप", "तुम", "मैं", "हम", "मेरा", "हमारा", "आपका", "तुम्हारा",
        "कैसे", "कैसी", "ठीक", "अच्छा", "अच्छी", "बहुत", "थोड़ा", "धन्यवाद", "शुक्रिया", "कृपया",
        "माफ़", "स्वागत", "बधाई", "शुभकामना", "शुभ", "प्रभात", "सुप्रभात", "दोपहर", "शाम", "रात",
        "आज", "कल", "परसों", "अभी", "फिर", "जल्दी", "हमेशा", "कभी", "यहाँ", "वहाँ", "कहाँ",
        "क्यों", "क्या", "कौन", "कितना", "कब", "है", "हूँ", "हैं", "हो", "था", "थी", "होगा",
        "होता", "नहीं", "हाँ", "जी", "जरूर", "बिलकुल", "सही", "गलत", "समझ", "सुनिए", "देखिए",
        "बताइए", "कीजिए", "करो", "करना", "जाना", "आना", "खाना", "पीना", "लेना", "देना", "लिखना",
        "पढ़ना", "नाम", "घर", "काम", "दफ्तर", "स्कूल", "कॉलेज", "किताब", "भारत", "हिंदी", "भाषा",
        "दिल्ली", "मुंबई", "समय", "मिनट", "घंटा", "दिन", "हफ्ता", "महीना", "साल", "दोस्त", "मित्र",
        "परिवार", "माता", "पिता", "भाई", "बहन", "बात", "खबर", "संदेश", "फोन", "ईमेल", "बैठक",
        "योजना", "मदद", "सहायता", "समस्या", "समाधान", "जानकारी", "महत्वपूर्ण", "आसान", "कठिन",
        "खुश", "प्यार", "सम्मान", "पानी", "चाय", "कॉफी", "बाज़ार", "दुकान", "सड़क", "गाड़ी",
        "टिकट", "यात्रा", "मौसम", "धूप", "बारिश", "सर्दी", "गर्मी", "स्वास्थ्य", "अस्पताल", "दवा",
        "पैसा", "कीमत", "बैंक", "भुगतान", "नया", "पुराना", "बड़ा", "छोटा", "सुंदर", "बेहतरीन",
        "सुरक्षित", "और", "या", "लेकिन", "क्योंकि", "इसलिए", "साथ", "बिना", "ऊपर", "नीचे",
        "अंदर", "बाहर", "आगे", "पीछे", "भेजो", "भेजें", "रुको", "चलो", "मिलते", "अरे", "वाह"
    )

    val spanishWords: List<String> = listOf(
        "hola", "adiós", "gracias", "muchas", "por", "favor", "perdón", "disculpa", "bienvenido",
        "buenos", "días", "buenas", "tardes", "noches", "cómo", "estás", "está", "estoy", "bien",
        "mal", "todo", "todos", "nada", "algo", "siempre", "nunca", "ahora", "luego", "pronto",
        "hoy", "mañana", "ayer", "semana", "mes", "año", "tiempo", "hora", "minuto", "minutos",
        "yo", "tú", "él", "ella", "nosotros", "ustedes", "ellos", "mi", "tu", "su", "nuestro",
        "qué", "quién", "dónde", "cuándo", "cuánto", "porque", "pero", "también", "además", "aquí",
        "allí", "casa", "trabajo", "oficina", "escuela", "amigo", "amiga", "familia", "madre",
        "padre", "hermano", "hermana", "agua", "comida", "café", "té", "desayuno", "almuerzo",
        "cena", "feliz", "genial", "excelente", "perfecto", "listo", "lista", "ocupado", "libre",
        "ayuda", "necesito", "quiero", "puedo", "tengo", "vamos", "voy", "hacer", "decir", "ver",
        "saber", "entender", "hablar", "escribir", "leer", "enviar", "mensaje", "correo", "llamar",
        "teléfono", "reunión", "proyecto", "pregunta", "respuesta", "problema", "solución", "idea",
        "dinero", "precio", "compra", "viaje", "vuelo", "hotel", "clima", "calor", "frío", "lluvia",
        "música", "libro", "foto", "video", "nuevo", "nueva", "grande", "pequeño", "bonito", "fácil",
        "difícil", "rápido", "lento", "claro", "seguro", "idioma", "español", "teclado", "hasta"
    )

    val frenchWords: List<String> = listOf(
        "bonjour", "bonsoir", "salut", "merci", "beaucoup", "s'il", "vous", "plaît", "pardon",
        "excusez", "bienvenue", "au", "revoir", "comment", "allez", "vas", "tu", "je", "suis",
        "bien", "très", "mal", "tout", "tous", "rien", "toujours", "jamais", "maintenant", "bientôt",
        "aujourd'hui", "demain", "hier", "semaine", "mois", "année", "temps", "heure", "minute",
        "nous", "ils", "elles", "mon", "ma", "ton", "ta", "son", "sa", "notre", "votre", "leur",
        "quoi", "qui", "où", "quand", "pourquoi", "combien", "parce", "mais", "aussi", "avec",
        "sans", "dans", "pour", "sur", "sous", "ici", "là", "maison", "travail", "bureau", "école",
        "ami", "amie", "famille", "mère", "père", "frère", "sœur", "eau", "pain", "café", "thé",
        "dîner", "déjeuner", "heureux", "super", "génial", "parfait", "prêt", "libre", "occupé",
        "aide", "besoin", "veux", "peux", "vais", "faire", "dire", "voir", "savoir", "comprendre",
        "parler", "écrire", "lire", "envoyer", "message", "mail", "appeler", "téléphone", "réunion",
        "projet", "question", "réponse", "problème", "solution", "idée", "argent", "prix", "voyage",
        "billet", "hôtel", "météo", "chaud", "froid", "pluie", "musique", "livre", "photo", "vidéo",
        "nouveau", "nouvelle", "grand", "petit", "beau", "belle", "facile", "difficile", "rapide",
        "lent", "clair", "sécurisé", "langue", "français", "clavier", "d'accord", "oui", "non"
    )

    val germanWords: List<String> = listOf(
        "hallo", "guten", "morgen", "tag", "abend", "nacht", "tschüss", "danke", "vielen", "bitte",
        "entschuldigung", "willkommen", "wie", "geht", "es", "dir", "ihnen", "mir", "gut", "sehr",
        "schlecht", "alles", "alle", "nichts", "etwas", "immer", "nie", "jetzt", "später", "bald",
        "heute", "morgen", "gestern", "woche", "monat", "jahr", "zeit", "stunde", "minute", "minuten",
        "ich", "du", "er", "sie", "wir", "ihr", "mein", "dein", "sein", "unser", "euer", "was",
        "wer", "wo", "wann", "warum", "wieviel", "weil", "aber", "auch", "mit", "ohne", "für",
        "auf", "unter", "hier", "dort", "haus", "arbeit", "büro", "schule", "freund", "freundin",
        "familie", "mutter", "vater", "bruder", "schwester", "wasser", "essen", "kaffee", "tee",
        "glücklich", "super", "toll", "perfekt", "bereit", "frei", "beschäftigt", "hilfe", "brauche",
        "möchte", "kann", "habe", "machen", "sagen", "sehen", "wissen", "verstehen", "sprechen",
        "schreiben", "lesen", "senden", "nachricht", "email", "anrufen", "telefon", "termin",
        "projekt", "frage", "antwort", "problem", "lösung", "idee", "geld", "preis", "reise",
        "flug", "hotel", "wetter", "warm", "kalt", "regen", "musik", "buch", "foto", "video",
        "neu", "alt", "groß", "klein", "schön", "einfach", "schwer", "schnell", "langsam", "klar",
        "sicher", "sprache", "deutsch", "tastatur", "genau", "ja", "nein", "vielleicht", "gerne"
    )

    val arabicWords: List<String> = listOf(
        "مرحبا", "أهلا", "سلام", "شكرا", "جزيلا", "عفوا", "من", "فضلك", "آسف", "وداعا", "صباح",
        "الخير", "مساء", "النور", "كيف", "حالك", "أنا", "بخير", "جيد", "جدا", "الحمد", "لله",
        "كل", "شيء", "لا", "نعم", "أبدا", "دائما", "الآن", "لاحقا", "قريبا", "اليوم", "غدا",
        "أمس", "أسبوع", "شهر", "سنة", "وقت", "ساعة", "دقيقة", "أنت", "هو", "هي", "نحن", "هم",
        "ماذا", "متى", "أين", "لماذا", "كم", "لكن", "أيضا", "مع", "بدون", "في", "على", "إلى",
        "هنا", "هناك", "البيت", "العمل", "المكتب", "المدرسة", "صديقي", "عائلة", "أمي", "أبي",
        "أخي", "أختي", "ماء", "طعام", "قهوة", "شاي", "سعيد", "ممتاز", "رائع", "جاهز", "مشغول",
        "مساعدة", "أحتاج", "أريد", "أستطيع", "أرسل", "رسالة", "بريد", "اتصال", "هاتف", "اجتماع",
        "مشروع", "سؤال", "جواب", "مشكلة", "حل", "فكرة", "مال", "سعر", "سفر", "رحلة", "فندق",
        "طقس", "بارد", "حار", "مطر", "موسيقى", "كتاب", "صورة", "فيديو", "جديد", "قديم", "كبير",
        "صغير", "جميل", "سهل", "صعب", "سريع", "بطيء", "واضح", "آمن", "لغة", "العربية", "لوحة"
    )

    fun vocabularyFor(mode: InputLanguageMode): List<String> = when (mode) {
        InputLanguageMode.ENGLISH -> englishWords
        InputLanguageMode.ROMANIZED_NEPALI -> englishWords
        InputLanguageMode.DEVANAGARI_UNICODE,
        InputLanguageMode.TRADITIONAL_NEPALI -> nepaliWords
        InputLanguageMode.HINDI -> hindiWords
        InputLanguageMode.SPANISH -> spanishWords
        InputLanguageMode.FRENCH -> frenchWords
        InputLanguageMode.GERMAN -> germanWords
        InputLanguageMode.ARABIC -> arabicWords
        InputLanguageMode.AI_ASSISTANT -> englishWords
    }

    val nextWordBigrams: Map<InputLanguageMode, Map<String, List<String>>> = mapOf(
        InputLanguageMode.ENGLISH to mapOf(
            "i" to listOf("am", "will", "have", "think", "need"),
            "i'm" to listOf("going", "ready", "sorry", "happy", "here"),
            "you" to listOf("are", "can", "have", "want", "know"),
            "we" to listOf("are", "can", "will", "need", "should"),
            "will" to listOf("be", "send", "check", "update", "call"),
            "be" to listOf("there", "back", "ready", "happy", "careful"),
            "there" to listOf("in", "soon", "today", "now"),
            "in" to listOf("5 minutes", "10 minutes", "a moment", "Nepal"),
            "how" to listOf("are", "is", "about", "much", "soon"),
            "are" to listOf("you", "we", "they", "available"),
            "thank" to listOf("you", "you so much", "you for"),
            "thanks" to listOf("for", "a lot", "again"),
            "good" to listOf("morning", "afternoon", "evening", "night", "idea"),
            "please" to listOf("let me know", "check", "send", "confirm", "wait"),
            "see" to listOf("you", "you soon", "you tomorrow"),
            "let" to listOf("me know", "us", "me check"),
            "have" to listOf("a great day", "time", "been"),
            "can" to listOf("you", "we", "i", "help"),
            "do" to listOf("you", "not", "it"),
            "what" to listOf("is", "time", "do", "about")
        ),
        InputLanguageMode.DEVANAGARI_UNICODE to mapOf(
            "नमस्ते" to listOf("तपाईंलाई", "हजुर", "सञ्चै", "सर"),
            "तपाईंलाई" to listOf("कस्तो", "धेरै", "धन्यवाद"),
            "कस्तो" to listOf("छ", "छौ", "रहेछ", "लाग्यो"),
            "मेरो" to listOf("नाम", "घर", "काम", "साथी"),
            "म" to listOf("घर", "अफिस", "स्कूल", "ठीक", "आउँदै"),
            "हामी" to listOf("आज", "भोलि", "सबै", "जाँदै"),
            "आज" to listOf("मौसम", "काम", "बैठक", "भेटौं"),
            "भोलि" to listOf("बिहान", "भेटौं", "काम", "समय"),
            "शुभ" to listOf("बिहानी", "रात्रि", "प्रभात", "दिन", "कामना"),
            "धेरै" to listOf("धन्यवाद", "राम्रो", "खुसी", "बधाई"),
            "कृपया" to listOf("पठाउनुहोस्", "हेर्नुहोस्", "प्रतीक्षा")
        ),
        InputLanguageMode.HINDI to mapOf(
            "नमस्ते" to listOf("आप", "कैसे", "जी", "दोस्त"),
            "आप" to listOf("कैसे", "कहाँ", "क्या", "ठीक"),
            "मैं" to listOf("ठीक", "घर", "अभी", "जल्दी"),
            "कैसे" to listOf("हैं", "हो", "हैं आप"),
            "बहुत" to listOf("धन्यवाद", "अच्छा", "बढ़िया", "खुश"),
            "शुभ" to listOf("प्रभात", "रात्रि", "दिन"),
            "कृपया" to listOf("भेजें", "बताइए", "इंतज़ार"),
            "कल" to listOf("मिलते", "सुबह", "शाम")
        ),
        InputLanguageMode.SPANISH to mapOf(
            "hola" to listOf("cómo", "qué", "amigo", "buenos"),
            "buenos" to listOf("días", "tardes"),
            "buenas" to listOf("noches", "tardes"),
            "cómo" to listOf("estás", "está", "te va"),
            "muchas" to listOf("gracias", "felicidades"),
            "por" to listOf("favor", "supuesto", "ahora"),
            "estoy" to listOf("bien", "listo", "en casa", "ocupado"),
            "nos" to listOf("vemos", "hablamos", "llamamos")
        ),
        InputLanguageMode.FRENCH to mapOf(
            "bonjour" to listOf("comment", "à tous", "monsieur", "madame"),
            "comment" to listOf("allez-vous", "vas-tu", "ça va"),
            "merci" to listOf("beaucoup", "infiniment", "pour"),
            "je" to listOf("suis", "vais", "veux", "peux"),
            "s'il" to listOf("vous plaît", "te plaît"),
            "à" to listOf("bientôt", "demain", "plus tard"),
            "très" to listOf("bien", "bon", "merci")
        ),
        InputLanguageMode.GERMAN to mapOf(
            "guten" to listOf("Morgen", "Tag", "Abend"),
            "hallo" to listOf("wie", "zusammen", "Freund"),
            "wie" to listOf("geht", "spät", "lange"),
            "vielen" to listOf("Dank", "Grüße"),
            "es" to listOf("geht", "ist", "wird"),
            "ich" to listOf("bin", "habe", "kann", "möchte"),
            "bis" to listOf("bald", "morgen", "später")
        ),
        InputLanguageMode.ARABIC to mapOf(
            "صباح" to listOf("الخير", "النور", "السرور"),
            "مساء" to listOf("الخير", "النور"),
            "كيف" to listOf("حالك", "الأمور", "يمكنني"),
            "شكرا" to listOf("جزيلا", "لك", "على"),
            "أنا" to listOf("بخير", "جاهز", "في الطريق"),
            "من" to listOf("فضلك", "جديد"),
            "الحمد" to listOf("لله")
        )
    )

    fun startersFor(mode: InputLanguageMode): List<String> = when (mode) {
        InputLanguageMode.ENGLISH -> listOf("Hello", "I", "Thanks", "Good")
        InputLanguageMode.HINDI -> listOf("नमस्ते", "आप", "धन्यवाद", "मैं")
        InputLanguageMode.SPANISH -> listOf("Hola", "Gracias", "Buenos", "Cómo")
        InputLanguageMode.FRENCH -> listOf("Bonjour", "Merci", "Salut", "Je")
        InputLanguageMode.GERMAN -> listOf("Hallo", "Guten", "Danke", "Ich")
        InputLanguageMode.ARABIC -> listOf("مرحبا", "صباح", "شكرا", "كيف")
        else -> listOf("नमस्ते", "तपाईंलाई", "मेरो", "धन्यवाद")
    }
}
