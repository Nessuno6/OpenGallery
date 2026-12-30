package com.inferno.gallery.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inferno.gallery.ui.oneui.OneUiGray
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.inferno.gallery.R
import com.inferno.gallery.data.AlbumMediaFilter
import com.inferno.gallery.data.BucketNames
import com.inferno.gallery.data.MemoryDayGroup
import com.inferno.gallery.data.NativeTimelineItem
import com.inferno.gallery.data.PhotoStackPlanner
import com.inferno.gallery.data.TimelineLayoutMode
import com.inferno.gallery.ui.components.ExpressiveScrollBar
import com.inferno.gallery.ui.components.MemoriesSpotlightCard
import com.inferno.gallery.ui.components.MemoryReelViewer
import com.inferno.gallery.ui.components.NativePhotonGrid
import com.inferno.gallery.ui.components.PhotonEmptyState
import com.inferno.gallery.ui.components.PhotonGrid
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGoToTop
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.oneUiGlass
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first

@OptIn(
    ExperimentalSharedTransitionApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)
@Composable
fun GalleryScreen(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onPhotoClick: (mediaId: String, bucketName: String?, query: String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GalleryViewModel = viewModel(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    bucketName: String? = null,
    isMainTab: Boolean = false,
    topBarCollapseFractionProvider: () -> Float = { 0f },
    onNavigateToSettings: () -> Unit = {},
) {
    val selectedFilterIndex by viewModel.selectedFilterIndex.collectAsState()
    val timelineLayoutMode by viewModel.timelineLayoutMode.collectAsState()
    val hazeState = LocalGalleryHazeState.current ?: remember { HazeState() }

    LaunchedEffect(bucketName) {
        viewModel.setBucket(bucketName)
    }

    val timelineSnapshot by viewModel.nativeTimelineSnapshot.collectAsState()
    val scopedTimelineItems = remember(bucketName) {
        mutableStateOf(
            if (timelineSnapshot.isLoaded && timelineSnapshot.bucket == bucketName) {
                timelineSnapshot.items
            } else {
                viewModel.getCachedTimelineItems(bucketName)
            }
        )
    }
    if (timelineSnapshot.isLoaded && timelineSnapshot.bucket == bucketName) {
        scopedTimelineItems.value = timelineSnapshot.items
    }
    val nativeTimelineItemsRaw = scopedTimelineItems.value
    val photoStacksEnabled by viewModel.photoStacksEnabled.collectAsState()
    val photoStackIndex by viewModel.photoStackIndex.collectAsState()
    val collapsedTimelineItems = remember(nativeTimelineItemsRaw, photoStacksEnabled, photoStackIndex, bucketName, selectedFilterIndex) {
        if (photoStacksEnabled && bucketName == null && selectedFilterIndex == 0 && !photoStackIndex.isEmpty) {
            PhotoStackPlanner.collapseNativeTimeline(nativeTimelineItemsRaw, photoStackIndex)
        } else {
            nativeTimelineItemsRaw
        }
    }

    // Samsung Gallery One UI 9 inline date + location headers ("Today   Rimini")
    val placeNameByMediaId by viewModel.placeNameByMediaId.collectAsState()
    val todayLabel = stringResource(R.string.today)
    val yesterdayLabel = stringResource(R.string.yesterday)
    val nativeTimelineItems = remember(collapsedTimelineItems, placeNameByMediaId, todayLabel, yesterdayLabel, bucketName) {
        if (placeNameByMediaId.isEmpty() || collapsedTimelineItems.isEmpty() || BucketNames.isFlatGridBucket(bucketName)) {
            collapsedTimelineItems
        } else {
            enrichTimelineHeadersWithLocation(
                items = collapsedTimelineItems,
                placeNameByMediaId = placeNameByMediaId,
                todayLabel = todayLabel,
                yesterdayLabel = yesterdayLabel,
            )
        }
    }

    val viewMode by viewModel.viewMode.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()
    val albumMediaFilter by viewModel.albumMediaFilter.collectAsState()

    val isDateSorted = sortOrder == SortOrder.NewToOld ||
        sortOrder == SortOrder.OldToNew ||
        sortOrder == SortOrder.DateModifiedNewToOld ||
        sortOrder == SortOrder.DateModifiedOldToNew
    val showDateBadge = !BucketNames.isFlatGridBucket(bucketName) && isDateSorted
    val showFastScroller = BucketNames.supportsFastScroller(bucketName)

    var isMosaicEmpty by remember { mutableStateOf(false) }
    var isMosaicNotLoading by remember { mutableStateOf(false) }

    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val selectedUrisRaw by viewModel.selectedUris.collectAsState()
    val selectedUris = remember(selectedUrisRaw) { StableUriSet(selectedUrisRaw) }
    val screenWidthDp = com.inferno.gallery.ui.utils.rememberScreenWidthDp()
    val isLargeScreen = screenWidthDp >= 600
    val baseGridCellsCount by viewModel.gridCellsCount.collectAsState()

    val thumbnailCornerRadius by viewModel.thumbnailCornerRadius.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val totalMediaCount by viewModel.currentMediaCount.collectAsState()
    val isFastScrolling by viewModel.isFastScrolling.collectAsState()

    // Scroll-linked state for OneUiGoToTop & sticky glass date capsule
    var isScrolledAway by remember(bucketName) { mutableStateOf(false) }
    var stickyDateText by remember(bucketName) { mutableStateOf<String?>(null) }
    var stickyDateVisible by remember(bucketName) { mutableStateOf(false) }
    var stickyDateTick by remember(bucketName) { mutableIntStateOf(0) }

    LaunchedEffect(stickyDateTick, isScrolledAway) {
        if (stickyDateVisible && isScrolledAway) {
            delay(1000L)
            stickyDateVisible = false
        } else if (!isScrolledAway) {
            stickyDateVisible = false
        }
    }

    // ── On This Day Memories ──
    val onThisDayMemories by viewModel.onThisDayMemories.collectAsState()
    val isMemoriesDismissed by viewModel.isMemoriesDismissed.collectAsState()
    val showMemoriesSetting by viewModel.showMemoriesSetting.collectAsState()
    val memoriesCarouselStyle by viewModel.memoriesCarouselStyle.collectAsState()
    var activeMemoryReelGroup by remember { mutableStateOf<MemoryDayGroup?>(null) }

    val shouldShowMemoriesHeader = bucketName == null &&
        isMainTab &&
        !isSelectionMode &&
        showMemoriesSetting &&
        onThisDayMemories.isNotEmpty()

    BackHandler(enabled = activeMemoryReelGroup != null) {
        activeMemoryReelGroup = null
    }

    BackHandler(enabled = isSelectionMode && activeMemoryReelGroup == null) {
        viewModel.clearSelection()
    }

    val onNativeMediaClick = remember(viewModel, bucketName, onPhotoClick) {
        { item: GalleryItem ->
            if (viewModel.isSelectionMode.value) {
                viewModel.toggleSelection(item.uri.toString())
            } else {
                viewModel.setInitialDetailItem(item, bucketName)
                val query = if (bucketName == BucketNames.SEARCH_TEXT || bucketName == BucketNames.SEARCH_SMART) {
                    viewModel.searchQuery.value
                } else {
                    null
                }
                onPhotoClick(item.id, bucketName, query)
            }
        }
    }

    val onToggleSelectionStable = remember(viewModel) {
        { media: NativeTimelineItem.Media -> viewModel.toggleSelection(media.uriString) }
    }
    val onToggleDateGroupStable = remember(viewModel) {
        { uris: List<String> -> viewModel.toggleSelectionBatch(uris) }
    }
    val onStartDragSelectionStable = remember(viewModel) {
        { uri: String, isSelecting: Boolean -> viewModel.startDragSelection(uri, isSelecting) }
    }
    val onUpdateDragSelectionStable = remember(viewModel) {
        { uris: Set<String> -> viewModel.updateDragSelection(uris) }
    }
    val onEndDragSelectionStable = remember(viewModel) {
        { viewModel.endDragSelection() }
    }
    val onScrolledAwayFromTopStable = remember(viewModel) {
        { isScrolled: Boolean ->
            isScrolledAway = isScrolled
            viewModel.setTopBarCollapsed(isScrolled)
        }
    }
    val onSaveScrollPositionStable = remember(viewModel, bucketName, nativeTimelineItems, showDateBadge, shouldShowMemoriesHeader) {
        { index: Int, offset: Int ->
            viewModel.saveGridScrollPosition(bucketName, index, offset)
            if (showDateBadge && index > 0) {
                val adjIdx = if (shouldShowMemoriesHeader) (index - 1).coerceAtLeast(0) else index
                val dateStr = findDateLabelForIndex(nativeTimelineItems, adjIdx)
                if (!dateStr.isNullOrBlank()) {
                    stickyDateText = dateStr
                    stickyDateVisible = true
                    stickyDateTick++
                }
            }
        }
    }

    val isGridEmpty = remember(timelineLayoutMode, isMosaicEmpty, nativeTimelineItems) {
        derivedStateOf {
            if (timelineLayoutMode == TimelineLayoutMode.EDITORIAL_MOSAIC) {
                isMosaicEmpty
            } else {
                nativeTimelineItems.isEmpty()
            }
        }
    }

    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val pullToRefreshState = rememberPullToRefreshState()
    val haptic = LocalHapticFeedback.current

    val isAlbumHeroBucket = !isMainTab &&
        bucketName != null &&
        bucketName != BucketNames.TRASH &&
        bucketName != BucketNames.FAVORITES &&
        bucketName != BucketNames.VIDEOS &&
        bucketName != BucketNames.ALL &&
        bucketName != BucketNames.SEARCH_TEXT &&
        bucketName != BucketNames.SEARCH_SMART
    val albumHeroCovers = remember(nativeTimelineItems, isAlbumHeroBucket) {
        if (!isAlbumHeroBucket) emptyList()
        else nativeTimelineItems
            .asSequence()
            .filterIsInstance<NativeTimelineItem.Media>()
            .take(4)
            .map { it.uriString }
            .toList()
    }
    val albumImageCount = remember(nativeTimelineItems, isAlbumHeroBucket) {
        if (!isAlbumHeroBucket) 0
        else nativeTimelineItems.count { it is NativeTimelineItem.Media && !it.isVideo }
    }
    val albumVideoCount = remember(nativeTimelineItems, isAlbumHeroBucket) {
        if (!isAlbumHeroBucket) 0
        else nativeTimelineItems.count { it is NativeTimelineItem.Media && it.isVideo }
    }

    val memoriesHeaderContent: (@Composable () -> Unit)? = remember(
        shouldShowMemoriesHeader,
        onThisDayMemories,
        isMemoriesDismissed,
        memoriesCarouselStyle,
        bucketName,
        isAlbumHeroBucket,
        albumHeroCovers,
        albumImageCount,
        albumVideoCount,
    ) {
        when {
            shouldShowMemoriesHeader -> {
                val content: @Composable () -> Unit = {
                    MemoriesSpotlightCard(
                        memoryGroups = onThisDayMemories,
                        isDismissed = isMemoriesDismissed,
                        style = memoriesCarouselStyle,
                        onOpenMemory = { group -> activeMemoryReelGroup = group },
                        onDismiss = { viewModel.dismissMemories() },
                        onRestore = { viewModel.uncollapseMemories() },
                    )
                }
                content
            }
            bucketName == BucketNames.TRASH -> {
                val content: @Composable () -> Unit = {
                    Text(
                        text = "This Recycle bin shows items deleted from Open Gallery. These items will be permanently deleted after 30 days.",
                        style = OneUi.type.listSecondary,
                        color = OneUi.colors.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                }
                content
            }
            isAlbumHeroBucket && albumHeroCovers.isNotEmpty() -> {
                val content: @Composable () -> Unit = {
                    AlbumCollageHeroHeader(
                        title = bucketName?.removePrefix("place:")?.removePrefix("dir:")?.substringAfterLast("/") ?: "",
                        imageCount = albumImageCount,
                        videoCount = albumVideoCount,
                        coverUris = albumHeroCovers,
                    )
                }
                content
            }
            else -> null
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.refreshMedia()
        },
        modifier = Modifier.fillMaxSize(),
        state = pullToRefreshState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullToRefreshState,
                isRefreshing = isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = contentPadding.calculateTopPadding()),
            )
        },
    ) {
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val paneWidthDp = maxWidth.value.toInt()
            // Match Samsung Gallery tablet: 6 columns beside expanded drawer (~1380dp), 8 columns with collapsed rail (~1600dp)
            val gridCellsCount = remember(baseGridCellsCount, paneWidthDp) {
                when {
                    paneWidthDp >= 1480 -> (baseGridCellsCount + 4).coerceIn(8, 10)
                    paneWidthDp >= 840 -> (baseGridCellsCount + 2).coerceIn(6, 8)
                    paneWidthDp >= 600 -> (baseGridCellsCount + 1).coerceIn(5, 8)
                    else -> baseGridCellsCount.coerceIn(2, 8)
                }
            }
            val tabletColumnBoost = gridCellsCount - baseGridCellsCount
            val onGridCountChange = remember(viewModel, tabletColumnBoost) {
                { count: Int -> viewModel.setGridCellsCount((count - tabletColumnBoost).coerceIn(2, 8)) }
            }
            val effectiveGridPadding = if (isAlbumHeroBucket && albumHeroCovers.isNotEmpty()) {
                PaddingValues(top = 0.dp, bottom = contentPadding.calculateBottomPadding())
            } else {
                contentPadding
            }
            val effectiveCornerRadius = if (isLargeScreen && thumbnailCornerRadius <= 4f) 0f else thumbnailCornerRadius
            if (timelineLayoutMode == TimelineLayoutMode.EDITORIAL_MOSAIC) {
                EditorialMosaicGridHost(
                    viewModel = viewModel,
                    bucketName = bucketName,
                    selectedFilterIndex = selectedFilterIndex,
                    sortOrder = sortOrder,
                    viewMode = viewMode,
                    albumMediaFilter = albumMediaFilter,
                    gridCellsCount = gridCellsCount,
                    onGridCountChange = onGridCountChange,
                    isSelectionMode = isSelectionMode,
                    selectedUris = selectedUris,
                    onPhotoClick = onPhotoClick,
                    thumbnailCornerRadius = thumbnailCornerRadius,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    contentPadding = contentPadding,
                    shouldShowMemoriesHeader = shouldShowMemoriesHeader,
                    totalMediaCount = totalMediaCount,
                    isRefreshing = isRefreshing,
                    showFastScroller = showFastScroller,
                    showDateBadge = showDateBadge,
                    headerContent = memoriesHeaderContent,
                    onScrolledAwayChanged = { scrolled ->
                        isScrolledAway = scrolled
                        viewModel.setTopBarCollapsed(scrolled)
                    },
                    onDateBadgeChanged = { visible, date ->
                        if (visible && !date.isNullOrBlank()) {
                            stickyDateText = date
                            stickyDateVisible = true
                            stickyDateTick++
                        } else if (!visible) {
                            stickyDateVisible = false
                        }
                    },
                    onLoadStateChanged = { empty, notLoading ->
                        isMosaicEmpty = empty
                        isMosaicNotLoading = notLoading
                    },
                    modifier = modifier,
                )
            } else {
                // Re-key on OneUi.colors.isDark so dynamic Light/Dark mode toggles rebind RecyclerView header colors immediately
                key(bucketName, OneUi.colors.isDark) {
                    val (savedIndex, savedOffset) = remember(bucketName) { viewModel.getSavedGridScrollPosition(bucketName) }
                    val nativeScrollToTopKey = remember(selectedFilterIndex, bucketName, sortOrder, viewMode) {
                        Triple(selectedFilterIndex, bucketName, sortOrder to viewMode)
                    }
                    NativePhotonGrid(
                        items = nativeTimelineItems,
                        initialFirstVisibleItemIndex = savedIndex,
                        initialFirstVisibleItemScrollOffset = savedOffset,
                        gridCellsCount = gridCellsCount,
                        onGridCountChange = onGridCountChange,
                        isSelectionMode = isSelectionMode,
                        selectedUris = selectedUris,
                        favoriteIds = favoriteIds,
                        onMediaClick = onNativeMediaClick,
                        onToggleSelection = onToggleSelectionStable,
                        onToggleDateGroup = onToggleDateGroupStable,
                        onMediaLongClick = onToggleSelectionStable,
                        onStartDragSelection = onStartDragSelectionStable,
                        onUpdateDragSelection = onUpdateDragSelectionStable,
                        onEndDragSelection = onEndDragSelectionStable,
                        thumbnailCornerRadius = effectiveCornerRadius,
                        contentPadding = effectiveGridPadding,
                        headerContent = memoriesHeaderContent,
                        scrollToTopTrigger = if (bucketName == BucketNames.VIDEOS) {
                            viewModel.videosScrollToTopTrigger
                        } else {
                            viewModel.photosScrollToTopTrigger
                        },
                        scrollToTopKey = nativeScrollToTopKey,
                        onScrolledAwayFromTop = onScrolledAwayFromTopStable,
                        onSaveScrollPosition = onSaveScrollPositionStable,
                        onScrollDateStateChanged = null,
                        showFastScroller = showFastScroller,
                        showFastScrollerDateBubble = showDateBadge,
                        onFastScrollStateChanged = remember(viewModel) {
                            { active: Boolean -> viewModel.setFastScrolling(active) }
                        },
                    )
                }
            }

            // ── Initial sync loading ────────────────────────────────────────────
            val isSyncRunning by viewModel.isInitialSyncRunning.collectAsState()
            val isNativeTimelineLoading by viewModel.isNativeTimelineLoading.collectAsState()
            val isNativeTimelineLoaded by viewModel.isNativeTimelineLoaded.collectAsState()
            val isNotLoading = if (timelineLayoutMode == TimelineLayoutMode.EDITORIAL_MOSAIC) {
                isMosaicNotLoading
            } else {
                isNativeTimelineLoaded && !isNativeTimelineLoading
            }

            AnimatedVisibility(
                visible = isGridEmpty.value && isSyncRunning,
                enter = fadeIn(tween(OneUiDuration.Default, easing = OneUiEasing.Default)),
                exit = fadeOut(tween(OneUiDuration.Short, easing = LinearEasing)),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(36.dp),
                            color = OneUi.colors.accent,
                            strokeWidth = 3.dp,
                        )
                        Text(
                            text = stringResource(R.string.scanning_media),
                            style = OneUi.type.body,
                            color = OneUi.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            // ── Empty state ────────────────────────────────────────────────────
            AnimatedVisibility(
                visible = isGridEmpty.value && isNotLoading && !isSyncRunning,
                enter = fadeIn(tween(OneUiDuration.Default, easing = OneUiEasing.Default)) +
                    scaleIn(tween(OneUiDuration.Default, easing = OneUiEasing.Default), initialScale = 0.92f),
                exit = fadeOut(tween(OneUiDuration.Short, easing = LinearEasing)),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
            ) {
                val emptyIcon = when (bucketName) {
                    BucketNames.TRASH -> ImageVector.vectorResource(R.drawable.ic_ms_delete)
                    BucketNames.FAVORITES -> ImageVector.vectorResource(R.drawable.ic_ms_check_circle)
                    BucketNames.SEARCH_TEXT, BucketNames.SEARCH_SMART -> ImageVector.vectorResource(R.drawable.ic_ms_search)
                    else -> ImageVector.vectorResource(R.drawable.ic_ms_image)
                }
                val (title, subtitle) = when (bucketName) {
                    BucketNames.TRASH -> stringResource(R.string.empty_trash_title) to stringResource(R.string.empty_trash_sub)
                    BucketNames.FAVORITES -> stringResource(R.string.empty_favorites_title) to stringResource(R.string.empty_favorites_sub)
                    BucketNames.SEARCH_TEXT, BucketNames.SEARCH_SMART -> stringResource(R.string.no_search_results) to stringResource(R.string.empty_search_sub)
                    null -> stringResource(R.string.empty_photos_title) to stringResource(R.string.empty_photos_sub)
                    else -> stringResource(R.string.empty_album_title) to stringResource(R.string.empty_album_sub, bucketName)
                }
                PhotonEmptyState(
                    icon = emptyIcon,
                    title = title,
                    subtitle = subtitle,
                    modifier = Modifier.fillMaxSize(),
                    action = null,
                )
            }

            // ── One UI 9 Sticky Glass Date Capsule (references/06 §7) ─────────
            OneUiStickyDateCapsule(
                visible = showDateBadge && stickyDateVisible && isScrolledAway && !isSelectionMode && !isFastScrolling,
                dateText = stickyDateText,
                hazeState = hazeState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = OneUiDimens.TopPillTopOffset + 6.dp),
            )

            // ── One UI 9 Go-to-Top 40dp Glass Circle (references/06 §6) ───────
            val goToTopBottomOffset = if (!isLargeScreen && isMainTab) {
                OneUiDimens.BottomNavOffset + OneUiDimens.BottomNavHeight + 8.dp
            } else {
                24.dp
            }
            OneUiGoToTop(
                visible = isScrolledAway && !isSelectionMode && !isFastScrolling && !isGridEmpty.value,
                icon = OneUiIcons.painter(OneUiIcons.GoToTop),
                hazeState = hazeState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = goToTopBottomOffset),
                onClick = {
                    if (bucketName == BucketNames.VIDEOS) {
                        viewModel.triggerVideosScrollToTop()
                    } else {
                        viewModel.triggerPhotosScrollToTop()
                    }
                },
            )

            // Full-screen Memory Reel Viewer
            val activeGroup = activeMemoryReelGroup
            if (activeGroup != null) {
                MemoryReelViewer(
                    group = activeGroup,
                    favoriteIds = favoriteIds,
                    onToggleFavorite = { id -> viewModel.toggleFavorite(id) },
                    onOpenPhotoDetail = { mediaId ->
                        activeMemoryReelGroup = null
                        onPhotoClick(mediaId, null, null)
                    },
                    onDismiss = { activeMemoryReelGroup = null },
                    stripMetadataFlow = viewModel.settingsRepository.stripMetadataOnShareFlow,
                )
            }
        }
    }
}

private fun enrichTimelineHeadersWithLocation(
    items: List<NativeTimelineItem>,
    placeNameByMediaId: Map<Long, String>,
    todayLabel: String,
    yesterdayLabel: String,
): List<NativeTimelineItem> {
    val result = ArrayList<NativeTimelineItem>(items.size)
    var i = 0
    while (i < items.size) {
        val item = items[i]
        if (item is NativeTimelineItem.Header) {
            val counts = HashMap<String, Int>()
            var j = i + 1
            while (j < items.size && items[j] is NativeTimelineItem.Media) {
                val media = items[j] as NativeTimelineItem.Media
                val place = media.id.toLongOrNull()?.let { placeNameByMediaId[it] }
                if (!place.isNullOrBlank()) {
                    counts[place] = (counts[place] ?: 0) + 1
                }
                j++
            }
            val topPlace = counts.maxByOrNull { it.value }?.key
            val localizedDate = when (item.title) {
                "Today" -> todayLabel
                "Yesterday" -> yesterdayLabel
                else -> item.title
            }
            val finalTitle = if (topPlace != null && !localizedDate.contains(topPlace)) {
                "$localizedDate   $topPlace"
            } else {
                item.title
            }
            result.add(if (finalTitle == item.title) item else item.copy(title = finalTitle))
        } else {
            result.add(item)
        }
        i++
    }
    return result
}

private fun findDateLabelForIndex(items: List<NativeTimelineItem>, index: Int): String? {
    if (items.isEmpty()) return null
    val clamped = index.coerceIn(0, items.lastIndex)
    for (i in clamped downTo 0) {
        val item = items[i]
        if (item is NativeTimelineItem.Header) {
            return item.title
        }
    }
    val item = items[clamped]
    return if (item is NativeTimelineItem.Media && item.dateAdded > 0L) {
        GalleryViewModel.formatGroupHeader(item.dateAdded)
    } else {
        null
    }
}

@Composable
private fun OneUiStickyDateCapsule(
    visible: Boolean,
    dateText: String?,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible && !dateText.isNullOrBlank(),
        enter = fadeIn(tween(OneUiDuration.Short, easing = OneUiEasing.Default)),
        exit = fadeOut(tween(OneUiDuration.Default, easing = LinearEasing)),
        modifier = modifier,
    ) {
        val rawDate = dateText ?: ""
        val displayDate = when (rawDate) {
            "Today" -> stringResource(R.string.today)
            "Yesterday" -> stringResource(R.string.yesterday)
            else -> rawDate
        }
        Box(
            modifier = Modifier
                .oneUiGlass(hazeState, CircleShape)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = displayDate,
                style = OneUi.type.sectionLabel.copy(fontWeight = FontWeight.SemiBold),
                color = OneUi.colors.onSurface,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun BoxScope.EditorialMosaicGridHost(
    viewModel: GalleryViewModel,
    bucketName: String?,
    selectedFilterIndex: Int,
    sortOrder: SortOrder,
    viewMode: ViewMode,
    albumMediaFilter: AlbumMediaFilter,
    gridCellsCount: Int,
    onGridCountChange: (Int) -> Unit,
    isSelectionMode: Boolean,
    selectedUris: StableUriSet,
    onPhotoClick: (mediaId: String, bucketName: String?, query: String?) -> Unit,
    thumbnailCornerRadius: Float,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    contentPadding: PaddingValues,
    shouldShowMemoriesHeader: Boolean,
    totalMediaCount: Int,
    isRefreshing: Boolean,
    showFastScroller: Boolean,
    showDateBadge: Boolean,
    headerContent: (@Composable () -> Unit)?,
    onScrolledAwayChanged: (Boolean) -> Unit,
    onDateBadgeChanged: (Boolean, String?) -> Unit,
    onLoadStateChanged: (isEmpty: Boolean, isNotLoading: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lazyGridState = key(bucketName) {
        val savedPosition = remember(bucketName) { viewModel.getSavedGridScrollPosition(bucketName) }
        rememberLazyGridState(
            initialFirstVisibleItemIndex = savedPosition.first,
            initialFirstVisibleItemScrollOffset = savedPosition.second,
        )
    }

    val pagedMedia = viewModel.pagedMedia.collectAsLazyPagingItems()

    var previousFilter by rememberSaveable { mutableIntStateOf(selectedFilterIndex) }
    var previousBucket by rememberSaveable { mutableStateOf(bucketName) }
    var previousSortOrder by rememberSaveable { mutableStateOf(sortOrder) }
    var previousViewMode by rememberSaveable { mutableStateOf(viewMode) }
    var previousAlbumFilter by rememberSaveable { mutableStateOf(albumMediaFilter) }

    LaunchedEffect(selectedFilterIndex, bucketName, sortOrder, viewMode, albumMediaFilter) {
        if (previousFilter != selectedFilterIndex || previousBucket != bucketName || previousSortOrder != sortOrder || previousViewMode != viewMode || previousAlbumFilter != albumMediaFilter) {
            previousFilter = selectedFilterIndex
            previousBucket = bucketName
            previousSortOrder = sortOrder
            previousViewMode = viewMode
            previousAlbumFilter = albumMediaFilter
            viewModel.resetGridScrollPosition(bucketName)
            lazyGridState.scrollToItem(0, 0)
        }
    }

    LaunchedEffect(viewModel, bucketName) {
        if (bucketName == BucketNames.VIDEOS) {
            viewModel.videosScrollToTopTrigger.collect {
                lazyGridState.animateScrollToItem(0, 0)
            }
        } else {
            viewModel.photosScrollToTopTrigger.collect {
                lazyGridState.animateScrollToItem(0, 0)
            }
        }
    }

    LaunchedEffect(lazyGridState) {
        snapshotFlow {
            lazyGridState.firstVisibleItemIndex > 0 || lazyGridState.firstVisibleItemScrollOffset > 32
        }
            .distinctUntilChanged()
            .collect { scrolled ->
                onScrolledAwayChanged(scrolled)
            }
    }

    LaunchedEffect(lazyGridState, bucketName) {
        snapshotFlow { lazyGridState.isScrollInProgress }
            .distinctUntilChanged()
            .drop(1)
            .collect { inProgress ->
                if (!inProgress) {
                    viewModel.saveGridScrollPosition(
                        bucketName,
                        lazyGridState.firstVisibleItemIndex,
                        lazyGridState.firstVisibleItemScrollOffset,
                    )
                }
            }
    }

    LaunchedEffect(bucketName) {
        val count = snapshotFlow { pagedMedia.itemCount }.first { it > 0 }
        val (savedIndex, savedOffset) = viewModel.getSavedGridScrollPosition(bucketName)
        if (savedIndex > 0 && count > savedIndex && lazyGridState.firstVisibleItemIndex == 0) {
            lazyGridState.scrollToItem(savedIndex, savedOffset)
        }
    }

    LaunchedEffect(isRefreshing) {
        if (!isRefreshing) {
            val (savedIndex, savedOffset) = viewModel.getSavedGridScrollPosition(bucketName)
            if (savedIndex > 0 && pagedMedia.itemCount > savedIndex) {
                lazyGridState.scrollToItem(savedIndex, savedOffset)
            }
        }
    }

    LaunchedEffect(pagedMedia) {
        snapshotFlow {
            (pagedMedia.itemCount == 0) to (pagedMedia.loadState.refresh is LoadState.NotLoading)
        }
            .distinctUntilChanged()
            .collect { (empty, notLoading) ->
                onLoadStateChanged(empty, notLoading)
            }
    }

    LaunchedEffect(lazyGridState, showDateBadge) {
        if (!showDateBadge) {
            onDateBadgeChanged(false, null)
            return@LaunchedEffect
        }
        var cachedDateSeconds = -1L
        var cachedDateString = ""
        var badgeVisible = false

        @OptIn(FlowPreview::class)
        snapshotFlow { lazyGridState.firstVisibleItemIndex to lazyGridState.isScrollInProgress }
            .debounce(40L)
            .collectLatest { (index, inProgress) ->
                var emittedDate: String? = null
                val atTop = index <= 0 && !lazyGridState.canScrollBackward
                if (!atTop && index in 0 until pagedMedia.itemCount) {
                    val listItem = pagedMedia.peek(index)
                    val dateStr = when (listItem) {
                        is GalleryListItem.Header -> listItem.title
                        is GalleryListItem.Item -> {
                            val seconds = listItem.galleryItem.dateAdded
                            if (seconds > 0) {
                                val dayStart = (seconds / 86400) * 86400
                                if (dayStart != cachedDateSeconds) {
                                    cachedDateSeconds = dayStart
                                    cachedDateString = GalleryViewModel.formatGroupHeader(seconds)
                                }
                                cachedDateString
                            } else {
                                null
                            }
                        }
                        null -> null
                    }
                    if (!dateStr.isNullOrBlank()) {
                        emittedDate = dateStr
                    }
                }
                if (atTop) {
                    badgeVisible = false
                    onDateBadgeChanged(false, null)
                } else if (inProgress) {
                    if (emittedDate != null) {
                        badgeVisible = true
                        onDateBadgeChanged(true, emittedDate)
                    }
                } else if (badgeVisible) {
                    if (emittedDate != null) onDateBadgeChanged(true, emittedDate)
                    delay(1000L)
                    badgeVisible = false
                    onDateBadgeChanged(false, null)
                }
            }
    }

    val onMosaicMediaClick = remember(viewModel, bucketName, onPhotoClick, lazyGridState) {
        { item: GalleryItem ->
            if (viewModel.isSelectionMode.value) {
                viewModel.toggleSelection(item.uri.toString())
            } else {
                viewModel.saveGridScrollPosition(
                    bucketName,
                    lazyGridState.firstVisibleItemIndex,
                    lazyGridState.firstVisibleItemScrollOffset,
                )
                viewModel.setInitialDetailItem(item, bucketName)
                val query = if (bucketName == BucketNames.SEARCH_TEXT || bucketName == BucketNames.SEARCH_SMART) {
                    viewModel.searchQuery.value
                } else {
                    null
                }
                onPhotoClick(item.id, bucketName, query)
            }
        }
    }

    PhotonGrid(
        pagedMedia = pagedMedia,
        lazyGridState = lazyGridState,
        gridCellsCount = gridCellsCount,
        onGridCountChange = onGridCountChange,
        isSelectionMode = isSelectionMode,
        selectedUris = selectedUris,
        onMediaClick = onMosaicMediaClick,
        viewMode = viewMode,
        thumbnailCornerRadius = thumbnailCornerRadius,
        sharedTransitionScope = sharedTransitionScope,
        animatedVisibilityScope = animatedVisibilityScope,
        viewModel = viewModel,
        modifier = modifier,
        contentPadding = contentPadding,
        timelineLayoutMode = TimelineLayoutMode.EDITORIAL_MOSAIC,
        showMatchBadge = (bucketName == BucketNames.SEARCH_TEXT || bucketName == BucketNames.SEARCH_SMART),
        headerContent = headerContent,
    )

    if (showFastScroller) {
        FastScroller(
            lazyGridState = lazyGridState,
            pagedMedia = pagedMedia,
            headerOffset = if (shouldShowMemoriesHeader) 1 else 0,
            gridCellsCount = gridCellsCount,
            totalMediaCount = totalMediaCount,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                ),
        )
    }
}

fun formatDuration(millis: Long?): String {
    if (millis == null || millis <= 0) return ""
    val totalSeconds = millis / 1000
    val seconds = totalSeconds % 60
    val minutes = (totalSeconds / 60) % 60
    val hours = totalSeconds / 3600
    return if (hours > 0) {
        val s = if (seconds < 10) "0$seconds" else "$seconds"
        val m = if (minutes < 10) "0$minutes" else "$minutes"
        "$hours:$m:$s"
    } else {
        val s = if (seconds < 10) "0$seconds" else "$seconds"
        "$minutes:$s"
    }
}

@Composable
fun FastScroller(
    lazyGridState: LazyGridState,
    pagedMedia: LazyPagingItems<GalleryListItem>,
    modifier: Modifier = Modifier,
    headerOffset: Int = 0,
    gridCellsCount: Int = 3,
    totalMediaCount: Int = 0,
) {
    if (pagedMedia.itemCount < 50 && totalMediaCount < 50) return

    var sampledHeaderRatio by remember { mutableFloatStateOf(0.06f) }
    var hasSampledHeaders by remember { mutableStateOf(false) }

    val loadedCount = pagedMedia.itemCount
    if (!hasSampledHeaders && loadedCount >= 40) {
        val sampleSize = minOf(loadedCount, 150)
        var headers = 0
        for (i in 0 until sampleSize) {
            val item = if (i in 0 until loadedCount) pagedMedia.peek(i) else null
            if (item is GalleryListItem.Header) headers++
        }
        sampledHeaderRatio = (headers.toFloat() / sampleSize.toFloat()).coerceIn(0.02f, 0.25f)
        hasSampledHeaders = true
    }

    val totalEstimatedItems = remember(totalMediaCount, sampledHeaderRatio, loadedCount > 0) {
        val baseCount = if (totalMediaCount > 0) totalMediaCount else maxOf(loadedCount, 1)
        val estimatedHeaders = (baseCount.toFloat() * sampledHeaderRatio).toInt().coerceAtLeast(0)
        maxOf(baseCount + estimatedHeaders + headerOffset, loadedCount)
    }

    val todayLabel = stringResource(R.string.today)
    val yesterdayLabel = stringResource(R.string.yesterday)
    ExpressiveScrollBar(
        gridState = lazyGridState,
        totalItemsCount = totalEstimatedItems,
        labelProvider = { index ->
            val adjusted = (index - headerOffset).coerceAtLeast(0)
            if (adjusted in 0 until pagedMedia.itemCount) {
                val raw = when (val item = pagedMedia.peek(adjusted)) {
                    is GalleryListItem.Header -> item.title
                    is GalleryListItem.Item -> GalleryViewModel.formatGroupHeader(item.galleryItem.dateAdded)
                    null -> null
                }
                when (raw) {
                    "Today" -> todayLabel
                    "Yesterday" -> yesterdayLabel
                    else -> raw
                }
            } else {
                null
            }
        },
        modifier = modifier,
    )
}

/**
 * Samsung Gallery One UI 9 album collage hero banner (matching `tab_album_detail.png`):
 * Full-width horizontal photo strip with soft dark bottom scrim, centered bold album title,
 * and muted image/video count subtitle.
 */
@Composable
private fun AlbumCollageHeroHeader(
    title: String,
    imageCount: Int,
    videoCount: Int,
    coverUris: List<String>,
) {
    val context = LocalContext.current
    val c = OneUi.colors
    val subtitle = buildList {
        if (imageCount > 0) add(if (imageCount == 1) "1 image" else "$imageCount images")
        if (videoCount > 0) add(if (videoCount == 1) "1 video" else "$videoCount videos")
    }.joinToString("  ")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .background(c.surfaceContainer),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            coverUris.take(4).forEach { uriStr ->
                coil3.compose.AsyncImage(
                    model = android.net.Uri.parse(uriStr),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.12f),
                        0.45f to Color.Black.copy(alpha = 0.25f),
                        1f to Color.Black.copy(alpha = 0.68f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = OneUi.type.toolbarTitle.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
                color = OneUiGray.G01,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                    color = OneUiGray.G01.copy(alpha = 0.88f),
                    maxLines = 1,
                )
            }
        }
    }
}
