package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AlbumSummary
import com.example.model.ArtistSummary
import com.example.model.AudioTrack
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.FloatingGlassPillDock
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.PhoenixAmbientBackdrop
import com.example.ui.components.PhoenixSplashScreen
import com.example.ui.components.TrackInfoDialog
import com.example.ui.components.TrackOverflowSheet
import kotlinx.coroutines.delay
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.PhoenixTheme
import com.example.ui.viewmodel.MainDestination
import com.example.ui.viewmodel.PhoenixViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PhoenixRootApp()
        }
    }
}

@Composable
private fun PhoenixRootApp(
    viewModel: PhoenixViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val eqState by viewModel.equalizerState.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val favouriteIds by viewModel.favouriteIds.collectAsStateWithLifecycle()
    val favouriteTracks by viewModel.favouriteTracks.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val adaptiveColors by viewModel.adaptiveColors.collectAsStateWithLifecycle()

    var currentDestination by remember { mutableStateOf(MainDestination.HOME) }
    var previousTab by remember { mutableStateOf(MainDestination.HOME) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(1300L)
        showSplash = false
    }

    // Drill-down sub-navigation states
    var selectedAlbum by remember { mutableStateOf<AlbumSummary?>(null) }
    var selectedArtist by remember { mutableStateOf<ArtistSummary?>(null) }
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var viewingFavourites by remember { mutableStateOf(false) }

    // Shared track action modals
    var overflowTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var overflowRemoveAction by remember { mutableStateOf<((AudioTrack) -> Unit)?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<AudioTrack?>(null) }
    var infoTrack by remember { mutableStateOf<AudioTrack?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Re-check permissions when returning from system Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissions()
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissions()
        if (granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !libraryState.hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val openAppSettings: () -> Unit = {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        context.startActivity(intent)
    }

    // Navigate back from Settings to previous tab
    if (currentDestination == MainDestination.SETTINGS) {
        BackHandler { currentDestination = previousTab }
    }

    val openTrackOverflow: (AudioTrack, ((AudioTrack) -> Unit)?) -> Unit = { track, removeAction ->
        overflowTrack = track
        overflowRemoveAction = removeAction
    }

    val hasMiniPlayer = playbackState.currentTrack != null && currentDestination != MainDestination.SETTINGS
    val listBottomPadding = when {
        currentDestination == MainDestination.SETTINGS -> 44.dp
        hasMiniPlayer -> 186.dp
        else -> 112.dp
    }

    PhoenixTheme(
        adaptiveColors = adaptiveColors,
        blurEnabled = preferences.glassBlurEnabled,
        blurIntensity = preferences.backgroundBlurIntensity,
        activeArtworkUri = playbackState.currentTrack?.albumArtUri,
        waveformStyle = preferences.waveformStyle,
    ) {
        PhoenixAmbientBackdrop {
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = currentDestination,
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    },
                    label = "screen_nav",
                ) { dest ->
                    when (dest) {
                        MainDestination.HOME -> HomeScreen(
                            libraryState = libraryState,
                            playbackState = playbackState,
                            favouriteIds = favouriteIds,
                            favouriteTracks = favouriteTracks,
                            playlists = playlists,
                            bottomPadding = listBottomPadding,
                            onSettingsClick = {
                                previousTab = currentDestination
                                currentDestination = MainDestination.SETTINGS
                            },
                            onGrantPermission = { audioPermissionLauncher.launch(viewModel.requiredAudioPermission()) },
                            onOpenAppSettings = openAppSettings,
                            onRescanClick = { viewModel.rescanLibrary(silent = false) },
                            onPlayTrack = { tracks, idx, shuffle -> viewModel.playTrack(tracks, idx, shuffle) },
                            onTrackMore = { track -> openTrackOverflow(track, null) },
                            onNavigateLibrary = { currentDestination = MainDestination.LIBRARY },
                            onNavigatePlaylists = { currentDestination = MainDestination.PLAYLISTS },
                            onOpenAlbum = { album ->
                                selectedAlbum = album
                                selectedArtist = null
                                currentDestination = MainDestination.LIBRARY
                            },
                            onOpenPlaylist = { playlist ->
                                viewingFavourites = false
                                selectedPlaylistId = playlist.id
                                currentDestination = MainDestination.PLAYLISTS
                            },
                            onExpandNowPlaying = { showNowPlaying = true },
                        )

                        MainDestination.LIBRARY -> LibraryScreen(
                            libraryState = libraryState,
                            playbackState = playbackState,
                            favouriteIds = favouriteIds,
                            sortOption = preferences.sortOption,
                            selectedAlbum = selectedAlbum,
                            selectedArtist = selectedArtist,
                            bottomPadding = listBottomPadding,
                            onSelectAlbum = {
                                selectedAlbum = it
                                if (it != null) selectedArtist = null
                            },
                            onSelectArtist = {
                                selectedArtist = it
                                if (it != null) selectedAlbum = null
                            },
                            onSortChange = viewModel::setSortOption,
                            onSettingsClick = {
                                previousTab = currentDestination
                                currentDestination = MainDestination.SETTINGS
                            },
                            onGrantPermission = { audioPermissionLauncher.launch(viewModel.requiredAudioPermission()) },
                            onOpenAppSettings = openAppSettings,
                            onRescanClick = { viewModel.rescanLibrary(silent = false) },
                            onPlayTrack = { tracks, idx, shuffle -> viewModel.playTrack(tracks, idx, shuffle) },
                            onTrackMore = { track -> openTrackOverflow(track, null) },
                        )

                        MainDestination.SEARCH -> SearchScreen(
                            query = searchQuery,
                            results = searchResults,
                            libraryState = libraryState,
                            playbackState = playbackState,
                            favouriteIds = favouriteIds,
                            bottomPadding = listBottomPadding,
                            onQueryChange = viewModel::updateSearchQuery,
                            onSettingsClick = {
                                previousTab = currentDestination
                                currentDestination = MainDestination.SETTINGS
                            },
                            onGrantPermission = { audioPermissionLauncher.launch(viewModel.requiredAudioPermission()) },
                            onOpenAppSettings = openAppSettings,
                            onRescanClick = { viewModel.rescanLibrary(silent = false) },
                            onPlayTrack = { tracks, idx, shuffle -> viewModel.playTrack(tracks, idx, shuffle) },
                            onTrackMore = { track -> openTrackOverflow(track, null) },
                        )

                        MainDestination.PLAYLISTS -> PlaylistsScreen(
                            playlists = playlists,
                            allTracks = libraryState.tracks,
                            favouriteTracks = favouriteTracks,
                            favouriteIds = favouriteIds,
                            playbackState = playbackState,
                            selectedPlaylistId = selectedPlaylistId,
                            viewingFavourites = viewingFavourites,
                            bottomPadding = listBottomPadding,
                            onSelectPlaylistId = { selectedPlaylistId = it },
                            onViewFavourites = { viewingFavourites = it },
                            onSettingsClick = {
                                previousTab = currentDestination
                                currentDestination = MainDestination.SETTINGS
                            },
                            onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                            onRenamePlaylist = viewModel::renamePlaylist,
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onAddTracksToPlaylist = viewModel::addTracksToPlaylist,
                            onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                            onPlayTrack = { tracks, idx, shuffle -> viewModel.playTrack(tracks, idx, shuffle) },
                            onTrackMore = openTrackOverflow,
                        )

                        MainDestination.SETTINGS -> SettingsScreen(
                            preferences = preferences,
                            libraryState = libraryState,
                            eqState = eqState,
                            bottomPadding = listBottomPadding,
                            onBack = { currentDestination = previousTab },
                            onToggleAdaptiveTheme = viewModel::setAdaptiveThemeEnabled,
                            onToggleGlassBlur = viewModel::setGlassBlurEnabled,
                            onBlurIntensityChange = viewModel::setBackgroundBlurIntensity,
                            onWaveformStyleChange = viewModel::setWaveformStyle,
                            onToggleSleepFade = viewModel::setSleepFadeEnabled,
                            onSelectDefaultSpeed = viewModel::setPlaybackSpeed,
                            onEqEnabledChange = viewModel::setEqualizerEnabled,
                            onSelectEqPreset = viewModel::selectEqualizerPreset,
                            onEqBandChange = viewModel::setEqualizerBand,
                            onRescanLibrary = { viewModel.rescanLibrary(silent = false) },
                            onRequestAudioPermission = { audioPermissionLauncher.launch(viewModel.requiredAudioPermission()) },
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onOpenAppSettings = openAppSettings,
                        )
                    }
                }

                // Bottom floating stack: Mini-player + Glass Pill Navigation Dock
                if (currentDestination != MainDestination.SETTINGS) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AnimatedVisibility(
                            visible = playbackState.currentTrack != null,
                            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                        ) {
                            MiniPlayerBar(
                                playbackState = playbackState,
                                onExpandClick = { showNowPlaying = true },
                                onPlayPauseClick = viewModel::togglePlayPause,
                                onNextClick = viewModel::nextTrack,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        FloatingGlassPillDock(
                            currentDestination = currentDestination,
                            onNavigate = { target ->
                                if (target == currentDestination) {
                                    when (target) {
                                        MainDestination.LIBRARY -> {
                                            selectedAlbum = null
                                            selectedArtist = null
                                        }
                                        MainDestination.PLAYLISTS -> {
                                            selectedPlaylistId = null
                                            viewingFavourites = false
                                        }
                                        else -> Unit
                                    }
                                } else {
                                    currentDestination = target
                                }
                            },
                        )
                    }
                }

                // Snackbar host floating above navigation chrome
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = if (hasMiniPlayer) 168.dp else 94.dp, start = 20.dp, end = 20.dp),
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ObsidianElevated,
                        contentColor = InkPrimary,
                        shape = RoundedCornerShape(16.dp),
                    )
                }

                // Full-screen Now Playing modal overlay
                AnimatedVisibility(
                    visible = showNowPlaying && playbackState.currentTrack != null,
                    enter = slideInVertically(
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
                        initialOffsetY = { it },
                    ) + fadeIn(tween(220)),
                    exit = slideOutVertically(
                        animationSpec = tween(260),
                        targetOffsetY = { it },
                    ) + fadeOut(tween(180)),
                ) {
                    NowPlayingSheet(
                        playbackState = playbackState,
                        eqState = eqState,
                        sleepFadeEnabled = preferences.sleepFadeEnabled,
                        isFavourite = playbackState.currentTrack?.let { favouriteIds.contains(it.id) } == true,
                        onCollapse = { showNowPlaying = false },
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onNext = viewModel::nextTrack,
                        onPrevious = viewModel::previousTrack,
                        onSeek = viewModel::seekTo,
                        onToggleShuffle = viewModel::toggleShuffle,
                        onCycleRepeat = viewModel::cycleRepeatMode,
                        onToggleFavourite = {
                            playbackState.currentTrack?.let { viewModel.toggleFavourite(it.id) }
                        },
                        onAddToPlaylist = { track -> addToPlaylistTrack = track },
                        onSelectSpeed = viewModel::setPlaybackSpeed,
                        onEqEnabledChange = viewModel::setEqualizerEnabled,
                        onSelectEqPreset = viewModel::selectEqualizerPreset,
                        onEqBandChange = viewModel::setEqualizerBand,
                        onStartSleepMinutes = viewModel::startSleepTimer,
                        onSleepEndOfTrack = viewModel::setSleepAtEndOfTrack,
                        onCancelSleep = viewModel::cancelSleepTimer,
                        onToggleSleepFade = viewModel::setSleepFadeEnabled,
                        onJumpToQueueIndex = viewModel::jumpToQueueIndex,
                        onMoveQueueItem = viewModel::moveQueueItem,
                        onRemoveQueueItem = viewModel::removeQueueItem,
                        onClearQueue = viewModel::clearQueue,
                    )
                }
            }
        }

        // Shared Track Overflow Menu
        overflowTrack?.let { track ->
            val removeFn = overflowRemoveAction
            TrackOverflowSheet(
                track = track,
                isFavourite = favouriteIds.contains(track.id),
                onDismiss = {
                    overflowTrack = null
                    overflowRemoveAction = null
                },
                onPlayNext = { viewModel.playNext(track) },
                onAddToQueue = { viewModel.addToQueue(track) },
                onToggleFavourite = { viewModel.toggleFavourite(track.id) },
                onAddToPlaylist = { addToPlaylistTrack = track },
                onShowInfo = { infoTrack = track },
                onRemoveFromPlaylist = if (removeFn != null) ({ removeFn(track) }) else null,
            )
        }

        // Shared Add-to-Playlist Sheet
        addToPlaylistTrack?.let { track ->
            AddToPlaylistSheet(
                playlists = playlists,
                onDismiss = { addToPlaylistTrack = null },
                onSelectPlaylist = { playlist -> viewModel.addTrackToPlaylist(playlist, track) },
                onCreateNewPlaylist = { name -> viewModel.createPlaylist(name, listOf(track.id)) },
            )
        }

        // Shared Track Info Dialog
        infoTrack?.let { track ->
            TrackInfoDialog(
                track = track,
                onDismiss = { infoTrack = null },
            )
        }

        // Branded launch splash overlay (fades cleanly into main app)
        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(100)),
            exit = fadeOut(tween(420)),
        ) {
            PhoenixSplashScreen()
        }
    }
}
