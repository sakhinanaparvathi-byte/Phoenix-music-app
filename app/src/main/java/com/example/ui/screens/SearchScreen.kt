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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AudioTrack
import com.example.model.PlaybackUiState
import com.example.ui.components.AlbumArtworkImage
import com.example.ui.components.EmptyLibraryCard
import com.example.ui.components.GlassCard
import com.example.ui.components.PermissionRequestCard
import com.example.ui.components.PhoenixTopHeader
import com.example.ui.components.TrackRow
import com.example.ui.theme.GlassWhiteLow
import com.example.ui.theme.GlassWhiteMid
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.LocalPhoenixGlass
import com.example.ui.viewmodel.LibraryUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    results: List<AudioTrack>,
    libraryState: LibraryUiState,
    playbackState: PlaybackUiState,
    favouriteIds: Set<Long>,
    bottomPadding: Dp,
    onQueryChange: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onGrantPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRescanClick: () -> Unit,
    onPlayTrack: (List<AudioTrack>, Int, Boolean) -> Unit,
    onTrackMore: (AudioTrack) -> Unit,
) {
    val glass = LocalPhoenixGlass.current
    val matchingAlbums = remember(query, libraryState.albums) {
        val q = query.trim()
        if (q.isEmpty()) emptyList()
        else libraryState.albums.filter {
            it.name.contains(q, ignoreCase = true) || it.artist.contains(q, ignoreCase = true)
        }.take(8)
    }
    val matchingArtists = remember(query, libraryState.artists) {
        val q = query.trim()
        if (q.isEmpty()) emptyList()
        else libraryState.artists.filter {
            it.name.contains(q, ignoreCase = true)
        }.take(8)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        PhoenixTopHeader(
            title = "Search",
            subtitle = "Songs · Albums · Artists",
            onSettingsClick = onSettingsClick,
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        color = InkTertiary,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = glass.accent,
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Clear search",
                                tint = InkSecondary,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = GlassWhiteLow,
                    unfocusedContainerColor = GlassWhiteLow,
                    focusedBorderColor = glass.accent.copy(alpha = 0.72f),
                    unfocusedBorderColor = GlassWhiteMid,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary,
                    cursorColor = glass.accent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input"),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (query.isBlank()) {
            val suggestions = libraryState.artists.take(8).map { it.name } +
                libraryState.albums.take(6).map { it.name }
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomPadding),
            ) {
                if (suggestions.isNotEmpty()) {
                    item {
                        Text(
                            text = "Quick Filter",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            suggestions.distinct().take(12).forEach { chip ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(GlassWhiteLow)
                                        .border(0.8.dp, GlassWhiteMid, RoundedCornerShape(50))
                                        .clickable { onQueryChange(chip) }
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                ) {
                                    Text(
                                        text = chip,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (results.isEmpty() && matchingAlbums.isEmpty() && matchingArtists.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = InkTertiary,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No matches for \"$query\"",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try a different song title, artist, or album.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary,
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomPadding),
            ) {
                if (matchingAlbums.isNotEmpty()) {
                    item {
                        Text(
                            text = "Albums",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(matchingAlbums, key = { "s_alb_${it.id}_${it.name}" }) { album ->
                                Column(
                                    modifier = Modifier
                                        .width(122.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onPlayTrack(album.tracks, 0, false) },
                                ) {
                                    AlbumArtworkImage(
                                        artworkUri = album.albumArtUri,
                                        contentDescription = album.name,
                                        cornerRadius = 12.dp,
                                        modifier = Modifier.size(122.dp),
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(album.name, style = MaterialTheme.typography.titleSmall, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(album.artist, style = MaterialTheme.typography.bodySmall, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                if (matchingArtists.isNotEmpty()) {
                    item {
                        Text(
                            text = "Artists",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(matchingArtists, key = { "s_art_${it.name}" }) { artist ->
                                GlassCard(
                                    shape = RoundedCornerShape(50),
                                    onClick = { onPlayTrack(artist.tracks, 0, false) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        AlbumArtworkImage(
                                            artworkUri = artist.sampleArtworkUri,
                                            contentDescription = artist.name,
                                            cornerRadius = 20.dp,
                                            modifier = Modifier.size(34.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(artist.name, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                if (results.isNotEmpty()) {
                    item {
                        Text(
                            text = "Songs (${results.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                    }
                    itemsIndexed(results, key = { _, t -> "search_${t.id}" }) { index, track ->
                        TrackRow(
                            track = track,
                            isCurrent = playbackState.currentTrack?.id == track.id,
                            isPlaying = playbackState.isPlaying,
                            isFavourite = favouriteIds.contains(track.id),
                            onClick = { onPlayTrack(results, index, false) },
                            onMoreClick = { onTrackMore(track) },
                        )
                    }
                }
            }
        }
    }
}
