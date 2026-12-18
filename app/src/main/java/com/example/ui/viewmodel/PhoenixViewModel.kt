package com.example.ui.viewmodel

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PhoenixApp
import com.example.model.AlbumSummary
import com.example.model.AppPreferences
import com.example.model.ArtistSummary
import com.example.model.AudioTrack
import com.example.model.EqualizerPreset
import com.example.model.EqualizerState
import com.example.model.PlaybackUiState
import com.example.model.PlaylistSummary
import com.example.model.RepeatModeSetting
import com.example.model.SortOption
import com.example.model.WaveformStyle
import com.example.ui.theme.AdaptiveAccentColors
import com.example.ui.theme.ArtworkPaletteExtractor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainDestination(val route: String) {
    HOME("home"),
    LIBRARY("library"),
    SEARCH("search"),
    PLAYLISTS("playlists"),
    SETTINGS("settings"),
}

data class LibraryUiState(
    val hasAudioPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val isScanning: Boolean = false,
    val tracks: List<AudioTrack> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val artists: List<ArtistSummary> = emptyList(),
    val recentlyAdded: List<AudioTrack> = emptyList(),
    val recentlyPlayed: List<AudioTrack> = emptyList(),
    val totalDurationMs: Long = 0L,
    val hasScannedOnce: Boolean = false,
)

class PhoenixViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PhoenixApp
    private val musicRepository = app.musicRepository
    private val playlistRepository = app.playlistRepository
    private val preferencesRepository = app.preferencesRepository
    private val equalizerController = app.equalizerController
    private val playbackController = app.playbackController

    private val _rawTracks = MutableStateFlow<List<AudioTrack>>(emptyList())
    private val _hasAudioPermission = MutableStateFlow(checkAudioPermission())
    private val _hasNotificationPermission = MutableStateFlow(checkNotificationPermission())
    private val _isScanning = MutableStateFlow(false)
    private val _hasScannedOnce = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _adaptiveColors = MutableStateFlow(ArtworkPaletteExtractor.fallback())
    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)

    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    val adaptiveColors: StateFlow<AdaptiveAccentColors> = _adaptiveColors.asStateFlow()

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppPreferences(),
    )

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state

    val equalizerState: StateFlow<EqualizerState> = equalizerController.state

    val playlists: StateFlow<List<PlaylistSummary>> = playlistRepository.playlists.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val favouriteIds: StateFlow<Set<Long>> = playlistRepository.favouriteIds.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptySet(),
    )

    private val recentIds: StateFlow<List<Long>> = playlistRepository.recentTrackIds.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val libraryState: StateFlow<LibraryUiState> = combine(
        _rawTracks,
        preferences,
        recentIds,
        _hasAudioPermission,
        _isScanning,
    ) { rawTracks, prefs, recentIdList, hasPerm, scanning ->
        val sorted = musicRepository.sortTracks(rawTracks, prefs.sortOption)
        val byId = rawTracks.associateBy { it.id }
        val recPlayed = recentIdList.mapNotNull { byId[it] }
        val recAdded = rawTracks.sortedByDescending { it.dateAddedSec }.take(12)
        LibraryUiState(
            hasAudioPermission = hasPerm,
            hasNotificationPermission = _hasNotificationPermission.value,
            isScanning = scanning,
            tracks = sorted,
            albums = musicRepository.groupByAlbum(rawTracks),
            artists = musicRepository.groupByArtist(rawTracks),
            recentlyAdded = recAdded,
            recentlyPlayed = recPlayed,
            totalDurationMs = rawTracks.sumOf { it.durationMs },
            hasScannedOnce = _hasScannedOnce.value,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState(hasAudioPermission = checkAudioPermission()),
    )

    val favouriteTracks: StateFlow<List<AudioTrack>> = combine(
        _rawTracks,
        favouriteIds,
    ) { tracks, favIds ->
        val map = tracks.associateBy { it.id }
        favIds.mapNotNull { map[it] }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val searchResults: StateFlow<List<AudioTrack>> = combine(
        _rawTracks,
        _searchQuery,
    ) { tracks, query ->
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            emptyList()
        } else {
            tracks.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.artist.contains(trimmed, ignoreCase = true) ||
                    it.album.contains(trimmed, ignoreCase = true)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    init {
        playbackController.connect()
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            equalizerController.restorePreferences(
                enabled = prefs.eqEnabled,
                preset = prefs.eqPreset,
                bandLevelsMb = prefs.eqBandLevelsMb,
            )
            playbackController.setSleepFadeEnabled(prefs.sleepFadeEnabled)
            playbackController.applyPersistedPlaybackPrefs(
                speed = prefs.defaultPlaybackSpeed,
                shuffleEnabled = prefs.shuffleEnabled,
                repeatMode = prefs.repeatMode,
            )
        }
        viewModelScope.launch {
            combine(
                playbackState.map { it.currentTrack?.albumArtUri }.distinctUntilChanged(),
                preferences.map { it.adaptiveThemeEnabled }.distinctUntilChanged(),
            ) { artUri, adaptiveEnabled ->
                artUri to adaptiveEnabled
            }.collect { (artUri, adaptiveEnabled) ->
                _adaptiveColors.value = if (adaptiveEnabled) {
                    ArtworkPaletteExtractor.extract(getApplication(), artUri)
                } else {
                    ArtworkPaletteExtractor.fallback()
                }
            }
        }
        viewModelScope.launch {
            playbackState.map { it.errorMessage }.distinctUntilChanged().collect { msg ->
                if (!msg.isNullOrBlank()) {
                    _snackbarEvents.tryEmit(msg)
                    playbackController.clearError()
                }
            }
        }
        if (_hasAudioPermission.value) {
            rescanLibrary(silent = true)
        }
    }

    fun refreshPermissions() {
        val audio = checkAudioPermission()
        val notif = checkNotificationPermission()
        val newlyGranted = audio && !_hasAudioPermission.value
        _hasAudioPermission.value = audio
        _hasNotificationPermission.value = notif
        if (newlyGranted || (audio && !_hasScannedOnce.value)) {
            rescanLibrary(silent = true)
        }
    }

    fun rescanLibrary(silent: Boolean = false) {
        if (!checkAudioPermission()) {
            _hasAudioPermission.value = false
            return
        }
        _hasAudioPermission.value = true
        viewModelScope.launch {
            _isScanning.value = true
            val found = musicRepository.scanAudioFiles()
            _rawTracks.value = found
            _hasScannedOnce.value = true
            playbackController.updateLibraryCache(found)
            _isScanning.value = false
            if (!silent) {
                val msg = if (found.isEmpty()) {
                    "No audio files found on device"
                } else {
                    "Found ${found.size} ${if (found.size == 1) "track" else "tracks"}"
                }
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Playback actions
    fun playTrack(tracks: List<AudioTrack>, startIndex: Int, shuffleFirst: Boolean = false) {
        if (tracks.isEmpty()) return
        playbackController.setQueueAndPlay(tracks, startIndex, shuffleFirst)
    }

    fun playNext(track: AudioTrack) {
        playbackController.playNext(track)
        _snackbarEvents.tryEmit("Playing next: ${track.title}")
    }

    fun addToQueue(track: AudioTrack) {
        playbackController.addToQueue(track)
        _snackbarEvents.tryEmit("Added to queue")
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        playbackController.moveQueueItem(fromIndex, toIndex)
    }

    fun removeQueueItem(index: Int) {
        playbackController.removeQueueItem(index)
    }

    fun jumpToQueueIndex(index: Int) {
        playbackController.jumpToQueueIndex(index)
    }

    fun clearQueue() {
        playbackController.clearQueue()
        _snackbarEvents.tryEmit("Queue cleared")
    }

    fun togglePlayPause() = playbackController.togglePlayPause()
    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)
    fun nextTrack() = playbackController.next()
    fun previousTrack() = playbackController.previous()

    fun toggleShuffle() {
        val next = !playbackState.value.shuffleEnabled
        playbackController.setShuffleEnabled(next)
        viewModelScope.launch { preferencesRepository.setShuffleEnabled(next) }
    }

    fun cycleRepeatMode() {
        val next = playbackController.cycleRepeatMode()
        viewModelScope.launch { preferencesRepository.setRepeatMode(next) }
    }

    fun setPlaybackSpeed(speed: Float, persistAsDefault: Boolean = false) {
        playbackController.setPlaybackSpeed(speed)
        if (persistAsDefault) {
            viewModelScope.launch { preferencesRepository.setDefaultPlaybackSpeed(speed) }
        }
    }

    fun startSleepTimer(minutes: Int) {
        playbackController.startSleepTimerMinutes(minutes)
        _snackbarEvents.tryEmit("Sleep timer set for $minutes min")
    }

    fun setSleepAtEndOfTrack() {
        playbackController.setSleepAtEndOfTrack()
        _snackbarEvents.tryEmit("Will pause after this track")
    }

    fun cancelSleepTimer() {
        playbackController.cancelSleepTimer()
        _snackbarEvents.tryEmit("Sleep timer cancelled")
    }

    // Equalizer actions
    fun setEqualizerEnabled(enabled: Boolean) {
        equalizerController.setEnabled(enabled)
        persistEq()
    }

    fun selectEqualizerPreset(preset: EqualizerPreset) {
        equalizerController.applyPreset(preset)
        persistEq()
    }

    fun setEqualizerBand(bandIndex: Int, levelMb: Int) {
        equalizerController.setBandLevel(bandIndex, levelMb)
        persistEq()
    }

    private fun persistEq() {
        val eq = equalizerController.state.value
        viewModelScope.launch {
            preferencesRepository.setEqualizerState(eq.enabled, eq.preset, eq.bandLevelsMb)
        }
    }

    // Playlist & Favourite CRUD
    fun toggleFavourite(trackId: Long) {
        viewModelScope.launch {
            val isNowFav = playlistRepository.toggleFavourite(trackId)
            _snackbarEvents.tryEmit(if (isNowFav) "Added to Favourites" else "Removed from Favourites")
        }
    }

    fun createPlaylist(name: String, initialTrackIds: List<Long> = emptyList()) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val id = playlistRepository.createPlaylist(clean)
            if (id > 0L && initialTrackIds.isNotEmpty()) {
                playlistRepository.addTracksToPlaylist(id, initialTrackIds)
            }
            _snackbarEvents.tryEmit("Created playlist \"$clean\"")
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            playlistRepository.renamePlaylist(playlistId, clean)
            _snackbarEvents.tryEmit("Renamed to \"$clean\"")
        }
    }

    fun deletePlaylist(playlist: PlaylistSummary) {
        viewModelScope.launch {
            playlistRepository.deletePlaylist(playlist.id)
            _snackbarEvents.tryEmit("Deleted \"${playlist.name}\"")
        }
    }

    fun addTrackToPlaylist(playlist: PlaylistSummary, track: AudioTrack) {
        viewModelScope.launch {
            playlistRepository.addTrackToPlaylist(playlist.id, track.id)
            _snackbarEvents.tryEmit("Added to ${playlist.name}")
        }
    }

    fun addTracksToPlaylist(playlist: PlaylistSummary, trackIds: List<Long>) {
        if (trackIds.isEmpty()) return
        viewModelScope.launch {
            playlistRepository.addTracksToPlaylist(playlist.id, trackIds)
            _snackbarEvents.tryEmit("Added ${trackIds.size} tracks to ${playlist.name}")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            playlistRepository.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    fun resolvePlaylistTracks(playlist: PlaylistSummary): List<AudioTrack> {
        val map = _rawTracks.value.associateBy { it.id }
        return playlist.trackIds.mapNotNull { map[it] }
    }

    // Settings actions
    fun setSortOption(option: SortOption) {
        viewModelScope.launch { preferencesRepository.setSortOption(option) }
    }

    fun setAdaptiveThemeEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAdaptiveThemeEnabled(enabled) }
    }

    fun setGlassBlurEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGlassBlurEnabled(enabled) }
    }

    fun setBackgroundBlurIntensity(intensity: Float) {
        viewModelScope.launch { preferencesRepository.setBackgroundBlurIntensity(intensity) }
    }

    fun setWaveformStyle(style: WaveformStyle) {
        viewModelScope.launch { preferencesRepository.setWaveformStyle(style) }
    }

    fun setSleepFadeEnabled(enabled: Boolean) {
        playbackController.setSleepFadeEnabled(enabled)
        viewModelScope.launch { preferencesRepository.setSleepFadeEnabled(enabled) }
    }

    fun requiredAudioPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_AUDIO
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    private fun checkAudioPermission(): Boolean {
        val ctx = getApplication<Application>()
        return ContextCompat.checkSelfPermission(ctx, requiredAudioPermission()) == PackageManager.PERMISSION_GRANTED
    }

    private fun checkNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        val ctx = getApplication<Application>()
        return ContextCompat.checkSelfPermission(
            ctx,
            android.Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    override fun onCleared() {
        playbackController.release()
        super.onCleared()
    }
}
