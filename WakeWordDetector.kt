package com.blurr.voice.api

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.util.Locale

/**
 * No-subscription wake phrase listener. It prefers Android's on-device recognizer
 * when the device exposes one, and otherwise uses the recognizer selected by Android.
 * Android may still require network access when no offline recognition pack is installed.
 */
class WakeWordDetector(
    context: Context,
    private val onWakeWordDetected: () -> Unit
) {
    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var isRunning = false
    private var restartPending = false
    private var consecutiveErrors = 0
    private var lastTriggerAt = 0L

    companion object {
        private const val TAG = "WakeWordDetector"
        private const val MIN_TRIGGER_INTERVAL_MS = 3_000L
        private const val BASE_RESTART_DELAY_MS = 700L
        private const val MAX_RESTART_DELAY_MS = 8_000L
    }

    fun start() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post { start() }
            return
        }
        if (isRunning) return
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            Log.e(TAG, "Android speech recognition is unavailable on this device")
            return
        }
        isRunning = true
        consecutiveErrors = 0
        startRecognition()
    }

    fun stop() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post { stop() }
            return
        }
        isRunning = false
        restartPending = false
        handler.removeCallbacksAndMessages(null)
        destroyRecognizer()
        Log.i(TAG, "Wake phrase listener stopped")
    }

    private fun startRecognition() {
        if (!isRunning || restartPending) return
        try {
            destroyRecognizer()
            recognizer = createRecognizer()
            val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-IN")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            }
            recognizer?.startListening(request)
            Log.d(TAG, "Listening for Jarvis / Hey Jarvis")
        } catch (e: Exception) {
            Log.e(TAG, "Unable to start speech recognition", e)
            scheduleRestart()
        }
    }

    private fun createRecognizer(): SpeechRecognizer {
        val onDeviceAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(appContext)
        val created = if (onDeviceAvailable) {
            Log.i(TAG, "Using Android on-device speech recognition")
            SpeechRecognizer.createOnDeviceSpeechRecognizer(appContext)
        } else {
            Log.w(TAG, "On-device recognition unavailable; using Android's configured recognizer")
            SpeechRecognizer.createSpeechRecognizer(appContext)
        }
        created.setRecognitionListener(listener)
        return created
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: android.os.Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit
        override fun onPartialResults(partialResults: android.os.Bundle?) = Unit
        override fun onEvent(eventType: Int, params: android.os.Bundle?) = Unit

        override fun onResults(results: android.os.Bundle?) {
            if (!isRunning) return
            consecutiveErrors = 0
            val phrases = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val matched = phrases.any(::containsJarvisWakePhrase)
            Log.d(TAG, "Recognition completed; wake phrase matched=$matched")
            if (matched) {
                val now = android.os.SystemClock.elapsedRealtime()
                if (now - lastTriggerAt >= MIN_TRIGGER_INTERVAL_MS) {
                    lastTriggerAt = now
                    onWakeWordDetected()
                }
            }
            scheduleRestart(BASE_RESTART_DELAY_MS)
        }

        override fun onError(error: Int) {
            if (!isRunning) return
            Log.w(TAG, "Speech recognition error=$error")
            consecutiveErrors = (consecutiveErrors + 1).coerceAtMost(4)
            scheduleRestart()
        }
    }

    private fun containsJarvisWakePhrase(text: String): Boolean {
        // Normalize punctuation/case. Both "Jarvis" and "Hey Jarvis" contain the
        // same standalone wake token; words such as "Jarvis's" are not required.
        val normalized = text.lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()
        return Regex("(?:^|\\s)jarvis(?:$|\\s)").containsMatchIn(normalized)
    }

    private fun scheduleRestart(delayOverride: Long? = null) {
        if (!isRunning || restartPending) return
        restartPending = true
        val backoff = (BASE_RESTART_DELAY_MS * (1L shl consecutiveErrors)).coerceAtMost(MAX_RESTART_DELAY_MS)
        val delay = delayOverride ?: backoff
        handler.postDelayed({
            restartPending = false
            if (isRunning) startRecognition()
        }, delay)
    }

    private fun destroyRecognizer() {
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "Error while releasing speech recognizer", e)
        } finally {
            recognizer = null
        }
    }
}
