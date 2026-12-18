package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.AudioTrack
import com.example.model.PlaybackUiState
import com.example.model.SortOption
import com.example.ui.components.AlbumArtworkImage
import com.example.ui.components.EmptyLibraryCard
import com.example.ui.components.GlassCard
import com.example.ui.components.PermissionRequestCard
import com.example.ui.components.PhoenixTopHeader
import com.example.ui.components.PlayingIndicatorBars
import com.example.ui.components.TrackRow
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.GlassWhiteMid
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.LocalPhoenixGlass
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.viewmodel.LibraryUiState

private enum class LibraryTab(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    FOLDERS("Folders"),
    RECENT("Recent"),
    FAVOURITES("Favourites"),
}

@Composable
fun LibraryScreen(
    libraryState: LibraryUiState,
    playbackState: PlaybackUiState,
    favouriteIds: Set<Long>,
    sortOption: SortOption,
    selectedAlbum: AlbumSummary?,
    selectedArtist: ArtistSummary?,
    bottomPadding: Dp,
    onSelectAlbum: (AlbumSummary?) -> Unit,
    onSelectArtist: (ArtistSummary?) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onSettingsClick: () -> Unit,
    onGrantPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRescanClick: () -> Unit,
    onPlayTrack: (List<AudioTrack>, Int, Boolean) -> Unit,
    onTrackMore: (AudioTrack) -> Unit,
) {
    var activeTab by remember { mutableStateOf(LibraryTab.ALBUMS) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }

    val folders = remember(libraryState.tracks) {
        libraryState.tracks.groupBy { it.folderName }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
    }

    if (selectedAlbum != null) {
        BackHandler { onSelectAlbum(null) }
        CollectionDetailView(
            title = selectedAlbum.name,
            subtitle = "${selectedAlbum.artist} · ${selectedAlbum.trackCount} tracks",
            artworkUri = selectedAlbum.albumArtUri,
            tracks = selectedAlbum.tracks,
            playbackState = playbackState,
            favouriteIds = favouriteIds,
            bottomPadding = bottomPadding,
            onBack = { onSelectAlbum(null) },
            onPlayTrack = onPlayTrack,
            onTrackMore = onTrackMore,
        )
        return
    }

    if (selectedArtist != null) {
        BackHandler { onSelectArtist(null) }
        CollectionDetailView(
            title = selectedArtist.name,
            subtitle = "${selectedArtist.albumCount} albums · ${selectedArtist.trackCount} tracks",
            artworkUri = selectedArtist.sampleArtworkUri,
            tracks = selectedArtist.tracks,
            playbackState = playbackState,
            favouriteIds = favouriteIds,
            bottomPadding = bottomPadding,
            onBack = { onSelectArtist(null) },
            onPlayTrack = onPlayTrack,
            onTrackMore = onTrackMore,
        )
        return
    }

    selectedFolder?.let { folderName ->
        val folderTracks = folders[folderName].orEmpty()
        BackHandler { selectedFolder = null }
        CollectionDetailView(
            title = folderName,
            subtitle = "${folderTracks.size} tracks in folder",
            artworkUri = folderTracks.firstOrNull { it.albumArtUri != null }?.albumArtUri,
            tracks = folderTracks,
            playbackState = playbackState,
            favouriteIds = favouriteIds,
            bottomPadding = bottomPadding,
            onBack = { selectedFolder = null },
            onPlayTrack = onPlayTrack,
            onTrackMore = onTrackMore,
        )
        return
    }

    val glass = LocalPhoenixGlass.current
    val favouriteTracks = remember(libraryState.tracks, favouriteIds) {
        libraryState.tracks.filter { favouriteIds.contains(it.id) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        PhoenixTopHeader(
            title = "Library",
            subtitle = if (libraryState.hasAudioPermission) {
                "${libraryState.tracks.size} Songs · ${libraryState.albums.size} Albums · ${folders.size} Folders"
            } else {
                "Local Storage"
            },
            onSettingsClick = onSettingsClick,
            trailingContent = {
                if (libraryState.hasAudioPermission) {
                    IconButton(onClick = onRescanClick, enabled = !libraryState.isScanning) {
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

        if (!libraryState.hasAudioPermission) {
            Spacer(modifier = Modifier.height(16.dp))
            PermissionRequestCard(
                onGrantClick = onGrantPermission,
                onOpenSettingsClick = onOpenAppSettings,
            )
            return@Column
        }

        if (libraryState.tracks.isEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            EmptyLibraryCard(
                isScanning = libraryState.isScanning,
                onRescanClick = onRescanClick,
            )
            return@Column
        }

        // Scrollable translucent glass category pills: Songs, Albums, Artists, Folders, Recent, Favourites
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(LibraryTab.entries) { tab ->
                val selected = activeTab == tab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) glass.accent.copy(alpha = 0.22f) else GlassWhiteLow)
                        .border(
                            0.8.dp,
                            if (selected) glass.accent.copy(alpha = 0.65f) else GlassWhiteMid,
                            RoundedCornerShape(50),
                        )
                        .clickable { activeTab = tab }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                        .testTag("library_tab_${tab.name.lowercase()}"),
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) glass.accent else InkPrimary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (activeTab) {
            LibraryTab.SONGS -> {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(SortOption.entries) { option ->
                        val selected = option == sortOption
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                                .border(0.6.dp, if (selected) Color.White.copy(alpha = 0.45f) else GlassWhiteMid, RoundedCornerShape(50))
                                .clickable { onSortChange(option) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) InkPrimary else InkSecondary,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding),
                ) {
                    item {
                        PlayShuffleHeaderRow(
                            onPlayAll = { onPlayTrack(libraryState.tracks, 0, false) },
                            onShuffle = { onPlayTrack(libraryState.tracks.shuffled(), 0, true) },
                        )
                    }
                    itemsIndexed(libraryState.tracks, key = { _, t -> "lib_${t.id}" }) { index, track ->
                        TrackRow(
                            track = track,
                            isCurrent = playbackState.currentTrack?.id == track.id,
                            isPlaying = playbackState.isPlaying,
                            isFavourite = favouriteIds.contains(track.id),
                            onClick = { onPlayTrack(libraryState.tracks, index, false) },
                            onMoreClick = { onTrackMore(track) },
                        )
                    }
                }
            }

            LibraryTab.ALBUMS -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = bottomPadding),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(libraryState.albums, key = { "${it.id}_${it.name}" }) { album ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectAlbum(album) },
                        ) {
                            AlbumArtworkImage(
                                artworkUri = album.albumArtUri,
                                contentDescription = album.name,
                                cornerRadius = 14.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${album.artist} · ${album.trackCount} songs",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            LibraryTab.ARTISTS -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(libraryState.artists, key = { it.name }) { artist ->
                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            onClick = { onSelectArtist(artist) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AlbumArtworkImage(
                                    artworkUri = artist.sampleArtworkUri,
                                    contentDescription = artist.name,
                                    cornerRadius = 28.dp,
                                    modifier = Modifier.size(54.dp),
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artist.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${artist.albumCount} albums · ${artist.trackCount} songs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                                        .clickable { onPlayTrack(artist.tracks, 0, false) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play ${artist.name}",
                                        tint = InkPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.FOLDERS -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp).let {
                        PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding)
                    },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(folders.entries.toList(), key = { it.key }) { (folderName, tracks) ->
                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            onClick = { selectedFolder = folderName },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GlassWhiteLow),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Folder,
                                        contentDescription = null,
                                        tint = glass.accent,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folderName, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                    Text("${tracks.size} audio files", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.RECENT -> {
                SimpleTrackListTab(
                    emptyText = "Play a song to start your listening history.",
                    tracks = libraryState.recentlyPlayed,
                    playbackState = playbackState,
                    favouriteIds = favouriteIds,
                    bottomPadding = bottomPadding,
                    onPlayTrack = onPlayTrack,
                    onTrackMore = onTrackMore,
                )
            }

            LibraryTab.FAVOURITES -> {
                SimpleTrackListTab(
                    emptyText = "Tap the heart icon on any track to save it here.",
                    tracks = favouriteTracks,
                    playbackState = playbackState,
                    favouriteIds = favouriteIds,
                    bottomPadding = bottomPadding,
                    onPlayTrack = onPlayTrack,
                    onTrackMore = onTrackMore,
                )
            }
        }
    }
}

@Composable
private fun PlayShuffleHeaderRow(
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
) {
    val glass = LocalPhoenixGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            onClick = onPlayAll,
            colors = ButtonDefaults.buttonColors(
                containerColor = glass.accent,
                contentColor = ObsidianVoid,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .height(44.dp),
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Play All")
        }
        OutlinedButton(
            onClick = onShuffle,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.55f)),
            modifier = Modifier
                .weight(1f)
                .height(44.dp),
        ) {
            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Shuffle", color = InkPrimary)
        }
    }
}

@Composable
private fun SimpleTrackListTab(
    emptyText: String,
    tracks: List<AudioTrack>,
    playbackState: PlaybackUiState,
    favouriteIds: Set<Long>,
    bottomPadding: Dp,
    onPlayTrack: (List<AudioTrack>, Int, Boolean) -> Unit,
    onTrackMore: (AudioTrack) -> Unit,
) {
    if (tracks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(emptyText, style = MaterialTheme.typography.bodyMedium, color = InkSecondary)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding),
    ) {
        item {
            PlayShuffleHeaderRow(
                onPlayAll = { onPlayTrack(tracks, 0, false) },
                onShuffle = { onPlayTrack(tracks.shuffled(), 0, true) },
            )
        }
        itemsIndexed(tracks, key = { idx, t -> "tab_${idx}_${t.id}" }) { index, track ->
            TrackRow(
                track = track,
                isCurrent = playbackState.currentTrack?.id == track.id,
                isPlaying = playbackState.isPlaying,
                isFavourite = favouriteIds.contains(track.id),
                onClick = { onPlayTrack(tracks, index, false) },
                onMoreClick = { onTrackMore(track) },
            )
        }
    }
}

@Composable
internal fun CollectionDetailView(
    title: String,
    subtitle: String,
    artworkUri: android.net.Uri?,
    tracks: List<AudioTrack>,
    playbackState: PlaybackUiState,
    favouriteIds: Set<Long>,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayTrack: (List<AudioTrack>, Int, Boolean) -> Unit,
    onTrackMore: (AudioTrack) -> Unit,
    headerActions: (@Composable () -> Unit)? = null,
) {
    val glass = LocalPhoenixGlass.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomPadding),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = InkPrimary,
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                headerActions?.invoke()
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AlbumArtworkImage(
                    artworkUri = artworkUri,
                    contentDescription = title,
                    cornerRadius = 16.dp,
                    modifier = Modifier.size(196.dp),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                )
                Spacer(modifier = Modifier.height(18.dp))
                if (tracks.isNotEmpty()) {
                    PlayShuffleHeaderRow(
                        onPlayAll = { onPlayTrack(tracks, 0, false) },
                        onShuffle = { onPlayTrack(tracks.shuffled(), 0, true) },
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
        itemsIndexed(tracks, key = { idx, t -> "detail_${idx}_${t.id}" }) { index, track ->
            val isActive = playbackState.currentTrack?.id == track.id
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isActive) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                    .clickable { onPlayTrack(tracks, index, false) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.width(28.dp), contentAlignment = Alignment.CenterStart) {
                        if (isActive) {
                            PlayingIndicatorBars(isPlaying = playbackState.isPlaying, color = glass.accent)
                        } else {
                            Text(
                                text = "${index + 1}.",
                                style = MonoMetricStyle.copy(color = InkSecondary),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isActive) glass.accent else InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isActive) glass.accent.copy(alpha = 0.8f) else InkTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = com.example.model.formatDuration(track.durationMs),
                        style = MonoMetricStyle.copy(color = if (isActive) glass.accent else InkSecondary),
                    )
                    IconButton(onClick = { onTrackMore(track) }) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Outlined.MoreVert,
                            contentDescription = "Track options",
                            tint = InkSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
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
