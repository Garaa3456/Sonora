package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import androidx.palette.graphics.Palette
import com.example.MainActivity
import com.example.R
import com.example.audio.PlaybackService
import java.io.File
import java.io.FileOutputStream

/**
 * Native responsive Apple Music–inspired Liquid Glass Home Screen widget for Sonora.
 *
 * - Uses an authentic vertical card layout for square and tall sizes (2x2, 3x2, 3x3, 4x3, 4x4),
 *   a horizontal side-by-side layout strictly for wide short sizes (4x1, 4x2), and a focused
 *   artwork-plus-control layout for compact strips (2x1/3x1) and 1x1 tiles.
 * - Renders a full-bleed 100% edge-to-edge blurred album-art gradient backdrop clipped to one
 *   unified 24dp rounded container with a single 1px translucent specular highlight border.
 * - Syncs audio-reactive visuals (bright green dot, active mini waveform, subtle red glow on
 *   Pause when PLAYING; muted red dot, resting waveform, calm frosted Play button when PAUSED).
 * - Wires Play/Pause, Previous, and Next PendingIntents directly to [PlaybackService], and opens
 *   [MainActivity] directly to Now Playing when tapping the album art, title, or card.
 */
class SonoraWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val state = readState(context)
        for (appWidgetId in appWidgetIds) {
            runCatching {
                val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                val views = buildResponsiveRemoteViews(context, state, options)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        runCatching {
            val state = readState(context)
            val views = buildResponsiveRemoteViews(context, state, newOptions)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        updateAllWidgets(context)
    }

    companion object {
        private const val PREFS_NAME = "sonora_widget_prefs"
        private const val KEY_HAS_STATE = "has_state"
        private const val KEY_HAS_TRACK = "has_track"
        private const val KEY_TITLE = "title"
        private const val KEY_ARTIST = "artist"
        private const val KEY_IS_PLAYING = "is_playing"
        private const val KEY_ARTWORK_FILE_PATH = "artwork_file_path"
        private const val KEY_ARTWORK_RES_ID = "artwork_res_id"
        private const val KEY_USE_CACHED_ART = "use_cached_art"

        private const val CACHED_ART_FILE_NAME = "sonora_widget_artwork.jpg"

        private const val WIDGET_ART_PX = 144
        private const val WIDGET_ART_RADIUS_PX = 24f
        private const val BACKDROP_PX = 112

        private const val REQUEST_OPEN_NOW_PLAYING = 4100
        private const val REQUEST_PREV = 4101
        private const val REQUEST_PLAY_PAUSE = 4102
        private const val REQUEST_NEXT = 4103

        private enum class WidgetLayoutTier(
            val layoutRes: Int,
            val hasTitle: Boolean,
            val hasArtist: Boolean,
            val hasPrevNext: Boolean,
            val hasStatusDot: Boolean,
            val hasWaveform: Boolean,
            val isTinyOverlay: Boolean
        ) {
            MINIMAL_COMPACT(
                layoutRes = R.layout.widget_sonora_minimal,
                hasTitle = true,
                hasArtist = false,
                hasPrevNext = false,
                hasStatusDot = false,
                hasWaveform = false,
                isTinyOverlay = false
            ),
            WIDE_4X2(
                layoutRes = R.layout.widget_sonora_player,
                hasTitle = true,
                hasArtist = true,
                hasPrevNext = true,
                hasStatusDot = true,
                hasWaveform = true,
                isTinyOverlay = false
            ),
            TALL_CARD(
                layoutRes = R.layout.widget_sonora_tall_card,
                hasTitle = true,
                hasArtist = true,
                hasPrevNext = true,
                hasStatusDot = true,
                hasWaveform = true,
                isTinyOverlay = false
            )
        }

        private data class ArtworkPaletteColors(
            val primary: Int,
            val secondary: Int,
            val highlight: Int
        )

        data class WidgetSnapshot(
            val hasTrack: Boolean,
            val title: String,
            val artist: String,
            val isPlaying: Boolean,
            val artworkFilePath: String?,
            val artworkResId: Int,
            val useCachedArt: Boolean
        )

        /**
         * Saves the latest playback snapshot and immediately pushes an update to every
         * placed Sonora Home Screen widget.
         */
        fun saveStateAndRefresh(
            context: Context,
            title: String?,
            artist: String?,
            isPlaying: Boolean,
            hasTrack: Boolean = !title.isNullOrBlank(),
            artworkBytes: ByteArray? = null,
            artworkFilePath: String? = null,
            artworkResId: Int? = null
        ) {
            val appCtx = context.applicationContext
            var wroteCachedArt = false

            if (artworkBytes != null && artworkBytes.isNotEmpty()) {
                wroteCachedArt = writeCachedArtworkBytes(appCtx, artworkBytes)
            } else if (!hasTrack) {
                runCatching { File(appCtx.cacheDir, CACHED_ART_FILE_NAME).delete() }
            }

            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val prevUseCached = prefs.getBoolean(KEY_USE_CACHED_ART, false)
            val effectiveUseCached = when {
                !hasTrack -> false
                wroteCachedArt -> true
                !artworkFilePath.isNullOrBlank() || (artworkResId != null && artworkResId != 0) -> false
                else -> prevUseCached && File(appCtx.cacheDir, CACHED_ART_FILE_NAME).exists()
            }

            prefs.edit()
                .putBoolean(KEY_HAS_STATE, true)
                .putBoolean(KEY_HAS_TRACK, hasTrack)
                .putString(KEY_TITLE, title?.takeIf { it.isNotBlank() } ?: appCtx.getString(R.string.widget_empty_title))
                .putString(KEY_ARTIST, artist?.takeIf { it.isNotBlank() } ?: appCtx.getString(R.string.widget_empty_artist))
                .putBoolean(KEY_IS_PLAYING, isPlaying)
                .putString(KEY_ARTWORK_FILE_PATH, artworkFilePath)
                .putInt(KEY_ARTWORK_RES_ID, artworkResId ?: 0)
                .putBoolean(KEY_USE_CACHED_ART, effectiveUseCached)
                .apply()

            updateAllWidgets(appCtx)
        }

        fun updateAllWidgets(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx) ?: return
            val component = ComponentName(appCtx, SonoraWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val state = readState(appCtx)
            for (id in ids) {
                runCatching {
                    val options = manager.getAppWidgetOptions(id)
                    val views = buildResponsiveRemoteViews(appCtx, state, options)
                    manager.updateAppWidget(id, views)
                }
            }
        }

        private fun readState(context: Context): WidgetSnapshot {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!prefs.getBoolean(KEY_HAS_STATE, false)) {
                return WidgetSnapshot(
                    hasTrack = true,
                    title = context.getString(R.string.widget_default_title),
                    artist = context.getString(R.string.widget_default_artist),
                    isPlaying = false,
                    artworkFilePath = null,
                    artworkResId = R.drawable.img_album_midnight_1798283957316,
                    useCachedArt = false
                )
            }
            return WidgetSnapshot(
                hasTrack = prefs.getBoolean(KEY_HAS_TRACK, true),
                title = prefs.getString(KEY_TITLE, null) ?: context.getString(R.string.widget_empty_title),
                artist = prefs.getString(KEY_ARTIST, null) ?: context.getString(R.string.widget_empty_artist),
                isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false),
                artworkFilePath = prefs.getString(KEY_ARTWORK_FILE_PATH, null),
                artworkResId = prefs.getInt(KEY_ARTWORK_RES_ID, 0),
                useCachedArt = prefs.getBoolean(KEY_USE_CACHED_ART, false)
            )
        }

        private fun buildResponsiveRemoteViews(
            context: Context,
            state: WidgetSnapshot,
            options: Bundle?
        ): RemoteViews {
            val sourceArt = decodeSourceArtwork(context, state)
            val palette = extractPaletteColors(sourceArt)
            val roundedArt = sourceArt?.let { createRoundedSquareBitmap(it, WIDGET_ART_PX, WIDGET_ART_RADIUS_PX) }
            val sharedBackdrop = createFullBleedGlassBackdropBitmap(
                sizePx = BACKDROP_PX,
                palette = palette,
                isPlaying = state.isPlaying
            )

            val openNowPlayingPi = buildOpenNowPlayingPendingIntent(context)
            val prevPi = buildPlaybackServicePendingIntent(context, PlaybackService.ACTION_WIDGET_PREVIOUS, REQUEST_PREV)
            val playPausePi = buildPlaybackServicePendingIntent(context, PlaybackService.ACTION_WIDGET_PLAY_PAUSE, REQUEST_PLAY_PAUSE)
            val nextPi = buildPlaybackServicePendingIntent(context, PlaybackService.ACTION_WIDGET_NEXT, REQUEST_NEXT)

            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val minimalViews = buildTierRemoteViews(
                    context, WidgetLayoutTier.MINIMAL_COMPACT, state, roundedArt, sharedBackdrop,
                    openNowPlayingPi, prevPi, playPausePi, nextPi
                )
                val wide4x2Views = buildTierRemoteViews(
                    context, WidgetLayoutTier.WIDE_4X2, state, roundedArt, sharedBackdrop,
                    openNowPlayingPi, prevPi, playPausePi, nextPi
                )
                val tallCardViews = buildTierRemoteViews(
                    context, WidgetLayoutTier.TALL_CARD, state, roundedArt, sharedBackdrop,
                    openNowPlayingPi, prevPi, playPausePi, nextPi
                )

                // Strictly enforce minimal fallback whenever width < 220dp OR height < 100dp,
                // and full Apple Music Liquid Glass layouts strictly for >= 220dp x >= 100dp.
                val viewMapping = mapOf(
                    SizeF(40f, 40f) to minimalViews,
                    SizeF(120f, 50f) to minimalViews,
                    SizeF(220f, 50f) to minimalViews,
                    SizeF(120f, 100f) to minimalViews,
                    SizeF(220f, 100f) to wide4x2Views,
                    SizeF(220f, 165f) to tallCardViews
                )
                RemoteViews(viewMapping)
            } else {
                val tier = resolveTierForOptions(options)
                buildTierRemoteViews(
                    context, tier, state, roundedArt, sharedBackdrop,
                    openNowPlayingPi, prevPi, playPausePi, nextPi
                )
            }

            if (sourceArt != null && sourceArt !== roundedArt) {
                sourceArt.recycle()
            }
            return result
        }

        private fun resolveTierForOptions(options: Bundle?): WidgetLayoutTier {
            if (options == null) return WidgetLayoutTier.WIDE_4X2
            val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
            val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            return when {
                minW < 220 || minH < 100 -> WidgetLayoutTier.MINIMAL_COMPACT
                minH >= 165 -> WidgetLayoutTier.TALL_CARD
                else -> WidgetLayoutTier.WIDE_4X2
            }
        }

        private fun buildTierRemoteViews(
            context: Context,
            tier: WidgetLayoutTier,
            state: WidgetSnapshot,
            roundedArt: Bitmap?,
            backdrop: Bitmap,
            openNowPlayingPi: PendingIntent,
            prevPi: PendingIntent,
            playPausePi: PendingIntent,
            nextPi: PendingIntent
        ): RemoteViews {
            val views = RemoteViews(context.packageName, tier.layoutRes)

            // 100% full-bleed album-art reactive blurred Liquid Glass backdrop (clipped to unified 24dp outline)
            views.setImageViewBitmap(R.id.widget_bg_backdrop, backdrop)

            // Rounded album artwork
            if (roundedArt != null) {
                views.setImageViewBitmap(R.id.widget_album_art, roundedArt)
            } else {
                views.setImageViewResource(R.id.widget_album_art, R.drawable.img_album_midnight_1798283957316)
            }

            // Song Title & Artist
            if (tier.hasTitle) {
                views.setTextViewText(R.id.widget_song_title, state.title)
            }
            if (tier.hasArtist) {
                views.setTextViewText(R.id.widget_song_artist, state.artist)
            }

            // Audio-reactive status dot (bright green PLAYING / muted red PAUSED)
            if (tier.hasStatusDot) {
                views.setImageViewResource(
                    R.id.widget_status_dot,
                    if (state.isPlaying) R.drawable.bg_widget_dot_playing else R.drawable.bg_widget_dot_paused
                )
            }

            // Audio-reactive subtle glass mini equalizer / waveform indicator
            if (tier.hasWaveform) {
                views.setImageViewResource(
                    R.id.widget_waveform,
                    if (state.isPlaying) R.drawable.ic_widget_waveform_active else R.drawable.ic_widget_waveform_idle
                )
            }

            // Play/Pause icon + subtle glowing red ring when PLAYING vs soft frosted glass when PAUSED
            views.setImageViewResource(
                R.id.widget_btn_play_pause,
                if (state.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play
            )
            val playBgRes = if (tier.isTinyOverlay) {
                if (state.isPlaying) R.drawable.bg_widget_play_overlay_tiny_playing else R.drawable.bg_widget_play_overlay_tiny_paused
            } else {
                if (state.isPlaying) R.drawable.bg_widget_play_button_playing else R.drawable.bg_widget_play_button_paused
            }
            views.setInt(R.id.widget_btn_play_pause, "setBackgroundResource", playBgRes)
            views.setContentDescription(
                R.id.widget_btn_play_pause,
                context.getString(if (state.isPlaying) R.string.player_pause else R.string.player_play)
            )

            // Tapping root, album art, or title opens Sonora directly to Now Playing
            views.setOnClickPendingIntent(R.id.widget_root, openNowPlayingPi)
            views.setOnClickPendingIntent(R.id.widget_album_art, openNowPlayingPi)
            if (tier.hasTitle) {
                views.setOnClickPendingIntent(R.id.widget_text_container, openNowPlayingPi)
            }

            // Transport controls wired directly to PlaybackService
            views.setOnClickPendingIntent(R.id.widget_btn_play_pause, playPausePi)
            if (tier.hasPrevNext) {
                views.setOnClickPendingIntent(R.id.widget_btn_prev, prevPi)
                views.setOnClickPendingIntent(R.id.widget_btn_next, nextPi)
            }

            return views
        }

        private fun buildOpenNowPlayingPendingIntent(context: Context): PendingIntent {
            val openNowPlayingIntent = Intent(context, MainActivity::class.java).apply {
                action = PlaybackService.ACTION_OPEN_NOW_PLAYING
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(PlaybackService.EXTRA_OPEN_NOW_PLAYING, true)
            }
            return PendingIntent.getActivity(
                context,
                REQUEST_OPEN_NOW_PLAYING,
                openNowPlayingIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun buildPlaybackServicePendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, PlaybackService::class.java).apply {
                this.action = action
                putExtra(PlaybackService.EXTRA_FROM_WIDGET, true)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                PendingIntent.getForegroundService(context, requestCode, intent, flags)
            } else {
                PendingIntent.getService(context, requestCode, intent, flags)
            }
        }

        private fun writeCachedArtworkBytes(context: Context, bytes: ByteArray): Boolean {
            return runCatching {
                val target = File(context.cacheDir, CACHED_ART_FILE_NAME)
                val tmp = File(context.cacheDir, "$CACHED_ART_FILE_NAME.tmp")
                FileOutputStream(tmp).use { out ->
                    out.write(bytes)
                    out.flush()
                }
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
                true
            }.getOrDefault(false)
        }

        private fun decodeSourceArtwork(context: Context, state: WidgetSnapshot): Bitmap? {
            return runCatching {
                when {
                    state.useCachedArt -> {
                        val cached = File(context.cacheDir, CACHED_ART_FILE_NAME)
                        if (cached.exists()) decodeSampledFile(cached.absolutePath) else null
                    }
                    !state.artworkFilePath.isNullOrBlank() && File(state.artworkFilePath).exists() -> {
                        decodeSampledFile(state.artworkFilePath)
                    }
                    state.artworkResId != 0 -> {
                        decodeSampledResource(context, state.artworkResId)
                    }
                    state.hasTrack -> {
                        val cached = File(context.cacheDir, CACHED_ART_FILE_NAME)
                        if (cached.exists()) {
                            decodeSampledFile(cached.absolutePath)
                        } else {
                            decodeSampledResource(context, R.drawable.img_album_midnight_1798283957316)
                        }
                    }
                    else -> createSonoraBrandTile(context)
                }
            }.getOrNull() ?: createSonoraBrandTile(context)
        }

        private fun extractPaletteColors(bitmap: Bitmap?): ArtworkPaletteColors {
            val defaultPrimary = Color.parseColor("#9C36FF")
            val defaultSecondary = Color.parseColor("#2B62FF")
            val defaultHighlight = Color.parseColor("#FA2D48")
            if (bitmap == null) {
                return ArtworkPaletteColors(defaultPrimary, defaultSecondary, defaultHighlight)
            }
            return runCatching {
                val palette = Palette.from(bitmap).maximumColorCount(12).generate()
                val primary = palette.getVibrantColor(
                    palette.getDominantColor(
                        palette.getLightVibrantColor(defaultPrimary)
                    )
                )
                val secondary = palette.getDarkVibrantColor(
                    palette.getMutedColor(
                        palette.getDarkMutedColor(defaultSecondary)
                    )
                )
                val highlight = palette.getLightVibrantColor(
                    palette.getVibrantColor(defaultHighlight)
                )
                ArtworkPaletteColors(
                    primary = boostSaturationForGlass(primary),
                    secondary = boostSaturationForGlass(secondary),
                    highlight = boostSaturationForGlass(highlight)
                )
            }.getOrDefault(ArtworkPaletteColors(defaultPrimary, defaultSecondary, defaultHighlight))
        }

        private fun boostSaturationForGlass(color: Int): Int {
            val hsv = FloatArray(3)
            Color.colorToHSV(color, hsv)
            hsv[1] = (hsv[1] * 1.24f).coerceIn(0.36f, 0.90f)
            hsv[2] = hsv[2].coerceIn(0.45f, 0.92f)
            return Color.HSVToColor(hsv)
        }

        /**
         * Renders a 100% edge-to-edge blurred ambient album-art gradient bitmap (no baked-in
         * corners or borders) so the unified 24dp root outline clips it seamlessly at any size.
         */
        private fun createFullBleedGlassBackdropBitmap(
            sizePx: Int,
            palette: ArtworkPaletteColors,
            isPlaying: Boolean
        ): Bitmap {
            val s = sizePx.coerceAtLeast(48)
            val sf = s.toFloat()
            val out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val rect = RectF(0f, 0f, sf, sf)

            // 1. Rich dark obsidian translucent Liquid Glass foundation
            val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    sf,
                    sf,
                    intArrayOf(
                        Color.argb(if (isPlaying) 226 else 238, 22, 18, 34),
                        Color.argb(if (isPlaying) 232 else 242, 13, 13, 22),
                        Color.argb(if (isPlaying) 238 else 246, 9, 10, 16)
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, basePaint)

            // 2. Primary blurred album-art glow bloom (top-left behind artwork)
            val primaryGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    sf * 0.22f,
                    sf * 0.22f,
                    sf * 0.92f,
                    intArrayOf(
                        withAlpha(palette.primary, if (isPlaying) 150 else 92),
                        withAlpha(palette.primary, if (isPlaying) 58 else 30),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, primaryGlowPaint)

            // 3. Secondary blurred album-art bloom (bottom-right behind playback controls)
            val secondaryGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    sf * 0.84f,
                    sf * 0.84f,
                    sf * 0.86f,
                    intArrayOf(
                        withAlpha(palette.secondary, if (isPlaying) 130 else 72),
                        withAlpha(palette.secondary, if (isPlaying) 42 else 20),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.56f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, secondaryGlowPaint)

            // 4. Subtle audio-reactive highlight mist across upper center
            val shimmerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    sf * 0.62f,
                    sf * 0.14f,
                    sf * 0.68f,
                    intArrayOf(
                        withAlpha(palette.highlight, if (isPlaying) 70 else 28),
                        Color.TRANSPARENT
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, shimmerPaint)

            // 5. Delicate top-left curved glass sheen
            val glazePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    sf * 0.65f,
                    sf * 0.65f,
                    intArrayOf(
                        Color.argb(if (isPlaying) 30 else 20, 255, 255, 255),
                        Color.argb(6, 255, 255, 255),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.40f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(rect, glazePaint)

            return out
        }

        private fun withAlpha(color: Int, alpha: Int): Int {
            return Color.argb(
                alpha.coerceIn(0, 255),
                Color.red(color),
                Color.green(color),
                Color.blue(color)
            )
        }

        private fun decodeSampledFile(path: String): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight)
            }
            return BitmapFactory.decodeFile(path, opts)
        }

        private fun decodeSampledResource(context: Context, resId: Int): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight)
            }
            return BitmapFactory.decodeResource(context.resources, resId, opts)
        }

        private fun computeInSampleSize(width: Int, height: Int): Int {
            var sample = 1
            while ((width / (sample * 2)) >= WIDGET_ART_PX && (height / (sample * 2)) >= WIDGET_ART_PX) {
                sample *= 2
            }
            return sample.coerceAtLeast(1)
        }

        private fun createSonoraBrandTile(context: Context): Bitmap? {
            return runCatching {
                val out = Bitmap.createBitmap(WIDGET_ART_PX, WIDGET_ART_PX, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f,
                        0f,
                        0f,
                        WIDGET_ART_PX.toFloat(),
                        intArrayOf(
                            Color.parseColor("#2C2C30"),
                            Color.parseColor("#141416")
                        ),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, WIDGET_ART_PX.toFloat(), WIDGET_ART_PX.toFloat(), bgPaint)

                val fg = androidx.core.content.ContextCompat.getDrawable(context, R.drawable.ic_sonora_logo_glyph)
                if (fg != null) {
                    val pad = (WIDGET_ART_PX * 0.14f).toInt()
                    fg.setBounds(pad, pad, WIDGET_ART_PX - pad, WIDGET_ART_PX - pad)
                    fg.draw(canvas)
                }
                out
            }.getOrNull()
        }

        private fun createRoundedSquareBitmap(src: Bitmap, sizePx: Int, radiusPx: Float): Bitmap {
            val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)

            val scale = maxOf(
                sizePx.toFloat() / src.width.coerceAtLeast(1),
                sizePx.toFloat() / src.height.coerceAtLeast(1)
            )
            val dx = (sizePx - src.width * scale) * 0.5f
            val dy = (sizePx - src.height * scale) * 0.5f
            val matrix = Matrix().apply {
                setScale(scale, scale)
                postTranslate(dx, dy)
            }

            val bitmapShader = BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(matrix)
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                shader = bitmapShader
            }

            val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
            canvas.drawRoundRect(rect, radiusPx, radiusPx, paint)

            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
                shader = LinearGradient(
                    0f,
                    0f,
                    sizePx.toFloat(),
                    sizePx.toFloat(),
                    intArrayOf(
                        Color.argb(72, 255, 255, 255),
                        Color.argb(18, 255, 255, 255),
                        Color.argb(38, 255, 255, 255)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            val inset = 0.75f
            canvas.drawRoundRect(
                RectF(inset, inset, sizePx - inset, sizePx - inset),
                radiusPx,
                radiusPx,
                strokePaint
            )

            return out
        }
    }
}
