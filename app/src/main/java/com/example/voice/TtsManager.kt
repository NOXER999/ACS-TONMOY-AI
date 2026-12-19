package com.example.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.LanguageMode
import com.example.ui.theme.containsBengali
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "TtsManager"

data class TtsState(
    val isReady: Boolean = false,
    val isSpeaking: Boolean = false,
    val speakingMessageId: String? = null,
    val bengaliSupported: Boolean = false
)

class TtsManager(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private val _state = MutableStateFlow(TtsState())
    val state: StateFlow<TtsState> = _state.asStateFlow()

    private val markdownCleanupRegex = Regex("[*_`#~>]+")
    private val multiWhitespaceRegex = Regex("\\s+")

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _state.value = _state.value.copy(isSpeaking = true)
                }

                override fun onDone(utteranceId: String?) {
                    _state.value = _state.value.copy(isSpeaking = false, speakingMessageId = null)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _state.value = _state.value.copy(isSpeaking = false, speakingMessageId = null)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _state.value = _state.value.copy(isSpeaking = false, speakingMessageId = null)
                }
            })

            val bnBdSupport = engine.isLanguageAvailable(Locale("bn", "BD")) >= TextToSpeech.LANG_AVAILABLE
            val bnInSupport = engine.isLanguageAvailable(Locale("bn", "IN")) >= TextToSpeech.LANG_AVAILABLE
            engine.language = Locale.US

            _state.value = _state.value.copy(
                isReady = true,
                bengaliSupported = bnBdSupport || bnInSupport
            )
            Log.d(TAG, "TTS ready. Bengali supported=${bnBdSupport || bnInSupport}")
        } else {
            Log.e(TAG, "TTS initialization failed with status=$status")
            _state.value = _state.value.copy(isReady = false)
        }
    }

    fun speak(
        text: String,
        languageMode: LanguageMode,
        speechRate: Float,
        speechPitch: Float,
        messageId: String? = null
    ) {
        val engine = tts ?: return
        if (!_state.value.isReady) {
            Log.w(TAG, "TTS engine not ready yet")
            return
        }

        val cleanText = text
            .replace(markdownCleanupRegex, " ")
            .replace(multiWhitespaceRegex, " ")
            .trim()
        if (cleanText.isBlank()) return

        val shouldUseBengali = languageMode == LanguageMode.BENGALI || containsBengali(cleanText)
        val targetLocale = if (shouldUseBengali) {
            val bnBd = Locale("bn", "BD")
            val bnIn = Locale("bn", "IN")
            when {
                engine.isLanguageAvailable(bnBd) >= TextToSpeech.LANG_AVAILABLE -> bnBd
                engine.isLanguageAvailable(bnIn) >= TextToSpeech.LANG_AVAILABLE -> bnIn
                else -> Locale.US
            }
        } else {
            Locale.US
        }

        engine.language = targetLocale
        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.6f))
        engine.setPitch(speechPitch.coerceIn(0.7f, 1.4f))

        val utteranceId = UUID.randomUUID().toString()
        _state.value = _state.value.copy(isSpeaking = true, speakingMessageId = messageId)
        val result = engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (result == TextToSpeech.ERROR) {
            Log.e(TAG, "TTS speak() returned ERROR")
            _state.value = _state.value.copy(isSpeaking = false, speakingMessageId = null)
        }
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping TTS", e)
        }
        _state.value = _state.value.copy(isSpeaking = false, speakingMessageId = null)
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "Error shutting down TTS", e)
        }
        tts = null
        _state.value = TtsState()
    }
}
