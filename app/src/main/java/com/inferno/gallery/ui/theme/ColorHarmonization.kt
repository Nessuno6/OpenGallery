package com.inferno.gallery.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiLightColors

fun Color.harmonizeWith(target: Color, fraction: Float = 0.18f): Color {
    val blended = ColorUtils.blendARGB(this.toArgb(), target.toArgb(), fraction)
    return Color(blended)
}

@Immutable
data class HarmonizedColors(
    val error: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val success: Color,
    val successContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val favorite: Color = OneUiLightColors.negative,
)

val LocalHarmonizedColors = compositionLocalOf {
    HarmonizedColors(
        error = OneUiLightColors.negative,
        errorContainer = OneUiGray.G10,
        onErrorContainer = OneUiLightColors.negative,
        success = OneUiLightColors.positive,
        successContainer = OneUiGray.G10,
        info = OneUiLightColors.accent,
        infoContainer = OneUiGray.G10,
        favorite = OneUiLightColors.negative,
    )
}

/**
 * Provides One UI 9 semantic accent & neutral container colors without M3E pastel tinting.
 */
@Composable
fun harmonizedColors(): HarmonizedColors {
    val c = OneUi.colors
    return remember(c) {
        val neutralContainer = if (c.isDark) OneUiGray.G90 else OneUiGray.G10
        HarmonizedColors(
            error = c.negative,
            errorContainer = neutralContainer,
            onErrorContainer = c.negative,
            success = c.positive,
            successContainer = neutralContainer,
            info = c.accent,
            infoContainer = neutralContainer,
            favorite = c.negative,
        )
    }
}
