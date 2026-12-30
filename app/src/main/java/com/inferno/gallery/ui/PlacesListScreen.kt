package com.inferno.gallery.ui

import android.net.Uri
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.inferno.gallery.R
import com.inferno.gallery.data.db.BucketInfo
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiAction
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiGoToTop
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiTopActionPill
import com.inferno.gallery.ui.oneui.OneUiTopEdgeVeil
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.oneUiGlass
import com.inferno.gallery.ui.oneui.recoilClickable
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import java.text.NumberFormat

/**
 * Samsung One UI 9 Places list screen:
 * - 64dp `<` sub-page header docking into two-island glass pills on scroll + OneUiTopEdgeVeil.
 * - Flat 26dp One UI map hero card + adaptive 2/3/4 column 26dp place cards with RecoilKind.Card.
 */
@Composable
fun PlacesListScreen(
    onNavigateUp: () -> Unit,
    onNavigateToMap: () -> Unit,
    onPlaceClick: (String) -> Unit,
    viewModel: GalleryViewModel = viewModel()
) {
    val placesClusters by viewModel.placesClusters.collectAsState()
    val gpsScanState by viewModel.gpsScanState.collectAsState()
    val haptic = LocalHapticFeedback.current
    val numberFormat = remember { NumberFormat.getIntegerInstance() }
    var sortAlphabetical by remember { mutableStateOf(false) }
    val c = OneUi.colors
    val hazeState = remember { HazeState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.loadGeotaggedMedia()
        if (placesClusters.isEmpty() && gpsScanState !is GalleryViewModel.GpsScanState.Scanning) {
            viewModel.scanGpsMetadata()
        }
    }

    val sortedPlaces = remember(placesClusters, sortAlphabetical) {
        if (sortAlphabetical) placesClusters.sortedBy { it.bucketName.lowercase() }
        else placesClusters.sortedByDescending { it.itemCount }
    }
    val scanState = gpsScanState as? GalleryViewModel.GpsScanState.Scanning
    val isScanning = scanState != null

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
        val placeColumns = when {
            isExpanded -> 7
            isMedium -> 5
            else -> 3
        }

        if (sortedPlaces.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusTop + OneUiDimens.ToolbarHeight, bottom = navBottom)
                    .padding(horizontal = sideMargin),
                contentAlignment = Alignment.Center
            ) {
                OneUiCardGroup(modifier = Modifier.widthIn(max = 520.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(c.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource( // ONEUI-FALLBACK: location
                                    if (isScanning) R.drawable.ic_ms_location_on else R.drawable.ic_ms_location_off
                                ),
                                contentDescription = null,
                                tint = c.accent,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (isScanning) R.string.map_scanning_gps
                                    else R.string.places_no_geotag_title
                                ),
                                style = OneUi.type.sectionHeader,
                                color = c.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (scanState != null && scanState.total > 0) {
                                    stringResource(R.string.map_scanning_progress, scanState.processed, scanState.total)
                                } else {
                                    stringResource(R.string.places_no_geotag_desc)
                                },
                                style = OneUi.type.body.copy(fontFeatureSettings = "tnum"),
                                color = c.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OneUiAccentButton(
                                text = stringResource(R.string.places_scan_cta),
                                enabled = !isScanning,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.scanGpsMetadata()
                                }
                            )
                            OneUiCapsuleButton(
                                text = stringResource(R.string.places_open_map),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNavigateToMap()
                                }
                            )
                        }
                    }
                }
            }

            PlacesTopBar(
                isScrolled = false,
                isScanning = isScanning,
                showRefresh = false,
                cityCount = 0,
                hazeState = hazeState,
                onBack = onNavigateUp,
                onRefresh = {}
            )
        } else {
            val totalPhotos = remember(sortedPlaces) { sortedPlaces.sumOf { it.itemCount } }
            val placesGridState = rememberLazyGridState()
            val showProgressBanner = isScanning && scanState != null && scanState.total > 0
            val headerItemCount = if (showProgressBanner) 3 else 2
            val isScrolled by remember {
                derivedStateOf {
                    placesGridState.firstVisibleItemIndex > 0 || placesGridState.firstVisibleItemScrollOffset > 36
                }
            }
            val showGoTop by remember {
                derivedStateOf { placesGridState.firstVisibleItemIndex > 8 }
            }

            LazyVerticalGrid(
                state = placesGridState,
                columns = GridCells.Fixed(placeColumns),
                contentPadding = PaddingValues(
                    start = sideMargin,
                    end = sideMargin,
                    top = statusTop + OneUiDimens.ToolbarHeight + 4.dp,
                    bottom = navBottom + 28.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(hazeState)
            ) {
                if (showProgressBanner && scanState != null) {
                    item(span = { GridItemSpan(placeColumns) }) {
                        val progress = (scanState.processed.toFloat() / scanState.total.toFloat()).coerceIn(0f, 1f)
                        OneUiCardGroup {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.places_scanning_gps_sub),
                                        style = OneUi.type.listSecondary,
                                        color = c.onSurface
                                    )
                                    Text(
                                        text = "${numberFormat.format(scanState.processed)} / ${numberFormat.format(scanState.total)}",
                                        style = OneUi.type.sectionLabel.copy(fontFeatureSettings = "tnum"),
                                        color = c.accent
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(c.surfaceContainer)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(progress)
                                            .clip(CircleShape)
                                            .background(c.accent)
                                    )
                                }
                            }
                        }
                    }
                }

                // Map Hero Card (full span)
                item(span = { GridItemSpan(placeColumns) }) {
                    val placesCountText = if (sortedPlaces.size == 1) {
                        stringResource(R.string.collections_places_count_one)
                    } else {
                        stringResource(R.string.collections_places_count_many, sortedPlaces.size)
                    }
                    val itemsCountText = if (totalPhotos == 1) {
                        stringResource(R.string.places_items_count_one)
                    } else {
                        stringResource(R.string.places_items_count_many, numberFormat.format(totalPhotos))
                    }

                    MapHeroOneUiCard(
                        title = stringResource(R.string.places_map_view_title),
                        subtitle = stringResource(R.string.map_photos_places_summary, placesCountText, itemsCountText),
                        actionLabel = stringResource(R.string.places_open_map),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNavigateToMap()
                        }
                    )
                }

                // Places count + Sort capsule toggle
                item(span = { GridItemSpan(placeColumns) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (sortedPlaces.size == 1) {
                                stringResource(R.string.collections_places_count_one)
                            } else {
                                stringResource(R.string.collections_places_count_many, sortedPlaces.size)
                            },
                            style = OneUi.type.sectionLabel.copy(fontFeatureSettings = "tnum"),
                            color = c.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.surface)
                                .recoilClickable(RecoilKind.Button, CircleShape) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    sortAlphabetical = !sortAlphabetical
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = OneUiIcons.painter(OneUiIcons.Sort),
                                contentDescription = null,
                                tint = c.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (sortAlphabetical) R.string.places_sort_az
                                    else R.string.places_sort_most_short
                                ),
                                style = OneUi.type.chip,
                                color = c.onSurface
                            )
                        }
                    }
                }

                items(sortedPlaces, key = { it.bucketName }) { place ->
                    PlaceGridCard(
                        place = place,
                        numberFormat = numberFormat,
                        onClick = { onPlaceClick(place.bucketName) }
                    )
                }
            }

            OneUiTopEdgeVeil(hazeState, Modifier.align(Alignment.TopCenter))

            PlacesTopBar(
                isScrolled = isScrolled,
                isScanning = isScanning,
                showRefresh = true,
                cityCount = sortedPlaces.size,
                hazeState = hazeState,
                onBack = onNavigateUp,
                onRefresh = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.scanGpsMetadata()
                }
            )

            OneUiGoToTop(
                visible = showGoTop,
                icon = OneUiIcons.painter(OneUiIcons.GoToTop),
                hazeState = hazeState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp)
            ) {
                scope.launch { placesGridState.animateScrollToItem(0) }
            }

            com.inferno.gallery.ui.components.ExpressiveScrollBar(
                gridState = placesGridState,
                totalItemsCount = sortedPlaces.size + headerItemCount,
                labelProvider = { index ->
                    sortedPlaces.getOrNull((index - headerItemCount).coerceAtLeast(0))?.bucketName
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = statusTop + OneUiDimens.ToolbarHeight, bottom = navBottom)
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.PlacesTopBar(
    isScrolled: Boolean,
    isScanning: Boolean,
    showRefresh: Boolean,
    cityCount: Int = 0,
    hazeState: HazeState,
    onBack: () -> Unit,
    onRefresh: () -> Unit
) {
    val c = OneUi.colors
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
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Back),
                    contentDescription = stringResource(R.string.action_back),
                    tint = c.onSurface,
                    modifier = Modifier.size(OneUiDimens.IconSize)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Locations",
                    style = OneUi.type.subpageTitle,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (cityCount > 0) {
                    Text(
                        text = if (cityCount == 1) "1 city" else "$cityCount cities",
                        style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                        color = c.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            if (showRefresh) {
                Box(
                    modifier = Modifier
                        .size(OneUiDimens.ActionSlot)
                        .recoilClickable(RecoilKind.Button, CircleShape, enabled = !isScanning, onClick = onRefresh),
                    contentAlignment = Alignment.Center
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = c.accent
                        )
                    } else {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Refresh),
                            contentDescription = stringResource(R.string.places_rescan_cd),
                            tint = c.onSurface,
                            modifier = Modifier.size(OneUiDimens.IconSize)
                        )
                    }
                }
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
                .recoilClickable(RecoilKind.Button, CircleShape, onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = OneUiIcons.painter(OneUiIcons.Back),
                contentDescription = stringResource(R.string.action_back),
                tint = c.onSurface,
                modifier = Modifier.size(OneUiDimens.IconSize)
            )
        }

        if (showRefresh && !isScanning) {
            OneUiTopActionPill(
                actions = listOf(
                    OneUiAction(
                        icon = OneUiIcons.painter(OneUiIcons.Refresh),
                        label = stringResource(R.string.places_rescan_cd),
                        onClick = onRefresh
                    )
                ),
                hazeState = hazeState,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = OneUiDimens.TopPillTopOffset, end = OneUiDimens.TopPillEndMargin)
            )
        }
    }
}

@Composable
private fun MapHeroOneUiCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    val c = OneUi.colors
    val contour1Color = c.surfaceContainer
    val contour2Color = if (c.isDark) Color(0xFF3E6BFF).copy(alpha = 0.16f) else Color(0xFF2FC6F5).copy(alpha = 0.14f)
    val routeColor = c.accent.copy(alpha = 0.25f)
    val pinColor = c.accent
    val pinInnerColor = OneUiGray.G01

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(OneUiShapes.Card)
            .background(c.surface)
            .recoilClickable(RecoilKind.Card, OneUiShapes.Card, onClick = onClick)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.54f)
                .fillMaxHeight()
                .align(Alignment.CenterEnd)
        ) {
            val w = size.width
            val h = size.height

            val contour1 = Path().apply {
                moveTo(w * 0.14f, h)
                cubicTo(w * 0.28f, h * 0.56f, w * 0.58f, h * 0.42f, w * 0.72f, -h * 0.08f)
                lineTo(w, -h * 0.08f)
                lineTo(w, h)
                close()
            }
            drawPath(path = contour1, color = contour1Color)

            val contour2 = Path().apply {
                moveTo(w * 0.40f, h)
                cubicTo(w * 0.54f, h * 0.62f, w * 0.78f, h * 0.50f, w, h * 0.22f)
                lineTo(w, h)
                close()
            }
            drawPath(path = contour2, color = contour2Color)

            val routePath = Path().apply {
                moveTo(w * 0.22f, h * 1.04f)
                cubicTo(w * 0.44f, h * 0.58f, w * 0.68f, h * 0.48f, w * 0.96f, h * 0.08f)
            }
            drawPath(
                path = routePath,
                color = routeColor,
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            )

            val pinCx = w * 0.72f
            val pinCy = h * 0.34f
            val pinRadius = 14.dp.toPx()

            drawCircle(
                color = routeColor,
                radius = pinRadius * 1.45f,
                center = Offset(pinCx, pinCy + pinRadius * 0.35f)
            )

            val pinBody = Path().apply {
                moveTo(pinCx, pinCy + pinRadius * 1.55f)
                cubicTo(
                    pinCx - pinRadius * 0.9f, pinCy + pinRadius * 0.75f,
                    pinCx - pinRadius, pinCy + pinRadius * 0.25f,
                    pinCx - pinRadius, pinCy
                )
                cubicTo(
                    pinCx - pinRadius, pinCy - pinRadius * 0.85f,
                    pinCx + pinRadius, pinCy - pinRadius * 0.85f,
                    pinCx + pinRadius, pinCy
                )
                cubicTo(
                    pinCx + pinRadius, pinCy + pinRadius * 0.25f,
                    pinCx + pinRadius * 0.9f, pinCy + pinRadius * 0.75f,
                    pinCx, pinCy + pinRadius * 1.55f
                )
                close()
            }
            drawPath(path = pinBody, color = pinColor)
            drawCircle(
                color = pinInnerColor,
                radius = pinRadius * 0.36f,
                center = Offset(pinCx, pinCy)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth(0.64f)
                .fillMaxHeight()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = OneUi.type.listPrimary.copy(fontWeight = FontWeight.SemiBold),
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(c.accent.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = c.accent
                )
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.ChevronRight),
                    contentDescription = null,
                    tint = c.accent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Samsung Gallery One UI 9 Location portrait card (`sg_08_locations.png`):
 * Full-bleed 4:5 portrait photo with 20dp rounded corners, soft bottom gradient scrim,
 * centered bold white city name, and item count below.
 */
@Composable
private fun PlaceGridCard(
    place: BucketInfo,
    numberFormat: NumberFormat,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val c = OneUi.colors
    val cardShape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.82f)
            .clip(cardShape)
            .background(c.surfaceContainer)
            .recoilClickable(RecoilKind.Card, cardShape, onClick = onClick)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(Uri.parse(place.representativeUri))
                .size(480)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .crossfade(true)
                .build(),
            contentDescription = place.bucketName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .align(Alignment.BottomCenter)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.68f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = place.bucketName,
                style = OneUi.type.body.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                color = OneUiGray.G01,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = numberFormat.format(place.itemCount),
                style = OneUi.type.caption.copy(fontSize = 11.sp, fontFeatureSettings = "tnum"),
                color = OneUiGray.G01.copy(alpha = 0.86f),
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
