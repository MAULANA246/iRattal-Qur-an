package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.size.Size
import coil.transform.Transformation
import com.example.data.model.Reciter
import kotlin.math.abs

/**
 * Crops out the bottom watermark strip (green bar + "Quran Central" text)
 * present on artwork.qurancentral.com 300x300 portraits, leaving a clean
 * portrait crop of the reciter.
 */
class CropTopPortraitTransformation(
    private val keepHeightFraction: Float = 0.72f
) : Transformation {
    override val cacheKey: String = "crop_top_portrait_$keepHeightFraction"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        if (input.width <= 0 || input.height <= 0) return input
        val targetHeight = (input.height * keepHeightFraction).toInt().coerceIn(1, input.height)
        return runCatching {
            Bitmap.createBitmap(input, 0, 0, input.width, targetHeight)
        }.getOrDefault(input)
    }
}

private val ReciterAvatarPalette = listOf(
    Color(0xFF0F5C4A),
    Color(0xFF1B4F72),
    Color(0xFF6B4C1E),
    Color(0xFF6A2E35),
    Color(0xFF285943),
    Color(0xFF2D4C6E),
    Color(0xFF5D4363),
    Color(0xFF4A573E)
)

@Composable
fun ReciterAvatar(
    reciter: Reciter,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    highlighted: Boolean = false
) {
    val context = LocalContext.current
    val photoUrl = remember(reciter.id, reciter.name) {
        ReciterPhotoResolver.resolvePhotoUrl(reciter)
    }
    val initials = remember(reciter.name) {
        ReciterPhotoResolver.initials(reciter.name)
    }
    val bgColor = remember(reciter.id) {
        ReciterAvatarPalette[abs(reciter.id) % ReciterAvatarPalette.size]
    }
    val borderColor = if (highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }
    val borderWidth = if (highlighted) 2.5.dp else 1.dp

    val request = remember(photoUrl) {
        ImageRequest.Builder(context)
            .data(photoUrl)
            .allowHardware(false)
            .transformations(CropTopPortraitTransformation(0.72f))
            .crossfade(true)
            .build()
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(borderWidth, borderColor, CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = request,
            contentDescription = reciter.name,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.matchParentSize(),
            loading = {
                MonogramFallback(initials = initials, bgColor = bgColor, size = size)
            },
            error = {
                MonogramFallback(initials = initials, bgColor = bgColor, size = size)
            }
        )
    }
}

@Composable
private fun MonogramFallback(
    initials: String,
    bgColor: Color,
    size: Dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.34f).sp
            ),
            color = Color(0xFFF6E7C4)
        )
    }
}
