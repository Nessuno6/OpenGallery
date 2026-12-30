@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.inferno.gallery.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inferno.gallery.R
import com.inferno.gallery.data.AlbumLayoutMode
import com.inferno.gallery.ui.components.AlbumShapePickerSheet
import com.inferno.gallery.ui.components.DisplayAndSortBottomSheet
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAction
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiGoToTop
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiTopActionPill
import com.inferno.gallery.ui.oneui.OneUiTopEdgeVeil
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.oneUiGlass
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.theme.AlbumShapes
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

/**
 * One UI 9 dedicated "Pinned albums" sub-page.
 * - Clean 64dp header (< chevron + 20sp Bold title + sort) docking into glass pills on scroll.
 * - Adaptive 3 / 5 / 6 columns with portrait 5:6 26dp album cards and One UI empty state.
 */
@Composable
fun PinnedAlbumsScreen(
    galleryViewModel: GalleryViewModel,
    onBackClick: () -> Unit,
    onAlbumClick: (String) -> Unit,
    onChangeCover: (String) -> Unit,
    onDeleteCover: (String) -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null
) {
    val userPinnedAlbums by galleryViewModel.userPinnedAlbums.collectAsState()
    val albumSortOrder by galleryViewModel.albumSortOrder.collectAsState()
    val albumLayoutMode by galleryViewModel.albumLayoutMode.collectAsState()
    val albumsGridCellsCount by galleryViewModel.albumsGridCellsCount.collectAsState()
    val showAlbumSize by galleryViewModel.showAlbumSize.collectAsState()
    val customCovers by galleryViewModel.albumCustomCovers.collectAsState()
    val customShapes by galleryViewModel.albumCustomShapes.collectAsState()
    var shapePickerBucket by remember { mutableStateOf<AlbumBucket?>(null) }
    var albumToDelete by remember { mutableStateOf<AlbumBucket?>(null) }
    var showDisplaySortSheet by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val haptic = LocalHapticFeedback.current
    val c = OneUi.colors
    val hazeState = remember { HazeState() }
    val scope = rememberCoroutineScope()

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
    ) {
        val isMedium = maxWidth >= 600.dp
        val isExpanded = maxWidth >= 840.dp
        val sideMargin = if (isMedium) 16.dp else OneUiDimens.PageMargin
        val effectiveColumns = remember(albumsGridCellsCount, isMedium, isExpanded) {
            when {
                isExpanded -> (albumsGridCellsCount + 3).coerceIn(5, 6)
                isMedium -> (albumsGridCellsCount + 2).coerceIn(4, 5)
                else -> albumsGridCellsCount.coerceIn(2, 4)
            }
        }

        if (userPinnedAlbums.isEmpty()) {
            // One UI 9 empty state (references/07 §17)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusTop + OneUiDimens.ToolbarHeight, bottom = navBottom)
                    .padding(horizontal = 32.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(c.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_pin), // ONEUI-FALLBACK: push_pin
                            contentDescription = null,
                            tint = c.accent,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.pinned_albums_empty_title),
                        style = OneUi.type.subpageTitle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                        color = c.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.pinned_albums_empty_sub),
                        style = OneUi.type.body,
                        color = c.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    OneUiCapsuleButton(
                        text = stringResource(R.string.action_done),
                        onClick = onBackClick
                    )
                }
            }

            // Simple 64dp sub-page top bar
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(OneUiDimens.ToolbarHeight)
                    .padding(horizontal = 12.dp),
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
                        contentDescription = stringResource(R.string.action_close),
                        tint = c.onSurface,
                        modifier = Modifier.size(OneUiDimens.IconSize)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.pinned_albums),
                    style = OneUi.type.subpageTitle,
                    color = c.onSurface
                )
            }
        } else {
            val lazyGridState = rememberLazyGridState()
            val isScrolled by remember {
                derivedStateOf {
                    lazyGridState.firstVisibleItemIndex > 0 || lazyGridState.firstVisibleItemScrollOffset > 36
                }
            }
            val showGoTop by remember {
                derivedStateOf { lazyGridState.firstVisibleItemIndex > 9 }
            }

            LazyVerticalGrid(
                columns = if (albumLayoutMode == AlbumLayoutMode.LIST) GridCells.Fixed(1) else GridCells.Fixed(effectiveColumns),
                state = lazyGridState,
                contentPadding = PaddingValues(
                    start = sideMargin,
                    end = sideMargin,
                    top = statusTop + OneUiDimens.ToolbarHeight + 4.dp,
                    bottom = navBottom + 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(if (albumLayoutMode == AlbumLayoutMode.LIST) 8.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState)
            ) {
                items(
                    items = userPinnedAlbums,
                    key = { "pinned_${it.routeKey}_${it.directoryPath}" }
                ) { bucket ->
                    val displayBucketName = when (bucket.bucketName) {
                        "Screenrecordings", "Screenrecords", "ScreenRecord" -> stringResource(R.string.album_screen_recordings)
                        else -> bucket.bucketName
                    }
                    var showCardMenu by remember { mutableStateOf(false) }
                    val albumShape = remember(customShapes, bucket.bucketName) {
                        AlbumShapes.getShape(customShapes[bucket.bucketName])
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (albumLayoutMode == AlbumLayoutMode.LIST) {
                            AlbumListRow(
                                bucket = bucket.copy(bucketName = displayBucketName),
                                showAlbumSize = showAlbumSize,
                                customShape = albumShape,
                                isPinned = true,
                                onClick = { onAlbumClick(bucket.bucketName) },
                                onLongPress = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showCardMenu = true
                                }
                            )
                        } else {
                            AlbumCard(
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                bucket = bucket.copy(bucketName = displayBucketName),
                                sharedKey = "album_container_${bucket.bucketName}",
                                showAlbumSize = showAlbumSize && albumsGridCellsCount < 4,
                                customShape = albumShape,
                                isCompact = albumsGridCellsCount >= 3,
                                isPinned = true,
                                onClick = { onAlbumClick(bucket.bucketName) },
                                onLongPress = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showCardMenu = true
                                }
                            )
                        }

                        if (showCardMenu) {
                            AlbumDropdownMenu(
                                expanded = true,
                                onDismissRequest = { showCardMenu = false },
                                bucketName = bucket.bucketName,
                                isUserPinned = true,
                                hasCustomCover = customCovers.containsKey(bucket.bucketName),
                                hasCustomShape = customShapes.containsKey(bucket.bucketName),
                                onTogglePin = {
                                    galleryViewModel.togglePinAlbum(bucket.bucketName) { success ->
                                        if (!success) {
                                            Toast.makeText(context, resources.getString(R.string.toast_unable_unpin_album), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onChangeCover = { onChangeCover(bucket.bucketName) },
                                onDeleteCover = { onDeleteCover(bucket.bucketName) },
                                onChangeShape = { shapePickerBucket = bucket },
                                onResetShape = { galleryViewModel.removeAlbumCustomShape(bucket.bucketName) },
                                onDelete = { albumToDelete = bucket }
                            )
                        }
                    }
                }
            }

            OneUiTopEdgeVeil(hazeState, Modifier.align(Alignment.TopCenter))

            if (!isScrolled) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(OneUiDimens.ToolbarHeight)
                        .padding(horizontal = 12.dp),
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
                            contentDescription = stringResource(R.string.action_close),
                            tint = c.onSurface,
                            modifier = Modifier.size(OneUiDimens.IconSize)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.pinned_albums),
                        style = OneUi.type.subpageTitle,
                        color = c.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(c.surfaceContainer)
                            .padding(horizontal = 9.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = userPinnedAlbums.size.toString(),
                            style = OneUi.type.caption,
                            color = c.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(OneUiDimens.ActionSlot)
                            .recoilClickable(RecoilKind.Button, CircleShape) { showDisplaySortSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Sort),
                            contentDescription = stringResource(R.string.menu_sort_order),
                            tint = c.onSurface,
                            modifier = Modifier.size(OneUiDimens.IconSize)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(top = OneUiDimens.TopPillTopOffset, start = OneUiDimens.TopPillEndMargin)
                        .size(OneUiDimens.TopPillHeight)
                        .oneUiGlass(hazeState, CircleShape)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onBackClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Back),
                        contentDescription = stringResource(R.string.action_close),
                        tint = c.onSurface,
                        modifier = Modifier.size(OneUiDimens.IconSize)
                    )
                }

                OneUiTopActionPill(
                    actions = listOf(
                        OneUiAction(
                            icon = OneUiIcons.painter(OneUiIcons.Sort),
                            label = stringResource(R.string.menu_sort_order),
                            onClick = { showDisplaySortSheet = true }
                        )
                    ),
                    hazeState = hazeState,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = OneUiDimens.TopPillTopOffset, end = OneUiDimens.TopPillEndMargin)
                )
            }

            OneUiGoToTop(
                visible = showGoTop,
                icon = OneUiIcons.painter(OneUiIcons.GoToTop),
                hazeState = hazeState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            ) {
                scope.launch { lazyGridState.animateScrollToItem(0) }
            }

            com.inferno.gallery.ui.components.ExpressiveScrollBar(
                gridState = lazyGridState,
                totalItemsCount = userPinnedAlbums.size,
                labelProvider = { index -> userPinnedAlbums.getOrNull(index)?.bucketName },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = statusTop + OneUiDimens.ToolbarHeight, bottom = navBottom)
            )
        }

        val pickerBucket = shapePickerBucket
        if (pickerBucket != null) {
            AlbumShapePickerSheet(
                bucket = pickerBucket,
                currentShapeId = customShapes[pickerBucket.bucketName],
                onShapeSelected = { shapeId ->
                    galleryViewModel.setAlbumCustomShape(pickerBucket.bucketName, shapeId)
                    shapePickerBucket = null
                },
                onResetShape = {
                    galleryViewModel.removeAlbumCustomShape(pickerBucket.bucketName)
                    shapePickerBucket = null
                },
                onDismissRequest = { shapePickerBucket = null }
            )
        }

        albumToDelete?.let { targetAlbum ->
            DeleteAlbumConfirmationDialog(
                bucket = targetAlbum,
                onDismissRequest = { albumToDelete = null },
                onConfirm = {
                    galleryViewModel.deleteAlbum(targetAlbum.bucketName)
                    albumToDelete = null
                }
            )
        }

        if (showDisplaySortSheet) {
            DisplayAndSortBottomSheet(
                isAlbumsScreen = true,
                albumLayoutMode = albumLayoutMode,
                onAlbumLayoutModeChange = { galleryViewModel.setAlbumLayoutMode(it) },
                albumSortOrder = albumSortOrder,
                onAlbumSortOrderChange = { galleryViewModel.setAlbumSortOrder(it) },
                onDismissRequest = { showDisplaySortSheet = false }
            )
        }
    }
}
