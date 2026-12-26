package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Moshaf
import com.example.data.model.Reciter
import com.example.ui.MainUiState
import com.example.ui.ReciterFilter
import com.example.ui.components.F7Icon
import com.example.ui.components.F7Icons
import com.example.ui.components.IllustratedEmptyState
import com.example.ui.components.ReciterAvatar
import com.example.ui.components.ShimmerListSkeleton
import com.example.ui.components.rememberLocalizedContext
import com.example.ui.theme.AppCardShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecitersScreen(
    uiState: MainUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (ReciterFilter) -> Unit,
    onSelectReciter: (Reciter, Moshaf) -> Unit,
    onToggleFavorite: (Reciter) -> Unit,
    onRetry: () -> Unit,
    contentPadding: PaddingValues
) {
    val ctx = rememberLocalizedContext(uiState.settings.language)
    val haptic = LocalHapticFeedback.current
    var moshafPickerReciter by remember { mutableStateOf<Reciter?>(null) }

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
                    text = ctx.getString(R.string.reciters_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                OutlinedTextField(
                    value = uiState.reciterQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text(ctx.getString(R.string.reciters_search_hint)) },
                    leadingIcon = { F7Icon(F7Icons.Search, contentDescription = null, size = 20.dp) },
                    trailingIcon = {
                        if (uiState.reciterQuery.isNotEmpty()) {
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
                        .testTag("reciters_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chips = listOf(
                        ReciterFilter.ALL to ctx.getString(R.string.reciters_filter_all),
                        ReciterFilter.FAVORITES to ctx.getString(R.string.reciters_filter_favorites),
                        ReciterFilter.HAFS to ctx.getString(R.string.reciters_filter_hafs),
                        ReciterFilter.WARSH to ctx.getString(R.string.reciters_filter_warsh)
                    )
                    items(chips) { (filter, label) ->
                        FilterChip(
                            selected = uiState.reciterFilter == filter,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFilterChange(filter)
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            when {
                uiState.isLoadingReciters -> {
                    ShimmerListSkeleton(
                        itemCount = 7,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                uiState.recitersError -> {
                    IllustratedEmptyState(
                        title = ctx.getString(R.string.error_network_title),
                        subtitle = ctx.getString(R.string.error_network_desc),
                        actionLabel = ctx.getString(R.string.action_retry),
                        onAction = onRetry
                    )
                }

                uiState.filteredReciters.isEmpty() -> {
                    IllustratedEmptyState(
                        title = ctx.getString(
                            if (uiState.reciterFilter == ReciterFilter.FAVORITES) {
                                R.string.reciters_empty_fav
                            } else {
                                R.string.reciters_empty
                            }
                        )
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = contentPadding.calculateBottomPadding() + 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.filteredReciters, key = { it.id }) { reciter ->
                            val isSelected = uiState.selectedReciter?.id == reciter.id
                            val primary = reciter.primaryMoshaf
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (reciter.moshafs.size > 1) {
                                            moshafPickerReciter = reciter
                                        } else if (primary != null) {
                                            onSelectReciter(reciter, primary)
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ReciterAvatar(
                                        reciter = reciter,
                                        size = 50.dp,
                                        highlighted = isSelected
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = reciter.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isSelected) {
                                                Spacer(Modifier.width(6.dp))
                                                F7Icon(
                                                    ligature = F7Icons.CheckmarkCircleFill,
                                                    contentDescription = ctx.getString(R.string.reciters_selected),
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    size = 16.dp
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = buildString {
                                                append(reciter.riwayahSummary)
                                                if (primary != null) {
                                                    append(" • ")
                                                    append(ctx.getString(R.string.reciters_surah_count, primary.surahTotal))
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleFavorite(reciter)
                                        }
                                    ) {
                                        F7Icon(
                                            ligature = if (reciter.isFavorite) F7Icons.HeartFill else F7Icons.Heart,
                                            contentDescription = ctx.getString(
                                                if (reciter.isFavorite) R.string.action_unfavorite else R.string.action_favorite
                                            ),
                                            tint = if (reciter.isFavorite) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            size = 21.dp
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

    // Riwayah / Mushaf picker sheet when a reciter has multiple recordings
    moshafPickerReciter?.let { reciter ->
        ModalBottomSheet(
            onDismissRequest = { moshafPickerReciter = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = reciter.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = ctx.getString(R.string.reciters_select_moshaf),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                reciter.moshafs.forEach { moshaf ->
                    val active = uiState.selectedReciter?.id == reciter.id &&
                        uiState.selectedMoshaf?.id == moshaf.id
                    Surface(
                        shape = AppCardShape,
                        color = if (active) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppCardShape)
                            .clickable {
                                onSelectReciter(reciter, moshaf)
                                moshafPickerReciter = null
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = moshaf.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = ctx.getString(R.string.reciters_surah_count, moshaf.surahTotal),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (active) {
                                F7Icon(
                                    ligature = F7Icons.CheckmarkCircleFill,
                                    contentDescription = ctx.getString(R.string.reciters_selected),
                                    tint = MaterialTheme.colorScheme.primary,
                                    size = 22.dp
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
