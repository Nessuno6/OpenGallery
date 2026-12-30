// One UI 9 popup menu + 3-tier blurred dialog (references/05 §C, 07 §12–13, 08 §3).
package com.inferno.gallery.ui.oneui

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import dev.chrisbanes.haze.HazeState

/** Item entry for [OneUiPopupMenu]. */
data class OneUiMenuItem(
    val label: String,
    val icon: Painter? = null,
    val destructive: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * One UI 9 overflow / context popup menu (references/07 §13, 08 §3).
 *
 * - 26dp glass panel (elevation 8dp), items 48–52dp, 16sp text.
 * - Enter: scale 0.8 → 1.0 from [transformOrigin] in 350ms [OneUiEasing.Default] + alpha 200ms.
 * - Exit: scale 1.0 → 0.8 + alpha in 200ms [OneUiEasing.Exit].
 */
@Composable
fun OneUiPopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<OneUiMenuItem>,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    alignment: Alignment = Alignment.TopEnd,
    offset: IntOffset = IntOffset.Zero,
    transformOrigin: TransformOrigin = TransformOrigin(1f, 0f),
    minWidth: Dp = 196.dp,
    maxWidth: Dp = 280.dp,
) {
    val visibleState = remember { MutableTransitionState(false) }
    visibleState.targetState = expanded

    if (visibleState.currentState || visibleState.targetState) {
        Popup(
            alignment = alignment,
            offset = offset,
            onDismissRequest = onDismissRequest,
            properties = PopupProperties(focusable = true),
        ) {
            val c = OneUi.colors
            AnimatedVisibility(
                visibleState = visibleState,
                enter = oneUiPopupEnter(transformOrigin),
                exit = oneUiPopupExit(transformOrigin),
            ) {
                val panelModifier = if (hazeState != null) {
                    modifier.oneUiGlass(hazeState, OneUiShapes.Card, elevation = OneUiDimens.ElevationLg)
                } else {
                    modifier.oneUiGlassFallback(OneUiShapes.Card, elevation = OneUiDimens.ElevationLg)
                }
                Column(
                    modifier = panelModifier
                        .widthIn(min = minWidth, max = maxWidth)
                        .padding(vertical = 8.dp),
                ) {
                    items.forEach { item ->
                        val textColor = when {
                            !item.enabled -> c.onSurface.copy(alpha = 0.4f)
                            item.destructive -> c.negative
                            else -> c.onSurface
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .recoilClickable(
                                    kind = RecoilKind.List,
                                    shape = RectangleShape,
                                    enabled = item.enabled,
                                ) {
                                    onDismissRequest()
                                    item.onClick()
                                }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (item.icon != null) {
                                Icon(
                                    painter = item.icon,
                                    contentDescription = null,
                                    tint = textColor,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(14.dp))
                            }
                            Text(
                                text = item.label,
                                style = OneUi.type.listPrimary.copy(fontSize = 16.sp),
                                color = textColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Transparent drawable whose [getOutline] returns a rounded rect matching the One UI 26dp card,
 * so Android cross-window blur and Samsung `semSetBlurInfo` clip the live backdrop blur to the exact card corners.
 */
private class RoundedOutlineDrawable(private val cornerPx: Float) : Drawable() {
    override fun draw(canvas: Canvas) = Unit
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    override fun getOutline(outline: Outline) {
        outline.setRoundRect(bounds, cornerPx)
    }
}

/**
 * One UI 9 Dialog (references/05 §C, 07 §12, 08 §3).
 *
 * - 26dp card ([OneUiShapes.Card]), 24dp padding, 19sp bold title, 15sp body, divider-free button row.
 * - Uses 3-tier [OneUiWindowBlur]: Android cross-window blur → Samsung `semSetBlurInfo` → solid card fallback.
 * - Enter: translateY + alpha (150ms) in 300ms [OneUiEasing.SineOut80].
 */
@Composable
fun OneUiDialog(
    onDismissRequest: () -> Unit,
    title: String? = null,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = true),
    buttons: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = OneUi.colors
    val density = LocalDensity.current
    val cornerPx = with(density) { 26.dp.toPx() }
    val blurRadiusPx = with(density) { OneUiGlassBlur.toPx().toInt() }

    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        var activeTier by remember { mutableStateOf(BlurTier.Solid) }
        val view = LocalView.current

        DisposableEffect(view, cornerPx, blurRadiusPx) {
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window
            var windowBlur: OneUiWindowBlur? = null
            if (dialogWindow != null) {
                dialogWindow.setBackgroundDrawable(RoundedOutlineDrawable(cornerPx))
                dialogWindow.setWindowAnimations(0)
                windowBlur = OneUiWindowBlur(
                    window = dialogWindow,
                    androidRadiusPx = blurRadiusPx,
                    cornerPx = cornerPx,
                    onTier = { tier -> activeTier = tier },
                ).also { it.install() }
            }
            onDispose {
                windowBlur?.uninstall()
            }
        }

        val visibleState = remember { MutableTransitionState(false) }
        LaunchedEffect(Unit) { visibleState.targetState = true }

        val cardBg = when (activeTier) {
            BlurTier.Android -> c.glass
            BlurTier.Samsung -> if (c.isDark) c.surface.copy(alpha = 0.40f) else c.surface.copy(alpha = 0.55f)
            BlurTier.Solid -> c.surface.copy(alpha = 0.96f)
        }
        val borderMod = when (activeTier) {
            BlurTier.Samsung -> Modifier // Samsung tier: no white rim / hairline border (05 §C6)
            else -> Modifier.border(1.dp, c.glassRim, OneUiShapes.Card)
        }

        AnimatedVisibility(
            visibleState = visibleState,
            enter = slideInVertically(tween(OneUiDuration.Dialog, easing = OneUiEasing.SineOut80)) { it / 10 } +
                fadeIn(tween(OneUiDuration.DialogAlphaIn, easing = LinearEasing)),
            exit = slideOutVertically(tween(OneUiDuration.Dialog, easing = OneUiEasing.Exit)) { it / 10 } +
                fadeOut(tween(OneUiDuration.DialogAlphaOut, easing = LinearEasing)),
        ) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(OneUiShapes.Card)
                    .background(cardBg)
                    .then(borderMod)
                    .padding(24.dp),
            ) {
                if (title != null) {
                    Text(
                        text = title,
                        style = OneUi.type.subpageTitle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                        color = c.onSurface,
                    )
                    Spacer(Modifier.height(14.dp))
                }
                content()
                if (buttons != null) {
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        content = buttons,
                    )
                }
            }
        }
    }
}
