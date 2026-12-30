package com.inferno.gallery.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.inferno.gallery.ui.oneui.OneUiDarkColors
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiLightColors
import com.inferno.gallery.ui.oneui.OneUiTheme
import kotlinx.coroutines.delay

// ─────────────────────────────────────────────────────────────────────────────
//  PhotonGalleryTheme — Pure Samsung One UI 9 Theme Engine for Open Gallery
//
//  • Zero Material 3 Expressive / Monet blue-tinted backgrounds or cards.
//  • Every M3 surface & container slot maps strictly to Samsung's One UI 9 gray scale:
//    - Light: bg #F3F3F5, card #FCFCFF, containers #E9E9EC / #E4E4E7, text #010102
//    - Dark:  bg #010102 (true black), card #17171A, containers #252528 / #3A3A3D, text #FCFCFF
//  • Accent blue (#387AFF light / #528BFF dark) is used strictly in accent slots.
//  • surfaceTint = Color.Transparent so M3 tonal elevation never tints surfaces.
// ─────────────────────────────────────────────────────────────────────────────

internal fun buildOneUiM3ColorScheme(
    darkTheme: Boolean,
    accentColor: Color = if (darkTheme) OneUiDarkColors.accent else OneUiLightColors.accent,
): ColorScheme {
    val oneUi = if (darkTheme) OneUiDarkColors else OneUiLightColors
    return if (darkTheme) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = OneUiGray.G01,
            primaryContainer = OneUiGray.G90,          // #252528 neutral container (no M3E blue tint)
            onPrimaryContainer = OneUiGray.G01,
            inversePrimary = OneUiLightColors.accent,
            secondary = OneUiGray.G40,
            onSecondary = OneUiGray.G100,
            secondaryContainer = OneUiGray.G90,        // #252528 neutral container
            onSecondaryContainer = OneUiGray.G01,
            tertiary = accentColor,
            onTertiary = OneUiGray.G01,
            tertiaryContainer = OneUiGray.G90,         // #252528 neutral container
            onTertiaryContainer = OneUiGray.G01,
            background = OneUiGray.G100,               // #010102 true black
            onBackground = OneUiGray.G01,              // #FCFCFF
            surface = OneUiGray.G100,                  // #010102 page canvas
            onSurface = OneUiGray.G01,                 // #FCFCFF
            surfaceVariant = OneUiGray.G90,            // #252528
            onSurfaceVariant = OneUiGray.G40,          // #A3A3A7
            surfaceTint = Color.Transparent,           // disable M3 tonal elevation tinting
            inverseSurface = OneUiGray.G01,
            inverseOnSurface = OneUiGray.G100,
            error = oneUi.negative,                    // #FF6B61
            onError = OneUiGray.G100,
            errorContainer = OneUiGray.G90,
            onErrorContainer = oneUi.negative,
            outline = OneUiGray.G70,                   // #4D4D52
            outlineVariant = oneUi.divider,            // 10% white hairline
            scrim = oneUi.scrim,
            surfaceBright = OneUiGray.G80,             // #3A3A3D
            surfaceDim = OneUiGray.G100,               // #010102
            surfaceContainerLowest = OneUiGray.G100,   // #010102
            surfaceContainerLow = OneUiGray.G95,       // #17171A flat card
            surfaceContainer = OneUiGray.G95,          // #17171A flat card
            surfaceContainerHigh = OneUiGray.G90,      // #252528 elevated neutral
            surfaceContainerHighest = OneUiGray.G80,   // #3A3A3D tonal button / pill base
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            onPrimary = OneUiGray.G01,
            primaryContainer = OneUiGray.G15,          // #E4E4E7 neutral container (no M3E blue tint)
            onPrimaryContainer = OneUiGray.G100,
            inversePrimary = OneUiDarkColors.accent,
            secondary = OneUiGray.G60,
            onSecondary = OneUiGray.G01,
            secondaryContainer = OneUiGray.G10,        // #E9E9EC neutral container
            onSecondaryContainer = OneUiGray.G100,
            tertiary = accentColor,
            onTertiary = OneUiGray.G01,
            tertiaryContainer = OneUiGray.G15,         // #E4E4E7 neutral container
            onTertiaryContainer = OneUiGray.G100,
            background = OneUiGray.G05,                // #F3F3F5 page background
            onBackground = OneUiGray.G100,             // #010102
            surface = OneUiGray.G05,                   // #F3F3F5 page canvas
            onSurface = OneUiGray.G100,                // #010102
            surfaceVariant = OneUiGray.G10,            // #E9E9EC
            onSurfaceVariant = OneUiGray.G60,          // #636368
            surfaceTint = Color.Transparent,           // disable M3 tonal elevation tinting
            inverseSurface = OneUiGray.G80,
            inverseOnSurface = OneUiGray.G01,
            error = oneUi.negative,                    // #E8453C
            onError = OneUiGray.G01,
            errorContainer = OneUiGray.G10,
            onErrorContainer = oneUi.negative,
            outline = OneUiGray.G20,                   // #CCCCCE
            outlineVariant = oneUi.divider,            // 8% black hairline
            scrim = oneUi.scrim,
            surfaceBright = OneUiGray.G01,             // #FCFCFF
            surfaceDim = OneUiGray.G10,                // #E9E9EC
            surfaceContainerLowest = OneUiGray.G01,    // #FCFCFF
            surfaceContainerLow = OneUiGray.G01,       // #FCFCFF flat card
            surfaceContainer = OneUiGray.G01,          // #FCFCFF flat card
            surfaceContainerHigh = OneUiGray.G10,      // #E9E9EC subtle neutral container
            surfaceContainerHighest = OneUiGray.G15,   // #E4E4E7 tonal button / input container
        )
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun PhotonGalleryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    colorPresetName: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "dynamic" else "default_blue",
    paletteStyleName: String = "TonalSpot",
    appSeedColor: Int = -1,
    useAmoledBlack: Boolean = true,
    useSystemFont: Boolean = false,
    fontScale: Float = 1.0f,
    animateTransitions: Boolean = true,
    motionStyle: String = "expressive",
    content: @Composable () -> Unit,
) {
    val oneUiAccent = if (darkTheme) OneUiDarkColors.accent else OneUiLightColors.accent
    val resolvedAccent = remember(darkTheme, colorPresetName, appSeedColor, oneUiAccent) {
        when {
            colorPresetName == "custom" && appSeedColor != -1 -> Color(appSeedColor)
            colorPresetName == "dynamic" || colorPresetName == "default_blue" -> oneUiAccent
            else -> ThemePalettes.getById(colorPresetName).seedColor
        }
    }

    val targetColorScheme = remember(darkTheme, resolvedAccent) {
        buildOneUiM3ColorScheme(darkTheme = darkTheme, accentColor = resolvedAccent)
    }

    var previousDarkTheme by remember { mutableStateOf(darkTheme) }
    var previousAccent by remember { mutableStateOf(resolvedAccent) }
    var isThemeAnimating by remember { mutableStateOf(false) }

    LaunchedEffect(darkTheme, resolvedAccent) {
        if (darkTheme != previousDarkTheme || resolvedAccent != previousAccent) {
            previousDarkTheme = darkTheme
            previousAccent = resolvedAccent
            if (animateTransitions) {
                isThemeAnimating = true
                delay(220)
                isThemeAnimating = false
            }
        }
    }

    val resolvedScheme = if (animateTransitions && isThemeAnimating) {
        animateColorScheme(target = targetColorScheme)
    } else {
        targetColorScheme
    }

    val photonColors = remember(darkTheme) {
        if (darkTheme) AmoledPhotonColors else LightPhotonColors
    }

    MotionTokens.isStandardMotion = (motionStyle == "standard")

    val typography = remember(useSystemFont, darkTheme) {
        appTypography(useSystemFont = useSystemFont, isDark = darkTheme)
    }

    val currentDensity = androidx.compose.ui.platform.LocalDensity.current
    val scaledDensity = remember(currentDensity.density, currentDensity.fontScale, fontScale) {
        androidx.compose.ui.unit.Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale * fontScale,
        )
    }

    CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides scaledDensity,
    ) {
        OneUiTheme(
            darkTheme = darkTheme,
            accentOverride = resolvedScheme.primary,
        ) {
            MaterialTheme(
                colorScheme = resolvedScheme,
                shapes = AppShapes,
                typography = typography,
            ) {
                val harmonized = harmonizedColors()
                CompositionLocalProvider(
                    LocalHarmonizedColors provides harmonized,
                    LocalPhotonColors provides photonColors,
                    content = content,
                )
            }
        }
    }
}

/**
 * Smooth surface color animation for Light/Dark mode transitions using One UI default decelerate easing (200ms).
 */
@Composable
private fun animateColorScheme(
    target: ColorScheme,
    animationSpec: AnimationSpec<Color> = tween(durationMillis = 200, easing = OneUiEasing.Default),
): ColorScheme {
    val bg = animateColorAsState(target.background, animationSpec, label = "bg").value
    val surface = animateColorAsState(target.surface, animationSpec, label = "surface").value
    val surfaceDim = animateColorAsState(target.surfaceDim, animationSpec, label = "surfaceDim").value
    val surfaceLow = animateColorAsState(target.surfaceContainerLow, animationSpec, label = "surfaceLow").value
    val surfaceLowest = animateColorAsState(target.surfaceContainerLowest, animationSpec, label = "surfaceLowest").value
    val surfaceContainer = animateColorAsState(target.surfaceContainer, animationSpec, label = "surfaceContainer").value
    val surfaceHigh = animateColorAsState(target.surfaceContainerHigh, animationSpec, label = "surfaceHigh").value
    val surfaceHighest = animateColorAsState(target.surfaceContainerHighest, animationSpec, label = "surfaceHighest").value
    val primary = animateColorAsState(target.primary, animationSpec, label = "primary").value

    return target.copy(
        background = bg,
        surface = surface,
        surfaceDim = surfaceDim,
        surfaceContainerLow = surfaceLow,
        surfaceContainerLowest = surfaceLowest,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceHigh,
        surfaceContainerHighest = surfaceHighest,
        primary = primary,
    )
}

/**
 * Immersive True-Black (#010102) Studio Theme for Photo Editor, Collage, and Stitch.
 * Always uses One UI 9 dark mode true-black canvas and #17171A flat neutral containers.
 */
@Composable
fun PhotonStudioTheme(
    content: @Composable () -> Unit,
) {
    val studioScheme = remember { buildOneUiM3ColorScheme(darkTheme = true, accentColor = OneUiDarkColors.accent) }

    val view = LocalView.current
    DisposableEffect(view) {
        var ctx = view.context
        var window: android.view.Window? = null
        while (ctx is android.content.ContextWrapper) {
            if (ctx is android.app.Activity) {
                window = ctx.window
                break
            }
            ctx = ctx.baseContext
        }
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLightStatus = insetsController?.isAppearanceLightStatusBars
        val prevLightNav = insetsController?.isAppearanceLightNavigationBars
        if (insetsController != null) {
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
        onDispose {
            if (insetsController != null) {
                if (prevLightStatus != null) insetsController.isAppearanceLightStatusBars = prevLightStatus
                if (prevLightNav != null) insetsController.isAppearanceLightNavigationBars = prevLightNav
            }
        }
    }

    OneUiTheme(darkTheme = true) {
        MaterialTheme(
            colorScheme = studioScheme,
            shapes = AppShapes,
            typography = MaterialTheme.typography,
        ) {
            val harmonized = harmonizedColors()
            CompositionLocalProvider(
                LocalHarmonizedColors provides harmonized,
                LocalPhotonColors provides AmoledPhotonColors,
                content = content,
            )
        }
    }
}
