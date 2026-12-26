package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.IRattalViewModel
import com.example.ui.MainUiState
import com.example.ui.UnifiedSearchFilter
import com.example.ui.components.AppTab
import com.example.ui.components.AyahReaderOverlay
import com.example.ui.components.F7Icon
import com.example.ui.components.FloatingPillBottomDock
import com.example.ui.components.FullPlayerOverlay
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.rememberLocalizedContext
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibrarySettingsScreen
import com.example.ui.screens.SurahsScreen
import com.example.ui.screens.UnifiedSearchScreen
import com.example.ui.theme.IRattalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as IRattalApp

        setContent {
            val viewModel: IRattalViewModel = viewModel(
                factory = IRattalViewModel.factory(
                    repository = app.repository,
                    contentRepository = app.contentRepository,
                    libraryRepository = app.libraryRepository,
                    playerManager = app.playerManager,
                    downloadManager = app.downloadManager
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            RequestNotificationPermissionIfNeeded()

            IRattalTheme(
                themeMode = uiState.settings.themeMode,
                accentPalette = uiState.settings.accentPalette
            ) {
                IRattalRootScaffold(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun RequestNotificationPermissionIfNeeded() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {}
    )
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun IRattalRootScaffold(
    uiState: MainUiState,
    viewModel: IRattalViewModel
) {
    val ctx = rememberLocalizedContext(uiState.settings.language)
    val readerState by viewModel.readerState.collectAsStateWithLifecycle()
    val playerAyahPreview by viewModel.playerAyahPreview.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val statsSummary by viewModel.statsSummary.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var isDockCollapsed by remember { mutableStateOf(false) }
    var scrollAccum by remember { mutableFloatStateOf(0f) }
    val hasMiniPlayer = uiState.playerState.currentSurah != null

    // Always restore menu tabs when switching destinations
    LaunchedEffect(currentTab) {
        isDockCollapsed = false
        scrollAccum = 0f
    }

    // Track scroll direction across all screens to morph right pill between menu & playing murattal
    val dockScrollConnection = remember(hasMiniPlayer) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!hasMiniPlayer) return Offset.Zero
                val dy = available.y
                if (dy < 0f) {
                    scrollAccum = if (scrollAccum < 0f) scrollAccum + dy else dy
                    if (scrollAccum < -36f && !isDockCollapsed) {
                        isDockCollapsed = true
                        scrollAccum = 0f
                    }
                } else if (dy > 0f) {
                    scrollAccum = if (scrollAccum > 0f) scrollAccum + dy else dy
                    if (scrollAccum > 24f && isDockCollapsed) {
                        isDockCollapsed = false
                        scrollAccum = 0f
                    }
                }
                return Offset.Zero
            }
        }
    }

    // Back handler for reciter surah detail view
    BackHandler(enabled = currentTab == AppTab.SURAHS && !uiState.isPlayerExpanded && !readerState.isOpen) {
        currentTab = AppTab.SEARCH
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(dockScrollConnection)
        ) {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                containerColor = MaterialTheme.colorScheme.background
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)
                        ) {
                            listOf(AppTab.HOME, AppTab.SEARCH, AppTab.FAVORITES, AppTab.LIBRARY).forEach { tab ->
                                val selected = currentTab == tab || (tab == AppTab.SEARCH && currentTab == AppTab.SURAHS)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        F7Icon(
                                            ligature = if (selected) tab.selectedIconLigature else tab.iconLigature,
                                            contentDescription = ctx.getString(tab.labelRes),
                                            size = 22.dp
                                        )
                                    },
                                    label = { Text(ctx.getString(tab.labelRes)) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        val bottomSpacer = when {
                            useRail && hasMiniPlayer -> 92.dp
                            !useRail && hasMiniPlayer -> 158.dp
                            !useRail -> 92.dp
                            else -> innerPadding.calculateBottomPadding()
                        }
                        val contentPadding = PaddingValues(top = 0.dp, bottom = bottomSpacer)

                        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
                            when (currentTab) {
                                AppTab.HOME -> HomeScreen(
                                    uiState = uiState,
                                    onResumeClick = { viewModel.resumeLastPlayed(expandPlayer = true) },
                                    onPlayHistoryItem = { viewModel.playHistoryItem(it) },
                                    onPlaySurah = { surah -> viewModel.playSurah(surah) },
                                    onSelectReciter = { reciter ->
                                        viewModel.selectReciter(reciter)
                                        currentTab = AppTab.SURAHS
                                    },
                                    onOpenRecitersTab = {
                                        viewModel.onUnifiedSearchFilterChange(UnifiedSearchFilter.ALL)
                                        currentTab = AppTab.SEARCH
                                    },
                                    onOpenSurahsTab = {
                                        currentTab = AppTab.SURAHS
                                    },
                                    onRetryReciters = { viewModel.loadReciters(force = true) },
                                    contentPadding = contentPadding
                                )

                                AppTab.SEARCH -> UnifiedSearchScreen(
                                    uiState = uiState,
                                    onQueryChange = viewModel::onUnifiedSearchQueryChange,
                                    onFilterChange = viewModel::onUnifiedSearchFilterChange,
                                    onSelectReciter = { reciter, moshaf ->
                                        viewModel.selectReciter(reciter, moshaf)
                                        currentTab = AppTab.SURAHS
                                    },
                                    onToggleReciterFavorite = viewModel::toggleReciterFavorite,
                                    onRetryReciters = { viewModel.loadReciters(force = true) },
                                    contentPadding = contentPadding
                                )

                                AppTab.FAVORITES -> FavoritesScreen(
                                    uiState = uiState,
                                    onSelectReciter = { reciter, moshaf ->
                                        viewModel.selectReciter(reciter, moshaf)
                                        currentTab = AppTab.SURAHS
                                    },
                                    onToggleReciterFavorite = viewModel::toggleReciterFavorite,
                                    onPlaySurah = { surah -> viewModel.playSurah(surah) },
                                    onToggleSurahFavorite = viewModel::toggleSurahFavorite,
                                    onOpenReader = viewModel::openReader,
                                    contentPadding = contentPadding
                                )

                                AppTab.SURAHS -> SurahsScreen(
                                    uiState = uiState,
                                    onQueryChange = viewModel::onSurahQueryChange,
                                    onFilterChange = viewModel::onSurahFilterChange,
                                    onPlaySurah = { surah -> viewModel.playSurah(surah) },
                                    onToggleFavorite = viewModel::toggleSurahFavorite,
                                    onDownloadSurah = viewModel::downloadSurah,
                                    onDownloadAll = viewModel::downloadAllForSelectedReciter,
                                    onPauseDownload = viewModel::pauseDownload,
                                    onResumeDownload = viewModel::resumeDownload,
                                    onOpenReader = viewModel::openReader,
                                    onChangeReciterClick = { currentTab = AppTab.SEARCH },
                                    contentPadding = contentPadding
                                )

                                AppTab.LIBRARY -> LibrarySettingsScreen(
                                    uiState = uiState,
                                    playlists = playlists,
                                    bookmarks = bookmarks,
                                    statsSummary = statsSummary,
                                    onPlayHistory = { viewModel.playHistoryItem(it) },
                                    onClearHistory = viewModel::clearHistory,
                                    onPlayDownload = viewModel::playDownloadedSurah,
                                    onPauseDownload = viewModel::pauseDownload,
                                    onResumeDownload = viewModel::resumeDownload,
                                    onDeleteDownload = viewModel::deleteDownload,
                                    onDeleteAllDownloads = viewModel::deleteAllDownloads,
                                    onCreatePlaylist = viewModel::createPlaylist,
                                    onDeletePlaylist = viewModel::deletePlaylist,
                                    onPlayPlaylistEntry = viewModel::playPlaylistEntry,
                                    onRemovePlaylistEntry = viewModel::removePlaylistEntry,
                                    onOpenBookmark = viewModel::openBookmarkedAyah,
                                    onDeleteBookmark = viewModel::deleteBookmark,
                                    onThemeModeChange = viewModel::setThemeMode,
                                    onAccentChange = viewModel::setAccentPalette,
                                    onArabicFontChange = viewModel::setArabicFont,
                                    onLanguageChange = viewModel::setLanguage,
                                    contentPadding = contentPadding
                                )
                            }
                        }

                        // Floating Bottom Pill Dock + MiniPlayerBar (hidden when FullPlayer is open)
                        // When scrolled down, MiniPlayerBar hides and morphs smoothly INSIDE the right dock pill!
                        if (!uiState.isPlayerExpanded) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(bottom = 10.dp)
                            ) {
                                AnimatedVisibility(
                                    visible = hasMiniPlayer && (useRail || !isDockCollapsed),
                                    enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 2 },
                                    exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 2 }
                                ) {
                                    MiniPlayerBar(
                                        playerState = uiState.playerState,
                                        language = uiState.settings.language,
                                        onExpand = { viewModel.setPlayerExpanded(true) },
                                        onTogglePlayPause = viewModel::togglePlayPause,
                                        onNext = viewModel::skipNext,
                                        modifier = Modifier.padding(bottom = 10.dp)
                                    )
                                }
                                if (!useRail) {
                                    FloatingPillBottomDock(
                                        selectedTab = currentTab,
                                        language = uiState.settings.language,
                                        playerState = uiState.playerState,
                                        isCollapsed = isDockCollapsed,
                                        onHomeClick = {
                                            isDockCollapsed = false
                                            scrollAccum = 0f
                                            currentTab = AppTab.HOME
                                        },
                                        onSelectTab = {
                                            isDockCollapsed = false
                                            scrollAccum = 0f
                                            currentTab = it
                                        },
                                        onExpandPlayer = { viewModel.setPlayerExpanded(true) },
                                        onTogglePlayPause = viewModel::togglePlayPause,
                                        onNext = viewModel::skipNext
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // FullPlayerOverlay sits OUTSIDE Scaffold so nothing ever overlaps it
            val currentSurahWithFav = uiState.playerState.currentSurah?.let { cs ->
                uiState.surahs.find { it.number == cs.number } ?: cs
            }
            val currentDownload = uiState.playerState.let { ps ->
                val s = ps.currentSurah
                val r = ps.currentReciter
                val m = ps.currentMoshaf
                if (s != null && r != null && m != null) uiState.downloadFor(r.id, m.id, s.number) else null
            }
            FullPlayerOverlay(
                visible = uiState.isPlayerExpanded && !readerState.isOpen,
                selectedTab = currentTab,
                playerState = uiState.playerState,
                surahWithFav = currentSurahWithFav,
                allSurahs = uiState.surahs,
                language = uiState.settings.language,
                arabicFont = uiState.settings.arabicFont,
                playlists = playlists,
                currentDownload = currentDownload,
                liveAyahArabic = playerAyahPreview,
                onOpenReader = viewModel::openReaderForCurrentSurah,
                onViewReciter = {
                    val reciter = uiState.playerState.currentReciter ?: uiState.selectedReciter
                    val moshaf = uiState.playerState.currentMoshaf ?: reciter?.primaryMoshaf
                    if (reciter != null) {
                        viewModel.selectReciter(reciter, moshaf)
                    }
                    viewModel.onSurahQueryChange("")
                    viewModel.setPlayerExpanded(false)
                    currentTab = AppTab.SURAHS
                },
                onDownloadCurrentSurah = {
                    val surah = currentSurahWithFav ?: uiState.playerState.currentSurah ?: return@FullPlayerOverlay
                    val reciter = uiState.playerState.currentReciter
                    val moshaf = uiState.playerState.currentMoshaf ?: reciter?.primaryMoshaf
                    if (reciter != null) {
                        viewModel.selectReciter(reciter, moshaf)
                    }
                    viewModel.downloadSurah(surah)
                },
                onDismiss = { viewModel.setPlayerExpanded(false) },
                onTogglePlayPause = viewModel::togglePlayPause,
                onSeekTo = viewModel::seekTo,
                onNext = viewModel::skipNext,
                onPrevious = viewModel::skipPrevious,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onSpeedChange = viewModel::setPlaybackSpeed,
                onSleepMinutes = viewModel::setSleepTimerMinutes,
                onSleepEndOfSurah = viewModel::setSleepTimerEndOfSurah,
                onCancelSleep = viewModel::cancelSleepTimer,
                onToggleFavorite = viewModel::toggleSurahFavorite,
                onPlaySurahFromQueue = { surah -> viewModel.playSurah(surah, expandPlayer = true) },
                onAddToPlaylist = viewModel::addSurahToPlaylist,
                onCreatePlaylistAndAdd = viewModel::createPlaylistAndAdd,
                onSelectTab = { tab ->
                    viewModel.setPlayerExpanded(false)
                    currentTab = tab
                },
                onSearchClick = {
                    viewModel.setPlayerExpanded(false)
                    currentTab = AppTab.SEARCH
                }
            )

            AyahReaderOverlay(
                readerState = readerState,
                settings = uiState.settings,
                isCurrentPlayingSurah = readerState.surah?.number != null &&
                    uiState.playerState.currentSurah?.number == readerState.surah?.number,
                bookmarkedIds = bookmarks.map { it.id }.toSet(),
                onDismiss = viewModel::closeReader,
                onRetry = viewModel::retryReaderLoad,
                onSeekToAyah = viewModel::seekToAyah,
                onToggleTafsir = viewModel::toggleTafsir,
                onToggleBookmark = { ayah ->
                    readerState.surah?.let { viewModel.toggleBookmark(it, ayah) }
                },
                onToggleAutoScroll = viewModel::toggleAutoScroll,
                onToggleLatin = viewModel::toggleShowLatin,
                onToggleTranslation = viewModel::toggleShowTranslation,
                onArabicFontSizeChange = viewModel::setArabicFontSizeSp,
                onTranslationFontSizeChange = viewModel::setTranslationFontSizeSp,
                onArabicFontChange = viewModel::setArabicFont
            )
        }
    }
}
