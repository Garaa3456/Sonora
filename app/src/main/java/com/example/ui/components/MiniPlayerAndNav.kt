package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppTab
import com.example.model.Track
import com.example.ui.theme.LocalSonoraAccent
import com.example.ui.theme.LocalSonoraGlassTokens
import com.example.ui.theme.LocalSonoraStrings
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Compact iOS Dynamic Island–style live playback pill shown at the top center
 * on Home, Library, and Browse while music is actively playing.
 * Shows mini album artwork, subtle track tint, and live 60Hz equalizer bars; tapping expands Now Playing.
 */
@Composable
fun DynamicIslandPill(
    track: Track,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSonoraGlassTokens.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) if (tokens.isLiquid) 0.90f else 0.94f else 1f,
        animationSpec = if (tokens.isLiquid) SonoraMotionSpecs.liquidFloatSpring else SonoraMotionSpecs.floatSpring,
        label = "dynamic_island_scale"
    )
    val glowColor by animateColorAsState(
        targetValue = track.palette.accent,
        animationSpec = tween(700),
        label = "dynamic_island_glow"
    )

    Row(
        modifier = modifier
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .shadow(
                elevation = if (tokens.isDark) 18.dp else 12.dp,
                shape = CircleShape,
                ambientColor = glowColor.copy(alpha = if (tokens.isDark) 0.55f else 0.30f),
                spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.85f else 0.22f)
            )
            .liquidGlassSurface(
                tokens = tokens,
                cornerRadius = 24.dp,
                shape = CircleShape,
                usePanelSurface = true,
                tintOverride = if (tokens.isDark) Color(0xF00B0B11) else tokens.panelSurfaceColor
            )
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        glowColor.copy(alpha = if (tokens.isDark) 0.24f else 0.16f),
                        Color.Transparent,
                        glowColor.copy(alpha = if (tokens.isDark) 0.18f else 0.12f)
                    )
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(start = 7.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
            .testTag("dynamic_island_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        TrackArtwork(
            track = track,
            cornerRadius = 13.dp,
            showGlassRim = false,
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
        )

        Text(
            text = track.title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = tokens.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )

        AnimatedEqBars(
            isPlaying = isPlaying,
            barColor = glowColor,
            barWidth = 2.4.dp,
            maxBarHeight = 13.dp,
            barCount = 4
        )
    }
}

/**
 * Sleek top mini-bar banner shown when WebView background audio is actively playing
 * while the user is browsing Library, Home, Search, or Now Playing.
 */
@Composable
fun ActiveWebAudioBanner(
    title: String,
    onJumpToBrowser: () -> Unit,
    onPauseWebAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSonoraGlassTokens.current
    val strings = LocalSonoraStrings.current
    val accent = LocalSonoraAccent.current.bright
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, shape, ambientColor = accent.copy(alpha = 0.35f))
            .liquidGlassSurface(
                tokens = tokens,
                cornerRadius = 18.dp,
                shape = shape,
                usePanelSurface = true
            )
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        accent.copy(alpha = if (tokens.isDark) 0.28f else 0.16f),
                        Color.Transparent
                    )
                )
            )
            .clickable(onClick = onJumpToBrowser)
            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
            .testTag("active_web_audio_banner"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.browser_web_audio_active),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = accent
            )
            Text(
                text = title.ifBlank { strings.tabBrowser },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            onClick = onJumpToBrowser,
            shape = RoundedCornerShape(10.dp),
            color = tokens.chipSurfaceColor,
            modifier = Modifier.testTag("web_audio_banner_return")
        ) {
            Text(
                text = strings.tabBrowser,
                style = MaterialTheme.typography.labelMedium,
                color = tokens.primaryText,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
        SpringIconButton(
            icon = Icons.Rounded.Pause,
            contentDescription = stringResource(R.string.browser_pause_web),
            onClick = onPauseWebAudio,
            iconSize = 20.dp,
            tint = tokens.primaryText,
            modifier = Modifier.testTag("web_audio_banner_pause")
        )
    }
}

/**
 * Floating frosted-glass "Removed • Undo" bar shown for 4 seconds above the Mini Player / Nav Bar.
 */
@Composable
fun UndoRemovalGlassBanner(
    message: String,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSonoraGlassTokens.current
    val accent = LocalSonoraAccent.current.bright
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .shadow(12.dp, shape)
            .liquidGlassSurface(
                tokens = tokens,
                cornerRadius = 16.dp,
                shape = shape,
                usePanelSurface = true
            )
            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
            .testTag("undo_removal_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = null,
            tint = tokens.secondaryText,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = tokens.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Surface(
            onClick = onUndo,
            shape = RoundedCornerShape(10.dp),
            color = accent.copy(alpha = 0.20f),
            modifier = Modifier
                .border(0.6.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                .testTag("undo_removal_button")
        ) {
            Text(
                text = "Undo",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

/**
 * Floating Classic / Liquid Glass (iOS 26) Mini Player bar sitting directly above the bottom nav bar.
 * Features GPU-accelerated 60Hz graphicsLayer swipe translations, elastic jelly spring press bounce,
 * zero-relayout progress bar scaling, animated equalizer bars, and Close (X) dismissal.
 */
@Composable
fun FloatingMiniPlayer(
    track: Track,
    isPlaying: Boolean,
    progressFraction: Float,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSonoraGlassTokens.current
    val haptic = LocalHapticFeedback.current
    val accent = LocalSonoraAccent.current.bright
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var swipeDirection by remember { mutableIntStateOf(1) }

    val cardInteraction = remember { MutableInteractionSource() }
    val isCardPressed by cardInteraction.collectIsPressedAsState()
    val cardScaleState = animateFloatAsState(
        targetValue = if (isCardPressed) if (tokens.isLiquid) 0.965f else 0.98f else 1f,
        animationSpec = if (tokens.isLiquid) SonoraMotionSpecs.liquidFloatSpring else SonoraMotionSpecs.floatSpring,
        label = "mini_card_press_scale"
    )

    val animatedOffsetXState = animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = if (tokens.isLiquid) SonoraMotionSpecs.liquidFloatSpring else SonoraMotionSpecs.floatSpring,
        label = "mini_swipe_offset"
    )

    val tintPrimary by animateColorAsState(
        targetValue = track.palette.primary,
        animationSpec = tween(700),
        label = "mini_tint_primary"
    )
    val tintSecondary by animateColorAsState(
        targetValue = track.palette.secondary,
        animationSpec = tween(700),
        label = "mini_tint_secondary"
    )
    val shape = RoundedCornerShape(18.dp)
    val tintAlpha1 = if (tokens.isDark) {
        if (tokens.isLiquid) 0.36f else 0.28f
    } else {
        if (tokens.isLiquid) 0.16f else 0.10f
    }
    val tintAlpha2 = tintAlpha1 * 0.52f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .graphicsLayer {
                val s = cardScaleState.value
                scaleX = s
                scaleY = s
            }
            .shadow(
                elevation = if (tokens.isDark) 16.dp else 10.dp,
                shape = shape,
                ambientColor = tintSecondary.copy(alpha = if (tokens.isDark) 0.42f else 0.22f),
                spotColor = Color.Black.copy(alpha = if (tokens.isDark) 0.78f else 0.16f)
            )
            .liquidGlassSurface(
                tokens = tokens,
                cornerRadius = 18.dp,
                shape = shape,
                usePanelSurface = true
            )
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        tintPrimary.copy(alpha = tintAlpha1),
                        tintSecondary.copy(alpha = tintAlpha2),
                        Color.Transparent
                    )
                )
            )
            .pointerInput(track.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragOffsetX <= -100f -> {
                                swipeDirection = 1
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSkipNext()
                            }
                            dragOffsetX >= 100f -> {
                                swipeDirection = -1
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSkipPrevious()
                            }
                        }
                        dragOffsetX = 0f
                    },
                    onDragCancel = { dragOffsetX = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragOffsetX = (dragOffsetX + dragAmount).coerceIn(-180f, 180f)
                    }
                )
            }
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = onExpand
            )
            .testTag("mini_player_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = track,
                    transitionSpec = {
                        val dir = swipeDirection
                        (slideInHorizontally(SonoraMotionSpecs.intOffsetSpring) { it * dir / 2 } + fadeIn(tween(220)))
                            .togetherWith(
                                slideOutHorizontally(SonoraMotionSpecs.intOffsetSpring) { -it * dir / 2 } + fadeOut(tween(180))
                            )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            val offsetX = animatedOffsetXState.value
                            translationX = offsetX * 0.45f
                            alpha = (1f - (abs(offsetX) / 360f)).coerceIn(0.65f, 1f)
                        },
                    label = "mini_track_slide"
                ) { activeTrack ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.size(44.dp)) {
                            TrackArtwork(
                                track = activeTrack,
                                cornerRadius = 9.dp,
                                modifier = Modifier.size(44.dp)
                            )
                            if (isPlaying) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(3.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .padding(horizontal = 3.dp, vertical = 2.dp)
                                ) {
                                    AnimatedEqBars(
                                        isPlaying = true,
                                        barColor = accent,
                                        barWidth = 2.dp,
                                        maxBarHeight = 10.dp,
                                        barCount = 3
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeTrack.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeTrack.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = isPlaying,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                    label = "mini_play_pause_anim"
                ) { playing ->
                    SpringIconButton(
                        icon = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(if (playing) R.string.player_pause else R.string.player_play),
                        onClick = onTogglePlayPause,
                        iconSize = 26.dp,
                        tint = tokens.primaryText,
                        modifier = Modifier.testTag("mini_player_play_pause")
                    )
                }

                SpringIconButton(
                    icon = Icons.Rounded.FastForward,
                    contentDescription = stringResource(R.string.player_next),
                    onClick = {
                        swipeDirection = 1
                        onSkipNext()
                    },
                    iconSize = 22.dp,
                    tint = tokens.primaryText.copy(alpha = 0.88f),
                    modifier = Modifier.testTag("mini_player_next")
                )

                MiniPlayerCloseButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("mini_player_close")
                )
            }

            // Sleek hairline progress bar scaled purely on GPU render thread via graphicsLayer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(tokens.dividerColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .graphicsLayer {
                            scaleX = progressFraction.coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(accent.copy(alpha = 0.72f), accent)
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSonoraGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) if (tokens.isLiquid) 0.88f else 0.82f else 1f,
        animationSpec = if (tokens.isLiquid) SonoraMotionSpecs.liquidFloatSpring else SonoraMotionSpecs.floatSpring,
        label = "mini_close_scale"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isPressed) tokens.primaryText else tokens.tertiaryText,
        animationSpec = tween(140),
        label = "mini_close_tint"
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
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.mini_player_close),
            tint = iconTint,
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * Interactive iOS 26 Liquid Glass bottom navigation bar with a draggable, hold-and-slide
 * frosted capsule pill across Listen Now, Library, Browse, and Search.
 *
 * - Single tap switches tabs immediately with spring morph animation.
 * - Press-and-hold on the active pill (or horizontal drag across the bar) lifts the capsule
 *   into 1:1 GPU-tracked scrub mode with dynamic liquid stretch, boundary tick haptics,
 *   live hovered-tab highlighting, and elastic spring snap on release.
 */
@Composable
fun GlassBottomNavigationBar(
    selectedTab: AppTab,
    isWebAudioActive: Boolean = false,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSonoraGlassTokens.current
    val strings = LocalSonoraStrings.current
    val accent = LocalSonoraAccent.current.bright
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current
    val scope = rememberCoroutineScope()

    val tabs = remember { listOf(AppTab.HOME, AppTab.LIBRARY, AppTab.BROWSER, AppTab.SEARCH) }
    val currentSelectedTab by rememberUpdatedState(selectedTab)
    val currentOnSelectTab by rememberUpdatedState(onSelectTab)
    val currentIsLiquid by rememberUpdatedState(tokens.isLiquid)

    val pillIndex = remember { Animatable(selectedTab.ordinal.toFloat()) }
    var isScrubbing by remember { mutableStateOf(false) }
    var hoveredTabIndex by remember { mutableIntStateOf(selectedTab.ordinal) }
    var pressedTabIndex by remember { mutableIntStateOf(-1) }
    var dragVelocityStretch by remember { mutableFloatStateOf(0f) }

    // Keep pill synced whenever selectedTab changes via tap or external navigation
    LaunchedEffect(selectedTab, isScrubbing) {
        if (!isScrubbing) {
            hoveredTabIndex = selectedTab.ordinal
            val spec = if (currentIsLiquid) {
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            } else {
                SonoraMotionSpecs.floatSpring
            }
            pillIndex.animateTo(
                targetValue = selectedTab.ordinal.toFloat(),
                animationSpec = spec
            )
        }
    }

    // Smooth GPU-driven liquid lift & elastic stretch states
    val scrubLiftState = animateFloatAsState(
        targetValue = if (isScrubbing) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "nav_pill_scrub_lift"
    )
    val velocityStretchState = animateFloatAsState(
        targetValue = if (isScrubbing) dragVelocityStretch else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "nav_pill_velocity_stretch"
    )

    val outerShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    val highlightedIndex = if (isScrubbing) hoveredTabIndex else selectedTab.ordinal

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(
                tokens = tokens,
                cornerRadius = 26.dp,
                shape = outerShape,
                usePanelSurface = true,
                borderWidth = 0.8.dp
            )
            .navigationBarsPadding()
            .testTag("bottom_nav_bar")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            val tabCount = tabs.size
            val slotWidthDp = maxWidth / tabCount
            val slotWidthPx = with(density) { slotWidthDp.toPx() }.coerceAtLeast(1f)
            val maxIndexF = (tabCount - 1).toFloat()
            val pillShape = RoundedCornerShape(24.dp)
            val touchSlopPx = viewConfig.touchSlop

            // Unified gesture layer: instant single-tap + hold-and-slide / horizontal scrub
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(slotWidthPx, tabCount) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downSlot = (down.position.x / slotWidthPx)
                                .toInt()
                                .coerceIn(0, tabCount - 1)
                            val isDownOnActive = downSlot == currentSelectedTab.ordinal
                            val startX = down.position.x
                            val startY = down.position.y
                            pressedTabIndex = downSlot

                            var scrubbing = false
                            var lastCrossedSlot = currentSelectedTab.ordinal
                            var prevX = startX
                            var endedCleanly = false
                            var tapCancelled = false

                            // 1) If pressing the active pill, allow quick hold (~140ms) to lift into scrub mode
                            if (isDownOnActive) {
                                val holdCompleted = withTimeoutOrNull(145L) {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null || !change.pressed) {
                                            endedCleanly = true
                                            return@withTimeoutOrNull false
                                        }
                                        val dx = change.position.x - startX
                                        val dy = change.position.y - startY
                                        if (abs(dx) > touchSlopPx * 0.65f && abs(dx) >= abs(dy) * 0.7f) {
                                            change.consume()
                                            scrubbing = true
                                            return@withTimeoutOrNull true
                                        }
                                        if (abs(dy) > touchSlopPx * 1.4f && abs(dy) > abs(dx) * 1.4f) {
                                            // User intentionally scrolling vertically outside bar
                                            tapCancelled = true
                                            endedCleanly = true
                                            return@withTimeoutOrNull false
                                        }
                                    }
                                }
                                if (holdCompleted == null) {
                                    // Hold threshold reached while finger still down on active pill!
                                    scrubbing = true
                                }
                            }

                            if (scrubbing) {
                                isScrubbing = true
                                hoveredTabIndex = downSlot
                                lastCrossedSlot = downSlot
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }

                            // 2) Continue tracking drag / release
                            if (!endedCleanly) {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null || !change.pressed) {
                                        if (change != null && scrubbing) {
                                            change.consume()
                                        }
                                        break
                                    }

                                    val curX = change.position.x
                                    val curY = change.position.y

                                    if (!scrubbing) {
                                        val dx = curX - startX
                                        val dy = curY - startY
                                        if (abs(dx) > touchSlopPx * 0.75f && abs(dx) >= abs(dy) * 0.75f) {
                                            scrubbing = true
                                            isScrubbing = true
                                            val initialTarget = ((curX - slotWidthPx * 0.5f) / slotWidthPx)
                                                .coerceIn(0f, maxIndexF)
                                            lastCrossedSlot = initialTarget.roundToInt().coerceIn(0, tabCount - 1)
                                            hoveredTabIndex = lastCrossedSlot
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            scope.launch { pillIndex.snapTo(initialTarget) }
                                            change.consume()
                                        } else if (abs(dy) > touchSlopPx * 1.5f) {
                                            // Cancel tap if finger drifts vertically away
                                            tapCancelled = true
                                            pressedTabIndex = -1
                                            break
                                        }
                                    }

                                    if (scrubbing) {
                                        // Consume pointer so parent/page vertical scrolling never fights horizontal scrub
                                        change.consume()
                                        val targetIdx = ((curX - slotWidthPx * 0.5f) / slotWidthPx)
                                            .coerceIn(0f, maxIndexF)
                                        val deltaPx = curX - prevX
                                        dragVelocityStretch = (abs(deltaPx) / slotWidthPx * 0.55f)
                                            .coerceIn(0f, 0.14f)
                                        prevX = curX

                                        scope.launch { pillIndex.snapTo(targetIdx) }

                                        val nearestSlot = targetIdx.roundToInt().coerceIn(0, tabCount - 1)
                                        if (nearestSlot != lastCrossedSlot) {
                                            lastCrossedSlot = nearestSlot
                                            hoveredTabIndex = nearestSlot
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                            }

                            // 3) Release: settle with elastic spring physics & commit deferred tab switch
                            dragVelocityStretch = 0f
                            pressedTabIndex = -1
                            if (scrubbing) {
                                val finalSlot = lastCrossedSlot.coerceIn(0, tabCount - 1)
                                val targetTab = tabs[finalSlot]
                                isScrubbing = false
                                hoveredTabIndex = finalSlot
                                if (targetTab != currentSelectedTab) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnSelectTab(targetTab)
                                }
                                scope.launch {
                                    pillIndex.animateTo(
                                        targetValue = finalSlot.toFloat(),
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            } else if (!tapCancelled && downSlot in tabs.indices) {
                                // Instant single-tap switch
                                val tappedTab = tabs[downSlot]
                                if (tappedTab != currentSelectedTab) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnSelectTab(tappedTab)
                                }
                            }
                        }
                    }
                    .testTag("nav_bar_scrub_surface")
            ) {
                // Floating Draggable Liquid Glass Capsule Pill (100% GPU graphicsLayer translation/scale/shadow)
                Box(
                    modifier = Modifier
                        .width(slotWidthDp)
                        .height(52.dp)
                        .padding(horizontal = 4.dp)
                        .graphicsLayer {
                            val currentIdx = pillIndex.value.coerceIn(0f, maxIndexF)
                            val settleDistance = abs(currentIdx - highlightedIndex.toFloat())
                            val lift = scrubLiftState.value
                            val velStretch = velocityStretchState.value
                            val motionStretch = if (tokens.isLiquid) {
                                (settleDistance * 0.20f).coerceAtMost(0.16f)
                            } else {
                                0f
                            }
                            // Subtle liquid stretch (wider horizontally, gently cushioned vertically) + lift on hold/drag
                            val totalScaleX = 1f + (lift * 0.06f) + velStretch + motionStretch
                            val totalScaleY = 1f + (lift * 0.04f) - (velStretch * 0.35f) - (motionStretch * 0.22f)

                            // Clamp translation so even when slightly stretched, pill stays cleanly inside bar edges
                            val halfExtraW = ((totalScaleX - 1f).coerceAtLeast(0f) * slotWidthPx) * 0.5f
                            val rawTx = currentIdx * slotWidthPx
                            val maxTx = (maxIndexF * slotWidthPx - halfExtraW).coerceAtLeast(0f)
                            translationX = rawTx.coerceIn(halfExtraW.coerceAtMost(maxTx), maxTx)
                            scaleX = totalScaleX
                            scaleY = totalScaleY
                            shadowElevation = (if (tokens.isDark) 10.dp.toPx() else 6.dp.toPx()) + (lift * 10.dp.toPx())
                            shape = pillShape
                            clip = false
                            ambientShadowColor = accent.copy(alpha = if (tokens.isDark) 0.45f else 0.24f)
                            spotShadowColor = Color.Black.copy(alpha = if (tokens.isDark) 0.72f else 0.18f)
                        }
                        .clip(pillShape)
                        .background(
                            Brush.verticalGradient(
                                colors = if (tokens.isDark) {
                                    listOf(
                                        accent.copy(alpha = if (isScrubbing) 0.34f else if (tokens.isLiquid) 0.27f else 0.19f),
                                        accent.copy(alpha = if (isScrubbing) 0.16f else 0.10f),
                                        Color.White.copy(alpha = if (tokens.isLiquid) 0.10f else 0.07f)
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = if (isScrubbing) 0.96f else 0.90f),
                                        accent.copy(alpha = if (isScrubbing) 0.20f else if (tokens.isLiquid) 0.14f else 0.10f)
                                    )
                                }
                            )
                        )
                        .drawBehind {
                            if (tokens.isLiquid && size.width > 0f && size.height > 0f) {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = if (tokens.isDark) 0.18f else 0.55f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.22f, size.height * 0.10f),
                                        radius = size.width * 0.85f
                                    )
                                )
                            }
                        }
                        .border(
                            width = if (tokens.isLiquid || isScrubbing) 1.dp else 0.7.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    if (tokens.isDark) Color.White.copy(alpha = if (isScrubbing) 0.42f else 0.28f) else Color.White.copy(alpha = 0.92f),
                                    accent.copy(alpha = if (isScrubbing) 0.48f else 0.30f),
                                    tokens.specularBottomRight
                                )
                            ),
                            shape = pillShape
                        )
                        .glassTopHighlight(
                            cornerInset = 14.dp,
                            highlightAlpha = if (tokens.isDark) {
                                if (isScrubbing) 0.34f else 0.24f
                            } else {
                                0.88f
                            }
                        )
                        .testTag("liquid_nav_pill")
                )

                // 4 Navigation Tab Slots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomNavTabItem(
                        label = strings.tabHome,
                        icon = if (highlightedIndex == 0) Icons.Rounded.PlayCircle else Icons.Outlined.PlayCircle,
                        isHighlighted = highlightedIndex == 0,
                        isHoveredDuringScrub = isScrubbing && hoveredTabIndex == 0,
                        isPressed = pressedTabIndex == 0 && !isScrubbing,
                        onAccessibilityClick = { onSelectTab(AppTab.HOME) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_tab_home")
                    )

                    BottomNavTabItem(
                        label = strings.tabLibrary,
                        icon = if (highlightedIndex == 1) Icons.Rounded.LibraryMusic else Icons.Outlined.LibraryMusic,
                        isHighlighted = highlightedIndex == 1,
                        isHoveredDuringScrub = isScrubbing && hoveredTabIndex == 1,
                        isPressed = pressedTabIndex == 1 && !isScrubbing,
                        onAccessibilityClick = { onSelectTab(AppTab.LIBRARY) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_tab_library")
                    )

                    BottomNavTabItem(
                        label = strings.tabBrowser,
                        icon = if (highlightedIndex == 2) Icons.Rounded.Public else Icons.Outlined.Public,
                        isHighlighted = highlightedIndex == 2,
                        isHoveredDuringScrub = isScrubbing && hoveredTabIndex == 2,
                        isPressed = pressedTabIndex == 2 && !isScrubbing,
                        showActiveDot = isWebAudioActive,
                        onAccessibilityClick = { onSelectTab(AppTab.BROWSER) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_tab_browser")
                    )

                    BottomNavTabItem(
                        label = strings.tabSearch,
                        icon = Icons.Rounded.Search,
                        isHighlighted = highlightedIndex == 3,
                        isHoveredDuringScrub = isScrubbing && hoveredTabIndex == 3,
                        isPressed = pressedTabIndex == 3 && !isScrubbing,
                        onAccessibilityClick = { onSelectTab(AppTab.SEARCH) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_tab_search")
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNavTabItem(
    label: String,
    icon: ImageVector,
    isHighlighted: Boolean,
    isHoveredDuringScrub: Boolean,
    isPressed: Boolean,
    showActiveDot: Boolean = false,
    onAccessibilityClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSonoraGlassTokens.current
    val accent = LocalSonoraAccent.current.bright

    val targetScale = when {
        isHoveredDuringScrub -> 1.11f
        isPressed -> if (tokens.isLiquid) 0.90f else 0.93f
        isHighlighted -> 1.04f
        else -> 1f
    }

    val scaleState = animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (tokens.isLiquid) SonoraMotionSpecs.liquidFloatSpring else SonoraMotionSpecs.floatSpring,
        label = "nav_tab_scale"
    )
    val tint by animateColorAsState(
        targetValue = if (isHighlighted) accent else tokens.secondaryText,
        animationSpec = tween(160),
        label = "nav_tab_tint"
    )

    Column(
        modifier = modifier
            .height(52.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                selected = isHighlighted
                onClick(label = label) {
                    onAccessibilityClick()
                    true
                }
            }
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(23.dp)
            )
            if (showActiveDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accent)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.5.sp,
            fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
