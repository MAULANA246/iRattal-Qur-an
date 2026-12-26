package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

val Framework7IconsFontFamily = FontFamily(
    Font(R.font.framework7_icons, FontWeight.Normal)
)

/**
 * Genuine Framework7 Icons (MIT License, https://framework7.io/icons/)
 * rendered via the official bundled `Framework7Icons-Regular.ttf` OpenType ligature font.
 */
object F7Icons {
    // Navigation & Sections
    const val House = "house"
    const val HouseFill = "house_fill"
    const val Person2 = "person_2"
    const val Person2Fill = "person_2_fill"
    const val Book = "book"
    const val BookFill = "book_fill"
    const val MusicAlbums = "music_albums"
    const val MusicAlbumsFill = "music_albums_fill"
    const val RectangleStack = "rectangle_stack"
    const val RectangleStackFill = "rectangle_stack_fill"
    const val GearAlt = "gear_alt"
    const val GearAltFill = "gear_alt_fill"

    // Search & Actions
    const val Search = "search"
    const val Xmark = "xmark"
    const val XmarkCircleFill = "xmark_circle_fill"
    const val Checkmark = "checkmark"
    const val CheckmarkCircleFill = "checkmark_circle_fill"
    const val CheckmarkSealFill = "checkmark_seal_fill"
    const val ChevronRight = "chevron_right"
    const val ChevronLeft = "chevron_left"
    const val ChevronDown = "chevron_down"
    const val Ellipsis = "ellipsis"
    const val Plus = "plus"
    const val Minus = "minus"
    const val TextBadgePlus = "text_badge_plus"
    const val ArrowClockwise = "arrow_clockwise"
    const val ArrowLeftRight = "arrow_left_right"
    const val Trash = "trash"
    const val ListBullet = "list_bullet"

    // Playback & Audio
    const val PlayFill = "play_fill"
    const val PauseFill = "pause_fill"
    const val BackwardFill = "backward_fill"
    const val ForwardFill = "forward_fill"
    const val ForwardEndFill = "forward_end_fill"
    const val BackwardEndFill = "backward_end_fill"
    const val Repeat = "repeat"
    const val Repeat1 = "repeat_1"
    const val Shuffle = "shuffle"
    const val Waveform = "waveform"
    const val Speaker1Fill = "speaker_1_fill"
    const val Speaker3Fill = "speaker_3_fill"
    const val SpeakerSlashFill = "speaker_slash_fill"
    const val Moon = "moon"
    const val MoonFill = "moon_fill"
    const val MoonZzzFill = "moon_zzz_fill"

    // Reader, Translation, Tafsir & Favorites
    const val Heart = "heart"
    const val HeartFill = "heart_fill"
    const val QuoteBubble = "quote_bubble"
    const val QuoteBubbleFill = "quote_bubble_fill"
    const val CaptionsBubble = "captions_bubble"
    const val CaptionsBubbleFill = "captions_bubble_fill"
    const val DocText = "doc_text"
    const val DocTextFill = "doc_text_fill"
    const val TextformatSize = "textformat_size"
    const val Bookmark = "bookmark"
    const val BookmarkFill = "bookmark_fill"
    const val Lightbulb = "lightbulb"

    // Downloads & Storage
    const val DownloadCircle = "download_circle"
    const val DownloadCircleFill = "download_circle_fill"
    const val ArrowDownCircle = "arrow_down_circle"
    const val ArrowDownCircleFill = "arrow_down_circle_fill"
    const val ArrowDownToLine = "arrow_down_to_line"
    const val CloudDownload = "cloud_download"
    const val CloudDownloadFill = "cloud_download_fill"
    const val ArchiveBox = "archivebox"
    const val ArchiveBoxFill = "archivebox_fill"
    const val FolderFill = "folder_fill"
    const val TrayArrowDownFill = "tray_arrow_down_fill"

    // Settings, History & Info
    const val Clock = "clock"
    const val ClockFill = "clock_fill"
    const val Globe = "globe"
    const val Paintbrush = "paintbrush"
    const val PaintbrushFill = "paintbrush_fill"
    const val InfoCircle = "info_circle"
    const val InfoCircleFill = "info_circle_fill"
    const val MusicMic = "music_mic"
    const val ExclamationCircle = "exclamationmark_circle"
    const val SliderHorizontal = "slider_horizontal_3"
    const val Sparkles = "sparkles"
}

@Composable
fun F7Icon(
    ligature: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current
) {
    val a11yModifier = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            this.role = Role.Image
        }
    } else {
        Modifier.clearAndSetSemantics {}
    }

    Box(
        modifier = modifier
            .size(size)
            .then(a11yModifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = ligature,
            style = TextStyle(
                fontFamily = Framework7IconsFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = (size.value * 0.92f).sp,
                lineHeight = size.value.sp,
                letterSpacing = 0.sp,
                color = tint,
                textAlign = TextAlign.Center,
                fontFeatureSettings = "liga",
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}
