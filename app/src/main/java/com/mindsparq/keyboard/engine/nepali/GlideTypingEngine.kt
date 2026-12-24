package com.mindsparq.keyboard.engine.nepali

import java.util.Locale
import kotlin.math.abs

/**
 * Pure Kotlin glide/swipe word matcher.
 * Evaluates raw dragged key trails against a target vocabulary using:
 *  - start/end key anchor weighting
 *  - ordered subsequence coverage (handles curving over intervening letters)
 *  - deduplicated path similarity (handles repeated letters like "hello" -> "helo")
 *  - Damerau-Levenshtein distance fallback for short/noisy swipes
 */
object GlideTypingEngine {

    fun matchCandidates(
        visitedKeys: List<String>,
        vocabulary: List<String>,
        personalWords: List<String> = emptyList(),
        maxResults: Int = 5
    ): List<String> {
        val rawPath = visitedKeys
            .flatMap { it.lowercase(Locale.US).toList() }
            .filter { it.isLetter() }
            .joinToString("")
        if (rawPath.length < 2) return emptyList()

        val collapsedPath = collapseRuns(rawPath)
        val startChar = rawPath.first()
        val endChar = rawPath.last()

        val pool = LinkedHashSet<String>()
        personalWords.forEach { if (it.length >= 2) pool.add(it) }
        vocabulary.forEach { if (it.length >= 2) pool.add(it) }

        val scored = ArrayList<Pair<String, Float>>()
        for (word in pool) {
            val lower = word.lowercase(Locale.US)
            if (lower.any { it.isWhitespace() }) continue
            val collapsedWord = collapseRuns(lower)
            if (collapsedWord.length < 2) continue

            // Require at least start anchor match or very close end anchor for performance & precision
            val startMatch = lower.first() == startChar
            val endMatch = lower.last() == endChar
            if (!startMatch && !endMatch) continue

            val lengthRatio = minOf(collapsedPath.length, collapsedWord.length).toFloat() /
                maxOf(collapsedPath.length, collapsedWord.length).toFloat()
            if (collapsedWord.length > collapsedPath.length + 2) continue

            val subseqHits = longestOrderedSubsequence(collapsedWord, collapsedPath)
            val subseqScore = subseqHits.toFloat() / collapsedWord.length.toFloat()
            if (subseqScore < 0.65f && !startMatch) continue

            val noisePenalty = (abs(collapsedPath.length - collapsedWord.length) * 0.08f).coerceAtMost(0.45f)
            val editDist = damerauLevenshtein(collapsedWord, collapsedPath, maxDist = 4)
            val editScore = (1f - editDist.toFloat() / maxOf(collapsedWord.length, collapsedPath.length).toFloat())
                .coerceAtLeast(0f)

            val personalBoost = if (personalWords.contains(word)) 0.14f else 0f
            val anchorBoost = (if (startMatch) 0.34f else 0f) + (if (endMatch) 0.34f else 0f)
            val exactBonus = if (lower == rawPath || collapsedWord == collapsedPath) 0.50f else 0f

            val score = anchorBoost +
                (subseqScore * 0.55f) +
                (editScore * 0.30f) +
                (lengthRatio * 0.15f) +
                personalBoost +
                exactBonus -
                noisePenalty

            if (score >= 0.92f || exactBonus > 0f) {
                scored.add(word to score)
            }
        }

        return scored
            .sortedByDescending { it.second }
            .map { it.first }
            .distinct()
            .take(maxResults)
    }

    /**
     * Damerau-Levenshtein distance (supports insertions, deletions, substitutions,
     * and adjacent character transpositions like "teh" -> "the").
     */
    fun damerauLevenshtein(a: String, b: String, maxDist: Int = 2): Int {
        if (a == b) return 0
        val n = a.length
        val m = b.length
        if (abs(n - m) > maxDist) return maxDist + 1
        if (n == 0) return m
        if (m == 0) return n

        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) dp[i][0] = i
        for (j in 0..m) dp[0][j] = j

        for (i in 1..n) {
            var rowMin = Int.MAX_VALUE
            for (j in 1..m) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = minOf(best, dp[i - 2][j - 2] + 1)
                }
                dp[i][j] = best
                if (best < rowMin) rowMin = best
            }
            if (rowMin > maxDist) return maxDist + 1
        }
        return dp[n][m]
    }

    private fun collapseRuns(text: String): String {
        if (text.length <= 1) return text
        val sb = StringBuilder(text.length)
        sb.append(text[0])
        for (i in 1 until text.length) {
            if (text[i] != text[i - 1]) sb.append(text[i])
        }
        return sb.toString()
    }

    private fun longestOrderedSubsequence(target: String, path: String): Int {
        var tIdx = 0
        var pIdx = 0
        while (tIdx < target.length && pIdx < path.length) {
            if (target[tIdx] == path[pIdx]) {
                tIdx++
            }
            pIdx++
        }
        return tIdx
    }
}
