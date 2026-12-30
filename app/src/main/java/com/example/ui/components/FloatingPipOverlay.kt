package com.example.ui.components

import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.browser.BackgroundWebView
import com.example.browser.BrowserSessionManager
import com.example.browser.BrowserUiState
import com.example.model.Track
import com.example.ui.theme.LocalSonoraAccent
import com.example.ui.theme.LocalSonoraGlassTokens
import com.example.ui.theme.ObsidianBlack
import kotlinx.coroutines.launch

enum class FloatingOverlayMode {
    NONE,
    MUSIC,
    WEB_VIDEO
}

/**
 * Floating, freely draggable, edge-snapping iOS 26 Liquid Glass PiP Mini-Overlay
 * supporting both native Music playback and live Web Player video/audio streams.
 */
@Composable
fun FloatingPipOverlay(
    mode: FloatingOverlayMode,
    currentTrack: Track?,
    isMusicPlaying: Boolean,
    browserState: BrowserUiState,
    webViewProvider: () -> BackgroundWebView,
    bottomClearance: Dp,
    onToggleMusicPlayPause: () -> Unit,
    onToggleWebPlayPause: () -> Unit,
    onExpandMusic: () -> Unit,
    onExpandWeb: () -> Unit,
    onEnterSystemPip: () -> Unit,
    onCloseOverlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visible = when (mode) {
        FloatingOverlayMode.NONE -> false
        FloatingOverlayMode.MUSIC -> currentTrack != null
        FloatingOverlayMode.WEB_VIDEO -> browserState.currentUrl.isNotBlank()
    }

    val tokens = LocalSonoraGlassTokens.current
    val accent = LocalSonoraAccent.current.primary
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }

        val cardWidthDp = if (mode == FloatingOverlayMode.WEB_VIDEO) 218.dp else 232.dp
        val cardApproxHeightDp = if (mode == FloatingOverlayMode.WEB_VIDEO) 174.dp else 94.dp

        val marginPx = with(density) { 12.dp.toPx() }
        val topSafePx = with(density) { 14.dp.toPx() }
        val bottomSafePx = with(density) { (bottomClearance + 14.dp).toPx() }
        val cardWidthPx = with(density) { cardWidthDp.toPx() }
        val cardHeightPx = with(density) { cardApproxHeightDp.toPx() }

        val minX = marginPx
        val maxX = (containerWidthPx - cardWidthPx - marginPx).coerceAtLeast(minX)
        val minY = topSafePx
        val maxY = (containerHeightPx - cardHeightPx - bottomSafePx).coerceAtLeast(minY)

        // Default resting corner: bottom-right above the dock
        val offsetX = remember { Animatable(maxX) }
        val offsetY = remember { Animatable(maxY) }
        var hasInitializedPosition by remember { mutableStateOf(false) }
        var isDragging by remember { mutableStateOf(false) }

        LaunchedEffect(visible, maxX, maxY) {
            if (!hasInitializedPosition && maxX >= minX && maxY >= minY) {
                offsetX.snapTo(maxX)
                offsetY.snapTo(maxY)
                hasInitializedPosition = true
            } else if (visible) {
                // Keep within updated bounds when switching orientation or overlay mode
                val clampedX = offsetX.value.coerceIn(minX, maxX)
                val clampedY = offsetY.value.coerceIn(minY, maxY)
                offsetX.snapTo(clampedX)
                offsetY.snapTo(clampedY)
            }
        }

        AnimatedVisibility(
            visible = visible,
            enter = scaleIn(
                initialScale = 0.72f,
                animationSpec = SonoraMotionSpecs.liquidFloatSpring
            ) + fadeIn(tween(220)),
            exit = scaleOut(
                targetScale = 0.74f,
                animationSpec = tween(180)
            ) + fadeOut(tween(160))
        ) {
            val cornerShape = RoundedCornerShape(22.dp)
            val shadowElevation = if (isDragging) 24.dp else 16.dp
            val dragScale = if (isDragging) 1.035f else 1f

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = offsetX.value
                        translationY = offsetY.value
                        scaleX = dragScale
                        scaleY = dragScale
                    }
                    .width(cardWidthDp)
                    .shadow(
                        elevation = shadowElevation,
                        shape = cornerShape,
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = Color.Black.copy(alpha = 0.75f)
                    )
                    .liquidGlassSurface(
                        tokens = tokens,
                        cornerRadius = 22.dp,
                        usePanelSurface = true
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (tokens.isDark) 0.28f else 0.72f),
                                Color.White.copy(alpha = if (tokens.isDark) 0.08f else 0.22f)
                            )
                        ),
                        shape = cornerShape
                    )
                    .pointerInput(minX, maxX, minY, maxY) {
                        detectDragGestures(
                            onDragStart = {
                                isDragging = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDragEnd = {
                                isDragging = false
                                val targetX = if (offsetX.value < (minX + maxX) * 0.5f) minX else maxX
                                val targetY = if (offsetY.value < (minY + maxY) * 0.5f) minY else maxY
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    launch {
                                        offsetX.animateTo(
                                            targetValue = targetX,
                                            animationSpec = SonoraMotionSpecs.liquidFloatSpring
                                        )
                                    }
                                    launch {
                                        offsetY.animateTo(
                                            targetValue = targetY,
                                            animationSpec = SonoraMotionSpecs.liquidFloatSpring
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                val targetX = if (offsetX.value < (minX + maxX) * 0.5f) minX else maxX
                                val targetY = if (offsetY.value < (minY + maxY) * 0.5f) minY else maxY
                                scope.launch {
                                    launch {
                                        offsetX.animateTo(
                                            targetValue = targetX,
                                            animationSpec = SonoraMotionSpecs.liquidFloatSpring
                                        )
                                    }
                                    launch {
                                        offsetY.animateTo(
                                            targetValue = targetY,
                                            animationSpec = SonoraMotionSpecs.liquidFloatSpring
                                        )
                                    }
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val nextX = (offsetX.value + dragAmount.x).coerceIn(minX, maxX)
                                val nextY = (offsetY.value + dragAmount.y).coerceIn(minY, maxY)
                                scope.launch {
                                    offsetX.snapTo(nextX)
                                    offsetY.snapTo(nextY)
                                }
                            }
                        )
                    }
                    .testTag("floating_pip_overlay")
            ) {
                when (mode) {
                    FloatingOverlayMode.WEB_VIDEO -> {
                        WebVideoFloatingCardContent(
                            browserState = browserState,
                            webViewProvider = webViewProvider,
                            accent = accent,
                            onTogglePlayPause = onToggleWebPlayPause,
                            onExpand = onExpandWeb,
                            onEnterSystemPip = onEnterSystemPip,
                            onClose = onCloseOverlay
                        )
                    }

                    FloatingOverlayMode.MUSIC -> {
                        currentTrack?.let { track ->
                            MusicFloatingCardContent(
                                track = track,
                                isPlaying = isMusicPlaying,
                                accent = accent,
                                onTogglePlayPause = onToggleMusicPlayPause,
                                onExpand = onExpandMusic,
                                onClose = onCloseOverlay
                            )
                        }
                    }

                    FloatingOverlayMode.NONE -> Unit
                }
            }
        }
    }
}

@Composable
private fun WebVideoFloatingCardContent(
    browserState: BrowserUiState,
    webViewProvider: () -> BackgroundWebView,
    accent: Color,
    onTogglePlayPause: () -> Unit,
    onExpand: () -> Unit,
    onEnterSystemPip: () -> Unit,
    onClose: () -> Unit
) {
    val tokens = LocalSonoraGlassTokens.current
    val hostTitle = remember(browserState.pageTitle, browserState.currentUrl) {
        browserState.pageTitle.ifBlank {
            BrowserSessionManager.extractHost(browserState.currentUrl)
        }.ifBlank { "Web Video" }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Live 16:9 WebView video stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .padding(6.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black)
        ) {
            key(browserState.webViewGeneration) {
                AndroidView(
                    factory = {
                        val wv = webViewProvider()
                        runCatching { (wv.parent as? ViewGroup)?.removeView(wv) }
                        wv
                    },
                    update = { /* Keep live stream active without reload */ },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("pip_web_video_view")
                )
            }

            // Subtle dark scrim at top edge for badge legibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.56f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Drag handle pill + Live dot
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.54f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (browserState.isWebMediaPlaying) accent else Color.White.copy(alpha = 0.50f))
                )
                Text(
                    text = stringResource(R.string.pip_live_web_label),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }

        // Compact title + crisp Liquid Glass transport & PiP buttons
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = hostTitle,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PipControlButton(
                    icon = if (browserState.isWebMediaPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (browserState.isWebMediaPlaying) R.string.player_pause else R.string.player_play
                    ),
                    tint = Color.White,
                    containerColor = accent.copy(alpha = 0.90f),
                    onClick = onTogglePlayPause,
                    testTag = "pip_web_play_pause_button"
                )

                PipControlButton(
                    icon = Icons.Rounded.PictureInPictureAlt,
                    contentDescription = stringResource(R.string.pip_enter_system),
                    tint = tokens.primaryText,
                    containerColor = tokens.chipSurfaceColor,
                    onClick = onEnterSystemPip,
                    testTag = "pip_web_system_pip_button"
                )

                PipControlButton(
                    icon = Icons.Rounded.OpenInFull,
                    contentDescription = stringResource(R.string.pip_expand),
                    tint = tokens.primaryText,
                    containerColor = tokens.chipSurfaceColor,
                    onClick = onExpand,
                    testTag = "pip_web_expand_button"
                )

                PipControlButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.pip_close),
                    tint = tokens.secondaryText,
                    containerColor = tokens.chipSurfaceColor,
                    onClick = onClose,
                    testTag = "pip_web_close_button"
                )
            }
        }
    }
}

@Composable
private fun MusicFloatingCardContent(
    track: Track,
    isPlaying: Boolean,
    accent: Color,
    onTogglePlayPause: () -> Unit,
    onExpand: () -> Unit,
    onClose: () -> Unit
) {
    val tokens = LocalSonoraGlassTokens.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onExpand)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TrackArtwork(
                track = track,
                cornerRadius = 11.dp,
                modifier = Modifier.size(44.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PipControlButton(
                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(
                    if (isPlaying) R.string.player_pause else R.string.player_play
                ),
                tint = Color.White,
                containerColor = accent.copy(alpha = 0.92f),
                onClick = onTogglePlayPause,
                testTag = "pip_music_play_pause_button"
            )

            Spacer(modifier = Modifier.weight(1f))

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PipControlButton(
                    icon = Icons.Rounded.OpenInFull,
                    contentDescription = stringResource(R.string.pip_expand),
                    tint = tokens.primaryText,
                    containerColor = tokens.chipSurfaceColor,
                    onClick = onExpand,
                    testTag = "pip_music_expand_button"
                )
                PipControlButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.pip_close),
                    tint = tokens.secondaryText,
                    containerColor = tokens.chipSurfaceColor,
                    onClick = onClose,
                    testTag = "pip_music_close_button"
                )
            }
        }
    }
}

@Composable
private fun PipControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    containerColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(containerColor)
                .border(0.7.dp, Color.White.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Full-bleed Native Android Picture-in-Picture window content displayed when the user
 * switches to Home or another app while Sonora is playing web video or music.
 */
@Composable
fun NativeSystemPipContent(
    browserState: BrowserUiState,
    currentTrack: Track?,
    isPlaying: Boolean,
    webViewProvider: () -> BackgroundWebView,
    modifier: Modifier = Modifier
) {
    val showWebVideo = browserState.currentUrl.isNotBlank() &&
        (browserState.isWebMediaPlaying || !browserState.isHomeVisible)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("native_system_pip_view")
    ) {
        if (showWebVideo) {
            key(browserState.webViewGeneration) {
                AndroidView(
                    factory = {
                        val wv = webViewProvider()
                        runCatching { (wv.parent as? ViewGroup)?.removeView(wv) }
                        wv
                    },
                    update = { /* Keep live video rendering inside OS PiP window */ },
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else if (currentTrack != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                currentTrack.palette.primary.copy(alpha = 0.85f),
                                ObsidianBlack
                            )
                        )
                    )
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TrackArtwork(
                        track = currentTrack,
                        cornerRadius = 12.dp,
                        modifier = Modifier.size(56.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentTrack.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentTrack.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    AnimatedEqBars(
                        isPlaying = isPlaying,
                        barColor = Color.White,
                        barWidth = 2.5.dp,
                        maxBarHeight = 14.dp,
                        barCount = 3
                    )
                }
            }
        }
    }
}
