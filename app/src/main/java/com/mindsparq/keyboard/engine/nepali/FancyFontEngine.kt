package com.mindsparq.keyboard.engine.nepali

import com.mindsparq.keyboard.core.data.FancyFontStyle

data class FancySymbolPack(
    val title: String,
    val items: List<String>
)

/**
 * Transforms standard Latin text into stylish Unicode mathematical & decorative fonts
 * so recipient apps (WhatsApp, Instagram, Messenger, TikTok) render designer typography directly.
 * Also provides curated Logos, Borders, Stars, and Nepali Cultural Badges.
 */
object FancyFontEngine {

    private val smallCapsMap = mapOf(
        'a' to 'ᴀ', 'b' to 'ʙ', 'c' to 'ᴄ', 'd' to 'ᴅ', 'e' to 'ᴇ',
        'f' to 'ꜰ', 'g' to 'ɢ', 'h' to 'ʜ', 'i' to 'ɪ', 'j' to 'ᴊ',
        'k' to 'ᴋ', 'l' to 'ʟ', 'm' to 'ᴍ', 'n' to 'ɴ', 'o' to 'ᴏ',
        'p' to 'ᴘ', 'q' to 'ǫ', 'r' to 'ʀ', 's' to 'ꜱ', 't' to 'ᴛ',
        'u' to 'ᴜ', 'v' to 'ᴠ', 'w' to 'ᴡ', 'x' to 'x', 'y' to 'ʏ',
        'z' to 'ᴢ'
    )

    private val squaredUpper = listOf(
        "🅰", "🅱", "🅲", "🅳", "🅴", "🅵", "🅶", "🅷", "🅸", "🅹", "🅺", "🅻", "🅼",
        "🅽", "🅾", "🅿", "🆀", "🆁", "🆂", "🆃", "🆄", "🆅", "🆆", "🆇", "🆈", "🆉"
    )

    private val negativeCircledUpper = listOf(
        "🅐", "🅑", "🅒", "🅓", "🅔", "🅕", "🅖", "🅗", "🅘", "🅙", "🅚", "🅛", "🅜",
        "🅝", "🅞", "🅟", "🅠", "🅡", "🅢", "🅣", "🅤", "🅥", "🅦", "🅧", "🅨", "🅩"
    )

    fun stylize(text: String, style: FancyFontStyle): String {
        if (style == FancyFontStyle.NORMAL || text.isEmpty()) return text
        if (style == FancyFontStyle.SPARKLE) {
            val inner = buildString(text.length * 2) {
                for (ch in text) append(stylizeChar(ch, FancyFontStyle.SCRIPT))
            }
            return if (text.length == 1) inner else "✨ $inner ✨"
        }
        val sb = StringBuilder(text.length * 2)
        for (i in text.indices) {
            val ch = text[i]
            sb.append(stylizeChar(ch, style))
            if (style == FancyFontStyle.WIDE_SPACED && ch != ' ' && i < text.lastIndex) {
                sb.append(' ')
            }
        }
        return sb.toString()
    }

    private fun stylizeChar(ch: Char, style: FancyFontStyle): String {
        return when (style) {
            FancyFontStyle.NORMAL -> ch.toString()
            FancyFontStyle.BOLD -> mapMathRange(ch, 0x1D400, 0x1D41A, 0x1D7CE)
            FancyFontStyle.ITALIC -> when (ch) {
                'h' -> "ℎ"
                else -> mapMathRange(ch, 0x1D434, 0x1D44E, null)
            }
            FancyFontStyle.BOLD_ITALIC -> mapMathRange(ch, 0x1D468, 0x1D482, null)
            FancyFontStyle.SCRIPT -> when (ch) {
                'B' -> "𝓑"; 'E' -> "𝓔"; 'F' -> "𝓕"; 'H' -> "𝓗"; 'I' -> "𝓘"
                'L' -> "𝓛"; 'M' -> "𝓜"; 'R' -> "𝓡"; 'e' -> "𝓮"; 'g' -> "𝓰"; 'o' -> "𝓸"
                else -> mapMathRange(ch, 0x1D4D0, 0x1D4EA, null)
            }
            FancyFontStyle.FRAKTUR -> when (ch) {
                'C' -> "ℭ"; 'H' -> "ℌ"; 'I' -> "ℑ"; 'R' -> "ℜ"; 'Z' -> "ℨ"
                else -> mapMathRange(ch, 0x1D504, 0x1D51E, null)
            }
            FancyFontStyle.DOUBLE_STRUCK -> when (ch) {
                'C' -> "ℂ"; 'H' -> "ℍ"; 'N' -> "ℕ"; 'P' -> "ℙ"; 'Q' -> "ℚ"; 'R' -> "ℝ"; 'Z' -> "ℤ"
                else -> mapMathRange(ch, 0x1D538, 0x1D552, 0x1D7D8)
            }
            FancyFontStyle.MONOSPACE -> mapMathRange(ch, 0x1D670, 0x1D68A, 0x1D7F6)
            FancyFontStyle.SMALL_CAPS -> {
                val lower = ch.lowercaseChar()
                (smallCapsMap[lower] ?: ch).toString()
            }
            FancyFontStyle.CIRCLED -> when (ch) {
                in 'A'..'Z' -> String(Character.toChars(0x24B6 + (ch - 'A')))
                in 'a'..'z' -> String(Character.toChars(0x24D0 + (ch - 'a')))
                in '1'..'9' -> String(Character.toChars(0x2460 + (ch - '1')))
                '0' -> "⓪"
                else -> ch.toString()
            }
            FancyFontStyle.NEGATIVE_CIRCLED -> when (ch) {
                in 'A'..'Z' -> negativeCircledUpper[ch - 'A']
                in 'a'..'z' -> negativeCircledUpper[ch - 'a']
                else -> ch.toString()
            }
            FancyFontStyle.SQUARED -> when (ch) {
                in 'A'..'Z' -> squaredUpper[ch - 'A']
                in 'a'..'z' -> squaredUpper[ch - 'a']
                else -> ch.toString()
            }
            FancyFontStyle.PARENTHESIZED -> when (ch) {
                in 'a'..'z' -> String(Character.toChars(0x249C + (ch - 'a')))
                in 'A'..'Z' -> String(Character.toChars(0x249C + (ch - 'A')))
                in '1'..'9' -> String(Character.toChars(0x2474 + (ch - '1')))
                else -> ch.toString()
            }
            FancyFontStyle.FULLWIDTH -> when (ch) {
                in '!'..'~' -> (ch.code - 0x21 + 0xFF01).toChar().toString()
                ' ' -> "　"
                else -> ch.toString()
            }
            FancyFontStyle.WIDE_SPACED -> ch.toString()
            FancyFontStyle.STRIKETHROUGH -> if (ch == ' ') " " else "${ch}\u0336"
            FancyFontStyle.UNDERLINE -> if (ch == ' ') " " else "${ch}\u0332"
            FancyFontStyle.SPARKLE -> stylizeChar(ch, FancyFontStyle.SCRIPT)
        }
    }

    private fun mapMathRange(ch: Char, upperStart: Int, lowerStart: Int, digitStart: Int?): String {
        return when (ch) {
            in 'A'..'Z' -> String(Character.toChars(upperStart + (ch - 'A')))
            in 'a'..'z' -> String(Character.toChars(lowerStart + (ch - 'a')))
            in '0'..'9' -> if (digitStart != null) String(Character.toChars(digitStart + (ch - '0'))) else ch.toString()
            else -> ch.toString()
        }
    }

    val logoAndSymbolPacks: List<FancySymbolPack> = listOf(
        FancySymbolPack(
            title = "Logos & Badges",
            items = listOf(
                "♛", "♔", "⚡", "★", "✦", "❂", "ॐ", "☸", "☪", "✝",
                "🇳🇵", "✓", "✔", "™", "©", "®", "❖", "⚜", "☀", "☾"
            )
        ),
        FancySymbolPack(
            title = "Frames & Dividers",
            items = listOf(
                "꧁  ꧂", "★━━━★", "✿ ── ✿", "『 』", "【 】", "《 》",
                "•°¯`•• ", "✧･ﾟ: *✧･ﾟ:*", "━━✦━━", "❖ ─── ❖"
            )
        ),
        FancySymbolPack(
            title = "Trending Kaomoji",
            items = listOf(
                "(✿◠‿◠)", "¯\\_(ツ)_/¯", "(ง •̀_•́)ง", "(づ｡◕‿‿◕｡)づ",
                "ʕ•ᴥ•ʔ", "(ﾉ◕ヮ◕)ﾉ*:･ﾟ✧", "(っ˘̩╭╮˘̩)っ", "ಠ_ಠ",
                "(♥_♥)", "☆*:.｡.o(≧▽≦)o.｡.:*☆"
            )
        ),
        FancySymbolPack(
            title = "Nepali Bio & Status",
            items = listOf(
                "🙏 नमस्ते नेपाल 🇳🇵",
                "✨ शुभ प्रभात ✨",
                "🏔️ हिमालको देश नेपाल",
                "❤️ माया र सम्मान ❤️",
                "🎉 हार्दिक बधाई तथा शुभकामना 🎉",
                "⚡ ᴍɪɴᴅꜱᴘᴀʀǫ ᴘʀᴏ"
            )
        )
    )
}
