package com.vaaniread.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaaniEngineTest {

    @Test
    fun stitcherRemovesOverlappingWordsAcrossRestarts() {
        val stitched = Stitcher.stitch(
            listOf(
                Segment("the cat sat on", 0, 1000),
                Segment("sat on the mat", 1000, 2000),
                Segment("the mat and slept", 2000, 3000)
            )
        )
        assertEquals("the cat sat on the mat and slept", stitched)
    }

    @Test
    fun stitcherHandlesEmptyAndNonOverlappingSegments() {
        assertEquals("", Stitcher.stitch(listOf(Segment("  ", 0, 10))))
        assertEquals("first second third", Stitcher.stitch(listOf(
            Segment("first second", 0, 100), Segment("third", 100, 200)
        )))
    }

    @Test
    fun stitcherMatchesOverlapAfterPunctuationNormalization() {
        val stitched = Stitcher.stitch(listOf(
            Segment("we saw a bird,", 0, 100), Segment("bird! fly away", 100, 200)
        ))
        assertEquals("we saw a bird, fly away", stitched)
    }

    @Test
    fun pauseTrackerMergesShortBlips() {
        val tracker = PauseTracker()
        tracker.onSpeech(0)
        tracker.onSpeech(3000)
        tracker.onSpeech(3300)
        tracker.onSpeech(6000)
        assertEquals(1, tracker.pauses().size)
        assertEquals(6000, tracker.totalPauseMs())
    }

    @Test
    fun pauseTrackerIgnoresSubThresholdGapsAndResetClearsHistory() {
        val tracker = PauseTracker(thresholdMs = 2000, mergeGapMs = 500)
        tracker.onSpeech(0)
        tracker.onSpeech(1999)
        assertTrue(tracker.pauses().isEmpty())
        tracker.onSpeech(3999)
        assertEquals(1, tracker.pauses().size)
        tracker.reset()
        assertTrue(tracker.pauses().isEmpty())
        assertEquals(0, tracker.totalPauseMs())
    }

    @Test
    fun pauseTrackerKeepsSeparatedLongPausesSeparate() {
        val tracker = PauseTracker(thresholdMs = 2000, mergeGapMs = 500)
        tracker.onSpeech(0)
        tracker.onSpeech(2500)
        tracker.onSpeech(3200)
        tracker.onSpeech(5700)
        assertEquals(2, tracker.pauses().size)
        assertEquals(5000, tracker.totalPauseMs())
    }

    @Test
    fun unicodeNormalizationPreservesHindiAndMalayalamMatras() {
        val hi = ReadingScorer.score("चिड़िया ने पानी पिया।", "चिड़िया ने पानी पिया", 10_000)
        assertEquals(100, hi.accuracy)

        val ml = ReadingScorer.score("അമ്മു കടലാസ് തോണി ഉണ്ടാക്കി.", "അമ്മു കടലാസ് തോണി ഉണ്ടാക്കി", 10_000)
        assertEquals(100, ml.accuracy)
    }

    @Test
    fun numberWordsAndFuzzyLongWordsAreToleratedWhileShortWordsStayStrict() {
        val numRes = ReadingScorer.score("two strong bamboo poles", "2 strong bambo poles", 10_000)
        assertEquals(100, numRes.accuracy)

        val shortRes = ReadingScorer.score("the cat sat", "the cot sat", 10_000)
        assertEquals(2, shortRes.correct)
    }

    @Test
    fun unfinishedReadingScoresFairlyOnAttemptedWords() {
        val res = ReadingScorer.score("The cat sat on the mat. The dog ran home.", "The cat sat on the mat", 30_000)
        assertTrue(res.unfinished)
        assertEquals(4, res.notReached)
        assertEquals(100, res.accuracyOnReached)
        assertEquals(5, res.stopIndex)
    }

    @Test
    fun scorerIgnoresInsertedWordsWithoutShiftingTheTrace() {
        val res = ReadingScorer.score("the quick fox", "the very quick fox", 10_000)
        assertEquals(3, res.correct)
        assertEquals(0, res.misread)
        assertEquals(listOf(WordStatus.CORRECT, WordStatus.CORRECT, WordStatus.CORRECT), res.words.map { it.status })
    }

    @Test
    fun scorerDistinguishesInternalMissesFromWordsNotReached() {
        val res = ReadingScorer.score("one two three four five", "one three", 10_000)
        assertEquals(1, res.skipped)
        assertEquals(2, res.notReached)
        assertEquals(66, res.accuracyOnReached)
        assertTrue(res.unfinished)
    }

    @Test
    fun scorerClampsPauseTimeAndSeparatesActiveFromWallClockRate() {
        val res = ReadingScorer.score("one two three four", "one two three four", 10_000, 5_000)
        assertEquals(24, res.standardWcpm)
        assertEquals(48, res.activeWcpm)
        val clamped = ReadingScorer.score("one", "one", 10_000, 20_000)
        assertEquals(9, clamped.pauseSec)
        assertEquals(60, clamped.activeWcpm)
    }

    @Test
    fun scorerHandlesAnEmptyReferenceWithoutDividingByZero() {
        val res = ReadingScorer.score("", "unprompted words", 10_000)
        assertEquals(0, res.total)
        assertEquals(0, res.accuracy)
        assertTrue(res.words.isEmpty())
    }

    @Test
    fun bestPickChoosesHypothesisWithMostCorrectWords() {
        val res = ReadingScorer.bestPick("the small cat", listOf("the cat", "the small cat"), 10_000)
        assertEquals("the small cat", res.transcript)
        assertEquals(3, res.correct)
    }

    @Test
    fun retellEvidenceIsAlwaysVerbatimAndStarsFollowUnderstanding() {
        val key = ContentBank.storyKeyFor("en-4-1")!!
        val transcript = "A farmer found a smooth stone in his dry field and carried it home beside his door. " +
            "At night he heard a humming sound. In the morning the stone vanished and a spring of water bubbled up because his crops needed water."
        val retell = RetellScorer.score(transcript, key)
        assertEquals(ComprehensionBand.STRONG, retell.band)
        for (el in retell.elements.filter { it.evidence.isNotBlank() }) {
            assertTrue(transcript.contains(el.evidence))
        }
        assertEquals(0, Gamify.reward(null, wcpm = 200, bestBefore = 0).stars)
        assertEquals(3, Gamify.reward(retell.total, wcpm = 100, bestBefore = 80).stars)
    }

    @Test
    fun shortRetellDoesNotEarnStoryEvidence() {
        val key = ContentBank.storyKeyFor("en-4-1")!!
        val retell = RetellScorer.score("A person slept.", key)
        assertEquals(3, retell.wordCount)
        assertEquals(0, retell.total)
        assertEquals(ComprehensionBand.THIN, retell.band)
        assertTrue(retell.elements.all { it.evidence.isEmpty() })
    }

    @Test
    fun rewardThresholdsAndPersonalBestAreAppliedIndependently() {
        assertEquals(0, Gamify.reward(0, wcpm = 100, bestBefore = 0).stars)
        assertEquals(1, Gamify.reward(1, wcpm = 100, bestBefore = 0).stars)
        assertEquals(2, Gamify.reward(5, wcpm = 100, bestBefore = 0).stars)
        val noBest = Gamify.reward(9, wcpm = 100, bestBefore = 100)
        assertEquals(30, noBest.points)
        assertFalse(noBest.isPersonalBest)
        assertEquals(2, Gamify.levelFor(100))
        assertEquals(7, Gamify.pointsIntoLevel(107))
    }

    @Test
    fun diagnosisSeparatesDecodingGapFromComprehensionGap() {
        val passage = ContentBank.builtInPassages.first { it.id == "en-4-1" }
        val key = ContentBank.storyKeyFor("en-4-1")!!

        val fastAccurate = ReadingScorer.score(passage.text, passage.text, 30_000)
        val thinRetell = RetellScorer.score("There was a man who walked around and went to sleep in the morning.", key)
        val compDiag = DiagnosisEngine.diagnose(4, fastAccurate, thinRetell, false, false)
        assertEquals(DiagnosisProfile.COMPREHENSION_GAP, compDiag.profile)

        val inaccurate = ReadingScorer.score("The cat sat on the mat", "The dog ran to a rug", 20_000)
        val decDiag = DiagnosisEngine.diagnose(3, inaccurate, thinRetell, true, true)
        assertEquals(DiagnosisProfile.DECODING_GAP, decDiag.profile)
    }

    @Test
    fun diagnosisRequestsMoreDataForVeryShortRetell() {
        val passage = ContentBank.builtInPassages.first { it.id == "en-4-1" }
        val reading = ReadingScorer.score(passage.text, passage.text, 30_000)
        val retell = RetellScorer.score("A person slept.", ContentBank.storyKeyFor("en-4-1")!!)
        val result = DiagnosisEngine.diagnose(4, reading, retell, null, null)
        assertEquals(DiagnosisProfile.NEED_MORE_DATA, result.profile)
    }

    @Test
    fun diagnosisSeparatesInferenceCarefulnessFluencyAndOnTrackBranches() {
        val accurate = ReadingScorer.score("one two three four five six seven eight nine ten", "one two three four five six seven eight nine ten", 5_000)
        assertEquals(DiagnosisProfile.INFERENCE_GAP,
            DiagnosisEngine.diagnose(1, accurate, null, true, false).profile)
        assertEquals(DiagnosisProfile.CAREFULNESS_GAP,
            DiagnosisEngine.diagnose(1, accurate, null, false, true).profile)

        val slow = ReadingScorer.score("one two three four five six seven eight nine ten", "one two three four five six seven eight nine ten", 15_000)
        assertEquals(DiagnosisProfile.FLUENCY_SPEED_GAP,
            DiagnosisEngine.diagnose(1, slow, null, null, null).profile)
        assertEquals(DiagnosisProfile.ON_TRACK,
            DiagnosisEngine.diagnose(1, accurate, null, null, null).profile)
    }
}
