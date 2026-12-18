package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioTrack
import com.example.model.EqualizerPreset
import com.example.model.EqualizerState
import com.example.model.PlaybackUiState
import com.example.model.RepeatModeSetting
import com.example.model.formatDuration
import com.example.ui.components.PhoenixAmbientBackdrop
import com.example.ui.components.PlayingIndicatorBars
import com.example.ui.components.StackedAlbumCarousel
import com.example.ui.components.WaveformSeekBar
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.LocalPhoenixGlass
import com.example.ui.theme.MonoMetricStyle

@Composable
fun NowPlayingSheet(
    playbackState: PlaybackUiState,
    eqState: EqualizerState,
    sleepFadeEnabled: Boolean,
    isFavourite: Boolean,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavourite: () -> Unit,
    onAddToPlaylist: (AudioTrack) -> Unit,
    onSelectSpeed: (Float, Boolean) -> Unit,
    onEqEnabledChange: (Boolean) -> Unit,
    onSelectEqPreset: (EqualizerPreset) -> Unit,
    onEqBandChange: (Int, Int) -> Unit,
    onStartSleepMinutes: (Int) -> Unit,
    onSleepEndOfTrack: () -> Unit,
    onCancelSleep: () -> Unit,
    onToggleSleepFade: (Boolean) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onClearQueue: () -> Unit,
) {
    BackHandler(onBack = onCollapse)

    val track = playbackState.currentTrack ?: run {
        onCollapse()
        return
    }
    val glass = LocalPhoenixGlass.current

    var showEqualizer by remember { mutableStateOf(false) }
    var showSpeed by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var showQueueEditor by remember { mutableStateOf(false) }

    val queueListState = rememberLazyListState()
    LaunchedEffect(playbackState.currentIndex) {
        if (playbackState.currentIndex in playbackState.queue.indices) {
            val target = (playbackState.currentIndex - 1).coerceAtLeast(0)
            queueListState.animateScrollToItem(target)
        }
    }

    val playButtonScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1.0f else 0.96f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "play_scale",
    )

    PhoenixAmbientBackdrop(extraDimAlpha = 0.04f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Minimal Transparent Top Header (matches reference screenshot verbatim)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.testTag("now_playing_collapse"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = InkPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Now Playing",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${playbackState.queue.size} ${if (playbackState.queue.size == 1) "Song" else "Songs"} · ${track.album}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
                IconButton(
                    onClick = { showQueueEditor = true },
                    modifier = Modifier.testTag("tool_queue_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Manage queue",
                        tint = InkPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 2. Stacked Fanned-Deck Album Artwork Carousel
            StackedAlbumCarousel(
                queue = playbackState.queue.ifEmpty { listOf(track) },
                currentIndex = playbackState.currentIndex.coerceAtLeast(0),
                isFavourite = isFavourite,
                onSelectIndex = onJumpToQueueIndex,
                onToggleFavourite = onToggleFavourite,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Signature Warm Yellow Interactive Waveform Seekbar
            WaveformSeekBar(
                trackId = track.id,
                positionMs = playbackState.positionMs,
                durationMs = playbackState.durationMs,
                isPlaying = playbackState.isPlaying,
                style = glass.waveformStyle,
                onSeek = onSeek,
                modifier = Modifier.padding(horizontal = 18.dp),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 4. Classic Horizontal Playback Controls: SHUFFLE | PREV | (PLAY/PAUSE) | NEXT | REPEAT
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier.testTag("now_playing_shuffle"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playbackState.shuffleEnabled) glass.accent else InkPrimary.copy(alpha = 0.72f),
                        modifier = Modifier.size(24.dp),
                    )
                }
                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier.testTag("now_playing_previous"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastRewind,
                        contentDescription = "Previous track",
                        tint = InkPrimary,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .scale(playButtonScale)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(width = 2.dp, color = Color.White.copy(alpha = 0.92f), shape = CircleShape)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("now_playing_play_pause"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = InkPrimary,
                        modifier = Modifier.size(40.dp),
                    )
                }
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("now_playing_next"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FastForward,
                        contentDescription = "Next track",
                        tint = InkPrimary,
                        modifier = Modifier.size(34.dp),
                    )
                }
                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier.testTag("now_playing_repeat"),
                ) {
                    val icon = if (playbackState.repeatMode == RepeatModeSetting.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = "Repeat mode: ${playbackState.repeatMode.label}",
                        tint = if (playbackState.repeatMode != RepeatModeSetting.OFF) glass.accent else InkPrimary.copy(alpha = 0.72f),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Compact subtle tool chips so all audio extras remain one tap away without cluttering
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompactToolPill(
                    icon = Icons.Rounded.Speed,
                    label = "${"%.2f".format(playbackState.playbackSpeed).trimEnd('0').trimEnd('.')}×",
                    active = kotlin.math.abs(playbackState.playbackSpeed - 1.0f) > 0.01f,
                    onClick = { showSpeed = true },
                    modifier = Modifier.testTag("tool_speed_button"),
                )
                CompactToolPill(
                    icon = Icons.Rounded.GraphicEq,
                    label = if (eqState.enabled) eqState.preset.displayName.take(8) else "EQ",
                    active = eqState.enabled,
                    onClick = { showEqualizer = true },
                    modifier = Modifier.testTag("tool_eq_button"),
                )
                CompactToolPill(
                    icon = Icons.Outlined.Bedtime,
                    label = when {
                        playbackState.sleepAtEndOfTrack -> "End"
                        playbackState.sleepTimerRemainingMs > 0L -> formatDuration(playbackState.sleepTimerRemainingMs)
                        else -> "Timer"
                    },
                    active = playbackState.hasSleepTimer,
                    onClick = { showSleep = true },
                    modifier = Modifier.testTag("tool_sleep_button"),
                )
                CompactToolPill(
                    icon = Icons.Outlined.PlaylistAdd,
                    label = "Save",
                    active = false,
                    onClick = { onAddToPlaylist(track) },
                    modifier = Modifier.testTag("now_playing_add_playlist"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(
                color = Color.White.copy(alpha = 0.14f),
                thickness = 0.6.dp,
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            // 5. Floating Translucent Track Queue directly below playback controls
            LazyColumn(
                state = queueListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 18.dp),
            ) {
                itemsIndexed(playbackState.queue, key = { idx, t -> "np_q_${idx}_${t.id}" }) { index, item ->
                    val isActive = index == playbackState.currentIndex
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isActive) Color.White.copy(alpha = 0.08f) else Color.Transparent
                            )
                            .clickable { onJumpToQueueIndex(index) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.width(30.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (isActive) {
                                    PlayingIndicatorBars(
                                        isPlaying = playbackState.isPlaying,
                                        color = glass.accent,
                                    )
                                } else {
                                    Text(
                                        text = "${index + 1}.",
                                        style = MonoMetricStyle.copy(
                                            color = InkPrimary.copy(alpha = 0.80f),
                                            fontSize = 13.sp,
                                        ),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 15.sp,
                                    ),
                                    color = if (isActive) glass.accent else InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${item.album} · ${item.artist}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isActive) glass.accent.copy(alpha = 0.82f) else InkTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = formatDuration(item.durationMs),
                                style = MonoMetricStyle.copy(
                                    color = if (isActive) glass.accent else InkSecondary.copy(alpha = 0.78f),
                                    fontSize = 13.sp,
                                ),
                            )
                        }
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.12f),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(horizontal = 22.dp),
                        )
                    }
                }
            }
        }
    }

    if (showEqualizer) {
        EqualizerSheet(
            eqState = eqState,
            onDismiss = { showEqualizer = false },
            onEnabledChange = onEqEnabledChange,
            onSelectPreset = onSelectEqPreset,
            onBandChange = onEqBandChange,
        )
    }
    if (showSpeed) {
        PlaybackSpeedSheet(
            currentSpeed = playbackState.playbackSpeed,
            onDismiss = { showSpeed = false },
            onSelectSpeed = onSelectSpeed,
        )
    }
    if (showSleep) {
        SleepTimerSheet(
            remainingMs = playbackState.sleepTimerRemainingMs,
            atEndOfTrack = playbackState.sleepAtEndOfTrack,
            sleepFadeEnabled = sleepFadeEnabled,
            onDismiss = { showSleep = false },
            onStartMinutes = onStartSleepMinutes,
            onEndOfTrack = onSleepEndOfTrack,
            onCancel = onCancelSleep,
            onToggleFade = onToggleSleepFade,
        )
    }
    if (showQueueEditor) {
        QueueEditorSheet(
            queue = playbackState.queue,
            currentIndex = playbackState.currentIndex,
            isPlaying = playbackState.isPlaying,
            onDismiss = { showQueueEditor = false },
            onJumpToIndex = onJumpToQueueIndex,
            onMoveItem = onMoveQueueItem,
            onRemoveItem = onRemoveQueueItem,
            onClearQueue = onClearQueue,
        )
    }
}

@Composable
private fun CompactToolPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalPhoenixGlass.current
    val tint = if (active) glass.accent else InkSecondary
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) glass.accent.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.22f))
            .border(
                width = 0.7.dp,
                color = if (active) glass.accent.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = tint,
            maxLines = 1,
        )
    }
}
