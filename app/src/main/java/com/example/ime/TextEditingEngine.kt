package com.example.ime

import com.example.engine.nepali.NepaliUnicodeUtils

/**
 * Pure Unicode-safe editing engine powering grapheme deletion, progressive acceleration
 * on long-press, whole-word deletion, sentence deletion, and cursor boundary lookup.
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
     * Computes the UTF-16 length to delete for a whole-word deletion before the cursor.
     * Consumes trailing horizontal spaces first, then deletes the full preceding word
     * (preserving Devanagari matras, halants, and Unicode clusters cleanly).
     */
    fun lastWordDeleteLength(textBeforeCursor: CharSequence): Int {
        if (textBeforeCursor.isEmpty()) return 0
        val str = textBeforeCursor.toString()
        var idx = str.length

        // 1. If cursor sits on a newline, delete just that newline
        if (str[idx - 1] == '\n') return 1

        // 2. Skip trailing spaces/tabs before the word
        while (idx > 0 && (str[idx - 1] == ' ' || str[idx - 1] == '\t')) {
            idx--
        }
        if (idx == 0) return str.length

        // 3. If immediately preceded by punctuation/symbol (non-word character), delete one cluster
        val lastCodePoint = Character.codePointBefore(str, idx)
        if (!isWordCodePoint(lastCodePoint)) {
            val sub = str.substring(0, idx)
            val clusterLen = NepaliUnicodeUtils.lastGraphemeClusterLength(sub).coerceAtLeast(1)
            return str.length - (idx - clusterLen)
        }

        // 4. Consume full word code points backward (letters, combining marks, digits, apostrophes inside words)
        while (idx > 0) {
            val cp = Character.codePointBefore(str, idx)
            if (!isWordCodePoint(cp)) break
            idx -= Character.charCount(cp)
        }

        return (str.length - idx).coerceAtLeast(1)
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

        // Step over a trailing sentence terminator if the cursor is right after it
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
