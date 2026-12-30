package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.EqPreset
import com.example.model.EqualizerState
import com.example.model.GlassTransparency
import com.example.model.SleepTimerOption
import com.example.ui.theme.AppleRoseBright
import com.example.ui.theme.LocalSonoraAccent
import com.example.ui.theme.LocalSonoraGlassTokens
import com.example.ui.theme.LocalSonoraStrings
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerBottomSheet(
    selectedOption: SleepTimerOption,
    remainingMs: Long,
    onSelectOption: (SleepTimerOption) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    val accent = LocalSonoraAccent.current.bright
    val tokens = LocalSonoraGlassTokens.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (tokens.isDark) Color(0xF215151C) else Color(0xF7F6F7FB),
        contentColor = tokens.primaryText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.5.dp)
                    .clip(CircleShape)
                    .background(tokens.tertiaryText.copy(alpha = 0.55f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 24.dp)
                .testTag("sleep_timer_sheet")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sleep Timer",
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.primaryText
                    )
                    Text(
                        text = if (selectedOption != SleepTimerOption.OFF && remainingMs > 0L) {
                            "${formatDuration(remainingMs)} remaining · 5s smooth fade-out"
                        } else {
                            "Gradually fades out over the final 5 seconds"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selectedOption != SleepTimerOption.OFF) accent else tokens.secondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(tokens = tokens, cornerRadius = 18.dp)
            ) {
                SleepTimerOption.entries.forEachIndexed { idx, option ->
                    val isSelected = option == selectedOption
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectOption(option)
                                onDismiss()
                            }
                            .padding(horizontal = 18.dp, vertical = 15.dp)
                            .testTag("sleep_option_${option.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) accent else tokens.primaryText
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (idx < SleepTimerOption.entries.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = tokens.dividerColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * Focused studio-grade 5-Band Equalizer & Bass Boost bottom sheet,
 * accessible from Settings (Playback & Audio) and the Now Playing controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerBottomSheet(
    eqState: EqualizerState,
    onToggleEqEnabled: () -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandGainChange: (Int, Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptic = LocalHapticFeedback.current
    val tokens = LocalSonoraGlassTokens.current
    val strings = LocalSonoraStrings.current
    val accent = LocalSonoraAccent.current.bright
    val presets = listOf(
        EqPreset.FLAT,
        EqPreset.BASS_BOOST,
        EqPreset.VOCAL,
        EqPreset.NIGHT,
        EqPreset.ELECTRONIC
    )

    val sheetAlpha = when (tokens.transparency) {
        GlassTransparency.CLEAR -> if (tokens.isDark) 0.80f else 0.84f
        GlassTransparency.BALANCED -> if (tokens.isDark) 0.91f else 0.92f
        GlassTransparency.FROSTED -> if (tokens.isDark) 0.97f else 0.97f
    }
    val sheetBgColor by animateColorAsState(
        targetValue = if (tokens.isDark) {
            Color(0xFF12131B).copy(alpha = sheetAlpha)
        } else {
            Color(0xFFF3F5FA).copy(alpha = sheetAlpha)
        },
        animationSpec = tween(320),
        label = "eq_sheet_bg"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBgColor,
        contentColor = tokens.primaryText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.5.dp)
                    .clip(CircleShape)
                    .background(tokens.tertiaryText.copy(alpha = 0.55f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassTopHighlight(
                    cornerInset = 24.dp,
                    highlightAlpha = if (tokens.isDark) 0.18f else 0.75f
                )
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("equalizer_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.equalizerLabel,
                            style = MaterialTheme.typography.titleLarge,
                            color = tokens.primaryText
                        )
                        Text(
                            text = if (eqState.isEnabled) {
                                "${eqState.selectedPreset.label} · ${stringResource(R.string.app_version_credit)}"
                            } else {
                                "EQ Off · ${stringResource(R.string.app_version_credit)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            letterSpacing = 0.4.sp,
                            color = tokens.secondaryText
                        )
                    }
                }

                Switch(
                    checked = eqState.isEnabled,
                    onCheckedChange = { onToggleEqEnabled() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = accent,
                        uncheckedThumbColor = tokens.secondaryText,
                        uncheckedTrackColor = tokens.chipSurfaceColor
                    ),
                    modifier = Modifier.testTag("eq_master_switch")
                )
            }

            // 5-Band EQ Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(tokens = tokens, cornerRadius = 20.dp)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(presets) { preset ->
                        val selected = eqState.isEnabled && eqState.selectedPreset == preset
                        val bg by animateColorAsState(
                            targetValue = if (selected) accent else tokens.chipSurfaceColor,
                            label = "eq_preset_bg"
                        )
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectPreset(preset)
                            },
                            shape = CircleShape,
                            color = bg,
                            modifier = Modifier.testTag("eq_preset_${preset.name.lowercase()}")
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else tokens.primaryText,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    eqState.bandsDb.forEachIndexed { index, gainDb ->
                        VerticalEqBandSlider(
                            label = EqualizerState.BAND_LABELS.getOrElse(index) { "" },
                            gainDb = gainDb,
                            enabled = eqState.isEnabled,
                            accent = accent,
                            onGainChange = { newGain -> onBandGainChange(index, newGain) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("eq_band_slider_$index")
                        )
                    }
                }
            }

            // Bass Boost Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassSurface(tokens = tokens, cornerRadius = 18.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.bassBoostLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.primaryText
                    )
                    Text(
                        text = "${(eqState.bassBoostStrength * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (eqState.bassBoostStrength > 0.02f) accent else tokens.secondaryText
                    )
                }
                IosCapsuleSlider(
                    value = eqState.bassBoostStrength,
                    onValueChange = onBassBoostChange,
                    activeColor = accent,
                    inactiveColor = if (tokens.isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.14f),
                    modifier = Modifier.testTag("bass_boost_slider")
                )
            }
        }
    }
}

/**
 * 3-stop interactive capsule slider for Glass Transparency (Clear / Balanced / Frosted)
 * with tick marks, spring-animated thumb, and live drag/tap selection.
 */
@Composable
internal fun GlassTransparencyStopSlider(
    selected: GlassTransparency,
    accent: Color,
    onSelect: (GlassTransparency) -> Unit
) {
    val tokens = LocalSonoraGlassTokens.current
    val stops = GlassTransparency.entries
    val targetFraction = selected.ordinal / (stops.size - 1).toFloat()
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (tokens.isLiquid) SonoraMotionSpecs.liquidFloatSpring else SonoraMotionSpecs.floatSpring,
        label = "glass_transparency_stop"
    )
    var widthPx by remember { mutableFloatStateOf(1f) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .onSizeChanged { if (it.width > 0) widthPx = it.width.toFloat() }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                        val idx = (frac * (stops.size - 1)).roundToInt().coerceIn(0, stops.lastIndex)
                        onSelect(stops[idx])
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / widthPx).coerceIn(0f, 1f)
                        val idx = (frac * (stops.size - 1)).roundToInt().coerceIn(0, stops.lastIndex)
                        onSelect(stops[idx])
                    }
                }
                .testTag("glass_transparency_slider"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                val trackH = 7.dp.toPx()
                val padX = 11.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val centerY = size.height / 2f
                val corner = CornerRadius(trackH / 2f, trackH / 2f)

                drawRoundRect(
                    color = if (tokens.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f),
                    topLeft = Offset(padX, centerY - trackH / 2f),
                    size = Size(usableW, trackH),
                    cornerRadius = corner
                )

                val fillW = (usableW * animatedFraction).coerceIn(0f, usableW)
                if (fillW > 1f) {
                    drawRoundRect(
                        color = accent.copy(alpha = 0.85f),
                        topLeft = Offset(padX, centerY - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = corner
                    )
                }

                stops.forEachIndexed { idx, _ ->
                    val frac = idx / (stops.size - 1).toFloat()
                    val tickX = padX + usableW * frac
                    drawCircle(
                        color = if (idx <= selected.ordinal) Color.White else tokens.tertiaryText,
                        radius = 3.2.dp.toPx(),
                        center = Offset(tickX, centerY)
                    )
                }

                val thumbX = padX + usableW * animatedFraction
                drawCircle(
                    color = accent.copy(alpha = 0.28f),
                    radius = 12.dp.toPx(),
                    center = Offset(thumbX, centerY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 8.5.dp.toPx(),
                    center = Offset(thumbX, centerY)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            stops.forEach { stop ->
                val isCurrent = stop == selected
                Text(
                    text = stop.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                    color = if (isCurrent) accent else tokens.secondaryText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelect(stop) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("glass_transparency_${stop.name.lowercase()}")
                )
            }
        }
    }
}

/**
 * Clean frosted-glass confirmation dialog for removing all remaining default demo tracks.
 */
@Composable
fun RemoveDefaultsConfirmDialog(
    demoCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalSonoraGlassTokens.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlassSurface(
                    tokens = tokens,
                    cornerRadius = 24.dp,
                    usePanelSurface = true
                )
                .padding(22.dp)
                .testTag("remove_defaults_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppleRoseBright.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = AppleRoseBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = "Remove Default Songs",
                    style = MaterialTheme.typography.titleLarge,
                    color = tokens.primaryText
                )
            }

            Text(
                text = "Remove all $demoCount default demo tracks from your library? You can restore them anytime from Settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.secondaryText
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("remove_defaults_cancel_btn")
                ) {
                    Text("Cancel", color = tokens.secondaryText)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        onConfirm()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppleRoseBright,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("remove_defaults_confirm_btn")
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun VerticalEqBandSlider(
    label: String,
    gainDb: Float,
    enabled: Boolean,
    accent: Color,
    onGainChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSonoraGlassTokens.current
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    val normalized = ((gainDb + 12f) / 24f).coerceIn(0f, 1f)
    val dbText = when {
        gainDb > 0.4f -> "+${gainDb.roundToInt()}"
        gainDb < -0.4f -> "${gainDb.roundToInt()}"
        else -> "0"
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "${dbText}dB",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = if (enabled) tokens.primaryText else tokens.tertiaryText
        )

        Box(
            modifier = Modifier
                .width(48.dp)
                .height(132.dp)
                .onSizeChanged { if (it.height > 0) trackHeightPx = it.height.toFloat() }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (1f - offset.y / trackHeightPx).coerceIn(0f, 1f)
                        onGainChange((frac * 24f) - 12f)
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val frac = (1f - change.position.y / trackHeightPx).coerceIn(0f, 1f)
                        onGainChange((frac * 24f) - 12f)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .width(24.dp)
                    .height(124.dp)
            ) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                val trackW = 6.dp.toPx()
                val centerX = size.width / 2f
                val trackLeft = centerX - trackW / 2f
                val corner = CornerRadius(trackW / 2f, trackW / 2f)

                drawRoundRect(
                    color = if (tokens.isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f),
                    topLeft = Offset(trackLeft, 0f),
                    size = Size(trackW, size.height),
                    cornerRadius = corner
                )

                val midY = size.height / 2f
                drawLine(
                    color = tokens.tertiaryText,
                    start = Offset(centerX - 8.dp.toPx(), midY),
                    end = Offset(centerX + 8.dp.toPx(), midY),
                    strokeWidth = 1.dp.toPx()
                )

                val thumbY = size.height * (1f - normalized)
                val activeTop = minOf(thumbY, midY)
                val activeBottom = maxOf(thumbY, midY)
                if (activeBottom - activeTop > 1f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (enabled) {
                                listOf(accent, accent.copy(alpha = 0.65f))
                            } else {
                                listOf(tokens.tertiaryText, tokens.tertiaryText.copy(alpha = 0.5f))
                            }
                        ),
                        topLeft = Offset(trackLeft, activeTop),
                        size = Size(trackW, activeBottom - activeTop),
                        cornerRadius = corner
                    )
                }

                val knobRadius = 8.dp.toPx()
                val maxCenterY = (size.height - knobRadius).coerceAtLeast(knobRadius)
                drawCircle(
                    color = if (enabled) Color.White else tokens.tertiaryText,
                    radius = knobRadius,
                    center = Offset(centerX, thumbY.coerceIn(knobRadius, maxCenterY))
                )
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = tokens.secondaryText
        )
    }
}
