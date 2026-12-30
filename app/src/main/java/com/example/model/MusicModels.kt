package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class LyricLine(
    val timestampMs: Long,
    val text: String,
    val secondaryText: String? = null
)

@Immutable
data class TrackPalette(
    val primary: Color,
    val secondary: Color,
    val accent: Color
)

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

enum class NowPlayingMode {
    ARTWORK,
    LYRICS,
    QUEUE
}

enum class AppTab {
    HOME,
    LIBRARY,
    BROWSER,
    SEARCH
}

enum class LibraryFilter(val label: String) {
    ALL("All Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    RECENTLY_PLAYED("Recently Played"),
    MOST_PLAYED("Most Played"),
    FAVORITES("Favorites"),
    IMPORTED("Imported")
}

enum class GlassThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    AUTO("Auto")
}

enum class GlassStyle(val label: String, val subtitle: String) {
    CLASSIC("Classic Glass", "Crisp translucent blur & smooth springs"),
    LIQUID("Liquid Glass (iOS 26)", "Refractive specular glass & fluid jelly physics")
}

enum class GlassTransparency(
    val label: String,
    val darkTintAlpha: Float,
    val lightTintAlpha: Float,
    val blurDp: Float
) {
    CLEAR("Clear", 0.22f, 0.28f, 12f),
    BALANCED("Balanced", 0.42f, 0.48f, 24f),
    FROSTED("Frosted", 0.66f, 0.72f, 36f)
}

enum class SeekBarStyle(val label: String) {
    CAPSULE("Classic Capsule"),
    WAVEFORM("Waveform")
}

enum class AppLanguage(val label: String, val code: String) {
    ENGLISH("English", "en"),
    KHMER("ខ្មែរ", "km")
}

enum class AccentTheme(
    val label: String,
    val primary: Color,
    val bright: Color
) {
    APPLE_RED("Apple Red", Color(0xFFFA243C), Color(0xFFFF375F)),
    OCEAN_BLUE("Ocean Blue", Color(0xFF0A84FF), Color(0xFF409CFF)),
    EMERALD("Emerald", Color(0xFF10B981), Color(0xFF34D399)),
    MIDNIGHT("Midnight", Color(0xFF7C3AED), Color(0xFFA78BFA)),
    GOLD("Gold", Color(0xFFD97706), Color(0xFFFBBF24))
}

enum class SleepTimerOption(val label: String, val durationMs: Long?) {
    OFF("Off", null),
    MIN_15("15 min", 15 * 60 * 1000L),
    MIN_30("30 min", 30 * 60 * 1000L),
    MIN_45("45 min", 45 * 60 * 1000L),
    MIN_60("60 min", 60 * 60 * 1000L),
    END_OF_TRACK("End of Track", -1L)
}

enum class EqPreset(val label: String, val bandsDb: List<Float>) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    BASS_BOOST("Bass Boost", listOf(7.5f, 4.5f, 0.5f, 0f, 1.5f)),
    VOCAL("Vocal", listOf(-2.0f, 1.0f, 5.5f, 4.5f, 1.0f)),
    NIGHT("Night", listOf(-3.5f, 1.5f, 3.0f, -1.5f, -4.0f)),
    ELECTRONIC("Electronic", listOf(6.0f, 3.0f, -1.5f, 3.5f, 6.5f)),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f))
}

@Immutable
data class EqualizerState(
    val isEnabled: Boolean = true,
    val selectedPreset: EqPreset = EqPreset.FLAT,
    val bandsDb: List<Float> = EqPreset.FLAT.bandsDb,
    val bassBoostStrength: Float = 0f
) {
    companion object {
        val BAND_LABELS = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")
    }
}

@Immutable
data class UndoRemovalNotice(
    val track: Track,
    val message: String
)

@Immutable
data class AbLoopState(
    val trackId: String? = null,
    val pointAMs: Long? = null,
    val pointBMs: Long? = null
) {
    val isSettingB: Boolean
        get() = pointAMs != null && pointBMs == null

    val isActive: Boolean
        get() = pointAMs != null && pointBMs != null && pointBMs > pointAMs
}

@Immutable
data class ReplayArtistStat(
    val artist: String,
    val playCount: Int,
    val totalListenMs: Long
)

@Immutable
data class ReplaySummary(
    val totalListenMs: Long = 0L,
    val totalPlays: Int = 0,
    val mostPlayedTrack: Track? = null,
    val topArtists: List<ReplayArtistStat> = emptyList()
)

@Immutable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val audioUri: String,
    @DrawableRes val artworkResId: Int? = null,
    val artworkFilePath: String? = null,
    val palette: TrackPalette,
    val lyrics: List<LyricLine> = emptyList(),
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val isLocal: Boolean = false,
    val genre: String = "Electronic",
    val audioFormatLabel: String = "Lossless",
    val folderName: String = "Studio Samples",
    val playCount: Int = 0,
    val lastPlayedAtMs: Long = 0L,
    val totalListenMs: Long = 0L
) {
    val isDemo: Boolean
        get() = !isLocal && !id.startsWith("web_")
}

@Immutable
data class MoodCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val queryKeyword: String,
    val startColor: Color,
    val endColor: Color
)
