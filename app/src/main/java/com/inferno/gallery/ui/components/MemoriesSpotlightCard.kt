package com.inferno.gallery.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.inferno.gallery.R
import com.inferno.gallery.data.MemoriesCarouselStyle
import com.inferno.gallery.data.MemoryDayGroup
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * One UI 9 Memories / Stories Spotlight supporting two clean styles:
 * 1. STORIES: 2-up rounded 26dp portrait story cards in a snapped LazyRow with capsule page indicators.
 * 2. SPOTLIGHT: Large 26dp hero card with adjacent memories peeking and capsule page indicators.
 */

internal fun computeStoryCardWidthDp(screenWidthDp: Float): Float {
    return ((screenWidthDp - 42f) / 2.15f).coerceIn(148f, 188f)
}

internal fun computeStoryCardHeightDp(cardWidthDp: Float): Float {
    return (cardWidthDp * 1.35f).coerceIn(220f, 244f)
}

internal fun computeStoriesIndicatorIndex(
    totalItems: Int,
    firstVisibleIndex: Int,
    scrolledFromStartPx: Int,
    itemSizePx: Int,
    itemSpacingPx: Int,
    beforeContentPaddingPx: Int,
    afterContentPaddingPx: Int,
    viewportWidthPx: Int,
    canScrollForward: Boolean
): Int {
    if (totalItems <= 1) return 0
    if (!canScrollForward) {
        return if (firstVisibleIndex == 0 && scrolledFromStartPx <= 0) 0 else totalItems - 1
    }
    if (itemSizePx <= 0 || viewportWidthPx <= 0) {
        return firstVisibleIndex.coerceIn(0, totalItems - 1)
    }
    val stepPx = (itemSizePx + itemSpacingPx).coerceAtLeast(1)
    val totalContentPx = beforeContentPaddingPx +
        (totalItems * itemSizePx) +
        ((totalItems - 1) * itemSpacingPx) +
        afterContentPaddingPx
    val maxScrollPx = (totalContentPx - viewportWidthPx).coerceAtLeast(1)
    val currentScrollPx = (firstVisibleIndex * stepPx + scrolledFromStartPx).coerceIn(0, maxScrollPx)
    val ratio = (currentScrollPx.toFloat() / maxScrollPx.toFloat()).coerceIn(0f, 1f)
    return (ratio * (totalItems - 1)).roundToInt().coerceIn(0, totalItems - 1)
}

@Composable
fun MemoriesSpotlightCard(
    memoryGroups: List<MemoryDayGroup>,
    isDismissed: Boolean = false,
    onOpenMemory: (MemoryDayGroup) -> Unit,
    onDismiss: () -> Unit = {},
    onRestore: () -> Unit = {},
    modifier: Modifier = Modifier,
    style: MemoriesCarouselStyle = MemoriesCarouselStyle.SPOTLIGHT
) {
    if (memoryGroups.isEmpty()) return

    val c = OneUi.colors
    val haptic = LocalHapticFeedback.current

    AnimatedContent(
        targetState = isDismissed,
        transitionSpec = {
            (fadeIn(tween(OneUiDuration.Default, easing = OneUiEasing.Default)) +
                scaleIn(tween(OneUiDuration.Dialog, easing = OneUiEasing.Default), initialScale = 0.96f))
                .togetherWith(
                    fadeOut(tween(OneUiDuration.Short)) +
                        scaleOut(tween(OneUiDuration.Default, easing = OneUiEasing.Exit), targetScale = 0.96f)
                ).using(
                    SizeTransform(clip = true) { _, _ -> tween<IntSize>(OneUiDuration.Dialog, easing = OneUiEasing.Default) }
                )
        },
        label = "OneUiMemoriesSpotlightTransition",
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) { dismissed ->
        if (!dismissed) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.memories_title),
                    style = OneUi.type.toolbarTitle,
                    color = c.onSurface,
                    modifier = Modifier.padding(horizontal = OneUiDimens.PageMargin + 4.dp)
                )

                when (style) {
                    MemoriesCarouselStyle.STORIES -> {
                        CompactStoryReelsContent(
                            memoryGroups = memoryGroups,
                            onOpenMemory = onOpenMemory
                        )
                    }
                    MemoriesCarouselStyle.SPOTLIGHT -> {
                        MultiBrowsePeekContent(
                            memoryGroups = memoryGroups,
                            onOpenMemory = onOpenMemory
                        )
                    }
                }
            }
        } else {
            val firstGroup = memoryGroups.first()
            val firstTitle = localizedMemoryTitle(firstGroup)
            val bannerText = if (memoryGroups.size > 1) {
                "$firstTitle (+${memoryGroups.size - 1})"
            } else {
                firstTitle
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = OneUiDimens.PageMargin)
                    .clip(CircleShape)
                    .background(c.surface)
                    .recoilClickable(RecoilKind.Button, CircleShape) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRestore()
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(c.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_history), // ONEUI-FALLBACK: history
                            contentDescription = null,
                            tint = c.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = bannerText,
                        style = OneUi.type.chip.copy(fontWeight = FontWeight.SemiBold),
                        color = c.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_show),
                        style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = c.accent
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactStoryReelsContent(
    memoryGroups: List<MemoryDayGroup>,
    onOpenMemory: (MemoryDayGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = listState, snapPosition = SnapPosition.Start)
    val coroutineScope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current

    val cardWidth: Dp = remember(configuration.screenWidthDp) {
        computeStoryCardWidthDp(configuration.screenWidthDp.toFloat()).dp
    }
    val cardHeight: Dp = remember(cardWidth) {
        computeStoryCardHeightDp(cardWidth.value).dp
    }

    val activeIndicatorIndex by remember(memoryGroups.size, listState) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val firstInfo = layoutInfo.visibleItemsInfo.firstOrNull()
            computeStoriesIndicatorIndex(
                totalItems = memoryGroups.size,
                firstVisibleIndex = firstInfo?.index ?: listState.firstVisibleItemIndex,
                scrolledFromStartPx = if (firstInfo != null) -firstInfo.offset else listState.firstVisibleItemScrollOffset,
                itemSizePx = firstInfo?.size ?: 0,
                itemSpacingPx = layoutInfo.mainAxisItemSpacing,
                beforeContentPaddingPx = layoutInfo.beforeContentPadding,
                afterContentPaddingPx = layoutInfo.afterContentPadding,
                viewportWidthPx = layoutInfo.viewportSize.width,
                canScrollForward = listState.canScrollForward
            )
        }
    }

    val isScrollable by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LazyRow(
            state = listState,
            flingBehavior = snapFlingBehavior,
            contentPadding = PaddingValues(horizontal = OneUiDimens.PageMargin),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(
                items = memoryGroups,
                key = { it.key }
            ) { group ->
                CompactMemoryReelCard(
                    group = group,
                    cardWidth = cardWidth,
                    cardHeight = cardHeight,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenMemory(group)
                    }
                )
            }
        }

        if (memoryGroups.size > 1 && isScrollable) {
            CarouselPageIndicators(
                count = memoryGroups.size,
                activeIndex = activeIndicatorIndex,
                onSelectIndex = { targetIndex ->
                    coroutineScope.launch {
                        listState.animateScrollToItem(targetIndex)
                    }
                }
            )
        }
    }
}

@Composable
private fun CompactMemoryReelCard(
    group: MemoryDayGroup,
    cardWidth: Dp,
    cardHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageRequest = remember(group.coverItem.uri) {
        ImageRequest.Builder(context)
            .data(if (group.coverItem.localExists) group.coverItem.resolvedUri else group.coverItem.uri)
            .size(640, 900)
            .crossfade(true)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    MemoryCardContent(
        group = group,
        imageRequest = imageRequest,
        isSpotlight = false,
        onClick = onClick,
        modifier = modifier
            .width(cardWidth)
            .height(cardHeight)
    )
}

@Composable
private fun MultiBrowsePeekContent(
    memoryGroups: List<MemoryDayGroup>,
    onOpenMemory: (MemoryDayGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val pagerState = rememberPagerState(pageCount = { memoryGroups.size })
    val coroutineScope = rememberCoroutineScope()
    val wideScreen = com.inferno.gallery.ui.utils.isWideScreen()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            pageSize = if (wideScreen) PageSize.Fixed(310.dp) else PageSize.Fill,
            contentPadding = PaddingValues(horizontal = if (wideScreen) 16.dp else OneUiDimens.PageMargin),
            pageSpacing = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(228.dp)
        ) { page ->
            val group = memoryGroups.getOrNull(page) ?: return@HorizontalPager
            SpotlightMemoryCard(
                group = group,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onOpenMemory(group)
                }
            )
        }

        if (memoryGroups.size > 1) {
            CarouselPageIndicators(
                count = memoryGroups.size,
                activeIndex = pagerState.currentPage,
                onSelectIndex = { page ->
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(page)
                    }
                }
            )
        }
    }
}

@Composable
private fun CarouselPageIndicators(
    count: Int,
    activeIndex: Int,
    onSelectIndex: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val c = OneUi.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 0 until count) {
            val isSelected = activeIndex == index
            val pillWidth by animateDpAsState(
                targetValue = if (isSelected) 16.dp else 6.dp,
                animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Default),
                label = "oneUiCarouselIndicatorWidth"
            )
            val pillColor by animateColorAsState(
                targetValue = if (isSelected) c.onSurface else c.surfaceContainerHigh,
                animationSpec = tween(OneUiDuration.Short),
                label = "oneUiCarouselIndicatorColor"
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .then(
                        if (onSelectIndex != null) {
                            Modifier.clickable { onSelectIndex(index) }
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 3.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = pillWidth, height = 6.dp)
                        .clip(CircleShape)
                        .background(pillColor)
                )
            }
        }
    }
}

@Composable
private fun SpotlightMemoryCard(
    group: MemoryDayGroup,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageRequest = remember(group.coverItem.uri) {
        ImageRequest.Builder(context)
            .data(if (group.coverItem.localExists) group.coverItem.resolvedUri else group.coverItem.uri)
            .size(800, 600)
            .crossfade(true)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()
    }

    MemoryCardContent(
        group = group,
        imageRequest = imageRequest,
        isSpotlight = true,
        onClick = onClick,
        modifier = modifier.fillMaxSize()
    )
}

@Composable
private fun MemoryCardContent(
    group: MemoryDayGroup,
    imageRequest: ImageRequest,
    isSpotlight: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = OneUi.colors
    val titleText = localizedMemoryTitle(group)
    val dateText = localizedMemoryDate(group)

    Box(
        modifier = modifier
            .clip(OneUiShapes.Card)
            .background(c.surfaceContainer)
            .recoilClickable(RecoilKind.Card, OneUiShapes.Card, onClick = onClick)
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = group.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle dark gradient scrim at bottom for high-contrast crisp typography
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isSpotlight) 118.dp else 100.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.22f),
                        1.0f to Color.Black.copy(alpha = 0.72f)
                    )
                )
        )

        if (isSpotlight) {
            // Item count translucent capsule pill bottom-end
            if (group.items.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${group.items.size}",
                        style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = OneUiGray.G01
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 18.dp, end = 64.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = titleText,
                    style = OneUi.type.subpageTitle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                    color = OneUiGray.G01,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (dateText.isNotBlank()) {
                    Text(
                        text = dateText,
                        style = OneUi.type.listSecondary,
                        color = OneUiGray.G01.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = titleText,
                    style = OneUi.type.body.copy(fontWeight = FontWeight.SemiBold),
                    color = OneUiGray.G01,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (dateText.isNotBlank()) {
                    Text(
                        text = dateText,
                        style = OneUi.type.caption,
                        color = OneUiGray.G01.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun localizedMemoryTitle(group: MemoryDayGroup): String = when {
    group.title.contains(" · ") && group.key.startsWith("memory_anniversary_") -> group.title
    group.title == "Recent Highlights" ||
        group.key == "memory_recent_highlights" ||
        group.key == "memory_fallback_recent_general" ->
        if (group.title == "Recent Highlights") stringResource(R.string.memories_recent_highlights) else group.title
    group.key.startsWith("memory_anniversary_") && group.isExactDay ->
        if (group.yearsAgo == 1) stringResource(R.string.memories_1_year_ago_today)
        else stringResource(R.string.memories_years_ago_today, group.yearsAgo)
    group.key.startsWith("memory_anniversary_") ->
        if (group.yearsAgo == 1) stringResource(R.string.memories_1_year_ago_week)
        else stringResource(R.string.memories_years_ago_week, group.yearsAgo)
    group.title.endsWith(" Last Year") ->
        stringResource(R.string.memories_month_last_year, group.title.removeSuffix(" Last Year"))
    group.title.startsWith("Flashback: ") ->
        stringResource(R.string.memories_flashback, group.title.removePrefix("Flashback: "))
    group.title.startsWith("Moments from ") ->
        stringResource(R.string.memories_moments_from, group.title.removePrefix("Moments from "))
    else -> group.title
}

@Composable
internal fun localizedMemoryDate(group: MemoryDayGroup): String = when {
    group.key.startsWith("memory_month_") ->
        if (group.yearsAgo == 1) stringResource(R.string.memories_1_year_ago)
        else stringResource(R.string.memories_years_ago, group.yearsAgo)
    else -> group.formattedDate
}
