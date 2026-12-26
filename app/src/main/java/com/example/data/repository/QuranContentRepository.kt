package com.example.data.repository

import com.example.data.local.AppDao
import com.example.data.local.AyahContentEntity
import com.example.data.local.AyahTimingEntity
import com.example.data.local.TimingReadEntity
import com.example.data.model.AyahItem
import com.example.data.model.Moshaf
import com.example.data.remote.AlQuranCloudApi
import com.example.data.remote.EQuranApi
import com.example.data.remote.Mp3QuranApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class QuranContentRepository(
    private val equranApi: EQuranApi,
    private val englishApi: AlQuranCloudApi,
    private val mp3QuranApi: Mp3QuranApi,
    private val dao: AppDao
) {
    fun observeSurahAyahs(surahNumber: Int): Flow<List<AyahItem>> =
        dao.observeAyahContent(surahNumber).map { rows ->
            rows.map { e ->
                AyahItem(
                    surahNumber = e.surahNumber,
                    ayahNumber = e.ayahNumber,
                    textArabic = e.textArabic,
                    textLatin = e.textLatin,
                    translationId = e.translationId,
                    translationEn = e.translationEn,
                    tafsirId = e.tafsirId
                )
            }
        }

    suspend fun loadSurahWithTimings(
        surahNumber: Int,
        moshaf: Moshaf?,
        includeEnglish: Boolean = false,
        reciterName: String? = null
    ): Result<Pair<List<AyahItem>, Boolean>> = withContext(Dispatchers.IO) {
        runCatching {
            var cached = dao.getAyahContent(surahNumber)

            // 1. Fetch official Kemenag RI Arabic text + Latin + Indonesian translation if not cached
            if (cached.isEmpty()) {
                val res = equranApi.getSurah(surahNumber)
                val remoteAyahs = res.data?.ayahs.orEmpty()
                if (remoteAyahs.isNotEmpty()) {
                    val entities = remoteAyahs.map { a ->
                        AyahContentEntity(
                            surahNumber = surahNumber,
                            ayahNumber = a.ayahNumber,
                            textArabic = a.textArabic.trim(),
                            textLatin = a.textLatin.trim(),
                            translationId = a.textIndonesia.trim()
                        )
                    }
                    dao.upsertAyahContent(entities)
                    cached = entities
                }
            }

            // 2. Fetch official Kemenag RI tafsir lazily if missing
            if (cached.isNotEmpty() && cached.all { it.tafsirId.isBlank() }) {
                runCatching {
                    val tafsirRes = equranApi.getTafsir(surahNumber)
                    tafsirRes.data?.tafsir.orEmpty().forEach { item ->
                        if (item.text.isNotBlank()) {
                            dao.updateAyahTafsir(surahNumber, item.ayah, item.text.trim())
                        }
                    }
                    cached = dao.getAyahContent(surahNumber)
                }
            }

            // 3. Optionally fetch English translation (Sahih International) when EN language is active
            if (includeEnglish && cached.isNotEmpty() && cached.all { it.translationEn.isBlank() }) {
                runCatching {
                    val enRes = englishApi.getEnglishSurah(surahNumber)
                    enRes.data?.ayahs.orEmpty().forEach { item ->
                        if (item.text.isNotBlank()) {
                            dao.updateAyahEnglishTranslation(surahNumber, item.numberInSurah, item.text.trim())
                        }
                    }
                    cached = dao.getAyahContent(surahNumber)
                }
            }

            // 4. Resolve exact mp3quran.net v3 ayah timings if available for this reciter/moshaf
            val timings = resolveAyahTimings(surahNumber, moshaf, reciterName)
            val timingMap = timings.associateBy { it.ayahNumber }

            val merged = cached.map { e ->
                val t = timingMap[e.ayahNumber]
                AyahItem(
                    surahNumber = e.surahNumber,
                    ayahNumber = e.ayahNumber,
                    textArabic = e.textArabic,
                    textLatin = e.textLatin,
                    translationId = e.translationId,
                    translationEn = e.translationEn,
                    tafsirId = e.tafsirId,
                    startTimeMs = t?.startTimeMs,
                    endTimeMs = t?.endTimeMs
                )
            }
            if (merged.isEmpty()) error("No ayah content available")
            merged to (timings.isNotEmpty())
        }
    }

    /**
     * Best-effort cache of surah text, Indonesian translation, and tafsir into Room
     * when a surah audio file is downloaded offline via WorkManager.
     */
    suspend fun cacheSurahTextBestEffort(surahNumber: Int, moshafId: Int? = null, serverUrl: String? = null) {
        withContext(Dispatchers.IO) {
            runCatching {
                var existing = dao.getAyahContent(surahNumber)
                if (existing.isEmpty()) {
                    val res = equranApi.getSurah(surahNumber)
                    val remoteAyahs = res.data?.ayahs.orEmpty()
                    if (remoteAyahs.isNotEmpty()) {
                        val entities = remoteAyahs.map { a ->
                            AyahContentEntity(
                                surahNumber = surahNumber,
                                ayahNumber = a.ayahNumber,
                                textArabic = a.textArabic.trim(),
                                textLatin = a.textLatin.trim(),
                                translationId = a.textIndonesia.trim()
                            )
                        }
                        dao.upsertAyahContent(entities)
                        existing = entities
                    }
                }
                if (existing.isNotEmpty() && existing.all { it.tafsirId.isBlank() }) {
                    val tafsirRes = equranApi.getTafsir(surahNumber)
                    tafsirRes.data?.tafsir.orEmpty().forEach { item ->
                        if (item.text.isNotBlank()) {
                            dao.updateAyahTafsir(surahNumber, item.ayah, item.text.trim())
                        }
                    }
                }
                if (moshafId != null && !serverUrl.isNullOrBlank()) {
                    val dummyMoshaf = Moshaf(moshafId, "", serverUrl, 114, 0, emptySet())
                    resolveAyahTimings(surahNumber, dummyMoshaf)
                }
            }
        }
    }

    private suspend fun resolveAyahTimings(
        surahNumber: Int,
        moshaf: Moshaf?,
        reciterName: String? = null
    ): List<AyahTimingEntity> {
        if (moshaf == null) return emptyList()
        return runCatching {
            val readId = matchTimingReadId(moshaf, reciterName) ?: return@runCatching emptyList()
            val cached = dao.getAyahTimings(readId, surahNumber)
            if (cached.isNotEmpty()) return@runCatching cached.sortedBy { it.ayahNumber }

            val remote = mp3QuranApi.getAyahTimings(surah = surahNumber, readId = readId)
            val entities = remote
                .filter { it.ayah > 0 && it.endTime >= it.startTime }
                .sortedBy { it.ayah }
                .map { dto ->
                    AyahTimingEntity(
                        readId = readId,
                        surahNumber = surahNumber,
                        ayahNumber = dto.ayah,
                        startTimeMs = dto.startTime.coerceAtLeast(0L),
                        endTimeMs = dto.endTime.coerceAtLeast(dto.startTime)
                    )
                }
            if (entities.isNotEmpty()) {
                dao.upsertAyahTimings(entities)
            }
            entities
        }.getOrDefault(emptyList())
    }

    private suspend fun matchTimingReadId(moshaf: Moshaf, reciterName: String?): Int? {
        var reads = dao.getTimingReads()
        if (reads.isEmpty()) {
            val remoteReads = mp3QuranApi.getTimingReads()
            reads = remoteReads.map {
                val bestUrl = it.server.ifBlank { it.folderUrl }
                TimingReadEntity(
                    id = it.id,
                    name = it.name,
                    rewaya = it.rewaya,
                    folderUrl = bestUrl,
                    soarCount = it.soarCount
                )
            }
            if (reads.isNotEmpty()) dao.upsertTimingReads(reads)
        }

        val normalizedServer = normalizeUrlPath(moshaf.server)
        val serverSegment = normalizedServer.substringAfterLast('/').trim()

        // 1. Exact full normalized URL path match (e.g. "afs" or "husr/tajweed")
        val byExactPath = reads.firstOrNull { r ->
            val nf = normalizeUrlPath(r.folderUrl)
            nf.isNotEmpty() && nf == normalizedServer
        }
        if (byExactPath != null) return byExactPath.id

        // 2. Folder segment match (e.g. "afs" matching ".../afs/" or ".../tv/afs/")
        if (serverSegment.isNotEmpty()) {
            val segmentMatches = reads.filter { r ->
                val nf = normalizeUrlPath(r.folderUrl)
                nf.substringAfterLast('/').trim() == serverSegment
            }
            if (segmentMatches.size == 1) return segmentMatches.first().id
            if (segmentMatches.size > 1 && !reciterName.isNullOrBlank()) {
                val targetName = normalizeText(reciterName)
                val narrowed = segmentMatches.firstOrNull { r ->
                    normalizeText(r.name).contains(targetName) || targetName.contains(normalizeText(r.name))
                }
                if (narrowed != null) return narrowed.id
                return segmentMatches.first().id
            }
            if (segmentMatches.isNotEmpty()) return segmentMatches.first().id
        }

        // 3. Exact normalized slug match for tv/{slug} folders
        if (!reciterName.isNullOrBlank()) {
            val reciterSlug = reciterName.lowercase()
                .replace(Regex("[^a-z0-9]+"), " ")
                .trim()
                .split(" ")
                .filter { it.length > 2 && it != "the" && it != "sheikh" && it != "bin" && it != "abd" }
            if (reciterSlug.size >= 2) {
                val byFolderTokens = reads.firstOrNull { r ->
                    val nf = normalizeUrlPath(r.folderUrl)
                    reciterSlug.all { tok -> nf.contains(tok) }
                }
                if (byFolderTokens != null) return byFolderTokens.id
            }
        }

        // Do NOT fall back to moshaf.id == read.id (they belong to different ID spaces!)
        return null
    }

    private fun normalizeUrlPath(url: String): String =
        url.trim().trimEnd('/').lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringAfter('/', missingDelimiterValue = "")
            .trim('/')

    private fun normalizeText(text: String): String =
        text.lowercase().replace(Regex("[^a-z0-9\u0600-\u06FF]+"), " ").trim()
}

/**
 * Resolves the currently active ayah number given playback position.
 * Uses exact mp3quran.net timestamps when present; otherwise falls back to proportional estimate.
 */
fun resolveActiveAyahNumber(
    ayahs: List<AyahItem>,
    positionMs: Long,
    durationMs: Long
): Int {
    if (ayahs.isEmpty()) return 1
    val withTiming = ayahs
        .filter { it.ayahNumber > 0 && it.startTimeMs != null && it.endTimeMs != null }
        .sortedBy { it.ayahNumber }
    if (withTiming.isNotEmpty()) {
        val exact = withTiming.firstOrNull { positionMs in it.startTimeMs!!..it.endTimeMs!! }
        if (exact != null) return exact.ayahNumber
        val before = withTiming.lastOrNull { (it.startTimeMs ?: 0L) <= positionMs }
        return before?.ayahNumber ?: withTiming.first().ayahNumber
    }
    if (durationMs <= 0L) return ayahs.first().ayahNumber
    val fraction = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 0.9999f)
    val index = (fraction * ayahs.size).toInt().coerceIn(0, ayahs.lastIndex)
    return ayahs[index].ayahNumber
}
