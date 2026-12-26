package com.example.data.local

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
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "reciters")
data class ReciterEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val letter: String,
    val moshafsJson: String,
    val isFavorite: Boolean = false
)

@Entity(tableName = "favorite_surahs")
data class FavoriteSurahEntity(
    @PrimaryKey val surahNumber: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playback_history")
data class PlaybackHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val surahNumber: Int,
    val surahName: String,
    val surahArabic: String,
    val reciterId: Int,
    val reciterName: String,
    val moshafId: Int,
    val moshafName: String,
    val serverUrl: String,
    val positionMs: Long,
    val durationMs: Long,
    val playedAtMillis: Long,
    val isCompleted: Boolean = false
)

@Dao
interface AppDao {
    @Query("SELECT * FROM reciters ORDER BY name ASC")
    fun observeReciters(): Flow<List<ReciterEntity>>

    @Query("SELECT COUNT(*) FROM reciters")
    suspend fun getRecitersCount(): Int

    @Query("SELECT id FROM reciters WHERE isFavorite = 1")
    suspend fun getFavoriteReciterIds(): List<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReciters(reciters: List<ReciterEntity>)

    @Query("UPDATE reciters SET isFavorite = :favorite WHERE id = :reciterId")
    suspend fun setReciterFavorite(reciterId: Int, favorite: Boolean)

    @Query("SELECT surahNumber FROM favorite_surahs")
    fun observeFavoriteSurahNumbers(): Flow<List<Int>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavoriteSurah(entity: FavoriteSurahEntity)

    @Query("DELETE FROM favorite_surahs WHERE surahNumber = :surahNumber")
    suspend fun removeFavoriteSurah(surahNumber: Int)

    @Query("SELECT * FROM playback_history ORDER BY playedAtMillis DESC LIMIT 40")
    fun observePlaybackHistory(): Flow<List<PlaybackHistoryEntity>>

    @Query("SELECT * FROM playback_history WHERE isCompleted = 0 ORDER BY playedAtMillis DESC LIMIT 15")
    fun observeUnfinishedSessions(): Flow<List<PlaybackHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: PlaybackHistoryEntity)

    @Query(
        "UPDATE playback_history SET positionMs = :positionMs, durationMs = :durationMs, " +
            "isCompleted = :isCompleted, playedAtMillis = :playedAtMillis " +
            "WHERE surahNumber = :surahNumber AND reciterId = :reciterId AND moshafId = :moshafId"
    )
    suspend fun updateHistoryProgress(
        surahNumber: Int,
        reciterId: Int,
        moshafId: Int,
        positionMs: Long,
        durationMs: Long,
        isCompleted: Boolean,
        playedAtMillis: Long
    ): Int

    @Query("DELETE FROM playback_history WHERE surahNumber = :surahNumber AND reciterId = :reciterId AND moshafId = :moshafId")
    suspend fun deleteHistoryForTrack(surahNumber: Int, reciterId: Int, moshafId: Int)

    @Transaction
    suspend fun replaceHistoryForTrack(item: PlaybackHistoryEntity) {
        deleteHistoryForTrack(item.surahNumber, item.reciterId, item.moshafId)
        insertHistory(item)
    }

    @Query("DELETE FROM playback_history")
    suspend fun clearHistory()

    // Phase 2: Offline Downloads
    @Query("SELECT * FROM downloaded_surahs ORDER BY updatedAtMillis DESC")
    fun observeDownloads(): Flow<List<DownloadedSurahEntity>>

    @Query("SELECT * FROM downloaded_surahs WHERE id = :id LIMIT 1")
    suspend fun getDownloadById(id: String): DownloadedSurahEntity?

    @Query("SELECT * FROM downloaded_surahs WHERE status = 'COMPLETED' AND reciterId = :reciterId AND moshafId = :moshafId AND surahNumber = :surahNumber LIMIT 1")
    suspend fun getCompletedDownload(reciterId: Int, moshafId: Int, surahNumber: Int): DownloadedSurahEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(entity: DownloadedSurahEntity)

    @Query("UPDATE downloaded_surahs SET status = :status, downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateDownloadProgress(id: String, status: String, downloadedBytes: Long, totalBytes: Long, updatedAt: Long)

    @Query("UPDATE downloaded_surahs SET status = :status, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updateDownloadStatus(id: String, status: String, updatedAt: Long)

    @Query("DELETE FROM downloaded_surahs WHERE id = :id")
    suspend fun deleteDownload(id: String)

    @Query("DELETE FROM downloaded_surahs")
    suspend fun clearDownloads()

    // Phase 3: Ayah Text, Translation, Tafsir & Timings (Offline-capable)
    @Query("SELECT * FROM ayah_content WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    fun observeAyahContent(surahNumber: Int): Flow<List<AyahContentEntity>>

    @Query("SELECT * FROM ayah_content WHERE surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getAyahContent(surahNumber: Int): List<AyahContentEntity>

    @Query("SELECT COUNT(*) FROM ayah_content WHERE surahNumber = :surahNumber")
    suspend fun getAyahContentCount(surahNumber: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAyahContent(items: List<AyahContentEntity>)

    @Query("UPDATE ayah_content SET tafsirId = :tafsir WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateAyahTafsir(surahNumber: Int, ayahNumber: Int, tafsir: String)

    @Query("UPDATE ayah_content SET translationEn = :translationEn WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
    suspend fun updateAyahEnglishTranslation(surahNumber: Int, ayahNumber: Int, translationEn: String)

    @Query("SELECT * FROM timing_reads")
    suspend fun getTimingReads(): List<TimingReadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimingReads(items: List<TimingReadEntity>)

    @Query("SELECT * FROM ayah_timings WHERE readId = :readId AND surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    fun observeAyahTimings(readId: Int, surahNumber: Int): Flow<List<AyahTimingEntity>>

    @Query("SELECT * FROM ayah_timings WHERE readId = :readId AND surahNumber = :surahNumber ORDER BY ayahNumber ASC")
    suspend fun getAyahTimings(readId: Int, surahNumber: Int): List<AyahTimingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAyahTimings(items: List<AyahTimingEntity>)

    // Phase 4: Playlists, Ayah Bookmarks & Listening Stats
    @Query("SELECT * FROM playlists ORDER BY createdAtMillis DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun deletePlaylistItemsByPlaylist(playlistId: Long)

    @Query("SELECT * FROM playlist_items ORDER BY addedAtMillis DESC")
    fun observeAllPlaylistItems(): Flow<List<PlaylistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistItem(item: PlaylistItemEntity)

    @Query("DELETE FROM playlist_items WHERE id = :itemId")
    suspend fun deletePlaylistItem(itemId: Long)

    @Query("SELECT * FROM ayah_bookmarks ORDER BY createdAtMillis DESC")
    fun observeBookmarks(): Flow<List<AyahBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(entity: AyahBookmarkEntity)

    @Query("DELETE FROM ayah_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    @Query("SELECT * FROM daily_listening_stats ORDER BY dateKey DESC LIMIT 30")
    fun observeListeningStats(): Flow<List<DailyListeningStatEntity>>

    @Query("SELECT secondsListened FROM daily_listening_stats WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getSecondsForDate(dateKey: String): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertListeningStat(stat: DailyListeningStatEntity)
}

@Entity(tableName = "downloaded_surahs")
data class DownloadedSurahEntity(
    @PrimaryKey val id: String,
    val surahNumber: Int,
    val surahName: String,
    val surahArabic: String,
    val reciterId: Int,
    val reciterName: String,
    val moshafId: Int,
    val moshafName: String,
    val audioUrl: String,
    val localFilePath: String,
    val totalBytes: Long = 0L,
    val downloadedBytes: Long = 0L,
    val status: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ayah_content",
    primaryKeys = ["surahNumber", "ayahNumber"]
)
data class AyahContentEntity(
    val surahNumber: Int,
    val ayahNumber: Int,
    val textArabic: String,
    val textLatin: String,
    val translationId: String,
    val translationEn: String = "",
    val tafsirId: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "timing_reads")
data class TimingReadEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val rewaya: String,
    val folderUrl: String,
    val soarCount: Int
)

@Entity(
    tableName = "ayah_timings",
    primaryKeys = ["readId", "surahNumber", "ayahNumber"]
)
data class AyahTimingEntity(
    val readId: Int,
    val surahNumber: Int,
    val ayahNumber: Int,
    val startTimeMs: Long,
    val endTimeMs: Long
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlist_items")
data class PlaylistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val surahNumber: Int,
    val reciterId: Int,
    val reciterName: String,
    val moshafId: Int,
    val addedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "ayah_bookmarks")
data class AyahBookmarkEntity(
    @PrimaryKey val id: String,
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val textArabic: String,
    val translationSnippet: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_listening_stats")
data class DailyListeningStatEntity(
    @PrimaryKey val dateKey: String,
    val secondsListened: Long
)

@Database(
    entities = [
        ReciterEntity::class,
        FavoriteSurahEntity::class,
        PlaybackHistoryEntity::class,
        DownloadedSurahEntity::class,
        AyahContentEntity::class,
        TimingReadEntity::class,
        AyahTimingEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        AyahBookmarkEntity::class,
        DailyListeningStatEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "irattal_quran.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
