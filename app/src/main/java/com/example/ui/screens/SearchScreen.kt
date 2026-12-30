package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DemoTracks
import com.example.model.MoodCategory
import com.example.model.Track
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.LocalSonoraAccent
import com.example.ui.theme.LocalSonoraGlassTokens
import com.example.ui.theme.LocalSonoraStrings
import com.example.ui.theme.SonoraBodyFont

@Composable
fun SearchScreen(
    allTracks: List<Track>,
    query: String,
    currentTrackId: String?,
    isPlaying: Boolean,
    bottomPadding: Dp,
    onQueryChange: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onEditTrack: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDeleteLocalTrack: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val trimmed = query.trim()
    val results = remember(allTracks, trimmed) {
        if (trimmed.isEmpty()) {
            emptyList()
        } else {
            allTracks.mapNotNull { track ->
                val directMatch = track.title.contains(trimmed, ignoreCase = true) ||
                    track.artist.contains(trimmed, ignoreCase = true) ||
                    track.album.contains(trimmed, ignoreCase = true) ||
                    track.genre.contains(trimmed, ignoreCase = true) ||
                    track.audioFormatLabel.contains(trimmed, ignoreCase = true)
                val lyricMatch = track.lyrics.firstOrNull {
                    it.text.contains(trimmed, ignoreCase = true)
                }?.text
                if (directMatch || lyricMatch != null) {
                    track to lyricMatch
                } else {
                    null
                }
            }
        }
    }

    val tokens = LocalSonoraGlassTokens.current
    val strings = LocalSonoraStrings.current
    val accent = LocalSonoraAccent.current.bright
    val primaryText = tokens.primaryText
    val secondaryText = tokens.secondaryText

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("search_screen"),
        contentPadding = PaddingValues(top = 16.dp, bottom = bottomPadding)
    ) {
        item {
            Text(
                text = strings.searchTitle,
                style = MaterialTheme.typography.displaySmall,
                color = primaryText,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))

            // iOS-style frosted Liquid Glass search bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(48.dp)
                    .liquidGlassSurface(tokens = tokens, cornerRadius = 14.dp)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = secondaryText,
                    modifier = Modifier.size(20.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = secondaryText
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        cursorBrush = SolidColor(accent),
                        textStyle = TextStyle(
                            fontFamily = SonoraBodyFont,
                            fontSize = 15.sp,
                            color = primaryText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input_field")
                    )
                }

                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.testTag("search_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.search_clear),
                            tint = secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }

        if (trimmed.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.search_browse_categories),
                    style = MaterialTheme.typography.titleLarge,
                    color = primaryText,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))

                val moods = DemoTracks.moodCategories.chunked(2)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    moods.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { mood ->
                                MoodBrowseCard(
                                    mood = mood,
                                    onClick = { onQueryChange(mood.queryKeyword) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else if (results.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SearchOff,
                        contentDescription = null,
                        tint = secondaryText,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = stringResource(R.string.search_no_results),
                        style = MaterialTheme.typography.titleMedium,
                        color = primaryText,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.search_no_results_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val matchedTracks = results.map { it.first }
            items(
                items = results,
                key = { "search_${it.first.id}" },
                contentType = { "search_track_row" }
            ) { (track, matchedLyric) ->
                LibraryTrackRow(
                    track = track,
                    isActive = track.id == currentTrackId,
                    isPlaying = track.id == currentTrackId && isPlaying,
                    subtitleOverride = matchedLyric?.let { "Lyric: \"$it\"" },
                    onClick = { onPlayTrack(track, matchedTracks) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    onEditTrack = { onEditTrack(track) },
                    onPlayNext = { onPlayNext(track) },
                    onAddToQueue = { onAddToQueue(track) },
                    onDeleteLocal = { onDeleteLocalTrack(track) },
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    accent = accent
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 86.dp, end = 20.dp),
                    thickness = 0.5.dp,
                    color = tokens.dividerColor
                )
            }
        }
    }
}

@Composable
private fun MoodBrowseCard(
    mood: MoodCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .height(112.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(mood.startColor, mood.endColor),
                    start = Offset.Zero,
                    end = Offset.Infinite
                )
            )
            .border(0.75.dp, Color.White.copy(alpha = 0.18f), shape)
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("mood_card_${mood.id}")
    ) {
        Column(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = mood.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = mood.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1
            )
        }
    }
}
