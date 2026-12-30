// Samsung One UI 9 capsule buttons with recoil press feedback (backward-compatible API).
package com.inferno.gallery.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

/**
 * One UI 9 capsule button (CircleShape, flat tonal/accent fill, RecoilKind.Button 0.96f press).
 * Preserves the legacy [ExpressiveButton] signature for seamless compatibility across screens.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun ExpressiveButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: ButtonColors = ButtonDefaults.buttonColors(
        containerColor = OneUi.colors.surfaceContainer,
        contentColor = OneUi.colors.onSurface,
        disabledContainerColor = OneUi.colors.surfaceContainer,
        disabledContentColor = OneUi.colors.onSurface,
    ),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 11.dp),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable RowScope.() -> Unit,
) {
    val containerColor = if (enabled) colors.containerColor else colors.disabledContainerColor
    val contentColor = if (enabled) colors.contentColor else colors.disabledContentColor
    val borderMod = if (border != null) Modifier.border(border, CircleShape) else Modifier

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        ProvideTextStyle(OneUi.type.button) {
            Row(
                modifier = modifier
                    .alpha(if (enabled) 1f else 0.4f)
                    .heightIn(min = 44.dp)
                    .clip(CircleShape)
                    .background(containerColor, CircleShape)
                    .then(borderMod)
                    .recoilClickable(
                        kind = RecoilKind.Button,
                        shape = CircleShape,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onClick,
                    )
                    .padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

/**
 * One UI 9 circular icon button (CircleShape, flat neutral surface, RecoilKind.Button).
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun ExpressiveFilledIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: IconButtonColors = IconButtonDefaults.filledIconButtonColors(
        containerColor = OneUi.colors.surfaceContainer,
        contentColor = OneUi.colors.onSurface,
        disabledContainerColor = OneUi.colors.surfaceContainer,
        disabledContentColor = OneUi.colors.onSurface,
    ),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    val containerColor = if (enabled) colors.containerColor else colors.disabledContainerColor
    val contentColor = if (enabled) colors.contentColor else colors.disabledContentColor

    CompositionLocalProvider(LocalContentColor provides contentColor) {
        Box(
            modifier = modifier
                .alpha(if (enabled) 1f else 0.4f)
                .size(40.dp)
                .clip(CircleShape)
                .background(containerColor, CircleShape)
                .recoilClickable(
                    kind = RecoilKind.Button,
                    shape = CircleShape,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}
