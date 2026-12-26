package com.example.ui.components

import android.media.audiofx.Equalizer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.player.IRattalMediaService
import com.example.ui.theme.AppCardRadius
import com.example.ui.theme.AppCardShape

private enum class EqPreset(val labelRes: Int, val normalizedGains: FloatArray) {
    FLAT(R.string.eq_preset_flat, floatArrayOf(0f, 0f, 0f, 0f, 0f)),
    VOCAL(R.string.eq_preset_vocal, floatArrayOf(-0.15f, 0.1f, 0.45f, 0.55f, 0.25f)),
    WARM(R.string.eq_preset_warm, floatArrayOf(0.45f, 0.3f, 0.05f, -0.1f, -0.2f)),
    SLEEP(R.string.eq_preset_sleep, floatArrayOf(0.25f, 0.15f, -0.05f, -0.35f, -0.55f))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerBottomSheet(
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val ctx = rememberLocalizedContext(language)
    val sessionId = IRattalMediaService.currentAudioSessionId

    var equalizer by remember(sessionId) { mutableStateOf<Equalizer?>(null) }
    var isAvailable by remember(sessionId) { mutableStateOf(false) }
    var enabled by remember(sessionId) { mutableStateOf(false) }
    var minLevel by remember(sessionId) { mutableStateOf<Short>(-1500) }
    var maxLevel by remember(sessionId) { mutableStateOf<Short>(1500) }
    var activePreset by remember(sessionId) { mutableStateOf<EqPreset?>(EqPreset.FLAT) }
    val bandFreqLabels = remember(sessionId) { mutableStateListOf<String>() }
    val bandLevels = remember(sessionId) { mutableStateListOf<Float>() }

    DisposableEffect(sessionId) {
        val eq = if (sessionId > 0) {
            runCatching {
                Equalizer(0, sessionId)
            }.getOrNull()
        } else null

        if (eq != null) {
            runCatching {
                equalizer = eq
                val range = eq.bandLevelRange
                minLevel = range[0]
                maxLevel = range[1]
                enabled = eq.enabled
                bandFreqLabels.clear()
                bandLevels.clear()
                val numBands = eq.numberOfBands.toInt().coerceAtMost(6)
                for (i in 0 until numBands) {
                    val hz = eq.getCenterFreq(i.toShort()) / 1000
                    bandFreqLabels.add(if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz")
                    bandLevels.add(eq.getBandLevel(i.toShort()).toFloat())
                }
                isAvailable = bandLevels.isNotEmpty()
            }.onFailure {
                isAvailable = false
                runCatching { eq.release() }
            }
        } else {
            isAvailable = false
        }

        onDispose {
            runCatching { eq?.release() }
            equalizer = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = AppCardRadius, topEnd = AppCardRadius),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    F7Icon(
                        ligature = F7Icons.SliderHorizontal,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        size = 22.dp
                    )
                    Text(
                        text = ctx.getString(R.string.eq_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                if (isAvailable) {
                    Switch(
                        checked = enabled,
                        onCheckedChange = { checked ->
                            enabled = checked
                            runCatching { equalizer?.enabled = checked }
                        }
                    )
                }
            }

            if (!isAvailable) {
                Surface(
                    shape = AppCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ctx.getString(R.string.eq_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EqPreset.entries) { preset ->
                        FilterChip(
                            selected = activePreset == preset,
                            onClick = {
                                activePreset = preset
                                enabled = true
                                runCatching { equalizer?.enabled = true }
                                val span = (maxLevel - minLevel).toFloat() / 2f
                                val center = (maxLevel + minLevel).toFloat() / 2f
                                bandLevels.indices.forEach { idx ->
                                    val gainIdx = idx.coerceAtMost(preset.normalizedGains.lastIndex)
                                    val level = (center + preset.normalizedGains[gainIdx] * span)
                                        .coerceIn(minLevel.toFloat(), maxLevel.toFloat())
                                    bandLevels[idx] = level
                                    runCatching { equalizer?.setBandLevel(idx.toShort(), level.toInt().toShort()) }
                                }
                            },
                            label = { Text(ctx.getString(preset.labelRes)) }
                        )
                    }
                }

                Surface(
                    shape = AppCardShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        bandLevels.forEachIndexed { idx, level ->
                            val db = level / 100f
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = bandFreqLabels.getOrElse(idx) { "Band ${idx + 1}" },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${if (db >= 0f) "+" else ""}${"%.1f".format(db)} dB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = level,
                                    onValueChange = { newLevel ->
                                        activePreset = null
                                        bandLevels[idx] = newLevel
                                        if (!enabled) {
                                            enabled = true
                                            runCatching { equalizer?.enabled = true }
                                        }
                                        runCatching {
                                            equalizer?.setBandLevel(idx.toShort(), newLevel.toInt().toShort())
                                        }
                                    },
                                    valueRange = minLevel.toFloat()..maxLevel.toFloat()
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
