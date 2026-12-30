@file:OptIn(
    ExperimentalSharedTransitionApi::class,
    ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.inferno.gallery.ui

import android.net.Uri
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.inferno.gallery.R
import com.inferno.gallery.data.BucketNames
import com.inferno.gallery.data.MemoryDayGroup
import com.inferno.gallery.data.db.BucketInfo
import com.inferno.gallery.data.db.PersonEntity
import com.inferno.gallery.ui.components.MemoryReelViewer
import com.inferno.gallery.ui.components.localizedMemoryDate
import com.inferno.gallery.ui.components.localizedMemoryTitle
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiListRow
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.utils.rememberExistingFile
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Samsung One UI 9 Collections screen (measured against Galaxy S25 Ultra & Galaxy Tab):
 * - Subtle lilac-to-mint pastel top haze (light) / deep slate haze (dark) over neutral canvas.
 * - Vertical feed with 20sp Bold section headers + `>` chevron actions:
 *   Stories/Memories -> Screenshots & Quick Filters -> People -> Places/Locations map + city cards
 *   -> Documents -> Shot types -> Grouped 26dp Utilities & Tools cards.
 */
@Composable
fun CollectionsScreen(
    modifier: Modifier = Modifier,
    sharedTransitionScope: androidx.compose.animation.SharedTransitionScope? = null,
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
    onCreateCollage: (List<String>) -> Unit = {},
    onCreateStitch: (List<String>) -> Unit = {},
    onOpenEditor: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val c = OneUi.colors

    // ── People & Pets ──
    val peopleViewModel: com.inferno.gallery.ui.people.PeopleViewModel = run {
        var cur: Any? = LocalContext.current
        while (cur is android.content.ContextWrapper) {
            if (cur is androidx.lifecycle.ViewModelStoreOwner) break
            cur = cur.baseContext
        }
        val owner = cur as? androidx.lifecycle.ViewModelStoreOwner
        if (owner != null) {
            androidx.lifecycle.viewmodel.compose.viewModel(viewModelStoreOwner = owner)
        } else {
            androidx.lifecycle.viewmodel.compose.viewModel()
        }
    }
    val people by peopleViewModel.allPersons.collectAsState()
    val geotaggedMedia by viewModel.geotaggedMedia.collectAsState()

    LaunchedEffect(Unit) {
        peopleViewModel.refreshSiPeople()
        viewModel.loadGeotaggedMedia()
    }

    // ── Memories / Stories ──
    val memories by viewModel.onThisDayMemories.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    var activeMemoryReelGroup by remember { mutableStateOf<MemoryDayGroup?>(null) }

    BackHandler(enabled = activeMemoryReelGroup != null) {
        activeMemoryReelGroup = null
    }

    // ── Places, Documents, Capture Modes, Utilities ──
    val placesClusters by viewModel.placesClusters.collectAsState()
    val placeNameByMediaId by viewModel.placeNameByMediaId.collectAsState()
    val documentBuckets by viewModel.documentBuckets.collectAsState()
    val mediaTypeBuckets by viewModel.mediaTypeBuckets.collectAsState()
    val favoriteItems by viewModel.favoriteMedia.collectAsState()
    val trashCount by viewModel.trashCount.collectAsState()
    val vaultItemCount by viewModel.vaultItemCount.collectAsState()
    val videoCount by viewModel.videoCount.collectAsState()
    val albums by viewModel.allAlbums.collectAsState()
    val reclaimableCleanupBytes by viewModel.totalCleanupReclaimableBytes.collectAsState()

    val screenshotsCount = remember(albums) {
        albums.firstOrNull { it.bucketName.equals("Screenshots", ignoreCase = true) }?.itemCount
            ?: albums.filter { it.bucketName.contains("Screenshot", ignoreCase = true) }.sumOf { it.itemCount }
    }

    // ── Action Launchers ──
    val selectAtLeastTwoToast = stringResource(R.string.toast_select_at_least_two_photos)
    val pickCollageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 9)
    ) { uris ->
        if (uris.size >= 2) {
            onCreateCollage(uris.map { it.toString() })
        } else if (uris.size == 1) {
            Toast.makeText(context, selectAtLeastTwoToast, Toast.LENGTH_SHORT).show()
        }
    }

    val pickStitchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.size >= 2) {
            onCreateStitch(uris.map { it.toString() })
        } else if (uris.size == 1) {
            Toast.makeText(context, selectAtLeastTwoToast, Toast.LENGTH_SHORT).show()
        }
    }

    val pickEditorLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onOpenEditor(uri.toString())
        }
    }

    val lazyListState = rememberLazyListState()

    LaunchedEffect(viewModel) {
        viewModel.collectionsScrollToTopTrigger.collect {
            lazyListState.animateScrollToItem(0, 0)
        }
    }

    LaunchedEffect(lazyListState) {
        snapshotFlow {
            lazyListState.firstVisibleItemIndex > 0 || lazyListState.firstVisibleItemScrollOffset > 32
        }
            .distinctUntilChanged()
            .collect { isScrolled ->
                viewModel.setTopBarCollapsed(isScrolled)
            }
    }

    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val pullToRefreshState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(c.background)
    ) {
        val isMedium = maxWidth >= 600.dp
        val isExpanded = maxWidth >= 840.dp
        val sideMargin = if (isMedium) 16.dp else OneUiDimens.PageMargin
        val minBottomClear = if (isMedium) {
            navBottom + 24.dp
        } else {
            navBottom + OneUiDimens.BottomNavHeight + OneUiDimens.BottomNavOffset + 16.dp
        }
        val effectiveBottomPadding = maxOf(contentPadding.calculateBottomPadding(), minBottomClear) + 16.dp

        // Subtle One UI Collections atmospheric lilac-to-mint top haze (light) / deep slate haze (dark)
        CollectionsAtmosphereHaze(
            isDark = c.isDark,
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .align(Alignment.TopCenter)
        )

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
            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(
                    top = contentPadding.calculateTopPadding() + 4.dp,
                    bottom = effectiveBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(22.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // ── 1. Memories / Stories Section ──
                item(key = "section_stories") {
                    CollectionsStoriesSection(
                        memories = memories,
                        isTablet = isMedium,
                        sideMargin = sideMargin,
                        onOpenMemory = { group -> activeMemoryReelGroup = group },
                        onOpenFavorites = { onAlbumClick("Favorites") }
                    )
                }

                // ── 2. Screenshots & Quick Filters Section ──
                item(key = "section_screenshots_filters") {
                    CollectionsQuickFiltersSection(
                        isTablet = isMedium,
                        sideMargin = sideMargin,
                        screenshotsCount = screenshotsCount,
                        favoritesCount = favoriteItems.size,
                        videosCount = videoCount,
                        documentBuckets = documentBuckets,
                        onAlbumClick = onAlbumClick
                    )
                }

                // ── 3. People and pets Section (Samsung Gallery tab_collections.png) ──
                item(key = "section_people") {
                    CollectionsPeopleSection(
                        people = people,
                        isTablet = isMedium,
                        sideMargin = sideMargin,
                        onHeaderClick = onNavigateToPeople,
                        onPersonClick = onPersonClick
                    )
                }

                // ── 4. Places / Locations Section (26dp real map card + 86×104dp city cards) ──
                item(key = "section_locations") {
                    CollectionsLocationsSection(
                        placesClusters = placesClusters,
                        geotaggedMedia = geotaggedMedia,
                        placeNameByMediaId = placeNameByMediaId,
                        isTablet = isMedium,
                        sideMargin = sideMargin,
                        onHeaderClick = {
                            if (placesClusters.isNotEmpty()) onNavigateToPlacesList() else onNavigateToPhotoMap()
                        },
                        onMapClick = onNavigateToPhotoMap,
                        onPlaceClick = { cluster ->
                            val target = if (cluster.bucketName.startsWith("place:")) {
                                cluster.bucketName
                            } else {
                                "place:${cluster.bucketName}"
                            }
                            onAlbumClick(target)
                        }
                    )
                }

                // ── 5. Documents Section (86×104dp portrait cards) ──
                if (documentBuckets.isNotEmpty()) {
                    item(key = "section_documents") {
                        CollectionsDocumentsSection(
                            documentBuckets = documentBuckets,
                            sideMargin = sideMargin,
                            onAlbumClick = onAlbumClick
                        )
                    }
                }

                // ── 6. Shot Types / Capture Modes Section ──
                if (mediaTypeBuckets.isNotEmpty()) {
                    item(key = "section_capture_modes") {
                        CollectionsCaptureModesSection(
                            mediaTypeBuckets = mediaTypeBuckets,
                            sideMargin = sideMargin,
                            onAlbumClick = onAlbumClick
                        )
                    }
                }

                // ── 7. Utilities & Tools Grouped 26dp One UI Cards ──
                item(key = "section_utilities_tools") {
                    val usePinText = stringResource(R.string.auth_use_pin)
                    val openVaultWithAuth: () -> Unit = {
                        val activity = context as? androidx.fragment.app.FragmentActivity
                        if (activity != null && viewModel.vaultAuthManager.isPinConfigured(activity) &&
                            viewModel.vaultAuthManager.canAuthenticateWithBiometrics(activity)
                        ) {
                            viewModel.vaultAuthManager.authenticate(
                                activity = activity,
                                negativeButtonText = usePinText,
                                onSuccess = onNavigateToVault,
                                onNegativeButton = onNavigateToVault,
                                onFailure = { onNavigateToVault() }
                            )
                        } else {
                            onNavigateToVault()
                        }
                    }

                    CollectionsUtilitiesAndToolsSection(
                        isExpanded = isExpanded,
                        sideMargin = sideMargin,
                        reclaimableBytes = reclaimableCleanupBytes,
                        vaultItemCount = vaultItemCount,
                        trashCount = trashCount,
                        onDuplicateCleaner = onNavigateToDuplicateCleaner,
                        onVault = openVaultWithAuth,
                        onCollage = {
                            pickCollageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onStitch = {
                            pickStitchLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onEditor = {
                            pickEditorLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onTrash = { onAlbumClick("Trash") }
                    )
                }
            }
        }

        // Full-screen Memory Reel Viewer when a story card is tapped
        val activeGroup = activeMemoryReelGroup
        if (activeGroup != null) {
            MemoryReelViewer(
                group = activeGroup,
                favoriteIds = favoriteIds,
                onToggleFavorite = { id -> viewModel.toggleFavorite(id) },
                onOpenPhotoDetail = { _ -> activeMemoryReelGroup = null },
                onDismiss = { activeMemoryReelGroup = null },
                stripMetadataFlow = viewModel.settingsRepository.stripMetadataOnShareFlow
            )
        }
    }
}

// ── Subtle One UI Lilac-to-Mint Top Atmosphere Haze ──────────────────────────

@Composable
private fun CollectionsAtmosphereHaze(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        if (!isDark) {
            // Soft lilac top-left wash fading smoothly into #F3F3F5
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF8A5CFF).copy(alpha = 0.08f),
                        Color(0xFF2FC6F5).copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.22f, h * 0.14f),
                    radius = maxOf(w, h) * 0.78f
                )
            )
            // Soft mint-cyan top-right wash
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF25B871).copy(alpha = 0.06f),
                        Color(0xFF2FC6F5).copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.85f, h * 0.24f),
                    radius = maxOf(w, h) * 0.68f
                )
            )
        } else {
            // Deep subtle slate-indigo haze over true black #010102
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF3E6BFF).copy(alpha = 0.11f),
                        Color(0xFF197E70).copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.30f, h * 0.12f),
                    radius = maxOf(w, h) * 0.82f
                )
            )
        }
    }
}

// ── One UI Collections Section Header (20sp Bold + `>` chevron) ──────────────

@Composable
private fun CollectionsSectionHeader(
    title: String,
    sideMargin: androidx.compose.ui.unit.Dp,
    onClick: (() -> Unit)? = null
) {
    val c = OneUi.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sideMargin + 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = OneUi.type.toolbarTitle,
            color = c.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onClick != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.ChevronRight),
                    contentDescription = title,
                    tint = c.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

// ── 1. Stories / Memories Section ────────────────────────────────────────────

@Composable
private fun CollectionsStoriesSection(
    memories: List<MemoryDayGroup>,
    isTablet: Boolean,
    sideMargin: androidx.compose.ui.unit.Dp,
    onOpenMemory: (MemoryDayGroup) -> Unit,
    onOpenFavorites: () -> Unit
) {
    val c = OneUi.colors
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CollectionsSectionHeader(
            title = "Stories",
            sideMargin = sideMargin,
            onClick = memories.firstOrNull()?.let { first -> { onOpenMemory(first) } }
        )

        if (memories.isEmpty()) {
            // Compact One UI ambient card when no On-This-Day memories exist yet
            OneUiCardGroup(modifier = Modifier.padding(horizontal = sideMargin)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .recoilClickable(RecoilKind.Card, OneUiShapes.Card, onClick = onOpenFavorites)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(c.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.SparkleAi),
                            contentDescription = null,
                            tint = c.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.memories_recent_highlights),
                            style = OneUi.type.listPrimary.copy(fontWeight = FontWeight.SemiBold),
                            color = c.onSurface
                        )
                        Text(
                            text = stringResource(R.string.album_favorites),
                            style = OneUi.type.listSecondary,
                            color = c.onSurfaceVariant
                        )
                    }
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.ChevronRight),
                        contentDescription = null,
                        tint = c.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else if (isTablet) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = sideMargin),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(memories.indices.toList(), key = { idx -> memories[idx].key }) { idx ->
                    val group = memories[idx]
                    if (idx == 0) {
                        StoryHeroCard(
                            group = group,
                            totalStories = memories.size,
                            onClick = { onOpenMemory(group) },
                            modifier = Modifier
                                .width(340.dp)
                                .height(224.dp)
                        )
                    } else {
                        StoryPortraitCard(
                            group = group,
                            showNewBadge = idx == 1,
                            onClick = { onOpenMemory(group) },
                            modifier = Modifier
                                .width(176.dp)
                                .height(224.dp)
                        )
                    }
                }
            }
        } else {
            // Phone layout matching phone_collections_top.png: Hero 26dp card + 2-up portrait story cards
            val hero = memories.first()
            StoryHeroCard(
                group = hero,
                totalStories = memories.size,
                onClick = { onOpenMemory(hero) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sideMargin)
                    .height(238.dp)
            )

            val secondary = memories.drop(1)
            if (secondary.size == 1) {
                StoryPortraitCard(
                    group = secondary.first(),
                    showNewBadge = false,
                    onClick = { onOpenMemory(secondary.first()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sideMargin)
                        .height(196.dp)
                )
            } else if (secondary.size == 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = sideMargin),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StoryPortraitCard(
                        group = secondary[0],
                        showNewBadge = false,
                        onClick = { onOpenMemory(secondary[0]) },
                        modifier = Modifier
                            .weight(1f)
                            .height(198.dp)
                    )
                    StoryPortraitCard(
                        group = secondary[1],
                        showNewBadge = true,
                        onClick = { onOpenMemory(secondary[1]) },
                        modifier = Modifier
                            .weight(1f)
                            .height(198.dp)
                    )
                }
            } else if (secondary.size > 2) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = sideMargin),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(secondary.indices.toList(), key = { idx -> secondary[idx].key }) { idx ->
                        val group = secondary[idx]
                        StoryPortraitCard(
                            group = group,
                            showNewBadge = idx == 1,
                            onClick = { onOpenMemory(group) },
                            modifier = Modifier
                                .width(172.dp)
                                .height(198.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryHeroCard(
    group: MemoryDayGroup,
    totalStories: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val c = OneUi.colors
    val title = localizedMemoryTitle(group)
    val date = localizedMemoryDate(group)
    val imageRequest = remember(group.coverItem.uri) {
        ImageRequest.Builder(context)
            .data(if (group.coverItem.localExists) group.coverItem.resolvedUri else group.coverItem.uri)
            .size(900, 640)
            .crossfade(true)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    Box(
        modifier = modifier
            .clip(OneUiShapes.Card)
            .background(c.surfaceContainer)
            .recoilClickable(RecoilKind.Card, OneUiShapes.Card, onClick = onClick)
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.25f),
                        1f to Color.Black.copy(alpha = 0.72f)
                    )
                )
        )

        // Orange NEW capsule top-right (matching phone_collections_top.png)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
                .clip(CircleShape)
                .background(c.warning)
                .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = "NEW",
                style = OneUi.type.caption.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
                color = OneUiGray.G01
            )
        }

        // Bottom info + glass count pills
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = OneUi.type.subpageTitle.copy(fontSize = 21.sp, fontWeight = FontWeight.Bold),
                    color = OneUiGray.G01,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (date.isNotBlank()) {
                    Text(
                        text = date,
                        style = OneUi.type.listSecondary,
                        color = OneUiGray.G01.copy(alpha = 0.88f),
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.38f))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = stringResource(R.string.media_count_multiple, group.items.size),
                        style = OneUi.type.caption.copy(fontWeight = FontWeight.Medium),
                        color = OneUiGray.G01
                    )
                }
                if (totalStories > 1) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.38f))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "1 / $totalStories",
                            style = OneUi.type.caption.copy(fontWeight = FontWeight.Medium),
                            color = OneUiGray.G01
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryPortraitCard(
    group: MemoryDayGroup,
    showNewBadge: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val c = OneUi.colors
    val title = localizedMemoryTitle(group)
    val date = localizedMemoryDate(group)
    val imageRequest = remember(group.coverItem.uri) {
        ImageRequest.Builder(context)
            .data(if (group.coverItem.localExists) group.coverItem.resolvedUri else group.coverItem.uri)
            .size(560, 720)
            .crossfade(true)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    Box(
        modifier = modifier
            .clip(OneUiShapes.Card)
            .background(c.surfaceContainer)
            .recoilClickable(RecoilKind.Card, OneUiShapes.Card, onClick = onClick)
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.72f)
                    )
                )
        )

        if (showNewBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(c.warning)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "NEW",
                    style = OneUi.type.caption.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = OneUiGray.G01
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = OneUi.type.body.copy(fontWeight = FontWeight.SemiBold),
                color = OneUiGray.G01,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (date.isNotBlank()) {
                Text(
                    text = date,
                    style = OneUi.type.caption,
                    color = OneUiGray.G01.copy(alpha = 0.84f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ── 2. Screenshots & Quick Filters Tinted 26dp Container ─────────────────────

private data class QuickFilterChipItem(
    val label: String,
    @DrawableRes val iconRes: Int,
    val onClick: () -> Unit
)

@Composable
private fun CollectionsQuickFiltersSection(
    isTablet: Boolean,
    sideMargin: androidx.compose.ui.unit.Dp,
    screenshotsCount: Int,
    favoritesCount: Int,
    videosCount: Int,
    documentBuckets: List<AlbumBucket>,
    onAlbumClick: (String) -> Unit
) {
    val c = OneUi.colors
    val allLabel = stringResource(R.string.filter_all_media)
    val screenshotsLabel = stringResource(R.string.album_screenshots)
    val favoritesLabel = stringResource(R.string.album_favorites)
    val videosLabel = stringResource(R.string.album_videos)

    val chips = mutableListOf(
        QuickFilterChipItem(allLabel, OneUiIcons.Pictures) { onAlbumClick("All") },
        QuickFilterChipItem(
            if (screenshotsCount > 0) "$screenshotsLabel · $screenshotsCount" else screenshotsLabel,
            OneUiIcons.ScreenCapture
        ) { onAlbumClick("Screenshots") },
        QuickFilterChipItem(
            if (favoritesCount > 0) "$favoritesLabel · $favoritesCount" else favoritesLabel,
            OneUiIcons.Favorite
        ) { onAlbumClick("Favorites") },
        QuickFilterChipItem(
            if (videosCount > 0) "$videosLabel · $videosCount" else videosLabel,
            OneUiIcons.Video
        ) { onAlbumClick("Videos") }
    )

    documentBuckets.take(4).forEach { doc ->
        val label = localizedDocumentName(doc.bucketName)
        chips.add(QuickFilterChipItem(label, documentIconRes(doc.bucketName)) { onAlbumClick(doc.bucketName) })
    }

    val tintedBrush = if (c.isDark) {
        Brush.horizontalGradient(
            listOf(
                c.surface,
                Color(0xFF3E6BFF).copy(alpha = 0.08f),
                c.surface
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                Color(0xFF8A5CFF).copy(alpha = 0.08f),
                Color(0xFF2FC6F5).copy(alpha = 0.09f),
                Color(0xFF25B871).copy(alpha = 0.08f)
            )
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CollectionsSectionHeader(
            title = screenshotsLabel,
            sideMargin = sideMargin,
            onClick = { onAlbumClick("Screenshots") }
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = sideMargin)
                .clip(OneUiShapes.Card)
                .background(c.surface.copy(alpha = if (c.isDark) 1f else 0.72f))
                .background(tintedBrush)
                .padding(14.dp)
        ) {
            if (isTablet) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(chips, key = { it.label }) { item ->
                        CollectionsFilterChip(item = item)
                    }
                }
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    chips.forEach { item ->
                        CollectionsFilterChip(item = item)
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionsFilterChip(item: QuickFilterChipItem) {
    val c = OneUi.colors
    val chipBg = if (c.isDark) OneUiGray.G90 else OneUiGray.G01
    Row(
        modifier = Modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(chipBg)
            .recoilClickable(RecoilKind.Button, CircleShape, onClick = item.onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(item.iconRes), // ONEUI-FALLBACK: quick_filter_chip
            contentDescription = null,
            tint = c.onSurface,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = item.label,
            style = OneUi.type.chip,
            color = c.onSurface,
            maxLines = 1
        )
    }
}

// ── 3. People Section (86×104dp portrait cards) ──────────────────────────────

@Composable
private fun CollectionsPeopleSection(
    people: List<PersonEntity>,
    isTablet: Boolean,
    sideMargin: androidx.compose.ui.unit.Dp,
    onHeaderClick: () -> Unit,
    onPersonClick: (String) -> Unit
) {
    val c = OneUi.colors
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CollectionsSectionHeader(
            title = "People and pets",
            sideMargin = sideMargin,
            onClick = onHeaderClick
        )

        if (people.isEmpty()) {
            OneUiCardGroup(modifier = Modifier.padding(horizontal = sideMargin)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .recoilClickable(RecoilKind.Card, OneUiShapes.Card, onClick = onHeaderClick)
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(c.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.People),
                            contentDescription = null,
                            tint = c.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.people_title),
                            style = OneUi.type.listPrimary.copy(fontWeight = FontWeight.SemiBold),
                            color = c.onSurface
                        )
                        Text(
                            text = stringResource(R.string.collections_people_empty_sub),
                            style = OneUi.type.listSecondary,
                            color = c.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = sideMargin),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(people.take(24), key = { "person_${it.id}" }) { person ->
                    PersonPortraitCard(
                        person = person,
                        isTablet = isTablet,
                        onClick = { onPersonClick(person.id.toString()) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonPortraitCard(
    person: PersonEntity,
    isTablet: Boolean = false,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val c = OneUi.colors
    val cardShape = RoundedCornerShape(20.dp)
    val rawPath = person.coverCropPath
    val isContentOrFileUri = rawPath != null && (rawPath.startsWith("content://") || rawPath.startsWith("file://"))
    val localFile = if (!isContentOrFileUri) rememberExistingFile(rawPath) else null
    val imageData: Any? = when {
        isContentOrFileUri -> Uri.parse(rawPath)
        localFile != null -> localFile
        else -> null
    }

    val displayName = person.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.person_fallback)

    Box(
        modifier = Modifier
            .size(
                width = if (isTablet) 108.dp else 86.dp,
                height = if (isTablet) 132.dp else 104.dp
            )
            .clip(cardShape)
            .background(c.surfaceContainer)
            .recoilClickable(RecoilKind.Card, cardShape, onClick = onClick)
    ) {
        if (imageData != null) {
            val request = remember(imageData) {
                ImageRequest.Builder(context)
                    .data(imageData)
                    .size(280, 340)
                    .crossfade(true)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.68f)
                        )
                    )
            )
            Text(
                text = displayName,
                style = OneUi.type.caption.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = OneUiGray.G01,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 7.dp)
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.People),
                    contentDescription = displayName,
                    tint = c.onSurfaceVariant,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = displayName,
                style = OneUi.type.caption.copy(fontWeight = FontWeight.Medium),
                color = c.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 7.dp)
            )
        }
    }
}

// ── 4. Places / Locations Section (26dp map card + 86×104dp city cards) ──────

@Composable
private fun CollectionsLocationsSection(
    placesClusters: List<BucketInfo>,
    geotaggedMedia: List<GalleryItem>,
    placeNameByMediaId: Map<Long, String>,
    isTablet: Boolean,
    sideMargin: androidx.compose.ui.unit.Dp,
    onHeaderClick: () -> Unit,
    onMapClick: () -> Unit,
    onPlaceClick: (BucketInfo) -> Unit
) {
    // Keep map center, pin thumbnail, and pin city name 100% synchronized to the same place.
    val resolvedPin = remember(placesClusters, geotaggedMedia, placeNameByMediaId) {
        val validGeo = geotaggedMedia.filter { it.latitude != null && it.longitude != null }
        val geoByUri = validGeo.associateBy { it.uri.toString() }
        val geoByResolvedUri = validGeo.associateBy { it.resolvedUri.toString() }

        // 1. Prefer the primary cluster (e.g. top city) if we have exact GPS coordinates for it
        val matchedPair = placesClusters.firstNotNullOfOrNull { cluster ->
            val match = geoByUri[cluster.representativeUri]
                ?: geoByResolvedUri[cluster.representativeUri]
                ?: validGeo.firstOrNull { item ->
                    item.id.toLongOrNull()?.let { placeNameByMediaId[it] }
                        ?.equals(cluster.bucketName, ignoreCase = true) == true
                }
            if (match != null) cluster to match else null
        }

        if (matchedPair != null) {
            val (cluster, item) = matchedPair
            Triple(
                item,
                cluster.bucketName,
                cluster.representativeUri.takeIf { it.isNotBlank() } ?: item.resolvedUri.toString()
            )
        } else {
            // 2. Fallback to the newest geotagged photo together with its own place name & thumbnail
            val newestGeo = validGeo.firstOrNull()
            val newestLabel = newestGeo?.id?.toLongOrNull()?.let { placeNameByMediaId[it] }
            Triple(
                newestGeo,
                newestLabel,
                newestGeo?.resolvedUri?.toString()
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CollectionsSectionHeader(
            title = "Locations",
            sideMargin = sideMargin,
            onClick = onHeaderClick
        )

        // 26dp rounded real OSM map preview card with photo pin marker
        OneUiMapPreviewCard(
            pinGeoItem = resolvedPin.first,
            pinLabel = resolvedPin.second,
            pinImageUri = resolvedPin.third,
            placesCount = placesClusters.size,
            onClick = onMapClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = sideMargin)
                .height(if (isTablet) 220.dp else 196.dp)
        )

        // Horizontal 86×104dp city portrait cards
        if (placesClusters.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = sideMargin),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(placesClusters.take(20), key = { "place_${it.bucketName}" }) { cluster ->
                    PortraitCategoryCard(
                        title = cluster.bucketName,
                        imageUri = Uri.parse(cluster.representativeUri),
                        fallbackIconRes = OneUiIcons.Location,
                        onClick = { onPlaceClick(cluster) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OneUiMapPreviewCard(
    pinGeoItem: GalleryItem?,
    pinLabel: String?,
    pinImageUri: String?,
    placesCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val c = OneUi.colors
    val mapBg = if (c.isDark) OneUiGray.G95 else OneUiGray.G01
    val hasExactGeo = pinGeoItem?.latitude != null && pinGeoItem.longitude != null
    val lat = pinGeoItem?.latitude ?: 45.0
    val lon = pinGeoItem?.longitude ?: 10.0

    Box(
        modifier = modifier
            .clip(OneUiShapes.Card)
            .background(mapBg)
    ) {
        val mapViewRef = remember { mutableStateOf<org.osmdroid.views.MapView?>(null) }
        androidx.compose.runtime.DisposableEffect(Unit) {
            onDispose {
                runCatching {
                    mapViewRef.value?.onPause()
                    mapViewRef.value?.onDetach()
                }
                mapViewRef.value = null
            }
        }
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { ctx ->
                runCatching {
                    org.osmdroid.config.Configuration.getInstance().apply {
                        userAgentValue = ctx.packageName
                        osmdroidBasePath = ctx.cacheDir
                        osmdroidTileCache = java.io.File(ctx.cacheDir, "osmdroid")
                        tileDownloadThreads = 6
                    }
                }
                val esriTileSource = object : org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase(
                    if (c.isDark) "Esri_Dark_Gray" else "Esri_World_Street",
                    0,
                    if (c.isDark) 16 else 19,
                    256,
                    "",
                    arrayOf(
                        if (c.isDark) {
                            "https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Base/MapServer/tile/"
                        } else {
                            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"
                        }
                    )
                ) {
                    override fun getTileURLString(pMapTileIndex: Long): String {
                        val z = org.osmdroid.util.MapTileIndex.getZoom(pMapTileIndex)
                        val y = org.osmdroid.util.MapTileIndex.getY(pMapTileIndex)
                        val x = org.osmdroid.util.MapTileIndex.getX(pMapTileIndex)
                        return "$baseUrl$z/$y/$x"
                    }
                }
                org.osmdroid.views.MapView(ctx).apply {
                    setTileSource(esriTileSource)
                    setMultiTouchControls(false)
                    isTilesScaledToDpi = true
                    zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
                    isClickable = false
                    isFocusable = false
                    isEnabled = false
                    val z = if (hasExactGeo) 13.0 else 4.0
                    controller.setZoom(z)
                    controller.setCenter(org.osmdroid.util.GeoPoint(lat, lon))
                    tag = Triple(lat, lon, z)
                    onResume()
                    mapViewRef.value = this
                }
            },
            update = { mv ->
                val z = if (hasExactGeo) 13.0 else 4.0
                val target = Triple(lat, lon, z)
                if (mv.tag != target) {
                    mv.tag = target
                    mv.controller.setZoom(z)
                    mv.controller.setCenter(org.osmdroid.util.GeoPoint(lat, lon))
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        if (c.isDark) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
            )
        }

        // Transparent tap interceptor so map card clicks open full PhotoMapScreen cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .recoilClickable(RecoilKind.Card, OneUiShapes.Card, onClick = onClick)
        )

        // Centered photo pin marker
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(OneUiShapes.TileSmall)
                    .background(c.accent)
                    .padding(3.dp)
                    .clip(OneUiShapes.Thumb)
                    .background(c.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                if (!pinImageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = remember(pinImageUri) {
                            ImageRequest.Builder(context)
                                .data(Uri.parse(pinImageUri))
                                .size(220)
                                .crossfade(true)
                                .build()
                        },
                        contentDescription = pinLabel ?: stringResource(R.string.explore_map),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Map),
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.surface.copy(alpha = 0.92f))
                    .border(0.5.dp, c.divider, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = pinLabel ?: stringResource(R.string.explore_map),
                    style = OneUi.type.chip.copy(fontWeight = FontWeight.SemiBold),
                    color = c.onSurface,
                    maxLines = 1
                )
            }
        }

        // Subtle place count badge top-end
        if (placesCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(c.surface.copy(alpha = 0.90f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (placesCount == 1) {
                        stringResource(R.string.collections_places_count_one)
                    } else {
                        stringResource(R.string.collections_places_count_many, placesCount)
                    },
                    style = OneUi.type.caption.copy(fontWeight = FontWeight.Medium),
                    color = c.onSurfaceVariant
                )
            }
        }
    }
}

// ── 5. Documents Section ─────────────────────────────────────────────────────

@Composable
private fun CollectionsDocumentsSection(
    documentBuckets: List<AlbumBucket>,
    sideMargin: androidx.compose.ui.unit.Dp,
    onAlbumClick: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CollectionsSectionHeader(
            title = stringResource(R.string.section_documents),
            sideMargin = sideMargin,
            onClick = documentBuckets.firstOrNull()?.let { first -> { onAlbumClick(first.bucketName) } }
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = sideMargin),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(documentBuckets, key = { "doc_${it.bucketName}" }) { doc ->
                PortraitCategoryCard(
                    title = localizedDocumentName(doc.bucketName),
                    imageUri = doc.coverUri.takeIf { it != Uri.EMPTY },
                    fallbackIconRes = documentIconRes(doc.bucketName),
                    onClick = { onAlbumClick(doc.bucketName) }
                )
            }
        }
    }
}

// ── 6. Capture Modes / Shot Types Section ────────────────────────────────────

@Composable
private fun CollectionsCaptureModesSection(
    mediaTypeBuckets: List<AlbumBucket>,
    sideMargin: androidx.compose.ui.unit.Dp,
    onAlbumClick: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CollectionsSectionHeader(
            title = stringResource(R.string.section_capture_modes),
            sideMargin = sideMargin,
            onClick = mediaTypeBuckets.firstOrNull()?.let { first -> { onAlbumClick(first.bucketName) } }
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = sideMargin),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(mediaTypeBuckets, key = { "mode_${it.bucketName}" }) { mediaType ->
                PortraitCategoryCard(
                    title = localizedMediaTypeName(mediaType.bucketName),
                    imageUri = mediaType.coverUri.takeIf { it != Uri.EMPTY },
                    fallbackIconRes = mediaTypeIconRes(mediaType.bucketName),
                    onClick = { onAlbumClick(mediaType.bucketName) }
                )
            }
        }
    }
}

// ── Shared 86×104dp One UI Portrait Category Card ────────────────────────────

@Composable
private fun PortraitCategoryCard(
    title: String,
    imageUri: Uri?,
    @DrawableRes fallbackIconRes: Int,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val c = OneUi.colors
    val cardShape = RoundedCornerShape(20.dp)

    Box(
        modifier = Modifier
            .size(width = 86.dp, height = 104.dp)
            .clip(cardShape)
            .background(c.surface)
            .recoilClickable(RecoilKind.Card, cardShape, onClick = onClick)
    ) {
        if (imageUri != null && imageUri != Uri.EMPTY) {
            AsyncImage(
                model = remember(imageUri) {
                    ImageRequest.Builder(context)
                        .data(imageUri)
                        .size(280, 340)
                        .crossfade(true)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build()
                },
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.70f)
                        )
                    )
            )
            Text(
                text = title,
                style = OneUi.type.caption.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = OneUiGray.G01,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 7.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 16.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(c.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(fallbackIconRes), // ONEUI-FALLBACK: category_icon
                    contentDescription = title,
                    tint = c.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = title,
                style = OneUi.type.caption.copy(fontWeight = FontWeight.Medium),
                color = c.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            )
        }
    }
}

// ── 7. Compact One UI Quick Tools Capsule Strip (Samsung Gallery style) ──────

@Composable
private fun CollectionsUtilitiesAndToolsSection(
    isExpanded: Boolean,
    sideMargin: androidx.compose.ui.unit.Dp,
    reclaimableBytes: Long,
    vaultItemCount: Int,
    trashCount: Int,
    onDuplicateCleaner: () -> Unit,
    onVault: () -> Unit,
    onCollage: () -> Unit,
    onStitch: () -> Unit,
    onEditor: () -> Unit,
    onTrash: () -> Unit
) {
    val context = LocalContext.current
    val formattedFreeSize = remember(reclaimableBytes) {
        if (reclaimableBytes > 0L) Formatter.formatShortFileSize(context, reclaimableBytes) else ""
    }
    val cleanLabel = if (formattedFreeSize.isNotEmpty()) {
        "${stringResource(R.string.utility_clean_up)} · $formattedFreeSize"
    } else {
        stringResource(R.string.utility_clean_up)
    }
    val trashLabel = if (trashCount > 0) {
        "${stringResource(R.string.album_trash)} · $trashCount"
    } else {
        stringResource(R.string.album_trash)
    }
    val vaultLabel = if (vaultItemCount > 0) {
        "${stringResource(R.string.album_vault)} · $vaultItemCount"
    } else {
        stringResource(R.string.album_vault)
    }

    val toolChips = listOf(
        QuickFilterChipItem(cleanLabel, OneUiIcons.Clean, onDuplicateCleaner),
        QuickFilterChipItem(vaultLabel, OneUiIcons.Lock, onVault),
        QuickFilterChipItem(trashLabel, OneUiIcons.Delete, onTrash),
        QuickFilterChipItem(stringResource(R.string.action_collage), R.drawable.ic_ms_dashboard, onCollage),
        QuickFilterChipItem(stringResource(R.string.action_stitch), R.drawable.ic_ms_merge, onStitch),
        QuickFilterChipItem(stringResource(R.string.action_edit), OneUiIcons.Edit, onEditor),
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = sideMargin),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            toolChips.forEach { chip ->
                CollectionsFilterChip(item = chip)
            }
        }
    }
}

@Composable
private fun localizedDocumentName(bucketName: String): String = when (bucketName) {
    BucketNames.DOC_BOOKS_MAGAZINES -> stringResource(R.string.doc_books_magazines)
    BucketNames.DOC_EVENTS -> stringResource(R.string.doc_events)
    BucketNames.DOC_IDS -> stringResource(R.string.doc_ids)
    BucketNames.DOC_NOTES -> stringResource(R.string.doc_notes)
    BucketNames.DOC_PAYMENTS -> stringResource(R.string.doc_payments)
    BucketNames.DOC_RECEIPTS -> stringResource(R.string.doc_receipts)
    BucketNames.DOC_SOCIAL -> stringResource(R.string.doc_social)
    else -> stringResource(R.string.doc_documents)
}

@DrawableRes
private fun documentIconRes(bucketName: String): Int = when (bucketName) {
    BucketNames.DOC_BOOKS_MAGAZINES -> R.drawable.ic_ms_menu_book
    BucketNames.DOC_EVENTS -> R.drawable.ic_ms_confirmation_number
    BucketNames.DOC_IDS -> R.drawable.ic_ms_badge
    BucketNames.DOC_NOTES -> R.drawable.ic_ms_edit_note
    BucketNames.DOC_PAYMENTS -> R.drawable.ic_ms_payments
    BucketNames.DOC_RECEIPTS -> R.drawable.ic_ms_receipt_long
    BucketNames.DOC_SOCIAL -> R.drawable.ic_ms_share
    else -> R.drawable.ic_ms_description
}

@Composable
private fun localizedMediaTypeName(bucketName: String): String = when (bucketName) {
    BucketNames.MEDIA_TYPE_RAW -> stringResource(R.string.mode_raw)
    BucketNames.MEDIA_TYPE_PANORAMAS -> stringResource(R.string.mode_panoramas)
    BucketNames.MEDIA_TYPE_SLOW_MO -> stringResource(R.string.mode_slow_mo)
    BucketNames.MEDIA_TYPE_ANIMATIONS -> stringResource(R.string.mode_animations)
    BucketNames.MEDIA_TYPE_NIGHT -> stringResource(R.string.mode_night)
    BucketNames.MEDIA_TYPE_PHOTO_SPHERE -> stringResource(R.string.mode_photo_sphere)
    BucketNames.MEDIA_TYPE_PORTRAIT -> stringResource(R.string.mode_portrait)
    BucketNames.MEDIA_TYPE_MACRO -> stringResource(R.string.mode_macro)
    BucketNames.MEDIA_TYPE_TIMELAPSE -> stringResource(R.string.mode_timelapse)
    BucketNames.MEDIA_TYPE_MOTION_PHOTOS -> stringResource(R.string.mode_motion_photos)
    BucketNames.MEDIA_TYPE_BURSTS -> stringResource(R.string.mode_bursts)
    BucketNames.MEDIA_TYPE_ULTRA_HDR -> stringResource(R.string.mode_ultra_hdr)
    BucketNames.MEDIA_TYPE_SELFIES -> stringResource(R.string.mode_selfies)
    BucketNames.MEDIA_TYPE_STICKERS -> stringResource(R.string.mode_stickers)
    else -> stringResource(R.string.nav_photos)
}

@DrawableRes
private fun mediaTypeIconRes(bucketName: String): Int = when (bucketName) {
    BucketNames.MEDIA_TYPE_RAW -> R.drawable.ic_ms_photo_camera
    BucketNames.MEDIA_TYPE_PANORAMAS -> R.drawable.ic_ms_aspect_ratio
    BucketNames.MEDIA_TYPE_SLOW_MO -> R.drawable.ic_ms_schedule
    BucketNames.MEDIA_TYPE_ANIMATIONS -> R.drawable.ic_ms_auto_fix_high
    BucketNames.MEDIA_TYPE_NIGHT -> R.drawable.ic_ms_wb_twilight
    BucketNames.MEDIA_TYPE_PHOTO_SPHERE -> R.drawable.ic_ms_vrpano
    BucketNames.MEDIA_TYPE_PORTRAIT -> R.drawable.ic_ms_person
    BucketNames.MEDIA_TYPE_MACRO -> R.drawable.ic_ms_filter_vintage
    BucketNames.MEDIA_TYPE_TIMELAPSE -> R.drawable.ic_ms_timelapse
    BucketNames.MEDIA_TYPE_MOTION_PHOTOS -> R.drawable.ic_ms_motion_photos_on
    BucketNames.MEDIA_TYPE_BURSTS -> R.drawable.ic_ms_burst_mode
    BucketNames.MEDIA_TYPE_ULTRA_HDR -> R.drawable.ic_ms_hdr_on
    BucketNames.MEDIA_TYPE_SELFIES -> R.drawable.ic_ms_face
    BucketNames.MEDIA_TYPE_STICKERS -> R.drawable.ic_ms_auto_fix_high
    else -> R.drawable.ic_ms_image
}
