package com.mindsparq.keyboard.ime

import com.mindsparq.keyboard.core.data.InputLanguageMode
import com.mindsparq.keyboard.engine.nepali.NepaliUnicodeUtils

enum class KeyType {
    CHAR,
    SHIFT,
    BACKSPACE,
    SPACE,
    ENTER,
    MODE_SYMBOLS,
    MODE_ALPHA,
    LANGUAGE_SWITCH,
    EMOJI_KEY,
    COMMA,
    PERIOD,
    SPACER
}

data class KeySpec(
    val label: String,
    val output: String = label,
    val shiftLabel: String = label.uppercase(),
    val shiftOutput: String = output.uppercase(),
    val subLabel: String? = null,
    val alternates: List<String> = emptyList(),
    val weight: Float = 1f,
    val type: KeyType = KeyType.CHAR
)

enum class KeyboardLayer {
    ALPHA,
    SYMBOLS_1,
    SYMBOLS_2
}

object KeyboardLayouts {

    fun numberRow(nepaliDigits: Boolean): List<KeySpec> {
        val digits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        return digits.map { d ->
            val shown = if (nepaliDigits) NepaliUnicodeUtils.toNepaliDigits(d) else d
            val alt = if (nepaliDigits) listOf(d) else listOf(NepaliUnicodeUtils.toNepaliDigits(d))
            KeySpec(label = shown, output = shown, shiftLabel = shown, shiftOutput = shown, alternates = alt)
        }
    }

    fun getRowsForContext(
        language: InputLanguageMode,
        layer: KeyboardLayer,
        fieldContext: InputFieldContext,
        useNepaliDigits: Boolean,
        splitTablet: Boolean,
        spaceLabel: String = language.shortLabel
    ): List<List<KeySpec>> {
        if (layer == KeyboardLayer.ALPHA && fieldContext.usesNumericKeypad) {
            return when (fieldContext.kind) {
                InputContextKind.PHONE -> phoneDialPadLayout()
                InputContextKind.DATE -> numericPadLayout(leftSymbol = "-", rightSymbol = "/")
                InputContextKind.TIME -> numericPadLayout(leftSymbol = ":", rightSymbol = "-")
                InputContextKind.DECIMAL -> numericPadLayout(leftSymbol = ".", rightSymbol = ",")
                InputContextKind.SIGNED_NUMBER -> numericPadLayout(leftSymbol = "-", rightSymbol = ".")
                else -> numericPadLayout(leftSymbol = ".", rightSymbol = "-")
            }
        }
        return getRows(
            language = language,
            layer = layer,
            useNepaliDigits = useNepaliDigits,
            splitTablet = splitTablet,
            fieldContext = fieldContext,
            spaceLabel = spaceLabel
        )
    }

    fun getRows(
        language: InputLanguageMode,
        layer: KeyboardLayer,
        useNepaliDigits: Boolean,
        splitTablet: Boolean,
        fieldContext: InputFieldContext = InputFieldContext.DEFAULT,
        spaceLabel: String = language.shortLabel
    ): List<List<KeySpec>> {
        val base = when (layer) {
            KeyboardLayer.SYMBOLS_1 -> symbolsLayer1(language, useNepaliDigits, spaceLabel)
            KeyboardLayer.SYMBOLS_2 -> symbolsLayer2(spaceLabel)
            KeyboardLayer.ALPHA -> when (language) {
                InputLanguageMode.ENGLISH -> englishQwerty(fieldContext, spaceLabel)
                InputLanguageMode.ROMANIZED_NEPALI -> romanizedNepaliQwerty(fieldContext, spaceLabel)
                InputLanguageMode.DEVANAGARI_UNICODE -> devanagariUnicodeLayout(fieldContext, spaceLabel)
                InputLanguageMode.TRADITIONAL_NEPALI -> traditionalNepaliLayout(fieldContext, spaceLabel)
                InputLanguageMode.HINDI -> hindiDevanagariLayout(fieldContext, spaceLabel)
                InputLanguageMode.SPANISH -> spanishQwertyLayout(fieldContext, spaceLabel)
                InputLanguageMode.FRENCH -> frenchAzertyLayout(fieldContext, spaceLabel)
                InputLanguageMode.GERMAN -> germanQwertzLayout(fieldContext, spaceLabel)
                InputLanguageMode.ARABIC -> arabicLayout(fieldContext, spaceLabel)
                InputLanguageMode.AI_ASSISTANT -> englishQwerty(fieldContext, spaceLabel)
            }
        }
        return if (splitTablet) {
            base.map { row ->
                if (row.size >= 6) {
                    val mid = row.size / 2
                    row.subList(0, mid) + KeySpec(label = "", output = "", weight = 0.85f, type = KeyType.SPACER) + row.subList(mid, row.size)
                } else {
                    row
                }
            }
        } else {
            base
        }
    }

    private fun phoneDialPadLayout(): List<List<KeySpec>> = listOf(
        listOf(KeySpec("1", "1"), KeySpec("2", "2", subLabel = "ABC"), KeySpec("3", "3", subLabel = "DEF"), KeySpec("+", "+", alternates = listOf("-", " "))),
        listOf(KeySpec("4", "4", subLabel = "GHI"), KeySpec("5", "5", subLabel = "JKL"), KeySpec("6", "6", subLabel = "MNO"), KeySpec("-", "-")),
        listOf(KeySpec("7", "7", subLabel = "PQRS"), KeySpec("8", "8", subLabel = "TUV"), KeySpec("9", "9", subLabel = "WXYZ"), KeySpec("⌫", weight = 1f, type = KeyType.BACKSPACE)),
        listOf(KeySpec("*", "*"), KeySpec("0", "0", subLabel = "+"), KeySpec("#", "#"), KeySpec("↵", "\n", type = KeyType.ENTER))
    )

    private fun numericPadLayout(leftSymbol: String, rightSymbol: String): List<List<KeySpec>> = listOf(
        listOf(KeySpec("1", "1"), KeySpec("2", "2"), KeySpec("3", "3"), KeySpec("-", "-")),
        listOf(KeySpec("4", "4"), KeySpec("5", "5"), KeySpec("6", "6"), KeySpec("+", "+")),
        listOf(KeySpec("7", "7"), KeySpec("8", "8"), KeySpec("9", "9"), KeySpec("⌫", weight = 1f, type = KeyType.BACKSPACE)),
        listOf(KeySpec(leftSymbol, leftSymbol), KeySpec("0", "0"), KeySpec(rightSymbol, rightSymbol), KeySpec("↵", "\n", type = KeyType.ENTER))
    )

    private fun englishQwerty(fieldContext: InputFieldContext, spaceLabel: String): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("q", alternates = listOf("1", "!", "q")),
            KeySpec("w", alternates = listOf("2", "@")),
            KeySpec("e", alternates = listOf("3", "é", "è", "ê", "ë")),
            KeySpec("r", alternates = listOf("4", "®")),
            KeySpec("t", alternates = listOf("5", "™")),
            KeySpec("y", alternates = listOf("6", "¥")),
            KeySpec("u", alternates = listOf("7", "ü", "ú", "ù", "û")),
            KeySpec("i", alternates = listOf("8", "í", "î", "ï")),
            KeySpec("o", alternates = listOf("9", "ó", "ò", "ö", "ô")),
            KeySpec("p", alternates = listOf("0", "π"))
        ),
        listOf(
            KeySpec("a", alternates = listOf("@", "á", "à", "â", "ä")),
            KeySpec("s", alternates = listOf("#", "ß", "$")),
            KeySpec("d", alternates = listOf("$", "°")),
            KeySpec("f", alternates = listOf("%", "_")),
            KeySpec("g", alternates = listOf("&")),
            KeySpec("h", alternates = listOf("-")),
            KeySpec("j", alternates = listOf("+")),
            KeySpec("k", alternates = listOf("(")),
            KeySpec("l", alternates = listOf(")", "£"))
        ),
        listOf(
            KeySpec("⇧", weight = 1.5f, type = KeyType.SHIFT),
            KeySpec("z", alternates = listOf("*")),
            KeySpec("x", alternates = listOf("\"")),
            KeySpec("c", alternates = listOf("'", "ç", "©")),
            KeySpec("v", alternates = listOf(":")),
            KeySpec("b", alternates = listOf(";")),
            KeySpec("n", alternates = listOf("!", "ñ")),
            KeySpec("m", alternates = listOf("?")),
            KeySpec("⌫", weight = 1.5f, type = KeyType.BACKSPACE)
        ),
        bottomRow(langLabel = spaceLabel, isDevanagari = false, fieldContext = fieldContext)
    )

    private fun spanishQwertyLayout(fieldContext: InputFieldContext, spaceLabel: String): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("q", alternates = listOf("1")), KeySpec("w", alternates = listOf("2")),
            KeySpec("e", alternates = listOf("3", "é", "€")), KeySpec("r", alternates = listOf("4")),
            KeySpec("t", alternates = listOf("5")), KeySpec("y", alternates = listOf("6")),
            KeySpec("u", alternates = listOf("7", "ú", "ü")), KeySpec("i", alternates = listOf("8", "í")),
            KeySpec("o", alternates = listOf("9", "ó")), KeySpec("p", alternates = listOf("0"))
        ),
        listOf(
            KeySpec("a", alternates = listOf("á", "@")), KeySpec("s", alternates = listOf("#")),
            KeySpec("d", alternates = listOf("$")), KeySpec("f", alternates = listOf("_")),
            KeySpec("g", alternates = listOf("&")), KeySpec("h", alternates = listOf("-")),
            KeySpec("j", alternates = listOf("+")), KeySpec("k", alternates = listOf("(")),
            KeySpec("l", alternates = listOf(")")), KeySpec("ñ", alternates = listOf("n"))
        ),
        listOf(
            KeySpec("⇧", weight = 1.5f, type = KeyType.SHIFT),
            KeySpec("z", alternates = listOf("*")), KeySpec("x", alternates = listOf("\"")),
            KeySpec("c", alternates = listOf("ç")), KeySpec("v", alternates = listOf(":")),
            KeySpec("b", alternates = listOf(";")), KeySpec("n", alternates = listOf("ñ", "¡")),
            KeySpec("m", alternates = listOf("¿", "?")),
            KeySpec("⌫", weight = 1.5f, type = KeyType.BACKSPACE)
        ),
        bottomRow(langLabel = spaceLabel, isDevanagari = false, fieldContext = fieldContext)
    )

    private fun frenchAzertyLayout(fieldContext: InputFieldContext, spaceLabel: String): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("a", alternates = listOf("à", "â", "1")), KeySpec("z", alternates = listOf("2")),
            KeySpec("e", alternates = listOf("é", "è", "ê", "ë", "3", "€")), KeySpec("r", alternates = listOf("4")),
            KeySpec("t", alternates = listOf("5")), KeySpec("y", alternates = listOf("6", "ÿ")),
            KeySpec("u", alternates = listOf("ù", "û", "ü", "7")), KeySpec("i", alternates = listOf("î", "ï", "8")),
            KeySpec("o", alternates = listOf("ô", "œ", "9")), KeySpec("p", alternates = listOf("0"))
        ),
        listOf(
            KeySpec("q", alternates = listOf("@")), KeySpec("s", alternates = listOf("#")),
            KeySpec("d", alternates = listOf("$")), KeySpec("f", alternates = listOf("_")),
            KeySpec("g", alternates = listOf("&")), KeySpec("h", alternates = listOf("-")),
            KeySpec("j", alternates = listOf("+")), KeySpec("k", alternates = listOf("(")),
            KeySpec("l", alternates = listOf(")")), KeySpec("m", alternates = listOf("'"))
        ),
        listOf(
            KeySpec("⇧", weight = 1.5f, type = KeyType.SHIFT),
            KeySpec("w", alternates = listOf("*")), KeySpec("x", alternates = listOf("\"")),
            KeySpec("c", alternates = listOf("ç", "'")), KeySpec("v", alternates = listOf(":")),
            KeySpec("b", alternates = listOf(";")), KeySpec("n", alternates = listOf("!")),
            KeySpec("'", alternates = listOf("?", "«", "»")),
            KeySpec("⌫", weight = 1.5f, type = KeyType.BACKSPACE)
        ),
        bottomRow(langLabel = spaceLabel, isDevanagari = false, fieldContext = fieldContext)
    )

    private fun germanQwertzLayout(fieldContext: InputFieldContext, spaceLabel: String): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("q", alternates = listOf("1")), KeySpec("w", alternates = listOf("2")),
            KeySpec("e", alternates = listOf("3", "€")), KeySpec("r", alternates = listOf("4")),
            KeySpec("t", alternates = listOf("5")), KeySpec("z", alternates = listOf("6")),
            KeySpec("u", alternates = listOf("7", "ü")), KeySpec("i", alternates = listOf("8")),
            KeySpec("o", alternates = listOf("9", "ö")), KeySpec("p", alternates = listOf("0"))
        ),
        listOf(
            KeySpec("a", alternates = listOf("ä", "@")), KeySpec("s", alternates = listOf("ß", "#")),
            KeySpec("d", alternates = listOf("$")), KeySpec("f", alternates = listOf("_")),
            KeySpec("g", alternates = listOf("&")), KeySpec("h", alternates = listOf("-")),
            KeySpec("j", alternates = listOf("+")), KeySpec("k", alternates = listOf("(")),
            KeySpec("l", alternates = listOf(")"))
        ),
        listOf(
            KeySpec("⇧", weight = 1.5f, type = KeyType.SHIFT),
            KeySpec("y", alternates = listOf("*")), KeySpec("x", alternates = listOf("\"")),
            KeySpec("c", alternates = listOf("'")), KeySpec("v", alternates = listOf(":")),
            KeySpec("b", alternates = listOf(";")), KeySpec("n", alternates = listOf("!")),
            KeySpec("m", alternates = listOf("?", "ü", "ö", "ä", "ß")),
            KeySpec("⌫", weight = 1.5f, type = KeyType.BACKSPACE)
        ),
        bottomRow(langLabel = spaceLabel, isDevanagari = false, fieldContext = fieldContext)
    )

    private fun arabicLayout(fieldContext: InputFieldContext, spaceLabel: String): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("ض", "ض", "ض", "ض"), KeySpec("ص", "ص", "ص", "ص"),
            KeySpec("ث", "ث", "ث", "ث"), KeySpec("ق", "ق", "ق", "ق"),
            KeySpec("ف", "ف", "ف", "ف"), KeySpec("غ", "غ", "غ", "غ"),
            KeySpec("ع", "ع", "ع", "ع"), KeySpec("ه", "ه", "ة", "ة"),
            KeySpec("خ", "خ", "خ", "خ"), KeySpec("ح", "ح", "ح", "ح")
        ),
        listOf(
            KeySpec("ش", "ش", "ش", "ش"), KeySpec("س", "س", "س", "س"),
            KeySpec("ي", "ي", "ى", "ى", alternates = listOf("ى", "ئ")),
            KeySpec("ب", "ب", "ب", "ب"), KeySpec("ل", "ل", "لا", "لا"),
            KeySpec("ا", "ا", "أ", "أ", alternates = listOf("أ", "إ", "آ")),
            KeySpec("ت", "ت", "ة", "ة"), KeySpec("ن", "ن", "ن", "ن"),
            KeySpec("م", "م", "م", "م"), KeySpec("ك", "ك", "ج", "ج")
        ),
        listOf(
            KeySpec("⇧", weight = 1.5f, type = KeyType.SHIFT),
            KeySpec("ئ", "ئ", "ء", "ء"), KeySpec("ء", "ء", "ؤ", "ؤ"),
            KeySpec("ر", "ر", "ر", "ر"), KeySpec("د", "د", "ذ", "ذ"),
            KeySpec("ط", "ط", "ظ", "ظ"), KeySpec("و", "و", "ؤ", "ؤ"),
            KeySpec("ز", "ز", "ض", "ض"),
            KeySpec("⌫", weight = 1.5f, type = KeyType.BACKSPACE)
        ),
        bottomRow(langLabel = spaceLabel, isDevanagari = false, fieldContext = fieldContext)
    )

    private fun romanizedNepaliQwerty(fieldContext: InputFieldContext, spaceLabel: String): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("q", subLabel = "त्र", alternates = listOf("1", "त्र")),
            KeySpec("w", subLabel = "व", alternates = listOf("2", "व")),
            KeySpec("e", subLabel = "ए", alternates = listOf("3", "े", "ए", "ऐ")),
            KeySpec("r", subLabel = "र", alternates = listOf("4", "र", "ऋ", "र्")),
            KeySpec("t", subLabel = "त", alternates = listOf("5", "त", "ट", "थ", "ठ")),
            KeySpec("y", subLabel = "य", alternates = listOf("6", "य")),
            KeySpec("u", subLabel = "उ", alternates = listOf("7", "ु", "ू", "उ", "ऊ")),
            KeySpec("i", subLabel = "इ", alternates = listOf("8", "ि", "ी", "इ", "ई")),
            KeySpec("o", subLabel = "ओ", alternates = listOf("9", "ो", "ौ", "ओ", "औ")),
            KeySpec("p", subLabel = "प", alternates = listOf("0", "प", "फ"))
        ),
        listOf(
            KeySpec("a", subLabel = "अ", alternates = listOf("आ", "ा", "अ", "ँ")),
            KeySpec("s", subLabel = "स", alternates = listOf("स", "श", "ष")),
            KeySpec("d", subLabel = "द", alternates = listOf("द", "ड", "ध", "ढ")),
            KeySpec("f", subLabel = "फ", alternates = listOf("फ", "फ़")),
            KeySpec("g", subLabel = "ग", alternates = listOf("ग", "घ", "ङ", "ज्ञ")),
            KeySpec("h", subLabel = "ह", alternates = listOf("ह", "ः")),
            KeySpec("j", subLabel = "ज", alternates = listOf("ज", "झ", "ज्ञ")),
            KeySpec("k", subLabel = "क", alternates = listOf("क", "ख", "क्ष")),
            KeySpec("l", subLabel = "ल", alternates = listOf("ल", "ळ"))
        ),
        listOf(
            KeySpec("⇧", weight = 1.5f, type = KeyType.SHIFT),
            KeySpec("z", subLabel = "ज", alternates = listOf("ज", "ज़")),
            KeySpec("x", subLabel = "क्ष", alternates = listOf("क्ष", "्")),
            KeySpec("c", subLabel = "च", alternates = listOf("च", "छ")),
            KeySpec("v", subLabel = "व", alternates = listOf("व", "भ")),
            KeySpec("b", subLabel = "ब", alternates = listOf("ब", "भ")),
            KeySpec("n", subLabel = "न", alternates = listOf("न", "ण", "ङ", "ञ", "ं", "ँ")),
            KeySpec("m", subLabel = "म", alternates = listOf("म", "ँ", "ं")),
            KeySpec("⌫", weight = 1.5f, type = KeyType.BACKSPACE)
        ),
        bottomRow(langLabel = spaceLabel, isDevanagari = false, fieldContext = fieldContext)
    )

    private fun hindiDevanagariLayout(fieldContext: InputFieldContext, spaceLabel: String): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("ौ", "ौ", "औ", "औ", alternates = listOf("औ")),
            KeySpec("ै", "ै", "ऐ", "ऐ", alternates = listOf("ऐ")),
            KeySpec("ा", "ा", "आ", "आ", alternates = listOf("आ", "अ")),
            KeySpec("ी", "ी", "ई", "ई", alternates = listOf("ई", "इ")),
            KeySpec("ू", "ू", "ऊ", "ऊ", alternates = listOf("ऊ", "उ")),
            KeySpec("ब", "ब", "भ", "भ", alternates = listOf("भ")),
            KeySpec("ह", "ह", "ङ", "ङ", alternates = listOf("ः", "ङ")),
            KeySpec("ग", "ग", "घ", "घ", alternates = listOf("घ", "ज्ञ")),
            KeySpec("द", "द", "ध", "ध", alternates = listOf("ध", "ड", "ढ")),
            KeySpec("ज", "ज", "झ", "झ", alternates = listOf("झ", "ज़", "ज्ञ"))
        ),
        listOf(
            KeySpec("ो", "ो", "ओ", "ओ", alternates = listOf("ओ", "ऑ")),
            KeySpec("े", "े", "ए", "ए", alternates = listOf("ए", "ॅ")),
            KeySpec("्", "्", "अ", "अ", alternates = listOf("अ", "ँ", "़")),
            KeySpec("ि", "ि", "इ", "इ", alternates = listOf("इ", "ृ")),
            KeySpec("ु", "ु", "उ", "उ", alternates = listOf("उ", "ऋ")),
            KeySpec("प", "प", "फ", "फ", alternates = listOf("फ", "फ़")),
            KeySpec("र", "र", "ऋ", "ऋ", alternates = listOf("ऋ", "ृ")),
            KeySpec("क", "क", "ख", "ख", alternates = listOf("ख", "क़", "क्ष")),
            KeySpec("त", "त", "थ", "थ", alternates = listOf("थ", "त्र", "ट", "ठ")),
            KeySpec("च", "च", "छ", "छ", alternates = listOf("छ"))
        ),
        listOf(
            KeySpec("⇧", weight = 1.5f, type = KeyType.SHIFT),
            KeySpec("ं", "ं", "ँ", "ँ", alternates = listOf("ँ", "ः", "़")),
            KeySpec("म", "म", "ण", "ण", alternates = listOf("ण")),
            KeySpec("न", "न", "ञ", "ञ", alternates = listOf("ञ", "ण")),
            KeySpec("व", "व", "ट", "ट", alternates = listOf("ट", "ठ")),
            KeySpec("ल", "ल", "ठ", "ठ", alternates = listOf("ठ", "ळ")),
            KeySpec("स", "स", "श", "श", alternates = listOf("श", "ष", "श्र")),
            KeySpec("य", "य", "ष", "ष", alternates = listOf("ष", "ड", "ड़", "ढ़")),
            KeySpec("⌫", weight = 1.5f, type = KeyType.BACKSPACE)
        ),
        bottomRow(langLabel = spaceLabel, isDevanagari = true, fieldContext = fieldContext)
    )

    private fun devanagariUnicodeLayout(fieldContext: InputFieldContext, spaceLabel: String): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("ौ", "ौ", "औ", "औ", alternates = listOf("औ")),
            KeySpec("ै", "ै", "ऐ", "ऐ", alternates = listOf("ऐ")),
            KeySpec("ा", "ा", "आ", "आ", alternates = listOf("आ", "अ")),
            KeySpec("ी", "ी", "ई", "ई", alternates = listOf("ई", "इ")),
            KeySpec("ू", "ू", "ऊ", "ऊ", alternates = listOf("ऊ", "उ")),
            KeySpec("ब", "ब", "भ", "भ", alternates = listOf("भ")),
            KeySpec("ह", "ह", "ङ", "ङ", alternates = listOf("ः", "ङ")),
            KeySpec("ग", "ग", "घ", "घ", alternates = listOf("घ", "ज्ञ")),
            KeySpec("द", "द", "ध", "ध", alternates = listOf("ध", "ड", "ढ")),
            KeySpec("ज", "ज", "झ", "झ", alternates = listOf("झ", "ज्ञ"))
        ),
        listOf(
            KeySpec("ो", "ो", "ओ", "ओ", alternates = listOf("ओ")),
            KeySpec("े", "े", "ए", "ए", alternates = listOf("ए")),
            KeySpec("्", "्", "अ", "अ", alternates = listOf("अ", "ँ")),
            KeySpec("ि", "ि", "इ", "इ", alternates = listOf("इ", "ृ")),
            KeySpec("ु", "ु", "उ", "उ", alternates = listOf("उ", "ऋ")),
            KeySpec("प", "प", "फ", "फ", alternates = listOf("फ")),
            KeySpec("र", "र", "ऋ", "ऋ", alternates = listOf("ऋ", "ृ")),
            KeySpec("क", "क", "ख", "ख", alternates = listOf("ख", "क्ष")),
            KeySpec("त", "त", "थ", "थ", alternates = listOf("थ", "त्र", "ट", "ठ")),
            KeySpec("च", "च", "छ", "छ", alternates = listOf("छ"))
        ),
        listOf(
            KeySpec("⇧", weight = 1.5f, type = KeyType.SHIFT),
            KeySpec("ं", "ं", "ँ", "ँ", alternates = listOf("ँ", "ः")),
            KeySpec("म", "म", "ण", "ण", alternates = listOf("ण")),
            KeySpec("न", "न", "ञ", "ञ", alternates = listOf("ञ", "ण")),
            KeySpec("व", "व", "ट", "ट", alternates = listOf("ट", "ठ")),
            KeySpec("ल", "ल", "ठ", "ठ", alternates = listOf("ठ", "ळ")),
            KeySpec("स", "स", "श", "श", alternates = listOf("श", "ष", "श्र")),
            KeySpec("य", "य", "ष", "ष", alternates = listOf("ष", "ड", "ढ")),
            KeySpec("⌫", weight = 1.5f, type = KeyType.BACKSPACE)
        ),
        bottomRow(langLabel = spaceLabel, isDevanagari = true, fieldContext = fieldContext)
    )

    private fun traditionalNepaliLayout(fieldContext: InputFieldContext, spaceLabel: String): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("ट", "ट", "ठ", "ठ", subLabel = "ठ", alternates = listOf("ठ", "ट्ट")),
            KeySpec("ौ", "ौ", "औ", "औ", subLabel = "औ", alternates = listOf("औ")),
            KeySpec("े", "े", "ए", "ए", subLabel = "ए", alternates = listOf("ए", "ै", "ऐ")),
            KeySpec("र", "र", "ृ", "ृ", subLabel = "ृ", alternates = listOf("ृ", "ऋ", "र्")),
            KeySpec("त", "त", "थ", "थ", subLabel = "थ", alternates = listOf("थ", "त्र", "त्त")),
            KeySpec("य", "य", "ऐ", "ऐ", subLabel = "ऐ", alternates = listOf("ऐ", "ै")),
            KeySpec("ु", "ु", "ऊ", "ऊ", subLabel = "ऊ", alternates = listOf("ऊ", "ू", "उ")),
            KeySpec("ि", "ि", "ई", "ई", subLabel = "ई", alternates = listOf("ई", "ी", "इ")),
            KeySpec("ो", "ो", "ओ", "ओ", subLabel = "ओ", alternates = listOf("ओ", "औ")),
            KeySpec("प", "प", "फ", "फ", subLabel = "फ", alternates = listOf("फ", "प्र"))
        ),
        listOf(
            KeySpec("ा", "ा", "आ", "आ", subLabel = "आ", alternates = listOf("आ", "अ")),
            KeySpec("स", "स", "श", "श", subLabel = "श", alternates = listOf("श", "ष", "श्र")),
            KeySpec("द", "द", "ध", "ध", subLabel = "ध", alternates = listOf("ध", "ड", "ढ", "द्व")),
            KeySpec("उ", "उ", "ङ", "ङ", subLabel = "ङ", alternates = listOf("ङ", "ऊ")),
            KeySpec("ग", "ग", "घ", "घ", subLabel = "घ", alternates = listOf("घ", "ज्ञ")),
            KeySpec("ह", "ह", "ः", "ः", subLabel = "ः", alternates = listOf("ः", "हृ", "ह्य")),
            KeySpec("ज", "ज", "झ", "झ", subLabel = "झ", alternates = listOf("झ", "ज्ञ")),
            KeySpec("क", "क", "ख", "ख", subLabel = "ख", alternates = listOf("ख", "क्ष", "क्र")),
            KeySpec("ल", "ल", "ँ", "ँ", subLabel = "ँ", alternates = listOf("ँ", "ं", "ळ"))
        ),
        listOf(
            KeySpec("⇧", weight = 1.5f, type = KeyType.SHIFT),
            KeySpec("ड", "ड", "ढ", "ढ", subLabel = "ढ", alternates = listOf("ढ")),
            KeySpec("्", "्", "क्ष", "क्ष", subLabel = "क्ष", alternates = listOf("क्ष", "त्र", "ज्ञ", "श्र")),
            KeySpec("च", "च", "छ", "छ", subLabel = "छ", alternates = listOf("छ")),
            KeySpec("व", "व", "अ", "अ", subLabel = "अ", alternates = listOf("अ", "आ")),
            KeySpec("ब", "ब", "भ", "भ", subLabel = "भ", alternates = listOf("भ")),
            KeySpec("न", "न", "ण", "ण", subLabel = "ण", alternates = listOf("ण", "ञ")),
            KeySpec("म", "म", "ं", "ं", subLabel = "ं", alternates = listOf("ं", "ँ")),
            KeySpec("⌫", weight = 1.5f, type = KeyType.BACKSPACE)
        ),
        bottomRow(langLabel = spaceLabel, isDevanagari = true, fieldContext = fieldContext)
    )

    private fun symbolsLayer1(language: InputLanguageMode, useNepaliDigits: Boolean, spaceLabel: String): List<List<KeySpec>> {
        val isNepali = (language == InputLanguageMode.DEVANAGARI_UNICODE || language == InputLanguageMode.TRADITIONAL_NEPALI || language == InputLanguageMode.ROMANIZED_NEPALI) && useNepaliDigits
        val numKeys = numberRow(isNepali)
        val isDevanagari = language == InputLanguageMode.DEVANAGARI_UNICODE || language == InputLanguageMode.TRADITIONAL_NEPALI || language == InputLanguageMode.HINDI
        val period = if (isDevanagari) "।" else "."
        return listOf(
            numKeys,
            listOf(
                KeySpec("@"), KeySpec("#"), KeySpec(if (isDevanagari || isNepali) "रू" else "$", alternates = listOf("रू", "₹", "$", "€", "£")),
                KeySpec("_"), KeySpec("&"), KeySpec("-"), KeySpec("+"), KeySpec("("), KeySpec(")"), KeySpec("/")
            ),
            listOf(
                KeySpec("=\\<", weight = 1.5f, type = KeyType.MODE_SYMBOLS),
                KeySpec("*"), KeySpec("\""), KeySpec("'"), KeySpec(":"), KeySpec(";"), KeySpec("!"), KeySpec("?"),
                KeySpec("⌫", weight = 1.5f, type = KeyType.BACKSPACE)
            ),
            listOf(
                KeySpec("ABC", weight = 1.35f, type = KeyType.MODE_ALPHA),
                KeySpec(","),
                KeySpec("😊", weight = 1.0f, type = KeyType.EMOJI_KEY),
                KeySpec(spaceLabel, " ", weight = 4.15f, type = KeyType.SPACE),
                KeySpec(period, period, alternates = listOf(".", "।", "॥")),
                KeySpec("↵", "\n", weight = 1.5f, type = KeyType.ENTER)
            )
        )
    }

    private fun symbolsLayer2(spaceLabel: String): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("~"), KeySpec("`"), KeySpec("|"), KeySpec("•"), KeySpec("√"),
            KeySpec("π"), KeySpec("÷"), KeySpec("×"), KeySpec("¶"), KeySpec("∆")
        ),
        listOf(
            KeySpec("£"), KeySpec("€"), KeySpec("¥"), KeySpec("₹"), KeySpec("रू"),
            KeySpec("^"), KeySpec("°"), KeySpec("="), KeySpec("{"), KeySpec("}")
        ),
        listOf(
            KeySpec("?123", weight = 1.5f, type = KeyType.MODE_SYMBOLS),
            KeySpec("\\"), KeySpec("©"), KeySpec("®"), KeySpec("™"),
            KeySpec("✓"), KeySpec("["), KeySpec("]"),
            KeySpec("⌫", weight = 1.5f, type = KeyType.BACKSPACE)
        ),
        listOf(
            KeySpec("ABC", weight = 1.35f, type = KeyType.MODE_ALPHA),
            KeySpec("<"),
            KeySpec("±"),
            KeySpec(spaceLabel, " ", weight = 4.15f, type = KeyType.SPACE),
            KeySpec(">"),
            KeySpec("↵", "\n", weight = 1.5f, type = KeyType.ENTER)
        )
    )

    private fun bottomRow(
        langLabel: String,
        isDevanagari: Boolean,
        fieldContext: InputFieldContext = InputFieldContext.DEFAULT
    ): List<KeySpec> {
        val period = if (isDevanagari) "।" else "."
        val periodAlts = if (isDevanagari) listOf(".", "।", "॥", "?", "!") else listOf("!", "?", ",", "'", ":")
        val leftAux = when (fieldContext.kind) {
            InputContextKind.EMAIL -> KeySpec("@", "@", alternates = listOf("_", "-", ".com"))
            InputContextKind.URL -> KeySpec("/", "/", alternates = listOf(":", ".com", "https://"))
            InputContextKind.USERNAME -> KeySpec("_", "_", alternates = listOf("-", ".", "@"))
            else -> KeySpec(",", ",", type = KeyType.COMMA)
        }
        return listOf(
            KeySpec("?123", weight = 1.25f, type = KeyType.MODE_SYMBOLS),
            KeySpec("😊", weight = 0.95f, type = KeyType.EMOJI_KEY),
            leftAux.copy(weight = 0.9f),
            KeySpec(langLabel, " ", weight = 3.65f, type = KeyType.SPACE),
            KeySpec("🌐", weight = 0.9f, type = KeyType.LANGUAGE_SWITCH),
            KeySpec(period, period, alternates = periodAlts, type = KeyType.PERIOD, weight = 0.9f),
            KeySpec("↵", "\n", weight = 1.45f, type = KeyType.ENTER)
        )
    }
}
