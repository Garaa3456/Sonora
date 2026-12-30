package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalSonoraGlassTokens
import com.example.ui.theme.SonoraGlassTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Shared 60Hz hardware-accelerated spring specifications for iOS Classic & Liquid Glass (iOS 26) motion.
 */
object SonoraMotionSpecs {
    fun <T> fluidSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> liquidSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> styleSpring(isLiquid: Boolean): SpringSpec<T> =
        if (isLiquid) liquidSpring() else fluidSpring()

    val floatSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val liquidFloatSpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val intOffsetSpring: SpringSpec<IntOffset> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

/**
 * True iOS glassmorphism 1px top inner specular highlight (`rgba(255,255,255,0.15)` in dark,
 * crisp pearl white in light) so frosted-glass bars, buttons, and modals look crisp and layered.
 */
fun Modifier.glassTopHighlight(
    cornerInset: Dp = 14.dp,
    highlightAlpha: Float = 0.15f
): Modifier = this.drawWithContent {
    drawContent()
    if (size.width <= 2f || size.height <= 2f) return@drawWithContent
    val insetPx = cornerInset.toPx().coerceAtMost(size.width * 0.25f)
    drawLine(
        brush = Brush.horizontalGradient(
            0.0f to Color.Transparent,
            0.12f to Color.White.copy(alpha = highlightAlpha),
            0.50f to Color.White.copy(alpha = (highlightAlpha * 1.3f).coerceAtMost(0.95f)),
            0.88f to Color.White.copy(alpha = highlightAlpha),
            1.0f to Color.Transparent
        ),
        start = Offset(insetPx, 0.5f),
        end = Offset(size.width - insetPx, 0.5f),
        strokeWidth = 1f
    )
}

/**
 * Adaptive Classic / Liquid Glass (iOS 26) surface modifier with specular directional rim,
 * subtle top-left curved refractive sheen in Liquid mode, and Clear/Balanced/Frosted tinting.
 */
fun Modifier.liquidGlassSurface(
    tokens: SonoraGlassTokens,
    cornerRadius: Dp = 20.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    usePanelSurface: Boolean = false,
    tintOverride: Color? = null,
    borderWidth: Dp = if (tokens.isLiquid) 1.dp else 0.85.dp
): Modifier {
    val fill = tintOverride ?: if (usePanelSurface) tokens.panelSurfaceColor else tokens.glassSurfaceColor
    val rimBrush = if (tokens.isLiquid) {
        Brush.linearGradient(
            0.0f to tokens.specularTopLeft,
            0.42f to tokens.specularTopLeft.copy(alpha = tokens.specularTopLeft.alpha * 0.45f),
            1.0f to tokens.specularBottomRight
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(tokens.specularTopLeft, tokens.specularBottomRight)
        )
    }

    return this
        .clip(shape)
        .background(fill)
        .drawWithContent {
            if (tokens.isLiquid && size.width > 0f && size.height > 0f) {
                // Curved refractive sheen from upper-left edge
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = tokens.sheenAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.16f, 0f),
                        radius = size.width.coerceAtLeast(size.height) * 0.85f
                    )
                )
            }
            drawContent()
            if (size.width > 4f && size.height > 4f) {
                val insetPx = (cornerRadius.toPx() * 0.65f).coerceAtMost(size.width * 0.22f)
                val topAlpha = if (tokens.isDark) {
                    if (tokens.isLiquid) 0.24f else 0.15f
                } else {
                    if (tokens.isLiquid) 0.85f else 0.55f
                }
                drawLine(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Transparent,
                        0.15f to Color.White.copy(alpha = topAlpha),
                        0.50f to Color.White.copy(alpha = (topAlpha * 1.2f).coerceAtMost(0.95f)),
                        0.85f to Color.White.copy(alpha = topAlpha),
                        1.0f to Color.Transparent
                    ),
                    start = Offset(insetPx, 0.75f),
                    end = Offset(size.width - insetPx, 0.75f),
                    strokeWidth = 1f
                )
            }
        }
        .border(width = borderWidth, brush = rimBrush, shape = shape)
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}

fun formatRemainingDuration(positionMs: Long, durationMs: Long): String {
    val remaining = (durationMs - positionMs).coerceAtLeast(0L)
    return "-${formatDuration(remaining)}"
}

fun formatListeningTime(ms: Long): String {
    val totalMinutes = (ms.coerceAtLeast(0L) / 60_000L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours > 0L -> "${hours}h ${minutes}m"
        totalMinutes > 0L -> "${totalMinutes} min"
        ms > 0L -> "${(ms / 1000L).coerceAtLeast(1L)} sec"
        else -> "0 min"
    }
}

/**
 * Crisp iOS-style pressable icon button with GPU-accelerated graphicsLayer spring scale bounce,
 * adaptive Liquid Glass elastic jelly squish (0.90f -> 1.0f), and guaranteed 48dp minimum touch target.
 */
@Composable
fun SpringIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 28.dp,
    tint: Color = Color.White,
    backgroundColor: Color = Color.Transparent,
    pressedScale: Float? = null
) {
    val tokens = LocalSonoraGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val resolvedPressedScale = pressedScale ?: if (tokens.isLiquid) 0.90f else 0.85f

    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) resolvedPressedScale else 1f,
        animationSpec = if (tokens.isLiquid) SonoraMotionSpecs.liquidFloatSpring else SonoraMotionSpecs.floatSpring,
        label = "spring_icon_scale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Authentic iOS Apple Music thin capsule slider that smoothly thickens when touched or dragged.
 * Animates track thickness and fill alpha purely in the Canvas draw phase so scrubbing runs
 * at a locked 60fps without triggering layout re-measurement.
 */
@Composable
fun IosCapsuleSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    idleTrackHeight: Dp = 6.dp,
    activeTrackHeight: Dp = 12.dp,
    activeColor: Color = Color.White.copy(alpha = 0.92f),
    inactiveColor: Color = Color.White.copy(alpha = 0.22f),
    loopStartFraction: Float? = null,
    loopEndFraction: Float? = null,
    loopAccentColor: Color = Color(0xFFFF375F)
) {
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(value) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    val displayedValue = if (isDragging) dragFraction else value.coerceIn(0f, 1f)

    val thicknessFractionState = animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = SonoraMotionSpecs.floatSpring,
        label = "capsule_slider_thickness"
    )

    val fillAlphaState = animateFloatAsState(
        targetValue = if (isDragging) 1f else 0.86f,
        animationSpec = SonoraMotionSpecs.floatSpring,
        label = "capsule_slider_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { size ->
                if (size.width > 0) trackWidthPx = size.width.toFloat()
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange(fraction)
                    onValueChangeFinished?.invoke()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val fraction = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                        dragFraction = fraction
                        onValueChange(fraction)
                    },
                    onDragEnd = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val fraction = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                        dragFraction = fraction
                        onValueChange(fraction)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(activeTrackHeight)
        ) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val idlePx = idleTrackHeight.toPx()
            val activePx = activeTrackHeight.toPx()
            val t = thicknessFractionState.value.coerceIn(0f, 1.15f)
            val currentHeight = (idlePx + (activePx - idlePx) * t).coerceIn(2f, size.height)
            val topY = (size.height - currentHeight) / 2f
            val radius = currentHeight / 2f
            val corner = CornerRadius(radius, radius)

            // Background capsule track
            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(0f, topY),
                size = Size(size.width, currentHeight),
                cornerRadius = corner
            )

            // Optional A-B Loop highlighted span
            if (loopStartFraction != null && loopEndFraction != null && loopEndFraction > loopStartFraction) {
                val startX = (size.width * loopStartFraction.coerceIn(0f, 1f))
                val endX = (size.width * loopEndFraction.coerceIn(0f, 1f))
                drawRoundRect(
                    color = loopAccentColor.copy(alpha = 0.42f),
                    topLeft = Offset(startX, topY),
                    size = Size((endX - startX).coerceAtLeast(4f), currentHeight),
                    cornerRadius = corner
                )
            }

            // Active filled capsule
            val fillWidth = (size.width * displayedValue).coerceIn(0f, size.width)
            if (fillWidth > 0f) {
                val fillAlpha = fillAlphaState.value.coerceIn(0f, 1f)
                drawRoundRect(
                    color = activeColor.copy(alpha = activeColor.alpha * fillAlpha),
                    topLeft = Offset(0f, topY),
                    size = Size(fillWidth.coerceAtLeast(currentHeight.coerceAtMost(size.width)), currentHeight),
                    cornerRadius = corner
                )
            }

            // Optional A / B point indicator pips
            loopStartFraction?.let { fracA ->
                val xA = (size.width * fracA.coerceIn(0f, 1f)).coerceIn(3f, size.width - 3f)
                drawRoundRect(
                    color = loopAccentColor,
                    topLeft = Offset(xA - 1.5.dp.toPx(), (topY - 2.dp.toPx()).coerceAtLeast(0f)),
                    size = Size(3.dp.toPx(), (currentHeight + 4.dp.toPx()).coerceAtMost(size.height)),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
            loopEndFraction?.let { fracB ->
                val xB = (size.width * fracB.coerceIn(0f, 1f)).coerceIn(3f, size.width - 3f)
                drawRoundRect(
                    color = loopAccentColor,
                    topLeft = Offset(xB - 1.5.dp.toPx(), (topY - 2.dp.toPx()).coerceAtLeast(0f)),
                    size = Size(3.dp.toPx(), (currentHeight + 4.dp.toPx()).coerceAtMost(size.height)),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        }
    }
}

/**
 * Interactive vertical-bar Live Waveform Scrubber for Now Playing.
 * Played bars glow in the active accent color; unplayed bars remain muted translucent white.
 * Draws completely inside the Canvas draw phase for locked 60fps scrubbing & playback animation.
 */
@Composable
fun IosWaveformSlider(
    trackId: String,
    value: Float,
    isPlaying: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFFFF375F),
    inactiveColor: Color = Color.White.copy(alpha = 0.28f),
    loopStartFraction: Float? = null,
    loopEndFraction: Float? = null
) {
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(value) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    val displayedValue = if (isDragging) dragFraction else value.coerceIn(0f, 1f)

    val barHeights = remember(trackId) {
        val seed = abs(trackId.hashCode())
        List(44) { index ->
            val t = index / 43f
            val envelope = 0.32f + 0.68f * sin(t * PI).toFloat()
            val harmonic1 = sin((index * 0.72f + (seed % 17))).toFloat() * 0.25f
            val harmonic2 = sin((index * 1.48f + (seed % 31))).toFloat() * 0.18f
            (envelope * 0.72f + abs(harmonic1) + abs(harmonic2)).coerceIn(0.20f, 1.0f)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "waveform_pulse")
    val pulsePhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveform_phase"
    )

    val dragScaleState = animateFloatAsState(
        targetValue = if (isDragging) 1.12f else 1.0f,
        animationSpec = SonoraMotionSpecs.floatSpring,
        label = "waveform_drag_scale"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .onSizeChanged { size ->
                if (size.width > 0) trackWidthPx = size.width.toFloat()
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onValueChange(fraction)
                    onValueChangeFinished?.invoke()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val fraction = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                        dragFraction = fraction
                        onValueChange(fraction)
                    },
                    onDragEnd = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val fraction = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                        dragFraction = fraction
                        onValueChange(fraction)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val barCount = barHeights.size
            val slotWidth = size.width / barCount.toFloat()
            val barWidth = (slotWidth * 0.56f).coerceIn(2.2.dp.toPx(), 4.5.dp.toPx())
            val maxBarHeight = size.height * 0.92f
            val centerY = size.height / 2f
            val pulsePhase = pulsePhaseState.value
            val dragBoost = dragScaleState.value

            // Optional A-B Loop span glow behind bars
            if (loopStartFraction != null && loopEndFraction != null && loopEndFraction > loopStartFraction) {
                val startX = size.width * loopStartFraction.coerceIn(0f, 1f)
                val endX = size.width * loopEndFraction.coerceIn(0f, 1f)
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.16f),
                    topLeft = Offset(startX, 0f),
                    size = Size((endX - startX).coerceAtLeast(4f), size.height),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }

            for (i in 0 until barCount) {
                val barCenterFrac = (i + 0.5f) / barCount.toFloat()
                val isPlayed = barCenterFrac <= displayedValue
                val distanceToHead = abs(barCenterFrac - displayedValue)
                val isNearHead = distanceToHead < (2.5f / barCount.toFloat())

                val liveRipple = if (isPlaying && isPlayed) {
                    1f + 0.12f * sin(pulsePhase + i * 0.55f).toFloat()
                } else {
                    1f
                }
                val headBump = if (isNearHead) dragBoost else 1f
                val h = (barHeights[i] * maxBarHeight * liveRipple * headBump)
                    .coerceIn(4.dp.toPx(), size.height)

                val x = i * slotWidth + (slotWidth - barWidth) / 2f
                val topY = centerY - h / 2f
                val radius = barWidth / 2f

                val barColor = when {
                    isNearHead && isPlayed -> Color.White.copy(alpha = 0.98f)
                    isPlayed -> accentColor.copy(alpha = 0.95f)
                    else -> inactiveColor
                }

                // Soft glow under active played bars
                if (isPlayed) {
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.22f),
                        topLeft = Offset(x - 1.dp.toPx(), (topY - 1.dp.toPx()).coerceAtLeast(0f)),
                        size = Size(barWidth + 2.dp.toPx(), (h + 2.dp.toPx()).coerceAtMost(size.height)),
                        cornerRadius = CornerRadius(radius + 1f, radius + 1f)
                    )
                }

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x, topY),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(radius, radius)
                )
            }

            // A / B loop markers
            loopStartFraction?.let { fracA ->
                val xA = (size.width * fracA.coerceIn(0f, 1f)).coerceIn(2f, size.width - 2f)
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(xA - 1.dp.toPx(), 0f),
                    size = Size(2.dp.toPx(), size.height),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
            loopEndFraction?.let { fracB ->
                val xB = (size.width * fracB.coerceIn(0f, 1f)).coerceIn(2f, size.width - 2f)
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(xB - 1.dp.toPx(), 0f),
                    size = Size(2.dp.toPx(), size.height),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        }
    }
}
