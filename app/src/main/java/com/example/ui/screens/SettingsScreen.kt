package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.JarvisUiState
import com.example.data.LanguageMode
import com.example.data.ResponseStyle
import com.example.ui.HudCopy
import com.example.ui.components.HudTopBar
import com.example.ui.theme.CyanMuted
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudCrimson
import com.example.ui.theme.HudEmerald
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanBright
import com.example.ui.theme.NeonCyanSubtle
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.OrbitronFont
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.bodyFontFor
import java.util.Locale

private val WAKE_PRESETS = listOf("Hey Jarvis", "Jarvis", "Hey Tonmoy", "ওকে জার্ভিস")

@Composable
fun SettingsScreen(
    uiState: JarvisUiState,
    onSelectLanguage: (LanguageMode) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSpeechPitchChange: (Float) -> Unit,
    onSelectStyle: (ResponseStyle) -> Unit,
    onToggleWakeWord: (Boolean) -> Unit,
    onSaveWakePhrase: (String) -> Unit,
    onTestVoice: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onClearChat: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val isBn = settings.languageMode.isBengaliUi
    var showClearDialog by remember { mutableStateOf(false) }
    var draftWakePhrase by remember(settings.wakePhrase) { mutableStateOf(settings.wakePhrase) }

    if (showClearDialog) {
        ClearChatDialog(
            isBengali = isBn,
            onConfirm = {
                showClearDialog = false
                onClearChat()
            },
            onDismiss = { showClearDialog = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 680.dp)
    ) {
        HudTopBar(
            phase = uiState.displayPhase,
            isOnline = uiState.isOnline,
            languageMode = settings.languageMode,
            onToggleLanguage = {
                val next = when (settings.languageMode) {
                    LanguageMode.ENGLISH -> LanguageMode.BENGALI
                    LanguageMode.BENGALI -> LanguageMode.AUTO
                    LanguageMode.AUTO -> LanguageMode.ENGLISH
                }
                onSelectLanguage(next)
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Offline Wake Word Card
            SettingsSectionCard(
                title = if (isBn) "অফলাইন ওয়েক ওয়ার্ড" else "OFFLINE WAKE WORD",
                icon = Icons.Rounded.GraphicEq
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "ভয়েস দিয়ে সক্রিয় করুন" else "Hands-free wake detection",
                            fontFamily = bodyFontFor(if (isBn) "বাংলা" else "Hands"),
                            fontSize = 14.sp,
                            color = IceWhite
                        )
                        Text(
                            text = when {
                                uiState.wakeWordError != null -> uiState.wakeWordError!!
                                uiState.isOnDeviceSttAvailable ->
                                    if (isBn) "অন-ডিভাইস অফলাইন ইঞ্জিন প্রস্তুত" else "On-device offline speech engine ready"
                                else ->
                                    if (isBn) "ডিভাইসের অফলাইন প্যাক ব্যবহৃত হবে" else "Uses Android offline speech preference"
                            },
                            fontFamily = bodyFontFor(if (isBn) "বাংলা" else "On"),
                            fontSize = 11.5.sp,
                            color = when {
                                uiState.wakeWordError != null -> HudCrimson
                                uiState.isOnDeviceSttAvailable -> HudEmerald
                                else -> HudAmber
                            }
                        )
                    }
                    Switch(
                        checked = settings.wakeWordEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && !uiState.hasMicPermission) {
                                onRequestMicPermission()
                            }
                            onToggleWakeWord(enabled)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VoidBlack,
                            checkedTrackColor = NeonCyan,
                            uncheckedThumbColor = CyanMuted,
                            uncheckedTrackColor = ObsidianGlass
                        ),
                        modifier = Modifier.testTag("wake_word_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (isBn) "ওয়েক ফ্রেজ নির্বাচন করুন:" else "Wake phrase presets:",
                    fontFamily = bodyFontFor(if (isBn) "বাংলা" else "Wake"),
                    fontSize = 12.sp,
                    color = CyanMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WAKE_PRESETS.forEach { preset ->
                        val selected = settings.wakePhrase.equals(preset, ignoreCase = true)
                        Surface(
                            onClick = {
                                draftWakePhrase = preset
                                onSaveWakePhrase(preset)
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) NeonCyanSubtle else ObsidianGlass,
                            border = BorderStroke(
                                1.dp,
                                if (selected) NeonCyan else ObsidianBorder
                            ),
                            modifier = Modifier.testTag("wake_preset_chip")
                        ) {
                            Text(
                                text = preset,
                                fontFamily = bodyFontFor(preset),
                                fontSize = 12.sp,
                                color = if (selected) NeonCyanBright else IceWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftWakePhrase,
                        onValueChange = { draftWakePhrase = it.take(40) },
                        singleLine = true,
                        label = { Text(if (isBn) "কাস্টম ফ্রেজ" else "Custom phrase") },
                        textStyle = TextStyle(
                            fontFamily = bodyFontFor(draftWakePhrase),
                            fontSize = 14.sp,
                            color = IceWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedLabelColor = NeonCyanBright,
                            unfocusedLabelColor = CyanMuted,
                            cursorColor = NeonCyanBright
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wake_phrase_input")
                    )
                    Button(
                        onClick = { onSaveWakePhrase(draftWakePhrase) },
                        enabled = draftWakePhrase.isNotBlank() && draftWakePhrase.trim() != settings.wakePhrase,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = VoidBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("save_wake_phrase_button")
                    ) {
                        Text(text = if (isBn) "সেভ" else "Save")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isBn) {
                        "অ্যাপ খোলা থাকা অবস্থায় \"${settings.wakePhrase}\" বললে JARVIS চালু হবে। কোনো এক্সটার্নাল API কী প্রয়োজন নেই।"
                    } else {
                        "While the app is open, say \"${settings.wakePhrase}\" (or \"${settings.wakePhrase}, what's the time?\") to activate hands-free."
                    },
                    fontFamily = bodyFontFor(if (isBn) "বাংলা" else "While"),
                    fontSize = 11.5.sp,
                    color = CyanMuted
                )
            }

            // Language Card
            SettingsSectionCard(
                title = if (isBn) "ভাষা নির্বাচন" else "LANGUAGE MODE",
                icon = Icons.Rounded.Translate
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LanguageMode.entries.forEach { mode ->
                        val selected = settings.languageMode == mode
                        Surface(
                            onClick = { onSelectLanguage(mode) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) NeonCyanSubtle else ObsidianGlass,
                            border = BorderStroke(
                                1.dp,
                                if (selected) NeonCyan else ObsidianBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lang_option_${mode.code}")
                        ) {
                            Text(
                                text = when (mode) {
                                    LanguageMode.ENGLISH -> "English"
                                    LanguageMode.BENGALI -> "বাংলা"
                                    LanguageMode.AUTO -> "Auto"
                                },
                                fontFamily = bodyFontFor(if (mode == LanguageMode.BENGALI) "বাংলা" else "English"),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 13.sp,
                                color = if (selected) NeonCyanBright else IceWhite,
                                modifier = Modifier.padding(vertical = 13.dp, horizontal = 8.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Voice Output (TTS) Card
            SettingsSectionCard(
                title = if (isBn) "ভয়েস আউটপুট (TTS)" else "VOICE RESPONSE (TTS)",
                icon = Icons.AutoMirrored.Rounded.VolumeUp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "স্বয়ংক্রিয়ভাবে উত্তর পড়ে শোনান" else "Auto-speak AI replies",
                            fontFamily = bodyFontFor(if (isBn) "বাংলা" else "Auto"),
                            fontSize = 14.sp,
                            color = IceWhite
                        )
                        Text(
                            text = if (uiState.bengaliTtsSupported) {
                                if (isBn) "বাংলা ভয়েস ইঞ্জিন প্রস্তুত" else "Bengali & English TTS ready"
                            } else {
                                if (isBn) "বাংলা TTS প্যাক না থাকলে ইংরেজিতে পড়বে" else "English TTS ready (install bn pack for Bengali voice)"
                            },
                            fontFamily = bodyFontFor(if (isBn) "বাংলা" else "English"),
                            fontSize = 11.5.sp,
                            color = if (uiState.bengaliTtsSupported) HudEmerald else CyanMuted
                        )
                    }
                    Switch(
                        checked = settings.autoSpeak,
                        onCheckedChange = onToggleAutoSpeak,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VoidBlack,
                            checkedTrackColor = NeonCyan,
                            uncheckedThumbColor = CyanMuted,
                            uncheckedTrackColor = ObsidianGlass
                        ),
                        modifier = Modifier.testTag("auto_speak_switch")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isBn) "কথার গতি" else "Speech Rate",
                        fontFamily = bodyFontFor(if (isBn) "বাংলা" else "Rate"),
                        fontSize = 13.sp,
                        color = IceWhite
                    )
                    Text(
                        text = String.format(Locale.US, "%.1fx", settings.speechRate),
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyanBright
                    )
                }
                Slider(
                    value = settings.speechRate,
                    onValueChange = onSpeechRateChange,
                    valueRange = 0.6f..1.6f,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonCyanBright,
                        activeTrackColor = NeonCyan,
                        inactiveTrackColor = ObsidianBorder
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isBn) "ভয়েস পিচ" else "Voice Pitch",
                        fontFamily = bodyFontFor(if (isBn) "বাংলা" else "Pitch"),
                        fontSize = 13.sp,
                        color = IceWhite
                    )
                    Text(
                        text = String.format(Locale.US, "%.1fx", settings.speechPitch),
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyanBright
                    )
                }
                Slider(
                    value = settings.speechPitch,
                    onValueChange = onSpeechPitchChange,
                    valueRange = 0.7f..1.4f,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonCyanBright,
                        activeTrackColor = NeonCyan,
                        inactiveTrackColor = ObsidianBorder
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onTestVoice,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyanBright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_voice_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBn) "ভয়েস পরীক্ষা করুন" else "Test Voice Output",
                        fontFamily = bodyFontFor(if (isBn) "বাংলা" else "Test")
                    )
                }
            }

            // AI Response Style Card
            SettingsSectionCard(
                title = if (isBn) "AI উত্তরের ধরন" else "RESPONSE STYLE",
                icon = Icons.Rounded.Psychology
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResponseStyle.entries.forEach { style ->
                        val selected = settings.responseStyle == style
                        val label = HudCopy.responseStyleLabel(style, isBn)
                        Surface(
                            onClick = { onSelectStyle(style) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) NeonCyanSubtle else ObsidianGlass,
                            border = BorderStroke(
                                1.dp,
                                if (selected) NeonCyan else ObsidianBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("style_option_${style.id}")
                        ) {
                            Text(
                                text = label,
                                fontFamily = bodyFontFor(label),
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 12.5.sp,
                                color = if (selected) NeonCyanBright else IceWhite,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Voice Permission & Cloud History Card
            SettingsSectionCard(
                title = if (isBn) "মাইক্রোফোন ও ক্লাউড ডেটা" else "VOICE ACCESS & CLOUD DATA",
                icon = Icons.Rounded.Mic
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "মাইক্রোফোন অনুমতি" else "Microphone Permission",
                            fontFamily = bodyFontFor(if (isBn) "বাংলা" else "Mic"),
                            fontSize = 14.sp,
                            color = IceWhite
                        )
                        Text(
                            text = if (uiState.hasMicPermission) {
                                if (isBn) "অনুমতি দেওয়া হয়েছে" else "Granted & ready"
                            } else {
                                if (isBn) "ভয়েস ইনপুটের জন্য অনুমতি দিন" else "Required for voice & wake word"
                            },
                            fontFamily = bodyFontFor(if (isBn) "বাংলা" else "Grant"),
                            fontSize = 12.sp,
                            color = if (uiState.hasMicPermission) HudEmerald else HudCrimson
                        )
                    }
                    if (!uiState.hasMicPermission) {
                        OutlinedButton(
                            onClick = onRequestMicPermission,
                            border = BorderStroke(1.dp, NeonCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyanBright)
                        ) {
                            Text(text = if (isBn) "অনুমতি" else "Grant")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isBn) "ক্লাউডে সংরক্ষিত বার্তা" else "Cloud Synced Messages",
                        fontFamily = bodyFontFor(if (isBn) "বাংলা" else "Saved"),
                        fontSize = 13.5.sp,
                        color = CyanMuted
                    )
                    Text(
                        text = "${uiState.messages.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyanBright
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = { showClearDialog = true },
                    enabled = uiState.messages.isNotEmpty(),
                    border = BorderStroke(1.dp, HudCrimson.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HudCrimson),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBn) "সব চ্যাট মুছে ফেলুন" else "Clear Cloud Chat History",
                        fontFamily = bodyFontFor(if (isBn) "বাংলা" else "Clear")
                    )
                }
            }

            // Account & Sign Out Card
            SettingsSectionCard(
                title = if (isBn) "গুগল অ্যাকাউন্ট" else "GOOGLE ACCOUNT",
                icon = Icons.Rounded.AccountCircle
            ) {
                Text(
                    text = uiState.userDisplayName ?: "JARVIS Operator",
                    fontFamily = bodyFontFor(uiState.userDisplayName ?: "JARVIS"),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = IceWhite
                )
                if (!uiState.userEmail.isNullOrBlank()) {
                    Text(
                        text = uiState.userEmail!!,
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 11.5.sp,
                        color = CyanMuted
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = IceWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBn) "সাইন আউট" else "Sign Out",
                        fontFamily = bodyFontFor(if (isBn) "বাংলা" else "Sign Out")
                    )
                }
            }

            // Security & Branding Card
            SettingsSectionCard(
                title = if (isBn) "সিস্টেম ও ডেভেলপার" else "SECURITY & BRANDING",
                icon = Icons.Rounded.Security
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = HudEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isBn) "Firebase AI Logic + Firestore • সুরক্ষিত" else "Zero-key Gemini via Firebase AI Logic + Cloud Firestore",
                        fontFamily = bodyFontFor(if (isBn) "বাংলা" else "Zero"),
                        fontSize = 12.sp,
                        color = HudEmerald
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "ACS TONMOY JARVIS AI",
                    fontFamily = OrbitronFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.4.sp,
                    color = IceWhite
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Developed by ACS TONMOY",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 12.sp,
                    color = NeonCyanBright
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "v${BuildConfig.VERSION_NAME} • Network: ${if (uiState.isOnline) "ONLINE" else "OFFLINE"}",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 11.sp,
                    color = CyanMuted
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianGlass,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NeonCyan,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    fontFamily = if (title.any { it in '\u0980'..'\u09FF' }) bodyFontFor(title) else JetBrainsMonoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    letterSpacing = 1.1.sp,
                    color = NeonCyanBright
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
