package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.model.AudioTrack
import com.example.model.PlaybackUiState
import com.example.model.RepeatModeSetting
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Clean client wrapper around Media3 MediaController.
 * Survives screen navigation and keeps the UI synchronized with PhoenixPlaybackService.
 */
class PlaybackController(
    private val context: Context,
    private val onTrackStarted: (Long) -> Unit = {},
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private var positionTickerJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var sleepFadeEnabled: Boolean = true
    private var baseVolume: Float = 1.0f

    private var knownTracksById: Map<Long, AudioTrack> = emptyMap()
    private var lastReportedTrackId: Long? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val player = mediaController ?: return
            if (_state.value.sleepAtEndOfTrack && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                player.pause()
                clearSleepTimerInternal(restoreVolume = true)
            }
            val newId = mediaItem?.mediaId?.toLongOrNull()
            if (newId != null && newId != lastReportedTrackId) {
                lastReportedTrackId = newId
                onTrackStarted(newId)
            }
            syncFromPlayer(player)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val player = mediaController ?: return
            if (playbackState == Player.STATE_ENDED && _state.value.sleepAtEndOfTrack) {
                clearSleepTimerInternal(restoreVolume = true)
            }
            syncFromPlayer(player)
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(errorMessage = "Could not play this audio file.") }
        }
    }

    fun connect() {
        if (controllerFuture != null || mediaController != null) return
        val sessionToken = SessionToken(context, ComponentName(context, PhoenixPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    baseVolume = controller.volume.coerceIn(0f, 1f).takeIf { it > 0.05f } ?: 1f
                    _state.update { it.copy(serviceConnected = true) }
                    syncFromPlayer(controller)
                    startTickerIfNeeded()
                } catch (_: Exception) {
                    _state.update {
                        it.copy(
                            serviceConnected = false,
                            errorMessage = "Playback service unavailable.",
                        )
                    }
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun updateLibraryCache(tracks: List<AudioTrack>) {
        knownTracksById = tracks.associateBy { it.id }
        mediaController?.let { syncFromPlayer(it) }
    }

    fun setSleepFadeEnabled(enabled: Boolean) {
        sleepFadeEnabled = enabled
    }

    fun applyPersistedPlaybackPrefs(
        speed: Float,
        shuffleEnabled: Boolean,
        repeatMode: RepeatModeSetting,
    ) {
        val controller = mediaController ?: run {
            _state.update {
                it.copy(
                    playbackSpeed = speed,
                    shuffleEnabled = shuffleEnabled,
                    repeatMode = repeatMode,
                )
            }
            return
        }
        controller.playbackParameters = PlaybackParameters(speed.coerceIn(0.5f, 2.0f))
        controller.shuffleModeEnabled = shuffleEnabled
        controller.repeatMode = repeatMode.toPlayerRepeatMode()
        syncFromPlayer(controller)
    }

    fun setQueueAndPlay(tracks: List<AudioTrack>, startIndex: Int, shuffleFirst: Boolean = false) {
        if (tracks.isEmpty()) return
        val controller = mediaController ?: return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val items = tracks.map { it.toMediaItem() }
        knownTracksById = knownTracksById + tracks.associateBy { it.id }

        if (shuffleFirst) {
            controller.shuffleModeEnabled = true
        }
        controller.setMediaItems(items, safeIndex, 0L)
        controller.playbackParameters = PlaybackParameters(_state.value.playbackSpeed)
        controller.prepare()
        controller.play()

        lastReportedTrackId = tracks[safeIndex].id
        onTrackStarted(tracks[safeIndex].id)
        syncFromPlayer(controller)
    }

    fun playNext(track: AudioTrack) {
        val controller = mediaController ?: return
        knownTracksById = knownTracksById + (track.id to track)
        val item = track.toMediaItem()
        if (controller.mediaItemCount == 0) {
            setQueueAndPlay(listOf(track), 0)
            return
        }
        val insertIndex = (controller.currentMediaItemIndex + 1).coerceIn(0, controller.mediaItemCount)
        controller.addMediaItem(insertIndex, item)
        syncFromPlayer(controller)
    }

    fun addToQueue(track: AudioTrack) {
        val controller = mediaController ?: return
        knownTracksById = knownTracksById + (track.id to track)
        if (controller.mediaItemCount == 0) {
            setQueueAndPlay(listOf(track), 0)
            return
        }
        controller.addMediaItem(track.toMediaItem())
        syncFromPlayer(controller)
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val controller = mediaController ?: return
        val count = controller.mediaItemCount
        if (fromIndex !in 0 until count || toIndex !in 0 until count || fromIndex == toIndex) return
        controller.moveMediaItem(fromIndex, toIndex)
        syncFromPlayer(controller)
    }

    fun removeQueueItem(index: Int) {
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        controller.removeMediaItem(index)
        syncFromPlayer(controller)
    }

    fun jumpToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        controller.seekToDefaultPosition(index)
        controller.prepare()
        controller.play()
        syncFromPlayer(controller)
    }

    fun clearQueue() {
        val controller = mediaController ?: return
        controller.stop()
        controller.clearMediaItems()
        clearSleepTimerInternal(restoreVolume = true)
        syncFromPlayer(controller)
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                controller.prepare()
            }
            if (controller.playbackState == Player.STATE_ENDED && controller.mediaItemCount > 0) {
                controller.seekToDefaultPosition(0)
            }
            controller.play()
        }
        syncFromPlayer(controller)
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun next() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        } else if (controller.mediaItemCount > 0) {
            controller.seekToDefaultPosition(0)
        }
        syncFromPlayer(controller)
    }

    fun previous() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3000L || !controller.hasPreviousMediaItem()) {
            controller.seekTo(0L)
        } else {
            controller.seekToPreviousMediaItem()
        }
        syncFromPlayer(controller)
    }

    fun setShuffleEnabled(enabled: Boolean) {
        val controller = mediaController
        if (controller != null) {
            controller.shuffleModeEnabled = enabled
            syncFromPlayer(controller)
        } else {
            _state.update { it.copy(shuffleEnabled = enabled) }
        }
    }

    fun setRepeatMode(mode: RepeatModeSetting) {
        val controller = mediaController
        if (controller != null) {
            controller.repeatMode = mode.toPlayerRepeatMode()
            syncFromPlayer(controller)
        } else {
            _state.update { it.copy(repeatMode = mode) }
        }
    }

    fun cycleRepeatMode(): RepeatModeSetting {
        val next = when (_state.value.repeatMode) {
            RepeatModeSetting.OFF -> RepeatModeSetting.ALL
            RepeatModeSetting.ALL -> RepeatModeSetting.ONE
            RepeatModeSetting.ONE -> RepeatModeSetting.OFF
        }
        setRepeatMode(next)
        return next
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        val controller = mediaController
        if (controller != null) {
            controller.playbackParameters = PlaybackParameters(clamped)
            syncFromPlayer(controller)
        } else {
            _state.update { it.copy(playbackSpeed = clamped) }
        }
    }

    fun startSleepTimerMinutes(minutes: Int) {
        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }
        val durationMs = minutes * 60_000L
        sleepTimerJob?.cancel()
        _state.update { it.copy(sleepAtEndOfTrack = false, sleepTimerRemainingMs = durationMs) }
        mediaController?.let { baseVolume = it.volume.coerceIn(0.2f, 1f) }

        sleepTimerJob = scope.launch {
            var remaining = durationMs
            val fadeWindowMs = 10_000L
            while (remaining > 0L && isActive) {
                delay(1000L)
                remaining = (remaining - 1000L).coerceAtLeast(0L)
                _state.update { it.copy(sleepTimerRemainingMs = remaining) }
                if (sleepFadeEnabled && remaining in 1L..fadeWindowMs) {
                    val factor = remaining.toFloat() / fadeWindowMs.toFloat()
                    mediaController?.volume = (baseVolume * factor).coerceIn(0f, 1f)
                }
            }
            if (isActive && remaining == 0L) {
                mediaController?.pause()
                clearSleepTimerInternal(restoreVolume = true)
            }
        }
    }

    fun setSleepAtEndOfTrack() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        mediaController?.volume = baseVolume
        _state.update { it.copy(sleepTimerRemainingMs = 0L, sleepAtEndOfTrack = true) }
    }

    fun cancelSleepTimer() {
        clearSleepTimerInternal(restoreVolume = true)
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun clearSleepTimerInternal(restoreVolume: Boolean) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (restoreVolume) {
            mediaController?.volume = baseVolume
        }
        _state.update { it.copy(sleepTimerRemainingMs = 0L, sleepAtEndOfTrack = false) }
    }

    private fun syncFromPlayer(player: Player) {
        val queue = (0 until player.mediaItemCount).mapNotNull { idx ->
            val item = player.getMediaItemAt(idx)
            val id = item.mediaId.toLongOrNull()
            val cached = id?.let { knownTracksById[it] }
            cached ?: item.toFallbackTrack()
        }
        val currentIdx = player.currentMediaItemIndex.takeIf { it in queue.indices } ?: -1
        val currentTrack = currentIdx.takeIf { it >= 0 }?.let { queue[it] }
        val duration = player.duration.takeIf { it > 0L } ?: currentTrack?.durationMs ?: 0L
        val pos = player.currentPosition.coerceIn(0L, duration.coerceAtLeast(0L))

        _state.update { prev ->
            prev.copy(
                currentTrack = currentTrack,
                queue = queue,
                currentIndex = currentIdx,
                isPlaying = player.isPlaying,
                positionMs = pos,
                durationMs = duration,
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = player.repeatMode.toRepeatModeSetting(),
                playbackSpeed = player.playbackParameters.speed,
            )
        }
        startTickerIfNeeded()
    }

    private fun startTickerIfNeeded() {
        val controller = mediaController ?: return
        if (!controller.isPlaying) {
            positionTickerJob?.cancel()
            positionTickerJob = null
            return
        }
        if (positionTickerJob?.isActive == true) return
        positionTickerJob = scope.launch {
            while (isActive) {
                val player = mediaController ?: break
                if (!player.isPlaying) break
                val duration = player.duration.takeIf { it > 0L } ?: _state.value.durationMs
                _state.update {
                    it.copy(
                        positionMs = player.currentPosition.coerceIn(0L, duration.coerceAtLeast(0L)),
                        durationMs = duration,
                    )
                }
                delay(250L)
            }
        }
    }

    fun release() {
        positionTickerJob?.cancel()
        sleepTimerJob?.cancel()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private fun AudioTrack.toMediaItem(): MediaItem {
        val extras = Bundle().apply {
            putLong("durationMs", durationMs)
            putLong("albumId", albumId)
            putLong("sizeBytes", sizeBytes)
            putString("mimeType", mimeType)
            putString("folderName", folderName)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(albumArtUri)
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun MediaItem.toFallbackTrack(): AudioTrack? {
        val id = mediaId.toLongOrNull() ?: return null
        val uri = localConfiguration?.uri ?: return null
        val meta = mediaMetadata
        val extras = meta.extras
        return AudioTrack(
            id = id,
            contentUri = uri,
            title = meta.title?.toString() ?: "Untitled Track",
            artist = meta.artist?.toString() ?: "Unknown Artist",
            album = meta.albumTitle?.toString() ?: "Single / Unknown",
            albumId = extras?.getLong("albumId") ?: 0L,
            albumArtUri = meta.artworkUri,
            durationMs = extras?.getLong("durationMs") ?: 0L,
            dateAddedSec = 0L,
            sizeBytes = extras?.getLong("sizeBytes") ?: 0L,
            mimeType = extras?.getString("mimeType") ?: "audio/mpeg",
            folderName = extras?.getString("folderName") ?: "Music",
        )
    }

    private fun RepeatModeSetting.toPlayerRepeatMode(): Int = when (this) {
        RepeatModeSetting.OFF -> Player.REPEAT_MODE_OFF
        RepeatModeSetting.ALL -> Player.REPEAT_MODE_ALL
        RepeatModeSetting.ONE -> Player.REPEAT_MODE_ONE
    }

    private fun Int.toRepeatModeSetting(): RepeatModeSetting = when (this) {
        Player.REPEAT_MODE_ALL -> RepeatModeSetting.ALL
        Player.REPEAT_MODE_ONE -> RepeatModeSetting.ONE
        else -> RepeatModeSetting.OFF
    }
}
