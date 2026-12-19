package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import com.example.data.LanguageMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "SpeechRecManager"

data class SpeechState(
    val isAvailable: Boolean = true,
    val isListening: Boolean = false,
    val partialText: String = "",
    val rmsLevel: Float = 0f
)

class SpeechRecognizerManager(
    private val context: Context,
    private val onFinalResult: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private var currentLanguageMode: LanguageMode = LanguageMode.ENGLISH

    private val _state = MutableStateFlow(
        SpeechState(isAvailable = SpeechRecognizer.isRecognitionAvailable(context))
    )
    val state: StateFlow<SpeechState> = _state.asStateFlow()

    private fun ensureRecognizer(): SpeechRecognizer? {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = _state.value.copy(isAvailable = false)
            return null
        }
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(createListener())
            }
        }
        return recognizer
    }

    fun startListening(languageMode: LanguageMode) {
        currentLanguageMode = languageMode
        val sr = ensureRecognizer()
        if (sr == null) {
            val msg = if (languageMode.isBengaliUi) {
                "এই ডিভাইসে ভয়েস রিকগনিশন সেবা পাওয়া যায়নি। Google অ্যাপ আপডেট করুন বা টাইপ করে লিখুন।"
            } else {
                "Speech recognition service is unavailable on this device. You can type your message in Chat."
            }
            onError(msg)
            return
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            when (languageMode) {
                LanguageMode.BENGALI -> {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "bn-BD")
                }
                LanguageMode.ENGLISH -> {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "en-US")
                }
                LanguageMode.AUTO -> {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                    putExtra(
                        RecognizerIntent.EXTRA_SUPPORTED_LANGUAGES,
                        arrayOf("en-US", "bn-BD", "bn-IN")
                    )
                }
            }
        }

        try {
            _state.value = _state.value.copy(isListening = true, partialText = "", rmsLevel = 0.08f)
            sr.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start listening", e)
            _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
            onError(
                if (languageMode.isBengaliUi) {
                    "মাইক্রোফোন চালু করা যায়নি। অনুগ্রহ করে আবার চেষ্টা করুন।"
                } else {
                    "Could not start microphone listening. Please try again."
                }
            )
        }
    }

    fun stopListening() {
        try {
            recognizer?.stopListening()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping speech recognizer", e)
        }
        _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
    }

    fun cancel() {
        try {
            recognizer?.cancel()
        } catch (e: Exception) {
            Log.w(TAG, "Error cancelling speech recognizer", e)
        }
        _state.value = _state.value.copy(isListening = false, partialText = "", rmsLevel = 0f)
    }

    fun destroy() {
        try {
            recognizer?.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "Error destroying speech recognizer", e)
        }
        recognizer = null
        _state.value = _state.value.copy(isListening = false, partialText = "", rmsLevel = 0f)
    }

    private fun createListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = _state.value.copy(isListening = true, rmsLevel = 0.1f)
        }

        override fun onBeginningOfSpeech() {
            _state.value = _state.value.copy(isListening = true)
        }

        override fun onRmsChanged(rmsdB: Float) {
            // Normalize typical speech dB (-2..12) to 0..1 smoothly
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _state.value = _state.value.copy(rmsLevel = normalized)
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
        }

        override fun onError(error: Int) {
            _state.value = _state.value.copy(isListening = false, rmsLevel = 0f, partialText = "")
            val isBn = currentLanguageMode.isBengaliUi
            // Ignore benign client cancel triggered by user tapping Stop
            if (error == SpeechRecognizer.ERROR_CLIENT) return

            val message = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH ->
                    if (isBn) "কোনো কথা বোঝা যায়নি। অনুগ্রহ করে স্পষ্ট করে আবার বলুন।"
                    else "Didn't catch that. Please tap the mic and speak clearly."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    if (isBn) "কোনো শব্দ শোনা যায়নি। মাইকে ট্যাপ করে আবার চেষ্টা করুন।"
                    else "No speech detected. Tap the mic to try again."
                SpeechRecognizer.ERROR_AUDIO ->
                    if (isBn) "অডিও রেকর্ডিং সমস্যা হয়েছে। আবার চেষ্টা করুন।"
                    else "Audio recording error. Please check your microphone."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    if (isBn) "ভয়েস রিকগনিশনের জন্য ইন্টারনেট সংযোগ প্রয়োজন।"
                    else "Network error during speech recognition. Check your connection."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    if (isBn) "মাইক্রোফোন অনুমতি প্রয়োজন। অনুগ্রহ করে অনুমতি দিন।"
                    else "Microphone permission is required for voice input."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                    if (isBn) "ভয়েস সার্ভিসটি ব্যস্ত আছে। একটু পরে আবার চেষ্টা করুন।"
                    else "Voice recognizer is busy. Please wait a second and try again."
                else ->
                    if (isBn) "ভয়েস ইনপুট ব্যর্থ হয়েছে। আবার চেষ্টা করুন।"
                    else "Voice input encountered an error. Please try again."
            }
            onError(message)
        }

        override fun onResults(results: Bundle?) {
            _state.value = _state.value.copy(isListening = false, rmsLevel = 0f)
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val spokenText = matches?.firstOrNull()?.trim().orEmpty()
            _state.value = _state.value.copy(partialText = "")
            if (spokenText.isNotBlank()) {
                onFinalResult(spokenText)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val partial = matches?.firstOrNull()?.trim().orEmpty()
            if (partial.isNotBlank()) {
                _state.value = _state.value.copy(partialText = partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
