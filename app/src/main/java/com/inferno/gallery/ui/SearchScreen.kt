package com.inferno.gallery.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.inferno.gallery.R
import com.inferno.gallery.data.db.PersonEntity
import com.inferno.gallery.data.si.SiConnectionState
import com.inferno.gallery.data.si.SiStatus
import com.inferno.gallery.data.si.SystemIntelligenceClient
import com.inferno.gallery.ui.components.ActiveSearchFilterStrip
import com.inferno.gallery.ui.components.SearchFilterSheetPage
import com.inferno.gallery.ui.components.SearchFiltersSheet
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiBottomEdgeVeil
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiChip
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGoToTop
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiSectionLabel
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiSuggestionCard
import com.inferno.gallery.ui.oneui.OneUiTextButton
import com.inferno.gallery.ui.oneui.OneUiTopEdgeVeil
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.oneUiGlass
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.people.PersonAvatarImage
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalSharedTransitionApi::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun SearchScreen(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onPhotoClick: (String, String?, String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GalleryViewModel = viewModel(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onAlbumClick: (String) -> Unit = {},
    onPersonClick: (Long) -> Unit = {},
    onOpenSmartSearchSettings: () -> Unit = {},
    onBack: (() -> Unit)? = null,
) {
    val c = OneUi.colors
    val context = LocalContext.current
    val requestNotificationPermission =
        com.inferno.gallery.ui.components.rememberNotificationPermissionRequest()
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val handleBack: () -> Unit = {
        if (onBack != null) onBack() else backDispatcher?.onBackPressed()
    }

    val query by viewModel.searchQuery.collectAsState()
    val searchFilters by viewModel.searchFilters.collectAsState()
    val availablePeople by viewModel.availableSearchPeople.collectAsState()
    val availableAlbums by viewModel.allAlbums.collectAsState()
    val availableLocations by viewModel.availableSearchLocations.collectAsState()
    val recentSearches by viewModel.recentSearches.collectAsState()
    val ftsResults by viewModel.ftsSearchResults.collectAsState()
    val smartResults by viewModel.smartSearchResults.collectAsState()
    val matchingAlbums by viewModel.matchingAlbums.collectAsState()
    val matchingPeople by viewModel.matchingPeople.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val smartSearchStatus by viewModel.smartSearchStatus.collectAsState()
    val useSystemIntelligence by viewModel.useSystemIntelligence.collectAsState()
    val siStatus by viewModel.siStatus.collectAsState()

    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()

    var siPromptDismissed by rememberSaveable { mutableStateOf(false) }

    val siPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        viewModel.refreshSystemIntelligenceStatus()
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                viewModel.submitSearch(spoken)
            }
        }
    }

    // Refresh System Intelligence connection when returning from SI settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemIntelligenceStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isQueryOrFilterActive = query.isNotBlank() || searchFilters.isActive
    val hasAnyResults = ftsResults.isNotEmpty() || smartResults.isNotEmpty() ||
        (!searchFilters.isActive && matchingAlbums.isNotEmpty()) ||
        (query.isNotBlank() && !searchFilters.isActive && matchingPeople.isNotEmpty())
    var filterSheetPage by remember { mutableStateOf<SearchFilterSheetPage?>(null) }

    val hazeState = remember { HazeState() }
    val resultsGridState = rememberLazyGridState()
    val showGoToTop by remember {
        derivedStateOf { isQueryOrFilterActive && hasAnyResults && resultsGridState.firstVisibleItemIndex > 6 }
    }

    val suggestionChips = remember(availableLocations, availablePeople, availableAlbums) {
        buildList {
            availableLocations.take(2).forEach { loc -> if (loc.isNotBlank()) add(loc) }
            availablePeople.mapNotNull { it.name?.takeIf { n -> n.isNotBlank() } }.take(2).forEach { add(it) }
            availableAlbums.map { it.bucketName }.filter { it.isNotBlank() && !it.equals("Camera", true) }.take(2).forEach { add(it) }
            listOf("Night scenes", "Documents", "Screenshots", "Videos", "Food").forEach { fallback ->
                if (size < 6) add(fallback)
            }
        }.distinct().take(6)
    }

    val topExternalPad = contentPadding.calculateTopPadding()
    val headerTopModifier = if (topExternalPad > 0.dp) {
        Modifier.padding(top = topExternalPad)
    } else {
        Modifier.statusBarsPadding()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.background),
    ) {
        // ── Main Content Layer (hazeSource for glass bottom search capsule & edge veils) ──
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .then(headerTopModifier)
                .padding(top = OneUiDimens.ToolbarHeight),
        ) {
            // Active metadata filter chips strip
            AnimatedVisibility(
                visible = searchFilters.isActive,
                enter = expandVertically(tween(OneUiDuration.Default, easing = OneUiEasing.Default)) + fadeIn(tween(OneUiDuration.Short)),
                exit = shrinkVertically(tween(OneUiDuration.Short, easing = OneUiEasing.Exit)) + fadeOut(tween(OneUiDuration.Short)),
            ) {
                ActiveSearchFilterStrip(
                    filters = searchFilters,
                    availablePeople = availablePeople,
                    onOpenSheet = { page ->
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        filterSheetPage = page
                    },
                    onUpdateFilters = { transform -> viewModel.updateSearchFilters(transform) },
                    onClearAll = { viewModel.clearSearchFilters() },
                )
            }

            // Subtle progress indicator when refining results
            AnimatedVisibility(visible = isSearching && isQueryOrFilterActive && hasAnyResults) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 2.dp)
                        .height(2.dp),
                    color = c.accent,
                    trackColor = c.surfaceContainer,
                    strokeCap = StrokeCap.Round,
                )
            }

            // Results vs Empty State
            AnimatedContent(
                targetState = Triple(!isQueryOrFilterActive, isSearching && !hasAnyResults, hasAnyResults),
                transitionSpec = {
                    (fadeIn(tween(OneUiDuration.Default, easing = OneUiEasing.Default)) +
                        scaleIn(tween(OneUiDuration.Default, easing = OneUiEasing.Default), initialScale = 0.97f))
                        .togetherWith(
                            fadeOut(tween(OneUiDuration.Short)) +
                                scaleOut(tween(OneUiDuration.Short), targetScale = 0.97f),
                        )
                },
                label = "searchContentTransition",
                modifier = Modifier.fillMaxSize(),
            ) { (isEmptyQueryAndFilters, searchingEmpty, hasResults) ->
                when {
                    isEmptyQueryAndFilters -> EmptySearchState(
                        suggestionChips = suggestionChips,
                        recentSearches = recentSearches,
                        topPeople = matchingPeople,
                        smartSearchStatus = smartSearchStatus,
                        useSystemIntelligence = useSystemIntelligence,
                        siStatus = siStatus,
                        siPromptDismissed = siPromptDismissed,
                        onDismissSiPrompt = { siPromptDismissed = true },
                        onRequestSiPermission = {
                            siPermissionLauncher.launch(SystemIntelligenceClient.PERMISSION_ACCESS_INDEXED_FILES)
                        },
                        onOpenSiSettings = {
                            SystemIntelligenceClient.openSystemIntelligenceSettings(context)
                        },
                        onSuggestionClick = { suggestion ->
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            viewModel.submitSearch(suggestion)
                        },
                        onPersonClick = onPersonClick,
                        onRecentSearchClick = { recent ->
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            viewModel.submitSearch(recent)
                        },
                        onRemoveRecentSearch = { recent ->
                            viewModel.removeRecentSearch(recent)
                        },
                        onOpenSmartSearchSettings = onOpenSmartSearchSettings,
                        onStartIndexing = {
                            requestNotificationPermission()
                            viewModel.startSmartSearchIndexing()
                        },
                        viewModel = viewModel,
                    )

                    searchingEmpty -> SearchingState()

                    !hasResults -> NoResultsState(
                        query = query,
                        activeFilterCount = searchFilters.activeCount,
                        smartSearchStatus = smartSearchStatus,
                        useSystemIntelligence = useSystemIntelligence,
                        siStatus = siStatus,
                        onClear = {
                            viewModel.updateSearchQuery("")
                            viewModel.clearSearchFilters()
                        },
                        onOpenSmartSearchSettings = onOpenSmartSearchSettings,
                        onStartIndexing = {
                            requestNotificationPermission()
                            viewModel.startSmartSearchIndexing()
                        },
                    )

                    else -> SearchResultsList(
                        lazyGridState = resultsGridState,
                        ftsResults = ftsResults,
                        smartResults = smartResults,
                        matchingAlbums = if (searchFilters.isActive) emptyList() else matchingAlbums,
                        matchingPeople = if (searchFilters.isActive) emptyList() else matchingPeople,
                        activeFilterCount = searchFilters.activeCount,
                        smartSearchStatus = smartSearchStatus,
                        useSystemIntelligence = useSystemIntelligence,
                        siStatus = siStatus,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        onPhotoClick = onPhotoClick,
                        onAlbumClick = onAlbumClick,
                        onPersonClick = onPersonClick,
                        onOpenSmartSearchSettings = onOpenSmartSearchSettings,
                        onStartIndexing = {
                            requestNotificationPermission()
                            viewModel.startSmartSearchIndexing()
                        },
                        query = query,
                        viewModel = viewModel,
                    )
                }
            }
        }

        // ── Top & Bottom Progressive Edge Veils ──
        OneUiTopEdgeVeil(hazeState, Modifier.align(Alignment.TopCenter))
        OneUiBottomEdgeVeil(hazeState, Modifier.align(Alignment.BottomCenter))

        // ── Clean 64dp One UI Sub-page Top Bar (matches sg_03_search.png & phone_search.png) ──
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .then(headerTopModifier)
                .height(OneUiDimens.ToolbarHeight)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = handleBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Back),
                    contentDescription = stringResource(R.string.cd_back),
                    tint = c.onSurface,
                    modifier = Modifier.size(OneUiDimens.IconSize),
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Matches Samsung Gallery (`sg_03_search.png`): blank title when browsing suggestions; title appears with results
            if (isQueryOrFilterActive) {
                Text(
                    text = "Search results",
                    style = OneUi.type.subpageTitle,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            // Subtle System Intelligence NPU status chip when connected & viewing results
            if (isQueryOrFilterActive && useSystemIntelligence && siStatus.isConnected) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.surface)
                        .border(1.dp, Color(0xFF8A5CFF).copy(alpha = 0.28f), CircleShape)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onOpenSmartSearchSettings)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.SparkleAi),
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "System Intelligence",
                        style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                        color = c.onSurface,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            // Filter button (shown when active or searching; on empty search filters live in bottom pill ⋮ like sg_03_search.png)
            if (searchFilters.activeCount > 0) {
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(c.accent)
                        .recoilClickable(RecoilKind.Button, CircleShape) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            filterSheetPage = SearchFilterSheetPage.MAIN
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Filter),
                        contentDescription = stringResource(R.string.cd_filters),
                        tint = OneUiGray.G01,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "${searchFilters.activeCount}",
                        style = OneUi.type.caption.copy(fontWeight = FontWeight.Bold),
                        color = OneUiGray.G01,
                    )
                }
            } else if (isQueryOrFilterActive) {
                Box(
                    modifier = Modifier
                        .size(OneUiDimens.ActionSlot)
                        .recoilClickable(RecoilKind.Button, CircleShape) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            filterSheetPage = SearchFilterSheetPage.MAIN
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Filter),
                        contentDescription = stringResource(R.string.cd_filters),
                        tint = c.onSurface,
                        modifier = Modifier.size(OneUiDimens.IconSize),
                    )
                }
            }
        }

        // ── Bottom Stack: OneUiGoToTop + Thumb-Zone Iridescent Search Capsule ──
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OneUiGoToTop(
                visible = showGoToTop,
                icon = OneUiIcons.painter(OneUiIcons.GoToTop),
                hazeState = hazeState,
                modifier = Modifier.padding(bottom = 10.dp),
                onClick = { coroutineScope.launch { resultsGridState.animateScrollToItem(0) } },
            )

            ThumbZoneSearchCapsule(
                query = query,
                hazeState = hazeState,
                onQueryChange = { viewModel.updateSearchQuery(it) },
                onSubmit = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    if (query.isNotBlank()) viewModel.submitSearch(query)
                },
                onClear = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.updateSearchQuery("")
                },
                onVoiceSearch = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "What are you looking for?")
                    }
                    runCatching { voiceSearchLauncher.launch(intent) }.onFailure {
                        Toast.makeText(context, "Voice search unavailable", Toast.LENGTH_SHORT).show()
                    }
                },
                onOpenFilters = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    filterSheetPage = SearchFilterSheetPage.MAIN
                },
            )
        }
    }

    filterSheetPage?.let { initialPage ->
        SearchFiltersSheet(
            initialPage = initialPage,
            filters = searchFilters,
            availablePeople = availablePeople,
            availableAlbums = availableAlbums,
            availableLocations = availableLocations,
            onUpdateFilters = { transform -> viewModel.updateSearchFilters(transform) },
            onClearAll = { viewModel.clearSearchFilters() },
            onDismiss = { filterSheetPage = null },
        )
    }
}

/**
 * Thumb-zone bottom floating Search capsule matching Samsung Gallery One UI 9 (`phone_search.png`):
 * 52dp tall, 22dp side margins, CircleShape (radius 999), glass fill + subtle lilac→cyan iridescent AI border.
 */
@Composable
private fun ThumbZoneSearchCapsule(
    query: String,
    hazeState: HazeState,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onVoiceSearch: () -> Unit,
    onOpenFilters: () -> Unit,
) {
    val c = OneUi.colors
    val focusRequester = remember { FocusRequester() }
    val aiGradient = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF8A5CFF),
                Color(0xFF3E6BFF),
                Color(0xFF2FC6F5),
            ),
        )
    }
    val aiSoftWash = remember(c.isDark) {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF8A5CFF).copy(alpha = if (c.isDark) 0.14f else 0.08f),
                Color(0xFF3E6BFF).copy(alpha = if (c.isDark) 0.10f else 0.05f),
                Color(0xFF2FC6F5).copy(alpha = if (c.isDark) 0.14f else 0.09f),
            ),
        )
    }

    Row(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .padding(horizontal = 22.dp)
            .height(52.dp)
            .oneUiGlass(hazeState, CircleShape)
            .background(aiSoftWash, CircleShape)
            .border(width = 1.5.dp, brush = aiGradient, shape = CircleShape)
            .padding(start = 18.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
            textStyle = OneUi.type.listPrimary.copy(color = c.onSurface),
            cursorBrush = SolidColor(c.accent),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "What are you looking for?",
                            style = OneUi.type.listPrimary.copy(
                                fontWeight = FontWeight.Medium,
                                brush = aiGradient,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
            },
        )

        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Close),
                    contentDescription = stringResource(R.string.cd_clear_search),
                    tint = c.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onVoiceSearch),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.SparkleAi),
                    contentDescription = "Voice search",
                    tint = c.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onOpenFilters),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.MoreVert),
                    contentDescription = stringResource(R.string.cd_filters),
                    tint = c.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptySearchState(
    suggestionChips: List<String>,
    recentSearches: List<String>,
    topPeople: List<PersonEntity>,
    smartSearchStatus: SmartSearchStatus,
    useSystemIntelligence: Boolean,
    siStatus: SiStatus,
    siPromptDismissed: Boolean,
    onDismissSiPrompt: () -> Unit,
    onRequestSiPermission: () -> Unit,
    onOpenSiSettings: () -> Unit,
    onSuggestionClick: (String) -> Unit,
    onPersonClick: (Long) -> Unit,
    onRecentSearchClick: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onOpenSmartSearchSettings: () -> Unit,
    onStartIndexing: () -> Unit,
    viewModel: GalleryViewModel,
) {
    val c = OneUi.colors
    val haptic = LocalHapticFeedback.current
    val isSearchAiBannerDismissed by viewModel.isSearchAiBannerDismissed.collectAsState()
    val mediaTypeBuckets by viewModel.mediaTypeBuckets.collectAsState()
    val videoCount by viewModel.videoCount.collectAsState()
    val allAlbums by viewModel.allAlbums.collectAsState()
    val screenshotsCount = remember(allAlbums) {
        allAlbums.firstOrNull { it.bucketName.equals("Screenshots", ignoreCase = true) }?.itemCount ?: 0
    }
    val shotTypes = remember(mediaTypeBuckets, videoCount, screenshotsCount) {
        buildList {
            mediaTypeBuckets.forEach { b ->
                if (b.itemCount > 0) {
                    val label = b.bucketName.removePrefix("mediatype:")
                        .replace("_", " ")
                        .replaceFirstChar { it.uppercase() }
                    add(Triple(label, b.itemCount, OneUiIcons.Camera))
                }
            }
            if (videoCount > 0 && none { it.first.equals("Video", ignoreCase = true) }) {
                add(Triple("Video", videoCount, OneUiIcons.Video))
            }
            if (screenshotsCount > 0 && none { it.first.equals("Screenshots", ignoreCase = true) }) {
                add(Triple("Screenshots", screenshotsCount, OneUiIcons.ScreenCapture))
            }
        }.take(9)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        // System Intelligence permission / approval prompt card
        if (useSystemIntelligence && !siPromptDismissed &&
            (siStatus.state == SiConnectionState.PERMISSION_REQUIRED || siStatus.state == SiConnectionState.APPROVAL_REQUIRED)
        ) {
            item(key = "si_connection_card") {
                val isPermission = siStatus.state == SiConnectionState.PERMISSION_REQUIRED
                OneUiSuggestionCard(
                    title = if (isPermission) "Connect System Intelligence" else "Approve Open Gallery",
                    body = if (isPermission) {
                        "Grant ACCESS_INDEXED_FILES permission for instant on-device NPU semantic & OCR search."
                    } else {
                        "Approve Open Gallery in System Intelligence Connected Apps to enable NPU search and People."
                    },
                    cta = if (isPermission) "Grant permission" else "Open System Intelligence",
                    closeIcon = OneUiIcons.painter(OneUiIcons.Close),
                    onCta = if (isPermission) onRequestSiPermission else onOpenSiSettings,
                    onDismiss = onDismissSiPrompt,
                )
            }
        } else if (!useSystemIntelligence || siStatus.state == SiConnectionState.NOT_INSTALLED) {
            if (!smartSearchStatus.modelDownloaded && !smartSearchStatus.isModelDownloading) {
                if (!isSearchAiBannerDismissed) {
                    item(key = "offline_scene_search_card") {
                        OneUiSuggestionCard(
                            title = stringResource(R.string.search_banner_not_setup_title),
                            body = stringResource(R.string.search_banner_not_setup_sub),
                            cta = stringResource(R.string.search_banner_btn_setup),
                            closeIcon = OneUiIcons.painter(OneUiIcons.Close),
                            onCta = onOpenSmartSearchSettings,
                            onDismiss = { viewModel.dismissSearchAiBanner() },
                        )
                    }
                }
            } else if (smartSearchStatus.isModelDownloading || smartSearchStatus.isIndexing ||
                (smartSearchStatus.totalCount > 0 && smartSearchStatus.indexedCount < smartSearchStatus.totalCount)
            ) {
                item(key = "semantic_status_banner") {
                    SemanticStatusBanner(
                        status = smartSearchStatus,
                        onOpenSettings = onOpenSmartSearchSettings,
                        onStartIndexing = onStartIndexing,
                    )
                }
            }
        }

        // ── "You might be looking for" wrap-flow 34dp capsule chips ──
        if (suggestionChips.isNotEmpty()) {
            item(key = "suggestions_section") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "You might be looking for",
                        style = OneUi.type.subpageTitle,
                        color = c.onSurface,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        suggestionChips.forEach { chip ->
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(CircleShape)
                                    .background(c.surface)
                                    .recoilClickable(RecoilKind.Button, CircleShape) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSuggestionClick(chip)
                                    }
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = chip,
                                    style = OneUi.type.chip,
                                    color = c.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── Samsung Gallery Shot Types 3-column 26dp Card (`sg_03_search.png`) ──
        if (shotTypes.isNotEmpty()) {
            item(key = "shot_types_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OneUiSectionLabel(text = "Shot types")
                    OneUiCardGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            shotTypes.chunked(3).forEachIndexed { rowIdx, rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    rowItems.forEach { (label, count, iconRes) ->
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(OneUiShapes.TileSmall)
                                                .recoilClickable(RecoilKind.List, OneUiShapes.TileSmall) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSuggestionClick(label)
                                                }
                                                .padding(vertical = 10.dp, horizontal = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                painter = OneUiIcons.painter(iconRes),
                                                contentDescription = null,
                                                tint = c.onSurface,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = label,
                                                style = OneUi.type.listPrimary.copy(fontSize = 14.sp),
                                                color = c.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = count.toString(),
                                                style = OneUi.type.caption.copy(fontFeatureSettings = "tnum"),
                                                color = c.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                                if (rowIdx < shotTypes.chunked(3).lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                        thickness = 0.5.dp,
                                        color = c.divider,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── Horizontal People Row (86×104dp portrait rounded cards) ──
        if (topPeople.isNotEmpty()) {
            item(key = "people_section") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OneUiSectionLabel(text = stringResource(R.string.people_title))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(topPeople, key = { it.id }) { person ->
                            PersonSearchCard(
                                person = person,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    person.name?.takeIf { it.isNotBlank() }?.let { viewModel.addRecentSearch(it) }
                                    onPersonClick(person.id)
                                },
                            )
                        }
                    }
                }
            }
        }

        // ── Recent Searches + #387AFF Clear all over flat 26dp OneUiCardGroup ──
        if (recentSearches.isNotEmpty()) {
            item(key = "recent_section") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.search_recent_title),
                            style = OneUi.type.sectionLabel,
                            color = c.onSurfaceVariant,
                        )
                        OneUiTextButton(
                            text = stringResource(R.string.action_clear_all),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.clearRecentSearches()
                            },
                        )
                    }

                    OneUiCardGroup {
                        recentSearches.forEachIndexed { index, recentQuery ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .recoilClickable(RecoilKind.List, RectangleShape) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRecentSearchClick(recentQuery)
                                        }
                                        .padding(start = 16.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(c.surfaceContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = OneUiIcons.painter(OneUiIcons.Search),
                                            contentDescription = stringResource(R.string.cd_recent),
                                            tint = c.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Text(
                                        text = recentQuery,
                                        style = OneUi.type.listPrimary,
                                        color = c.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(c.surfaceContainer)
                                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRemoveRecentSearch(recentQuery)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = OneUiIcons.painter(OneUiIcons.Close),
                                            contentDescription = stringResource(R.string.cd_remove_recent),
                                            tint = c.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                if (index < recentSearches.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 74.dp, end = 20.dp),
                                        thickness = 0.5.dp,
                                        color = c.divider,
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
}

@Composable
private fun SemanticStatusBanner(
    status: SmartSearchStatus,
    onOpenSettings: () -> Unit,
    onStartIndexing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    val haptic = LocalHapticFeedback.current
    val progress = if (status.totalCount > 0) {
        (status.indexedCount.toFloat() / status.totalCount.toFloat()).coerceIn(0f, 1f)
    } else 0f

    OneUiCardGroup(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = OneUiIcons.painter(
                            if (!status.modelDownloaded) OneUiIcons.Download else OneUiIcons.SparkleAi,
                        ),
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val title = when {
                        status.isModelDownloading -> stringResource(R.string.search_banner_downloading_title)
                        !status.modelDownloaded -> stringResource(R.string.search_banner_not_setup_title)
                        status.isIndexing -> stringResource(R.string.search_banner_indexing_title)
                        status.indexedCount == 0 -> stringResource(R.string.search_banner_unindexed_title)
                        else -> stringResource(R.string.search_banner_partial_title, status.indexedCount, status.totalCount)
                    }
                    val subtitle = when {
                        status.isModelDownloading -> stringResource(R.string.search_banner_downloading_sub, status.modelDownloadProgress)
                        !status.modelDownloaded -> stringResource(R.string.search_banner_not_setup_sub)
                        status.isIndexing -> stringResource(R.string.search_banner_indexing_sub, status.indexedCount, status.totalCount, (progress * 100).toInt())
                        status.indexedCount == 0 -> stringResource(R.string.search_banner_unindexed_sub)
                        else -> stringResource(R.string.search_banner_partial_sub, status.totalCount - status.indexedCount)
                    }
                    Text(
                        text = title,
                        style = OneUi.type.listPrimary.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        color = c.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = OneUi.type.listSecondary,
                        color = c.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (!status.isModelDownloading && !status.isIndexing) {
                    Spacer(modifier = Modifier.width(8.dp))
                    OneUiCapsuleButton(
                        text = stringResource(if (!status.modelDownloaded) R.string.search_banner_btn_setup else R.string.search_banner_btn_index),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!status.modelDownloaded) onOpenSettings() else onStartIndexing()
                        },
                    )
                }
            }

            if (status.isModelDownloading || status.isIndexing) {
                LinearProgressIndicator(
                    progress = {
                        if (status.isModelDownloading) (status.modelDownloadProgress / 100f).coerceIn(0f, 1f)
                        else progress
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = c.accent,
                    trackColor = c.surfaceContainer,
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
private fun SearchingState() {
    val c = OneUi.colors
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(36.dp),
                strokeWidth = 3.dp,
                color = c.accent,
            )
            Text(
                text = stringResource(R.string.search_in_progress),
                style = OneUi.type.body,
                color = c.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NoResultsState(
    query: String,
    activeFilterCount: Int = 0,
    smartSearchStatus: SmartSearchStatus,
    useSystemIntelligence: Boolean,
    siStatus: SiStatus,
    onClear: () -> Unit,
    onOpenSmartSearchSettings: () -> Unit,
    onStartIndexing: () -> Unit,
) {
    val c = OneUi.colors
    val siConnected = useSystemIntelligence && siStatus.isConnected
    val customSubtitle = when {
        activeFilterCount > 0 && query.isBlank() ->
            stringResource(R.string.search_empty_filters_only, activeFilterCount)
        activeFilterCount > 0 ->
            if (activeFilterCount == 1) stringResource(R.string.search_empty_query_with_filters_one, query)
            else stringResource(R.string.search_empty_query_with_filters_many, query, activeFilterCount)
        siConnected ->
            stringResource(R.string.search_no_results_subtitle)
        !smartSearchStatus.modelDownloaded ->
            stringResource(R.string.search_empty_no_model, query)
        smartSearchStatus.totalCount > 0 && smartSearchStatus.indexedCount == 0 && !smartSearchStatus.isIndexing ->
            stringResource(R.string.search_empty_not_indexed)
        smartSearchStatus.isIndexing ->
            stringResource(R.string.search_empty_still_indexing, smartSearchStatus.indexedCount, smartSearchStatus.totalCount)
        else -> stringResource(R.string.search_no_results_subtitle)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = OneUiIcons.painter(OneUiIcons.Search),
                contentDescription = null,
                tint = c.onSurfaceVariant,
                modifier = Modifier.size(56.dp),
            )
            Text(
                text = if (query.isBlank() && activeFilterCount > 0) {
                    stringResource(R.string.search_empty_no_matching_media)
                } else {
                    stringResource(R.string.search_no_results_title, query)
                },
                style = OneUi.type.subpageTitle,
                color = c.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = customSubtitle,
                style = OneUi.type.body,
                color = c.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OneUiCapsuleButton(
                    text = stringResource(R.string.search_clear_button),
                    onClick = onClear,
                )
                if (!siConnected && !smartSearchStatus.modelDownloaded && !smartSearchStatus.isModelDownloading) {
                    OneUiCapsuleButton(
                        text = stringResource(R.string.search_btn_setup_ai),
                        onClick = onOpenSmartSearchSettings,
                    )
                } else if (!siConnected && smartSearchStatus.modelDownloaded && !smartSearchStatus.isIndexing &&
                    smartSearchStatus.totalCount > 0 && smartSearchStatus.indexedCount < smartSearchStatus.totalCount
                ) {
                    OneUiCapsuleButton(
                        text = stringResource(R.string.search_btn_index_photos),
                        onClick = onStartIndexing,
                    )
                }
            }
        }
    }
}

private data class SearchFilterCategory(
    val key: String,
    val title: String,
    val count: Int,
)

private val SI_MATCH_TYPES = setOf("SI_SEMANTIC", "SI_OCR", "SI_HYBRID")

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SearchResultsList(
    lazyGridState: LazyGridState,
    ftsResults: List<GalleryItem>,
    smartResults: List<GalleryItem>,
    matchingAlbums: List<AlbumBucket>,
    matchingPeople: List<PersonEntity>,
    activeFilterCount: Int = 0,
    smartSearchStatus: SmartSearchStatus,
    useSystemIntelligence: Boolean,
    siStatus: SiStatus,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onPhotoClick: (String, String?, String?) -> Unit,
    onAlbumClick: (String) -> Unit,
    onPersonClick: (Long) -> Unit,
    onOpenSmartSearchSettings: () -> Unit,
    onStartIndexing: () -> Unit,
    query: String,
    viewModel: GalleryViewModel,
) {
    val c = OneUi.colors
    val haptic = LocalHapticFeedback.current
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val selectedUris by viewModel.selectedUris.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val isSearchAiBannerDismissed by viewModel.isSearchAiBannerDismissed.collectAsState()
    val favoriteIconVector = ImageVector.vectorResource(R.drawable.ic_ms_favorite_filled)

    var selectedFilter by remember(query, activeFilterCount) { mutableStateOf("ALL") }

    val visibleCellBounds = remember { mutableMapOf<String, androidx.compose.ui.geometry.Rect>() }
    val onCellBoundsChanged = remember {
        { key: String, rect: androidx.compose.ui.geometry.Rect ->
            visibleCellBounds[key] = rect
        }
    }
    DisposableEffect(Unit) {
        val resolver: (String) -> androidx.compose.ui.geometry.Rect? = { key -> visibleCellBounds[key] }
        com.inferno.gallery.ui.components.MediaTransitionRegistry.registerResolver(resolver)
        onDispose {
            com.inferno.gallery.ui.components.MediaTransitionRegistry.unregisterResolver(resolver)
        }
    }

    val smartResultIds = remember(smartResults) { smartResults.map { it.id }.toHashSet() }
    val onFtsClick = remember(onPhotoClick, query, viewModel, isSelectionMode) {
        { item: GalleryItem ->
            if (isSelectionMode) {
                viewModel.toggleSelection(item.uri.toString())
            } else {
                query.trim().takeIf { it.isNotBlank() }?.let { viewModel.addRecentSearch(it) }
                viewModel.setInitialDetailItem(item, com.inferno.gallery.data.BucketNames.SEARCH_TEXT)
                onPhotoClick(item.id, "search_text", query)
            }
        }
    }
    val onSmartClick = remember(onPhotoClick, query, viewModel, isSelectionMode) {
        { item: GalleryItem ->
            if (isSelectionMode) {
                viewModel.toggleSelection(item.uri.toString())
            } else {
                query.trim().takeIf { it.isNotBlank() }?.let { viewModel.addRecentSearch(it) }
                viewModel.setInitialDetailItem(item, com.inferno.gallery.data.BucketNames.SEARCH_SMART)
                onPhotoClick(item.id, "search_smart", query)
            }
        }
    }

    val onLongClickItem = remember(viewModel) {
        { item: GalleryItem ->
            viewModel.toggleSelection(item.uri.toString())
        }
    }

    val totalMatches = ftsResults.size + smartResults.size

    val ocrItems = remember(ftsResults, smartResults) {
        (ftsResults + smartResults).filter { it.matchType in setOf("OCR", "SI_OCR", "SI_HYBRID") }.distinctBy { it.id }
    }
    val nameItems = remember(ftsResults) { ftsResults.filter { it.matchType == "NAME" } }
    val formatItems = remember(ftsResults) { ftsResults.filter { it.matchType == "FORMAT" } }
    val allSemanticItems = remember(smartResults, ftsResults) {
        (smartResults + ftsResults.filter { it.matchType in setOf("SEMANTIC", "SI_SEMANTIC", "SI_HYBRID") }).distinctBy { it.id }
    }
    val albumMedia = remember(ftsResults) { ftsResults.filter { it.matchType == "ALBUM" } }
    val locItems = remember(ftsResults) { ftsResults.filter { it.matchType == "LOCATION" } }
    val dateItems = remember(ftsResults) { ftsResults.filter { it.matchType == "DATE" } }

    val ocrCount = ocrItems.size
    val nameCount = nameItems.size
    val formatCount = formatItems.size
    val semanticCount = allSemanticItems.size
    val albumCount = matchingAlbums.size + albumMedia.size
    val locationCount = locItems.size
    val dateCount = dateItems.size

    val catAllLabel = stringResource(R.string.search_cat_all)
    val catPeopleLabel = stringResource(R.string.people_title)
    val catOcrLabel = stringResource(R.string.search_cat_ocr)
    val catNameLabel = stringResource(R.string.search_cat_file_name)
    val catFormatLabel = stringResource(R.string.search_cat_format)
    val catVisualLabel = stringResource(R.string.search_cat_visual)
    val catAlbumsLabel = stringResource(R.string.search_cat_albums)
    val catLocationLabel = stringResource(R.string.search_cat_location)
    val catDateLabel = stringResource(R.string.search_cat_date)

    val categories = remember(
        ocrCount, nameCount, formatCount, semanticCount, albumCount, locationCount, dateCount,
        totalMatches, matchingAlbums.size, matchingPeople.size,
        catAllLabel, catPeopleLabel, catOcrLabel, catNameLabel, catFormatLabel,
        catVisualLabel, catAlbumsLabel, catLocationLabel, catDateLabel,
    ) {
        buildList {
            val total = totalMatches + matchingAlbums.size + matchingPeople.size
            add(SearchFilterCategory("ALL", catAllLabel, total))
            if (matchingPeople.isNotEmpty()) add(SearchFilterCategory("PEOPLE", catPeopleLabel, matchingPeople.size))
            if (ocrCount > 0) add(SearchFilterCategory("OCR", catOcrLabel, ocrCount))
            if (semanticCount > 0) add(SearchFilterCategory("SEMANTIC", catVisualLabel, semanticCount))
            if (nameCount > 0) add(SearchFilterCategory("NAME", catNameLabel, nameCount))
            if (formatCount > 0) add(SearchFilterCategory("FORMAT", catFormatLabel, formatCount))
            if (albumCount > 0) add(SearchFilterCategory("ALBUM", catAlbumsLabel, albumCount))
            if (locationCount > 0) add(SearchFilterCategory("LOCATION", catLocationLabel, locationCount))
            if (dateCount > 0) add(SearchFilterCategory("DATE", catDateLabel, dateCount))
        }
    }

    val summaryText = when (selectedFilter) {
        "ALL" -> when {
            totalMatches > 0 && matchingAlbums.isNotEmpty() -> {
                val resText = if (totalMatches == 1) stringResource(R.string.search_result_one) else stringResource(R.string.search_result_many, totalMatches)
                val albText = if (matchingAlbums.size == 1) stringResource(R.string.album_count_one) else stringResource(R.string.album_count_many, matchingAlbums.size)
                stringResource(R.string.search_summary_all_with_albums, resText, albText)
            }
            totalMatches > 0 ->
                if (totalMatches == 1) stringResource(R.string.search_result_one) else stringResource(R.string.search_result_many, totalMatches)
            matchingPeople.isNotEmpty() ->
                if (matchingPeople.size == 1) stringResource(R.string.search_person_one) else stringResource(R.string.search_person_many, matchingPeople.size)
            else ->
                if (matchingAlbums.size == 1) stringResource(R.string.album_count_one) else stringResource(R.string.album_count_many, matchingAlbums.size)
        }
        "PEOPLE" -> if (matchingPeople.size == 1) stringResource(R.string.search_person_one) else stringResource(R.string.search_person_many, matchingPeople.size)
        "OCR" -> if (ocrCount == 1) stringResource(R.string.search_match_ocr_one) else stringResource(R.string.search_match_ocr_many, ocrCount)
        "NAME" -> if (nameCount == 1) stringResource(R.string.search_match_name_one) else stringResource(R.string.search_match_name_many, nameCount)
        "FORMAT" -> if (formatCount == 1) stringResource(R.string.search_match_format_one) else stringResource(R.string.search_match_format_many, formatCount)
        "SEMANTIC" -> if (semanticCount == 1) stringResource(R.string.search_match_visual_one) else stringResource(R.string.search_match_visual_many, semanticCount)
        "ALBUM" -> if (albumCount == 1) stringResource(R.string.search_match_album_one) else stringResource(R.string.search_match_album_many, albumCount)
        "LOCATION" -> if (locationCount == 1) stringResource(R.string.search_match_location_one) else stringResource(R.string.search_match_location_many, locationCount)
        "DATE" -> if (dateCount == 1) stringResource(R.string.search_match_date_one) else stringResource(R.string.search_match_date_many, dateCount)
        else -> if (totalMatches == 1) stringResource(R.string.search_result_one) else stringResource(R.string.search_result_many, totalMatches)
    }

    val showMixedMatchBadges = categories.size > 2
    val unifiedResults = remember(ftsResults, smartResults) {
        val seen = HashSet<String>(ftsResults.size + smartResults.size)
        val merged = ArrayList<GalleryItem>(ftsResults.size + smartResults.size)
        for (item in ftsResults.take(4)) if (seen.add(item.id)) merged.add(item)
        for (item in smartResults.take(4)) if (seen.add(item.id)) merged.add(item)
        for (item in smartResults) if (seen.add(item.id)) merged.add(item)
        for (item in ftsResults) if (seen.add(item.id)) merged.add(item)
        merged
    }

    val screenWidthDp = com.inferno.gallery.ui.utils.rememberScreenWidthDp()
    val searchCols = com.inferno.gallery.ui.utils.ResponsiveLayoutHelper.adaptiveMediaGridColumns(4, screenWidthDp)
    val searchSpacing = 2.dp

    LazyVerticalGrid(
        columns = GridCells.Fixed(searchCols),
        state = lazyGridState,
        verticalArrangement = Arrangement.spacedBy(searchSpacing),
        horizontalArrangement = Arrangement.spacedBy(searchSpacing),
        contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 4.dp, bottom = 128.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(searchCols) }) {
            Text(
                text = summaryText,
                style = OneUi.type.sectionLabel,
                color = c.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        // OneUiChip horizontal filter strip
        if (activeFilterCount == 0 && categories.size > 2) {
            item(span = { GridItemSpan(searchCols) }) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                ) {
                    items(categories, key = { it.key }) { cat ->
                        OneUiChip(
                            text = "${cat.title} · ${cat.count}",
                            selected = selectedFilter == cat.key,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedFilter = cat.key
                            },
                        )
                    }
                }
            }
        }

        when (selectedFilter) {
            "ALL" -> {
                if (matchingPeople.isNotEmpty()) {
                    item(span = { GridItemSpan(searchCols) }) {
                        OneUiSectionLabel(text = stringResource(R.string.search_section_people))
                    }
                    item(span = { GridItemSpan(searchCols) }) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(matchingPeople, key = { it.id }) { person ->
                                PersonSearchCard(
                                    person = person,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        person.name?.takeIf { it.isNotBlank() }?.let { viewModel.addRecentSearch(it) }
                                        onPersonClick(person.id)
                                    },
                                )
                            }
                        }
                    }
                }

                if (matchingAlbums.isNotEmpty()) {
                    item(span = { GridItemSpan(searchCols) }) {
                        OneUiSectionLabel(text = stringResource(R.string.section_albums))
                    }
                    item(span = { GridItemSpan(searchCols) }) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(matchingAlbums, key = { it.bucketName }) { album ->
                                AlbumSearchCard(
                                    album = album,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        query.trim().takeIf { it.isNotBlank() }?.let { viewModel.addRecentSearch(it) }
                                        onAlbumClick(album.bucketName)
                                    },
                                )
                            }
                        }
                    }
                }

                if (unifiedResults.isNotEmpty()) {
                    val bestMatchLimit = 8
                    val bestMatches = unifiedResults.take(bestMatchLimit)
                    val moreResults = if (unifiedResults.size > bestMatchLimit) {
                        unifiedResults.drop(bestMatchLimit)
                    } else {
                        emptyList()
                    }

                    item(span = { GridItemSpan(searchCols) }) {
                        OneUiSectionLabel(text = stringResource(R.string.search_section_best_matches))
                    }
                    items(
                        items = bestMatches,
                        key = { "best_grid_${it.id}" },
                    ) { item ->
                        SearchResultGridCell(
                            item = item,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            isSelected = selectedUris.contains(item.uri.toString()),
                            isFavorite = favoriteIds.contains(item.id),
                            favoriteIconVector = favoriteIconVector,
                            showMatchBadge = true,
                            onClick = { clicked ->
                                if (clicked.id in smartResultIds) onSmartClick(clicked) else onFtsClick(clicked)
                            },
                            onLongClick = onLongClickItem,
                            onBoundsChanged = onCellBoundsChanged,
                        )
                    }

                    if (moreResults.isNotEmpty()) {
                        item(span = { GridItemSpan(searchCols) }) {
                            OneUiSectionLabel(text = stringResource(R.string.search_section_more_results))
                        }
                        items(
                            items = moreResults,
                            key = { "more_grid_${it.id}" },
                        ) { item ->
                            SearchResultGridCell(
                                item = item,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                isSelected = selectedUris.contains(item.uri.toString()),
                                isFavorite = favoriteIds.contains(item.id),
                                favoriteIconVector = favoriteIconVector,
                                showMatchBadge = showMixedMatchBadges || item.matchType in setOf("OCR", "SEMANTIC", "LOCATION", "SI_SEMANTIC", "SI_OCR", "SI_HYBRID"),
                                onClick = { clicked ->
                                    if (clicked.id in smartResultIds) onSmartClick(clicked) else onFtsClick(clicked)
                                },
                                onLongClick = onLongClickItem,
                                onBoundsChanged = onCellBoundsChanged,
                            )
                        }
                    }
                }

                val siConnected = useSystemIntelligence && siStatus.isConnected
                val showSemanticStatus = !siConnected && when {
                    smartSearchStatus.isModelDownloading || smartSearchStatus.isIndexing -> true
                    !smartSearchStatus.modelDownloaded -> !isSearchAiBannerDismissed
                    else -> smartSearchStatus.totalCount > 0 &&
                        smartSearchStatus.indexedCount < smartSearchStatus.totalCount &&
                        smartResults.isEmpty()
                }
                if (showSemanticStatus) {
                    item(span = { GridItemSpan(searchCols) }) {
                        SemanticStatusBanner(
                            status = smartSearchStatus,
                            onOpenSettings = onOpenSmartSearchSettings,
                            onStartIndexing = onStartIndexing,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            "PEOPLE" -> {
                item(span = { GridItemSpan(searchCols) }) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(matchingPeople, key = { it.id }) { person ->
                            PersonSearchCard(
                                person = person,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    person.name?.takeIf { it.isNotBlank() }?.let { viewModel.addRecentSearch(it) }
                                    onPersonClick(person.id)
                                },
                            )
                        }
                    }
                }
            }

            "OCR" -> {
                items(items = ocrItems, key = { "ocr_filter_${it.id}" }) { item ->
                    SearchResultGridCell(
                        item = item,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        isSelected = selectedUris.contains(item.uri.toString()),
                        isFavorite = favoriteIds.contains(item.id),
                        favoriteIconVector = favoriteIconVector,
                        showMatchBadge = true,
                        onClick = { clicked -> if (clicked.id in smartResultIds) onSmartClick(clicked) else onFtsClick(clicked) },
                        onLongClick = onLongClickItem,
                        onBoundsChanged = onCellBoundsChanged,
                    )
                }
            }

            "NAME" -> {
                items(items = nameItems, key = { "name_filter_${it.id}" }) { item ->
                    SearchResultGridCell(
                        item = item,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        isSelected = selectedUris.contains(item.uri.toString()),
                        isFavorite = favoriteIds.contains(item.id),
                        favoriteIconVector = favoriteIconVector,
                        showMatchBadge = true,
                        onClick = onFtsClick,
                        onLongClick = onLongClickItem,
                        onBoundsChanged = onCellBoundsChanged,
                    )
                }
            }

            "FORMAT" -> {
                items(items = formatItems, key = { "format_filter_${it.id}" }) { item ->
                    SearchResultGridCell(
                        item = item,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        isSelected = selectedUris.contains(item.uri.toString()),
                        isFavorite = favoriteIds.contains(item.id),
                        favoriteIconVector = favoriteIconVector,
                        showMatchBadge = true,
                        onClick = onFtsClick,
                        onLongClick = onLongClickItem,
                        onBoundsChanged = onCellBoundsChanged,
                    )
                }
            }

            "SEMANTIC" -> {
                items(items = allSemanticItems, key = { "semantic_filter_${it.id}" }) { item ->
                    SearchResultGridCell(
                        item = item,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        isSelected = selectedUris.contains(item.uri.toString()),
                        isFavorite = favoriteIds.contains(item.id),
                        favoriteIconVector = favoriteIconVector,
                        showMatchBadge = true,
                        onClick = { clicked -> if (clicked.id in smartResultIds) onSmartClick(clicked) else onFtsClick(clicked) },
                        onLongClick = onLongClickItem,
                        onBoundsChanged = onCellBoundsChanged,
                    )
                }
            }

            "ALBUM" -> {
                if (matchingAlbums.isNotEmpty()) {
                    item(span = { GridItemSpan(searchCols) }) {
                        OneUiSectionLabel(text = stringResource(R.string.search_section_matching_albums))
                    }
                    item(span = { GridItemSpan(searchCols) }) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(matchingAlbums, key = { it.bucketName }) { album ->
                                AlbumSearchCard(
                                    album = album,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        query.trim().takeIf { it.isNotBlank() }?.let { viewModel.addRecentSearch(it) }
                                        onAlbumClick(album.bucketName)
                                    },
                                )
                            }
                        }
                    }
                }
                if (albumMedia.isNotEmpty()) {
                    item(span = { GridItemSpan(searchCols) }) {
                        OneUiSectionLabel(text = stringResource(R.string.search_section_photos_in_albums))
                    }
                    items(items = albumMedia, key = { "album_media_${it.id}" }) { item ->
                        SearchResultGridCell(
                            item = item,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            isSelected = selectedUris.contains(item.uri.toString()),
                            isFavorite = favoriteIds.contains(item.id),
                            favoriteIconVector = favoriteIconVector,
                            showMatchBadge = true,
                            onClick = onFtsClick,
                            onLongClick = onLongClickItem,
                            onBoundsChanged = onCellBoundsChanged,
                        )
                    }
                }
            }

            "LOCATION" -> {
                items(items = locItems, key = { "location_filter_${it.id}" }) { item ->
                    SearchResultGridCell(
                        item = item,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        isSelected = selectedUris.contains(item.uri.toString()),
                        isFavorite = favoriteIds.contains(item.id),
                        favoriteIconVector = favoriteIconVector,
                        showMatchBadge = true,
                        onClick = onFtsClick,
                        onLongClick = onLongClickItem,
                        onBoundsChanged = onCellBoundsChanged,
                    )
                }
            }

            "DATE" -> {
                items(items = dateItems, key = { "date_filter_${it.id}" }) { item ->
                    SearchResultGridCell(
                        item = item,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        isSelected = selectedUris.contains(item.uri.toString()),
                        isFavorite = favoriteIds.contains(item.id),
                        favoriteIconVector = favoriteIconVector,
                        showMatchBadge = true,
                        onClick = onFtsClick,
                        onLongClick = onLongClickItem,
                        onBoundsChanged = onCellBoundsChanged,
                    )
                }
            }
        }
    }
}

/**
 * Wraps [com.inferno.gallery.ui.components.OptimizedThumbnailCell] to render crisp One UI pill badges
 * for System Intelligence match types (`SI_SEMANTIC` -> `NPU`, `SI_OCR` -> `OCR` + snippet,
 * `SI_HYBRID` -> `AI + OCR` + snippet) without touching PhotonGrid.kt.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SearchResultGridCell(
    item: GalleryItem,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    isSelected: Boolean,
    isFavorite: Boolean,
    favoriteIconVector: ImageVector,
    showMatchBadge: Boolean,
    onClick: (GalleryItem) -> Unit,
    onLongClick: (GalleryItem) -> Unit,
    onBoundsChanged: (String, androidx.compose.ui.geometry.Rect) -> Unit,
) {
    val isSiBadge = showMatchBadge && item.matchType in SI_MATCH_TYPES
    Box {
        com.inferno.gallery.ui.components.OptimizedThumbnailCell(
            item = item,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            onClick = onClick,
            onLongClick = onLongClick,
            isSelected = isSelected,
            favoriteIconVector = favoriteIconVector,
            isFavorite = isFavorite,
            showMatchBadge = showMatchBadge && !isSiBadge,
            useContainerTransform = true,
            onBoundsChanged = onBoundsChanged,
        )

        if (isSiBadge) {
            val badgeLabel = when (item.matchType) {
                "SI_SEMANTIC" -> "NPU"
                "SI_OCR" -> "OCR"
                "SI_HYBRID" -> "AI + OCR"
                else -> ""
            }
            val showSparkle = item.matchType == "SI_SEMANTIC" || item.matchType == "SI_HYBRID"
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC17171A))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (showSparkle) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.SparkleAi),
                        contentDescription = null,
                        tint = Color(0xFF2FC6F5),
                        modifier = Modifier.size(10.dp),
                    )
                }
                Text(
                    text = badgeLabel,
                    style = OneUi.type.navLabel.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                    ),
                    color = OneUiGray.G01,
                    maxLines = 1,
                )
            }

            if (!item.matchSnippet.isNullOrBlank() && (item.matchType == "SI_OCR" || item.matchType == "SI_HYBRID")) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                            ),
                        )
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = item.matchSnippet,
                        style = OneUi.type.navLabel.copy(fontSize = 9.5.sp),
                        color = OneUiGray.G01,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumSearchCard(
    album: AlbumBucket,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .width(120.dp)
            .height(140.dp)
            .clip(shape)
            .background(c.surfaceContainer)
            .recoilClickable(RecoilKind.Card, shape, onClick = onClick),
    ) {
        if (album.coverUri != android.net.Uri.EMPTY) {
            AsyncImage(
                model = album.coverUri,
                contentDescription = album.bucketName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Albums),
                    contentDescription = null,
                    tint = c.onSurfaceVariant,
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.78f),
                        ),
                    ),
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Column {
                Text(
                    text = album.bucketName,
                    style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                    color = OneUiGray.G01,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (album.itemCount == 1) stringResource(R.string.media_count_single, 1)
                    else stringResource(R.string.media_count_multiple, album.itemCount),
                    style = OneUi.type.navLabel.copy(fontFeatureSettings = "tnum"),
                    color = OneUiGray.G01.copy(alpha = 0.8f),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PersonSearchCard(
    person: PersonEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    val cardShape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .width(86.dp)
            .height(104.dp)
            .clip(cardShape)
            .background(c.surfaceContainer)
            .recoilClickable(RecoilKind.Card, cardShape, onClick = onClick),
    ) {
        PersonAvatarImage(
            coverCropPath = person.coverCropPath,
            personName = person.name,
            contentDescription = person.name ?: stringResource(R.string.person_fallback),
            fallbackIconSize = 30.dp,
            requestSizePx = 256,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.78f),
                        ),
                    ),
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = person.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed),
                    style = OneUi.type.caption.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                    ),
                    color = OneUiGray.G01,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp),
                )
                Text(
                    text = "${person.faceCount}",
                    style = OneUi.type.navLabel.copy(fontFeatureSettings = "tnum"),
                    color = OneUiGray.G01.copy(alpha = 0.8f),
                    maxLines = 1,
                )
            }
        }
    }
}
