package com.example

import android.app.Application
import com.example.data.library.MusicLibraryRepository
import com.example.data.library.PlaylistRepository
import com.example.data.local.PhoenixDatabase
import com.example.data.local.PreferencesRepository
import com.example.playback.EqualizerController
import com.example.playback.PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PhoenixApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: PhoenixDatabase by lazy { PhoenixDatabase.getInstance(this) }
    val musicRepository: MusicLibraryRepository by lazy { MusicLibraryRepository(this) }
    val playlistRepository: PlaylistRepository by lazy {
        PlaylistRepository(
            playlistDao = database.playlistDao(),
            favouriteDao = database.favouriteDao(),
            recentTrackDao = database.recentTrackDao(),
        )
    }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(this) }
    val equalizerController: EqualizerController by lazy { EqualizerController() }
    val playbackController: PlaybackController by lazy {
        PlaybackController(
            context = this,
            onTrackStarted = { trackId ->
                appScope.launch {
                    playlistRepository.recordPlayed(trackId)
                }
            },
        )
    }
}
