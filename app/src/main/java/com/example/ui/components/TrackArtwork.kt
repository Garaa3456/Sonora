package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.Track
import java.io.File

@Composable
fun TrackArtwork(
    track: Track,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    showGlassRim: Boolean = true
) {
    val shape = RoundedCornerShape(cornerRadius)
    val contentDesc = stringResource(R.string.cd_album_art, track.title)
    val inspectionMode = LocalInspectionMode.current

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        track.palette.primary,
                        track.palette.secondary,
                        track.palette.accent.copy(alpha = 0.85f)
                    ),
                    start = Offset.Zero,
                    end = Offset.Infinite
                )
            )
            .then(
                if (showGlassRim) {
                    Modifier.border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = 0.16f),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            track.artworkResId != null -> {
                val previewPainter = if (inspectionMode) {
                    painterResource(track.artworkResId)
                } else {
                    null
                }
                AsyncImage(
                    model = track.artworkResId,
                    contentDescription = contentDesc,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            !track.artworkFilePath.isNullOrBlank() -> {
                AsyncImage(
                    model = File(track.artworkFilePath),
                    contentDescription = contentDesc,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                // Elegant gradient disc fallback for imported local files without embedded cover art
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    track.palette.accent.copy(alpha = 0.45f),
                                    track.palette.secondary.copy(alpha = 0.85f),
                                    track.palette.primary
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = contentDesc,
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}
