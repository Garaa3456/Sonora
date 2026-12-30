package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AccentTheme
import com.example.model.AppLanguage
import com.example.model.EqualizerState
import com.example.model.GlassStyle
import com.example.model.GlassThemeMode
import com.example.model.GlassTransparency
import com.example.model.ReplaySummary
import com.example.model.SeekBarStyle
import com.example.ui.theme.LocalSonoraGlassTokens
import com.example.ui.theme.LocalSonoraStrings
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Full-screen iOS 26 Liquid Glass Settings overlay organized into 4 clean grouped sections:
 * A. Highlights & Audio Source (Your Replay + Studio Master Audio & Auto-Scan)
 * B. Appearance & Liquid Glass (Theme Mode, Glass Style, Glass Transparency, Accents, Language, Scrubber)
 * C. Playback & Audio (Equalizer & Bass Boost, Crossfade 0-5s, Default Speed, Audio Fade, Auto-Resume)
 * D. About (Sonora · v1.0 • By Dara)
 */
@Composable
fun SettingsSheet(
    replaySummary: ReplaySummary,
    eqState: EqualizerState,
    isAutoMixEnabled: Boolean,
    crossfadeSeconds: Int,
    playbackSpeed: Float,
    isAudioFadeEnabled: Boolean,
    isAutoResumeEnabled: Boolean,
    isAutoScanEnabled: Boolean,
    isScanningLibrary: Boolean,
    themeMode: GlassThemeMode,
    glassStyle: GlassStyle,
    glassTransparency: GlassTransparency,
    accentTheme: AccentTheme,
    seekBarStyle: SeekBarStyle,
    language: AppLanguage,
    onOpenReplay: () -> Unit,
    onImportAudio: () -> Unit,
    onToggleAutoScan: () -> Unit,
    onScanNow: () -> Unit,
    onSelectThemeMode: (GlassThemeMode) -> Unit,
    onSelectGlassStyle: (GlassStyle) -> Unit,
    onSelectGlassTransparency: (GlassTransparency) -> Unit,
    onSelectAccentTheme: (AccentTheme) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectSeekBarStyle: (SeekBarStyle) -> Unit,
    onOpenEqualizer: () -> Unit,
    onToggleAutoMix: () -> Unit,
    onCrossfadeSecondsChange: (Int) -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onToggleAudioFade: () -> Unit,
    onToggleAutoResume: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSonoraGlassTokens.current
    val strings = LocalSonoraStrings.current
    val haptic = LocalHapticFeedback.current
    val accent = accentTheme.bright
    val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    BackHandler(onBack = onDismiss)

    val overlayAlpha = when (glassTransparency) {
        GlassTransparency.CLEAR -> if (tokens.isDark) 0.80f else 0.84f
        GlassTransparency.BALANCED -> if (tokens.isDark) 0.91f else 0.92f
        GlassTransparency.FROSTED -> if (tokens.isDark) 0.97f else 0.97f
    }
    val overlayBg by animateColorAsState(
        targetValue = if (tokens.isDark) {
            Color(0xFF0C0D14).copy(alpha = overlayAlpha)
        } else {
            Color(0xFFF3F5FA).copy(alpha = overlayAlpha)
        },
        animationSpec = tween(320),
        label = "settings_overlay_bg"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(overlayBg)
            .clickable(enabled = true, onClick = {})
            .testTag("settings_screen")
    ) {
        // Subtle ambient refractive glow matching active accent
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to accent.copy(alpha = if (tokens.isDark) 0.16f else 0.10f),
                        0.28f to Color(0xFF7C3AED).copy(alpha = if (tokens.isDark) 0.08f else 0.05f),
                        0.60f to Color.Transparent,
                        1.0f to Color.Transparent
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Sticky Liquid Glass Header with Close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.primaryText
                    )
                    Text(
                        text = stringResource(R.string.app_version_credit),
                        style = MaterialTheme.typography.labelMedium,
                        letterSpacing = 0.5.sp,
                        color = tokens.secondaryText,
                        modifier = Modifier.testTag("settings_header_credit")
                    )
                }

                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismiss()
                    },
                    shape = CircleShape,
                    color = Color.Transparent,
                    modifier = Modifier
                        .liquidGlassSurface(tokens = tokens, cornerRadius = 24.dp, shape = CircleShape)
                        .testTag("settings_close_button")
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Settings",
                            tint = tokens.primaryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // =========================================================
                // SECTION A — HIGHLIGHTS & AUDIO SOURCE (MOVED CARDS)
                // =========================================================
                SettingsSectionHeader(title = strings.sectionHighlights)

                // 1. Your Replay Liquid Glass Card (moved from Home/Library)
                YourReplayBannerCard(
                    summary = replaySummary,
                    onClick = onOpenReplay
                )

                // 2. Studio Master Audio Liquid Glass Card (moved from Home) + Auto-Scan toggle
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(tokens = tokens, cornerRadius = 22.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    accent.copy(alpha = if (tokens.isDark) 0.18f else 0.10f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(16.dp)
                        .testTag("settings_studio_audio_card"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AudioFile,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.studioAudioTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.primaryText
                            )
                            Text(
                                text = strings.studioAudioSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.secondaryText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onImportAudio()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = accent.copy(alpha = if (tokens.isDark) 0.24f else 0.15f),
                            modifier = Modifier
                                .weight(1f)
                                .border(0.8.dp, accent.copy(alpha = 0.52f), RoundedCornerShape(14.dp))
                                .testTag("settings_import_audio_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.importLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.primaryText,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onScanNow()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.chipSurfaceColor,
                            modifier = Modifier
                                .weight(1f)
                                .border(0.8.dp, tokens.specularTopLeft.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .testTag("settings_scan_now_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isScanningLibrary) {
                                    CircularProgressIndicator(
                                        color = accent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = tokens.primaryText,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.scanNow,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.primaryText,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = tokens.dividerColor)

                    SettingsToggleRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = strings.autoScanTitle,
                        subtitle = strings.autoScanSubtitle,
                        checked = isAutoScanEnabled,
                        accent = accent,
                        onToggle = onToggleAutoScan,
                        testTag = "settings_auto_scan_toggle"
                    )
                }

                // =========================================================
                // SECTION B — APPEARANCE & LIQUID GLASS
                // =========================================================
                SettingsSectionHeader(title = strings.sectionAppearance)

                // Theme Mode (Dark | Light | Auto)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(tokens = tokens, cornerRadius = 22.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.appearanceLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.primaryText
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (tokens.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GlassThemeMode.entries.forEach { mode ->
                            val selected = themeMode == mode
                            val icon = when (mode) {
                                GlassThemeMode.DARK -> Icons.Rounded.DarkMode
                                GlassThemeMode.LIGHT -> Icons.Rounded.LightMode
                                GlassThemeMode.AUTO -> Icons.Rounded.BrightnessAuto
                            }
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectThemeMode(mode)
                                },
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) {
                                    if (tokens.isDark) accent.copy(alpha = 0.28f) else Color.White
                                } else {
                                    Color.Transparent
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                width = 1.dp,
                                                color = accent.copy(alpha = if (tokens.isDark) 0.72f else 0.50f),
                                                shape = RoundedCornerShape(11.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .testTag("theme_mode_${mode.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 11.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) accent else tokens.secondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) tokens.primaryText else tokens.secondaryText
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = tokens.dividerColor)

                    // Glass Style (Classic Glass vs Liquid Glass iOS 26)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.glassStyleLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.primaryText
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassStyle.entries.forEach { style ->
                            val selected = glassStyle == style
                            val cardShape = RoundedCornerShape(15.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(cardShape)
                                    .background(
                                        if (selected) accent.copy(alpha = if (tokens.isDark) 0.22f else 0.14f)
                                        else tokens.chipSurfaceColor
                                    )
                                    .border(
                                        width = if (selected) 1.2.dp else 0.6.dp,
                                        color = if (selected) accent else tokens.specularTopLeft.copy(alpha = 0.4f),
                                        shape = cardShape
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectGlassStyle(style)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("glass_style_${style.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.primaryText
                                    )
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.secondaryText
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) accent else Color.Transparent)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (selected) accent else tokens.tertiaryText,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = tokens.dividerColor)

                    // Glass Transparency 3-stop slider (Clear, Balanced, Frosted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.glassTransparencyLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.primaryText
                        )
                        Text(
                            text = glassTransparency.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }

                    GlassTransparencyStopSlider(
                        selected = glassTransparency,
                        accent = accent,
                        onSelect = { stop ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectGlassTransparency(stop)
                        }
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = tokens.dividerColor)

                    // Accent Tints
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AccentTheme.entries) { item ->
                            val selected = item == accentTheme
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectAccentTheme(item)
                                },
                                shape = CircleShape,
                                color = if (selected) item.bright.copy(alpha = if (tokens.isDark) 0.24f else 0.16f) else tokens.chipSurfaceColor,
                                modifier = Modifier
                                    .border(
                                        width = if (selected) 1.2.dp else 0.6.dp,
                                        color = if (selected) item.bright else tokens.dividerColor,
                                        shape = CircleShape
                                    )
                                    .testTag("accent_${item.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(item.bright)
                                    )
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = tokens.primaryText
                                    )
                                }
                            }
                        }
                    }
                }

                // Language (English | ខ្មែរ) + Scrubber Style (Classic Capsule vs Live Waveform)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(tokens = tokens, cornerRadius = 22.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.languageLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.primaryText
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = language == lang
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectLanguage(lang)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) accent.copy(alpha = if (tokens.isDark) 0.25f else 0.16f) else tokens.chipSurfaceColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = if (selected) 1.dp else 0.6.dp,
                                        color = if (selected) accent else tokens.dividerColor,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .testTag("language_${lang.code}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lang.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) tokens.primaryText else tokens.secondaryText
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = tokens.dividerColor)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Waves,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.seekBarStyleLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.primaryText
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SeekBarStyle.entries.forEach { style ->
                            val selected = seekBarStyle == style
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectSeekBarStyle(style)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) accent.copy(alpha = if (tokens.isDark) 0.25f else 0.16f) else tokens.chipSurfaceColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = if (selected) 1.dp else 0.6.dp,
                                        color = if (selected) accent else tokens.dividerColor,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .testTag("seekbar_style_${style.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) tokens.primaryText else tokens.secondaryText
                                    )
                                }
                            }
                        }
                    }
                }

                // =========================================================
                // SECTION C — PLAYBACK & AUDIO
                // =========================================================
                SettingsSectionHeader(title = strings.sectionPlayback)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(tokens = tokens, cornerRadius = 22.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Equalizer & Bass Boost modal launcher row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenEqualizer()
                            }
                            .padding(vertical = 4.dp)
                            .testTag("settings_open_equalizer_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(accent.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.equalizerLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.primaryText
                            )
                            Text(
                                text = if (eqState.isEnabled) {
                                    val bassPct = (eqState.bassBoostStrength * 100).roundToInt()
                                    if (bassPct > 0) "${eqState.selectedPreset.label} · Bass +$bassPct%" else eqState.selectedPreset.label
                                } else {
                                    strings.equalizerRowSubtitle
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (eqState.isEnabled) accent else tokens.secondaryText
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open Equalizer",
                            tint = tokens.tertiaryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = tokens.dividerColor)

                    // 2. Crossfade (AutoMix) Toggle + 0–5s Duration Slider
                    SettingsToggleRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = strings.crossfadeTitle,
                        subtitle = if (isAutoMixEnabled && crossfadeSeconds > 0) {
                            "${strings.crossfadeSubtitle} (${crossfadeSeconds}s)"
                        } else {
                            strings.crossfadeSubtitle
                        },
                        checked = isAutoMixEnabled,
                        accent = accent,
                        onToggle = onToggleAutoMix,
                        testTag = "settings_crossfade_toggle"
                    )

                    CrossfadeDurationSlider(
                        seconds = if (isAutoMixEnabled) crossfadeSeconds else 0,
                        accent = accent,
                        onSecondsChange = { sec ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCrossfadeSecondsChange(sec)
                        }
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = tokens.dividerColor)

                    // 3. Default Playback Speed (0.75x, 1x, 1.25x, 1.5x, 2x)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.playbackSpeedLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.primaryText
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        speeds.forEach { speed ->
                            val selected = abs(playbackSpeed - speed) < 0.02f
                            val label = if (speed % 1f == 0f) "${speed.toInt()}x" else "${speed}x"
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectPlaybackSpeed(speed)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) accent else tokens.chipSurfaceColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_speed_$label")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (selected) Color.White else tokens.primaryText
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = tokens.dividerColor)

                    // 4. Audio Fade on Play/Pause
                    SettingsToggleRow(
                        icon = Icons.Rounded.GraphicEq,
                        title = strings.audioFadeTitle,
                        subtitle = strings.audioFadeSubtitle,
                        checked = isAudioFadeEnabled,
                        accent = accent,
                        onToggle = onToggleAudioFade,
                        testTag = "settings_audio_fade_toggle"
                    )

                    HorizontalDivider(thickness = 0.5.dp, color = tokens.dividerColor)

                    // 5. Auto-Resume Last Track
                    SettingsToggleRow(
                        icon = Icons.Rounded.History,
                        title = strings.autoResumeTitle,
                        subtitle = strings.autoResumeSubtitle,
                        checked = isAutoResumeEnabled,
                        accent = accent,
                        onToggle = onToggleAutoResume,
                        testTag = "settings_auto_resume_toggle"
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // =========================================================
                // SECTION D — ABOUT
                // =========================================================
                SettingsSectionHeader(title = strings.sectionAbout)

                val aboutCardShape = RoundedCornerShape(22.dp)
                val aboutCardModifier = if (tokens.isDark) {
                    Modifier
                        .fillMaxWidth()
                        .clip(aboutCardShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF060608).copy(alpha = 0.94f),
                                    Color(0xFF0A0A0D).copy(alpha = 0.96f)
                                )
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.08f), aboutCardShape)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .liquidGlassSurface(tokens = tokens, cornerRadius = 22.dp)
                }

                Row(
                    modifier = aboutCardModifier
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("settings_about_card"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF2C2C30),
                                        Color(0xFF141416)
                                    )
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_sonora_logo_glyph),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (tokens.isDark) Color(0xFFF2F2F7) else tokens.primaryText
                        )
                        Text(
                            text = stringResource(R.string.app_version_credit),
                            style = MaterialTheme.typography.bodySmall,
                            letterSpacing = 0.6.sp,
                            color = tokens.secondaryText
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (tokens.isDark) Color.White.copy(alpha = 0.08f) else accent.copy(alpha = 0.14f),
                        border = if (tokens.isDark) {
                            androidx.compose.foundation.BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f))
                        } else {
                            null
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.creator_credit),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
                            color = if (tokens.isDark) Color(0xFFF2F2F7) else accent,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    val tokens = LocalSonoraGlassTokens.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.1.sp,
        color = tokens.tertiaryText,
        modifier = Modifier.padding(start = 6.dp, top = 6.dp)
    )
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onToggle: () -> Unit,
    testTag: String
) {
    val tokens = LocalSonoraGlassTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 2.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) accent else tokens.secondaryText,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tokens.secondaryText
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent,
                uncheckedThumbColor = tokens.secondaryText,
                uncheckedTrackColor = tokens.chipSurfaceColor
            )
        )
    }
}

/**
 * Interactive 0–5s Crossfade duration stop slider with smooth spring thumb & tick marks.
 */
@Composable
private fun CrossfadeDurationSlider(
    seconds: Int,
    accent: Color,
    onSecondsChange: (Int) -> Unit
) {
    val tokens = LocalSonoraGlassTokens.current
    val clamped = seconds.coerceIn(0, 5)
    val animatedFraction by animateFloatAsState(
        targetValue = clamped / 5f,
        animationSpec = if (tokens.isLiquid) SonoraMotionSpecs.liquidFloatSpring else SonoraMotionSpecs.floatSpring,
        label = "crossfade_slider_pos"
    )
    var widthPx by remember { mutableFloatStateOf(1f) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .onSizeChanged { if (it.width > 0) widthPx = it.width.toFloat() }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / widthPx).coerceIn(0f, 1f)
                        onSecondsChange((frac * 5f).roundToInt().coerceIn(0, 5))
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / widthPx).coerceIn(0f, 1f)
                        onSecondsChange((frac * 5f).roundToInt().coerceIn(0, 5))
                    }
                }
                .testTag("settings_crossfade_slider"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
            ) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                val trackH = 6.dp.toPx()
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

                for (s in 0..5) {
                    val tickX = padX + usableW * (s / 5f)
                    drawCircle(
                        color = if (s <= clamped && clamped > 0) Color.White else tokens.tertiaryText,
                        radius = 2.6.dp.toPx(),
                        center = Offset(tickX, centerY)
                    )
                }

                val thumbX = padX + usableW * animatedFraction
                drawCircle(
                    color = accent.copy(alpha = 0.28f),
                    radius = 11.dp.toPx(),
                    center = Offset(thumbX, centerY)
                )
                drawCircle(
                    color = Color.White,
                    radius = 7.5.dp.toPx(),
                    center = Offset(thumbX, centerY)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for (s in 0..5) {
                val active = s == clamped
                Text(
                    text = if (s == 0) "Off" else "${s}s",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) accent else tokens.tertiaryText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onSecondsChange(s) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}
