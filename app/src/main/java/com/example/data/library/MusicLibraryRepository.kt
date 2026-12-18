package com.example.data.library

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.AudioTrack
import com.example.model.SortOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MusicLibraryRepository(private val context: Context) {

    private val albumArtBaseUri: Uri = Uri.parse("content://media/external/audio/albumart")

    suspend fun scanAudioFiles(): List<AudioTrack> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<AudioTrack>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.DURATION} >= ? AND (${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%')"
        val selectionArgs = arrayOf("1000")
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                selectionArgs,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    -1
                }

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Untitled Track"
                    val rawArtist = cursor.getString(artistCol)
                    val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Unknown Artist" else rawArtist
                    val rawAlbum = cursor.getString(albumCol)
                    val album = if (rawAlbum.isNullOrBlank() || rawAlbum == "<unknown>") "Single / Unknown" else rawAlbum
                    val albumId = cursor.getLong(albumIdCol)
                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
                    val dateAddedSec = cursor.getLong(dateAddedCol).coerceAtLeast(0L)
                    val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val mimeType = cursor.getString(mimeCol) ?: "audio/mpeg"

                    val folderName = resolveFolderName(
                        relPath = if (relPathCol >= 0) cursor.getString(relPathCol) else null,
                        dataPath = if (dataCol >= 0) cursor.getString(dataCol) else null,
                    )

                    val contentUri = ContentUris.withAppendedId(collection, id)
                    val albumArtUri = if (albumId > 0L) {
                        ContentUris.withAppendedId(albumArtBaseUri, albumId)
                    } else {
                        null
                    }

                    // Exclude very tiny ringtone/notification folders if not flagged as music
                    if (folderName.equals("Notifications", ignoreCase = true) ||
                        folderName.equals("Ringtones", ignoreCase = true) ||
                        folderName.equals("Alarms", ignoreCase = true)
                    ) {
                        continue
                    }

                    tracks += AudioTrack(
                        id = id,
                        contentUri = contentUri,
                        title = title,
                        artist = artist,
                        album = album,
                        albumId = albumId,
                        albumArtUri = albumArtUri,
                        durationMs = durationMs,
                        dateAddedSec = dateAddedSec,
                        sizeBytes = sizeBytes,
                        mimeType = mimeType,
                        folderName = folderName,
                    )
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptyList()
        } catch (_: Exception) {
            return@withContext emptyList()
        }

        tracks
    }

    private fun resolveFolderName(relPath: String?, dataPath: String?): String {
        val candidate = relPath?.trim('/')?.substringAfterLast('/')
        if (!candidate.isNullOrBlank()) return candidate
        if (!dataPath.isNullOrBlank()) {
            val parent = dataPath.substringBeforeLast('/', "")
            val leaf = parent.substringAfterLast('/', "")
            if (leaf.isNotBlank()) return leaf
        }
        return "Music"
    }

    fun sortTracks(tracks: List<AudioTrack>, sortOption: SortOption): List<AudioTrack> {
        return when (sortOption) {
            SortOption.TITLE -> tracks.sortedBy { it.title.lowercase() }
            SortOption.ARTIST -> tracks.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
            SortOption.ALBUM -> tracks.sortedWith(compareBy({ it.album.lowercase() }, { it.title.lowercase() }))
            SortOption.RECENTLY_ADDED -> tracks.sortedByDescending { it.dateAddedSec }
            SortOption.DURATION -> tracks.sortedByDescending { it.durationMs }
        }
    }

    fun groupByAlbum(tracks: List<AudioTrack>): List<AlbumSummary> {
        return tracks.groupBy { it.albumId to it.album }
            .values
            .map { albumTracks ->
                val first = albumTracks.first()
                AlbumSummary(
                    id = first.albumId,
                    name = first.album,
                    artist = first.artist,
                    albumArtUri = first.albumArtUri,
                    trackCount = albumTracks.size,
                    tracks = albumTracks.sortedBy { it.title.lowercase() },
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun groupByArtist(tracks: List<AudioTrack>): List<ArtistSummary> {
        return tracks.groupBy { it.artist }
            .entries
            .map { (artistName, artistTracks) ->
                ArtistSummary(
                    name = artistName,
                    trackCount = artistTracks.size,
                    albumCount = artistTracks.map { it.albumId }.distinct().size,
                    sampleArtworkUri = artistTracks.firstOrNull { it.albumArtUri != null }?.albumArtUri,
                    tracks = artistTracks.sortedBy { it.title.lowercase() },
                )
            }
            .sortedBy { it.name.lowercase() }
    }
}
