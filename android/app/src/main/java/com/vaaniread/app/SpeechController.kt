package com.vaaniread.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

class SpeechController(private val context: Context) {

    interface Listener {
        fun onLiveUpdate(stitchedText: String, silenceLabel: String, elapsedSec: Int)
        fun onSessionEnded(finalHypotheses: List<String>, wallMs: Long, pauseMs: Long)
        fun onErrorNotice(message: String)
    }

    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private var active = false
    private var currentLocaleTag = "en-IN"
    private var maxCapMs = 90_000L
    private var listener: Listener? = null

    private val segments = mutableListOf<Segment>()
    private val lastAlternatives = mutableListOf<String>()
    private var latestPartial = ""
    private val pauseTracker = PauseTracker()

    private var firstSpeechMs: Long? = null
    private var lastActivityMs: Long = 0L
    private var segmentStartMs: Long = 0L

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
        }
    }

    fun speak(text: String, localeTag: String, rate: Float = 1.0f) {
        if (!ttsReady) return
        tts?.language = Locale.forLanguageTag(localeTag)
        tts?.setSpeechRate(rate)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vr_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    fun startListening(localeTag: String, capSeconds: Int, callback: Listener) {
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            callback.onErrorNotice("Speech recognition service not available on this phone. Use Demo Mode below.")
            return
        }
        active = true
        currentLocaleTag = localeTag
        maxCapMs = capSeconds * 1000L
        listener = callback
        segments.clear()
        lastAlternatives.clear()
        latestPartial = ""
        pauseTracker.reset()
        firstSpeechMs = null
        lastActivityMs = System.currentTimeMillis()

        launchRecognizerSegment()
        handler.removeCallbacks(ticker)
        handler.postDelayed(ticker, 500L)
    }

    fun stopListening() {
        if (!active) return
        active = false
        handler.removeCallbacks(ticker)
        if (latestPartial.isNotBlank()) {
            val now = System.currentTimeMillis()
            segments.add(Segment(latestPartial, segmentStartMs, now))
            latestPartial = ""
        }
        destroyRecognizer()
        val now = System.currentTimeMillis()
        val start = firstSpeechMs ?: lastActivityMs
        val wallMs = (now - start).coerceAtLeast(1000L)
        val primary = Stitcher.stitch(segments)
        val candidates = mutableListOf<String>()
        if (primary.isNotBlank()) candidates.add(primary)
        // Build alternate stitched candidates using last segment alternatives
        if (lastAlternatives.size > 1 && segments.isNotEmpty()) {
            val prefix = segments.dropLast(1)
            for (alt in lastAlternatives.drop(1)) {
                val stitchedAlt = Stitcher.stitch(prefix + Segment(alt, segmentStartMs, now))
                if (stitchedAlt.isNotBlank()) candidates.add(stitchedAlt)
            }
        }
        listener?.onSessionEnded(candidates.distinct(), wallMs, pauseTracker.totalPauseMs())
    }

    private fun launchRecognizerSegment() {
        if (!active) return
        destroyRecognizer()
        segmentStartMs = System.currentTimeMillis()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {
                    val now = System.currentTimeMillis()
                    if (firstSpeechMs == null) firstSpeechMs = now
                    lastActivityMs = now
                    pauseTracker.onSpeech(now)
                }

                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) {
                        val now = System.currentTimeMillis()
                        if (firstSpeechMs == null) firstSpeechMs = now
                        lastActivityMs = now
                        pauseTracker.onSpeech(now)
                        if (text.length >= latestPartial.length) {
                            latestPartial = text
                        }
                        emitLive()
                    }
                }

                override fun onResults(results: Bundle?) {
                    val now = System.currentTimeMillis()
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                    val best = matches.firstOrNull().orEmpty().ifBlank { latestPartial }
                    if (best.isNotBlank()) {
                        if (firstSpeechMs == null) firstSpeechMs = now
                        lastActivityMs = now
                        pauseTracker.onSpeech(now)
                        segments.add(Segment(best, segmentStartMs, now))
                        lastAlternatives.clear()
                        lastAlternatives.addAll(matches.take(5))
                    }
                    latestPartial = ""
                    emitLive()
                    if (active) {
                        handler.postDelayed({ launchRecognizerSegment() }, 180L)
                    }
                }

                override fun onError(error: Int) {
                    if (!active) return
                    val now = System.currentTimeMillis()
                    if (latestPartial.isNotBlank()) {
                        segments.add(Segment(latestPartial, segmentStartMs, now))
                        latestPartial = ""
                    }
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                            handler.postDelayed({ launchRecognizerSegment() }, 250L)
                        }
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> {
                            listener?.onErrorNotice("Offline pack for $currentLocaleTag not downloaded. Check Phone Settings -> Speech -> Offline recognition.")
                            stopListening()
                        }
                        else -> {
                            handler.postDelayed({ launchRecognizerSegment() }, 400L)
                        }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLocaleTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 5000L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 5000L)
            }
            startListening(intent)
        }
    }

    private val ticker = object : Runnable {
        override fun run() {
            if (!active) return
            val now = System.currentTimeMillis()
            val silenceMs = now - lastActivityMs
            val spokenMs = firstSpeechMs?.let { now - it } ?: 0L

            if (silenceMs >= 20_000L || (firstSpeechMs != null && spokenMs >= maxCapMs)) {
                stopListening()
                return
            }
            emitLive()
            handler.postDelayed(this, 500L)
        }
    }

    private fun emitLive() {
        val now = System.currentTimeMillis()
        val silenceSec = (now - lastActivityMs) / 1000L
        val label = when {
            silenceSec >= 10 -> "Still listening..."
            silenceSec >= 5 -> "Waiting for you..."
            else -> "Listening"
        }
        val elapsedSec = firstSpeechMs?.let { ((now - it) / 1000L).toInt() } ?: 0
        val preview = Stitcher.stitch(
            if (latestPartial.isNotBlank()) segments + Segment(latestPartial, segmentStartMs, now) else segments
        )
        listener?.onLiveUpdate(preview, label, elapsedSec)
    }

    private fun destroyRecognizer() {
        try {
            recognizer?.stopListening()
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }

    fun release() {
        active = false
        handler.removeCallbacks(ticker)
        destroyRecognizer()
        tts?.shutdown()
        tts = null
    }
}