package com.vaaniread.app

object Benchmarks {
    // Hasbrouck & Tindal (2017) Spring 50th percentile WCPM targets (screening reference)
    fun targetWcpm(grade: Int): Int = when (grade) {
        1 -> 60
        2 -> 100
        3 -> 112
        4 -> 133
        else -> 146
    }
}

object RetellScorer {

    // Splits sentences across English, Hindi danda, and newlines while keeping exact offsets
    private val sentenceRegex = Regex("[^.!?\\n।]+")

    fun bandFor(total: Int): ComprehensionBand = when {
        total <= 4 -> ComprehensionBand.THIN
        total <= 8 -> ComprehensionBand.DEVELOPING
        else -> ComprehensionBand.STRONG
    }

    fun score(transcript: String, key: StoryKey): RetellScore {
        val wordCount = ReadingScorer.tokenize(transcript).size
        val sentenceMatches = sentenceRegex.findAll(transcript).toList()

        val elements = ElementKind.values().map { kind ->
            val phrases = key.phrases(kind)
            var bestScore = 0
            var bestEvidence = ""
            var unsure = false

            for (match in sentenceMatches) {
                val rawSentence = transcript.substring(match.range).trim()
                if (rawSentence.isBlank()) continue
                val normSentence = ReadingScorer.tokenize(rawSentence)
                val joinedNorm = normSentence.joinToString(" ")

                var exactHits = 0
                var fuzzyHits = 0

                for (phrase in phrases) {
                    val pTokens = ReadingScorer.tokenize(phrase)
                    if (pTokens.isEmpty()) continue
                    val pJoined = pTokens.joinToString(" ")
                    if (joinedNorm.contains(pJoined)) {
                        exactHits += if (pTokens.size > 1) 2 else 1
                    } else if (pTokens.size == 1 && pTokens[0].length >= 5) {
                        val target = pTokens[0]
                        if (normSentence.any { ReadingScorer.charEditDistance(it, target) == 1 }) {
                            fuzzyHits++
                        }
                    }
                }

                val candidateScore = when {
                    exactHits >= 2 -> 2
                    exactHits == 1 -> 1
                    fuzzyHits >= 1 -> 1
                    else -> 0
                }

                if (candidateScore > bestScore) {
                    bestScore = candidateScore
                    unsure = (exactHits == 0 && fuzzyHits > 0)
                    bestEvidence = verbatimSlice(rawSentence)
                }
            }

            ElementScore(kind, bestScore, bestEvidence, unsure)
        }

        val total = elements.sumOf { it.score }
        val inference = elements.first { it.kind == ElementKind.WHY }.score
        return RetellScore(
            elements = elements,
            total = total,
            inferenceScore = inference,
            band = bandFor(total),
            wordCount = wordCount
        )
    }

    private fun verbatimSlice(sentence: String, maxLen: Int = 110): String {
        if (sentence.length <= maxLen) return sentence
        val cut = sentence.lastIndexOf(' ', maxLen)
        return if (cut > 30) sentence.substring(0, cut) else sentence.substring(0, maxLen)
    }
}

object Gamify {
    fun reward(retellTotal: Int?, wcpm: Int, bestBefore: Int): Reward {
        if (retellTotal == null) {
            return Reward(0, 0, false, "Now tell the story back to earn stars")
        }
        val stars = when {
            retellTotal >= 9 -> 3
            retellTotal >= 5 -> 2
            retellTotal >= 1 -> 1
            else -> 0
        }
        val isBest = wcpm > bestBefore && stars > 0
        val points = (stars * 10) + if (isBest) 5 else 0
        val label = when (stars) {
            3 -> "Strong understanding of the story!"
            2 -> "Good retell — try adding the 'why' next time"
            1 -> "Nice start — tell a few more story events"
            else -> "Let's hear the story again and tell it back"
        }
        return Reward(stars, points, isBest, label)
    }

    fun levelFor(points: Int): Int = (points / 100) + 1
    fun pointsIntoLevel(points: Int): Int = points % 100
    fun starsText(stars: Int): String = "\u2605".repeat(stars.coerceIn(0, 3)) + "\u2606".repeat(3 - stars.coerceIn(0, 3))
}

object DiagnosisEngine {
    fun diagnose(
        grade: Int,
        reading: ReadingScore,
        retell: RetellScore?,
        literalCorrect: Boolean?,
        inferenceCorrect: Boolean?
    ): DiagnosisResult {
        val effectiveAcc = if (reading.unfinished) reading.accuracyOnReached else reading.accuracy
        val target = Benchmarks.targetWcpm(grade)

        if (effectiveAcc < 90) {
            return DiagnosisResult(
                DiagnosisProfile.DECODING_GAP,
                "Accuracy was $effectiveAcc% (below the 90% independent threshold).",
                "Tap the highlighted words to hear them, play 'Hear it first', or try one class level lower."
            )
        }

        if (retell != null && retell.wordCount < 8 && literalCorrect == null) {
            return DiagnosisResult(
                DiagnosisProfile.NEED_MORE_DATA,
                "The retell had only ${retell.wordCount} words — too short to judge comprehension.",
                "Ask the child to retell the whole story in their own words (beginning, middle, end)."
            )
        }

        val weakRetell = retell != null && retell.band == ComprehensionBand.THIN
        if (weakRetell || (literalCorrect == false && inferenceCorrect == false)) {
            return DiagnosisResult(
                DiagnosisProfile.COMPREHENSION_GAP,
                "Word decoding is strong ($effectiveAcc%), but story recall was thin.",
                "Pause after every two sentences and ask: 'What just happened here?'"
            )
        }

        if ((literalCorrect == true && inferenceCorrect == false) || (retell != null && retell.total >= 5 && retell.inferenceScore == 0)) {
            return DiagnosisResult(
                DiagnosisProfile.INFERENCE_GAP,
                "Recalls facts accurately, but missed the deeper 'why' behind the events.",
                "Ask 'Why did the character do that?' and 'How do you know?' after reading."
            )
        }

        if (literalCorrect == false && inferenceCorrect == true) {
            return DiagnosisResult(
                DiagnosisProfile.CAREFULNESS_GAP,
                "Grasps the big idea, but rushed past a specific detail in the text.",
                "Have the child point to the exact line in the story that proves their answer."
            )
        }

        if (reading.standardWcpm < (target * 0.75).toInt()) {
            return DiagnosisResult(
                DiagnosisProfile.FLUENCY_SPEED_GAP,
                "Accuracy ($effectiveAcc%) and understanding are solid; only pacing (${reading.standardWcpm} vs ~$target WCPM) needs practice.",
                "Re-read the same story 3–4 times this week after listening to the model voice."
            )
        }

        return DiagnosisResult(
            DiagnosisProfile.ON_TRACK,
            "Decoding ($effectiveAcc%, ${reading.standardWcpm} WCPM) and understanding are balanced for Class $grade.",
            "Ready for the next story or a slightly longer textbook passage."
        )
    }
}