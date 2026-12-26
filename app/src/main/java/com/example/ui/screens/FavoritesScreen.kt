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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Moshaf
import com.example.data.model.Reciter
import com.example.data.model.Surah
import com.example.ui.MainUiState
import com.example.ui.components.F7Icon
import com.example.ui.components.F7Icons
import com.example.ui.components.IllustratedEmptyState
import com.example.ui.components.ReciterAvatar
import com.example.ui.components.SurahStarBadge
import com.example.ui.components.rememberLocalizedContext
import com.example.ui.theme.AppCardShape
import com.example.ui.theme.toFontFamily

@Composable
fun FavoritesScreen(
    uiState: MainUiState,
    onSelectReciter: (Reciter, Moshaf) -> Unit,
    onToggleReciterFavorite: (Reciter) -> Unit,
    onPlaySurah: (Surah) -> Unit,
    onToggleSurahFavorite: (Surah) -> Unit,
    onOpenReader: (Surah) -> Unit,
    contentPadding: PaddingValues
) {
    val ctx = rememberLocalizedContext(uiState.settings.language)
    val haptic = LocalHapticFeedback.current
    val arabicFontFamily = uiState.settings.arabicFont.toFontFamily()
    val favReciters = uiState.favoriteReciters
    val favSurahs = uiState.favoriteSurahs

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = ctx.getString(R.string.favorites_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (favReciters.isEmpty() && favSurahs.isEmpty()) {
                item {
                    IllustratedEmptyState(title = ctx.getString(R.string.favorites_empty))
                }
            } else {
                if (favReciters.isNotEmpty()) {
                    item(key = "fav_sec_reciters") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            F7Icon(F7Icons.Person2Fill, contentDescription = null, tint = MaterialTheme.colorScheme.primary, size = 19.dp)
                            Text(
                                text = ctx.getString(R.string.home_favorite_reciters),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    items(favReciters, key = { "fav_reciter_${it.id}" }) { reciter ->
                        val primary = reciter.primaryMoshaf
                        Surface(
                            shape = AppCardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AppCardShape)
                                .clickable(enabled = primary != null) {
                                    if (primary != null) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectReciter(reciter, primary)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ReciterAvatar(reciter = reciter, size = 50.dp, highlighted = uiState.selectedReciter?.id == reciter.id)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = reciter.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = reciter.riwayahSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onToggleReciterFavorite(reciter) }) {
                                    F7Icon(
                                        ligature = F7Icons.HeartFill,
                                        contentDescription = ctx.getString(R.string.action_unfavorite),
                                        tint = MaterialTheme.colorScheme.primary,
                                        size = 21.dp
                                    )
                                }
                            }
                        }
                    }
                }

                if (favSurahs.isNotEmpty()) {
                    item(key = "fav_sec_surahs") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            F7Icon(F7Icons.BookFill, contentDescription = null, tint = MaterialTheme.colorScheme.primary, size = 19.dp)
                            Text(
                                text = ctx.getString(R.string.search_section_surahs),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    items(favSurahs, key = { "fav_surah_${it.number}" }) { surah ->
                        Surface(
                            shape = AppCardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AppCardShape)
                                .clickable(enabled = uiState.selectedReciter != null) {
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
                                    Text(
                                        text = surah.nameLatin,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val rev = ctx.getString(
                                        if (surah.isMakkiyah) R.string.surahs_makkiyah else R.string.surahs_madaniyah
                                    )
                                    Text(
                                        text = "${surah.meaning(uiState.settings.language)} • $rev",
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
                                IconButton(onClick = { onOpenReader(surah) }) {
                                    F7Icon(
                                        ligature = F7Icons.Book,
                                        contentDescription = ctx.getString(R.string.reader_open_button),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 19.dp
                                    )
                                }
                                IconButton(onClick = { onToggleSurahFavorite(surah) }) {
                                    F7Icon(
                                        ligature = F7Icons.HeartFill,
                                        contentDescription = ctx.getString(R.string.action_unfavorite),
                                        tint = MaterialTheme.colorScheme.primary,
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
