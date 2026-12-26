package com.example.data.repository

import com.example.data.local.AppDao
import com.example.data.local.FavoriteSurahEntity
import com.example.data.local.PlaybackHistoryEntity
import com.example.data.local.ReciterEntity
import com.example.data.local.SurahCatalog
import com.example.data.local.UserPreferencesDataStore
import com.example.data.model.AccentPalette
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.ArabicFontChoice
import com.example.data.model.Moshaf
import com.example.data.model.PlaybackHistoryItem
import com.example.data.model.Reciter
import com.example.data.model.ReciterDisplayFormatter
import com.example.data.model.RepeatMode
import com.example.data.model.Surah
import com.example.data.model.ThemeMode
import com.example.data.remote.MoshafDto
import com.example.data.remote.Mp3QuranApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class QuranRepository(
    private val api: Mp3QuranApi,
    private val dao: AppDao,
    private val prefs: UserPreferencesDataStore
) {
    val settings: Flow<AppSettings> = prefs.settingsFlow

    val reciters: Flow<List<Reciter>> = dao.observeReciters().map { entities ->
        entities.map { entity ->
            Reciter(
                id = entity.id,
                name = ReciterDisplayFormatter.formatReciterName(entity.id, entity.name),
                letter = entity.letter,
                moshafs = parseMoshafs(entity.moshafsJson),
                isFavorite = entity.isFavorite
            )
        }
    }

    val surahs: Flow<List<Surah>> = dao.observeFavoriteSurahNumbers().map { favSet ->
        val favorites = favSet.toHashSet()
        SurahCatalog.all.map { surah ->
            surah.copy(isFavorite = favorites.contains(surah.number))
        }
    }

    val history: Flow<List<PlaybackHistoryItem>> = dao.observePlaybackHistory().map { list ->
        list.map { e ->
            PlaybackHistoryItem(
                id = e.id,
                surahNumber = e.surahNumber,
                surahName = e.surahName,
                surahArabic = e.surahArabic,
                reciterId = e.reciterId,
                reciterName = ReciterDisplayFormatter.formatReciterName(e.reciterId, e.reciterName),
                moshafId = e.moshafId,
                moshafName = ReciterDisplayFormatter.formatMoshafName(e.moshafName),
                serverUrl = e.serverUrl,
                positionMs = e.positionMs,
                durationMs = e.durationMs,
                playedAtMillis = e.playedAtMillis,
                isCompleted = e.isCompleted
            )
        }.distinctBy { Triple(it.surahNumber, it.reciterId, it.moshafId) }
    }

    val unfinishedSessions: Flow<List<PlaybackHistoryItem>> = dao.observeUnfinishedSessions().map { list ->
        list.map { e ->
            PlaybackHistoryItem(
                id = e.id,
                surahNumber = e.surahNumber,
                surahName = e.surahName,
                surahArabic = e.surahArabic,
                reciterId = e.reciterId,
                reciterName = ReciterDisplayFormatter.formatReciterName(e.reciterId, e.reciterName),
                moshafId = e.moshafId,
                moshafName = ReciterDisplayFormatter.formatMoshafName(e.moshafName),
                serverUrl = e.serverUrl,
                positionMs = e.positionMs,
                durationMs = e.durationMs,
                playedAtMillis = e.playedAtMillis,
                isCompleted = e.isCompleted
            )
        }.distinctBy { Triple(it.surahNumber, it.reciterId, it.moshafId) }
    }

    val selectedReciter: Flow<Reciter?> = combine(reciters, settings) { list, appSettings ->
        if (list.isEmpty()) return@combine null
        list.find { it.id == appSettings.selectedReciterId }
            ?: list.find { it.id == appSettings.lastReciterId }
            ?: list.find { it.name.contains("Mishary", ignoreCase = true) || it.name.contains("Alafasy", ignoreCase = true) }
            ?: list.find { (it.primaryMoshaf?.surahTotal ?: 0) >= 114 }
            ?: list.first()
    }

    suspend fun refreshReciters(force: Boolean = false): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cachedCount = dao.getRecitersCount()
            if (!force && cachedCount > 0) return@runCatching

            val response = api.getReciters(language = "eng")
            val favoriteIds = dao.getFavoriteReciterIds().toHashSet()

            val entities = response.reciters
                .filter { dto -> dto.moshaf.any { it.server.isNotBlank() && it.surahList.isNotBlank() } }
                .map { dto ->
                    ReciterEntity(
                        id = dto.id,
                        name = dto.name.trim(),
                        letter = dto.letter.trim(),
                        moshafsJson = encodeMoshafs(dto.moshaf),
                        isFavorite = favoriteIds.contains(dto.id)
                    )
                }

            if (entities.isNotEmpty()) {
                dao.upsertReciters(entities)
            }
        }
    }

    suspend fun toggleReciterFavorite(reciter: Reciter) = withContext(Dispatchers.IO) {
        dao.setReciterFavorite(reciter.id, !reciter.isFavorite)
    }

    suspend fun toggleSurahFavorite(surah: Surah) = withContext(Dispatchers.IO) {
        if (surah.isFavorite) {
            dao.removeFavoriteSurah(surah.number)
        } else {
            dao.addFavoriteSurah(FavoriteSurahEntity(surah.number))
        }
    }

    suspend fun recordPlayback(
        surah: Surah,
        reciter: Reciter,
        moshaf: Moshaf,
        positionMs: Long,
        durationMs: Long,
        isCompleted: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        dao.replaceHistoryForTrack(
            PlaybackHistoryEntity(
                surahNumber = surah.number,
                surahName = surah.nameLatin,
                surahArabic = surah.nameArabic,
                reciterId = reciter.id,
                reciterName = reciter.name,
                moshafId = moshaf.id,
                moshafName = moshaf.name,
                serverUrl = moshaf.server,
                positionMs = positionMs,
                durationMs = durationMs,
                playedAtMillis = now,
                isCompleted = isCompleted
            )
        )
        prefs.saveLastPlayed(surah.number, reciter.id, moshaf.id, positionMs, durationMs)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        dao.clearHistory()
    }

    suspend fun setSelectedReciter(reciterId: Int, moshafId: Int) =
        prefs.setSelectedReciter(reciterId, moshafId)

    suspend fun saveLastPosition(
        surahNumber: Int,
        reciterId: Int,
        moshafId: Int,
        positionMs: Long,
        durationMs: Long,
        isCompleted: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val completed = isCompleted || (durationMs > 15_000L && positionMs >= durationMs - 8_000L)
        dao.updateHistoryProgress(
            surahNumber = surahNumber,
            reciterId = reciterId,
            moshafId = moshafId,
            positionMs = if (completed) 0L else positionMs,
            durationMs = durationMs,
            isCompleted = completed,
            playedAtMillis = System.currentTimeMillis()
        )
        prefs.saveLastPlayed(surahNumber, reciterId, moshafId, positionMs, durationMs)
    }

    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setAccentPalette(palette: AccentPalette) = prefs.setAccentPalette(palette)
    suspend fun setLanguage(language: AppLanguage) = prefs.setLanguage(language)
    suspend fun setPlaybackSpeed(speed: Float) = prefs.setPlaybackSpeed(speed)
    suspend fun setShuffleEnabled(enabled: Boolean) = prefs.setShuffleEnabled(enabled)
    suspend fun setRepeatMode(mode: RepeatMode) = prefs.setRepeatMode(mode)
    suspend fun setArabicFontSizeSp(sizeSp: Float) = prefs.setArabicFontSizeSp(sizeSp)
    suspend fun setTranslationFontSizeSp(sizeSp: Float) = prefs.setTranslationFontSizeSp(sizeSp)
    suspend fun setShowLatinText(show: Boolean) = prefs.setShowLatinText(show)
    suspend fun setShowTranslation(show: Boolean) = prefs.setShowTranslation(show)
    suspend fun setArabicFont(font: ArabicFontChoice) = prefs.setArabicFont(font)

    private fun encodeMoshafs(moshafs: List<MoshafDto>): String {
        val array = JSONArray()
        for (m in moshafs) {
            if (m.server.isBlank()) continue
            val obj = JSONObject()
                .put("id", m.id)
                .put("name", m.name)
                .put("server", m.server)
                .put("surah_total", m.surahTotal)
                .put("moshaf_type", m.moshafType)
                .put("surah_list", m.surahList)
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseMoshafs(json: String): List<Moshaf> {
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val surahStr = obj.optString("surah_list", "")
                    val available = surahStr.split(",")
                        .mapNotNull { it.trim().toIntOrNull() }
                        .toSet()
                    add(
                        Moshaf(
                            id = obj.optInt("id"),
                            name = ReciterDisplayFormatter.formatMoshafName(obj.optString("name")),
                            server = obj.optString("server"),
                            surahTotal = obj.optInt("surah_total"),
                            moshafType = obj.optInt("moshaf_type"),
                            availableSurahs = available
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
