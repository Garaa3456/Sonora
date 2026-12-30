package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Track
import com.example.ui.components.SonoraMotionSpecs
import com.example.ui.components.TrackArtwork
import com.example.ui.components.liquidGlassSurface
import com.example.ui.theme.LocalSonoraAccent
import com.example.ui.theme.LocalSonoraGlassTokens
import com.example.ui.theme.LocalSonoraStrings

@Composable
fun HomeScreen(
    allTracks: List<Track>,
    recentlyPlayed: List<Track>,
    currentTrackId: String?,
    isPlaying: Boolean,
    bottomPadding: Dp,
    onPlayTrack: (Track, Boolean) -> Unit,
    onImportAudio: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSonoraGlassTokens.current
    val strings = LocalSonoraStrings.current
    val accent = LocalSonoraAccent.current.bright

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("home_screen"),
        contentPadding = PaddingValues(top = 18.dp, bottom = bottomPadding)
    ) {
        // iOS Large Header
        item(key = "home_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.homeGreeting,
                    style = MaterialTheme.typography.displaySmall,
                    color = tokens.primaryText
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onImportAudio,
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .liquidGlassSurface(
                                tokens = tokens,
                                cornerRadius = 24.dp,
                                shape = CircleShape
                            )
                            .testTag("home_import_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                                color = tokens.primaryText
                            )
                        }
                    }

                    // Circular frosted-glass Settings gear button
                    Surface(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier
                            .liquidGlassSurface(
                                tokens = tokens,
                                cornerRadius = 24.dp,
                                shape = CircleShape
                            )
                            .testTag("home_settings_button")
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = strings.settingsTitle,
                                tint = tokens.primaryText.copy(alpha = 0.90f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Top Picks Hero Carousel
        item(key = "home_top_picks") {
            Text(
                text = strings.homeTopPicks,
                style = MaterialTheme.typography.titleLarge,
                color = tokens.primaryText,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.testTag("home_featured_carousel")
            ) {
                items(
                    items = allTracks,
                    key = { "featured_${it.id}" },
                    contentType = { "featured_card" }
                ) { track ->
                    FeaturedSessionCard(
                        track = track,
                        isActive = track.id == currentTrackId,
                        isPlaying = track.id == currentTrackId && isPlaying,
                        accent = accent,
                        onClick = { onPlayTrack(track, true) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(26.dp))
        }

        // Recently Played Row
        item(key = "home_recently_played") {
            Text(
                text = strings.homeRecentlyPlayed,
                style = MaterialTheme.typography.titleLarge,
                color = tokens.primaryText,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(
                    items = recentlyPlayed,
                    key = { "recent_${it.id}" },
                    contentType = { "recent_card" }
                ) { track ->
                    RecentAlbumCard(
                        track = track,
                        isActive = track.id == currentTrackId,
                        isPlaying = track.id == currentTrackId && isPlaying,
                        primaryText = tokens.primaryText,
                        secondaryText = tokens.secondaryText,
                        accent = accent,
                        onClick = { onPlayTrack(track, false) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedSessionCard(
    track: Track,
    isActive: Boolean,
    isPlaying: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val tokens = LocalSonoraGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) if (tokens.isLiquid) 0.94f else 0.965f else 1f,
        animationSpec = if (tokens.isLiquid) SonoraMotionSpecs.liquidFloatSpring else SonoraMotionSpecs.floatSpring,
        label = "featured_card_scale"
    )
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .width(244.dp)
            .height(312.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = track.palette.secondary.copy(alpha = 0.40f),
                spotColor = Color.Black.copy(alpha = 0.7f)
            )
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("featured_card_${track.id}")
    ) {
        TrackArtwork(
            track = track,
            cornerRadius = 22.dp,
            showGlassRim = false,
            modifier = Modifier.fillMaxSize()
        )

        // Deep frosted bottom gradient vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.14f),
                        0.45f to Color.Transparent,
                        0.72f to track.palette.primary.copy(alpha = 0.78f),
                        1.0f to Color(0xEE0B0B10)
                    )
                )
        )

        // Specular Liquid Glass rim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = if (tokens.isLiquid) 1.dp else 0.75.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (tokens.isLiquid) 0.34f else 0.20f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    ),
                    shape = shape
                )
        )

        // Top genre & format pill
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.42f))
                .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = track.genre.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = Color.White.copy(alpha = 0.90f)
            )
        }

        // Bottom caption & play pill
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_featured_label),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    color = Color.White.copy(alpha = 0.70f)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist} · ${track.album}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.76f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isActive) accent else Color.White.copy(alpha = 0.24f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.30f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.player_play),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun RecentAlbumCard(
    track: Track,
    isActive: Boolean,
    isPlaying: Boolean,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    onClick: () -> Unit
) {
    val tokens = LocalSonoraGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) if (tokens.isLiquid) 0.93f else 0.96f else 1f,
        animationSpec = if (tokens.isLiquid) SonoraMotionSpecs.liquidFloatSpring else SonoraMotionSpecs.floatSpring,
        label = "recent_card_scale"
    )
    Column(
        modifier = Modifier
            .width(146.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("recent_card_${track.id}")
    ) {
        Box(modifier = Modifier.size(146.dp)) {
            TrackArtwork(
                track = track,
                cornerRadius = 14.dp,
                modifier = Modifier.fillMaxSize()
            )
            if (isActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isActive) accent else primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodySmall,
            color = secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
