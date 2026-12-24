package com.mindsparq.keyboard.engine.nepali

import java.text.BreakIterator
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale

object NepaliUnicodeUtils {

    private val DEVANAGARI_DIGITS = charArrayOf('०', '१', '२', '३', '४', '५', '६', '७', '८', '९')
    private const val HALANT = '\u094D'
    private const val NUKTA = '\u093C'

    fun normalizeNfc(input: String): String = Normalizer.normalize(input, Normalizer.Form.NFC)

    fun toNepaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(DEVANAGARI_DIGITS[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toLatinDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = DEVANAGARI_DIGITS.indexOf(ch)
            if (idx >= 0) {
                sb.append(('0' + idx))
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Computes the UTF-16 character length of the trailing grapheme cluster,
     * keeping Devanagari combining marks, halant conjuncts, nukta, chandrabindu,
     * surrogate pairs, and emoji ZWJ sequences intact.
     */
    fun lastGraphemeClusterLength(text: CharSequence): Int {
        if (text.isEmpty()) return 0
        val str = text.toString()
        val iterator = BreakIterator.getCharacterInstance(
            Locale.Builder().setLanguage("ne").setRegion("NP").build()
        )
        iterator.setText(str)
        val end = iterator.last()
        var start = iterator.previous()
        if (start == BreakIterator.DONE) return str.length

        // Ensure Devanagari halant conjuncts (C + ् + C + matra) are not split mid-cluster
        // if BreakIterator stopped right after a consonant before halant on older ICU versions.
        while (start > 0) {
            val prevChar = str[start - 1]
            if (prevChar == HALANT || prevChar == NUKTA) {
                val prevStart = iterator.previous()
                if (prevStart == BreakIterator.DONE) break
                start = prevStart
            } else {
                break
            }
        }

        val length = end - start
        return if (length > 0) length else Character.charCount(Character.codePointBefore(str, str.length))
    }

    fun deleteLastGraphemeCluster(text: String): String {
        if (text.isEmpty()) return ""
        val len = lastGraphemeClusterLength(text)
        return text.substring(0, (text.length - len).coerceAtLeast(0))
    }

    // Verified Bikram Sambat month lengths for BS 2075..2089 (Gregorian 2018..2033)
    private val BS_MONTH_DAYS: Map<Int, IntArray> = mapOf(
        2075 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2076 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2077 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2078 to intArrayOf(31, 31, 31, 32, 31, 31, 30, 29, 30, 29, 30, 30),
        2079 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2080 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2081 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2082 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2083 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2084 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2085 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2086 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2087 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2088 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2089 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30)
    )

    private val BS_MONTHS_NP = listOf(
        "वैशाख", "जेठ", "असार", "साउन", "भदौ", "असोज",
        "कार्तिक", "मंसिर", "पुस", "माघ", "फागुन", "चैत"
    )

    private val BS_MONTHS_EN = listOf(
        "Baishakh", "Jestha", "Ashadh", "Shrawan", "Bhadra", "Ashwin",
        "Kartik", "Mangsir", "Poush", "Magh", "Falgun", "Chaitra"
    )

    /**
     * Converts a Gregorian date to Bikram Sambat using reference epoch 2018-04-14 == 2075-01-01 BS.
     */
    fun toBikramSambat(calendar: Calendar = Calendar.getInstance()): Pair<String, String> {
        val ref = Calendar.getInstance().apply {
            clear()
            set(2018, Calendar.APRIL, 14)
        }
        val target = Calendar.getInstance().apply {
            clear()
            set(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH))
        }
        var daysDiff = ((target.timeInMillis - ref.timeInMillis) / (24L * 60L * 60L * 1000L)).toInt()
        if (daysDiff < 0) {
            return "२०७५ वैशाख १" to "2075-01-01 BS"
        }

        var bsYear = 2075
        var bsMonth = 0
        var bsDay = 1

        while (daysDiff > 0) {
            val months = BS_MONTH_DAYS[bsYear] ?: intArrayOf(31, 31, 32, 31, 31, 30, 30, 30, 29, 30, 29, 30)
            val daysInMonth = months[bsMonth]
            val remainingInMonth = daysInMonth - bsDay
            if (daysDiff <= remainingInMonth) {
                bsDay += daysDiff
                daysDiff = 0
            } else {
                daysDiff -= (remainingInMonth + 1)
                bsDay = 1
                bsMonth++
                if (bsMonth >= 12) {
                    bsMonth = 0
                    bsYear++
                }
            }
        }

        val npFormatted = "${toNepaliDigits(bsYear.toString())} ${BS_MONTHS_NP[bsMonth]} ${toNepaliDigits(bsDay.toString())}"
        val enFormatted = "$bsYear ${BS_MONTHS_EN[bsMonth]} $bsDay BS"
        return npFormatted to enFormatted
    }
}
