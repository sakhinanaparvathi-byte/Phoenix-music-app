package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppPreferences
import com.example.model.EqualizerPreset
import com.example.model.RepeatModeSetting
import com.example.model.SortOption
import com.example.model.WaveformStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.phoenixDataStore: DataStore<Preferences> by preferencesDataStore(name = "phoenix_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val ADAPTIVE_THEME = booleanPreferencesKey("adaptive_theme_enabled")
        val GLASS_BLUR = booleanPreferencesKey("glass_blur_enabled")
        val BLUR_INTENSITY = floatPreferencesKey("background_blur_intensity")
        val WAVEFORM_STYLE = stringPreferencesKey("waveform_style")
        val PLAYBACK_SPEED = floatPreferencesKey("default_playback_speed")
        val SLEEP_FADE = booleanPreferencesKey("sleep_fade_enabled")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_band_levels_mb")
        val SHUFFLE = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
    }

    val preferences: Flow<AppPreferences> = context.phoenixDataStore.data.map { prefs ->
        val sortOption = prefs[Keys.SORT_OPTION]?.let { name ->
            SortOption.entries.firstOrNull { it.name == name }
        } ?: SortOption.TITLE

        val eqPreset = prefs[Keys.EQ_PRESET]?.let { name ->
            EqualizerPreset.entries.firstOrNull { it.name == name }
        } ?: EqualizerPreset.FLAT

        val eqBands = prefs[Keys.EQ_BANDS]
            ?.split(",")
            ?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?: eqPreset.bandGainsMb

        val repeatMode = prefs[Keys.REPEAT_MODE]?.let { name ->
            RepeatModeSetting.entries.firstOrNull { it.name == name }
        } ?: RepeatModeSetting.OFF

        val waveformStyle = prefs[Keys.WAVEFORM_STYLE]?.let { name ->
            WaveformStyle.entries.firstOrNull { it.name == name }
        } ?: WaveformStyle.SYMMETRIC

        AppPreferences(
            sortOption = sortOption,
            adaptiveThemeEnabled = prefs[Keys.ADAPTIVE_THEME] ?: true,
            glassBlurEnabled = prefs[Keys.GLASS_BLUR] ?: true,
            backgroundBlurIntensity = (prefs[Keys.BLUR_INTENSITY] ?: 0.78f).coerceIn(0.2f, 1.0f),
            waveformStyle = waveformStyle,
            defaultPlaybackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            sleepFadeEnabled = prefs[Keys.SLEEP_FADE] ?: true,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqPreset = eqPreset,
            eqBandLevelsMb = eqBands,
            shuffleEnabled = prefs[Keys.SHUFFLE] ?: false,
            repeatMode = repeatMode,
        )
    }

    suspend fun setSortOption(option: SortOption) {
        context.phoenixDataStore.edit { it[Keys.SORT_OPTION] = option.name }
    }

    suspend fun setAdaptiveThemeEnabled(enabled: Boolean) {
        context.phoenixDataStore.edit { it[Keys.ADAPTIVE_THEME] = enabled }
    }

    suspend fun setGlassBlurEnabled(enabled: Boolean) {
        context.phoenixDataStore.edit { it[Keys.GLASS_BLUR] = enabled }
    }

    suspend fun setBackgroundBlurIntensity(intensity: Float) {
        context.phoenixDataStore.edit { it[Keys.BLUR_INTENSITY] = intensity.coerceIn(0.2f, 1.0f) }
    }

    suspend fun setWaveformStyle(style: WaveformStyle) {
        context.phoenixDataStore.edit { it[Keys.WAVEFORM_STYLE] = style.name }
    }

    suspend fun setDefaultPlaybackSpeed(speed: Float) {
        context.phoenixDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setSleepFadeEnabled(enabled: Boolean) {
        context.phoenixDataStore.edit { it[Keys.SLEEP_FADE] = enabled }
    }

    suspend fun setEqualizerState(enabled: Boolean, preset: EqualizerPreset, bandLevelsMb: List<Int>) {
        context.phoenixDataStore.edit {
            it[Keys.EQ_ENABLED] = enabled
            it[Keys.EQ_PRESET] = preset.name
            it[Keys.EQ_BANDS] = bandLevelsMb.joinToString(",")
        }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.phoenixDataStore.edit { it[Keys.SHUFFLE] = enabled }
    }

    suspend fun setRepeatMode(mode: RepeatModeSetting) {
        context.phoenixDataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
    }
}
