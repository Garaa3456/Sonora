package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArtworkMetadataHelper
import com.example.audio.DemoAudioGenerator
import com.example.audio.SonoraPlayerEngine
import com.example.widget.SonoraWidgetProvider
import com.example.browser.BackgroundWebView
import com.example.browser.BrowserBookmark
import com.example.browser.BrowserSessionManager
import com.example.browser.BrowserUiState
import com.example.browser.DetectedWebMedia
import com.example.data.DemoTracks
import com.example.data.MusicRepository
import com.example.data.RemovedTrackSnapshot
import com.example.data.SonoraDatabase
import com.example.model.AbLoopState
import com.example.model.AccentTheme
import com.example.model.AppLanguage
import com.example.model.AppTab
import com.example.model.EqPreset
import com.example.model.EqualizerState
import com.example.model.GlassStyle
import com.example.model.GlassThemeMode
import com.example.model.GlassTransparency
import com.example.model.LibraryFilter
import com.example.model.NowPlayingMode
import com.example.model.RepeatMode
import com.example.model.ReplayArtistStat
import com.example.model.ReplaySummary
import com.example.model.SeekBarStyle
import com.example.model.SleepTimerOption
import com.example.model.Track
import com.example.model.TrackPalette
import com.example.model.UndoRemovalNotice
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

data class MusicUiState(
    val allTracks: List<Track> = DemoTracks.tracks,
    val pinnedTracks: List<Track> = emptyList(),
    val queue: List<Track> = DemoTracks.tracks,
    val upNextTracks: List<Pair<Int, Track>> = emptyList(),
    val currentQueueIndex: Int = 0,
    val currentTrack: Track? = DemoTracks.tracks.firstOrNull(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = DemoTracks.tracks.firstOrNull()?.durationMs ?: 64_000L,
    val volume: Float = 0.72f,
    val playbackSpeed: Float = 1.0f,
    val abLoop: AbLoopState = AbLoopState(),
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isAutoMixEnabled: Boolean = false,
    val crossfadeSeconds: Int = 3,
    val isAudioFadeEnabled: Boolean = true,
    val isAutoResumeEnabled: Boolean = true,
    val isAutoScanEnabled: Boolean = false,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepTimerRemainingMs: Long = 0L,
    val equalizerState: EqualizerState = EqualizerState(),
    val showBilingualLyrics: Boolean = true,
    val themeMode: GlassThemeMode = GlassThemeMode.DARK,
    val glassStyle: GlassStyle = GlassStyle.LIQUID,
    val glassTransparency: GlassTransparency = GlassTransparency.BALANCED,
    val accentTheme: AccentTheme = AccentTheme.APPLE_RED,
    val seekBarStyle: SeekBarStyle = SeekBarStyle.CAPSULE,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val replaySummary: ReplaySummary = ReplaySummary(),
    val selectedTab: AppTab = AppTab.HOME,
    val libraryFilter: LibraryFilter = LibraryFilter.ALL,
    val searchQuery: String = "",
    val isNowPlayingExpanded: Boolean = false,
    val isMiniPlayerDismissed: Boolean = false,
    val nowPlayingMode: NowPlayingMode = NowPlayingMode.ARTWORK,
    val recentlyPlayedIds: List<String> = DemoTracks.tracks.map { it.id },
    val hasRemainingDemoTracks: Boolean = true,
    val hasRemovedDemoTracks: Boolean = false,
    val remainingDemoCount: Int = DemoTracks.tracks.size,
    val isScanningLibrary: Boolean = false,
    val undoNotice: UndoRemovalNotice? = null,
    val statusToast: String? = null,
    val errorMessage: String? = null
) {
    val activeLyricIndex: Int
        get() {
            val lyrics = currentTrack?.lyrics ?: return -1
            if (lyrics.isEmpty()) return -1
            var active = 0
            for (i in lyrics.indices) {
                if (positionMs >= lyrics[i].timestampMs) {
                    active = i
                } else {
                    break
                }
            }
            return active
        }
}

private data class UiSessionState(
    val selectedTab: AppTab = AppTab.HOME,
    val libraryFilter: LibraryFilter = LibraryFilter.ALL,
    val searchQuery: String = "",
    val isNowPlayingExpanded: Boolean = false,
    val isMiniPlayerDismissed: Boolean = false,
    val nowPlayingMode: NowPlayingMode = NowPlayingMode.ARTWORK,
    val recentlyPlayedIds: List<String> = DemoTracks.tracks.map { it.id },
    val isAutoMixEnabled: Boolean = false,
    val crossfadeSeconds: Int = 3,
    val isAudioFadeEnabled: Boolean = true,
    val isAutoResumeEnabled: Boolean = true,
    val isAutoScanEnabled: Boolean = false,
    val abLoop: AbLoopState = AbLoopState(),
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepTimerRemainingMs: Long = 0L,
    val equalizerState: EqualizerState = EqualizerState(),
    val showBilingualLyrics: Boolean = true,
    val themeMode: GlassThemeMode = GlassThemeMode.DARK,
    val glassStyle: GlassStyle = GlassStyle.LIQUID,
    val glassTransparency: GlassTransparency = GlassTransparency.BALANCED,
    val accentTheme: AccentTheme = AccentTheme.APPLE_RED,
    val seekBarStyle: SeekBarStyle = SeekBarStyle.CAPSULE,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val isScanningLibrary: Boolean = false,
    val undoNotice: UndoRemovalNotice? = null,
    val statusToast: String? = null
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SonoraDatabase.getInstance(application)
    private val repository = MusicRepository(application, database.musicDao())
    private val playerEngine = SonoraPlayerEngine(application)
    private val browserManager = BrowserSessionManager(
        context = application,
        onWebMediaStarted = {
            playerEngine.pause()
        }
    )

    private val tracksFlow = MutableStateFlow(DemoTracks.tracks)
    private val webStreamTracksFlow = MutableStateFlow<List<Track>>(emptyList())
    private val pinnedIdsFlow = MutableStateFlow<List<String>>(emptyList())
    private val removedDemoIdsFlow = MutableStateFlow<List<String>>(emptyList())
    private val uiSession = MutableStateFlow(
        UiSessionState(
            isAutoMixEnabled = repository.readAutoMixEnabled(),
            crossfadeSeconds = repository.readCrossfadeSeconds(),
            isAudioFadeEnabled = repository.readAudioFadeEnabled(),
            isAutoResumeEnabled = repository.readAutoResumeEnabled(),
            isAutoScanEnabled = repository.readAutoScanEnabled(),
            themeMode = repository.readThemeMode(),
            glassStyle = repository.readGlassStyle(),
            glassTransparency = repository.readGlassTransparency(),
            accentTheme = repository.readAccentTheme(),
            seekBarStyle = repository.readSeekBarStyle(),
            language = repository.readLanguage()
        )
    )
    private var hasBootstrappedQueue = false
    private var sleepTimerJob: Job? = null
    private var undoDismissJob: Job? = null
    private var lastRemovedSnapshot: RemovedTrackSnapshot? = null
    private var lastRecordedPlayTrackId: String? = null
    private var lastBookmarkSavedAtMs: Long = 0L
    private var lastListenTickWallMs: Long = 0L
    private var accumulatedListenMs: Long = 0L
    private var accumulatedListenTrackId: String? = null

    val browserState: StateFlow<BrowserUiState> = browserManager.state
    val browserBookmarks: List<BrowserBookmark> = browserManager.bookmarks

    private val libraryStateFlow = combine(
        tracksFlow,
        webStreamTracksFlow,
        pinnedIdsFlow,
        removedDemoIdsFlow
    ) { libraryTracks, webStreams, pinnedIds, removedDemoIds ->
        Quadruple(libraryTracks, webStreams, pinnedIds, removedDemoIds)
    }

    val uiState: StateFlow<MusicUiState> = combine(
        libraryStateFlow,
        uiSession,
        playerEngine.state
    ) { libState, sess, playback ->
        val (libraryTracks, webStreams, pinnedIds, removedDemoIds) = libState
        val combinedPool = libraryTracks + webStreams
        val byId = combinedPool.associateBy { it.id }

        val resolvedQueue = playback.queueMediaIds.mapNotNull { byId[it] }
            .ifEmpty { libraryTracks }
        val activeTrack = if (combinedPool.isEmpty()) {
            null
        } else {
            playback.currentMediaId?.let { byId[it] }
                ?: resolvedQueue.getOrNull(playback.currentMediaItemIndex)
                ?: libraryTracks.firstOrNull()
        }

        val resolvedPinned = pinnedIds.mapNotNull { byId[it] }.take(MAX_PINNED_TRACKS)

        val resolvedUpNext = if (playback.upNextOrder.isNotEmpty()) {
            playback.upNextOrder.mapNotNull { (windowIdx, mediaId) ->
                byId[mediaId]?.let { windowIdx to it }
            }
        } else if (playback.queueMediaIds.isEmpty() && libraryTracks.size > 1) {
            libraryTracks.drop(1).mapIndexed { i, track -> (i + 1) to track }
        } else {
            emptyList()
        }

        val effectiveDuration = if (playback.durationMs > 0L) {
            playback.durationMs
        } else {
            activeTrack?.durationMs ?: 0L
        }

        val remainingDemos = libraryTracks.count { it.isDemo }
        val replaySummary = computeReplaySummary(libraryTracks)

        MusicUiState(
            allTracks = libraryTracks,
            pinnedTracks = resolvedPinned,
            queue = resolvedQueue,
            upNextTracks = resolvedUpNext,
            currentQueueIndex = playback.currentMediaItemIndex,
            currentTrack = activeTrack,
            isPlaying = playback.isPlaying,
            isBuffering = playback.isBuffering,
            positionMs = playback.positionMs,
            durationMs = effectiveDuration,
            volume = playback.volume,
            playbackSpeed = playback.playbackSpeed,
            abLoop = if (sess.abLoop.trackId == activeTrack?.id) sess.abLoop else AbLoopState(),
            isShuffleEnabled = playback.isShuffleEnabled,
            repeatMode = playback.repeatMode,
            isAutoMixEnabled = sess.isAutoMixEnabled,
            crossfadeSeconds = sess.crossfadeSeconds,
            isAudioFadeEnabled = sess.isAudioFadeEnabled,
            isAutoResumeEnabled = sess.isAutoResumeEnabled,
            isAutoScanEnabled = sess.isAutoScanEnabled,
            sleepTimerOption = sess.sleepTimerOption,
            sleepTimerRemainingMs = sess.sleepTimerRemainingMs,
            equalizerState = sess.equalizerState,
            showBilingualLyrics = sess.showBilingualLyrics,
            themeMode = sess.themeMode,
            glassStyle = sess.glassStyle,
            glassTransparency = sess.glassTransparency,
            accentTheme = sess.accentTheme,
            seekBarStyle = sess.seekBarStyle,
            language = sess.language,
            replaySummary = replaySummary,
            selectedTab = sess.selectedTab,
            libraryFilter = sess.libraryFilter,
            searchQuery = sess.searchQuery,
            isNowPlayingExpanded = sess.isNowPlayingExpanded && activeTrack != null,
            isMiniPlayerDismissed = sess.isMiniPlayerDismissed || activeTrack == null,
            nowPlayingMode = sess.nowPlayingMode,
            recentlyPlayedIds = sess.recentlyPlayedIds,
            hasRemainingDemoTracks = remainingDemos > 0,
            hasRemovedDemoTracks = removedDemoIds.isNotEmpty(),
            remainingDemoCount = remainingDemos,
            isScanningLibrary = sess.isScanningLibrary,
            undoNotice = sess.undoNotice,
            statusToast = sess.statusToast,
            errorMessage = playback.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MusicUiState()
    )

    init {
        playerEngine.setAudioFadeEnabled(uiSession.value.isAudioFadeEnabled)
        playerEngine.setPlaybackSpeed(repository.readDefaultPlaybackSpeed())
        playerEngine.setAutoMix(
            enabled = uiSession.value.isAutoMixEnabled,
            durationSeconds = uiSession.value.crossfadeSeconds
        )
        viewModelScope.launch {
            DemoAudioGenerator.prewarmAll(getApplication())
        }
        viewModelScope.launch {
            repository.allTracks.collect { loadedTracks ->
                tracksFlow.value = loadedTracks
                if (!hasBootstrappedQueue && loadedTracks.isNotEmpty()) {
                    hasBootstrappedQueue = true
                    val bookmark = if (uiSession.value.isAutoResumeEnabled) {
                        repository.readLastPlaybackBookmark()
                    } else {
                        null
                    }
                    val savedIndex = bookmark?.let { bm ->
                        loadedTracks.indexOfFirst { it.id == bm.trackId }.takeIf { it >= 0 }
                    } ?: 0
                    val savedPos = if (bookmark != null && loadedTracks.getOrNull(savedIndex)?.id == bookmark.trackId) {
                        bookmark.positionMs
                    } else {
                        0L
                    }
                    playerEngine.initializeQueueIfEmpty(
                        tracks = loadedTracks,
                        startIndex = savedIndex,
                        startPositionMs = savedPos
                    )
                    loadedTracks.getOrNull(savedIndex)?.let { initialTrack ->
                        SonoraWidgetProvider.saveStateAndRefresh(
                            context = getApplication(),
                            title = initialTrack.title,
                            artist = initialTrack.artist,
                            isPlaying = playerEngine.state.value.isPlaying,
                            hasTrack = true,
                            artworkFilePath = initialTrack.artworkFilePath,
                            artworkResId = initialTrack.artworkResId
                        )
                    }
                } else if (loadedTracks.isEmpty() && webStreamTracksFlow.value.isEmpty()) {
                    SonoraWidgetProvider.saveStateAndRefresh(
                        context = getApplication(),
                        title = null,
                        artist = null,
                        isPlaying = false,
                        hasTrack = false
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.pinnedIds.collect { ids ->
                pinnedIdsFlow.value = ids
            }
        }
        viewModelScope.launch {
            repository.removedDemoIds.collect { ids ->
                removedDemoIdsFlow.value = ids
            }
        }
        viewModelScope.launch {
            playerEngine.state.collect { playback ->
                val activeId = playback.currentMediaId
                val now = System.currentTimeMillis()
                if (!activeId.isNullOrBlank()) {
                    recordRecentlyPlayed(activeId)
                    if (playback.isPlaying && lastRecordedPlayTrackId != activeId) {
                        lastRecordedPlayTrackId = activeId
                        viewModelScope.launch {
                            repository.recordPlay(activeId)
                        }
                    }

                    // Auto-Resume bookmark persistence (every ~1.5s during playback or whenever paused)
                    if (uiSession.value.isAutoResumeEnabled &&
                        (!playback.isPlaying || (now - lastBookmarkSavedAtMs) >= 1_500L)
                    ) {
                        lastBookmarkSavedAtMs = now
                        repository.saveLastPlaybackBookmark(activeId, playback.positionMs)
                    }

                    // Track real listening duration for Your Replay stats
                    if (playback.isPlaying) {
                        if (accumulatedListenTrackId == activeId && lastListenTickWallMs > 0L) {
                            val delta = (now - lastListenTickWallMs).coerceIn(0L, 1_500L)
                            accumulatedListenMs += delta
                            if (accumulatedListenMs >= 3_000L) {
                                val toCommit = accumulatedListenMs
                                accumulatedListenMs = 0L
                                viewModelScope.launch {
                                    repository.addListenDuration(activeId, toCommit)
                                }
                            }
                        } else {
                            accumulatedListenTrackId = activeId
                            accumulatedListenMs = 0L
                        }
                        lastListenTickWallMs = now
                    } else {
                        if (accumulatedListenMs >= 1_000L && accumulatedListenTrackId != null) {
                            val commitId = accumulatedListenTrackId!!
                            val toCommit = accumulatedListenMs
                            accumulatedListenMs = 0L
                            viewModelScope.launch {
                                repository.addListenDuration(commitId, toCommit)
                            }
                        }
                        lastListenTickWallMs = 0L
                    }

                    // Clear A-B loop if track changed, or loop back from B -> A during active playback
                    val loop = uiSession.value.abLoop
                    if (loop.trackId != null && loop.trackId != activeId) {
                        uiSession.value = uiSession.value.copy(abLoop = AbLoopState())
                    } else if (loop.isActive && loop.trackId == activeId && playback.isPlaying) {
                        val a = loop.pointAMs ?: 0L
                        val b = loop.pointBMs ?: Long.MAX_VALUE
                        if (playback.positionMs >= b) {
                            playerEngine.seekTo(a)
                        }
                    }
                }
            }
        }
    }

    private fun computeReplaySummary(tracks: List<Track>): ReplaySummary {
        val totalListenMs = tracks.sumOf { it.totalListenMs }
        val totalPlays = tracks.sumOf { it.playCount }
        val mostPlayed = tracks
            .filter { it.playCount > 0 || it.totalListenMs > 0L }
            .maxWithOrNull(compareBy<Track> { it.playCount }.thenBy { it.totalListenMs })
        val topArtists = tracks
            .filter { it.playCount > 0 || it.totalListenMs > 0L }
            .groupBy { it.artist }
            .map { (artist, artistTracks) ->
                ReplayArtistStat(
                    artist = artist,
                    playCount = artistTracks.sumOf { it.playCount },
                    totalListenMs = artistTracks.sumOf { it.totalListenMs }
                )
            }
            .sortedWith(compareByDescending<ReplayArtistStat> { it.totalListenMs }.thenByDescending { it.playCount })
            .take(3)
        return ReplaySummary(
            totalListenMs = totalListenMs,
            totalPlays = totalPlays,
            mostPlayedTrack = mostPlayed,
            topArtists = topArtists
        )
    }

    // --- Navigation, Appearance & UI ---
    fun selectTab(tab: AppTab) {
        uiSession.value = uiSession.value.copy(selectedTab = tab)
    }

    fun jumpToBrowserTab() {
        uiSession.value = uiSession.value.copy(
            selectedTab = AppTab.BROWSER,
            isNowPlayingExpanded = false
        )
    }

    fun selectLibraryFilter(filter: LibraryFilter) {
        uiSession.value = uiSession.value.copy(libraryFilter = filter)
    }

    fun updateSearchQuery(query: String) {
        uiSession.value = uiSession.value.copy(searchQuery = query)
    }

    fun setThemeMode(mode: GlassThemeMode) {
        repository.saveThemeMode(mode)
        uiSession.value = uiSession.value.copy(themeMode = mode)
    }

    fun setGlassStyle(style: GlassStyle) {
        repository.saveGlassStyle(style)
        uiSession.value = uiSession.value.copy(glassStyle = style)
    }

    fun setGlassTransparency(transparency: GlassTransparency) {
        repository.saveGlassTransparency(transparency)
        uiSession.value = uiSession.value.copy(glassTransparency = transparency)
    }

    fun setAccentTheme(accent: AccentTheme) {
        repository.saveAccentTheme(accent)
        uiSession.value = uiSession.value.copy(accentTheme = accent)
    }

    fun setSeekBarStyle(style: SeekBarStyle) {
        repository.saveSeekBarStyle(style)
        uiSession.value = uiSession.value.copy(seekBarStyle = style)
    }

    fun setLanguage(language: AppLanguage) {
        repository.saveLanguage(language)
        uiSession.value = uiSession.value.copy(language = language)
    }

    fun editTrackInfo(
        track: Track,
        newTitle: String,
        newArtist: String,
        newAlbum: String,
        pickedCoverUri: Uri?
    ) {
        viewModelScope.launch {
            ArtworkMetadataHelper.invalidateCache(track.id)
            repository.saveTrackEdit(track, newTitle, newArtist, newAlbum, pickedCoverUri)
            // Wait briefly for Room flow emission so updated artworkFilePath is present
            delay(80L)
            val refreshed = tracksFlow.value.firstOrNull { it.id == track.id } ?: track.copy(
                title = newTitle.trim().ifBlank { track.title },
                artist = newArtist.trim().ifBlank { track.artist },
                album = newAlbum.trim().ifBlank { track.album }
            )
            playerEngine.updateTrackMetadata(refreshed)
            if (uiState.value.currentTrack?.id == refreshed.id) {
                SonoraWidgetProvider.saveStateAndRefresh(
                    context = getApplication(),
                    title = refreshed.title,
                    artist = refreshed.artist,
                    isPlaying = uiState.value.isPlaying,
                    hasTrack = true,
                    artworkFilePath = refreshed.artworkFilePath,
                    artworkResId = refreshed.artworkResId
                )
            }
            showToast("Updated \"${refreshed.title}\"")
        }
    }

    fun toggleAudioFade() {
        val next = !uiSession.value.isAudioFadeEnabled
        repository.saveAudioFadeEnabled(next)
        uiSession.value = uiSession.value.copy(isAudioFadeEnabled = next)
        playerEngine.setAudioFadeEnabled(next)
        showToast(if (next) "Audio Fade on Play/Pause On" else "Audio Fade on Play/Pause Off")
    }

    fun toggleAutoResume() {
        val next = !uiSession.value.isAutoResumeEnabled
        repository.saveAutoResumeEnabled(next)
        if (!next) {
            repository.clearLastPlaybackBookmark()
        }
        uiSession.value = uiSession.value.copy(isAutoResumeEnabled = next)
        showToast(if (next) "Auto-Resume Last Track On" else "Auto-Resume Last Track Off")
    }

    fun toggleAutoScan(): Boolean {
        val next = !uiSession.value.isAutoScanEnabled
        repository.saveAutoScanEnabled(next)
        uiSession.value = uiSession.value.copy(isAutoScanEnabled = next)
        showToast(if (next) "Auto-Scan Device Folders On" else "Auto-Scan Device Folders Off")
        return next
    }

    fun expandNowPlaying(mode: NowPlayingMode = uiSession.value.nowPlayingMode) {
        if (uiState.value.currentTrack == null && uiState.value.allTracks.isEmpty()) return
        playerEngine.refreshSystemVolume()
        uiSession.value = uiSession.value.copy(
            isNowPlayingExpanded = true,
            isMiniPlayerDismissed = false,
            nowPlayingMode = mode
        )
    }

    fun collapseNowPlaying() {
        uiSession.value = uiSession.value.copy(isNowPlayingExpanded = false)
    }

    /**
     * Triggered by the Close (X) button on the floating Mini Player:
     * pauses/stops playback, resets position to 0:00, clears MediaSession playback state,
     * and smoothly dismisses the Mini Player until a new song is played.
     */
    fun dismissMiniPlayer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        playerEngine.stopAndDismiss()
        uiSession.value = uiSession.value.copy(
            isMiniPlayerDismissed = true,
            isNowPlayingExpanded = false,
            sleepTimerOption = SleepTimerOption.OFF,
            sleepTimerRemainingMs = 0L
        )
    }

    fun toggleNowPlayingMode(target: NowPlayingMode) {
        val current = uiSession.value.nowPlayingMode
        val next = if (current == target) NowPlayingMode.ARTWORK else target
        uiSession.value = uiSession.value.copy(nowPlayingMode = next)
    }

    fun toggleBilingualLyrics() {
        val next = !uiSession.value.showBilingualLyrics
        uiSession.value = uiSession.value.copy(showBilingualLyrics = next)
    }

    // --- Playback Controls ---
    fun playTrack(track: Track, contextList: List<Track> = tracksFlow.value, expandSheet: Boolean = false) {
        browserManager.pauseWebMedia()
        playerEngine.setFadeGain(1.0f)
        val list = contextList.ifEmpty { listOf(track) }
        val startIndex = list.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        recordRecentlyPlayed(track.id)
        uiSession.value = uiSession.value.copy(
            isMiniPlayerDismissed = false,
            isNowPlayingExpanded = if (expandSheet) true else uiSession.value.isNowPlayingExpanded
        )
        playerEngine.setQueueAndPlay(list, startIndex = startIndex, autoPlay = true)
    }

    fun playAll(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        browserManager.pauseWebMedia()
        playerEngine.setFadeGain(1.0f)
        recordRecentlyPlayed(tracks.first().id)
        uiSession.value = uiSession.value.copy(isMiniPlayerDismissed = false)
        playerEngine.setQueueAndPlay(tracks, startIndex = 0, autoPlay = true, shuffleEnabled = false)
    }

    fun shuffleAll(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        browserManager.pauseWebMedia()
        playerEngine.setFadeGain(1.0f)
        val shuffled = tracks.shuffled()
        recordRecentlyPlayed(shuffled.first().id)
        uiSession.value = uiSession.value.copy(isMiniPlayerDismissed = false)
        playerEngine.setQueueAndPlay(shuffled, startIndex = 0, autoPlay = true, shuffleEnabled = true)
        showToast("Shuffling ${tracks.size} tracks")
    }

    fun togglePlayPause() {
        if (!playerEngine.state.value.isPlaying) {
            browserManager.pauseWebMedia()
            uiSession.value = uiSession.value.copy(isMiniPlayerDismissed = false)
        }
        playerEngine.togglePlayPause()
    }

    fun seekTo(positionMs: Long) {
        playerEngine.seekTo(positionMs)
    }

    fun setVolume(fraction: Float) {
        playerEngine.setVolume(fraction)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 2.0f)
        repository.saveDefaultPlaybackSpeed(clamped)
        playerEngine.setPlaybackSpeed(clamped)
        val formatted = if (clamped % 1f == 0f) "${clamped.toInt()}x" else "${clamped}x"
        showToast("Playback speed $formatted")
    }

    /**
     * Cycles A-B Loop for the current track:
     * Off -> Set Point A -> Set Point B (looping A..B) -> Off.
     */
    fun toggleAbLoop() {
        val stateNow = uiState.value
        val activeTrack = stateNow.currentTrack ?: return
        val pos = stateNow.positionMs.coerceAtLeast(0L)
        val dur = stateNow.durationMs.coerceAtLeast(pos + 1_000L)
        val current = uiSession.value.abLoop

        if (current.trackId != activeTrack.id || current.pointAMs == null) {
            uiSession.value = uiSession.value.copy(
                abLoop = AbLoopState(trackId = activeTrack.id, pointAMs = pos, pointBMs = null)
            )
            showToast("Loop A set at ${formatSimpleTime(pos)} · Tap again for B")
        } else if (current.pointBMs == null) {
            val rawA = current.pointAMs
            val (pointA, pointB) = when {
                pos >= rawA + 800L -> rawA to pos
                rawA >= pos + 800L -> pos to rawA
                else -> rawA to (rawA + 5_000L).coerceAtMost(dur)
            }
            uiSession.value = uiSession.value.copy(
                abLoop = AbLoopState(trackId = activeTrack.id, pointAMs = pointA, pointBMs = pointB)
            )
            playerEngine.seekTo(pointA)
            showToast("A–B Loop: ${formatSimpleTime(pointA)} – ${formatSimpleTime(pointB)}")
        } else {
            uiSession.value = uiSession.value.copy(abLoop = AbLoopState())
            showToast("A–B Loop Off")
        }
    }

    fun clearAbLoop() {
        if (uiSession.value.abLoop.pointAMs != null) {
            uiSession.value = uiSession.value.copy(abLoop = AbLoopState())
            showToast("A–B Loop Off")
        }
    }

    private fun formatSimpleTime(ms: Long): String {
        val sec = (ms / 1000L).coerceAtLeast(0L)
        return "${sec / 60L}:${(sec % 60L).toString().padStart(2, '0')}"
    }

    fun skipNext() {
        playerEngine.setFadeGain(1.0f)
        playerEngine.skipNext()
    }

    fun skipPrevious() {
        playerEngine.setFadeGain(1.0f)
        playerEngine.skipPrevious()
    }

    fun jumpToQueueIndex(index: Int) {
        browserManager.pauseWebMedia()
        playerEngine.setFadeGain(1.0f)
        uiSession.value = uiSession.value.copy(isMiniPlayerDismissed = false)
        playerEngine.jumpToQueueIndex(index)
    }

    fun toggleShuffle() {
        val enabled = playerEngine.toggleShuffle()
        showToast(if (enabled) "Shuffle On" else "Shuffle Off")
    }

    fun cycleRepeatMode() {
        val next = playerEngine.cycleRepeatMode()
        val label = when (next) {
            RepeatMode.OFF -> "Repeat Off"
            RepeatMode.ALL -> "Repeat All"
            RepeatMode.ONE -> "Repeat One"
        }
        showToast(label)
    }

    // --- AutoMix Crossfade (0-5s) ---
    fun toggleAutoMix() {
        val next = !uiSession.value.isAutoMixEnabled
        val secs = uiSession.value.crossfadeSeconds
        repository.saveAutoMixEnabled(next)
        uiSession.value = uiSession.value.copy(isAutoMixEnabled = next)
        playerEngine.setAutoMix(enabled = next, durationSeconds = secs)
        showToast(if (next) "AutoMix Crossfade (${secs}s) On" else "AutoMix Crossfade Off")
    }

    fun setCrossfadeSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 5)
        repository.saveCrossfadeSeconds(clamped)
        val shouldEnable = clamped > 0 && (uiSession.value.isAutoMixEnabled || clamped > 0)
        if (clamped == 0) {
            repository.saveAutoMixEnabled(false)
        } else if (!uiSession.value.isAutoMixEnabled) {
            repository.saveAutoMixEnabled(true)
        }
        uiSession.value = uiSession.value.copy(
            crossfadeSeconds = clamped,
            isAutoMixEnabled = shouldEnable
        )
        playerEngine.setAutoMix(enabled = shouldEnable, durationSeconds = clamped)
    }

    // --- Sleep Timer with 5-Second Gradual Fade-Out ---
    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        playerEngine.setFadeGain(1.0f)

        if (option == SleepTimerOption.OFF) {
            uiSession.value = uiSession.value.copy(
                sleepTimerOption = SleepTimerOption.OFF,
                sleepTimerRemainingMs = 0L
            )
            showToast("Sleep Timer Off")
            return
        }

        val initialRemaining = option.durationMs?.takeIf { it > 0L } ?: 0L
        uiSession.value = uiSession.value.copy(
            sleepTimerOption = option,
            sleepTimerRemainingMs = initialRemaining
        )
        showToast("Sleep Timer: ${option.label}")

        sleepTimerJob = viewModelScope.launch {
            if (option == SleepTimerOption.END_OF_TRACK) {
                val startTrackId = playerEngine.state.value.currentMediaId
                while (isActive) {
                    val pb = playerEngine.state.value
                    val dur = pb.durationMs
                    val pos = pb.positionMs
                    val trackChanged = startTrackId != null && pb.currentMediaId != null && pb.currentMediaId != startTrackId

                    if (trackChanged) {
                        finishSleepTimerFadeOut(alreadyFaded = true)
                        break
                    }
                    if (dur > 0L) {
                        val remaining = (dur - pos).coerceAtLeast(0L)
                        uiSession.value = uiSession.value.copy(sleepTimerRemainingMs = remaining)
                        if (pb.isPlaying && remaining <= SLEEP_FADE_MS) {
                            val gain = (remaining.toFloat() / SLEEP_FADE_MS.toFloat()).coerceIn(0f, 1f)
                            playerEngine.setFadeGain(gain)
                            if (remaining <= 220L) {
                                finishSleepTimerFadeOut(alreadyFaded = true)
                                break
                            }
                        } else {
                            playerEngine.setFadeGain(1.0f)
                        }
                    }
                    delay(150L)
                }
            } else {
                val targetEndMs = System.currentTimeMillis() + initialRemaining
                while (isActive) {
                    val remaining = (targetEndMs - System.currentTimeMillis()).coerceAtLeast(0L)
                    uiSession.value = uiSession.value.copy(sleepTimerRemainingMs = remaining)

                    if (remaining <= SLEEP_FADE_MS) {
                        val gain = (remaining.toFloat() / SLEEP_FADE_MS.toFloat()).coerceIn(0f, 1f)
                        playerEngine.setFadeGain(gain)
                    }
                    if (remaining <= 0L) {
                        finishSleepTimerFadeOut(alreadyFaded = true)
                        break
                    }
                    delay(if (remaining <= SLEEP_FADE_MS + 500L) 120L else 500L)
                }
            }
        }
    }

    private fun finishSleepTimerFadeOut(alreadyFaded: Boolean) {
        if (!alreadyFaded) {
            playerEngine.setFadeGain(0f)
        }
        playerEngine.pause(smoothFade = false)
        browserManager.pauseWebMedia()
        playerEngine.setFadeGain(1.0f)
        uiSession.value = uiSession.value.copy(
            sleepTimerOption = SleepTimerOption.OFF,
            sleepTimerRemainingMs = 0L
        )
        showToast("Sleep Timer paused playback")
    }

    // --- 5-Band Audio Equalizer & Bass Boost ---
    fun toggleEqEnabled() {
        val current = uiSession.value.equalizerState
        val updated = current.copy(isEnabled = !current.isEnabled)
        uiSession.value = uiSession.value.copy(equalizerState = updated)
        playerEngine.applyEqualizer(updated.isEnabled, updated.bandsDb)
    }

    fun selectEqPreset(preset: EqPreset) {
        val current = uiSession.value.equalizerState
        val updated = current.copy(
            isEnabled = true,
            selectedPreset = preset,
            bandsDb = preset.bandsDb
        )
        uiSession.value = uiSession.value.copy(equalizerState = updated)
        playerEngine.applyEqualizer(true, updated.bandsDb)
    }

    fun setEqBandGain(bandIndex: Int, gainDb: Float) {
        val current = uiSession.value.equalizerState
        if (bandIndex !in current.bandsDb.indices) return
        val mutable = current.bandsDb.toMutableList()
        mutable[bandIndex] = gainDb.coerceIn(-12f, 12f)
        val updated = current.copy(
            isEnabled = true,
            selectedPreset = EqPreset.CUSTOM,
            bandsDb = mutable
        )
        uiSession.value = uiSession.value.copy(equalizerState = updated)
        playerEngine.applyEqualizer(true, updated.bandsDb)
    }

    fun setBassBoost(strengthFraction: Float) {
        val clamped = strengthFraction.coerceIn(0f, 1f)
        val current = uiSession.value.equalizerState
        uiSession.value = uiSession.value.copy(
            equalizerState = current.copy(bassBoostStrength = clamped)
        )
        playerEngine.setBassBoost(clamped)
    }

    // --- Favorites & Pinned (up to 6) ---
    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            repository.toggleFavorite(track.id, track.isFavorite)
            showToast(if (track.isFavorite) "Removed from Favorites" else "Added to Favorites")
        }
    }

    fun togglePinTrack(track: Track) {
        viewModelScope.launch {
            if (track.isPinned) {
                repository.setPinned(track.id, false)
                showToast("Unpinned \"${track.title}\"")
            } else {
                if (pinnedIdsFlow.value.size >= MAX_PINNED_TRACKS) {
                    showToast("Up to $MAX_PINNED_TRACKS favorites can be pinned")
                    return@launch
                }
                repository.setPinned(track.id, true)
                if (!track.isFavorite) {
                    repository.toggleFavorite(track.id, currentlyFavorite = false)
                }
                showToast("Pinned \"${track.title}\" to Library")
            }
        }
    }

    // --- Remove Track (Demo or Local) with 4-Second Undo + Clear/Restore Default Demos ---
    fun removeTrackFromLibrary(track: Track) {
        viewModelScope.launch {
            val wasActive = playerEngine.state.value.currentMediaId == track.id
            val wasPlaying = playerEngine.state.value.isPlaying
            val remainingTracks = tracksFlow.value.filterNot { it.id == track.id }

            val snapshot = repository.removeTrackFromLibrary(track)
            lastRemovedSnapshot = snapshot
            playerEngine.removeTrackById(track.id)

            if (remainingTracks.isEmpty()) {
                playerEngine.stopAndDismiss()
                uiSession.value = uiSession.value.copy(
                    isMiniPlayerDismissed = true,
                    isNowPlayingExpanded = false
                )
            } else if (wasActive) {
                playerEngine.setQueueAndPlay(remainingTracks, startIndex = 0, autoPlay = wasPlaying)
            }

            showUndoNotice(track)
        }
    }

    fun undoLastRemoval() {
        val snapshot = lastRemovedSnapshot ?: return
        undoDismissJob?.cancel()
        lastRemovedSnapshot = null
        uiSession.value = uiSession.value.copy(undoNotice = null)
        viewModelScope.launch {
            repository.restoreRemovedTrack(snapshot)
            showToast("Restored \"${snapshot.track.title}\"")
        }
    }

    fun dismissUndoNotice() {
        undoDismissJob?.cancel()
        lastRemovedSnapshot = null
        uiSession.value = uiSession.value.copy(undoNotice = null)
    }

    private fun showUndoNotice(track: Track) {
        undoDismissJob?.cancel()
        uiSession.value = uiSession.value.copy(
            undoNotice = UndoRemovalNotice(
                track = track,
                message = "Removed \"${track.title}\""
            )
        )
        undoDismissJob = viewModelScope.launch {
            delay(4_000L)
            uiSession.value = uiSession.value.copy(undoNotice = null)
            lastRemovedSnapshot = null
        }
    }

    fun removeAllDemoTracks() {
        viewModelScope.launch {
            val activeId = playerEngine.state.value.currentMediaId
            val activeWasDemo = tracksFlow.value.firstOrNull { it.id == activeId }?.isDemo == true
            val remainingNonDemo = tracksFlow.value.filterNot { it.isDemo }

            repository.removeAllDemoTracks()
            DemoTracks.tracks.forEach { demo ->
                playerEngine.removeTrackById(demo.id)
            }

            if (remainingNonDemo.isEmpty()) {
                playerEngine.stopAndDismiss()
                uiSession.value = uiSession.value.copy(
                    isMiniPlayerDismissed = true,
                    isNowPlayingExpanded = false
                )
            } else if (activeWasDemo) {
                playerEngine.setQueueAndPlay(remainingNonDemo, startIndex = 0, autoPlay = false)
            }
            showToast("Removed all default demo tracks")
        }
    }

    fun restoreAllDemoTracks() {
        viewModelScope.launch {
            repository.restoreAllDemoTracks()
            showToast("Default demo tracks restored")
        }
    }

    // --- Auto-Scan Local Storage (MediaStore.Audio) & Offline .LRC Import ---
    fun scanDeviceMediaStore() {
        if (uiSession.value.isScanningLibrary) return
        viewModelScope.launch {
            uiSession.value = uiSession.value.copy(isScanningLibrary = true)
            val count = repository.scanDeviceMediaStore()
            uiSession.value = uiSession.value.copy(isScanningLibrary = false)
            if (count > 0) {
                showToast("Scanned $count local audio tracks")
            } else {
                showToast("No new audio files found on device")
            }
        }
    }

    fun importLrcForCurrentTrack(uri: Uri) {
        val active = uiState.value.currentTrack ?: return
        viewModelScope.launch {
            val lines = repository.importLrcLyrics(active.id, uri)
            if (lines > 0) {
                showToast("Loaded $lines synced .LRC lyric lines")
            } else {
                showToast("Could not parse timestamps from .LRC file")
            }
        }
    }

    // --- Queue & Library ---
    fun playNextInQueue(track: Track) {
        playerEngine.playNextInQueue(track)
        showToast("Playing \"${track.title}\" next")
    }

    fun addToEndOfQueue(track: Track) {
        playerEngine.addToEndOfQueue(track)
        showToast("Added \"${track.title}\" to Queue")
    }

    fun removeFromQueue(queueIndex: Int) {
        playerEngine.removeFromQueue(queueIndex)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        playerEngine.moveQueueItem(fromIndex, toIndex)
    }

    fun importAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val imported = repository.importLocalAudio(uris)
            if (imported.isNotEmpty()) {
                val msg = if (imported.size == 1) {
                    "Imported \"${imported.first().title}\""
                } else {
                    "Imported ${imported.size} audio tracks"
                }
                showToast(msg)
                val combined = (tracksFlow.value + imported).distinctBy { it.id }
                playTrack(imported.first(), combined)
            }
        }
    }

    fun deleteLocalTrack(track: Track) {
        removeTrackFromLibrary(track)
    }

    // --- Built-in Browser Controls & Native Media3 Handoff ---
    fun getWebView(): BackgroundWebView = browserManager.getOrCreateWebView()

    fun navigateBrowser(input: String) = browserManager.navigateToInput(input)

    fun openBrowserBookmark(url: String) = browserManager.openBookmark(url)

    fun browserGoBack() = browserManager.goBack()

    fun browserGoForward() = browserManager.goForward()

    fun browserReloadOrStop() = browserManager.reloadOrStop()

    fun browserToggleHome() = browserManager.toggleHome()

    fun browserToggleDesktopMode() {
        browserManager.toggleDesktopMode()
        val label = if (browserManager.state.value.isDesktopMode) "Desktop Site On" else "Mobile Site On"
        showToast(label)
    }

    fun dismissDetectedWebMedia() = browserManager.dismissDetectedMedia()

    fun pauseWebMedia() = browserManager.pauseWebMedia()

    fun toggleWebMediaPlayback() = browserManager.toggleWebMediaPlayback()

    fun stopWebMedia() = browserManager.stopWebMediaAndKeepPage()

    fun playDetectedWebMediaInNativePlayer(media: DetectedWebMedia) {
        browserManager.pauseWebMedia()
        browserManager.dismissDetectedMedia()

        val streamPalettes = listOf(
            TrackPalette(Color(0xFF3E1642), Color(0xFF8C2464), Color(0xFFE05780)),
            TrackPalette(Color(0xFF0E304A), Color(0xFF1A698A), Color(0xFF42C2D4)),
            TrackPalette(Color(0xFF4A2018), Color(0xFFA84C2C), Color(0xFFE69F45))
        )
        val palette = streamPalettes[abs(media.url.hashCode()) % streamPalettes.size]
        val streamTrack = Track(
            id = "web_${abs(media.url.hashCode())}",
            title = media.title,
            artist = media.artist,
            album = "Web Stream",
            durationMs = 0L,
            audioUri = media.url,
            palette = palette,
            genre = "Web Stream",
            audioFormatLabel = media.formatLabel,
            folderName = "Web Streams"
        )

        webStreamTracksFlow.value = (listOf(streamTrack) + webStreamTracksFlow.value.filter { it.id != streamTrack.id }).take(10)
        val queueList = listOf(streamTrack) + tracksFlow.value
        playerEngine.setFadeGain(1.0f)
        playerEngine.setQueueAndPlay(queueList, startIndex = 0, autoPlay = true)
        uiSession.value = uiSession.value.copy(
            isNowPlayingExpanded = true,
            isMiniPlayerDismissed = false
        )
        showToast("Playing stream in Native Player")
    }

    fun dismissError() {
        playerEngine.clearError()
    }

    private fun recordRecentlyPlayed(trackId: String) {
        val current = uiSession.value.recentlyPlayedIds
        if (current.firstOrNull() == trackId) return
        val updated = (listOf(trackId) + current.filter { it != trackId }).take(20)
        uiSession.value = uiSession.value.copy(recentlyPlayedIds = updated)
    }

    private fun showToast(message: String) {
        uiSession.value = uiSession.value.copy(statusToast = message)
        viewModelScope.launch {
            delay(2200L)
            if (uiSession.value.statusToast == message) {
                uiSession.value = uiSession.value.copy(statusToast = null)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        sleepTimerJob?.cancel()
        undoDismissJob?.cancel()
        browserManager.destroy()
        playerEngine.release()
    }

    private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    companion object {
        const val MAX_PINNED_TRACKS = 6
        private const val SLEEP_FADE_MS = 5_000L
    }
}
