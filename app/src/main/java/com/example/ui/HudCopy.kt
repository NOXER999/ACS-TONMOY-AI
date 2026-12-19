package com.example.ui

import com.example.data.AssistantPhase
import com.example.data.LanguageMode
import com.example.data.ResponseStyle

data class QuickPrompt(val text: String, val label: String)

object HudCopy {

    fun phaseLabel(phase: AssistantPhase, mode: LanguageMode): String =
        if (mode.isBengaliUi) {
            when (phase) {
                AssistantPhase.IDLE -> "প্রস্তুত • অনলাইন"
                AssistantPhase.LISTENING -> "শুনছি..."
                AssistantPhase.THINKING -> "চিন্তা করছি..."
                AssistantPhase.SPEAKING -> "উত্তর বলছি..."
                AssistantPhase.OFFLINE -> "অফলাইন"
            }
        } else {
            when (phase) {
                AssistantPhase.IDLE -> "STANDBY • ONLINE"
                AssistantPhase.LISTENING -> "LISTENING"
                AssistantPhase.THINKING -> "PROCESSING"
                AssistantPhase.SPEAKING -> "SPEAKING"
                AssistantPhase.OFFLINE -> "OFFLINE"
            }
        }

    fun corePromptHint(phase: AssistantPhase, mode: LanguageMode): String =
        if (mode.isBengaliUi) {
            when (phase) {
                AssistantPhase.IDLE -> "মাইকে ট্যাপ করুন এবং বাংলায় বা ইংরেজিতে কথা বলুন"
                AssistantPhase.LISTENING -> "আপনার কথা শুনছি... শেষ হলে থামাতে ট্যাপ করুন"
                AssistantPhase.THINKING -> "Gemini AI আপনার প্রশ্নের উত্তর তৈরি করছে..."
                AssistantPhase.SPEAKING -> "কথা থামাতে স্টপ বাটনে ট্যাপ করুন"
                AssistantPhase.OFFLINE -> "ইন্টারনেট সংযোগ নেই। সংযোগ চালু করুন।"
            }
        } else {
            when (phase) {
                AssistantPhase.IDLE -> "Tap the core mic to speak in English or Bengali"
                AssistantPhase.LISTENING -> "Listening live... tap again to stop"
                AssistantPhase.THINKING -> "Analyzing request through Gemini neural core..."
                AssistantPhase.SPEAKING -> "Tap stop to interrupt voice output"
                AssistantPhase.OFFLINE -> "Network offline. Reconnect to reach Gemini AI."
            }
        }

    fun quickPrompts(mode: LanguageMode): List<QuickPrompt> =
        if (mode.isBengaliUi) {
            listOf(
                QuickPrompt("তুমি আমার জন্য কী কী করতে পারো?", "সক্ষমতা জানো"),
                QuickPrompt("আজকের দিনটি সুন্দর করতে ৩টি পরামর্শ দাও", "দৈনিক টিপস"),
                QuickPrompt("কৃত্রিম বুদ্ধিমত্তা সহজ ভাষায় বোঝাও", "AI ব্যাখ্যা"),
                QuickPrompt("একটি ছোট অনুপ্রেরণামূলক উক্তি বলো", "অনুপ্রেরণা")
            )
        } else {
            listOf(
                QuickPrompt("What can you help me with today?", "Capabilities"),
                QuickPrompt("Give me 3 productivity tips for today", "Daily Tips"),
                QuickPrompt("Explain quantum computing simply", "Explain AI"),
                QuickPrompt("Tell me a motivational quote", "Motivation")
            )
        }

    fun languageLabel(mode: LanguageMode): String = when (mode) {
        LanguageMode.ENGLISH -> "English"
        LanguageMode.BENGALI -> "বাংলা"
        LanguageMode.AUTO -> "Auto (EN + বাংলা)"
    }

    fun languageShortBadge(mode: LanguageMode): String = when (mode) {
        LanguageMode.ENGLISH -> "EN"
        LanguageMode.BENGALI -> "বাং"
        LanguageMode.AUTO -> "BI"
    }

    fun responseStyleLabel(style: ResponseStyle, isBn: Boolean): String =
        if (isBn) {
            when (style) {
                ResponseStyle.CONCISE -> "সংক্ষিপ্ত"
                ResponseStyle.BALANCED -> "ভারসাম্যপূর্ণ"
                ResponseStyle.DETAILED -> "বিস্তারিত"
            }
        } else {
            when (style) {
                ResponseStyle.CONCISE -> "Concise"
                ResponseStyle.BALANCED -> "Balanced"
                ResponseStyle.DETAILED -> "Detailed"
            }
        }

    fun testVoicePhrase(mode: LanguageMode): String =
        if (mode.isBengaliUi) {
            "হ্যালো, আমি জার্ভিস এআই, তৈরি করেছেন এসিএস তন্ময়। আমি আপনাকে কীভাবে সাহায্য করতে পারি?"
        } else {
            "Systems online. I am Jarvis AI, developed by ACS Tonmoy. How may I assist you today?"
        }

    fun chatPlaceholder(mode: LanguageMode): String =
        if (mode.isBengaliUi) "এখানে বাংলায় বা ইংরেজিতে লিখুন..."
        else "Message JARVIS AI..."

    fun emptyChatTitle(mode: LanguageMode): String =
        if (mode.isBengaliUi) "JARVIS AI প্রস্তুত" else "JARVIS AI ONLINE"

    fun emptyChatSubtitle(mode: LanguageMode): String =
        if (mode.isBengaliUi) {
            "ভয়েস ইনপুট দিতে মাইকে ট্যাপ করুন অথবা নিচে আপনার প্রশ্ন লিখুন।"
        } else {
            "Start a conversation by speaking or typing below. History is saved locally on your device."
        }

    fun clearDialogTitle(mode: LanguageMode): String =
        if (mode.isBengaliUi) "সব চ্যাট মুছে ফেলবেন?" else "Clear Conversation?"

    fun clearDialogBody(mode: LanguageMode): String =
        if (mode.isBengaliUi) {
            "আপনার ডিভাইসে সংরক্ষিত সকল কথোপকথন স্থায়ীভাবে মুছে ফেলা হবে।"
        } else {
            "This will permanently delete all saved conversation history from this device."
        }
}
