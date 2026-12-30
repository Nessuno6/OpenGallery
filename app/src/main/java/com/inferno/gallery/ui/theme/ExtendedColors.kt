package com.inferno.gallery.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.inferno.gallery.ui.oneui.OneUiDarkColors
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiLightColors

/**
 * Semantic status & media-overlay colors mapped to Samsung One UI 9 tokens.
 */
@Immutable
data class PhotonColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val star: Color,
    val onMediaScrim: Color = OneUiGray.G01,
)

internal val LightPhotonColors = PhotonColors(
    success = OneUiLightColors.positive,
    onSuccess = OneUiGray.G01,
    successContainer = OneUiGray.G10,
    star = OneUiLightColors.warning,
    onMediaScrim = OneUiGray.G01,
)

internal val DarkPhotonColors = PhotonColors(
    success = OneUiDarkColors.positive,
    onSuccess = OneUiGray.G01,
    successContainer = OneUiGray.G90,
    star = OneUiDarkColors.warning,
    onMediaScrim = OneUiGray.G01,
)

internal val AmoledPhotonColors = DarkPhotonColors

val LocalPhotonColors = compositionLocalOf { LightPhotonColors }

/** Convenience accessor: `MaterialTheme.photonColors.success`. */
val MaterialTheme.photonColors: PhotonColors
    @Composable
    @ReadOnlyComposable
    get() = LocalPhotonColors.current
