package com.inferno.gallery.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import com.inferno.gallery.ui.utils.cachedDateTimeFormatter
import androidx.compose.animation.core.*
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import kotlinx.coroutines.delay
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.BitmapImage
import coil3.DrawableImage
import coil3.compose.AsyncImage
import coil3.request.*
import coil3.size.Precision
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.oneUiGlassFallback
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.theme.ShapeEdgeTop
import com.inferno.gallery.ui.utils.haptickClickable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import kotlin.math.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.inferno.gallery.R
import androidx.compose.ui.graphics.vector.ImageVector


// ── Data Classes ──

data class PhotoCluster(
    val center: GeoPoint,
    val items: List<GalleryItem>,
    val radius: Double // in degrees
)

// Helper to format date headers
private fun formatGroupHeader(
    dateAddedSeconds: Long,
    todayLabel: String = "Today",
    yesterdayLabel: String = "Yesterday"
): String {
    val timeMs = dateAddedSeconds * 1000L
    val itemDate = java.time.Instant.ofEpochMilli(timeMs)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDate()

    val today = java.time.LocalDate.now()
    val yesterday = today.minusDays(1)
    val formatter = cachedDateTimeFormatter("MMMM d, yyyy")

    return when (itemDate) {
        today -> todayLabel
        yesterday -> yesterdayLabel
        else -> itemDate.format(formatter)
    }
}

// Ensure a bitmap is software-renderable (hardware bitmaps crash on Canvas draw)
private fun ensureSoftwareBitmap(bitmap: Bitmap): Bitmap {
    if (bitmap.config == Bitmap.Config.HARDWARE) {
        return bitmap.copy(Bitmap.Config.ARGB_8888, false)
            ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    }
    return bitmap
}

// Helper to convert drawable to bitmap safely (always returns a software bitmap)
private fun drawableToBitmap(drawable: Drawable): Bitmap {
    if (drawable is BitmapDrawable) {
        val bmp = drawable.bitmap
        if (bmp != null) {
            // Hardware bitmaps cannot be drawn onto a software Canvas;
            // copy to a software-config bitmap when needed.
            if (bmp.config == Bitmap.Config.HARDWARE) {
                return bmp.copy(Bitmap.Config.ARGB_8888, false)
                    ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            }
            return bmp
        }
    }
    
    val bitmap = if (drawable.intrinsicWidth <= 0 || drawable.intrinsicHeight <= 0) {
        Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    } else {
        Bitmap.createBitmap(drawable.intrinsicWidth, drawable.intrinsicHeight, Bitmap.Config.ARGB_8888)
    }
    
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}

// ── Main Screen ──

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoMapScreen(
    galleryViewModel: GalleryViewModel = viewModel(),
    onPhotoClick: (String, String?, String?) -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    val gpsScanState by galleryViewModel.gpsScanState.collectAsState()
    val geotaggedMedia by galleryViewModel.geotaggedMedia.collectAsState()

    // Initialize osmdroid config
    LaunchedEffect(Unit) {
        Configuration.getInstance().userAgentValue = context.packageName
        Configuration.getInstance().osmdroidBasePath = context.cacheDir
        Configuration.getInstance().osmdroidTileCache = java.io.File(context.cacheDir, "osmdroid")
        // Load existing geotagged media first, then scan for new GPS data
        galleryViewModel.loadGeotaggedMedia()
        galleryViewModel.scanGpsMetadata()
    }

    val isScanning = gpsScanState is GalleryViewModel.GpsScanState.Scanning
    val isDone = gpsScanState is GalleryViewModel.GpsScanState.Done || geotaggedMedia.isNotEmpty()

    val numberFormat = remember { java.text.NumberFormat.getIntegerInstance() }
    val surfaceLowColor = MaterialTheme.colorScheme.surfaceContainerLow
    val surfaceLowArgb = surfaceLowColor.toArgb()
    val onSurfaceArgb = MaterialTheme.colorScheme.onSurface.toArgb()
    val outlineVarColor = MaterialTheme.colorScheme.outlineVariant
    val outlineVarArgb = outlineVarColor.toArgb()
    val primaryColor = MaterialTheme.colorScheme.primary
    val primaryArgb = primaryColor.toArgb()
    val primaryContainerArgb = MaterialTheme.colorScheme.primaryContainer.toArgb()
    val onPrimaryContainerArgb = MaterialTheme.colorScheme.onPrimaryContainer.toArgb()

    Box(modifier = Modifier.fillMaxSize()) {
        if (geotaggedMedia.isEmpty() && isScanning) {
            // Scanning state (imported from MapScanningState.kt)
            GpsScanningAnimation(
                scanState = gpsScanState,
                onBackClick = onBackClick
            )
        } else if (geotaggedMedia.isEmpty() && isDone) {
            // No geotagged photos (imported from MapScanningState.kt)
            NoGeotaggedPhotosState(onBackClick = onBackClick)
        } else {
            // ── Map with BottomSheetScaffold ──
            var mapView by remember { mutableStateOf<MapView?>(null) }
            var focusedMarker by remember { mutableStateOf<Marker?>(null) }
            var focusedItemFromMarker by remember { mutableStateOf<GalleryItem?>(null) }

            // Place name lookups from geocoded cache
            val placesClusters by galleryViewModel.placesClusters.collectAsState()
            val placeNameByMediaId by galleryViewModel.placeNameByMediaId.collectAsState()

            // Place filter + search state
            var selectedPlace by remember { mutableStateOf<String?>(null) }
            var searchQuery by remember { mutableStateOf("") }
            var isSearchActive by remember { mutableStateOf(false) }

            // Theme-aware default map style (0=Standard, 1=Terrain, 2=Dark)
            val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            var mapStyle by remember(isDarkSurface) { mutableIntStateOf(if (isDarkSurface) 2 else 0) }
            val darkTileSource = remember {
                org.osmdroid.tileprovider.tilesource.XYTileSource(
                    "CartoDB_Dark", 0, 19, 256, ".png",
                    arrayOf("https://basemaps.cartocdn.com/dark_all/")
                )
            }

            // Filter media by place and search
            val filteredMedia = remember(geotaggedMedia, selectedPlace, placeNameByMediaId, searchQuery) {
                var media = geotaggedMedia
                if (selectedPlace != null) {
                    media = media.filter { placeNameByMediaId[it.id.toLong()] == selectedPlace }
                }
                if (searchQuery.isNotBlank()) {
                    val q = searchQuery.lowercase()
                    media = media.filter { item ->
                        item.name.lowercase().contains(q) ||
                        (placeNameByMediaId[item.id.toLong()]?.lowercase()?.contains(q) == true) ||
                        formatGroupHeader(item.dateAdded).lowercase().contains(q)
                    }
                }
                media
            }

            // Current map zoom bucket & visible bounds (updated via DelayedMapListener — never during gesture frames)
            var zoomBucket by remember { mutableIntStateOf(6) }
            var viewportBounds by remember { mutableStateOf<BoundingBox?>(null) }
            var hasInitialZoomed by remember { mutableStateOf(false) }

            // Zoom-adaptive O(N) spatial grid clustering off the main thread, capped to 45 visible markers
            var displayClusters by remember { mutableStateOf<List<PhotoCluster>>(emptyList()) }
            LaunchedEffect(filteredMedia, zoomBucket, viewportBounds) {
                val computed = withContext(Dispatchers.Default) {
                    clusterPhotosFast(
                        photos = filteredMedia,
                        zoomLevel = zoomBucket,
                        viewport = viewportBounds,
                        maxClusters = 45
                    )
                }
                displayClusters = computed
            }

            // Group filtered items by date on Default dispatcher (never block UI thread for 4,000+ photos)
            var groupedMedia by remember { mutableStateOf<List<GalleryListItem>>(emptyList()) }
            LaunchedEffect(filteredMedia) {
                groupedMedia = withContext(Dispatchers.Default) {
                    val list = ArrayList<GalleryListItem>(filteredMedia.size + 64)
                    var lastHeader: String? = null
                    filteredMedia.forEach { item ->
                        val header = formatGroupHeader(item.dateAdded)
                        if (header != lastHeader) {
                            list.add(GalleryListItem.Header(title = header, id = item.id))
                            lastHeader = header
                        }
                        list.add(GalleryListItem.Item(item))
                    }
                    list
                }
            }

            // Grid state
            val gridState = rememberLazyGridState()

            // Non-Compose bitmap & marker drawable caches (mutations NEVER trigger full Compose recomposition)
            val thumbCache = remember { android.util.LruCache<String, Bitmap>(96) }
            val markerDrawableCache = remember { android.util.LruCache<String, Pair<BitmapDrawable, Float>>(128) }
            val activeClusterMarkers = remember { mutableListOf<Marker>() }

            // Cleanly detach osmdroid MapView when leaving PhotoMapScreen
            DisposableEffect(Unit) {
                onDispose {
                    runCatching {
                        mapView?.onPause()
                        mapView?.onDetach()
                    }
                    mapView = null
                }
            }

            // Incremental off-main-thread marker rendering: zero bitmap allocation inside AndroidView.update!
            LaunchedEffect(
                displayClusters,
                mapView,
                placeNameByMediaId,
                surfaceLowArgb,
                primaryContainerArgb,
                onPrimaryContainerArgb,
                outlineVarArgb,
                onSurfaceArgb
            ) {
                val map = mapView ?: return@LaunchedEffect
                val density = context.resources.displayMetrics.density

                // 1. Build placeholder / cached-thumbnail drawables off the main thread
                val builtEntries = withContext(Dispatchers.Default) {
                    displayClusters.map { cluster ->
                        val count = cluster.items.size
                        val firstItem = cluster.items.firstOrNull()
                        val cachedThumb = firstItem?.let { thumbCache.get(it.id) }
                        val placeName = if (count > 1) {
                            firstItem?.let { placeNameByMediaId[it.id.toLong()] }
                                ?.takeIf { !it.startsWith("Location (") }
                        } else null
                        val cacheKey = "${firstItem?.id}_${count}_${placeName}_${cachedThumb != null}_${surfaceLowArgb}"
                        val cachedDrawable = markerDrawableCache.get(cacheKey) ?: run {
                            val pair = buildClusterDrawable(
                                resources = context.resources,
                                bitmap = cachedThumb,
                                count = count,
                                density = density,
                                surfaceLowArgb = surfaceLowArgb,
                                primaryContainerArgb = primaryContainerArgb,
                                onPrimaryContainerArgb = onPrimaryContainerArgb,
                                outlineVarArgb = outlineVarArgb,
                                onSurfaceArgb = onSurfaceArgb,
                                placeName = placeName
                            )
                            markerDrawableCache.put(cacheKey, pair)
                            pair
                        }
                        Triple(cluster, cachedDrawable, cachedThumb == null && firstItem != null)
                    }
                }

                // 2. Swap overlays cleanly once on Main thread
                map.overlays.removeAll(activeClusterMarkers)
                activeClusterMarkers.clear()

                val needsThumbLoad = mutableListOf<Pair<Marker, PhotoCluster>>()
                builtEntries.forEach { (cluster, drawablePair, needsThumb) ->
                    val count = cluster.items.size
                    val marker = Marker(map).apply {
                        position = cluster.center
                        title = resources.getString(
                            if (count == 1) R.string.photo_count_single else R.string.photo_count_multiple,
                            count
                        )
                        setAnchor(Marker.ANCHOR_CENTER, drawablePair.second)
                        icon = drawablePair.first
                        setOnMarkerClickListener { _, _ ->
                            val clusterItems = cluster.items
                            if (clusterItems.size <= 1) {
                                map.controller.animateTo(cluster.center)
                                map.controller.setZoom(17.0)
                            } else {
                                val lats = clusterItems.mapNotNull { it.latitude }
                                val lons = clusterItems.mapNotNull { it.longitude }
                                if (lats.isNotEmpty() && lons.isNotEmpty()) {
                                    val padding = 0.003
                                    val boundingBox = BoundingBox(
                                        lats.max() + padding, lons.max() + padding,
                                        lats.min() - padding, lons.min() - padding
                                    )
                                    map.post { map.zoomToBoundingBox(boundingBox, true, 60) }
                                }
                            }
                            val targetItem = clusterItems.firstOrNull()
                            focusedItemFromMarker = targetItem
                            val targetId = targetItem?.id
                            val idx = groupedMedia.indexOfFirst {
                                (it as? GalleryListItem.Item)?.galleryItem?.id == targetId
                            }
                            if (idx >= 0) {
                                coroutineScope.launch { gridState.animateScrollToItem(idx) }
                            }
                            true
                        }
                    }
                    activeClusterMarkers.add(marker)
                    map.overlays.add(marker)
                    if (needsThumb) {
                        needsThumbLoad.add(marker to cluster)
                    }
                }
                focusedMarker?.let {
                    map.overlays.remove(it)
                    map.overlays.add(it)
                }
                map.invalidate()

                // 3. Load missing thumbnails for ONLY the <=45 visible markers in small IO batches,
                // updating each individual Marker icon in place (zero recomposition, zero overlay clears)
                if (needsThumbLoad.isNotEmpty()) {
                    val loader = coil3.SingletonImageLoader.get(context)
                    for (batch in needsThumbLoad.chunked(6)) {
                        val updatedBatch = withContext(Dispatchers.IO) {
                            batch.mapNotNull { (marker, cluster) ->
                                val firstItem = cluster.items.firstOrNull() ?: return@mapNotNull null
                                val thumb = thumbCache.get(firstItem.id) ?: try {
                                    val req = ImageRequest.Builder(context)
                                        .data(firstItem.resolvedUri)
                                        .size(128, 128)
                                        .precision(Precision.EXACT)
                                        .allowHardware(false)
                                        .build()
                                    val img = (loader.execute(req) as? coil3.request.SuccessResult)?.image
                                    val bmp = when (img) {
                                        is BitmapImage -> ensureSoftwareBitmap(img.bitmap)
                                        is DrawableImage -> drawableToBitmap(img.drawable)
                                        else -> null
                                    }
                                    bmp?.also { thumbCache.put(firstItem.id, it) }
                                } catch (_: Exception) { null }
                                if (thumb == null) return@mapNotNull null
                                val count = cluster.items.size
                                val placeName = if (count > 1) {
                                    placeNameByMediaId[firstItem.id.toLong()]
                                        ?.takeIf { !it.startsWith("Location (") }
                                } else null
                                val cacheKey = "${firstItem.id}_${count}_${placeName}_true_${surfaceLowArgb}"
                                val pair = markerDrawableCache.get(cacheKey) ?: buildClusterDrawable(
                                    resources = context.resources,
                                    bitmap = thumb,
                                    count = count,
                                    density = density,
                                    surfaceLowArgb = surfaceLowArgb,
                                    primaryContainerArgb = primaryContainerArgb,
                                    onPrimaryContainerArgb = onPrimaryContainerArgb,
                                    outlineVarArgb = outlineVarArgb,
                                    onSurfaceArgb = onSurfaceArgb,
                                    placeName = placeName
                                ).also { markerDrawableCache.put(cacheKey, it) }
                                marker to pair
                            }
                        }
                        if (updatedBatch.isNotEmpty()) {
                            updatedBatch.forEach { (marker, pair) ->
                                marker.setAnchor(Marker.ANCHOR_CENTER, pair.second)
                                marker.icon = pair.first
                            }
                            map.invalidate()
                        }
                    }
                }
            }

            // Track the first visible image
            val firstVisibleImage by remember(groupedMedia) {
                derivedStateOf {
                    if (groupedMedia.isEmpty()) return@derivedStateOf null
                    val startIndex = gridState.firstVisibleItemIndex
                    if (startIndex in groupedMedia.indices) {
                        for (i in startIndex until groupedMedia.size) {
                            val item = groupedMedia[i]
                            if (item is GalleryListItem.Item) {
                                return@derivedStateOf item.galleryItem
                            }
                        }
                    }
                    null
                }
            }

            val haptic = LocalHapticFeedback.current
            var lastHapticId by remember { mutableStateOf<String?>(null) }

            // Haptic feedback on scroll
            LaunchedEffect(firstVisibleImage) {
                val item = firstVisibleImage
                if (item != null && item.id != lastHapticId) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    lastHapticId = item.id
                }
            }

            var loadedBitmapState by remember { mutableStateOf<Bitmap?>(null) }

            // Load focused bitmap
            LaunchedEffect(firstVisibleImage) {
                val item = firstVisibleImage
                if (item != null) {
                    val bitmap = withContext<Bitmap?>(Dispatchers.IO) {
                        try {
                            val loader = coil3.SingletonImageLoader.get(context)
                            val request = ImageRequest.Builder(context)
                                .data(item.resolvedUri)
                                .size(160, 160)
                                .precision(Precision.EXACT)
                                .allowHardware(false)
                                .build()
                            val result = loader.execute(request)
                            val image = (result as? coil3.request.SuccessResult)?.image
                            when (image) {
                                is BitmapImage -> ensureSoftwareBitmap(image.bitmap)
                                is DrawableImage -> drawableToBitmap(image.drawable)
                                else -> null
                            }
                        } catch (e: Exception) { null }
                    }
                    loadedBitmapState = bitmap
                } else {
                    loadedBitmapState = null
                }
            }

            // Debounced map panning on grid scroll
            LaunchedEffect(firstVisibleImage, mapView) {
                val item = firstVisibleImage
                val map = mapView
                if (item != null && map != null) {
                    val lat = item.latitude
                    val lon = item.longitude
                    if (lat != null && lon != null) {
                        delay(80)
                        val geoPoint = GeoPoint(lat, lon)
                        map.controller.animateTo(geoPoint)
                    }
                }
            }

            // Focused marker update (circular photo marker with primary ring)
            LaunchedEffect(loadedBitmapState, firstVisibleImage, mapView) {
                val item = firstVisibleImage
                val map = mapView
                if (item != null && map != null) {
                    val lat = item.latitude
                    val lon = item.longitude
                    if (lat != null && lon != null) {
                        val geoPoint = GeoPoint(lat, lon)
                        val bitmap = loadedBitmapState
                        val density = context.resources.displayMetrics.density
                        val markerBitmap = if (bitmap != null) {
                            createCircularMarkerBitmap(
                                bitmap = bitmap,
                                sizePx = (64 * density).toInt(),
                                ringColor = primaryArgb,
                                ringWidthPx = 2.5f * density
                            )
                        } else {
                            createDefaultMarkerBitmap(
                                sizePx = (44 * density).toInt(),
                                fillColor = primaryContainerArgb,
                                ringColor = primaryArgb,
                                ringWidthPx = 2f * density
                            )
                        }

                        var marker = focusedMarker
                        if (marker == null) {
                            marker = Marker(map).apply {
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            }
                            focusedMarker = marker
                        }

                        marker.position = geoPoint
                        marker.icon = BitmapDrawable(context.resources, markerBitmap)
                        marker.title = item.name

                        if (!map.overlays.contains(marker)) {
                            map.overlays.add(marker)
                        }
                        map.invalidate()
                    }
                } else {
                    focusedMarker?.let { marker ->
                        map?.overlays?.remove(marker)
                        focusedMarker = null
                        map?.invalidate()
                    }
                }
            }

            // Map style toggle effect
            LaunchedEffect(mapStyle) {
                val source = when (mapStyle) {
                    1 -> TileSourceFactory.OpenTopo
                    2 -> try { darkTileSource } catch (_: Exception) { TileSourceFactory.MAPNIK }
                    else -> TileSourceFactory.MAPNIK
                }
                mapView?.setTileSource(source)
                mapView?.invalidate()
            }

            // Fit map bounds once on initial load, and whenever user explicitly switches selectedPlace
            LaunchedEffect(selectedPlace, mapView, filteredMedia.isNotEmpty()) {
                val map = mapView ?: return@LaunchedEffect
                if (filteredMedia.isEmpty()) return@LaunchedEffect
                if (selectedPlace != null || !hasInitialZoomed) {
                    val box = withContext(Dispatchers.Default) {
                        var minLat = Double.MAX_VALUE
                        var maxLat = -Double.MAX_VALUE
                        var minLon = Double.MAX_VALUE
                        var maxLon = -Double.MAX_VALUE
                        var any = false
                        for (item in filteredMedia) {
                            val la = item.latitude ?: continue
                            val lo = item.longitude ?: continue
                            if (la < minLat) minLat = la
                            if (la > maxLat) maxLat = la
                            if (lo < minLon) minLon = lo
                            if (lo > maxLon) maxLon = lo
                            any = true
                        }
                        if (!any) null else {
                            val pad = if (selectedPlace != null) 0.005 else 0.04
                            BoundingBox(maxLat + pad, maxLon + pad, minLat - pad, minLon - pad)
                        }
                    }
                    if (box != null) {
                        hasInitialZoomed = true
                        map.post {
                            runCatching { map.zoomToBoundingBox(box, selectedPlace != null, 80) }
                        }
                    }
                }
            }

            // Clear focused item from marker after 3s
            LaunchedEffect(focusedItemFromMarker) {
                if (focusedItemFromMarker != null) {
                    delay(3000)
                    focusedItemFromMarker = null
                }
            }

            // Search back handler
            androidx.activity.compose.BackHandler(enabled = isSearchActive) {
                searchQuery = ""
                isSearchActive = false
            }

            // ── BottomSheetScaffold Layout ──
            val scaffoldState = rememberBottomSheetScaffoldState(
                bottomSheetState = rememberStandardBottomSheetState(initialValue = SheetValue.PartiallyExpanded)
            )

            val oneUiColors = OneUi.colors
            BottomSheetScaffold(
                scaffoldState = scaffoldState,
                sheetPeekHeight = 88.dp,
                sheetContainerColor = oneUiColors.background,
                sheetContentColor = oneUiColors.onSurface,
                sheetTonalElevation = 0.dp,
                sheetShadowElevation = 0.dp,
                sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                sheetDragHandle = {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(oneUiColors.onSurfaceVariant.copy(alpha = 0.35f))
                        )
                    }
                },
                sheetContent = {
                    // Dynamic Sheet Header (Selected place name or places count + items count)
                    val namedPlacesCount = remember(placesClusters) {
                        placesClusters.count { !it.bucketName.startsWith("Location (") }
                    }.let { if (it > 0) it else placesClusters.size }
                    val sheetTitle = selectedPlace ?: when (namedPlacesCount) {
                        0 -> stringResource(R.string.places_title)
                        1 -> stringResource(R.string.map_place_count_one)
                        else -> stringResource(R.string.map_place_count_many, namedPlacesCount)
                    }
                    val itemsSummaryText = if (filteredMedia.size == 1) {
                        stringResource(R.string.places_items_count_one)
                    } else {
                        stringResource(R.string.places_items_count_many, numberFormat.format(filteredMedia.size))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sheetTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Text(
                            text = itemsSummaryText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Tonal place filter chips
                    if (placesClusters.isNotEmpty()) {
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            item {
                                val isAll = selectedPlace == null
                                Surface(
                                    onClick = { selectedPlace = null },
                                    shape = com.inferno.gallery.ui.theme.ShapeFull,
                                    color = if (isAll) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (isAll) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                ) {
                                    Text(
                                        text = stringResource(R.string.map_chip_all_dot, numberFormat.format(geotaggedMedia.size)),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                            items(placesClusters.size) { index ->
                                val place = placesClusters[index]
                                if (!place.bucketName.startsWith("Location (")) {
                                    val isPicked = selectedPlace == place.bucketName
                                    Surface(
                                        onClick = {
                                            selectedPlace = if (isPicked) null else place.bucketName
                                        },
                                        shape = com.inferno.gallery.ui.theme.ShapeFull,
                                        color = if (isPicked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = if (isPicked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    ) {
                                        Text(
                                            text = "${place.bucketName} · ${numberFormat.format(place.itemCount)}",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Medium,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Edge-to-edge 2dp photo grid matching main Photos timeline
                    val mapScreenWidthDp = com.inferno.gallery.ui.utils.rememberScreenWidthDp()
                    val mapCols = com.inferno.gallery.ui.utils.ResponsiveLayoutHelper.adaptiveMediaGridColumns(4, mapScreenWidthDp)
                    val mapSpacing = if (mapScreenWidthDp >= 600) 5.dp else 2.dp
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(mapCols),
                        state = gridState,
                        contentPadding = PaddingValues(start = mapSpacing, end = mapSpacing, top = 4.dp, bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(mapSpacing),
                        verticalArrangement = Arrangement.spacedBy(mapSpacing),
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                    ) {
                        items(
                            count = groupedMedia.size,
                            key = { index ->
                                val item = groupedMedia[index]
                                when (item) {
                                    is GalleryListItem.Header -> "header_${item.id}"
                                    is GalleryListItem.Item -> item.galleryItem.id
                                }
                            },
                            span = { index ->
                                val item = groupedMedia[index]
                                if (item is GalleryListItem.Header) GridItemSpan(maxLineSpan) else GridItemSpan(1)
                            }
                        ) { index ->
                            val listItem = groupedMedia[index]
                            when (listItem) {
                                is GalleryListItem.Header -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = listItem.title,
                                            style = com.inferno.gallery.ui.theme.TimelineDateHeaderStyle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val firstItemInGroup = groupedMedia.getOrNull(index + 1)
                                            .let { (it as? GalleryListItem.Item)?.galleryItem }
                                        val placeName = firstItemInGroup?.let { placeNameByMediaId[it.id.toLong()] }
                                        if (placeName != null && !placeName.startsWith("Location (")) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_location_on),
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = placeName,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                                is GalleryListItem.Item -> {
                                    val item = listItem.galleryItem
                                    val isHighlighted = item.id == focusedItemFromMarker?.id
                                    Surface(
                                        shape = RectangleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .aspectRatio(1f)
                                            .then(
                                                if (isHighlighted) Modifier.border(
                                                    2.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    RectangleShape
                                                ) else Modifier
                                            )
                                            .haptickClickable {
                                                galleryViewModel.setInitialDetailItem(item, "geotagged")
                                                onPhotoClick(item.id, "geotagged", null)
                                            }
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(item.resolvedUri)
                                                .size(256)
                                                .memoryCachePolicy(CachePolicy.ENABLED)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                // ── Map Content (behind the sheet) ──
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    AndroidView(
                        factory = { ctx ->
                            MapView(ctx).apply {
                                setTileSource(if (isDarkSurface) darkTileSource else TileSourceFactory.MAPNIK)
                                setMultiTouchControls(true)
                                isTilesScaledToDpi = true
                                controller.setZoom(6.0)
                                zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)
                                addMapListener(
                                    org.osmdroid.events.DelayedMapListener(
                                        object : org.osmdroid.events.MapListener {
                                            override fun onScroll(event: org.osmdroid.events.ScrollEvent?): Boolean {
                                                val z = zoomLevelDouble.roundToInt().coerceIn(2, 18)
                                                if (z != zoomBucket) zoomBucket = z
                                                viewportBounds = boundingBox
                                                return false
                                            }
                                            override fun onZoom(event: org.osmdroid.events.ZoomEvent?): Boolean {
                                                val z = zoomLevelDouble.roundToInt().coerceIn(2, 18)
                                                if (z != zoomBucket) zoomBucket = z
                                                viewportBounds = boundingBox
                                                return false
                                            }
                                        },
                                        180L
                                    )
                                )
                                onResume()
                                mapView = this
                            }
                        },
                        update = { /* Markers & tile source are managed incrementally via LaunchedEffect; zero per-recomposition work */ },
                        modifier = Modifier.fillMaxSize()
                    )

                    // ── One UI 9 Floating Glass Top Controls (Back + Search + Map Style Pill) ──
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .oneUiGlassFallback(CircleShape)
                                .recoilClickable(RecoilKind.Button, CircleShape, onClick = onBackClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = OneUiIcons.painter(OneUiIcons.Back),
                                contentDescription = stringResource(R.string.action_back),
                                tint = oneUiColors.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Search capsule pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .oneUiGlassFallback(CircleShape)
                                .recoilClickable(RecoilKind.Button, CircleShape) { isSearchActive = true }
                                .padding(horizontal = 16.dp)
                        ) {
                            Icon(
                                painter = OneUiIcons.painter(OneUiIcons.Search),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = oneUiColors.onSurfaceVariant
                            )
                            Spacer(Modifier.width(8.dp))
                            if (isSearchActive) {
                                androidx.compose.foundation.text.BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    textStyle = OneUi.type.body.copy(color = oneUiColors.onSurface),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                if (searchQuery.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                                searchQuery = ""
                                                isSearchActive = false
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            painter = OneUiIcons.painter(OneUiIcons.Close),
                                            contentDescription = stringResource(R.string.action_clear),
                                            modifier = Modifier.size(16.dp),
                                            tint = oneUiColors.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.map_search_hint),
                                    style = OneUi.type.body,
                                    color = oneUiColors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Map style glass capsule toggle
                        Row(
                            modifier = Modifier
                                .height(48.dp)
                                .oneUiGlassFallback(CircleShape)
                                .recoilClickable(RecoilKind.Button, CircleShape) { mapStyle = (mapStyle + 1) % 3 }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource( // ONEUI-FALLBACK: map_style
                                    when (mapStyle) {
                                        1 -> R.drawable.ic_ms_terrain
                                        2 -> R.drawable.ic_ms_dark_mode
                                        else -> R.drawable.ic_ms_map
                                    }
                                ),
                                contentDescription = stringResource(R.string.cd_map_style),
                                tint = oneUiColors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(
                                    when (mapStyle) {
                                        1 -> R.string.map_style_topo_short
                                        2 -> R.string.map_style_dark
                                        else -> R.string.map_style_standard_short
                                    }
                                ),
                                style = OneUi.type.chip,
                                color = oneUiColors.onSurface
                            )
                        }
                    }

                    // ── Uncrowded Bottom Map Overlay (One UI Preview Card + Circular Recenter Button) ──
                    val previewItem = focusedItemFromMarker ?: firstVisibleImage
                    val isSheetExpanded = scaffoldState.bottomSheetState.targetValue == SheetValue.Expanded
                    if (!isSheetExpanded) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (previewItem != null) {
                                val previewPlace = placeNameByMediaId[previewItem.id.toLong()]
                                    ?.takeIf { !it.startsWith("Location (") }
                                val dateStr = formatGroupHeader(
                                    previewItem.dateAdded,
                                    stringResource(R.string.today),
                                    stringResource(R.string.yesterday)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .padding(end = 12.dp)
                                        .oneUiGlassFallback(OneUiShapes.Card)
                                        .recoilClickable(RecoilKind.Card, OneUiShapes.Card) {
                                            galleryViewModel.setInitialDetailItem(previewItem, "geotagged")
                                            onPhotoClick(previewItem.id, "geotagged", null)
                                        }
                                        .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(OneUiShapes.Thumb)
                                            .background(oneUiColors.surfaceContainer)
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(previewItem.resolvedUri)
                                                .size(128)
                                                .memoryCachePolicy(CachePolicy.ENABLED)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f, fill = false)) {
                                        Text(
                                            text = previewPlace ?: dateStr,
                                            style = OneUi.type.body.copy(fontWeight = FontWeight.SemiBold),
                                            color = oneUiColors.onSurface,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (previewPlace != null) {
                                                Icon(
                                                    painter = OneUiIcons.painter(OneUiIcons.Location),
                                                    contentDescription = null,
                                                    tint = oneUiColors.accent,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = dateStr,
                                                    style = OneUi.type.caption.copy(fontFeatureSettings = "tnum"),
                                                    color = oneUiColors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                            } else {
                                                Text(
                                                    text = previewItem.name,
                                                    style = OneUi.type.caption,
                                                    color = oneUiColors.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        painter = OneUiIcons.painter(OneUiIcons.ChevronRight),
                                        contentDescription = null,
                                        tint = oneUiColors.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .oneUiGlassFallback(CircleShape)
                                    .recoilClickable(RecoilKind.Button, CircleShape) {
                                        mapView?.let { map ->
                                            if (displayClusters.isNotEmpty()) {
                                                val points = displayClusters.map { it.center }
                                                val padding = 0.02
                                                map.zoomToBoundingBox(
                                                    BoundingBox(
                                                        points.maxOf { it.latitude } + padding,
                                                        points.maxOf { it.longitude } + padding,
                                                        points.minOf { it.latitude } - padding,
                                                        points.minOf { it.longitude } - padding
                                                    ),
                                                    true, 80
                                                )
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_my_location), // ONEUI-FALLBACK: my_location
                                    contentDescription = stringResource(R.string.cd_recenter),
                                    tint = oneUiColors.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Circular Marker Rendering (Clean, Outline-Free) ──

private fun drawCircularPhoto(canvas: Canvas, bitmap: Bitmap, cx: Float, cy: Float, radius: Float) {
    val scale = (radius * 2f) / minOf(bitmap.width, bitmap.height).toFloat()
    val matrix = android.graphics.Matrix().apply {
        setScale(scale, scale)
        postTranslate(cx - bitmap.width * scale / 2f, cy - bitmap.height * scale / 2f)
    }
    val shader = android.graphics.BitmapShader(
        bitmap,
        android.graphics.Shader.TileMode.CLAMP,
        android.graphics.Shader.TileMode.CLAMP
    ).apply { setLocalMatrix(matrix) }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { this.shader = shader }
    canvas.drawCircle(cx, cy, radius, paint)
}

private fun createCircularMarkerBitmap(
    bitmap: Bitmap,
    sizePx: Int,
    ringColor: Int? = null,
    ringWidthPx: Float = 0f
): Bitmap {
    val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val r = sizePx / 2f
    val innerR = (r - ringWidthPx).coerceAtLeast(1f)
    if (ringColor != null && ringWidthPx > 0f) {
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ringColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(r, r, r, ringPaint)
    }
    drawCircularPhoto(canvas, bitmap, r, r, innerR)
    return output
}

private fun createClusterMarkerBitmap(
    bitmap: Bitmap?,
    count: Int,
    sizePx: Int,
    density: Float,
    badgeColor: Int,
    badgeTextColor: Int,
    ringColor: Int,
    pillBgColor: Int,
    pillBorderColor: Int,
    pillTextColor: Int,
    labelText: String? = null
): Pair<Bitmap, Float> {
    val badgeHeight = 20f * density
    val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = badgeTextColor
        textSize = 11f * density
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    val countStr = count.toString()
    val badgeWidth = maxOf(badgeHeight, badgeTextPaint.measureText(countStr) + 10f * density)

    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = pillTextColor
        textSize = 11f * density
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.NORMAL)
    }
    val labelPillHeight = if (labelText != null) 20f * density else 0f
    val labelGap = if (labelText != null) 4f * density else 0f
    val labelPillWidth = if (labelText != null) labelPaint.measureText(labelText) + 14f * density else 0f

    val topPad = ceil(badgeHeight * 0.35f + 1f).toInt()
    val sidePad = ceil(badgeWidth * 0.55f).toInt()
    val totalWidth = maxOf(sizePx + sidePad * 2, ceil(labelPillWidth + 4f).toInt())
    val bottomExtra = ceil(labelGap + labelPillHeight + 2f).toInt()
    val totalHeight = topPad + sizePx + bottomExtra

    val output = Bitmap.createBitmap(totalWidth, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)

    val cx = totalWidth / 2f
    val cy = topPad + sizePx / 2f
    val radius = sizePx / 2f
    val ringWidth = 2f * density

    if (bitmap != null) {
        val ringFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ringColor; style = Paint.Style.FILL }
        canvas.drawCircle(cx, cy, radius, ringFill)
        drawCircularPhoto(canvas, bitmap, cx, cy, (radius - ringWidth).coerceAtLeast(1f))
        val angleRad = Math.toRadians(-45.0)
        val badgeCx = (cx + radius * cos(angleRad).toFloat()).coerceAtMost(totalWidth - badgeWidth / 2f - 1f)
        val badgeCy = (cy + radius * sin(angleRad).toFloat()).coerceAtLeast(badgeHeight / 2f + 1f)
        val badgeRect = android.graphics.RectF(
            badgeCx - badgeWidth / 2f,
            badgeCy - badgeHeight / 2f,
            badgeCx + badgeWidth / 2f,
            badgeCy + badgeHeight / 2f
        )
        val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor; style = Paint.Style.FILL }
        canvas.drawRoundRect(badgeRect, badgeHeight / 2f, badgeHeight / 2f, badgeFill)
        val badgeTextY = badgeCy - (badgeTextPaint.ascent() + badgeTextPaint.descent()) / 2f
        canvas.drawText(countStr, badgeCx, badgeTextY, badgeTextPaint)
    } else {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor; style = Paint.Style.FILL }
        canvas.drawCircle(cx, cy, radius, fillPaint)
        val centerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgeTextColor
            textSize = sizePx * 0.36f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val textY = cy - (centerTextPaint.ascent() + centerTextPaint.descent()) / 2f
        canvas.drawText(countStr, cx, textY, centerTextPaint)
    }

    if (labelText != null) {
        val pillTop = cy + radius + labelGap
        val pillRect = android.graphics.RectF(
            cx - labelPillWidth / 2f,
            pillTop,
            cx + labelPillWidth / 2f,
            pillTop + labelPillHeight
        )
        val labelBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pillBgColor; style = Paint.Style.FILL }
        canvas.drawRoundRect(pillRect, labelPillHeight / 2f, labelPillHeight / 2f, labelBg)
        val labelStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pillBorderColor
            style = Paint.Style.STROKE
            strokeWidth = 1f * density
        }
        canvas.drawRoundRect(pillRect, labelPillHeight / 2f, labelPillHeight / 2f, labelStroke)
        val labelTextY = pillRect.centerY() - (labelPaint.ascent() + labelPaint.descent()) / 2f
        canvas.drawText(labelText, cx, labelTextY, labelPaint)
    }

    return output to (cy / totalHeight)
}

private fun createDefaultMarkerBitmap(
    sizePx: Int,
    fillColor: Int,
    ringColor: Int? = null,
    ringWidthPx: Float = 0f
): Bitmap {
    val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val r = sizePx / 2f
    if (ringColor != null && ringWidthPx > 0f) {
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ringColor; style = Paint.Style.FILL }
        canvas.drawCircle(r, r, r, ringPaint)
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor; style = Paint.Style.FILL }
    canvas.drawCircle(r, r, (r - ringWidthPx).coerceAtLeast(1f), fillPaint)
    return output
}

// ── O(N) Zoom-Adaptive Spatial Grid Clustering + Viewport Culling ──

private fun buildClusterDrawable(
    resources: android.content.res.Resources,
    bitmap: Bitmap?,
    count: Int,
    density: Float,
    surfaceLowArgb: Int,
    primaryContainerArgb: Int,
    onPrimaryContainerArgb: Int,
    outlineVarArgb: Int,
    onSurfaceArgb: Int,
    placeName: String?
): Pair<BitmapDrawable, Float> {
    return if (count == 1) {
        val singleBitmap = if (bitmap != null) {
            createCircularMarkerBitmap(
                bitmap = bitmap,
                sizePx = (42 * density).toInt(),
                ringColor = surfaceLowArgb,
                ringWidthPx = 2f * density
            )
        } else {
            createDefaultMarkerBitmap(
                sizePx = (36 * density).toInt(),
                fillColor = primaryContainerArgb,
                ringColor = surfaceLowArgb,
                ringWidthPx = 2f * density
            )
        }
        BitmapDrawable(resources, singleBitmap) to Marker.ANCHOR_CENTER
    } else {
        val sizeDp = (46 + minOf(count * 2, 18)).coerceAtMost(64)
        val sizePx = (sizeDp * density).toInt()
        val (markerBitmap, anchorY) = createClusterMarkerBitmap(
            bitmap = bitmap,
            count = count,
            sizePx = sizePx,
            density = density,
            badgeColor = primaryContainerArgb,
            badgeTextColor = onPrimaryContainerArgb,
            ringColor = surfaceLowArgb,
            pillBgColor = surfaceLowArgb,
            pillBorderColor = outlineVarArgb,
            pillTextColor = onSurfaceArgb,
            labelText = placeName
        )
        BitmapDrawable(resources, markerBitmap) to anchorY
    }
}

private fun clusterPhotosFast(
    photos: List<GalleryItem>,
    zoomLevel: Int,
    viewport: BoundingBox?,
    maxClusters: Int = 45
): List<PhotoCluster> {
    if (photos.isEmpty()) return emptyList()

    // Scale grid cell size dynamically with zoom level (~60dp on screen at any zoom)
    val cellDeg = (360.0 / 2.0.pow(zoomLevel.coerceIn(2, 18).toDouble())) * 0.28
    val safeCell = cellDeg.coerceIn(0.0005, 8.0)

    // Viewport culling with 25% margin so panning smoothly reveals nearby markers
    val useViewport = viewport != null && zoomLevel >= 5 &&
        viewport.latNorth > viewport.latSouth &&
        viewport.lonEast > viewport.lonWest
    val latMargin = if (useViewport) (viewport!!.latNorth - viewport.latSouth) * 0.25 else 0.0
    val lonMargin = if (useViewport) (viewport!!.lonEast - viewport.lonWest) * 0.25 else 0.0
    val minLat = if (useViewport) viewport!!.latSouth - latMargin else -90.0
    val maxLat = if (useViewport) viewport!!.latNorth + latMargin else 90.0
    val minLon = if (useViewport) viewport!!.lonWest - lonMargin else -180.0
    val maxLon = if (useViewport) viewport!!.lonEast + lonMargin else 180.0

    class CellAcc(
        var latSum: Double = 0.0,
        var lonSum: Double = 0.0,
        val items: MutableList<GalleryItem> = ArrayList()
    )

    val cells = HashMap<Long, CellAcc>(64)
    for (photo in photos) {
        val lat = photo.latitude ?: continue
        val lon = photo.longitude ?: continue
        if (useViewport && (lat < minLat || lat > maxLat || lon < minLon || lon > maxLon)) continue
        val gx = floor((lat + 90.0) / safeCell).toLong()
        val gy = floor((lon + 180.0) / safeCell).toLong()
        val key = (gx shl 32) or (gy and 0xFFFFFFFFL)
        val acc = cells.getOrPut(key) { CellAcc() }
        acc.latSum += lat
        acc.lonSum += lon
        acc.items.add(photo)
    }

    if (cells.isEmpty() && useViewport) {
        // Fallback without viewport filter if user panned far away from all photos
        return clusterPhotosFast(photos, zoomLevel, viewport = null, maxClusters = maxClusters)
    }

    return cells.values
        .sortedByDescending { it.items.size }
        .take(maxClusters)
        .map { acc ->
            val count = acc.items.size
            // Keep items newest-first (geotaggedMedia is already sorted dateAdded DESC, so O(1))
            PhotoCluster(
                center = GeoPoint(acc.latSum / count, acc.lonSum / count),
                items = acc.items,
                radius = safeCell
            )
        }
}
