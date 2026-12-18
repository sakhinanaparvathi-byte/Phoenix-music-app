package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AdaptiveAccentColors(
    val primary: Color = AmberPrimary,
    val secondary: Color = AmberSecondary,
    val ambientGlow: Color = AmberGlow,
    val container: Color = AmberContainer,
)

/**
 * Extracts readable, high-contrast adaptive accent colors from local album art on Dispatchers.IO.
 * Clamps luminance and saturation so white typography and dark glass remain crisp on every cover.
 */
object ArtworkPaletteExtractor {
    private val cache = LruCache<String, AdaptiveAccentColors>(64)

    suspend fun extract(context: Context, artworkUri: Uri?): AdaptiveAccentColors {
        if (artworkUri == null) return AdaptiveAccentColors()
        val key = artworkUri.toString()
        cache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val bitmap = decodeSmallBitmap(context, artworkUri) ?: return@withContext AdaptiveAccentColors()
                val palette = Palette.from(bitmap).maximumColorCount(12).generate()
                bitmap.recycle()

                val rawPrimary = palette.vibrantSwatch?.rgb
                    ?: palette.lightVibrantSwatch?.rgb
                    ?: palette.mutedSwatch?.rgb
                    ?: palette.dominantSwatch?.rgb
                    ?: return@withContext AdaptiveAccentColors()

                val rawSecondary = palette.lightVibrantSwatch?.rgb
                    ?: palette.lightMutedSwatch?.rgb
                    ?: palette.darkVibrantSwatch?.rgb
                    ?: rawPrimary

                val rawGlow = palette.darkVibrantSwatch?.rgb
                    ?: palette.dominantSwatch?.rgb
                    ?: rawPrimary

                val result = AdaptiveAccentColors(
                    primary = normalizeAccent(rawPrimary, minLum = 0.56f, maxLum = 0.72f, minSat = 0.45f),
                    secondary = normalizeAccent(rawSecondary, minLum = 0.68f, maxLum = 0.84f, minSat = 0.35f),
                    ambientGlow = normalizeGlow(rawGlow),
                    container = normalizeContainer(rawPrimary),
                )
                cache.put(key, result)
                result
            } catch (_: Exception) {
                AdaptiveAccentColors()
            }
        }
    }

    private fun decodeSmallBitmap(context: Context, uri: Uri): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        } ?: return null

        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxDim / sampleSize > 160) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        }
    }

    private fun normalizeAccent(argb: Int, minLum: Float, maxLum: Float, minSat: Float): Color {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        hsl[1] = hsl[1].coerceIn(minSat, 0.90f)
        hsl[2] = hsl[2].coerceIn(minLum, maxLum)
        return Color(ColorUtils.HSLToColor(hsl))
    }

    private fun normalizeGlow(argb: Int): Color {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        hsl[1] = hsl[1].coerceIn(0.45f, 0.85f)
        hsl[2] = hsl[2].coerceIn(0.24f, 0.38f)
        return Color(ColorUtils.HSLToColor(hsl))
    }

    private fun normalizeContainer(argb: Int): Color {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(argb, hsl)
        hsl[1] = hsl[1].coerceIn(0.32f, 0.65f)
        hsl[2] = 0.16f
        return Color(ColorUtils.HSLToColor(hsl))
    }

    fun fallback(): AdaptiveAccentColors = AdaptiveAccentColors()
}
