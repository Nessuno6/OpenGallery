// Samsung One UI 9 flat 26dp grouped card primitives (replacing legacy M3E split-corner cards).
package com.inferno.gallery.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

/**
 * One UI 9 card defaults — flat 26dp container (#FCFCFF light / #17171A dark), zero split-pill seams.
 * Exported names retained for backward compatibility across existing screens.
 */
object PhotonConnectedCardDefaults {
    val OuterCornerRadius: Dp = 26.dp
    val InnerCornerRadius: Dp = 0.dp
    val StandaloneCornerRadius: Dp = 26.dp
    val ItemSpacing: Dp = 0.dp
    val ContentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp)

    fun shapeForPosition(
        index: Int?,
        count: Int?,
        outerCornerRadius: Dp = OuterCornerRadius,
        innerCornerRadius: Dp = InnerCornerRadius,
        standaloneCornerRadius: Dp = StandaloneCornerRadius,
    ): CornerBasedShape {
        return when {
            index != null && count != null -> when {
                count <= 1 -> RoundedCornerShape(outerCornerRadius)
                index == 0 -> RoundedCornerShape(
                    topStart = outerCornerRadius,
                    topEnd = outerCornerRadius,
                    bottomStart = innerCornerRadius,
                    bottomEnd = innerCornerRadius,
                )
                index == count - 1 -> RoundedCornerShape(
                    topStart = innerCornerRadius,
                    topEnd = innerCornerRadius,
                    bottomStart = outerCornerRadius,
                    bottomEnd = outerCornerRadius,
                )
                else -> RoundedCornerShape(innerCornerRadius)
            }
            else -> RoundedCornerShape(standaloneCornerRadius)
        }
    }
}

/**
 * Samsung One UI 9 flat 26dp card group container (replaces M3E split-seam card stacks).
 */
@Composable
fun PhotonConnectedCardGroup(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    @Suppress("UNUSED_PARAMETER") clipToOutline: Boolean = true,
    @Suppress("UNUSED_PARAMETER") verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val resolvedShape = shape ?: OneUiShapes.Card
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(resolvedShape)
            .background(OneUi.colors.surface),
        verticalArrangement = Arrangement.spacedBy(0.dp),
        content = content,
    )
}

/**
 * List overload for [PhotonConnectedCardGroup].
 */
@Composable
fun <T> PhotonConnectedCardGroup(
    items: List<T>,
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    clipToOutline: Boolean = true,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(0.dp),
    itemContent: @Composable ColumnScope.(index: Int, count: Int, item: T) -> Unit,
) {
    PhotonConnectedCardGroup(
        modifier = modifier,
        shape = shape,
        clipToOutline = clipToOutline,
        verticalArrangement = verticalArrangement,
    ) {
        val totalCount = items.size
        items.forEachIndexed { index, item ->
            itemContent(index, totalCount, item)
        }
    }
}

/**
 * Samsung One UI 9 flat grouped list row with recoil feedback and 0.5dp inset hairline dividers.
 */
@Composable
fun PhotonConnectedCardItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = OneUi.colors.surface,
    contentPadding: PaddingValues = PhotonConnectedCardDefaults.ContentPadding,
    onClick: (() -> Unit)? = null,
    index: Int? = null,
    count: Int? = null,
    shape: CornerBasedShape? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val c = OneUi.colors
    val isStandalone = (index == null || count == null || count <= 1)
    val itemShape: Shape = shape ?: if (isStandalone) OneUiShapes.Card else RectangleShape
    val showDivider = index != null && count != null && index < count - 1
    val contentAlpha = if (enabled) 1f else 0.4f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(itemShape)
            .background(containerColor),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides c.onSurface.copy(alpha = contentAlpha),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (onClick != null) {
                            Modifier.recoilClickable(
                                kind = RecoilKind.List,
                                shape = RectangleShape,
                                enabled = enabled,
                                onClick = onClick,
                            )
                        } else {
                            Modifier
                        }
                    )
                    .padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingContent != null) {
                    Box(modifier = Modifier.padding(end = 16.dp)) {
                        leadingContent()
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = OneUi.type.listPrimary,
                        color = c.onSurface.copy(alpha = contentAlpha),
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = OneUi.type.listSecondary,
                            color = c.onSurfaceVariant.copy(alpha = contentAlpha),
                        )
                    }
                    content?.invoke(this)
                }

                if (trailingContent != null) {
                    Spacer(modifier = Modifier.padding(start = 12.dp))
                    trailingContent()
                }
            }
        }

        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = if (leadingContent != null) 64.dp else 20.dp, end = 20.dp),
                thickness = 0.5.dp,
                color = c.divider,
            )
        }
    }
}

/**
 * Samsung One UI 9 flat grouped wrapper (zero corner-morphing bounce or split seams).
 */
@Composable
fun PhotonConnectedCardWrapper(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = OneUi.colors.surface,
    content: @Composable () -> Unit,
) {
    val c = OneUi.colors
    val itemShape: Shape = if (count <= 1) OneUiShapes.Card else RectangleShape
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(itemShape)
            .background(containerColor),
    ) {
        content()
        if (index < count - 1) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                thickness = 0.5.dp,
                color = c.divider,
            )
        }
    }
}
