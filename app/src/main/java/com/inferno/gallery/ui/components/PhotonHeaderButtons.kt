package com.inferno.gallery.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

/**
 * One UI 9 header action button (40dp circular touch slot with mandatory press recoil).
 *
 * Keeps full signature compatibility with existing callers across the app while
 * replacing M3 bouncy springs and opaque circles with One UI 9 plain toolbar slots.
 */
@Composable
fun PhotonHeaderIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.filledIconButtonColors(
        containerColor = Color.Transparent,
        contentColor = OneUi.colors.onSurface,
    ),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    val contentTint = if (enabled) colors.contentColor else colors.contentColor.copy(alpha = 0.4f)
    Box(
        modifier = modifier
            .size(OneUiDimens.ActionSlot)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .then(
                if (colors.containerColor != Color.Transparent) {
                    Modifier.background(colors.containerColor, CircleShape)
                } else {
                    Modifier
                }
            )
            .recoilClickable(
                kind = RecoilKind.Button,
                shape = CircleShape,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentTint) {
            content()
        }
    }
}

/**
 * One UI 9 back navigation button using the thin `<` chevron icon (`OneUiIcons.Back`).
 */
@Composable
fun PhotonBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = stringResource(R.string.cd_back),
) {
    PhotonHeaderIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
    ) {
        Icon(
            painter = OneUiIcons.painter(OneUiIcons.Back),
            contentDescription = contentDescription,
            tint = OneUi.colors.onSurface,
            modifier = Modifier.size(OneUiDimens.IconSize),
        )
    }
}

/**
 * One UI 9 close button using the native One UI close icon (`OneUiIcons.Close`).
 */
@Composable
fun PhotonCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = stringResource(R.string.action_close),
) {
    PhotonHeaderIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
    ) {
        Icon(
            painter = OneUiIcons.painter(OneUiIcons.Close),
            contentDescription = contentDescription,
            tint = OneUi.colors.onSurface,
            modifier = Modifier.size(OneUiDimens.IconSize),
        )
    }
}

/**
 * One UI 9 overflow 3-dot button in a 40dp circular recoil slot (`OneUiIcons.MoreVert`).
 */
@Composable
fun PhotonOverflowMenuButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.filledIconButtonColors(
        containerColor = Color.Transparent,
        contentColor = OneUi.colors.onSurface,
    ),
    contentDescription: String? = stringResource(R.string.cd_more_options),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    PhotonHeaderIconButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
    ) {
        Icon(
            painter = OneUiIcons.painter(OneUiIcons.MoreVert),
            contentDescription = contentDescription,
            tint = colors.contentColor,
            modifier = Modifier.size(OneUiDimens.IconSize),
        )
    }
}
