package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AssistantPhase
import com.example.data.JarvisUiState
import com.example.ui.HudCopy
import com.example.ui.components.HudBracketFrame
import com.example.ui.components.HudErrorBanner
import com.example.ui.components.HudStatusPill
import com.example.ui.components.HudTopBar
import com.example.ui.components.JarvisCoreOrb
import com.example.ui.theme.CyanMuted
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudCrimson
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanBright
import com.example.ui.theme.NeonCyanDim
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.bodyFontFor

@Composable
fun CoreScreen(
    uiState: JarvisUiState,
    onMicClick: () -> Unit,
    onStopSpeaking: () -> Unit,
    onReplayLast: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenChat: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    onRetryError: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phase = uiState.displayPhase
    val languageMode = uiState.settings.languageMode
    val isBn = languageMode.isBengaliUi

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HudTopBar(
            phase = phase,
            isOnline = uiState.isOnline,
            languageMode = languageMode,
            onToggleLanguage = onToggleLanguage
        )

        HudErrorBanner(
            error = uiState.error,
            isBengali = isBn,
            onRetry = onRetryError,
            onDismiss = onDismissError
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val orbSize = minOf(maxWidth * 0.68f, maxHeight * 0.46f, 290.dp).coerceAtLeast(160.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top HUD status readout
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    HudStatusPill(
                        phase = phase,
                        languageMode = languageMode
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isBn) "মডেল: Gemini • ক্লাউড সিঙ্ক সক্রিয়" else "GEMINI NEURAL CORE • CLOUD SYNC",
                        fontFamily = if (isBn) bodyFontFor("বাংলা") else JetBrainsMonoFont,
                        fontSize = 10.sp,
                        letterSpacing = if (isBn) 0.2.sp else 1.4.sp,
                        color = CyanMuted.copy(alpha = 0.8f)
                    )
                    if (uiState.settings.wakeWordEnabled) {
                        Spacer(modifier = Modifier.height(4.dp))
                        val wakeLabel = if (uiState.isWakeWordArmed) {
                            "WAKE ARMED: \"${uiState.settings.wakePhrase}\""
                        } else {
                            "WAKE PAUSED: \"${uiState.settings.wakePhrase}\""
                        }
                        Text(
                            text = wakeLabel,
                            fontFamily = if (wakeLabel.any { it in '\u0980'..'\u09FF' }) bodyFontFor(wakeLabel) else JetBrainsMonoFont,
                            fontSize = 10.sp,
                            letterSpacing = 0.9.sp,
                            color = if (uiState.isWakeWordArmed) NeonCyanBright else CyanMuted.copy(alpha = 0.7f),
                            modifier = Modifier.testTag("wake_word_status_badge")
                        )
                    }
                }

                // Center Animated AI Core
                JarvisCoreOrb(
                    phase = phase,
                    audioLevel = uiState.audioLevel,
                    contentDescription = if (uiState.isListening) {
                        stringResource(R.string.cd_mic_stop)
                    } else {
                        stringResource(R.string.cd_mic_start)
                    },
                    onClick = onMicClick,
                    modifier = Modifier
                        .size(orbSize)
                        .padding(4.dp)
                )

                // Live Transcript / Latest AI Response HUD Card
                HudBracketFrame(
                    cornerColor = when (phase) {
                        AssistantPhase.THINKING -> HudAmber.copy(alpha = 0.7f)
                        AssistantPhase.OFFLINE -> HudCrimson.copy(alpha = 0.7f)
                        else -> NeonCyan.copy(alpha = 0.6f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianGlass,
                        border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AnimatedContent(
                            targetState = Triple(
                                uiState.isListening,
                                uiState.isThinking,
                                uiState.streamingText.isNotBlank()
                            ),
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "hud_readout"
                        ) { (listening, thinking, hasStream) ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                when {
                                    listening -> {
                                        val liveText = uiState.partialTranscript.ifBlank {
                                            HudCopy.corePromptHint(AssistantPhase.LISTENING, languageMode)
                                        }
                                        Text(
                                            text = if (isBn) "লাইভ ট্রান্সক্রিপ্ট" else "LIVE INPUT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyanBright
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = liveText,
                                            fontFamily = bodyFontFor(liveText),
                                            fontSize = 15.sp,
                                            lineHeight = 22.sp,
                                            color = IceWhite,
                                            textAlign = TextAlign.Center,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    thinking && hasStream -> {
                                        Text(
                                            text = if (isBn) "JARVIS উত্তর দিচ্ছে" else "JARVIS STREAMING",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HudAmber
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = uiState.streamingText,
                                            fontFamily = bodyFontFor(uiState.streamingText),
                                            fontSize = 14.sp,
                                            lineHeight = 21.sp,
                                            color = IceWhite,
                                            textAlign = TextAlign.Center,
                                            maxLines = 5,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    thinking -> {
                                        ThinkingWaveIndicator(
                                            label = if (isBn) "বিশ্লেষণ করছি..." else "THINKING..."
                                        )
                                    }
                                    uiState.lastAssistantMessage != null -> {
                                        val msg = uiState.lastAssistantMessage!!
                                        Text(
                                            text = if (isBn) "সর্বশেষ উত্তর" else "LATEST RESPONSE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan.copy(alpha = 0.85f)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = msg.text,
                                            fontFamily = bodyFontFor(msg.text),
                                            fontSize = 14.sp,
                                            lineHeight = 21.sp,
                                            color = IceWhite,
                                            textAlign = TextAlign.Center,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    else -> {
                                        val hint = HudCopy.corePromptHint(phase, languageMode)
                                        Text(
                                            text = if (isBn) "ACS TONMOY • জার্ভিস প্রস্তুত" else "READY FOR COMMAND",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan.copy(alpha = 0.8f)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = hint,
                                            fontFamily = bodyFontFor(hint),
                                            fontSize = 14.sp,
                                            lineHeight = 20.sp,
                                            color = CyanMuted,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Command Suggestion Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HudCopy.quickPrompts(languageMode).forEach { qp ->
                        Surface(
                            onClick = { onQuickPrompt(qp.text) },
                            shape = RoundedCornerShape(20.dp),
                            color = ObsidianGlass,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.28f)),
                            modifier = Modifier.testTag("quick_prompt_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = qp.label,
                                    fontFamily = bodyFontFor(qp.label),
                                    fontSize = 12.sp,
                                    color = IceWhite,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Primary Voice Control Deck
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Secondary Left: Stop Speaking / Replay Last
                    val isSpeaking = uiState.isSpeaking
                    Surface(
                        onClick = { if (isSpeaking) onStopSpeaking() else onReplayLast() },
                        enabled = isSpeaking || uiState.lastAssistantMessage != null,
                        shape = CircleShape,
                        color = if (isSpeaking) HudCrimson.copy(alpha = 0.18f) else ObsidianGlass,
                        border = BorderStroke(
                            1.dp,
                            when {
                                isSpeaking -> HudCrimson.copy(alpha = 0.7f)
                                uiState.lastAssistantMessage != null -> NeonCyan.copy(alpha = 0.4f)
                                else -> ObsidianBorder
                            }
                        ),
                        modifier = Modifier
                            .size(54.dp)
                            .testTag(if (isSpeaking) "stop_speaking_button" else "replay_last_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.AutoMirrored.Rounded.VolumeOff
                                else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isSpeaking) {
                                    stringResource(R.string.cd_stop_speaking)
                                } else {
                                    stringResource(R.string.cd_replay_voice)
                                },
                                tint = when {
                                    isSpeaking -> HudCrimson
                                    uiState.lastAssistantMessage != null -> NeonCyanBright
                                    else -> CyanMuted.copy(alpha = 0.5f)
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Primary Center: Start / Stop Listening Button
                    MicActionButton(
                        isListening = uiState.isListening,
                        isThinking = uiState.isThinking,
                        onClick = onMicClick
                    )

                    // Secondary Right: Open Full Chat History
                    Surface(
                        onClick = onOpenChat,
                        shape = CircleShape,
                        color = ObsidianGlass,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .size(54.dp)
                            .testTag("open_chat_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Chat,
                                contentDescription = stringResource(R.string.cd_open_chat),
                                tint = NeonCyanBright,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MicActionButton(
    isListening: Boolean,
    isThinking: Boolean,
    onClick: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_scale"
    )
    val ringAlpha by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_alpha"
    )

    val buttonColor = when {
        isListening -> HudCrimson
        isThinking -> HudAmber
        else -> NeonCyan
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(92.dp)
    ) {
        if (isListening) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .scale(ringScale)
                    .clip(CircleShape)
                    .border(2.dp, HudCrimson.copy(alpha = ringAlpha), CircleShape)
            )
        }
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(2.dp, buttonColor.copy(alpha = 0.9f)),
            modifier = Modifier
                .size(72.dp)
                .testTag(if (isListening) "stop_listening_button" else "start_listening_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(buttonColor, buttonColor.copy(alpha = 0.65f), NeonCyanDim)
                        )
                    )
            ) {
                Icon(
                    imageVector = if (isListening || isThinking) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isListening) {
                        stringResource(R.string.cd_mic_stop)
                    } else {
                        stringResource(R.string.cd_mic_start)
                    },
                    tint = VoidBlack,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

@Composable
fun ThinkingWaveIndicator(
    label: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "thinking_dots")
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        repeat(4) { index ->
            val scale by transition.animateFloat(
                initialValue = 0.5f,
                targetValue = 1.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(520, delayMillis = index * 110, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot_$index"
            )
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(7.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(if (index % 2 == 0) NeonCyanBright else HudAmber)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            fontFamily = if (label.any { it in '\u0980'..'\u09FF' }) bodyFontFor(label) else JetBrainsMonoFont,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            letterSpacing = 1.2.sp,
            color = HudAmber
        )
    }
}
