package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.player.PlayerUiState

enum class AppTab(
    val iconLigature: String,
    val selectedIconLigature: String,
    val labelRes: Int,
    val showInDock: Boolean = true
) {
    HOME(F7Icons.House, F7Icons.HouseFill, R.string.nav_home, showInDock = true),
    SEARCH(F7Icons.Search, F7Icons.Search, R.string.nav_search, showInDock = true),
    FAVORITES(F7Icons.Heart, F7Icons.HeartFill, R.string.nav_favorites, showInDock = true),
    LIBRARY(F7Icons.RectangleStack, F7Icons.RectangleStackFill, R.string.nav_library, showInDock = true),
    SURAHS(F7Icons.Book, F7Icons.BookFill, R.string.nav_surahs, showInDock = false)
}

/**
 * Floating pill bottom dock:
 * - Expanded (default / scrolled up / after tapping Home circle):
 *   Single unified pill bar containing ALL 4 tabs: Beranda | Pencarian | Favorit | Pustaka.
 * - Collapsed (scrolled down with active/seeded murattal):
 *   Splits into a detached left circle button (Beranda) + right pill showing the playing murattal.
 *   Tapping the Beranda circle navigates home AND immediately restores the full 4-tab menu pill.
 */
@Composable
fun FloatingPillBottomDock(
    selectedTab: AppTab,
    language: AppLanguage,
    playerState: PlayerUiState,
    isCollapsed: Boolean,
    onHomeClick: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onExpandPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    forceDarkStyle: Boolean = false
) {
    val ctx = rememberLocalizedContext(language)

    val containerColor = if (forceDarkStyle) {
        Color(0xF01C1B1A)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
    }
    val borderColor = if (forceDarkStyle) {
        Color.White.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }
    val activePillBg = if (forceDarkStyle) {
        Color(0xFF333230)
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val activeTint = if (forceDarkStyle) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val inactiveTint = if (forceDarkStyle) {
        Color(0xFFB5B1AC)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val isHomeSelected = selectedTab == AppTab.HOME
    val splitToMiniPlayer = isCollapsed && playerState.currentSurah != null
    val dockTabs = AppTab.entries.filter { it.showInDock }

    AnimatedContent(
        targetState = splitToMiniPlayer,
        transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220))) togetherWith
                (fadeOut(tween(160)) + scaleOut(targetScale = 0.96f, animationSpec = tween(160)))
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        label = "floating_dock_state"
    ) { collapsed ->
        if (collapsed && playerState.currentSurah != null) {
            // Scrolled down: detached Beranda circle on LEFT + active murattal pill on RIGHT
            val surah = playerState.currentSurah
            val progress = if (playerState.durationMs > 0L) {
                (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_player_art)
            } else null

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isHomeSelected) activePillBg else containerColor,
                    shadowElevation = if (forceDarkStyle) 4.dp else 6.dp,
                    modifier = Modifier
                        .size(58.dp)
                        .border(1.dp, borderColor, CircleShape)
                        .clip(CircleShape)
                        .clickable(onClick = onHomeClick)
                        .testTag("nav_home_circle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        F7Icon(
                            ligature = if (isHomeSelected) F7Icons.HouseFill else F7Icons.House,
                            contentDescription = ctx.getString(R.string.nav_home),
                            tint = if (isHomeSelected) activeTint else (if (forceDarkStyle) Color.White else MaterialTheme.colorScheme.onSurface),
                            size = 24.dp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = containerColor,
                    shadowElevation = if (forceDarkStyle) 4.dp else 6.dp,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, borderColor, RoundedCornerShape(50))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onExpandPlayer)
                            .testTag("dock_mini_player_pill")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            playerState.currentReciter?.let { reciter ->
                                ReciterAvatar(
                                    reciter = reciter,
                                    size = 40.dp,
                                    highlighted = playerState.isPlaying
                                )
                            } ?: AsyncImage(
                                model = R.drawable.img_player_art,
                                contentDescription = surah.nameLatin,
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${surah.number}. ${surah.nameLatin}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = if (forceDarkStyle) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (playerState.isBuffering) {
                                        ctx.getString(R.string.player_buffering)
                                    } else {
                                        playerState.currentReciter?.name ?: surah.meaning(language)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = inactiveTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onTogglePlayPause,
                                modifier = Modifier.testTag("dock_mini_play_pause")
                            ) {
                                if (playerState.isBuffering) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    F7Icon(
                                        ligature = if (playerState.isPlaying) F7Icons.PauseFill else F7Icons.PlayFill,
                                        contentDescription = ctx.getString(
                                            if (playerState.isPlaying) R.string.player_pause else R.string.player_play
                                        ),
                                        tint = if (forceDarkStyle) Color.White else MaterialTheme.colorScheme.primary,
                                        size = 22.dp
                                    )
                                }
                            }
                            IconButton(onClick = onNext) {
                                F7Icon(
                                    ligature = F7Icons.ForwardEndFill,
                                    contentDescription = ctx.getString(R.string.player_next),
                                    tint = if (forceDarkStyle) Color.White else MaterialTheme.colorScheme.onSurface,
                                    size = 18.dp
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (forceDarkStyle) Color.White else MaterialTheme.colorScheme.primary,
                            trackColor = borderColor
                        )
                    }
                }
            }
        } else {
            // Expanded: single unified pill bar containing Beranda | Pencarian | Favorit | Pustaka
            Surface(
                shape = RoundedCornerShape(50),
                color = containerColor,
                shadowElevation = if (forceDarkStyle) 4.dp else 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, borderColor, RoundedCornerShape(50))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockTabs.forEach { tab ->
                        val isSelected = selectedTab == tab ||
                            (tab == AppTab.SEARCH && selectedTab == AppTab.SURAHS)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(if (isSelected) activePillBg else Color.Transparent)
                                .clickable {
                                    if (tab == AppTab.HOME) onHomeClick() else onSelectTab(tab)
                                }
                                .padding(vertical = 7.dp)
                                .testTag("nav_tab_${tab.name.lowercase()}")
                        ) {
                            F7Icon(
                                ligature = if (isSelected) tab.selectedIconLigature else tab.iconLigature,
                                contentDescription = ctx.getString(tab.labelRes),
                                tint = if (isSelected) activeTint else inactiveTint,
                                size = 21.dp
                            )
                            Text(
                                text = ctx.getString(tab.labelRes),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isSelected) activeTint else inactiveTint,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
