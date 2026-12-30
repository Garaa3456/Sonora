package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.LibraryFilter
import com.example.model.Track
import com.example.ui.components.AnimatedEqBars
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDuration
import com.example.ui.components.glassTopHighlight
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.AppleRose
import com.example.ui.theme.AppleRoseBright
import com.example.ui.theme.LocalSonoraAccent
import com.example.ui.theme.LocalSonoraGlassTokens
import com.example.ui.theme.LocalSonoraStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    allTracks: List<Track>,
    pinnedTracks: List<Track>,
    recentlyPlayedIds: List<String>,
    selectedFilter: LibraryFilter,
    currentTrackId: String?,
    isPlaying: Boolean,
    isScanningLibrary: Boolean,
    hasRemainingDemoTracks: Boolean,
    hasRemovedDemoTracks: Boolean,
    bottomPadding: Dp,
    onSelectFilter: (LibraryFilter) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onShuffleAll: (List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onTogglePin: (Track) -> Unit,
    onEditTrack: (Track) -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onRequestRemoveDefaults: () -> Unit,
    onRestoreDefaults: () -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onImportAudio: () -> Unit,
    onRemoveTrack: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSonoraGlassTokens.current
    val strings = LocalSonoraStrings.current
    val accent = LocalSonoraAccent.current.bright
    val accentPrimary = LocalSonoraAccent.current.primary
    val isLight = tokens.isLight
    val primaryText = tokens.primaryText
    val secondaryText = tokens.secondaryText
    val cardBg = tokens.glassSurfaceColor
    val cardBorder = tokens.specularTopLeft
    val rowBg = tokens.backdropColor

    val displayedTracks = remember(allTracks, selectedFilter, recentlyPlayedIds) {
        when (selectedFilter) {
            LibraryFilter.ALL,
            LibraryFilter.ALBUMS,
            LibraryFilter.ARTISTS,
            LibraryFilter.FOLDERS -> allTracks
            LibraryFilter.FAVORITES -> allTracks.filter { it.isFavorite }
            LibraryFilter.IMPORTED -> allTracks.filter { it.isLocal }
            LibraryFilter.RECENTLY_PLAYED -> {
                val byId = allTracks.associateBy { it.id }
                val fromIds = recentlyPlayedIds.mapNotNull { byId[it] }
                val byTimestamp = allTracks.filter { it.lastPlayedAtMs > 0L }.sortedByDescending { it.lastPlayedAtMs }
                (byTimestamp + fromIds).distinctBy { it.id }
            }
            LibraryFilter.MOST_PLAYED -> {
                allTracks.sortedWith(
                    compareByDescending<Track> { it.playCount }
                        .thenByDescending { it.lastPlayedAtMs }
                )
            }
        }
    }

    val groupedSections = remember(displayedTracks, selectedFilter) {
        when (selectedFilter) {
            LibraryFilter.ALBUMS -> displayedTracks.groupBy { it.album.ifBlank { "Single" } }.toList()
            LibraryFilter.ARTISTS -> displayedTracks.groupBy { it.artist.ifBlank { "Unknown Artist" } }.toList()
            LibraryFilter.FOLDERS -> displayedTracks.groupBy { it.folderName.ifBlank { "Music" } }.toList()
            else -> emptyList()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("library_screen"),
        contentPadding = PaddingValues(top = 16.dp, bottom = bottomPadding)
    ) {
        // Large Header + Refresh Scan + Equalizer/Settings + Import Local Audio CTA
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.libraryTitle,
                    style = MaterialTheme.typography.displaySmall,
                    color = primaryText
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Refresh Library / Auto-Scan MediaStore button
                    Surface(
                        onClick = onRefreshLibrary,
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .liquidGlassSurface(tokens = tokens, cornerRadius = 24.dp, shape = CircleShape)
                            .testTag("library_refresh_button")
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isScanningLibrary) {
                                CircularProgressIndicator(
                                    color = accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.library_refresh),
                                    tint = primaryText.copy(alpha = 0.88f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = onImportAudio,
                        shape = RoundedCornerShape(14.dp),
                        color = accentPrimary.copy(alpha = 0.18f),
                        modifier = Modifier
                            .border(0.75.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(14.dp))
                            .glassTopHighlight(cornerInset = 10.dp, highlightAlpha = 0.18f)
                            .testTag("library_import_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.library_import_audio),
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.importLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                        }
                    }

                    // Circular frosted-glass Settings gear button
                    Surface(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .liquidGlassSurface(tokens = tokens, cornerRadius = 24.dp, shape = CircleShape)
                            .testTag("library_settings_button")
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = strings.settingsTitle,
                                tint = primaryText.copy(alpha = 0.90f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Pinned Favorites Grid (up to 6 pinned items)
        if (pinnedTracks.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("pinned_favorites_section")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Pinned (${pinnedTracks.size}/6)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = primaryText
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    val rows = pinnedTracks.chunked(3)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { pinnedTrack ->
                                    PinnedTrackTile(
                                        track = pinnedTrack,
                                        isActive = pinnedTrack.id == currentTrackId,
                                        isPlaying = pinnedTrack.id == currentTrackId && isPlaying,
                                        primaryText = primaryText,
                                        secondaryText = secondaryText,
                                        accent = accent,
                                        onClick = { onPlayTrack(pinnedTrack, pinnedTracks) },
                                        onUnpin = { onTogglePin(pinnedTrack) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }

        // Apple Music side-by-side Play & Shuffle action buttons
        if (allTracks.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        onClick = { onPlayAll(displayedTracks.ifEmpty { allTracks }) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .liquidGlassSurface(tokens = tokens, cornerRadius = 14.dp)
                            .testTag("library_play_all_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.playAll,
                                style = MaterialTheme.typography.titleMedium,
                                color = accent
                            )
                        }
                    }

                    Surface(
                        onClick = { onShuffleAll(displayedTracks.ifEmpty { allTracks }) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .liquidGlassSurface(tokens = tokens, cornerRadius = 14.dp)
                            .testTag("library_shuffle_all_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.shuffle,
                                style = MaterialTheme.typography.titleMedium,
                                color = accent
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // Grouping & Smart Playlist Filter Pills (All Songs, Albums, Artists, Folders, Recently Played, Most Played, Favorites, Imported)
        item {
            val favCount = allTracks.count { it.isFavorite }
            val localCount = allTracks.count { it.isLocal }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LibraryFilter.entries) { filter ->
                    val label = when (filter) {
                        LibraryFilter.ALL -> "${stringResource(R.string.library_filter_all)} (${allTracks.size})"
                        LibraryFilter.FAVORITES -> "${stringResource(R.string.library_filter_favorites)} ($favCount)"
                        LibraryFilter.IMPORTED -> "${stringResource(R.string.library_filter_local)} ($localCount)"
                        else -> filter.label
                    }
                    LibraryFilterPill(
                        label = label,
                        selected = selectedFilter == filter,
                        accent = accent,
                        isLight = isLight,
                        onClick = { onSelectFilter(filter) },
                        testTag = "filter_${filter.name.lowercase()}"
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Subtle "Remove Default Songs" pill (shown only while default demo songs are still in Library)
        if (hasRemainingDemoTracks) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        onClick = onRequestRemoveDefaults,
                        shape = CircleShape,
                        color = AppleRose.copy(alpha = 0.12f),
                        modifier = Modifier
                            .border(0.6.dp, AppleRoseBright.copy(alpha = 0.34f), CircleShape)
                            .testTag("library_clear_defaults_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = AppleRoseBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.library_remove_defaults),
                                style = MaterialTheme.typography.labelMedium,
                                color = AppleRoseBright
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }

        if (displayedTracks.isEmpty()) {
            item {
                LibraryEmptyState(
                    filter = selectedFilter,
                    isLibraryCompletelyEmpty = allTracks.isEmpty(),
                    hasRemovedDemoTracks = hasRemovedDemoTracks,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    accent = accent,
                    onImportAudio = onImportAudio,
                    onRefreshLibrary = onRefreshLibrary,
                    onRestoreDefaults = onRestoreDefaults
                )
            }
        } else if (groupedSections.isNotEmpty()) {
            groupedSections.forEach { (groupName, groupTracks) ->
                item(key = "group_hdr_${selectedFilter.name}_$groupName") {
                    LibraryGroupHeader(
                        title = groupName,
                        trackCount = groupTracks.size,
                        filter = selectedFilter,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        accent = accent,
                        cardBg = cardBg,
                        cardBorder = cardBorder,
                        onPlayGroup = { onPlayAll(groupTracks) }
                    )
                }
                items(
                    items = groupTracks,
                    key = { "grp_${selectedFilter.name}_${groupName}_${it.id}" },
                    contentType = { "library_track_row" }
                ) { track ->
                    Column(modifier = Modifier.animateItem()) {
                        SwipeableLibraryTrackRow(
                            track = track,
                            isActive = track.id == currentTrackId,
                            isPlaying = track.id == currentTrackId && isPlaying,
                            rowBg = rowBg,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            accent = accent,
                            subtitleOverride = null,
                            onClick = { onPlayTrack(track, groupTracks) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            onTogglePin = { onTogglePin(track) },
                            onEditTrack = { onEditTrack(track) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onRemoveTrack = { onRemoveTrack(track) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 86.dp, end = 20.dp),
                            thickness = 0.5.dp,
                            color = tokens.dividerColor
                        )
                    }
                }
            }
        } else {
            items(
                items = displayedTracks,
                key = { "lib_${selectedFilter.name}_${it.id}" },
                contentType = { "library_track_row" }
            ) { track ->
                val smartSubtitle = if (selectedFilter == LibraryFilter.MOST_PLAYED && track.playCount > 0) {
                    "${track.artist} · ${track.playCount} plays · ${formatDuration(track.durationMs)}"
                } else {
                    null
                }
                Column(modifier = Modifier.animateItem()) {
                    SwipeableLibraryTrackRow(
                        track = track,
                        isActive = track.id == currentTrackId,
                        isPlaying = track.id == currentTrackId && isPlaying,
                        rowBg = rowBg,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        accent = accent,
                        subtitleOverride = smartSubtitle,
                        onClick = { onPlayTrack(track, displayedTracks) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onTogglePin = { onTogglePin(track) },
                        onEditTrack = { onEditTrack(track) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
                        onRemoveTrack = { onRemoveTrack(track) }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 86.dp, end = 20.dp),
                        thickness = 0.5.dp,
                        color = tokens.dividerColor
                    )
                }
            }
        }

        // Subtle frosted-glass creator credit footer (scrolls cleanly above Mini Player & Nav Bar)
        item(key = "library_creator_footer") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 28.dp, bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.04f))
                        .border(0.6.dp, primaryText.copy(alpha = 0.10f), CircleShape)
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                        .testTag("library_creator_credit"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.creator_credit),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.4.sp,
                        color = primaryText.copy(alpha = 0.46f)
                    )
                }
            }
        }
    }
}

/**
 * Smooth iOS-style Swipe-Left-to-Delete wrapper (EndToStart only, ~35% threshold)
 * revealing a rounded red glassmorphism backdrop with white Trash icon + "Delete" label.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableLibraryTrackRow(
    track: Track,
    isActive: Boolean,
    isPlaying: Boolean,
    rowBg: Color,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    subtitleOverride: String?,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    onEditTrack: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onRemoveTrack: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var thresholdHapticFired by remember(track.id) { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { totalWidth -> totalWidth * 0.35f },
        confirmValueChange = { targetValue ->
            if (targetValue == SwipeToDismissBoxValue.EndToStart) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onRemoveTrack()
                true
            } else {
                false
            }
        }
    )

    // Subtle haptic feedback when crossing the 35% swipe threshold
    val pastThreshold = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
    LaunchedEffect(pastThreshold) {
        if (pastThreshold && !thresholdHapticFired) {
            thresholdHapticFired = true
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else if (!pastThreshold) {
            thresholdHapticFired = false
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xCC991B2B),
                                AppleRose.copy(alpha = 0.92f)
                            )
                        )
                    )
                    .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    ) {
        LibraryTrackRow(
            track = track,
            isActive = isActive,
            isPlaying = isPlaying,
            onClick = onClick,
            onToggleFavorite = onToggleFavorite,
            onTogglePin = onTogglePin,
            onEditTrack = onEditTrack,
            onPlayNext = onPlayNext,
            onAddToQueue = onAddToQueue,
            onDeleteLocal = onRemoveTrack,
            subtitleOverride = subtitleOverride,
            modifier = Modifier.background(rowBg),
            primaryText = primaryText,
            secondaryText = secondaryText,
            accent = accent
        )
    }
}

@Composable
private fun LibraryGroupHeader(
    title: String,
    trackCount: Int,
    filter: LibraryFilter,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    cardBg: Color,
    cardBorder: Color,
    onPlayGroup: () -> Unit
) {
    val icon = when (filter) {
        LibraryFilter.ALBUMS -> Icons.Rounded.Album
        LibraryFilter.ARTISTS -> Icons.Rounded.Person
        else -> Icons.Rounded.Folder
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg.copy(alpha = 0.72f))
            .border(0.6.dp, cardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$trackCount ${if (trackCount == 1) "song" else "songs"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryText
                )
            }
        }
        Surface(
            onClick = onPlayGroup,
            shape = CircleShape,
            color = accent.copy(alpha = 0.18f)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Play $title",
                tint = accent,
                modifier = Modifier
                    .padding(6.dp)
                    .size(18.dp)
            )
        }
    }
}

@Composable
private fun PinnedTrackTile(
    track: Track,
    isActive: Boolean,
    isPlaying: Boolean,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    onClick: () -> Unit,
    onUnpin: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("pinned_tile_${track.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            TrackArtwork(
                track = track,
                cornerRadius = 14.dp,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(onClick = onUnpin),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = "Unpin ${track.title}",
                    tint = accent,
                    modifier = Modifier.size(13.dp)
                )
            }
            if (isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedEqBars(
                        isPlaying = isPlaying,
                        barColor = accent,
                        barWidth = 2.dp,
                        maxBarHeight = 12.dp,
                        barCount = 3
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 12.sp,
            color = if (isActive) accent else primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 11.sp,
            color = secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LibraryFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    isLight: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val unselectedBg = if (isLight) Color(0xFFE5E9F4) else Color.White.copy(alpha = 0.09f)
    val textColor = if (selected) Color.White else if (isLight) Color(0xFF1A1C26) else Color.White
    val bg by animateColorAsState(
        targetValue = if (selected) accent else unselectedBg,
        label = "filter_bg"
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = textColor,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp)
        )
    }
}

@Composable
fun LibraryTrackRow(
    track: Track,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: (() -> Unit)? = null,
    onEditTrack: (() -> Unit)? = null,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onDeleteLocal: () -> Unit,
    subtitleOverride: String? = null,
    modifier: Modifier = Modifier,
    primaryText: Color = Color.White,
    secondaryText: Color = Color(0xB3FFFFFF),
    accent: Color = LocalSonoraAccent.current.bright
) {
    val tokens = LocalSonoraGlassTokens.current
    val strings = LocalSonoraStrings.current
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
            .testTag("track_row_${track.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(54.dp)) {
            TrackArtwork(
                track = track,
                cornerRadius = 10.dp,
                modifier = Modifier.fillMaxSize()
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.54f)),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedEqBars(
                        isPlaying = isPlaying,
                        barColor = accent,
                        barWidth = 3.dp,
                        maxBarHeight = 18.dp,
                        barCount = 4
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isActive) accent else primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitleOverride ?: "${track.artist} · ${formatDuration(track.durationMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (track.isPinned) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                tint = primaryText.copy(alpha = 0.52f),
                modifier = Modifier
                    .padding(end = 4.dp)
                    .size(14.dp)
            )
        }

        if (track.isFavorite) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = accent,
                modifier = Modifier
                    .padding(end = 2.dp)
                    .size(16.dp)
            )
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.testTag("track_more_${track.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = stringResource(R.string.player_more_options),
                    tint = primaryText.copy(alpha = 0.65f),
                    modifier = Modifier.size(22.dp)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = if (tokens.isDark) Color(0xF51A1B24) else Color(0xFAFFFFFF),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (onEditTrack != null) {
                    DropdownMenuItem(
                        text = { Text(strings.editInfo, color = tokens.primaryText) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = tokens.primaryText)
                        },
                        onClick = {
                            menuExpanded = false
                            onEditTrack()
                        },
                        modifier = Modifier.testTag("track_edit_${track.id}")
                    )
                }
                if (onTogglePin != null) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (track.isPinned) "Unpin from Top" else "Pin to Library",
                                color = tokens.primaryText
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = if (track.isPinned) accent else tokens.primaryText
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onTogglePin()
                        }
                    )
                }
                DropdownMenuItem(
                    text = {
                        Text(
                            if (track.isFavorite) "Remove Favorite" else "Favorite",
                            color = tokens.primaryText
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (track.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = accent
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onToggleFavorite()
                    }
                )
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
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                    thickness = 0.5.dp,
                    color = tokens.dividerColor
                )
                DropdownMenuItem(
                    text = { Text(strings.removeFromLibrary, color = AppleRoseBright) },
                    leadingIcon = {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = AppleRoseBright)
                    },
                    onClick = {
                        menuExpanded = false
                        onDeleteLocal()
                    },
                    modifier = Modifier.testTag("track_remove_${track.id}")
                )
            }
        }
    }
}

@Composable
private fun LibraryEmptyState(
    filter: LibraryFilter,
    isLibraryCompletelyEmpty: Boolean,
    hasRemovedDemoTracks: Boolean,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    onImportAudio: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onRestoreDefaults: () -> Unit
) {
    val isImportedTab = filter == LibraryFilter.IMPORTED
    val isFavoritesTab = filter == LibraryFilter.FAVORITES

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(primaryText.copy(alpha = 0.06f))
            .border(0.75.dp, primaryText.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
            .padding(28.dp)
            .testTag("library_empty_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = when {
                isLibraryCompletelyEmpty -> Icons.Rounded.LibraryMusic
                isImportedTab -> Icons.Rounded.FolderOpen
                else -> Icons.Rounded.StarOutline
            },
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(44.dp)
        )
        Text(
            text = when {
                isLibraryCompletelyEmpty -> stringResource(R.string.library_empty_all)
                isImportedTab -> stringResource(R.string.library_empty_local)
                isFavoritesTab -> stringResource(R.string.library_empty_favorites)
                else -> "No tracks in ${filter.label}"
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = primaryText,
            textAlign = TextAlign.Center
        )
        Text(
            text = when {
                isLibraryCompletelyEmpty -> stringResource(R.string.library_empty_all_hint)
                isImportedTab -> stringResource(R.string.library_empty_local_hint)
                isFavoritesTab -> stringResource(R.string.library_empty_favorites_hint)
                else -> "Play songs or import local audio files to populate this playlist."
            },
            style = MaterialTheme.typography.bodySmall,
            color = secondaryText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = onImportAudio,
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("empty_state_import_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.library_import_audio), fontWeight = FontWeight.SemiBold)
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onRefreshLibrary,
                modifier = Modifier.testTag("empty_state_scan_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = secondaryText, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(stringResource(R.string.library_refresh), color = secondaryText)
            }
            if (hasRemovedDemoTracks) {
                TextButton(
                    onClick = onRestoreDefaults,
                    modifier = Modifier.testTag("empty_state_restore_defaults_button")
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Restore Demos", color = accent)
                }
            }
        }
    }
}
