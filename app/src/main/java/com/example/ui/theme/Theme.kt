package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorAlphaOutline = NeonCyan.copy(alpha = 0.25f)

private val JarvisDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = VoidBlack,
    primaryContainer = ObsidianElevated,
    onPrimaryContainer = NeonCyanBright,
    secondary = ArcTeal,
    onSecondary = VoidBlack,
    secondaryContainer = ObsidianSurface,
    onSecondaryContainer = IceWhite,
    tertiary = HudAmber,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = IceWhite,
    surface = ObsidianBase,
    onSurface = IceWhite,
    surfaceVariant = ObsidianSurface,
    onSurfaceVariant = CyanMuted,
    outline = ObsidianBorder,
    outlineVariant = ColorAlphaOutline,
    error = HudCrimson,
    onError = VoidBlack,
    errorContainer = HudCrimsonDark,
    onErrorContainer = IceWhite
)

val JarvisShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JarvisDarkColorScheme,
        typography = JarvisTypography,
        shapes = JarvisShapes,
        content = content
    )
}
