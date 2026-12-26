package com.example.data.model

data class Moshaf(
    val id: Int,
    val name: String,
    val server: String,
    val surahTotal: Int,
    val moshafType: Int,
    val availableSurahs: Set<Int>
) {
    fun buildAudioUrl(surahNumber: Int): String {
        val base = if (server.endsWith("/")) server else "$server/"
        val padded = surahNumber.toString().padStart(3, '0')
        return "${base}${padded}.mp3"
    }
}

data class Reciter(
    val id: Int,
    val name: String,
    val letter: String,
    val moshafs: List<Moshaf>,
    val isFavorite: Boolean = false
) {
    val primaryMoshaf: Moshaf?
        get() = moshafs.maxByOrNull { it.surahTotal } ?: moshafs.firstOrNull()

    val riwayahSummary: String
        get() = primaryMoshaf?.name.orEmpty()
}

data class Surah(
    val number: Int,
    val nameLatin: String,
    val nameArabic: String,
    val meaningId: String,
    val meaningEn: String,
    val ayahCount: Int,
    val isMakkiyah: Boolean,
    val isFavorite: Boolean = false
) {
    fun meaning(language: AppLanguage): String =
        if (language == AppLanguage.EN) meaningEn else meaningId
}

data class PlaybackHistoryItem(
    val id: Long = 0,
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
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class AccentPalette { EMERALD, SAPPHIRE, AMBER, TERRACOTTA }

enum class AppLanguage(val tag: String) {
    ID("id"),
    EN("en")
}

enum class RepeatMode { OFF, ONE, ALL }

data class SleepTimerState(
    val active: Boolean = false,
    val remainingMillis: Long = 0L,
    val endOfSurah: Boolean = false,
    val selectedMinutes: Int = 0
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPalette: AccentPalette = AccentPalette.EMERALD,
    val language: AppLanguage = AppLanguage.ID,
    val selectedReciterId: Int = -1,
    val selectedMoshafId: Int = -1,
    val lastSurahNumber: Int = 1,
    val lastReciterId: Int = -1,
    val lastMoshafId: Int = -1,
    val lastPositionMs: Long = 0L,
    val lastDurationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val arabicFontSizeSp: Float = 26f,
    val translationFontSizeSp: Float = 14f,
    val showLatinText: Boolean = false,
    val showTranslation: Boolean = true,
    val arabicFont: ArabicFontChoice = ArabicFontChoice.AMIRI
)

enum class ArabicFontChoice(val displayName: String, val khatLabelId: String, val khatLabelEn: String) {
    AMIRI("Amiri", "Naskh Klasik", "Classic Naskh"),
    SCHEHERAZADE("Scheherazade", "Naskh Mushaf", "Mushaf Naskh"),
    NOTO_NASKH("Noto Naskh", "Naskh Modern", "Modern Naskh"),
    LATEEF("Lateef", "Naskh Ringan", "Graceful Naskh"),
    REEM_KUFI("Reem Kufi", "Kufi Geometris", "Geometric Kufic"),
    AREF_RUQAA("Aref Ruqaa", "Ruq'ah", "Ruq'ah Script"),
    CAIRO("Cairo", "Kontemporer", "Modern Sans")
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED
}

data class DownloadedSurah(
    val id: String,
    val surahNumber: Int,
    val surahName: String,
    val surahArabic: String,
    val reciterId: Int,
    val reciterName: String,
    val moshafId: Int,
    val moshafName: String,
    val audioUrl: String,
    val localFilePath: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val status: DownloadStatus,
    val updatedAtMillis: Long
) {
    val progress: Float
        get() = when {
            status == DownloadStatus.COMPLETED -> 1f
            totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }

    val progressPercent: Int
        get() = (progress * 100f).toInt().coerceIn(0, 100)
}

fun buildDownloadId(reciterId: Int, moshafId: Int, surahNumber: Int): String =
    "${reciterId}_${moshafId}_${surahNumber}"

data class AyahItem(
    val surahNumber: Int,
    val ayahNumber: Int,
    val textArabic: String,
    val textLatin: String,
    val translationId: String,
    val translationEn: String = "",
    val tafsirId: String = "",
    val startTimeMs: Long? = null,
    val endTimeMs: Long? = null
) {
    fun translation(language: AppLanguage): String =
        if (language == AppLanguage.EN && translationEn.isNotBlank()) translationEn else translationId
}

data class ReaderUiState(
    val isOpen: Boolean = false,
    val surah: Surah? = null,
    val ayahs: List<AyahItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: Boolean = false,
    val hasExactTimings: Boolean = false,
    val activeAyahNumber: Int = 1,
    val expandedTafsirAyah: Int? = null,
    val autoScrollEnabled: Boolean = true
)

data class PlaylistModel(
    val id: Long,
    val name: String,
    val createdAtMillis: Long,
    val entries: List<PlaylistEntryModel> = emptyList()
)

data class PlaylistEntryModel(
    val id: Long,
    val playlistId: Long,
    val surahNumber: Int,
    val reciterId: Int,
    val reciterName: String,
    val moshafId: Int,
    val addedAtMillis: Long
)

data class AyahBookmarkModel(
    val id: String,
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val textArabic: String,
    val translationSnippet: String,
    val createdAtMillis: Long
)

data class DailyListeningStat(
    val dateKey: String,
    val secondsListened: Long
)

data class ListeningStatsSummary(
    val totalSeconds: Long = 0L,
    val todaySeconds: Long = 0L,
    val totalSurahsPlayed: Int = 0,
    val streakDays: Int = 0,
    val last7Days: List<DailyListeningStat> = emptyList()
)


