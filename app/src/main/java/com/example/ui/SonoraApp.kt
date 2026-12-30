package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.AppTab
import com.example.model.Track
import com.example.ui.components.ActiveWebAudioBanner
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.EditTrackInfoDialog
import com.example.ui.components.EqualizerBottomSheet
import com.example.ui.components.FloatingMiniPlayer
import com.example.ui.components.FloatingOverlayMode
import com.example.ui.components.FloatingPipOverlay
import com.example.ui.components.GlassBottomNavigationBar
import com.example.ui.components.NativeSystemPipContent
import com.example.ui.components.RemoveDefaultsConfirmDialog
import com.example.ui.components.SettingsSheet
import com.example.ui.components.SleepTimerBottomSheet
import com.example.ui.components.SonoraGlassSplashScreen
import com.example.ui.components.SonoraMotionSpecs
import com.example.ui.components.UndoRemovalGlassBanner
import com.example.ui.components.YourReplayModal
import com.example.ui.components.liquidGlassSurface
import com.example.ui.nowplaying.NowPlayingSheet
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.AppleRoseBright
import com.example.ui.theme.LocalSonoraGlassTokens
import com.example.ui.theme.SonoraTheme

@Composable
fun SonoraApp(
    openNowPlayingSignal: Int = 0,
    openBrowserSignal: Int = 0,
    isInPipMode: Boolean = false,
    onEnterNativePip: (aspectWidth: Int, aspectHeight: Int) -> Unit = { _, _ -> },
    onUpdatePipAutoEnter: (enabled: Boolean, aspectWidth: Int, aspectHeight: Int) -> Unit = { _, _, _ -> },
    viewModel: MusicViewModel = viewModel()
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val browserState by viewModel.browserState.collectAsStateWithLifecycle()

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var showSleepTimerSheet by rememberSaveable { mutableStateOf(false) }
    var showEqualizerSheet by rememberSaveable { mutableStateOf(false) }
    var showRemoveDefaultsDialog by rememberSaveable { mutableStateOf(false) }
    var showReplayModal by rememberSaveable { mutableStateOf(false) }
    var editingTrack by remember { mutableStateOf<Track?>(null) }
    var pickedCoverUri by remember { mutableStateOf<Uri?>(null) }
    var bottomNavHeightDp by remember { mutableStateOf(76.dp) }
    var floatingOverlayMode by remember { mutableStateOf(FloatingOverlayMode.NONE) }

    // Keep Android OS auto-enter PiP synchronized with active Web Video/Audio playback
    val isWebVideoCandidate = browserState.currentUrl.isNotBlank() &&
        (browserState.isWebMediaPlaying || (!browserState.isHomeVisible && state.selectedTab == AppTab.BROWSER))
    LaunchedEffect(isWebVideoCandidate, floatingOverlayMode) {
        val shouldAutoEnter = isWebVideoCandidate || floatingOverlayMode == FloatingOverlayMode.WEB_VIDEO
        onUpdatePipAutoEnter(shouldAutoEnter, 16, 9)
    }

    LaunchedEffect(openNowPlayingSignal) {
        if (openNowPlayingSignal > 0) {
            showSplash = false
            floatingOverlayMode = FloatingOverlayMode.NONE
            viewModel.expandNowPlaying()
        }
    }

    LaunchedEffect(openBrowserSignal) {
        if (openBrowserSignal > 0) {
            showSplash = false
            floatingOverlayMode = FloatingOverlayMode.NONE
            viewModel.jumpToBrowserTab()
        }
    }

    // If Android enters native system Picture-in-Picture mode, render clean full-bleed PiP view
    if (isInPipMode) {
        NativeSystemPipContent(
            browserState = browserState,
            currentTrack = state.currentTrack,
            isPlaying = state.isPlaying,
            webViewProvider = viewModel::getWebView
        )
        return
    }

    // Android 13+ runtime POST_NOTIFICATIONS permission flow
    val requiresNotificationPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    var hasNotificationPermission by remember {
        mutableStateOf(
            !requiresNotificationPermission ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAutoPromptedNotifications by rememberSaveable { mutableStateOf(false) }
    var notificationBannerDismissed by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            notificationBannerDismissed = true
        }
    }

    val requestNotificationsIfNeeded: () -> Unit = {
        if (requiresNotificationPermission && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Android 13+ READ_MEDIA_AUDIO permission for MediaStore.Audio auto-scanning
    val audioScanPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.scanDeviceMediaStore()
    }

    val triggerLibraryScan: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.scanDeviceMediaStore()
            } else {
                audioScanPermissionLauncher.launch(Manifest.permission.READ_MEDIA_AUDIO)
            }
        } else {
            viewModel.scanDeviceMediaStore()
        }
    }

    // Auto-scan device folders on launch if user enabled Auto-Scan and permission is already granted
    LaunchedEffect(Unit) {
        if (state.isAutoScanEnabled) {
            val canScanSilently = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            if (canScanSilently) {
                viewModel.scanDeviceMediaStore()
            }
        }
    }

    LaunchedEffect(state.isPlaying, browserState.isWebMediaPlaying) {
        val anyAudioPlaying = state.isPlaying || browserState.isWebMediaPlaying
        if (anyAudioPlaying && requiresNotificationPermission && !hasNotificationPermission && !hasAutoPromptedNotifications) {
            hasAutoPromptedNotifications = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importAudioFiles(uris)
        }
    }

    val lrcPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importLrcForCurrentTrack(uri)
        }
    }

    // Zero-permission Android Photo Picker for custom cover art inside "Edit Info"
    val coverArtPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedCoverUri = uri
        }
    }

    val launchAudioImport = {
        audioPickerLauncher.launch(
            arrayOf(
                "audio/mpeg",
                "audio/mp4",
                "audio/x-m4a",
                "audio/wav",
                "audio/x-wav",
                "audio/flac",
                "audio/*"
            )
        )
    }

    val launchLrcImport = {
        lrcPickerLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
    }

    val openTrackEditor: (Track) -> Unit = { track ->
        pickedCoverUri = null
        editingTrack = track
    }

    val recentlyPlayedTracks = remember(state.allTracks, state.recentlyPlayedIds) {
        val byId = state.allTracks.associateBy { it.id }
        state.recentlyPlayedIds.mapNotNull { byId[it] }.ifEmpty { state.allTracks }
    }

    val isBrowserTab = state.selectedTab == AppTab.BROWSER
    val showNotificationBanner = requiresNotificationPermission &&
        !hasNotificationPermission &&
        !notificationBannerDismissed &&
        !state.isNowPlayingExpanded &&
        !isBrowserTab

    val listBottomClearance = when {
        showNotificationBanner -> 300.dp
        state.undoNotice != null -> 250.dp
        state.isMiniPlayerDismissed -> 124.dp
        else -> 200.dp
    }

    SonoraTheme(
        themeMode = state.themeMode,
        glassStyle = state.glassStyle,
        glassTransparency = state.glassTransparency,
        accentTheme = state.accentTheme,
        language = state.language
    ) {
        val tokens = LocalSonoraGlassTokens.current
        val surfaceCanvas = tokens.backdropColor
        val activePrimary by animateColorAsState(
            targetValue = state.currentTrack?.palette?.primary ?: state.accentTheme.primary,
            animationSpec = tween(750),
            label = "app_dynamic_tint_primary"
        )
        val activeSecondary by animateColorAsState(
            targetValue = state.currentTrack?.palette?.secondary ?: state.accentTheme.bright,
            animationSpec = tween(750),
            label = "app_dynamic_tint_secondary"
        )
        val topTintAlpha = (if (tokens.isLight) 0.16f else 0.28f) * tokens.ambientGlowStrength
        val midTintAlpha = (if (tokens.isLight) 0.08f else 0.14f) * tokens.ambientGlowStrength

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(surfaceCanvas)
        ) {
            // Dynamic Album Art Background Tint bleeding gently behind Liquid Glass surfaces
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to activePrimary.copy(alpha = topTintAlpha.coerceAtMost(0.45f)),
                            0.28f to activeSecondary.copy(alpha = midTintAlpha.coerceAtMost(0.24f)),
                            0.60f to surfaceCanvas,
                            1.0f to surfaceCanvas
                        )
                    )
            )

            // Main Tabbed Content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isBrowserTab) 1000.dp else 760.dp)
                    .align(Alignment.TopCenter)
            ) {
                AnimatedContent(
                    targetState = state.selectedTab,
                    transitionSpec = {
                        (fadeIn(tween(220)) + scaleIn(
                            initialScale = 0.985f,
                            animationSpec = SonoraMotionSpecs.styleSpring(tokens.isLiquid)
                        ))
                            .togetherWith(
                                fadeOut(tween(160)) + scaleOut(targetScale = 0.99f, animationSpec = tween(160))
                            )
                    },
                    label = "main_tab_transition"
                ) { tab ->
                    when (tab) {
                        AppTab.HOME -> HomeScreen(
                            allTracks = state.allTracks,
                            recentlyPlayed = recentlyPlayedTracks,
                            currentTrackId = state.currentTrack?.id,
                            isPlaying = state.isPlaying,
                            bottomPadding = listBottomClearance,
                            onPlayTrack = { track, expand ->
                                viewModel.playTrack(track, state.allTracks, expandSheet = expand)
                            },
                            onImportAudio = launchAudioImport,
                            onOpenSettings = { showSettingsSheet = true }
                        )

                        AppTab.LIBRARY -> LibraryScreen(
                            allTracks = state.allTracks,
                            pinnedTracks = state.pinnedTracks,
                            recentlyPlayedIds = state.recentlyPlayedIds,
                            selectedFilter = state.libraryFilter,
                            currentTrackId = state.currentTrack?.id,
                            isPlaying = state.isPlaying,
                            isScanningLibrary = state.isScanningLibrary,
                            hasRemainingDemoTracks = state.hasRemainingDemoTracks,
                            hasRemovedDemoTracks = state.hasRemovedDemoTracks,
                            bottomPadding = listBottomClearance,
                            onSelectFilter = viewModel::selectLibraryFilter,
                            onPlayTrack = { track, contextList ->
                                viewModel.playTrack(track, contextList)
                            },
                            onPlayAll = viewModel::playAll,
                            onShuffleAll = viewModel::shuffleAll,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onTogglePin = viewModel::togglePinTrack,
                            onEditTrack = openTrackEditor,
                            onOpenSettings = { showSettingsSheet = true },
                            onRefreshLibrary = triggerLibraryScan,
                            onRequestRemoveDefaults = { showRemoveDefaultsDialog = true },
                            onRestoreDefaults = viewModel::restoreAllDemoTracks,
                            onPlayNext = viewModel::playNextInQueue,
                            onAddToQueue = viewModel::addToEndOfQueue,
                            onImportAudio = launchAudioImport,
                            onRemoveTrack = viewModel::removeTrackFromLibrary
                        )

                        AppTab.BROWSER -> BrowserScreen(
                            browserState = browserState,
                            bookmarks = viewModel.browserBookmarks,
                            webViewProvider = viewModel::getWebView,
                            bottomNavHeight = bottomNavHeightDp,
                            isWebMinimizedToOverlay = floatingOverlayMode == FloatingOverlayMode.WEB_VIDEO,
                            onNavigate = { input ->
                                if (floatingOverlayMode == FloatingOverlayMode.WEB_VIDEO) {
                                    floatingOverlayMode = FloatingOverlayMode.NONE
                                }
                                viewModel.navigateBrowser(input)
                            },
                            onOpenBookmark = { url ->
                                if (floatingOverlayMode == FloatingOverlayMode.WEB_VIDEO) {
                                    floatingOverlayMode = FloatingOverlayMode.NONE
                                }
                                viewModel.openBrowserBookmark(url)
                            },
                            onGoBack = viewModel::browserGoBack,
                            onGoForward = viewModel::browserGoForward,
                            onReloadOrStop = viewModel::browserReloadOrStop,
                            onToggleHome = viewModel::browserToggleHome,
                            onToggleDesktopMode = viewModel::browserToggleDesktopMode,
                            onPlayDetectedMedia = viewModel::playDetectedWebMediaInNativePlayer,
                            onDismissDetectedMedia = viewModel::dismissDetectedWebMedia,
                            onMinimizeToOverlay = {
                                if (browserState.currentUrl.isNotBlank()) {
                                    floatingOverlayMode = FloatingOverlayMode.WEB_VIDEO
                                }
                            },
                            onRestoreFromOverlay = {
                                floatingOverlayMode = FloatingOverlayMode.NONE
                            }
                        )

                        AppTab.SEARCH -> SearchScreen(
                            allTracks = state.allTracks,
                            query = state.searchQuery,
                            currentTrackId = state.currentTrack?.id,
                            isPlaying = state.isPlaying,
                            bottomPadding = listBottomClearance,
                            onQueryChange = viewModel::updateSearchQuery,
                            onPlayTrack = { track, contextList ->
                                viewModel.playTrack(track, contextList)
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onEditTrack = openTrackEditor,
                            onPlayNext = viewModel::playNextInQueue,
                            onAddToQueue = viewModel::addToEndOfQueue,
                            onDeleteLocalTrack = viewModel::removeTrackFromLibrary
                        )
                    }
                }
            }

            // Bottom Dock: Undo Banner + Notification Banner + Floating Mini Player + Morphing Bottom Nav
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                AnimatedVisibility(
                    visible = state.undoNotice != null && !state.isNowPlayingExpanded,
                    enter = slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = SonoraMotionSpecs.intOffsetSpring
                    ) + fadeIn(tween(220)),
                    exit = slideOutVertically(
                        targetOffsetY = { it / 2 },
                        animationSpec = SonoraMotionSpecs.intOffsetSpring
                    ) + fadeOut(tween(180))
                ) {
                    state.undoNotice?.let { notice ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp)
                                .align(Alignment.CenterHorizontally)
                        ) {
                            UndoRemovalGlassBanner(
                                message = notice.message,
                                onUndo = viewModel::undoLastRemoval
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showNotificationBanner,
                    enter = slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = SonoraMotionSpecs.intOffsetSpring
                    ) + fadeIn(tween(220)),
                    exit = slideOutVertically(
                        targetOffsetY = { it / 2 },
                        animationSpec = SonoraMotionSpecs.intOffsetSpring
                    ) + fadeOut(tween(180))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 760.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        NotificationPermissionGlassCard(
                            onAllow = requestNotificationsIfNeeded,
                            onDismiss = { notificationBannerDismissed = true }
                        )
                    }
                }

                // Floating Mini Player with 60Hz spring slide + synchronized alpha fade handoff
                val showMiniPlayer = !isBrowserTab &&
                    !state.isMiniPlayerDismissed &&
                    !state.isNowPlayingExpanded &&
                    floatingOverlayMode != FloatingOverlayMode.MUSIC &&
                    state.currentTrack != null
                AnimatedVisibility(
                    visible = showMiniPlayer,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = SonoraMotionSpecs.intOffsetSpring
                    ) + fadeIn(tween(220)),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = SonoraMotionSpecs.intOffsetSpring
                    ) + fadeOut(tween(180))
                ) {
                    state.currentTrack?.let { activeTrack ->
                        val progress = if (state.durationMs > 0L) {
                            (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp)
                                .align(Alignment.CenterHorizontally)
                        ) {
                            FloatingMiniPlayer(
                                track = activeTrack,
                                isPlaying = state.isPlaying,
                                progressFraction = progress,
                                onExpand = { viewModel.expandNowPlaying() },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onSkipNext = viewModel::skipNext,
                                onSkipPrevious = viewModel::skipPrevious,
                                onDismiss = viewModel::dismissMiniPlayer
                            )
                        }
                    }
                }

                GlassBottomNavigationBar(
                    selectedTab = state.selectedTab,
                    isWebAudioActive = browserState.isWebMediaPlaying,
                    onSelectTab = viewModel::selectTab,
                    modifier = Modifier.onSizeChanged { size ->
                        if (size.height > 0) {
                            bottomNavHeightDp = with(density) { size.height.toDp() }
                        }
                    }
                )
            }

            // Full-Screen Now Playing Sheet Overlay with 60Hz spring + alpha fade
            AnimatedVisibility(
                visible = state.isNowPlayingExpanded && state.currentTrack != null,
                enter = slideInVertically(
                    initialOffsetY = { fullHeight -> fullHeight },
                    animationSpec = SonoraMotionSpecs.intOffsetSpring
                ) + fadeIn(tween(240)),
                exit = slideOutVertically(
                    targetOffsetY = { fullHeight -> fullHeight },
                    animationSpec = SonoraMotionSpecs.intOffsetSpring
                ) + fadeOut(tween(200))
            ) {
                NowPlayingSheet(
                    state = state,
                    onCollapse = viewModel::collapseNowPlaying,
                    onMinimizeToOverlay = {
                        viewModel.collapseNowPlaying()
                        floatingOverlayMode = FloatingOverlayMode.MUSIC
                    },
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onSkipNext = viewModel::skipNext,
                    onSkipPrevious = viewModel::skipPrevious,
                    onSeekTo = viewModel::seekTo,
                    onSetVolume = viewModel::setVolume,
                    onSelectPlaybackSpeed = viewModel::setPlaybackSpeed,
                    onToggleAbLoop = viewModel::toggleAbLoop,
                    onClearAbLoop = viewModel::clearAbLoop,
                    onEditTrack = openTrackEditor,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onTogglePin = viewModel::togglePinTrack,
                    onToggleMode = viewModel::toggleNowPlayingMode,
                    onToggleBilingualLyrics = viewModel::toggleBilingualLyrics,
                    onToggleShuffle = viewModel::toggleShuffle,
                    onCycleRepeat = viewModel::cycleRepeatMode,
                    onToggleAutoMix = viewModel::toggleAutoMix,
                    onOpenSleepTimer = { showSleepTimerSheet = true },
                    onOpenEqualizer = { showEqualizerSheet = true },
                    onJumpToQueueIndex = viewModel::jumpToQueueIndex,
                    onRemoveFromQueue = viewModel::removeFromQueue,
                    onMoveQueueItem = viewModel::moveQueueItem,
                    onPlayNextInQueue = viewModel::playNextInQueue,
                    onAddToEndOfQueue = viewModel::addToEndOfQueue,
                    onImportAudioClick = launchAudioImport,
                    onImportLrcClick = launchLrcImport,
                    onDeleteLocalTrack = viewModel::removeTrackFromLibrary
                )
            }

            // Full-Screen iOS 26 Liquid Glass Settings Overlay with 60fps spring open/close
            AnimatedVisibility(
                visible = showSettingsSheet,
                enter = slideInVertically(
                    initialOffsetY = { fullHeight -> fullHeight / 3 },
                    animationSpec = SonoraMotionSpecs.styleSpring(tokens.isLiquid)
                ) + fadeIn(tween(240)),
                exit = slideOutVertically(
                    targetOffsetY = { fullHeight -> fullHeight / 3 },
                    animationSpec = SonoraMotionSpecs.intOffsetSpring
                ) + fadeOut(tween(190))
            ) {
                SettingsSheet(
                    replaySummary = state.replaySummary,
                    eqState = state.equalizerState,
                    isAutoMixEnabled = state.isAutoMixEnabled,
                    crossfadeSeconds = state.crossfadeSeconds,
                    playbackSpeed = state.playbackSpeed,
                    isAudioFadeEnabled = state.isAudioFadeEnabled,
                    isAutoResumeEnabled = state.isAutoResumeEnabled,
                    isAutoScanEnabled = state.isAutoScanEnabled,
                    isScanningLibrary = state.isScanningLibrary,
                    themeMode = state.themeMode,
                    glassStyle = state.glassStyle,
                    glassTransparency = state.glassTransparency,
                    accentTheme = state.accentTheme,
                    seekBarStyle = state.seekBarStyle,
                    language = state.language,
                    onOpenReplay = { showReplayModal = true },
                    onImportAudio = launchAudioImport,
                    onToggleAutoScan = {
                        val enabled = viewModel.toggleAutoScan()
                        if (enabled) triggerLibraryScan()
                    },
                    onScanNow = triggerLibraryScan,
                    onSelectThemeMode = viewModel::setThemeMode,
                    onSelectGlassStyle = viewModel::setGlassStyle,
                    onSelectGlassTransparency = viewModel::setGlassTransparency,
                    onSelectAccentTheme = viewModel::setAccentTheme,
                    onSelectLanguage = viewModel::setLanguage,
                    onSelectSeekBarStyle = viewModel::setSeekBarStyle,
                    onOpenEqualizer = { showEqualizerSheet = true },
                    onToggleAutoMix = viewModel::toggleAutoMix,
                    onCrossfadeSecondsChange = viewModel::setCrossfadeSeconds,
                    onSelectPlaybackSpeed = viewModel::setPlaybackSpeed,
                    onToggleAudioFade = viewModel::toggleAudioFade,
                    onToggleAutoResume = viewModel::toggleAutoResume,
                    onDismiss = { showSettingsSheet = false }
                )
            }

            // Compact Dynamic Island Pill at top center on Home/Library/Browse while playing audio
            val showWebAudioBanner = browserState.isWebMediaPlaying &&
                floatingOverlayMode != FloatingOverlayMode.WEB_VIDEO &&
                (!isBrowserTab || state.isNowPlayingExpanded)
            val bannerText = state.errorMessage ?: state.statusToast
            val showDynamicIsland = state.isPlaying &&
                !state.isNowPlayingExpanded &&
                !showSettingsSheet &&
                state.currentTrack != null &&
                state.selectedTab != AppTab.SEARCH &&
                !showWebAudioBanner &&
                bannerText == null &&
                !showSplash

            AnimatedVisibility(
                visible = showDynamicIsland,
                enter = slideInVertically(
                    initialOffsetY = { -it },
                    animationSpec = SonoraMotionSpecs.styleSpring(tokens.isLiquid)
                ) + fadeIn(tween(220)) + scaleIn(
                    initialScale = 0.88f,
                    animationSpec = SonoraMotionSpecs.styleSpring(tokens.isLiquid)
                ),
                exit = slideOutVertically(
                    targetOffsetY = { -it },
                    animationSpec = SonoraMotionSpecs.intOffsetSpring
                ) + fadeOut(tween(180)) + scaleOut(targetScale = 0.90f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 6.dp, start = 24.dp, end = 24.dp)
                    .widthIn(max = 260.dp)
            ) {
                state.currentTrack?.let { activeTrack ->
                    DynamicIslandPill(
                        track = activeTrack,
                        isPlaying = state.isPlaying,
                        onClick = { viewModel.expandNowPlaying() }
                    )
                }
            }

            // Sleek top mini-bar banner whenever Web Audio is active outside the Browser tab
            AnimatedVisibility(
                visible = showWebAudioBanner,
                enter = slideInVertically(
                    initialOffsetY = { -it },
                    animationSpec = SonoraMotionSpecs.intOffsetSpring
                ) + fadeIn(tween(220)),
                exit = slideOutVertically(
                    targetOffsetY = { -it },
                    animationSpec = SonoraMotionSpecs.intOffsetSpring
                ) + fadeOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    .widthIn(max = 600.dp)
            ) {
                ActiveWebAudioBanner(
                    title = browserState.activeWebMediaTitle,
                    onJumpToBrowser = viewModel::jumpToBrowserTab,
                    onPauseWebAudio = viewModel::pauseWebMedia
                )
            }

            // Floating glass feedback toast pill at top
            val isError = state.errorMessage != null
            AnimatedVisibility(
                visible = bannerText != null,
                enter = slideInVertically(
                    initialOffsetY = { -it },
                    animationSpec = SonoraMotionSpecs.intOffsetSpring
                ) + fadeIn(tween(200)),
                exit = slideOutVertically(
                    targetOffsetY = { -it },
                    animationSpec = SonoraMotionSpecs.intOffsetSpring
                ) + fadeOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = if (showWebAudioBanner) 72.dp else 12.dp, start = 20.dp, end = 20.dp)
            ) {
                bannerText?.let { msg ->
                    Box(
                        modifier = Modifier
                            .shadow(12.dp, RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (isError) AppleRoseBright.copy(alpha = 0.92f) else tokens.panelSurfaceColor)
                            .border(0.75.dp, tokens.specularTopLeft, RoundedCornerShape(24.dp))
                            .clickable { if (isError) viewModel.dismissError() }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                            .testTag("status_toast_pill")
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isError) Color.White else tokens.primaryText
                        )
                    }
                }
            }

            // Draggable, edge-snapping Floating Music & Video PiP Mini-Overlay above all tabs
            if (!state.isNowPlayingExpanded && !showSettingsSheet && !showSplash) {
                FloatingPipOverlay(
                    mode = floatingOverlayMode,
                    currentTrack = state.currentTrack,
                    isMusicPlaying = state.isPlaying,
                    browserState = browserState,
                    webViewProvider = viewModel::getWebView,
                    bottomClearance = bottomNavHeightDp + 10.dp,
                    onToggleMusicPlayPause = viewModel::togglePlayPause,
                    onToggleWebPlayPause = viewModel::toggleWebMediaPlayback,
                    onExpandMusic = {
                        floatingOverlayMode = FloatingOverlayMode.NONE
                        viewModel.expandNowPlaying()
                    },
                    onExpandWeb = {
                        floatingOverlayMode = FloatingOverlayMode.NONE
                        viewModel.jumpToBrowserTab()
                    },
                    onEnterSystemPip = {
                        onEnterNativePip(16, 9)
                    },
                    onCloseOverlay = {
                        when (floatingOverlayMode) {
                            FloatingOverlayMode.MUSIC -> {
                                if (state.isPlaying) {
                                    viewModel.togglePlayPause()
                                }
                                viewModel.dismissMiniPlayer()
                            }

                            FloatingOverlayMode.WEB_VIDEO -> {
                                viewModel.stopWebMedia()
                            }

                            FloatingOverlayMode.NONE -> Unit
                        }
                        floatingOverlayMode = FloatingOverlayMode.NONE
                    }
                )
            }

            // Animated Dark Glassmorphism Launch Splash Screen showing App Icon + "By Dara"
            if (showSplash) {
                SonoraGlassSplashScreen(
                    onFinished = { showSplash = false }
                )
            }
        }

        if (showSleepTimerSheet) {
            SleepTimerBottomSheet(
                selectedOption = state.sleepTimerOption,
                remainingMs = state.sleepTimerRemainingMs,
                onSelectOption = viewModel::setSleepTimer,
                onDismiss = { showSleepTimerSheet = false }
            )
        }

        if (showEqualizerSheet) {
            EqualizerBottomSheet(
                eqState = state.equalizerState,
                onToggleEqEnabled = viewModel::toggleEqEnabled,
                onSelectPreset = viewModel::selectEqPreset,
                onBandGainChange = viewModel::setEqBandGain,
                onBassBoostChange = viewModel::setBassBoost,
                onDismiss = { showEqualizerSheet = false }
            )
        }

        if (showReplayModal) {
            YourReplayModal(
                summary = state.replaySummary,
                onPlayTrack = { track ->
                    showSettingsSheet = false
                    viewModel.playTrack(track, state.allTracks, expandSheet = true)
                },
                onDismiss = { showReplayModal = false }
            )
        }

        editingTrack?.let { targetTrack ->
            EditTrackInfoDialog(
                track = targetTrack,
                pickedCoverUri = pickedCoverUri,
                onPickCoverClick = {
                    coverArtPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onSave = { title, artist, album ->
                    viewModel.editTrackInfo(targetTrack, title, artist, album, pickedCoverUri)
                    editingTrack = null
                    pickedCoverUri = null
                },
                onDismiss = {
                    editingTrack = null
                    pickedCoverUri = null
                }
            )
        }

        if (showRemoveDefaultsDialog) {
            RemoveDefaultsConfirmDialog(
                demoCount = state.remainingDemoCount.coerceAtLeast(1),
                onConfirm = viewModel::removeAllDemoTracks,
                onDismiss = { showRemoveDefaultsDialog = false }
            )
        }
    }
}

@Composable
private fun NotificationPermissionGlassCard(
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalSonoraGlassTokens.current
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(14.dp, shape)
            .liquidGlassSurface(
                tokens = tokens,
                cornerRadius = 18.dp,
                shape = shape,
                usePanelSurface = true
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("notification_permission_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(AppleRoseBright.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = AppleRoseBright,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.notification_permission_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.primaryText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.notification_permission_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.secondaryText
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("notification_permission_dismiss_btn")
            ) {
                Text(
                    text = stringResource(R.string.notification_permission_dismiss),
                    color = tokens.secondaryText
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Button(
                onClick = onAllow,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppleRoseBright,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("notification_permission_allow_btn")
            ) {
                Text(
                    text = stringResource(R.string.notification_permission_allow),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
