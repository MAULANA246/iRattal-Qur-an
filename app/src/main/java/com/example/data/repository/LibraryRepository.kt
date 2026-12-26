package com.example.data.repository

import com.example.data.local.AppDao
import com.example.data.local.AyahBookmarkEntity
import com.example.data.local.DailyListeningStatEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistItemEntity
import com.example.data.model.AyahBookmarkModel
import com.example.data.model.AyahItem
import com.example.data.model.DailyListeningStat
import com.example.data.model.ListeningStatsSummary
import com.example.data.model.PlaylistEntryModel
import com.example.data.model.PlaylistModel
import com.example.data.model.Reciter
import com.example.data.model.Surah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate

class LibraryRepository(private val dao: AppDao) {

    val playlists: Flow<List<PlaylistModel>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistItems()
    ) { lists, items ->
        val grouped = items.groupBy { it.playlistId }
        lists.map { p ->
            PlaylistModel(
                id = p.id,
                name = p.name,
                createdAtMillis = p.createdAtMillis,
                entries = grouped[p.id].orEmpty().map { e ->
                    PlaylistEntryModel(
                        id = e.id,
                        playlistId = e.playlistId,
                        surahNumber = e.surahNumber,
                        reciterId = e.reciterId,
                        reciterName = e.reciterName,
                        moshafId = e.moshafId,
                        addedAtMillis = e.addedAtMillis
                    )
                }
            )
        }
    }

    val bookmarks: Flow<List<AyahBookmarkModel>> = dao.observeBookmarks().map { rows ->
        rows.map { e ->
            AyahBookmarkModel(
                id = e.id,
                surahNumber = e.surahNumber,
                surahName = e.surahName,
                ayahNumber = e.ayahNumber,
                textArabic = e.textArabic,
                translationSnippet = e.translationSnippet,
                createdAtMillis = e.createdAtMillis
            )
        }
    }

    val statsSummary: Flow<ListeningStatsSummary> = combine(
        dao.observeListeningStats(),
        dao.observePlaybackHistory()
    ) { rows, history ->
        val byDate = rows.associateBy { it.dateKey }
        val today = LocalDate.now()
        val last7 = (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong()).toString()
            DailyListeningStat(
                dateKey = d,
                secondsListened = byDate[d]?.secondsListened ?: 0L
            )
        }
        val total = rows.sumOf { it.secondsListened }
        val todaySec = byDate[today.toString()]?.secondsListened ?: 0L
        var streak = 0
        for (i in 0 until 30) {
            val d = today.minusDays(i.toLong()).toString()
            val sec = byDate[d]?.secondsListened ?: 0L
            if (sec > 0L) streak++ else if (i > 0) break
        }
        ListeningStatsSummary(
            totalSeconds = total,
            todaySeconds = todaySec,
            totalSurahsPlayed = history.distinctBy { it.surahNumber }.size,
            streakDays = streak,
            last7Days = last7
        )
    }

    suspend fun createPlaylist(name: String): Long = withContext(Dispatchers.IO) {
        dao.insertPlaylist(PlaylistEntity(name = name.trim()))
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        dao.deletePlaylistItemsByPlaylist(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addToPlaylist(playlistId: Long, surah: Surah, reciter: Reciter, moshafId: Int) =
        withContext(Dispatchers.IO) {
            dao.insertPlaylistItem(
                PlaylistItemEntity(
                    playlistId = playlistId,
                    surahNumber = surah.number,
                    reciterId = reciter.id,
                    reciterName = reciter.name,
                    moshafId = moshafId
                )
            )
        }

    suspend fun removeFromPlaylist(itemId: Long) = withContext(Dispatchers.IO) {
        dao.deletePlaylistItem(itemId)
    }

    suspend fun toggleBookmark(surah: Surah, ayah: AyahItem, alreadyBookmarked: Boolean) =
        withContext(Dispatchers.IO) {
            val id = "${surah.number}_${ayah.ayahNumber}"
            if (alreadyBookmarked) {
                dao.deleteBookmark(id)
            } else {
                dao.upsertBookmark(
                    AyahBookmarkEntity(
                        id = id,
                        surahNumber = surah.number,
                        surahName = surah.nameLatin,
                        ayahNumber = ayah.ayahNumber,
                        textArabic = ayah.textArabic,
                        translationSnippet = ayah.translationId.take(140)
                    )
                )
            }
        }

    suspend fun deleteBookmark(id: String) = withContext(Dispatchers.IO) {
        dao.deleteBookmark(id)
    }

    suspend fun addListeningSeconds(seconds: Long) = withContext(Dispatchers.IO) {
        if (seconds <= 0L) return@withContext
        val todayKey = LocalDate.now().toString()
        val current = dao.getSecondsForDate(todayKey) ?: 0L
        dao.upsertListeningStat(DailyListeningStatEntity(todayKey, current + seconds))
    }
}
