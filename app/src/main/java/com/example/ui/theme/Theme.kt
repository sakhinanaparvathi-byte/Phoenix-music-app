package com.example.ui.theme

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.WaveformStyle

@Immutable
data class PhoenixGlassPalette(
    /** Signature warm yellow waveform / active track accent (or gently adapted hue). */
    val accent: Color = AmberPrimary,
    val accentSecondary: Color = AmberSecondary,
    /** Extracted dominant atmospheric color from the currently playing album artwork. */
    val ambientGlow: Color = AmberGlow,
    val ambientSecondary: Color = ObsidianElevated,
    val accentContainer: Color = AmberContainer,
    val blurEnabled: Boolean = true,
    val blurIntensity: Float = 0.78f,
    val activeArtworkUri: Uri? = null,
    val waveformStyle: WaveformStyle = WaveformStyle.SYMMETRIC,
)

val LocalPhoenixGlass = staticCompositionLocalOf { PhoenixGlassPalette() }

val PhoenixShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PhoenixTheme(
    adaptiveColors: AdaptiveAccentColors = AdaptiveAccentColors(),
    blurEnabled: Boolean = true,
    blurIntensity: Float = 0.78f,
    activeArtworkUri: Uri? = null,
    waveformStyle: WaveformStyle = WaveformStyle.SYMMETRIC,
    content: @Composable () -> Unit,
) {
    val animSpec = tween<Color>(durationMillis = 650)
    // Keep the signature warm golden yellow accent crisp & recognizable across screens while
    // smoothly morphing the full-screen atmospheric backdrop glow from the active artwork!
    val glow by animateColorAsState(adaptiveColors.ambientGlow, animSpec, label = "phoenix_glow")
    val secondaryGlow by animateColorAsState(adaptiveColors.container, animSpec, label = "phoenix_glow2")
    val primary by animateColorAsState(AmberPrimary, animSpec, label = "phoenix_primary")
    val secondary by animateColorAsState(AmberSecondary, animSpec, label = "phoenix_secondary")

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = ObsidianVoid,
        primaryContainer = secondaryGlow,
        onPrimaryContainer = InkPrimary,
        secondary = secondary,
        onSecondary = ObsidianVoid,
        secondaryContainer = ObsidianElevated,
        onSecondaryContainer = InkPrimary,
        tertiary = glow,
        background = ObsidianVoid,
        onBackground = InkPrimary,
        surface = ObsidianSurface,
        onSurface = InkPrimary,
        surfaceVariant = ObsidianElevated,
        onSurfaceVariant = InkSecondary,
        outline = GlassWhiteHigh,
        outlineVariant = GlassWhiteMid,
        error = StatusDanger,
        onError = ObsidianVoid,
    )

    val glassPalette = PhoenixGlassPalette(
        accent = primary,
        accentSecondary = secondary,
        ambientGlow = glow,
        ambientSecondary = secondaryGlow,
        accentContainer = AmberContainer,
        blurEnabled = blurEnabled,
        blurIntensity = blurIntensity,
        activeArtworkUri = activeArtworkUri,
        waveformStyle = waveformStyle,
    )

    CompositionLocalProvider(LocalPhoenixGlass provides glassPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PhoenixTypography,
            shapes = PhoenixShapes,
            content = content,
        )
    }
}
