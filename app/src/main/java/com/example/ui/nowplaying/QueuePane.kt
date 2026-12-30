package com.example.ui.nowplaying

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.RepeatMode
import com.example.model.Track
import com.example.ui.components.SonoraMotionSpecs
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDuration
import com.example.ui.theme.AppleRose

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueuePane(
    upNextTracks: List<Pair<Int, Track>>,
    allTracks: List<Track>,
    isShuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    isAutoMixEnabled: Boolean,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleAutoMix: () -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onAddToQueue: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rowSwapThresholdPx = with(density) { 68.dp.toPx() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        // Playing Next header + Shuffle, Repeat, and AutoMix (3s Crossfade) pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.queue_playing_next),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = buildString {
                        append(
                            when (repeatMode) {
                                RepeatMode.OFF -> stringResource(R.string.queue_repeat_off)
                                RepeatMode.ALL -> stringResource(R.string.queue_repeat_all)
                                RepeatMode.ONE -> stringResource(R.string.queue_repeat_one)
                            }
                        )
                        if (isAutoMixEnabled) {
                            append(" · AutoMix 3s")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.68f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QueueModeChip(
                    icon = Icons.Rounded.AutoAwesome,
                    contentDescription = "Toggle AutoMix 3s Crossfade",
                    isActive = isAutoMixEnabled,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleAutoMix()
                    },
                    testTag = "queue_automix_button"
                )
                QueueModeChip(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = stringResource(R.string.player_shuffle),
                    isActive = isShuffleEnabled,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleShuffle()
                    },
                    testTag = "queue_shuffle_button"
                )
                QueueModeChip(
                    icon = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = stringResource(R.string.player_repeat),
                    isActive = repeatMode != RepeatMode.OFF,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleRepeat()
                    },
                    testTag = "queue_repeat_button"
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("queue_list"),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (upNextTracks.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.queue_empty),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = stringResource(R.string.queue_empty_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = upNextTracks,
                    key = { listIdx, (queueIdx, track) -> "q_${queueIdx}_${track.id}_$listIdx" }
                ) { idxInUpNext, (queueIndex, track) ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        positionalThreshold = { totalDistance -> totalDistance * 0.35f },
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onRemoveFromQueue(queueIndex)
                                true
                            } else {
                                false
                            }
                        }
                    )

                    var dragOffsetY by remember(queueIndex, idxInUpNext) { mutableFloatStateOf(0f) }
                    var isDragging by remember(queueIndex, idxInUpNext) { mutableStateOf(false) }
                    val dragScaleState = animateFloatAsState(
                        targetValue = if (isDragging) 1.03f else 1f,
                        animationSpec = SonoraMotionSpecs.floatSpring,
                        label = "queue_drag_scale"
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromStartToEnd = false,
                        enableDismissFromEndToStart = !isDragging,
                        backgroundContent = {
                            val isDismissTargeted = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
                            val badgeScaleState = animateFloatAsState(
                                targetValue = if (isDismissTargeted) 1.08f else 0.92f,
                                animationSpec = SonoraMotionSpecs.floatSpring,
                                label = "queue_dismiss_badge_scale"
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AppleRose.copy(alpha = 0.86f))
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.graphicsLayer {
                                        val s = badgeScaleState.value
                                        scaleX = s
                                        scaleY = s
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.queue_remove),
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Remove",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .animateItem(placementSpec = SonoraMotionSpecs.intOffsetSpring)
                            .zIndex(if (isDragging) 4f else 0f)
                            .graphicsLayer {
                                translationY = dragOffsetY
                                val s = dragScaleState.value
                                scaleX = s
                                scaleY = s
                                shadowElevation = if (isDragging) 24f else 0f
                            }
                            .testTag("queue_item_$queueIndex")
                    ) {
                        QueueTrackRow(
                            track = track,
                            isDragging = isDragging,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onJumpToQueueIndex(queueIndex)
                            },
                            dragHandleModifier = Modifier.pointerInput(idxInUpNext, upNextTracks.size) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        isDragging = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDragEnd = {
                                        isDragging = false
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        isDragging = false
                                        dragOffsetY = 0f
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount
                                        if (dragOffsetY <= -rowSwapThresholdPx && idxInUpNext > 0) {
                                            val prevQueueIdx = upNextTracks[idxInUpNext - 1].first
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onMoveQueueItem(queueIndex, prevQueueIdx)
                                            dragOffsetY = 0f
                                        } else if (dragOffsetY >= rowSwapThresholdPx && idxInUpNext < upNextTracks.lastIndex) {
                                            val nextQueueIdx = upNextTracks[idxInUpNext + 1].first
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onMoveQueueItem(queueIndex, nextQueueIdx)
                                            dragOffsetY = 0f
                                        }
                                    }
                                )
                            }
                        )
                    }
                }
            }

            if (allTracks.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Quick Add from Library",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
                itemsIndexed(
                    items = allTracks,
                    key = { _, track -> "quick_add_${track.id}" }
                ) { _, track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddToQueue(track)
                            }
                            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrackArtwork(
                            track = track,
                            cornerRadius = 8.dp,
                            modifier = Modifier.size(42.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${track.artist} · ${formatDuration(track.durationMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.62f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddToQueue(track)
                            },
                            modifier = Modifier.testTag("quick_add_queue_${track.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.queue_add_last),
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueModeChip(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.86f else 1f,
        animationSpec = SonoraMotionSpecs.floatSpring,
        label = "queue_chip_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isActive) Color.White else Color.White.copy(alpha = 0.14f),
        label = "queue_chip_bg"
    )
    val iconColor by animateColorAsState(
        targetValue = if (isActive) Color.Black else Color.White,
        label = "queue_chip_fg"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = Modifier
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
            }
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconColor,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun QueueTrackRow(
    track: Track,
    isDragging: Boolean,
    onClick: () -> Unit,
    dragHandleModifier: Modifier,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isDragging) Color(0xE6262632) else Color(0xCC1A1A22))
            .border(
                width = if (isDragging) 1.dp else 0.5.dp,
                color = if (isDragging) Color.White.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TrackArtwork(
            track = track,
            cornerRadius = 10.dp,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.70f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = dragHandleModifier
                .size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.DragHandle,
                contentDescription = "Drag to reorder",
                tint = Color.White.copy(alpha = if (isDragging) 0.95f else 0.55f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
