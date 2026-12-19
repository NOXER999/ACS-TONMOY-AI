package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChatMessage
import com.example.data.JarvisUiState
import com.example.data.MessageRole
import com.example.ui.HudCopy
import com.example.ui.components.HudErrorBanner
import com.example.ui.components.HudTopBar
import com.example.ui.components.MiniJarvisCore
import com.example.ui.theme.CyanMuted
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudCrimson
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanBright
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.OrbitronFont
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.bodyFontFor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatScreen(
    uiState: JarvisUiState,
    onComposerChange: (String) -> Unit,
    onSend: () -> Unit,
    onMicClick: () -> Unit,
    onSpeakMessage: (ChatMessage) -> Unit,
    onQuickPrompt: (String) -> Unit,
    onClearChat: () -> Unit,
    onToggleLanguage: () -> Unit,
    onRetryError: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val languageMode = uiState.settings.languageMode
    val isBn = languageMode.isBengaliUi
    val listState = rememberLazyListState()
    var showClearDialog by remember { mutableStateOf(false) }

    val totalItems = uiState.messages.size + if (uiState.isThinking) 1 else 0
    LaunchedEffect(totalItems, uiState.streamingText.length) {
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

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
            .widthIn(max = 720.dp)
            .imePadding()
    ) {
        HudTopBar(
            phase = uiState.displayPhase,
            isOnline = uiState.isOnline,
            languageMode = languageMode,
            onToggleLanguage = onToggleLanguage,
            trailingAction = {
                IconButton(
                    onClick = { showClearDialog = true },
                    enabled = uiState.messages.isNotEmpty() || uiState.isThinking,
                    modifier = Modifier.testTag("clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.cd_clear_chat),
                        tint = if (uiState.messages.isNotEmpty()) HudCrimson.copy(alpha = 0.9f)
                        else CyanMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        )

        HudErrorBanner(
            error = uiState.error,
            isBengali = isBn,
            onRetry = onRetryError,
            onDismiss = onDismissError
        )

        // Messages list or empty state
        if (uiState.messages.isEmpty() && !uiState.isThinking) {
            EmptyChatState(
                uiState = uiState,
                onQuickPrompt = onQuickPrompt,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = uiState.messages,
                    key = { it.id }
                ) { message ->
                    ChatMessageBubble(
                        message = message,
                        isCurrentlySpeaking = uiState.isSpeaking &&
                            uiState.speakingMessageId == message.id,
                        onSpeakClick = { onSpeakMessage(message) }
                    )
                }

                if (uiState.isThinking) {
                    item(key = "streaming_bubble") {
                        StreamingAssistantBubble(
                            streamingText = uiState.streamingText,
                            isBengali = isBn
                        )
                    }
                }
            }
        }

        // Bottom live dictation preview pill
        if (uiState.isListening && uiState.partialTranscript.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                color = ObsidianElevated,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
            ) {
                Text(
                    text = uiState.partialTranscript,
                    fontFamily = bodyFontFor(uiState.partialTranscript),
                    fontSize = 13.sp,
                    color = NeonCyanBright,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // Composer input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = uiState.composerText,
                onValueChange = onComposerChange,
                placeholder = {
                    val ph = HudCopy.chatPlaceholder(languageMode)
                    Text(
                        text = ph,
                        fontFamily = bodyFontFor(ph),
                        color = CyanMuted.copy(alpha = 0.7f),
                        fontSize = 14.sp
                    )
                },
                textStyle = TextStyle(
                    fontFamily = bodyFontFor(uiState.composerText),
                    fontSize = 15.sp,
                    color = IceWhite
                ),
                singleLine = false,
                maxLines = 4,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianGlass,
                    unfocusedContainerColor = ObsidianGlass,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = ObsidianBorder,
                    cursorColor = NeonCyanBright
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (uiState.composerText.isNotBlank()) onSend()
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field")
            )

            // Mic voice button
            Surface(
                onClick = onMicClick,
                shape = CircleShape,
                color = if (uiState.isListening) HudCrimson.copy(alpha = 0.2f) else ObsidianGlass,
                border = BorderStroke(
                    1.dp,
                    if (uiState.isListening) HudCrimson else NeonCyan.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_mic_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (uiState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (uiState.isListening) {
                            stringResource(R.string.cd_mic_stop)
                        } else {
                            stringResource(R.string.cd_mic_start)
                        },
                        tint = if (uiState.isListening) HudCrimson else NeonCyanBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Send button
            val canSend = uiState.composerText.isNotBlank() && !uiState.isThinking
            Surface(
                onClick = onSend,
                enabled = canSend,
                shape = CircleShape,
                color = if (canSend) NeonCyan else ObsidianElevated,
                border = BorderStroke(
                    1.dp,
                    if (canSend) NeonCyanBright else ObsidianBorder
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("send_message_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send_message),
                        tint = if (canSend) VoidBlack else CyanMuted.copy(alpha = 0.45f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isCurrentlySpeaking: Boolean,
    onSpeakClick: () -> Unit
) {
    val isUser = message.role == MessageRole.USER
    val clipboard = LocalClipboardManager.current
    val timeText = remember(message.timestamp) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .testTag(if (isUser) "user_message_bubble" else "assistant_message_bubble"),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.dp,
                color = if (isUser) NeonCyan.copy(alpha = 0.55f) else ObsidianBorder
            )
        ) {
            Column(
                modifier = Modifier
                    .background(
                        if (isUser) {
                            Brush.linearGradient(
                                listOf(Color(0xFF0A3244), Color(0xFF061F2D))
                            )
                        } else {
                            Brush.linearGradient(
                                listOf(Color(0xE6081622), Color(0xE6040D15))
                            )
                        }
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isUser) "YOU" else "JARVIS AI",
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = if (isUser) NeonCyanBright else NeonCyan
                    )
                    Text(
                        text = timeText,
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 10.sp,
                        color = CyanMuted.copy(alpha = 0.7f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = message.text,
                    fontFamily = bodyFontFor(message.text),
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                    color = IceWhite
                )

                if (!isUser) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { clipboard.setText(AnnotatedString(message.text)) },
                            modifier = Modifier.testTag("copy_message_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_message),
                                tint = CyanMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onSpeakClick,
                            modifier = Modifier.testTag("speak_message_button")
                        ) {
                            Icon(
                                imageVector = if (isCurrentlySpeaking) Icons.AutoMirrored.Rounded.VolumeOff
                                else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isCurrentlySpeaking) {
                                    stringResource(R.string.cd_stop_speaking)
                                } else {
                                    stringResource(R.string.cd_replay_voice)
                                },
                                tint = if (isCurrentlySpeaking) HudCrimson else NeonCyanBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamingAssistantBubble(
    streamingText: String,
    isBengali: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = 4.dp,
                bottomEnd = 18.dp
            ),
            color = ObsidianGlass,
            border = BorderStroke(1.dp, HudAmber.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(
                    text = "JARVIS AI",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = HudAmber
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (streamingText.isBlank()) {
                    ThinkingWaveIndicator(
                        label = if (isBengali) "উত্তর তৈরি করছি..." else "THINKING..."
                    )
                } else {
                    Text(
                        text = "$streamingText▍",
                        fontFamily = bodyFontFor(streamingText),
                        fontSize = 14.5.sp,
                        lineHeight = 22.sp,
                        color = IceWhite
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyChatState(
    uiState: JarvisUiState,
    onQuickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val mode = uiState.settings.languageMode
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        MiniJarvisCore(
            isAnimating = true,
            modifier = Modifier.size(72.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = HudCopy.emptyChatTitle(mode),
            fontFamily = if (mode.isBengaliUi) bodyFontFor("বাংলা") else OrbitronFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            letterSpacing = if (mode.isBengaliUi) 0.2.sp else 1.4.sp,
            color = IceWhite,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        val sub = HudCopy.emptyChatSubtitle(mode)
        Text(
            text = sub,
            fontFamily = bodyFontFor(sub),
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            color = CyanMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HudCopy.quickPrompts(mode).take(3).forEach { qp ->
                Surface(
                    onClick = { onQuickPrompt(qp.text) },
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianGlass,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = qp.text,
                            fontFamily = bodyFontFor(qp.text),
                            fontSize = 13.5.sp,
                            color = IceWhite
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ClearChatDialog(
    isBengali: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        titleContentColor = IceWhite,
        textContentColor = CyanMuted,
        title = {
            Text(
                text = if (isBengali) "সব চ্যাট মুছে ফেলবেন?" else "Clear Conversation?",
                fontFamily = bodyFontFor(if (isBengali) "বাংলা" else "Clear"),
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Text(
                text = if (isBengali) {
                    "এই ডিভাইসে সংরক্ষিত সকল কথোপকথন স্থায়ীভাবে মুছে যাবে।"
                } else {
                    "This permanently deletes all saved chat messages from this device."
                },
                fontFamily = bodyFontFor(if (isBengali) "বাংলা" else "This")
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_clear_chat_button")
            ) {
                Text(
                    text = if (isBengali) "মুছে ফেলুন" else "Clear",
                    color = HudCrimson,
                    fontFamily = bodyFontFor(if (isBengali) "বাংলা" else "Clear")
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = if (isBengali) "বাতিল" else "Cancel",
                    color = NeonCyanBright,
                    fontFamily = bodyFontFor(if (isBengali) "বাংলা" else "Cancel")
                )
            }
        }
    )
}
