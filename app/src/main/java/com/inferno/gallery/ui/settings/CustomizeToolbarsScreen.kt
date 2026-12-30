package com.inferno.gallery.ui.settings

import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.inferno.gallery.R
import com.inferno.gallery.ui.components.DragActionType
import com.inferno.gallery.ui.components.DragDropTargetZone
import com.inferno.gallery.ui.components.rememberToolbarDragDropState
import com.inferno.gallery.ui.model.SelectionDockAction
import com.inferno.gallery.ui.model.ViewerToolbarAction
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiBottomEdgeVeil
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiChip
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiSectionLabel
import com.inferno.gallery.ui.oneui.OneUiTopEdgeVeil
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.theme.getSegmentShape
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

enum class ToolbarCustomizationTarget {
    VIEWER,
    SELECTION_DOCK
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeToolbarsScreen(
    onBackClick: () -> Unit,
    settingsViewModel: com.inferno.gallery.ui.SettingsViewModel,
    initialTarget: ToolbarCustomizationTarget = ToolbarCustomizationTarget.VIEWER,
    showTopBar: Boolean = true,
    modifier: Modifier = Modifier
) {
    val c = OneUi.colors
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val haptics = LocalHapticFeedback.current
    val hazeState = remember { HazeState() }

    var selectedTargetName by rememberSaveable(initialTarget) { mutableStateOf(initialTarget.name) }
    val selectedTarget = remember(selectedTargetName) {
        runCatching { ToolbarCustomizationTarget.valueOf(selectedTargetName) }
            .getOrDefault(ToolbarCustomizationTarget.VIEWER)
    }

    val viewerActiveIds by settingsViewModel.viewerToolbarActions.collectAsState()
    val selectionActiveIds by settingsViewModel.selectionDockActions.collectAsState()

    val currentActiveIds = if (selectedTarget == ToolbarCustomizationTarget.VIEWER) viewerActiveIds else selectionActiveIds
    val currentAvailableIds = remember(selectedTarget, currentActiveIds) {
        if (selectedTarget == ToolbarCustomizationTarget.VIEWER) {
            ViewerToolbarAction.ALL.map { it.id }.filter { it !in currentActiveIds }
        } else {
            SelectionDockAction.ALL.map { it.id }.filter { it !in currentActiveIds }
        }
    }

    val dragDropState = rememberToolbarDragDropState(minSlots = 2, maxSlots = 6)

    var rootBoxTopLeft by remember { mutableStateOf(Offset.Zero) }
    var toolbarBounds by remember { mutableStateOf<Rect?>(null) }
    var shelfBounds by remember { mutableStateOf<Rect?>(null) }
    val slotCenters = remember { mutableStateMapOf<Int, Float>() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                rootBoxTopLeft = coords.positionInRoot()
            }
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .then(if (showTopBar) Modifier.hazeSource(hazeState) else Modifier)
                .padding(horizontal = OneUiDimens.PageMargin, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── One UI 9 64dp Sub-page Header ───────────────────────────────
            if (showTopBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(OneUiDimens.ToolbarHeight)
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(OneUiDimens.ActionSlot)
                            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onBackClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Back),
                            contentDescription = stringResource(R.string.action_back),
                            tint = c.onSurface,
                            modifier = Modifier.size(OneUiDimens.IconSize)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.customize_toolbars_title),
                        style = OneUi.type.subpageTitle,
                        color = c.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ── Segmented Target Switcher (One UI Capsule Chips) ─────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(c.surface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OneUiChip(
                    text = stringResource(R.string.toolbar_target_viewer),
                    selected = selectedTarget == ToolbarCustomizationTarget.VIEWER,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selectedTargetName = ToolbarCustomizationTarget.VIEWER.name
                        dragDropState.reset()
                        slotCenters.clear()
                    }
                )
                OneUiChip(
                    text = stringResource(R.string.toolbar_target_selection),
                    selected = selectedTarget == ToolbarCustomizationTarget.SELECTION_DOCK,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selectedTargetName = ToolbarCustomizationTarget.SELECTION_DOCK.name
                        dragDropState.reset()
                        slotCenters.clear()
                    }
                )
            }

            // ── Live Interactive Preview Card (26dp flat OneUiCardGroup) ─────
            val toolbarHovered = dragDropState.hoverTargetZone == DragDropTargetZone.TOOLBAR
            OneUiCardGroup(
                modifier = Modifier
                    .onGloballyPositioned { coordinates ->
                        toolbarBounds = coordinates.boundsInRoot()
                    }
                    .then(
                        if (toolbarHovered) {
                            Modifier.border(1.5.dp, c.accent, com.inferno.gallery.ui.oneui.OneUiShapes.Card)
                        } else {
                            Modifier
                        }
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.toolbar_live_preview),
                            style = OneUi.type.listPrimary.copy(fontWeight = FontWeight.SemiBold),
                            color = c.onSurface
                        )
                        Text(
                            text = stringResource(R.string.toolbar_tools_count, currentActiveIds.size),
                            style = OneUi.type.listSecondary.copy(fontWeight = FontWeight.SemiBold),
                            color = c.accent
                        )
                    }

                    Text(
                        text = stringResource(R.string.toolbar_drag_hint),
                        style = OneUi.type.listSecondary,
                        color = c.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 18.dp)
                    )

                    // Live floating capsule pill mockup
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 380.dp)
                                .height(64.dp)
                                .clip(CircleShape)
                                .background(c.surfaceContainer)
                                .padding(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val total = currentActiveIds.size
                                currentActiveIds.forEachIndexed { index, id ->
                                    val (iconRes, labelRes) = if (selectedTarget == ToolbarCustomizationTarget.VIEWER) {
                                        val action = ViewerToolbarAction.fromId(id) ?: return@forEachIndexed
                                        action.iconRes to action.labelRes
                                    } else {
                                        val action = SelectionDockAction.fromId(id) ?: return@forEachIndexed
                                        action.iconRes to action.labelRes
                                    }

                                    val tileShape = getSegmentShape(
                                        index = index,
                                        total = total,
                                        outerCorner = 26.dp,
                                        innerCorner = 8.dp
                                    )

                                    val isBeingDragged = dragDropState.isDragging &&
                                        dragDropState.dragSourceZone == DragDropTargetZone.TOOLBAR &&
                                        dragDropState.draggedId == id

                                    val isSlotHovered = dragDropState.isDragging &&
                                        dragDropState.hoverTargetZone == DragDropTargetZone.TOOLBAR &&
                                        dragDropState.hoverSlotIndex == index

                                    val slotScale by animateFloatAsState(
                                        targetValue = if (isSlotHovered && !isBeingDragged) 1.06f else 1f,
                                        animationSpec = tween(OneUiDuration.Short, easing = OneUiEasing.Default),
                                        label = "toolbarSlotScale"
                                    )

                                    var itemPositionInRoot by remember { mutableStateOf(Offset.Zero) }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .onGloballyPositioned { coords ->
                                                itemPositionInRoot = coords.positionInRoot()
                                                slotCenters[index] = coords.boundsInRoot().center.x
                                            }
                                            .graphicsLayer {
                                                scaleX = slotScale
                                                scaleY = slotScale
                                                alpha = if (isBeingDragged) 0.25f else 1f
                                            }
                                            .clip(tileShape)
                                            .background(
                                                if (isSlotHovered && !isBeingDragged) c.accent.copy(alpha = 0.20f)
                                                else c.surface
                                            )
                                            .pointerInput(id, index, selectedTarget) {
                                                detectDragGestures(
                                                    onDragStart = { localOffset ->
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        dragDropState.startDrag(
                                                            id = id,
                                                            sourceZone = DragDropTargetZone.TOOLBAR,
                                                            sourceIndex = index,
                                                            initialGlobalOffset = itemPositionInRoot + localOffset
                                                        )
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        val sortedCenters = slotCenters.entries.sortedBy { it.key }.map { it.value }
                                                        dragDropState.updateDrag(
                                                            dragDelta = dragAmount,
                                                            toolbarBounds = toolbarBounds,
                                                            shelfBounds = shelfBounds,
                                                            slotCenters = sortedCenters
                                                        )
                                                    },
                                                    onDragEnd = {
                                                        val result = dragDropState.endDrag(
                                                            currentActive = currentActiveIds,
                                                            currentAvailable = currentAvailableIds
                                                        )
                                                        if (result.actionTaken != DragActionType.REJECTED) {
                                                            if (selectedTarget == ToolbarCustomizationTarget.VIEWER) {
                                                                settingsViewModel.updateViewerToolbarActions(result.updatedActive)
                                                            } else {
                                                                settingsViewModel.updateSelectionDockActions(result.updatedActive)
                                                            }
                                                        } else if (currentActiveIds.size <= 2 && dragDropState.hoverTargetZone == DragDropTargetZone.SHELF) {
                                                            Toast.makeText(
                                                                context,
                                                                resources.getString(R.string.toolbar_min_limit_toast),
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    },
                                                    onDragCancel = { dragDropState.reset() }
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(iconRes),
                                            contentDescription = stringResource(labelRes),
                                            tint = if (isSlotHovered && !isBeingDragged) c.accent else c.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── Available Tools Shelf Card (26dp flat OneUiCardGroup) ────────
            Column(modifier = Modifier.fillMaxWidth()) {
                OneUiSectionLabel(text = stringResource(R.string.toolbar_available_shelf))
                val shelfHovered = dragDropState.hoverTargetZone == DragDropTargetZone.SHELF
                OneUiCardGroup(
                    modifier = Modifier
                        .onGloballyPositioned { coordinates ->
                            shelfBounds = coordinates.boundsInRoot()
                        }
                        .then(
                            if (shelfHovered) {
                                Modifier.border(1.5.dp, c.negative, com.inferno.gallery.ui.oneui.OneUiShapes.Card)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.toolbar_shelf_drop_hint),
                            style = OneUi.type.listSecondary,
                            color = if (shelfHovered) c.negative else c.onSurfaceVariant
                        )

                        if (currentAvailableIds.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.toolbar_all_tools_active),
                                    style = OneUi.type.body,
                                    color = c.onSurfaceVariant
                                )
                            }
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                currentAvailableIds.forEachIndexed { index, id ->
                                    val (iconRes, labelRes) = if (selectedTarget == ToolbarCustomizationTarget.VIEWER) {
                                        val action = ViewerToolbarAction.fromId(id) ?: return@forEachIndexed
                                        action.iconRes to action.labelRes
                                    } else {
                                        val action = SelectionDockAction.fromId(id) ?: return@forEachIndexed
                                        action.iconRes to action.labelRes
                                    }

                                    val isBeingDragged = dragDropState.isDragging &&
                                        dragDropState.dragSourceZone == DragDropTargetZone.SHELF &&
                                        dragDropState.draggedId == id

                                    var itemPositionInRoot by remember { mutableStateOf(Offset.Zero) }

                                    Row(
                                        modifier = Modifier
                                            .onGloballyPositioned { coords ->
                                                itemPositionInRoot = coords.positionInRoot()
                                            }
                                            .graphicsLayer {
                                                alpha = if (isBeingDragged) 0.25f else 1f
                                            }
                                            .clip(CircleShape)
                                            .background(c.surfaceContainer)
                                            .pointerInput(id, index, selectedTarget) {
                                                detectDragGestures(
                                                    onDragStart = { localOffset ->
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        dragDropState.startDrag(
                                                            id = id,
                                                            sourceZone = DragDropTargetZone.SHELF,
                                                            sourceIndex = index,
                                                            initialGlobalOffset = itemPositionInRoot + localOffset
                                                        )
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        val sortedCenters = slotCenters.entries.sortedBy { it.key }.map { it.value }
                                                        dragDropState.updateDrag(
                                                            dragDelta = dragAmount,
                                                            toolbarBounds = toolbarBounds,
                                                            shelfBounds = shelfBounds,
                                                            slotCenters = sortedCenters
                                                        )
                                                    },
                                                    onDragEnd = {
                                                        val result = dragDropState.endDrag(
                                                            currentActive = currentActiveIds,
                                                            currentAvailable = currentAvailableIds
                                                        )
                                                        if (result.actionTaken != DragActionType.REJECTED) {
                                                            if (selectedTarget == ToolbarCustomizationTarget.VIEWER) {
                                                                settingsViewModel.updateViewerToolbarActions(result.updatedActive)
                                                            } else {
                                                                settingsViewModel.updateSelectionDockActions(result.updatedActive)
                                                            }
                                                        }
                                                    },
                                                    onDragCancel = { dragDropState.reset() }
                                                )
                                            }
                                            .padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(iconRes),
                                            contentDescription = null,
                                            tint = c.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = stringResource(labelRes),
                                            style = OneUi.type.chip,
                                            color = c.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── Reset to Defaults Capsule Button ─────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                OneUiCapsuleButton(
                    text = stringResource(R.string.toolbar_reset_button),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (selectedTarget == ToolbarCustomizationTarget.VIEWER) {
                            settingsViewModel.resetViewerToolbarActions()
                        } else {
                            settingsViewModel.resetSelectionDockActions()
                        }
                        Toast.makeText(
                            context,
                            resources.getString(R.string.toolbar_reset_toast),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }

            if (showTopBar) {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        if (showTopBar) {
            OneUiTopEdgeVeil(hazeState, Modifier.align(Alignment.TopCenter))
            OneUiBottomEdgeVeil(hazeState, Modifier.align(Alignment.BottomCenter), height = 48.dp)
        }

        // ── Floating Dragged Action Overlay ──────────────────────────────────
        if (dragDropState.isDragging && dragDropState.draggedId != null) {
            val draggedId = dragDropState.draggedId!!
            val (iconRes, labelRes) = if (selectedTarget == ToolbarCustomizationTarget.VIEWER) {
                val action = ViewerToolbarAction.fromId(draggedId)
                (action?.iconRes ?: R.drawable.ic_ms_tune) to (action?.labelRes ?: R.string.customize_toolbars_title)
            } else {
                val action = SelectionDockAction.fromId(draggedId)
                (action?.iconRes ?: R.drawable.ic_ms_tune) to (action?.labelRes ?: R.string.customize_toolbars_title)
            }

            val pointer = dragDropState.currentPointer
            val density = LocalDensity.current
            val iconRadiusPx = with(density) { 28.dp.toPx() }

            Surface(
                shape = CircleShape,
                color = c.accent,
                contentColor = OneUiGray.G01,
                shadowElevation = OneUiDimens.ElevationLg,
                modifier = Modifier
                    .zIndex(999f)
                    .graphicsLayer {
                        translationX = pointer.x - rootBoxTopLeft.x - iconRadiusPx
                        translationY = pointer.y - rootBoxTopLeft.y - iconRadiusPx
                        scaleX = 1.12f
                        scaleY = 1.12f
                    }
                    .size(56.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(iconRes),
                        contentDescription = stringResource(labelRes),
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}
