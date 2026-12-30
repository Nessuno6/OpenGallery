package com.inferno.gallery.ui

import androidx.compose.foundation.layout.offset
import kotlin.math.roundToInt

import androidx.compose.ui.res.stringResource

import androidx.compose.material3.FilledTonalIconButton
import android.content.Context

import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import android.graphics.Bitmap
import coil3.BitmapImage
import coil3.DrawableImage
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.graphics.Brush
import com.inferno.gallery.ui.theme.MotionTokens
import com.inferno.gallery.ui.utils.formatEpochMillis
import com.inferno.gallery.ui.components.thumbnailMemoryKey
import com.inferno.gallery.ui.components.thumbnailTargetPx
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.ui.graphics.Shape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilledIconButton
import com.inferno.gallery.ui.components.ExpressiveFilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.imageLoader
import coil3.asImage
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.viewmodel.compose.viewModel
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import com.inferno.gallery.ui.theme.ShapeSmall
import com.inferno.gallery.ui.theme.ShapeExtraSmall
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import coil3.compose.AsyncImage
import coil3.toBitmap
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.request.allowHardware
import kotlinx.coroutines.launch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import android.os.Build
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.inferno.gallery.data.db.DatabaseProvider
import com.inferno.gallery.data.SettingsRepository
import com.inferno.gallery.ui.utils.UltraHdrHelper
import com.inferno.gallery.ui.components.DetailedExifData
import com.inferno.gallery.ui.components.ExifDetailsSheet
import com.inferno.gallery.ui.components.extractDetailedExif
import com.inferno.gallery.ui.components.AlbumPickerSheet
import com.inferno.gallery.ui.theme.ShapeLarge
import androidx.compose.ui.res.vectorResource
import com.inferno.gallery.R
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.wrapContentWidth
import com.inferno.gallery.ui.theme.ShapeFull
import com.inferno.gallery.ui.theme.ShapeNone
import com.inferno.gallery.ui.theme.SpacingTokens
import com.inferno.gallery.data.MotionPhotoHelper
import com.inferno.gallery.data.MotionPhotoInfo
import com.inferno.gallery.ui.components.MotionPhotoPlayerOverlay
import com.inferno.gallery.ui.components.FloatingTipCard
import com.inferno.gallery.ui.utils.resolveDisplayDateSeconds
import androidx.activity.compose.BackHandler
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import com.inferno.gallery.data.si.SiAskUiState
import com.inferno.gallery.data.si.SiConnectionState
import com.inferno.gallery.data.si.SiDescription
import com.inferno.gallery.data.si.SiStatus
import com.inferno.gallery.data.si.SystemIntelligenceClient
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAction
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiChip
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
import com.inferno.gallery.ui.oneui.OneUiTopActionPill
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.oneUiGlass
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.people.OneUiSheetHandle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource




@OptIn(ExperimentalSharedTransitionApi::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun DetailScreen(
    mediaId: String,
    bucketName: String?,
    highlightText: String? = null,
    useFullScreenGlobal: Boolean = false,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    viewModel: GalleryViewModel = viewModel(),
    onBack: () -> Unit,
    onNavigateToEditor: (android.net.Uri) -> Unit = {},
    onNavigateToFrameExtractor: (android.net.Uri) -> Unit = {},
    onNavigateToVideoTrimmer: (android.net.Uri) -> Unit = {},
    onNavigateToPerson: ((Long) -> Unit)? = null,
    onNavigateToCustomizeToolbars: (() -> Unit)? = null
) {
    androidx.compose.runtime.LaunchedEffect(bucketName) {
        viewModel.setBucket(bucketName)
    }

    val viewerToolbarActions by viewModel.viewerToolbarActions.collectAsState()

    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val settingsRepo = viewModel.settingsRepository
    // Matches the size bucket the grid used for this item, so the placeholder key resolves.
    val placeholderSizePx = remember(viewModel) {
        androidx.compose.runtime.derivedStateOf {
            thumbnailTargetPx(viewModel.gridCellsCount.value)
        }
    }.value
    val confirmDeleteEnabled by settingsRepo.confirmDeleteEnabledFlow.collectAsState(initial = true)
    val activity = remember(context) { UltraHdrHelper.findActivity(context) ?: (context as? android.app.Activity) }
    val window = activity?.window
    val insetsController = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, it.decorView) }
    val coroutineScope = rememberCoroutineScope()

    var pendingRotateItem by remember { mutableStateOf<GalleryItem?>(null) }
    var pendingRotateDelta by remember { mutableIntStateOf(0) }
    var pendingRotateJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val animRotationMap = remember { androidx.compose.runtime.mutableStateMapOf<String, androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>>() }
    val targetRotationMap = remember { androidx.compose.runtime.mutableStateMapOf<String, Float>() }

    val rotateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val item = pendingRotateItem
            val delta = if (pendingRotateDelta != 0) pendingRotateDelta else 90
            if (item != null) {
                pendingRotateDelta = 0
                viewModel.rotateMedia(context, item, delta, onSecurityException = {}) {
                    // Success callback
                }
            }
        }
        pendingRotateItem = null
    }

    val flushPendingRotation: () -> Unit = {
        val delta = pendingRotateDelta
        val item = pendingRotateItem
        if (delta != 0 && item != null) {
            pendingRotateDelta = 0
            pendingRotateJob?.cancel()
            viewModel.rotateMedia(
                context = context,
                item = item,
                degrees = delta,
                onSecurityException = { pendingIntent ->
                    pendingRotateItem = item
                    rotateLauncher.launch(
                        androidx.activity.result.IntentSenderRequest.Builder(pendingIntent).build()
                    )
                }
            )
        }
    }

    val launchBounds = remember { com.inferno.gallery.ui.components.MediaTransitionRegistry.activeLaunchBounds }
    androidx.compose.runtime.DisposableEffect(launchBounds) {
        onDispose {
            flushPendingRotation()
            if (com.inferno.gallery.ui.components.MediaTransitionRegistry.activeLaunchBounds === launchBounds) {
                com.inferno.gallery.ui.components.MediaTransitionRegistry.clear()
            }
        }
    }
    val containerProgress = remember {
        androidx.compose.animation.core.Animatable(if (launchBounds != null) 0f else 1f)
    }
    var closingTargetRect by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    LaunchedEffect(launchBounds) {
        if (launchBounds != null) {
            containerProgress.animateTo(1f, MotionTokens.sharedElementSpring())
        }
    }

    var hasNavigatedBack by remember { mutableStateOf(false) }
    var safeOnBackDelegate: (() -> Unit)? = null
    val safeOnBack: () -> Unit = { safeOnBackDelegate?.invoke() }
    val rawGalleryItems by viewModel.detailMedia.collectAsState()
    val initialDetailItem by viewModel.initialDetailItem.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()

    val externalItem = remember(mediaId) {
        if (mediaId.startsWith("content://") || mediaId.startsWith("file://") || mediaId.startsWith("http://") || mediaId.startsWith("https://")) {
            val parsedUri = android.net.Uri.parse(mediaId)
            val isVid = try {
                val mime = context.contentResolver.getType(parsedUri)
                mime?.startsWith("video/") == true ||
                    parsedUri.lastPathSegment?.lowercase()?.let { 
                        it.endsWith(".mp4") || it.endsWith(".mkv") || it.endsWith(".mov") || it.endsWith(".webm") || it.endsWith(".avi") || it.endsWith(".3gp")
                    } == true
            } catch (_: Exception) {
                false
            }
            val fileName = try {
                var name: String? = null
                if (parsedUri.scheme == "content") {
                    context.contentResolver.query(parsedUri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                            if (nameIdx >= 0) name = cursor.getString(nameIdx)
                        }
                    }
                }
                name ?: parsedUri.lastPathSegment ?: "Media"
            } catch (_: Exception) {
                parsedUri.lastPathSegment ?: "Media"
            }
            GalleryItem(
                id = mediaId,
                uri = parsedUri,
                bucketName = "External",
                dateAdded = System.currentTimeMillis() / 1000L,
                size = 0L,
                name = fileName,
                dateModified = System.currentTimeMillis() / 1000L,
                path = if (parsedUri.scheme == "file") (parsedUri.path ?: "") else "",
                isVideo = isVid,
                localExists = true
            )
        } else {
            null
        }
    }

    val galleryItems = remember(rawGalleryItems, initialDetailItem, externalItem) {
        if (externalItem != null) {
            val existingIndex = rawGalleryItems.indexOfFirst {
                it.id == mediaId || it.uri.toString() == mediaId || it.path == mediaId || it.uri == externalItem.uri
            }
            if (existingIndex >= 0) {
                rawGalleryItems
            } else {
                listOf(externalItem)
            }
        } else if (rawGalleryItems.isNotEmpty()) {
            rawGalleryItems
        } else if (initialDetailItem != null) {
            listOf(initialDetailItem!!)
        } else {
            emptyList()
        }
    }

    val maxBrightnessEnabled by settingsRepo.maxBrightnessEnabledFlow.collectAsState(initial = false)
    val viewerBlurEffect by settingsRepo.viewerBlurEffectFlow.collectAsState(initial = false)
    val viewerZoomMinimapEnabled by settingsRepo.viewerZoomMinimapEnabledFlow.collectAsState(initial = true)
    val viewerTextSelectionEnabled by settingsRepo.viewerTextSelectionEnabledFlow.collectAsState(initial = true)
    val viewerSubjectCutoutEnabled by settingsRepo.viewerSubjectCutoutEnabledFlow.collectAsState(initial = true)
    val isOcrSupported = remember { com.inferno.gallery.data.ai.OcrEngine.isSupported() }
    val viewerFilmstripEnabled = true
    val siStatus by viewModel.siStatus.collectAsState()
    val siMediaDescriptions by viewModel.siMediaDescription.collectAsState()
    val siAskState by viewModel.siAskState.collectAsState()
    val viewerHazeState = remember { HazeState() }

    // Overrides screen brightness to maximum in fullscreen and restores it when leaving
    androidx.compose.runtime.DisposableEffect(maxBrightnessEnabled) {
        if (maxBrightnessEnabled) {
            val layoutParams = window?.attributes
            if (layoutParams != null) {
                val originalBrightness = layoutParams.screenBrightness
                layoutParams.screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL
                window.attributes = layoutParams

                onDispose {
                    val currentParams = window.attributes
                    if (currentParams != null) {
                        currentParams.screenBrightness = originalBrightness
                        window.attributes = currentParams
                    }
                }
            } else {
                onDispose {}
            }
        } else {
            onDispose {}
        }
    }

    // Auto-navigate back safely when list is empty
    LaunchedEffect(galleryItems.isEmpty()) {
        if (galleryItems.isEmpty() && !hasNavigatedBack) {
            hasNavigatedBack = true
            onBack()
        }
    }

    val isDarkTheme = OneUi.colors.isDark
    val baseCanvasColor = if (isDarkTheme) OneUiGray.G100 else OneUi.colors.surface

    // Ensure we don't crash or trap the user if items become empty (e.g. after deleting last search result)
    if (galleryItems.isEmpty()) {
        BackHandler(enabled = !hasNavigatedBack) {
            hasNavigatedBack = true
            onBack()
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (hasNavigatedBack) Color.Transparent else baseCanvasColor)
        )
        return
    }

    val initialPage = remember(mediaId, galleryItems) {
        val index = galleryItems.indexOfFirst { 
            it.id == mediaId || it.uri.toString() == mediaId || it.path == mediaId || (externalItem != null && it.uri == externalItem.uri)
        }
        if (index >= 0) index else 0
    }

    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { galleryItems.size }
    )

    val sharedVideoPlayerHolder = remember(context) {
        SharedVideoPlayerHolder(context.applicationContext)
    }
    androidx.compose.runtime.DisposableEffect(sharedVideoPlayerHolder) {
        onDispose {
            sharedVideoPlayerHolder.release()
        }
    }

    var settledVideoPage by remember(mediaId) {
        androidx.compose.runtime.mutableIntStateOf(initialPage)
    }
    LaunchedEffect(pagerState) {
        var wasScrolling = false
        androidx.compose.runtime.snapshotFlow {
            Triple(pagerState.isScrollInProgress, pagerState.currentPage, galleryItems.size)
        }.collect { (scrolling, current, size) ->
            if (scrolling) {
                if (!wasScrolling) {
                    wasScrolling = true
                    sharedVideoPlayerHolder.onScrollStarted()
                }
            } else {
                val target = current.coerceIn(0, (size - 1).coerceAtLeast(0))
                if (wasScrolling && settledVideoPage == target) {
                    sharedVideoPlayerHolder.onScrollSettledOnSameVideo()
                }
                wasScrolling = false
                settledVideoPage = target
            }
        }
    }

    LaunchedEffect(galleryItems) {
        if (externalItem != null && galleryItems.size > 1) {
            val targetIndex = galleryItems.indexOfFirst {
                it.id == mediaId || it.uri.toString() == mediaId || it.path == mediaId || it.uri == externalItem.uri
            }
            if (targetIndex >= 0 && targetIndex != pagerState.currentPage) {
                pagerState.scrollToPage(targetIndex)
            }
        }
    }

    LaunchedEffect(pagerState.currentPage, galleryItems.size) {
        val imageLoader = context.imageLoader
        for (offset in -2..2) {
            if (offset == 0) continue
            val prefetchItem = galleryItems.getOrNull(pagerState.currentPage + offset) ?: continue
            val prefetchUri = prefetchItem.uri
            // Developing neighbouring RAW files would delay the one on screen by several seconds.
            if (com.inferno.gallery.data.decoder.RawImageHelper.isDng(null, prefetchItem.name, prefetchItem.path)) continue
            val req = if (prefetchItem.isVideo) {
                coil3.request.ImageRequest.Builder(context)
                    .data(prefetchUri)
                    .size(720, 720)
                    .precision(coil3.size.Precision.INEXACT)
                    .memoryCacheKey("video_poster_${prefetchUri}@720")
                    .diskCacheKey("video_poster_${prefetchUri}@720")
                    .memoryCachePolicy(coil3.request.CachePolicy.ENABLED)
                    .diskCachePolicy(coil3.request.CachePolicy.ENABLED)
                    .build()
            } else {
                coil3.request.ImageRequest.Builder(context)
                    .data(prefetchUri)
                    .size(2048, 2048)
                    .precision(coil3.size.Precision.INEXACT)
                    .memoryCachePolicy(coil3.request.CachePolicy.ENABLED)
                    .diskCachePolicy(coil3.request.CachePolicy.ENABLED)
                    .build()
            }
            imageLoader.enqueue(req)
        }
    }

    val currentItem = galleryItems.getOrNull(pagerState.currentPage)
    LaunchedEffect(currentItem?.id) {
        val item = currentItem
        if (item != null) {
            viewModel.syncGridScrollToMedia(bucketName, item.id)
        }
    }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    val isTrashItemExists: suspend (GalleryItem) -> Boolean = { item ->
        if (bucketName == "Trash" || item.bucketName == "Trash") {
            try {
                context.contentResolver.openFileDescriptor(item.uri, "r")?.use { true } ?: false
            } catch (_: java.io.FileNotFoundException) {
                false
            } catch (_: Exception) {
                true
            }
        } else if (bucketName == "External" || item.bucketName == "External" || externalItem != null || item.uri.scheme == "content") {
            if (item.path.isNotBlank() && java.io.File(item.path).exists()) {
                val showHidden = settingsRepo.showHiddenAlbumsFlow.first()
                val isHidden = !showHidden && com.inferno.gallery.data.NoMediaUtils.isPathHiddenByNoMedia(item.path)
                !isHidden
            } else if (item.uri.scheme == "content") {
                try {
                    context.contentResolver.openAssetFileDescriptor(item.uri, "r")?.use { true }
                        ?: context.contentResolver.openInputStream(item.uri)?.use { true }
                        ?: false
                } catch (_: java.io.FileNotFoundException) {
                    false
                } catch (_: SecurityException) {
                    true
                } catch (_: Exception) {
                    true
                }
            } else if (item.uri.scheme == "file") {
                val filePath = item.path.ifBlank { item.uri.path ?: "" }
                if (filePath.isNotBlank()) java.io.File(filePath).exists() else true
            } else {
                true
            }
        } else if (item.path.isNotBlank()) {
            val file = java.io.File(item.path)
            val showHidden = settingsRepo.showHiddenAlbumsFlow.first()
            val isHidden = !showHidden && com.inferno.gallery.data.NoMediaUtils.isPathHiddenByNoMedia(item.path)
            file.exists() && !isHidden
        } else {
            true
        }
    }

    DisposableEffect(lifecycleOwner, currentItem) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val item = currentItem
                if (item != null) {
                    coroutineScope.launch(Dispatchers.IO) {
                        if (!isTrashItemExists(item)) {
                            if (item.path.isNotBlank() && bucketName != "Trash" && item.bucketName != "Trash" && item.bucketName != "External" && bucketName != "External") {
                                try {
                                    android.media.MediaScannerConnection.scanFile(
                                        context.applicationContext,
                                        arrayOf(item.path),
                                        null,
                                        null
                                    )
                                } catch (_: Exception) {}
                            }
                            withContext(Dispatchers.Main) {
                                viewModel.notifyExternalMediaModifiedOrDeleted(item.uri.toString())
                                if (galleryItems.size <= 1) {
                                    safeOnBack()
                                }
                            }
                        }
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(currentItem) {
        val item = currentItem
        if (item != null) {
            withContext(Dispatchers.IO) {
                if (!isTrashItemExists(item)) {
                    if (item.path.isNotBlank() && bucketName != "Trash" && item.bucketName != "Trash" && item.bucketName != "External" && bucketName != "External") {
                        try {
                            android.media.MediaScannerConnection.scanFile(
                                context.applicationContext,
                                arrayOf(item.path),
                                null,
                                null
                            )
                        } catch (_: Exception) {}
                    }
                    withContext(Dispatchers.Main) {
                        viewModel.notifyExternalMediaModifiedOrDeleted(item.uri.toString())
                        if (galleryItems.size <= 1) {
                            safeOnBack()
                        }
                    }
                }
            }
        }
    }


    val photoStacksEnabled by viewModel.photoStacksEnabled.collectAsState()
    val photoStackIndex by viewModel.photoStackIndex.collectAsState()
    val restorableStacksByMemberId by viewModel.restorableStacksByMemberId.collectAsState()
    val activePhotoStack = remember(photoStacksEnabled, photoStackIndex, currentItem?.id, bucketName) {
        if (!photoStacksEnabled || bucketName == "Trash") null
        else currentItem?.id?.toLongOrNull()?.let { photoStackIndex.stackForMedia(it) }
    }
    val restorablePhotoStack = remember(photoStacksEnabled, activePhotoStack, restorableStacksByMemberId, currentItem?.id, bucketName) {
        if (!photoStacksEnabled || activePhotoStack != null || bucketName == "Trash") null
        else currentItem?.id?.toLongOrNull()?.let { restorableStacksByMemberId[it] }
    }
    var lastUnstackedStack by remember { mutableStateOf<com.inferno.gallery.data.PhotoStack?>(null) }
    LaunchedEffect(lastUnstackedStack) {
        if (lastUnstackedStack != null) {
            kotlinx.coroutines.delay(6500L)
            lastUnstackedStack = null
        }
    }
    LaunchedEffect(currentItem?.id, activePhotoStack) {
        val snap = lastUnstackedStack
        val curId = currentItem?.id?.toLongOrNull()
        if (activePhotoStack != null || (snap != null && (curId == null || curId !in snap.memberIds))) {
            lastUnstackedStack = null
        }
    }
    val activeStackMembers by produceState<List<GalleryItem>>(
        initialValue = emptyList(),
        key1 = activePhotoStack?.memberIds,
        key2 = galleryItems.size
    ) {
        val stack = activePhotoStack
        if (stack == null || stack.memberIds.size < 2) {
            value = emptyList()
        } else {
            val byId = galleryItems.associateBy { it.id.toLongOrNull() }
            val resolvedFromPager = stack.memberIds.mapNotNull { byId[it] }
            value = if (resolvedFromPager.size == stack.memberIds.size) {
                resolvedFromPager
            } else {
                viewModel.getStackMemberItems(stack.memberIds)
            }
        }
    }
    var pendingKeepBestConfirm by remember { mutableStateOf<Pair<Long, List<GalleryItem>>?>(null) }
    var pendingKeepBestBestId by remember { mutableStateOf<Long?>(null) }
    var pendingKeepBestTrashUris by remember { mutableStateOf<List<String>>(emptyList()) }
    val keepBestTrashLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val urisToRemove = pendingKeepBestTrashUris
        val keptBestId = pendingKeepBestBestId
        pendingKeepBestTrashUris = emptyList()
        pendingKeepBestBestId = null
        if (result.resultCode == android.app.Activity.RESULT_OK && urisToRemove.isNotEmpty()) {
            urisToRemove.forEach { viewModel.removeMediaOptimistically(it) }
            if (keptBestId != null) {
                val keptIdStr = keptBestId.toString()
                val keptIdx = galleryItems
                    .filterNot { it.uri.toString() in urisToRemove }
                    .indexOfFirst { it.id == keptIdStr }
                if (keptIdx >= 0) {
                    coroutineScope.launch {
                        runCatching { pagerState.scrollToPage(keptIdx) }
                    }
                }
            }
            Toast.makeText(
                context,
                resources.getString(R.string.stack_kept_best_toast, urisToRemove.size),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val resolvedCurrentUri by produceState<Uri?>(initialValue = currentItem?.uri, key1 = currentItem) {
        val uri = currentItem?.uri
        value = uri
    }



    var activeHighlight by remember(highlightText, mediaId) { mutableStateOf(highlightText) }
    var highlightOwnerMediaId by remember(highlightText, mediaId) { mutableStateOf<String?>(null) }
    var highlightRects by remember(highlightText, mediaId) { mutableStateOf<List<android.graphics.Rect>>(emptyList()) }
    var highlightImageSize by remember(highlightText, mediaId) { mutableStateOf<androidx.compose.ui.geometry.Size?>(null) }
    var highlightOverlayVisible by remember(highlightText, mediaId) { mutableStateOf(false) }
    var highlightSpotlightVisible by remember(highlightText, mediaId) { mutableStateOf(false) }

    var textSelectionModeActive by remember { mutableStateOf(false) }
    var isOcrRecognizing by remember { mutableStateOf(false) }
    var textSelectionOwnerMediaId by remember { mutableStateOf<String?>(null) }
    var selectableOcrWords by remember { mutableStateOf<List<com.inferno.gallery.ui.components.SelectableOcrWord>>(emptyList()) }
    var selectableOcrImageSize by remember { mutableStateOf<androidx.compose.ui.geometry.Size?>(null) }
    var textSelectionRange by remember { mutableStateOf<IntRange?>(null) }
    var isDraggingTextSelection by remember { mutableStateOf(false) }
    var showOcrModelDownloadSheet by remember { mutableStateOf(false) }
    var autoRunOcrAfterDownload by remember { mutableStateOf(false) }
    var ocrRecognitionJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val ocrWorkInfos by remember(context) {
        androidx.work.WorkManager.getInstance(context)
            .getWorkInfosForUniqueWorkFlow(com.inferno.gallery.workers.OcrModelDownloadWorker.UNIQUE_WORK_NAME)
    }.collectAsState(initial = emptyList())
    val activeOcrWork = ocrWorkInfos.firstOrNull()
    val isOcrDownloading = activeOcrWork?.state == androidx.work.WorkInfo.State.RUNNING ||
        activeOcrWork?.state == androidx.work.WorkInfo.State.ENQUEUED
    val ocrDownloadProgress = (activeOcrWork?.progress?.getInt("progress", 0) ?: 0) / 100f

    var isSubjectSegmenting by remember { mutableStateOf(false) }
    var activeCutoutResult by remember { mutableStateOf<com.inferno.gallery.data.ai.SubjectCutoutResult?>(null) }
    var cutoutTapPoint by remember { mutableStateOf<Offset?>(null) }
    var cutoutOwnerMediaId by remember { mutableStateOf<String?>(null) }
    var cutoutSourceWidth by remember { mutableStateOf(0) }
    var cutoutSourceHeight by remember { mutableStateOf(0) }
    var cutoutWhiteBorder by remember { mutableStateOf(true) }
    var showCutoutDownloadSheet by remember { mutableStateOf(false) }
    var cutoutDownloadTriggered by remember { mutableStateOf(false) }
    var cutoutJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val cutoutWorkInfos by remember(context) {
        androidx.work.WorkManager.getInstance(context)
            .getWorkInfosForUniqueWorkFlow(com.inferno.gallery.workers.EdgeSamModelDownloadWorker.UNIQUE_WORK_NAME)
    }.collectAsState(initial = emptyList())
    val activeCutoutWork = cutoutWorkInfos.firstOrNull()
    val isCutoutDownloading = activeCutoutWork?.state == androidx.work.WorkInfo.State.RUNNING ||
        activeCutoutWork?.state == androidx.work.WorkInfo.State.ENQUEUED
    val cutoutDownloadProgress = (activeCutoutWork?.progress?.getInt("progress", 0) ?: 0) / 100f

    androidx.compose.runtime.LaunchedEffect(showCutoutDownloadSheet, cutoutDownloadTriggered, activeCutoutWork?.state) {
        if (showCutoutDownloadSheet && cutoutDownloadTriggered &&
            activeCutoutWork?.state == androidx.work.WorkInfo.State.SUCCEEDED
        ) {
            cutoutDownloadTriggered = false
            showCutoutDownloadSheet = false
        }
    }

    androidx.compose.runtime.LaunchedEffect(pagerState.currentPage) {
        cutoutJob?.cancel()
        isSubjectSegmenting = false
        activeCutoutResult = null
        cutoutOwnerMediaId = null
    }

    // Pre-compute RMBG-1.4 matte quietly after settling on a photo so tap-and-hold cutout is near-instant
    androidx.compose.runtime.LaunchedEffect(currentItem?.id, viewerSubjectCutoutEnabled) {
        val targetItem = currentItem ?: return@LaunchedEffect
        if (!viewerSubjectCutoutEnabled || targetItem.isVideo || !targetItem.localExists) return@LaunchedEffect
        val edgeSam = com.inferno.gallery.data.ai.EdgeSamEngine.getInstance(context)
        if (!edgeSam.isModelDownloaded() || edgeSam.hasCachedMatte(targetItem.id)) return@LaunchedEffect
        kotlinx.coroutines.delay(280L)
        val decoded = withContext(Dispatchers.IO) {
            com.inferno.gallery.data.ai.FaceScanHelper.decodeSampledBitmap(
                context = context,
                filePath = "",
                uri = resolvedCurrentUri ?: targetItem.uri,
                maxDimension = 1600
            )
        } ?: return@LaunchedEffect
        try {
            edgeSam.precomputeMatte(decoded, targetItem.id)
        } finally {
            if (!decoded.isRecycled) decoded.recycle()
        }
    }

    val runViewerTextRecognition: () -> Unit = {
        val targetItem = currentItem
        val targetUri = resolvedCurrentUri ?: targetItem?.uri
        if (targetItem != null && !targetItem.isVideo && targetItem.localExists && targetUri != null) {
            if (textSelectionModeActive && textSelectionOwnerMediaId == targetItem.id) {
                textSelectionModeActive = false
                textSelectionRange = null
                isDraggingTextSelection = false
            } else if (isOcrRecognizing) {
                ocrRecognitionJob?.cancel()
                ocrRecognitionJob = null
                isOcrRecognizing = false
            } else {
                val ocrEngine = com.inferno.gallery.data.ai.OcrEngine.getInstance(context)
                val targetId = targetItem.id
                val numericId = targetId.toLongOrNull()
                val targetDateModified = targetItem.dateModified
                val targetPath = targetItem.path
                ocrRecognitionJob?.cancel()
                ocrRecognitionJob = coroutineScope.launch {
                    val db = com.inferno.gallery.data.db.DatabaseProvider.getDatabase(context)
                    val cachedResult = if (numericId != null) {
                        withContext(Dispatchers.IO) {
                            com.inferno.gallery.data.db.DatabaseProvider.getCachedOcrResult(
                                db = db,
                                mediaId = numericId,
                                expectedDateModified = targetDateModified
                            )
                        }
                    } else {
                        null
                    }

                    val result = if (cachedResult != null) {
                        cachedResult
                    } else if (!ocrEngine.isModelDownloaded()) {
                        autoRunOcrAfterDownload = true
                        showOcrModelDownloadSheet = true
                        return@launch
                    } else {
                        isOcrRecognizing = true
                        withContext(Dispatchers.IO) {
                            val fresh = runCatching {
                                ocrEngine.recognizeUriForViewer(context, targetUri, targetPath)
                            }.getOrNull()
                            if (fresh != null && numericId != null) {
                                withContext(kotlinx.coroutines.NonCancellable) {
                                    com.inferno.gallery.data.db.DatabaseProvider.saveCachedOcrResult(
                                        db = db,
                                        mediaId = numericId,
                                        dateModified = targetDateModified,
                                        result = fresh
                                    )
                                }
                            }
                            fresh
                        }
                    }

                    if (currentItem?.id != targetId) {
                        isOcrRecognizing = false
                        return@launch
                    }
                    val words = result?.let { com.inferno.gallery.ui.components.flattenSelectableOcrWords(it) }
                        ?: emptyList()
                    isOcrRecognizing = false
                    if (words.isEmpty() || result == null) {
                        Toast.makeText(
                            context,
                            resources.getString(R.string.viewer_ocr_no_text),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        activeHighlight = null
                        highlightOverlayVisible = false
                        highlightSpotlightVisible = false
                        textSelectionOwnerMediaId = targetId
                        selectableOcrWords = words
                        selectableOcrImageSize = androidx.compose.ui.geometry.Size(
                            result.imageWidth.toFloat(),
                            result.imageHeight.toFloat()
                        )
                        textSelectionRange = null
                        isDraggingTextSelection = false
                        textSelectionModeActive = true
                    }
                }
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(isOcrSupported, viewerTextSelectionEnabled) {
        if (isOcrSupported && viewerTextSelectionEnabled) {
            withContext(Dispatchers.IO) {
                runCatching {
                    com.inferno.gallery.data.ai.OcrEngine.getInstance(context).warmUpIfDownloaded()
                }
            }
        }
    }

    // Quietly populate ocr_layouts after settling on a photo so tapping Select Text is instant even
    // for photos indexed before persisted OCR boxes existed or newly captured unindexed photos.
    androidx.compose.runtime.LaunchedEffect(
        currentItem?.id,
        resolvedCurrentUri,
        viewerTextSelectionEnabled,
        isOcrSupported,
        activeHighlight
    ) {
        if (activeHighlight != null) return@LaunchedEffect
        val targetItem = currentItem ?: return@LaunchedEffect
        val targetUri = resolvedCurrentUri ?: targetItem.uri
        if (!isOcrSupported || !viewerTextSelectionEnabled) return@LaunchedEffect
        if (targetItem.isVideo || !targetItem.localExists) return@LaunchedEffect
        val numericId = targetItem.id.toLongOrNull() ?: return@LaunchedEffect

        kotlinx.coroutines.delay(120L)

        withContext(Dispatchers.IO) {
            val ocrEngine = com.inferno.gallery.data.ai.OcrEngine.getInstance(context)
            if (!ocrEngine.isModelDownloaded()) return@withContext
            val db = com.inferno.gallery.data.db.DatabaseProvider.getDatabase(context)
            val cacheState = com.inferno.gallery.data.db.DatabaseProvider.lookupOcrCacheState(
                db = db,
                mediaId = numericId,
                expectedDateModified = targetItem.dateModified
            )
            if (cacheState.cachedResult != null) return@withContext
            // Skip normal camera roll photos that background indexing already confirmed have zero text
            if (cacheState.isOcrIndexed && !cacheState.hasSearchableText) return@withContext

            val fresh = runCatching {
                ocrEngine.recognizeUriForViewer(context, targetUri, targetItem.path)
            }.getOrNull()
            if (fresh != null) {
                withContext(kotlinx.coroutines.NonCancellable) {
                    com.inferno.gallery.data.db.DatabaseProvider.saveCachedOcrResult(
                        db = db,
                        mediaId = numericId,
                        dateModified = targetItem.dateModified,
                        result = fresh
                    )
                }
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(activeOcrWork?.state, autoRunOcrAfterDownload) {
        if (autoRunOcrAfterDownload && activeOcrWork?.state == androidx.work.WorkInfo.State.SUCCEEDED) {
            autoRunOcrAfterDownload = false
            showOcrModelDownloadSheet = false
            if (com.inferno.gallery.data.ai.OcrEngine.getInstance(context).isModelDownloaded()) {
                runViewerTextRecognition()
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(pagerState.currentPage, activeHighlight, galleryItems) {
        val visibleId = galleryItems.getOrNull(pagerState.currentPage)?.id
        if (activeHighlight == null || (highlightOwnerMediaId != null && highlightOwnerMediaId != visibleId)) {
            highlightOverlayVisible = false
            highlightSpotlightVisible = false
            highlightRects = emptyList()
            highlightImageSize = null
            highlightOwnerMediaId = null
        }
        if (textSelectionOwnerMediaId != null && textSelectionOwnerMediaId != visibleId) {
            ocrRecognitionJob?.cancel()
            ocrRecognitionJob = null
            isOcrRecognizing = false
            textSelectionModeActive = false
            textSelectionOwnerMediaId = null
            selectableOcrWords = emptyList()
            selectableOcrImageSize = null
            textSelectionRange = null
            isDraggingTextSelection = false
        }
    }


    var hasInitialScrolled by remember(mediaId) { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(galleryItems, mediaId) {
        if (!hasInitialScrolled && galleryItems.isNotEmpty()) {
            val targetIndex = galleryItems.indexOfFirst { 
                it.id == mediaId || it.uri.toString() == mediaId || it.path == mediaId 
            }
            if (targetIndex >= 0) {
                if (rawGalleryItems.isNotEmpty() || galleryItems.size > 1) {
                    if (pagerState.currentPage != targetIndex) {
                        pagerState.scrollToPage(targetIndex)
                    }
                    hasInitialScrolled = true
                }
            }
        }
    }

    // Hoisted search-result highlight runner: checks persisted ocr_layouts first (<10ms), then
    // fast viewer OCR (saving into ocr_layouts so Select Text is also hot), and only falls back to
    // the higher-resolution highlight profile if the fast pass misses the query text.
    androidx.compose.runtime.LaunchedEffect(
        activeHighlight,
        currentItem?.id,
        resolvedCurrentUri,
        hasInitialScrolled
    ) {
        val currentQuery = activeHighlight ?: return@LaunchedEffect
        val targetItem = currentItem ?: return@LaunchedEffect
        val targetUri = resolvedCurrentUri ?: targetItem.uri
        if (targetItem.isVideo || !targetItem.localExists) return@LaunchedEffect
        if (!hasInitialScrolled &&
            targetItem.id != mediaId &&
            targetItem.uri.toString() != mediaId &&
            targetItem.path != mediaId
        ) {
            return@LaunchedEffect
        }

        fun android.graphics.Rect.toOcrRect() =
            com.inferno.gallery.data.ai.OcrRect(left, top, right, bottom)

        fun matchBoxes(result: com.inferno.gallery.data.ai.OcrResult): List<android.graphics.Rect> {
            val matched = com.inferno.gallery.data.ai.OcrPostProcessor.findMatchingHighlightBoxes(
                lines = result.lines.map { line ->
                    Triple(
                        line.text,
                        line.boundingBox.toOcrRect(),
                        line.words.map { w -> w.text to w.boundingBox.toOcrRect() }
                    )
                },
                query = currentQuery
            )
            return matched.map { r -> android.graphics.Rect(r.left, r.top, r.right, r.bottom) }
        }

        var foundRects = emptyList<android.graphics.Rect>()
        var imgSize: androidx.compose.ui.geometry.Size? = null
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            try {
                val db = com.inferno.gallery.data.db.DatabaseProvider.getDatabase(context)
                val numericId = targetItem.id.toLongOrNull()
                val cachedOcr = if (numericId != null) {
                    com.inferno.gallery.data.db.DatabaseProvider.getCachedOcrResult(
                        db = db,
                        mediaId = numericId,
                        expectedDateModified = targetItem.dateModified
                    )
                } else {
                    null
                }
                val ocrEngine = com.inferno.gallery.data.ai.OcrEngine.getInstance(context)
                var bestResult = cachedOcr
                if (bestResult != null) {
                    foundRects = matchBoxes(bestResult)
                    imgSize = androidx.compose.ui.geometry.Size(
                        bestResult.imageWidth.toFloat(),
                        bestResult.imageHeight.toFloat()
                    )
                } else if (ocrEngine.isModelDownloaded()) {
                    val fastResult = ocrEngine.recognizeUriForViewer(context, targetUri, targetItem.path)
                    if (fastResult != null) {
                        bestResult = fastResult
                        if (numericId != null) {
                            withContext(kotlinx.coroutines.NonCancellable) {
                                com.inferno.gallery.data.db.DatabaseProvider.saveCachedOcrResult(
                                    db = db,
                                    mediaId = numericId,
                                    dateModified = targetItem.dateModified,
                                    result = fastResult
                                )
                            }
                        }
                        foundRects = matchBoxes(fastResult)
                        imgSize = androidx.compose.ui.geometry.Size(
                            fastResult.imageWidth.toFloat(),
                            fastResult.imageHeight.toFloat()
                        )
                    }
                }

                // Fallback high-resolution pass only when query wasn't found in cached/fast layout
                if (foundRects.isEmpty() && ocrEngine.isModelDownloaded()) {
                    val hiResResult = ocrEngine.recognizeUri(
                        context = context,
                        uri = targetUri,
                        filePath = targetItem.path,
                        maxDim = 2048
                    )
                    if (hiResResult != null) {
                        val hiResMatches = matchBoxes(hiResResult)
                        if (hiResMatches.isNotEmpty() || hiResResult.lines.size > (bestResult?.lines?.size ?: 0)) {
                            if (numericId != null) {
                                withContext(kotlinx.coroutines.NonCancellable) {
                                    com.inferno.gallery.data.db.DatabaseProvider.saveCachedOcrResult(
                                        db = db,
                                        mediaId = numericId,
                                        dateModified = targetItem.dateModified,
                                        result = hiResResult
                                    )
                                }
                            }
                            if (hiResMatches.isNotEmpty()) {
                                foundRects = hiResMatches
                                imgSize = androidx.compose.ui.geometry.Size(
                                    hiResResult.imageWidth.toFloat(),
                                    hiResResult.imageHeight.toFloat()
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("DetailScreen", "OCR highlight failed", e)
            }
        }

        if (currentItem?.id == targetItem.id) {
            highlightOwnerMediaId = targetItem.id
            highlightRects = foundRects
            highlightImageSize = imgSize
            if (foundRects.isNotEmpty()) {
                highlightOverlayVisible = true
                highlightSpotlightVisible = true
                kotlinx.coroutines.delay(1600L)
                if (highlightOwnerMediaId == targetItem.id) {
                    highlightSpotlightVisible = false
                }
                kotlinx.coroutines.delay(4400L)
                if (highlightOwnerMediaId == targetItem.id) {
                    highlightOverlayVisible = false
                }
            } else {
                highlightOverlayVisible = false
                highlightSpotlightVisible = false
            }
        }
    }

    val screenWidth = context.resources.displayMetrics.widthPixels.toFloat()
    val screenHeight = context.resources.displayMetrics.heightPixels.toFloat()

    val isFromSearch = bucketName == com.inferno.gallery.data.BucketNames.SEARCH_TEXT ||
                       bucketName == com.inferno.gallery.data.BucketNames.SEARCH_SMART ||
                       bucketName == "search_text" ||
                       bucketName == "search_smart" ||
                       !highlightText.isNullOrBlank()

    var showUi by remember { mutableStateOf(!isFromSearch) }
    var isFilmstripOverview by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showInfoCard by remember { mutableStateOf(false) }
    var showAskSiSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showCopySheet by remember { mutableStateOf(false) }
    var showMoveSheet by remember { mutableStateOf(false) }
    var isMotionPlaying by remember { mutableStateOf(false) }
    var isMotionLooping by remember { mutableStateOf(false) }
    var isVideoScrubbing by remember { mutableStateOf(false) }
    var isFilmstripScrolling by remember { mutableStateOf(false) }
    var isStackMenuOpen by remember { mutableStateOf(false) }
    var userInteractionTrigger by remember { mutableLongStateOf(0L) }

    val isAnyToolOrMenuOpen = showMoreMenu ||
                              showInfoCard ||
                              showAskSiSheet ||
                              showRenameDialog ||
                              showDeleteConfirmDialog ||
                              showCopySheet ||
                              showMoveSheet ||
                              isFilmstripOverview ||
                              isMotionPlaying ||
                              isMotionLooping ||
                              isVideoScrubbing ||
                              isFilmstripScrolling ||
                              isStackMenuOpen ||
                              textSelectionModeActive ||
                              isOcrRecognizing ||
                              showOcrModelDownloadSheet ||
                              pendingKeepBestConfirm != null

    val hdrDisplayEnabled by settingsRepo.hdrDisplayEnabledFlow.collectAsState(initial = true)
    val ultraHdrMap = remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
    val isCurrentItemUltraHdr = currentItem?.let { ultraHdrMap[it.uri.toString()] } == true
    val isHdrSupported = remember(context) { UltraHdrHelper.isHdrSupported(context) }
    val shouldEnableHdr = isCurrentItemUltraHdr && hdrDisplayEnabled && !isFilmstripOverview && isHdrSupported

    // Dynamically manages Window HDR color mode for Ultra HDR photos per Android 14+ guidance
    DisposableEffect(shouldEnableHdr, window) {
        if (shouldEnableHdr) {
            UltraHdrHelper.setWindowHdrMode(window, true)
            onDispose {
                UltraHdrHelper.setWindowHdrMode(window, false)
            }
        } else {
            UltraHdrHelper.setWindowHdrMode(window, false)
            onDispose {}
        }
    }

    val overviewProgress by animateFloatAsState(
        targetValue = if (isFilmstripOverview) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "overviewProgress"
    )

    // Exit overview mode on hardware/gesture back with predictive back
    PredictiveBackHandler(enabled = isFilmstripOverview) { progressFlow ->
        try {
            progressFlow.collect { }
            isFilmstripOverview = false
            showUi = true
        } catch (e: CancellationException) {
            // Keep overview open if cancelled
        }
    }

    // Auto hide UI after 4 seconds of inactivity — never hide if user is using any tools or opened 3-dot menu
    LaunchedEffect(
        showUi,
        pagerState.isScrollInProgress,
        pagerState.currentPage,
        isAnyToolOrMenuOpen,
        userInteractionTrigger
    ) {
        if (showUi && !isAnyToolOrMenuOpen) {
            kotlinx.coroutines.delay(4000)
            showUi = false
        }
    }

    LaunchedEffect(isAnyToolOrMenuOpen) {
        if (isAnyToolOrMenuOpen) {
            showUi = true
        }
    }

    var currentScale by remember { mutableStateOf(1f) }
    var pendingDeleteItem by remember { mutableStateOf<GalleryItem?>(null) }
    var pendingDeletePage by remember { mutableStateOf<Int?>(null) }
    var pendingDeleteWasPermanent by remember { mutableStateOf(false) }
    
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val itemToDelete = pendingDeleteItem
            val deletedUri = itemToDelete?.uri?.toString()
            if (deletedUri != null) {
                if (pendingDeleteWasPermanent || bucketName == "Trash" || itemToDelete?.bucketName == "Trash") {
                    viewModel.deleteMediaPermanentlyOptimistically(deletedUri)
                } else {
                    viewModel.removeMediaOptimistically(deletedUri)
                }
            }
        }
        pendingDeletePage = null
        pendingDeleteItem = null
        pendingDeleteWasPermanent = false
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val itemToRestore = pendingDeleteItem
            val restoredUri = itemToRestore?.uri?.toString()
            if (restoredUri != null) {
                viewModel.restoreMediaOptimistically(restoredUri)
            }
        }
        pendingDeletePage = null
        pendingDeleteItem = null
    }

    // Auto-navigate after delete: if list becomes empty, go back; clamp if at the end
    LaunchedEffect(galleryItems.size) {
        if (galleryItems.isEmpty()) {
            if (!hasNavigatedBack) {
                hasNavigatedBack = true
                showUi = false
                onBack()
            }
        } else if (pagerState.currentPage >= galleryItems.size) {
            pagerState.scrollToPage(galleryItems.size - 1)
        }
    }

    var pendingRenameItem by remember { mutableStateOf<GalleryItem?>(null) }
    var pendingRenameNewName by remember { mutableStateOf("") }

    val renameLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val item = pendingRenameItem
            val name = pendingRenameNewName
            if (item != null && name.isNotBlank()) {
                viewModel.renameMedia(context, item, name) {
                    // Fallback
                }
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(pagerState.currentPage) {
        flushPendingRotation()
    }

    androidx.compose.runtime.DisposableEffect(useFullScreenGlobal, isDarkTheme) {
        val prevLightStatusBars = insetsController?.isAppearanceLightStatusBars ?: false
        val prevLightNavBars = insetsController?.isAppearanceLightNavigationBars ?: false
        if (window != null && insetsController != null) {
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
            insetsController.isAppearanceLightStatusBars = !isDarkTheme
            insetsController.isAppearanceLightNavigationBars = !isDarkTheme
            
            if (useFullScreenGlobal) {
                // Global full screen mode is enabled -> hide system bars
                insetsController.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                insetsController.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                // Global full screen mode is disabled -> show system bars
                insetsController.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
        }
        
        onDispose {
            // Restore to the global state when leaving DetailScreen
            if (window != null && insetsController != null) {
                insetsController.isAppearanceLightStatusBars = prevLightStatusBars
                insetsController.isAppearanceLightNavigationBars = prevLightNavBars
                if (!useFullScreenGlobal) {
                    insetsController.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                } else {
                    insetsController.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                    insetsController.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            }
        }
    }

    // Single-tap immersive mode: system bars follow the viewer chrome toggle.
    // Skipped when the global full-screen setting already keeps system bars hidden,
    // and never hide system bars while closing so underlying top/bottom bars don't jump/blink.
    LaunchedEffect(showUi, useFullScreenGlobal, isDarkTheme, hasNavigatedBack) {
        if (insetsController != null && !useFullScreenGlobal) {
            if (showUi || hasNavigatedBack) {
                insetsController.isAppearanceLightStatusBars = !isDarkTheme
                insetsController.isAppearanceLightNavigationBars = !isDarkTheme
                insetsController.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            } else {
                insetsController.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                insetsController.systemBarsBehavior =
                    androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        }
    }

    if (showDeleteConfirmDialog && pendingDeleteItem != null) {
        val item = pendingDeleteItem!!
        var dialogSkipConfirm by remember { mutableStateOf(viewModel.sessionSkipDeleteConfirmation) }
        var dialogSkipRecycleBin by remember { mutableStateOf(viewModel.sessionSkipRecycleBin) }
        val isPermanent = dialogSkipRecycleBin

        com.inferno.gallery.ui.components.PhotonDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = stringResource(
                if (isPermanent) R.string.dialog_delete_perm_one_title else R.string.dialog_move_trash_one_title
            ),
            subtitle = stringResource(
                if (isPermanent) R.string.dialog_delete_perm_one_sub else R.string.dialog_move_trash_30d_sub
            ),
            icon = androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_ms_delete),
            confirmText = stringResource(
                if (isPermanent) R.string.action_delete_forever else R.string.stack_keep_best_confirm_action
            ),
            isDanger = isPermanent,
            onConfirm = {
                showDeleteConfirmDialog = false
                pendingDeleteWasPermanent = isPermanent
                viewModel.setTrashSessionOptions(dialogSkipConfirm, dialogSkipRecycleBin)
                if (dialogSkipConfirm) {
                    android.widget.Toast.makeText(
                        context,
                        resources.getString(
                            if (dialogSkipRecycleBin) R.string.toast_session_direct_delete
                            else R.string.toast_session_quick_trash
                        ),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
                coroutineScope.launch(Dispatchers.IO) {
                    try {
                        val normUri = com.inferno.gallery.data.MediaUriUtils.normalizeMediaUri(item.uri)
                        val intentSender = if (isPermanent) {
                            MediaStore.createDeleteRequest(
                                context.contentResolver,
                                listOf(normUri)
                            ).intentSender
                        } else {
                            MediaStore.createTrashRequest(
                                context.contentResolver,
                                listOf(normUri),
                                true
                            ).intentSender
                        }
                        val request = IntentSenderRequest.Builder(intentSender).build()
                        withContext(Dispatchers.Main) {
                            launcher.launch(request)
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            if (e is IllegalArgumentException && e.message?.contains("Invalid Uri") == true) {
                                viewModel.deleteMediaPermanentlyOptimistically(item.uri.toString())
                                android.widget.Toast.makeText(context, resources.getString(R.string.toast_item_missing), android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    resources.getString(R.string.toast_unable_delete, e.message ?: ""),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                }
            },
            dismissText = stringResource(R.string.action_cancel),
            onDismiss = { showDeleteConfirmDialog = false },
            content = {
                com.inferno.gallery.ui.components.TrashSessionOptions(
                    skipConfirm = dialogSkipConfirm,
                    onSkipConfirmChange = { dialogSkipConfirm = it },
                    skipRecycleBin = dialogSkipRecycleBin,
                    onSkipRecycleBinChange = { dialogSkipRecycleBin = it }
                )
            }
        )
    }

    if (showRenameDialog && currentItem != null) {
        var renameText by remember(currentItem) { mutableStateOf(currentItem.name.substringBeforeLast('.')) }
        val ext = remember(currentItem) { currentItem.name.substringAfterLast('.', "") }
        val isChanged = renameText.isNotBlank() && (if (ext.isNotEmpty()) "$renameText.$ext" else renameText) != currentItem.name
        com.inferno.gallery.ui.components.PhotonDialog(
            onDismissRequest = { showRenameDialog = false },
            title = stringResource(R.string.dialog_rename_title),
            subtitle = if (ext.isNotEmpty()) ".$ext" else null,
            icon = androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.ic_ms_edit),
            confirmText = stringResource(R.string.action_save),
            isConfirmEnabled = isChanged,
            onConfirm = {
                val trimmed = renameText.trim()
                if (trimmed.isNotEmpty()) {
                    val finalNewName = if (ext.isNotEmpty()) "$trimmed.$ext" else trimmed
                    if (finalNewName != currentItem.name) {
                        viewModel.renameMedia(context, currentItem, finalNewName) { pendingIntent ->
                            pendingRenameItem = currentItem
                            pendingRenameNewName = finalNewName
                            renameLauncher.launch(
                                androidx.activity.result.IntentSenderRequest.Builder(pendingIntent).build()
                            )
                        }
                    }
                }
                showRenameDialog = false
            },
            dismissText = stringResource(R.string.action_cancel),
            onDismiss = { showRenameDialog = false },
            content = {
                androidx.compose.material3.OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { androidx.compose.material3.Text(stringResource(R.string.dialog_rename_label)) },
                    trailingIcon = if (ext.isNotEmpty()) {
                        {
                            androidx.compose.material3.Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                androidx.compose.material3.Text(
                                    text = ".$ext",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    } else null,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        )
    }

    if (showCopySheet && currentItem != null) {
        val allAlbumsList by viewModel.allAlbums.collectAsState()
        AlbumPickerSheet(
            title = stringResource(R.string.sheet_copy_to_album),
            itemCount = 1,
            albums = allAlbumsList,
            showPrivateSpaceOption = false,
            confirmPathButtonText = stringResource(R.string.sheet_copy_here),
            onDismissRequest = { showCopySheet = false },
            onSelectAlbum = { bucket ->
                showCopySheet = false
                viewModel.copyMedia(listOf(currentItem.uri), bucket)
            },
            onSelectPath = { path ->
                showCopySheet = false
                viewModel.copyMediaToPath(listOf(currentItem.uri), path)
            }
        )
    }

    var pendingVaultHideAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    if (showMoveSheet && currentItem != null) {
        val allAlbumsList by viewModel.allAlbums.collectAsState()
        AlbumPickerSheet(
            title = stringResource(R.string.sheet_move_to_album),
            itemCount = 1,
            albums = allAlbumsList,
            showPrivateSpaceOption = true,
            confirmPathButtonText = stringResource(R.string.sheet_move_here),
            onDismissRequest = { showMoveSheet = false },
            onSelectAlbum = { bucket ->
                showMoveSheet = false
                viewModel.moveMedia(listOf(currentItem.uri), bucket)
            },
            onSelectPath = { path ->
                showMoveSheet = false
                viewModel.moveMediaToPath(listOf(currentItem.uri), path)
            },
            onSelectPrivateSpace = {
                showMoveSheet = false
                val activity = context as? androidx.fragment.app.FragmentActivity
                if (activity != null) {
                    viewModel.vaultAuthManager.authenticateForHide(
                        activity = activity,
                        itemCount = 1,
                        onAuthenticated = {
                            viewModel.hideMedia(listOf(currentItem.uri), lockAfter = true)
                            safeOnBack()
                        },
                        onRequirePinDialog = { pendingVaultHideAction = it }
                    )
                }
            }
        )
    }

    pendingVaultHideAction?.let { action ->
        com.inferno.gallery.ui.vault.VaultPinVerifyDialog(
            vaultAuthManager = viewModel.vaultAuthManager,
            onVerified = {
                pendingVaultHideAction = null
                action()
            },
            onDismiss = { pendingVaultHideAction = null }
        )
    }

    var currentExif by remember { mutableStateOf<DetailedExifData?>(null) }
    
    var motionPhotoInfo by remember { mutableStateOf<MotionPhotoInfo?>(null) }
    var extractedMotionVideo by remember { mutableStateOf<java.io.File?>(null) }

    androidx.compose.runtime.LaunchedEffect(currentItem) {
        isMotionPlaying = false
        isMotionLooping = false
        extractedMotionVideo = null
        motionPhotoInfo = null
        if (currentItem != null && !currentItem.isVideo) {
            val info = MotionPhotoHelper.getMotionPhotoInfo(context, currentItem)
            motionPhotoInfo = info
            if (info.isMotionPhoto) {
                extractedMotionVideo = MotionPhotoHelper.getOrExtractMotionVideo(context, currentItem, info)
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(currentItem, showInfoCard, showAskSiSheet) {
        val item = currentItem ?: return@LaunchedEffect
        if (showInfoCard) {
            currentExif = extractDetailedExif(context, item)
            viewModel.loadSiMediaDescription(item.uri, item.path)
        }
        if (showAskSiSheet) {
            viewModel.loadSiMediaDescription(item.uri, item.path)
        }
    }

    // ── Swipe-to-dismiss state ─────────────────────────────────────────────
    // Vertical drag offset (px). When the user drags the image downward at
    // 1× zoom, this translates the pager and fades the black scrim.
    val dismissOffsetY = remember { Animatable(0f) }
    val dismissProgress = (dismissOffsetY.value.coerceAtLeast(0f) / 600f).coerceIn(0f, 1f)
    var isPredictiveBacking by remember { mutableStateOf(false) }
    var predictiveProgress by remember { mutableFloatStateOf(0f) }
    var predictiveOffsetX by remember { mutableFloatStateOf(0f) }
    val predictiveOffsetYAnim = remember { Animatable(0f) }
    val transitionProgress = containerProgress.value.coerceIn(0f, 1f)
    val predictiveFade = if (launchBounds == null) (1f - predictiveProgress * 0.42f) else 1f
    val bgAlpha = ((1f - dismissProgress) * transitionProgress * predictiveFade).coerceIn(0f, 1f)
    val dismissScale = (1f - dismissProgress * 0.15f) * (if (launchBounds == null) (1f - predictiveProgress * 0.14f) else 1f)

    val latestActiveUri by androidx.compose.runtime.rememberUpdatedState(currentItem?.uri?.toString())

    val safeOnBackImpl: () -> Unit = remember(onBack, launchBounds) {
        {
            if (!hasNavigatedBack) {
                hasNavigatedBack = true
                showUi = false
                sharedVideoPlayerHolder.pause()
                flushPendingRotation()
                if (launchBounds != null) {
                    coroutineScope.launch {
                        val activeUri = latestActiveUri
                        val resolved = activeUri?.let {
                            com.inferno.gallery.ui.components.MediaTransitionRegistry.resolveBounds(it)
                        } ?: launchBounds.rect
                        closingTargetRect = resolved
                        launch {
                            if (dismissOffsetY.value != 0f) {
                                dismissOffsetY.animateTo(0f, MotionTokens.sharedElementSpring())
                            }
                        }
                        containerProgress.animateTo(0f, MotionTokens.sharedElementSpring())
                        onBack()
                    }
                } else {
                    onBack()
                }
            }
        }
    }
    safeOnBackDelegate = safeOnBackImpl

    val density = LocalDensity.current
    val edgeNudgePx = with(density) { 40.dp.toPx() }
    val verticalNudgePx = with(density) { 18.dp.toPx() }

    BackHandler(enabled = textSelectionModeActive && !isFilmstripOverview && !hasNavigatedBack) {
        if (textSelectionRange != null) {
            textSelectionRange = null
            isDraggingTextSelection = false
        } else {
            textSelectionModeActive = false
            isDraggingTextSelection = false
        }
    }

    PredictiveBackHandler(enabled = !isFilmstripOverview && !hasNavigatedBack && !textSelectionModeActive) { progressFlow ->
        isPredictiveBacking = true
        predictiveProgress = 0f
        if (launchBounds != null) {
            val activeUri = latestActiveUri
            closingTargetRect = activeUri?.let {
                com.inferno.gallery.ui.components.MediaTransitionRegistry.resolveBounds(it)
            } ?: launchBounds.rect
        }
        try {
            progressFlow.collect { backEvent ->
                val p = backEvent.progress.coerceIn(0f, 1f)
                predictiveProgress = p
                if (launchBounds != null) {
                    containerProgress.snapTo((1f - p * 0.48f).coerceIn(0.48f, 1f))
                } else {
                    val dir = if (backEvent.swipeEdge == androidx.activity.BackEventCompat.EDGE_LEFT) 1f else -1f
                    predictiveOffsetX = dir * p * edgeNudgePx
                    predictiveOffsetYAnim.snapTo(p * verticalNudgePx)
                }
            }
            isPredictiveBacking = false
            predictiveProgress = 0f
            predictiveOffsetX = 0f
            coroutineScope.launch { predictiveOffsetYAnim.snapTo(0f) }
            safeOnBack()
        } catch (e: CancellationException) {
            closingTargetRect = null
            val startP = predictiveProgress
            val startX = predictiveOffsetX
            // Launch on coroutineScope so the cancelled PredictiveBackHandler job does not abort animateTo.
            coroutineScope.launch {
                launch {
                    androidx.compose.animation.core.animate(
                        initialValue = startP,
                        targetValue = 0f,
                        animationSpec = MotionTokens.snappySpring()
                    ) { v, _ -> predictiveProgress = v }
                }
                launch {
                    androidx.compose.animation.core.animate(
                        initialValue = startX,
                        targetValue = 0f,
                        animationSpec = MotionTokens.snappySpring()
                    ) { v, _ -> predictiveOffsetX = v }
                }
                if (launchBounds != null) {
                    launch { containerProgress.animateTo(1f, MotionTokens.sharedElementSpring()) }
                } else {
                    launch { predictiveOffsetYAnim.animateTo(0f, MotionTokens.snappySpring()) }
                }
            }
        } finally {
            isPredictiveBacking = false
        }
    }

    var containerSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }

    val animatedCanvasBg by animateColorAsState(
        targetValue = if (!showUi || isDarkTheme) OneUiGray.G100 else baseCanvasColor,
        animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Default),
        label = "viewerCanvasBg"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .background(animatedCanvasBg.copy(alpha = bgAlpha)),
        contentAlignment = Alignment.Center
    ) {

        if (viewerBlurEffect && currentItem != null) {
            val blurRequest = remember(currentItem.uri, currentItem.id, currentItem.dateModified, placeholderSizePx) {
                ImageRequest.Builder(context)
                    .data(currentItem.uri)
                    .size(96, 96)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .placeholderMemoryCacheKey(thumbnailMemoryKey(currentItem.id, placeholderSizePx, currentItem.dateModified))
                    .crossfade(true)
                    .build()
            }
            val centerScrimAlpha = if (isDarkTheme) 0.44f else 0.52f
            val topScrimAlpha = if (isDarkTheme) 0.62f else 0.68f
            val bottomScrimAlpha = if (isDarkTheme) 0.64f else 0.70f
            val imageAlpha = (if (isDarkTheme) 0.90f else 0.88f) * bgAlpha
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = blurRequest,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.28f
                            scaleY = 1.28f
                        }
                        .blur(72.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                        .alpha(imageAlpha)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to baseCanvasColor.copy(alpha = topScrimAlpha * bgAlpha),
                                0.28f to baseCanvasColor.copy(alpha = centerScrimAlpha * bgAlpha),
                                0.72f to baseCanvasColor.copy(alpha = centerScrimAlpha * bgAlpha),
                                1f to baseCanvasColor.copy(alpha = bottomScrimAlpha * bgAlpha)
                            )
                        )
                )
            }
        }



        // NOTE: geometry is computed from the layer/shape's own draw-time `size`, NOT from
        // `containerSize` (which is only known after the first layout pass via onSizeChanged).
        // Depending on containerSize caused a one-frame full-screen "blink" before the morph began.
        val isContainerMorphing = launchBounds != null && transitionProgress < 0.999f

        val containerClipModifier = if (isContainerMorphing && launchBounds != null) {
            val activeRect = closingTargetRect ?: launchBounds.rect
            val startRadiusPx = with(density) { launchBounds.cornerRadiusDp.dp.toPx() }
            val progress = transitionProgress
            val clipShape = androidx.compose.foundation.shape.GenericShape { size, _ ->
                val w = size.width
                val h = size.height
                val curRadiusPx = androidx.compose.ui.util.lerp(startRadiusPx, 0f, progress)
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = androidx.compose.ui.util.lerp(activeRect.left, 0f, progress),
                        top = androidx.compose.ui.util.lerp(activeRect.top, 0f, progress),
                        right = androidx.compose.ui.util.lerp(activeRect.right, w, progress),
                        bottom = androidx.compose.ui.util.lerp(activeRect.bottom, h, progress),
                        radiusX = curRadiusPx,
                        radiusY = curRadiusPx
                    )
                )
            }
            Modifier.graphicsLayer {
                shape = clipShape
                clip = true
            }
        } else if (launchBounds == null && predictiveProgress > 0.001f) {
            val radius = with(density) { (28.dp * predictiveProgress).toPx() }
            val p = predictiveProgress
            val clipShape = androidx.compose.foundation.shape.GenericShape { size, _ ->
                val cardScale = (1f - p * 0.14f) * (1f - dismissProgress * 0.15f)
                val cx = size.width * 0.5f + predictiveOffsetX
                val cy = size.height * 0.5f + dismissOffsetY.value + predictiveOffsetYAnim.value
                val halfW = size.width * 0.5f * cardScale
                val halfH = size.height * 0.5f * cardScale
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = cx - halfW,
                        top = cy - halfH,
                        right = cx + halfW,
                        bottom = cy + halfH,
                        radiusX = radius,
                        radiusY = radius
                    )
                )
            }
            Modifier.graphicsLayer {
                shape = clipShape
                clip = true
            }
        } else {
            Modifier
        }

        val pagerTransformModifier = if (isContainerMorphing && launchBounds != null) {
            val activeRect = closingTargetRect ?: launchBounds.rect
            val progress = transitionProgress
            Modifier.graphicsLayer {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) {
                    alpha = 0f
                    return@graphicsLayer
                }
                val curLeft = androidx.compose.ui.util.lerp(activeRect.left, 0f, progress)
                val curTop = androidx.compose.ui.util.lerp(activeRect.top, 0f, progress)
                val curRight = androidx.compose.ui.util.lerp(activeRect.right, w, progress)
                val curBottom = androidx.compose.ui.util.lerp(activeRect.bottom, h, progress)
                val curW = (curRight - curLeft).coerceAtLeast(1f)
                val curH = (curBottom - curTop).coerceAtLeast(1f)
                val uniformScale = maxOf(curW / w, curH / h).coerceAtLeast(0.05f)
                translationX = (curLeft + curRight) * 0.5f - w * 0.5f
                translationY = (curTop + curBottom) * 0.5f - h * 0.5f + dismissOffsetY.value
                scaleX = uniformScale * dismissScale
                scaleY = uniformScale * dismissScale
            }
        } else {
            Modifier.graphicsLayer {
                translationX = predictiveOffsetX
                translationY = dismissOffsetY.value + predictiveOffsetYAnim.value
                scaleX = dismissScale
                scaleY = dismissScale
            }
        }

        Box(modifier = Modifier.fillMaxSize().hazeSource(viewerHazeState).then(containerClipModifier)) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = ((currentScale <= 1.05f && kotlin.math.abs(dismissOffsetY.value) < 4f) || isFilmstripOverview) && !isDraggingTextSelection,
            modifier = Modifier
                .fillMaxSize()
                .then(pagerTransformModifier)
                .pointerInput(currentScale, textSelectionModeActive, isDraggingTextSelection) {
                    // Swipe down to dismiss, swipe up to inspect EXIF details (when not zoomed).
                    if (currentScale > 1.05f || textSelectionModeActive || isDraggingTextSelection) return@pointerInput
                    val dismissThreshold = 200f
                    val velocityThreshold = 800f
                    val infoSwipeThreshold = 85f
                    val infoVelocityThreshold = 650f
                    val velocityTracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            velocityTracker.resetTracking()
                        },
                        onDragEnd = {
                            val velocity = velocityTracker.calculateVelocity().y
                            coroutineScope.launch {
                                val current = dismissOffsetY.value
                                if (current > dismissThreshold || velocity > velocityThreshold) {
                                    // Swipe down → commit dismiss transition
                                    safeOnBack()
                                } else if (current < -infoSwipeThreshold || velocity < -infoVelocityThreshold) {
                                    // Swipe up → snap image back and open EXIF details sheet
                                    showInfoCard = true
                                    dismissOffsetY.animateTo(
                                        0f,
                                        animationSpec = MotionTokens.snappySpring()
                                    )
                                } else {
                                    // Snap back with spring
                                    dismissOffsetY.animateTo(
                                        0f,
                                        animationSpec = MotionTokens.snappySpring()
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                dismissOffsetY.animateTo(
                                    0f,
                                    animationSpec = MotionTokens.snappySpring()
                                )
                            }
                        }
                    ) { change, dragAmount ->
                        velocityTracker.addPointerInputChange(change)
                        coroutineScope.launch {
                            val next = dismissOffsetY.value + dragAmount
                            val clamped = if (next < 0f) {
                                (dismissOffsetY.value + dragAmount * 0.42f).coerceAtLeast(-160f)
                            } else {
                                next
                            }
                            dismissOffsetY.snapTo(clamped)
                        }
                    }
                },
            key = { page -> galleryItems.getOrNull(page)?.id ?: page.toString() },
            contentPadding = PaddingValues(horizontal = (72.dp * overviewProgress.coerceIn(0f, 1f))),
            pageSpacing = (12.dp * overviewProgress.coerceIn(0f, 1f)),
        ) { page ->
            val item = galleryItems.getOrNull(page) ?: return@HorizontalPager
            val resolvedUri by produceState(initialValue = item.uri, key1 = item) {
                value = item.uri
            }

            val request: coil3.request.ImageRequest = remember(resolvedUri, item.id, item.dateModified, placeholderSizePx) {
                ImageRequest.Builder(context)
                    .data(resolvedUri)
                    .size(2560, 2560)
                    .precision(coil3.size.Precision.INEXACT)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .memoryCacheKey("${resolvedUri}@${item.dateModified}")
                    .diskCacheKey("${resolvedUri}@${item.dateModified}")
                    // Reuse the exact thumbnail the grid already has cached for this column
                    // count, so the tap-to-detail hand-off shows the image immediately.
                    .placeholderMemoryCacheKey(thumbnailMemoryKey(item.id, placeholderSizePx, item.dateModified))
                    .crossfade(false)
                    .build()
            }
            

            
            var imageAspectRatio by remember(item) { mutableStateOf(1f) }
            var detectedBarcodeLinks by remember(item.id) {
                mutableStateOf<List<com.inferno.gallery.data.ai.DetectedBarcodeLink>>(emptyList())
            }
            androidx.compose.runtime.LaunchedEffect(item.id, pagerState.currentPage) {
                if (pagerState.currentPage == page && !item.isVideo) {
                    detectedBarcodeLinks = com.inferno.gallery.data.ai.BarcodeLinkDetector.detectLinks(
                        context = context,
                        uri = item.uri,
                        filePath = item.path
                    )
                }
            }
            val scale = remember(item.id) { androidx.compose.runtime.mutableFloatStateOf(1f) }
            val offsetX = remember(item.id) { androidx.compose.runtime.mutableFloatStateOf(0f) }
            val offsetY = remember(item.id) { androidx.compose.runtime.mutableFloatStateOf(0f) }
            val animJob = remember(item.id) { androidx.compose.runtime.mutableStateOf<kotlinx.coroutines.Job?>(null) }
            val currentTargetRot = targetRotationMap[item.id] ?: 0f
            val animRotation = remember(item.id) { androidx.compose.animation.core.Animatable(currentTargetRot) }
            DisposableEffect(item.id) {
                animRotationMap[item.id] = animRotation
                onDispose { animRotationMap.remove(item.id) }
            }

            androidx.compose.runtime.LaunchedEffect(pagerState.currentPage, item.id) {
                if (pagerState.currentPage != page) {
                    scale.floatValue = 1f
                    offsetX.floatValue = 0f
                    offsetY.floatValue = 0f
                    isMotionPlaying = false
                } else {
                    currentScale = scale.floatValue
                    viewModel.recordMediaView(item.id)
                }
            }
            
            val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
            val absoluteOffset = kotlin.math.abs(pageOffset)
            // Normal (non-overview) subtle transform
            val normalPagerScale = 1f - (absoluteOffset.coerceIn(0f, 1f) * 0.05f)
            val normalPagerAlpha = 1f - (absoluteOffset.coerceIn(0f, 1f) * 0.5f)
            // Overview-mode transform: center card 1.0 scale; neighbors 0.88; lerp by overviewProgress
            val overviewCardScale = if (absoluteOffset < 0.5f)
                androidx.compose.ui.util.lerp(normalPagerScale, 0.95f, overviewProgress)
            else
                androidx.compose.ui.util.lerp(normalPagerScale, 0.88f, overviewProgress)
            val overviewCardAlpha = if (absoluteOffset < 0.5f)
                1f
            else
                androidx.compose.ui.util.lerp(normalPagerAlpha, 0.70f, overviewProgress)
            val pagerScale = overviewCardScale
            val pagerAlpha = overviewCardAlpha
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = pagerScale
                        scaleY = pagerScale
                        alpha = pagerAlpha
                    }
            ) {
            androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {

                val parentWidth = constraints.maxWidth.toFloat()
                val parentHeight = constraints.maxHeight.toFloat()
                if (item.isVideo) {
                    with(sharedTransitionScope) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "photo_${item.uri}"),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    enter = fadeIn(MotionTokens.fastEffectsSpec()),
                                    exit = fadeOut(MotionTokens.fastEffectsSpec()),
                                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                                    clipInOverlayDuringTransition = OverlayClip(ShapeLarge),
                                    boundsTransform = { _, _ -> MotionTokens.sharedElementSpring() }
                                )
                        ) {
                            VideoPlayerItem(
                                uri = resolvedUri,
                                isCurrentPage = page == settledVideoPage,
                                showControls = showUi && !isFilmstripOverview && (launchBounds == null || transitionProgress > 0.65f),
                                modifier = Modifier.fillMaxSize(),
                                isFilmstripOverview = isFilmstripOverview,
                                placeholderCacheKey = thumbnailMemoryKey(item.id, placeholderSizePx, item.dateModified),
                                sharedPlayerHolder = sharedVideoPlayerHolder,
                                onScrubbingChanged = { isVideoScrubbing = it },
                                onScaleChanged = { newScale ->
                                    if (page == pagerState.currentPage) {
                                        currentScale = newScale
                                    }
                                },
                                onTap = {
                                    if (isFilmstripOverview) {
                                        coroutineScope.launch {
                                            if (page != pagerState.currentPage) {
                                                pagerState.animateScrollToPage(page)
                                            }
                                            isFilmstripOverview = false
                                            showUi = true
                                        }
                                    } else {
                                        if (showInfoCard || showUi) {
                                            showInfoCard = false
                                            showUi = false
                                        } else {
                                            showUi = true
                                        }
                                    }
                                },
                                onPinchOverview = {
                                    isFilmstripOverview = true
                                    showUi = false
                                },
                                onPinchExpand = {
                                    if (isFilmstripOverview) {
                                        isFilmstripOverview = false
                                        showUi = true
                                    }
                                }
                            )
                        }
                    }
                } else {
                    val textOverlayHaptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                    val latestTextSelectionActive by androidx.compose.runtime.rememberUpdatedState(
                        textSelectionModeActive && textSelectionOwnerMediaId == item.id && page == pagerState.currentPage
                    )
                    val latestOcrWords by androidx.compose.runtime.rememberUpdatedState(selectableOcrWords)
                    val latestOcrImgSize by androidx.compose.runtime.rememberUpdatedState(selectableOcrImageSize)
                    val latestTextRange by androidx.compose.runtime.rememberUpdatedState(textSelectionRange)

                    // Pages the pager builds ahead of time must not develop a RAW file: it would compete
                    // with the photo on screen. They load once the page is shown or swiped towards.
                    val developNow = page == pagerState.currentPage || page == pagerState.targetPage ||
                        !com.inferno.gallery.data.decoder.RawImageHelper.isDng(null, item.name, item.path)

                    with(sharedTransitionScope) {
                        AsyncImage(
                            model = if (developNow) request else null,
                            contentDescription = stringResource(R.string.cd_fullscreen_photo),
                            contentScale = ContentScale.Fit,
                            filterQuality = if (scale.floatValue >= 30f) FilterQuality.None else FilterQuality.Low,
                            onSuccess = { state ->
                                val size = state.painter.intrinsicSize
                                if (size.width > 0f && size.height > 0f && size.width.isFinite() && size.height.isFinite()) {
                                    imageAspectRatio = size.width / size.height
                                }
                                if (!item.isVideo) {
                                    val bitmap = (state.result.image as? BitmapImage)?.bitmap
                                        ?: (try { state.result.image.toBitmap() } catch (_: Throwable) { null })
                                    if (UltraHdrHelper.hasGainmap(bitmap)) {
                                        ultraHdrMap[item.uri.toString()] = true
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "photo_${item.uri}"),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    enter = fadeIn(MotionTokens.fastEffectsSpec()),
                                    exit = fadeOut(MotionTokens.fastEffectsSpec()),
                                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                                    clipInOverlayDuringTransition = OverlayClip(ShapeLarge),
                                    boundsTransform = { _, _ -> MotionTokens.sharedElementSpring() }
                                )
                                // IMPORTANT: pointerInput MUST be before graphicsLayer.
                                // When pointerInput is placed after graphicsLayer, Compose
                                // inverse-transforms all pointer coordinates through the layer's
                                // scale matrix (divides by scaleX/Y). At 5x zoom that makes
                                // calculatePan() return 1/5 of the actual finger delta, causing
                                // pan to be 5x slower than the finger. With pointerInput first
                                // (outer), events arrive in screen/layout space — 1:1 with finger.
                                .pointerInput(page) {
                                    detectTapGestures(
                                        onTap = { tapOffset ->
                                            if (isFilmstripOverview) {
                                                // Tap in overview: navigate to this page if not current, then exit overview
                                                coroutineScope.launch {
                                                    if (page != pagerState.currentPage) {
                                                        pagerState.animateScrollToPage(page)
                                                    }
                                                    isFilmstripOverview = false
                                                    showUi = true
                                                }
                                            } else if (latestTextSelectionActive) {
                                                val imgSize = latestOcrImgSize
                                                val words = latestOcrWords
                                                val proj = if (imgSize != null && words.isNotEmpty()) {
                                                    com.inferno.gallery.ui.components.computeOcrStageProjection(
                                                        stageWidth = size.width.toFloat(),
                                                        stageHeight = size.height.toFloat(),
                                                        imageWidth = imgSize.width,
                                                        imageHeight = imgSize.height,
                                                        zoomScale = scale.floatValue,
                                                        offsetX = offsetX.floatValue,
                                                        offsetY = offsetY.floatValue
                                                    )
                                                } else null
                                                val hitWord = if (proj != null) {
                                                    val imgPt = proj.screenToImage(tapOffset.x, tapOffset.y)
                                                    val tapPadImgPx = 4.dp.toPx() / (proj.fitScale * proj.zoomScale).coerceAtLeast(0.01f)
                                                    com.inferno.gallery.ui.components.findHitWordIndex(
                                                        words = words,
                                                        imageX = imgPt.x,
                                                        imageY = imgPt.y,
                                                        paddingImagePx = tapPadImgPx
                                                    )
                                                } else -1

                                                if (hitWord >= 0) {
                                                    textSelectionRange = hitWord..hitWord
                                                    isDraggingTextSelection = false
                                                    textOverlayHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                                } else if (latestTextRange != null) {
                                                    textSelectionRange = null
                                                    isDraggingTextSelection = false
                                                } else {
                                                    textSelectionModeActive = false
                                                    isDraggingTextSelection = false
                                                    showUi = true
                                                }
                                            } else {
                                                if (highlightOverlayVisible) {
                                                    activeHighlight = null
                                                    highlightOverlayVisible = false
                                                    highlightSpotlightVisible = false
                                                }
                                                if (showInfoCard || showUi) {
                                                    showInfoCard = false
                                                    showUi = false
                                                } else {
                                                    showUi = true
                                                }
                                            }
                                        },
                                        onLongPress = { pressOffset ->
                                            var handledByText = false
                                            if (!isFilmstripOverview && latestTextSelectionActive) {
                                                val imgSize = latestOcrImgSize
                                                val words = latestOcrWords
                                                val proj = if (imgSize != null && words.isNotEmpty()) {
                                                    com.inferno.gallery.ui.components.computeOcrStageProjection(
                                                        stageWidth = size.width.toFloat(),
                                                        stageHeight = size.height.toFloat(),
                                                        imageWidth = imgSize.width,
                                                        imageHeight = imgSize.height,
                                                        zoomScale = scale.floatValue,
                                                        offsetX = offsetX.floatValue,
                                                        offsetY = offsetY.floatValue
                                                    )
                                                } else null
                                                if (proj != null) {
                                                    val imgPt = proj.screenToImage(pressOffset.x, pressOffset.y)
                                                    val padImgPx = 6.dp.toPx() / (proj.fitScale * proj.zoomScale).coerceAtLeast(0.01f)
                                                    val hitWord = com.inferno.gallery.ui.components.findHitWordIndex(
                                                        words = words,
                                                        imageX = imgPt.x,
                                                        imageY = imgPt.y,
                                                        paddingImagePx = padImgPx
                                                    )
                                                    if (hitWord >= 0) {
                                                        textSelectionRange = com.inferno.gallery.ui.components.findLineWordRange(words, hitWord)
                                                        isDraggingTextSelection = false
                                                        textOverlayHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                        handledByText = true
                                                    }
                                                }
                                            }
                                            if (!handledByText && !isFilmstripOverview && viewerSubjectCutoutEnabled && !item.isVideo && item.localExists) {
                                                isMotionPlaying = false
                                                isMotionLooping = false
                                                textOverlayHaptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                val edgeSam = com.inferno.gallery.data.ai.EdgeSamEngine.getInstance(context)
                                                if (!edgeSam.isModelDownloaded()) {
                                                    showCutoutDownloadSheet = true
                                                } else {
                                                    val stageW = size.width.toFloat()
                                                    val stageH = size.height.toFloat()
                                                    val snapScale = scale.floatValue
                                                    val snapOffX = offsetX.floatValue
                                                    val snapOffY = offsetY.floatValue
                                                    cutoutJob?.cancel()
                                                    cutoutTapPoint = pressOffset
                                                    isSubjectSegmenting = true
                                                    activeCutoutResult = null
                                                    cutoutOwnerMediaId = item.id
                                                    cutoutJob = coroutineScope.launch {
                                                        val targetUri = resolvedCurrentUri ?: item.uri
                                                        val decoded = withContext(Dispatchers.IO) {
                                                            com.inferno.gallery.data.ai.FaceScanHelper.decodeSampledBitmap(
                                                                context = context,
                                                                filePath = "",
                                                                uri = targetUri,
                                                                maxDimension = 1600
                                                            )
                                                        }
                                                        if (decoded == null) {
                                                            isSubjectSegmenting = false
                                                            return@launch
                                                        }
                                                        val proj = com.inferno.gallery.ui.components.computeOcrStageProjection(
                                                            stageWidth = stageW,
                                                            stageHeight = stageH,
                                                            imageWidth = decoded.width.toFloat(),
                                                            imageHeight = decoded.height.toFloat(),
                                                            zoomScale = snapScale,
                                                            offsetX = snapOffX,
                                                            offsetY = snapOffY
                                                        )
                                                        if (proj == null) {
                                                            if (!decoded.isRecycled) decoded.recycle()
                                                            isSubjectSegmenting = false
                                                            return@launch
                                                        }
                                                        val imgPt = proj.screenToImage(pressOffset.x, pressOffset.y)
                                                        val result = edgeSam.segmentAtPoint(
                                                            sourceBitmap = decoded,
                                                            imageX = imgPt.x,
                                                            imageY = imgPt.y,
                                                            cacheKey = item.id
                                                        )
                                                        cutoutSourceWidth = decoded.width
                                                        cutoutSourceHeight = decoded.height
                                                        if (!decoded.isRecycled) decoded.recycle()
                                                        isSubjectSegmenting = false
                                                        if (result != null) {
                                                            activeCutoutResult = result
                                                        } else {
                                                            Toast.makeText(
                                                                context,
                                                                resources.getString(R.string.viewer_cutout_failed_toast),
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        onDoubleTap = { centroid ->
                                            animJob.value?.cancel()
                                            animJob.value = coroutineScope.launch {
                                                val composableW = size.width.toFloat()
                                                val composableH = size.height.toFloat()
                                                if (scale.floatValue > 1f) {
                                                    // Zoom out to fit (critically damped — no bounce or negative-scale flip)
                                                    launch {
                                                        androidx.compose.animation.core.animate(
                                                            initialValue = scale.floatValue,
                                                            targetValue = 1f,
                                                            animationSpec = MotionTokens.sharedElementSpring()
                                                        ) { v, _ ->
                                                            val clamped = v.coerceAtLeast(1f)
                                                            scale.floatValue = clamped
                                                            currentScale = clamped
                                                        }
                                                        if (latestTextSelectionActive) {
                                                            showUi = true
                                                        }
                                                    }
                                                    launch { androidx.compose.animation.core.animate(offsetX.floatValue, 0f, animationSpec = MotionTokens.sharedElementSpring()) { v, _ -> offsetX.floatValue = v } }
                                                    launch { androidx.compose.animation.core.animate(offsetY.floatValue, 0f, animationSpec = MotionTokens.sharedElementSpring()) { v, _ -> offsetY.floatValue = v } }
                                                } else {
                                                    // Zoom in to tapped point (fit readable width on extreme-aspect long screenshots/panoramas)
                                                    val targetScale = computeDoubleTapTargetScale(
                                                        composableW = composableW,
                                                        composableH = composableH,
                                                        imageAspectRatio = imageAspectRatio
                                                    )
                                                    val imageW = if (imageAspectRatio > 0f) minOf(composableW, composableH * imageAspectRatio) else composableW
                                                    val imageH = if (imageAspectRatio > 0f && imageAspectRatio.isFinite()) imageW / imageAspectRatio else composableH
                                                    val maxX = maxOf(0f, (imageW * targetScale - composableW) / 2f)
                                                    val maxY = maxOf(0f, (imageH * targetScale - composableH) / 2f)

                                                    val targetX = -(centroid.x - composableW / 2f) * (targetScale - 1)
                                                    val targetY = -(centroid.y - composableH / 2f) * (targetScale - 1)
                                                    if (targetScale > 1.02f) {
                                                        showUi = false
                                                    }
                                                    launch {
                                                        androidx.compose.animation.core.animate(
                                                            initialValue = scale.floatValue,
                                                            targetValue = targetScale,
                                                            animationSpec = MotionTokens.sharedElementSpring()
                                                        ) { v, _ ->
                                                            val clamped = v.coerceAtLeast(0.05f)
                                                            scale.floatValue = clamped
                                                            currentScale = clamped
                                                        }
                                                    }
                                                    launch { androidx.compose.animation.core.animate(offsetX.floatValue, targetX.coerceIn(-maxX, maxX), animationSpec = MotionTokens.sharedElementSpring()) { v, _ -> offsetX.floatValue = v } }
                                                    launch { androidx.compose.animation.core.animate(offsetY.floatValue, targetY.coerceIn(-maxY, maxY), animationSpec = MotionTokens.sharedElementSpring()) { v, _ -> offsetY.floatValue = v } }
                                                }
                                            }
                                        }
                                    )
                                }
                                .pointerInput(item.id) {
                                    // Unified gesture handler: pinch-zoom, pan
                                    awaitEachGesture {
                                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                                        var accumulatedZoom = 1f
                                        var accumulatedPan = Offset.Zero
                                        var pastTouchSlop = false
                                        val touchSlop = viewConfiguration.touchSlop
                                        val composableW = size.width.toFloat()
                                        val composableH = size.height.toFloat()
                                        val velocityTracker = VelocityTracker()
                                        var maxPointerCount = 0

                                        do {
                                            val event = awaitPointerEvent()
                                            val pressedCount = event.changes.count { it.pressed }
                                            maxPointerCount = maxOf(maxPointerCount, pressedCount)

                                            if (pressedCount == 1) {
                                                event.changes.firstOrNull { it.pressed }?.let { velocityTracker.addPointerInputChange(it) }
                                            }

                                            val isZoomed = scale.floatValue > 1.02f
                                            val isMultiTouch = pressedCount >= 2

                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()

                                            if (!pastTouchSlop) {
                                                accumulatedZoom *= zoomChange
                                                accumulatedPan += panChange
                                                val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                                val zoomMotion = kotlin.math.abs(1 - accumulatedZoom) * centroidSize
                                                val panMotion = accumulatedPan.getDistance()
                                                if (zoomMotion > touchSlop || (isZoomed && panMotion > touchSlop) || isMultiTouch) {
                                                    pastTouchSlop = true
                                                }
                                            }

                                            if (pastTouchSlop && (zoomChange != 1f || panChange != Offset.Zero || isMultiTouch)) {
                                                val centroid = event.calculateCentroid(useCurrent = false)
                                                animJob.value?.cancel()
                                                val oldScale = scale.floatValue
                                                // Keep tracking accumulated zoom after slop
                                                if (isMultiTouch) accumulatedZoom *= zoomChange
                                                val zoomFactor = if (oldScale > 30f) {
                                                    1f + (zoomChange - 1f) * (30f / oldScale).coerceIn(0.25f, 1f)
                                                } else {
                                                    zoomChange
                                                }
                                                val newScale = (oldScale * zoomFactor).coerceIn(1f, 200f)
                                                // Pinch-in past threshold while at normal scale → enter filmstrip overview
                                                if (isMultiTouch && !isFilmstripOverview &&
                                                    oldScale <= 1.05f && accumulatedZoom < 0.82f) {
                                                    isFilmstripOverview = true
                                                    showUi = false
                                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                                }
                                                // Pinch-out while in overview → exit overview
                                                if (isMultiTouch && isFilmstripOverview &&
                                                    accumulatedZoom > 1.25f) {
                                                    isFilmstripOverview = false
                                                    showUi = true
                                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                                }

                                                if (isFilmstripOverview) {
                                                    // eat gesture events in overview — pager handles horizontal scroll
                                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                                } else if (newScale > 1.02f) {
                                                    showUi = false
                                                } else if (latestTextSelectionActive) {
                                                    showUi = true
                                                }

                                                val imageW = if (imageAspectRatio > 0f) minOf(composableW, composableH * imageAspectRatio) else composableW
                                                val imageH = if (imageAspectRatio > 0f && imageAspectRatio.isFinite()) imageW / imageAspectRatio else composableH
                                                val maxX = maxOf(0f, (imageW * newScale - composableW) / 2f)
                                                val maxY = maxOf(0f, (imageH * newScale - composableH) / 2f)

                                                val focalX = centroid.x - composableW / 2f
                                                val focalY = centroid.y - composableH / 2f
                                                val effectiveZoom = if (oldScale > 0f) newScale / oldScale else 1f
                                                var newOffsetX = (offsetX.floatValue - focalX) * effectiveZoom + focalX + panChange.x
                                                var newOffsetY = (offsetY.floatValue - focalY) * effectiveZoom + focalY + panChange.y

                                                newOffsetX = newOffsetX.coerceIn(-maxX, maxX)
                                                newOffsetY = newOffsetY.coerceIn(-maxY, maxY)

                                                scale.floatValue = newScale
                                                offsetX.floatValue = newOffsetX
                                                offsetY.floatValue = newOffsetY
                                                currentScale = newScale

                                                val isAtLeftBoundary = newOffsetX >= maxX && panChange.x > 0
                                                val isAtRightBoundary = newOffsetX <= -maxX && panChange.x < 0
                                                val allowPagerSwipe = !isMultiTouch && (isAtLeftBoundary || isAtRightBoundary)

                                                if (!allowPagerSwipe) {
                                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })

                                        if (pastTouchSlop && scale.floatValue > 1.05f && maxPointerCount == 1) {
                                            val velocity = velocityTracker.calculateVelocity()
                                            val imageW = if (imageAspectRatio > 0f) minOf(composableW, composableH * imageAspectRatio) else composableW
                                            val imageH = if (imageAspectRatio > 0f && imageAspectRatio.isFinite()) imageW / imageAspectRatio else composableH
                                            val currentMaxX = maxOf(0f, (imageW * scale.floatValue - composableW) / 2f)
                                            val currentMaxY = maxOf(0f, (imageH * scale.floatValue - composableH) / 2f)
                                            val flingFactor = 0.35f
                                            val targetFlingX = (offsetX.floatValue + velocity.x * flingFactor).coerceIn(-currentMaxX, currentMaxX)
                                            val targetFlingY = (offsetY.floatValue + velocity.y * flingFactor).coerceIn(-currentMaxY, currentMaxY)
                                            animJob.value?.cancel()
                                            animJob.value = coroutineScope.launch {
                                                launch {
                                                    androidx.compose.animation.core.animate(
                                                        initialValue = offsetX.floatValue,
                                                        targetValue = targetFlingX,
                                                        initialVelocity = velocity.x,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessVeryLow
                                                        )
                                                    ) { v, _ -> offsetX.floatValue = v }
                                                }
                                                launch {
                                                    androidx.compose.animation.core.animate(
                                                        initialValue = offsetY.floatValue,
                                                        targetValue = targetFlingY,
                                                        initialVelocity = velocity.y,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessVeryLow
                                                        )
                                                    ) { v, _ -> offsetY.floatValue = v }
                                                }
                                            }
                                        } else if (scale.floatValue in 1.0f..1.05f && (offsetX.floatValue != 0f || offsetY.floatValue != 0f || scale.floatValue != 1f)) {
                                            animJob.value?.cancel()
                                            animJob.value = coroutineScope.launch {
                                                launch { androidx.compose.animation.core.animate(scale.floatValue, 1f, animationSpec = MotionTokens.sharedElementSpring()) { v, _ -> val clamped = v.coerceAtLeast(1f); scale.floatValue = clamped; currentScale = clamped } }
                                                launch { androidx.compose.animation.core.animate(offsetX.floatValue, 0f, animationSpec = MotionTokens.sharedElementSpring()) { v, _ -> offsetX.floatValue = v } }
                                                launch { androidx.compose.animation.core.animate(offsetY.floatValue, 0f, animationSpec = MotionTokens.sharedElementSpring()) { v, _ -> offsetY.floatValue = v } }
                                            }
                                        }
                                    }
                                }
                                .graphicsLayer {
                                    val rotZ = animRotation.value
                                    val theta = Math.toRadians(rotZ.toDouble())
                                    val sinSq = (kotlin.math.sin(theta) * kotlin.math.sin(theta)).toFloat()
                                    val composableW = parentWidth
                                    val composableH = parentHeight
                                    val imgW = if (imageAspectRatio > 0f) minOf(composableW, composableH * imageAspectRatio) else composableW
                                    val imgH = if (imageAspectRatio > 0f && imageAspectRatio.isFinite()) imgW / imageAspectRatio else composableH
                                    val fitScale = if (imgW > 0f && imgH > 0f && composableW > 0f && composableH > 0f) {
                                        val targetRotScale = minOf(composableW / imgH, composableH / imgW)
                                        1f + (targetRotScale - 1f) * sinSq
                                    } else {
                                        1f
                                    }
                                    val safeScale = scale.floatValue.coerceAtLeast(0.05f)
                                    scaleX = safeScale * fitScale
                                    scaleY = safeScale * fitScale
                                    translationX = offsetX.floatValue
                                    translationY = offsetY.floatValue
                                    rotationZ = rotZ
                                }
                        )

                        if (page == pagerState.currentPage && motionPhotoInfo?.isMotionPhoto == true) {
                            MotionPhotoPlayerOverlay(
                                videoFile = extractedMotionVideo,
                                videoUri = motionPhotoInfo?.pairedVideoUri,
                                isPlaying = isMotionPlaying,
                                isLooping = isMotionLooping,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val rotZ = animRotation.value
                                        val theta = Math.toRadians(rotZ.toDouble())
                                        val sinSq = (kotlin.math.sin(theta) * kotlin.math.sin(theta)).toFloat()
                                        val composableW = parentWidth
                                        val composableH = parentHeight
                                        val imgW = if (imageAspectRatio > 0f) minOf(composableW, composableH * imageAspectRatio) else composableW
                                        val imgH = if (imageAspectRatio > 0f && imageAspectRatio.isFinite()) imgW / imageAspectRatio else composableH
                                        val targetRotScale = if (imgW > 0f && imgH > 0f && composableW > 0f && composableH > 0f) {
                                            minOf(composableW / imgH, composableH / imgW)
                                        } else {
                                            1f
                                        }
                                        val fitScale = 1f + (targetRotScale - 1f) * sinSq
                                        scaleX = scale.floatValue * fitScale
                                        scaleY = scale.floatValue * fitScale
                                        translationX = offsetX.floatValue
                                        translationY = offsetY.floatValue
                                        rotationZ = rotZ
                                    },
                                onPlaybackEnded = {
                                    if (!isMotionLooping) isMotionPlaying = false
                                }
                            )
                        }

                        // RAW files without an embedded full-size preview are developed at full resolution for
                        // deep zoom. Start as soon as zooming begins so the detail is ready when tiles take over.
                        val rawZoomStarted = page == pagerState.currentPage && !item.isVideo && scale.floatValue > 1.05f &&
                            com.inferno.gallery.data.decoder.RawImageHelper.isDng(null, item.name, item.path)
                        if (rawZoomStarted) {
                            LaunchedEffect(item.id) {
                                val job = coroutineContext[kotlinx.coroutines.Job]
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    runCatching {
                                        com.inferno.gallery.data.decoder.RawImageHelper.readDngZoomPreview(context, item.uri) { job?.isActive == false }
                                    }
                                }
                            }
                        }

                        val isExtremeAspect = imageAspectRatio.isFinite() && imageAspectRatio > 0f &&
                            (imageAspectRatio < 0.35f || imageAspectRatio > 2.85f)
                        val deepZoomActivationScale = if (isExtremeAspect) 1.35f else 3.0f
                        if (page == pagerState.currentPage && !item.isVideo && scale.floatValue >= deepZoomActivationScale && !isMotionPlaying) {
                            com.inferno.gallery.ui.components.TileBasedDeepZoomOverlay(
                                item = item,
                                scale = scale.floatValue,
                                offsetX = offsetX.floatValue,
                                offsetY = offsetY.floatValue,
                                pagerScale = 1f,
                                pagerAlpha = 1f,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        
                        if (activeHighlight != null &&
                            highlightOwnerMediaId == item.id &&
                            highlightRects.isNotEmpty() &&
                            highlightImageSize != null
                        ) {
                            val highlightAlpha by animateFloatAsState(
                                targetValue = if (highlightOverlayVisible) 1f else 0f,
                                animationSpec = MotionTokens.fastEffectsSpec(),
                                label = "ocr_search_highlight_alpha"
                            )
                            val spotlightAlpha by animateFloatAsState(
                                targetValue = if (highlightSpotlightVisible && highlightOverlayVisible) 1f else 0f,
                                animationSpec = tween(durationMillis = 500, easing = OneUiEasing.Default),
                                label = "ocr_search_spotlight_alpha"
                            )
                            if (highlightAlpha > 0.01f) {
                                val highlightColor = MaterialTheme.colorScheme.primary
                                val iSize = highlightImageSize!!
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val effectiveAlpha = highlightAlpha * pagerAlpha
                                    if (effectiveAlpha <= 0.01f) return@Canvas
                                    val proj = com.inferno.gallery.ui.components.computeOcrStageProjection(
                                        stageWidth = size.width,
                                        stageHeight = size.height,
                                        imageWidth = iSize.width,
                                        imageHeight = iSize.height,
                                        zoomScale = scale.floatValue * pagerScale,
                                        offsetX = offsetX.floatValue,
                                        offsetY = offsetY.floatValue
                                    ) ?: return@Canvas

                                    val screenBoxes = highlightRects.map { rect ->
                                        proj.imageToScreen(
                                            com.inferno.gallery.ui.components.SelectableTextBox(
                                                left = rect.left.toFloat(),
                                                top = rect.top.toFloat(),
                                                right = rect.right.toFloat(),
                                                bottom = rect.bottom.toFloat()
                                            )
                                        )
                                    }

                                    // Brief 1.6s spotlight scrim on the rest of the image (cuts out matched words cleanly)
                                    val effectiveSpotlight = spotlightAlpha * pagerAlpha
                                    if (effectiveSpotlight > 0.01f) {
                                        val holeHPadPx = 8.dp.toPx()
                                        val holeVPadPx = 5.dp.toPx()
                                        val holeCornerPx = 10.dp.toPx()
                                        val cutoutPath = androidx.compose.ui.graphics.Path()
                                        val singleHole = androidx.compose.ui.graphics.Path()
                                        screenBoxes.forEachIndexed { index, b ->
                                            val holeRect = androidx.compose.ui.geometry.RoundRect(
                                                left = b.left - holeHPadPx,
                                                top = b.top - holeVPadPx,
                                                right = b.right + holeHPadPx,
                                                bottom = b.bottom + holeVPadPx,
                                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(holeCornerPx, holeCornerPx)
                                            )
                                            if (index == 0) {
                                                cutoutPath.addRoundRect(holeRect)
                                            } else {
                                                singleHole.reset()
                                                singleHole.addRoundRect(holeRect)
                                                cutoutPath.op(cutoutPath, singleHole, androidx.compose.ui.graphics.PathOperation.Union)
                                            }
                                        }
                                        clipPath(cutoutPath, clipOp = androidx.compose.ui.graphics.ClipOp.Difference) {
                                            drawRect(Color.Black.copy(alpha = 0.36f * effectiveSpotlight))
                                        }
                                    }

                                    val hPadPx = 3.5.dp.toPx()
                                    val vPadPx = 2.dp.toPx()
                                    val cornerPx = 6.dp.toPx()
                                    val ribbonColor = highlightColor.copy(alpha = 0.34f * effectiveAlpha)

                                    for (b in screenBoxes) {
                                        drawRoundRect(
                                            color = ribbonColor,
                                            topLeft = Offset(b.left - hPadPx, b.top - vPadPx),
                                            size = androidx.compose.ui.geometry.Size(
                                                width = b.width + hPadPx * 2f,
                                                height = b.height + vPadPx * 2f
                                            ),
                                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerPx, cornerPx)
                                        )
                                    }
                                }
                            }
                        }

                        if (page == pagerState.currentPage &&
                            (isSubjectSegmenting || (activeCutoutResult != null && cutoutOwnerMediaId == item.id))
                        ) {
                            com.inferno.gallery.ui.components.SubjectCutoutOverlay(
                                isSegmenting = isSubjectSegmenting,
                                result = activeCutoutResult,
                                sourceWidth = cutoutSourceWidth,
                                sourceHeight = cutoutSourceHeight,
                                zoomScale = scale.floatValue,
                                offsetX = offsetX.floatValue,
                                offsetY = offsetY.floatValue,
                                whiteStickerBorder = cutoutWhiteBorder,
                                onToggleWhiteBorder = { cutoutWhiteBorder = !cutoutWhiteBorder },
                                tapPoint = cutoutTapPoint,
                                onCopy = {
                                    val cutout = activeCutoutResult?.cutoutBitmap ?: return@SubjectCutoutOverlay
                                    coroutineScope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            com.inferno.gallery.data.ai.EdgeSamEngine.getInstance(context)
                                                .copyCutoutToClipboard(cutout)
                                        }
                                        if (ok) {
                                            Toast.makeText(
                                                context,
                                                resources.getString(R.string.viewer_cutout_copied_toast),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                onMakeSticker = {
                                    val cutout = activeCutoutResult?.cutoutBitmap ?: return@SubjectCutoutOverlay
                                    val border = cutoutWhiteBorder
                                    coroutineScope.launch {
                                        val savedUri = withContext(Dispatchers.IO) {
                                            val engine = com.inferno.gallery.data.ai.EdgeSamEngine.getInstance(context)
                                            val stickerBmp = engine.createStickerBitmap(cutout, border)
                                            val uri = engine.saveStickerToGallery(stickerBmp)
                                            if (stickerBmp !== cutout && !stickerBmp.isRecycled) {
                                                stickerBmp.recycle()
                                            }
                                            uri
                                        }
                                        if (savedUri != null) {
                                            Toast.makeText(
                                                context,
                                                resources.getString(R.string.viewer_cutout_sticker_saved_toast),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            activeCutoutResult = null
                                        }
                                    }
                                },
                                onShare = {
                                    val cutout = activeCutoutResult?.cutoutBitmap ?: return@SubjectCutoutOverlay
                                    val border = cutoutWhiteBorder
                                    coroutineScope.launch {
                                        val shareUri = withContext(Dispatchers.IO) {
                                            val engine = com.inferno.gallery.data.ai.EdgeSamEngine.getInstance(context)
                                            val exportBmp = engine.createStickerBitmap(cutout, border)
                                            val uri = engine.writeCutoutPngToCache(exportBmp)
                                            if (exportBmp !== cutout && !exportBmp.isRecycled) {
                                                exportBmp.recycle()
                                            }
                                            uri
                                        }
                                        if (shareUri != null) {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "image/png"
                                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            runCatching {
                                                context.startActivity(
                                                    Intent.createChooser(shareIntent, resources.getString(R.string.action_share))
                                                )
                                            }
                                        }
                                    }
                                },
                                onDismiss = {
                                    cutoutJob?.cancel()
                                    isSubjectSegmenting = false
                                    activeCutoutResult = null
                                }
                            )
                        }

                        if (page == pagerState.currentPage &&
                            textSelectionModeActive &&
                            textSelectionOwnerMediaId == item.id &&
                            selectableOcrWords.isNotEmpty() &&
                            selectableOcrImageSize != null
                        ) {
                            val ocrImgSize = selectableOcrImageSize!!
                            com.inferno.gallery.ui.components.ViewerTextSelectionOverlay(
                                words = selectableOcrWords,
                                imageWidth = ocrImgSize.width,
                                imageHeight = ocrImgSize.height,
                                zoomScale = scale.floatValue,
                                offsetX = offsetX.floatValue,
                                offsetY = offsetY.floatValue,
                                selectionRange = textSelectionRange,
                                bottomBarVisible = showUi,
                                onSelectionChange = { textSelectionRange = it },
                                onDraggingChanged = { isDraggingTextSelection = it },
                                onCopySelection = { selectedText ->
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    clipboard?.setPrimaryClip(
                                        android.content.ClipData.newPlainText("Recognized text", selectedText)
                                    )
                                    Toast.makeText(
                                        context,
                                        resources.getString(R.string.viewer_ocr_copied),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onShareSelection = { selectedText ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, selectedText)
                                    }
                                    runCatching {
                                        context.startActivity(
                                            Intent.createChooser(
                                                shareIntent,
                                                resources.getString(R.string.viewer_ocr_action_share)
                                            )
                                        )
                                    }
                                },
                                onSelectAll = {
                                    textSelectionRange = 0..selectableOcrWords.lastIndex
                                }
                            )
                        }

                        if (page == pagerState.currentPage &&
                            detectedBarcodeLinks.isNotEmpty() &&
                            !textSelectionModeActive &&
                            activeCutoutResult == null &&
                            !isFilmstripOverview &&
                            !hasNavigatedBack
                        ) {
                            val densityLocal = LocalDensity.current
                            val composableW = constraints.maxWidth.toFloat()
                            val composableH = constraints.maxHeight.toFloat()
                            val safeAspect = if (imageAspectRatio.isFinite() && imageAspectRatio > 0f) imageAspectRatio else 1f
                            val fitW = minOf(composableW, composableH * safeAspect)
                            val fitH = fitW / safeAspect
                            val imgLeft = (composableW - fitW) * 0.5f
                            val imgTop = (composableH - fitH) * 0.5f
                            val marginPx = with(densityLocal) { 12.dp.toPx() }
                            val pillHeightPx = with(densityLocal) { 42.dp.toPx() }
                            val estimatedPillWidthPx = with(densityLocal) { 270.dp.toPx() }
                            val topSafePx = with(densityLocal) { 72.dp.toPx() }
                            val bottomSafePx = composableH - with(densityLocal) { if (showUi) 128.dp.toPx() else 36.dp.toPx() }

                            detectedBarcodeLinks.forEach { link ->
                                val rawX = imgLeft + link.normCenterX * fitW
                                val rawBottomY = imgTop + link.normBottomY * fitH
                                val rawTopY = imgTop + link.normTopY * fitH
                                val screenX = (rawX - composableW * 0.5f) * scale.floatValue + composableW * 0.5f + offsetX.floatValue
                                val screenBottomY = (rawBottomY - composableH * 0.5f) * scale.floatValue + composableH * 0.5f + offsetY.floatValue
                                val screenTopY = (rawTopY - composableH * 0.5f) * scale.floatValue + composableH * 0.5f + offsetY.floatValue

                                val belowY = screenBottomY + marginPx
                                val targetY = if (belowY + pillHeightPx <= bottomSafePx) {
                                    belowY
                                } else {
                                    (screenTopY - pillHeightPx - marginPx).coerceIn(topSafePx, (bottomSafePx - pillHeightPx).coerceAtLeast(topSafePx))
                                }
                                val targetX = (screenX - estimatedPillWidthPx * 0.5f)
                                    .coerceIn(marginPx, (composableW - estimatedPillWidthPx - marginPx).coerceAtLeast(marginPx))

                                Surface(
                                    shape = ShapeFull,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                                    tonalElevation = 4.dp,
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .offset {
                                            androidx.compose.ui.unit.IntOffset(
                                                x = targetX.roundToInt(),
                                                y = targetY.roundToInt()
                                            )
                                        }
                                        .padding(horizontal = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_open_in_new),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = link.displayUrl,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 136.dp)
                                        )
                                        Surface(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link.rawUrl))
                                                    )
                                                }
                                            },
                                            shape = ShapeFull,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ) {
                                            Text(
                                                text = stringResource(R.string.action_open),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                        Surface(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                                clipboard?.setPrimaryClip(
                                                    android.content.ClipData.newPlainText("Link", link.rawUrl)
                                                )
                                                Toast.makeText(
                                                    context,
                                                    resources.getString(R.string.toast_link_copied),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            shape = ShapeFull,
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        ) {
                                            Text(
                                                text = stringResource(R.string.action_copy),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                    }
                }

            // Minimap Overlay — top-right corner
            AnimatedVisibility(
                visible = viewerZoomMinimapEnabled && scale.floatValue >= 10f,
                enter = fadeIn(MotionTokens.gentleSpring()),
                exit = fadeOut(MotionTokens.gentleSpring()),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 8.dp, end = 16.dp)
            ) {
                val (thumbnailWidthDp, thumbnailHeightDp) = remember(imageAspectRatio) {
                    computeZoomMinimapBoxDp(imageAspectRatio = imageAspectRatio)
                }
                val thumbnailWidth = thumbnailWidthDp.dp
                val thumbnailHeight = thumbnailHeightDp.dp

                Box(
                    modifier = Modifier
                        .size(thumbnailWidth, thumbnailHeight)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(0.5.dp, OneUiGray.G01.copy(alpha = 0.5f))
                ) {
                    val minimapRequest = remember(resolvedUri, item.dateModified) {
                        ImageRequest.Builder(context)
                            .data(resolvedUri)
                            .size(240, 360)
                            .memoryCacheKey("${resolvedUri}@${item.dateModified}#minimap")
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .apply {
                                extras[com.inferno.gallery.data.MediaStoreThumbnailFetcher.EXTRA_PRESERVE_FULL_ASPECT] = true
                            }
                            .build()
                    }
                    AsyncImage(
                        model = minimapRequest,
                        contentDescription = stringResource(R.string.cd_minimap),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Draw the Viewport Indicator Map (safe for extreme tall screenshots & ultra-wide panoramas)
                    Canvas(modifier = Modifier.matchParentSize()) {
                        if (size.width <= 0f || size.height <= 0f) return@Canvas
                        val rect = computeMinimapViewportRect(
                            canvasWidth = size.width,
                            canvasHeight = size.height,
                            imageAspectRatio = imageAspectRatio,
                            parentWidth = parentWidth,
                            parentHeight = parentHeight,
                            scale = scale.floatValue,
                            offsetX = offsetX.floatValue,
                            offsetY = offsetY.floatValue,
                            minIndicatorPx = 10.dp.toPx()
                        )

                        drawRect(
                            color = OneUiGray.G01,
                            topLeft = Offset(rect.left, rect.top),
                            size = androidx.compose.ui.geometry.Size(rect.width, rect.height),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                        )
                    }

                    // Zoom value badge at bottom center
                    val currentZoom = scale.floatValue
                    val zoomText = if (currentZoom >= 100f) {
                        "${currentZoom.toInt()}x"
                    } else {
                        val rounded = kotlin.math.round(currentZoom * 10f) / 10f
                        if (rounded % 1f == 0f) {
                            "${rounded.toInt()}x"
                        } else {
                            String.format(java.util.Locale.US, "%.1fx", rounded)
                        }
                    }

                    Surface(
                        shape = ShapeFull,
                        color = Color.Black.copy(alpha = 0.65f),
                        contentColor = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 3.dp)
                    ) {
                        Text(
                            text = zoomText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.sp
                            ),
                            color = OneUiGray.G01,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            } // end BoxWithConstraints
            } // end wrapper Box
        }
        }
        } // end containerClipModifier Box

        val isFavorite = currentItem?.id?.let { favoriteIds.contains(it) } ?: false
        val heartView = androidx.compose.ui.platform.LocalView.current

        val onRestoreAction = {
            if (currentItem != null) {
                val isMediaStoreUri = currentItem.uri.toString().startsWith("content://")
                if (isMediaStoreUri) {
                    pendingDeleteItem = currentItem
                    pendingDeletePage = pagerState.currentPage
                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            val normUri = com.inferno.gallery.data.MediaUriUtils.normalizeMediaUri(currentItem.uri)
                            val restoreIntent = MediaStore.createTrashRequest(context.contentResolver, listOf(normUri), false)
                            val request = androidx.activity.result.IntentSenderRequest.Builder(restoreIntent.intentSender).build()
                            withContext(Dispatchers.Main) {
                                restoreLauncher.launch(request)
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                android.widget.Toast.makeText(context, resources.getString(R.string.toast_unable_restore, e.message ?: ""), android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
        }

        val onPermanentDeleteAction = {
            if (currentItem != null) {
                val isMediaStoreUri = currentItem.uri.toString().startsWith("content://")
                if (isMediaStoreUri) {
                    pendingDeleteItem = currentItem
                    pendingDeletePage = pagerState.currentPage
                    pendingDeleteWasPermanent = true
                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            val normUri = com.inferno.gallery.data.MediaUriUtils.normalizeMediaUri(currentItem.uri)
                            val deleteIntent = MediaStore.createDeleteRequest(context.contentResolver, listOf(normUri))
                            val request = androidx.activity.result.IntentSenderRequest.Builder(deleteIntent.intentSender).build()
                            withContext(Dispatchers.Main) {
                                launcher.launch(request)
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                if (e is IllegalArgumentException && e.message?.contains("Invalid Uri") == true) {
                                    viewModel.deleteMediaPermanentlyOptimistically(currentItem.uri.toString())
                                    android.widget.Toast.makeText(context, resources.getString(R.string.toast_item_missing), android.widget.Toast.LENGTH_SHORT).show()
                                } else {
                                    android.widget.Toast.makeText(context, resources.getString(R.string.toast_unable_delete, e.message ?: ""), android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }
            }
        }

        val onShareAction = {
            val item = currentItem
            if (item != null) {
                coroutineScope.launch {
                    val strip = viewModel.settingsRepository.stripMetadataOnShareFlow.first()
                    com.inferno.gallery.ui.utils.ShareUtils.shareMedia(context, listOf(item.uri), strip)
                }
            }
        }

        val onEditAction = {
            if (currentItem != null) {
                flushPendingRotation()
                val uri = resolvedCurrentUri ?: currentItem.uri
                if (!currentItem.isVideo) {
                    onNavigateToEditor(uri)
                } else {
                    onNavigateToVideoTrimmer(uri)
                }
            }
        }

        val onFavoriteAction = {
            if (currentItem != null) {
                heartView.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                viewModel.toggleFavorite(currentItem.id)
            }
        }

        val onDeleteAction = {
            if (currentItem != null) {
                val isMediaStoreUri = currentItem.uri.toString().startsWith("content://")
                if (!isMediaStoreUri) {
                    android.widget.Toast.makeText(context, resources.getString(R.string.toast_cannot_delete), android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    pendingDeleteItem = currentItem
                    pendingDeletePage = pagerState.currentPage
                    pendingDeleteWasPermanent = false
                    val isSessionSkipConfirm = viewModel.sessionSkipDeleteConfirmation
                    val isSessionPermanent = viewModel.sessionSkipRecycleBin

                    if (isSessionSkipConfirm || !confirmDeleteEnabled) {
                        if (isSessionPermanent) {
                            onPermanentDeleteAction()
                        } else {
                            coroutineScope.launch(Dispatchers.IO) {
                                try {
                                    val normUri = com.inferno.gallery.data.MediaUriUtils.normalizeMediaUri(currentItem.uri)
                                    val trashIntent = MediaStore.createTrashRequest(
                                        context.contentResolver,
                                        listOf(normUri),
                                        true
                                    )
                                    val request = IntentSenderRequest.Builder(trashIntent.intentSender).build()
                                    withContext(Dispatchers.Main) {
                                        launcher.launch(request)
                                    }
                                } catch (e: Exception) {
                                    withContext(Dispatchers.Main) {
                                        if (e is IllegalArgumentException && e.message?.contains("Invalid Uri") == true) {
                                            viewModel.deleteMediaPermanentlyOptimistically(currentItem.uri.toString())
                                            android.widget.Toast.makeText(context, resources.getString(R.string.toast_item_missing), android.widget.Toast.LENGTH_SHORT).show()
                                        } else {
                                            android.widget.Toast.makeText(
                                                context,
                                                resources.getString(R.string.toast_unable_trash, e.message ?: ""),
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        showDeleteConfirmDialog = true
                    }
                }
            }
        }

        val onWallpaperAction = {
            if (currentItem != null) {
                val rawUri = resolvedCurrentUri ?: currentItem.uri
                val wallpaperUri = if (rawUri.scheme == android.content.ContentResolver.SCHEME_FILE && rawUri.path != null) {
                    runCatching {
                        androidx.core.content.FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            java.io.File(rawUri.path!!)
                        )
                    }.getOrElse { currentItem.uri }
                } else {
                    rawUri
                }
                val wm = android.app.WallpaperManager.getInstance(context)
                val cropIntent = runCatching {
                    wm.getCropAndSetWallpaperIntent(wallpaperUri).apply {
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }.getOrNull()
                val launched = if (cropIntent != null) {
                    runCatching {
                        context.startActivity(cropIntent)
                        true
                    }.getOrDefault(false)
                } else {
                    false
                }
                if (!launched) {
                    val fallbackIntent = Intent(android.app.WallpaperManager.ACTION_CROP_AND_SET_WALLPAPER).apply {
                        setDataAndType(wallpaperUri, "image/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    try {
                        context.startActivity(fallbackIntent)
                    } catch (_: Exception) {
                        Toast.makeText(context, resources.getString(R.string.toast_no_app_wallpaper), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        val onRotateAction = {
            if (currentItem != null) {
                if (textSelectionModeActive) {
                    textSelectionModeActive = false
                    textSelectionRange = null
                    isDraggingTextSelection = false
                }
                val target = currentItem
                pendingRotateItem = target
                val currentTarget = targetRotationMap[target.id] ?: 0f
                val nextTarget = currentTarget + 90f
                targetRotationMap[target.id] = nextTarget
                pendingRotateDelta = (pendingRotateDelta + 90) % 360
                val anim = animRotationMap[target.id]

                coroutineScope.launch {
                    anim?.animateTo(
                        targetValue = nextTarget,
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
                            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
                        )
                    )
                }

                pendingRotateJob?.cancel()
                pendingRotateJob = coroutineScope.launch {
                    kotlinx.coroutines.delay(650)
                    flushPendingRotation()
                }
            }
        }

        val onVaultAction = {
            if (currentItem != null) {
                val act = context as? androidx.fragment.app.FragmentActivity
                if (act != null) {
                    viewModel.vaultAuthManager.authenticateForHide(
                        activity = act,
                        itemCount = 1,
                        onAuthenticated = {
                            viewModel.hideMedia(listOf(currentItem.uri), lockAfter = true)
                            safeOnBack()
                        },
                        onRequirePinDialog = { pendingVaultHideAction = it }
                    )
                }
            }
        }

        val onLensAction = {
            if (currentItem != null) {
                val targetUri = resolvedCurrentUri ?: currentItem.uri
                com.inferno.gallery.ui.utils.GoogleLensUtils.launch(context, targetUri)
            }
        }

        // ── One UI 9 Two-Island Floating Glass Top Bar (phone_viewer.png / tab_viewer.png) ──
        AnimatedVisibility(
            visible = showUi && !hasNavigatedBack && !isPredictiveBacking && (launchBounds == null || transitionProgress > 0.65f),
            enter = fadeIn(tween(OneUiDuration.Default, easing = OneUiEasing.Default)) +
                slideInVertically(tween(OneUiDuration.Default, easing = OneUiEasing.Default)) { -it / 2 },
            exit = fadeOut(tween(OneUiDuration.Short)) +
                slideOutVertically(tween(OneUiDuration.Short, easing = OneUiEasing.Exit)) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .graphicsLayer { alpha = bgAlpha }
        ) {
            val c = OneUi.colors
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = OneUiDimens.TopPillTopOffset, start = OneUiDimens.TopPillEndMargin, end = OneUiDimens.TopPillEndMargin)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            userInteractionTrigger++
                        }
                    }
            ) {
                // Left Island: 48dp glass '<' back circle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(OneUiDimens.TopPillHeight)
                        .oneUiGlass(viewerHazeState, CircleShape)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = safeOnBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Back),
                        contentDescription = stringResource(R.string.cd_back),
                        tint = c.onSurface,
                        modifier = Modifier.size(OneUiDimens.IconSize)
                    )
                }

                // Right Island: 48dp glass action pill (Info, Ask AI sparkle, Overflow ⋮)
                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    val infoIcon = OneUiIcons.painter(OneUiIcons.Info)
                    val sparkleIcon = OneUiIcons.painter(OneUiIcons.SparkleAi)
                    val moreIcon = OneUiIcons.painter(OneUiIcons.MoreVert)
                    OneUiTopActionPill(
                        actions = listOf(
                            OneUiAction(
                                icon = infoIcon,
                                label = stringResource(R.string.detail_details),
                                onClick = {
                                    userInteractionTrigger++
                                    showInfoCard = true
                                }
                            ),
                            OneUiAction(
                                icon = sparkleIcon,
                                label = "Ask System Intelligence",
                                onClick = {
                                    userInteractionTrigger++
                                    showAskSiSheet = true
                                }
                            ),
                            OneUiAction(
                                icon = moreIcon,
                                label = stringResource(R.string.cd_more_options),
                                onClick = {
                                    userInteractionTrigger++
                                    showMoreMenu = true
                                }
                            )
                        ),
                        hazeState = viewerHazeState
                    )

                    val editIcon = OneUiIcons.painter(OneUiIcons.Edit)
                    val lockIcon = OneUiIcons.painter(OneUiIcons.Lock)
                    val settingsIcon = OneUiIcons.painter(OneUiIcons.Settings)
                    val cameraIcon = OneUiIcons.painter(OneUiIcons.Camera)
                    val videoIcon = OneUiIcons.painter(OneUiIcons.Video)
                    val refreshIcon = OneUiIcons.painter(OneUiIcons.Refresh)
                    val showOcrMenuItem = viewerTextSelectionEnabled &&
                        isOcrSupported &&
                        currentItem != null &&
                        !currentItem.isVideo &&
                        currentItem.localExists

                    val overflowItems = buildList {
                        if (currentItem != null) {
                            if (showOcrMenuItem) {
                                add(
                                    OneUiMenuItem(
                                        label = "Extract text",
                                        icon = sparkleIcon,
                                        onClick = { runViewerTextRecognition() }
                                    )
                                )
                            }
                            if (!currentItem.isVideo) {
                                add(
                                    OneUiMenuItem(
                                        label = stringResource(R.string.action_rotate),
                                        icon = refreshIcon,
                                        enabled = currentItem.localExists,
                                        onClick = { onRotateAction() }
                                    )
                                )
                                add(
                                    OneUiMenuItem(
                                        label = stringResource(R.string.action_copy_to_clipboard),
                                        enabled = currentItem.localExists,
                                        onClick = {
                                            val uri = resolvedCurrentUri ?: currentItem.uri
                                            coroutineScope.launch {
                                                com.inferno.gallery.ui.utils.ClipboardImageHelper.copyImageToClipboard(
                                                    context = context,
                                                    uri = uri
                                                )
                                            }
                                        }
                                    )
                                )
                                add(
                                    OneUiMenuItem(
                                        label = stringResource(R.string.google_lens_title),
                                        enabled = currentItem.localExists,
                                        onClick = { onLensAction() }
                                    )
                                )
                            }
                            add(
                                OneUiMenuItem(
                                    label = stringResource(R.string.action_move),
                                    enabled = currentItem.localExists,
                                    onClick = { showMoveSheet = true }
                                )
                            )
                            add(
                                OneUiMenuItem(
                                    label = stringResource(R.string.action_copy_to_album),
                                    enabled = currentItem.localExists,
                                    onClick = { showCopySheet = true }
                                )
                            )
                            add(
                                OneUiMenuItem(
                                    label = stringResource(R.string.action_rename),
                                    icon = editIcon,
                                    enabled = currentItem.localExists,
                                    onClick = { showRenameDialog = true }
                                )
                            )
                            add(
                                OneUiMenuItem(
                                    label = stringResource(R.string.detail_move_vault),
                                    icon = lockIcon,
                                    enabled = currentItem.localExists,
                                    onClick = { onVaultAction() }
                                )
                            )
                            if (!currentItem.isVideo && restorablePhotoStack != null) {
                                val currentIdLong = currentItem.id.toLongOrNull()
                                if (currentIdLong != null) {
                                    add(
                                        OneUiMenuItem(
                                            label = stringResource(R.string.stack_restack_similar, restorablePhotoStack.count),
                                            onClick = {
                                                lastUnstackedStack = null
                                                viewModel.restackPhotoWithSimilar(currentIdLong) { count ->
                                                    if (count >= 2) {
                                                        Toast.makeText(
                                                            context,
                                                            resources.getString(R.string.stack_restacked_toast, count),
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                }
                                            }
                                        )
                                    )
                                }
                            }
                            if (motionPhotoInfo?.isMotionPhoto == true) {
                                add(
                                    OneUiMenuItem(
                                        label = stringResource(R.string.action_export_motion_mp4),
                                        icon = videoIcon,
                                        onClick = {
                                            coroutineScope.launch {
                                                val exported = MotionPhotoHelper.exportMotionVideo(context, currentItem, motionPhotoInfo!!)
                                                if (exported != null) {
                                                    Toast.makeText(context, resources.getString(R.string.toast_motion_saved), Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, resources.getString(R.string.toast_motion_failed), Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    )
                                )
                            }
                            if (!currentItem.isVideo) {
                                add(
                                    OneUiMenuItem(
                                        label = stringResource(R.string.detail_set_wallpaper),
                                        enabled = currentItem.localExists,
                                        onClick = { onWallpaperAction() }
                                    )
                                )
                                add(
                                    OneUiMenuItem(
                                        label = stringResource(R.string.action_print),
                                        enabled = currentItem.localExists,
                                        onClick = {
                                            val uri = resolvedCurrentUri ?: currentItem.uri
                                            com.inferno.gallery.ui.utils.PhotoPrintHelper.printPhoto(
                                                context = context,
                                                uri = uri,
                                                jobName = currentItem.name
                                            )
                                        }
                                    )
                                )
                            } else {
                                add(
                                    OneUiMenuItem(
                                        label = stringResource(R.string.action_trim_video),
                                        icon = videoIcon,
                                        enabled = currentItem.localExists,
                                        onClick = { onNavigateToVideoTrimmer(resolvedCurrentUri ?: currentItem.uri) }
                                    )
                                )
                                add(
                                    OneUiMenuItem(
                                        label = stringResource(R.string.action_extract_frame),
                                        icon = cameraIcon,
                                        enabled = currentItem.localExists,
                                        onClick = { onNavigateToFrameExtractor(resolvedCurrentUri ?: currentItem.uri) }
                                    )
                                )
                            }
                            add(
                                OneUiMenuItem(
                                    label = stringResource(R.string.action_open_with),
                                    enabled = currentItem.localExists,
                                    onClick = {
                                        val uri = resolvedCurrentUri ?: currentItem.uri
                                        val mimeType = context.contentResolver.getType(uri) ?: if (currentItem.isVideo) "video/*" else "image/*"
                                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, mimeType)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        try {
                                            context.startActivity(Intent.createChooser(viewIntent, resources.getString(R.string.action_open_with)))
                                        } catch (_: Exception) {
                                            Toast.makeText(context, resources.getString(R.string.toast_no_app_open), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            )
                        }
                        if (onNavigateToCustomizeToolbars != null) {
                            add(
                                OneUiMenuItem(
                                    label = stringResource(R.string.customize_toolbars_title),
                                    icon = settingsIcon,
                                    onClick = { onNavigateToCustomizeToolbars.invoke() }
                                )
                            )
                        }
                    }

                    OneUiPopupMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = {
                            showMoreMenu = false
                            flushPendingRotation()
                        },
                        items = overflowItems,
                        hazeState = viewerHazeState,
                        offset = androidx.compose.ui.unit.IntOffset(0, with(density) { 56.dp.roundToPx() })
                    )
                }
            }
        }

        val activeSiDescription = currentItem?.let { siMediaDescriptions[it.uri.toString()] }

        ExifDetailsSheet(
            isOpen = showInfoCard,
            onDismiss = { showInfoCard = false },
            galleryItem = galleryItems.getOrNull(pagerState.currentPage),
            exifData = currentExif,
            isUltraHdr = isCurrentItemUltraHdr,
            onPersonClick = onNavigateToPerson,
            onStripComplete = { _, isCopy ->
                if (!isCopy) {
                    coroutineScope.launch {
                        galleryItems.getOrNull(pagerState.currentPage)?.let { item ->
                            currentExif = extractDetailedExif(context, item)
                        }
                    }
                }
            },
            siDescription = activeSiDescription
        )

        if (showAskSiSheet && currentItem != null) {
            AskSystemIntelligenceSheet(
                item = currentItem,
                siStatus = siStatus,
                siDescription = activeSiDescription,
                siAskState = siAskState,
                onAsk = { prompt, preferPeer, allowCloud ->
                    viewModel.askSystemIntelligenceAboutPhoto(
                        uri = resolvedCurrentUri ?: currentItem.uri,
                        prompt = prompt,
                        preferPeerOffload = preferPeer,
                        allowCloud = allowCloud
                    )
                },
                onOpenSiSettings = {
                    SystemIntelligenceClient.openSystemIntelligenceSettings(context)
                },
                onRefreshStatus = {
                    viewModel.refreshSystemIntelligenceStatus()
                    viewModel.loadSiMediaDescription(currentItem.uri, currentItem.path)
                },
                onDismiss = {
                    showAskSiSheet = false
                    viewModel.clearSiAskState()
                }
            )
        }

        val tipMotionDismissed by settingsRepo.tipMotionPhotoDismissedFlow.collectAsState(initial = true)
        if (!tipMotionDismissed && motionPhotoInfo?.isMotionPhoto == true && showUi) {
            FloatingTipCard(
                title = stringResource(R.string.quick_tip),
                message = stringResource(R.string.tip_motion_photo),
                iconResId = R.drawable.ic_ms_motion_photos_on,
                onDismiss = {
                    coroutineScope.launch {
                        settingsRepo.dismissTip(com.inferno.gallery.data.SettingsRepository.TIP_MOTION_PHOTO)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (viewerFilmstripEnabled && galleryItems.size > 1) 180.dp else 130.dp)
            )
        }

        // ── One UI 9 Filmstrip Scrubber (49dp) + Floating 56dp Glass 5-Icon Bottom Pill ──
        AnimatedVisibility(
            visible = showUi && !hasNavigatedBack && !isPredictiveBacking && (launchBounds == null || transitionProgress > 0.65f),
            enter = fadeIn(tween(OneUiDuration.Default, easing = OneUiEasing.Default)) +
                slideInVertically(tween(OneUiDuration.Default, easing = OneUiEasing.Default)) { it / 2 },
            exit = fadeOut(tween(OneUiDuration.Short)) +
                slideOutVertically(tween(OneUiDuration.Short, easing = OneUiEasing.Exit)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .graphicsLayer { alpha = bgAlpha }
                .padding(bottom = OneUiDimens.BottomNavOffset)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activePhotoStack != null && activeStackMembers.size > 1 && currentItem != null && !currentItem.isVideo) {
                    val currentIdLong = currentItem.id.toLongOrNull() ?: -1L
                    com.inferno.gallery.ui.components.PhotoStackViewerStrip(
                        stack = activePhotoStack,
                        members = activeStackMembers,
                        activeMediaId = currentIdLong,
                        onSelectMember = { member ->
                            coroutineScope.launch {
                                var pages = galleryItems
                                if (pages.none { it.id == member.id }) {
                                    viewModel.showStackMembersInViewer(currentItem.id, activeStackMembers)
                                    pages = viewModel.detailMedia.value
                                }
                                val targetPage = pages.indexOfFirst { it.id == member.id }
                                if (targetPage >= 0 && targetPage != pagerState.currentPage) {
                                    androidx.compose.runtime.snapshotFlow { pagerState.pageCount }.first { it == pages.size }
                                    pagerState.animateScrollToPage(targetPage)
                                }
                            }
                        },
                        onSetBestShot = { chosen ->
                            chosen.id.toLongOrNull()?.let { chosenId ->
                                viewModel.setPhotoStackBestShot(activePhotoStack, chosenId)
                                Toast.makeText(
                                    context,
                                    resources.getString(R.string.stack_best_shot_updated),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onRemoveFromStack = { removedItem ->
                            val removedId = removedItem.id.toLongOrNull()
                            if (removedId != null) {
                                if (activePhotoStack.count <= 2) {
                                    lastUnstackedStack = activePhotoStack
                                } else {
                                    val idx = activeStackMembers.indexOfFirst { it.id == removedItem.id }
                                    val nextMember = activeStackMembers.getOrNull(idx + 1)
                                        ?: activeStackMembers.getOrNull(idx - 1)
                                    val nextPage = nextMember?.let { nm ->
                                        galleryItems.indexOfFirst { it.id == nm.id }
                                    } ?: -1
                                    if (nextPage >= 0 && nextPage != pagerState.currentPage) {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(nextPage)
                                        }
                                    }
                                }
                                viewModel.removePhotoFromStack(activePhotoStack, removedId)
                                Toast.makeText(
                                    context,
                                    resources.getString(R.string.stack_removed_from_stack_toast),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onKeepThisDeleteRest = { keptItem, extras ->
                            if (extras.isNotEmpty()) {
                                val keptId = keptItem.id.toLongOrNull() ?: activePhotoStack.bestShotId
                                pendingKeepBestConfirm = keptId to extras
                            }
                        },
                        onUnstack = {
                            lastUnstackedStack = activePhotoStack
                            viewModel.unstackPhotoStack(activePhotoStack)
                        },
                        onScrollInProgress = { scrolling ->
                            isFilmstripScrolling = scrolling
                            if (scrolling) userInteractionTrigger++
                        },
                        onMenuOpenChange = { open ->
                            isStackMenuOpen = open
                            if (open) userInteractionTrigger++
                        }
                    )
                }

                val unstackedSnapshot = lastUnstackedStack
                AnimatedVisibility(
                    visible = activePhotoStack == null && unstackedSnapshot != null && currentItem != null && !currentItem.isVideo,
                    enter = fadeIn(tween(OneUiDuration.Short)) + slideInVertically(tween(OneUiDuration.Default, easing = OneUiEasing.Default)) { it / 3 },
                    exit = fadeOut(tween(OneUiDuration.Short)) + slideOutVertically(tween(OneUiDuration.Short)) { it / 3 }
                ) {
                    if (unstackedSnapshot != null) {
                        com.inferno.gallery.ui.components.PhotoStackUnstackedUndoPill(
                            onRestack = {
                                viewModel.undoUnstackPhotoStack(unstackedSnapshot)
                                lastUnstackedStack = null
                            }
                        )
                    }
                }

                // Contextual bottom-end OCR button + Motion Photo pill above filmstrip
                val showContextualOcr = viewerTextSelectionEnabled &&
                    isOcrSupported &&
                    currentItem != null &&
                    !currentItem.isVideo &&
                    currentItem.localExists
                if (motionPhotoInfo?.isMotionPhoto == true || showContextualOcr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (motionPhotoInfo?.isMotionPhoto == true) {
                            Row(
                                modifier = Modifier
                                    .height(32.dp)
                                    .oneUiGlass(viewerHazeState, CircleShape)
                                    .recoilClickable(RecoilKind.Button, CircleShape) {
                                        isMotionLooping = !isMotionLooping
                                        isMotionPlaying = isMotionLooping
                                    }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_motion_photos_on), // ONEUI-FALLBACK: motion_photos
                                    contentDescription = stringResource(R.string.cd_motion_photo),
                                    tint = if (isMotionPlaying) OneUi.colors.accent else OneUi.colors.onSurface,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = stringResource(R.string.badge_live_photo),
                                    style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isMotionPlaying) OneUi.colors.accent else OneUi.colors.onSurface
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        if (showContextualOcr) {
                            val isActiveForCurrent = textSelectionModeActive &&
                                textSelectionOwnerMediaId == currentItem?.id
                            com.inferno.gallery.ui.components.ViewerTopTextIconButton(
                                isRecognizing = isOcrRecognizing,
                                isActive = isActiveForCurrent,
                                onClick = {
                                    userInteractionTrigger++
                                    runViewerTextRecognition()
                                }
                            )
                        }
                    }
                }

                // 49dp Filmstrip scrubber above bottom action pill (phone_viewer.png / tab_viewer.png)
                if (viewerFilmstripEnabled && galleryItems.size > 1 && bucketName != "Trash" && activePhotoStack == null) {
                    ViewerFilmstripRow(
                        galleryItems = galleryItems,
                        currentPage = pagerState.currentPage,
                        onThumbnailClick = { targetIdx ->
                            userInteractionTrigger++
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(targetIdx)
                            }
                        },
                        onScrollInProgress = { scrolling ->
                            isFilmstripScrolling = scrolling
                            if (scrolling) userInteractionTrigger++
                        }
                    )
                }

                ViewerActionButtonsRow(
                    currentItem = currentItem,
                    isTrash = bucketName == "Trash",
                    isFavorite = isFavorite,
                    hazeState = viewerHazeState,
                    onRestore = onRestoreAction,
                    onPermanentDelete = onPermanentDeleteAction,
                    onShare = onShareAction,
                    onEdit = onEditAction,
                    onAskAi = {
                        userInteractionTrigger++
                        showAskSiSheet = true
                    },
                    onFavorite = onFavoriteAction,
                    onDelete = onDeleteAction,
                    modifier = Modifier
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                userInteractionTrigger++
                            }
                        }
                )
            }
        }
    }

    pendingKeepBestConfirm?.let { (bestShotId, extras) ->
        val count = extras.size
        val reclaimableBytes = remember(extras) { extras.sumOf { it.size.coerceAtLeast(0L) } }
        val sizeSuffix = remember(reclaimableBytes) {
            if (reclaimableBytes > 0L) {
                " (${android.text.format.Formatter.formatShortFileSize(context, reclaimableBytes)})"
            } else ""
        }
        val bodyText = if (count == 1) {
            stringResource(R.string.stack_keep_this_confirm_body_one) + sizeSuffix
        } else {
            stringResource(R.string.stack_keep_this_confirm_body_many, count) + sizeSuffix
        }

        val c = OneUi.colors
        OneUiDialog(
            onDismissRequest = { pendingKeepBestConfirm = null },
            title = stringResource(R.string.stack_keep_this_confirm_title),
            buttons = {
                OneUiTextButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { pendingKeepBestConfirm = null }
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.negative)
                        .recoilClickable(RecoilKind.Button, CircleShape) {
                            pendingKeepBestConfirm = null
                            val currentStack = activePhotoStack
                            if (currentStack != null && bestShotId != currentStack.bestShotId) {
                                viewModel.setPhotoStackBestShot(currentStack, bestShotId)
                            }
                            val contentUris = extras.mapNotNull { item ->
                                if (item.uri.toString().startsWith("content://")) {
                                    com.inferno.gallery.data.MediaUriUtils.normalizeMediaUri(item.uri)
                                } else null
                            }
                            if (contentUris.isNotEmpty()) {
                                pendingKeepBestBestId = bestShotId
                                pendingKeepBestTrashUris = extras.map { it.uri.toString() }
                                coroutineScope.launch(Dispatchers.IO) {
                                    try {
                                        val trashIntent = MediaStore.createTrashRequest(
                                            context.contentResolver,
                                            contentUris,
                                            true
                                        )
                                        val request = IntentSenderRequest.Builder(trashIntent.intentSender).build()
                                        withContext(Dispatchers.Main) {
                                            keepBestTrashLauncher.launch(request)
                                        }
                                    } catch (e: Exception) {
                                        withContext(Dispatchers.Main) {
                                            pendingKeepBestTrashUris = emptyList()
                                            pendingKeepBestBestId = null
                                            Toast.makeText(
                                                context,
                                                resources.getString(R.string.toast_unable_trash_extras, e.message ?: ""),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 11.dp)
                ) {
                    Text(
                        text = stringResource(R.string.stack_keep_best_confirm_action),
                        style = OneUi.type.button,
                        color = OneUiGray.G01
                    )
                }
            }
        ) {
            Text(
                text = bodyText,
                style = OneUi.type.body,
                color = c.onSurfaceVariant
            )
        }
    }

    if (showCutoutDownloadSheet) {
        com.inferno.gallery.ui.components.SubjectCutoutDownloadSheet(
            isDownloading = isCutoutDownloading,
            progress = cutoutDownloadProgress,
            onStartDownload = {
                cutoutDownloadTriggered = true
                val request = androidx.work.OneTimeWorkRequestBuilder<com.inferno.gallery.workers.EdgeSamModelDownloadWorker>()
                    .setConstraints(com.inferno.gallery.workers.utils.AiWorkerCoordinator.buildModelDownloadConstraints())
                    .build()
                androidx.work.WorkManager.getInstance(context).enqueueUniqueWork(
                    com.inferno.gallery.workers.EdgeSamModelDownloadWorker.UNIQUE_WORK_NAME,
                    androidx.work.ExistingWorkPolicy.REPLACE,
                    request
                )
            },
            onCancelDownload = {
                cutoutDownloadTriggered = false
                androidx.work.WorkManager.getInstance(context).cancelUniqueWork(
                    com.inferno.gallery.workers.EdgeSamModelDownloadWorker.UNIQUE_WORK_NAME
                )
            },
            onDismiss = {
                cutoutDownloadTriggered = false
                showCutoutDownloadSheet = false
            }
        )
    }

    if (showOcrModelDownloadSheet) {
        com.inferno.gallery.ui.components.OcrModelDownloadSheet(
            isDownloading = isOcrDownloading,
            progress = ocrDownloadProgress,
            onStartDownload = {
                val request = androidx.work.OneTimeWorkRequestBuilder<com.inferno.gallery.workers.OcrModelDownloadWorker>()
                    .setConstraints(com.inferno.gallery.workers.utils.AiWorkerCoordinator.buildModelDownloadConstraints())
                    .build()
                androidx.work.WorkManager.getInstance(context).enqueueUniqueWork(
                    com.inferno.gallery.workers.OcrModelDownloadWorker.UNIQUE_WORK_NAME,
                    androidx.work.ExistingWorkPolicy.REPLACE,
                    request
                )
            },
            onCancelDownload = {
                autoRunOcrAfterDownload = false
                androidx.work.WorkManager.getInstance(context).cancelUniqueWork(
                    com.inferno.gallery.workers.OcrModelDownloadWorker.UNIQUE_WORK_NAME
                )
            },
            onDismiss = {
                autoRunOcrAfterDownload = false
                showOcrModelDownloadSheet = false
            }
        )
    }
}

@Composable
private fun ViewerFilmstripRow(
    galleryItems: List<GalleryItem>,
    currentPage: Int,
    onThumbnailClick: (Int) -> Unit,
    onScrollInProgress: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val c = OneUi.colors
    val listState = rememberLazyListState()
    LaunchedEffect(listState.isScrollInProgress) {
        onScrollInProgress(listState.isScrollInProgress)
    }
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidth = configuration.screenWidthDp.dp

    val horizontalCenterPadding = (screenWidth / 2 - 17.dp).coerceAtLeast(16.dp)

    LaunchedEffect(currentPage, galleryItems.size) {
        if (galleryItems.isNotEmpty() && currentPage in galleryItems.indices) {
            listState.animateScrollToItem(index = currentPage, scrollOffset = 0)
        }
    }

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = horizontalCenterPadding),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(49.dp)
    ) {
        itemsIndexed(
            items = galleryItems,
            key = { _, item -> item.id }
        ) { index, item ->
            val isSelected = index == currentPage
            val frameWidth by animateDpAsState(
                targetValue = if (isSelected) 33.dp else 27.dp,
                animationSpec = tween(OneUiDuration.GoToTop, easing = OneUiEasing.Default),
                label = "filmstripW"
            )
            val frameHeight by animateDpAsState(
                targetValue = if (isSelected) 44.dp else 36.dp,
                animationSpec = tween(OneUiDuration.GoToTop, easing = OneUiEasing.Default),
                label = "filmstripH"
            )
            val alpha by animateFloatAsState(
                targetValue = if (isSelected) 1f else 0.78f,
                animationSpec = tween(OneUiDuration.Short),
                label = "filmstripAlpha"
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = if (isSelected) 4.dp else 0.dp)
                    .size(width = frameWidth, height = frameHeight)
                    .clip(OneUiShapes.Mini)
                    .then(
                        if (isSelected) Modifier.border(BorderStroke(2.dp, c.accent), OneUiShapes.Mini)
                        else Modifier
                    )
                    .background(c.surfaceContainer)
                    .clickable { onThumbnailClick(index) }
            ) {
                AsyncImage(
                    model = item.uri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(alpha)
                )

                if (item.isVideo) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .size(12.dp)
                            .background(Color.Black.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_play_arrow), // ONEUI-FALLBACK: play_arrow
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(8.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * One UI 9 floating 56dp glass 5-icon bottom pill (`phone_viewer.png` & `tab_viewer.png`):
 * Favourite, Edit, Ask AI / Photo Assist, Share, Delete — each in an equal 48×48dp recoil slot.
 */
@Composable
private fun ViewerActionButtonsRow(
    currentItem: GalleryItem?,
    isTrash: Boolean,
    isFavorite: Boolean,
    hazeState: HazeState,
    onRestore: () -> Unit,
    onPermanentDelete: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onAskAi: () -> Unit,
    onFavorite: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = OneUi.colors
    Row(
        modifier = modifier
            .height(OneUiDimens.BottomNavHeight)
            .oneUiGlass(hazeState, CircleShape)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isTrash) {
            ViewerGlassActionButton(
                iconRes = OneUiIcons.Refresh,
                contentDescription = stringResource(R.string.action_restore),
                tint = c.onSurface,
                onClick = onRestore
            )
            ViewerGlassActionButton(
                iconRes = OneUiIcons.Delete,
                contentDescription = stringResource(R.string.cd_perm_delete),
                tint = c.negative,
                onClick = onPermanentDelete
            )
        } else {
            // 1. Favourite
            ViewerGlassActionButton(
                iconRes = if (isFavorite) OneUiIcons.FavoriteFilled else OneUiIcons.Favorite,
                contentDescription = stringResource(R.string.detail_favorite),
                tint = if (isFavorite) c.negative else c.onSurface,
                onClick = onFavorite
            )
            // 2. Edit
            ViewerGlassActionButton(
                iconRes = OneUiIcons.Edit,
                contentDescription = stringResource(if (currentItem?.isVideo == true) R.string.action_edit else R.string.detail_edit),
                tint = c.onSurface,
                enabled = currentItem?.localExists == true,
                onClick = onEdit
            )
            // 3. Ask AI / Photo Assist
            ViewerGlassActionButton(
                iconRes = OneUiIcons.SparkleAi,
                contentDescription = "Ask System Intelligence",
                tint = c.onSurface,
                onClick = onAskAi
            )
            // 4. Share
            ViewerGlassActionButton(
                iconRes = OneUiIcons.Share,
                contentDescription = stringResource(R.string.detail_share),
                tint = c.onSurface,
                enabled = currentItem?.localExists == true,
                onClick = onShare
            )
            // 5. Delete
            ViewerGlassActionButton(
                iconRes = OneUiIcons.Delete,
                contentDescription = stringResource(R.string.detail_delete),
                tint = c.onSurface,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun ViewerGlassActionButton(
    iconRes: Int,
    contentDescription: String,
    tint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .recoilClickable(RecoilKind.Button, CircleShape, enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = OneUiIcons.painter(iconRes),
            contentDescription = contentDescription,
            tint = tint.copy(alpha = if (enabled) 1f else 0.4f),
            modifier = Modifier.size(OneUiDimens.IconSize)
        )
    }
}

/**
 * One UI 9 28dp-top-corner bottom sheet for "Ask System Intelligence" visual Q&A,
 * automatic indexed description, OCR text, quick prompt chips, and custom questions.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AskSystemIntelligenceSheet(
    item: GalleryItem,
    siStatus: SiStatus,
    siDescription: SiDescription?,
    siAskState: SiAskUiState,
    onAsk: (prompt: String, preferPeerOffload: Boolean, allowCloud: Boolean) -> Unit,
    onOpenSiSettings: () -> Unit,
    onRefreshStatus: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = OneUi.colors
    val context = LocalContext.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var questionText by remember { mutableStateOf("") }
    var preferPeerOffload by remember { mutableStateOf(false) }
    var allowCloud by remember { mutableStateOf(false) }

    val siPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onRefreshStatus()
    }

    val quickPrompts = remember {
        listOf(
            "Describe photo",
            "Extract all text",
            "Summarize document",
            "Identify landmark/object"
        )
    }

    val aiGradient = remember {
        Brush.horizontalGradient(
            colors = listOf(Color(0xFF8A5CFF), Color(0xFF3E6BFF), Color(0xFF2FC6F5))
        )
    }

    val copyToClipboard: (String, String) -> Unit = { label, text ->
        haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
        cm?.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = c.background,
        dragHandle = { OneUiSheetHandle() }
    ) {
        val shortHeight = LocalConfiguration.current.screenHeightDp < 480
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = if (shortHeight) (LocalConfiguration.current.screenHeightDp * 0.60f).dp else 680.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 14.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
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
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF8A5CFF).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.SparkleAi),
                            contentDescription = null,
                            tint = c.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Ask System Intelligence",
                            style = OneUi.type.subpageTitle,
                            color = c.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (siStatus.isConnected) {
                            val engineLabel = buildString {
                                append(siStatus.localLlmName.ifBlank { "Gemini Nano (AICore)" })
                                if (siStatus.peerOffloadReady && siStatus.peerName.isNotBlank()) {
                                    append(" · ${siStatus.peerName}")
                                }
                            }
                            Text(
                                text = engineLabel,
                                style = OneUi.type.caption,
                                color = c.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainer)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onDismiss),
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

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Connection / Permission prompt if not connected
                if (!siStatus.isConnected) {
                    OneUiCardGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val title = when (siStatus.state) {
                                SiConnectionState.NOT_INSTALLED -> "System Intelligence not installed"
                                SiConnectionState.PERMISSION_REQUIRED -> "Permission required"
                                SiConnectionState.APPROVAL_REQUIRED -> "Approval required"
                                SiConnectionState.CONNECTED -> ""
                            }
                            val body = when (siStatus.state) {
                                SiConnectionState.NOT_INSTALLED -> "Install System Intelligence to run on-device Gemini Nano & NPU photo Q&A."
                                SiConnectionState.PERMISSION_REQUIRED -> "Grant ACCESS_INDEXED_FILES permission so Open Gallery can query System Intelligence."
                                SiConnectionState.APPROVAL_REQUIRED -> "Allow Open Gallery in System Intelligence Connected Apps to ask questions about photos."
                                SiConnectionState.CONNECTED -> ""
                            }
                            Text(
                                text = title,
                                style = OneUi.type.sectionHeader.copy(fontSize = 16.sp),
                                color = c.onSurface
                            )
                            Text(
                                text = body,
                                style = OneUi.type.body,
                                color = c.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (siStatus.state == SiConnectionState.PERMISSION_REQUIRED) {
                                    OneUiCapsuleButton(
                                        text = "Grant permission",
                                        onClick = {
                                            siPermissionLauncher.launch(SystemIntelligenceClient.PERMISSION_ACCESS_INDEXED_FILES)
                                        }
                                    )
                                } else {
                                    OneUiCapsuleButton(
                                        text = "Open System Intelligence",
                                        onClick = onOpenSiSettings
                                    )
                                }
                                OneUiCapsuleButton(
                                    text = "Refresh",
                                    onClick = onRefreshStatus
                                )
                            }
                        }
                    }
                }

                // Automatic System Intelligence Summary & Cached OCR Card
                if (siDescription != null && (siDescription.shortDescription.isNotBlank() || siDescription.bodyText.isNotBlank())) {
                    OneUiCardGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Indexed summary",
                                style = OneUi.type.sectionLabel,
                                color = c.onSurfaceVariant
                            )
                            if (siDescription.shortDescription.isNotBlank()) {
                                Text(
                                    text = siDescription.shortDescription,
                                    style = OneUi.type.body,
                                    color = c.onSurface
                                )
                            }
                            if (siDescription.bodyText.isNotBlank()) {
                                HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Indexed OCR text",
                                        style = OneUi.type.sectionLabel,
                                        color = c.onSurfaceVariant
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(c.surfaceContainer)
                                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                                copyToClipboard("OCR text", siDescription.bodyText)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_copy),
                                            style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                                            color = c.onSurface
                                        )
                                    }
                                }
                                SelectionContainer {
                                    Text(
                                        text = siDescription.bodyText,
                                        style = OneUi.type.listSecondary,
                                        color = c.onSurface,
                                        maxLines = 6,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick prompt capsule chips
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    quickPrompts.forEach { prompt ->
                        Box(
                            modifier = Modifier
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(c.surface)
                                .recoilClickable(RecoilKind.Button, CircleShape) {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    questionText = prompt
                                    onAsk(prompt, preferPeerOffload, allowCloud)
                                }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = prompt,
                                style = OneUi.type.chip,
                                color = c.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Optional routing chips (Peer offload / Cloud Gemini when available)
                if (siStatus.peerOffloadReady || (siStatus.hasCloudKeys && siStatus.allowPhotosInCloud)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (siStatus.peerOffloadReady) {
                            OneUiChip(
                                text = "Peer: ${siStatus.peerName.ifBlank { "Offload" }}",
                                selected = preferPeerOffload,
                                onClick = { preferPeerOffload = !preferPeerOffload }
                            )
                        }
                        if (siStatus.hasCloudKeys && siStatus.allowPhotosInCloud) {
                            OneUiChip(
                                text = "Cloud Gemini",
                                selected = allowCloud,
                                onClick = { allowCloud = !allowCloud }
                            )
                        }
                    }
                }

                // Live SiAskUiState response card
                when (siAskState) {
                    is SiAskUiState.Idle -> Unit
                    is SiAskUiState.Loading -> {
                        OneUiCardGroup {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = c.accent
                                )
                                Column {
                                    Text(
                                        text = "Analyzing photo…",
                                        style = OneUi.type.listPrimary.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                                        color = c.onSurface
                                    )
                                    if (siAskState.prompt.isNotBlank()) {
                                        Text(
                                            text = siAskState.prompt,
                                            style = OneUi.type.listSecondary,
                                            color = c.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    is SiAskUiState.Answer -> {
                        val answer = siAskState.answer
                        val modelBadge = buildString {
                            append(answer.modelName.ifBlank { siStatus.localLlmName.ifBlank { "Gemini Nano (AICore)" } })
                            if (answer.offloaded && answer.peerName.isNotBlank()) {
                                append(" · ${answer.peerName}")
                            }
                        }
                        OneUiCardGroup {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(c.accent.copy(alpha = 0.14f))
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            painter = OneUiIcons.painter(OneUiIcons.SparkleAi),
                                            contentDescription = null,
                                            tint = c.accent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = modelBadge,
                                            style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                                            color = c.accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(c.surfaceContainer)
                                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                                copyToClipboard("AI Answer", answer.text)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_copy),
                                            style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                                            color = c.onSurface
                                        )
                                    }
                                }

                                SelectionContainer {
                                    Text(
                                        text = answer.text,
                                        style = OneUi.type.body,
                                        color = c.onSurface
                                    )
                                }

                                if (answer.extractedOcr.isNotBlank()) {
                                    HorizontalDivider(thickness = 0.5.dp, color = c.divider)
                                    Text(
                                        text = "Extracted text",
                                        style = OneUi.type.sectionLabel,
                                        color = c.onSurfaceVariant
                                    )
                                    SelectionContainer {
                                        Text(
                                            text = answer.extractedOcr,
                                            style = OneUi.type.listSecondary,
                                            color = c.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                    is SiAskUiState.Error -> {
                        OneUiCardGroup {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = siAskState.message,
                                    style = OneUi.type.body,
                                    color = c.negative
                                )
                                OneUiCapsuleButton(
                                    text = "Open System Intelligence Settings",
                                    onClick = onOpenSiSettings
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Custom question input capsule
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(52.dp)
                    .clip(CircleShape)
                    .background(c.surface)
                    .border(width = 1.5.dp, brush = aiGradient, shape = CircleShape)
                    .padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (questionText.isNotBlank()) {
                                onAsk(questionText.trim(), preferPeerOffload, allowCloud)
                            }
                        }
                    ),
                    textStyle = OneUi.type.body.copy(color = c.onSurface),
                    cursorBrush = SolidColor(c.accent),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (questionText.isEmpty()) {
                                Text(
                                    text = "Ask about ${item.name.substringBeforeLast('.').take(24)}…",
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
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (questionText.isNotBlank()) c.accent else c.surfaceContainer)
                        .recoilClickable(RecoilKind.Button, CircleShape, enabled = questionText.isNotBlank()) {
                            onAsk(questionText.trim(), preferPeerOffload, allowCloud)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.SparkleAi),
                        contentDescription = "Ask",
                        tint = if (questionText.isNotBlank()) OneUiGray.G01 else c.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

internal data class MinimapViewportRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)

/**
 * Computes minimap box dimensions in dp, enforcing safe minimum bounds so extreme-aspect
 * long screenshots (e.g. 1080x26359) and ultra-wide panoramas never collapse into unreadable
 * slivers or violate viewport indicator coercion ranges.
 */
internal fun computeZoomMinimapBoxDp(
    imageAspectRatio: Float,
    maxWidthDp: Float = 80f,
    maxHeightDp: Float = 120f,
    minWidthDp: Float = 36f,
    minHeightDp: Float = 36f
): Pair<Float, Float> {
    val safeAspect = if (imageAspectRatio.isFinite() && imageAspectRatio > 0f) imageAspectRatio else 1f
    val boxAspect = maxWidthDp / maxHeightDp
    val rawW = if (safeAspect > boxAspect) maxWidthDp else maxHeightDp * safeAspect
    val rawH = if (safeAspect > boxAspect) maxWidthDp / safeAspect else maxHeightDp
    return rawW.coerceIn(minWidthDp, maxWidthDp) to rawH.coerceIn(minHeightDp, maxHeightDp)
}

/**
 * Computes the viewport indicator rectangle inside the zoom minimap safely for any aspect ratio
 * and canvas size (never passing `max < min` to `coerceIn`).
 */
internal fun computeMinimapViewportRect(
    canvasWidth: Float,
    canvasHeight: Float,
    imageAspectRatio: Float,
    parentWidth: Float,
    parentHeight: Float,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    minIndicatorPx: Float
): MinimapViewportRect {
    val safeCanvasW = canvasWidth.coerceAtLeast(1f)
    val safeCanvasH = canvasHeight.coerceAtLeast(1f)
    val safeParentW = parentWidth.coerceAtLeast(1f)
    val safeParentH = parentHeight.coerceAtLeast(1f)
    val safeAspect = if (imageAspectRatio.isFinite() && imageAspectRatio > 0f) imageAspectRatio else 1f
    val safeScale = if (scale.isFinite()) scale.coerceAtLeast(1f) else 1f
    val safeMinIndicator = minIndicatorPx.coerceAtLeast(1f)

    val imgW = minOf(safeParentW, safeParentH * safeAspect).coerceAtLeast(1f)
    val imgH = (imgW / safeAspect).coerceAtLeast(1f)

    val visibleFractionX = minOf(1f, safeParentW / maxOf(1f, imgW * safeScale))
    val visibleFractionY = minOf(1f, safeParentH / maxOf(1f, imgH * safeScale))

    // Map indicator along the fitted content area inside the minimap, with a visible floor
    val fitW = minOf(safeCanvasW, safeCanvasH * safeAspect)
    val fitH = minOf(safeCanvasH, safeCanvasW / safeAspect)
    val trackMinW = minOf(safeMinIndicator, safeCanvasW)
    val trackMinH = minOf(safeMinIndicator, safeCanvasH)
    val trackW = fitW.coerceIn(trackMinW, safeCanvasW)
    val trackH = fitH.coerceIn(trackMinH, safeCanvasH)
    val trackLeft = (safeCanvasW - trackW) / 2f
    val trackTop = (safeCanvasH - trackH) / 2f

    val safeMinW = minOf(safeMinIndicator, trackW)
    val safeMinH = minOf(safeMinIndicator, trackH)
    val viewportWidth = (trackW * visibleFractionX).coerceIn(safeMinW, trackW)
    val viewportHeight = (trackH * visibleFractionY).coerceIn(safeMinH, trackH)

    val maxPanX = maxOf(0.001f, (imgW * safeScale - safeParentW) / 2f)
    val maxPanY = maxOf(0.001f, (imgH * safeScale - safeParentH) / 2f)

    val panFractionX = (-offsetX / maxPanX).coerceIn(-1f, 1f)
    val panFractionY = (-offsetY / maxPanY).coerceIn(-1f, 1f)

    val maxTravelX = maxOf(0f, trackW - viewportWidth)
    val maxTravelY = maxOf(0f, trackH - viewportHeight)

    val rectX = trackLeft + (maxTravelX / 2f * (1f + panFractionX)).coerceIn(0f, maxTravelX)
    val rectY = trackTop + (maxTravelY / 2f * (1f + panFractionY)).coerceIn(0f, maxTravelY)

    return MinimapViewportRect(
        left = rectX,
        top = rectY,
        width = viewportWidth,
        height = viewportHeight
    )
}

/**
 * Returns 3.0x for standard photos, or the readable width/height fill scale (capped at 24x)
 * when double-tapping an extreme-aspect long screenshot or ultra-wide panorama.
 */
internal fun computeDoubleTapTargetScale(
    composableW: Float,
    composableH: Float,
    imageAspectRatio: Float,
    defaultScale: Float = 3.0f,
    maxFillScale: Float = 24f
): Float {
    if (composableW <= 0f || composableH <= 0f || !imageAspectRatio.isFinite() || imageAspectRatio <= 0f) {
        return defaultScale
    }
    val imageW = minOf(composableW, composableH * imageAspectRatio).coerceAtLeast(1f)
    val imageH = (imageW / imageAspectRatio).coerceAtLeast(1f)
    val fillScale = maxOf(composableW / imageW, composableH / imageH)
    return if (fillScale > defaultScale) fillScale.coerceAtMost(maxFillScale) else defaultScale
}
