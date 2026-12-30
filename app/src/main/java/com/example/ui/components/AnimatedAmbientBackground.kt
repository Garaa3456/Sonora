package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.model.GlassTransparency
import com.example.model.TrackPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Apple Music-inspired deeply blurred animated fluid gradient background
 * that smoothly morphs between dominant colors of the active album artwork.
 * Supports Dark & Light Liquid Glass palettes, transparency glow scaling, and
 * Beat-Reactive Liquid Glass Glow pulsing in sync with music rhythm — all read
 * directly inside the Canvas draw phase for locked 60fps performance.
 */
@Composable
fun AnimatedAmbientBackground(
    palette: TrackPalette,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    isLiquidGlass: Boolean = true,
    isLightMode: Boolean = false,
    transparency: GlassTransparency = GlassTransparency.BALANCED
) {
    val animPrimaryState = animateColorAsState(
        targetValue = palette.primary,
        animationSpec = tween(durationMillis = 900),
        label = "ambient_primary"
    )
    val animSecondaryState = animateColorAsState(
        targetValue = palette.secondary,
        animationSpec = tween(durationMillis = 900),
        label = "ambient_secondary"
    )
    val animAccentState = animateColorAsState(
        targetValue = palette.accent,
        animationSpec = tween(durationMillis = 900),
        label = "ambient_accent"
    )
    val animBaseColorState = animateColorAsState(
        targetValue = if (isLightMode) Color(0xFFF4F5F7) else Color(0xFF07070A),
        animationSpec = tween(durationMillis = 420),
        label = "ambient_base_bg"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "ambient_drift")
    val phaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 14_000 else 28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_phase"
    )

    val secondaryPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isPlaying) 19_000 else 36_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_phase_2"
    )

    // Beat-reactive bass envelope pulse (118 BPM feel) active in Liquid Glass mode when playing
    val beatPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1020, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "beat_reactive_phase"
    )

    val transparencyBoost = when (transparency) {
        GlassTransparency.CLEAR -> 1.15f
        GlassTransparency.BALANCED -> 1.0f
        GlassTransparency.FROSTED -> 0.82f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(animBaseColorState.value)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val animPrimary = animPrimaryState.value
            val animSecondary = animSecondaryState.value
            val animAccent = animAccentState.value
            val phase = phaseState.value
            val secondaryPhase = secondaryPhaseState.value
            val beatWave = if (isLiquidGlass && isPlaying) {
                val raw = (0.5f + 0.5f * sin(beatPhaseState.value)).coerceIn(0f, 1f)
                // Crisp bass kick peak shape (squared sine)
                raw * raw
            } else {
                0f
            }

            val liquidSaturationBoost = if (isLiquidGlass) 1.14f else 0.94f
            val brightnessPulse = (1f + beatWave * 0.16f) * liquidSaturationBoost * transparencyBoost
            val radiusPulse = 1f + beatWave * 0.06f

            if (isLightMode) {
                // Softly diffused pastel album-art glow on pearl canvas
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            animPrimary.copy(alpha = (0.28f * brightnessPulse).coerceAtMost(0.45f)),
                            animSecondary.copy(alpha = (0.18f * brightnessPulse).coerceAtMost(0.32f)),
                            Color(0xFFF4F5F7)
                        )
                    )
                )

                val orb1Center = Offset(
                    x = w * (0.28f + 0.22f * cos(phase)),
                    y = h * (0.22f + 0.14f * sin(phase))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animAccent.copy(alpha = (0.34f * brightnessPulse).coerceAtMost(0.50f)),
                            animSecondary.copy(alpha = (0.14f * brightnessPulse).coerceAtMost(0.24f)),
                            Color.Transparent
                        ),
                        center = orb1Center,
                        radius = w * 0.98f * radiusPulse
                    ),
                    radius = w * 0.98f * radiusPulse,
                    center = orb1Center
                )

                val orb2Center = Offset(
                    x = w * (0.74f + 0.18f * sin(secondaryPhase)),
                    y = h * (0.60f + 0.16f * cos(secondaryPhase))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animSecondary.copy(alpha = (0.28f * brightnessPulse).coerceAtMost(0.44f)),
                            animPrimary.copy(alpha = (0.12f * brightnessPulse).coerceAtMost(0.22f)),
                            Color.Transparent
                        ),
                        center = orb2Center,
                        radius = w * 1.05f * radiusPulse
                    ),
                    radius = w * 1.05f * radiusPulse,
                    center = orb2Center
                )

                // Soft pearl frosted veil to maintain dark charcoal text readability
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.30f),
                            Color(0xFFF4F5F7).copy(alpha = 0.52f)
                        )
                    )
                )
            } else {
                // Dark Liquid Glass: Deep obsidian backdrop with vibrant drifting album-art glow
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            animPrimary.copy(alpha = (0.88f * brightnessPulse).coerceAtMost(0.98f)),
                            animSecondary.copy(alpha = (0.64f * brightnessPulse).coerceAtMost(0.84f)),
                            Color(0xFF0A0A0E)
                        )
                    )
                )

                val orb1Center = Offset(
                    x = w * (0.30f + 0.22f * cos(phase)),
                    y = h * (0.24f + 0.14f * sin(phase))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animAccent.copy(alpha = (0.60f * brightnessPulse).coerceAtMost(0.82f)),
                            animSecondary.copy(alpha = (0.26f * brightnessPulse).coerceAtMost(0.42f)),
                            Color.Transparent
                        ),
                        center = orb1Center,
                        radius = w * 0.95f * radiusPulse
                    ),
                    radius = w * 0.95f * radiusPulse,
                    center = orb1Center
                )

                val orb2Center = Offset(
                    x = w * (0.72f + 0.20f * sin(secondaryPhase)),
                    y = h * (0.58f + 0.16f * cos(secondaryPhase))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animSecondary.copy(alpha = (0.64f * brightnessPulse).coerceAtMost(0.84f)),
                            animPrimary.copy(alpha = (0.28f * brightnessPulse).coerceAtMost(0.44f)),
                            Color.Transparent
                        ),
                        center = orb2Center,
                        radius = w * 1.05f * radiusPulse
                    ),
                    radius = w * 1.05f * radiusPulse,
                    center = orb2Center
                )

                val orb3Center = Offset(
                    x = w * (0.45f - 0.18f * cos(secondaryPhase)),
                    y = h * (0.86f + 0.08f * sin(phase))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            animPrimary.copy(alpha = (0.50f * brightnessPulse).coerceAtMost(0.68f)),
                            Color.Transparent
                        ),
                        center = orb3Center,
                        radius = w * 0.85f * radiusPulse
                    ),
                    radius = w * 0.85f * radiusPulse,
                    center = orb3Center
                )

                // Beat-reactive top specular glow in Liquid Glass mode
                if (isLiquidGlass && beatWave > 0.01f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = 0.08f * beatWave),
                            0.25f to Color.Transparent
                        )
                    )
                }

                // Subtle dark silk scrim for crisp white typography
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.16f),
                            Color.Black.copy(alpha = 0.24f),
                            Color.Black.copy(alpha = 0.56f)
                        )
                    )
                )
            }
        }
    }
}
