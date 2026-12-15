package com.vaaniread.app

import kotlin.math.max
import kotlin.math.min

data class Segment(
    val text: String,
    val startMs: Long,
    val endMs: Long
)

object Stitcher {
    fun stitch(segments: List<Segment>): String {
        val out = mutableListOf<String>()
        for (seg in segments) {
            val words = seg.text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) continue
            if (out.isEmpty()) {
                out.addAll(words)
                continue
            }
            val maxOverlap = min(6, min(out.size, words.size))
            var overlap = 0
            for (k in maxOverlap downTo 1) {
                var allMatch = true
                for (i in 0 until k) {
                    val left = ReadingScorer.normalizeToken(out[out.size - k + i])
                    val right = ReadingScorer.normalizeToken(words[i])
                    if (left != right) {
                        allMatch = false
                        break
                    }
                }
                if (allMatch) {
                    overlap = k
                    break
                }
            }
            out.addAll(words.drop(overlap))
        }
        return out.joinToString(" ")
    }
}

class PauseTracker(
    private val thresholdMs: Long = 2000L,
    private val mergeGapMs: Long = 500L
) {
    private val intervals = mutableListOf<LongRange>()
    private var lastSpeechMs: Long? = null

    fun onSpeech(nowMs: Long) {
        val prev = lastSpeechMs
        if (prev != null) {
            val gap = nowMs - prev
            if (gap >= thresholdMs) {
                if (intervals.isNotEmpty() && prev - intervals.last().last <= mergeGapMs) {
                    val mergedStart = intervals.last().first
                    intervals[intervals.lastIndex] = mergedStart..nowMs
                } else {
                    intervals.add(prev..nowMs)
                }
            }
        }
        lastSpeechMs = nowMs
    }

    fun pauses(): List<LongRange> = intervals.toList()
    fun totalPauseMs(): Long = intervals.sumOf { it.last - it.first }
    fun reset() {
        intervals.clear()
        lastSpeechMs = null
    }
}

object ReadingScorer {

    // Preserves Latin, Devanagari, Malayalam letters + combining vowel marks (\p{M}) + digits
    private val stripRegex = Regex("[^\\p{L}\\p{M}\\p{N}]")

    private val numberWords = mapOf(
        "0" to "zero", "1" to "one", "2" to "two", "3" to "three", "4" to "four",
        "5" to "five", "6" to "six", "7" to "seven", "8" to "eight", "9" to "nine",
        "10" to "ten", "11" to "eleven", "12" to "twelve"
    )

    fun normalizeToken(raw: String): String {
        val cleaned = stripRegex.replace(raw.lowercase().trim(), "")
        return numberWords[cleaned] ?: cleaned
    }

    fun displayTokens(text: String): List<String> =
        text.trim().split(Regex("\\s+")).filter { normalizeToken(it).isNotEmpty() }

    fun tokenize(text: String): List<String> =
        displayTokens(text).map { normalizeToken(it) }

    fun charEditDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, prev.size)
        }
        return prev[b.length]
    }

    fun fuzzyMatch(expected: String, heard: String): Boolean {
        if (expected == heard) return true
        val len = expected.length
        val dist = charEditDistance(expected, heard)
        return when {
            len <= 3 -> false
            len == 4 -> dist <= 1
            else -> dist <= 2
        }
    }

    fun score(
        reference: String,
        hypothesis: String,
        wallMs: Long,
        pauseMs: Long = 0L
    ): ReadingScore {
        val refDisplay = displayTokens(reference)
        val hypDisplay = displayTokens(hypothesis)
        val refNorm = refDisplay.map { normalizeToken(it) }
        val hypNorm = hypDisplay.map { normalizeToken(it) }

        val n = refNorm.size
        val m = hypNorm.size
        val safeWallMs = max(1000L, wallMs)
        val safePauseMs = pauseMs.coerceIn(0L, safeWallMs - 1000L)
        val activeMs = max(1000L, safeWallMs - safePauseMs)
        val durationSec = max(1, (safeWallMs / 1000L).toInt())
        val pauseSec = (safePauseMs / 1000L).toInt()

        if (n == 0) {
            return ReadingScore(
                words = emptyList(), total = 0, correct = 0, misread = 0, skipped = 0,
                notReached = 0, accuracy = 0, accuracyOnReached = 0, standardWcpm = 0,
                activeWcpm = 0, durationSec = durationSec, pauseSec = pauseSec,
                stopIndex = -1, stopPercent = 0, unfinished = false,
                pausedOften = false, shortSample = safeWallMs < 30_000L, transcript = hypothesis
            )
        }

        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) dp[i][0] = i
        for (j in 0..m) dp[0][j] = j

        for (i in 1..n) {
            for (j in 1..m) {
                val subCost = if (fuzzyMatch(refNorm[i - 1], hypNorm[j - 1])) 0 else 1
                dp[i][j] = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + subCost
                )
            }
        }

        val aligned = mutableListOf<AlignedWord>()
        var i = n
        var j = m
        while (i > 0 || j > 0) {
            if (i > 0 && j > 0) {
                val match = fuzzyMatch(refNorm[i - 1], hypNorm[j - 1])
                val subCost = if (match) 0 else 1
                if (dp[i][j] == dp[i - 1][j - 1] + subCost) {
                    aligned.add(
                        AlignedWord(
                            expected = refDisplay[i - 1],
                            heard = hypDisplay[j - 1],
                            status = if (match) WordStatus.CORRECT else WordStatus.SUBSTITUTED
                        )
                    )
                    i--
                    j--
                    continue
                }
            }
            if (i > 0 && dp[i][j] == dp[i - 1][j] + 1) {
                aligned.add(AlignedWord(expected = refDisplay[i - 1], heard = null, status = WordStatus.MISSED))
                i--
            } else {
                // Insertion in hypothesis; ignore for reference trace
                j--
            }
        }
        aligned.reverse()

        // Mark trailing unattempted words as NOT_REACHED
        val lastAttempted = aligned.indexOfLast {
            it.status == WordStatus.CORRECT || it.status == WordStatus.SUBSTITUTED
        }
        val finalWords = aligned.mapIndexed { idx, w ->
            if (idx > lastAttempted && w.status == WordStatus.MISSED) {
                w.copy(status = WordStatus.NOT_REACHED)
            } else {
                w
            }
        }

        val correct = finalWords.count { it.status == WordStatus.CORRECT }
        val misread = finalWords.count { it.status == WordStatus.SUBSTITUTED }
        val skipped = finalWords.count { it.status == WordStatus.MISSED }
        val notReached = finalWords.count { it.status == WordStatus.NOT_REACHED }
        val reached = n - notReached

        val accuracy = (correct * 100) / n
        val accuracyOnReached = if (reached > 0) (correct * 100) / reached else 0
        val stopPercent = if (lastAttempted >= 0) ((lastAttempted + 1) * 100) / n else 0
        val standardWcpm = ((correct * 60_000L) / safeWallMs).toInt()
        val activeWcpm = ((correct * 60_000L) / activeMs).toInt()

        return ReadingScore(
            words = finalWords,
            total = n,
            correct = correct,
            misread = misread,
            skipped = skipped,
            notReached = notReached,
            accuracy = accuracy,
            accuracyOnReached = accuracyOnReached,
            standardWcpm = standardWcpm,
            activeWcpm = activeWcpm,
            durationSec = durationSec,
            pauseSec = pauseSec,
            stopIndex = lastAttempted,
            stopPercent = stopPercent,
            unfinished = notReached > 0,
            pausedOften = safePauseMs >= (safeWallMs * 0.30).toLong(),
            shortSample = safeWallMs < 30_000L,
            transcript = hypothesis.trim()
        )
    }

    fun bestPick(
        reference: String,
        hypotheses: List<String>,
        wallMs: Long,
        pauseMs: Long = 0L
    ): ReadingScore {
        if (hypotheses.isEmpty()) return score(reference, "", wallMs, pauseMs)
        return hypotheses
            .map { score(reference, it, wallMs, pauseMs) }
            .maxWithOrNull(compareBy<ReadingScore> { it.correct }.thenBy { it.accuracyOnReached })
            ?: score(reference, "", wallMs, pauseMs)
    }
}