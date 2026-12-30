@file:OptIn(ExperimentalMaterial3Api::class)

package com.inferno.gallery.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.inferno.gallery.R
import com.inferno.gallery.data.AlbumLayoutMode
import com.inferno.gallery.ui.SortOrder
import com.inferno.gallery.ui.TimelineGroupBy
import com.inferno.gallery.ui.ViewMode
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiSectionLabel
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

/**
 * One UI 9 bottom sheet for View Mode, Grouping, and Sort Order.
 *
 * - 28dp top corners, 32×4dp capsule drag handle, flat surface (tonalElevation = 0.dp).
 * - Grouped 26dp One UI cards, capsule controls, radio rows, and recoil feedback.
 * - Caps height to <= 60% of window height when window height < 480dp (landscape/split-screen).
 */
@Composable
fun DisplayAndSortBottomSheet(
    isAlbumsScreen: Boolean,
    viewMode: ViewMode = ViewMode.Grouped,
    onViewModeChange: (ViewMode) -> Unit = {},
    groupBy: TimelineGroupBy = TimelineGroupBy.Day,
    onGroupByChange: (TimelineGroupBy) -> Unit = {},
    albumLayoutMode: AlbumLayoutMode = AlbumLayoutMode.GRID,
    onAlbumLayoutModeChange: (AlbumLayoutMode) -> Unit = {},
    sortOrder: SortOrder = SortOrder.NewToOld,
    onSortOrderChange: (SortOrder) -> Unit = {},
    albumSortOrder: SortOrder = SortOrder.NameAsc,
    onAlbumSortOrderChange: (SortOrder) -> Unit = {},
    onDismissRequest: () -> Unit
) {
    val c = OneUi.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val shortWindow = screenHeightDp < 480
    val maxSheetHeight = if (shortWindow) (screenHeightDp * 0.60f).dp else (screenHeightDp * 0.85f).dp

    val currentSort = if (isAlbumsScreen) albumSortOrder else sortOrder
    var activeSort by remember(currentSort) { mutableStateOf(currentSort) }
    val onSelectSort: (SortOrder) -> Unit = { order ->
        activeSort = order
        if (isAlbumsScreen) onAlbumSortOrderChange(order) else onSortOrderChange(order)
    }

    var activeViewMode by remember(viewMode) { mutableStateOf(viewMode) }
    val onSelectViewMode: (ViewMode) -> Unit = { mode ->
        activeViewMode = mode
        onViewModeChange(mode)
    }

    var activeGroupBy by remember(groupBy) { mutableStateOf(groupBy) }
    val onSelectGroupBy: (TimelineGroupBy) -> Unit = { selected ->
        activeGroupBy = selected
        onGroupByChange(selected)
    }

    var activeAlbumLayout by remember(albumLayoutMode) { mutableStateOf(albumLayoutMode) }
    val onSelectAlbumLayout: (AlbumLayoutMode) -> Unit = { layout ->
        activeAlbumLayout = layout
        onAlbumLayoutModeChange(layout)
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = c.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.42f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 32.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(c.onSurfaceVariant.copy(alpha = 0.35f))
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .heightIn(max = maxSheetHeight)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = OneUiDimens.PageMargin)
                .padding(bottom = 16.dp)
        ) {
            // Sheet Title Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.menu_view_mode) + " & " + stringResource(R.string.menu_sort_order),
                    style = OneUi.type.subpageTitle,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainer)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onDismissRequest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Close),
                        contentDescription = stringResource(R.string.action_close),
                        tint = c.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // ── View Mode Card ──
            OneUiSectionLabel(text = stringResource(R.string.menu_view_mode))
            OneUiCardGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isAlbumsScreen) {
                        OneUiSegmentOption(
                            title = stringResource(R.string.layout_grid_view),
                            subtitle = null,
                            icon = ImageVector.vectorResource(R.drawable.ic_ms_grid_view), // ONEUI-FALLBACK: grid_view
                            isSelected = activeAlbumLayout == AlbumLayoutMode.GRID,
                            onClick = { onSelectAlbumLayout(AlbumLayoutMode.GRID) },
                            modifier = Modifier.weight(1f)
                        )
                        OneUiSegmentOption(
                            title = stringResource(R.string.layout_list_view),
                            subtitle = null,
                            icon = ImageVector.vectorResource(R.drawable.ic_ms_list), // ONEUI-FALLBACK: format_list_bulleted
                            isSelected = activeAlbumLayout == AlbumLayoutMode.LIST,
                            onClick = { onSelectAlbumLayout(AlbumLayoutMode.LIST) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        OneUiSegmentOption(
                            title = stringResource(R.string.view_mode_grouped),
                            subtitle = stringResource(R.string.view_mode_with_dates),
                            icon = ImageVector.vectorResource(R.drawable.ic_ms_dashboard), // ONEUI-FALLBACK: dashboard
                            isSelected = activeViewMode == ViewMode.Grouped,
                            onClick = { onSelectViewMode(ViewMode.Grouped) },
                            modifier = Modifier.weight(1f)
                        )
                        OneUiSegmentOption(
                            title = stringResource(R.string.view_mode_immersive),
                            subtitle = stringResource(R.string.view_mode_clean_grid),
                            icon = ImageVector.vectorResource(R.drawable.ic_ms_grid_view), // ONEUI-FALLBACK: grid_view
                            isSelected = activeViewMode == ViewMode.Immersive,
                            onClick = { onSelectViewMode(ViewMode.Immersive) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            val isDateSortActive = activeSort == SortOrder.NewToOld ||
                activeSort == SortOrder.OldToNew ||
                activeSort == SortOrder.DateModifiedNewToOld ||
                activeSort == SortOrder.DateModifiedOldToNew

            AnimatedVisibility(
                visible = !isAlbumsScreen && activeViewMode == ViewMode.Grouped,
                enter = expandVertically(tween(OneUiDuration.Dialog, easing = OneUiEasing.Default)) +
                    fadeIn(tween(OneUiDuration.Short)),
                exit = shrinkVertically(tween(OneUiDuration.Default, easing = OneUiEasing.Exit)) +
                    fadeOut(tween(OneUiDuration.Short))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (isDateSortActive) 1f else 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.group_by_header),
                            style = OneUi.type.sectionLabel,
                            color = c.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(
                                when {
                                    !isDateSortActive -> R.string.group_by_date_only
                                    activeGroupBy == TimelineGroupBy.Day -> R.string.group_by_daily
                                    activeGroupBy == TimelineGroupBy.Month -> R.string.group_by_monthly
                                    else -> R.string.group_by_yearly
                                }
                            ),
                            style = OneUi.type.caption,
                            color = c.onSurfaceVariant
                        )
                    }

                    OneUiCardGroup {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OneUiCapsuleOption(
                                label = stringResource(R.string.group_by_day),
                                isSelected = activeGroupBy == TimelineGroupBy.Day,
                                onClick = { if (isDateSortActive) onSelectGroupBy(TimelineGroupBy.Day) },
                                modifier = Modifier.weight(1f)
                            )
                            OneUiCapsuleOption(
                                label = stringResource(R.string.group_by_month),
                                isSelected = activeGroupBy == TimelineGroupBy.Month,
                                onClick = { if (isDateSortActive) onSelectGroupBy(TimelineGroupBy.Month) },
                                modifier = Modifier.weight(1f)
                            )
                            OneUiCapsuleOption(
                                label = stringResource(R.string.group_by_year),
                                isSelected = activeGroupBy == TimelineGroupBy.Year,
                                onClick = { if (isDateSortActive) onSelectGroupBy(TimelineGroupBy.Year) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // ── Sort Order Card ──
            val directionToggle: Pair<Int, SortOrder> = when (activeSort) {
                SortOrder.NewToOld -> R.string.sort_dir_newest to SortOrder.OldToNew
                SortOrder.OldToNew -> R.string.sort_dir_oldest to SortOrder.NewToOld
                SortOrder.DateModifiedNewToOld -> R.string.sort_dir_newest to SortOrder.DateModifiedOldToNew
                SortOrder.DateModifiedOldToNew -> R.string.sort_dir_oldest to SortOrder.DateModifiedNewToOld
                SortOrder.BigToSmall -> R.string.sort_dir_largest to SortOrder.SmallToBig
                SortOrder.SmallToBig -> R.string.sort_dir_smallest to SortOrder.BigToSmall
                SortOrder.NameAsc -> R.string.sort_opt_a_to_z to SortOrder.NameDesc
                SortOrder.NameDesc -> R.string.sort_opt_z_to_a to SortOrder.NameAsc
                SortOrder.CountDesc -> R.string.sort_dir_most to SortOrder.CountAsc
                SortOrder.CountAsc -> R.string.sort_dir_fewest to SortOrder.CountDesc
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, top = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.sort_by_header),
                    style = OneUi.type.sectionLabel,
                    color = c.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.accent.copy(alpha = 0.14f))
                        .recoilClickable(RecoilKind.Button, CircleShape) {
                            onSelectSort(directionToggle.second)
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Sort),
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(directionToggle.first),
                        style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = c.accent
                    )
                }
            }

            val isDateCategory = activeSort == SortOrder.NewToOld ||
                activeSort == SortOrder.OldToNew ||
                activeSort == SortOrder.DateModifiedNewToOld ||
                activeSort == SortOrder.DateModifiedOldToNew
            val isSizeCategory = activeSort == SortOrder.BigToSmall || activeSort == SortOrder.SmallToBig
            val isNameCategory = activeSort == SortOrder.NameAsc || activeSort == SortOrder.NameDesc
            val isCountCategory = activeSort == SortOrder.CountDesc || activeSort == SortOrder.CountAsc

            val sortEntries = if (isAlbumsScreen) {
                listOf(
                    Triple(stringResource(R.string.sort_cat_name), isNameCategory, SortOrder.NameAsc),
                    Triple(stringResource(R.string.sort_cat_date), isDateCategory, SortOrder.NewToOld),
                    Triple(stringResource(R.string.sort_cat_count), isCountCategory, SortOrder.CountDesc),
                    Triple(stringResource(R.string.sort_cat_size), isSizeCategory, SortOrder.BigToSmall)
                )
            } else {
                listOf(
                    Triple(stringResource(R.string.sort_cat_date), isDateCategory, SortOrder.NewToOld),
                    Triple(stringResource(R.string.sort_cat_size), isSizeCategory, SortOrder.BigToSmall),
                    Triple(stringResource(R.string.sort_cat_name), isNameCategory, SortOrder.NameAsc)
                )
            }

            OneUiCardGroup {
                sortEntries.forEachIndexed { idx, (label, selected, targetOrder) ->
                    OneUiSheetRadioRow(
                        label = label,
                        selected = selected,
                        showDivider = idx < sortEntries.lastIndex,
                        onClick = {
                            if (!selected) {
                                onSelectSort(targetOrder)
                            } else {
                                onSelectSort(directionToggle.second)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OneUiSegmentOption(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = OneUi.colors
    val bg by animateColorAsState(
        targetValue = if (isSelected) c.accent.copy(alpha = 0.14f) else Color.Transparent,
        animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Default),
        label = "oneUiSegmentBg"
    )
    val contentTint by animateColorAsState(
        targetValue = if (isSelected) c.accent else c.onSurfaceVariant,
        animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Default),
        label = "oneUiSegmentContent"
    )

    Column(
        modifier = modifier
            .heightIn(min = if (subtitle != null) 56.dp else 44.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .recoilClickable(RecoilKind.Button, RoundedCornerShape(20.dp), onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                style = OneUi.type.chip.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isSelected) c.onSurface else c.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = OneUi.type.caption,
                color = if (isSelected) c.accent else c.onSurfaceTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OneUiCapsuleOption(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = OneUi.colors
    val bg by animateColorAsState(
        targetValue = if (isSelected) c.selectedCapsule else Color.Transparent,
        animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Default),
        label = "oneUiCapsuleOptBg"
    )

    Box(
        modifier = modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(bg)
            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = OneUi.type.chip.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (isSelected) c.onSurface else c.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun OneUiSheetRadioRow(
    label: String,
    selected: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null
) {
    val c = OneUi.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .recoilClickable(RecoilKind.List, RectangleShape, onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) c.accent else c.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
            }
            Text(
                text = label,
                style = OneUi.type.listPrimary.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (selected) c.accent else c.onSurface,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            // One UI Radio indicator: accent ring + center dot (references/07 §10)
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .border(
                        width = 2.dp,
                        color = if (selected) c.accent else c.onSurfaceVariant.copy(alpha = 0.55f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(c.accent)
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = if (leadingIcon != null) 58.dp else 20.dp, end = 20.dp),
                thickness = 0.5.dp,
                color = c.divider
            )
        }
    }
}
