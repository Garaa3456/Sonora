package com.example.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.ui.graphics.toArgb
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.example.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Converts Sonora Track models into Media3 MediaItems with rich MediaMetadata
 * (title, artist, album, and JPEG album artwork bytes) so the system media notification
 * and lock screen card render full cover art and controls.
 */
object ArtworkMetadataHelper {

    private const val ARTWORK_SIZE_PX = 384
    private val artworkCache = ConcurrentHashMap<String, ByteArray>()

    fun invalidateCache(trackId: String) {
        artworkCache.remove(trackId)
    }

    suspend fun buildMediaItem(context: Context, track: Track): MediaItem = withContext(Dispatchers.IO) {
        val playableUri = DemoAudioGenerator.resolvePlayableUri(context, track.audioUri)
        val artworkBytes = getOrCreateArtworkBytes(context, track)

        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .setDisplayTitle(track.title)
            .setSubtitle(track.artist)
            .setArtworkData(artworkBytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
            .setIsPlayable(true)
            .build()

        MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(playableUri)
            .setMediaMetadata(metadata)
            .build()
    }

    suspend fun buildMediaItems(context: Context, tracks: List<Track>): List<MediaItem> =
        withContext(Dispatchers.IO) {
            tracks.map { buildMediaItem(context, it) }
        }

    private fun getOrCreateArtworkBytes(context: Context, track: Track): ByteArray {
        artworkCache[track.id]?.let { return it }

        val bitmap = decodeArtworkBitmap(context, track) ?: createGradientFallbackBitmap(track)
        val scaled = if (bitmap.width != ARTWORK_SIZE_PX || bitmap.height != ARTWORK_SIZE_PX) {
            Bitmap.createScaledBitmap(bitmap, ARTWORK_SIZE_PX, ARTWORK_SIZE_PX, true).also {
                if (it !== bitmap) bitmap.recycle()
            }
        } else {
            bitmap
        }

        val bytes = ByteArrayOutputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
            out.toByteArray()
        }
        scaled.recycle()
        artworkCache[track.id] = bytes
        return bytes
    }

    private fun decodeArtworkBitmap(context: Context, track: Track): Bitmap? {
        return runCatching {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            when {
                track.artworkResId != null -> {
                    BitmapFactory.decodeResource(context.resources, track.artworkResId, options)
                    options.inSampleSize = calculateInSampleSize(options.outWidth, options.outHeight)
                    options.inJustDecodeBounds = false
                    BitmapFactory.decodeResource(context.resources, track.artworkResId, options)
                }
                !track.artworkFilePath.isNullOrBlank() -> {
                    BitmapFactory.decodeFile(track.artworkFilePath, options)
                    options.inSampleSize = calculateInSampleSize(options.outWidth, options.outHeight)
                    options.inJustDecodeBounds = false
                    BitmapFactory.decodeFile(track.artworkFilePath, options)
                }
                else -> null
            }
        }.getOrNull()
    }

    private fun calculateInSampleSize(width: Int, height: Int): Int {
        var inSampleSize = 1
        if (height > ARTWORK_SIZE_PX || width > ARTWORK_SIZE_PX) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= ARTWORK_SIZE_PX &&
                (halfWidth / inSampleSize) >= ARTWORK_SIZE_PX
            ) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun createGradientFallbackBitmap(track: Track): Bitmap {
        val bitmap = Bitmap.createBitmap(ARTWORK_SIZE_PX, ARTWORK_SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                ARTWORK_SIZE_PX.toFloat(),
                ARTWORK_SIZE_PX.toFloat(),
                intArrayOf(
                    track.palette.primary.toArgb(),
                    track.palette.secondary.toArgb(),
                    track.palette.accent.toArgb()
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, ARTWORK_SIZE_PX.toFloat(), ARTWORK_SIZE_PX.toFloat(), paint)
        return bitmap
    }
}
