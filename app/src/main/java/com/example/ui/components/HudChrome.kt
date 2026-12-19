package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AssistantPhase
import com.example.data.JarvisError
import com.example.data.LanguageMode
import com.example.ui.HudCopy
import com.example.ui.theme.CyanMuted
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudCrimson
import com.example.ui.theme.HudCrimsonDark
import com.example.ui.theme.HudEmerald
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanBright
import com.example.ui.theme.NeonCyanSubtle
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.OrbitronFont
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.bodyFontFor

enum class JarvisTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CORE("route_core", R.string.nav_core, Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
    CHAT("route_chat", R.string.nav_chat, Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    SETTINGS("route_settings", R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
}

@Composable
fun HudBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top & center deep cyan holographic glow
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x1F00E5FF), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.28f),
                    radius = w * 0.92f
                )
            )
            // Subtle bottom atmosphere
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x1400B8D4), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.96f),
                    radius = w * 0.85f
                )
            )
            // Ultra-subtle HUD blueprint grid lines
            val step = 42.dp.toPx()
            val gridColor = Color(0x0B00E5FF)
            var x = 0f
            while (x <= w) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y <= h) {
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }
        }
        content()
    }
}

@Composable
fun HudBracketFrame(
    modifier: Modifier = Modifier,
    cornerColor: Color = NeonCyan.copy(alpha = 0.55f),
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        content()
        Canvas(modifier = Modifier.matchParentSize()) {
            val arm = 14.dp.toPx()
            val stroke = 2.dp.toPx()
            val w = size.width
            val h = size.height
            // Top-left
            drawLine(cornerColor, Offset(0f, 0f), Offset(arm, 0f), stroke)
            drawLine(cornerColor, Offset(0f, 0f), Offset(0f, arm), stroke)
            // Top-right
            drawLine(cornerColor, Offset(w, 0f), Offset(w - arm, 0f), stroke)
            drawLine(cornerColor, Offset(w, 0f), Offset(w, arm), stroke)
            // Bottom-left
            drawLine(cornerColor, Offset(0f, h), Offset(arm, h), stroke)
            drawLine(cornerColor, Offset(0f, h), Offset(0f, h - arm), stroke)
            // Bottom-right
            drawLine(cornerColor, Offset(w, h), Offset(w - arm, h), stroke)
            drawLine(cornerColor, Offset(w, h), Offset(w, h - arm), stroke)
        }
    }
}

@Composable
fun HudTopBar(
    phase: AssistantPhase,
    isOnline: Boolean,
    languageMode: LanguageMode,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "ACS TONMOY",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                    color = NeonCyan.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !isOnline -> HudCrimson
                                phase == AssistantPhase.THINKING -> HudAmber
                                else -> HudEmerald
                            }
                        )
                )
            }
            Text(
                text = "JARVIS AI",
                fontFamily = OrbitronFont,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                letterSpacing = 2.sp,
                color = IceWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(24.dp),
                color = ObsidianGlass,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
                modifier = Modifier.testTag("language_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = stringResource(R.string.cd_toggle_language),
                        tint = NeonCyanBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = HudCopy.languageShortBadge(languageMode),
                        style = MaterialTheme.typography.labelMedium,
                        color = IceWhite
                    )
                }
            }
            trailingAction?.invoke()
        }
    }
}

@Composable
fun HudStatusPill(
    phase: AssistantPhase,
    languageMode: LanguageMode,
    modifier: Modifier = Modifier
) {
    val dotColor = when (phase) {
        AssistantPhase.IDLE -> HudEmerald
        AssistantPhase.LISTENING -> NeonCyanBright
        AssistantPhase.THINKING -> HudAmber
        AssistantPhase.SPEAKING -> NeonCyan
        AssistantPhase.OFFLINE -> HudCrimson
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = dotColor.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.48f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = HudCopy.phaseLabel(phase, languageMode),
                fontFamily = if (languageMode.isBengaliUi) bodyFontFor("বাংলা") else JetBrainsMonoFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = if (languageMode.isBengaliUi) 0.2.sp else 1.4.sp,
                color = dotColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun HudErrorBanner(
    error: JarvisError?,
    isBengali: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = error != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        error?.let { err ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("error_banner"),
                shape = RoundedCornerShape(14.dp),
                color = HudCrimsonDark.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, HudCrimson.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = HudCrimson,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = err.message,
                        fontFamily = bodyFontFor(err.message),
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = IceWhite,
                        modifier = Modifier.weight(1f)
                    )
                    if (err.canRetry) {
                        TextButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("error_retry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_retry_request),
                                tint = NeonCyanBright,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isBengali) "আবার" else "Retry",
                                fontFamily = bodyFontFor(if (isBengali) "আবার" else "Retry"),
                                color = NeonCyanBright,
                                fontSize = 12.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("error_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_dismiss_error),
                            tint = CyanMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun JarvisBottomBar(
    currentRoute: String,
    onSelectTab: (JarvisTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = ObsidianGlass,
            border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.9f)),
            tonalElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                JarvisTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val tint = if (selected) NeonCyanBright else CyanMuted
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (selected) NeonCyanSubtle else Color.Transparent)
                            .then(
                                if (selected) Modifier.border(
                                    1.dp,
                                    NeonCyan.copy(alpha = 0.45f),
                                    RoundedCornerShape(24.dp)
                                ) else Modifier
                            )
                            .clickable { onSelectTab(tab) }
                            .testTag("nav_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = stringResource(tab.labelRes),
                                tint = tint,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(tab.labelRes).uppercase(),
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.8.sp,
                                color = tint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JarvisNavRail(
    currentRoute: String,
    onSelectTab: (JarvisTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationRail(
        modifier = modifier,
        containerColor = ObsidianElevated.copy(alpha = 0.8f),
        contentColor = IceWhite
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        MiniJarvisCore(isAnimating = false, modifier = Modifier.size(40.dp))
        Spacer(modifier = Modifier.height(24.dp))
        JarvisTab.entries.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = stringResource(tab.labelRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 11.sp
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = NeonCyanBright,
                    selectedTextColor = NeonCyanBright,
                    unselectedIconColor = CyanMuted,
                    unselectedTextColor = CyanMuted,
                    indicatorColor = NeonCyanSubtle
                )
            )
        }
    }
}
