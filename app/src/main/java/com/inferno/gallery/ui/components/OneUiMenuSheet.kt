package com.inferno.gallery.ui.components

import androidx.annotation.DrawableRes
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

private data class MenuGridAction(
    val label: String,
    @DrawableRes val iconRes: Int,
    val onClick: () -> Unit,
)

/**
 * Samsung Gallery One UI 9 floating Menu modal bottom sheet.
 *
 * Matches the measured phone layout (VISUAL_SPEC.md §7):
 * - Floating card with 10dp side margins, 8dp bottom offset above safe area, 26dp radius.
 * - `#FCFCFF` light / `#17171A` dark flat card over a soft dimmed scrim.
 * - Clean 4x2 grid of 46dp circular buttons with One UI icons, recoil press, and 12sp labels:
 *   Row 1: Videos, Favorites, Places, People
 *   Row 2: Vault, Trash, Cleaner, Settings
 * - Optional compact secondary creation capsule row for Collage & Stitch.
 */
@Composable
fun OneUiMenuSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    onVideosClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onPlacesClick: () -> Unit,
    onPeopleClick: () -> Unit,
    onVaultClick: () -> Unit,
    onTrashClick: () -> Unit,
    onCleanerClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onCollageClick: (() -> Unit)? = null,
    onStitchClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    val config = LocalConfiguration.current
    val isShortHeight = config.screenHeightDp < 480
    val maxSheetHeight: Dp = if (isShortHeight) {
        (config.screenHeightDp * 0.60f).dp
    } else {
        Dp.Unspecified
    }

    BackHandler(enabled = visible) {
        onDismiss()
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Soft modal scrim
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(OneUiDuration.PopupAlpha, easing = LinearEasing)),
            exit = fadeOut(tween(OneUiDuration.PopupExit, easing = LinearEasing)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (c.isDark) 0.52f else 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
            )
        }

        // Floating 26dp One UI menu card
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    start = OneUiDimens.PageMargin,
                    end = OneUiDimens.PageMargin,
                    bottom = OneUiDimens.BottomNavOffset,
                ),
            enter = slideInVertically(
                animationSpec = tween(OneUiDuration.Switch, easing = OneUiEasing.Default),
                initialOffsetY = { it / 5 },
            ) + fadeIn(tween(OneUiDuration.PopupAlpha, easing = LinearEasing)),
            exit = slideOutVertically(
                animationSpec = tween(OneUiDuration.PopupExit, easing = OneUiEasing.Exit),
                targetOffsetY = { it / 5 },
            ) + fadeOut(tween(OneUiDuration.PopupExit, easing = OneUiEasing.Exit)),
        ) {
            val row1 = listOf(
                MenuGridAction(stringResource(R.string.album_videos), OneUiIcons.Video) {
                    onDismiss()
                    onVideosClick()
                },
                MenuGridAction(stringResource(R.string.album_favorites), OneUiIcons.Favorite) {
                    onDismiss()
                    onFavoritesClick()
                },
                MenuGridAction(stringResource(R.string.section_places), OneUiIcons.Location) {
                    onDismiss()
                    onPlacesClick()
                },
                MenuGridAction("People", OneUiIcons.People) {
                    onDismiss()
                    onPeopleClick()
                },
            )
            val row2 = listOf(
                MenuGridAction("Vault", OneUiIcons.Lock) {
                    onDismiss()
                    onVaultClick()
                },
                MenuGridAction("Trash", OneUiIcons.Delete) {
                    onDismiss()
                    onTrashClick()
                },
                MenuGridAction("Cleaner", OneUiIcons.Clean) {
                    onDismiss()
                    onCleanerClick()
                },
                MenuGridAction(stringResource(R.string.settings_title), OneUiIcons.Settings) {
                    onDismiss()
                    onSettingsClick()
                },
            )

            val circleFill = if (c.isDark) OneUiGray.G90 else OneUiGray.G05

            Column(
                modifier = Modifier
                    .widthIn(max = OneUiDimens.BottomNavMaxWidth)
                    .fillMaxWidth()
                    .then(if (isShortHeight) Modifier.heightIn(max = maxSheetHeight) else Modifier)
                    .clip(OneUiShapes.Card)
                    .background(c.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 22.dp),
            ) {
                MenuActionRow(actions = row1, circleFill = circleFill)
                Spacer(Modifier.height(20.dp))
                MenuActionRow(actions = row2, circleFill = circleFill)

                if (onCollageClick != null || onStitchClick != null) {
                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        thickness = 0.5.dp,
                        color = c.divider,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (onCollageClick != null) {
                            MenuSecondaryCapsule(
                                label = stringResource(R.string.action_collage),
                                iconRes = OneUiIcons.SplitView,
                                fill = circleFill,
                                onClick = {
                                    onDismiss()
                                    onCollageClick()
                                },
                            )
                        }
                        if (onStitchClick != null) {
                            MenuSecondaryCapsule(
                                label = stringResource(R.string.action_stitch),
                                iconRes = OneUiIcons.ScreenCapture,
                                fill = circleFill,
                                onClick = {
                                    onDismiss()
                                    onStitchClick()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuActionRow(
    actions: List<MenuGridAction>,
    circleFill: Color,
) {
    val c = OneUi.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Top,
    ) {
        actions.forEach { action ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(circleFill, CircleShape)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = action.onClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = OneUiIcons.painter(action.iconRes),
                        contentDescription = action.label,
                        tint = c.onSurface,
                        modifier = Modifier.size(OneUiDimens.IconSize),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = action.label,
                    style = OneUi.type.caption.copy(
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = c.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MenuSecondaryCapsule(
    label: String,
    @DrawableRes iconRes: Int,
    fill: Color,
    onClick: () -> Unit,
) {
    val c = OneUi.colors
    Row(
        modifier = Modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(fill, CircleShape)
            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = OneUiIcons.painter(iconRes),
            contentDescription = null,
            tint = c.onSurface,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = OneUi.type.chip.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            color = c.onSurface,
            maxLines = 1,
        )
    }
}
