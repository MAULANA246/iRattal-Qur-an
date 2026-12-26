package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SurahCatalog
import com.example.data.model.PlaybackHistoryItem
import com.example.data.model.Reciter
import com.example.data.model.Surah
import com.example.ui.MainUiState
import com.example.ui.components.F7Icon
import com.example.ui.components.F7Icons
import com.example.ui.components.ReciterAvatar
import com.example.ui.components.ShimmerListSkeleton
import com.example.ui.components.SurahStarBadge
import com.example.ui.components.formatDuration
import com.example.ui.components.rememberLocalizedContext
import com.example.ui.theme.AppCardShape
import com.example.ui.theme.toFontFamily

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onResumeClick: () -> Unit,
    onPlayHistoryItem: (PlaybackHistoryItem) -> Unit,
    onPlaySurah: (Surah) -> Unit,
    onSelectReciter: (Reciter) -> Unit,
    onOpenRecitersTab: () -> Unit,
    onOpenSurahsTab: () -> Unit,
    onRetryReciters: () -> Unit,
    contentPadding: PaddingValues
) {
    val ctx = rememberLocalizedContext(uiState.settings.language)
    val haptic = LocalHapticFeedback.current
    val arabicFontFamily = uiState.settings.arabicFont.toFontFamily()
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_sanctuary)
    } else null

    // Always resolve Continue Listening from the ACTUAL unfinished / last played track & reciter
    val latestUnfinished = uiState.unfinishedSessions.firstOrNull()
    val heroSurah = if (uiState.playerState.isPlaying) {
        uiState.playerState.currentSurah
    } else {
        latestUnfinished?.let { SurahCatalog.byNumber[it.surahNumber] }
            ?: uiState.playerState.currentSurah
            ?: SurahCatalog.byNumber[uiState.settings.lastSurahNumber]
    } ?: uiState.surahs.first()

    val heroReciter: Reciter? = if (uiState.playerState.isPlaying) {
        uiState.playerState.currentReciter
    } else {
        latestUnfinished?.let { item -> uiState.reciters.find { it.id == item.reciterId } }
            ?: uiState.playerState.currentReciter
            ?: uiState.reciters.find { it.id == uiState.settings.lastReciterId }
            ?: uiState.selectedReciter
    }

    val heroReciterName = if (uiState.playerState.isPlaying) {
        uiState.playerState.currentReciter?.name
    } else {
        latestUnfinished?.reciterName
            ?: heroReciter?.name
    } ?: ctx.getString(R.string.home_subtitle)

    val heroPos = if (uiState.playerState.isPlaying) {
        uiState.playerState.positionMs
    } else {
        latestUnfinished?.positionMs
            ?: if (uiState.playerState.positionMs > 0L) uiState.playerState.positionMs
            else uiState.settings.lastPositionMs
    }
    val heroDur = if (uiState.playerState.isPlaying) {
        uiState.playerState.durationMs
    } else {
        latestUnfinished?.durationMs
            ?: if (uiState.playerState.durationMs > 0L) uiState.playerState.durationMs
            else uiState.settings.lastDurationMs
    }
    val progress = if (heroDur > 0L) (heroPos.toFloat() / heroDur.toFloat()).coerceIn(0f, 1f) else 0f

    // Other unfinished sessions (different surah/reciter than hero)
    val otherUnfinished = remember(uiState.unfinishedSessions, heroSurah.number, heroReciter?.id) {
        uiState.unfinishedSessions
            .distinctBy { Triple(it.surahNumber, it.reciterId, it.moshafId) }
            .filter { item ->
                item.surahNumber != heroSurah.number || item.reciterId != (heroReciter?.id ?: -1)
            }
    }

    val featuredSurahs = remember(uiState.surahs) {
        SurahCatalog.featuredNumbers.mapNotNull { num -> uiState.surahs.find { it.number == num } }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Top Branding & Change Reciter chip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ctx.getString(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = ctx.getString(R.string.app_tagline),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .testTag("home_change_reciter_chip")
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenRecitersTab)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            F7Icon(
                                ligature = F7Icons.ArrowLeftRight,
                                contentDescription = ctx.getString(R.string.home_change_reciter),
                                tint = MaterialTheme.colorScheme.primary,
                                size = 17.dp
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = ctx.getString(R.string.home_change_reciter),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Hero Sanctuary Banner with Continue Listening (exact matching reciter!)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9.2f)
                        .clip(AppCardShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onResumeClick()
                        }
                ) {
                    AsyncImage(
                        model = R.drawable.img_hero_sanctuary,
                        contentDescription = ctx.getString(R.string.home_greeting),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEA0A362C),
                                        Color(0xBE0E4739),
                                        Color(0x5A12382E)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = ctx.getString(R.string.home_continue_listening),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFDF5E3),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (uiState.playerState.isPlaying) {
                                F7Icon(
                                    ligature = F7Icons.Waveform,
                                    contentDescription = null,
                                    tint = Color(0xFFE7C477),
                                    size = 17.dp
                                )
                            }
                        }

                        Column {
                            Text(
                                text = heroSurah.nameArabic,
                                fontFamily = arabicFontFamily,
                                fontSize = 26.sp,
                                color = Color(0xFFF7E2B2)
                            )
                            Text(
                                text = "${heroSurah.number}. ${heroSurah.nameLatin}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                heroReciter?.let { r ->
                                    ReciterAvatar(
                                        reciter = r,
                                        size = 24.dp,
                                        highlighted = false
                                    )
                                }
                                Text(
                                    text = heroReciterName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.92f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (heroDur > 0L) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = Color(0xFFE7C477),
                                    trackColor = Color.White.copy(alpha = 0.25f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (heroDur > 0L) {
                                        "${formatDuration(heroPos)} / ${formatDuration(heroDur)}"
                                    } else {
                                        ctx.getString(R.string.home_last_played)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onResumeClick()
                                    },
                                    enabled = heroReciter != null || uiState.selectedReciter != null,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE2BA6B),
                                        contentColor = Color(0xFF1A2823)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("home_resume_button")
                                ) {
                                    F7Icon(
                                        ligature = if (uiState.playerState.isPlaying) F7Icons.PauseFill else F7Icons.PlayFill,
                                        contentDescription = null,
                                        tint = Color(0xFF1A2823),
                                        size = 16.dp
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (uiState.playerState.isPlaying) {
                                            ctx.getString(R.string.player_pause)
                                        } else {
                                            ctx.getString(R.string.home_resume)
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Other Unfinished Surahs / Qaris strip (when switching before finishing)
            if (otherUnfinished.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = ctx.getString(R.string.home_unfinished_others),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(otherUnfinished, key = { it.id }) { item ->
                                val itemReciter = uiState.reciters.find { it.id == item.reciterId }
                                val remainingMs = (item.durationMs - item.positionMs).coerceAtLeast(0L)
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .width(232.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPlayHistoryItem(item)
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (itemReciter != null) {
                                                ReciterAvatar(reciter = itemReciter, size = 38.dp)
                                            } else {
                                                SurahStarBadge(number = item.surahNumber, size = 38.dp)
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${item.surahNumber}. ${item.surahName}",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = item.reciterName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (item.durationMs > 0L) {
                                            LinearProgressIndicator(
                                                progress = { item.progressFraction },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(3.dp)
                                                    .clip(RoundedCornerShape(4.dp)),
                                                color = MaterialTheme.colorScheme.primary,
                                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                            )
                                            Text(
                                                text = "${formatDuration(item.positionMs)} • ${ctx.getString(R.string.home_remaining, formatDuration(remainingMs))}",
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
            }

            // Network error banner if reciters couldn't be fetched yet
            if (uiState.recitersError) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ctx.getString(R.string.error_network_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = ctx.getString(R.string.error_network_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            TextButton(onClick = onRetryReciters) {
                                F7Icon(F7Icons.ArrowClockwise, contentDescription = null, size = 16.dp)
                                Spacer(Modifier.width(4.dp))
                                Text(ctx.getString(R.string.action_retry))
                            }
                        }
                    }
                }
            }

            // Favorite Reciters Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = ctx.getString(R.string.home_favorite_reciters),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TextButton(onClick = onOpenRecitersTab) {
                            Text(ctx.getString(R.string.home_see_all))
                        }
                    }

                    if (uiState.isLoadingReciters) {
                        ShimmerListSkeleton(itemCount = 2)
                    } else {
                        val showcase = if (uiState.favoriteReciters.isNotEmpty()) {
                            uiState.favoriteReciters
                        } else {
                            uiState.reciters.take(8)
                        }
                        if (showcase.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = AppCardShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = ctx.getString(R.string.home_no_fav_reciters),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(showcase, key = { it.id }) { reciter ->
                                    val isSelected = uiState.selectedReciter?.id == reciter.id
                                    ReciterQuickCard(
                                        reciter = reciter,
                                        isSelected = isSelected,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectReciter(reciter)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Featured Surahs Horizontal Row (matching Qari Favorit style!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = ctx.getString(R.string.home_recommended_surahs),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        TextButton(onClick = onOpenSurahsTab) {
                            Text(ctx.getString(R.string.home_see_all))
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(featuredSurahs, key = { it.number }) { surah ->
                            val isCurrent = uiState.playerState.currentSurah?.number == surah.number
                            val isPlaying = isCurrent && uiState.playerState.isPlaying
                            FeaturedSurahQuickCard(
                                surah = surah,
                                arabicFontFamily = arabicFontFamily,
                                subtitle = "${surah.meaning(uiState.settings.language)} • ${ctx.getString(R.string.surahs_ayahs, surah.ayahCount)}",
                                isCurrent = isCurrent,
                                isPlaying = isPlaying,
                                playContentDesc = ctx.getString(R.string.player_play),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPlaySurah(surah)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedSurahQuickCard(
    surah: Surah,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    subtitle: String,
    isCurrent: Boolean,
    isPlaying: Boolean,
    playContentDesc: String,
    onClick: () -> Unit
) {
    Surface(
        shape = AppCardShape,
        color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = if (isCurrent) 3.dp else 0.dp,
        modifier = Modifier
            .width(152.dp)
            .clip(AppCardShape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SurahStarBadge(number = surah.number, size = 44.dp)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaying) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHighest
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    F7Icon(
                        ligature = if (isPlaying) F7Icons.PauseFill else F7Icons.PlayFill,
                        contentDescription = playContentDesc,
                        tint = if (isPlaying) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                        size = 16.dp
                    )
                }
            }
            Column {
                Text(
                    text = surah.nameArabic,
                    fontFamily = arabicFontFamily,
                    fontSize = 20.sp,
                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = surah.nameLatin,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ReciterQuickCard(
    reciter: Reciter,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = AppCardShape,
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = if (isSelected) 3.dp else 0.dp,
        modifier = Modifier
            .width(152.dp)
            .clip(AppCardShape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ReciterAvatar(
                reciter = reciter,
                size = 50.dp,
                highlighted = isSelected
            )
            Column {
                Text(
                    text = reciter.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = reciter.riwayahSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
