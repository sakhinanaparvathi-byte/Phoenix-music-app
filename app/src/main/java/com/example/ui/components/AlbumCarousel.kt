package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.model.AudioTrack
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LocalPhoenixGlass
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

/**
 * Stacked fanned-deck album artwork carousel modeled after the reference screenshot:
 * dominant active artwork centered with 2 recessed layers peeking out on each side,
 * heart favourite icon in the upper-right corner, and title/artist overlaid cleanly inside.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StackedAlbumCarousel(
    queue: List<AudioTrack>,
    currentIndex: Int,
    isFavourite: Boolean,
    onSelectIndex: (Int) -> Unit,
    onToggleFavourite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (queue.isEmpty()) return
    val safeIndex = currentIndex.coerceIn(0, queue.lastIndex)
    val glass = LocalPhoenixGlass.current

    val pagerState = rememberPagerState(
        initialPage = safeIndex,
        pageCount = { queue.size },
    )

    // Keep pager synced when ExoPlayer track changes externally (next/prev/auto-advance/queue click)
    LaunchedEffect(safeIndex) {
        if (pagerState.currentPage != safeIndex) {
            pagerState.animateScrollToPage(safeIndex)
        }
    }

    // Notify ExoPlayer when user completes a manual horizontal swipe
    LaunchedEffect(pagerState) {
        snapshotFlow {
            if (pagerState.isScrollInProgress) null else pagerState.settledPage
        }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { settled ->
                if (settled != currentIndex && settled in queue.indices) {
                    onSelectIndex(settled)
                }
            }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val cardSize = minOf(maxWidth * 0.72f, 276.dp).coerceAtLeast(210.dp)

        // Back deck peeking covers (left -2, right +2, left -1, right +1)
        val backSlots = listOf(
            Triple(-2, -cardSize * 0.28f, 0.76f),
            Triple(2, cardSize * 0.28f, 0.76f),
            Triple(-1, -cardSize * 0.145f, 0.875f),
            Triple(1, cardSize * 0.145f, 0.875f),
        )

        backSlots.forEach { (offsetIdx, xOffset, scaleVal) ->
            val targetIdx = safeIndex + offsetIdx
            if (targetIdx in queue.indices) {
                val track = queue[targetIdx]
                val alphaVal = if (kotlin.math.abs(offsetIdx) == 2) 0.56f else 0.78f
                Box(
                    modifier = Modifier
                        .size(cardSize)
                        .offset(x = xOffset)
                        .scale(scaleVal)
                        .alpha(alphaVal)
                        .zIndex(if (kotlin.math.abs(offsetIdx) == 1) 1f else 0f)
                        .shadow(
                            elevation = if (kotlin.math.abs(offsetIdx) == 1) 14.dp else 8.dp,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectIndex(targetIdx) },
                ) {
                    AlbumArtworkImage(
                        artworkUri = track.albumArtUri,
                        contentDescription = track.album,
                        cornerRadius = 10.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Slight darken overlay for depth separation behind active card
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = if (kotlin.math.abs(offsetIdx) == 2) 0.36f else 0.20f)),
                    )
                }
            }
        }

        // Interactive center pager strictly driving active artwork & horizontal swipe
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .height(cardSize + 18.dp)
                .zIndex(4f),
            verticalAlignment = Alignment.CenterVertically,
        ) { page ->
            val track = queue[page]
            val isActive = page == safeIndex
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(cardSize)
                        .shadow(
                            elevation = 28.dp,
                            shape = RoundedCornerShape(12.dp),
                            ambientColor = Color.Black,
                            spotColor = Color.Black,
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = 0.8.dp,
                            color = Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(12.dp),
                        ),
                ) {
                    AlbumArtworkImage(
                        artworkUri = track.albumArtUri,
                        contentDescription = "${track.album} artwork",
                        cornerRadius = 12.dp,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Subtle bottom gradient scrim so white title & artist are effortlessly readable on any artwork
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardSize * 0.44f)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.62f),
                                        Color.Black.copy(alpha = 0.82f),
                                    )
                                )
                            ),
                    )

                    // Subtle top-right corner vignette so white heart stands out on bright covers
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .align(Alignment.TopEnd)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.36f),
                                        Color.Transparent,
                                    )
                                )
                            ),
                    )

                    // Heart / Favourite toggle in upper-right corner of active artwork
                    if (isActive) {
                        IconButton(
                            onClick = onToggleFavourite,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .testTag("now_playing_fav_button"),
                        ) {
                            Icon(
                                imageVector = if (isFavourite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFavourite) "Remove from favourites" else "Add to favourites",
                                tint = if (isFavourite) glass.accent else Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    // Title & Artist overlaid gracefully along the bottom of the artwork card
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                            ),
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${track.artist} · ${track.album}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                            color = InkSecondary.copy(alpha = 0.90f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
