package com.example.data.library

import com.example.data.local.FavouriteDao
import com.example.data.local.FavouriteEntity
import com.example.data.local.PlaylistDao
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.RecentTrackDao
import com.example.data.local.RecentTrackEntity
import com.example.model.PlaylistSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlaylistRepository(
    private val playlistDao: PlaylistDao,
    private val favouriteDao: FavouriteDao,
    private val recentTrackDao: RecentTrackDao,
) {
    val playlists: Flow<List<PlaylistSummary>> = playlistDao.observePlaylistsWithTracks().map { list ->
        list.map { item ->
            PlaylistSummary(
                id = item.playlist.id,
                name = item.playlist.name,
                createdAt = item.playlist.createdAt,
                updatedAt = item.playlist.updatedAt,
                trackIds = item.trackRefs.sortedBy { it.position }.map { it.trackId },
            )
        }
    }

    val favouriteIds: Flow<Set<Long>> = favouriteDao.observeFavouriteIds().map { it.toLinkedSet() }

    val recentTrackIds: Flow<List<Long>> = recentTrackDao.observeRecentTracks().map { list ->
        list.map { it.trackId }
    }

    suspend fun createPlaylist(name: String): Long {
        val clean = name.trim()
        if (clean.isEmpty()) return -1L
        return playlistDao.insertPlaylist(PlaylistEntity(name = clean))
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        playlistDao.renamePlaylist(playlistId, clean)
    }

    suspend fun deletePlaylist(playlistId: Long) {
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        val nextPosition = playlistDao.getMaxPosition(playlistId) + 1
        playlistDao.insertTrackRef(
            PlaylistTrackCrossRef(playlistId = playlistId, trackId = trackId, position = nextPosition)
        )
        playlistDao.touchPlaylist(playlistId)
    }

    suspend fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>) {
        if (trackIds.isEmpty()) return
        var pos = playlistDao.getMaxPosition(playlistId) + 1
        val refs = trackIds.distinct().map { id ->
            PlaylistTrackCrossRef(playlistId = playlistId, trackId = id, position = pos++)
        }
        playlistDao.insertTrackRefs(refs)
        playlistDao.touchPlaylist(playlistId)
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        playlistDao.removeTrackFromPlaylist(playlistId, trackId)
        playlistDao.touchPlaylist(playlistId)
    }

    suspend fun toggleFavourite(trackId: Long): Boolean {
        return if (favouriteDao.isFavourite(trackId)) {
            favouriteDao.removeFavourite(trackId)
            false
        } else {
            favouriteDao.addFavourite(FavouriteEntity(trackId = trackId))
            true
        }
    }

    suspend fun recordPlayed(trackId: Long) {
        val existing = recentTrackDao.getRecent(trackId)
        recentTrackDao.upsertRecent(
            RecentTrackEntity(
                trackId = trackId,
                playedAt = System.currentTimeMillis(),
                playCount = (existing?.playCount ?: 0) + 1,
            )
        )
    }

    private fun List<Long>.toLinkedSet(): Set<Long> = LinkedHashSet(this)
}
