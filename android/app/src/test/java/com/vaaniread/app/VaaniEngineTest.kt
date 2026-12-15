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
}