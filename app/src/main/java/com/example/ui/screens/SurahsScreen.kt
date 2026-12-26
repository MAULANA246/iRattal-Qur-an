package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DownloadStatus
import com.example.data.model.Surah
import com.example.ui.MainUiState
import com.example.ui.SurahFilter
import com.example.ui.components.F7Icon
import com.example.ui.components.F7Icons
import com.example.ui.components.IllustratedEmptyState
import com.example.ui.components.ReciterAvatar
import com.example.ui.components.SurahStarBadge
import com.example.ui.components.rememberLocalizedContext
import com.example.ui.theme.toFontFamily

@Composable
fun SurahsScreen(
    uiState: MainUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SurahFilter) -> Unit,
    onPlaySurah: (Surah) -> Unit,
    onToggleFavorite: (Surah) -> Unit,
    onDownloadSurah: (Surah) -> Unit,
    onDownloadAll: () -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (String) -> Unit,
    onOpenReader: (Surah) -> Unit = {},
    onChangeReciterClick: () -> Unit = {},
    contentPadding: PaddingValues
) {
    val ctx = rememberLocalizedContext(uiState.settings.language)
    val haptic = LocalHapticFeedback.current
    val arabicFontFamily = uiState.settings.arabicFont.toFontFamily()
    val available = uiState.availableSurahSet
    val activeReciterId = uiState.selectedReciter?.id ?: -1
    val activeMoshafId = uiState.selectedMoshaf?.id ?: -1

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(top = contentPadding.calculateTopPadding())
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = ctx.getString(R.string.surahs_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                uiState.selectedReciter?.let { reciter ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onChangeReciterClick)
                            ) {
                                ReciterAvatar(
                                    reciter = reciter,
                                    size = 44.dp,
                                    highlighted = true
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = reciter.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(uiState.selectedMoshaf?.name ?: reciter.riwayahSummary)
                                            uiState.selectedMoshaf?.let {
                                                append(" • ")
                                                append(ctx.getString(R.string.reciters_surah_count, it.surahTotal))
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onDownloadAll()
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("download_all_surahs_button")
                                ) {
                                    F7Icon(
                                        ligature = F7Icons.CloudDownloadFill,
                                        contentDescription = null,
                                        size = 18.dp
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(ctx.getString(R.string.downloads_all_surahs))
                                }
                                TextButton(onClick = onChangeReciterClick) {
                                    F7Icon(
                                        ligature = F7Icons.ArrowLeftRight,
                                        contentDescription = ctx.getString(R.string.home_change_reciter),
                                        size = 17.dp
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(ctx.getString(R.string.home_change_reciter))
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.surahQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text(ctx.getString(R.string.surahs_search_hint)) },
                    leadingIcon = { F7Icon(F7Icons.Search, contentDescription = null, size = 20.dp) },
                    trailingIcon = {
                        if (uiState.surahQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                F7Icon(F7Icons.XmarkCircleFill, contentDescription = ctx.getString(R.string.action_close), size = 19.dp)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("surahs_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chips = listOf(
                        SurahFilter.ALL to ctx.getString(R.string.surahs_filter_all),
                        SurahFilter.MAKKIYAH to ctx.getString(R.string.surahs_filter_makkiyah),
                        SurahFilter.MADANIYAH to ctx.getString(R.string.surahs_filter_madaniyah),
                        SurahFilter.FAVORITES to ctx.getString(R.string.surahs_filter_favorites)
                    )
                    items(chips) { (filter, label) ->
                        FilterChip(
                            selected = uiState.surahFilter == filter,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFilterChange(filter)
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (uiState.filteredSurahs.isEmpty()) {
                IllustratedEmptyState(
                    title = ctx.getString(
                        if (uiState.surahFilter == SurahFilter.FAVORITES) {
                            R.string.surahs_empty_fav
                        } else {
                            R.string.surahs_empty
                        }
                    )
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = contentPadding.calculateBottomPadding() + 24.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.filteredSurahs, key = { it.number }) { surah ->
                        val isAvailable = available.isEmpty() || available.contains(surah.number)
                        val isCurrent = uiState.playerState.currentSurah?.number == surah.number
                        val dl = uiState.downloadFor(activeReciterId, activeMoshafId, surah.number)

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (isAvailable) 1f else 0.52f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(enabled = isAvailable && uiState.selectedReciter != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPlaySurah(surah)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SurahStarBadge(number = surah.number)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = surah.nameLatin,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isCurrent && uiState.playerState.isPlaying) {
                                            Spacer(Modifier.width(6.dp))
                                            F7Icon(
                                                ligature = F7Icons.Waveform,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                size = 16.dp
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isAvailable) {
                                            val rev = ctx.getString(
                                                if (surah.isMakkiyah) R.string.surahs_makkiyah else R.string.surahs_madaniyah
                                            )
                                            "${surah.meaning(uiState.settings.language)} • $rev"
                                        } else {
                                            ctx.getString(R.string.surahs_unavailable)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = surah.nameArabic,
                                    fontFamily = arabicFontFamily,
                                    fontSize = 19.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                // Read Ayah Text / Tafsir button (Phase 3)
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenReader(surah)
                                    },
                                    modifier = Modifier.testTag("read_surah_${surah.number}")
                                ) {
                                    F7Icon(
                                        ligature = F7Icons.Book,
                                        contentDescription = ctx.getString(R.string.reader_open_button),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 19.dp
                                    )
                                }
                                // Download status / button
                                if (isAvailable && uiState.selectedReciter != null) {
                                    when (dl?.status) {
                                        DownloadStatus.COMPLETED -> {
                                            Box(
                                                modifier = Modifier.size(48.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                F7Icon(
                                                    ligature = F7Icons.CheckmarkCircleFill,
                                                    contentDescription = ctx.getString(R.string.downloads_status_offline),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    size = 20.dp
                                                )
                                            }
                                        }

                                        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                                            IconButton(onClick = { onPauseDownload(dl.id) }) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    CircularProgressIndicator(
                                                        progress = { dl.progress.coerceAtLeast(0.08f) },
                                                        modifier = Modifier.size(26.dp),
                                                        strokeWidth = 2.6.dp
                                                    )
                                                    F7Icon(
                                                        ligature = F7Icons.PauseFill,
                                                        contentDescription = ctx.getString(R.string.downloads_pause),
                                                        size = 12.dp
                                                    )
                                                }
                                            }
                                        }

                                        DownloadStatus.PAUSED -> {
                                            IconButton(onClick = { onResumeDownload(dl.id) }) {
                                                F7Icon(
                                                    ligature = F7Icons.PlayFill,
                                                    contentDescription = ctx.getString(R.string.downloads_resume),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    size = 18.dp
                                                )
                                            }
                                        }

                                        else -> {
                                            IconButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onDownloadSurah(surah)
                                                }
                                            ) {
                                                F7Icon(
                                                    ligature = F7Icons.ArrowDownCircle,
                                                    contentDescription = ctx.getString(R.string.downloads_download),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    size = 20.dp
                                                )
                                            }
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleFavorite(surah)
                                    }
                                ) {
                                    F7Icon(
                                        ligature = if (surah.isFavorite) F7Icons.HeartFill else F7Icons.Heart,
                                        contentDescription = ctx.getString(
                                            if (surah.isFavorite) R.string.action_unfavorite else R.string.action_favorite
                                        ),
                                        tint = if (surah.isFavorite) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 20.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
