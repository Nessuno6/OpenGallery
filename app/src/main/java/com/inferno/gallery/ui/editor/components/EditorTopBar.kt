package com.inferno.gallery.ui.editor.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDarkColors
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiMenuItem
import com.inferno.gallery.ui.oneui.OneUiPopupMenu
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

/**
 * Samsung One UI 9 Photo Editor top bar (darkroom capsule controls, zero M3E SplitButton/DropdownMenu).
 */
@Composable
fun EditorTopBar(
    onCancel: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    canUndo: Boolean,
    canRedo: Boolean,
    hasModifications: Boolean,
    onSave: () -> Unit = {},
    onSaveAsCopy: () -> Unit = {},
    onMoreOptions: () -> Unit,
    isComparingOriginal: Boolean = false,
    onComparingChange: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = OneUiDarkColors.accent
    val pillBg = OneUiGray.G90
    val fg = OneUiGray.G01
    var showSaveMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(64.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left side: Close capsule + Undo/Redo floating capsule + Compare circle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(pillBg)
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onCancel),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Close),
                    contentDescription = stringResource(id = R.string.action_cancel),
                    tint = fg,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Floating Undo / Redo capsule pill
            Row(
                modifier = Modifier
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(pillBg)
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .alpha(if (canUndo) 1f else 0.38f)
                        .recoilClickable(RecoilKind.Button, CircleShape, enabled = canUndo, onClick = onUndo),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ms_thin_undo),
                        contentDescription = stringResource(R.string.editor_action_undo),
                        tint = fg,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .alpha(if (canRedo) 1f else 0.38f)
                        .recoilClickable(RecoilKind.Button, CircleShape, enabled = canRedo, onClick = onRedo),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ms_thin_redo),
                        contentDescription = stringResource(R.string.editor_action_redo),
                        tint = fg,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            if (hasModifications && onComparingChange != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (isComparingOriginal) accent else pillBg)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                onComparingChange(true)
                                try {
                                    waitForUpOrCancellation()
                                } finally {
                                    onComparingChange(false)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ms_thin_compare),
                        contentDescription = stringResource(R.string.editor_action_original),
                        tint = fg,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Right side: One UI Accent Save capsule (+ Save/Copy popup) + More circle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = hasModifications,
                enter = fadeIn(tween(OneUiDuration.Short, easing = OneUiEasing.Default)) +
                    scaleIn(initialScale = 0.88f, animationSpec = tween(OneUiDuration.Short, easing = OneUiEasing.Default)),
                exit = fadeOut(tween(OneUiDuration.PopupExit, easing = OneUiEasing.Exit)) +
                    scaleOut(targetScale = 0.88f, animationSpec = tween(OneUiDuration.PopupExit, easing = OneUiEasing.Exit))
            ) {
                Box {
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(accent),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .height(40.dp)
                                .recoilClickable(RecoilKind.Button, CircleShape, onClick = onSave)
                                .padding(start = 16.dp, end = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.editor_action_save),
                                style = OneUi.type.button.copy(fontWeight = FontWeight.SemiBold),
                                color = fg,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(18.dp)
                                .background(Color.White.copy(alpha = 0.28f)) // ONEUI-OK: subtle capsule separator on accent
                        )
                        Box(
                            modifier = Modifier
                                .size(width = 34.dp, height = 40.dp)
                                .recoilClickable(RecoilKind.Button, CircleShape) {
                                    showSaveMenu = !showSaveMenu
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ms_thin_unfold_more),
                                contentDescription = stringResource(R.string.editor_save_options_cd),
                                tint = fg,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { rotationZ = if (showSaveMenu) 180f else 0f }
                            )
                        }
                    }

                    OneUiPopupMenu(
                        expanded = showSaveMenu,
                        onDismissRequest = { showSaveMenu = false },
                        offset = IntOffset(0, 48),
                        items = listOf(
                            OneUiMenuItem(
                                label = stringResource(R.string.editor_action_save),
                                icon = painterResource(id = R.drawable.ic_ms_thin_save),
                                onClick = onSave
                            ),
                            OneUiMenuItem(
                                label = stringResource(R.string.editor_action_save_copy),
                                icon = painterResource(id = R.drawable.ic_ms_thin_content_copy),
                                onClick = onSaveAsCopy
                            )
                        )
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(pillBg)
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onMoreOptions),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.MoreVert),
                    contentDescription = stringResource(R.string.cd_more_options),
                    tint = fg,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
