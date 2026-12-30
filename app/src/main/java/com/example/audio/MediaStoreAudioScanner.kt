package com.example.audio

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.data.LocalTrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.math.abs

/**
 * Scans device audio via Android [MediaStore.Audio] for local music files
 * (.mp3, .m4a, .wav, .flac, .ogg) along with Album, Artist, and Folder metadata.
 */
object MediaStoreAudioScanner {

    private val supportedExtensions = setOf("mp3", "m4a", "wav", "flac", "ogg", "aac")

    private val palettes = listOf(
        Triple(Color(0xFF4A1942), Color(0xFF893168), Color(0xFFD96B8A)),
        Triple(Color(0xFF162447), Color(0xFF1F4068), Color(0xFF568EA6)),
        Triple(Color(0xFF3E1F2B), Color(0xFF8A3B3B), Color(0xFFE08E6D)),
        Triple(Color(0xFF0F3D3E), Color(0xFF1A6B6B), Color(0xFF56B8B8)),
        Triple(Color(0xFF2D1B4E), Color(0xFF5C3D99), Color(0xFF9F7AEA)),
        Triple(Color(0xFF3D2C14), Color(0xFF8F6524), Color(0xFFE6B566))
    )

    suspend fun scanDeviceAudio(context: Context): List<LocalTrackEntity> = withContext(Dispatchers.IO) {
        val results = mutableListOf<LocalTrackEntity>()

        val collectionUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
                add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Audio.Media.DATA)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} >= 10000"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
                collectionUri,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
                val displayNameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1
                val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
                } else -1
                @Suppress("DEPRECATION")
                val dataCol = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                } else -1

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idCol)
                    val displayName = if (displayNameCol >= 0) cursor.getString(displayNameCol).orEmpty() else ""
                    val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
                    if (ext.isNotEmpty() && ext !in supportedExtensions) continue

                    val durationMs = if (durationCol >= 0) cursor.getLong(durationCol) else 0L
                    if (durationMs < 2_000L) continue

                    val contentUri: Uri = ContentUris.withAppendedId(collectionUri, mediaId)
                    val rawTitle = if (titleCol >= 0) cursor.getString(titleCol).orEmpty().trim() else ""
                    val cleanTitle = rawTitle.ifBlank {
                        displayName.substringBeforeLast('.').ifBlank { "Track $mediaId" }
                    }
                    val rawArtist = if (artistCol >= 0) cursor.getString(artistCol).orEmpty().trim() else ""
                    val artist = if (rawArtist.isBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                    val rawAlbum = if (albumCol >= 0) cursor.getString(albumCol).orEmpty().trim() else ""
                    val album = if (rawAlbum.isBlank() || rawAlbum == "<unknown>") "Single" else rawAlbum

                    val folderName = when {
                        bucketCol >= 0 && !cursor.getString(bucketCol).isNullOrBlank() ->
                            cursor.getString(bucketCol).trim()
                        relPathCol >= 0 && !cursor.getString(relPathCol).isNullOrBlank() ->
                            cursor.getString(relPathCol).trim().trimEnd('/').substringAfterLast('/').ifBlank { "Music" }
                        dataCol >= 0 && !cursor.getString(dataCol).isNullOrBlank() ->
                            File(cursor.getString(dataCol)).parentFile?.name?.ifBlank { "Music" } ?: "Music"
                        else -> "Music"
                    }

                    val formatLabel = when (ext) {
                        "flac" -> "FLAC Lossless"
                        "wav" -> "WAV Lossless"
                        "m4a", "aac" -> "M4A Audio"
                        "ogg" -> "OGG Audio"
                        else -> "MP3 Audio"
                    }

                    val trackId = "ms_$mediaId"
                    val palette = palettes[abs(trackId.hashCode()) % palettes.size]

                    results.add(
                        LocalTrackEntity(
                            id = trackId,
                            title = cleanTitle,
                            artist = artist,
                            album = album,
                            durationMs = durationMs,
                            audioUri = contentUri.toString(),
                            artworkFilePath = null,
                            primaryColorArgb = palette.first.toArgb(),
                            secondaryColorArgb = palette.second.toArgb(),
                            accentColorArgb = palette.third.toArgb(),
                            audioFormatLabel = formatLabel,
                            folderName = folderName
                        )
                    )
                }
            }
        }

        results
    }
}
