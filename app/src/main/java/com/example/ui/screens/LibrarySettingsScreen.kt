package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.SurahCatalog
import com.example.data.model.AccentPalette
import com.example.data.model.AppLanguage
import com.example.data.model.ArabicFontChoice
import com.example.data.model.AyahBookmarkModel
import com.example.data.model.DownloadStatus
import com.example.data.model.DownloadedSurah
import com.example.data.model.ListeningStatsSummary
import com.example.data.model.PlaybackHistoryItem
import com.example.data.model.PlaylistEntryModel
import com.example.data.model.PlaylistModel
import com.example.data.model.ThemeMode
import com.example.downloads.formatBytes
import com.example.ui.MainUiState
import com.example.ui.components.F7Icon
import com.example.ui.components.F7Icons
import com.example.ui.components.SurahStarBadge
import com.example.ui.components.formatDuration
import com.example.ui.components.rememberLocalizedContext
import com.example.ui.theme.AppCardShape
import com.example.ui.theme.paletteSwatchColor
import com.example.ui.theme.toFontFamily

@Composable
fun LibrarySettingsScreen(
    uiState: MainUiState,
    playlists: List<PlaylistModel> = emptyList(),
    bookmarks: List<AyahBookmarkModel> = emptyList(),
    statsSummary: ListeningStatsSummary = ListeningStatsSummary(),
    onPlayHistory: (PlaybackHistoryItem) -> Unit,
    onClearHistory: () -> Unit,
    onPlayDownload: (DownloadedSurah) -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (String) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onDeleteAllDownloads: () -> Unit,
    onCreatePlaylist: (String) -> Unit = {},
    onDeletePlaylist: (Long) -> Unit = {},
    onPlayPlaylistEntry: (PlaylistEntryModel) -> Unit = {},
    onRemovePlaylistEntry: (Long) -> Unit = {},
    onOpenBookmark: (AyahBookmarkModel) -> Unit = {},
    onDeleteBookmark: (String) -> Unit = {},
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (AccentPalette) -> Unit,
    onArabicFontChange: (ArabicFontChoice) -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit,
    contentPadding: PaddingValues
) {
    val ctx = rememberLocalizedContext(uiState.settings.language)
    val androidContext = LocalContext.current
    val arabicFontFamily = uiState.settings.arabicFont.toFontFamily()
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showSupportPlatform by remember { mutableStateOf<String?>(null) }

    val shareApp: () -> Unit = {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, ctx.getString(R.string.support_share_text))
        }
        androidContext.startActivity(
            Intent.createChooser(shareIntent, ctx.getString(R.string.support_share_app))
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text(
                    text = ctx.getString(R.string.library_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Phase 4: Listening Statistics Card
            item {
                ListeningStatsCard(
                    stats = statsSummary,
                    language = uiState.settings.language
                )
            }

            // Phase 4: My Playlists Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        F7Icon(F7Icons.MusicAlbumsFill, contentDescription = null, tint = MaterialTheme.colorScheme.primary, size = 20.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = ctx.getString(R.string.playlist_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    TextButton(
                        onClick = { showCreatePlaylistDialog = true },
                        modifier = Modifier.testTag("create_playlist_button")
                    ) {
                        F7Icon(F7Icons.Plus, contentDescription = null, size = 16.dp)
                        Spacer(Modifier.width(4.dp))
                        Text(ctx.getString(R.string.playlist_create))
                    }
                }
            }

            if (playlists.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ctx.getString(R.string.playlist_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(playlists, key = { "pl_${it.id}" }) { playlist ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                F7Icon(
                                    ligature = F7Icons.MusicAlbums,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    size = 20.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = ctx.getString(R.string.playlist_count, playlist.entries.size),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeletePlaylist(playlist.id) }) {
                                    F7Icon(
                                        ligature = F7Icons.Trash,
                                        contentDescription = ctx.getString(R.string.downloads_delete),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 18.dp
                                    )
                                }
                            }
                            playlist.entries.forEach { entry ->
                                val surahName = SurahCatalog.byNumber[entry.surahNumber]?.nameLatin
                                    ?: "Surah ${entry.surahNumber}"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                        .clickable { onPlayPlaylistEntry(entry) }
                                        .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SurahStarBadge(number = entry.surahNumber, size = 32.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${entry.surahNumber}. $surahName",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = entry.reciterName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onRemovePlaylistEntry(entry.id) }) {
                                        F7Icon(
                                            ligature = F7Icons.Xmark,
                                            contentDescription = ctx.getString(R.string.action_close),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            size = 15.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Phase 4: Bookmarked Ayahs Section
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    F7Icon(F7Icons.BookmarkFill, contentDescription = null, tint = MaterialTheme.colorScheme.primary, size = 20.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = ctx.getString(R.string.bookmarks_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }

            if (bookmarks.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ctx.getString(R.string.bookmarks_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(bookmarks.take(15), key = { "bm_${it.id}" }) { bm ->
                    Surface(
                        shape = AppCardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppCardShape)
                            .clickable { onOpenBookmark(bm) }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${bm.surahName} • ${ctx.getString(R.string.reader_ayah_label, bm.ayahNumber)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = bm.textArabic,
                                    fontFamily = arabicFontFamily,
                                    fontSize = 18.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (bm.translationSnippet.isNotBlank()) {
                                    Text(
                                        text = bm.translationSnippet,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                F7Icon(
                                    ligature = F7Icons.Trash,
                                    contentDescription = ctx.getString(R.string.downloads_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    size = 18.dp
                                )
                            }
                        }
                    }
                }
            }

            // Phase 2: Offline Downloads Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            F7Icon(F7Icons.TrayArrowDownFill, contentDescription = null, tint = MaterialTheme.colorScheme.primary, size = 21.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = ctx.getString(R.string.downloads_title),
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        if (uiState.downloads.isNotEmpty()) {
                            TextButton(onClick = { showDeleteAllDialog = true }) {
                                F7Icon(F7Icons.Trash, contentDescription = null, size = 16.dp)
                                Spacer(Modifier.width(4.dp))
                                Text(ctx.getString(R.string.downloads_delete_all))
                            }
                        }
                    }

                    // Storage summary card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            F7Icon(F7Icons.ArchiveBoxFill, contentDescription = null, tint = MaterialTheme.colorScheme.primary, size = 20.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = ctx.getString(
                                    R.string.downloads_storage_used,
                                    formatBytes(uiState.totalStorageUsedBytes),
                                    uiState.completedDownloadsCount
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (uiState.downloads.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ctx.getString(R.string.downloads_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(uiState.downloads.take(20), key = { it.id }) { dl ->
                    Surface(
                        shape = AppCardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppCardShape)
                            .clickable(enabled = dl.status == DownloadStatus.COMPLETED) {
                                onPlayDownload(dl)
                            }
                    ) {
                        Column(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SurahStarBadge(number = dl.surahNumber, size = 38.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = dl.surahName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (dl.status == DownloadStatus.COMPLETED) {
                                            F7Icon(
                                                ligature = F7Icons.CheckmarkCircleFill,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                size = 16.dp
                                            )
                                        }
                                    }
                                    val statusLabel = when (dl.status) {
                                        DownloadStatus.QUEUED -> ctx.getString(R.string.downloads_status_queued)
                                        DownloadStatus.DOWNLOADING -> ctx.getString(R.string.downloads_status_downloading, dl.progressPercent)
                                        DownloadStatus.PAUSED -> ctx.getString(R.string.downloads_status_paused, dl.progressPercent)
                                        DownloadStatus.FAILED -> ctx.getString(R.string.downloads_status_failed)
                                        DownloadStatus.COMPLETED -> formatBytes(dl.totalBytes.coerceAtLeast(dl.downloadedBytes))
                                    }
                                    Text(
                                        text = "${dl.reciterName} • $statusLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                when (dl.status) {
                                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                                        IconButton(onClick = { onPauseDownload(dl.id) }) {
                                            F7Icon(F7Icons.PauseFill, contentDescription = ctx.getString(R.string.downloads_pause), size = 18.dp)
                                        }
                                    }
                                    DownloadStatus.PAUSED -> {
                                        IconButton(onClick = { onResumeDownload(dl.id) }) {
                                            F7Icon(F7Icons.PlayFill, contentDescription = ctx.getString(R.string.downloads_resume), tint = MaterialTheme.colorScheme.primary, size = 18.dp)
                                        }
                                    }
                                    DownloadStatus.FAILED -> {
                                        IconButton(onClick = { onResumeDownload(dl.id) }) {
                                            F7Icon(F7Icons.ArrowClockwise, contentDescription = ctx.getString(R.string.action_retry), tint = MaterialTheme.colorScheme.error, size = 18.dp)
                                        }
                                    }
                                    DownloadStatus.COMPLETED -> {}
                                }
                                IconButton(onClick = { onDeleteDownload(dl.id) }) {
                                    F7Icon(
                                        ligature = F7Icons.Trash,
                                        contentDescription = ctx.getString(R.string.downloads_delete),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 18.dp
                                    )
                                }
                            }
                            if (dl.status == DownloadStatus.DOWNLOADING || dl.status == DownloadStatus.PAUSED) {
                                LinearProgressIndicator(
                                    progress = { dl.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp, end = 8.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            }

            // Recent History
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        F7Icon(F7Icons.ClockFill, contentDescription = null, tint = MaterialTheme.colorScheme.primary, size = 20.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = ctx.getString(R.string.library_recent),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    if (uiState.history.isNotEmpty()) {
                        TextButton(onClick = onClearHistory) {
                            F7Icon(F7Icons.Trash, contentDescription = null, size = 16.dp)
                            Spacer(Modifier.width(4.dp))
                            Text(ctx.getString(R.string.library_clear_history))
                        }
                    }
                }
            }

            if (uiState.history.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ctx.getString(R.string.library_no_history),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(uiState.history.take(6), key = { "${it.id}_${it.playedAtMillis}" }) { item ->
                    Surface(
                        shape = AppCardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppCardShape)
                            .clickable { onPlayHistory(item) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SurahStarBadge(number = item.surahNumber, size = 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.surahName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${item.reciterName} • ${formatDuration(item.positionMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            F7Icon(
                                ligature = F7Icons.PlayFill,
                                contentDescription = ctx.getString(R.string.player_play),
                                tint = MaterialTheme.colorScheme.primary,
                                size = 18.dp
                            )
                        }
                    }
                }
            }

            // Settings Header
            item {
                Text(
                    text = ctx.getString(R.string.settings_section),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Theme Mode & Accent Swatches
            item {
                Surface(
                    shape = AppCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            F7Icon(F7Icons.PaintbrushFill, contentDescription = null, tint = MaterialTheme.colorScheme.primary, size = 19.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(ctx.getString(R.string.settings_theme), style = MaterialTheme.typography.titleSmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ThemeMode.SYSTEM to ctx.getString(R.string.settings_theme_system),
                                ThemeMode.LIGHT to ctx.getString(R.string.settings_theme_light),
                                ThemeMode.DARK to ctx.getString(R.string.settings_theme_dark)
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = uiState.settings.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Text(ctx.getString(R.string.settings_accent), style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val palettes = listOf(
                                AccentPalette.EMERALD to ctx.getString(R.string.settings_accent_emerald),
                                AccentPalette.SAPPHIRE to ctx.getString(R.string.settings_accent_sapphire),
                                AccentPalette.AMBER to ctx.getString(R.string.settings_accent_amber),
                                AccentPalette.TERRACOTTA to ctx.getString(R.string.settings_accent_terracotta)
                            )
                            palettes.forEach { (palette, label) ->
                                val selected = uiState.settings.accentPalette == palette
                                val color = paletteSwatchColor(palette)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(AppCardShape)
                                        .clickable { onAccentChange(palette) }
                                        .padding(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                            .border(
                                                width = if (selected) 3.dp else 0.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            F7Icon(
                                                ligature = F7Icons.Checkmark,
                                                contentDescription = label,
                                                tint = Color.White,
                                                size = 18.dp
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            F7Icon(F7Icons.TextformatSize, contentDescription = null, tint = MaterialTheme.colorScheme.primary, size = 19.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(ctx.getString(R.string.arabic_font_title), style = MaterialTheme.typography.titleSmall)
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ArabicFontChoice.entries, key = { it.name }) { choice ->
                                val selected = uiState.settings.arabicFont == choice
                                Surface(
                                    shape = AppCardShape,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .width(126.dp)
                                        .border(
                                            width = if (selected) 1.5.dp else 0.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                            shape = AppCardShape
                                        )
                                        .clip(AppCardShape)
                                        .clickable { onArabicFontChange(choice) }
                                        .testTag("font_choice_${choice.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "بِسْمِ اللّٰهِ",
                                            fontFamily = choice.toFontFamily(),
                                            fontSize = 20.sp,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (uiState.settings.language == AppLanguage.EN) choice.khatLabelEn else choice.khatLabelId,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            F7Icon(F7Icons.Globe, contentDescription = null, tint = MaterialTheme.colorScheme.primary, size = 19.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(ctx.getString(R.string.settings_language), style = MaterialTheme.typography.titleSmall)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = uiState.settings.language == AppLanguage.ID,
                                onClick = { onLanguageChange(AppLanguage.ID) },
                                label = { Text(ctx.getString(R.string.settings_lang_id)) },
                                modifier = Modifier.testTag("lang_id_chip")
                            )
                            FilterChip(
                                selected = uiState.settings.language == AppLanguage.EN,
                                onClick = { onLanguageChange(AppLanguage.EN) },
                                label = { Text(ctx.getString(R.string.settings_lang_en)) },
                                modifier = Modifier.testTag("lang_en_chip")
                            )
                        }
                    }
                }
            }

            // Support / Dukungan Card
            item {
                Surface(
                    shape = AppCardShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            F7Icon(
                                ligature = F7Icons.HeartFill,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                size = 19.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = ctx.getString(R.string.support_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = ctx.getString(R.string.support_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val supportPlatforms = listOf(
                            Triple("Saweria", ctx.getString(R.string.support_saweria_desc), F7Icons.Sparkles),
                            Triple("DANA", ctx.getString(R.string.support_dana_desc), F7Icons.CheckmarkSealFill),
                            Triple("Trakteer", ctx.getString(R.string.support_trakteer_desc), F7Icons.Heart)
                        )
                        supportPlatforms.forEach { (platform, desc, icon) ->
                            Surface(
                                shape = AppCardShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(AppCardShape)
                                    .clickable { showSupportPlatform = platform }
                                    .testTag("support_${platform.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        F7Icon(
                                            ligature = icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            size = 18.dp
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = platform,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    F7Icon(
                                        ligature = F7Icons.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 15.dp
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = shareApp,
                            shape = AppCardShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_share_button")
                        ) {
                            F7Icon(
                                ligature = F7Icons.Globe,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                size = 16.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(ctx.getString(R.string.support_share_app))
                        }

                        Text(
                            text = ctx.getString(R.string.settings_version, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Data Sources & Attribution Card (complete credits)
            item {
                Surface(
                    shape = AppCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            F7Icon(
                                ligature = F7Icons.InfoCircleFill,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                size = 19.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = ctx.getString(R.string.attribution_title),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = ctx.getString(R.string.attribution_full_list),
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text(ctx.getString(R.string.downloads_delete_all)) },
            text = { Text(ctx.getString(R.string.downloads_delete_all_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAllDialog = false
                        onDeleteAllDownloads()
                    }
                ) {
                    Text(ctx.getString(R.string.downloads_delete_all), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text(ctx.getString(R.string.action_close))
                }
            }
        )
    }
    if (showCreatePlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text(ctx.getString(R.string.playlist_create)) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text(ctx.getString(R.string.playlist_name_hint)) },
                    singleLine = true,
                    shape = AppCardShape,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newPlaylistName.trim()
                        if (trimmed.isNotEmpty()) {
                            onCreatePlaylist(trimmed)
                            newPlaylistName = ""
                            showCreatePlaylistDialog = false
                        }
                    },
                    enabled = newPlaylistName.isNotBlank()
                ) {
                    Text(ctx.getString(R.string.playlist_create))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) {
                    Text(ctx.getString(R.string.action_close))
                }
            }
        )
    }
    showSupportPlatform?.let { platform ->
        AlertDialog(
            onDismissRequest = { showSupportPlatform = null },
            title = { Text("${ctx.getString(R.string.support_title)} — $platform") },
            text = { Text(ctx.getString(R.string.support_dialog_body, platform)) },
            confirmButton = {
                Button(
                    onClick = {
                        showSupportPlatform = null
                        shareApp()
                    }
                ) {
                    Text(ctx.getString(R.string.support_share_app))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSupportPlatform = null }) {
                    Text(ctx.getString(R.string.action_close))
                }
            }
        )
    }
}

@Composable
private fun ListeningStatsCard(
    stats: ListeningStatsSummary,
    language: AppLanguage
) {
    val ctx = rememberLocalizedContext(language)
    fun formatStatDuration(seconds: Long): String {
        val totalMin = (seconds / 60L).toInt()
        return if (totalMin >= 60) {
            ctx.getString(R.string.stats_hours_minutes, totalMin / 60, totalMin % 60)
        } else {
            ctx.getString(R.string.stats_minutes, totalMin)
        }
    }

    val maxSec = (stats.last7Days.maxOfOrNull { it.secondsListened } ?: 0L).coerceAtLeast(60L)

    Surface(
        shape = AppCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                F7Icon(F7Icons.Sparkles, contentDescription = null, tint = MaterialTheme.colorScheme.primary, size = 20.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = ctx.getString(R.string.stats_title),
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatMetricItem(ctx.getString(R.string.stats_today), formatStatDuration(stats.todaySeconds))
                StatMetricItem(ctx.getString(R.string.stats_total), formatStatDuration(stats.totalSeconds))
                StatMetricItem(ctx.getString(R.string.stats_surahs), stats.totalSurahsPlayed.toString())
                StatMetricItem(ctx.getString(R.string.stats_streak), "${stats.streakDays}")
            }
            if (stats.last7Days.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    stats.last7Days.forEach { day ->
                        val fraction = (day.secondsListened.toFloat() / maxSec.toFloat()).coerceIn(0.08f, 1f)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .height((34f * fraction).dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        if (day.secondsListened > 0L) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainerHighest
                                    )
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = day.dateKey.takeLast(2),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMetricItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
