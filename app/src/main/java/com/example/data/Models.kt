package com.example.data

enum class LanguageMode(val code: String, val sttLocale: String, val ttsLocaleTag: String) {
    ENGLISH("en", "en-US", "en-US"),
    BENGALI("bn", "bn-BD", "bn-BD"),
    AUTO("auto", "en-US", "en-US");

    val isBengaliUi: Boolean get() = this == BENGALI

    companion object {
        fun fromCode(code: String?): LanguageMode =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class ResponseStyle(val id: String) {
    CONCISE("concise"),
    BALANCED("balanced"),
    DETAILED("detailed");

    companion object {
        fun fromId(id: String?): ResponseStyle =
            entries.firstOrNull { it.id == id } ?: BALANCED
    }
}

enum class AssistantPhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    OFFLINE
}

enum class MessageRole(val raw: String) {
    USER("user"),
    ASSISTANT("model");

    companion object {
        fun fromRaw(raw: String?): MessageRole =
            if (raw == USER.raw) USER else ASSISTANT
    }
}

data class ChatMessage(
    val id: String = "",
    val role: MessageRole,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val languageCode: String = "en"
)

data class JarvisSettings(
    val languageMode: LanguageMode = LanguageMode.ENGLISH,
    val autoSpeak: Boolean = true,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val responseStyle: ResponseStyle = ResponseStyle.BALANCED,
    val wakeWordEnabled: Boolean = false,
    val wakePhrase: String = "Hey Jarvis"
)

data class JarvisError(
    val message: String,
    val canRetry: Boolean = false
)

data class JarvisUiState(
    val messages: List<ChatMessage> = emptyList(),
    val settings: JarvisSettings = JarvisSettings(),
    val phase: AssistantPhase = AssistantPhase.IDLE,
    val isOnline: Boolean = true,
    val isListening: Boolean = false,
    val isThinking: Boolean = false,
    val isSpeaking: Boolean = false,
    val speakingMessageId: String? = null,
    val partialTranscript: String = "",
    val streamingText: String = "",
    val audioLevel: Float = 0f,
    val hasMicPermission: Boolean = false,
    val micPermissionDeniedPermanently: Boolean = false,
    val sttAvailable: Boolean = true,
    val isOnDeviceSttAvailable: Boolean = false,
    val isWakeWordArmed: Boolean = false,
    val wakeWordError: String? = null,
    val bengaliTtsSupported: Boolean = false,
    val error: JarvisError? = null,
    val lastFailedPrompt: String? = null,
    val composerText: String = "",
    val userEmail: String? = null,
    val userDisplayName: String? = null
) {
    val lastAssistantMessage: ChatMessage?
        get() = messages.lastOrNull { it.role == MessageRole.ASSISTANT }

    val lastUserMessage: ChatMessage?
        get() = messages.lastOrNull { it.role == MessageRole.USER }

    val displayPhase: AssistantPhase
        get() = when {
            isListening -> AssistantPhase.LISTENING
            isThinking -> AssistantPhase.THINKING
            isSpeaking -> AssistantPhase.SPEAKING
            !isOnline -> AssistantPhase.OFFLINE
            else -> AssistantPhase.IDLE
        }
}
