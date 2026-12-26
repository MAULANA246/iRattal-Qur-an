package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.Moshaf
import com.example.data.model.Reciter
import com.example.ui.MainUiState
import com.example.ui.UnifiedSearchFilter
import com.example.ui.components.CropTopPortraitTransformation
import com.example.ui.components.F7Icon
import com.example.ui.components.F7Icons
import com.example.ui.components.IllustratedEmptyState
import com.example.ui.components.ReciterPhotoResolver
import com.example.ui.components.ShimmerListSkeleton
import com.example.ui.components.rememberLocalizedContext
import com.example.ui.theme.AppCardRadius
import com.example.ui.theme.AppCardShape
import kotlin.math.abs

private val GridFallbackPalette = listOf(
    Color(0xFF0F5C4A),
    Color(0xFF1B4F72),
    Color(0xFF6B4C1E),
    Color(0xFF6A2E35),
    Color(0xFF285943),
    Color(0xFF2D4C6E),
    Color(0xFF5D4363),
    Color(0xFF4A573E)
)

/**
 * Qari Search screen rendered as a clean 2-column grid with filters:
 * Semua | Qari | Hafs | Warsh | Favorit
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedSearchScreen(
    uiState: MainUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (UnifiedSearchFilter) -> Unit,
    onSelectReciter: (Reciter, Moshaf) -> Unit,
    onToggleReciterFavorite: (Reciter) -> Unit,
    onRetryReciters: () -> Unit,
    contentPadding: PaddingValues
) {
    val ctx = rememberLocalizedContext(uiState.settings.language)
    val haptic = LocalHapticFeedback.current
    var moshafPickerReciter by remember { mutableStateOf<Reciter?>(null) }

    val matchingReciters = uiState.searchMatchingReciters
    val reciterRows = remember(matchingReciters) { matchingReciters.chunked(2) }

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
                    text = ctx.getString(R.string.search_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                OutlinedTextField(
                    value = uiState.unifiedSearchQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text(ctx.getString(R.string.search_hint)) },
                    leadingIcon = { F7Icon(F7Icons.Search, contentDescription = null, size = 20.dp) },
                    trailingIcon = {
                        if (uiState.unifiedSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                F7Icon(F7Icons.XmarkCircleFill, contentDescription = ctx.getString(R.string.action_close), size = 19.dp)
                            }
                        }
                    },
                    singleLine = true,
                    shape = AppCardShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unified_search_input")
                )

                // Filter bar: Semua | Hafs | Warsh | Favorit
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        UnifiedSearchFilter.ALL to ctx.getString(R.string.reciters_filter_all),
                        UnifiedSearchFilter.HAFS to ctx.getString(R.string.reciters_filter_hafs),
                        UnifiedSearchFilter.WARSH to ctx.getString(R.string.reciters_filter_warsh),
                        UnifiedSearchFilter.FAVORITES to ctx.getString(R.string.reciters_filter_favorites)
                    ).forEach { (filter, label) ->
                        FilterChip(
                            selected = uiState.unifiedSearchFilter == filter,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFilterChange(filter)
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("search_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            when {
                uiState.isLoadingReciters && matchingReciters.isEmpty() -> {
                    ShimmerListSkeleton(
                        itemCount = 6,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                uiState.recitersError && matchingReciters.isEmpty() -> {
                    IllustratedEmptyState(
                        title = ctx.getString(R.string.error_network_title),
                        subtitle = ctx.getString(R.string.error_network_desc),
                        actionLabel = ctx.getString(R.string.action_retry),
                        onAction = onRetryReciters
                    )
                }

                matchingReciters.isEmpty() -> {
                    IllustratedEmptyState(
                        title = ctx.getString(
                            if (uiState.unifiedSearchFilter == UnifiedSearchFilter.FAVORITES) {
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = reciterRows,
                            key = { row -> "grid_row_${row.joinToString("_") { it.id.toString() }}" }
                        ) { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { reciter ->
                                    val isSelected = uiState.selectedReciter?.id == reciter.id
                                    ReciterGridCard(
                                        reciter = reciter,
                                        isSelected = isSelected,
                                        surahCountText = reciter.primaryMoshaf?.let {
                                            ctx.getString(R.string.reciters_surah_count, it.surahTotal)
                                        },
                                        selectedDesc = ctx.getString(R.string.reciters_selected),
                                        favDesc = ctx.getString(
                                            if (reciter.isFavorite) R.string.action_unfavorite else R.string.action_favorite
                                        ),
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val primary = reciter.primaryMoshaf
                                            if (reciter.moshafs.size > 1) {
                                                moshafPickerReciter = reciter
                                            } else if (primary != null) {
                                                onSelectReciter(reciter, primary)
                                            }
                                        },
                                        onToggleFavorite = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleReciterFavorite(reciter)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    moshafPickerReciter?.let { reciter ->
        ModalBottomSheet(
            onDismissRequest = { moshafPickerReciter = null },
            shape = RoundedCornerShape(topStart = AppCardRadius, topEnd = AppCardRadius),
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

@Composable
private fun ReciterGridCard(
    reciter: Reciter,
    isSelected: Boolean,
    surahCountText: String?,
    selectedDesc: String,
    favDesc: String,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val photoUrl = remember(reciter.id, reciter.name) { ReciterPhotoResolver.resolvePhotoUrl(reciter) }
    val initials = remember(reciter.name) { ReciterPhotoResolver.initials(reciter.name) }
    val bgColor = remember(reciter.id) { GridFallbackPalette[abs(reciter.id) % GridFallbackPalette.size] }
    val imageRequest = remember(photoUrl) {
        ImageRequest.Builder(context)
            .data(photoUrl)
            .allowHardware(false)
            .transformations(CropTopPortraitTransformation(0.72f))
            .crossfade(true)
            .build()
    }

    Surface(
        shape = AppCardShape,
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = AppCardShape
            )
            .clip(AppCardShape)
            .clickable(onClick = onClick)
            .testTag("reciter_grid_card_${reciter.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.08f)
                    .background(bgColor)
            ) {
                SubcomposeAsyncImage(
                    model = imageRequest,
                    contentDescription = reciter.name,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize(),
                    loading = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(bgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 32.sp
                                ),
                                color = Color(0xFFF6E7C4)
                            )
                        }
                    },
                    error = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(bgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 32.sp
                                ),
                                color = Color(0xFFF6E7C4)
                            )
                        }
                    }
                )

                // Active badge top-left
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        F7Icon(
                            ligature = F7Icons.Checkmark,
                            contentDescription = selectedDesc,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            size = 14.dp
                        )
                    }
                }

                // Favorite toggle top-right with 48dp touch target
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("grid_fav_reciter_${reciter.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.42f)),
                        contentAlignment = Alignment.Center
                    ) {
                        F7Icon(
                            ligature = if (reciter.isFavorite) F7Icons.HeartFill else F7Icons.Heart,
                            contentDescription = favDesc,
                            tint = if (reciter.isFavorite) Color(0xFFFFD166) else Color.White,
                            size = 16.dp
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = reciter.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(reciter.riwayahSummary)
                        if (!surahCountText.isNullOrBlank()) {
                            append(" • ")
                            append(surahCountText)
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
