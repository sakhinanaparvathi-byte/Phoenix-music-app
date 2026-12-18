package com.example.playback

import android.media.audiofx.Equalizer
import com.example.model.EqualizerPreset
import com.example.model.EqualizerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Wraps Android's native AudioEffect Equalizer and binds it safely to ExoPlayer's audio session ID.
 * If the hardware or emulator does not support Equalizer effects, degrades gracefully without crashing.
 */
class EqualizerController {
    private var equalizer: Equalizer? = null
    private var currentSessionId: Int = 0

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    private var desiredEnabled: Boolean = false
    private var desiredPreset: EqualizerPreset = EqualizerPreset.FLAT
    private var desiredBandsMb: List<Int> = List(5) { 0 }

    @Synchronized
    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == currentSessionId) return
        releaseInternal()
        currentSessionId = audioSessionId
        try {
            val eq = Equalizer(0, audioSessionId)
            val bandCount = eq.numberOfBands.toInt().coerceAtLeast(1)
            val range = eq.bandLevelRange
            val minMb = range.getOrNull(0)?.toInt() ?: -1500
            val maxMb = range.getOrNull(1)?.toInt() ?: 1500
            val freqs = (0 until bandCount).map { band ->
                (eq.getCenterFreq(band.toShort()) / 1000).coerceAtLeast(20)
            }
            val normalizedBands = (0 until bandCount).map { i ->
                desiredBandsMb.getOrElse(i) { 0 }.coerceIn(minMb, maxMb)
            }
            eq.enabled = desiredEnabled
            normalizedBands.forEachIndexed { idx, level ->
                eq.setBandLevel(idx.toShort(), level.toShort())
            }
            equalizer = eq
            _state.value = EqualizerState(
                supported = true,
                enabled = desiredEnabled,
                preset = desiredPreset,
                bandFrequenciesHz = freqs,
                bandLevelsMb = normalizedBands,
                minLevelMb = minMb,
                maxLevelMb = maxMb,
            )
        } catch (_: Exception) {
            equalizer = null
            _state.value = EqualizerState(
                supported = false,
                enabled = false,
                preset = desiredPreset,
                bandLevelsMb = desiredBandsMb,
            )
        }
    }

    @Synchronized
    fun restorePreferences(enabled: Boolean, preset: EqualizerPreset, bandLevelsMb: List<Int>) {
        desiredEnabled = enabled
        desiredPreset = preset
        desiredBandsMb = bandLevelsMb
        applyToActiveEqualizer()
    }

    @Synchronized
    fun setEnabled(enabled: Boolean) {
        desiredEnabled = enabled
        applyToActiveEqualizer()
    }

    @Synchronized
    fun applyPreset(preset: EqualizerPreset) {
        desiredPreset = preset
        if (preset != EqualizerPreset.CUSTOM) {
            val currentCount = _state.value.bandFrequenciesHz.size.coerceAtLeast(5)
            desiredBandsMb = (0 until currentCount).map { idx ->
                preset.bandGainsMb.getOrElse(idx) { 0 }
            }
        }
        applyToActiveEqualizer()
    }

    @Synchronized
    fun setBandLevel(bandIndex: Int, levelMb: Int) {
        val current = _state.value
        val clamped = levelMb.coerceIn(current.minLevelMb, current.maxLevelMb)
        val mutable = desiredBandsMb.toMutableList()
        while (mutable.size <= bandIndex) mutable.add(0)
        mutable[bandIndex] = clamped
        desiredBandsMb = mutable
        desiredPreset = EqualizerPreset.CUSTOM
        applyToActiveEqualizer()
    }

    private fun applyToActiveEqualizer() {
        val current = _state.value
        val minMb = current.minLevelMb
        val maxMb = current.maxLevelMb
        val clampedBands = current.bandFrequenciesHz.indices.map { i ->
            desiredBandsMb.getOrElse(i) { 0 }.coerceIn(minMb, maxMb)
        }
        val eq = equalizer
        if (eq != null) {
            try {
                eq.enabled = desiredEnabled
                clampedBands.forEachIndexed { idx, level ->
                    if (idx < eq.numberOfBands) {
                        eq.setBandLevel(idx.toShort(), level.toShort())
                    }
                }
            } catch (_: Exception) {
                // Keep UI state intact even if hardware effect rejects temporarily
            }
        }
        _state.value = current.copy(
            enabled = desiredEnabled,
            preset = desiredPreset,
            bandLevelsMb = clampedBands,
        )
    }

    @Synchronized
    fun release() {
        releaseInternal()
        currentSessionId = 0
    }

    private fun releaseInternal() {
        try {
            equalizer?.release()
        } catch (_: Exception) {
            // Safe ignore
        } finally {
            equalizer = null
        }
    }
}
