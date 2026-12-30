package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_tracks")
data class LocalTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val audioUri: String,
    val artworkFilePath: String?,
    val primaryColorArgb: Int,
    val secondaryColorArgb: Int,
    val accentColorArgb: Int,
    val audioFormatLabel: String,
    val folderName: String = "Imported",
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_tracks")
data class FavoriteTrackEntity(
    @PrimaryKey val trackId: String,
    val favoritedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "pinned_tracks")
data class PinnedTrackEntity(
    @PrimaryKey val trackId: String,
    val pinnedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "removed_demo_tracks")
data class RemovedDemoTrackEntity(
    @PrimaryKey val trackId: String,
    val removedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "track_stats")
data class TrackStatsEntity(
    @PrimaryKey val trackId: String,
    val playCount: Int = 0,
    val lastPlayedAtMs: Long = 0L,
    val totalListenMs: Long = 0L
)

@Entity(tableName = "track_lyrics")
data class TrackLyricsEntity(
    @PrimaryKey val trackId: String,
    val lrcContent: String
)

@Entity(tableName = "track_edit_overrides")
data class TrackEditOverrideEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val album: String,
    val customArtworkFilePath: String? = null,
    val primaryColorArgb: Int? = null,
    val secondaryColorArgb: Int? = null,
    val accentColorArgb: Int? = null
)

@Dao
interface MusicDao {
    @Query("SELECT * FROM local_tracks ORDER BY addedAtMs DESC")
    fun observeLocalTracks(): Flow<List<LocalTrackEntity>>

    @Query("SELECT * FROM local_tracks WHERE id = :trackId LIMIT 1")
    suspend fun getLocalTrackById(trackId: String): LocalTrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocalTrack(track: LocalTrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocalTracks(tracks: List<LocalTrackEntity>)

    @Query("DELETE FROM local_tracks WHERE id = :trackId")
    suspend fun deleteLocalTrack(trackId: String)

    @Query("SELECT trackId FROM favorite_tracks")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT trackId FROM favorite_tracks")
    suspend fun getAllFavoriteIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(favorite: FavoriteTrackEntity)

    @Query("DELETE FROM favorite_tracks WHERE trackId = :trackId")
    suspend fun removeFavorite(trackId: String)

    @Query("DELETE FROM favorite_tracks")
    suspend fun clearFavorites()

    @Query("SELECT trackId FROM pinned_tracks ORDER BY pinnedAtMs ASC")
    fun observePinnedIds(): Flow<List<String>>

    @Query("SELECT trackId FROM pinned_tracks ORDER BY pinnedAtMs ASC")
    suspend fun getAllPinnedIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addPinned(pinned: PinnedTrackEntity)

    @Query("DELETE FROM pinned_tracks WHERE trackId = :trackId")
    suspend fun removePinned(trackId: String)

    @Query("DELETE FROM pinned_tracks")
    suspend fun clearPinned()

    @Query("SELECT trackId FROM removed_demo_tracks")
    fun observeRemovedDemoIds(): Flow<List<String>>

    @Query("SELECT trackId FROM removed_demo_tracks")
    suspend fun getAllRemovedDemoIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addRemovedDemo(entry: RemovedDemoTrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addRemovedDemos(entries: List<RemovedDemoTrackEntity>)

    @Query("DELETE FROM removed_demo_tracks WHERE trackId = :trackId")
    suspend fun removeRemovedDemo(trackId: String)

    @Query("DELETE FROM removed_demo_tracks")
    suspend fun clearRemovedDemos()

    @Query("SELECT * FROM track_stats")
    fun observeTrackStats(): Flow<List<TrackStatsEntity>>

    @Query("SELECT * FROM track_stats")
    suspend fun getAllTrackStats(): List<TrackStatsEntity>

    @Query("SELECT * FROM track_stats WHERE trackId = :trackId LIMIT 1")
    suspend fun getTrackStats(trackId: String): TrackStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackStats(stats: TrackStatsEntity)

    @Query("SELECT * FROM track_lyrics")
    fun observeTrackLyrics(): Flow<List<TrackLyricsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackLyrics(lyrics: TrackLyricsEntity)

    @Query("SELECT * FROM track_edit_overrides")
    fun observeTrackEdits(): Flow<List<TrackEditOverrideEntity>>

    @Query("SELECT * FROM track_edit_overrides")
    suspend fun getAllTrackEdits(): List<TrackEditOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrackEdit(edit: TrackEditOverrideEntity)

    @Query("DELETE FROM track_edit_overrides WHERE trackId = :trackId")
    suspend fun deleteTrackEdit(trackId: String)

    @Query("DELETE FROM local_tracks")
    suspend fun clearLocalTracks()

    @Query("DELETE FROM track_stats")
    suspend fun clearTrackStats()

    @Query("DELETE FROM track_lyrics")
    suspend fun clearTrackLyrics()

    @Query("DELETE FROM track_edit_overrides")
    suspend fun clearTrackEdits()
}

@Database(
    entities = [
        LocalTrackEntity::class,
        FavoriteTrackEntity::class,
        PinnedTrackEntity::class,
        RemovedDemoTrackEntity::class,
        TrackStatsEntity::class,
        TrackLyricsEntity::class,
        TrackEditOverrideEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class SonoraDatabase : RoomDatabase() {
    abstract fun musicDao(): MusicDao

    companion object {
        @Volatile
        private var INSTANCE: SonoraDatabase? = null

        fun getInstance(context: Context): SonoraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SonoraDatabase::class.java,
                    "sonora_local_library.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
