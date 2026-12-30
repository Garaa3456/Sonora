package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.example.audio.AudioMetadataExtractor
import com.example.audio.LrcLyricsParser
import com.example.audio.MediaStoreAudioScanner
import com.example.model.AccentTheme
import com.example.model.AppLanguage
import com.example.model.GlassStyle
import com.example.model.GlassThemeMode
import com.example.model.GlassTransparency
import com.example.model.SeekBarStyle
import com.example.model.Track
import com.example.model.TrackPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.io.File

data class RemovedTrackSnapshot(
    val track: Track,
    val localEntity: LocalTrackEntity?,
    val wasFavorite: Boolean,
    val wasPinned: Boolean
)

data class RestoredPlaybackBookmark(
    val trackId: String,
    val positionMs: Long
)

class MusicRepository(
    private val context: Context,
    private val dao: MusicDao
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val pinnedIds: Flow<List<String>> = dao.observePinnedIds()
    val removedDemoIds: Flow<List<String>> = dao.observeRemovedDemoIds()

    private val libraryMetaFlow = combine(
        dao.observeFavoriteIds(),
        dao.observePinnedIds(),
        dao.observeRemovedDemoIds()
    ) { favs, pins, removedDemos ->
        Triple(favs.toSet(), pins.toSet(), removedDemos.toSet())
    }

    private val statsLyricsEditsFlow = combine(
        dao.observeTrackStats(),
        dao.observeTrackLyrics(),
        dao.observeTrackEdits()
    ) { statsList, lyricsList, editsList ->
        val statsMap = statsList.associateBy { it.trackId }
        val lyricsMap = lyricsList.associate { it.trackId to LrcLyricsParser.parse(it.lrcContent) }
        val editsMap = editsList.associateBy { it.trackId }
        Triple(statsMap, lyricsMap, editsMap)
    }

    val allTracks: Flow<List<Track>> = combine(
        dao.observeLocalTracks(),
        libraryMetaFlow,
        statsLyricsEditsFlow
    ) { localEntities, meta, extra ->
        val (favSet, pinSet, removedDemoSet) = meta
        val (statsMap, customLyricsMap, editsMap) = extra

        val demoTracks = DemoTracks.tracks
            .filterNot { it.id in removedDemoSet }
            .map { track ->
                val stats = statsMap[track.id]
                val customLyrics = customLyricsMap[track.id]
                val edit = editsMap[track.id]
                val resolvedPalette = if (edit?.primaryColorArgb != null && edit.secondaryColorArgb != null && edit.accentColorArgb != null) {
                    TrackPalette(
                        primary = Color(edit.primaryColorArgb),
                        secondary = Color(edit.secondaryColorArgb),
                        accent = Color(edit.accentColorArgb)
                    )
                } else {
                    track.palette
                }
                track.copy(
                    title = edit?.title?.takeIf { it.isNotBlank() } ?: track.title,
                    artist = edit?.artist?.takeIf { it.isNotBlank() } ?: track.artist,
                    album = edit?.album?.takeIf { it.isNotBlank() } ?: track.album,
                    artworkFilePath = edit?.customArtworkFilePath ?: track.artworkFilePath,
                    palette = resolvedPalette,
                    isFavorite = track.id in favSet,
                    isPinned = track.id in pinSet,
                    lyrics = if (!customLyrics.isNullOrEmpty()) customLyrics else track.lyrics,
                    folderName = "Studio Samples",
                    playCount = stats?.playCount ?: 0,
                    lastPlayedAtMs = stats?.lastPlayedAtMs ?: 0L,
                    totalListenMs = stats?.totalListenMs ?: 0L
                )
            }

        val importedTracks = localEntities.map { entity ->
            val stats = statsMap[entity.id]
            val customLyrics = customLyricsMap[entity.id].orEmpty()
            val edit = editsMap[entity.id]
            val primaryColor = edit?.primaryColorArgb ?: entity.primaryColorArgb
            val secondaryColor = edit?.secondaryColorArgb ?: entity.secondaryColorArgb
            val accentColor = edit?.accentColorArgb ?: entity.accentColorArgb
            Track(
                id = entity.id,
                title = edit?.title?.takeIf { it.isNotBlank() } ?: entity.title,
                artist = edit?.artist?.takeIf { it.isNotBlank() } ?: entity.artist,
                album = edit?.album?.takeIf { it.isNotBlank() } ?: entity.album,
                durationMs = entity.durationMs,
                audioUri = entity.audioUri,
                artworkResId = null,
                artworkFilePath = edit?.customArtworkFilePath ?: entity.artworkFilePath,
                palette = TrackPalette(
                    primary = Color(primaryColor),
                    secondary = Color(secondaryColor),
                    accent = Color(accentColor)
                ),
                lyrics = customLyrics,
                isFavorite = entity.id in favSet,
                isPinned = entity.id in pinSet,
                isLocal = true,
                genre = "Local Audio",
                audioFormatLabel = entity.audioFormatLabel,
                folderName = entity.folderName.ifBlank { "Imported" },
                playCount = stats?.playCount ?: 0,
                lastPlayedAtMs = stats?.lastPlayedAtMs ?: 0L,
                totalListenMs = stats?.totalListenMs ?: 0L
            )
        }
        demoTracks + importedTracks
    }

    // --- Appearance, Glass, Scrubber & Language Persistence ---
    fun readThemeMode(): GlassThemeMode = readEnum(KEY_THEME_MODE, GlassThemeMode.DARK)
    fun saveThemeMode(mode: GlassThemeMode) = saveEnum(KEY_THEME_MODE, mode)

    fun readGlassStyle(): GlassStyle = readEnum(KEY_GLASS_STYLE, GlassStyle.LIQUID)
    fun saveGlassStyle(style: GlassStyle) = saveEnum(KEY_GLASS_STYLE, style)

    fun readGlassTransparency(): GlassTransparency = readEnum(KEY_GLASS_TRANSPARENCY, GlassTransparency.BALANCED)
    fun saveGlassTransparency(level: GlassTransparency) = saveEnum(KEY_GLASS_TRANSPARENCY, level)

    fun readAccentTheme(): AccentTheme = readEnum(KEY_ACCENT_THEME, AccentTheme.APPLE_RED)
    fun saveAccentTheme(accent: AccentTheme) = saveEnum(KEY_ACCENT_THEME, accent)

    fun readSeekBarStyle(): SeekBarStyle = readEnum(KEY_SEEKBAR_STYLE, SeekBarStyle.CAPSULE)
    fun saveSeekBarStyle(style: SeekBarStyle) = saveEnum(KEY_SEEKBAR_STYLE, style)

    fun readLanguage(): AppLanguage = readEnum(KEY_LANGUAGE, AppLanguage.ENGLISH)
    fun saveLanguage(language: AppLanguage) = saveEnum(KEY_LANGUAGE, language)

    // --- Playback, Auto-Scan & Audio Fade Persistence ---
    fun readAutoScanEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_SCAN, false)
    fun saveAutoScanEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUTO_SCAN, enabled).apply()

    fun readAutoMixEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_MIX, false)
    fun saveAutoMixEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUTO_MIX, enabled).apply()

    fun readCrossfadeSeconds(): Int = prefs.getInt(KEY_CROSSFADE_SECONDS, 3).coerceIn(0, 5)
    fun saveCrossfadeSeconds(seconds: Int) = prefs.edit().putInt(KEY_CROSSFADE_SECONDS, seconds.coerceIn(0, 5)).apply()

    fun readDefaultPlaybackSpeed(): Float = prefs.getFloat(KEY_PLAYBACK_SPEED, 1.0f).coerceIn(0.75f, 2.0f)
    fun saveDefaultPlaybackSpeed(speed: Float) = prefs.edit().putFloat(KEY_PLAYBACK_SPEED, speed.coerceIn(0.75f, 2.0f)).apply()

    fun readAudioFadeEnabled(): Boolean = prefs.getBoolean(KEY_AUDIO_FADE, true)
    fun saveAudioFadeEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUDIO_FADE, enabled).apply()

    fun readAutoResumeEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_RESUME, true)
    fun saveAutoResumeEnabled(enabled: Boolean) = prefs.edit().putBoolean(KEY_AUTO_RESUME, enabled).apply()

    // --- Auto-Resume Last Played Track ---
    fun saveLastPlaybackBookmark(trackId: String, positionMs: Long) {
        prefs.edit()
            .putString(KEY_LAST_TRACK_ID, trackId)
            .putLong(KEY_LAST_POSITION_MS, positionMs.coerceAtLeast(0L))
            .apply()
    }

    fun readLastPlaybackBookmark(): RestoredPlaybackBookmark? {
        val id = prefs.getString(KEY_LAST_TRACK_ID, null)?.takeIf { it.isNotBlank() } ?: return null
        val pos = prefs.getLong(KEY_LAST_POSITION_MS, 0L).coerceAtLeast(0L)
        return RestoredPlaybackBookmark(trackId = id, positionMs = pos)
    }

    fun clearLastPlaybackBookmark() {
        prefs.edit()
            .remove(KEY_LAST_TRACK_ID)
            .remove(KEY_LAST_POSITION_MS)
            .apply()
    }

    // --- Edit Song Info & Custom Cover Art ---
    suspend fun saveTrackEdit(
        track: Track,
        newTitle: String,
        newArtist: String,
        newAlbum: String,
        pickedCoverUri: Uri?
    ) {
        val cleanTitle = newTitle.trim().ifBlank { track.title }
        val cleanArtist = newArtist.trim().ifBlank { track.artist }
        val cleanAlbum = newAlbum.trim().ifBlank { track.album }

        val extractedCover = if (pickedCoverUri != null) {
            AudioMetadataExtractor.saveCustomArtworkAndPalette(context, track.id, pickedCoverUri)
        } else {
            null
        }

        val existing = dao.getAllTrackEdits().firstOrNull { it.trackId == track.id }
        val edit = TrackEditOverrideEntity(
            trackId = track.id,
            title = cleanTitle,
            artist = cleanArtist,
            album = cleanAlbum,
            customArtworkFilePath = extractedCover?.filePath ?: existing?.customArtworkFilePath ?: track.artworkFilePath,
            primaryColorArgb = extractedCover?.primaryColorArgb ?: existing?.primaryColorArgb,
            secondaryColorArgb = extractedCover?.secondaryColorArgb ?: existing?.secondaryColorArgb,
            accentColorArgb = extractedCover?.accentColorArgb ?: existing?.accentColorArgb
        )
        dao.upsertTrackEdit(edit)
    }

    // --- MediaStore Scan, Local Audio Import & .LRC Lyrics ---
    suspend fun scanDeviceMediaStore(): Int {
        val scanned = MediaStoreAudioScanner.scanDeviceAudio(context)
        if (scanned.isNotEmpty()) {
            dao.upsertLocalTracks(scanned)
        }
        return scanned.size
    }

    suspend fun importLocalAudio(uris: List<Uri>): List<Track> {
        val imported = mutableListOf<Track>()
        for (uri in uris) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val entity = AudioMetadataExtractor.extractLocalTrack(context, uri)
            dao.upsertLocalTrack(entity)
            imported.add(
                Track(
                    id = entity.id,
                    title = entity.title,
                    artist = entity.artist,
                    album = entity.album,
                    durationMs = entity.durationMs,
                    audioUri = entity.audioUri,
                    artworkResId = null,
                    artworkFilePath = entity.artworkFilePath,
                    palette = TrackPalette(
                        primary = Color(entity.primaryColorArgb),
                        secondary = Color(entity.secondaryColorArgb),
                        accent = Color(entity.accentColorArgb)
                    ),
                    isLocal = true,
                    genre = "Local Audio",
                    audioFormatLabel = entity.audioFormatLabel,
                    folderName = entity.folderName
                )
            )
        }
        return imported
    }

    suspend fun importLrcLyrics(trackId: String, uri: Uri): Int = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull().orEmpty()

        val parsed = LrcLyricsParser.parse(raw)
        if (parsed.isNotEmpty()) {
            dao.upsertTrackLyrics(TrackLyricsEntity(trackId = trackId, lrcContent = raw))
        }
        parsed.size
    }

    suspend fun recordPlay(trackId: String) {
        val existing = dao.getTrackStats(trackId)
        val updated = TrackStatsEntity(
            trackId = trackId,
            playCount = (existing?.playCount ?: 0) + 1,
            lastPlayedAtMs = System.currentTimeMillis(),
            totalListenMs = existing?.totalListenMs ?: 0L
        )
        dao.upsertTrackStats(updated)
    }

    suspend fun addListenDuration(trackId: String, deltaMs: Long) {
        if (deltaMs <= 0L) return
        val existing = dao.getTrackStats(trackId)
        val updated = TrackStatsEntity(
            trackId = trackId,
            playCount = existing?.playCount ?: 1,
            lastPlayedAtMs = System.currentTimeMillis(),
            totalListenMs = (existing?.totalListenMs ?: 0L) + deltaMs
        )
        dao.upsertTrackStats(updated)
    }

    suspend fun toggleFavorite(trackId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.removeFavorite(trackId)
        } else {
            dao.addFavorite(FavoriteTrackEntity(trackId = trackId))
        }
    }

    suspend fun setPinned(trackId: String, pinned: Boolean) {
        if (pinned) {
            dao.addPinned(PinnedTrackEntity(trackId = trackId))
        } else {
            dao.removePinned(trackId)
        }
    }

    suspend fun removeTrackFromLibrary(track: Track): RemovedTrackSnapshot {
        val localSnapshot = if (track.isLocal) dao.getLocalTrackById(track.id) else null
        val snapshot = RemovedTrackSnapshot(
            track = track,
            localEntity = localSnapshot,
            wasFavorite = track.isFavorite,
            wasPinned = track.isPinned
        )

        if (track.isLocal) {
            dao.deleteLocalTrack(track.id)
        } else if (track.isDemo) {
            dao.addRemovedDemo(RemovedDemoTrackEntity(trackId = track.id))
        }
        dao.removeFavorite(track.id)
        dao.removePinned(track.id)
        return snapshot
    }

    suspend fun restoreRemovedTrack(snapshot: RemovedTrackSnapshot) {
        val track = snapshot.track
        if (track.isLocal && snapshot.localEntity != null) {
            dao.upsertLocalTrack(snapshot.localEntity)
        } else if (track.isDemo) {
            dao.removeRemovedDemo(track.id)
        }
        if (snapshot.wasFavorite) {
            dao.addFavorite(FavoriteTrackEntity(trackId = track.id))
        }
        if (snapshot.wasPinned) {
            dao.addPinned(PinnedTrackEntity(trackId = track.id))
        }
    }

    suspend fun removeAllDemoTracks() {
        val entries = DemoTracks.tracks.map { RemovedDemoTrackEntity(trackId = it.id) }
        dao.addRemovedDemos(entries)
        DemoTracks.tracks.forEach { demo ->
            dao.removeFavorite(demo.id)
            dao.removePinned(demo.id)
        }
    }

    suspend fun restoreAllDemoTracks() {
        dao.clearRemovedDemos()
    }

    suspend fun deleteLocalTrack(track: Track) {
        if (!track.isLocal) return
        dao.deleteLocalTrack(track.id)
        dao.removeFavorite(track.id)
        dao.removePinned(track.id)
        track.artworkFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
    }

    private inline fun <reified T : Enum<T>> readEnum(key: String, default: T): T {
        val name = prefs.getString(key, default.name) ?: default.name
        return parseEnum(name, default)
    }

    private inline fun <reified T : Enum<T>> parseEnum(name: String, default: T): T {
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }

    private fun <T : Enum<T>> saveEnum(key: String, value: T) {
        prefs.edit().putString(key, value.name).apply()
    }

    companion object {
        private const val PREFS_NAME = "sonora_user_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_GLASS_STYLE = "glass_style"
        private const val KEY_GLASS_TRANSPARENCY = "glass_transparency"
        private const val KEY_ACCENT_THEME = "accent_theme"
        private const val KEY_SEEKBAR_STYLE = "seekbar_style"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_AUTO_SCAN = "auto_scan_enabled"
        private const val KEY_AUTO_MIX = "auto_mix_enabled"
        private const val KEY_CROSSFADE_SECONDS = "crossfade_seconds"
        private const val KEY_PLAYBACK_SPEED = "default_playback_speed"
        private const val KEY_AUDIO_FADE = "audio_fade_enabled"
        private const val KEY_AUTO_RESUME = "auto_resume_enabled"
        private const val KEY_LAST_TRACK_ID = "last_track_id"
        private const val KEY_LAST_POSITION_MS = "last_position_ms"
    }
}
