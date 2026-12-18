package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AlbumSummary
import com.example.model.AudioTrack
import com.example.model.PlaybackUiState
import com.example.model.PlaylistSummary
import com.example.ui.components.AlbumArtworkImage
import com.example.ui.components.EmptyLibraryCard
import com.example.ui.components.GlassCard
import com.example.ui.components.PermissionRequestCard
import com.example.ui.components.PhoenixLoadingCard
import com.example.ui.components.PhoenixMascotBadge
import com.example.ui.components.PhoenixTopHeader
import com.example.ui.components.SectionHeading
import com.example.ui.components.TrackRow
import com.example.ui.theme.GlassWhiteHigh
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LocalPhoenixGlass
import com.example.ui.theme.ObsidianVoid
import com.example.ui.viewmodel.LibraryUiState

@Composable
fun HomeScreen(
    libraryState: LibraryUiState,
    playbackState: PlaybackUiState,
    favouriteIds: Set<Long>,
    favouriteTracks: List<AudioTrack>,
    playlists: List<PlaylistSummary>,
    bottomPadding: Dp,
    onSettingsClick: () -> Unit,
    onGrantPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRescanClick: () -> Unit,
    onPlayTrack: (List<AudioTrack>, Int, Boolean) -> Unit,
    onTrackMore: (AudioTrack) -> Unit,
    onNavigateLibrary: () -> Unit,
    onNavigatePlaylists: () -> Unit,
    onOpenAlbum: (AlbumSummary) -> Unit,
    onOpenPlaylist: (PlaylistSummary) -> Unit,
    onExpandNowPlaying: () -> Unit,
) {
    val glass = LocalPhoenixGlass.current

    val recentAlbums = remember(libraryState.recentlyPlayed, libraryState.albums) {
        val albumMap = libraryState.albums.associateBy { it.id }
        val ordered = libraryState.recentlyPlayed.mapNotNull { albumMap[it.albumId] }.distinctBy { it.id }
        if (ordered.isNotEmpty()) ordered else libraryState.albums.take(10)
    }

    val favouriteAlbums = remember(favouriteTracks, libraryState.albums) {
        val favAlbumIds = favouriteTracks.map { it.albumId }.toSet()
        libraryState.albums.filter { favAlbumIds.contains(it.id) }
    }

    val trackById = remember(libraryState.tracks) { libraryState.tracks.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomPadding),
    ) {
        item {
            val subtitle = if (libraryState.hasAudioPermission && libraryState.tracks.isNotEmpty()) {
                "${libraryState.tracks.size} Songs · ${libraryState.albums.size} Albums"
            } else {
                "Offline Audio Player"
            }
            PhoenixTopHeader(
                title = "PHOENIX",
                subtitle = subtitle,
                onSettingsClick = onSettingsClick,
                leadingContent = {
                    PhoenixMascotBadge(
                        size = 40.dp,
                        cornerRadius = 11.dp,
                        modifier = Modifier.testTag("home_mascot_logo"),
                    )
                },
                trailingContent = {
                    if (libraryState.hasAudioPermission) {
                        IconButton(
                            onClick = onRescanClick,
                            enabled = !libraryState.isScanning,
                            modifier = Modifier.testTag("home_rescan_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Rescan library",
                                tint = InkSecondary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                },
            )
        }

        if (!libraryState.hasAudioPermission) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                PermissionRequestCard(
                    onGrantClick = onGrantPermission,
                    onOpenSettingsClick = onOpenAppSettings,
                )
            }
            return@LazyColumn
        }

        if (libraryState.isScanning && !libraryState.hasScannedOnce) {
            item {
                Spacer(modifier = Modifier.height(24.dp))
                PhoenixLoadingCard()
            }
            return@LazyColumn
        }

        if (libraryState.tracks.isEmpty()) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                EmptyLibraryCard(
                    isScanning = libraryState.isScanning,
                    onRescanClick = onRescanClick,
                )
            }
            return@LazyColumn
        }

        // Continue Listening hero card over the blurred album art canvas
        item {
            val heroTrack = playbackState.currentTrack ?: libraryState.recentlyPlayed.firstOrNull() ?: libraryState.tracks.first()
            val progress = if (playbackState.currentTrack?.id == heroTrack.id && playbackState.durationMs > 0L) {
                (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }

            Spacer(modifier = Modifier.height(6.dp))
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(22.dp),
                accentTinted = true,
                onClick = {
                    if (playbackState.currentTrack != null) {
                        onExpandNowPlaying()
                    } else {
                        val idx = libraryState.tracks.indexOfFirst { it.id == heroTrack.id }.coerceAtLeast(0)
                        onPlayTrack(libraryState.tracks, idx, false)
                    }
                },
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AlbumArtworkImage(
                            artworkUri = heroTrack.albumArtUri,
                            contentDescription = heroTrack.album,
                            cornerRadius = 14.dp,
                            modifier = Modifier.size(84.dp),
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (playbackState.currentTrack != null) "CONTINUE LISTENING" else "FEATURED TRACK",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accent,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = heroTrack.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${heroTrack.artist} · ${heroTrack.album}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .border(1.4.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                                        .background(Color.White.copy(alpha = 0.10f))
                                        .clickable {
                                            val idx = libraryState.tracks.indexOfFirst { it.id == heroTrack.id }.coerceAtLeast(0)
                                            onPlayTrack(libraryState.tracks, idx, false)
                                        }
                                        .testTag("home_play_hero_button"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying && playbackState.currentTrack?.id == heroTrack.id) {
                                            Icons.Rounded.Pause
                                        } else {
                                            Icons.Rounded.PlayArrow
                                        },
                                        contentDescription = "Play",
                                        tint = InkPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(GlassWhiteLow)
                                        .border(0.8.dp, GlassWhiteHigh, RoundedCornerShape(50))
                                        .clickable {
                                            onPlayTrack(libraryState.tracks.shuffled(), 0, true)
                                        }
                                        .padding(horizontal = 14.dp)
                                        .testTag("home_shuffle_all_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shuffle,
                                        contentDescription = null,
                                        tint = glass.accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Shuffle All",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = InkPrimary,
                                    )
                                }
                            }
                        }
                    }
                    if (progress > 0f) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp),
                            color = glass.accent,
                            trackColor = Color.White.copy(alpha = 0.14f),
                            strokeCap = StrokeCap.Round,
                        )
                    }
                }
            }
        }

        // Recently Played Albums
        if (recentAlbums.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(26.dp))
                SectionHeading(
                    title = "Recently Played Albums",
                    actionLabel = "See all",
                    onActionClick = onNavigateLibrary,
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(recentAlbums, key = { "rec_alb_${it.id}_${it.name}" }) { album ->
                        HomeArtworkTile(
                            title = album.name,
                            subtitle = "${album.artist} · ${album.trackCount} tracks",
                            artworkUri = album.albumArtUri,
                            onClick = { onOpenAlbum(album) },
                        )
                    }
                }
            }
        }

        // Favourite Albums
        if (favouriteAlbums.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(26.dp))
                SectionHeading(
                    title = "Favourite Albums",
                    actionLabel = "Library",
                    onActionClick = onNavigateLibrary,
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(favouriteAlbums, key = { "fav_alb_${it.id}_${it.name}" }) { album ->
                        HomeArtworkTile(
                            title = album.name,
                            subtitle = album.artist,
                            artworkUri = album.albumArtUri,
                            badgeIcon = Icons.Rounded.Favorite,
                            onClick = { onOpenAlbum(album) },
                        )
                    }
                }
            }
        }

        // Playlists Quick Strip
        if (playlists.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(26.dp))
                SectionHeading(
                    title = "Your Playlists",
                    actionLabel = "Manage",
                    onActionClick = onNavigatePlaylists,
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(playlists, key = { "home_pl_${it.id}" }) { playlist ->
                        val coverUri = playlist.trackIds.firstNotNullOfOrNull { trackById[it]?.albumArtUri }
                        GlassCard(
                            shape = RoundedCornerShape(16.dp),
                            onClick = { onOpenPlaylist(playlist) },
                            modifier = Modifier.width(174.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AlbumArtworkImage(
                                    artworkUri = coverUri,
                                    contentDescription = playlist.name,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.size(44.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = playlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${playlist.trackCount} songs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recently Added Songs
        item {
            Spacer(modifier = Modifier.height(26.dp))
            SectionHeading(
                title = "Recently Added",
                actionLabel = "All songs",
                onActionClick = onNavigateLibrary,
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        itemsIndexed(libraryState.recentlyAdded.take(8), key = { _, t -> "added_${t.id}" }) { index, track ->
            TrackRow(
                track = track,
                isCurrent = playbackState.currentTrack?.id == track.id,
                isPlaying = playbackState.isPlaying,
                isFavourite = favouriteIds.contains(track.id),
                onClick = { onPlayTrack(libraryState.recentlyAdded, index, false) },
                onMoreClick = { onTrackMore(track) },
            )
        }
    }
}

@Composable
private fun HomeArtworkTile(
    title: String,
    subtitle: String,
    artworkUri: android.net.Uri?,
    onClick: () -> Unit,
    badgeIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val glass = LocalPhoenixGlass.current
    Column(
        modifier = Modifier
            .width(142.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(2.dp),
    ) {
        Box {
            AlbumArtworkImage(
                artworkUri = artworkUri,
                contentDescription = title,
                cornerRadius = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            )
            if (badgeIcon != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.56f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = glass.accent,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
