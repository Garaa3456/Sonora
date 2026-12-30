package com.example.ui.nowplaying

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AbLoopState
import com.example.model.EqPreset
import com.example.model.NowPlayingMode
import com.example.model.SeekBarStyle
import com.example.model.SleepTimerOption
import com.example.model.Track
import com.example.ui.MusicUiState
import com.example.ui.components.AnimatedAmbientBackground
import com.example.ui.components.IosCapsuleSlider
import com.example.ui.components.IosWaveformSlider
import com.example.ui.components.SonoraMotionSpecs
import com.example.ui.components.SpringIconButton
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDuration
import com.example.ui.components.formatRemainingDuration
import com.example.ui.components.glassTopHighlight
import com.example.ui.theme.AppleRoseBright
import com.example.ui.theme.LocalSonoraAccent
import com.example.ui.theme.LocalSonoraGlassTokens
import com.example.ui.theme.LocalSonoraStrings
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun NowPlayingSheet(
    state: MusicUiState,
    onCollapse: () -> Unit,
    onMinimizeToOverlay: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSetVolume: (Float) -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onToggleAbLoop: () -> Unit,
    onClearAbLoop: () -> Unit,
    onEditTrack: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onTogglePin: (Track) -> Unit,
    onToggleMode: (NowPlayingMode) -> Unit,
    onToggleBilingualLyrics: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoMix: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onPlayNextInQueue: (Track) -> Unit,
    onAddToEndOfQueue: (Track) -> Unit,
    onImportAudioClick: () -> Unit,
    onImportLrcClick: () -> Unit,
    onDeleteLocalTrack: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.currentTrack ?: return
    val tokens = LocalSonoraGlassTokens.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    // True 1:1 finger-tracking vertical drag offset at 60fps
    val sheetOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 140.dp.toPx() }
    var lastVerticalDragDelta by remember { mutableFloatStateOf(0f) }

    BackHandler(enabled = true) {
        if (state.nowPlayingMode != NowPlayingMode.ARTWORK) {
            onToggleMode(NowPlayingMode.ARTWORK)
        } else {
            onCollapse()
        }
    }

    val draggedShape = remember { RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val dy = sheetOffsetY.value.coerceAtLeast(0f)
                val progress = (dy / (dismissThresholdPx * 2.4f)).coerceIn(0f, 1f)
                val scale = 1f - (progress * 0.06f)
                translationY = dy
                scaleX = scale
                scaleY = scale
                alpha = (1f - (progress * 0.25f)).coerceIn(0.72f, 1f)
                if (dy > 2f) {
                    shape = draggedShape
                    clip = true
                }
            }
            .testTag("now_playing_sheet")
    ) {
        AnimatedAmbientBackground(
            palette = track.palette,
            isPlaying = state.isPlaying,
            isLiquidGlass = tokens.isLiquid,
            isLightMode = tokens.isLight,
            transparency = tokens.transparency
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top 1:1 interactive swipe-down-to-dismiss grabber pill + Minimize-to-Overlay button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                val shouldDismiss = sheetOffsetY.value > dismissThresholdPx || lastVerticalDragDelta > 28f
                                lastVerticalDragDelta = 0f
                                if (shouldDismiss) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCollapse()
                                    scope.launch { sheetOffsetY.snapTo(0f) }
                                } else {
                                    scope.launch {
                                        sheetOffsetY.animateTo(
                                            targetValue = 0f,
                                            animationSpec = if (tokens.isLiquid) {
                                                SonoraMotionSpecs.liquidFloatSpring
                                            } else {
                                                SonoraMotionSpecs.floatSpring
                                            }
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                lastVerticalDragDelta = 0f
                                scope.launch {
                                    sheetOffsetY.animateTo(0f, animationSpec = SonoraMotionSpecs.floatSpring)
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                lastVerticalDragDelta = dragAmount
                                val next = (sheetOffsetY.value + dragAmount).coerceAtLeast(0f)
                                scope.launch { sheetOffsetY.snapTo(next) }
                            }
                        )
                    }
                    .clickable(onClick = onCollapse)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("now_playing_grabber")
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(42.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(tokens.primaryText.copy(alpha = 0.36f))
                )

                // Sleek Liquid Glass Minimize-to-Floating-Overlay trigger
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(48.dp)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMinimizeToOverlay()
                        }
                        .testTag("now_playing_minimize_overlay_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(tokens.chipSurfaceColor)
                            .border(0.75.dp, tokens.specularTopLeft, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = stringResource(R.string.pip_minimize_player),
                            tint = tokens.primaryText.copy(alpha = 0.88f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // Smooth 60Hz crossfade between Artwork mode, Synced Lyrics mode, and Up Next Queue mode
            AnimatedContent(
                targetState = state.nowPlayingMode,
                transitionSpec = {
                    (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = SonoraMotionSpecs.floatSpring))
                        .togetherWith(
                            fadeOut(tween(200)) + scaleOut(targetScale = 0.98f, animationSpec = tween(200))
                        )
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "now_playing_mode_content"
            ) { mode ->
                when (mode) {
                    NowPlayingMode.ARTWORK -> {
                        ArtworkCenterStage(
                            track = track,
                            isPlaying = state.isPlaying,
                            playbackSpeed = state.playbackSpeed,
                            abLoop = state.abLoop,
                            onSkipNext = onSkipNext,
                            onSkipPrevious = onSkipPrevious,
                            onSelectPlaybackSpeed = onSelectPlaybackSpeed,
                            onToggleAbLoop = onToggleAbLoop,
                            onEditTrack = { onEditTrack(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onTogglePin = { onTogglePin(track) },
                            onToggleLyrics = { onToggleMode(NowPlayingMode.LYRICS) },
                            onToggleQueue = { onToggleMode(NowPlayingMode.QUEUE) },
                            onOpenEqualizer = onOpenEqualizer,
                            onPlayNext = { onPlayNextInQueue(track) },
                            onAddToQueue = { onAddToEndOfQueue(track) },
                            onImportAudio = onImportAudioClick,
                            onDeleteLocal = { onDeleteLocalTrack(track) }
                        )
                    }

                    NowPlayingMode.LYRICS -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            CompactNowPlayingHeader(
                                track = track,
                                playbackSpeed = state.playbackSpeed,
                                abLoop = state.abLoop,
                                onArtworkClick = { onToggleMode(NowPlayingMode.ARTWORK) },
                                onSelectPlaybackSpeed = onSelectPlaybackSpeed,
                                onToggleAbLoop = onToggleAbLoop,
                                onEditTrack = { onEditTrack(track) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onTogglePin = { onTogglePin(track) },
                                onOpenEqualizer = onOpenEqualizer,
                                onPlayNext = { onPlayNextInQueue(track) },
                                onAddToQueue = { onAddToEndOfQueue(track) },
                                onImportAudio = onImportAudioClick,
                                onDeleteLocal = { onDeleteLocalTrack(track) }
                            )
                            SyncedLyricsPane(
                                lyrics = track.lyrics,
                                activeIndex = state.activeLyricIndex,
                                showBilingual = state.showBilingualLyrics,
                                onToggleBilingual = onToggleBilingualLyrics,
                                onImportLrcClick = onImportLrcClick,
                                onLyricClick = onSeekTo,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    NowPlayingMode.QUEUE -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            CompactNowPlayingHeader(
                                track = track,
                                playbackSpeed = state.playbackSpeed,
                                abLoop = state.abLoop,
                                onArtworkClick = { onToggleMode(NowPlayingMode.ARTWORK) },
                                onSelectPlaybackSpeed = onSelectPlaybackSpeed,
                                onToggleAbLoop = onToggleAbLoop,
                                onEditTrack = { onEditTrack(track) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onTogglePin = { onTogglePin(track) },
                                onOpenEqualizer = onOpenEqualizer,
                                onPlayNext = { onPlayNextInQueue(track) },
                                onAddToQueue = { onAddToEndOfQueue(track) },
                                onImportAudio = onImportAudioClick,
                                onDeleteLocal = { onDeleteLocalTrack(track) }
                            )
                            QueuePane(
                                upNextTracks = state.upNextTracks,
                                allTracks = state.allTracks,
                                isShuffleEnabled = state.isShuffleEnabled,
                                repeatMode = state.repeatMode,
                                isAutoMixEnabled = state.isAutoMixEnabled,
                                onToggleShuffle = onToggleShuffle,
                                onCycleRepeat = onCycleRepeat,
                                onToggleAutoMix = onToggleAutoMix,
                                onJumpToQueueIndex = onJumpToQueueIndex,
                                onRemoveFromQueue = onRemoveFromQueue,
                                onMoveQueueItem = onMoveQueueItem,
                                onAddToQueue = onAddToEndOfQueue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Bottom persistent controls deck
            PlaybackControlsDeck(
                track = track,
                state = state,
                isCompact = state.nowPlayingMode != NowPlayingMode.ARTWORK,
                onSeekTo = onSeekTo,
                onClearAbLoop = onClearAbLoop,
                onTogglePlayPause = onTogglePlayPause,
                onSkipPrevious = onSkipPrevious,
                onSkipNext = onSkipNext,
                onSetVolume = onSetVolume,
                onToggleMode = onToggleMode,
                onOpenSleepTimer = onOpenSleepTimer,
                onOpenEqualizer = onOpenEqualizer
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArtworkCenterStage(
    track: Track,
    isPlaying: Boolean,
    playbackSpeed: Float,
    abLoop: AbLoopState,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onToggleAbLoop: () -> Unit,
    onEditTrack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onImportAudio: () -> Unit,
    onDeleteLocal: () -> Unit
) {
    val tokens = LocalSonoraGlassTokens.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var titleDragX by remember { mutableFloatStateOf(0f) }
    var swipeDirection by remember { mutableIntStateOf(1) }

    val animatedTitleOffsetXState = animateFloatAsState(
        targetValue = titleDragX,
        animationSpec = if (tokens.isLiquid) SonoraMotionSpecs.liquidFloatSpring else SonoraMotionSpecs.floatSpring,
        label = "title_swipe_offset"
    )

    val coverScaleState = animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.85f,
        animationSpec = if (tokens.isLiquid) SonoraMotionSpecs.liquidFloatSpring else SonoraMotionSpecs.floatSpring,
        label = "album_art_scale"
    )
    val shadowElevationPxState = animateFloatAsState(
        targetValue = with(density) { (if (isPlaying) 28.dp else 10.dp).toPx() },
        animationSpec = SonoraMotionSpecs.floatSpring,
        label = "album_art_shadow"
    )
    val artworkShape = remember { RoundedCornerShape(20.dp) }
    val artworkAmbientColor = remember(track.palette.accent) { track.palette.accent.copy(alpha = 0.55f) }
    val artworkSpotColor = remember { Color.Black.copy(alpha = 0.72f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // Large rounded album cover (20dp corners) scaled & elevated purely on GPU render thread
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .aspectRatio(1f)
                    .graphicsLayer {
                        val s = coverScaleState.value
                        scaleX = s
                        scaleY = s
                        shadowElevation = shadowElevationPxState.value.coerceAtLeast(0f)
                        shape = artworkShape
                        ambientShadowColor = artworkAmbientColor
                        spotShadowColor = artworkSpotColor
                        clip = false
                    }
                    .testTag("now_playing_album_art")
            ) {
                TrackArtwork(
                    track = track,
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Swipeable song title & artist row + star favorite & overflow menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 4.dp),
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
                    .pointerInput(track.id) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                when {
                                    titleDragX <= -90f -> {
                                        swipeDirection = 1
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSkipNext()
                                    }
                                    titleDragX >= 90f -> {
                                        swipeDirection = -1
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSkipPrevious()
                                    }
                                }
                                titleDragX = 0f
                            },
                            onDragCancel = { titleDragX = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                titleDragX = (titleDragX + dragAmount).coerceIn(-160f, 160f)
                            }
                        )
                    }
                    .graphicsLayer {
                        val ox = animatedTitleOffsetXState.value
                        translationX = ox * 0.45f
                        alpha = (1f - (abs(ox) / 340f)).coerceIn(0.65f, 1f)
                    },
                label = "now_playing_title_slide"
            ) { current ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.primaryText,
                        maxLines = 1,
                        modifier = Modifier
                            .basicMarquee(iterations = Int.MAX_VALUE)
                            .testTag("now_playing_title")
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = current.artist,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = tokens.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("now_playing_artist")
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            TrackActionButtons(
                track = track,
                playbackSpeed = playbackSpeed,
                abLoop = abLoop,
                onSelectPlaybackSpeed = onSelectPlaybackSpeed,
                onToggleAbLoop = onToggleAbLoop,
                onEditTrack = onEditTrack,
                onToggleFavorite = onToggleFavorite,
                onTogglePin = onTogglePin,
                onToggleLyrics = onToggleLyrics,
                onToggleQueue = onToggleQueue,
                onOpenEqualizer = onOpenEqualizer,
                onPlayNext = onPlayNext,
                onAddToQueue = onAddToQueue,
                onImportAudio = onImportAudio,
                onDeleteLocal = onDeleteLocal
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactNowPlayingHeader(
    track: Track,
    playbackSpeed: Float,
    abLoop: AbLoopState,
    onArtworkClick: () -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onToggleAbLoop: () -> Unit,
    onEditTrack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onImportAudio: () -> Unit,
    onDeleteLocal: () -> Unit
) {
    val tokens = LocalSonoraGlassTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrackArtwork(
            track = track,
            cornerRadius = 10.dp,
            modifier = Modifier
                .size(52.dp)
                .shadow(10.dp, RoundedCornerShape(10.dp))
                .clickable(onClick = onArtworkClick)
                .testTag("compact_header_artwork")
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onArtworkClick)
        ) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.primaryText,
                maxLines = 1,
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TrackActionButtons(
            track = track,
            playbackSpeed = playbackSpeed,
            abLoop = abLoop,
            onSelectPlaybackSpeed = onSelectPlaybackSpeed,
            onToggleAbLoop = onToggleAbLoop,
            onEditTrack = onEditTrack,
            onToggleFavorite = onToggleFavorite,
            onTogglePin = onTogglePin,
            onToggleLyrics = null,
            onToggleQueue = null,
            onOpenEqualizer = onOpenEqualizer,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onImportAudio = onImportAudio,
            onDeleteLocal = onDeleteLocal
        )
    }
}

@Composable
private fun TrackActionButtons(
    track: Track,
    playbackSpeed: Float,
    abLoop: AbLoopState,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onToggleAbLoop: () -> Unit,
    onEditTrack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleLyrics: (() -> Unit)?,
    onToggleQueue: (() -> Unit)?,
    onOpenEqualizer: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onImportAudio: () -> Unit,
    onDeleteLocal: () -> Unit
) {
    val tokens = LocalSonoraGlassTokens.current
    val strings = LocalSonoraStrings.current
    val accent = LocalSonoraAccent.current.bright
    var menuExpanded by remember { mutableStateOf(false) }
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        val starTint by animateColorAsState(
            targetValue = if (track.isFavorite) accent else tokens.primaryText.copy(alpha = 0.90f),
            label = "favorite_star_tint"
        )
        SpringIconButton(
            icon = if (track.isFavorite) Icons.Rounded.Star else Icons.Outlined.StarOutline,
            contentDescription = stringResource(R.string.player_favorite),
            onClick = onToggleFavorite,
            iconSize = 22.dp,
            tint = starTint,
            backgroundColor = tokens.chipSurfaceColor,
            modifier = Modifier.testTag("now_playing_favorite_button")
        )

        Box {
            SpringIconButton(
                icon = Icons.Rounded.MoreHoriz,
                contentDescription = stringResource(R.string.player_more_options),
                onClick = { menuExpanded = true },
                iconSize = 22.dp,
                tint = tokens.primaryText.copy(alpha = 0.92f),
                backgroundColor = tokens.chipSurfaceColor,
                modifier = Modifier.testTag("now_playing_more_button")
            )

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = if (tokens.isDark) Color(0xF51A1B24) else Color(0xFAFFFFFF),
                shape = RoundedCornerShape(18.dp)
            ) {
                // Compact inline Playback Speed selector (0.75x, 1x, 1.25x, 1.5x, 2x)
                Column(
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("now_playing_menu_speed_row"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.playbackSpeedLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.secondaryText
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        speeds.forEach { sp ->
                            val isSelected = abs(playbackSpeed - sp) < 0.02f
                            val label = if (sp % 1f == 0f) "${sp.toInt()}x" else "${sp}x"
                            Surface(
                                onClick = {
                                    onSelectPlaybackSpeed(sp)
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) accent else tokens.chipSurfaceColor,
                                modifier = Modifier.testTag("menu_speed_$label")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else tokens.primaryText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // A-B Loop Toggle right in the overflow menu
                val abLabel = when {
                    abLoop.isActive -> "Clear A–B Loop (${formatDuration(abLoop.pointAMs ?: 0L)}–${formatDuration(abLoop.pointBMs ?: 0L)})"
                    abLoop.isSettingB -> "Set Loop End (B) · A=${formatDuration(abLoop.pointAMs ?: 0L)}"
                    else -> "A–B Loop: Set Point A"
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            text = abLabel,
                            color = if (abLoop.pointAMs != null) accent else tokens.primaryText,
                            fontWeight = if (abLoop.pointAMs != null) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Repeat,
                            contentDescription = null,
                            tint = if (abLoop.pointAMs != null) accent else tokens.primaryText
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleAbLoop()
                    },
                    modifier = Modifier.testTag("now_playing_menu_ab_loop")
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                    thickness = 0.5.dp,
                    color = tokens.dividerColor
                )

                DropdownMenuItem(
                    text = { Text(strings.editInfo, color = tokens.primaryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = tokens.primaryText)
                    },
                    onClick = {
                        menuExpanded = false
                        onEditTrack()
                    },
                    modifier = Modifier.testTag("now_playing_menu_edit_info")
                )

                DropdownMenuItem(
                    text = { Text(if (track.isPinned) "Unpin from Library" else "Pin to Library", color = tokens.primaryText) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = if (track.isPinned) accent else tokens.primaryText
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onTogglePin()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Audio Equalizer & Settings", color = tokens.primaryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = tokens.primaryText)
                    },
                    onClick = {
                        menuExpanded = false
                        onOpenEqualizer()
                    }
                )
                if (onToggleLyrics != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_view_lyrics), color = tokens.primaryText) },
                        leadingIcon = {
                            Icon(Icons.Rounded.FormatQuote, contentDescription = null, tint = tokens.primaryText)
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleLyrics()
                        }
                    )
                }
                if (onToggleQueue != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_view_queue), color = tokens.primaryText) },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = tokens.primaryText)
                        },
                        onClick = {
                            menuExpanded = false
                            onToggleQueue()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text(strings.playNext, color = tokens.primaryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.QueuePlayNext, contentDescription = null, tint = tokens.primaryText)
                    },
                    onClick = {
                        menuExpanded = false
                        onPlayNext()
                    }
                )
                DropdownMenuItem(
                    text = { Text(strings.addToQueue, color = tokens.primaryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, tint = tokens.primaryText)
                    },
                    onClick = {
                        menuExpanded = false
                        onAddToQueue()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_import_audio), color = tokens.primaryText) },
                    leadingIcon = {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = accent)
                    },
                    onClick = {
                        menuExpanded = false
                        onImportAudio()
                    }
                )
                DropdownMenuItem(
                    text = { Text(strings.removeFromLibrary, color = AppleRoseBright) },
                    leadingIcon = {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = AppleRoseBright)
                    },
                    onClick = {
                        menuExpanded = false
                        onDeleteLocal()
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    thickness = 0.5.dp,
                    color = tokens.dividerColor
                )

                DropdownMenuItem(
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${stringResource(R.string.menu_about_section)} ${stringResource(R.string.app_name)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                letterSpacing = 1.0.sp,
                                color = tokens.tertiaryText
                            )
                            Text(
                                text = stringResource(R.string.app_version_credit),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.8.sp,
                                color = tokens.secondaryText
                            )
                        }
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = tokens.tertiaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onOpenEqualizer()
                    },
                    modifier = Modifier.testTag("now_playing_about_credit")
                )
            }
        }
    }
}

@Composable
private fun PlaybackControlsDeck(
    track: Track,
    state: MusicUiState,
    isCompact: Boolean,
    onSeekTo: (Long) -> Unit,
    onClearAbLoop: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSetVolume: (Float) -> Unit,
    onToggleMode: (NowPlayingMode) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit
) {
    val tokens = LocalSonoraGlassTokens.current
    val accent = LocalSonoraAccent.current.bright
    val duration = state.durationMs.coerceAtLeast(1L)
    var scrubbingFraction by remember(track.id) { mutableStateOf<Float?>(null) }
    val currentFraction = scrubbingFraction ?: (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    val displayedPositionMs = scrubbingFraction?.let { (it * duration).toLong() } ?: state.positionMs

    val loopStartFrac = state.abLoop.pointAMs?.let { (it.toFloat() / duration.toFloat()).coerceIn(0f, 1f) }
    val loopEndFrac = state.abLoop.pointBMs?.let { (it.toFloat() / duration.toFloat()).coerceIn(0f, 1f) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp)
            .padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (state.seekBarStyle == SeekBarStyle.WAVEFORM) {
            IosWaveformSlider(
                trackId = track.id,
                value = currentFraction,
                isPlaying = state.isPlaying,
                onValueChange = { frac ->
                    scrubbingFraction = frac
                    onSeekTo((frac * duration).toLong())
                },
                onValueChangeFinished = { scrubbingFraction = null },
                accentColor = accent,
                inactiveColor = if (tokens.isDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.18f),
                loopStartFraction = loopStartFrac,
                loopEndFraction = loopEndFrac,
                modifier = Modifier.testTag("now_playing_waveform_seekbar")
            )
        } else {
            IosCapsuleSlider(
                value = currentFraction,
                onValueChange = { frac ->
                    scrubbingFraction = frac
                    onSeekTo((frac * duration).toLong())
                },
                onValueChangeFinished = {
                    scrubbingFraction = null
                },
                activeColor = if (tokens.isDark) Color.White.copy(alpha = 0.92f) else accent,
                inactiveColor = if (tokens.isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.14f),
                loopStartFraction = loopStartFrac,
                loopEndFraction = loopEndFrac,
                loopAccentColor = accent,
                modifier = Modifier.testTag("now_playing_seekbar")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatDuration(displayedPositionMs),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.secondaryText,
                modifier = Modifier.testTag("elapsed_time_text")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.abLoop.pointAMs != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = 0.22f))
                            .border(0.6.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                            .clickable(onClick = onClearAbLoop)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                            .testTag("ab_loop_active_badge")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Repeat,
                            contentDescription = "Clear A-B loop",
                            tint = accent,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = if (state.abLoop.isActive) "A–B" else "A…",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(tokens.chipSurfaceColor)
                        .clickable(onClick = onOpenEqualizer)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = tokens.primaryText.copy(alpha = 0.80f),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (abs(state.playbackSpeed - 1.0f) > 0.02f) {
                            "${track.audioFormatLabel} · ${state.playbackSpeed}x"
                        } else {
                            track.audioFormatLabel
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = tokens.primaryText.copy(alpha = 0.84f)
                    )
                }
            }

            Text(
                text = formatRemainingDuration(displayedPositionMs, duration),
                style = MaterialTheme.typography.labelSmall,
                color = tokens.secondaryText,
                modifier = Modifier.testTag("remaining_time_text")
            )
        }

        Spacer(modifier = Modifier.height(if (isCompact) 8.dp else 18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SpringIconButton(
                icon = Icons.Rounded.FastRewind,
                contentDescription = stringResource(R.string.player_previous),
                onClick = onSkipPrevious,
                iconSize = if (isCompact) 34.dp else 40.dp,
                tint = tokens.primaryText,
                modifier = Modifier
                    .size(56.dp)
                    .testTag("player_previous_button")
            )

            AnimatedContent(
                targetState = state.isPlaying,
                transitionSpec = {
                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.78f, animationSpec = SonoraMotionSpecs.floatSpring))
                        .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.78f))
                },
                label = "play_pause_morph"
            ) { playing ->
                SpringIconButton(
                    icon = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(if (playing) R.string.player_pause else R.string.player_play),
                    onClick = onTogglePlayPause,
                    iconSize = if (isCompact) 48.dp else 56.dp,
                    tint = tokens.primaryText,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("player_play_pause_button")
                )
            }

            SpringIconButton(
                icon = Icons.Rounded.FastForward,
                contentDescription = stringResource(R.string.player_next),
                onClick = onSkipNext,
                iconSize = if (isCompact) 34.dp else 40.dp,
                tint = tokens.primaryText,
                modifier = Modifier
                    .size(56.dp)
                    .testTag("player_next_button")
            )
        }

        if (!isCompact) {
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SpringIconButton(
                    icon = if (state.volume <= 0.02f) {
                        Icons.AutoMirrored.Rounded.VolumeMute
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeDown
                    },
                    contentDescription = stringResource(R.string.player_volume_mute),
                    onClick = { onSetVolume((state.volume - 0.15f).coerceAtLeast(0f)) },
                    iconSize = 18.dp,
                    tint = tokens.secondaryText,
                    modifier = Modifier.testTag("volume_down_button")
                )

                IosCapsuleSlider(
                    value = state.volume,
                    onValueChange = onSetVolume,
                    idleTrackHeight = 6.dp,
                    activeTrackHeight = 11.dp,
                    activeColor = if (tokens.isDark) Color.White.copy(alpha = 0.90f) else tokens.primaryText.copy(alpha = 0.80f),
                    inactiveColor = if (tokens.isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.14f),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("volume_slider")
                )

                SpringIconButton(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = stringResource(R.string.player_volume_max),
                    onClick = { onSetVolume((state.volume + 0.15f).coerceAtMost(1f)) },
                    iconSize = 18.dp,
                    tint = tokens.secondaryText,
                    modifier = Modifier.testTag("volume_up_button")
                )
            }
        }

        Spacer(modifier = Modifier.height(if (isCompact) 6.dp else 10.dp))

        // Bottom row: Lyrics, Sleep Timer (moon), Equalizer (tune), and Up Next Queue
        val isSleepActive = state.sleepTimerOption != SleepTimerOption.OFF
        val sleepBadge = if (isSleepActive && state.sleepTimerRemainingMs > 0L) {
            formatDuration(state.sleepTimerRemainingMs)
        } else if (state.sleepTimerOption == SleepTimerOption.END_OF_TRACK) {
            "End"
        } else {
            null
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BottomModeToggle(
                icon = Icons.Rounded.FormatQuote,
                contentDescription = stringResource(R.string.player_lyrics_toggle),
                isSelected = state.nowPlayingMode == NowPlayingMode.LYRICS,
                onClick = { onToggleMode(NowPlayingMode.LYRICS) },
                testTag = "toggle_lyrics_button"
            )

            BottomModeToggle(
                icon = Icons.Rounded.Bedtime,
                contentDescription = "Sleep Timer",
                isSelected = isSleepActive,
                badgeText = sleepBadge,
                onClick = onOpenSleepTimer,
                testTag = "now_playing_sleep_timer_button"
            )

            BottomModeToggle(
                icon = Icons.Rounded.Tune,
                contentDescription = "Audio Equalizer",
                isSelected = state.equalizerState.isEnabled && state.equalizerState.selectedPreset != EqPreset.FLAT,
                onClick = onOpenEqualizer,
                testTag = "now_playing_eq_button"
            )

            BottomModeToggle(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = stringResource(R.string.player_queue_toggle),
                isSelected = state.nowPlayingMode == NowPlayingMode.QUEUE,
                onClick = { onToggleMode(NowPlayingMode.QUEUE) },
                testTag = "toggle_queue_button"
            )
        }
    }
}

@Composable
private fun BottomModeToggle(
    icon: ImageVector,
    contentDescription: String,
    isSelected: Boolean,
    badgeText: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = LocalSonoraGlassTokens.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed) if (tokens.isLiquid) 0.90f else 0.86f else 1f,
        animationSpec = if (tokens.isLiquid) SonoraMotionSpecs.liquidFloatSpring else SonoraMotionSpecs.floatSpring,
        label = "bottom_mode_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) tokens.primaryText else Color.Transparent,
        animationSpec = tween(220),
        label = "bottom_mode_bg"
    )
    val tint by animateColorAsState(
        targetValue = if (isSelected) {
            if (tokens.isDark) Color.Black else Color.White
        } else {
            tokens.secondaryText
        },
        animationSpec = tween(220),
        label = "bottom_mode_tint"
    )

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = Modifier
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
            }
            .glassTopHighlight(cornerInset = 10.dp, highlightAlpha = if (isSelected) 0.25f else 0f)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .height(48.dp)
                .padding(horizontal = if (badgeText != null) 12.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            if (badgeText != null) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = tint
                )
            }
        }
    }
}
