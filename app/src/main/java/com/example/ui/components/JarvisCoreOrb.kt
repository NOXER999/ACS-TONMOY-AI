package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.AssistantPhase
import com.example.ui.theme.HudAmber
import com.example.ui.theme.HudCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanBright
import com.example.ui.theme.NeonCyanDim
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JarvisCoreOrb(
    phase: AssistantPhase,
    audioLevel: Float,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jarvis_core_loop")

    val slowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_rotation"
    )

    val fastRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (phase == AssistantPhase.THINKING) 2600 else 8500,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "mid_rotation"
    )

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    AssistantPhase.THINKING -> 650
                    AssistantPhase.LISTENING -> 520
                    AssistantPhase.SPEAKING -> 460
                    else -> 2200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "core_pulse"
    )

    val smoothLevel by animateFloatAsState(
        targetValue = when (phase) {
            AssistantPhase.LISTENING -> audioLevel.coerceIn(0.12f, 1f)
            AssistantPhase.SPEAKING -> 0.55f
            AssistantPhase.THINKING -> 0.42f
            else -> 0.08f
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
        label = "audio_level"
    )

    val primaryAccent by animateColorAsState(
        targetValue = when (phase) {
            AssistantPhase.THINKING -> HudAmber
            AssistantPhase.OFFLINE -> HudCrimson
            AssistantPhase.LISTENING -> NeonCyanBright
            AssistantPhase.SPEAKING -> NeonCyan
            AssistantPhase.IDLE -> NeonCyan
        },
        animationSpec = tween(350),
        label = "core_primary_color"
    )

    val secondaryAccent by animateColorAsState(
        targetValue = when (phase) {
            AssistantPhase.THINKING -> NeonCyan
            AssistantPhase.OFFLINE -> HudCrimson.copy(alpha = 0.55f)
            else -> NeonCyanDim
        },
        animationSpec = tween(350),
        label = "core_secondary_color"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .testTag("jarvis_core_orb")
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension / 2f
            val effectivePulse = if (phase == AssistantPhase.LISTENING) {
                0.94f + smoothLevel * 0.14f
            } else {
                pulse
            }

            // 1. Ambient holographic outer aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryAccent.copy(alpha = 0.24f + smoothLevel * 0.18f),
                        primaryAccent.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius
                ),
                radius = maxRadius,
                center = center
            )

            // 2. Outermost compass tick ring
            val tickRadius = maxRadius * 0.88f
            rotate(degrees = slowRotation, pivot = center) {
                val totalTicks = 72
                for (i in 0 until totalTicks) {
                    val angleRad = (i * (360f / totalTicks)) * (PI / 180.0)
                    val isMajor = i % 6 == 0
                    val innerR = tickRadius - if (isMajor) maxRadius * 0.065f else maxRadius * 0.03f
                    val outerR = tickRadius
                    val start = Offset(
                        center.x + (cos(angleRad) * innerR).toFloat(),
                        center.y + (sin(angleRad) * innerR).toFloat()
                    )
                    val end = Offset(
                        center.x + (cos(angleRad) * outerR).toFloat(),
                        center.y + (sin(angleRad) * outerR).toFloat()
                    )
                    drawLine(
                        color = primaryAccent.copy(alpha = if (isMajor) 0.78f else 0.26f),
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 2.6f else 1.3f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 3. Outer thin dashed orbit
            drawCircle(
                color = secondaryAccent.copy(alpha = 0.35f),
                radius = maxRadius * 0.78f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            // 4. Segmented counter-rotating reactor arcs
            val arcRadius = maxRadius * 0.70f
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            rotate(degrees = fastRotation, pivot = center) {
                val arcSweeps = listOf(0f to 62f, 95f to 48f, 180f to 74f, 285f to 46f)
                arcSweeps.forEachIndexed { idx, (startAngle, sweep) ->
                    drawArc(
                        color = if (idx % 2 == 0) primaryAccent.copy(alpha = 0.9f)
                        else secondaryAccent.copy(alpha = 0.65f),
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = maxRadius * 0.032f, cap = StrokeCap.Round)
                    )
                }
            }

            // 5. Audio waveform equalizer ring (animated radial bars)
            val waveBaseRadius = maxRadius * 0.56f
            val barCount = 48
            for (i in 0 until barCount) {
                val angle = (i * (360f / barCount) + slowRotation * 0.4f) * (PI / 180.0)
                val waveMod = when (phase) {
                    AssistantPhase.LISTENING ->
                        ((sin(angle * 6 + fastRotation * 0.14) + 1.0) * 0.5).toFloat() * smoothLevel
                    AssistantPhase.SPEAKING ->
                        ((sin(angle * 5 + slowRotation * 0.28) + 1.0) * 0.5).toFloat() * 0.72f
                    AssistantPhase.THINKING ->
                        ((cos(angle * 4 - fastRotation * 0.18) + 1.0) * 0.5).toFloat() * 0.48f
                    AssistantPhase.OFFLINE -> 0.08f
                    AssistantPhase.IDLE ->
                        ((sin(angle * 3 + slowRotation * 0.08) + 1.0) * 0.5).toFloat() * 0.18f
                }
                val barLength = maxRadius * (0.025f + waveMod * 0.115f)
                val rStart = waveBaseRadius
                val rEnd = waveBaseRadius + barLength
                drawLine(
                    color = primaryAccent.copy(alpha = 0.35f + waveMod * 0.6f),
                    start = Offset(
                        center.x + (cos(angle) * rStart).toFloat(),
                        center.y + (sin(angle) * rStart).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(angle) * rEnd).toFloat(),
                        center.y + (sin(angle) * rEnd).toFloat()
                    ),
                    strokeWidth = 2.8f,
                    cap = StrokeCap.Round
                )
            }

            // 6. Inner precision telemetry ring
            val innerRingR = maxRadius * 0.46f * (0.98f + (effectivePulse - 1f) * 0.4f)
            drawCircle(
                color = primaryAccent.copy(alpha = 0.85f),
                radius = innerRingR,
                center = center,
                style = Stroke(width = maxRadius * 0.018f)
            )

            // 7. Three rotating orbital nodes
            rotate(degrees = slowRotation * 1.6f, pivot = center) {
                for (n in 0 until 3) {
                    val a = (n * 120.0) * (PI / 180.0)
                    val nodeCenter = Offset(
                        center.x + (cos(a) * innerRingR).toFloat(),
                        center.y + (sin(a) * innerRingR).toFloat()
                    )
                    drawCircle(
                        color = Color.White,
                        radius = maxRadius * 0.022f,
                        center = nodeCenter
                    )
                    drawCircle(
                        color = primaryAccent.copy(alpha = 0.5f),
                        radius = maxRadius * 0.048f,
                        center = nodeCenter
                    )
                }
            }

            // 8. Luminous crystalline core sphere
            val sphereRadius = maxRadius * 0.30f * effectivePulse
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White,
                        primaryAccent.copy(alpha = 0.92f),
                        secondaryAccent.copy(alpha = 0.55f),
                        VoidBlack.copy(alpha = 0.1f)
                    ),
                    center = Offset(center.x - sphereRadius * 0.12f, center.y - sphereRadius * 0.12f),
                    radius = sphereRadius * 1.18f
                ),
                radius = sphereRadius,
                center = center
            )

            // 9. Inner bright arc highlight inside sphere
            drawArc(
                color = Color.White.copy(alpha = 0.72f),
                startAngle = 205f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(center.x - sphereRadius * 0.65f, center.y - sphereRadius * 0.65f),
                size = Size(sphereRadius * 1.3f, sphereRadius * 1.3f),
                style = Stroke(width = 3.2f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun MiniJarvisCore(
    isAnimating: Boolean = false,
    modifier: Modifier = Modifier.size(48.dp)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mini_core")
    val rot by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isAnimating) 2000 else 8000, easing = LinearEasing)
        ),
        label = "mini_rot"
    )
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(NeonCyan.copy(alpha = 0.35f), Color.Transparent),
                center = c,
                radius = r
            ),
            radius = r,
            center = c
        )
        rotate(rot, pivot = c) {
            drawArc(
                color = NeonCyan,
                startAngle = 0f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(c.x - r * 0.8f, c.y - r * 0.8f),
                size = Size(r * 1.6f, r * 1.6f),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round)
            )
            drawArc(
                color = NeonCyanBright.copy(alpha = 0.65f),
                startAngle = 180f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(c.x - r * 0.8f, c.y - r * 0.8f),
                size = Size(r * 1.6f, r * 1.6f),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round)
            )
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, NeonCyan, NeonCyanDim.copy(alpha = 0.2f)),
                center = c,
                radius = r * 0.45f
            ),
            radius = r * 0.45f,
            center = c
        )
    }
}
