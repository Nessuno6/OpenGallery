@file:OptIn(
    ExperimentalSharedTransitionApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.inferno.gallery.ui

import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import coil3.size.Size
import com.inferno.gallery.R
import com.inferno.gallery.data.AlbumLayoutMode
import com.inferno.gallery.data.BucketNames
import com.inferno.gallery.ui.components.AlbumShapePickerSheet
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiDialog
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiMenuItem
import com.inferno.gallery.ui.oneui.OneUiPopupMenu
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiTextButton
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.oneui.rememberRecoilScale
import com.inferno.gallery.ui.theme.AlbumShapes
import com.inferno.gallery.ui.theme.MotionTokens
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

/**
 * Samsung One UI 9 Albums Screen (measured against Galaxy S25 Ultra & Galaxy Tab):
 * - 3 columns on compact phone (10dp margin, 10dp gutter), 5-6 columns on tablet (>=600dp / >=840dp).
 * - Portrait 5:6 flat 26dp rounded album cards with bottom dark gradient scrim & centered title/count.
 * - Samsung Gallery smart stacked-thumb neutral cards for Recent & Favourites.
 * - Essential albums & My albums section headers with accent-blue "View all" text buttons.
 * - Drives viewModel.setTopBarCollapsed(isScrolled) so MainAppLayout docks top actions into glass pill.
 */
@Composable
fun AlbumsScreen(
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: androidx.compose.animation.AnimatedVisibilityScope? = null,
    viewModel: GalleryViewModel = viewModel(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onAlbumClick: (String) -> Unit = {},
    onPersonClick: (String) -> Unit = {},
    onNavigateToVault: () -> Unit = {},
    onNavigateToDuplicateCleaner: () -> Unit = {},
    onNavigateToPhotoMap: () -> Unit = {},
    onNavigateToPlacesList: () -> Unit = {},
    onNavigateToPeople: () -> Unit = {},
    onNavigateToAllAlbums: () -> Unit = {},
    onNavigateToPinnedAlbums: () -> Unit = {},
    onCreateCollage: (List<String>) -> Unit = {},
    onCreateStitch: (List<String>) -> Unit = {},
    onOpenEditor: (String) -> Unit = {},
    onChangeCover: (String) -> Unit = {},
    onDeleteCover: (String) -> Unit = {}
) {
    val albums by viewModel.allAlbums.collectAsState()
    val userPinnedAlbums by viewModel.userPinnedAlbums.collectAsState()
    val userPinnedNames by viewModel.userPinnedFolderNames.collectAsState()
    val favoriteMedia by viewModel.favoriteMedia.collectAsState()
    val albumSortOrder by viewModel.albumSortOrder.collectAsState()
    val albumLayoutMode by viewModel.albumLayoutMode.collectAsState()
    val showAlbumSize by viewModel.showAlbumSize.collectAsState()
    val customCovers by viewModel.albumCustomCovers.collectAsState()
    val customShapes by viewModel.albumCustomShapes.collectAsState()
    var shapePickerBucket by remember { mutableStateOf<AlbumBucket?>(null) }
    var albumToRename by remember { mutableStateOf<String?>(null) }
    var albumToDelete by remember { mutableStateOf<AlbumBucket?>(null) }
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val haptic = LocalHapticFeedback.current
    val showEmptyAlbums by viewModel.showEmptyAlbums.collectAsState()
    val baseAlbumsGridCellsCount by viewModel.albumsGridCellsCount.collectAsState()
    val pinnedAlbumsStyle by viewModel.pinnedAlbumsStyle.collectAsState()
    val livePinchScaleAnim = remember { Animatable(1f) }
    val pinchScaleScope = rememberCoroutineScope()
    val c = OneUi.colors

    // Smart system covers: Recent (All) & Favourites (Favorites) — always present like Samsung Gallery tab_albums.png
    val totalAlbumsItemCount = remember(albums) {
        albums.filter {
            it.bucketName != "Trash" && it.bucketName != "Favorites" && it.bucketName != "All"
        }.sumOf { it.itemCount }
    }
    val recentBucket = remember(albums, totalAlbumsItemCount) {
        albums.firstOrNull { it.bucketName == "All" }
            ?: run {
                val covers = albums.filter {
                    it.bucketName != "Trash" && it.bucketName != "Favorites" && it.coverUri != Uri.EMPTY
                }.take(3).map { it.coverUri }
                if (totalAlbumsItemCount > 0 || covers.isNotEmpty()) {
                    AlbumBucket(
                        bucketName = "All",
                        coverUri = covers.firstOrNull() ?: Uri.EMPTY,
                        itemCount = totalAlbumsItemCount,
                        coverUris = covers
                    )
                } else null
            }
    }
    val favoritesBucket = remember(albums, favoriteMedia) {
        albums.firstOrNull { it.bucketName == "Favorites" }
            ?: AlbumBucket(
                bucketName = "Favorites",
                coverUri = favoriteMedia.firstOrNull()?.resolvedUri ?: Uri.EMPTY,
                itemCount = favoriteMedia.size,
                coverUris = favoriteMedia.take(3).map { it.resolvedUri }
            )
    }

    val unpinnedAlbums = remember(albums, userPinnedNames, showEmptyAlbums) {
        albums.filter {
            it.bucketName != "Favorites" &&
                it.bucketName != "Trash" &&
                it.bucketName != "All" &&
                it.bucketName !in userPinnedNames &&
                (it.itemCount > 0 || showEmptyAlbums)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.setTopBarCollapsed(false)
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(c.background)
    ) {
        val isMedium = maxWidth >= 600.dp
        val isExpanded = maxWidth >= 840.dp
        val albumsGridCellsCount = remember(baseAlbumsGridCellsCount, isMedium, isExpanded) {
            when {
                isExpanded -> (baseAlbumsGridCellsCount + 3).coerceIn(5, 6)
                isMedium -> (baseAlbumsGridCellsCount + 2).coerceIn(4, 5)
                else -> baseAlbumsGridCellsCount.coerceIn(2, 4)
            }
        }
        val albumColumnBoost = albumsGridCellsCount - baseAlbumsGridCellsCount
        val sideMargin = if (isMedium) 16.dp else OneUiDimens.PageMargin
        val gridGutter = 10.dp
        val minBottomClear = if (isMedium) {
            navBottom + 24.dp
        } else {
            navBottom + OneUiDimens.BottomNavHeight + OneUiDimens.BottomNavOffset + 16.dp
        }
        val effectiveBottomPadding = maxOf(contentPadding.calculateBottomPadding(), minBottomClear) + 16.dp

        key(albumLayoutMode, albumSortOrder) {
            val lazyGridState = rememberLazyGridState()

            var initialTopResetDone by rememberSaveable { mutableStateOf(false) }
            LaunchedEffect(unpinnedAlbums.isNotEmpty()) {
                if (unpinnedAlbums.isNotEmpty() && !initialTopResetDone) {
                    initialTopResetDone = true
                    if (!lazyGridState.isScrollInProgress && lazyGridState.firstVisibleItemIndex > 0) {
                        lazyGridState.scrollToItem(0, 0)
                    }
                }
            }

            LaunchedEffect(viewModel) {
                viewModel.albumsScrollToTopTrigger.collect {
                    lazyGridState.animateScrollToItem(0, 0)
                }
            }

            LaunchedEffect(lazyGridState) {
                snapshotFlow {
                    lazyGridState.firstVisibleItemIndex > 0 || lazyGridState.firstVisibleItemScrollOffset > 32
                }
                    .distinctUntilChanged()
                    .collect { isScrolled ->
                        viewModel.setTopBarCollapsed(isScrolled)
                    }
            }

            val isRefreshing by viewModel.isRefreshing.collectAsState()
            val pullToRefreshState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()

            androidx.compose.material3.pulltorefresh.PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.refreshMedia()
                },
                modifier = Modifier.fillMaxSize(),
                state = pullToRefreshState,
                indicator = {
                    androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(
                        state = pullToRefreshState,
                        isRefreshing = isRefreshing,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = contentPadding.calculateTopPadding())
                    )
                }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .albumsGridPinchZoom(
                            gridCellsCount = albumsGridCellsCount,
                            onGridCountChange = { newCols ->
                                viewModel.updateAlbumsGridCellsCount((newCols - albumColumnBoost).coerceIn(2, 4))
                            },
                            enabled = albumLayoutMode == AlbumLayoutMode.GRID,
                            haptic = haptic,
                            onPinchScaleChange = { scale ->
                                pinchScaleScope.launch {
                                    livePinchScaleAnim.snapTo(scale.coerceIn(0.75f, 1.30f))
                                }
                            },
                            onPinchEnd = {
                                pinchScaleScope.launch {
                                    livePinchScaleAnim.animateTo(
                                        targetValue = 1f,
                                        animationSpec = tween(OneUiDuration.RecoilRelease, easing = OneUiEasing.Default)
                                    )
                                }
                            }
                        )
                ) {
                    LazyVerticalGrid(
                        columns = if (albumLayoutMode == AlbumLayoutMode.LIST) GridCells.Fixed(1) else GridCells.Fixed(albumsGridCellsCount),
                        state = lazyGridState,
                        contentPadding = PaddingValues(
                            start = sideMargin,
                            end = sideMargin,
                            top = contentPadding.calculateTopPadding() + 4.dp,
                            bottom = effectiveBottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(if (albumLayoutMode == AlbumLayoutMode.LIST) 8.dp else gridGutter),
                        horizontalArrangement = Arrangement.spacedBy(gridGutter),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (albumLayoutMode == AlbumLayoutMode.GRID) {
                                    scaleX = livePinchScaleAnim.value
                                    scaleY = livePinchScaleAnim.value
                                }
                            }
                    ) {
                        // ── Essential albums header (Samsung Gallery tab_albums.png: single unified grid with Recent + Favourites + all albums) ──
                        val hasEssentialSmart = recentBucket != null || favoritesBucket != null
                        if (hasEssentialSmart || userPinnedAlbums.isNotEmpty() || unpinnedAlbums.isNotEmpty()) {
                            item(key = "section_essential_header", span = { GridItemSpan(maxLineSpan) }) {
                                AlbumsSectionHeaderRow(
                                    title = "Essential albums",
                                    actionLabel = "View all",
                                    onActionClick = onNavigateToAllAlbums
                                )
                            }
                        }

                        // Stacked-thumb smart cards for Recent & Favourites (matching phone_albums.png)
                        if (albumLayoutMode == AlbumLayoutMode.GRID && hasEssentialSmart) {
                            if (recentBucket != null) {
                                item(key = "smart_recent", contentType = "smart_album_card") {
                                    val recentThumbs = remember(recentBucket, unpinnedAlbums) {
                                        val uris = mutableListOf<Uri>()
                                        if (recentBucket.coverUris.isNotEmpty()) {
                                            uris.addAll(recentBucket.coverUris.take(3))
                                        } else {
                                            if (recentBucket.coverUri != Uri.EMPTY) uris.add(recentBucket.coverUri)
                                            unpinnedAlbums.take(2).forEach { b ->
                                                if (b.coverUri != Uri.EMPTY) uris.add(b.coverUri)
                                            }
                                        }
                                        uris.distinct().take(3)
                                    }
                                    SmartStackedAlbumCard(
                                        title = stringResource(R.string.cd_recent),
                                        count = recentBucket.itemCount,
                                        thumbs = recentThumbs,
                                        fallbackIconRes = OneUiIcons.Pictures,
                                        onClick = { onAlbumClick("All") }
                                    )
                                }
                            }
                            if (favoritesBucket != null) {
                                item(key = "smart_favorites", contentType = "smart_album_card") {
                                    val favThumbs = remember(favoritesBucket, favoriteMedia) {
                                        val fromFav = favoriteMedia.take(3).map { it.resolvedUri }
                                        when {
                                            fromFav.isNotEmpty() -> fromFav
                                            favoritesBucket.coverUris.isNotEmpty() -> favoritesBucket.coverUris.take(3)
                                            favoritesBucket.coverUri != Uri.EMPTY -> listOf(favoritesBucket.coverUri)
                                            else -> emptyList()
                                        }
                                    }
                                    SmartStackedAlbumCard(
                                        title = stringResource(R.string.album_favorites),
                                        count = favoritesBucket.itemCount,
                                        thumbs = favThumbs,
                                        fallbackIconRes = OneUiIcons.Favorite,
                                        onClick = { onAlbumClick("Favorites") }
                                    )
                                }
                            }
                        }

                        // Pinned albums shelf (when user has pinned folders)
                        if (userPinnedAlbums.isNotEmpty()) {
                            item(key = "section_pinned_shelf", span = { GridItemSpan(maxLineSpan) }) {
                                PinnedAlbumsShelf(
                                    pinnedAlbums = userPinnedAlbums,
                                    customShapes = customShapes,
                                    customCovers = customCovers,
                                    showAlbumSize = showAlbumSize,
                                    gridCellsCount = albumsGridCellsCount,
                                    style = pinnedAlbumsStyle,
                                    onAlbumClick = onAlbumClick,
                                    onSeeAllClick = onNavigateToPinnedAlbums,
                                    onTogglePin = { bucketName ->
                                        viewModel.togglePinAlbum(bucketName) { success ->
                                            if (!success) {
                                                Toast.makeText(context, resources.getString(R.string.toast_max_pinned_albums), Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    onChangeCover = { bucketName -> onChangeCover(bucketName) },
                                    onDeleteCover = { bucketName -> onDeleteCover(bucketName) },
                                    onChangeShape = { bucket -> shapePickerBucket = bucket },
                                    onResetShape = { bucketName -> viewModel.removeAlbumCustomShape(bucketName) },
                                    onRename = { bucketName -> albumToRename = bucketName },
                                    onDelete = { bucket -> albumToDelete = bucket },
                                    onHideAlbum = { bucketName ->
                                        viewModel.toggleExcludedFolder(bucketName)
                                        Toast.makeText(context, resources.getString(R.string.toast_album_hidden, bucketName), Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }

                        // ── My albums section header (only when pinned shelf splits the list) ──
                        if (unpinnedAlbums.isNotEmpty() && userPinnedAlbums.isNotEmpty()) {
                            item(key = "section_my_albums_header", span = { GridItemSpan(maxLineSpan) }) {
                                val formattedCount = remember(unpinnedAlbums.size) {
                                    NumberFormat.getInstance(Locale.getDefault()).format(unpinnedAlbums.size)
                                }
                                AlbumsSectionHeaderRow(
                                    title = stringResource(R.string.section_albums),
                                    subtitle = formattedCount,
                                    actionLabel = null,
                                    onActionClick = null,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                        }

                        if (albumLayoutMode == AlbumLayoutMode.LIST) {
                            items(
                                items = unpinnedAlbums,
                                key = { "album_${it.routeKey}_${it.directoryPath}" },
                                contentType = { "album_list_row" }
                            ) { bucket ->
                                val screenRecName = stringResource(R.string.album_screen_recordings)
                                val displayBucketName = when (bucket.bucketName) {
                                    "Screenrecordings", "Screenrecords", "ScreenRecord" -> screenRecName
                                    else -> bucket.bucketName
                                }
                                val isPinned = bucket.bucketName in userPinnedNames
                                var showCardMenu by remember { mutableStateOf(false) }
                                val albumShape = remember(customShapes, bucket.bucketName) {
                                    AlbumShapes.getShape(customShapes[bucket.bucketName])
                                }

                                Box(modifier = Modifier.fillMaxWidth()) {
                                    AlbumListRow(
                                        bucket = if (displayBucketName == bucket.bucketName) bucket else bucket.copy(bucketName = displayBucketName),
                                        showAlbumSize = showAlbumSize,
                                        customShape = albumShape,
                                        isPinned = isPinned,
                                        onClick = { onAlbumClick(bucket.routeKey) },
                                        onLongPress = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            showCardMenu = true
                                        }
                                    )

                                    if (showCardMenu) {
                                        AlbumDropdownMenu(
                                            expanded = true,
                                            onDismissRequest = { showCardMenu = false },
                                            bucketName = bucket.bucketName,
                                            isUserPinned = isPinned,
                                            hasCustomCover = customCovers.containsKey(bucket.bucketName),
                                            hasCustomShape = customShapes.containsKey(bucket.bucketName),
                                            onTogglePin = {
                                                viewModel.togglePinAlbum(bucket.bucketName) { success ->
                                                    if (!success) {
                                                        Toast.makeText(context, resources.getString(R.string.toast_max_pinned_albums), Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                            onChangeCover = { onChangeCover(bucket.bucketName) },
                                            onDeleteCover = { onDeleteCover(bucket.bucketName) },
                                            onChangeShape = { shapePickerBucket = bucket },
                                            onResetShape = { viewModel.removeAlbumCustomShape(bucket.bucketName) },
                                            onRename = { albumToRename = bucket.bucketName },
                                            onDelete = { albumToDelete = bucket },
                                            onHideAlbum = {
                                                viewModel.toggleExcludedFolder(bucket.bucketName)
                                                Toast.makeText(context, resources.getString(R.string.toast_album_hidden, bucket.bucketName), Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            items(
                                items = unpinnedAlbums,
                                key = { "album_${it.routeKey}_${it.directoryPath}" },
                                contentType = { "album_grid_card" }
                            ) { bucket ->
                                val screenRecName = stringResource(R.string.album_screen_recordings)
                                val displayBucketName = when (bucket.bucketName) {
                                    "Screenrecordings", "Screenrecords", "ScreenRecord" -> screenRecName
                                    else -> bucket.bucketName
                                }
                                val isPinned = bucket.bucketName in userPinnedNames
                                var showCardMenu by remember { mutableStateOf(false) }
                                val albumShape = remember(customShapes, bucket.bucketName) {
                                    AlbumShapes.getShape(customShapes[bucket.bucketName])
                                }

                                Box(modifier = Modifier.fillMaxWidth()) {
                                    AlbumCard(
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        bucket = if (displayBucketName == bucket.bucketName) bucket else bucket.copy(bucketName = displayBucketName),
                                        sharedKey = "album_container_${bucket.bucketName}",
                                        showAlbumSize = showAlbumSize && albumsGridCellsCount < 4,
                                        customShape = albumShape,
                                        isCompact = albumsGridCellsCount >= 3,
                                        isPinned = isPinned,
                                        onClick = { onAlbumClick(bucket.routeKey) },
                                        onLongPress = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            showCardMenu = true
                                        }
                                    )

                                    if (showCardMenu) {
                                        AlbumDropdownMenu(
                                            expanded = true,
                                            onDismissRequest = { showCardMenu = false },
                                            bucketName = bucket.bucketName,
                                            isUserPinned = isPinned,
                                            hasCustomCover = customCovers.containsKey(bucket.bucketName),
                                            hasCustomShape = customShapes.containsKey(bucket.bucketName),
                                            onTogglePin = {
                                                viewModel.togglePinAlbum(bucket.bucketName) { success ->
                                                    if (!success) {
                                                        Toast.makeText(context, resources.getString(R.string.toast_max_pinned_albums), Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                            onChangeCover = { onChangeCover(bucket.bucketName) },
                                            onDeleteCover = { onDeleteCover(bucket.bucketName) },
                                            onChangeShape = { shapePickerBucket = bucket },
                                            onResetShape = { viewModel.removeAlbumCustomShape(bucket.bucketName) },
                                            onRename = { albumToRename = bucket.bucketName },
                                            onDelete = { albumToDelete = bucket },
                                            onHideAlbum = {
                                                viewModel.toggleExcludedFolder(bucket.bucketName)
                                                Toast.makeText(context, resources.getString(R.string.toast_album_hidden, bucket.bucketName), Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val pickerBucket = shapePickerBucket
    if (pickerBucket != null) {
        AlbumShapePickerSheet(
            bucket = pickerBucket,
            currentShapeId = customShapes[pickerBucket.bucketName],
            onShapeSelected = { shapeId ->
                viewModel.setAlbumCustomShape(pickerBucket.bucketName, shapeId)
            },
            onResetShape = {
                viewModel.removeAlbumCustomShape(pickerBucket.bucketName)
            },
            onDismissRequest = {
                shapePickerBucket = null
            }
        )
    }

    albumToRename?.let { targetAlbum ->
        com.inferno.gallery.ui.components.RenameAlbumDialog(
            currentName = targetAlbum,
            onDismissRequest = { albumToRename = null },
            onConfirm = { newName ->
                viewModel.renameAlbum(targetAlbum, newName)
            }
        )
    }

    albumToDelete?.let { targetAlbum ->
        DeleteAlbumConfirmationDialog(
            bucket = targetAlbum,
            onDismissRequest = { albumToDelete = null },
            onConfirm = {
                viewModel.deleteAlbum(targetAlbum.bucketName)
                albumToDelete = null
            }
        )
    }
}

// ── One UI Albums Section Header Row ─────────────────────────────────────────

@Composable
private fun AlbumsSectionHeaderRow(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = OneUi.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = OneUi.type.sectionHeader,
                color = c.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = OneUi.type.listSecondary,
                    color = c.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            OneUiTextButton(
                text = actionLabel,
                onClick = onActionClick
            )
        }
    }
}

// ── Samsung Gallery Smart Stacked-Thumb Card (Recent & Favourites) ───────────

@Composable
private fun SmartStackedAlbumCard(
    title: String,
    count: Int,
    thumbs: List<Uri>,
    @DrawableRes fallbackIconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val c = OneUi.colors
    val cardBg = if (c.isDark) OneUiGray.G90 else OneUiGray.G15
    val backLayerBg = if (c.isDark) OneUiGray.G80 else OneUiGray.G20
    val midLayerBg = if (c.isDark) OneUiGray.G70 else OneUiGray.G30
    val formattedCount = remember(count) {
        NumberFormat.getInstance(Locale.getDefault()).format(count)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(5f / 6f)
            .clip(OneUiShapes.Card)
            .background(cardBg)
            .recoilClickable(RecoilKind.Card, OneUiShapes.Card, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        // Staggered 3-layer stacked thumbnail cluster in upper center
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp)
                .fillMaxWidth(0.76f)
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            // Backmost card
            Box(
                modifier = Modifier
                    .fillMaxSize(0.78f)
                    .offset(x = 8.dp, y = (-6).dp)
                    .clip(OneUiShapes.Thumb)
                    .background(backLayerBg)
            )
            // Middle card
            Box(
                modifier = Modifier
                    .fillMaxSize(0.84f)
                    .offset(x = 4.dp, y = (-2).dp)
                    .clip(OneUiShapes.Thumb)
                    .background(midLayerBg)
            ) {
                thumbs.getOrNull(1)?.let { secondUri ->
                    AsyncImage(
                        model = remember(secondUri) {
                            ImageRequest.Builder(context)
                                .data(secondUri)
                                .size(220, 220)
                                .precision(Precision.INEXACT)
                                .crossfade(false)
                                .build()
                        },
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            // Front primary thumbnail
            Box(
                modifier = Modifier
                    .fillMaxSize(0.86f)
                    .offset(x = (-3).dp, y = 4.dp)
                    .clip(OneUiShapes.Thumb)
                    .background(c.surface),
                contentAlignment = Alignment.Center
            ) {
                val primaryUri = thumbs.firstOrNull()
                if (primaryUri != null && primaryUri != Uri.EMPTY) {
                    AsyncImage(
                        model = remember(primaryUri) {
                            ImageRequest.Builder(context)
                                .data(primaryUri)
                                .size(280, 280)
                                .precision(Precision.INEXACT)
                                .crossfade(false)
                                .build()
                        },
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        painter = painterResource(fallbackIconRes), // ONEUI-FALLBACK: smart_album_icon
                        contentDescription = title,
                        tint = c.accent,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        // Bottom centered title + count
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = OneUi.type.body.copy(fontWeight = FontWeight.SemiBold),
                color = c.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = formattedCount,
                style = OneUi.type.caption,
                color = c.onSurfaceVariant,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ── Utility Hub Data Item (kept backward-compatible for callers) ─────────────

data class UtilityItem(
    val title: String,
    @DrawableRes val iconRes: Int,
    val count: Int? = null,
    val subtitle: String? = null,
    val iconTint: Color? = null,
    val iconBgColor: Color? = null,
    val subtitleColor: Color? = null,
    val onClick: () -> Unit
)

@Composable
fun UtilityGrid(
    items: List<UtilityItem>,
    modifier: Modifier = Modifier
) {
    val rows = items.chunked(2)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { item ->
                    UtilityGridCard(
                        item = item,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size < 2) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun UtilityGridCard(
    item: UtilityItem,
    modifier: Modifier = Modifier
) {
    val c = OneUi.colors
    Row(
        modifier = modifier
            .height(56.dp)
            .clip(OneUiShapes.TileSmall)
            .background(c.surface)
            .recoilClickable(RecoilKind.Card, OneUiShapes.TileSmall, onClick = item.onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(item.iconRes), // ONEUI-FALLBACK: utility_icon
            contentDescription = item.title,
            tint = item.iconTint ?: c.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = item.title,
            style = OneUi.type.chip.copy(fontWeight = FontWeight.Medium),
            color = c.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TrashRow(
    trashCount: Int,
    onAlbumClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = OneUi.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(OneUiShapes.Card)
            .background(c.surface)
            .recoilClickable(RecoilKind.Card, OneUiShapes.Card) { onAlbumClick("Trash") }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(c.negative.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = OneUiIcons.painter(OneUiIcons.Delete),
                contentDescription = stringResource(R.string.album_trash),
                tint = c.negative,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = stringResource(R.string.album_trash),
            style = OneUi.type.listPrimary.copy(fontWeight = FontWeight.Medium),
            color = c.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (trashCount > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.surfaceContainer)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "$trashCount",
                    style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = c.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            painter = OneUiIcons.painter(OneUiIcons.ChevronRight),
            contentDescription = null,
            tint = c.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

// ── One UI 9 Portrait 5:6 Rounded Album Card ─────────────────────────────────

@Composable
fun AlbumCard(
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: androidx.compose.animation.AnimatedVisibilityScope? = null,
    bucket: AlbumBucket,
    modifier: Modifier = Modifier,
    sharedKey: String? = null,
    showAlbumSize: Boolean = false,
    customShape: Shape? = null,
    isCompact: Boolean = false,
    isPinned: Boolean = false,
    onClick: () -> Unit = {},
    onLongPress: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val c = OneUi.colors
    val cardShape = customShape ?: OneUiShapes.Card

    var loadFailed by remember(bucket.coverUri) { mutableStateOf(false) }
    val effectiveUri = if (loadFailed && bucket.defaultCoverUri != Uri.EMPTY) {
        bucket.defaultCoverUri
    } else {
        bucket.coverUri
    }

    val targetPx = if (isCompact) 420 else 600
    val request = remember<ImageRequest>(effectiveUri, targetPx) {
        val cacheKey = "album_card_${effectiveUri}@$targetPx"
        ImageRequest.Builder(context)
            .data(effectiveUri)
            .size(Size(targetPx, (targetPx * 1.2f).toInt()))
            .precision(Precision.INEXACT)
            .memoryCacheKey(cacheKey)
            .diskCacheKey(cacheKey)
            .crossfade(false)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    val resolvedSharedKey = sharedKey ?: "album_container_${bucket.bucketName}"
    val albumSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState(key = resolvedSharedKey),
                animatedVisibilityScope = animatedVisibilityScope,
                enter = androidx.compose.animation.fadeIn(MotionTokens.fastEffectsSpec()),
                exit = androidx.compose.animation.fadeOut(MotionTokens.fastEffectsSpec()),
                resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter
                ),
                clipInOverlayDuringTransition = OverlayClip(cardShape),
                boundsTransform = { _, _ -> MotionTokens.sharedElementSpring() }
            )
        }
    } else {
        Modifier
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val recoilScale = rememberRecoilScale(pressed = isPressed, kind = RecoilKind.Card)

    val formattedCount = remember(bucket.itemCount) {
        NumberFormat.getInstance(Locale.getDefault()).format(bucket.itemCount)
    }
    val isCameraBucket = bucket.bucketName.equals("Camera", ignoreCase = true)

    Box(
        modifier = modifier
            .then(albumSharedModifier)
            .fillMaxWidth()
            .aspectRatio(5f / 6f)
            .graphicsLayer {
                scaleX = recoilScale
                scaleY = recoilScale
            }
            .clip(cardShape)
            .background(c.surfaceContainer)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongPress
            )
    ) {
        if (effectiveUri == Uri.EMPTY) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.surface),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 24.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = OneUiIcons.painter(
                            if (bucket.bucketName == "Favorites") OneUiIcons.Favorite else OneUiIcons.Albums
                        ),
                        contentDescription = bucket.bucketName,
                        tint = c.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        } else {
            AsyncImage(
                model = request,
                contentDescription = bucket.bucketName,
                contentScale = ContentScale.Crop,
                onError = {
                    if (!loadFailed && bucket.defaultCoverUri != Uri.EMPTY && bucket.defaultCoverUri != bucket.coverUri) {
                        loadFailed = true
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            // Subtle bottom dark gradient scrim for crisp centered title & count
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.45f to Color.Black.copy(alpha = 0.34f),
                            1.0f to Color.Black.copy(alpha = 0.72f)
                        )
                    )
            )
        }

        // Top-right micro badges (Camera or Pin) matching phone_albums.png
        if (isCameraBucket || isPinned) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.36f))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isCameraBucket) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Camera),
                        contentDescription = null,
                        tint = OneUiGray.G01,
                        modifier = Modifier.size(13.dp)
                    )
                }
                if (isPinned) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_ms_pin), // ONEUI-FALLBACK: push_pin
                        contentDescription = stringResource(R.string.cd_pinned),
                        tint = OneUiGray.G01,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        // Centered title + count inside bottom of card
        val hasPhoto = effectiveUri != Uri.EMPTY
        val titleColor = if (hasPhoto) OneUiGray.G01 else c.onSurface
        val countColor = if (hasPhoto) OneUiGray.G01.copy(alpha = 0.82f) else c.onSurfaceVariant

        val countLine = buildString {
            if (!bucket.parentLabel.isNullOrBlank()) {
                append(bucket.parentLabel)
                append(" · ")
            }
            append(formattedCount)
            if (!isCompact && showAlbumSize && bucket.totalSizeBytes > 0L) {
                append(" · ")
                append(Formatter.formatShortFileSize(context, bucket.totalSizeBytes))
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = bucket.bucketName,
                style = OneUi.type.body.copy(
                    fontSize = if (isCompact) 14.sp else 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.sp
                ),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = countLine,
                style = OneUi.type.caption.copy(fontSize = 11.5.sp),
                color = countColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        // Pressed dark/light overlay matching One UI recoil
        if (isPressed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.pressed)
            )
        }
    }
}

// ── One UI 9 Flat Album List Row (26dp card, 12dp thumb, RecoilKind.List) ────

@Composable
fun AlbumListRow(
    bucket: AlbumBucket,
    modifier: Modifier = Modifier,
    showAlbumSize: Boolean = false,
    customShape: Shape? = null,
    isPinned: Boolean = false,
    onClick: () -> Unit = {},
    onLongPress: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val c = OneUi.colors
    val tileShape = customShape ?: OneUiShapes.Thumb

    var loadFailed by remember(bucket.coverUri) { mutableStateOf(false) }
    val effectiveUri = if (loadFailed && bucket.defaultCoverUri != Uri.EMPTY) {
        bucket.defaultCoverUri
    } else {
        bucket.coverUri
    }

    val request = remember<ImageRequest>(effectiveUri) {
        val cacheKey = "album_row_${effectiveUri}@200"
        ImageRequest.Builder(context)
            .data(effectiveUri)
            .size(Size(200, 200))
            .precision(Precision.INEXACT)
            .memoryCacheKey(cacheKey)
            .diskCacheKey(cacheKey)
            .crossfade(false)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val recoilScale = rememberRecoilScale(pressed = isPressed, kind = RecoilKind.List)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = recoilScale
                scaleY = recoilScale
            }
            .clip(OneUiShapes.Card)
            .background(if (isPressed) c.surfaceContainer else c.surface)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongPress
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(tileShape)
                .background(c.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            if (effectiveUri == Uri.EMPTY) {
                Icon(
                    painter = OneUiIcons.painter(
                        if (bucket.bucketName == "Favorites") OneUiIcons.Favorite else OneUiIcons.Albums
                    ),
                    contentDescription = bucket.bucketName,
                    tint = c.accent,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                AsyncImage(
                    model = request,
                    contentDescription = bucket.bucketName,
                    contentScale = ContentScale.Crop,
                    onError = {
                        if (!loadFailed && bucket.defaultCoverUri != Uri.EMPTY && bucket.defaultCoverUri != bucket.coverUri) {
                            loadFailed = true
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = bucket.bucketName,
                    style = OneUi.type.listPrimary.copy(fontWeight = FontWeight.SemiBold),
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isPinned) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_ms_pin), // ONEUI-FALLBACK: push_pin
                        contentDescription = stringResource(R.string.cd_pinned),
                        tint = c.accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            val countText = if (bucket.itemCount == 1) {
                stringResource(R.string.media_count_single, 1)
            } else {
                stringResource(R.string.media_count_multiple, bucket.itemCount)
            }
            val metaLine = buildString {
                if (!bucket.parentLabel.isNullOrBlank()) {
                    append(bucket.parentLabel)
                    append(" · ")
                }
                append(countText)
                if (showAlbumSize && bucket.totalSizeBytes > 0L) {
                    append(" · ")
                    append(Formatter.formatShortFileSize(context, bucket.totalSizeBytes))
                }
            }
            Text(
                text = metaLine,
                style = OneUi.type.listSecondary,
                color = c.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ── Pinned Albums Shelf (One UI 9 horizontal strip of 5:6 portrait cards) ────

@Composable
fun PinnedAlbumsShelf(
    pinnedAlbums: List<AlbumBucket>,
    customShapes: Map<String, String>,
    customCovers: Map<String, String>,
    showAlbumSize: Boolean = false,
    gridCellsCount: Int = 3,
    style: com.inferno.gallery.data.PinnedAlbumsStyle = com.inferno.gallery.data.PinnedAlbumsStyle.DEFAULT,
    onAlbumClick: (String) -> Unit,
    onSeeAllClick: () -> Unit,
    onTogglePin: (String) -> Unit,
    onChangeCover: (String) -> Unit,
    onDeleteCover: (String) -> Unit,
    onChangeShape: (AlbumBucket) -> Unit,
    onResetShape: (String) -> Unit,
    onRename: ((String) -> Unit)? = null,
    onDelete: ((AlbumBucket) -> Unit)? = null,
    onHideAlbum: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = OneUi.colors
    val cardWidth = when {
        gridCellsCount <= 2 -> 148.dp
        gridCellsCount == 3 -> 116.dp
        else -> 110.dp
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_pin), // ONEUI-FALLBACK: push_pin
                    contentDescription = null,
                    tint = c.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.section_pinned),
                    style = OneUi.type.sectionHeader,
                    color = c.onSurface
                )
            }

            if (pinnedAlbums.size > 4) {
                OneUiTextButton(
                    text = stringResource(R.string.see_all_count, pinnedAlbums.size),
                    onClick = onSeeAllClick
                )
            } else {
                Text(
                    text = "${pinnedAlbums.size}",
                    style = OneUi.type.listSecondary,
                    color = c.onSurfaceVariant
                )
            }
        }

        if (style == com.inferno.gallery.data.PinnedAlbumsStyle.SPOTLIGHT) {
            val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { pinnedAlbums.size })
            val wideShelf = com.inferno.gallery.ui.utils.isWideScreen()
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.foundation.pager.HorizontalPager(
                    state = pagerState,
                    pageSize = if (wideShelf) androidx.compose.foundation.pager.PageSize.Fixed(280.dp) else androidx.compose.foundation.pager.PageSize.Fill,
                    contentPadding = PaddingValues(horizontal = if (wideShelf) 0.dp else 12.dp),
                    pageSpacing = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(188.dp)
                ) { page ->
                    val bucket = pinnedAlbums.getOrNull(page) ?: return@HorizontalPager
                    var showCardMenu by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxSize()) {
                        PinnedShelfCard(
                            bucket = bucket,
                            customShape = AlbumShapes.getShape(customShapes[bucket.bucketName]),
                            showAlbumSize = showAlbumSize,
                            cardWidth = 280.dp,
                            gridCellsCount = 2,
                            onClick = { onAlbumClick(bucket.bucketName) },
                            onLongPress = { showCardMenu = true },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (showCardMenu) {
                            AlbumDropdownMenu(
                                expanded = true,
                                onDismissRequest = { showCardMenu = false },
                                bucketName = bucket.bucketName,
                                isUserPinned = true,
                                hasCustomCover = customCovers.containsKey(bucket.bucketName),
                                hasCustomShape = customShapes.containsKey(bucket.bucketName),
                                onTogglePin = { onTogglePin(bucket.bucketName) },
                                onChangeCover = { onChangeCover(bucket.bucketName) },
                                onDeleteCover = { onDeleteCover(bucket.bucketName) },
                                onChangeShape = { onChangeShape(bucket) },
                                onResetShape = { onResetShape(bucket.bucketName) },
                                onRename = onRename?.let { cb -> { cb(bucket.bucketName) } },
                                onDelete = onDelete?.let { cb -> { cb(bucket) } },
                                onHideAlbum = onHideAlbum?.let { cb -> { cb(bucket.bucketName) } }
                            )
                        }
                    }
                }
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(
                    items = pinnedAlbums,
                    key = { "shelf_pinned_${it.routeKey}_${it.directoryPath}" },
                    contentType = { "pinned_shelf_card" }
                ) { bucket ->
                    val screenRecName = stringResource(R.string.album_screen_recordings)
                    val displayBucketName = when (bucket.bucketName) {
                        "Screenrecordings", "Screenrecords", "ScreenRecord" -> screenRecName
                        else -> bucket.bucketName
                    }
                    var showCardMenu by remember { mutableStateOf(false) }
                    val albumShape = remember(customShapes, bucket.bucketName) {
                        AlbumShapes.getShape(customShapes[bucket.bucketName])
                    }

                    Box {
                        PinnedShelfCard(
                            bucket = if (displayBucketName == bucket.bucketName) bucket else bucket.copy(bucketName = displayBucketName),
                            customShape = albumShape,
                            showAlbumSize = showAlbumSize,
                            cardWidth = cardWidth,
                            gridCellsCount = gridCellsCount,
                            onClick = { onAlbumClick(bucket.bucketName) },
                            onLongPress = { showCardMenu = true }
                        )
                        if (showCardMenu) {
                            AlbumDropdownMenu(
                                expanded = true,
                                onDismissRequest = { showCardMenu = false },
                                bucketName = bucket.bucketName,
                                isUserPinned = true,
                                hasCustomCover = customCovers.containsKey(bucket.bucketName),
                                hasCustomShape = customShapes.containsKey(bucket.bucketName),
                                onTogglePin = { onTogglePin(bucket.bucketName) },
                                onChangeCover = { onChangeCover(bucket.bucketName) },
                                onDeleteCover = { onDeleteCover(bucket.bucketName) },
                                onChangeShape = { onChangeShape(bucket) },
                                onResetShape = { onResetShape(bucket.bucketName) },
                                onRename = onRename?.let { cb -> { cb(bucket.bucketName) } },
                                onDelete = onDelete?.let { cb -> { cb(bucket) } },
                                onHideAlbum = onHideAlbum?.let { cb -> { cb(bucket.bucketName) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PinnedShelfCard(
    bucket: AlbumBucket,
    modifier: Modifier = Modifier,
    customShape: Shape? = null,
    showAlbumSize: Boolean = false,
    cardWidth: Dp = 116.dp,
    gridCellsCount: Int = 3,
    onClick: () -> Unit = {},
    onLongPress: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    AlbumCard(
        bucket = bucket,
        customShape = customShape,
        showAlbumSize = showAlbumSize,
        isCompact = gridCellsCount >= 3,
        isPinned = true,
        onClick = onClick,
        onLongPress = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongPress?.invoke()
        },
        modifier = modifier.width(cardWidth)
    )
}

// ── Reusable One UI 9 Album Context Menu (OneUiPopupMenu) ────────────────────

@Composable
fun AlbumDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    bucketName: String,
    isUserPinned: Boolean,
    hasCustomCover: Boolean,
    hasCustomShape: Boolean,
    onTogglePin: () -> Unit,
    onChangeCover: () -> Unit,
    onDeleteCover: () -> Unit,
    onChangeShape: () -> Unit,
    onResetShape: () -> Unit,
    onRename: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onHideAlbum: (() -> Unit)? = null
) {
    val menuItems = buildList {
        if (bucketName != "All") {
            add(
                OneUiMenuItem(
                    label = stringResource(if (isUserPinned) R.string.action_unpin_album else R.string.action_pin_album),
                    icon = painterResource(if (isUserPinned) R.drawable.ic_ms_pin_off else R.drawable.ic_ms_pin), // ONEUI-FALLBACK: push_pin
                    onClick = onTogglePin
                )
            )
        }
        if (BucketNames.isRenameableAlbum(bucketName) && onRename != null) {
            add(
                OneUiMenuItem(
                    label = stringResource(R.string.action_rename_album),
                    icon = OneUiIcons.painter(OneUiIcons.Edit),
                    onClick = onRename
                )
            )
        }
        add(
            OneUiMenuItem(
                label = stringResource(R.string.action_change_cover),
                icon = OneUiIcons.painter(OneUiIcons.Pictures),
                onClick = onChangeCover
            )
        )
        if (hasCustomCover) {
            add(
                OneUiMenuItem(
                    label = stringResource(R.string.action_reset_cover),
                    icon = OneUiIcons.painter(OneUiIcons.Delete),
                    onClick = onDeleteCover
                )
            )
        }
        add(
            OneUiMenuItem(
                label = stringResource(R.string.action_change_shape),
                icon = OneUiIcons.painter(OneUiIcons.SparkleAi),
                onClick = onChangeShape
            )
        )
        if (hasCustomShape) {
            add(
                OneUiMenuItem(
                    label = stringResource(R.string.action_reset_shape),
                    icon = OneUiIcons.painter(OneUiIcons.Refresh),
                    onClick = onResetShape
                )
            )
        }
        if (bucketName != "All" && onHideAlbum != null) {
            add(
                OneUiMenuItem(
                    label = stringResource(R.string.action_hide_album),
                    icon = painterResource(R.drawable.ic_ms_visibility_off), // ONEUI-FALLBACK: visibility_off
                    onClick = onHideAlbum
                )
            )
        }
        if (BucketNames.isRenameableAlbum(bucketName) && onDelete != null) {
            add(
                OneUiMenuItem(
                    label = stringResource(R.string.action_delete_album),
                    icon = OneUiIcons.painter(OneUiIcons.Delete),
                    destructive = true,
                    onClick = onDelete
                )
            )
        }
    }

    OneUiPopupMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        items = menuItems
    )
}

@Composable
fun DeleteAlbumConfirmationDialog(
    bucket: AlbumBucket,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit
) {
    val c = OneUi.colors
    val contentsDesc = when {
        bucket.itemCount == 1 -> stringResource(R.string.dialog_delete_album_contents_one)
        bucket.itemCount > 1 -> stringResource(R.string.dialog_delete_album_contents_many, bucket.itemCount)
        else -> stringResource(R.string.dialog_delete_album_contents_generic)
    }

    OneUiDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.dialog_delete_album_title, bucket.bucketName),
        buttons = {
            OneUiCapsuleButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismissRequest
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(CircleShape)
                    .background(c.negative)
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onConfirm)
                    .padding(horizontal = 20.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.action_delete_permanently),
                    style = OneUi.type.button,
                    color = OneUiGray.G01
                )
            }
        }
    ) {
        Text(
            text = stringResource(R.string.dialog_delete_album_msg, contentsDesc),
            style = OneUi.type.body,
            color = c.onSurfaceVariant
        )
    }
}

// ── One UI 9 Albums Control Bar (Sort Popup + Grid/List Capsule Switch) ──────

@Composable
fun AlbumsControlBar(
    currentLayout: AlbumLayoutMode,
    onLayoutChange: (AlbumLayoutMode) -> Unit,
    currentSort: SortOrder,
    onSortChange: (SortOrder) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = OneUi.colors
    var showSortMenu by remember { mutableStateOf(false) }

    val sortLabel = stringResource(
        when (currentSort) {
            SortOrder.NameAsc -> R.string.sort_name_a_to_z
            SortOrder.NameDesc -> R.string.sort_name_z_to_a
            SortOrder.NewToOld -> R.string.sort_date_taken_newest
            SortOrder.OldToNew -> R.string.sort_date_taken_oldest
            SortOrder.DateModifiedNewToOld -> R.string.sort_date_added_newest
            SortOrder.DateModifiedOldToNew -> R.string.sort_date_added_oldest
            SortOrder.CountDesc -> R.string.sort_count_most_short
            SortOrder.CountAsc -> R.string.sort_count_least_short
            SortOrder.BigToSmall -> R.string.sort_size_largest_short
            SortOrder.SmallToBig -> R.string.sort_size_smallest_short
        }
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(c.surface)
                    .recoilClickable(RecoilKind.Button, CircleShape) { showSortMenu = true }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Sort),
                    contentDescription = stringResource(R.string.cd_sort_albums),
                    tint = c.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = sortLabel,
                    style = OneUi.type.chip,
                    color = c.onSurface
                )
            }

            val sortItems = listOf(
                SortOrder.NameAsc to stringResource(R.string.sort_name_a_to_z_short),
                SortOrder.NameDesc to stringResource(R.string.sort_name_z_to_a_short),
                SortOrder.DateModifiedNewToOld to stringResource(R.string.sort_date_added_newest),
                SortOrder.DateModifiedOldToNew to stringResource(R.string.sort_date_added_oldest),
                SortOrder.NewToOld to stringResource(R.string.sort_date_taken_newest),
                SortOrder.OldToNew to stringResource(R.string.sort_date_taken_oldest),
                SortOrder.CountDesc to stringResource(R.string.sort_count_most),
                SortOrder.CountAsc to stringResource(R.string.sort_count_least)
            ).map { (order, label) ->
                OneUiMenuItem(
                    label = label,
                    icon = if (currentSort == order) OneUiIcons.painter(OneUiIcons.Check) else null,
                    onClick = { onSortChange(order) }
                )
            }

            OneUiPopupMenu(
                expanded = showSortMenu,
                onDismissRequest = { showSortMenu = false },
                items = sortItems,
                alignment = Alignment.TopStart
            )
        }

        Row(
            modifier = Modifier
                .height(36.dp)
                .clip(CircleShape)
                .background(c.surface)
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            LayoutPillOption(
                isSelected = currentLayout == AlbumLayoutMode.GRID,
                iconRes = R.drawable.ic_ms_grid_view,
                description = stringResource(R.string.layout_grid_view),
                onClick = { onLayoutChange(AlbumLayoutMode.GRID) }
            )
            LayoutPillOption(
                isSelected = currentLayout == AlbumLayoutMode.LIST,
                iconRes = R.drawable.ic_ms_list,
                description = stringResource(R.string.layout_list_view),
                onClick = { onLayoutChange(AlbumLayoutMode.LIST) }
            )
        }
    }
}

@Composable
private fun LayoutPillOption(
    isSelected: Boolean,
    @DrawableRes iconRes: Int,
    description: String,
    onClick: () -> Unit
) {
    val c = OneUi.colors
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (isSelected) c.accent else Color.Transparent)
            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(iconRes), // ONEUI-FALLBACK: layout_mode
            contentDescription = description,
            tint = if (isSelected) OneUiGray.G01 else c.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
    }
}

// ── One UI 9 Section Header (backward-compatible signature) ──────────────────

@Composable
fun SectionHeader(
    title: String,
    count: Int? = null,
    isExpanded: Boolean = true,
    isCollapsible: Boolean = true,
    seeAllText: String = stringResource(R.string.action_show_all),
    onToggle: () -> Unit = {},
    onSeeAll: (() -> Unit)? = null
) {
    val c = OneUi.colors
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .padding(top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .then(
                    if (isCollapsible) {
                        Modifier
                            .clip(OneUiShapes.TileSmall)
                            .recoilClickable(RecoilKind.Button, OneUiShapes.TileSmall) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggle()
                            }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    } else {
                        Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    }
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = OneUi.type.sectionHeader,
                color = c.onSurface
            )

            if (count != null && count > 0) {
                Text(
                    text = count.toString(),
                    style = OneUi.type.listSecondary,
                    color = c.onSurfaceVariant
                )
            }

            if (isCollapsible) {
                val rotation by animateFloatAsState(
                    targetValue = if (isExpanded) 180f else 0f,
                    animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Default),
                    label = "oneUiSectionChevronRotation"
                )
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_keyboard_arrow_down), // ONEUI-FALLBACK: keyboard_arrow_down
                    contentDescription = stringResource(R.string.cd_expand_collapse),
                    tint = c.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(rotation)
                )
            }
        }

        if (onSeeAll != null) {
            OneUiTextButton(
                text = seeAllText,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSeeAll()
                }
            )
        }
    }
}

/**
 * Smooth two-finger pinch-to-zoom gesture detector for Albums grid (min 2, max 4 base columns).
 */
internal fun Modifier.albumsGridPinchZoom(
    gridCellsCount: Int,
    onGridCountChange: (Int) -> Unit,
    enabled: Boolean,
    haptic: HapticFeedback,
    onPinchScaleChange: (scale: Float) -> Unit,
    onPinchEnd: () -> Unit
): Modifier = composed {
    val currentGridCount by rememberUpdatedState(gridCellsCount)
    val currentOnGridCountChange by rememberUpdatedState(onGridCountChange)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnPinchScaleChange by rememberUpdatedState(onPinchScaleChange)
    val currentOnPinchEnd by rememberUpdatedState(onPinchEnd)

    Modifier.pointerInput(Unit) {
        val touchSlop = viewConfiguration.touchSlop

        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)

            if (!currentEnabled) return@awaitEachGesture

            var initialDistance = -1f
            var pinchActive = false
            var pinchEverActivated = false
            var accumulatedScale = 1.0f
            var lastChangeTime = 0L

            try {
                do {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val changes = event.changes

                    if (changes.size < 2 && !pinchEverActivated) {
                        continue
                    }

                    val pressedChanges = changes.filter { it.pressed }

                    if (pressedChanges.size >= 2) {
                        val p1 = pressedChanges[0]
                        val p2 = pressedChanges[1]

                        val currDist = kotlin.math.hypot(p1.position.x - p2.position.x, p1.position.y - p2.position.y)

                        if (initialDistance <= 0f) {
                            initialDistance = currDist
                        } else {
                            val distDiff = kotlin.math.abs(currDist - initialDistance)
                            val rawScale = currDist / initialDistance

                            if (!pinchActive && distDiff > touchSlop * 1.25f && (rawScale > 1.05f || rawScale < 0.95f)) {
                                pinchActive = true
                                pinchEverActivated = true
                            }

                            if (pinchActive) {
                                event.changes.forEach { it.consume() }

                                if (p1.previousPressed && p2.previousPressed) {
                                    val prevDist = kotlin.math.hypot(p1.previousPosition.x - p2.previousPosition.x, p1.previousPosition.y - p2.previousPosition.y)
                                    if (prevDist > 1f && currDist > 1f) {
                                        val zoomDelta = currDist / prevDist
                                        if (zoomDelta in 0.6f..1.6f) {
                                            accumulatedScale *= zoomDelta
                                            currentOnPinchScaleChange(accumulatedScale)

                                            val now = System.currentTimeMillis()
                                            if (accumulatedScale >= 1.15f && now - lastChangeTime > 240L) {
                                                val currentCols = currentGridCount
                                                if (currentCols > 2) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    currentOnGridCountChange(currentCols - 1)
                                                    lastChangeTime = now
                                                    accumulatedScale = 1.0f
                                                    initialDistance = currDist
                                                    currentOnPinchScaleChange(1.0f)
                                                }
                                            } else if (accumulatedScale <= 0.85f && now - lastChangeTime > 240L) {
                                                val currentCols = currentGridCount
                                                if (currentCols < 6) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    currentOnGridCountChange(currentCols + 1)
                                                    lastChangeTime = now
                                                    accumulatedScale = 1.0f
                                                    initialDistance = currDist
                                                    currentOnPinchScaleChange(1.0f)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        if (pinchEverActivated) {
                            event.changes.forEach { it.consume() }
                        }
                        pinchActive = false
                        initialDistance = -1f
                    }
                } while (event.changes.any { it.pressed })
            } finally {
                if (pinchEverActivated) {
                    currentOnPinchEnd()
                }
            }
        }
    }
}
