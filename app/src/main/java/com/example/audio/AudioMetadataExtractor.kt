package com.example.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.palette.graphics.Palette
import com.example.data.LocalTrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs

/**
 * Extracts real metadata, embedded album artwork, and dominant color palettes from
 * user-selected local audio files (.mp3, .m4a, .wav) picked via SAF OpenDocument.
 */
object AudioMetadataExtractor {

    private val fallbackPalettes = listOf(
        Triple(Color(0xFF4A1942), Color(0xFF893168), Color(0xFFD96B8A)),
        Triple(Color(0xFF162447), Color(0xFF1F4068), Color(0xFF568EA6)),
        Triple(Color(0xFF3E1F2B), Color(0xFF8A3B3B), Color(0xFFE08E6D)),
        Triple(Color(0xFF0F3D3E), Color(0xFF1A6B6B), Color(0xFF56B8B8)),
        Triple(Color(0xFF2D1B4E), Color(0xFF5C3D99), Color(0xFF9F7AEA))
    )

    suspend fun extractLocalTrack(context: Context, uri: Uri): LocalTrackEntity = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(context, uri) ?: "Imported Audio"
        val cleanName = displayName.substringBeforeLast('.').ifBlank { displayName }
        val extension = displayName.substringAfterLast('.', "").uppercase()
        val formatLabel = when (extension) {
            "WAV" -> "WAV Lossless"
            "M4A", "AAC" -> "M4A Audio"
            "FLAC" -> "FLAC Lossless"
            "MP3" -> "MP3 Audio"
            else -> "Local Audio"
        }

        val trackId = "local_${UUID.nameUUIDFromBytes(uri.toString().toByteArray())}"
        var title = cleanName
        var artist = "Local Library"
        var album = "Imported Files"
        var durationMs = 180_000L
        var artworkFilePath: String? = null
        val fallback = fallbackPalettes[abs(trackId.hashCode()) % fallbackPalettes.size]
        var primaryColor = fallback.first.toArgb()
        var secondaryColor = fallback.second.toArgb()
        var accentColor = fallback.third.toArgb()

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }?.let { title = it.trim() }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }?.let { artist = it.trim() }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() }?.let { album = it.trim() }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.takeIf { it > 0L }?.let { durationMs = it }

            val artBytes = retriever.embeddedPicture
            if (artBytes != null && artBytes.isNotEmpty()) {
                val bitmap = BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size)
                if (bitmap != null) {
                    val artDir = File(context.filesDir, "imported_artworks").apply { mkdirs() }
                    val artFile = File(artDir, "$trackId.jpg")
                    FileOutputStream(artFile).use { fos ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                    }
                    artworkFilePath = artFile.absolutePath

                    val palette = Palette.from(bitmap).generate()
                    primaryColor = palette.getDarkVibrantColor(
                        palette.getDarkMutedColor(primaryColor)
                    )
                    secondaryColor = palette.getVibrantColor(
                        palette.getDominantColor(secondaryColor)
                    )
                    accentColor = palette.getLightVibrantColor(
                        palette.getMutedColor(accentColor)
                    )
                    bitmap.recycle()
                }
            }
        } catch (_: Exception) {
            // Gracefully keep filename-derived defaults if metadata tags are unavailable
        } finally {
            runCatching { retriever.release() }
        }

        LocalTrackEntity(
            id = trackId,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            audioUri = uri.toString(),
            artworkFilePath = artworkFilePath,
            primaryColorArgb = primaryColor,
            secondaryColorArgb = secondaryColor,
            accentColorArgb = accentColor,
            audioFormatLabel = formatLabel
        )
    }

    data class ExtractedArtworkResult(
        val filePath: String,
        val primaryColorArgb: Int,
        val secondaryColorArgb: Int,
        val accentColorArgb: Int
    )

    /**
     * Decodes a user-selected cover image URI (from Android Photo Picker), persists a scaled JPEG
     * inside app storage, and extracts dominant colors via Palette for dynamic Liquid Glass tinting.
     */
    suspend fun saveCustomArtworkAndPalette(
        context: Context,
        trackId: String,
        imageUri: Uri
    ): ExtractedArtworkResult? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = context.contentResolver.openInputStream(imageUri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext null

            val maxDim = 900
            val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * ratio).toInt().coerceAtLeast(1),
                    (bitmap.height * ratio).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== bitmap) bitmap.recycle() }
            } else {
                bitmap
            }

            val artDir = File(context.filesDir, "custom_artworks").apply { mkdirs() }
            val artFile = File(artDir, "${trackId}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(artFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }

            val fallback = fallbackPalettes[abs(trackId.hashCode()) % fallbackPalettes.size]
            val palette = Palette.from(scaled).generate()
            val primaryColor = palette.getDarkVibrantColor(
                palette.getDarkMutedColor(fallback.first.toArgb())
            )
            val secondaryColor = palette.getVibrantColor(
                palette.getDominantColor(fallback.second.toArgb())
            )
            val accentColor = palette.getLightVibrantColor(
                palette.getMutedColor(fallback.third.toArgb())
            )
            scaled.recycle()

            ExtractedArtworkResult(
                filePath = artFile.absolutePath,
                primaryColorArgb = primaryColor,
                secondaryColorArgb = secondaryColor,
                accentColorArgb = accentColor
            )
        }.getOrNull()
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }
}
