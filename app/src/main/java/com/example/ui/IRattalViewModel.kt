package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.SurahCatalog
import com.example.data.model.AccentPalette
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.ArabicFontChoice
import com.example.data.model.AyahBookmarkModel
import com.example.data.model.DownloadStatus
import com.example.data.model.DownloadedSurah
import com.example.data.model.ListeningStatsSummary
import com.example.data.model.Moshaf
import com.example.data.model.AyahItem
import com.example.data.model.PlaybackHistoryItem
import com.example.data.model.PlaylistEntryModel
import com.example.data.model.PlaylistModel
import com.example.data.model.ReaderUiState
import com.example.data.model.Reciter
import com.example.data.model.Surah
import com.example.data.model.ThemeMode
import com.example.data.model.buildDownloadId
import com.example.data.repository.LibraryRepository
import com.example.data.repository.QuranContentRepository
import com.example.data.repository.QuranRepository
import com.example.data.repository.resolveActiveAyahNumber
import com.example.downloads.SurahDownloadManager
import com.example.player.AudioPlayerManager
import com.example.player.PlayerUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class ReciterFilter { ALL, FAVORITES, HAFS, WARSH }
enum class SurahFilter { ALL, MAKKIYAH, MADANIYAH, FAVORITES }
enum class UnifiedSearchFilter {
    ALL,
    HAFS,
    WARSH,
    FAVORITES
}

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val reciters: List<Reciter> = emptyList(),
    val surahs: List<Surah> = SurahCatalog.all,
    val selectedReciter: Reciter? = null,
    val selectedMoshaf: Moshaf? = null,
    val history: List<PlaybackHistoryItem> = emptyList(),
    val unfinishedSessions: List<PlaybackHistoryItem> = emptyList(),
    val downloads: List<DownloadedSurah> = emptyList(),
    val playerState: PlayerUiState = PlayerUiState(),
    val isLoadingReciters: Boolean = true,
    val recitersError: Boolean = false,
    val reciterQuery: String = "",
    val reciterFilter: ReciterFilter = ReciterFilter.ALL,
    val surahQuery: String = "",
    val surahFilter: SurahFilter = SurahFilter.ALL,
    val unifiedSearchQuery: String = "",
    val unifiedSearchFilter: UnifiedSearchFilter = UnifiedSearchFilter.ALL,
    val isPlayerExpanded: Boolean = false
) {
    val filteredReciters: List<Reciter>
        get() = reciters.filter { r ->
            val matchesFilter = when (reciterFilter) {
                ReciterFilter.ALL -> true
                ReciterFilter.FAVORITES -> r.isFavorite
                ReciterFilter.HAFS -> r.moshafs.any { it.name.contains("Hafs", ignoreCase = true) }
                ReciterFilter.WARSH -> r.moshafs.any { it.name.contains("Warsh", ignoreCase = true) }
            }
            val q = reciterQuery.trim()
            val matchesQuery = q.isEmpty() ||
                r.name.contains(q, ignoreCase = true) ||
                r.moshafs.any { it.name.contains(q, ignoreCase = true) }
            matchesFilter && matchesQuery
        }

    val filteredSurahs: List<Surah>
        get() = surahs.filter { s ->
            val matchesFilter = when (surahFilter) {
                SurahFilter.ALL -> true
                SurahFilter.MAKKIYAH -> s.isMakkiyah
                SurahFilter.MADANIYAH -> !s.isMakkiyah
                SurahFilter.FAVORITES -> s.isFavorite
            }
            val q = surahQuery.trim()
            val matchesQuery = q.isEmpty() ||
                s.number.toString() == q ||
                s.nameLatin.contains(q, ignoreCase = true) ||
                s.nameArabic.contains(q) ||
                s.meaningId.contains(q, ignoreCase = true) ||
                s.meaningEn.contains(q, ignoreCase = true)
            matchesFilter && matchesQuery
        }

    val favoriteReciters: List<Reciter>
        get() = reciters.filter { it.isFavorite }

    val favoriteSurahs: List<Surah>
        get() = surahs.filter { it.isFavorite }

    val searchMatchingReciters: List<Reciter>
        get() {
            val q = unifiedSearchQuery.trim()
            return reciters.filter { r ->
                val matchesFilter = when (unifiedSearchFilter) {
                    UnifiedSearchFilter.ALL -> true
                    UnifiedSearchFilter.HAFS -> r.moshafs.any { it.name.contains("Hafs", ignoreCase = true) }
                    UnifiedSearchFilter.WARSH -> r.moshafs.any { it.name.contains("Warsh", ignoreCase = true) }
                    UnifiedSearchFilter.FAVORITES -> r.isFavorite
                }
                val matchesQuery = q.isEmpty() ||
                    r.name.contains(q, ignoreCase = true) ||
                    r.moshafs.any { it.name.contains(q, ignoreCase = true) }
                matchesFilter && matchesQuery
            }
        }

    val availableSurahSet: Set<Int>
        get() = selectedMoshaf?.availableSurahs ?: emptySet()

    val downloadsById: Map<String, DownloadedSurah>
        get() = downloads.associateBy { it.id }

    val totalStorageUsedBytes: Long
        get() = downloads.sumOf {
            if (it.status == DownloadStatus.COMPLETED) it.totalBytes.coerceAtLeast(it.downloadedBytes)
            else it.downloadedBytes
        }

    val completedDownloadsCount: Int
        get() = downloads.count { it.status == DownloadStatus.COMPLETED }

    fun downloadFor(reciterId: Int, moshafId: Int, surahNumber: Int): DownloadedSurah? =
        downloadsById[buildDownloadId(reciterId, moshafId, surahNumber)]
}

private data class LocalFilterState(
    val isLoadingReciters: Boolean = true,
    val recitersError: Boolean = false,
    val reciterQuery: String = "",
    val reciterFilter: ReciterFilter = ReciterFilter.ALL,
    val surahQuery: String = "",
    val surahFilter: SurahFilter = SurahFilter.ALL,
    val unifiedSearchQuery: String = "",
    val unifiedSearchFilter: UnifiedSearchFilter = UnifiedSearchFilter.ALL,
    val isPlayerExpanded: Boolean = false,
    val optimisticReciterId: Int? = null,
    val optimisticMoshafId: Int? = null
)

class IRattalViewModel(
    private val repository: QuranRepository,
    private val contentRepository: QuranContentRepository,
    private val libraryRepository: LibraryRepository,
    private val playerManager: AudioPlayerManager,
    private val downloadManager: SurahDownloadManager
) : ViewModel() {

    private val localState = MutableStateFlow(LocalFilterState())
    private val _readerState = MutableStateFlow(ReaderUiState())
    val readerState: StateFlow<ReaderUiState> = _readerState.asStateFlow()

    val playlists: StateFlow<List<PlaylistModel>> = libraryRepository.playlists.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val bookmarks: StateFlow<List<AyahBookmarkModel>> = libraryRepository.bookmarks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val statsSummary: StateFlow<ListeningStatsSummary> = libraryRepository.statsSummary.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ListeningStatsSummary()
    )

    private val _playerAyahPreview = MutableStateFlow<String>("")
    val playerAyahPreview: StateFlow<String> = _playerAyahPreview.asStateFlow()
    private var loadedPreviewKey: String = ""
    private var previewAyahs: List<AyahItem> = emptyList()

    val uiState: StateFlow<MainUiState> = combine(
        repository.settings,
        repository.reciters,
        repository.surahs,
        repository.selectedReciter,
        repository.history,
        downloadManager.downloadsFlow,
        playerManager.state,
        localState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val settings = values[0] as AppSettings
        @Suppress("UNCHECKED_CAST")
        val reciters = values[1] as List<Reciter>
        @Suppress("UNCHECKED_CAST")
        val surahs = values[2] as List<Surah>
        @Suppress("UNCHECKED_CAST")
        val history = values[4] as List<PlaybackHistoryItem>
        @Suppress("UNCHECKED_CAST")
        val downloads = values[5] as List<DownloadedSurah>
        val playerState = values[6] as PlayerUiState
        val local = values[7] as LocalFilterState

        val selectedReciter = local.optimisticReciterId?.let { id ->
            reciters.find { it.id == id }
        } ?: (values[3] as Reciter?)
        val selectedMoshaf = selectedReciter?.let { r ->
            val targetMoshafId = local.optimisticMoshafId ?: settings.selectedMoshafId
            r.moshafs.find { it.id == targetMoshafId } ?: r.primaryMoshaf
        }

        val unfinished = history.filter { !it.isCompleted }
        val latestUnfinished = unfinished.firstOrNull()

        if (playerState.currentSurah == null && reciters.isNotEmpty()) {
            if (latestUnfinished != null) {
                val r = reciters.find { it.id == latestUnfinished.reciterId } ?: selectedReciter
                val m = r?.moshafs?.find { it.id == latestUnfinished.moshafId } ?: r?.primaryMoshaf
                val s = SurahCatalog.byNumber[latestUnfinished.surahNumber] ?: SurahCatalog.all.first()
                playerManager.seedInitialMetadata(s, r, m, latestUnfinished.positionMs, latestUnfinished.durationMs)
            } else if (settings.lastReciterId > 0) {
                val r = reciters.find { it.id == settings.lastReciterId } ?: selectedReciter
                val m = r?.moshafs?.find { it.id == settings.lastMoshafId } ?: r?.primaryMoshaf
                val s = SurahCatalog.byNumber[settings.lastSurahNumber] ?: SurahCatalog.all.first()
                playerManager.seedInitialMetadata(s, r, m, settings.lastPositionMs, settings.lastDurationMs)
            } else if (selectedReciter != null) {
                val s = SurahCatalog.byNumber[settings.lastSurahNumber] ?: SurahCatalog.all.first()
                playerManager.seedInitialMetadata(s, selectedReciter, selectedMoshaf, settings.lastPositionMs, settings.lastDurationMs)
            }
        }

        MainUiState(
            settings = settings,
            reciters = reciters,
            surahs = surahs,
            selectedReciter = selectedReciter,
            selectedMoshaf = selectedMoshaf,
            history = history,
            unfinishedSessions = unfinished,
            downloads = downloads,
            playerState = playerState,
            isLoadingReciters = local.isLoadingReciters && reciters.isEmpty(),
            recitersError = local.recitersError && reciters.isEmpty(),
            reciterQuery = local.reciterQuery,
            reciterFilter = local.reciterFilter,
            surahQuery = local.surahQuery,
            surahFilter = local.surahFilter,
            unifiedSearchQuery = local.unifiedSearchQuery,
            unifiedSearchFilter = local.unifiedSearchFilter,
            isPlayerExpanded = local.isPlayerExpanded
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        playerManager.connect()
        loadReciters(force = false)
        observeActiveAyahSync()
    }

    private fun observeActiveAyahSync() {
        // Load ayah content whenever currently playing surah/moshaf changes
        viewModelScope.launch {
            playerManager.state
                .map {
                    listOf(
                        it.currentSurah?.number,
                        it.currentMoshaf?.id,
                        it.currentMoshaf?.server,
                        it.currentReciter?.name
                    )
                }
                .distinctUntilChanged()
                .collect { parts ->
                    val surahNum = parts[0] as? Int ?: return@collect
                    val moshafId = parts[1] as? Int
                    val server = parts[2] as? String
                    val reciterName = parts[3] as? String
                    val key = "${surahNum}_${moshafId ?: -1}"
                    if (key == loadedPreviewKey && previewAyahs.isNotEmpty()) return@collect
                    loadedPreviewKey = key
                    val dummyMoshaf = if (moshafId != null && !server.isNullOrBlank()) {
                        Moshaf(moshafId, "", server, 114, 0, emptySet())
                    } else null
                    val includeEn = uiState.value.settings.language == AppLanguage.EN
                    val res = contentRepository.loadSurahWithTimings(
                        surahNumber = surahNum,
                        moshaf = dummyMoshaf,
                        includeEnglish = includeEn,
                        reciterName = reciterName
                    )
                    res.onSuccess { (ayahs, hasExact) ->
                        previewAyahs = ayahs
                        val p = playerManager.state.value
                        val active = resolveActiveAyahNumber(ayahs, p.positionMs, p.durationMs)
                        _playerAyahPreview.value = ayahs.firstOrNull { it.ayahNumber == active }?.textArabic
                            ?: ayahs.firstOrNull()?.textArabic.orEmpty()
                        if (_readerState.value.isOpen && _readerState.value.surah?.number == surahNum) {
                            _readerState.value = _readerState.value.copy(
                                ayahs = ayahs,
                                hasExactTimings = hasExact,
                                activeAyahNumber = active,
                                isLoading = false,
                                error = false
                            )
                        }
                    }
                }
        }

        // Track active ayah index smoothly as position progresses
        viewModelScope.launch {
            playerManager.state
                .map { Triple(it.currentSurah?.number, it.positionMs, it.durationMs) }
                .distinctUntilChanged()
                .collect { (surahNum, posMs, durMs) ->
                    if (surahNum == null) return@collect
                    val reader = _readerState.value
                    val sourceAyahs = if (reader.surah?.number == surahNum && reader.ayahs.isNotEmpty()) {
                        reader.ayahs
                    } else if (previewAyahs.firstOrNull()?.surahNumber == surahNum) {
                        previewAyahs
                    } else return@collect

                    val active = resolveActiveAyahNumber(sourceAyahs, posMs, durMs)
                    val ayahText = sourceAyahs.firstOrNull { it.ayahNumber == active }?.textArabic
                    if (!ayahText.isNullOrBlank() && _playerAyahPreview.value != ayahText) {
                        _playerAyahPreview.value = ayahText
                    }
                    if (reader.isOpen && reader.surah?.number == surahNum && reader.activeAyahNumber != active) {
                        _readerState.value = reader.copy(activeAyahNumber = active)
                    }
                }
        }
    }

    fun loadReciters(force: Boolean) {
        viewModelScope.launch {
            localState.value = localState.value.copy(isLoadingReciters = true, recitersError = false)
            val result = repository.refreshReciters(force = force)
            localState.value = localState.value.copy(
                isLoadingReciters = false,
                recitersError = result.isFailure
            )
        }
    }

    fun onReciterQueryChange(query: String) {
        localState.value = localState.value.copy(reciterQuery = query)
    }

    fun onReciterFilterChange(filter: ReciterFilter) {
        localState.value = localState.value.copy(reciterFilter = filter)
    }

    fun onSurahQueryChange(query: String) {
        localState.value = localState.value.copy(surahQuery = query)
    }

    fun onSurahFilterChange(filter: SurahFilter) {
        localState.value = localState.value.copy(surahFilter = filter)
    }

    fun onUnifiedSearchQueryChange(query: String) {
        localState.value = localState.value.copy(unifiedSearchQuery = query)
    }

    fun onUnifiedSearchFilterChange(filter: UnifiedSearchFilter) {
        localState.value = localState.value.copy(unifiedSearchFilter = filter)
    }

    fun setPlayerExpanded(expanded: Boolean) {
        localState.value = localState.value.copy(isPlayerExpanded = expanded)
    }

    fun selectReciter(reciter: Reciter, moshaf: Moshaf? = null) {
        val chosen = moshaf ?: reciter.primaryMoshaf ?: return
        localState.value = localState.value.copy(
            optimisticReciterId = reciter.id,
            optimisticMoshafId = chosen.id
        )
        viewModelScope.launch {
            repository.setSelectedReciter(reciter.id, chosen.id)
        }
    }

    private fun localFilesMapFor(reciterId: Int, moshafId: Int): Map<Int, String> {
        return uiState.value.downloads
            .filter {
                it.status == DownloadStatus.COMPLETED &&
                    it.reciterId == reciterId &&
                    it.moshafId == moshafId &&
                    File(it.localFilePath).exists()
            }
            .associate { it.surahNumber to it.localFilePath }
    }

    fun playSurah(surah: Surah, startPositionMs: Long = 0L, expandPlayer: Boolean = true) {
        val state = uiState.value
        val reciter = state.selectedReciter ?: return
        val moshaf = state.selectedMoshaf ?: reciter.primaryMoshaf ?: return
        playerManager.playSurah(
            surah = surah,
            reciter = reciter,
            moshaf = moshaf,
            allSurahs = state.surahs,
            startPositionMs = startPositionMs,
            localFilePathsBySurah = localFilesMapFor(reciter.id, moshaf.id)
        )
        if (expandPlayer) setPlayerExpanded(true)
    }

    fun playDownloadedSurah(item: DownloadedSurah) {
        val state = uiState.value
        val surah = SurahCatalog.byNumber[item.surahNumber] ?: return
        val reciter = state.reciters.find { it.id == item.reciterId }
            ?: Reciter(
                id = item.reciterId,
                name = item.reciterName,
                letter = item.reciterName.take(1),
                moshafs = listOf(
                    Moshaf(
                        id = item.moshafId,
                        name = item.moshafName,
                        server = item.audioUrl.substringBeforeLast("/") + "/",
                        surahTotal = 1,
                        moshafType = 0,
                        availableSurahs = setOf(item.surahNumber)
                    )
                )
            )
        val moshaf = reciter.moshafs.find { it.id == item.moshafId } ?: reciter.primaryMoshaf ?: return
        localState.value = localState.value.copy(
            optimisticReciterId = reciter.id,
            optimisticMoshafId = moshaf.id
        )
        playerManager.playSurah(
            surah = surah,
            reciter = reciter,
            moshaf = moshaf,
            allSurahs = state.surahs,
            startPositionMs = 0L,
            localFilePathsBySurah = localFilesMapFor(reciter.id, moshaf.id)
        )
        setPlayerExpanded(true)
    }

    fun playHistoryItem(item: PlaybackHistoryItem, expandPlayer: Boolean = true) {
        val state = uiState.value
        val surah = SurahCatalog.byNumber[item.surahNumber] ?: return
        val reciter = state.reciters.find { it.id == item.reciterId }
            ?: state.selectedReciter
            ?: return
        val moshaf = reciter.moshafs.find { it.id == item.moshafId }
            ?: reciter.primaryMoshaf
            ?: return
        localState.value = localState.value.copy(
            optimisticReciterId = reciter.id,
            optimisticMoshafId = moshaf.id
        )
        viewModelScope.launch {
            repository.setSelectedReciter(reciter.id, moshaf.id)
        }
        playerManager.playSurah(
            surah = surah,
            reciter = reciter,
            moshaf = moshaf,
            allSurahs = state.surahs,
            startPositionMs = if (item.isCompleted) 0L else item.positionMs,
            localFilePathsBySurah = localFilesMapFor(reciter.id, moshaf.id)
        )
        if (expandPlayer) setPlayerExpanded(true)
    }

    fun resumeLastPlayed(expandPlayer: Boolean = true) {
        val state = uiState.value
        if (state.playerState.isPlaying || state.playerState.isBuffering) {
            if (expandPlayer) setPlayerExpanded(true)
            return
        }
        val latestUnfinished = state.unfinishedSessions.firstOrNull()
        if (latestUnfinished != null) {
            playHistoryItem(latestUnfinished, expandPlayer = expandPlayer)
            return
        }
        val surah = state.playerState.currentSurah
            ?: SurahCatalog.byNumber[state.settings.lastSurahNumber]
            ?: state.surahs.first()
        val reciter = state.playerState.currentReciter
            ?: state.reciters.find { it.id == state.settings.lastReciterId }
            ?: state.selectedReciter
            ?: return
        val moshaf = state.playerState.currentMoshaf
            ?: reciter.moshafs.find { it.id == state.settings.lastMoshafId }
            ?: reciter.primaryMoshaf
            ?: return
        val pos = if (state.playerState.positionMs > 0L) state.playerState.positionMs else state.settings.lastPositionMs
        playerManager.playSurah(
            surah = surah,
            reciter = reciter,
            moshaf = moshaf,
            allSurahs = state.surahs,
            startPositionMs = pos,
            localFilePathsBySurah = localFilesMapFor(reciter.id, moshaf.id)
        )
        if (expandPlayer) setPlayerExpanded(true)
    }

    // Phase 2: Offline Download actions
    fun downloadSurah(surah: Surah) {
        val state = uiState.value
        val reciter = state.selectedReciter ?: return
        val moshaf = state.selectedMoshaf ?: reciter.primaryMoshaf ?: return
        viewModelScope.launch {
            downloadManager.enqueueSurah(surah, reciter, moshaf)
        }
    }

    fun downloadAllForSelectedReciter() {
        val state = uiState.value
        val reciter = state.selectedReciter ?: return
        val moshaf = state.selectedMoshaf ?: reciter.primaryMoshaf ?: return
        viewModelScope.launch {
            downloadManager.enqueueAllForReciter(state.surahs, reciter, moshaf)
        }
    }

    fun pauseDownload(downloadId: String) {
        viewModelScope.launch { downloadManager.pauseDownload(downloadId) }
    }

    fun resumeDownload(downloadId: String) {
        viewModelScope.launch { downloadManager.resumeDownload(downloadId) }
    }

    fun deleteDownload(downloadId: String) {
        viewModelScope.launch { downloadManager.deleteDownload(downloadId) }
    }

    fun deleteAllDownloads() {
        viewModelScope.launch { downloadManager.deleteAllDownloads() }
    }

    fun togglePlayPause() {
        val handled = playerManager.togglePlayPause()
        if (!handled) {
            resumeLastPlayed(expandPlayer = false)
        }
    }
    fun seekTo(positionMs: Long) = playerManager.seekTo(positionMs)
    fun skipNext() = playerManager.seekToNext()
    fun skipPrevious() = playerManager.seekToPrevious()

    fun setPlaybackSpeed(speed: Float) {
        playerManager.setPlaybackSpeed(speed)
        viewModelScope.launch { repository.setPlaybackSpeed(speed) }
    }

    fun toggleShuffle() {
        val next = !uiState.value.playerState.shuffleEnabled
        playerManager.setShuffleEnabled(next)
        viewModelScope.launch { repository.setShuffleEnabled(next) }
    }

    fun cycleRepeatMode() {
        val next = playerManager.cycleRepeatMode()
        viewModelScope.launch { repository.setRepeatMode(next) }
    }

    fun setSleepTimerMinutes(minutes: Int) = playerManager.startSleepTimerMinutes(minutes)
    fun setSleepTimerEndOfSurah() = playerManager.startSleepTimerEndOfSurah()
    fun cancelSleepTimer() = playerManager.cancelSleepTimer()

    fun toggleReciterFavorite(reciter: Reciter) {
        viewModelScope.launch { repository.toggleReciterFavorite(reciter) }
    }

    fun toggleSurahFavorite(surah: Surah) {
        viewModelScope.launch { repository.toggleSurahFavorite(surah) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch { repository.setAccentPalette(palette) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
        // If English selected and reader is open, lazily fetch EN translation
        if (language == AppLanguage.EN) {
            _readerState.value.surah?.let { loadReaderContent(it) }
        }
    }

    // Phase 3: Ayah Reader, Translation & Tafsir actions
    fun openReaderForCurrentSurah() {
        val surah = uiState.value.playerState.currentSurah
            ?: SurahCatalog.byNumber[uiState.value.settings.lastSurahNumber]
            ?: uiState.value.surahs.first()
        openReader(surah)
    }

    fun openReader(surah: Surah) {
        val p = playerManager.state.value
        val isPlayingThis = p.currentSurah?.number == surah.number
        val cachedForSurah = if (previewAyahs.firstOrNull()?.surahNumber == surah.number) previewAyahs else emptyList()
        val initialActive = if (isPlayingThis && cachedForSurah.isNotEmpty()) {
            resolveActiveAyahNumber(cachedForSurah, p.positionMs, p.durationMs)
        } else 1
        _readerState.value = ReaderUiState(
            isOpen = true,
            surah = surah,
            ayahs = cachedForSurah,
            isLoading = cachedForSurah.isEmpty(),
            error = false,
            activeAyahNumber = initialActive,
            hasExactTimings = cachedForSurah.any { it.startTimeMs != null && it.endTimeMs != null }
        )
        loadReaderContent(surah)
    }

    fun retryReaderLoad() {
        val surah = _readerState.value.surah ?: return
        _readerState.value = _readerState.value.copy(isLoading = true, error = false)
        loadReaderContent(surah)
    }

    private fun loadReaderContent(surah: Surah) {
        viewModelScope.launch {
            val state = uiState.value
            val p = playerManager.state.value
            val isPlayingThis = p.currentSurah?.number == surah.number
            val moshaf = if (isPlayingThis) p.currentMoshaf else state.selectedMoshaf
            val reciterName = if (isPlayingThis) p.currentReciter?.name else state.selectedReciter?.name
            val includeEn = state.settings.language == AppLanguage.EN
            val result = contentRepository.loadSurahWithTimings(
                surahNumber = surah.number,
                moshaf = moshaf,
                includeEnglish = includeEn,
                reciterName = reciterName
            )
            result.onSuccess { (ayahs, hasExact) ->
                val liveP = playerManager.state.value
                val livePlayingThis = liveP.currentSurah?.number == surah.number
                val active = if (livePlayingThis) {
                    resolveActiveAyahNumber(ayahs, liveP.positionMs, liveP.durationMs)
                } else 1
                if (livePlayingThis) {
                    previewAyahs = ayahs
                    loadedPreviewKey = "${surah.number}_${moshaf?.id ?: -1}"
                    _playerAyahPreview.value = ayahs.firstOrNull { it.ayahNumber == active }?.textArabic.orEmpty()
                }
                _readerState.value = _readerState.value.copy(
                    ayahs = ayahs,
                    hasExactTimings = hasExact,
                    activeAyahNumber = active,
                    isLoading = false,
                    error = false
                )
            }.onFailure {
                _readerState.value = _readerState.value.copy(
                    isLoading = false,
                    error = true
                )
            }
        }
    }

    fun closeReader() {
        _readerState.value = _readerState.value.copy(isOpen = false)
    }

    fun seekToAyah(ayah: AyahItem) {
        val reader = _readerState.value
        val surah = reader.surah ?: return
        val targetMs = ayah.startTimeMs ?: run {
            val dur = playerManager.state.value.durationMs
            if (dur > 0L && reader.ayahs.isNotEmpty()) {
                val idx = (ayah.ayahNumber - 1).coerceAtLeast(0)
                (dur * idx) / reader.ayahs.size
            } else 0L
        }
        val isCurrentSurah = playerManager.state.value.currentSurah?.number == surah.number
        if (isCurrentSurah) {
            playerManager.seekTo(targetMs)
            if (!playerManager.state.value.isPlaying) {
                playerManager.togglePlayPause()
            }
        } else {
            playSurah(surah, startPositionMs = targetMs, expandPlayer = false)
        }
        _readerState.value = reader.copy(activeAyahNumber = ayah.ayahNumber)
    }

    fun toggleTafsir(ayahNumber: Int) {
        val current = _readerState.value.expandedTafsirAyah
        _readerState.value = _readerState.value.copy(
            expandedTafsirAyah = if (current == ayahNumber) null else ayahNumber
        )
    }

    fun toggleAutoScroll() {
        _readerState.value = _readerState.value.copy(
            autoScrollEnabled = !_readerState.value.autoScrollEnabled
        )
    }

    fun toggleShowLatin() {
        val next = !uiState.value.settings.showLatinText
        viewModelScope.launch { repository.setShowLatinText(next) }
    }

    fun toggleShowTranslation() {
        val next = !uiState.value.settings.showTranslation
        viewModelScope.launch { repository.setShowTranslation(next) }
    }

    fun setArabicFontSizeSp(sizeSp: Float) {
        viewModelScope.launch { repository.setArabicFontSizeSp(sizeSp) }
    }

    fun setTranslationFontSizeSp(sizeSp: Float) {
        viewModelScope.launch { repository.setTranslationFontSizeSp(sizeSp) }
    }

    fun setArabicFont(font: ArabicFontChoice) {
        viewModelScope.launch { repository.setArabicFont(font) }
    }

    // Phase 4: Playlists & Ayah Bookmarks
    fun createPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { libraryRepository.createPlaylist(trimmed) }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { libraryRepository.deletePlaylist(playlistId) }
    }

    fun addSurahToPlaylist(playlistId: Long, surah: Surah) {
        val state = uiState.value
        val reciter = state.playerState.currentReciter ?: state.selectedReciter ?: return
        val moshaf = state.playerState.currentMoshaf ?: state.selectedMoshaf ?: reciter.primaryMoshaf ?: return
        viewModelScope.launch { libraryRepository.addToPlaylist(playlistId, surah, reciter, moshaf.id) }
    }

    fun createPlaylistAndAdd(name: String, surah: Surah) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val state = uiState.value
        val reciter = state.playerState.currentReciter ?: state.selectedReciter ?: return
        val moshaf = state.playerState.currentMoshaf ?: state.selectedMoshaf ?: reciter.primaryMoshaf ?: return
        viewModelScope.launch {
            val id = libraryRepository.createPlaylist(trimmed)
            libraryRepository.addToPlaylist(id, surah, reciter, moshaf.id)
        }
    }

    fun removePlaylistEntry(entryId: Long) {
        viewModelScope.launch { libraryRepository.removeFromPlaylist(entryId) }
    }

    fun playPlaylistEntry(entry: PlaylistEntryModel) {
        val state = uiState.value
        val surah = SurahCatalog.byNumber[entry.surahNumber] ?: return
        val reciter = state.reciters.find { it.id == entry.reciterId } ?: state.selectedReciter ?: return
        val moshaf = reciter.moshafs.find { it.id == entry.moshafId } ?: reciter.primaryMoshaf ?: return
        localState.value = localState.value.copy(
            optimisticReciterId = reciter.id,
            optimisticMoshafId = moshaf.id
        )
        viewModelScope.launch { repository.setSelectedReciter(reciter.id, moshaf.id) }
        playerManager.playSurah(
            surah = surah,
            reciter = reciter,
            moshaf = moshaf,
            allSurahs = state.surahs,
            startPositionMs = 0L,
            localFilePathsBySurah = localFilesMapFor(reciter.id, moshaf.id)
        )
        setPlayerExpanded(true)
    }

    fun toggleBookmark(surah: Surah, ayah: AyahItem) {
        val id = "${surah.number}_${ayah.ayahNumber}"
        val already = bookmarks.value.any { it.id == id }
        viewModelScope.launch {
            libraryRepository.toggleBookmark(surah, ayah, already)
        }
    }

    fun deleteBookmark(id: String) {
        viewModelScope.launch { libraryRepository.deleteBookmark(id) }
    }

    fun openBookmarkedAyah(bookmark: AyahBookmarkModel) {
        val surah = SurahCatalog.byNumber[bookmark.surahNumber] ?: return
        _readerState.value = ReaderUiState(
            isOpen = true,
            surah = surah,
            isLoading = true,
            error = false,
            activeAyahNumber = bookmark.ayahNumber
        )
        loadReaderContent(surah)
    }

    companion object {
        fun factory(
            repository: QuranRepository,
            contentRepository: QuranContentRepository,
            libraryRepository: LibraryRepository,
            playerManager: AudioPlayerManager,
            downloadManager: SurahDownloadManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return IRattalViewModel(
                    repository,
                    contentRepository,
                    libraryRepository,
                    playerManager,
                    downloadManager
                ) as T
            }
        }
    }
}
