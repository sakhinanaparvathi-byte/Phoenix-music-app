package com.example.ui.components

import android.net.Uri
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.PlaybackUiState
import com.example.ui.theme.GlassWhiteHairline
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.GlassWhiteMid
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LocalPhoenixGlass
import com.example.ui.theme.ObsidianVoid
import com.example.ui.viewmodel.MainDestination

/**
 * Full-screen blurred album artwork atmospheric backdrop.
 * Crossfades smoothly between album covers, applies strong Gaussian blur scaled by the
 * user's Background Blur Intensity setting, and layers a dominant-color atmospheric scrim.
 */
@Composable
fun PhoenixAmbientBackdrop(
    modifier: Modifier = Modifier,
    extraDimAlpha: Float = 0.0f,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalPhoenixGlass.current
    val context = LocalContext.current
    val blurRadiusDp = if (glass.blurEnabled) (18f + glass.blurIntensity * 58f).dp else 0.dp
    val blurModifier = if (glass.blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier
            .scale(1.18f) // prevent transparent blurred edges
            .blur(blurRadiusDp)
    } else {
        Modifier.scale(1.06f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        Crossfade(
            targetState = glass.activeArtworkUri,
            animationSpec = tween(durationMillis = 700),
            label = "backdrop_crossfade",
        ) { artUri ->
            if (artUri != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(artUri)
                        .size(256) // fast low-res decode looks silky smooth once Gaussian-blurred
                        .crossfade(false)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier),
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_default_artwork),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier),
                )
            }
        }

        // Atmospheric dominant artwork tint wash + gentle readability scrim
        val baseDarkAlpha = if (glass.blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            0.44f
        } else {
            0.66f
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to glass.ambientGlow.copy(alpha = 0.56f),
                            0.35f to Color(0xFF0A0B10).copy(alpha = (baseDarkAlpha + extraDimAlpha).coerceIn(0.32f, 0.85f)),
                            0.72f to glass.ambientSecondary.copy(alpha = (0.58f + extraDimAlpha).coerceIn(0.45f, 0.88f)),
                            1.0f to Color(0xFF08090E).copy(alpha = (0.78f + extraDimAlpha).coerceIn(0.65f, 0.94f)),
                        )
                    )
                ),
        )
        content()
    }
}

/**
 * Translucent dark glass card with delicate hairline rim matching the classic iOS aesthetic.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    accentTinted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalPhoenixGlass.current
    val fillBrush = if (accentTinted) {
        Brush.linearGradient(
            colors = listOf(
                glass.ambientGlow.copy(alpha = 0.34f),
                Color.Black.copy(alpha = 0.38f),
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.11f),
                Color.Black.copy(alpha = 0.24f),
            )
        )
    }

    val borderBrush = Brush.verticalGradient(
        colors = listOf(
            if (accentTinted) glass.accent.copy(alpha = 0.36f) else GlassWhiteMid,
            GlassWhiteHairline,
        )
    )

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(width = 0.8.dp, brush = borderBrush, shape = shape)
            .then(clickableModifier),
        content = content,
    )
}

/**
 * Local album artwork renderer with Coil caching and bundled fallback artwork.
 */
@Composable
fun AlbumArtworkImage(
    artworkUri: Uri?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val context = LocalContext.current

    if (artworkUri == null) {
        Image(
            painter = painterResource(id = R.drawable.img_default_artwork),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(shape)
                .border(0.6.dp, GlassWhiteMid, shape),
        )
    } else {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(artworkUri)
                .crossfade(220)
                .build(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(shape)
                .border(0.6.dp, GlassWhiteMid, shape),
            loading = {
                Image(
                    painter = painterResource(id = R.drawable.img_default_artwork),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            },
            error = {
                Image(
                    painter = painterResource(id = R.drawable.img_default_artwork),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            },
        )
    }
}

/**
 * Delicate 5-bar warm yellow waveform indicator shown next to the active track row.
 */
@Composable
fun PlayingIndicatorBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = LocalPhoenixGlass.current.accent,
) {
    val transition = rememberInfiniteTransition(label = "eq_bars")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(tween(510, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.40f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3",
    )
    val bar4 by transition.animateFloat(
        initialValue = 0.80f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(tween(460, easing = LinearEasing), RepeatMode.Reverse),
        label = "b4",
    )
    val bar5 by transition.animateFloat(
        initialValue = 0.32f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(490, easing = LinearEasing), RepeatMode.Reverse),
        label = "b5",
    )

    Row(
        modifier = modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val heights = if (isPlaying) {
            listOf(bar1, bar2, bar3, bar4, bar5)
        } else {
            listOf(0.30f, 0.58f, 0.82f, 0.50f, 0.28f)
        }
        heights.forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.2.dp)
                    .fillMaxHeight(frac)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

/**
 * Minimal transparent top header with clean typography, optional leading mascot badge, and Settings button.
 */
@Composable
fun PhoenixTopHeader(
    title: String,
    subtitle: String? = null,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingContent != null) {
            leadingContent()
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = InkSecondary.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailingContent != null) {
            trailingContent()
            Spacer(modifier = Modifier.width(4.dp))
        }
        Surface(
            onClick = onSettingsClick,
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.26f),
            border = BorderStroke(0.8.dp, GlassWhiteMid),
            modifier = Modifier.testTag("settings_button"),
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.nav_settings),
                    tint = InkPrimary,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

/**
 * Sleek translucent floating mini-player with warm yellow hairline progress bar.
 */
@Composable
fun MiniPlayerBar(
    playbackState: PlaybackUiState,
    onExpandClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = playbackState.currentTrack ?: return
    val glass = LocalPhoenixGlass.current
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .padding(horizontal = 14.dp)
            .testTag("mini_player_bar"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xD9161820),
                            glass.ambientGlow.copy(alpha = 0.62f),
                        )
                    )
                )
                .border(0.8.dp, GlassWhiteHigh, RoundedCornerShape(20.dp))
                .clickable(onClick = onExpandClick),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AlbumArtworkImage(
                        artworkUri = track.albumArtUri,
                        contentDescription = track.album,
                        cornerRadius = 10.dp,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onPlayPauseClick,
                        modifier = Modifier.testTag("mini_play_pause_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(1.2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                .background(Color.Black.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                tint = InkPrimary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                    IconButton(
                        onClick = onNextClick,
                        modifier = Modifier.testTag("mini_next_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next track",
                            tint = InkPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp),
                    color = glass.accent,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    }
}

private data class NavPillTab(
    val destination: MainDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

/**
 * Translucent dark floating navigation pill respecting navigationBarsPadding().
 */
@Composable
fun FloatingGlassPillDock(
    currentDestination: MainDestination,
    onNavigate: (MainDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalPhoenixGlass.current
    val tabs = listOf(
        NavPillTab(MainDestination.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
        NavPillTab(MainDestination.LIBRARY, "Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
        NavPillTab(MainDestination.SEARCH, "Search", Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
        NavPillTab(MainDestination.PLAYLISTS, "Playlists", Icons.Rounded.QueueMusic, Icons.Outlined.QueueMusic, "nav_playlists"),
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(Color(0xD4101218))
                .border(0.8.dp, GlassWhiteHigh, RoundedCornerShape(30.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val selected = currentDestination == tab.destination
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) glass.accent.copy(alpha = 0.20f) else Color.Transparent,
                        animationSpec = spring(stiffness = 500f),
                        label = "pill_bg",
                    )
                    val tintColor by animateColorAsState(
                        targetValue = if (selected) glass.accent else InkSecondary,
                        animationSpec = tween(200),
                        label = "pill_tint",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(pillColor)
                            .clickable { onNavigate(tab.destination) }
                            .padding(vertical = 8.dp)
                            .testTag(tab.testTag),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = tintColor,
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = tintColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionRequestCard(
    onGrantClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalPhoenixGlass.current
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(24.dp),
        accentTinted = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_library),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(0.8.dp, GlassWhiteMid, RoundedCornerShape(18.dp)),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.permission_title),
                style = MaterialTheme.typography.headlineMedium,
                color = InkPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.permission_body),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(GlassWhiteLow)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = glass.accent,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Offline only · Zero network access",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onGrantClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = glass.accent,
                    contentColor = ObsidianVoid,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("grant_permission_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_grant_permission),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenSettingsClick,
                border = BorderStroke(1.dp, GlassWhiteMid),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_app_settings_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_open_settings),
                    color = InkPrimary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
fun EmptyLibraryCard(
    isScanning: Boolean,
    onRescanClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalPhoenixGlass.current
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_library),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(0.8.dp, GlassWhiteMid, RoundedCornerShape(18.dp)),
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.empty_library_title),
                style = MaterialTheme.typography.headlineMedium,
                color = InkPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.empty_library_body),
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onRescanClick,
                enabled = !isScanning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = glass.accent,
                    contentColor = ObsidianVoid,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("rescan_library_button"),
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        color = ObsidianVoid,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Scanning…", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_rescan),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeading(
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = InkPrimary,
        )
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = LocalPhoenixGlass.current.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}
