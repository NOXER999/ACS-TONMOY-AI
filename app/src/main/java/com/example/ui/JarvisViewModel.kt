package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatMessage
import com.example.data.JarvisAiRepository
import com.example.data.JarvisError
import com.example.data.JarvisFirestoreRepository
import com.example.data.JarvisSettings
import com.example.data.JarvisUiState
import com.example.data.LanguageMode
import com.example.data.MessageRole
import com.example.data.ResponseStyle
import com.example.ui.theme.containsBengali
import com.example.voice.NetworkMonitor
import com.example.voice.SpeechRecognizerManager
import com.example.voice.TtsManager
import com.example.voice.WakeWordDetector
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "JarvisViewModel"

class JarvisViewModel(
    appContext: Context,
    private val firestoreRepository: JarvisFirestoreRepository,
    private val currentUserId: String,
    userEmail: String?,
    userDisplayName: String?
) : ViewModel() {

    private val aiRepository = JarvisAiRepository()
    private val networkMonitor = NetworkMonitor(appContext)
    private val ttsManager = TtsManager(appContext)

    private val speechManager = SpeechRecognizerManager(
        context = appContext,
        onFinalResult = { spokenText ->
            handleVoiceResult(spokenText)
        },
        onError = { errorMessage ->
            _uiState.update {
                it.copy(
                    isListening = false,
                    partialTranscript = "",
                    audioLevel = 0f,
                    error = JarvisError(message = errorMessage, canRetry = false)
                )
            }
            syncWakeWordState()
        }
    )

    private val wakeWordDetector = WakeWordDetector(
        context = appContext,
        onWakeDetected = { trailingCommand ->
            handleWakeTriggered(trailingCommand)
        }
    )

    private val _uiState = MutableStateFlow(
        JarvisUiState(
            isOnline = networkMonitor.isCurrentlyOnline(),
            userEmail = userEmail,
            userDisplayName = userDisplayName
        )
    )
    val uiState: StateFlow<JarvisUiState> = _uiState.asStateFlow()

    private var activeGenerationJob: Job? = null
    private var isAppInForeground: Boolean = true

    init {
        observeMessages()
        observeSettings()
        observeNetwork()
        observeSpeech()
        observeTts()
        observeWakeWord()
    }

    private fun observeMessages() {
        viewModelScope.launch {
            firestoreRepository.observeMessages(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.e(TAG, "Failed to observe messages", root)
                    _uiState.update {
                        it.copy(
                            error = JarvisError(
                                message = root.message ?: "Unable to sync conversation history.",
                                canRetry = false
                            )
                        )
                    }
                }
                .collect { messages ->
                    _uiState.update { it.copy(messages = messages) }
                }
        }
    }

    private fun observeSettings() {
        viewModelScope.launch {
            firestoreRepository.observeSettings(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val root = firestoreError ?: error
                    Log.e(TAG, "Failed to observe settings", root)
                }
                .collect { settings ->
                    _uiState.update { it.copy(settings = settings) }
                    wakeWordDetector.updateConfig(settings.wakePhrase, settings.languageMode)
                    syncWakeWordState()
                }
        }
    }

    private fun observeNetwork() {
        viewModelScope.launch {
            networkMonitor.isOnlineFlow.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
    }

    private fun observeSpeech() {
        viewModelScope.launch {
            speechManager.state.collect { speechState ->
                _uiState.update {
                    it.copy(
                        sttAvailable = speechState.isAvailable,
                        isListening = speechState.isListening,
                        partialTranscript = speechState.partialText,
                        audioLevel = speechState.rmsLevel
                    )
                }
                syncWakeWordState()
            }
        }
    }

    private fun observeTts() {
        viewModelScope.launch {
            ttsManager.state.collect { ttsState ->
                _uiState.update {
                    it.copy(
                        isSpeaking = ttsState.isSpeaking,
                        speakingMessageId = ttsState.speakingMessageId,
                        bengaliTtsSupported = ttsState.bengaliSupported
                    )
                }
                syncWakeWordState()
            }
        }
    }

    private fun observeWakeWord() {
        viewModelScope.launch {
            wakeWordDetector.state.collect { wakeState ->
                _uiState.update {
                    it.copy(
                        isOnDeviceSttAvailable = wakeState.isOnDeviceEngineAvailable,
                        isWakeWordArmed = wakeState.isArmed,
                        wakeWordError = wakeState.lastError
                    )
                }
            }
        }
    }

    fun onForegroundChanged(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (!inForeground) {
            wakeWordDetector.stop()
        } else {
            syncWakeWordState()
        }
    }

    private fun syncWakeWordState() {
        val state = _uiState.value
        val shouldArm = isAppInForeground &&
            state.settings.wakeWordEnabled &&
            state.hasMicPermission &&
            !state.isListening &&
            !state.isThinking &&
            !state.isSpeaking

        if (shouldArm) {
            wakeWordDetector.start(state.settings.wakePhrase, state.settings.languageMode)
        } else {
            wakeWordDetector.stop()
        }
    }

    private fun handleWakeTriggered(trailingCommand: String?) {
        if (!trailingCommand.isNullOrBlank()) {
            sendPrompt(trailingCommand)
        } else {
            startListening()
        }
    }

    fun updateMicPermission(granted: Boolean, permanentlyDenied: Boolean = false) {
        _uiState.update {
            it.copy(
                hasMicPermission = granted,
                micPermissionDeniedPermanently = if (granted) false else permanentlyDenied
            )
        }
        syncWakeWordState()
    }

    fun updateComposerText(text: String) {
        _uiState.update { it.copy(composerText = text) }
    }

    fun toggleListening() {
        val current = _uiState.value
        if (current.isListening) {
            stopListening()
            return
        }
        wakeWordDetector.stop()
        if (current.isSpeaking) ttsManager.stop()
        if (current.isThinking) cancelGeneration()
        _uiState.update { it.copy(error = null) }
        speechManager.startListening(current.settings.languageMode)
    }

    fun startListening() {
        val current = _uiState.value
        if (current.isListening) return
        wakeWordDetector.stop()
        if (current.isSpeaking) ttsManager.stop()
        _uiState.update { it.copy(error = null) }
        speechManager.startListening(current.settings.languageMode)
    }

    fun stopListening() {
        speechManager.stopListening()
        syncWakeWordState()
    }

    fun stopSpeaking() {
        ttsManager.stop()
        syncWakeWordState()
    }

    fun speakMessage(message: ChatMessage) {
        val state = _uiState.value
        if (state.isSpeaking && state.speakingMessageId == message.id) {
            ttsManager.stop()
        } else {
            wakeWordDetector.stop()
            ttsManager.speak(
                text = message.text,
                languageMode = state.settings.languageMode,
                speechRate = state.settings.speechRate,
                speechPitch = state.settings.speechPitch,
                messageId = message.id
            )
        }
    }

    fun testVoice() {
        val settings = _uiState.value.settings
        wakeWordDetector.stop()
        ttsManager.speak(
            text = HudCopy.testVoicePhrase(settings.languageMode),
            languageMode = settings.languageMode,
            speechRate = settings.speechRate,
            speechPitch = settings.speechPitch
        )
    }

    private fun persistSettings(updated: JarvisSettings) {
        _uiState.update { it.copy(settings = updated) }
        wakeWordDetector.updateConfig(updated.wakePhrase, updated.languageMode)
        syncWakeWordState()
        viewModelScope.launch {
            firestoreRepository.saveSettings(updated).onFailure { err ->
                Log.w(TAG, "Failed to persist settings to Firestore", err)
                _uiState.update {
                    it.copy(
                        error = JarvisError(
                            message = err.localizedMessage ?: "Failed to sync settings.",
                            canRetry = false
                        )
                    )
                }
            }
        }
    }

    fun cycleLanguageMode() {
        val next = when (_uiState.value.settings.languageMode) {
            LanguageMode.ENGLISH -> LanguageMode.BENGALI
            LanguageMode.BENGALI -> LanguageMode.AUTO
            LanguageMode.AUTO -> LanguageMode.ENGLISH
        }
        setLanguageMode(next)
    }

    fun setLanguageMode(mode: LanguageMode) {
        persistSettings(_uiState.value.settings.copy(languageMode = mode))
    }

    fun setAutoSpeak(enabled: Boolean) {
        if (!enabled) ttsManager.stop()
        persistSettings(_uiState.value.settings.copy(autoSpeak = enabled))
    }

    fun setSpeechRate(rate: Float) {
        persistSettings(_uiState.value.settings.copy(speechRate = rate.coerceIn(0.6f, 1.6f)))
    }

    fun setSpeechPitch(pitch: Float) {
        persistSettings(_uiState.value.settings.copy(speechPitch = pitch.coerceIn(0.7f, 1.4f)))
    }

    fun setResponseStyle(style: ResponseStyle) {
        persistSettings(_uiState.value.settings.copy(responseStyle = style))
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        persistSettings(_uiState.value.settings.copy(wakeWordEnabled = enabled))
    }

    fun setWakePhrase(phrase: String) {
        val cleaned = phrase.trim().take(40).ifBlank { "Hey Jarvis" }
        persistSettings(_uiState.value.settings.copy(wakePhrase = cleaned))
    }

    fun sendComposerMessage() {
        val text = _uiState.value.composerText.trim()
        if (text.isBlank()) return
        _uiState.update { it.copy(composerText = "") }
        sendPrompt(text)
    }

    fun retryLastFailedPrompt() {
        val failed = _uiState.value.lastFailedPrompt ?: return
        _uiState.update { it.copy(error = null) }
        sendPrompt(failed, saveUserBubble = false)
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    fun showError(message: String) {
        _uiState.update { it.copy(error = JarvisError(message = message, canRetry = false)) }
    }

    fun clearConversation() {
        cancelGeneration()
        ttsManager.stop()
        viewModelScope.launch {
            firestoreRepository.clearHistory()
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            error = null,
                            lastFailedPrompt = null,
                            streamingText = "",
                            partialTranscript = ""
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            error = JarvisError(
                                message = err.localizedMessage ?: "Failed to clear cloud chat history.",
                                canRetry = false
                            )
                        )
                    }
                }
        }
    }

    fun cancelGeneration() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _uiState.update { it.copy(isThinking = false, streamingText = "") }
        syncWakeWordState()
    }

    private fun handleVoiceResult(spokenText: String) {
        if (spokenText.isBlank()) {
            syncWakeWordState()
            return
        }
        sendPrompt(spokenText)
    }

    fun sendPrompt(prompt: String, saveUserBubble: Boolean = true) {
        val trimmed = prompt.trim()
        if (trimmed.isBlank()) return

        val stateSnapshot = _uiState.value
        val settings: JarvisSettings = stateSnapshot.settings
        val langCode = if (containsBengali(trimmed)) "bn" else settings.languageMode.code

        if (!networkMonitor.isCurrentlyOnline()) {
            val offlineMsg = if (settings.languageMode.isBengaliUi) {
                "ইন্টারনেট সংযোগ নেই। ওয়াই-ফাই বা মোবাইল ডেটা চালু করে আবার চেষ্টা করুন।"
            } else {
                "You appear to be offline. Connect to Wi-Fi or mobile data and tap Retry."
            }
            viewModelScope.launch {
                if (saveUserBubble) {
                    firestoreRepository.saveMessage(MessageRole.USER, trimmed, langCode)
                }
                _uiState.update {
                    it.copy(
                        isOnline = false,
                        isThinking = false,
                        streamingText = "",
                        error = JarvisError(message = offlineMsg, canRetry = true),
                        lastFailedPrompt = trimmed
                    )
                }
            }
            return
        }

        wakeWordDetector.stop()
        if (stateSnapshot.isSpeaking) ttsManager.stop()
        if (stateSnapshot.isListening) speechManager.stopListening()
        cancelGeneration()

        val priorHistory = stateSnapshot.messages

        activeGenerationJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isThinking = true,
                    streamingText = "",
                    error = null,
                    lastFailedPrompt = null
                )
            }

            try {
                if (saveUserBubble) {
                    firestoreRepository.saveMessage(MessageRole.USER, trimmed, langCode)
                        .onFailure { Log.w(TAG, "User message cloud save failed", it) }
                }

                val fullReply = aiRepository.sendMessageStream(
                    historyMessages = priorHistory,
                    userMessage = trimmed,
                    settings = settings,
                    onChunk = { accumulated ->
                        _uiState.update { current ->
                            current.copy(
                                isThinking = true,
                                streamingText = accumulated
                            )
                        }
                    }
                )

                val replyLang = if (containsBengali(fullReply)) "bn" else settings.languageMode.code
                val savedId = firestoreRepository.saveMessage(
                    role = MessageRole.ASSISTANT,
                    text = fullReply,
                    languageCode = replyLang
                ).getOrNull()

                _uiState.update {
                    it.copy(
                        isThinking = false,
                        streamingText = "",
                        lastFailedPrompt = null
                    )
                }

                if (settings.autoSpeak) {
                    ttsManager.speak(
                        text = fullReply,
                        languageMode = settings.languageMode,
                        speechRate = settings.speechRate,
                        speechPitch = settings.speechPitch,
                        messageId = savedId
                    )
                } else {
                    syncWakeWordState()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "JARVIS AI inference failed", e)
                val friendly = aiRepository.toFriendlyErrorMessage(e, settings.languageMode)
                _uiState.update {
                    it.copy(
                        isThinking = false,
                        streamingText = "",
                        error = JarvisError(message = friendly, canRetry = true),
                        lastFailedPrompt = trimmed
                    )
                }
                syncWakeWordState()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeGenerationJob?.cancel()
        wakeWordDetector.destroy()
        speechManager.destroy()
        ttsManager.shutdown()
    }
}
