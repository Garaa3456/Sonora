package com.example.audio

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.model.RepeatMode
import com.example.model.Track
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class ControllerPlaybackState(
    val isConnected: Boolean = false,
    val hasExistingSessionItems: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val currentMediaId: String? = null,
    val currentMediaItemIndex: Int = 0,
    val queueMediaIds: List<String> = emptyList(),
    val upNextOrder: List<Pair<Int, String>> = emptyList(),
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val volume: Float = 0.72f,
    val playbackSpeed: Float = 1.0f,
    val errorMessage: String? = null
)

/**
 * Connects the Compose UI / ViewModel to [PlaybackService] via Media3 [MediaController]
 * and [SessionToken], without holding an ExoPlayer instance inside the Activity or ViewModel.
 */
class SonoraPlayerEngine(
    private val context: Context
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val sessionToken = SessionToken(
        appContext,
        ComponentName(appContext, PlaybackService::class.java)
    )
    private val controllerFuture: ListenableFuture<MediaController> =
        MediaController.Builder(appContext, sessionToken).buildAsync()

    private var controller: MediaController? = null
    private val pendingCommands = mutableListOf<(MediaController) -> Unit>()

    private val _state = MutableStateFlow(
        ControllerPlaybackState(volume = readSystemMusicVolume())
    )
    val state: StateFlow<ControllerPlaybackState> = _state.asStateFlow()

    private var positionJob: Job? = null
    private var buildQueueJob: Job? = null
    private var fadeJob: Job? = null
    private var isAudioFadeEnabled: Boolean = true

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncFromController()
            if (isPlaying) startPositionUpdates() else stopPositionUpdates()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromController()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncFromController()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            syncFromController()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncFromController()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncFromController()
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.value = _state.value.copy(
                isPlaying = false,
                isBuffering = false,
                errorMessage = error.localizedMessage ?: "Unable to play this audio file."
            )
        }
    }

    init {
        controllerFuture.addListener(
            {
                runCatching { controllerFuture.get() }.onSuccess { mediaController ->
                    controller = mediaController
                    mediaController.addListener(playerListener)
                    syncFromController(markConnected = true)
                    if (mediaController.isPlaying) {
                        startPositionUpdates()
                    }
                    val queued = pendingCommands.toList()
                    pendingCommands.clear()
                    queued.forEach { command -> command(mediaController) }
                }.onFailure { err ->
                    _state.value = _state.value.copy(
                        errorMessage = err.localizedMessage ?: "Unable to connect to playback service."
                    )
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    private fun withController(action: (MediaController) -> Unit) {
        val active = controller
        if (active != null) {
            action(active)
        } else {
            pendingCommands.add(action)
        }
    }

    fun setQueueAndPlay(
        tracks: List<Track>,
        startIndex: Int,
        autoPlay: Boolean = true,
        shuffleEnabled: Boolean? = null,
        startPositionMs: Long = 0L
    ) {
        if (tracks.isEmpty()) return
        buildQueueJob?.cancel()
        val safeStart = startIndex.coerceIn(0, tracks.lastIndex)
        val safePos = startPositionMs.coerceAtLeast(0L)
        _state.value = _state.value.copy(
            isBuffering = true,
            errorMessage = null
        )
        buildQueueJob = scope.launch {
            val mediaItems = ArtworkMetadataHelper.buildMediaItems(appContext, tracks)
            withController { ctrl ->
                if (shuffleEnabled != null) {
                    ctrl.shuffleModeEnabled = shuffleEnabled
                }
                ctrl.setMediaItems(mediaItems, safeStart, safePos)
                ctrl.prepare()
                ctrl.playWhenReady = autoPlay
                syncFromController()
            }
        }
    }

    fun initializeQueueIfEmpty(
        tracks: List<Track>,
        startIndex: Int = 0,
        startPositionMs: Long = 0L
    ) {
        if (tracks.isEmpty()) return
        withController { ctrl ->
            if (ctrl.mediaItemCount == 0) {
                setQueueAndPlay(
                    tracks = tracks,
                    startIndex = startIndex,
                    autoPlay = false,
                    startPositionMs = startPositionMs
                )
            } else {
                syncFromController()
            }
        }
    }

    fun setAudioFadeEnabled(enabled: Boolean) {
        isAudioFadeEnabled = enabled
        if (!enabled) {
            fadeJob?.cancel()
            fadeJob = null
            setFadeGain(1.0f)
        }
    }

    fun togglePlayPause() {
        withController { ctrl ->
            if (ctrl.playbackState == Player.STATE_ENDED) {
                ctrl.seekTo(0L)
                if (isAudioFadeEnabled) {
                    resumeWithFadeIn(ctrl)
                } else {
                    setFadeGain(1.0f)
                    ctrl.play()
                }
            } else if (ctrl.isPlaying) {
                if (isAudioFadeEnabled) {
                    pauseWithFadeOut(ctrl)
                } else {
                    fadeJob?.cancel()
                    fadeJob = null
                    ctrl.pause()
                    setFadeGain(1.0f)
                }
            } else {
                if (ctrl.playbackState == Player.STATE_IDLE && ctrl.mediaItemCount > 0) {
                    ctrl.prepare()
                }
                if (isAudioFadeEnabled) {
                    resumeWithFadeIn(ctrl)
                } else {
                    setFadeGain(1.0f)
                    ctrl.play()
                }
            }
        }
    }

    fun pause(smoothFade: Boolean = isAudioFadeEnabled) {
        withController { ctrl ->
            if (ctrl.isPlaying || ctrl.playWhenReady) {
                if (smoothFade) {
                    pauseWithFadeOut(ctrl)
                } else {
                    fadeJob?.cancel()
                    fadeJob = null
                    ctrl.pause()
                    setFadeGain(1.0f)
                }
            }
        }
    }

    /**
     * Smoothly ramps audio gain from 0 -> 1 over 350ms when resuming playback so headphones never click.
     */
    private fun resumeWithFadeIn(ctrl: MediaController) {
        fadeJob?.cancel()
        setFadeGain(0.02f)
        ctrl.play()
        fadeJob = scope.launch {
            val steps = 22
            val stepDelayMs = FADE_IN_DURATION_MS / steps
            for (step in 1..steps) {
                val t = step.toFloat() / steps.toFloat()
                // Smooth cubic ease-out curve for natural auditory loudness ramp
                val eased = 1f - (1f - t) * (1f - t) * (1f - t)
                setFadeGain(eased.coerceIn(0.02f, 1.0f))
                delay(stepDelayMs)
            }
            setFadeGain(1.0f)
            fadeJob = null
        }
    }

    /**
     * Smoothly fades audio gain from 1 -> 0 over 250ms before pausing so pausing feels silky on headphones.
     */
    private fun pauseWithFadeOut(ctrl: MediaController) {
        fadeJob?.cancel()
        fadeJob = scope.launch {
            val steps = 16
            val stepDelayMs = FADE_OUT_DURATION_MS / steps
            for (step in 1..steps) {
                val t = step.toFloat() / steps.toFloat()
                val eased = (1f - t) * (1f - t)
                setFadeGain(eased.coerceIn(0f, 1f))
                delay(stepDelayMs)
            }
            setFadeGain(0f)
            ctrl.pause()
            delay(24L)
            setFadeGain(1.0f)
            fadeJob = null
        }
    }

    /**
     * Stops playback, resets position to 0:00, and clears active playback state on MediaSession.
     */
    fun stopAndDismiss() {
        fadeJob?.cancel()
        fadeJob = null
        stopPositionUpdates()
        withController { ctrl ->
            ctrl.pause()
            setFadeGain(1.0f)
            ctrl.seekTo(0L)
            ctrl.stop()
            syncFromController()
        }
        _state.value = _state.value.copy(
            isPlaying = false,
            isBuffering = false,
            positionMs = 0L
        )
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 2.0f)
        _state.value = _state.value.copy(playbackSpeed = clamped)
        withController { ctrl ->
            ctrl.setPlaybackSpeed(clamped)
        }
    }

    fun seekTo(positionMs: Long) {
        withController { ctrl ->
            val maxDur = ctrl.duration.takeIf { it != C.TIME_UNSET && it > 0L }
                ?: _state.value.durationMs.coerceAtLeast(1L)
            val clamped = positionMs.coerceIn(0L, maxDur)
            ctrl.seekTo(clamped)
            _state.value = _state.value.copy(positionMs = clamped)
        }
    }

    fun skipNext() {
        fadeJob?.cancel()
        fadeJob = null
        setFadeGain(1.0f)
        withController { ctrl ->
            if (ctrl.mediaItemCount == 0) return@withController
            if (ctrl.hasNextMediaItem()) {
                ctrl.seekToNextMediaItem()
            } else {
                ctrl.seekTo(0, 0L)
            }
            ctrl.play()
            syncFromController()
        }
    }

    fun skipPrevious() {
        fadeJob?.cancel()
        fadeJob = null
        setFadeGain(1.0f)
        withController { ctrl ->
            if (ctrl.mediaItemCount == 0) return@withController
            if (ctrl.currentPosition > 3_000L) {
                ctrl.seekTo(0L)
            } else if (ctrl.hasPreviousMediaItem()) {
                ctrl.seekToPreviousMediaItem()
            } else {
                ctrl.seekTo(ctrl.mediaItemCount - 1, 0L)
            }
            ctrl.play()
            syncFromController()
        }
    }

    fun jumpToQueueIndex(index: Int) {
        withController { ctrl ->
            if (index !in 0 until ctrl.mediaItemCount) return@withController
            ctrl.seekTo(index, 0L)
            ctrl.prepare()
            ctrl.play()
            syncFromController()
        }
    }

    fun playNextInQueue(track: Track) {
        scope.launch {
            val item = ArtworkMetadataHelper.buildMediaItem(appContext, track)
            withController { ctrl ->
                val insertIndex = (ctrl.currentMediaItemIndex + 1).coerceIn(0, ctrl.mediaItemCount)
                ctrl.addMediaItem(insertIndex, item)
                syncFromController()
            }
        }
    }

    fun addToEndOfQueue(track: Track) {
        scope.launch {
            val item = ArtworkMetadataHelper.buildMediaItem(appContext, track)
            withController { ctrl ->
                ctrl.addMediaItem(item)
                syncFromController()
            }
        }
    }

    fun removeFromQueue(index: Int) {
        withController { ctrl ->
            if (index !in 0 until ctrl.mediaItemCount || index == ctrl.currentMediaItemIndex) return@withController
            ctrl.removeMediaItem(index)
            syncFromController()
        }
    }

    fun removeTrackById(trackId: String) {
        withController { ctrl ->
            for (i in ctrl.mediaItemCount - 1 downTo 0) {
                if (ctrl.getMediaItemAt(i).mediaId == trackId) {
                    ctrl.removeMediaItem(i)
                }
            }
            syncFromController()
        }
    }

    fun updateTrackMetadata(track: Track) {
        ArtworkMetadataHelper.invalidateCache(track.id)
        scope.launch {
            val updatedItem = ArtworkMetadataHelper.buildMediaItem(appContext, track)
            withController { ctrl ->
                for (i in 0 until ctrl.mediaItemCount) {
                    if (ctrl.getMediaItemAt(i).mediaId == track.id) {
                        ctrl.replaceMediaItem(i, updatedItem)
                    }
                }
                syncFromController()
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        withController { ctrl ->
            if (fromIndex !in 0 until ctrl.mediaItemCount || toIndex !in 0 until ctrl.mediaItemCount) {
                return@withController
            }
            if (fromIndex == ctrl.currentMediaItemIndex || toIndex == ctrl.currentMediaItemIndex) {
                return@withController
            }
            ctrl.moveMediaItem(fromIndex, toIndex)
            syncFromController()
        }
    }

    fun toggleShuffle(): Boolean {
        val next = !_state.value.isShuffleEnabled
        withController { ctrl ->
            ctrl.shuffleModeEnabled = next
            syncFromController()
        }
        return next
    }

    fun cycleRepeatMode(): RepeatMode {
        val next = when (_state.value.repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        val media3Mode = when (next) {
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
        }
        withController { ctrl ->
            ctrl.repeatMode = media3Mode
            syncFromController()
        }
        return next
    }

    fun setAutoMix(enabled: Boolean, durationSeconds: Int = 3) {
        val durationMs = (durationSeconds.coerceIn(0, 5) * 1_000L)
        withController { ctrl ->
            val args = android.os.Bundle().apply {
                putBoolean(PlaybackService.ARG_ENABLED, enabled)
                putLong(PlaybackService.ARG_DURATION_MS, durationMs)
            }
            ctrl.sendCustomCommand(
                androidx.media3.session.SessionCommand(PlaybackService.CMD_SET_AUTOMIX, android.os.Bundle.EMPTY),
                args
            )
        }
    }

    fun setAutoMixEnabled(enabled: Boolean) {
        setAutoMix(enabled = enabled, durationSeconds = 3)
    }

    fun applyEqualizer(enabled: Boolean, bandsDb: List<Float>) {
        withController { ctrl ->
            val args = android.os.Bundle().apply {
                putBoolean(PlaybackService.ARG_ENABLED, enabled)
                putFloatArray(PlaybackService.ARG_EQ_BANDS, bandsDb.toFloatArray())
            }
            ctrl.sendCustomCommand(
                androidx.media3.session.SessionCommand(PlaybackService.CMD_SET_EQ, android.os.Bundle.EMPTY),
                args
            )
        }
    }

    fun setBassBoost(strengthFraction: Float) {
        withController { ctrl ->
            val args = android.os.Bundle().apply {
                putFloat(PlaybackService.ARG_STRENGTH, strengthFraction.coerceIn(0f, 1f))
            }
            ctrl.sendCustomCommand(
                androidx.media3.session.SessionCommand(PlaybackService.CMD_SET_BASS_BOOST, android.os.Bundle.EMPTY),
                args
            )
        }
    }

    fun setFadeGain(gain: Float) {
        withController { ctrl ->
            val args = android.os.Bundle().apply {
                putFloat(PlaybackService.ARG_GAIN, gain.coerceIn(0f, 1f))
            }
            ctrl.sendCustomCommand(
                androidx.media3.session.SessionCommand(PlaybackService.CMD_SET_FADE_GAIN, android.os.Bundle.EMPTY),
                args
            )
        }
    }

    fun setVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        runCatching {
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (maxVol > 0) {
                val targetIndex = (clamped * maxVol).roundToInt().coerceIn(0, maxVol)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
            }
        }
        _state.value = _state.value.copy(volume = clamped)
    }

    fun refreshSystemVolume() {
        _state.value = _state.value.copy(volume = readSystemMusicVolume())
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    private fun readSystemMusicVolume(): Float {
        return runCatching {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (max > 0) (current.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0.72f
        }.getOrDefault(0.72f)
    }

    private fun startPositionUpdates() {
        positionJob?.cancel()
        positionJob = scope.launch {
            while (isActive) {
                syncPositionOnly()
                delay(60L)
            }
        }
    }

    private fun stopPositionUpdates() {
        positionJob?.cancel()
        positionJob = null
    }

    private fun syncPositionOnly() {
        val ctrl = controller ?: return
        val pos = ctrl.currentPosition.coerceAtLeast(0L)
        val dur = ctrl.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: _state.value.durationMs
        _state.value = _state.value.copy(
            positionMs = pos.coerceAtMost(dur.coerceAtLeast(pos)),
            durationMs = dur
        )
    }

    private fun syncFromController(markConnected: Boolean = false) {
        val ctrl = controller ?: return
        val count = ctrl.mediaItemCount
        val ids = (0 until count).map { idx -> ctrl.getMediaItemAt(idx).mediaId }
        val currentIdx = ctrl.currentMediaItemIndex.coerceIn(0, (count - 1).coerceAtLeast(0))
        val currentId = ctrl.currentMediaItem?.mediaId ?: ids.getOrNull(currentIdx)
        val duration = ctrl.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        val position = ctrl.currentPosition.coerceAtLeast(0L)
        val shuffleEnabled = ctrl.shuffleModeEnabled
        val repeatMode = when (ctrl.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            else -> RepeatMode.OFF
        }
        val upNext = computeUpNextOrder(ctrl, ids, currentIdx, shuffleEnabled)

        _state.value = _state.value.copy(
            isConnected = if (markConnected) true else _state.value.isConnected,
            hasExistingSessionItems = count > 0,
            isPlaying = ctrl.isPlaying,
            isBuffering = ctrl.playbackState == Player.STATE_BUFFERING,
            positionMs = position,
            durationMs = duration,
            currentMediaId = currentId,
            currentMediaItemIndex = currentIdx,
            queueMediaIds = ids,
            upNextOrder = upNext,
            isShuffleEnabled = shuffleEnabled,
            repeatMode = repeatMode,
            volume = readSystemMusicVolume()
        )
    }

    private fun computeUpNextOrder(
        ctrl: MediaController,
        ids: List<String>,
        currentIdx: Int,
        shuffleEnabled: Boolean
    ): List<Pair<Int, String>> {
        val timeline = ctrl.currentTimeline
        if (timeline.isEmpty || ids.isEmpty()) return emptyList()
        val result = mutableListOf<Pair<Int, String>>()
        val visited = HashSet<Int>().apply { add(currentIdx) }
        var cursor = timeline.getNextWindowIndex(currentIdx, Player.REPEAT_MODE_OFF, shuffleEnabled)
        while (cursor != C.INDEX_UNSET && cursor in ids.indices && visited.add(cursor)) {
            result.add(cursor to ids[cursor])
            cursor = timeline.getNextWindowIndex(cursor, Player.REPEAT_MODE_OFF, shuffleEnabled)
        }
        return result
    }

    /**
     * Releases the MediaController connection cleanly without stopping [PlaybackService],
     * allowing audio to continue playing seamlessly in the background.
     */
    fun release() {
        fadeJob?.cancel()
        fadeJob = null
        stopPositionUpdates()
        buildQueueJob?.cancel()
        controller?.removeListener(playerListener)
        controller = null
        MediaController.releaseFuture(controllerFuture)
        scope.cancel()
    }

    companion object {
        private const val FADE_IN_DURATION_MS = 350L
        private const val FADE_OUT_DURATION_MS = 250L
    }
}
