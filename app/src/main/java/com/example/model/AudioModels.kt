package com.example.model

import android.net.Uri

data class AudioTrack(
    val id: Long,
    val contentUri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val albumArtUri: Uri?,
    val durationMs: Long,
    val dateAddedSec: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val folderName: String,
) {
    val fileFormatLabel: String
        get() = when {
            mimeType.contains("flac", ignoreCase = true) -> "FLAC"
            mimeType.contains("wav", ignoreCase = true) -> "WAV"
            mimeType.contains("mp4", ignoreCase = true) || mimeType.contains("m4a", ignoreCase = true) || mimeType.contains("aac", ignoreCase = true) -> "M4A / AAC"
            mimeType.contains("ogg", ignoreCase = true) -> "OGG"
            mimeType.contains("opus", ignoreCase = true) -> "OPUS"
            mimeType.contains("mpeg", ignoreCase = true) || mimeType.contains("mp3", ignoreCase = true) -> "MP3"
            else -> mimeType.substringAfter('/').uppercase().ifBlank { "AUDIO" }
        }
}

data class AlbumSummary(
    val id: Long,
    val name: String,
    val artist: String,
    val albumArtUri: Uri?,
    val trackCount: Int,
    val tracks: List<AudioTrack>,
)

data class ArtistSummary(
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
    val sampleArtworkUri: Uri?,
    val tracks: List<AudioTrack>,
)

data class PlaylistSummary(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val trackIds: List<Long>,
) {
    val trackCount: Int get() = trackIds.size
}

enum class SortOption(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    ALBUM("Album"),
    RECENTLY_ADDED("Recent"),
    DURATION("Duration"),
}

enum class RepeatModeSetting(val label: String) {
    OFF("Off"),
    ALL("All"),
    ONE("One"),
}

enum class EqualizerPreset(
    val displayName: String,
    /** Gains in millibels mapped across 5 standard bands (60Hz, 230Hz, 910Hz, 3.6kHz, 14kHz). */
    val bandGainsMb: List<Int>,
) {
    FLAT("Flat", listOf(0, 0, 0, 0, 0)),
    BASS_BOOST("Bass Boost", listOf(550, 350, 0, 50, 100)),
    VOCAL("Vocal", listOf(-150, 150, 420, 320, 0)),
    TREBLE("Treble", listOf(-100, 0, 150, 400, 550)),
    ACOUSTIC("Acoustic", listOf(280, 180, 120, 260, 220)),
    ELECTRONIC("Electronic", listOf(480, 260, -80, 240, 460)),
    ROCK("Rock", listOf(420, 200, -120, 220, 380)),
    LATE_NIGHT("Late Night", listOf(260, 80, -60, -120, -200)),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0)),
}

data class EqualizerState(
    val supported: Boolean = false,
    val enabled: Boolean = false,
    val preset: EqualizerPreset = EqualizerPreset.FLAT,
    val bandFrequenciesHz: List<Int> = listOf(60, 230, 910, 3600, 14000),
    val bandLevelsMb: List<Int> = List(5) { 0 },
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
)

enum class WaveformStyle(val label: String) {
    SYMMETRIC("Classic"),
    BARS("Bars"),
    MINIMAL("Line"),
}

data class AppPreferences(
    val sortOption: SortOption = SortOption.TITLE,
    val adaptiveThemeEnabled: Boolean = true,
    val glassBlurEnabled: Boolean = true,
    val backgroundBlurIntensity: Float = 0.78f,
    val waveformStyle: WaveformStyle = WaveformStyle.SYMMETRIC,
    val defaultPlaybackSpeed: Float = 1.0f,
    val sleepFadeEnabled: Boolean = true,
    val eqEnabled: Boolean = false,
    val eqPreset: EqualizerPreset = EqualizerPreset.FLAT,
    val eqBandLevelsMb: List<Int> = List(5) { 0 },
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeSetting = RepeatModeSetting.OFF,
)

data class PlaybackUiState(
    val serviceConnected: Boolean = false,
    val currentTrack: AudioTrack? = null,
    val queue: List<AudioTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeSetting = RepeatModeSetting.OFF,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingMs: Long = 0L,
    val sleepAtEndOfTrack: Boolean = false,
    val errorMessage: String? = null,
) {
    val hasSleepTimer: Boolean get() = sleepTimerRemainingMs > 0L || sleepAtEndOfTrack
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> "%.1f MB".format(mb)
        else -> "%.0f KB".format(kb)
    }
}
