package com.vaaniread.app

enum class Lang(val code: String, val label: String, val localeTag: String) {
    ENGLISH("en", "English", "en-IN"),
    HINDI("hi", "हिन्दी (Hindi)", "hi-IN"),
    MALAYALAM("ml", "മലയാളം (Malayalam)", "ml-IN");

    companion object {
        fun fromCode(code: String): Lang = values().firstOrNull { it.code == code } ?: ENGLISH
    }
}

data class Student(
    val id: String,
    val name: String,
    val grade: Int
)

data class Passage(
    val id: String,
    val title: String,
    val grade: Int,
    val lang: Lang,
    val text: String,
    val isCustom: Boolean = false
)

enum class QuestionKind { LITERAL, INFERENCE }

data class Question(
    val kind: QuestionKind,
    val text: String,
    val options: List<String>,
    val correctIndex: Int
)

enum class ElementKind(val label: String) {
    WHO("Who"),
    WHERE("Where"),
    PROBLEM("Problem"),
    EVENTS("What happened"),
    ENDING("How it ended"),
    WHY("Why / Lesson")
}

data class StoryKey(
    val passageId: String,
    val keywords: Map<ElementKind, List<String>>
) {
    fun phrases(kind: ElementKind): List<String> = keywords[kind].orEmpty()
}

enum class WordStatus { CORRECT, SUBSTITUTED, MISSED, NOT_REACHED }

data class AlignedWord(
    val expected: String,
    val heard: String?,
    val status: WordStatus
)

data class ReadingScore(
    val words: List<AlignedWord>,
    val total: Int,
    val correct: Int,
    val misread: Int,
    val skipped: Int,
    val notReached: Int,
    val accuracy: Int,
    val accuracyOnReached: Int,
    val standardWcpm: Int,
    val activeWcpm: Int,
    val durationSec: Int,
    val pauseSec: Int,
    val stopIndex: Int,
    val stopPercent: Int,
    val unfinished: Boolean,
    val pausedOften: Boolean,
    val shortSample: Boolean,
    val transcript: String
) {
    val missedOrMisread: List<AlignedWord>
        get() = words
            .filter { it.status == WordStatus.SUBSTITUTED || it.status == WordStatus.MISSED }
            .distinctBy { it.expected.lowercase() }
            .sortedByDescending { it.expected.length }
}

data class ElementScore(
    val kind: ElementKind,
    val score: Int,
    val evidence: String,
    val unsure: Boolean
)

enum class ComprehensionBand(val label: String) {
    THIN("Thin"),
    DEVELOPING("Developing"),
    STRONG("Strong")
}

data class RetellScore(
    val elements: List<ElementScore>,
    val total: Int,
    val inferenceScore: Int,
    val band: ComprehensionBand,
    val wordCount: Int
)

enum class DiagnosisProfile(val headline: String) {
    ON_TRACK("Reading and understanding are on track"),
    DECODING_GAP("Words are the main hurdle right now"),
    COMPREHENSION_GAP("Reads smoothly, but meaning is slipping"),
    INFERENCE_GAP("Gets the facts, misses the 'why'"),
    CAREFULNESS_GAP("Reads fast, misses small details"),
    FLUENCY_SPEED_GAP("Accurate and understands — only speed left"),
    NEED_MORE_DATA("Need a longer retell to diagnose reliably")
}

data class DiagnosisResult(
    val profile: DiagnosisProfile,
    val detail: String,
    val nextStep: String
)

data class Reward(
    val stars: Int,
    val points: Int,
    val isPersonalBest: Boolean,
    val label: String
)

data class SessionRecord(
    val id: String,
    val studentId: String,
    val studentName: String,
    val passageId: String,
    val passageTitle: String,
    val grade: Int,
    val langCode: String,
    val standardWcpm: Int,
    val activeWcpm: Int,
    val accuracy: Int,
    val retellTotal: Int?,
    val literalCorrect: Boolean?,
    val inferenceCorrect: Boolean?,
    val profile: String,
    val stars: Int,
    val points: Int,
    val durationSec: Int,
    val timestamp: Long
)

enum class ThemePalette(
    val label: String,
    val bg: Int,
    val card: Int,
    val ink: Int,
    val inkSoft: Int,
    val accent: Int,
    val extraSpacing: Boolean
) {
    SUNNY("Sunny (Default)", 0xFFF8FAFC.toInt(), 0xFFFFFFFF.toInt(), 0xFF0F172A.toInt(), 0xFF475569.toInt(), 0xFF1D4ED8.toInt(), false),
    CALM_CREAM("Calm Cream (Dyslexia-friendly)", 0xFFFAF3E0.toInt(), 0xFFFFFBF0.toInt(), 0xFF1F2937.toInt(), 0xFF4B5563.toInt(), 0xFFB45309.toInt(), true),
    MINT("Mint Soft", 0xFFECFDF5.toInt(), 0xFFFFFFFF.toInt(), 0xFF064E3B.toInt(), 0xFF047857.toInt(), 0xFF059669.toInt(), false),
    NIGHT("Night Mode", 0xFF0F172A.toInt(), 0xFF1E293B.toInt(), 0xFFF8FAFC.toInt(), 0xFFCBD5E1.toInt(), 0xFF38BDF8.toInt(), false),
    HIGH_CONTRAST("High Contrast", 0xFF000000.toInt(), 0xFF111111.toInt(), 0xFFFFFFFF.toInt(), 0xFFFDE047.toInt(), 0xFFFACC15.toInt(), true);

    companion object {
        fun fromName(name: String): ThemePalette = values().firstOrNull { it.name == name } ?: SUNNY
    }
}