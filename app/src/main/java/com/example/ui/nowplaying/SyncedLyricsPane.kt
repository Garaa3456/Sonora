package com.example.ui.nowplaying

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.LyricLine
import com.example.ui.components.SonoraMotionSpecs
import com.example.ui.theme.LocalSonoraAccent
import com.example.ui.theme.SonoraBodyFont
import com.example.ui.theme.SonoraDisplayFont
import kotlin.math.abs

@Composable
fun SyncedLyricsPane(
    lyrics: List<LyricLine>,
    activeIndex: Int,
    showBilingual: Boolean,
    onToggleBilingual: () -> Unit,
    onImportLrcClick: () -> Unit,
    onLyricClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalSonoraAccent.current.bright

    if (lyrics.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = stringResource(R.string.lyrics_unavailable_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.lyrics_unavailable_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.68f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onImportLrcClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("lyrics_empty_import_lrc_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import .LRC Lyrics")
                }
            }
        }
        return
    }

    val hasAnySecondary = remember(lyrics) { lyrics.any { !it.secondaryText.isNullOrBlank() } }
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(activeIndex) {
        if (activeIndex in lyrics.indices) {
            val targetIndex = (activeIndex - 1).coerceAtLeast(0)
            listState.animateScrollToItem(index = targetIndex, scrollOffset = 0)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onImportLrcClick()
                },
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .border(0.6.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .testTag("import_lrc_lyrics_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = "Import .LRC Lyrics",
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Import .LRC",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }
            }

            if (hasAnySecondary) {
                val chipBg by animateColorAsState(
                    targetValue = if (showBilingual) Color.White else Color.White.copy(alpha = 0.14f),
                    label = "bilingual_chip_bg"
                )
                val chipFg by animateColorAsState(
                    targetValue = if (showBilingual) Color.Black else Color.White.copy(alpha = 0.85f),
                    label = "bilingual_chip_fg"
                )
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleBilingual()
                    },
                    shape = CircleShape,
                    color = chipBg,
                    modifier = Modifier
                        .border(0.6.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .testTag("toggle_bilingual_lyrics_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = "Toggle Bilingual Translation",
                            tint = chipFg,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (showBilingual) "Bilingual On" else "Translation",
                            style = MaterialTheme.typography.labelMedium,
                            color = chipFg
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.08f to Color.Black,
                            0.86f to Color.Black,
                            1.0f to Color.Transparent
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 20.dp, bottom = 120.dp, start = 24.dp, end = 24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("synced_lyrics_list")
            ) {
                itemsIndexed(
                    items = lyrics,
                    key = { index, line -> "${index}_${line.timestampMs}" }
                ) { index, line ->
                    val isActive = index == activeIndex
                    val distance = if (activeIndex >= 0) abs(index - activeIndex) else 1

                    val targetScale = when {
                        isActive -> 1.04f
                        distance == 1 -> 0.96f
                        else -> 0.93f
                    }
                    val scaleState = animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = SonoraMotionSpecs.floatSpring,
                        label = "lyric_scale_$index"
                    )

                    val targetColor = when {
                        isActive -> Color.White
                        index < activeIndex -> Color.White.copy(alpha = 0.34f)
                        distance == 1 -> Color.White.copy(alpha = 0.46f)
                        else -> Color.White.copy(alpha = 0.30f)
                    }
                    val textColor by animateColorAsState(
                        targetValue = targetColor,
                        animationSpec = tween(durationMillis = 320),
                        label = "lyric_color_$index"
                    )

                    val targetSecondaryColor = when {
                        isActive -> Color.White.copy(alpha = 0.78f)
                        distance == 1 -> Color.White.copy(alpha = 0.34f)
                        else -> Color.White.copy(alpha = 0.22f)
                    }
                    val secondaryColor by animateColorAsState(
                        targetValue = targetSecondaryColor,
                        animationSpec = tween(durationMillis = 320),
                        label = "lyric_sub_color_$index"
                    )

                    val targetBlur = when {
                        isActive -> 0.dp
                        distance == 1 -> 1.4.dp
                        else -> 2.6.dp
                    }
                    val blurRadius by animateDpAsState(
                        targetValue = targetBlur,
                        animationSpec = tween(durationMillis = 320),
                        label = "lyric_blur_$index"
                    )

                    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0.dp) {
                        Modifier.blur(blurRadius)
                    } else {
                        Modifier
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onLyricClick(line.timestampMs)
                                }
                            )
                            .padding(vertical = 4.dp)
                            .graphicsLayer {
                                val s = scaleState.value
                                scaleX = s
                                scaleY = s
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            }
                            .then(blurModifier)
                            .testTag("lyric_line_$index")
                    ) {
                        Text(
                            text = line.text,
                            fontFamily = SonoraDisplayFont,
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Bold,
                            fontSize = if (isActive) 25.sp else 22.sp,
                            lineHeight = if (isActive) 32.sp else 28.sp,
                            letterSpacing = (-0.4).sp,
                            color = textColor,
                            modifier = Modifier.fillMaxWidth()
                        )

                        AnimatedVisibility(
                            visible = showBilingual && !line.secondaryText.isNullOrBlank(),
                            enter = fadeIn(tween(220)) + expandVertically(),
                            exit = fadeOut(tween(180)) + shrinkVertically()
                        ) {
                            Text(
                                text = line.secondaryText.orEmpty(),
                                fontFamily = SonoraBodyFont,
                                fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
                                fontSize = if (isActive) 15.sp else 13.5.sp,
                                lineHeight = if (isActive) 21.sp else 19.sp,
                                color = secondaryColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }
        }
    }
}
