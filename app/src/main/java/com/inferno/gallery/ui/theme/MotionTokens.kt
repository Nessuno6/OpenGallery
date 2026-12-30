@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.inferno.gallery.ui.theme

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing

/**
 * Open Gallery motion facade bridged to One UI 9 decelerate-dominant motion tokens (references/08).
 *
 * Existing exported symbols are retained so all screens compile cleanly while transitioning
 * to One UI 9's fast-start, long-soft-landing curves (`0.22, 0.25, 0, 1` default / `0.22, 0.5, 0, 1` push).
 */
object MotionTokens {

    @Volatile
    var isStandardMotion: Boolean = false

    private val expressiveScheme = MotionScheme.expressive()
    private val standardScheme = MotionScheme.standard()

    val scheme: MotionScheme
        get() = if (isStandardMotion) standardScheme else expressiveScheme

    // ── One UI 9 easing tokens (DECODED from Samsung resources) ────────

    /** One UI default `cubic-bezier(0.22, 0.25, 0, 1)` (`sesl_interpolator_22_25_0_1`). */
    val EmphasizedEasing: Easing = OneUiEasing.Default

    /** One UI forward push `cubic-bezier(0.22, 0.5, 0, 1)` (`interpolator_022_05_0_1`). */
    val EmphasizedDecelerateEasing: Easing = OneUiEasing.Push

    /** One UI exit `cubic-bezier(0.4, 0, 1, 1)` (`sem_list_popup_exit`). */
    val EmphasizedAccelerateEasing: Easing = OneUiEasing.Exit

    /** One UI standard/default `cubic-bezier(0.22, 0.25, 0, 1)`. */
    val StandardEasing: Easing = OneUiEasing.Default

    // ── One UI decelerate specs (non-bouncy by default per 08-motion) ──

    /** Press release / selection reaction (350ms OneUiEasing.Default). */
    fun <T> bouncySpring(): FiniteAnimationSpec<T> =
        tween(durationMillis = OneUiDuration.RecoilRelease, easing = OneUiEasing.Default)

    /** UI chrome and crisp transitions (250ms OneUiEasing.Default). */
    fun <T> snappySpring(): FiniteAnimationSpec<T> =
        tween(durationMillis = OneUiDuration.Switch, easing = OneUiEasing.Default)

    /** Content-area changes, modal sheets, container expansion (350ms OneUiEasing.Default). */
    fun <T> gentleSpring(): FiniteAnimationSpec<T> =
        tween(durationMillis = OneUiDuration.PopupEnter, easing = OneUiEasing.Default)

    /** Fast fade, color and alpha effects (150ms). */
    fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> =
        tween(durationMillis = OneUiDuration.Short, easing = OneUiEasing.Default)

    /** Default fade, color and alpha effects (220ms). */
    fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> =
        tween(durationMillis = OneUiDuration.Default, easing = OneUiEasing.Default)

    /** Slow/gentle fade, color and alpha effects (350ms). */
    fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> =
        tween(durationMillis = OneUiDuration.PopupEnter, easing = OneUiEasing.Default)

    /** Shared-element/container transforms — zero bounce, smooth deceleration. */
    fun <T> sharedElementSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    // ── One UI 9 duration tokens (DECODED) ─────────────────────────────

    object Durations {
        /** 150ms — quick toggles, crossfades, exit fades. */
        const val Short = OneUiDuration.Short

        /** 250ms — switches, chips, button state changes. */
        const val Medium = OneUiDuration.Switch

        /** 350ms — recoil release, popups, sheets, nav icon motion. */
        const val Long = OneUiDuration.RecoilRelease

        /** 450ms — page push transitions, hero transforms. */
        const val XLong = OneUiDuration.PushEnter
    }

    /** Crossfades use 150ms (`OneUiDuration.Short`). */
    const val CrossfadeDuration = Durations.Short
}

/**
 * Calm, steady motion tokens for wavy progress indicators across the app.
 */
object WavyProgressTokens {
    val LinearWavelength: Dp = 24.dp
    val CircularWavelength: Dp = 16.dp
    val CalmWaveSpeed: Dp = 4.dp
    val IdleWaveSpeed: Dp = 2.dp
}
