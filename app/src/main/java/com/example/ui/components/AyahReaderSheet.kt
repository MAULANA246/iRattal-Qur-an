package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.ArabicFontChoice
import com.example.data.model.AyahItem
import com.example.data.model.ReaderUiState
import com.example.ui.theme.AppCardShape
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.toFontFamily

@Composable
fun AyahReaderOverlay(
    readerState: ReaderUiState,
    settings: AppSettings,
    isCurrentPlayingSurah: Boolean,
    bookmarkedIds: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onSeekToAyah: (AyahItem) -> Unit,
    onToggleTafsir: (Int) -> Unit,
    onToggleBookmark: (AyahItem) -> Unit = {},
    onToggleAutoScroll: () -> Unit,
    onToggleLatin: () -> Unit,
    onToggleTranslation: () -> Unit,
    onArabicFontSizeChange: (Float) -> Unit,
    onTranslationFontSizeChange: (Float) -> Unit,
    onArabicFontChange: (ArabicFontChoice) -> Unit = {}
) {
    AnimatedVisibility(
        visible = readerState.isOpen && readerState.surah != null,
        enter = slideInVertically(tween(280)) { it } + fadeIn(tween(200)),
        exit = slideOutVertically(tween(240)) { it } + fadeOut(tween(180))
    ) {
        val surah = readerState.surah ?: return@AnimatedVisibility
        val ctx = rememberLocalizedContext(settings.language)
        val haptic = LocalHapticFeedback.current
        val listState = rememberLazyListState()
        val arabicFontFamily = settings.arabicFont.toFontFamily()
        var showFontPanel by remember { mutableStateOf(false) }

        BackHandler(enabled = readerState.isOpen) { onDismiss() }

        // Smooth auto-scroll to active ayah when reader opens or playback advances
        LaunchedEffect(
            readerState.isOpen,
            readerState.activeAyahNumber,
            readerState.autoScrollEnabled,
            readerState.ayahs.size,
            isCurrentPlayingSurah
        ) {
            if (!readerState.isOpen || !readerState.autoScrollEnabled || !isCurrentPlayingSurah || readerState.ayahs.isEmpty()) {
                return@LaunchedEffect
            }
            val idx = readerState.ayahs.indexOfFirst { it.ayahNumber == readerState.activeAyahNumber }
            if (idx >= 0) {
                val headerOffset = if (surah.number != 1 && surah.number != 9) 1 else 0
                runCatching { listState.animateScrollToItem((idx + headerOffset).coerceAtLeast(0)) }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("ayah_reader_overlay"),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("reader_close_button")
                    ) {
                        F7Icon(
                            ligature = F7Icons.ChevronDown,
                            contentDescription = ctx.getString(R.string.action_close),
                            size = 24.dp,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${surah.number}. ${surah.nameLatin}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = surah.nameArabic,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = arabicFontFamily,
                                    fontSize = 14.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                            Text(
                                text = if (readerState.hasExactTimings) {
                                    ctx.getString(R.string.reader_sync_exact)
                                } else {
                                    ctx.getString(R.string.reader_sync_estimated)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (readerState.hasExactTimings) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    IconButton(
                        onClick = { showFontPanel = !showFontPanel },
                        modifier = Modifier.testTag("reader_font_button")
                    ) {
                        F7Icon(
                            ligature = F7Icons.TextformatSize,
                            contentDescription = ctx.getString(R.string.reader_font_size),
                            size = 22.dp,
                            tint = if (showFontPanel) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                // Quick Toggle Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = settings.showTranslation,
                        onClick = onToggleTranslation,
                        label = {
                            Text(
                                text = ctx.getString(R.string.reader_show_translation),
                                maxLines = 1
                            )
                        },
                        leadingIcon = if (settings.showTranslation) {
                            {
                                F7Icon(
                                    ligature = F7Icons.Checkmark,
                                    contentDescription = null,
                                    size = 15.dp
                                )
                            }
                        } else null
                    )
                    FilterChip(
                        selected = settings.showLatinText,
                        onClick = onToggleLatin,
                        label = {
                            Text(
                                text = ctx.getString(R.string.reader_show_latin),
                                maxLines = 1
                            )
                        },
                        leadingIcon = if (settings.showLatinText) {
                            {
                                F7Icon(
                                    ligature = F7Icons.Checkmark,
                                    contentDescription = null,
                                    size = 15.dp
                                )
                            }
                        } else null
                    )
                    FilterChip(
                        selected = readerState.autoScrollEnabled,
                        onClick = onToggleAutoScroll,
                        label = {
                            Text(
                                text = ctx.getString(R.string.reader_auto_scroll),
                                maxLines = 1
                            )
                        },
                        leadingIcon = {
                            F7Icon(
                                ligature = F7Icons.Waveform,
                                contentDescription = null,
                                size = 15.dp
                            )
                        }
                    )
                }

                // Collapsible Font Size Adjustment Panel
                AnimatedVisibility(visible = showFontPanel) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = ctx.getString(R.string.reader_arabic_size, settings.arabicFontSizeSp.toInt()),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Slider(
                                value = settings.arabicFontSizeSp,
                                onValueChange = onArabicFontSizeChange,
                                valueRange = 18f..40f,
                                modifier = Modifier.testTag("arabic_font_slider")
                            )
                            Text(
                                text = ctx.getString(R.string.reader_translation_size, settings.translationFontSizeSp.toInt()),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Slider(
                                value = settings.translationFontSizeSp,
                                onValueChange = onTranslationFontSizeChange,
                                valueRange = 12f..22f,
                                modifier = Modifier.testTag("translation_font_slider")
                            )
                            Text(
                                text = ctx.getString(R.string.arabic_font_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ArabicFontChoice.entries, key = { it.name }) { choice ->
                                    val selected = settings.arabicFont == choice
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onArabicFontChange(choice) },
                                        label = {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = "بِسْمِ اللّٰهِ",
                                                    fontFamily = choice.toFontFamily(),
                                                    fontSize = 20.sp,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = if (settings.language == AppLanguage.EN) choice.khatLabelEn else choice.khatLabelId,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Body
                when {
                    readerState.isLoading && readerState.ayahs.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = ctx.getString(R.string.reader_loading),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                ShimmerListSkeleton(itemCount = 6)
                            }
                        }
                    }

                    readerState.error && readerState.ayahs.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                F7Icon(
                                    ligature = F7Icons.ExclamationCircle,
                                    contentDescription = null,
                                    size = 44.dp,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = ctx.getString(R.string.reader_error),
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Button(onClick = onRetry) {
                                    Text(ctx.getString(R.string.action_retry))
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = 36.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Bismillah Header (except Al-Fatihah & At-Tawbah)
                            if (surah.number != 1 && surah.number != 9) {
                                item(key = "bismillah_header") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ",
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontFamily = arabicFontFamily,
                                                fontSize = (settings.arabicFontSizeSp + 2f).sp,
                                                lineHeight = (settings.arabicFontSizeSp * 1.9f).sp
                                            ),
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = ctx.getString(R.string.reader_tap_seek_hint),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            itemsIndexed(
                                items = readerState.ayahs,
                                key = { _, ayah -> "${ayah.surahNumber}_${ayah.ayahNumber}" }
                            ) { _, ayah ->
                                val isActive = isCurrentPlayingSurah && readerState.activeAyahNumber == ayah.ayahNumber
                                val isTafsirOpen = readerState.expandedTafsirAyah == ayah.ayahNumber
                                val isBookmarked = bookmarkedIds.contains("${ayah.surahNumber}_${ayah.ayahNumber}")
                                AyahCard(
                                    ayah = ayah,
                                    language = settings.language,
                                    arabicFontFamily = arabicFontFamily,
                                    arabicFontSizeSp = settings.arabicFontSizeSp,
                                    translationFontSizeSp = settings.translationFontSizeSp,
                                    showLatin = settings.showLatinText,
                                    showTranslation = settings.showTranslation,
                                    isHighlighted = isActive,
                                    isTafsirExpanded = isTafsirOpen,
                                    isBookmarked = isBookmarked,
                                    onTapAyah = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSeekToAyah(ayah)
                                    },
                                    onToggleTafsir = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleTafsir(ayah.ayahNumber)
                                    },
                                    onToggleBookmark = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleBookmark(ayah)
                                    }
                                )
                            }

                            // Attribution Footer
                            item(key = "reader_attribution") {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = AppCardShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        F7Icon(
                                            ligature = F7Icons.InfoCircle,
                                            contentDescription = null,
                                            size = 18.dp,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = ctx.getString(R.string.reader_tafsir_source),
                                            style = MaterialTheme.typography.bodySmall,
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
    }
}

@Composable
private fun AyahCard(
    ayah: AyahItem,
    language: AppLanguage,
    arabicFontFamily: androidx.compose.ui.text.font.FontFamily,
    arabicFontSizeSp: Float,
    translationFontSizeSp: Float,
    showLatin: Boolean,
    showTranslation: Boolean,
    isHighlighted: Boolean,
    isTafsirExpanded: Boolean,
    isBookmarked: Boolean,
    onTapAyah: () -> Unit,
    onToggleTafsir: () -> Unit,
    onToggleBookmark: () -> Unit
) {
    val ctx = rememberLocalizedContext(language)
    val bgColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(250),
        label = "ayah_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        animationSpec = tween(250),
        label = "ayah_border"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .border(if (isHighlighted) 1.5.dp else 0.dp, borderColor, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onTapAyah)
            .testTag("ayah_card_${ayah.ayahNumber}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top bar inside card: Ayah number badge + active waveform + Tafsir toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            if (isHighlighted) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ayah.ayahNumber.toString(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isHighlighted) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface
                    )
                }

                if (isHighlighted) {
                    Spacer(Modifier.width(8.dp))
                    F7Icon(
                        ligature = F7Icons.Waveform,
                        contentDescription = null,
                        size = 16.dp,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(Modifier.weight(1f))

                IconButton(
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("bookmark_toggle_${ayah.ayahNumber}")
                ) {
                    F7Icon(
                        ligature = if (isBookmarked) F7Icons.BookmarkFill else F7Icons.Bookmark,
                        contentDescription = ctx.getString(R.string.bookmarks_title),
                        size = 18.dp,
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Tafsir chip button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (isTafsirExpanded) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .clickable(onClick = onToggleTafsir)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("tafsir_toggle_${ayah.ayahNumber}")
                ) {
                    F7Icon(
                        ligature = if (isTafsirExpanded) F7Icons.BookFill else F7Icons.DocText,
                        contentDescription = null,
                        size = 14.dp,
                        tint = if (isTafsirExpanded) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = ctx.getString(if (isTafsirExpanded) R.string.reader_tafsir_hide else R.string.reader_tafsir),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isTafsirExpanded) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Arabic text (RTL)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = ayah.textArabic,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = arabicFontFamily,
                        fontSize = arabicFontSizeSp.sp,
                        lineHeight = (arabicFontSizeSp * 1.95f).sp,
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Optional Latin transliteration
            if (showLatin && ayah.textLatin.isNotBlank()) {
                Text(
                    text = ayah.textLatin,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = (translationFontSizeSp - 0.5f).coerceAtLeast(11f).sp,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Optional translation (Indonesian Kemenag RI or English Sahih International)
            if (showTranslation) {
                val translated = ayah.translation(language)
                if (translated.isNotBlank()) {
                    Text(
                        text = translated,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = translationFontSizeSp.sp,
                            lineHeight = (translationFontSizeSp * 1.55f).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Expandable Tafsir Kemenag RI
            AnimatedVisibility(
                visible = isTafsirExpanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .clip(AppCardShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        F7Icon(
                            ligature = F7Icons.Lightbulb,
                            contentDescription = null,
                            size = 15.dp,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${ctx.getString(R.string.reader_tafsir)} • ${ctx.getString(R.string.reader_ayah_label, ayah.ayahNumber)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = if (ayah.tafsirId.isNotBlank()) ayah.tafsirId
                        else ctx.getString(R.string.reader_tafsir_unavailable),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = translationFontSizeSp.coerceAtMost(16f).sp,
                            lineHeight = (translationFontSizeSp.coerceAtMost(16f) * 1.6f).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
