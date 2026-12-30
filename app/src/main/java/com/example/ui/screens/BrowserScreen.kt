package com.example.ui.screens

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopMac
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.browser.BackgroundWebView
import com.example.browser.BrowserBookmark
import com.example.browser.BrowserSessionManager
import com.example.browser.BrowserUiState
import com.example.browser.DetectedWebMedia
import com.example.ui.theme.AppleRoseBright
import com.example.ui.theme.ElevatedCharcoal
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SonoraBodyFont
import com.example.ui.theme.TextSecondary

@Composable
fun BrowserScreen(
    browserState: BrowserUiState,
    bookmarks: List<BrowserBookmark>,
    webViewProvider: () -> BackgroundWebView,
    bottomNavHeight: Dp,
    isWebMinimizedToOverlay: Boolean,
    onNavigate: (String) -> Unit,
    onOpenBookmark: (String) -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onToggleHome: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onPlayDetectedMedia: (DetectedWebMedia) -> Unit,
    onDismissDetectedMedia: () -> Unit,
    onMinimizeToOverlay: () -> Unit,
    onRestoreFromOverlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var addressText by remember { mutableStateOf(browserState.currentUrl) }
    var isAddressFocused by remember { mutableStateOf(false) }

    LaunchedEffect(browserState.currentUrl, isAddressFocused) {
        if (!isAddressFocused) {
            addressText = if (browserState.isHomeVisible) {
                ""
            } else {
                browserState.currentUrl
            }
        }
    }

    BackHandler(enabled = !browserState.isHomeVisible) {
        onGoBack()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .padding(bottom = bottomNavHeight)
            .testTag("browser_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Main WebView + Bookmarks Home stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Keep persistent WebView attached whenever a URL has been loaded and NOT minimized to Floating PiP
                if (browserState.currentUrl.isNotBlank() && !isWebMinimizedToOverlay) {
                    key(browserState.webViewGeneration) {
                        AndroidView(
                            factory = {
                                val wv = webViewProvider()
                                runCatching { (wv.parent as? ViewGroup)?.removeView(wv) }
                                wv
                            },
                            update = { /* Keep WebView alive without reloading on recomposition */ },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("browser_webview")
                        )
                    }
                } else if (isWebMinimizedToOverlay && !browserState.isHomeVisible) {
                    // Sleek placeholder while live WebView is detached into the Floating PiP Overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianBlack)
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(ElevatedCharcoal.copy(alpha = 0.88f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                                .padding(horizontal = 24.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(AppleRoseBright.copy(alpha = 0.18f))
                                    .border(0.75.dp, AppleRoseBright.copy(alpha = 0.42f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureInPictureAlt,
                                    contentDescription = null,
                                    tint = AppleRoseBright,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.pip_web_minimized_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = stringResource(R.string.pip_web_minimized_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onRestoreFromOverlay,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppleRoseBright,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.testTag("browser_restore_from_pip_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInFull,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.pip_web_restore_button),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                // Quick-Access Bookmarks Start Page overlay
                androidx.compose.animation.AnimatedVisibility(
                    visible = browserState.isHomeVisible || browserState.currentUrl.isBlank(),
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(160))
                ) {
                    BrowserHomeStartPage(
                        bookmarks = bookmarks,
                        isWebMediaPlaying = browserState.isWebMediaPlaying,
                        activeTitle = browserState.activeWebMediaTitle,
                        onOpenBookmark = onOpenBookmark,
                        onResumeCurrentPage = {
                            if (browserState.currentUrl.isNotBlank()) {
                                onToggleHome()
                            }
                        }
                    )
                }

                // Sleek top loading progress hairline
                if (browserState.isLoading && !browserState.isHomeVisible) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(Color.White.copy(alpha = 0.08f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((browserState.loadingProgress / 100f).coerceIn(0.05f, 1f))
                                .height(2.5.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(AppleRoseBright, Color.White)
                                    )
                                )
                        )
                    }
                }

                // Floating glassmorphism "Play in Native Player" button when direct media URL is detected
                androidx.compose.animation.AnimatedVisibility(
                    visible = browserState.detectedMedia != null,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(220)),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(180)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    browserState.detectedMedia?.let { detected ->
                        DetectedMediaFloatingBanner(
                            media = detected,
                            onPlayNative = { onPlayDetectedMedia(detected) },
                            onDismiss = onDismissDetectedMedia
                        )
                    }
                }
                // Floating top-right Minimize-to-PiP pill when web media is actively playing
                androidx.compose.animation.AnimatedVisibility(
                    visible = !browserState.isHomeVisible &&
                        browserState.currentUrl.isNotBlank() &&
                        !isWebMinimizedToOverlay &&
                        browserState.isWebMediaPlaying,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(160)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 12.dp)
                ) {
                    Surface(
                        onClick = onMinimizeToOverlay,
                        shape = CircleShape,
                        color = Color(0xCC121216),
                        border = androidx.compose.foundation.BorderStroke(
                            0.8.dp,
                            Color.White.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier.testTag("browser_floating_minimize_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureInPictureAlt,
                                contentDescription = stringResource(R.string.pip_minimize_web),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Mini PiP",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // iOS Safari-Style Translucent Bottom Address Bar + Controls
            SafariBottomToolbar(
                addressText = addressText,
                currentUrl = browserState.currentUrl,
                isHomeVisible = browserState.isHomeVisible,
                isFocused = isAddressFocused,
                isLoading = browserState.isLoading,
                canGoBack = browserState.canGoBack || (!browserState.isHomeVisible && browserState.currentUrl.isNotBlank()),
                canGoForward = browserState.canGoForward,
                isDesktopMode = browserState.isDesktopMode,
                isWebMinimizedToOverlay = isWebMinimizedToOverlay,
                onAddressChange = { addressText = it },
                onFocusChanged = { focused ->
                    isAddressFocused = focused
                    if (focused && !browserState.isHomeVisible) {
                        addressText = browserState.currentUrl
                    }
                },
                onSubmit = {
                    focusManager.clearFocus()
                    onNavigate(addressText)
                },
                onClearAddress = { addressText = "" },
                onGoBack = onGoBack,
                onGoForward = onGoForward,
                onToggleHome = onToggleHome,
                onToggleDesktopMode = onToggleDesktopMode,
                onMinimizeOrRestorePip = {
                    if (isWebMinimizedToOverlay) onRestoreFromOverlay() else onMinimizeToOverlay()
                },
                onReloadOrStop = onReloadOrStop
            )
        }
    }
}

@Composable
private fun BrowserHomeStartPage(
    bookmarks: List<BrowserBookmark>,
    isWebMediaPlaying: Boolean,
    activeTitle: String,
    onOpenBookmark: (String) -> Unit,
    onResumeCurrentPage: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("browser_home_start_page"),
        contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.browser_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Text(
                    text = stringResource(R.string.browser_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Background playback indicator / quick return to active webpage
        if (isWebMediaPlaying) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(AppleRoseBright.copy(alpha = 0.20f))
                        .border(0.75.dp, AppleRoseBright.copy(alpha = 0.48f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onResumeCurrentPage)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = AppleRoseBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.browser_web_audio_active),
                            style = MaterialTheme.typography.labelLarge,
                            color = AppleRoseBright
                        )
                        Text(
                            text = activeTitle.ifBlank { "Tap to return to active tab" },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Background audio info card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = AppleRoseBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.browser_background_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = stringResource(R.string.browser_bookmarks_heading),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(12.dp))

            val rows = bookmarks.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { bookmark ->
                            BookmarkTile(
                                bookmark = bookmark,
                                onClick = { onOpenBookmark(bookmark.url) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkTile(
    bookmark: BrowserBookmark,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .height(106.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(bookmark.startColor, bookmark.endColor),
                    start = Offset.Zero,
                    end = Offset.Infinite
                )
            )
            .border(0.75.dp, Color.White.copy(alpha = 0.20f), shape)
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("bookmark_${bookmark.id}")
    ) {
        Icon(
            imageVector = Icons.Rounded.Public,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.28f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(24.dp)
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = bookmark.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = bookmark.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.80f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DetectedMediaFloatingBanner(
    media: DetectedWebMedia,
    onPlayNative: () -> Unit,
    onDismiss: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(18.dp, shape, ambientColor = AppleRoseBright.copy(alpha = 0.45f))
            .clip(shape)
            .background(Color(0xEB171720))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        AppleRoseBright.copy(alpha = 0.26f),
                        Color(0xD91A1A22)
                    )
                )
            )
            .border(0.85.dp, Color.White.copy(alpha = 0.22f), shape)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 12.dp)
            .testTag("detected_media_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(AppleRoseBright.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = AppleRoseBright,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${stringResource(R.string.browser_media_detected)} · ${media.formatLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppleRoseBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_detected_media_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = onPlayNative,
            colors = ButtonDefaults.buttonColors(
                containerColor = AppleRoseBright,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp)
                .testTag("play_in_native_player_btn")
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.browser_play_native),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun SafariBottomToolbar(
    addressText: String,
    currentUrl: String,
    isHomeVisible: Boolean,
    isFocused: Boolean,
    isLoading: Boolean,
    canGoBack: Boolean,
    canGoForward: Boolean,
    isDesktopMode: Boolean,
    isWebMinimizedToOverlay: Boolean,
    onAddressChange: (String) -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onClearAddress: () -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onToggleHome: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onMinimizeOrRestorePip: () -> Unit,
    onReloadOrStop: () -> Unit
) {
    val desktopTint by animateColorAsState(
        targetValue = if (isDesktopMode) AppleRoseBright else Color.White.copy(alpha = 0.85f),
        label = "desktop_tint"
    )
    val homeTint by animateColorAsState(
        targetValue = if (isHomeVisible) AppleRoseBright else Color.White.copy(alpha = 0.85f),
        label = "home_tint"
    )
    val pipEnabled = !isHomeVisible && currentUrl.isNotBlank()
    val pipTint by animateColorAsState(
        targetValue = when {
            isWebMinimizedToOverlay -> AppleRoseBright
            pipEnabled -> Color.White.copy(alpha = 0.88f)
            else -> Color.White.copy(alpha = 0.28f)
        },
        label = "pip_tint"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xEB101014))
            .testTag("safari_bottom_toolbar")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.6.dp)
                .background(Color.White.copy(alpha = 0.14f))
        )

        // iOS Safari frosted capsule address bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .height(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ElevatedCharcoal.copy(alpha = 0.94f))
                .border(
                    width = 0.75.dp,
                    color = if (isFocused) AppleRoseBright.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isHttps = currentUrl.startsWith("https://", ignoreCase = true) && !isHomeVisible
            Icon(
                imageVector = if (isHttps && !isFocused) Icons.Rounded.Lock else Icons.Rounded.Search,
                contentDescription = null,
                tint = if (isHttps && !isFocused) Color(0xFF4ADE80) else TextSecondary,
                modifier = Modifier.size(16.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                val displayHost = remember(currentUrl, isHomeVisible) {
                    if (isHomeVisible || currentUrl.isBlank()) "" else BrowserSessionManager.extractHost(currentUrl)
                }
                if (!isFocused && displayHost.isNotBlank()) {
                    Text(
                        text = displayHost,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (addressText.isEmpty()) {
                    Text(
                        text = stringResource(R.string.browser_address_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                BasicTextField(
                    value = if (isFocused) addressText else "",
                    onValueChange = onAddressChange,
                    singleLine = true,
                    cursorBrush = SolidColor(AppleRoseBright),
                    textStyle = TextStyle(
                        fontFamily = SonoraBodyFont,
                        fontSize = 14.sp,
                        color = Color.White
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { onFocusChanged(it.isFocused) }
                        .testTag("browser_address_input")
                )
            }

            if (isFocused && addressText.isNotEmpty()) {
                IconButton(
                    onClick = onClearAddress,
                    modifier = Modifier.testTag("browser_address_clear")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.search_clear),
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else if (!isHomeVisible && currentUrl.isNotBlank()) {
                IconButton(
                    onClick = onReloadOrStop,
                    modifier = Modifier.testTag("browser_reload_button")
                ) {
                    Icon(
                        imageVector = if (isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                        contentDescription = stringResource(
                            if (isLoading) R.string.browser_stop_loading else R.string.browser_reload
                        ),
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Compact Safari navigation controls row (Back, Forward, Home, Desktop Site, Reload)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onGoBack,
                enabled = canGoBack,
                modifier = Modifier.testTag("browser_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.browser_back),
                    tint = if (canGoBack) Color.White else Color.White.copy(alpha = 0.28f),
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onGoForward,
                enabled = canGoForward,
                modifier = Modifier.testTag("browser_forward_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = stringResource(R.string.browser_forward),
                    tint = if (canGoForward) Color.White else Color.White.copy(alpha = 0.28f),
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onToggleHome,
                modifier = Modifier.testTag("browser_home_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = stringResource(R.string.browser_home),
                    tint = homeTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Surface(
                onClick = onToggleDesktopMode,
                shape = CircleShape,
                color = if (isDesktopMode) AppleRoseBright.copy(alpha = 0.18f) else Color.Transparent,
                modifier = Modifier.testTag("browser_desktop_toggle")
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DesktopMac,
                        contentDescription = stringResource(R.string.browser_desktop_site),
                        tint = desktopTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Surface(
                onClick = onMinimizeOrRestorePip,
                enabled = pipEnabled,
                shape = CircleShape,
                color = if (isWebMinimizedToOverlay) AppleRoseBright.copy(alpha = 0.18f) else Color.Transparent,
                modifier = Modifier.testTag("browser_pip_toggle")
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureInPictureAlt,
                        contentDescription = stringResource(
                            if (isWebMinimizedToOverlay) R.string.pip_expand else R.string.pip_minimize_web
                        ),
                        tint = pipTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            IconButton(
                onClick = onReloadOrStop,
                enabled = !isHomeVisible && currentUrl.isNotBlank(),
                modifier = Modifier.testTag("browser_toolbar_reload")
            ) {
                Icon(
                    imageVector = if (isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                    contentDescription = stringResource(
                        if (isLoading) R.string.browser_stop_loading else R.string.browser_reload
                    ),
                    tint = if (!isHomeVisible && currentUrl.isNotBlank()) {
                        Color.White.copy(alpha = 0.88f)
                    } else {
                        Color.White.copy(alpha = 0.28f)
                    },
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}
