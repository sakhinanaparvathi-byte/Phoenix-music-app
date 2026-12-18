package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AudioTrack
import com.example.model.EqualizerPreset
import com.example.model.EqualizerState
import com.example.model.formatDuration
import com.example.ui.components.AlbumArtworkImage
import com.example.ui.components.PlayingIndicatorBars
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.GlassWhiteMid
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.LocalPhoenixGlass
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusDanger

val PLAYBACK_SPEED_OPTIONS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EqualizerSheet(
    eqState: EqualizerState,
    onDismiss: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onBandChange: (Int, Int) -> Unit,
) {
    val glass = LocalPhoenixGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianElevated,
        contentColor = InkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = glass.accentSecondary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Equalizer", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                }
                Switch(
                    checked = eqState.enabled,
                    onCheckedChange = onEnabledChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = glass.accent,
                        uncheckedThumbColor = InkSecondary,
                        uncheckedTrackColor = GlassWhiteLow,
                    ),
                    modifier = Modifier.testTag("eq_enable_switch"),
                )
            }

            if (!eqState.supported) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Start playing a local track to attach the device audio equalizer. Your chosen preset is saved automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text("Presets", style = MaterialTheme.typography.labelLarge, color = InkSecondary)
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EqualizerPreset.entries.filter { it != EqualizerPreset.CUSTOM }.forEach { preset ->
                    val selected = eqState.preset == preset
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) glass.accent.copy(alpha = 0.24f) else GlassWhiteLow)
                            .border(
                                1.dp,
                                if (selected) glass.accent.copy(alpha = 0.6f) else GlassWhiteMid,
                                RoundedCornerShape(50),
                            )
                            .clickable { onSelectPreset(preset) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) glass.accentSecondary else InkPrimary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Bands", style = MaterialTheme.typography.labelLarge, color = InkSecondary)
                Text(
                    text = eqState.preset.displayName,
                    style = MonoMetricStyle.copy(color = glass.accentSecondary),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            eqState.bandFrequenciesHz.forEachIndexed { idx, freqHz ->
                val levelMb = eqState.bandLevelsMb.getOrElse(idx) { 0 }
                val dbText = "%+.1f dB".format(levelMb / 100f)
                val freqLabel = if (freqHz >= 1000) "${"%.1f".format(freqHz / 1000f)} kHz" else "$freqHz Hz"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = freqLabel,
                        style = MonoMetricStyle.copy(color = InkSecondary),
                        modifier = Modifier.width(64.dp),
                    )
                    Slider(
                        value = levelMb.toFloat(),
                        onValueChange = { onBandChange(idx, it.toInt()) },
                        valueRange = eqState.minLevelMb.toFloat()..eqState.maxLevelMb.toFloat(),
                        enabled = eqState.enabled,
                        colors = SliderDefaults.colors(
                            thumbColor = glass.accent,
                            activeTrackColor = glass.accent,
                            inactiveTrackColor = GlassWhiteMid,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = dbText,
                        style = MonoMetricStyle.copy(color = InkPrimary),
                        modifier = Modifier.width(64.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlaybackSpeedSheet(
    currentSpeed: Float,
    onDismiss: () -> Unit,
    onSelectSpeed: (Float, Boolean) -> Unit,
) {
    val glass = LocalPhoenixGlass.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        contentColor = InkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = glass.accentSecondary)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Playback Speed", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Current tempo: ${"%.2f".format(currentSpeed).trimEnd('0').trimEnd('.')}×",
                style = MonoMetricStyle.copy(color = glass.accentSecondary),
            )
            Spacer(modifier = Modifier.height(16.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PLAYBACK_SPEED_OPTIONS.forEach { speed ->
                    val selected = kotlin.math.abs(currentSpeed - speed) < 0.01f
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) glass.accent else GlassWhiteLow)
                            .border(1.dp, if (selected) glass.accent else GlassWhiteMid, RoundedCornerShape(14.dp))
                            .clickable {
                                onSelectSpeed(speed, true)
                                onDismiss()
                            }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = "${"%.2f".format(speed).trimEnd('0').trimEnd('.')}×",
                            style = MonoMetricStyle.copy(
                                color = if (selected) ObsidianVoid else InkPrimary,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    remainingMs: Long,
    atEndOfTrack: Boolean,
    sleepFadeEnabled: Boolean,
    onDismiss: () -> Unit,
    onStartMinutes: (Int) -> Unit,
    onEndOfTrack: () -> Unit,
    onCancel: () -> Unit,
    onToggleFade: (Boolean) -> Unit,
) {
    val glass = LocalPhoenixGlass.current
    val presets = listOf(10, 15, 30, 45, 60, 90)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        contentColor = InkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Bedtime, contentDescription = null, tint = glass.accentSecondary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Sleep Timer", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                }
                if (remainingMs > 0L || atEndOfTrack) {
                    Text(
                        text = if (atEndOfTrack) "END OF TRACK" else formatDuration(remainingMs),
                        style = MonoMetricStyle.copy(color = glass.accentSecondary),
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            presets.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { min ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(GlassWhiteLow)
                                .border(1.dp, GlassWhiteMid, RoundedCornerShape(14.dp))
                                .clickable {
                                    onStartMinutes(min)
                                    onDismiss()
                                }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$min min",
                                style = MonoMetricStyle.copy(color = InkPrimary),
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    onEndOfTrack()
                    onDismiss()
                },
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (atEndOfTrack) glass.accent else GlassWhiteMid,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                if (atEndOfTrack) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = glass.accentSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text("End of current track", color = if (atEndOfTrack) glass.accentSecondary else InkPrimary)
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Gentle fade-out", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                    Text("Smoothly lowers volume over final 10s", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                }
                Switch(
                    checked = sleepFadeEnabled,
                    onCheckedChange = onToggleFade,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = glass.accent,
                        uncheckedThumbColor = InkSecondary,
                        uncheckedTrackColor = GlassWhiteLow,
                    ),
                )
            }

            if (remainingMs > 0L || atEndOfTrack) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        onCancel()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusDanger.copy(alpha = 0.2f),
                        contentColor = StatusDanger,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text("Cancel Timer")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueEditorSheet(
    queue: List<AudioTrack>,
    currentIndex: Int,
    isPlaying: Boolean,
    onDismiss: () -> Unit,
    onJumpToIndex: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onClearQueue: () -> Unit,
) {
    val glass = LocalPhoenixGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianElevated,
        contentColor = InkPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Up Next", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                    Text(
                        text = "${queue.size} ${if (queue.size == 1) "track" else "tracks"} in queue",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                }
                if (queue.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            onClearQueue()
                            onDismiss()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = "Clear queue",
                            tint = StatusDanger,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = GlassWhiteMid)

            if (queue.isEmpty()) {
                Text(
                    text = "Your queue is empty.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    modifier = Modifier.padding(24.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    itemsIndexed(queue, key = { idx, t -> "q_${idx}_${t.id}" }) { index, track ->
                        val isCurrent = index == currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isCurrent) glass.accent.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable { onJumpToIndex(index) }
                                .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AlbumArtworkImage(
                                    artworkUri = track.albumArtUri,
                                    contentDescription = track.album,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.size(44.dp),
                                )
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ObsidianVoid.copy(alpha = 0.58f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        PlayingIndicatorBars(isPlaying = isPlaying)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) glass.accentSecondary else InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${track.artist} · ${formatDuration(track.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { onMoveItem(index, index - 1) },
                                enabled = index > 0,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Move up",
                                    tint = if (index > 0) InkSecondary else InkTertiary.copy(alpha = 0.3f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onMoveItem(index, index + 1) },
                                enabled = index < queue.lastIndex,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Move down",
                                    tint = if (index < queue.lastIndex) InkSecondary else InkTertiary.copy(alpha = 0.3f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(onClick = { onRemoveItem(index) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Remove from queue",
                                    tint = InkTertiary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
