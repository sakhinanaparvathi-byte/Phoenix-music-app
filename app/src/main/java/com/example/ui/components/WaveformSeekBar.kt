package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.WaveformStyle
import com.example.model.formatDuration
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LocalPhoenixGlass
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.WaveformInactive
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/**
 * Interactive warm-yellow audio waveform seekbar modeled after the classic reference player.
 * Uses a deterministic aesthetic bar pattern per track ID (not raw PCM audio analysis).
 */
@Composable
fun WaveformSeekBar(
    trackId: Long,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    style: WaveformStyle,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalPhoenixGlass.current
    val safeDuration = durationMs.coerceAtLeast(1L)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val progress = if (isDragging) {
        dragFraction
    } else {
        (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    }

    val displayedElapsedMs = (progress * safeDuration).toLong().coerceIn(0L, safeDuration)
    val displayedRemainingMs = (safeDuration - displayedElapsedMs).coerceAtLeast(0L)

    // Deterministic decorative amplitude profile per track
    val barCount = 86
    val bars = remember(trackId) {
        val rng = Random(trackId * 31L + 7L)
        FloatArray(barCount) { idx ->
            val t = idx.toFloat() / barCount.toFloat()
            val envelope = 0.28f + 0.62f * abs(sin(t * Math.PI * 3.4 + rng.nextDouble() * 0.4)).toFloat()
            val detail = 0.55f + rng.nextFloat() * 0.45f
            val taper = when {
                t < 0.06f -> 0.45f + t * 8f
                t > 0.94f -> 0.45f + (1f - t) * 8f
                else -> 1f
            }
            (envelope * detail * taper).coerceIn(0.14f, 1.0f)
        }
    }

    // Subtle organic shimmer on active bars while playing
    val infinite = rememberInfiniteTransition(label = "waveform_pulse")
    val shimmerPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("waveform_seekbar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = formatDuration(displayedElapsedMs),
            style = MonoMetricStyle.copy(color = InkPrimary),
            modifier = Modifier.widthIn(min = 40.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .pointerInput(safeDuration) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeek((frac * safeDuration).toLong())
                    }
                }
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            onSeek((dragFraction * safeDuration).toLong())
                            isDragging = false
                        },
                        onDragCancel = { isDragging = false },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                val width = size.width
                val height = size.height
                val midY = height / 2f

                when (style) {
                    WaveformStyle.SYMMETRIC -> {
                        val step = width / barCount.toFloat()
                        val barWidth = (step * 0.56f).coerceAtLeast(1.8.dp.toPx())
                        for (i in 0 until barCount) {
                            val frac = i.toFloat() / barCount.toFloat()
                            val played = frac <= progress
                            val pulse = if (isPlaying && played) {
                                0.90f + 0.14f * sin(shimmerPhase + i * 0.35f).toFloat()
                            } else {
                                1f
                            }
                            val amp = (bars[i] * pulse).coerceIn(0.10f, 1.0f)
                            val halfH = (amp * height * 0.48f).coerceAtLeast(1.6.dp.toPx())
                            val x = i * step + (step - barWidth) / 2f
                            drawRoundRect(
                                color = if (played) glass.accent else WaveformInactive,
                                topLeft = Offset(x, midY - halfH),
                                size = Size(barWidth, halfH * 2f),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                            )
                        }
                    }

                    WaveformStyle.BARS -> {
                        val step = width / barCount.toFloat()
                        val barWidth = (step * 0.62f).coerceAtLeast(2.dp.toPx())
                        for (i in 0 until barCount) {
                            val frac = i.toFloat() / barCount.toFloat()
                            val played = frac <= progress
                            val pulse = if (isPlaying && played) {
                                0.92f + 0.12f * sin(shimmerPhase + i * 0.42f).toFloat()
                            } else {
                                1f
                            }
                            val h = (bars[i] * pulse * height * 0.88f).coerceAtLeast(3.dp.toPx())
                            val x = i * step + (step - barWidth) / 2f
                            drawRoundRect(
                                color = if (played) glass.accent else WaveformInactive,
                                topLeft = Offset(x, height - h),
                                size = Size(barWidth, h),
                                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
                            )
                        }
                    }

                    WaveformStyle.MINIMAL -> {
                        val strokeW = 3.5.dp.toPx()
                        val activeX = width * progress
                        drawLine(
                            color = WaveformInactive,
                            start = Offset(0f, midY),
                            end = Offset(width, midY),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = glass.accent,
                            start = Offset(0f, midY),
                            end = Offset(activeX, midY),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round,
                        )
                        drawCircle(
                            color = InkPrimary,
                            radius = if (isDragging) 8.dp.toPx() else 6.dp.toPx(),
                            center = Offset(activeX, midY),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = formatDuration(displayedRemainingMs),
            style = MonoMetricStyle.copy(color = InkSecondary),
            modifier = Modifier.widthIn(min = 40.dp),
        )
    }
}
