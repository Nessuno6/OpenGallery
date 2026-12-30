// Samsung One UI 9 Video Controls bottom sheet (28dp sheet, 26dp flat card groups, OneUiSwitch, OneUiChip).
package com.inferno.gallery.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.ui.AspectRatioFrameLayout
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiSwitch
import com.inferno.gallery.ui.oneui.OneUiTextButton
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.theme.ShapeEdgeTop
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun VideoControlsBottomSheet(
    playbackSpeed: Float,
    onPlaybackSpeedChange: (Float) -> Unit,
    rotationDegrees: Int,
    onRotationDegreesChange: (Int) -> Unit,
    isLooping: Boolean,
    onLoopingChange: (Boolean) -> Unit,
    resizeMode: Int,
    onResizeModeChange: (Int) -> Unit,
    onReset: (() -> Unit)? = null,
    onDismissRequest: () -> Unit,
) {
    val c = OneUi.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val speedOptions = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val rotationOptions = listOf(0, 90, 180, 270)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = c.background,
        shape = ShapeEdgeTop,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 32.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(c.onSurfaceVariant.copy(alpha = 0.35f), CircleShape)
            )
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .padding(horizontal = OneUiDimens.PageMargin)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.video_controls_title),
                        style = OneUi.type.toolbarTitle,
                        color = c.onSurface,
                    )
                    if (onReset != null) {
                        OneUiTextButton(
                            text = stringResource(R.string.video_controls_reset),
                            onClick = onReset,
                        )
                    }
                }

                // Group 1: Playback (Speed + Loop)
                OneUiCardGroup {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.video_playback_speed),
                                style = OneUi.type.listPrimary,
                                color = c.onSurface,
                            )
                            Text(
                                text = if (playbackSpeed == 1.0f) stringResource(R.string.video_speed_normal) else "${playbackSpeed}×",
                                style = OneUi.type.listSecondary.copy(fontWeight = FontWeight.SemiBold),
                                color = c.accent,
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            speedOptions.forEach { speed ->
                                val isSelected = abs(speed - playbackSpeed) < 0.01f
                                val label = if (speed == 1.0f) "1.0×" else "${speed}×"
                                OneUiControlPill(
                                    label = label,
                                    selected = isSelected,
                                    onClick = { onPlaybackSpeedChange(speed) },
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        thickness = 0.5.dp,
                        color = c.divider,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .recoilClickable(RecoilKind.List, RectangleShape) { onLoopingChange(!isLooping) }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.video_loop_playback),
                                style = OneUi.type.listPrimary,
                                color = c.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.video_loop_playback_sub),
                                style = OneUi.type.listSecondary,
                                color = c.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.size(12.dp))
                        OneUiSwitch(
                            checked = isLooping,
                            onCheckedChange = onLoopingChange,
                        )
                    }
                }

                // Group 2: Display & Framing (Rotation + Aspect Mode)
                OneUiCardGroup {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.video_rotation_label),
                                style = OneUi.type.listPrimary,
                                color = c.onSurface,
                            )
                            Text(
                                text = "${rotationDegrees}°",
                                style = OneUi.type.listSecondary.copy(fontWeight = FontWeight.SemiBold),
                                color = c.accent,
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            rotationOptions.forEach { deg ->
                                OneUiControlPill(
                                    label = "${deg}°",
                                    selected = rotationDegrees == deg,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onRotationDegreesChange(deg) },
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(c.surfaceContainer, CircleShape)
                                    .recoilClickable(RecoilKind.Button, CircleShape) {
                                        onRotationDegreesChange((rotationDegrees + 90) % 360)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_ms_thin_rotate_right), // ONEUI-FALLBACK: rotate_right
                                    contentDescription = stringResource(R.string.cd_rotate_90),
                                    tint = c.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        thickness = 0.5.dp,
                        color = c.divider,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.video_aspect_mode),
                                style = OneUi.type.listPrimary,
                                color = c.onSurface,
                            )
                            Text(
                                text = stringResource(
                                    if (resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT) R.string.video_aspect_fit_sub
                                    else R.string.video_aspect_fill_sub
                                ),
                                style = OneUi.type.listSecondary,
                                color = c.onSurfaceVariant,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OneUiControlPill(
                                label = stringResource(R.string.video_aspect_fit),
                                selected = resizeMode == AspectRatioFrameLayout.RESIZE_MODE_FIT,
                                onClick = { onResizeModeChange(AspectRatioFrameLayout.RESIZE_MODE_FIT) },
                            )
                            OneUiControlPill(
                                label = stringResource(R.string.video_aspect_fill),
                                selected = resizeMode == AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                                onClick = { onResizeModeChange(AspectRatioFrameLayout.RESIZE_MODE_ZOOM) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OneUiControlPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = OneUi.colors
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(if (selected) c.accent else c.surfaceContainer, CircleShape)
            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = OneUi.type.chip.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = if (selected) OneUiGray.G01 else c.onSurface,
            maxLines = 1,
        )
    }
}
