package com.mindsparq.keyboard.ime

import com.mindsparq.keyboard.engine.nepali.NepaliUnicodeUtils

/**
 * Pure Unicode-safe editing engine powering grapheme deletion, forward deletion,
 * progressive acceleration on long-press, whole-word/sentence deletion, and
 * word/line cursor navigation boundaries.
 */
object TextEditingEngine {

    private val SENTENCE_TERMINATORS = charArrayOf('.', '।', '!', '?', '\n')

    /**
     * Computes progressive repeat interval (ms) while Backspace is held down.
     * Starts at [baseIntervalMs] and smoothly accelerates for rapid cleanup without
     * sacrificing control on short holds.
     */
    fun repeatDelayMs(baseIntervalMs: Int, repeatCount: Int): Long {
        val base = baseIntervalMs.coerceIn(30, 110).toFloat()
        val factor = when {
            repeatCount < 5 -> 1.0f
            repeatCount < 14 -> 0.68f
            repeatCount < 28 -> 0.48f
            else -> 0.36f
        }
        return (base * factor).toLong().coerceIn(18L, 110L)
    }

    /**
     * Computes UTF-16 character length of a single trailing grapheme cluster.
     */
    fun singleGraphemeDeleteLength(textBeforeCursor: CharSequence): Int {
        return NepaliUnicodeUtils.lastGraphemeClusterLength(textBeforeCursor)
    }

    /**
     * Computes UTF-16 character length of a single leading grapheme cluster after cursor.
     */
    fun singleForwardGraphemeDeleteLength(textAfterCursor: CharSequence): Int {
        if (textAfterCursor.isEmpty()) return 0
        val str = textAfterCursor.toString()
        var idx = 0
        val firstCp = Character.codePointAt(str, idx)
        idx += Character.charCount(firstCp)
        // Consume combining marks, halant-joined conjunct consonants, and ZWJ sequences
        while (idx < str.length) {
            val cp = Character.codePointAt(str, idx)
            val prevCp = Character.codePointBefore(str, idx)
            val type = Character.getType(cp)
            val isCombining = type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()
            val isJoiner = cp == 0x200D || cp == 0x200C || prevCp == 0x200D
            val isDevanagariHalantPair = prevCp == 0x094D && (cp in 0x0915..0x0939 || cp in 0x0958..0x095F)
            if (isCombining || isJoiner || isDevanagariHalantPair) {
                idx += Character.charCount(cp)
            } else {
                break
            }
        }
        return idx.coerceAtLeast(1)
    }

    /**
     * Computes the UTF-16 length to delete for a whole-word deletion before the cursor.
     * Consumes trailing horizontal spaces first, then deletes the full preceding word
     * (preserving Devanagari matras, halants, and Unicode clusters cleanly).
     */
    fun lastWordDeleteLength(textBeforeCursor: CharSequence): Int {
        if (textBeforeCursor.isEmpty()) return 0
        val str = textBeforeCursor.toString()
        var idx = str.length

        if (str[idx - 1] == '\n') return 1

        while (idx > 0 && (str[idx - 1] == ' ' || str[idx - 1] == '\t')) {
            idx--
        }
        if (idx == 0) return str.length

        val lastCodePoint = Character.codePointBefore(str, idx)
        if (!isWordCodePoint(lastCodePoint)) {
            val sub = str.substring(0, idx)
            val clusterLen = NepaliUnicodeUtils.lastGraphemeClusterLength(sub).coerceAtLeast(1)
            return str.length - (idx - clusterLen)
        }

        while (idx > 0) {
            val cp = Character.codePointBefore(str, idx)
            if (!isWordCodePoint(cp)) break
            idx -= Character.charCount(cp)
        }

        return (str.length - idx).coerceAtLeast(1)
    }

    /**
     * Computes negative UTF-16 delta to jump the cursor to the start of the previous word.
     */
    fun previousWordBoundaryOffset(textBeforeCursor: CharSequence): Int {
        return -lastWordDeleteLength(textBeforeCursor)
    }

    /**
     * Computes positive UTF-16 delta to jump the cursor to the end of the next word.
     */
    fun nextWordBoundaryOffset(textAfterCursor: CharSequence): Int {
        if (textAfterCursor.isEmpty()) return 0
        val str = textAfterCursor.toString()
        var idx = 0

        if (str[idx] == '\n') return 1

        while (idx < str.length && (str[idx] == ' ' || str[idx] == '\t')) {
            idx++
        }
        if (idx == str.length) return str.length

        val firstCp = Character.codePointAt(str, idx)
        if (!isWordCodePoint(firstCp)) {
            return (idx + singleForwardGraphemeDeleteLength(str.substring(idx))).coerceAtLeast(1)
        }

        while (idx < str.length) {
            val cp = Character.codePointAt(str, idx)
            if (!isWordCodePoint(cp)) break
            idx += Character.charCount(cp)
        }
        return idx.coerceAtLeast(1)
    }

    /**
     * Computes negative delta to move cursor to the start of the current line.
     */
    fun lineStartOffset(textBeforeCursor: CharSequence): Int {
        if (textBeforeCursor.isEmpty()) return 0
        val str = textBeforeCursor.toString()
        val lastNewline = str.lastIndexOf('\n')
        return if (lastNewline == -1) -str.length else -(str.length - lastNewline - 1)
    }

    /**
     * Computes positive delta to move cursor to the end of the current line.
     */
    fun lineEndOffset(textAfterCursor: CharSequence): Int {
        if (textAfterCursor.isEmpty()) return 0
        val str = textAfterCursor.toString()
        val nextNewline = str.indexOf('\n')
        return if (nextNewline == -1) str.length else nextNewline
    }

    /**
     * Computes the UTF-16 length to delete for removing the current sentence before the cursor.
     */
    fun lastSentenceDeleteLength(textBeforeCursor: CharSequence): Int {
        if (textBeforeCursor.isEmpty()) return 0
        val str = textBeforeCursor.toString()
        var idx = str.length

        while (idx > 0 && (str[idx - 1] == ' ' || str[idx - 1] == '\t')) {
            idx--
        }
        if (idx == 0) return str.length

        if (str[idx - 1] in SENTENCE_TERMINATORS) {
            idx--
            while (idx > 0 && (str[idx - 1] == ' ' || str[idx - 1] == '\t')) {
                idx--
            }
        }

        while (idx > 0 && str[idx - 1] !in SENTENCE_TERMINATORS) {
            idx--
        }

        return (str.length - idx).coerceAtLeast(1)
    }

    private fun isWordCodePoint(cp: Int): Boolean {
        val type = Character.getType(cp)
        return Character.isLetterOrDigit(cp) ||
            type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.COMBINING_SPACING_MARK.toInt() ||
            type == Character.ENCLOSING_MARK.toInt() ||
            cp == '_'.code
    }
}
