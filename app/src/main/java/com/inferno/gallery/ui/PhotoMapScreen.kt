package com.inferno.gallery.ui

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.BitmapImage
import coil3.DrawableImage
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.size.Precision
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiMenuItem
import com.inferno.gallery.ui.oneui.OneUiPopupMenu
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.oneUiGlassFallback
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.utils.cachedDateTimeFormatter
import com.inferno.gallery.ui.utils.haptickClickable
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.events.DelayedMapListener
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File
import java.text.NumberFormat
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt

data class PhotoCluster(
    val id: String,
    val center: GeoPoint,
    val items: List<GalleryItem>,
    val radius: Double
)

private fun formatSamsungMapDate(
    dateAddedSeconds: Long,
    todayLabel: String = "Today",
    yesterdayLabel: String = "Yesterday"
): String {
    val itemDate = java.time.Instant.ofEpochMilli(dateAddedSeconds * 1000L)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDate()
    val today = java.time.LocalDate.now()
    val yesterday = today.minusDays(1)
    return when (itemDate) {
        today -> todayLabel
        yesterday -> yesterdayLabel
        else -> {
            val pattern = if (itemDate.year == today.year) "d MMM" else "d MMM yyyy"
            itemDate.format(cachedDateTimeFormatter(pattern))
        }
    }
}

private fun ensureSoftwareBitmap(bitmap: Bitmap): Bitmap {
    if (bitmap.config == Bitmap.Config.HARDWARE) {
        return bitmap.copy(Bitmap.Config.ARGB_8888, false)
            ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    }
    return bitmap
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    if (drawable is BitmapDrawable) {
        drawable.bitmap?.let { return ensureSoftwareBitmap(it) }
    }
    val w = drawable.intrinsicWidth.coerceAtLeast(1)
    val h = drawable.intrinsicHeight.coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, w, h)
    drawable.draw(canvas)
    return bitmap
}

/**
 * Samsung Gallery One UI 9 Photo Map:
 * - Clean CartoDB Voyager (Light) / Dark Matter (Dark) fast CDN tiles.
 * - Minimal two-island floating top chrome: `<` circle top-left + `⋮` circle top-right.
 * - Rounded-square photo cluster markers with white border + centered bold white count
 *   (and `#387AFF` accent border + enlarged 64dp card when selected; zero overlapping text pills).
 * - Non-overlapping zoom-adaptive O(N) spatial grid clustering + viewport culling (max 36 markers).
 * - Minimal Samsung bottom sheet: centered drag handle + `N items` header, expanding to
 *   date + place headers with a crisp square photo grid.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoMapScreen(
    galleryViewModel: GalleryViewModel = viewModel(),
    onPhotoClick: (String, String?, String?) -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val c = OneUi.colors
    val gpsScanState by galleryViewModel.gpsScanState.collectAsState()
    val geotaggedMedia by galleryViewModel.geotaggedMedia.collectAsState()
    val placeNameByMediaId by galleryViewModel.placeNameByMediaId.collectAsState()

    // Fast tile download & generous disk cache for osmdroid
    LaunchedEffect(Unit) {
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            osmdroidBasePath = context.cacheDir
            osmdroidTileCache = File(context.cacheDir, "osmdroid")
            tileDownloadThreads = 6
            tileDownloadMaxQueueSize = 64
            tileFileSystemCacheMaxBytes = 128L * 1024L * 1024L
        }
        galleryViewModel.loadGeotaggedMedia()
        galleryViewModel.scanGpsMetadata()
    }

    val isScanning = gpsScanState is GalleryViewModel.GpsScanState.Scanning
    val isDone = gpsScanState is GalleryViewModel.GpsScanState.Done || geotaggedMedia.isNotEmpty()
    val numberFormat = remember { NumberFormat.getIntegerInstance() }
    val accentArgb = c.accent.toArgb()
    val todayLabel = stringResource(R.string.today)
    val yesterdayLabel = stringResource(R.string.yesterday)

    Box(modifier = Modifier.fillMaxSize().background(c.background)) {
        if (geotaggedMedia.isEmpty() && isScanning) {
            GpsScanningAnimation(
                scanState = gpsScanState,
                onBackClick = onBackClick
            )
        } else if (geotaggedMedia.isEmpty() && isDone) {
            NoGeotaggedPhotosState(onBackClick = onBackClick)
        } else {
            var mapView by remember { mutableStateOf<MapView?>(null) }
            var zoomBucket by remember { mutableIntStateOf(6) }
            var viewportBounds by remember { mutableStateOf<BoundingBox?>(null) }
            var hasInitialCentered by remember { mutableStateOf(false) }

            var selectedClusterId by remember { mutableStateOf<String?>(null) }
            var selectedClusterItems by remember { mutableStateOf<List<GalleryItem>?>(null) }

            var showOverflowMenu by remember { mutableStateOf(false) }
            var isSearchActive by remember { mutableStateOf(false) }
            var searchQuery by remember { mutableStateOf("") }

            // 0 = Clean Street (Esri ArcGIS — fast, zero API key, clean Google/Samsung look),
            // 1 = Dark Gray (Esri ArcGIS), 2 = Terrain (OpenTopo), 3 = Classic OSM (Mapnik)
            var mapStyle by remember(c.isDark) { mutableIntStateOf(if (c.isDark) 1 else 0) }
            val esriStreetTileSource = remember {
                object : OnlineTileSourceBase(
                    "Esri_World_Street",
                    0,
                    19,
                    256,
                    "",
                    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/")
                ) {
                    override fun getTileURLString(pMapTileIndex: Long): String {
                        val z = MapTileIndex.getZoom(pMapTileIndex)
                        val y = MapTileIndex.getY(pMapTileIndex)
                        val x = MapTileIndex.getX(pMapTileIndex)
                        return "$baseUrl$z/$y/$x"
                    }
                }
            }
            val esriDarkTileSource = remember {
                object : OnlineTileSourceBase(
                    "Esri_Dark_Gray",
                    0,
                    16,
                    256,
                    "",
                    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Base/MapServer/tile/")
                ) {
                    override fun getTileURLString(pMapTileIndex: Long): String {
                        val z = MapTileIndex.getZoom(pMapTileIndex)
                        val y = MapTileIndex.getY(pMapTileIndex)
                        val x = MapTileIndex.getX(pMapTileIndex)
                        return "$baseUrl$z/$y/$x"
                    }
                }
            }

            // Optional search filtering off the main thread
            var filteredMedia by remember { mutableStateOf<List<GalleryItem>>(emptyList()) }
            LaunchedEffect(geotaggedMedia, searchQuery, placeNameByMediaId) {
                filteredMedia = withContext(Dispatchers.Default) {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) {
                        geotaggedMedia
                    } else {
                        geotaggedMedia.filter { item ->
                            item.name.lowercase().contains(q) ||
                                (item.id.toLongOrNull()?.let { placeNameByMediaId[it] }?.lowercase()?.contains(q) == true)
                        }
                    }
                }
            }

            // Non-overlapping O(N) zoom-adaptive spatial clustering off the main thread
            var displayClusters by remember { mutableStateOf<List<PhotoCluster>>(emptyList()) }
            LaunchedEffect(filteredMedia, zoomBucket, viewportBounds) {
                displayClusters = withContext(Dispatchers.Default) {
                    clusterPhotosSamsung(
                        photos = filteredMedia,
                        zoomLevel = zoomBucket,
                        viewport = viewportBounds,
                        maxClusters = 36
                    )
                }
            }

            // Active items shown in the bottom sheet (selected cluster if tapped, otherwise all visible clusters)
            val sheetItems = remember(selectedClusterItems, displayClusters, filteredMedia) {
                selectedClusterItems ?: if (displayClusters.isNotEmpty()) {
                    displayClusters.flatMap { it.items }.sortedByDescending { it.dateAdded }
                } else {
                    filteredMedia
                }
            }

            // Group sheet items by date + place names off the main thread
            var groupedMedia by remember { mutableStateOf<List<GalleryListItem>>(emptyList()) }
            LaunchedEffect(sheetItems, placeNameByMediaId, todayLabel, yesterdayLabel) {
                groupedMedia = withContext(Dispatchers.Default) {
                    val result = ArrayList<GalleryListItem>(sheetItems.size + 32)
                    var lastKey: String? = null
                    for (item in sheetItems) {
                        val dateStr = formatSamsungMapDate(item.dateAdded, todayLabel, yesterdayLabel)
                        val place = item.id.toLongOrNull()?.let { placeNameByMediaId[it] }
                            ?.takeIf { !it.startsWith("Location (") }
                        val headerKey = "$dateStr|$place"
                        if (headerKey != lastKey) {
                            result.add(
                                GalleryListItem.Header(
                                    title = if (place != null) "$dateStr  \u2022  $place" else dateStr,
                                    id = "${item.id}_$headerKey"
                                )
                            )
                            lastKey = headerKey
                        }
                        result.add(GalleryListItem.Item(item))
                    }
                    result
                }
            }

            // Non-Compose bitmap & drawable caches so icon updates NEVER trigger Compose recomposition
            val thumbCache = remember { LruCache<String, Bitmap>(80) }
            val markerDrawableCache = remember { LruCache<String, BitmapDrawable>(120) }
            val activeClusterMarkers = remember { mutableListOf<Marker>() }
            val gridState = rememberLazyGridState()
            val menuHazeState = remember { HazeState() }

            val scaffoldState = rememberBottomSheetScaffoldState(
                bottomSheetState = rememberStandardBottomSheetState(initialValue = SheetValue.PartiallyExpanded)
            )

            BackHandler(enabled = isSearchActive || selectedClusterId != null) {
                when {
                    isSearchActive -> {
                        searchQuery = ""
                        isSearchActive = false
                    }
                    selectedClusterId != null -> {
                        selectedClusterId = null
                        selectedClusterItems = null
                    }
                }
            }

            DisposableEffect(Unit) {
                onDispose {
                    runCatching {
                        mapView?.onPause()
                        mapView?.onDetach()
                    }
                    mapView = null
                }
            }

            // Smart initial camera: center on the largest cluster region at zoom 6.5 (never Atlantic Ocean!)
            LaunchedEffect(filteredMedia, mapView) {
                val map = mapView ?: return@LaunchedEffect
                if (hasInitialCentered || filteredMedia.isEmpty()) return@LaunchedEffect
                val initialCenter = withContext(Dispatchers.Default) {
                    val coarse = clusterPhotosSamsung(filteredMedia, zoomLevel = 5, viewport = null, maxClusters = 10)
                    coarse.firstOrNull()?.center ?: filteredMedia.firstNotNullOfOrNull { item ->
                        val la = item.latitude
                        val lo = item.longitude
                        if (la != null && lo != null) GeoPoint(la, lo) else null
                    }
                }
                if (initialCenter != null) {
                    hasInitialCentered = true
                    zoomBucket = 6
                    map.controller.setZoom(6.5)
                    map.controller.setCenter(initialCenter)
                    map.post { viewportBounds = map.boundingBox }
                }
            }

            // Switch tile source cleanly when user changes map style
            LaunchedEffect(mapStyle, mapView) {
                val map = mapView ?: return@LaunchedEffect
                val source = when (mapStyle) {
                    1 -> esriDarkTileSource
                    2 -> TileSourceFactory.OpenTopo
                    3 -> TileSourceFactory.MAPNIK
                    else -> esriStreetTileSource
                }
                map.setTileSource(source)
                map.invalidate()
            }

            // Render rounded-square Samsung markers incrementally off the main thread
            LaunchedEffect(displayClusters, selectedClusterId, mapView, accentArgb, c.isDark) {
                val map = mapView ?: return@LaunchedEffect
                val density = context.resources.displayMetrics.density

                val built = withContext(Dispatchers.Default) {
                    displayClusters.map { cluster ->
                        val firstItem = cluster.items.firstOrNull()
                        val isSelected = cluster.id == selectedClusterId
                        val cachedThumb = firstItem?.let { thumbCache.get(it.id) }
                        val key = "${firstItem?.id}_${cluster.items.size}_${isSelected}_${cachedThumb != null}_${accentArgb}"
                        val drawable = markerDrawableCache.get(key) ?: BitmapDrawable(
                            context.resources,
                            createSamsungMapClusterBitmap(
                                bitmap = cachedThumb,
                                count = cluster.items.size,
                                isSelected = isSelected,
                                density = density,
                                accentColor = accentArgb
                            )
                        ).also { markerDrawableCache.put(key, it) }
                        Triple(cluster, drawable, cachedThumb == null && firstItem != null)
                    }
                }

                map.overlays.removeAll(activeClusterMarkers)
                activeClusterMarkers.clear()

                val needsThumb = mutableListOf<Triple<Marker, PhotoCluster, Boolean>>()
                // Draw unselected markers first, selected marker on top
                val ordered = built.sortedBy { it.first.id == selectedClusterId }
                for ((cluster, drawable, missingThumb) in ordered) {
                    val isSelected = cluster.id == selectedClusterId
                    val marker = Marker(map).apply {
                        position = cluster.center
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = drawable
                        setInfoWindow(null)
                        setOnMarkerClickListener { _, _ ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (selectedClusterId == cluster.id && cluster.items.size > 1) {
                                // Second tap on an already-selected cluster zooms smoothly into its area
                                val lats = cluster.items.mapNotNull { it.latitude }
                                val lons = cluster.items.mapNotNull { it.longitude }
                                if (lats.isNotEmpty() && lons.isNotEmpty()) {
                                    val latSpan = (lats.max() - lats.min()).coerceAtLeast(0.01)
                                    val lonSpan = (lons.max() - lons.min()).coerceAtLeast(0.01)
                                    val box = BoundingBox(
                                        lats.max() + latSpan * 0.25,
                                        lons.max() + lonSpan * 0.25,
                                        lats.min() - latSpan * 0.25,
                                        lons.min() - lonSpan * 0.25
                                    )
                                    map.post { runCatching { map.zoomToBoundingBox(box, true, 120) } }
                                }
                            } else {
                                selectedClusterId = cluster.id
                                selectedClusterItems = cluster.items
                                coroutineScope.launch { gridState.scrollToItem(0) }
                            }
                            true
                        }
                    }
                    activeClusterMarkers.add(marker)
                    map.overlays.add(marker)
                    if (missingThumb) {
                        needsThumb.add(Triple(marker, cluster, isSelected))
                    }
                }
                map.invalidate()

                // Load cover thumbnails in small IO batches of 6, updating markers in-place
                if (needsThumb.isNotEmpty()) {
                    val loader = coil3.SingletonImageLoader.get(context)
                    for (batch in needsThumb.chunked(6)) {
                        val updates = withContext(Dispatchers.IO) {
                            batch.mapNotNull { (marker, cluster, isSelected) ->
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
                                val key = "${firstItem.id}_${cluster.items.size}_${isSelected}_true_${accentArgb}"
                                val drawable = markerDrawableCache.get(key) ?: BitmapDrawable(
                                    context.resources,
                                    createSamsungMapClusterBitmap(
                                        bitmap = thumb,
                                        count = cluster.items.size,
                                        isSelected = isSelected,
                                        density = density,
                                        accentColor = accentArgb
                                    )
                                ).also { markerDrawableCache.put(key, it) }
                                marker to drawable
                            }
                        }
                        if (updates.isNotEmpty()) {
                            updates.forEach { (marker, drawable) -> marker.icon = drawable }
                            map.invalidate()
                        }
                    }
                }
            }

            // ── Samsung Gallery Minimal BottomSheetScaffold ──
            BottomSheetScaffold(
                scaffoldState = scaffoldState,
                sheetPeekHeight = 84.dp,
                sheetContainerColor = c.surface,
                sheetContentColor = c.onSurface,
                sheetTonalElevation = 0.dp,
                sheetShadowElevation = if (c.isDark) 0.dp else 8.dp,
                sheetShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                sheetDragHandle = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(c.onSurfaceVariant.copy(alpha = 0.32f))
                        )
                    }
                },
                sheetContent = {
                    val countText = if (sheetItems.size == 1) {
                        "1 item"
                    } else {
                        "${numberFormat.format(sheetItems.size)} items"
                    }
                    // Centered minimal Samsung count header (`00:00`–`00:02`)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                coroutineScope.launch {
                                    if (scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded) {
                                        scaffoldState.bottomSheetState.partialExpand()
                                    } else {
                                        scaffoldState.bottomSheetState.expand()
                                    }
                                }
                            }
                            .padding(top = 4.dp, bottom = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = countText,
                            style = OneUi.type.listPrimary.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = c.onSurface
                        )
                    }

                    val screenWidthDp = com.inferno.gallery.ui.utils.rememberScreenWidthDp()
                    val mapCols = if (screenWidthDp >= 840) 6 else if (screenWidthDp >= 600) 5 else 3
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(mapCols),
                        state = gridState,
                        contentPadding = PaddingValues(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        items(
                            count = groupedMedia.size,
                            key = { index ->
                                when (val entry = groupedMedia[index]) {
                                    is GalleryListItem.Header -> "h_${entry.id}"
                                    is GalleryListItem.Item -> "i_${entry.galleryItem.id}"
                                }
                            },
                            span = { index ->
                                if (groupedMedia[index] is GalleryListItem.Header) {
                                    GridItemSpan(maxLineSpan)
                                } else {
                                    GridItemSpan(1)
                                }
                            }
                        ) { index ->
                            when (val entry = groupedMedia[index]) {
                                is GalleryListItem.Header -> {
                                    val parts = entry.title.split("  \u2022  ", limit = 2)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = parts[0],
                                            style = OneUi.type.listPrimary.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = c.onSurface,
                                            maxLines = 1
                                        )
                                        if (parts.size > 1) {
                                            Text(
                                                text = parts[1],
                                                style = OneUi.type.listSecondary.copy(fontSize = 14.sp),
                                                color = c.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                                is GalleryListItem.Item -> {
                                    val item = entry.galleryItem
                                    Surface(
                                        shape = RectangleShape,
                                        color = c.surfaceContainer,
                                        modifier = Modifier
                                            .aspectRatio(1f)
                                            .haptickClickable {
                                                galleryViewModel.setInitialDetailItem(item, "geotagged")
                                                onPhotoClick(item.id, "geotagged", null)
                                            }
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(item.resolvedUri)
                                                .size(280)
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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            MapView(ctx).apply {
                                setTileSource(if (c.isDark) esriDarkTileSource else esriStreetTileSource)
                                setMultiTouchControls(true)
                                setUseDataConnection(true)
                                isTilesScaledToDpi = true
                                isHorizontalMapRepetitionEnabled = true
                                isVerticalMapRepetitionEnabled = false
                                setScrollableAreaLimitLatitude(85.0, -85.0, 0)
                                minZoomLevel = 2.5
                                maxZoomLevel = 19.0
                                controller.setZoom(6.5)
                                zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)

                                // Tapping empty map area deselects active cluster cleanly
                                overlays.add(
                                    MapEventsOverlay(object : MapEventsReceiver {
                                        override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                            if (selectedClusterId != null) {
                                                selectedClusterId = null
                                                selectedClusterItems = null
                                            }
                                            return false
                                        }
                                        override fun longPressHelper(p: GeoPoint?): Boolean = false
                                    })
                                )

                                addMapListener(
                                    DelayedMapListener(
                                        object : MapListener {
                                            override fun onScroll(event: ScrollEvent?): Boolean {
                                                val z = zoomLevelDouble.roundToInt().coerceIn(2, 18)
                                                if (z != zoomBucket) zoomBucket = z
                                                viewportBounds = boundingBox
                                                return false
                                            }
                                            override fun onZoom(event: ZoomEvent?): Boolean {
                                                val z = zoomLevelDouble.roundToInt().coerceIn(2, 18)
                                                if (z != zoomBucket) zoomBucket = z
                                                viewportBounds = boundingBox
                                                return false
                                            }
                                        },
                                        160L
                                    )
                                )
                                onResume()
                                mapView = this
                            }
                        },
                        update = { /* Markers & tiles managed incrementally off-thread */ },
                        modifier = Modifier.fillMaxSize()
                    )

                    // ── Minimal Samsung Two-Island Top Chrome: `<` Left + `⋮` Right (`00:00`–`00:08`) ──
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(top = OneUiDimens.TopPillTopOffset, start = 12.dp, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(OneUiDimens.TopPillHeight)
                                .oneUiGlassFallback(CircleShape)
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

                        if (isSearchActive) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp)
                                    .height(OneUiDimens.TopPillHeight)
                                    .oneUiGlassFallback(CircleShape)
                                    .padding(horizontal = 16.dp)
                            ) {
                                Icon(
                                    painter = OneUiIcons.painter(OneUiIcons.Search),
                                    contentDescription = null,
                                    tint = c.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = OneUi.type.body.copy(color = c.onSurface),
                                    cursorBrush = SolidColor(c.accent),
                                    modifier = Modifier.weight(1f),
                                    decorationBox = { inner ->
                                        Box(contentAlignment = Alignment.CenterStart) {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.map_search_hint),
                                                    style = OneUi.type.body,
                                                    color = c.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            inner()
                                        }
                                    }
                                )
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .recoilClickable(RecoilKind.Button, CircleShape) {
                                            searchQuery = ""
                                            isSearchActive = false
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = OneUiIcons.painter(OneUiIcons.Close),
                                        contentDescription = stringResource(R.string.action_clear),
                                        tint = c.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Box {
                            Box(
                                modifier = Modifier
                                    .size(OneUiDimens.TopPillHeight)
                                    .oneUiGlassFallback(CircleShape)
                                    .recoilClickable(RecoilKind.Button, CircleShape) {
                                        showOverflowMenu = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = OneUiIcons.painter(OneUiIcons.MoreVert),
                                    contentDescription = stringResource(R.string.cd_more_options),
                                    tint = c.onSurface,
                                    modifier = Modifier.size(OneUiDimens.IconSize)
                                )
                            }

                            val searchIcon = OneUiIcons.painter(OneUiIcons.Search)
                            val locationIcon = OneUiIcons.painter(OneUiIcons.Location)
                            val mapIcon = OneUiIcons.painter(OneUiIcons.Map)
                            val nextStyleLabel = when (mapStyle) {
                                0 -> "Switch to Dark map"
                                1 -> "Switch to Terrain map"
                                2 -> "Switch to Classic OSM"
                                else -> "Switch to Clean map"
                            }
                            OneUiPopupMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                                items = listOf(
                                    OneUiMenuItem(
                                        label = stringResource(R.string.nav_search),
                                        icon = searchIcon,
                                        onClick = { isSearchActive = true }
                                    ),
                                    OneUiMenuItem(
                                        label = "Fit all photos",
                                        icon = locationIcon,
                                        onClick = {
                                            selectedClusterId = null
                                            selectedClusterItems = null
                                            mapView?.let { map ->
                                                val lats = filteredMedia.mapNotNull { it.latitude }
                                                val lons = filteredMedia.mapNotNull { it.longitude }
                                                if (lats.isNotEmpty() && lons.isNotEmpty()) {
                                                    val box = BoundingBox(
                                                        (lats.max() + 0.5).coerceAtMost(84.0),
                                                        (lons.max() + 0.5).coerceAtMost(179.0),
                                                        (lats.min() - 0.5).coerceAtLeast(-84.0),
                                                        (lons.min() - 0.5).coerceAtLeast(-179.0)
                                                    )
                                                    map.post { runCatching { map.zoomToBoundingBox(box, true, 90) } }
                                                }
                                            }
                                        }
                                    ),
                                    OneUiMenuItem(
                                        label = nextStyleLabel,
                                        icon = mapIcon,
                                        onClick = { mapStyle = (mapStyle + 1) % 4 }
                                    )
                                ),
                                hazeState = menuHazeState,
                                alignment = Alignment.TopEnd,
                                offset = IntOffset(0, 140)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Samsung Gallery Rounded-Square Photo Marker Renderer (`00:00`–`00:08`) ──

private fun createSamsungMapClusterBitmap(
    bitmap: Bitmap?,
    count: Int,
    isSelected: Boolean,
    density: Float,
    accentColor: Int
): Bitmap {
    val cardDp = if (isSelected) 64f else 48f
    val borderDp = if (isSelected) 3f else 2.5f
    val cornerDp = if (isSelected) 12f else 9f
    val shadowPad = ceil(4f * density).toInt()

    val cardPx = (cardDp * density).roundToInt()
    val totalPx = cardPx + shadowPad * 2
    val output = Bitmap.createBitmap(totalPx, totalPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)

    val outerRect = RectF(
        shadowPad.toFloat(),
        shadowPad.toFloat(),
        (shadowPad + cardPx).toFloat(),
        (shadowPad + cardPx).toFloat()
    )
    val outerCorner = cornerDp * density
    val borderPx = borderDp * density
    val innerRect = RectF(
        outerRect.left + borderPx,
        outerRect.top + borderPx,
        outerRect.right - borderPx,
        outerRect.bottom - borderPx
    )
    val innerCorner = (outerCorner - borderPx).coerceAtLeast(2f * density)

    // Soft drop shadow behind rounded square
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x26000000
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(
        RectF(outerRect.left, outerRect.top + 1.5f * density, outerRect.right, outerRect.bottom + 2.5f * density),
        outerCorner,
        outerCorner,
        shadowPaint
    )

    // Outer white (unselected) or Samsung blue (selected) border frame
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSelected) accentColor else android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(outerRect, outerCorner, outerCorner, borderPaint)

    // Inner photo thumbnail (center-cropped via BitmapShader)
    if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
        val innerW = innerRect.width()
        val innerH = innerRect.height()
        val scale = maxOf(innerW / bitmap.width.toFloat(), innerH / bitmap.height.toFloat())
        val dx = innerRect.left + (innerW - bitmap.width * scale) / 2f
        val dy = innerRect.top + (innerH - bitmap.height * scale) / 2f
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(matrix)
            }
        }
        canvas.drawRoundRect(innerRect, innerCorner, innerCorner, photoPaint)
    } else {
        val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF607086.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(innerRect, innerCorner, innerCorner, placeholderPaint)
    }

    // Subtle dark scrim + bold centered white count (exact Samsung Gallery look)
    if (count > 1) {
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x48000000
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(innerRect, innerCorner, innerCorner, scrimPaint)

        val countStr = if (count >= 1000) NumberFormat.getIntegerInstance().format(count) else count.toString()
        val textSizeSp = when {
            countStr.length >= 5 -> if (isSelected) 14f else 11.5f
            countStr.length >= 4 -> if (isSelected) 16f else 13f
            else -> if (isSelected) 18f else 15f
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = textSizeSp * density
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(2.5f * density, 0f, 1f * density, 0x99000000.toInt())
        }
        val cy = innerRect.centerY() - (textPaint.ascent() + textPaint.descent()) / 2f
        canvas.drawText(countStr, innerRect.centerX(), cy, textPaint)
    }

    return output
}

// ── O(N) Zoom-Adaptive Non-Overlapping Spatial Grid Clustering ──

private fun clusterPhotosSamsung(
    photos: List<GalleryItem>,
    zoomLevel: Int,
    viewport: BoundingBox?,
    maxClusters: Int = 36
): List<PhotoCluster> {
    if (photos.isEmpty()) return emptyList()

    // Grid cell sized to ~72dp on screen at any zoom level so markers stay cleanly separated
    val cellDeg = (360.0 / 2.0.pow(zoomLevel.coerceIn(2, 18).toDouble())) * 0.34
    val safeCell = cellDeg.coerceIn(0.0005, 10.0)

    val useViewport = viewport != null && zoomLevel >= 4 &&
        viewport.latNorth > viewport.latSouth &&
        viewport.lonEast > viewport.lonWest
    val latMargin = if (useViewport) (viewport!!.latNorth - viewport.latSouth) * 0.35 else 0.0
    val lonMargin = if (useViewport) (viewport!!.lonEast - viewport.lonWest) * 0.35 else 0.0
    val minLat = if (useViewport) viewport!!.latSouth - latMargin else -90.0
    val maxLat = if (useViewport) viewport!!.latNorth + latMargin else 90.0
    val minLon = if (useViewport) viewport!!.lonWest - lonMargin else -180.0
    val maxLon = if (useViewport) viewport!!.lonEast + lonMargin else 180.0

    class CellAcc(
        var latSum: Double = 0.0,
        var lonSum: Double = 0.0,
        val items: MutableList<GalleryItem> = ArrayList()
    ) {
        val avgLat: Double get() = latSum / items.size
        val avgLon: Double get() = lonSum / items.size
    }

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

    if (cells.isEmpty()) return emptyList()

    // Greedy screen-space merge on the small cell set (<=~100 cells) so NO two square markers ever overlap
    val sortedCells = cells.values.sortedByDescending { it.items.size }
    val merged = ArrayList<CellAcc>(minOf(sortedCells.size, maxClusters))
    val mergeThreshold = safeCell * 0.92

    for (cell in sortedCells) {
        val cLat = cell.avgLat
        val cLon = cell.avgLon
        var target: CellAcc? = null
        for (existing in merged) {
            if (abs(existing.avgLat - cLat) < mergeThreshold && abs(existing.avgLon - cLon) < mergeThreshold) {
                target = existing
                break
            }
        }
        if (target != null) {
            target.latSum += cell.latSum
            target.lonSum += cell.lonSum
            target.items.addAll(cell.items)
        } else if (merged.size < maxClusters) {
            merged.add(cell)
        }
    }

    return merged
        .sortedByDescending { it.items.size }
        .map { acc ->
            val firstId = acc.items.firstOrNull()?.id ?: ""
            PhotoCluster(
                id = "${firstId}_${acc.items.size}_${(acc.avgLat * 100).roundToInt()}_${(acc.avgLon * 100).roundToInt()}",
                center = GeoPoint(acc.avgLat, acc.avgLon),
                items = acc.items,
                radius = safeCell
            )
        }
}
