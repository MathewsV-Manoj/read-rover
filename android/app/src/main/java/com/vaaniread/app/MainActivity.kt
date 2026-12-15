package com.Read Rover.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.text.style.UnderlineSpan
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import java.util.UUID

class MainActivity : AppCompatActivity() {

    private lateinit var store: LocalStore
    private lateinit var speech: SpeechController
    private lateinit var rootContainer: FrameLayout

    private var selectedLang: Lang = Lang.ENGLISH
    private var currentScreen: String = "HOME"

    // Active session state
    private var activePassage: Passage? = null
    private var lastReading: ReadingScore? = null
    private var lastRetell: RetellScore? = null
    private var lastLiteralOk: Boolean? = null
    private var lastInferenceOk: Boolean? = null

    private var pendingMicAction: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = LocalStore(this)
        speech = SpeechController(this)
        rootContainer = FrameLayout(this)
        setContentView(rootContainer)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                speech.stopListening()
                speech.stopSpeaking()
                if (currentScreen == "HOME" || currentScreen == "CONSENT") {
                    finish()
                } else {
                    showHome()
                }
            }
        })

        if (store.hasConsent) showHome() else showConsent()
    }

    override fun onDestroy() {
        super.onDestroy()
        speech.release()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun sp(base: Float): Float = base * store.fontScale

    private fun ensureMicPermission(onGranted: () -> Unit) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            onGranted()
        } else {
            pendingMicAction = onGranted
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 101)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            pendingMicAction?.invoke()
        } else if (requestCode == 101) {
            Toast.makeText(this, "Microphone permission is needed to listen, or use Demo Mode.", Toast.LENGTH_LONG).show()
        }
        pendingMicAction = null
    }

    private fun createScreenShell(title: String, showBack: Boolean = false): LinearLayout {
        val theme = store.theme
        rootContainer.removeAllViews()
        rootContainer.setBackgroundColor(theme.bg)

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(28))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        if (showBack) {
            header.addView(MaterialButton(this).apply {
                text = "â† Back"
                textSize = sp(13f)
                setOnClickListener {
                    speech.stopListening()
                    speech.stopSpeaking()
                    showHome()
                }
            })
        }
        header.addView(TextView(this).apply {
            text = title
            textSize = sp(22f)
            setTypeface(null, Typeface.BOLD)
            setTextColor(theme.ink)
            setPadding(if (showBack) dp(12) else 0, 0, 0, 0)
        })
        col.addView(header)
        scroll.addView(col)
        rootContainer.addView(scroll)
        return col
    }

    private fun addCard(parent: LinearLayout, builder: (LinearLayout) -> Unit) {
        val theme = store.theme
        val card = MaterialCardView(this).apply {
            radius = dp(16).toFloat()
            cardElevation = dp(2).toFloat()
            setCardBackgroundColor(theme.card)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        }
        val inner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        builder(inner)
        card.addView(inner)
        parent.addView(card)
    }

    private fun label(text: String, size: Float = 15f, bold: Boolean = false, soft: Boolean = false): TextView {
        val theme = store.theme
        return TextView(this).apply {
            this.text = text
            textSize = sp(size)
            setTextColor(if (soft) theme.inkSoft else theme.ink)
            if (bold) setTypeface(null, Typeface.BOLD)
            if (theme.extraSpacing) {
                letterSpacing = 0.05f
                setLineSpacing(dp(6).toFloat(), 1.15f)
            }
        }
    }

    private fun button(text: String, onClick: () -> Unit): MaterialButton =
        MaterialButton(this).apply {
            this.text = text
            textSize = sp(14f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
            setOnClickListener { onClick() }
        }

    // ==================== 1. CONSENT GATE ====================
    private fun showConsent() {
        currentScreen = "CONSENT"
        val col = createScreenShell("Read Rover â€” Privacy First")

        addCard(col) { card ->
            card.addView(label("100% Offline Classroom Reading Check", 18f, bold = true))
            card.addView(label(
                "\nâ€¢ No account, no cloud upload, no internet needed.\n" +
                    "â€¢ Microphone is only requested after guardian/teacher consent.\n" +
                    "â€¢ All student scores stay on this phone and can be wiped anytime in Settings.",
                14f, soft = true
            ))
            val check = CheckBox(this).apply {
                text = "I am a parent, guardian, or teacher and consent to on-device voice checking."
                textSize = sp(14f)
                setTextColor(store.theme.ink)
                setPadding(0, dp(12), 0, dp(8))
            }
            card.addView(check)
            card.addView(button("Continue to Classroom") {
                if (!check.isChecked) {
                    Toast.makeText(this, "Please tick the consent box first.", Toast.LENGTH_SHORT).show()
                } else {
                    store.hasConsent = true
                    showHome()
                }
            })
        }
    }

    // ==================== 2. CLASSROOM HOME ====================
    private fun showHome() {
        currentScreen = "HOME"
        val student = store.activeStudent()
        val points = store.totalPoints(student.id)
        val level = Gamify.levelFor(points)
        val col = createScreenShell("Read Rover")

        // Classroom Roster Card
        addCard(col) { card ->
            card.addView(label("${student.name}  â€¢  Class ${student.grade}", 18f, bold = true))
            card.addView(label("Level $level  â€¢  $points pts (${Gamify.pointsIntoLevel(points)}/100 to next level)", 13f, soft = true))
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(MaterialButton(this).apply {
                text = "Switch / Add Student"
                textSize = sp(12f)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6); topMargin = dp(8) }
                setOnClickListener { openStudentSwitcher() }
            })
            row.addView(MaterialButton(this).apply {
                text = "Progress & CSV"
                textSize = sp(12f)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { topMargin = dp(8) }
                setOnClickListener { showProgress() }
            })
            card.addView(row)
        }

        // Language Filter
        addCard(col) { card ->
            card.addView(label("Language", 15f, bold = true))
            val langRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            Lang.values().forEach { lang ->
                langRow.addView(MaterialButton(this).apply {
                    text = if (lang == selectedLang) "âœ“ ${lang.code.uppercase()}" else lang.code.uppercase()
                    textSize = sp(12f)
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginEnd = dp(4); topMargin = dp(6)
                    }
                    setOnClickListener {
                        selectedLang = lang
                        showHome()
                    }
                })
            }
            card.addView(langRow)
        }

        // Passage List
        val passages = store.allPassages(selectedLang)
        col.addView(label("\nPick a Story (${selectedLang.label})", 16f, bold = true))
        passages.forEach { p ->
            val attempts = store.attemptsForPassage(student.id, p.id)
            val wordCount = ReadingScorer.displayTokens(p.text).size
            addCard(col) { card ->
                card.addView(label("${p.title}${if (p.isCustom) " (Custom)" else ""}", 16f, bold = true))
                card.addView(label("Class ${p.grade}  â€¢  $wordCount words  â€¢  Read $attempts time(s)", 13f, soft = true))
                card.addView(button("Start Reading Check") {
                    activePassage = p
                    lastReading = null
                    lastRetell = null
                    lastLiteralOk = null
                    lastInferenceOk = null
                    showReadingScreen(p)
                })
            }
        }

        // Tools Row
        addCard(col) { card ->
            card.addView(button("+ Add Custom Textbook Passage") { showCustomPassageScreen() })
            card.addView(button("Accessibility Themes & Privacy Settings") { showSettings() })
        }
    }

    private fun openStudentSwitcher() {
        val list = store.students()
        val items = list.map { "${it.name} (Class ${it.grade})" } + "+ Add New Student"
        AlertDialog.Builder(this)
            .setTitle("Classroom Roster")
            .setItems(items.toTypedArray()) { _, which ->
                if (which == list.size) {
                    showAddStudentDialog()
                } else {
                    store.activeStudentId = list[which].id
                    showHome()
                }
            }
            .show()
    }

    private fun showAddStudentDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(4))
        }
        val nameIn = EditText(this).apply { hint = "Nickname (optional)" }
        val gradeIn = EditText(this).apply { hint = "Class (1 to 7)"; setText("4") }
        box.addView(nameIn)
        box.addView(gradeIn)

        AlertDialog.Builder(this)
            .setTitle("Add Student")
            .setView(box)
            .setPositiveButton("Save") { _, _ ->
                val g = gradeIn.text.toString().toIntOrNull()?.coerceIn(1, 7) ?: 3
                store.addStudent(nameIn.text.toString().trim(), g)
                showHome()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ==================== 3. READING SCREEN ====================
    private fun showReadingScreen(passage: Passage) {
        currentScreen = "READING"
        val col = createScreenShell(passage.title, showBack = true)

        val statusTv = label("Tap 'Start Listening' and read aloud. Pauses are okay!", 14f, bold = true)
        val liveTv = label("Heard text will appear here...", 13f, soft = true)
        var isRecording = false

        addCard(col) { card ->
            card.addView(label("Hear Model Reading First (Guided Repeated Reading)", 13f, soft = true))
            val ttsRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            ttsRow.addView(MaterialButton(this).apply {
                text = "ðŸ”Š Slow (0.75Ã—)"
                textSize = sp(12f)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6); topMargin = dp(6) }
                setOnClickListener { speech.speak(passage.text, passage.lang.localeTag, 0.75f) }
            })
            ttsRow.addView(MaterialButton(this).apply {
                text = "ðŸ”Š Normal (1.0Ã—)"
                textSize = sp(12f)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { topMargin = dp(6) }
                setOnClickListener { speech.speak(passage.text, passage.lang.localeTag, 1.0f) }
            })
            card.addView(ttsRow)
        }

        addCard(col) { card ->
            card.addView(label(passage.text, 19f))
        }

        addCard(col) { card ->
            card.addView(statusTv)
            card.addView(liveTv)

            val micBtn = MaterialButton(this).apply {
                text = "ðŸŽ¤ Start Listening (90s cap)"
                textSize = sp(15f)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(10) }
            }

            micBtn.setOnClickListener {
                if (!isRecording) {
                    ensureMicPermission {
                        isRecording = true
                        micBtn.text = "â¹ Finish Reading"
                        speech.startListening(passage.lang.localeTag, 90, object : SpeechController.Listener {
                            override fun onLiveUpdate(stitchedText: String, silenceLabel: String, elapsedSec: Int) {
                                statusTv.text = "$silenceLabel  â€¢  ${elapsedSec}s"
                                liveTv.text = stitchedText.ifBlank { "Listening..." }
                            }

                            override fun onSessionEnded(finalHypotheses: List<String>, wallMs: Long, pauseMs: Long) {
                                isRecording = false
                                lastReading = ReadingScorer.bestPick(passage.text, finalHypotheses, wallMs, pauseMs)
                                showRetellAndQuestions(passage)
                            }

                            override fun onErrorNotice(message: String) {
                                isRecording = false
                                micBtn.text = "ðŸŽ¤ Start Listening (90s cap)"
                                statusTv.text = message
                            }
                        })
                    }
                } else {
                    speech.stopListening()
                }
            }
            card.addView(micBtn)

            // Demo Mode for noisy rooms / live judging
            card.addView(button("âš¡ Demo Mode (Simulate Reading in Noisy Room)") {
                speech.stopListening()
                val tokens = ReadingScorer.displayTokens(passage.text)
                val simulated = tokens.dropLast(2).mapIndexed { i, w -> if (i == 5) "wrongword" else w }.joinToString(" ")
                lastReading = ReadingScorer.score(passage.text, simulated, wallMs = 34_000L, pauseMs = 4_000L)
                showRetellAndQuestions(passage)
            })
        }
    }

    // ==================== 4. RETELL & COMPREHENSION ====================
    private fun showRetellAndQuestions(passage: Passage) {
        currentScreen = "RETELL"
        val col = createScreenShell("Step 2: Tell It Back", showBack = true)
        val storyKey = ContentBank.storyKeyFor(passage.id)
        val qs = ContentBank.questionsFor(passage.id)

        val retellInput = EditText(this).apply {
            hint = "Spoken retell appears here (or type/edit in Demo Mode)..."
            minLines = 3
            setTextColor(store.theme.ink)
            setHintTextColor(store.theme.inkSoft)
        }
        val retellStatus = label("The story is hidden. Ask the child to explain what happened in their own words.", 14f, soft = true)
        var listeningRetell = false

        if (storyKey != null) {
            addCard(col) { card ->
                card.addView(label("1. Spoken Retell (6-element Story Map)", 16f, bold = true))
                card.addView(retellStatus)
                card.addView(retellInput)

                val recBtn = MaterialButton(this).apply {
                    text = "ðŸŽ¤ Record Retell (60s cap)"
                    textSize = sp(14f)
                }
                recBtn.setOnClickListener {
                    if (!listeningRetell) {
                        ensureMicPermission {
                            listeningRetell = true
                            recBtn.text = "â¹ Stop Retell"
                            speech.startListening(passage.lang.localeTag, 60, object : SpeechController.Listener {
                                override fun onLiveUpdate(stitchedText: String, silenceLabel: String, elapsedSec: Int) {
                                    retellStatus.text = "$silenceLabel â€¢ ${elapsedSec}s"
                                    retellInput.setText(stitchedText)
                                }

                                override fun onSessionEnded(finalHypotheses: List<String>, wallMs: Long, pauseMs: Long) {
                                    listeningRetell = false
                                    recBtn.text = "ðŸŽ¤ Record Retell (60s cap)"
                                    val best = finalHypotheses.firstOrNull().orEmpty()
                                    if (best.isNotBlank()) retellInput.setText(best)
                                    retellStatus.text = "Retell captured!"
                                }

                                override fun onErrorNotice(message: String) {
                                    listeningRetell = false
                                    recBtn.text = "ðŸŽ¤ Record Retell (60s cap)"
                                    retellStatus.text = message
                                }
                            })
                        }
                    } else {
                        speech.stopListening()
                    }
                }
                card.addView(recBtn)
            }
        }

        val answerGroups = mutableListOf<Pair<Question, RadioGroup>>()
        if (qs.isNotEmpty()) {
            addCard(col) { card ->
                card.addView(label("2. Two Quick Questions (Literal + Inference)", 16f, bold = true))
                qs.forEach { q ->
                    card.addView(label("\n[${q.kind.name}] ${q.text}", 14f, bold = true))
                    val rg = RadioGroup(this)
                    q.options.forEachIndexed { idx, opt ->
                        rg.addView(RadioButton(this).apply {
                            id = View.generateViewId()
                            tag = idx
                            text = opt
                            textSize = sp(14f)
                            setTextColor(store.theme.ink)
                        })
                    }
                    card.addView(rg)
                    answerGroups.add(q to rg)
                }
            }
        }

        addCard(col) { card ->
            card.addView(button("See Diagnostic Result â†’") {
                speech.stopListening()
                val retellText = retellInput.text.toString().trim()
                lastRetell = if (storyKey != null && retellText.isNotEmpty()) {
                    RetellScorer.score(retellText, storyKey)
                } else null

                lastLiteralOk = null
                lastInferenceOk = null
                answerGroups.forEach { (q, rg) ->
                    val checkedId = rg.checkedRadioButtonId
                    if (checkedId != -1) {
                        val chosenIdx = rg.findViewById<RadioButton>(checkedId).tag as Int
                        val ok = (chosenIdx == q.correctIndex)
                        if (q.kind == QuestionKind.LITERAL) lastLiteralOk = ok else lastInferenceOk = ok
                    }
                }

                finalizeAndShowResult(passage)
            })
        }
    }

    // ==================== 5. RESULT & WORD TRACE ====================
    private fun finalizeAndShowResult(passage: Passage) {
        currentScreen = "RESULT"
        val reading = lastReading ?: return
        val student = store.activeStudent()
        val bestBefore = store.bestWcpm(student.id)

        val diag = DiagnosisEngine.diagnose(student.grade, reading, lastRetell, lastLiteralOk, lastInferenceOk)
        val reward = Gamify.reward(lastRetell?.total, reading.standardWcpm, bestBefore)

        store.saveSession(
            SessionRecord(
                id = UUID.randomUUID().toString(),
                studentId = student.id,
                studentName = student.name,
                passageId = passage.id,
                passageTitle = passage.title,
                grade = student.grade,
                langCode = passage.lang.code,
                standardWcpm = reading.standardWcpm,
                activeWcpm = reading.activeWcpm,
                accuracy = if (reading.unfinished) reading.accuracyOnReached else reading.accuracy,
                retellTotal = lastRetell?.total,
                literalCorrect = lastLiteralOk,
                inferenceCorrect = lastInferenceOk,
                profile = diag.profile.name,
                stars = reward.stars,
                points = reward.points,
                durationSec = reading.durationSec,
                timestamp = System.currentTimeMillis()
            )
        )

        val col = createScreenShell("Result â€” ${student.name}", showBack = true)

        // Score Summary Card
        addCard(col) { card ->
            val ring = AccuracyRingView(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(160), dp(160)).apply { gravity = Gravity.CENTER_HORIZONTAL }
                bind(if (reading.unfinished) reading.accuracyOnReached else reading.accuracy, store.theme.accent, store.theme.ink)
            }
            card.addView(ring)
            card.addView(label("${Gamify.starsText(reward.stars)}  +${reward.points} pts", 20f, bold = true).apply { gravity = Gravity.CENTER_HORIZONTAL })
            card.addView(label(reward.label, 14f, soft = true).apply { gravity = Gravity.CENTER_HORIZONTAL })

            val paceLine = buildString {
                append("Speed: ${reading.standardWcpm} WCPM (target ~${Benchmarks.targetWcpm(student.grade)})")
                if (reading.activeWcpm - reading.standardWcpm >= 5) {
                    append("\nActive pace (excluding ${reading.pauseSec}s pauses): ${reading.activeWcpm} WCPM")
                }
                if (reading.unfinished && reading.stopIndex >= 0) {
                    append("\nStopped at word ${reading.stopIndex + 1} of ${reading.total} (${reading.stopPercent}%) â€” scored on words attempted.")
                }
            }
            card.addView(label("\n$paceLine", 14f))
        }

        // Simple View Diagnosis Card
        addCard(col) { card ->
            card.addView(label("Simple View Diagnosis", 13f, soft = true))
            card.addView(label(diag.profile.headline, 17f, bold = true))
            card.addView(label("\n${diag.detail}", 14f))
            card.addView(label("\nTomorrow's 5-min step: ${diag.nextStep}", 14f, bold = true))
        }

        // Interactive Word-by-Word Trace Card
        addCard(col) { card ->
            card.addView(label("Word-by-Word Trace (Tap any word to hear it)", 16f, bold = true))
            card.addView(label("Green = Correct  â€¢  Amber underline = Misread  â€¢  Red strike = Skipped  â€¢  Grey = Not reached", 12f, soft = true))

            val sb = SpannableStringBuilder()
            reading.words.forEach { w ->
                val start = sb.length
                sb.append(w.expected)
                val end = sb.length
                val color = when (w.status) {
                    WordStatus.CORRECT -> 0xFF15803D.toInt()
                    WordStatus.SUBSTITUTED -> 0xFFD97706.toInt()
                    WordStatus.MISSED -> 0xFFDC2626.toInt()
                    WordStatus.NOT_REACHED -> 0xFF94A3B8.toInt()
                }
                sb.setSpan(ForegroundColorSpan(color), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                if (w.status == WordStatus.SUBSTITUTED) sb.setSpan(UnderlineSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                if (w.status == WordStatus.MISSED) sb.setSpan(StrikethroughSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(object : ClickableSpan() {
                    override fun onClick(widget: View) {
                        speech.speak(w.expected, passage.lang.localeTag, 0.85f)
                        val info = when (w.status) {
                            WordStatus.CORRECT -> "Read correctly!"
                            WordStatus.SUBSTITUTED -> "App heard: '${w.heard ?: "?"}'"
                            WordStatus.MISSED -> "Word was skipped"
                            WordStatus.NOT_REACHED -> "Not reached yet"
                        }
                        Toast.makeText(this@MainActivity, "${w.expected}: $info", Toast.LENGTH_SHORT).show()
                    }
                    override fun updateDrawState(ds: TextPaint) {
                        // Preserve our status colors & cues
                    }
                }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.append(" ")
            }

            card.addView(TextView(this).apply {
                text = sb
                textSize = sp(18f)
                movementMethod = LinkMovementMethod.getInstance()
                setPadding(0, dp(10), 0, dp(6))
            })
        }

        // Story Map Evidence Card
        lastRetell?.let { retell ->
            addCard(col) { card ->
                card.addView(label("Story Map: ${retell.total}/12 (${retell.band.label})", 16f, bold = true))
                retell.elements.forEach { el ->
                    val badge = when {
                        el.score == 2 -> "â—â—"
                        el.score == 1 && el.unsure -> "â—? (possible mishearing)"
                        el.score == 1 -> "â—â—‹"
                        else -> "â—‹â—‹"
                    }
                    val quote = if (el.evidence.isNotBlank()) "\n   \"${el.evidence}\"" else ""
                    card.addView(label("$badge ${el.kind.label}$quote", 13f, soft = el.score == 0))
                }
            }
        }

        // Words to Practise
        val practiceWords = reading.missedOrMisread
        if (practiceWords.isNotEmpty()) {
            addCard(col) { card ->
                card.addView(label("Words to Practise (Longest First)", 16f, bold = true))
                practiceWords.take(8).forEach { w ->
                    card.addView(button("ðŸ”Š ${w.expected}  (${if (w.heard != null) "heard: ${w.heard}" else "skipped"})") {
                        speech.speak(w.expected, passage.lang.localeTag, 0.8f)
                    })
                }
            }
        }

        addCard(col) { card ->
            card.addView(button("Re-read This Story") { showReadingScreen(passage) })
            card.addView(button("Back to Classroom Home") { showHome() })
        }
    }

    // ==================== 6. PROGRESS & CSV EXPORT ====================
    private fun showProgress() {
        currentScreen = "PROGRESS"
        val student = store.activeStudent()
        val col = createScreenShell("Progress â€” ${student.name}", showBack = true)
        val summary = store.weeklySummary(student.id)
        val studentSessions = store.sessions(student.id).sortedBy { it.timestamp }

        addCard(col) { card ->
            card.addView(label("7-Day Parent / Teacher Summary", 16f, bold = true))
            val text = if (summary.readings == 0) {
                "No readings logged in the last 7 days yet."
            } else {
                "Readings: ${summary.readings} (~${summary.minutes} min)\n" +
                    "Average Accuracy: ${summary.avgAccuracy}%  â€¢  Best Speed: ${summary.bestWcpm} WCPM\n" +
                    "7-Day Speed Change: ${if (summary.wcpmChange >= 0) "+" else ""}${summary.wcpmChange} WCPM\n" +
                    "Stars Earned: ${summary.stars}  â€¢  Strong Retells: ${summary.strongRetells}"
            }
            card.addView(label("\n$text", 14f))
        }

        addCard(col) { card ->
            card.addView(label("WCPM Trend (Last 10 Readings)", 15f, bold = true))
            val chart = TrendChartView(this).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(190)).apply { topMargin = dp(8) }
                bind(studentSessions.map { it.standardWcpm }, Benchmarks.targetWcpm(student.grade), store.theme.accent, store.theme.ink)
            }
            card.addView(chart)
        }

        addCard(col) { card ->
            card.addView(label("School Register Export (All Students)", 16f, bold = true))
            card.addView(label("Generates a local CSV file with every student's reading speed, accuracy, retell score, and diagnosis.", 13f, soft = true))
            card.addView(button("ðŸ“¤ Export Class CSV Report") {
                try {
                    val file = store.exportCsvFile(this)
                    val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(share, "Share Class Register CSV"))
                } catch (e: Exception) {
                    Toast.makeText(this, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            })
        }
    }

    // ==================== 7. CUSTOM PASSAGE CREATOR ====================
    private fun showCustomPassageScreen() {
        currentScreen = "CUSTOM"
        val col = createScreenShell("Add Textbook Passage", showBack = true)

        addCard(col) { card ->
            val titleIn = EditText(this).apply { hint = "Story / Textbook Chapter Title"; setTextColor(store.theme.ink) }
            val gradeIn = EditText(this).apply { hint = "Class (1â€“7)"; setText(store.activeStudent().grade.toString()); setTextColor(store.theme.ink) }
            val bodyIn = EditText(this).apply {
                hint = "Paste or type the passage here (${selectedLang.label})..."
                minLines = 5
                setTextColor(store.theme.ink)
            }
            card.addView(titleIn)
            card.addView(gradeIn)
            card.addView(bodyIn)
            card.addView(button("Save Passage & Read Now") {
                val txt = bodyIn.text.toString().trim()
                if (ReadingScorer.displayTokens(txt).size < 5) {
                    Toast.makeText(this, "Please enter at least 5 words.", Toast.LENGTH_SHORT).show()
                } else {
                    val p = store.addCustomPassage(
                        titleIn.text.toString(),
                        gradeIn.text.toString().toIntOrNull() ?: 3,
                        selectedLang,
                        txt
                    )
                    activePassage = p
                    showReadingScreen(p)
                }
            })
        }
    }

    // ==================== 8. ACCESSIBILITY & PRIVACY SETTINGS ====================
    private fun showSettings() {
        currentScreen = "SETTINGS"
        val col = createScreenShell("Accessibility & Privacy", showBack = true)

        addCard(col) { card ->
            card.addView(label("Pick Your Colour Theme", 16f, bold = true))
            ThemePalette.values().forEach { palette ->
                val mark = if (palette == store.theme) "âœ“ " else ""
                card.addView(button("$mark${palette.label}") {
                    store.theme = palette
                    showSettings()
                })
            }
        }

        addCard(col) { card ->
            card.addView(label("Text Size", 16f, bold = true))
            listOf("Normal (1.0Ã—)" to 1.0f, "Big (1.18Ã—)" to 1.18f, "Very Big (1.35Ã—)" to 1.35f).forEach { (lbl, scale) ->
                val mark = if (store.fontScale == scale) "âœ“ " else ""
                card.addView(button("$mark$lbl") {
                    store.fontScale = scale
                    showSettings()
                })
            }
        }

        addCard(col) { card ->
            card.addView(label("Privacy & Data Control", 16f, bold = true))
            card.addView(label("All data stays on-device. Deleting removes all students, custom stories, and reading logs.", 13f, soft = true))
            card.addView(button("ðŸ—‘ Delete Everything") {
                AlertDialog.Builder(this)
                    .setTitle("Delete all data?")
                    .setMessage("This clears all student profiles, custom passages, and reading history.")
                    .setPositiveButton("Delete") { _, _ ->
                        store.deleteAllData()
                        showConsent()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            })
        }
    }
}