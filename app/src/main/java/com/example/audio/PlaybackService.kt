package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.MainActivity
import com.example.R
import com.example.data.MusicRepository
import com.example.data.SonoraDatabase
import com.example.widget.SonoraWidgetProvider
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Foreground Media3 [MediaSessionService] that owns the [ExoPlayer] instance and [MediaSession].
 *
 * Features:
 * - Continues audio playback when minimized, screen is locked, or swiped from Recent Apps.
 * - Publishes rich Lock Screen & notification media controls with VISIBILITY_PUBLIC,
 *   full album artwork, title, artist, interactive seek bar, and Previous / Play-Pause / Next.
 * - Real 3-second AutoMix crossfade via overlapping secondary fade-out player.
 * - Real 5-band hardware/DSP [Equalizer] attached to the ExoPlayer audio session.
 * - Smooth fade-gain support for the Sleep Timer 5-second gradual fade-out.
 * - Handles audio focus, ACTION_AUDIO_BECOMING_NOISY, and ACTION_MEDIA_BUTTON events.
 */
class PlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaSession: MediaSession? = null
    private var primaryExoPlayer: ExoPlayer? = null
    private var sessionPlayerRef: Player? = null
    private var crossfadeOutPlayer: ExoPlayer? = null
    private var audioEqualizer: Equalizer? = null
    private var audioBassBoost: BassBoost? = null

    private var autoMixEnabled: Boolean = false
    private var crossfadeDurationMs: Long = DEFAULT_CROSSFADE_DURATION_MS
    private var isCrossfading: Boolean = false
    private var fadeGainMultiplier: Float = 1.0f
    private var autoMixMonitorJob: Job? = null
    private var crossfadeRampJob: Job? = null
    private var widgetBootstrapJob: Job? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        createPublicPlaybackNotificationChannel()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        primaryExoPlayer = exoPlayer

        // Monitor playback for 3-second AutoMix crossfade overlap & automatic Home Screen widget updates
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying && autoMixEnabled) {
                    startAutoMixMonitor()
                } else if (!isPlaying) {
                    stopAutoMixMonitor()
                }
                publishWidgetSnapshot()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                publishWidgetSnapshot()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                publishWidgetSnapshot()
            }

            override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
                publishWidgetSnapshot()
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                publishWidgetSnapshot()
            }
        })

        // Wrap ExoPlayer so Lock Screen & headset Previous/Next wrap around the queue smoothly
        // and stay visible even on the first or last song.
        val sessionPlayer = object : ForwardingPlayer(exoPlayer) {
            override fun getAvailableCommands(): Player.Commands {
                return super.getAvailableCommands().buildUpon()
                    .addAll(
                        Player.COMMAND_PLAY_PAUSE,
                        Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                        Player.COMMAND_SEEK_TO_PREVIOUS,
                        Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                        Player.COMMAND_SEEK_TO_NEXT,
                        Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM
                    )
                    .build()
            }

            override fun isCommandAvailable(command: Int): Boolean {
                return when (command) {
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                    Player.COMMAND_SEEK_TO_NEXT,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> mediaItemCount > 1
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun hasPreviousMediaItem(): Boolean = mediaItemCount > 1

            override fun hasNextMediaItem(): Boolean = mediaItemCount > 1

            override fun seekToNext() {
                if (mediaItemCount == 0) return
                cancelActiveCrossfade()
                if (super.hasNextMediaItem()) {
                    super.seekToNext()
                } else {
                    seekTo(0, 0L)
                    play()
                }
            }

            override fun seekToNextMediaItem() {
                seekToNext()
            }

            override fun seekToPrevious() {
                if (mediaItemCount == 0) return
                cancelActiveCrossfade()
                if (currentPosition > 3_000L) {
                    seekTo(0L)
                } else if (super.hasPreviousMediaItem()) {
                    super.seekToPreviousMediaItem()
                } else {
                    seekTo(mediaItemCount - 1, 0L)
                }
                play()
            }

            override fun seekToPreviousMediaItem() {
                seekToPrevious()
            }
        }

        val openNowPlayingIntent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_OPEN_NOW_PLAYING
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_NOW_PLAYING, true)
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            SESSION_ACTIVITY_REQUEST_CODE,
            openNowPlayingIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        sessionPlayerRef = sessionPlayer

        mediaSession = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(object : MediaSession.Callback {
                override fun onConnect(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo
                ): MediaSession.ConnectionResult {
                    val baseCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
                        .buildUpon()
                        .add(SessionCommand(CMD_SET_AUTOMIX, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_EQ, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_BASS_BOOST, Bundle.EMPTY))
                        .add(SessionCommand(CMD_SET_FADE_GAIN, Bundle.EMPTY))
                        .build()
                    return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                        .setAvailableSessionCommands(baseCommands)
                        .build()
                }

                override fun onCustomCommand(
                    session: MediaSession,
                    controller: MediaSession.ControllerInfo,
                    customCommand: SessionCommand,
                    args: Bundle
                ): ListenableFuture<SessionResult> {
                    when (customCommand.customAction) {
                        CMD_SET_AUTOMIX -> {
                            autoMixEnabled = args.getBoolean(ARG_ENABLED, false)
                            if (args.containsKey(ARG_DURATION_MS)) {
                                crossfadeDurationMs = args.getLong(ARG_DURATION_MS, DEFAULT_CROSSFADE_DURATION_MS)
                                    .coerceIn(0L, 5_000L)
                            }
                            if (autoMixEnabled && crossfadeDurationMs >= 500L && primaryExoPlayer?.isPlaying == true) {
                                startAutoMixMonitor()
                            } else if (!autoMixEnabled || crossfadeDurationMs < 500L) {
                                stopAutoMixMonitor()
                                cancelActiveCrossfade()
                            }
                        }
                        CMD_SET_EQ -> {
                            val enabled = args.getBoolean(ARG_ENABLED, true)
                            val bands = args.getFloatArray(ARG_EQ_BANDS) ?: floatArrayOf(0f, 0f, 0f, 0f, 0f)
                            applyHardwareEqualizer(enabled, bands)
                        }
                        CMD_SET_BASS_BOOST -> {
                            val strength = args.getFloat(ARG_STRENGTH, 0f).coerceIn(0f, 1f)
                            applyHardwareBassBoost(strength)
                        }
                        CMD_SET_FADE_GAIN -> {
                            fadeGainMultiplier = args.getFloat(ARG_GAIN, 1.0f).coerceIn(0f, 1f)
                            if (!isCrossfading) {
                                primaryExoPlayer?.volume = fadeGainMultiplier
                            }
                        }
                    }
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }

                override fun onMediaButtonEvent(
                    session: MediaSession,
                    controllerInfo: MediaSession.ControllerInfo,
                    intent: Intent
                ): Boolean {
                    return super.onMediaButtonEvent(session, controllerInfo, intent)
                }
            })
            .build()

        val defaultProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(NOTIFICATION_CHANNEL_ID)
            .setChannelName(R.string.playback_channel_name)
            .setNotificationId(NOTIFICATION_ID)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_notification_music)
            }

        val publicLockScreenProvider = object : MediaNotification.Provider {
            override fun createNotification(
                mediaSession: MediaSession,
                customLayout: ImmutableList<CommandButton>,
                actionFactory: MediaNotification.ActionFactory,
                onNotificationChangedCallback: MediaNotification.Provider.Callback
            ): MediaNotification {
                val wrappedCallback = MediaNotification.Provider.Callback { updatedNotification ->
                    updatedNotification.notification.visibility = NotificationCompat.VISIBILITY_PUBLIC
                    onNotificationChangedCallback.onNotificationChanged(updatedNotification)
                }
                val mediaNotification = defaultProvider.createNotification(
                    mediaSession,
                    customLayout,
                    actionFactory,
                    wrappedCallback
                )
                mediaNotification.notification.visibility = NotificationCompat.VISIBILITY_PUBLIC
                return mediaNotification
            }

            override fun handleCustomCommand(
                session: MediaSession,
                action: String,
                extras: Bundle
            ): Boolean {
                return defaultProvider.handleCustomCommand(session, action, extras)
            }
        }

        setMediaNotificationProvider(publicLockScreenProvider)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_WIDGET_PLAY_PAUSE ||
            action == ACTION_WIDGET_PREVIOUS ||
            action == ACTION_WIDGET_NEXT
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                intent.getBooleanExtra(EXTRA_FROM_WIDGET, false)
            ) {
                promoteForWidgetControl()
            }
            handleWidgetTransportAction(action)
            return START_STICKY
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun promoteForWidgetControl() {
        val exo = primaryExoPlayer
        if (exo != null && exo.isPlaying) return
        runCatching {
            val openIntent = Intent(this, MainActivity::class.java).apply {
                action = ACTION_OPEN_NOW_PLAYING
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_NOW_PLAYING, true)
            }
            val openPi = PendingIntent.getActivity(
                this,
                SESSION_ACTIVITY_REQUEST_CODE,
                openIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val meta = exo?.currentMediaItem?.mediaMetadata
            val title = meta?.title?.toString()?.takeIf { it.isNotBlank() } ?: getString(R.string.app_name)
            val artist = meta?.artist?.toString()?.takeIf { it.isNotBlank() } ?: getString(R.string.widget_empty_artist)
            val notification = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_music)
                .setContentTitle(title)
                .setContentText(artist)
                .setContentIntent(openPi)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setSilent(true)
                .build()
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        }
    }

    private fun handleWidgetTransportAction(action: String) {
        val player = sessionPlayerRef ?: primaryExoPlayer ?: return
        if (player.mediaItemCount > 0) {
            when (action) {
                ACTION_WIDGET_PLAY_PAUSE -> {
                    if (player.isPlaying) {
                        player.pause()
                        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
                    } else {
                        if (player.playbackState == Player.STATE_ENDED) {
                            player.seekTo(0L)
                        } else if (player.playbackState == Player.STATE_IDLE) {
                            player.prepare()
                        }
                        player.play()
                    }
                }
                ACTION_WIDGET_PREVIOUS -> {
                    player.seekToPrevious()
                }
                ACTION_WIDGET_NEXT -> {
                    player.seekToNext()
                }
            }
            publishWidgetSnapshot()
            return
        }

        // Cold-start playback directly from the Home Screen Widget when queue is not yet loaded
        widgetBootstrapJob?.cancel()
        widgetBootstrapJob = serviceScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val appCtx = applicationContext
                    DemoAudioGenerator.prewarmAll(appCtx)
                    val db = SonoraDatabase.getInstance(appCtx)
                    val repo = MusicRepository(appCtx, db.musicDao())
                    val tracks = repo.allTracks.first()
                    if (tracks.isEmpty()) return@runCatching null
                    val bookmark = if (repo.readAutoResumeEnabled()) {
                        repo.readLastPlaybackBookmark()
                    } else {
                        null
                    }
                    val startIndex = bookmark?.let { bm ->
                        tracks.indexOfFirst { it.id == bm.trackId }.takeIf { it >= 0 }
                    } ?: 0
                    val startPos = if (bookmark != null && tracks.getOrNull(startIndex)?.id == bookmark.trackId) {
                        bookmark.positionMs
                    } else {
                        0L
                    }
                    val items = ArtworkMetadataHelper.buildMediaItems(appCtx, tracks)
                    Triple(items, startIndex, startPos)
                }.getOrNull()
            }

            if (loaded == null) {
                ServiceCompat.stopForeground(this@PlaybackService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                SonoraWidgetProvider.saveStateAndRefresh(
                    context = applicationContext,
                    title = null,
                    artist = null,
                    isPlaying = false,
                    hasTrack = false
                )
                return@launch
            }

            val (items, startIndex, startPos) = loaded
            val exo = primaryExoPlayer ?: return@launch
            val targetIdx = when (action) {
                ACTION_WIDGET_NEXT -> (startIndex + 1) % items.size
                ACTION_WIDGET_PREVIOUS -> if (startIndex > 0) startIndex - 1 else items.lastIndex
                else -> startIndex
            }
            val targetPos = if (action == ACTION_WIDGET_PLAY_PAUSE) startPos else 0L
            exo.setMediaItems(items, targetIdx, targetPos)
            exo.prepare()
            exo.play()
            publishWidgetSnapshot()
        }
    }

    private fun publishWidgetSnapshot() {
        val exo = primaryExoPlayer ?: return
        val item = exo.currentMediaItem
        if (item == null) {
            serviceScope.launch(Dispatchers.IO) {
                SonoraWidgetProvider.saveStateAndRefresh(
                    context = applicationContext,
                    title = null,
                    artist = null,
                    isPlaying = false,
                    hasTrack = false
                )
            }
            return
        }
        val meta = item.mediaMetadata
        val title = meta.title?.toString() ?: meta.displayTitle?.toString()
        val artist = meta.artist?.toString() ?: meta.subtitle?.toString()
        val artBytes = meta.artworkData
        val isPlayingNow = exo.isPlaying || (exo.playWhenReady && exo.playbackState == Player.STATE_BUFFERING)

        serviceScope.launch(Dispatchers.IO) {
            SonoraWidgetProvider.saveStateAndRefresh(
                context = applicationContext,
                title = title,
                artist = artist,
                isPlaying = isPlayingNow,
                hasTrack = true,
                artworkBytes = artBytes
            )
        }
    }

    private fun startAutoMixMonitor() {
        if (autoMixMonitorJob?.isActive == true) return
        autoMixMonitorJob = serviceScope.launch {
            while (isActive && autoMixEnabled) {
                val player = primaryExoPlayer ?: break
                val fadeMs = crossfadeDurationMs
                if (fadeMs >= 500L && player.isPlaying && !isCrossfading && player.repeatMode != Player.REPEAT_MODE_ONE) {
                    val dur = player.duration
                    val pos = player.currentPosition
                    val hasNext = player.hasNextMediaItem() ||
                        (player.repeatMode == Player.REPEAT_MODE_ALL && player.mediaItemCount > 1)
                    if (dur != C.TIME_UNSET && dur > fadeMs * 2 && hasNext) {
                        val remaining = dur - pos
                        if (remaining in 300L..fadeMs) {
                            triggerCrossfade(player, pos, fadeMs)
                        }
                    }
                }
                delay(200L)
            }
        }
    }

    private fun stopAutoMixMonitor() {
        autoMixMonitorJob?.cancel()
        autoMixMonitorJob = null
    }

    private fun triggerCrossfade(player: ExoPlayer, outgoingPositionMs: Long, fadeDurationMs: Long) {
        val outgoingItem = player.currentMediaItem ?: return
        isCrossfading = true

        val outPlayer = crossfadeOutPlayer ?: ExoPlayer.Builder(this).build().also {
            crossfadeOutPlayer = it
        }
        outPlayer.setMediaItem(outgoingItem)
        outPlayer.seekTo(outgoingPositionMs)
        outPlayer.volume = fadeGainMultiplier
        outPlayer.prepare()
        outPlayer.play()

        // Advance primary player immediately to the next track and ramp in from 0 -> fadeGainMultiplier
        player.volume = 0f
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
        } else {
            player.seekTo(0, 0L)
        }
        player.play()

        crossfadeRampJob?.cancel()
        crossfadeRampJob = serviceScope.launch {
            val steps = (fadeDurationMs / 100L).toInt().coerceIn(8, 50)
            val stepDelay = (fadeDurationMs / steps).coerceAtLeast(30L)
            for (step in 1..steps) {
                if (!isActive || !player.isPlaying) break
                val progress = step.toFloat() / steps.toFloat()
                outPlayer.volume = ((1f - progress) * fadeGainMultiplier).coerceIn(0f, 1f)
                player.volume = (progress * fadeGainMultiplier).coerceIn(0f, 1f)
                delay(stepDelay)
            }
            outPlayer.stop()
            outPlayer.clearMediaItems()
            player.volume = fadeGainMultiplier
            isCrossfading = false
        }
    }

    private fun cancelActiveCrossfade() {
        crossfadeRampJob?.cancel()
        crossfadeRampJob = null
        crossfadeOutPlayer?.stop()
        crossfadeOutPlayer?.clearMediaItems()
        primaryExoPlayer?.volume = fadeGainMultiplier
        isCrossfading = false
    }

    @OptIn(UnstableApi::class)
    private fun applyHardwareEqualizer(enabled: Boolean, bandsDb: FloatArray) {
        val sessionId = primaryExoPlayer?.audioSessionId ?: return
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return

        runCatching {
            val eq = audioEqualizer ?: Equalizer(0, sessionId).also {
                audioEqualizer = it
            }
            eq.enabled = enabled
            if (enabled) {
                val hwBands = eq.numberOfBands.toInt().coerceAtLeast(1)
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                for (i in 0 until hwBands) {
                    val srcIdx = ((i.toFloat() / hwBands) * bandsDb.size)
                        .toInt()
                        .coerceIn(0, bandsDb.lastIndex)
                    // Convert -12..+12 dB to millibels clamped to hardware range
                    val targetMb = (bandsDb[srcIdx] * 100f).roundToInt().coerceIn(minMb, maxMb)
                    eq.setBandLevel(i.toShort(), targetMb.toShort())
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun applyHardwareBassBoost(strengthFraction: Float) {
        val sessionId = primaryExoPlayer?.audioSessionId ?: return
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return

        runCatching {
            val bb = audioBassBoost ?: BassBoost(0, sessionId).also {
                audioBassBoost = it
            }
            val enabled = strengthFraction > 0.02f
            bb.enabled = enabled
            if (enabled && bb.strengthSupported) {
                val targetStrength = (strengthFraction * 1000f).roundToInt().coerceIn(0, 1000).toShort()
                bb.setStrength(targetStrength)
            }
        }
    }

    private fun createPublicPlaybackNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(R.string.playback_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Lock screen and notification playback controls"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        val isActivelyPlaying = player != null &&
            player.playWhenReady &&
            player.mediaItemCount > 0 &&
            player.playbackState != Player.STATE_ENDED

        if (!isActivelyPlaying) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        widgetBootstrapJob?.cancel()
        widgetBootstrapJob = null
        stopAutoMixMonitor()
        cancelActiveCrossfade()
        runCatching { audioEqualizer?.release() }
        audioEqualizer = null
        runCatching { audioBassBoost?.release() }
        audioBassBoost = null
        crossfadeOutPlayer?.release()
        crossfadeOutPlayer = null
        mediaSession?.run {
            val wrapped = player
            if (wrapped is ForwardingPlayer) {
                wrapped.wrappedPlayer.release()
            } else {
                wrapped.release()
            }
            release()
            mediaSession = null
        }
        sessionPlayerRef = null
        primaryExoPlayer = null
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 1001
        const val NOTIFICATION_CHANNEL_ID = "sonora_media_playback_channel"
        const val ACTION_OPEN_NOW_PLAYING = "com.example.sonora.ACTION_OPEN_NOW_PLAYING"
        const val EXTRA_OPEN_NOW_PLAYING = "com.example.sonora.OPEN_NOW_PLAYING"
        const val ACTION_WIDGET_PLAY_PAUSE = "com.example.sonora.ACTION_WIDGET_PLAY_PAUSE"
        const val ACTION_WIDGET_PREVIOUS = "com.example.sonora.ACTION_WIDGET_PREVIOUS"
        const val ACTION_WIDGET_NEXT = "com.example.sonora.ACTION_WIDGET_NEXT"
        const val EXTRA_FROM_WIDGET = "com.example.sonora.FROM_WIDGET"
        private const val SESSION_ACTIVITY_REQUEST_CODE = 1001
        private const val DEFAULT_CROSSFADE_DURATION_MS = 3_000L

        const val CMD_SET_AUTOMIX = "com.example.sonora.CMD_SET_AUTOMIX"
        const val CMD_SET_EQ = "com.example.sonora.CMD_SET_EQ"
        const val CMD_SET_BASS_BOOST = "com.example.sonora.CMD_SET_BASS_BOOST"
        const val CMD_SET_FADE_GAIN = "com.example.sonora.CMD_SET_FADE_GAIN"
        const val ARG_ENABLED = "arg_enabled"
        const val ARG_DURATION_MS = "arg_duration_ms"
        const val ARG_EQ_BANDS = "arg_eq_bands"
        const val ARG_STRENGTH = "arg_strength"
        const val ARG_GAIN = "arg_gain"
    }
}
