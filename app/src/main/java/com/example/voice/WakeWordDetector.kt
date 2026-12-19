package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.example.data.LanguageMode
import com.example.ui.theme.containsBengali
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "WakeWordDetector"
private const val RESTART_DELAY_MS = 450L
private const val ERROR_RESTART_DELAY_MS = 1_200L

data class WakeWordState(
    val isOnDeviceEngineAvailable: Boolean = false,
    val isArmed: Boolean = false,
    val lastError: String? = null
)

/**
 * Offline wake word detector powered by Android's built-in on-device SpeechRecognizer
 * (API 31+ `createOnDeviceSpeechRecognizer`, with `EXTRA_PREFER_OFFLINE` fallback on older APIs).
 * No external API keys or cloud wake-word services are required.
 */
class WakeWordDetector(
    private val context: Context,
    private val onWakeDetected: (trailingCommand: String?) -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var shouldRun = false
    private var isRestartScheduled = false
    private var currentPhrase = "Hey Jarvis"
    private var currentLanguageMode = LanguageMode.ENGLISH

    private val onDeviceSupported: Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
    } else {
        SpeechRecognizer.isRecognitionAvailable(context)
    }

    private val _state = MutableStateFlow(
        WakeWordState(isOnDeviceEngineAvailable = onDeviceSupported)
    )
    val state: StateFlow<WakeWordState> = _state.asStateFlow()

    private val restartRunnable = Runnable {
        isRestartScheduled = false
        if (shouldRun) {
            startCycle()
        }
    }

    fun start(wakePhrase: String, languageMode: LanguageMode) {
        currentPhrase = wakePhrase.trim().ifBlank { "Hey Jarvis" }
        currentLanguageMode = languageMode

        if (!SpeechRecognizer.isRecognitionAvailable(context) && !onDeviceSupported) {
            _state.value = _state.value.copy(
                isArmed = false,
                lastError = if (languageMode.isBengaliUi) {
                    "এই ডিভাইসে অফলাইন স্পিচ ইঞ্জিন পাওয়া যায়নি।"
                } else {
                    "On-device speech engine is unavailable on this device."
                }
            )
            return
        }

        if (shouldRun && _state.value.isArmed) return
        shouldRun = true
        _state.value = _state.value.copy(isArmed = true, lastError = null)
        handler.post { startCycle() }
    }

    fun updateConfig(wakePhrase: String, languageMode: LanguageMode) {
        currentPhrase = wakePhrase.trim().ifBlank { "Hey Jarvis" }
        currentLanguageMode = languageMode
    }

    fun stop() {
        shouldRun = false
        handler.removeCallbacks(restartRunnable)
        isRestartScheduled = false
        _state.value = _state.value.copy(isArmed = false)
        handler.post { destroyRecognizer() }
    }

    fun destroy() {
        stop()
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (recognizer != null) return recognizer
        return try {
            val sr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && onDeviceSupported) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else if (SpeechRecognizer.isRecognitionAvailable(context)) {
                SpeechRecognizer.createSpeechRecognizer(context)
            } else {
                null
            }
            sr?.setRecognitionListener(createListener())
            recognizer = sr
            sr
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize wake word recognizer", e)
            null
        }
    }

    private fun destroyRecognizer() {
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "Error destroying wake word recognizer", e)
        }
        recognizer = null
    }

    private fun startCycle() {
        if (!shouldRun) return
        val sr = ensureRecognizer()
        if (sr == null) {
            shouldRun = false
            _state.value = _state.value.copy(
                isArmed = false,
                lastError = "Unable to start on-device wake word engine."
            )
            return
        }

        val locale = if (containsBengali(currentPhrase) || currentLanguageMode == LanguageMode.BENGALI) {
            "bn-BD"
        } else {
            "en-US"
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
        }

        try {
            sr.startListening(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Wake word startListening error; retrying", e)
            scheduleRestart(ERROR_RESTART_DELAY_MS)
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        if (!shouldRun || isRestartScheduled) return
        isRestartScheduled = true
        handler.postDelayed(restartRunnable, delayMs)
    }

    private fun playActivationChime() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 60)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 160)
            handler.postDelayed({ runCatching { tone.release() } }, 280L)
        }
    }

    private fun checkMatches(candidates: List<String>) {
        if (!shouldRun) return
        for (candidate in candidates) {
            val match = extractTrailingCommand(candidate, currentPhrase)
            if (match != null) {
                Log.d(TAG, "Wake phrase '$currentPhrase' detected in '$candidate' (trailing='$match')")
                shouldRun = false
                _state.value = _state.value.copy(isArmed = false, lastError = null)
                destroyRecognizer()
                playActivationChime()
                onWakeDetected(match.ifBlank { null })
                return
            }
        }
    }

    private fun createListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            if (!shouldRun) return
            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    shouldRun = false
                    _state.value = _state.value.copy(
                        isArmed = false,
                        lastError = "Microphone permission is required for wake word detection."
                    )
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    destroyRecognizer()
                    scheduleRestart(ERROR_RESTART_DELAY_MS)
                }
                else -> {
                    // Normal silent timeout / no-match in passive wake mode — silently re-arm
                    scheduleRestart(
                        if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                            RESTART_DELAY_MS
                        } else {
                            ERROR_RESTART_DELAY_MS
                        }
                    )
                }
            }
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            if (matches.isNotEmpty()) {
                checkMatches(matches)
            }
            if (shouldRun) {
                scheduleRestart(RESTART_DELAY_MS)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            if (matches.isNotEmpty()) {
                checkMatches(matches)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    companion object {
        private val PUNCTUATION_REGEX = Regex("[^\\p{L}\\p{M}\\p{N}\\s]")
        private val WHITESPACE_REGEX = Regex("\\s+")

        /**
         * Returns the trailing command (possibly empty string `""` if only the wake phrase was said)
         * when [spoken] matches [wakePhrase], or `null` if no match occurred.
         */
        fun extractTrailingCommand(spoken: String, wakePhrase: String): String? {
            val normalizedSpoken = spoken.lowercase(Locale.ROOT)
                .replace(PUNCTUATION_REGEX, " ")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
            val normalizedWake = wakePhrase.lowercase(Locale.ROOT)
                .replace(PUNCTUATION_REGEX, " ")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
            if (normalizedSpoken.isEmpty() || normalizedWake.isEmpty()) return null

            val aliases = buildSet {
                add(normalizedWake)
                if (normalizedWake.contains("jarvis")) {
                    add("hey jarvis")
                    add("hi jarvis")
                    add("ok jarvis")
                    add("okay jarvis")
                    add("hey jarves")
                    add("hey service")
                    add("jarvis")
                }
                if (normalizedWake.contains("জার্ভিস")) {
                    add("হে জার্ভিস")
                    add("ওকে জার্ভিস")
                    add("জার্ভিস")
                }
            }

            for (alias in aliases) {
                val idx = normalizedSpoken.indexOf(alias)
                if (idx >= 0) {
                    return normalizedSpoken.substring(idx + alias.length).trim()
                }
            }
            return null
        }
    }
}
