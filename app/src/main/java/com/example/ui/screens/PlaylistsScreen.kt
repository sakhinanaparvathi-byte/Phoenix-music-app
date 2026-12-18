package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AudioTrack
import com.example.model.PlaybackUiState
import com.example.model.PlaylistSummary
import com.example.ui.components.AlbumArtworkImage
import com.example.ui.components.GlassCard
import com.example.ui.components.PhoenixTopHeader
import com.example.ui.components.PlaylistNameDialog
import com.example.ui.components.TrackRow
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.LocalPhoenixGlass
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusDanger

@Composable
fun PlaylistsScreen(
    playlists: List<PlaylistSummary>,
    allTracks: List<AudioTrack>,
    favouriteTracks: List<AudioTrack>,
    favouriteIds: Set<Long>,
    playbackState: PlaybackUiState,
    selectedPlaylistId: Long?,
    viewingFavourites: Boolean,
    bottomPadding: Dp,
    onSelectPlaylistId: (Long?) -> Unit,
    onViewFavourites: (Boolean) -> Unit,
    onSettingsClick: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (PlaylistSummary) -> Unit,
    onAddTracksToPlaylist: (PlaylistSummary, List<Long>) -> Unit,
    onRemoveTrackFromPlaylist: (Long, Long) -> Unit,
    onPlayTrack: (List<AudioTrack>, Int, Boolean) -> Unit,
    onTrackMore: (AudioTrack, ((AudioTrack) -> Unit)?) -> Unit,
) {
    val glass = LocalPhoenixGlass.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<PlaylistSummary?>(null) }
    var deleteTarget by remember { mutableStateOf<PlaylistSummary?>(null) }
    var addSongsTarget by remember { mutableStateOf<PlaylistSummary?>(null) }

    val selectedPlaylist = playlists.firstOrNull { it.id == selectedPlaylistId }
    val trackMap = remember(allTracks) { allTracks.associateBy { it.id } }

    if (viewingFavourites) {
        BackHandler { onViewFavourites(false) }
        CollectionDetailView(
            title = "Favourites",
            subtitle = "${favouriteTracks.size} ${if (favouriteTracks.size == 1) "track" else "tracks"}",
            artworkUri = favouriteTracks.firstOrNull { it.albumArtUri != null }?.albumArtUri,
            tracks = favouriteTracks,
            playbackState = playbackState,
            favouriteIds = favouriteIds,
            bottomPadding = bottomPadding,
            onBack = { onViewFavourites(false) },
            onPlayTrack = onPlayTrack,
            onTrackMore = { track -> onTrackMore(track, null) },
        )
        return
    }

    if (selectedPlaylist != null) {
        BackHandler { onSelectPlaylistId(null) }
        val resolvedTracks = remember(selectedPlaylist.trackIds, trackMap) {
            selectedPlaylist.trackIds.mapNotNull { trackMap[it] }
        }
        CollectionDetailView(
            title = selectedPlaylist.name,
            subtitle = "${resolvedTracks.size} ${if (resolvedTracks.size == 1) "track" else "tracks"}",
            artworkUri = resolvedTracks.firstOrNull { it.albumArtUri != null }?.albumArtUri,
            tracks = resolvedTracks,
            playbackState = playbackState,
            favouriteIds = favouriteIds,
            bottomPadding = bottomPadding,
            onBack = { onSelectPlaylistId(null) },
            onPlayTrack = onPlayTrack,
            onTrackMore = { track ->
                onTrackMore(track) { t ->
                    onRemoveTrackFromPlaylist(selectedPlaylist.id, t.id)
                }
            },
            headerActions = {
                IconButton(onClick = { addSongsTarget = selectedPlaylist }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add songs", tint = InkPrimary)
                }
                IconButton(onClick = { renameTarget = selectedPlaylist }) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Rename playlist", tint = InkPrimary)
                }
                IconButton(onClick = { deleteTarget = selectedPlaylist }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete playlist", tint = StatusDanger)
                }
            },
        )
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = bottomPadding),
        ) {
            item {
                PhoenixTopHeader(
                    title = "Playlists",
                    subtitle = "${playlists.size + 1} COLLECTIONS · ROOM STORAGE",
                    onSettingsClick = onSettingsClick,
                )
            }

            // Create new playlist hero action
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                ) {
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = glass.accent,
                            contentColor = ObsidianVoid,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("create_playlist_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create New Playlist", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // Built-in Favourites smart playlist card
            item {
                GlassCard(
                    shape = RoundedCornerShape(24.dp),
                    accentTinted = true,
                    onClick = { onViewFavourites(true) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .testTag("favourites_playlist_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(glass.accent.copy(alpha = 0.28f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = glass.accentSecondary,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Favourites",
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary,
                            )
                            Text(
                                text = "${favouriteTracks.size} ${if (favouriteTracks.size == 1) "track" else "tracks"} · Smart Collection",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                        if (favouriteTracks.isNotEmpty()) {
                            IconButton(onClick = { onPlayTrack(favouriteTracks, 0, false) }) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play favourites",
                                    tint = glass.accentSecondary,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }

            if (playlists.isEmpty()) {
                item {
                    GlassCard(
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = InkTertiary,
                                modifier = Modifier.size(36.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No custom playlists yet",
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Group your local tracks into moods, albums, or sessions.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                            )
                        }
                    }
                }
            } else {
                items(playlists, key = { it.id }) { playlist ->
                    val tracks = playlist.trackIds.mapNotNull { trackMap[it] }
                    val coverUri = tracks.firstOrNull { it.albumArtUri != null }?.albumArtUri
                    GlassCard(
                        shape = RoundedCornerShape(18.dp),
                        onClick = { onSelectPlaylistId(playlist.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlbumArtworkImage(
                                artworkUri = coverUri,
                                contentDescription = playlist.name,
                                cornerRadius = 12.dp,
                                modifier = Modifier.size(54.dp),
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${tracks.size} ${if (tracks.size == 1) "track" else "tracks"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                )
                            }
                            if (tracks.isNotEmpty()) {
                                IconButton(onClick = { onPlayTrack(tracks, 0, false) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play ${playlist.name}",
                                        tint = InkPrimary,
                                    )
                                }
                            }
                            IconButton(onClick = { deleteTarget = playlist }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete ${playlist.name}",
                                    tint = InkTertiary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        PlaylistNameDialog(
            title = "New Playlist",
            confirmLabel = "Create",
            onDismiss = { showCreateDialog = false },
            onConfirm = onCreatePlaylist,
        )
    }

    renameTarget?.let { target ->
        PlaylistNameDialog(
            title = "Rename Playlist",
            confirmLabel = "Save",
            initialValue = target.name,
            onDismiss = { renameTarget = null },
            onConfirm = { newName -> onRenamePlaylist(target.id, newName) },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = ObsidianElevated,
            title = { Text("Delete \"${target.name}\"?", color = InkPrimary) },
            text = {
                Text(
                    "This only removes the playlist. Your local audio files remain untouched.",
                    color = InkSecondary,
                )
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel", color = InkSecondary)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (selectedPlaylistId == target.id) onSelectPlaylistId(null)
                        onDeletePlaylist(target)
                        deleteTarget = null
                    }
                ) {
                    Text("Delete", color = StatusDanger)
                }
            },
        )
    }

    addSongsTarget?.let { target ->
        AddSongsMultiSelectSheet(
            allTracks = allTracks,
            existingIds = target.trackIds.toSet(),
            onDismiss = { addSongsTarget = null },
            onConfirm = { ids -> onAddTracksToPlaylist(target, ids) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSongsMultiSelectSheet(
    allTracks: List<AudioTrack>,
    existingIds: Set<Long>,
    onDismiss: () -> Unit,
    onConfirm: (List<Long>) -> Unit,
) {
    val glass = LocalPhoenixGlass.current
    val candidates = remember(allTracks, existingIds) { allTracks.filterNot { existingIds.contains(it.id) } }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }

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
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Add Songs", style = MaterialTheme.typography.headlineMedium, color = InkPrimary)
                Button(
                    onClick = {
                        onConfirm(selectedIds.toList())
                        onDismiss()
                    },
                    enabled = selectedIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = glass.accent,
                        contentColor = ObsidianVoid,
                    ),
                ) {
                    Text("Add (${selectedIds.size})")
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (candidates.isEmpty()) {
                Text(
                    "All discovered tracks are already in this playlist.",
                    color = InkSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(candidates, key = { it.id }) { track ->
                        val checked = selectedIds.contains(track.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedIds = if (checked) selectedIds - track.id else selectedIds + track.id
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (checked) glass.accent else InkTertiary,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist, style = MaterialTheme.typography.bodySmall, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
