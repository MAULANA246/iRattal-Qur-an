package com.example.ui.components

import android.content.Context
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.ArabicFontChoice
import com.example.data.model.DownloadStatus
import com.example.data.model.DownloadedSurah
import com.example.data.model.PlaylistModel
import com.example.data.model.RepeatMode as PlayerRepeatMode
import com.example.data.model.Surah
import com.example.player.PlayerUiState
import com.example.ui.theme.AppCardRadius
import com.example.ui.theme.AppCardShape
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.toFontFamily

private val PlayerSurfaceDark = Color(0xFF282726)
private val PlayerGlassPillDark = Color(0xFF3A3937)
private val PlayerMutedTextDark = Color(0xFFBDBAB5)
private val PlayerGoldAccent = Color(0xFFE7B14A)

@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    language: AppLanguage,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = rememberLocalizedContext(language)
    val surah = playerState.currentSurah ?: return
    val progress = if (playerState.durationMs > 0L) {
        (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    var dragAccum by remember { mutableFloatStateOf(0f) }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_player_art)
    } else null

    Surface(
        shape = AppCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(AppCardShape)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onVerticalDrag = { _, delta ->
                        dragAccum += delta
                        if (dragAccum < -40f) {
                            dragAccum = 0f
                            onExpand()
                        }
                    }
                )
            }
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar")
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                playerState.currentReciter?.let { reciter ->
                    ReciterAvatar(
                        reciter = reciter,
                        size = 44.dp,
                        highlighted = playerState.isPlaying
                    )
                } ?: AsyncImage(
                    model = R.drawable.img_player_art,
                    contentDescription = surah.nameLatin,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(AppCardShape)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${surah.number}. ${surah.nameLatin}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (playerState.isBuffering) {
                            ctx.getString(R.string.player_buffering)
                        } else {
                            playerState.currentReciter?.name ?: surah.meaning(language)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_player_play_pause")
                ) {
                    if (playerState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.4.dp
                        )
                    } else {
                        F7Icon(
                            ligature = if (playerState.isPlaying) F7Icons.PauseFill else F7Icons.PlayFill,
                            contentDescription = ctx.getString(
                                if (playerState.isPlaying) R.string.player_pause else R.string.player_play
                            ),
                            tint = MaterialTheme.colorScheme.primary,
                            size = 26.dp
                        )
                    }
                }
                IconButton(onClick = onNext) {
                    F7Icon(
                        ligature = F7Icons.ForwardEndFill,
                        contentDescription = ctx.getString(R.string.player_next),
                        tint = MaterialTheme.colorScheme.onSurface,
                        size = 22.dp
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullPlayerOverlay(
    visible: Boolean,
    selectedTab: AppTab,
    playerState: PlayerUiState,
    surahWithFav: Surah?,
    allSurahs: List<Surah>,
    language: AppLanguage,
    arabicFont: ArabicFontChoice = ArabicFontChoice.AMIRI,
    playlists: List<PlaylistModel> = emptyList(),
    currentDownload: DownloadedSurah? = null,
    liveAyahArabic: String = "",
    onOpenReader: () -> Unit,
    onViewReciter: () -> Unit = {},
    onDownloadCurrentSurah: () -> Unit = {},
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSleepMinutes: (Int) -> Unit,
    onSleepEndOfSurah: () -> Unit,
    onCancelSleep: () -> Unit,
    onToggleFavorite: (Surah) -> Unit,
    onPlaySurahFromQueue: (Surah) -> Unit,
    onAddToPlaylist: (Long, Surah) -> Unit = { _, _ -> },
    onCreatePlaylistAndAdd: (String, Surah) -> Unit = { _, _ -> },
    onSelectTab: (AppTab) -> Unit,
    onSearchClick: () -> Unit
) {
    val ctx = rememberLocalizedContext(language)
    val androidContext = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val arabicFontFamily = arabicFont.toFontFamily()

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val playerBg = if (isDark) PlayerSurfaceDark else MaterialTheme.colorScheme.background
    val pillBg = if (isDark) PlayerGlassPillDark else MaterialTheme.colorScheme.surfaceContainerHigh
    val pillBorder = if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val primaryText = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
    val mutedText = if (isDark) PlayerMutedTextDark else MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = if (isDark) PlayerGoldAccent else MaterialTheme.colorScheme.primary
    val inactiveTrack = if (isDark) Color.White.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant
    val activeTrack = if (isDark) Color.White else MaterialTheme.colorScheme.primary
    val thumbColor = if (isDark) Color.White else MaterialTheme.colorScheme.primary

    var showMoreSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showPlaylistSheet by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragMs by remember { mutableFloatStateOf(0f) }

    val audioManager = remember(androidContext) {
        androidContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxVolume = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var volumeFraction by remember(visible) {
        mutableFloatStateOf(
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume.toFloat()
        )
    }

    BackHandler(enabled = visible) { onDismiss() }

    AnimatedVisibility(
        visible = visible && playerState.currentSurah != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(240)),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(180))
    ) {
        val surah = surahWithFav ?: playerState.currentSurah ?: return@AnimatedVisibility
        val reciter = playerState.currentReciter
        val durationMs = playerState.durationMs.coerceAtLeast(1L)
        val displayedPosMs = if (isDraggingSlider) sliderDragMs.toLong() else playerState.positionMs
        val remainingMs = (playerState.durationMs - displayedPosMs).coerceAtLeast(0L)

        val photoUrl = remember(reciter?.id, reciter?.name) {
            reciter?.let { ReciterPhotoResolver.resolvePhotoUrl(it) }
        }
        // Crop out bottom 28% watermark bar ("Quran Central") so hero portrait is clean!
        val imageRequest = remember(photoUrl) {
            ImageRequest.Builder(androidContext)
                .data(photoUrl)
                .allowHardware(false)
                .transformations(CropTopPortraitTransformation(0.72f))
                .crossfade(true)
                .build()
        }
        val previewArtPainter = if (LocalInspectionMode.current) {
            painterResource(R.drawable.img_player_art)
        } else null

        var verticalDrag by remember { mutableFloatStateOf(0f) }
        var horizontalDrag by remember { mutableFloatStateOf(0f) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(playerBg)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            // Top Full-Bleed Cropped Reciter Portrait fading smoothly into PlayerSurfaceDark
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxSize(0.50f)
                    .align(Alignment.TopCenter)
                    .pointerInput(surah.number) {
                        detectHorizontalDragGestures(
                            onDragStart = { horizontalDrag = 0f },
                            onDragEnd = {
                                if (horizontalDrag < -90f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onNext()
                                } else if (horizontalDrag > 90f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onPrevious()
                                }
                                horizontalDrag = 0f
                            },
                            onHorizontalDrag = { _, delta -> horizontalDrag += delta }
                        )
                    }
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { verticalDrag = 0f },
                            onDragEnd = {
                                if (verticalDrag > 100f) onDismiss()
                                verticalDrag = 0f
                            },
                            onVerticalDrag = { _, delta -> verticalDrag += delta }
                        )
                    }
            ) {
                if (photoUrl != null) {
                    SubcomposeAsyncImage(
                        model = imageRequest,
                        contentDescription = reciter?.name,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            AsyncImage(
                                model = R.drawable.img_player_art,
                                contentDescription = null,
                                placeholder = previewArtPainter,
                                error = previewArtPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        },
                        error = {
                            AsyncImage(
                                model = R.drawable.img_player_art,
                                contentDescription = null,
                                placeholder = previewArtPainter,
                                error = previewArtPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    )
                } else {
                    AsyncImage(
                        model = R.drawable.img_player_art,
                        contentDescription = null,
                        placeholder = previewArtPainter,
                        error = previewArtPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Subtle top scrim for riwayah text legibility
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xB3000000), Color.Transparent)
                            )
                        )
                )
                // Smooth cinematic bottom fade directly into current theme surface
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    playerBg.copy(alpha = 0.78f),
                                    playerBg
                                )
                            )
                        )
                )
            }

            // Foreground Content Layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Handle Pill + Riwayah Label (tap to minimize)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                        .padding(top = 6.dp, bottom = 4.dp, start = 20.dp, end = 20.dp)
                        .testTag("player_minimize_button"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.6f))
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = playerState.currentMoshaf?.name ?: ctx.getString(R.string.player_now_playing),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Clear space showcasing the clean qari portrait
                Spacer(modifier = Modifier.weight(1f))

                // Lower Control Deck
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Surah Title (clean bold sans-serif) + Reciter + Circular Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = surah.nameLatin,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 23.sp,
                                    color = primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (playerState.isOfflinePlayback) {
                                    F7Icon(
                                        ligature = F7Icons.CheckmarkCircleFill,
                                        contentDescription = ctx.getString(R.string.downloads_status_offline),
                                        tint = accentColor,
                                        size = 17.dp
                                    )
                                }
                            }
                            // Tapping reciter name jumps straight to that reciter's menu
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(AppCardShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onViewReciter()
                                    }
                                    .padding(vertical = 3.dp, horizontal = 2.dp)
                                    .testTag("player_reciter_name_link")
                            ) {
                                Text(
                                    text = reciter?.name.orEmpty(),
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 15.sp,
                                    color = mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                F7Icon(
                                    ligature = F7Icons.ChevronRight,
                                    contentDescription = ctx.getString(R.string.player_menu_view_reciter),
                                    tint = mutedText,
                                    size = 14.dp
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PlayerCircleButton(
                                iconLigature = if (surah.isFavorite) F7Icons.HeartFill else F7Icons.Heart,
                                contentDescription = ctx.getString(
                                    if (surah.isFavorite) R.string.action_unfavorite else R.string.action_favorite
                                ),
                                containerColor = pillBg,
                                tint = if (surah.isFavorite) accentColor else primaryText,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleFavorite(surah)
                                }
                            )
                            PlayerCircleButton(
                                iconLigature = F7Icons.TextBadgePlus,
                                contentDescription = ctx.getString(R.string.player_playlist_soon),
                                containerColor = pillBg,
                                tint = primaryText,
                                onClick = { showPlaylistSheet = true }
                            )
                            PlayerCircleButton(
                                iconLigature = F7Icons.Ellipsis,
                                contentDescription = ctx.getString(R.string.player_more_options),
                                containerColor = pillBg,
                                tint = primaryText,
                                onClick = { showMoreSheet = true }
                            )
                        }
                    }

                    // Live Synced Arabic Ayah Preview (tap to open full reader + translation + tafsir)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppCardShape)
                            .clickable(onClick = onOpenReader)
                            .padding(vertical = 4.dp)
                            .testTag("player_open_reader_ticker"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val tickerText = when {
                            liveAyahArabic.isNotBlank() -> liveAyahArabic
                            surah.number == 9 -> surah.nameArabic
                            else -> "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ  •  ${surah.nameArabic}"
                        }
                        Text(
                            text = tickerText,
                            fontFamily = arabicFontFamily,
                            fontSize = 21.sp,
                            color = primaryText.copy(alpha = 0.94f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(6.dp))
                        F7Icon(
                            ligature = F7Icons.ChevronRight,
                            contentDescription = ctx.getString(R.string.reader_title),
                            tint = mutedText,
                            size = 16.dp
                        )
                    }

                    // Thin Sleek Seek Bar + Timestamps (Speed pill moved into Sleep Timer & Speed sheet!)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        MinimalTrackBar(
                            value = displayedPosMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                            valueRange = 0f..durationMs.toFloat(),
                            showThumb = true,
                            trackHeightDp = 4f,
                            activeColor = activeTrack,
                            inactiveColor = inactiveTrack,
                            thumbColor = thumbColor,
                            onValueChange = {
                                isDraggingSlider = true
                                sliderDragMs = it
                            },
                            onValueChangeFinished = {
                                isDraggingSlider = false
                                onSeekTo(sliderDragMs.toLong())
                            }
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatDuration(displayedPosMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = mutedText
                            )
                            Text(
                                text = if (playerState.durationMs > 0L) "-${formatDuration(remainingMs)}" else "--:--",
                                style = MaterialTheme.typography.labelMedium,
                                color = mutedText
                            )
                        }
                    }

                    // Sleep Timer / Playback Speed active badge or Error message
                    val hasCustomSpeed = playerState.playbackSpeed != 1.0f
                    if (playerState.sleepTimer.active || hasCustomSpeed || playerState.hasError) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            if (playerState.hasError) {
                                Text(
                                    text = ctx.getString(R.string.player_error_playback),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else {
                                val parts = buildList {
                                    if (playerState.sleepTimer.active) {
                                        add(
                                            if (playerState.sleepTimer.endOfSurah) {
                                                ctx.getString(R.string.player_sleep_end_surah)
                                            } else {
                                                ctx.getString(
                                                    R.string.player_sleep_active,
                                                    formatDuration(playerState.sleepTimer.remainingMillis)
                                                )
                                            }
                                        )
                                    }
                                    if (hasCustomSpeed) {
                                        add("${playerState.playbackSpeed}x")
                                    }
                                }
                                Text(
                                    text = parts.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = accentColor
                                )
                            }
                        }
                    }

                    // Minimalist Transport Controls adapted to Light / Dark theme
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPrevious()
                            },
                            modifier = Modifier.size(64.dp)
                        ) {
                            F7Icon(
                                ligature = F7Icons.BackwardFill,
                                contentDescription = ctx.getString(R.string.player_previous),
                                tint = primaryText,
                                size = 40.dp
                            )
                        }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePlayPause()
                            },
                            modifier = Modifier
                                .size(76.dp)
                                .testTag("full_player_play_pause")
                        ) {
                            if (playerState.isBuffering) {
                                CircularProgressIndicator(
                                    color = primaryText,
                                    modifier = Modifier.size(36.dp),
                                    strokeWidth = 3.dp
                                )
                            } else {
                                F7Icon(
                                    ligature = if (playerState.isPlaying) F7Icons.PauseFill else F7Icons.PlayFill,
                                    contentDescription = ctx.getString(
                                        if (playerState.isPlaying) R.string.player_pause else R.string.player_play
                                    ),
                                    tint = primaryText,
                                    size = 50.dp
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNext()
                            },
                            modifier = Modifier.size(64.dp)
                        ) {
                            F7Icon(
                                ligature = F7Icons.ForwardFill,
                                contentDescription = ctx.getString(R.string.player_next),
                                tint = primaryText,
                                size = 40.dp
                            )
                        }
                    }

                    // Sleek Thin 4dp Volume Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        F7Icon(
                            ligature = F7Icons.Speaker1Fill,
                            contentDescription = null,
                            tint = mutedText,
                            size = 19.dp
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            MinimalTrackBar(
                                value = volumeFraction,
                                valueRange = 0f..1f,
                                showThumb = false,
                                trackHeightDp = 4f,
                                activeColor = if (isDark) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.primary,
                                inactiveColor = inactiveTrack,
                                thumbColor = thumbColor,
                                onValueChange = { newVal ->
                                    volumeFraction = newVal
                                    val target = (newVal * maxVolume).toInt().coerceIn(0, maxVolume)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                                },
                                onValueChangeFinished = {}
                            )
                        }
                        F7Icon(
                            ligature = F7Icons.Speaker3Fill,
                            contentDescription = null,
                            tint = mutedText,
                            size = 19.dp
                        )
                    }

                    // Bottom Utility Row: Quote/Text | [Sleep+Speed | Repeat] | Surah Queue List
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onOpenReader,
                            modifier = Modifier.testTag("player_open_reader_button")
                        ) {
                            F7Icon(
                                ligature = F7Icons.QuoteBubble,
                                contentDescription = ctx.getString(R.string.reader_title),
                                tint = primaryText.copy(alpha = 0.9f),
                                size = 24.dp
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = pillBg
                        ) {
                            Row(
                                modifier = Modifier
                                    .border(1.dp, pillBorder, RoundedCornerShape(50))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 1. Timer Tidur
                                IconButton(
                                    onClick = { showSleepSheet = true },
                                    modifier = Modifier.testTag("player_sleep_button")
                                ) {
                                    F7Icon(
                                        ligature = if (playerState.sleepTimer.active) F7Icons.MoonZzzFill else F7Icons.Moon,
                                        contentDescription = ctx.getString(R.string.player_sleep_timer),
                                        tint = if (playerState.sleepTimer.active) accentColor else primaryText,
                                        size = 21.dp
                                    )
                                }
                                VerticalDivider(
                                    modifier = Modifier.height(22.dp),
                                    color = pillBorder
                                )
                                // 2. Pengulangan
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onCycleRepeat()
                                    },
                                    modifier = Modifier.testTag("player_repeat_button")
                                ) {
                                    val repeatLigature = if (playerState.repeatMode == PlayerRepeatMode.ONE) {
                                        F7Icons.Repeat1
                                    } else F7Icons.Repeat
                                    F7Icon(
                                        ligature = repeatLigature,
                                        contentDescription = ctx.getString(R.string.player_repeat),
                                        tint = if (playerState.repeatMode != PlayerRepeatMode.OFF) accentColor else primaryText,
                                        size = 21.dp
                                    )
                                }
                                VerticalDivider(
                                    modifier = Modifier.height(22.dp),
                                    color = pillBorder
                                )
                                // 3. Kecepatan Pemutaran
                                IconButton(
                                    onClick = { showSpeedSheet = true },
                                    modifier = Modifier.testTag("player_speed_button")
                                ) {
                                    val speedText = if (playerState.playbackSpeed % 1f == 0f) {
                                        "${playerState.playbackSpeed.toInt()}x"
                                    } else "${playerState.playbackSpeed}x"
                                    Text(
                                        text = speedText,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (playerState.playbackSpeed != 1.0f) accentColor else primaryText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        IconButton(onClick = { showQueueSheet = true }) {
                            F7Icon(
                                ligature = F7Icons.ListBullet,
                                contentDescription = ctx.getString(R.string.player_queue_title),
                                tint = primaryText.copy(alpha = 0.9f),
                                size = 24.dp
                            )
                        }
                    }
                }

                // Unified Floating Pill Bottom Dock synced with Light / Dark theme (Home on left!)
                FloatingPillBottomDock(
                    selectedTab = selectedTab,
                    language = language,
                    playerState = playerState,
                    isCollapsed = false,
                    onHomeClick = { onSelectTab(AppTab.HOME) },
                    onSelectTab = onSelectTab,
                    onExpandPlayer = onDismiss,
                    onTogglePlayPause = onTogglePlayPause,
                    onNext = onNext,
                    forceDarkStyle = isDark,
                    modifier = Modifier.padding(top = 8.dp, bottom = 10.dp)
                )
            }
        }
    }

    // Quick Surah Queue Picker Sheet
    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            shape = RoundedCornerShape(topStart = AppCardRadius, topEnd = AppCardRadius),
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = ctx.getString(R.string.player_queue_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
                val available = playerState.currentMoshaf?.availableSurahs ?: emptySet()
                val queueList = allSurahs.filter { available.isEmpty() || available.contains(it.number) }
                LazyColumn(
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(queueList, key = { it.number }) { item ->
                        val isCurrent = playerState.currentSurah?.number == item.number
                        Surface(
                            shape = AppCardShape,
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AppCardShape)
                                .clickable {
                                    onPlaySurahFromQueue(item)
                                    showQueueSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SurahStarBadge(number = item.number, size = 36.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.nameLatin,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.meaning(language),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = item.nameArabic,
                                    fontFamily = arabicFontFamily,
                                    fontSize = 19.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // 3-Dot More Options Sheet: Lihat Qari, Baca Surah, Equalizer, Unduh
    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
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
                    text = ctx.getString(R.string.player_more_options),
                    style = MaterialTheme.typography.titleLarge
                )
                PlayerMenuRow(
                    iconLigature = F7Icons.Person2Fill,
                    title = ctx.getString(R.string.player_menu_view_reciter),
                    subtitle = playerState.currentReciter?.name,
                    onClick = {
                        showMoreSheet = false
                        onViewReciter()
                    },
                    testTag = "player_menu_view_reciter"
                )
                PlayerMenuRow(
                    iconLigature = F7Icons.BookFill,
                    title = ctx.getString(R.string.player_menu_read_surah),
                    subtitle = playerState.currentSurah?.nameLatin,
                    onClick = {
                        showMoreSheet = false
                        onOpenReader()
                    },
                    testTag = "player_menu_read_surah"
                )
                PlayerMenuRow(
                    iconLigature = F7Icons.SliderHorizontal,
                    title = ctx.getString(R.string.player_menu_equalizer),
                    onClick = {
                        showMoreSheet = false
                        showEqualizerSheet = true
                    },
                    testTag = "player_menu_equalizer"
                )
                val dlLabel = when (currentDownload?.status) {
                    DownloadStatus.COMPLETED -> ctx.getString(R.string.player_menu_downloaded)
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> ctx.getString(
                        R.string.player_menu_downloading,
                        currentDownload.progressPercent
                    )
                    else -> ctx.getString(R.string.player_menu_download)
                }
                val dlIcon = when (currentDownload?.status) {
                    DownloadStatus.COMPLETED -> F7Icons.CheckmarkCircleFill
                    else -> F7Icons.ArrowDownCircleFill
                }
                PlayerMenuRow(
                    iconLigature = dlIcon,
                    title = dlLabel,
                    subtitle = playerState.currentSurah?.nameLatin,
                    enabled = currentDownload?.status != DownloadStatus.COMPLETED &&
                        currentDownload?.status != DownloadStatus.DOWNLOADING &&
                        currentDownload?.status != DownloadStatus.QUEUED,
                    onClick = {
                        showMoreSheet = false
                        onDownloadCurrentSurah()
                    },
                    testTag = "player_menu_download"
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showEqualizerSheet) {
        EqualizerBottomSheet(
            language = language,
            onDismiss = { showEqualizerSheet = false }
        )
    }

    // Dedicated Sleep Timer Sheet (separated from playback speed)
    if (showSleepSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepSheet = false },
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
                    text = ctx.getString(R.string.player_sleep_timer),
                    style = MaterialTheme.typography.titleLarge
                )
                listOf(5, 15, 30, 45, 60).forEach { min ->
                    Surface(
                        shape = AppCardShape,
                        color = if (playerState.sleepTimer.active && playerState.sleepTimer.selectedMinutes == min) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppCardShape)
                            .clickable {
                                onSleepMinutes(min)
                                showSleepSheet = false
                            }
                    ) {
                        Text(
                            text = ctx.getString(R.string.player_sleep_minutes, min),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                Surface(
                    shape = AppCardShape,
                    color = if (playerState.sleepTimer.endOfSurah) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AppCardShape)
                        .clickable {
                            onSleepEndOfSurah()
                            showSleepSheet = false
                        }
                ) {
                    Text(
                        text = ctx.getString(R.string.player_sleep_end_surah),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                if (playerState.sleepTimer.active) {
                    TextButton(
                        onClick = {
                            onCancelSleep()
                            showSleepSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(ctx.getString(R.string.player_sleep_off))
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Dedicated Playback Speed Sheet (next to Repeat)
    if (showSpeedSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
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
                    text = ctx.getString(R.string.player_speed),
                    style = MaterialTheme.typography.titleLarge
                )
                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f).forEach { spd ->
                    val selected = playerState.playbackSpeed == spd
                    val lbl = if (spd % 1f == 0f) "${spd.toInt()}x" else "${spd}x"
                    Surface(
                        shape = AppCardShape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppCardShape)
                            .clickable {
                                onSpeedChange(spd)
                                showSpeedSheet = false
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface
                            )
                            if (selected) {
                                F7Icon(
                                    ligature = F7Icons.CheckmarkCircleFill,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    size = 20.dp
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showPlaylistSheet) {
        val currentSurah = surahWithFav ?: playerState.currentSurah
        if (currentSurah != null) {
            ModalBottomSheet(
                onDismissRequest = { showPlaylistSheet = false },
                shape = RoundedCornerShape(topStart = AppCardRadius, topEnd = AppCardRadius),
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = ctx.getString(R.string.playlist_add_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${currentSurah.number}. ${currentSurah.nameLatin}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newPlaylistName,
                            onValueChange = { newPlaylistName = it },
                            placeholder = { Text(ctx.getString(R.string.playlist_name_hint)) },
                            singleLine = true,
                            shape = AppCardShape,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val name = newPlaylistName.trim()
                                if (name.isNotEmpty()) {
                                    onCreatePlaylistAndAdd(name, currentSurah)
                                    newPlaylistName = ""
                                    showPlaylistSheet = false
                                }
                            },
                            enabled = newPlaylistName.isNotBlank()
                        ) {
                            F7Icon(F7Icons.Plus, contentDescription = null, size = 16.dp)
                        }
                    }

                    if (playlists.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier.height(220.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(playlists, key = { it.id }) { pl ->
                                Surface(
                                    shape = AppCardShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(AppCardShape)
                                        .clickable {
                                            onAddToPlaylist(pl.id, currentSurah)
                                            showPlaylistSheet = false
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        F7Icon(
                                            ligature = F7Icons.MusicAlbumsFill,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            size = 20.dp
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pl.name, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = ctx.getString(R.string.playlist_count, pl.entries.size),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        F7Icon(F7Icons.Plus, contentDescription = null, size = 18.dp)
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = ctx.getString(R.string.playlist_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun PlayerMenuRow(
    iconLigature: String,
    title: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = AppCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppCardShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            F7Icon(
                ligature = iconLigature,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                size = 21.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (enabled) {
                F7Icon(
                    ligature = F7Icons.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 16.dp
                )
            }
        }
    }
}

@Composable
private fun PlayerCircleButton(
    iconLigature: String,
    contentDescription: String,
    containerColor: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            F7Icon(
                ligature = iconLigature,
                contentDescription = contentDescription,
                tint = tint,
                size = 20.dp
            )
        }
    }
}

@Composable
private fun MinimalTrackBar(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    showThumb: Boolean,
    trackHeightDp: Float,
    activeColor: Color,
    inactiveColor: Color,
    thumbColor: Color = Color.White,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    val fraction = ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start).coerceAtLeast(1f))
        .coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            val trackHeight = trackHeightDp.dp.toPx()
            val y = (size.height - trackHeight) / 2f
            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset(0f, y),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )
            val activeW = size.width * fraction
            drawRoundRect(
                color = activeColor,
                topLeft = Offset(0f, y),
                size = Size(activeW, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )
            if (showThumb) {
                drawCircle(
                    color = thumbColor,
                    radius = 5.dp.toPx(),
                    center = Offset(activeW.coerceIn(5.dp.toPx(), size.width - 5.dp.toPx()), size.height / 2f)
                )
            }
        }
        // Transparent native M3 Slider for smooth accessible touch/drag handling
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = Color.Transparent,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
