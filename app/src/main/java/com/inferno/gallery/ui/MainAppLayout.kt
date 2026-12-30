package com.inferno.gallery.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import coil3.compose.AsyncImage
import com.inferno.gallery.R
import com.inferno.gallery.data.AlbumMediaFilter
import com.inferno.gallery.data.BucketNames
import com.inferno.gallery.data.MediaUriUtils
import com.inferno.gallery.data.NativeTimelineItem
import com.inferno.gallery.data.SettingsRepository
import com.inferno.gallery.ui.components.AlbumFilterBottomSheet
import com.inferno.gallery.ui.components.DisplayAndSortBottomSheet
import com.inferno.gallery.ui.components.OneUiMenuSheet
import com.inferno.gallery.ui.components.PhotonDialog
import com.inferno.gallery.ui.components.RenameAlbumDialog
import com.inferno.gallery.ui.components.TrashSessionOptions
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiBottomEdgeVeil
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiMenuItem
import com.inferno.gallery.ui.oneui.OneUiNavIconMotion
import com.inferno.gallery.ui.oneui.OneUiPopupMenu
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiTopActionPill
import com.inferno.gallery.ui.oneui.OneUiTopEdgeVeil
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.oneUiGlass
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.people.PeopleScreen
import com.inferno.gallery.ui.people.PeopleViewModel
import com.inferno.gallery.ui.people.PersonDetailScreen
import com.inferno.gallery.ui.theme.ShapeEdgeTop
import com.inferno.gallery.ui.theme.ShapeMedium
import com.inferno.gallery.ui.utils.ShareUtils
import com.inferno.gallery.ui.utils.popBackStackSafely
import com.inferno.gallery.ui.vault.VaultPinVerifyDialog
import com.inferno.gallery.workers.MediaSyncWorker
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

/**
 * Shared [HazeState] provided by [MainAppLayout] so every floating glass pill,
 * sticky date capsule, go-to-top button, and progressive edge veil blurs live scrolling content.
 */
val LocalGalleryHazeState = compositionLocalOf<HazeState?> { null }

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalSharedTransitionApi::class,
)
@Composable
fun MainAppLayout(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onPhotoClick: (String, String?, String?) -> Unit,
    onCreateCollage: (List<String>) -> Unit = {},
    onCreateStitch: (List<String>) -> Unit = {},
    onOpenEditor: (String) -> Unit = {},
    onNavigateToVault: () -> Unit = {},
    onNavigateToCustomizeToolbars: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: GalleryViewModel = viewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()

    val settingsViewModel: SettingsViewModel = viewModel(
        viewModelStoreOwner = context as ViewModelStoreOwner,
    )
    val peopleViewModel: PeopleViewModel = run {
        var cur = context
        while (cur is android.content.ContextWrapper) {
            if (cur is ViewModelStoreOwner) break
            cur = cur.baseContext
        }
        viewModel(viewModelStoreOwner = cur as ViewModelStoreOwner)
    }

    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val selectedUris by viewModel.selectedUris.collectAsState()
    val photoStacksEnabled by viewModel.photoStacksEnabled.collectAsState()
    val photoStackIndex by viewModel.photoStackIndex.collectAsState()
    val selectedFilterIndex by viewModel.selectedFilterIndex.collectAsState()
    val isDragSelecting by viewModel.isDragSelecting.collectAsState()
    val viewMode by viewModel.viewMode.collectAsState()
    val timelineGroupBy by viewModel.timelineGroupBy.collectAsState()
    val sortOrder by viewModel.sortOrder.collectAsState()
    val albumSortOrder by viewModel.albumSortOrder.collectAsState()
    val albumLayoutMode by viewModel.albumLayoutMode.collectAsState()
    val showVideosInDock by viewModel.showVideosInDock.collectAsState()
    val defaultStartupTab by settingsViewModel.defaultStartupTab.collectAsState()
    val isTopBarCollapsed by viewModel.isTopBarCollapsed.collectAsState()
    val isFastScrolling by viewModel.isFastScrolling.collectAsState()
    val allAlbums by viewModel.allAlbums.collectAsState()
    val favoriteIds by viewModel.favoriteIds.collectAsState()
    val nativeTimelineSnapshot by viewModel.nativeTimelineSnapshot.collectAsState()

    val initialStartDestination = remember {
        val raw = SettingsRepository.sanitizeStartupTab(defaultStartupTab, showVideosInDock)
        if (raw == "search") "photos" else raw
    }
    val nestedNavController = rememberNavController()
    val navBackStackEntry by nestedNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: initialStartDestination

    LaunchedEffect(currentRoute) {
        viewModel.setTopBarCollapsed(false)
    }

    val rawAlbumName = navBackStackEntry?.arguments?.getString("bucketName")
    val albumNameArg = remember(rawAlbumName) {
        rawAlbumName?.let { runCatching { Uri.decode(it) }.getOrDefault(it) }
    }
    val albumMediaFilter by viewModel.albumMediaFilter.collectAsState()
    val trashCount by viewModel.trashCount.collectAsState()
    val videoCount by viewModel.videoCount.collectAsState()
    val currentMediaCount by viewModel.currentMediaCount.collectAsState()

    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var showDisplaySortSheet by remember { mutableStateOf(false) }
    var newAlbumName by remember { mutableStateOf("") }
    var showRenameAlbumDialog by remember { mutableStateOf(false) }
    var showFilterAlbumSheet by remember { mutableStateOf(false) }
    var showTrashRestoreConfirmDialog by remember { mutableStateOf(false) }
    var showTrashDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showEmptyTrashConfirmDialog by remember { mutableStateOf(false) }
    var showOneUiMenuSheet by rememberSaveable { mutableStateOf(false) }
    var showTabletSettingsPanel by rememberSaveable { mutableStateOf(false) }
    var tabletSettingsSection by rememberSaveable { mutableStateOf<String?>(null) }
    var showRootCreatePopup by remember { mutableStateOf(false) }
    var showRootOverflowPopup by remember { mutableStateOf(false) }
    var showAlbumOptionsMenu by remember { mutableStateOf(false) }

    // Adaptive window metrics (references/09 §7.2)
    val config = LocalConfiguration.current
    val screenWidthDp = config.screenWidthDp
    val screenHeightDp = config.screenHeightDp
    val isLargeScreen = screenWidthDp >= 600
    val isExpandedWidth = screenWidthDp >= 840
    val isShortHeight = screenHeightDp < 480
    var drawerExpanded by rememberSaveable(isLargeScreen, isShortHeight) {
        mutableStateOf(isExpandedWidth && !isShortHeight)
    }
    LaunchedEffect(isLargeScreen) {
        if (isLargeScreen) {
            showOneUiMenuSheet = false
        } else if (showTabletSettingsPanel) {
            // Preserve settings open state across tablet -> phone resize
            val pendingSection = tabletSettingsSection
            showTabletSettingsPanel = false
            tabletSettingsSection = null
            if (pendingSection != null) {
                nestedNavController.navigate("settings/${Uri.encode(pendingSection)}") {
                    launchSingleTop = true
                }
            } else {
                nestedNavController.navigate("settings") {
                    launchSingleTop = true
                }
            }
        }
    }

    // Collect toast events from ViewModel
    LaunchedEffect(Unit) {
        viewModel.toastEvent.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    // Media pickers for launching Collage & Stitch from Menu / Create
    val selectAtLeastTwoToast = stringResource(R.string.toast_select_at_least_two_photos)
    val pickCollageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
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

    // ── Permissions & Onboarding Flow ──────────────────────────────────────
    val onboardingV210Completed by viewModel.onboardingV210Completed.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    fun checkPhotosPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED)
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun checkVideosPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED)
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun checkAllFilesPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    var photosGranted by remember { mutableStateOf(checkPhotosPermission()) }
    var videosGranted by remember { mutableStateOf(checkVideosPermission()) }
    var allFilesGranted by remember { mutableStateOf(checkAllFilesPermission()) }
    var hasRequestedMediaOnce by remember { mutableStateOf(false) }

    val triggerSync = {
        viewModel.runFastInitialSync()
        val syncWorkRequest = OneTimeWorkRequestBuilder<MediaSyncWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "MediaSyncWorker",
            ExistingWorkPolicy.REPLACE,
            syncWorkRequest,
        )
    }

    fun updatePermissionStates() {
        val wasMediaGranted = photosGranted
        photosGranted = checkPhotosPermission()
        videosGranted = checkVideosPermission()
        allFilesGranted = checkAllFilesPermission()
        if (!wasMediaGranted && photosGranted) {
            viewModel.runFastInitialSync()
            triggerSync()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                updatePermissionStates()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val intentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { updatePermissionStates() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { updatePermissionStates() }

    var pendingTrashUris by remember { mutableStateOf<List<String>>(emptyList()) }

    val trashLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val selected = pendingTrashUris.ifEmpty { viewModel.selectedUris.value.toList() }
            viewModel.trashSelectedMedia(selected)
            viewModel.clearSelection()
        }
        pendingTrashUris = emptyList()
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val selected = pendingTrashUris.ifEmpty { viewModel.selectedUris.value.toList() }
            viewModel.restoreSelectedMedia(selected)
            viewModel.clearSelection()
        }
        pendingTrashUris = emptyList()
    }

    val permanentDeleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val selected = pendingTrashUris.ifEmpty { viewModel.selectedUris.value.toList() }
            viewModel.deleteSelectedMediaFromDb(selected)
            viewModel.clearSelection()
        }
        pendingTrashUris = emptyList()
    }

    val hasRequiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        photosGranted && videosGranted
    } else {
        photosGranted
    }

    if (onboardingV210Completed == null) {
        Box(modifier = modifier.fillMaxSize().background(OneUi.colors.background))
        return
    }

    // If Android media permissions are already granted, silently mark onboarding done and enter Gallery.
    LaunchedEffect(hasRequiredPermissions, onboardingV210Completed) {
        if (hasRequiredPermissions && onboardingV210Completed == false) {
            viewModel.completeOnboarding()
            viewModel.runFastInitialSync()
            triggerSync()
        }
    }

    if (!hasRequiredPermissions) {
        PermissionOnboardingScreen(
            photosGranted = photosGranted,
            videosGranted = videosGranted,
            allFilesGranted = allFilesGranted,
            initialStep = 0,
            onGrantMediaClick = {
                val activity = context as? android.app.Activity
                val showRationale = activity?.let {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.READ_MEDIA_IMAGES) ||
                            ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.READ_MEDIA_VIDEO)
                    } else {
                        ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.READ_EXTERNAL_STORAGE)
                    }
                } ?: true

                if (hasRequestedMediaOnce && !photosGranted && !showRationale) {
                    Toast.makeText(context, resources.getString(R.string.toast_perms_denied_settings), Toast.LENGTH_LONG).show()
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    intentLauncher.launch(intent)
                } else {
                    hasRequestedMediaOnce = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_MEDIA_IMAGES,
                                Manifest.permission.READ_MEDIA_VIDEO,
                                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                                Manifest.permission.ACCESS_MEDIA_LOCATION,
                            )
                        )
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_MEDIA_IMAGES,
                                Manifest.permission.READ_MEDIA_VIDEO,
                                Manifest.permission.ACCESS_MEDIA_LOCATION,
                            )
                        )
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.READ_EXTERNAL_STORAGE,
                                Manifest.permission.ACCESS_MEDIA_LOCATION,
                            )
                        )
                    }
                }
            },
            onGrantAllFilesClick = {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
                intentLauncher.launch(intent)
            },
            onContinueClick = {
                viewModel.completeOnboarding()
                viewModel.runFastInitialSync()
                triggerSync()
            },
            settingsViewModel = settingsViewModel,
            modifier = modifier,
        )
        return
    }

    // ── Ensure ACCESS_MEDIA_LOCATION is granted for existing installs so EXIF GPS is unredacted across all folders ──
    val mediaLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.scanGpsMetadata()
        }
    }
    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_MEDIA_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            mediaLocationLauncher.launch(Manifest.permission.ACCESS_MEDIA_LOCATION)
        }
    }

    // ── Shared One UI 9 Haze State & Navigation Helpers ────────────────────
    val hazeState = remember { HazeState() }
    val c = OneUi.colors

    val isHomeScreen = currentRoute == "photos" || currentRoute == null
    val isRootTab = currentRoute == "photos" ||
        currentRoute == "videos" ||
        currentRoute == "albums" ||
        currentRoute == "collections" ||
        currentRoute == null
    val isAlbumScreen = currentRoute == "album/{bucketName}"
    val isDrawerEligibleRoute = isRootTab ||
        isAlbumScreen ||
        currentRoute == "search" ||
        currentRoute == "all_albums" ||
        currentRoute == "pinned_albums" ||
        currentRoute == "people_list" ||
        currentRoute == "people" ||
        currentRoute == "person_detail/{personId}" ||
        currentRoute == "places_list" ||
        currentRoute == "photo_map" ||
        currentRoute == "duplicate_cleaner"
    val showLeftDrawer = isLargeScreen && isDrawerEligibleRoute
    val showBottomNav = !isLargeScreen && isRootTab && !isSelectionMode && !isFastScrolling

    val navigateRootTab: (String) -> Unit = { route ->
        if (nestedNavController.currentDestination?.route == route) {
            when (route) {
                "photos" -> viewModel.triggerPhotosScrollToTop()
                "videos" -> viewModel.triggerVideosScrollToTop()
                "albums" -> viewModel.triggerAlbumsScrollToTop()
                "collections" -> viewModel.triggerCollectionsScrollToTop()
            }
        } else {
            nestedNavController.navigate(route) {
                popUpTo(nestedNavController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val openAlbumBucket: (String) -> Unit = { bucketName ->
        viewModel.resetGridScrollPosition(bucketName)
        viewModel.setBucket(bucketName)
        val encoded = Uri.encode(bucketName)
        nestedNavController.navigate("album/$encoded") {
            launchSingleTop = true
        }
    }

    val openSearch: () -> Unit = {
        nestedNavController.navigate("search") {
            launchSingleTop = true
        }
    }

    val openSettings: () -> Unit = {
        if (isLargeScreen) {
            tabletSettingsSection = null
            showTabletSettingsPanel = true
        } else {
            nestedNavController.navigate("settings") {
                launchSingleTop = true
            }
        }
    }

    val navigateToSettingsSection: (String) -> Unit = { nextSection ->
        if (isLargeScreen) {
            tabletSettingsSection = nextSection
            showTabletSettingsPanel = true
        } else {
            val currentSection = nestedNavController.currentBackStackEntry
                ?.arguments
                ?.getString("section")
                ?.let { raw -> runCatching { Uri.decode(raw) }.getOrDefault(raw) }
            if (currentSection != nextSection) {
                nestedNavController.navigate("settings/${Uri.encode(nextSection)}")
            }
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val toolbarHeight = if (isShortHeight) 56.dp else OneUiDimens.ToolbarHeight

    val targetBottomPadding = when {
        isSelectionMode -> navBarBottom + OneUiDimens.BottomNavOffset + OneUiDimens.BottomNavHeight + 24.dp
        !isLargeScreen && isRootTab -> navBarBottom + OneUiDimens.BottomNavOffset + OneUiDimens.BottomNavHeight + 24.dp
        else -> navBarBottom + 16.dp
    }
    val animatedBottomPadding by animateDpAsState(
        targetValue = targetBottomPadding.coerceAtLeast(0.dp),
        animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Default),
        label = "oneUiBottomContentPadding",
    )

    val effectivePadding = PaddingValues(
        top = if (isRootTab || isAlbumScreen) statusBarTop + toolbarHeight else 0.dp,
        bottom = animatedBottomPadding,
    )

    CompositionLocalProvider(LocalGalleryHazeState provides hazeState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(c.background),
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // ── Tablet / Medium / Expanded (>=600dp) Floating Left Drawer Card ──
                if (showLeftDrawer) {
                    OneUiGalleryTabletDrawer(
                        currentRoute = currentRoute,
                        albumNameArg = albumNameArg,
                        albums = allAlbums,
                        expanded = drawerExpanded,
                        isExpandedWidth = isExpandedWidth,
                        onToggleExpanded = { drawerExpanded = !drawerExpanded },
                        onNavigatePictures = { navigateRootTab("photos") },
                        onNavigateAlbums = { navigateRootTab("albums") },
                        onNavigateCollections = { navigateRootTab("collections") },
                        onOpenAlbum = openAlbumBucket,
                        onNavigateVideos = { navigateRootTab("videos") },
                        onNavigateFavorites = { openAlbumBucket(BucketNames.FAVORITES) },
                        onNavigateRecent = { openAlbumBucket(BucketNames.ALL) },
                        onNavigateShotTypes = openSearch,
                        onNavigateVault = onNavigateToVault,
                        onNavigateTrash = { openAlbumBucket(BucketNames.TRASH) },
                        onNavigateCleaner = { nestedNavController.navigate("duplicate_cleaner") { launchSingleTop = true } },
                        onNavigateSettings = openSettings,
                    )
                }

                // ── Full-bleed Content Pane + Floating Chrome ──
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    // Layer 1: Scrolling content marked as hazeSource for all glass pills & edge veils
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = hazeState),
                    ) {
                        NavHost(
                            navController = nestedNavController,
                            startDestination = initialStartDestination,
                            enterTransition = { getEnterTransition(initialState.destination.route, targetState.destination.route) },
                            exitTransition = { getExitTransition(initialState.destination.route, targetState.destination.route) },
                            popEnterTransition = { getEnterTransition(initialState.destination.route, targetState.destination.route) },
                            popExitTransition = { getExitTransition(initialState.destination.route, targetState.destination.route) },
                        ) {
                            composable("photos") {
                                GalleryScreen(
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    onPhotoClick = onPhotoClick,
                                    viewModel = viewModel,
                                    contentPadding = effectivePadding,
                                    isMainTab = true,
                                    topBarCollapseFractionProvider = { if (isTopBarCollapsed) 1f else 0f },
                                    onNavigateToSettings = openSettings,
                                )
                            }

                            composable("videos") {
                                GalleryScreen(
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    onPhotoClick = onPhotoClick,
                                    viewModel = viewModel,
                                    contentPadding = effectivePadding,
                                    bucketName = BucketNames.VIDEOS,
                                    isMainTab = true,
                                    topBarCollapseFractionProvider = { if (isTopBarCollapsed) 1f else 0f },
                                    onNavigateToSettings = openSettings,
                                )
                            }

                            composable(
                                route = "albums",
                                enterTransition = {
                                    when {
                                        initialState.destination.route?.startsWith("album/") == true -> albumClosePopEnterTransition()
                                        initialState.destination.route == "all_albums" || initialState.destination.route == "pinned_albums" -> subScreenPopEnterTransition()
                                        else -> getEnterTransition(initialState.destination.route, targetState.destination.route)
                                    }
                                },
                                exitTransition = {
                                    when {
                                        targetState.destination.route?.startsWith("album/") == true -> albumOpenExitTransition()
                                        targetState.destination.route == "all_albums" || targetState.destination.route == "pinned_albums" -> subScreenExitTransition()
                                        else -> getExitTransition(initialState.destination.route, targetState.destination.route)
                                    }
                                },
                                popEnterTransition = {
                                    when {
                                        initialState.destination.route?.startsWith("album/") == true -> albumClosePopEnterTransition()
                                        initialState.destination.route == "all_albums" || initialState.destination.route == "pinned_albums" -> subScreenPopEnterTransition()
                                        else -> getEnterTransition(initialState.destination.route, targetState.destination.route)
                                    }
                                },
                                popExitTransition = {
                                    when {
                                        targetState.destination.route?.startsWith("album/") == true -> albumOpenExitTransition()
                                        targetState.destination.route == "all_albums" || targetState.destination.route == "pinned_albums" -> subScreenExitTransition()
                                        else -> getExitTransition(initialState.destination.route, targetState.destination.route)
                                    }
                                },
                            ) {
                                var pendingCoverAlbumName by remember { mutableStateOf<String?>(null) }
                                val pickCoverLauncher = rememberLauncherForActivityResult(
                                    contract = ActivityResultContracts.PickVisualMedia()
                                ) { uri ->
                                    if (uri != null) {
                                        pendingCoverAlbumName?.let { albumName ->
                                            viewModel.setAlbumCustomCover(albumName, uri.toString())
                                        }
                                    }
                                    pendingCoverAlbumName = null
                                }

                                AlbumsScreen(
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = this,
                                    viewModel = viewModel,
                                    contentPadding = effectivePadding,
                                    onAlbumClick = openAlbumBucket,
                                    onNavigateToVault = onNavigateToVault,
                                    onNavigateToDuplicateCleaner = { nestedNavController.navigate("duplicate_cleaner") },
                                    onNavigateToPhotoMap = { nestedNavController.navigate("photo_map") },
                                    onNavigateToPlacesList = { nestedNavController.navigate("places_list") },
                                    onNavigateToPeople = { nestedNavController.navigate("people_list") },
                                    onPersonClick = { personId -> nestedNavController.navigate("person_detail/$personId") },
                                    onNavigateToAllAlbums = { nestedNavController.navigate("all_albums") },
                                    onNavigateToPinnedAlbums = { nestedNavController.navigate("pinned_albums") },
                                    onCreateCollage = onCreateCollage,
                                    onCreateStitch = onCreateStitch,
                                    onOpenEditor = onOpenEditor,
                                    onChangeCover = { albumName ->
                                        pendingCoverAlbumName = albumName
                                        pickCoverLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    onDeleteCover = { albumName -> viewModel.removeAlbumCustomCover(albumName) },
                                )
                            }

                            composable(
                                route = "collections",
                                enterTransition = {
                                    val from = initialState.destination.route
                                    if (from in listOf("places_list", "photo_map", "duplicate_cleaner", "people_list", "people") ||
                                        from?.startsWith("person") == true ||
                                        from?.startsWith("album/") == true
                                    ) {
                                        collectionsSubScreenPopEnterTransition()
                                    } else {
                                        getEnterTransition(from, targetState.destination.route)
                                    }
                                },
                                exitTransition = {
                                    val to = targetState.destination.route
                                    if (to in listOf("places_list", "photo_map", "duplicate_cleaner", "people_list", "people") ||
                                        to?.startsWith("person") == true ||
                                        to?.startsWith("album/") == true
                                    ) {
                                        collectionsSubScreenExitTransition()
                                    } else {
                                        getExitTransition(initialState.destination.route, to)
                                    }
                                },
                                popEnterTransition = {
                                    val from = initialState.destination.route
                                    if (from in listOf("places_list", "photo_map", "duplicate_cleaner", "people_list", "people") ||
                                        from?.startsWith("person") == true ||
                                        from?.startsWith("album/") == true
                                    ) {
                                        collectionsSubScreenPopEnterTransition()
                                    } else {
                                        getEnterTransition(from, targetState.destination.route)
                                    }
                                },
                                popExitTransition = {
                                    val to = targetState.destination.route
                                    if (to in listOf("places_list", "photo_map", "duplicate_cleaner", "people_list", "people") ||
                                        to?.startsWith("person") == true ||
                                        to?.startsWith("album/") == true
                                    ) {
                                        collectionsSubScreenPopExitTransition()
                                    } else {
                                        getExitTransition(initialState.destination.route, to)
                                    }
                                },
                            ) {
                                CollectionsScreen(
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = this,
                                    viewModel = viewModel,
                                    contentPadding = effectivePadding,
                                    onAlbumClick = openAlbumBucket,
                                    onPersonClick = { personId -> nestedNavController.navigate("person_detail/$personId") },
                                    onNavigateToVault = onNavigateToVault,
                                    onNavigateToDuplicateCleaner = { nestedNavController.navigate("duplicate_cleaner") },
                                    onNavigateToPhotoMap = { nestedNavController.navigate("photo_map") },
                                    onNavigateToPlacesList = { nestedNavController.navigate("places_list") },
                                    onNavigateToPeople = { nestedNavController.navigate("people_list") },
                                    onCreateCollage = onCreateCollage,
                                    onCreateStitch = onCreateStitch,
                                    onOpenEditor = onOpenEditor,
                                )
                            }

                            composable(
                                route = "places_list",
                                enterTransition = { subScreenEnterTransition() },
                                exitTransition = { subScreenExitTransition() },
                                popEnterTransition = { subScreenPopEnterTransition() },
                                popExitTransition = { subScreenPopExitTransition() },
                            ) {
                                PlacesListScreen(
                                    viewModel = viewModel,
                                    onNavigateUp = { nestedNavController.popBackStackSafely() },
                                    onNavigateToMap = { nestedNavController.navigate("photo_map") },
                                    onPlaceClick = { placeName ->
                                        val target = if (placeName.startsWith("place:")) placeName else "place:$placeName"
                                        openAlbumBucket(target)
                                    },
                                )
                            }

                            composable(
                                route = "duplicate_cleaner",
                                enterTransition = { subScreenEnterTransition() },
                                exitTransition = { subScreenExitTransition() },
                                popEnterTransition = { subScreenPopEnterTransition() },
                                popExitTransition = { subScreenPopExitTransition() },
                            ) {
                                DuplicateCleanerScreen(
                                    viewModel = viewModel,
                                    onNavigateBack = { nestedNavController.popBackStackSafely() },
                                )
                            }

                            composable(
                                route = "people_list",
                                enterTransition = { subScreenEnterTransition() },
                                exitTransition = { subScreenExitTransition() },
                                popEnterTransition = { subScreenPopEnterTransition() },
                                popExitTransition = { subScreenPopExitTransition() },
                            ) {
                                PeopleScreen(
                                    onBack = { nestedNavController.popBackStackSafely() },
                                    onPersonClick = { personId -> nestedNavController.navigate("person_detail/$personId") },
                                    onStartScan = { settingsViewModel.startFaceIndexing() },
                                    onNavigateToSettings = { navigateToSettingsSection("Smart Search & OCR") },
                                    viewModel = peopleViewModel,
                                )
                            }

                            composable(
                                route = "people",
                                enterTransition = { subScreenEnterTransition() },
                                exitTransition = { subScreenExitTransition() },
                                popEnterTransition = { subScreenPopEnterTransition() },
                                popExitTransition = { subScreenPopExitTransition() },
                            ) {
                                PeopleScreen(
                                    onBack = { nestedNavController.popBackStackSafely() },
                                    onPersonClick = { personId -> nestedNavController.navigate("person_detail/$personId") },
                                    onStartScan = { settingsViewModel.startFaceIndexing() },
                                    onNavigateToSettings = { navigateToSettingsSection("Smart Search & OCR") },
                                    viewModel = peopleViewModel,
                                )
                            }

                            composable(
                                route = "person_detail/{personId}",
                                arguments = listOf(navArgument("personId") { type = NavType.LongType }),
                                enterTransition = { subScreenEnterTransition() },
                                exitTransition = { subScreenExitTransition() },
                                popEnterTransition = { subScreenPopEnterTransition() },
                                popExitTransition = { subScreenPopExitTransition() },
                            ) { backStackEntry ->
                                val personId = backStackEntry.arguments?.getLong("personId") ?: return@composable
                                PersonDetailScreen(
                                    personId = personId,
                                    onBack = { nestedNavController.popBackStackSafely(backStackEntry) },
                                    onMediaClick = { media -> onPhotoClick(media.id.toString(), "person:$personId", null) },
                                    onCreateCollage = onCreateCollage,
                                    onCreateStitch = onCreateStitch,
                                )
                            }

                            composable(
                                route = "person/{personId}",
                                arguments = listOf(navArgument("personId") { type = NavType.LongType }),
                                enterTransition = { subScreenEnterTransition() },
                                exitTransition = { subScreenExitTransition() },
                                popEnterTransition = { subScreenPopEnterTransition() },
                                popExitTransition = { subScreenPopExitTransition() },
                            ) { backStackEntry ->
                                val personId = backStackEntry.arguments?.getLong("personId") ?: return@composable
                                PersonDetailScreen(
                                    personId = personId,
                                    onBack = { nestedNavController.popBackStackSafely(backStackEntry) },
                                    onMediaClick = { media -> onPhotoClick(media.id.toString(), "person:$personId", null) },
                                    onCreateCollage = onCreateCollage,
                                    onCreateStitch = onCreateStitch,
                                )
                            }

                            composable(
                                route = "album/{bucketName}",
                                enterTransition = { subScreenEnterTransition() },
                                exitTransition = { subScreenExitTransition() },
                                popEnterTransition = { subScreenPopEnterTransition() },
                                popExitTransition = { subScreenPopExitTransition() },
                            ) { backStackEntry ->
                                val rawBucketName = backStackEntry.arguments?.getString("bucketName") ?: ""
                                val bucketName = runCatching { Uri.decode(rawBucketName) }.getOrDefault(rawBucketName)
                                androidx.compose.runtime.key(bucketName) {
                                    GalleryScreen(
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        onPhotoClick = onPhotoClick,
                                        viewModel = viewModel,
                                        contentPadding = effectivePadding,
                                        bucketName = bucketName,
                                        topBarCollapseFractionProvider = { if (isTopBarCollapsed) 1f else 0f },
                                    )
                                }
                            }

                            composable(
                                route = "search",
                                enterTransition = { subScreenEnterTransition() },
                                exitTransition = { subScreenExitTransition() },
                                popEnterTransition = { subScreenPopEnterTransition() },
                                popExitTransition = { subScreenPopExitTransition() },
                            ) {
                                SearchScreen(
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    onPhotoClick = onPhotoClick,
                                    viewModel = viewModel,
                                    contentPadding = PaddingValues(top = statusBarTop, bottom = navBarBottom),
                                    onAlbumClick = openAlbumBucket,
                                    onPersonClick = { personId -> nestedNavController.navigate("person/$personId") },
                                    onOpenSmartSearchSettings = { navigateToSettingsSection("Smart Search & OCR") },
                                )
                            }

                            composable(
                                route = "settings",
                                enterTransition = { subScreenEnterTransition() },
                                exitTransition = { subScreenExitTransition() },
                                popEnterTransition = { subScreenPopEnterTransition() },
                                popExitTransition = { subScreenPopExitTransition() },
                            ) { backStackEntry ->
                                SettingsScreen(
                                    contentPadding = PaddingValues(0.dp),
                                    galleryViewModel = viewModel,
                                    onBackClick = { nestedNavController.popBackStackSafely(backStackEntry) },
                                    onNavigateToVault = onNavigateToVault,
                                    activeSection = null,
                                    onActiveSectionChange = { nextSection ->
                                        if (nextSection != null) navigateToSettingsSection(nextSection)
                                    },
                                )
                            }

                            composable(
                                route = "settings/{section}",
                                arguments = listOf(navArgument("section") { type = NavType.StringType }),
                                enterTransition = { subScreenEnterTransition() },
                                exitTransition = { subScreenExitTransition() },
                                popEnterTransition = { subScreenPopEnterTransition() },
                                popExitTransition = { subScreenPopExitTransition() },
                            ) { backStackEntry ->
                                val rawSection = backStackEntry.arguments?.getString("section") ?: return@composable
                                val decodedSection = runCatching { Uri.decode(rawSection) }.getOrDefault(rawSection)
                                SettingsScreen(
                                    contentPadding = PaddingValues(0.dp),
                                    galleryViewModel = viewModel,
                                    onBackClick = { nestedNavController.popBackStackSafely(backStackEntry) },
                                    onNavigateToVault = onNavigateToVault,
                                    activeSection = decodedSection,
                                    onActiveSectionChange = { nextSection ->
                                        if (nextSection == null) {
                                            nestedNavController.popBackStackSafely(backStackEntry)
                                        } else {
                                            navigateToSettingsSection(nextSection)
                                        }
                                    },
                                )
                            }

                            composable(
                                route = "photo_map",
                                enterTransition = { subScreenEnterTransition() },
                                exitTransition = { subScreenExitTransition() },
                                popEnterTransition = { subScreenPopEnterTransition() },
                                popExitTransition = { subScreenPopExitTransition() },
                            ) {
                                PhotoMapScreen(
                                    galleryViewModel = viewModel,
                                    onPhotoClick = onPhotoClick,
                                    onBackClick = { nestedNavController.popBackStackSafely() },
                                )
                            }

                            composable(
                                route = "all_albums",
                                enterTransition = { subScreenEnterTransition() },
                                exitTransition = { subScreenExitTransition() },
                                popEnterTransition = { subScreenPopEnterTransition() },
                                popExitTransition = { subScreenPopExitTransition() },
                            ) {
                                var pendingCoverAlbumName by remember { mutableStateOf<String?>(null) }
                                val pickCoverLauncher = rememberLauncherForActivityResult(
                                    contract = ActivityResultContracts.PickVisualMedia()
                                ) { uri ->
                                    if (uri != null) {
                                        pendingCoverAlbumName?.let { albumName ->
                                            viewModel.setAlbumCustomCover(albumName, uri.toString())
                                        }
                                    }
                                    pendingCoverAlbumName = null
                                }
                                AllAlbumsScreen(
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = this,
                                    galleryViewModel = viewModel,
                                    onBackClick = { nestedNavController.popBackStackSafely() },
                                    onAlbumClick = openAlbumBucket,
                                    onChangeCover = { bucketName ->
                                        pendingCoverAlbumName = bucketName
                                        pickCoverLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    onDeleteCover = { bucketName -> viewModel.removeAlbumCustomCover(bucketName) },
                                )
                            }

                            composable(
                                route = "pinned_albums",
                                enterTransition = { subScreenEnterTransition() },
                                exitTransition = { subScreenExitTransition() },
                                popEnterTransition = { subScreenPopEnterTransition() },
                                popExitTransition = { subScreenPopExitTransition() },
                            ) {
                                var pendingCoverAlbumName by remember { mutableStateOf<String?>(null) }
                                val pickCoverLauncher = rememberLauncherForActivityResult(
                                    contract = ActivityResultContracts.PickVisualMedia()
                                ) { uri ->
                                    if (uri != null) {
                                        pendingCoverAlbumName?.let { albumName ->
                                            viewModel.setAlbumCustomCover(albumName, uri.toString())
                                        }
                                    }
                                    pendingCoverAlbumName = null
                                }
                                PinnedAlbumsScreen(
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = this,
                                    galleryViewModel = viewModel,
                                    onBackClick = { nestedNavController.popBackStackSafely() },
                                    onAlbumClick = openAlbumBucket,
                                    onChangeCover = { bucketName ->
                                        pendingCoverAlbumName = bucketName
                                        pickCoverLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    onDeleteCover = { bucketName -> viewModel.removeAlbumCustomCover(bucketName) },
                                )
                            }
                        }
                    }

                    // Layer 2: Progressive Edge Blur Veils (references/05 §B)
                    if (isRootTab || isAlbumScreen) {
                        OneUiTopEdgeVeil(
                            hazeState = hazeState,
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }
                    if (showBottomNav || isSelectionMode) {
                        OneUiBottomEdgeVeil(
                            hazeState = hazeState,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }

                    // Layer 3: Floating Top Chrome (Selection / Album Two-Island / Root Action Bar -> Pill)
                    if (isRootTab || isAlbumScreen) {
                        OneUiGalleryTopChrome(
                            currentRoute = currentRoute,
                            albumNameArg = albumNameArg,
                            isSelectionMode = isSelectionMode,
                            selectedCount = selectedUris.size,
                            isDragSelecting = isDragSelecting,
                            isScrolled = isTopBarCollapsed,
                            isShortHeight = isShortHeight,
                            isLargeScreen = isLargeScreen,
                            trashCount = trashCount,
                            videoCount = videoCount,
                            favoriteCount = favoriteIds.size,
                            currentMediaCount = currentMediaCount,
                            albumMediaFilter = albumMediaFilter,
                            hazeState = hazeState,
                            showRootCreatePopup = showRootCreatePopup,
                            onShowRootCreatePopup = { showRootCreatePopup = it },
                            showRootOverflowPopup = showRootOverflowPopup,
                            onShowRootOverflowPopup = { showRootOverflowPopup = it },
                            showAlbumOptionsMenu = showAlbumOptionsMenu,
                            onShowAlbumOptionsMenu = { showAlbumOptionsMenu = it },
                            onClearSelection = { viewModel.clearSelection() },
                            onToggleSelectAll = { viewModel.toggleSelectAll() },
                            onNavigateUp = { nestedNavController.popBackStackSafely() },
                            onSearchClick = openSearch,
                            onCreateAlbumClick = { showCreateAlbumDialog = true },
                            onCollageClick = {
                                pickCollageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onStitchClick = {
                                pickStitchLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onDisplaySortClick = { showDisplaySortSheet = true },
                            onRefreshClick = { viewModel.refreshMedia() },
                            onSettingsClick = openSettings,
                            onEmptyTrashClick = { showEmptyTrashConfirmDialog = true },
                            onRenameAlbumClick = { showRenameAlbumDialog = true },
                            onFilterAlbumClick = { showFilterAlbumSheet = true },
                            onClearAlbumFilter = { viewModel.setAlbumMediaFilter(AlbumMediaFilter.ALL) },
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }

                    // Layer 4: Compact (<600dp) Floating Bottom Navigation Pill
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showBottomNav,
                        enter = slideInVertically(tween(OneUiDuration.PopEnter, easing = OneUiEasing.Default)) { it } +
                            fadeIn(tween(OneUiDuration.PopupAlpha, easing = LinearEasing)),
                        exit = slideOutVertically(tween(OneUiDuration.PopupExit, easing = OneUiEasing.Exit)) { it } +
                            fadeOut(tween(OneUiDuration.Short, easing = LinearEasing)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = OneUiDimens.BottomNavOffset),
                    ) {
                        OneUiGalleryBottomBar(
                            currentRoute = currentRoute,
                            hazeState = hazeState,
                            onNavigateToPictures = { navigateRootTab("photos") },
                            onNavigateToAlbums = { navigateRootTab("albums") },
                            onNavigateToCollections = { navigateRootTab("collections") },
                            onOpenMenu = { showOneUiMenuSheet = true },
                        )
                    }

                    // Layer 5: Multi-Select Floating One UI Glass Action Capsule
                    SelectionModeBottomOverlay(
                        isSelectionMode = isSelectionMode,
                        selectedUris = selectedUris,
                        favoriteIds = favoriteIds,
                        nativeTimelineItems = nativeTimelineSnapshot.items,
                        currentRoute = currentRoute,
                        albumNameArg = albumNameArg,
                        isHomeScreen = isHomeScreen,
                        photoStacksEnabled = photoStacksEnabled,
                        selectedFilterIndex = selectedFilterIndex,
                        photoStackIndex = photoStackIndex,
                        hazeState = hazeState,
                        viewModel = viewModel,
                        onCreateCollage = onCreateCollage,
                        onCreateStitch = onCreateStitch,
                        onNavigateToCustomizeToolbars = onNavigateToCustomizeToolbars,
                        showTrashRestoreConfirmDialog = showTrashRestoreConfirmDialog,
                        onShowTrashRestoreConfirmDialog = { showTrashRestoreConfirmDialog = it },
                        showTrashDeleteConfirmDialog = showTrashDeleteConfirmDialog,
                        onShowTrashDeleteConfirmDialog = { showTrashDeleteConfirmDialog = it },
                        onLaunchTrash = { uris, request ->
                            pendingTrashUris = uris
                            trashLauncher.launch(request)
                        },
                        onLaunchRestore = { uris, request ->
                            pendingTrashUris = uris
                            restoreLauncher.launch(request)
                        },
                        onLaunchPermanentDelete = { uris, request ->
                            pendingTrashUris = uris
                            permanentDeleteLauncher.launch(request)
                        },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }

            // Layer 6: Compact Phone Floating Menu Modal Sheet (phone_menu.png)
            if (!isLargeScreen) {
                OneUiMenuSheet(
                    visible = showOneUiMenuSheet,
                    onDismiss = { showOneUiMenuSheet = false },
                    onVideosClick = { navigateRootTab("videos") },
                    onFavoritesClick = { openAlbumBucket(BucketNames.FAVORITES) },
                    onPlacesClick = { nestedNavController.navigate("places_list") { launchSingleTop = true } },
                    onPeopleClick = { nestedNavController.navigate("people_list") { launchSingleTop = true } },
                    onVaultClick = onNavigateToVault,
                    onTrashClick = { openAlbumBucket(BucketNames.TRASH) },
                    onCleanerClick = { nestedNavController.navigate("duplicate_cleaner") { launchSingleTop = true } },
                    onSettingsClick = openSettings,
                    onCollageClick = {
                        pickCollageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onStitchClick = {
                        pickStitchLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                )
            }

            // Layer 7: Tablet Floating Left-Anchored Gallery Settings Panel (widthDp >= 600dp)
            if (isLargeScreen) {
                BackHandler(enabled = showTabletSettingsPanel) {
                    if (tabletSettingsSection != null) {
                        tabletSettingsSection = null
                    } else {
                        showTabletSettingsPanel = false
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showTabletSettingsPanel,
                    enter = fadeIn(tween(OneUiDuration.PopupAlpha, easing = LinearEasing)),
                    exit = fadeOut(tween(OneUiDuration.PopupExit, easing = LinearEasing)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = if (c.isDark) 0.38f else 0.04f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    showTabletSettingsPanel = false
                                    tabletSettingsSection = null
                                },
                            ),
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showTabletSettingsPanel,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    enter = slideInHorizontally(
                        animationSpec = tween(OneUiDuration.Dialog, easing = OneUiEasing.Default),
                        initialOffsetX = { -it / 4 },
                    ) + fadeIn(tween(OneUiDuration.PopupAlpha, easing = LinearEasing)),
                    exit = slideOutHorizontally(
                        animationSpec = tween(OneUiDuration.PopupExit, easing = OneUiEasing.Exit),
                        targetOffsetX = { -it / 4 },
                    ) + fadeOut(tween(OneUiDuration.PopupExit, easing = OneUiEasing.Exit)),
                ) {
                    Box(
                        modifier = Modifier
                            .width(376.dp)
                            .fillMaxHeight()
                            .shadow(
                                elevation = if (c.isDark) 0.dp else OneUiDimens.ElevationLg,
                                shape = OneUiShapes.Card,
                                clip = false,
                                ambientColor = Color.Black.copy(alpha = 0.08f),
                                spotColor = Color.Black.copy(alpha = 0.14f),
                            )
                            .clip(OneUiShapes.Card)
                            .background(c.background)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            ),
                    ) {
                        // Isolate Settings panel from MainAppLayout's hazeSource so previews never form a RenderNode cycle
                        CompositionLocalProvider(LocalGalleryHazeState provides null) {
                            SettingsScreen(
                                contentPadding = PaddingValues(0.dp),
                                galleryViewModel = viewModel,
                                onBackClick = {
                                    if (tabletSettingsSection != null) {
                                        tabletSettingsSection = null
                                    } else {
                                        showTabletSettingsPanel = false
                                    }
                                },
                                onNavigateToVault = {
                                    showTabletSettingsPanel = false
                                    tabletSettingsSection = null
                                    onNavigateToVault()
                                },
                                activeSection = tabletSettingsSection,
                                onActiveSectionChange = { nextSection ->
                                    tabletSettingsSection = nextSection
                                },
                                isFloatingPanel = true,
                            )
                        }
                    }
                }
            }
        }
    }

    // ── Shared Dialogs & Sheets ────────────────────────────────────────────
    if (showCreateAlbumDialog) {
        PhotonDialog(
            onDismissRequest = {
                showCreateAlbumDialog = false
                newAlbumName = ""
            },
            title = stringResource(R.string.new_album),
            icon = ImageVector.vectorResource(R.drawable.ic_ms_create_new_folder),
            confirmText = stringResource(R.string.action_create),
            isConfirmEnabled = newAlbumName.isNotBlank(),
            onConfirm = {
                if (newAlbumName.isNotBlank()) {
                    val albumToCreate = newAlbumName.trim()
                    viewModel.createAlbum(
                        albumName = albumToCreate,
                        onSuccess = {
                            showCreateAlbumDialog = false
                            newAlbumName = ""
                            Toast.makeText(context, resources.getString(R.string.toast_album_created, albumToCreate), Toast.LENGTH_SHORT).show()
                            triggerSync()
                        },
                        onError = { errorMsg ->
                            Toast.makeText(context, resources.getString(R.string.toast_error_msg, errorMsg), Toast.LENGTH_LONG).show()
                        },
                    )
                }
            },
            dismissText = stringResource(R.string.action_cancel),
            content = {
                OutlinedTextField(
                    value = newAlbumName,
                    onValueChange = { newAlbumName = it },
                    label = { Text(stringResource(R.string.album_name_label)) },
                    placeholder = { Text(stringResource(R.string.album_name_hint)) },
                    singleLine = true,
                    shape = OneUiShapes.TileSmall,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OneUi.colors.surfaceContainer,
                        unfocusedContainerColor = OneUi.colors.surfaceContainer,
                        focusedBorderColor = OneUi.colors.accent,
                        unfocusedBorderColor = OneUi.colors.divider,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
        )
    }

    if (showDisplaySortSheet) {
        DisplayAndSortBottomSheet(
            isAlbumsScreen = (currentRoute == "albums" || currentRoute == "all_albums" || currentRoute == "pinned_albums"),
            viewMode = viewMode,
            onViewModeChange = { viewModel.setViewMode(it) },
            groupBy = timelineGroupBy,
            onGroupByChange = { viewModel.setTimelineGroupBy(it) },
            albumLayoutMode = albumLayoutMode,
            onAlbumLayoutModeChange = { viewModel.setAlbumLayoutMode(it) },
            sortOrder = sortOrder,
            onSortOrderChange = { viewModel.setSortOrder(it) },
            albumSortOrder = albumSortOrder,
            onAlbumSortOrderChange = { viewModel.setAlbumSortOrder(it) },
            onDismissRequest = { showDisplaySortSheet = false },
        )
    }

    if (showRenameAlbumDialog && albumNameArg != null) {
        RenameAlbumDialog(
            currentName = albumNameArg,
            onDismissRequest = { showRenameAlbumDialog = false },
            onConfirm = { newName ->
                viewModel.renameAlbum(albumNameArg, newName) { success, finalName ->
                    if (success && finalName != null) {
                        val encoded = Uri.encode(finalName)
                        nestedNavController.popBackStack()
                        nestedNavController.navigate("album/$encoded")
                    }
                }
            },
        )
    }

    if (showEmptyTrashConfirmDialog) {
        PhotonDialog(
            onDismissRequest = { showEmptyTrashConfirmDialog = false },
            title = stringResource(R.string.dialog_empty_trash_title),
            subtitle = stringResource(R.string.dialog_empty_trash_msg, trashCount),
            icon = ImageVector.vectorResource(R.drawable.ic_ms_delete),
            confirmText = stringResource(R.string.action_empty_trash),
            isDanger = true,
            onConfirm = {
                showEmptyTrashConfirmDialog = false
                coroutineScope.launch(Dispatchers.IO) {
                    val rawTrashUris = viewModel.getAllTrashUris()
                    if (rawTrashUris.isEmpty()) return@launch
                    val parsedUris = rawTrashUris.map { Uri.parse(it) }
                    try {
                        val partition = MediaUriUtils.partitionUrisForAction(context, parsedUris)
                        val dbCleanup = LinkedHashSet<String>()
                        for (ghost in partition.ghostUris) {
                            dbCleanup.add(ghost.toString())
                            dbCleanup.add(MediaUriUtils.normalizeUriString(ghost.toString()))
                        }
                        if (partition.directFileEntries.isNotEmpty()) {
                            dbCleanup.addAll(MediaUriUtils.deleteDirectEntries(context, partition.directFileEntries))
                            for (entry in partition.directFileEntries) {
                                dbCleanup.add(entry.originalUri.toString())
                                dbCleanup.add(MediaUriUtils.normalizeUriString(entry.originalUri.toString()))
                            }
                        }
                        if (dbCleanup.isNotEmpty()) {
                            viewModel.deleteSelectedMediaFromDb(dbCleanup.toList())
                        }
                        val validUris = partition.mediaStoreRequestUris
                        if (validUris.isEmpty()) {
                            val cleanedCount = partition.ghostUris.size + partition.directFileEntries.size
                            withContext(Dispatchers.Main) {
                                viewModel.clearSelection()
                                Toast.makeText(
                                    context,
                                    resources.getString(R.string.toast_cleaned_expired, cleanedCount),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                            return@launch
                        }
                        pendingTrashUris = partition.requestDbUriStrings.ifEmpty { validUris.map { it.toString() } }
                        val deleteIntent = MediaStore.createDeleteRequest(context.contentResolver, validUris)
                        val request = IntentSenderRequest.Builder(deleteIntent.intentSender).build()
                        withContext(Dispatchers.Main) {
                            permanentDeleteLauncher.launch(request)
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            if (e is IllegalArgumentException && e.message?.contains("Invalid Uri") == true) {
                                viewModel.deleteSelectedMediaFromDb(rawTrashUris)
                                viewModel.clearSelection()
                                Toast.makeText(context, resources.getString(R.string.toast_cleaned_invalid), Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, resources.getString(R.string.toast_unable_delete, e.message ?: ""), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            },
            dismissText = stringResource(R.string.action_cancel),
        )
    }

    if (showFilterAlbumSheet) {
        AlbumFilterBottomSheet(
            selectedFilter = albumMediaFilter,
            onFilterSelected = { filter -> viewModel.setAlbumMediaFilter(filter) },
            onDismissRequest = { showFilterAlbumSheet = false },
        )
    }
}

// ============================================================================
// Samsung Gallery One UI 9 Tablet Floating Left Drawer Card (tab_pictures.png)
// ============================================================================

private data class DrawerNavItem(
    val id: String,
    val label: String,
    @DrawableRes val iconRes: Int,
    @DrawableRes val selectedIconRes: Int = iconRes,
    val motion: OneUiNavIconMotion = OneUiNavIconMotion.DirectionalNudge,
    val onClick: () -> Unit,
)

@Composable
private fun OneUiGalleryTabletDrawer(
    currentRoute: String?,
    albumNameArg: String?,
    albums: List<AlbumBucket>,
    expanded: Boolean,
    isExpandedWidth: Boolean,
    onToggleExpanded: () -> Unit,
    onNavigatePictures: () -> Unit,
    onNavigateAlbums: () -> Unit,
    onNavigateCollections: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onNavigateVideos: () -> Unit,
    onNavigateFavorites: () -> Unit,
    onNavigateRecent: () -> Unit,
    onNavigateShotTypes: () -> Unit,
    onNavigateVault: () -> Unit,
    onNavigateTrash: () -> Unit,
    onNavigateCleaner: () -> Unit,
    onNavigateSettings: () -> Unit,
) {
    val c = OneUi.colors
    val drawerWidth by animateDpAsState(
        targetValue = if (expanded) 296.dp else 64.dp,
        animationSpec = tween(OneUiDuration.RecoilRelease, easing = OneUiEasing.Default),
        label = "tabletDrawerWidth",
    )
    var albumsSubListExpanded by rememberSaveable { mutableStateOf(false) }

    val activeId = when {
        currentRoute == "photos" || currentRoute == null -> "pictures"
        currentRoute == "albums" || currentRoute == "all_albums" || currentRoute == "pinned_albums" -> "albums"
        currentRoute == "collections" ||
            currentRoute == "people_list" ||
            currentRoute == "people" ||
            currentRoute == "person_detail/{personId}" ||
            currentRoute == "places_list" ||
            currentRoute == "photo_map" -> "collections"
        currentRoute == "videos" -> "videos"
        currentRoute == "search" -> "pictures"
        currentRoute == "album/{bucketName}" && albumNameArg == BucketNames.FAVORITES -> "favorites"
        currentRoute == "album/{bucketName}" && albumNameArg == BucketNames.ALL -> "recent"
        currentRoute == "album/{bucketName}" && albumNameArg == BucketNames.TRASH -> "trash"
        currentRoute == "album/{bucketName}" && albumNameArg != null -> "album:$albumNameArg"
        currentRoute == "duplicate_cleaner" -> "cleaner"
        else -> ""
    }

    val primaryItems = listOf(
        DrawerNavItem("pictures", "Pictures", OneUiIcons.Pictures, OneUiIcons.Pictures, OneUiNavIconMotion.Pop, onNavigatePictures),
        DrawerNavItem("albums", stringResource(R.string.nav_albums), OneUiIcons.Albums, OneUiIcons.AlbumsFilled, OneUiNavIconMotion.DirectionalNudge, onNavigateAlbums),
        DrawerNavItem("collections", stringResource(R.string.nav_collections), OneUiIcons.Collections, OneUiIcons.CollectionsFilled, OneUiNavIconMotion.DirectionalNudge, onNavigateCollections),
    )

    // Matches Samsung Gallery tablet drawer order & naming (`tab_pictures.png`)
    val secondaryItems = listOf(
        DrawerNavItem("videos", stringResource(R.string.album_videos), OneUiIcons.Video, OneUiIcons.Video, OneUiNavIconMotion.DirectionalNudge, onNavigateVideos),
        DrawerNavItem("favorites", "Favourites", OneUiIcons.Favorite, OneUiIcons.FavoriteFilled, OneUiNavIconMotion.Pop, onNavigateFavorites),
        DrawerNavItem("recent", "Recent", OneUiIcons.Refresh, OneUiIcons.Refresh, OneUiNavIconMotion.DirectionalNudge, onNavigateRecent),
        DrawerNavItem("shot_types", "Shot types", OneUiIcons.Camera, OneUiIcons.Camera, OneUiNavIconMotion.DirectionalNudge, onNavigateShotTypes),
        DrawerNavItem("vault", "Private album", OneUiIcons.Lock, OneUiIcons.Lock, OneUiNavIconMotion.DirectionalNudge, onNavigateVault),
        DrawerNavItem("trash", "Recycle bin", OneUiIcons.Delete, OneUiIcons.Delete, OneUiNavIconMotion.DirectionalNudge, onNavigateTrash),
        DrawerNavItem("cleaner", "Clean Up", OneUiIcons.Clean, OneUiIcons.Clean, OneUiNavIconMotion.Tilt, onNavigateCleaner),
    )

    val outerStart = if (isExpandedWidth) 12.dp else 8.dp
    // Expanded: floating 26dp Samsung card with soft shadow (`tab_pictures.png`).
    // Collapsed: flush borderless icon rail on page background (`sg_02_collapsed_rail.png`).
    val containerModifier = if (expanded) {
        Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = outerStart, top = 6.dp, bottom = 10.dp, end = 6.dp)
            .width(drawerWidth)
            .shadow(
                elevation = if (c.isDark) 0.dp else OneUiDimens.ElevationMd,
                shape = OneUiShapes.Card,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.05f),
                spotColor = Color.Black.copy(alpha = 0.08f),
            )
            .clip(OneUiShapes.Card)
            .background(c.surface)
            .padding(vertical = 10.dp)
    } else {
        Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .width(drawerWidth)
            .padding(top = 6.dp, bottom = 10.dp)
    }

    Column(modifier = containerModifier) {
        // Top utility row: ☰ collapse/expand + ⚙ Settings (only shown when expanded, matching sg_02_collapsed_rail.png)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (expanded) 14.dp else 0.dp, vertical = 4.dp),
            horizontalArrangement = if (expanded) Arrangement.SpaceBetween else Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(OneUiDimens.ActionSlot)
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onToggleExpanded),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Menu),
                    contentDescription = if (expanded) "Collapse navigation" else "Expand navigation",
                    tint = c.onSurface,
                    modifier = Modifier.size(OneUiDimens.IconSize),
                )
            }
            if (expanded) {
                Box(
                    modifier = Modifier
                        .size(OneUiDimens.ActionSlot)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onNavigateSettings),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Settings),
                        contentDescription = stringResource(R.string.settings_title),
                        tint = c.onSurface,
                        modifier = Modifier.size(OneUiDimens.IconSize),
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Scrollable destinations so short landscape windows never clip
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            primaryItems.forEach { item ->
                val isAlbumsRow = item.id == "albums"
                DrawerRowItem(
                    item = item,
                    selected = activeId == item.id,
                    expanded = expanded,
                    trailing = if (expanded && isAlbumsRow && albums.isNotEmpty()) {
                        {
                            val arrowRotation = if (albumsSubListExpanded) 180f else 0f
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .recoilClickable(RecoilKind.Button, CircleShape) {
                                        albumsSubListExpanded = !albumsSubListExpanded
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = OneUiIcons.painter(OneUiIcons.GoToTop),
                                    contentDescription = null,
                                    tint = c.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .rotate(180f - arrowRotation),
                                )
                            }
                        }
                    } else {
                        null
                    },
                )

                // Expandable inline album sub-list with folder icon + right-aligned count (`tab_albums.png`)
                if (expanded && isAlbumsRow) {
                    val topAlbums = remember(albums) {
                        albums.filter {
                            it.bucketName != BucketNames.TRASH &&
                                it.bucketName != BucketNames.FAVORITES &&
                                it.bucketName != BucketNames.ALL &&
                                it.itemCount > 0
                        }.take(7)
                    }
                    AnimatedVisibility(
                        visible = albumsSubListExpanded && topAlbums.isNotEmpty(),
                        enter = expandVertically(tween(OneUiDuration.Dialog, easing = OneUiEasing.Default)) +
                            fadeIn(tween(OneUiDuration.Short)),
                        exit = shrinkVertically(tween(OneUiDuration.Default, easing = OneUiEasing.Exit)) +
                            fadeOut(tween(OneUiDuration.Short)),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            topAlbums.forEach { bucket ->
                                val bucketSelected = activeId == "album:${bucket.bucketName}"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 1.dp)
                                        .height(42.dp)
                                        .clip(OneUiShapes.TileSmall)
                                        .then(
                                            if (bucketSelected) Modifier.background(c.selectedCapsule, OneUiShapes.TileSmall)
                                            else Modifier
                                        )
                                        .recoilClickable(RecoilKind.List, OneUiShapes.TileSmall) {
                                            onOpenAlbum(bucket.bucketName)
                                        }
                                        .padding(start = 26.dp, end = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        painter = OneUiIcons.painter(if (bucketSelected) OneUiIcons.AlbumsFilled else OneUiIcons.Albums),
                                        contentDescription = null,
                                        tint = c.onSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = bucket.bucketName,
                                        style = OneUi.type.body.copy(
                                            fontSize = 14.sp,
                                            fontWeight = if (bucketSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        ),
                                        color = c.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = bucket.itemCount.toString(),
                                        style = OneUi.type.caption.copy(fontSize = 12.sp, fontFeatureSettings = "tnum"),
                                        color = c.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (expanded) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    thickness = 0.5.dp,
                    color = c.divider,
                )
            } else {
                Spacer(Modifier.height(6.dp))
            }

            secondaryItems.forEach { item ->
                DrawerRowItem(
                    item = item,
                    selected = activeId == item.id,
                    expanded = expanded,
                )
            }
        }
    }
}

@Composable
private fun DrawerRowItem(
    item: DrawerNavItem,
    selected: Boolean,
    expanded: Boolean,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = OneUi.colors
    val pulse = remember { Animatable(0f) }
    val iconAnim = remember { Animatable(1f) }

    LaunchedEffect(selected) {
        if (selected) {
            pulse.snapTo(1f)
            iconAnim.snapTo(0f)
            pulse.animateTo(0f, tween(OneUiDuration.RecoilRelease, easing = OneUiEasing.Default))
        }
    }
    LaunchedEffect(selected) {
        if (selected) {
            val easing = if (item.motion == OneUiNavIconMotion.Pop) OneUiEasing.Overshoot else OneUiEasing.Default
            iconAnim.animateTo(1f, tween(OneUiDuration.NavIconAnim, easing = easing))
        } else {
            iconAnim.snapTo(1f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .height(48.dp)
            .clip(OneUiShapes.TileSmall)
            .recoilClickable(RecoilKind.Button, OneUiShapes.TileSmall, role = Role.Tab, onClick = item.onClick),
        contentAlignment = if (expanded) Alignment.CenterStart else Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val s = 1f - 0.03f * pulse.value
                        scaleX = s
                        scaleY = s
                    }
                    .background(
                        c.selectedCapsule.copy(alpha = c.selectedCapsule.alpha * (1f + 1.3f * pulse.value)),
                        OneUiShapes.TileSmall,
                    ),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (expanded) 14.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
        ) {
            Icon(
                painter = OneUiIcons.painter(if (selected) item.selectedIconRes else item.iconRes),
                contentDescription = if (expanded) null else item.label,
                tint = c.onSurface,
                modifier = Modifier
                    .size(OneUiDimens.IconSize)
                    .graphicsLayer {
                        val t = iconAnim.value
                        if (t == 1f) return@graphicsLayer
                        when (item.motion) {
                            OneUiNavIconMotion.Rotate -> rotationZ = -60f * (1f - t)
                            OneUiNavIconMotion.Pop -> {
                                val s = 0.88f + 0.12f * t
                                scaleX = s
                                scaleY = s
                                translationY = -2.dp.toPx() * sin(t.coerceIn(0f, 1f) * PI.toFloat())
                            }
                            OneUiNavIconMotion.Tilt -> {
                                val arch = sin(t.coerceIn(0f, 1f) * PI.toFloat())
                                rotationZ = -12f * arch
                                val s = 1f + 0.05f * arch
                                scaleX = s
                                scaleY = s
                            }
                            OneUiNavIconMotion.Ring -> {
                                transformOrigin = TransformOrigin(0.5f, 0.15f)
                                rotationZ = sin(t.coerceIn(0f, 1f) * 3f * PI.toFloat()) * (1f - t.coerceIn(0f, 1f)) * -16f
                            }
                            OneUiNavIconMotion.DirectionalNudge -> {
                                val s = 0.90f + 0.10f * t
                                scaleX = s
                                scaleY = s
                            }
                        }
                    },
            )
            if (expanded) {
                Spacer(Modifier.width(14.dp))
                Text(
                    text = item.label,
                    style = OneUi.type.listPrimary.copy(
                        fontSize = 15.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (trailing != null) {
                    trailing()
                }
            }
        }
    }
}

// ============================================================================
// Floating One UI 9 Top Chrome (Unscrolled Plain Icons -> Scrolled Glass Pill)
// ============================================================================

@Composable
private fun OneUiGalleryTopChrome(
    currentRoute: String?,
    albumNameArg: String?,
    isSelectionMode: Boolean,
    selectedCount: Int,
    isDragSelecting: Boolean,
    isScrolled: Boolean,
    isShortHeight: Boolean,
    isLargeScreen: Boolean,
    trashCount: Int,
    videoCount: Int,
    favoriteCount: Int,
    currentMediaCount: Int,
    albumMediaFilter: AlbumMediaFilter,
    hazeState: HazeState,
    showRootCreatePopup: Boolean,
    onShowRootCreatePopup: (Boolean) -> Unit,
    showRootOverflowPopup: Boolean,
    onShowRootOverflowPopup: (Boolean) -> Unit,
    showAlbumOptionsMenu: Boolean,
    onShowAlbumOptionsMenu: (Boolean) -> Unit,
    onClearSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onNavigateUp: () -> Unit,
    onSearchClick: () -> Unit,
    onCreateAlbumClick: () -> Unit,
    onCollageClick: () -> Unit,
    onStitchClick: () -> Unit,
    onDisplaySortClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onEmptyTrashClick: () -> Unit,
    onRenameAlbumClick: () -> Unit,
    onFilterAlbumClick: () -> Unit,
    onClearAlbumFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    val toolbarHeight = if (isShortHeight) 56.dp else OneUiDimens.ToolbarHeight

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding(),
    ) {
        when {
            isSelectionMode -> {
                var lastCountChangeTime by remember { mutableLongStateOf(0L) }
                var isRapidUpdate by remember { mutableStateOf(false) }
                LaunchedEffect(selectedCount) {
                    val now = android.os.SystemClock.uptimeMillis()
                    isRapidUpdate = (now - lastCountChangeTime) < 180L
                    lastCountChangeTime = now
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = OneUiDimens.TopPillTopOffset, start = 12.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Left glass pill: close + live count
                    Row(
                        modifier = Modifier
                            .height(OneUiDimens.TopPillHeight)
                            .oneUiGlass(hazeState, CircleShape)
                            .padding(start = 4.dp, end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(OneUiDimens.ActionSlot)
                                .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClearSelection),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = OneUiIcons.painter(OneUiIcons.Close),
                                contentDescription = stringResource(R.string.cd_clear_selection),
                                tint = c.onSurface,
                                modifier = Modifier.size(OneUiDimens.IconSize),
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        AnimatedContent(
                            targetState = selectedCount,
                            transitionSpec = {
                                if (isDragSelecting || isRapidUpdate) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    val dir = if (targetState > initialState) 1 else -1
                                    (slideInVertically(tween(OneUiDuration.Short, easing = OneUiEasing.Default)) { (it * 0.35f).toInt() * -dir } +
                                        fadeIn(tween(OneUiDuration.RecoilPress))) togetherWith
                                        (slideOutVertically(tween(OneUiDuration.RecoilPress, easing = OneUiEasing.Exit)) { (it * 0.35f).toInt() * dir } +
                                            fadeOut(tween(OneUiDuration.RecoilPress)))
                                }
                            },
                            label = "selectionCountNumber",
                        ) { count ->
                            Text(
                                text = count.toString(),
                                style = OneUi.type.toolbarTitle.copy(fontSize = 18.sp),
                                color = c.onSurface,
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.selection_selected_label),
                            style = OneUi.type.body.copy(fontWeight = FontWeight.Medium),
                            color = c.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }

                    // Right glass capsule: Select All
                    Box(
                        modifier = Modifier
                            .height(OneUiDimens.TopPillHeight)
                            .oneUiGlass(hazeState, CircleShape)
                            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onToggleSelectAll)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.action_select_all),
                            style = OneUi.type.button.copy(fontSize = 14.sp),
                            color = c.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }

            currentRoute == "album/{bucketName}" -> {
                val friendlyTitle = when (albumNameArg) {
                    BucketNames.FAVORITES -> "Favourites"
                    BucketNames.TRASH -> "Recycle bin"
                    BucketNames.ALL -> "Recent"
                    else -> resolveFriendlyAlbumTitle(albumNameArg)
                }
                val isTrashAlbum = albumNameArg == BucketNames.TRASH
                val isTabletDrawerSmartBucket = isLargeScreen &&
                    (albumNameArg == BucketNames.FAVORITES || albumNameArg == BucketNames.TRASH || albumNameArg == BucketNames.ALL)
                val drawerBucketCount = when (albumNameArg) {
                    BucketNames.TRASH -> trashCount
                    BucketNames.FAVORITES -> favoriteCount
                    else -> currentMediaCount
                }
                val canRenameAlbum = remember(albumNameArg) { BucketNames.isRenameableAlbum(albumNameArg) }
                val canFilterAlbum = remember(albumNameArg) { BucketNames.supportsAlbumMediaFilter(albumNameArg) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = OneUiDimens.TopPillTopOffset, start = 12.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Left island:
                    // - Tablet drawer-root smart buckets (Favourites / Recent / Recycle bin): two-line title + count, NO `<` circle (`sg_05_favourites.png`, `sg_06_recycle_bin.png`)
                    // - Regular albums (and phone): 48dp glass `<` back circle (+ title when unscrolled on non-hero)
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isTabletDrawerSmartBucket) {
                            AnimatedVisibility(
                                visible = !isScrolled,
                                enter = fadeIn(tween(OneUiDuration.Short)),
                                exit = fadeOut(tween(OneUiDuration.Short)),
                            ) {
                                Column(modifier = Modifier.padding(start = 6.dp)) {
                                    Text(
                                        text = friendlyTitle,
                                        style = OneUi.type.toolbarTitle,
                                        color = c.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (drawerBucketCount == 1) "1 item" else "$drawerBucketCount items",
                                        style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                                        color = c.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(OneUiDimens.TopPillHeight)
                                    .oneUiGlass(hazeState, CircleShape)
                                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onNavigateUp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = OneUiIcons.painter(OneUiIcons.Back),
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = c.onSurface,
                                    modifier = Modifier.size(OneUiDimens.IconSize),
                                )
                            }
                        }
                    }

                    // Right island: Empty trash or Search + Overflow pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (isTrashAlbum) {
                            if (trashCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .height(OneUiDimens.TopPillHeight)
                                        .oneUiGlass(hazeState, CircleShape)
                                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onEmptyTrashClick)
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_empty_trash),
                                        style = OneUi.type.button.copy(fontSize = 14.sp),
                                        color = c.negative,
                                        maxLines = 1,
                                    )
                                }
                            }
                        } else {
                            if (canFilterAlbum && albumMediaFilter != AlbumMediaFilter.ALL) {
                                Row(
                                    modifier = Modifier
                                        .height(34.dp)
                                        .oneUiGlass(hazeState, CircleShape)
                                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onFilterAlbumClick)
                                        .padding(start = 12.dp, end = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = stringResource(albumMediaFilter.labelRes),
                                        style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                                        color = c.accent,
                                    )
                                    Icon(
                                        painter = OneUiIcons.painter(OneUiIcons.Close),
                                        contentDescription = stringResource(R.string.cd_clear_filter),
                                        tint = c.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClearAlbumFilter),
                                    )
                                }
                            }

                            val searchIcon = OneUiIcons.painter(OneUiIcons.Search)
                            val moreIcon = OneUiIcons.painter(OneUiIcons.MoreVert)
                            val albumActions = buildList {
                                add(
                                    com.inferno.gallery.ui.oneui.OneUiAction(
                                        icon = searchIcon,
                                        label = stringResource(R.string.nav_search),
                                        onClick = onSearchClick,
                                    )
                                )
                                add(
                                    com.inferno.gallery.ui.oneui.OneUiAction(
                                        icon = moreIcon,
                                        label = stringResource(R.string.cd_album_options),
                                        onClick = { onShowAlbumOptionsMenu(true) },
                                    )
                                )
                            }

                            Box {
                                OneUiTopActionPill(
                                    actions = albumActions,
                                    hazeState = hazeState,
                                )

                                val editIcon = OneUiIcons.painter(OneUiIcons.Edit)
                                val filterIcon = OneUiIcons.painter(OneUiIcons.Filter)
                                val sortIcon = OneUiIcons.painter(OneUiIcons.Sort)
                                val albumPopupItems = buildList {
                                    if (canRenameAlbum) {
                                        add(
                                            OneUiMenuItem(
                                                label = stringResource(R.string.action_rename_album),
                                                icon = editIcon,
                                                onClick = onRenameAlbumClick,
                                            )
                                        )
                                    }
                                    if (canFilterAlbum) {
                                        add(
                                            OneUiMenuItem(
                                                label = stringResource(R.string.action_filter_album),
                                                icon = filterIcon,
                                                onClick = onFilterAlbumClick,
                                            )
                                        )
                                    }
                                    add(
                                        OneUiMenuItem(
                                            label = stringResource(R.string.menu_view_mode),
                                            icon = sortIcon,
                                            onClick = onDisplaySortClick,
                                        )
                                    )
                                }
                                OneUiPopupMenu(
                                    expanded = showAlbumOptionsMenu,
                                    onDismissRequest = { onShowAlbumOptionsMenu(false) },
                                    items = albumPopupItems,
                                    hazeState = hazeState,
                                    alignment = Alignment.TopEnd,
                                    offset = IntOffset(0, 140),
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                // Root tabs: Pictures / Videos / Albums / Collections
                val searchIcon = OneUiIcons.painter(OneUiIcons.Search)
                val addIcon = OneUiIcons.painter(OneUiIcons.Add)
                val moreIcon = OneUiIcons.painter(OneUiIcons.MoreVert)

                val rootActions = when (currentRoute) {
                    "collections" -> listOf(
                        com.inferno.gallery.ui.oneui.OneUiAction(
                            icon = searchIcon,
                            label = stringResource(R.string.nav_search),
                            onClick = onSearchClick,
                        )
                    )
                    "albums" -> listOf(
                        com.inferno.gallery.ui.oneui.OneUiAction(
                            icon = addIcon,
                            label = stringResource(R.string.new_album),
                            onClick = onCreateAlbumClick,
                        ),
                        com.inferno.gallery.ui.oneui.OneUiAction(
                            icon = searchIcon,
                            label = stringResource(R.string.nav_search),
                            onClick = onSearchClick,
                        ),
                        com.inferno.gallery.ui.oneui.OneUiAction(
                            icon = moreIcon,
                            label = stringResource(R.string.cd_more_options),
                            onClick = { onShowRootOverflowPopup(true) },
                        ),
                    )
                    else -> listOf(
                        com.inferno.gallery.ui.oneui.OneUiAction(
                            icon = searchIcon,
                            label = stringResource(R.string.nav_search),
                            onClick = onSearchClick,
                        ),
                        com.inferno.gallery.ui.oneui.OneUiAction(
                            icon = moreIcon,
                            label = stringResource(R.string.cd_more_options),
                            onClick = { onShowRootOverflowPopup(true) },
                        ),
                    )
                }

                // Unscrolled: plain 24dp right-aligned icons (64dp toolbar)
                // Scrolled: seamlessly docked into OneUiTopActionPill (48dp glass pill at statusBar + 10dp)
                Box(modifier = Modifier.fillMaxWidth()) {
                    AnimatedVisibility(
                        visible = !isScrolled,
                        enter = fadeIn(tween(OneUiDuration.Default, easing = OneUiEasing.Default)),
                        exit = fadeOut(tween(OneUiDuration.Short, easing = LinearEasing)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(toolbarHeight)
                                .padding(start = 16.dp, end = OneUiDimens.TopPillEndMargin),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            // Matches Samsung Gallery: Videos has two-line title + count (`sg_04_videos.png`);
                            // Pictures, Albums, and Collections have NO top-left toolbar title (`tab_pictures.png`, `tab_albums.png`, `tab_collections.png`).
                            if (currentRoute == "videos") {
                                Column {
                                    Text(
                                        text = stringResource(R.string.album_videos),
                                        style = OneUi.type.toolbarTitle,
                                        color = c.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (videoCount == 1) "1 video" else "$videoCount videos",
                                        style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                                        color = c.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            } else {
                                Spacer(Modifier.width(1.dp))
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                rootActions.forEach { action ->
                                    Box(
                                        modifier = Modifier
                                            .size(OneUiDimens.ActionSlot)
                                            .recoilClickable(RecoilKind.Button, CircleShape, onClick = action.onClick),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = action.icon,
                                            contentDescription = action.label,
                                            tint = c.onSurface,
                                            modifier = Modifier.size(OneUiDimens.IconSize),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isScrolled,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = OneUiDimens.TopPillTopOffset, end = OneUiDimens.TopPillEndMargin),
                        enter = fadeIn(tween(OneUiDuration.Default, easing = OneUiEasing.Default)),
                        exit = fadeOut(tween(OneUiDuration.Short, easing = LinearEasing)),
                    ) {
                        OneUiTopActionPill(
                            actions = rootActions,
                            hazeState = hazeState,
                        )
                    }

                    // Anchored One UI glass popups for Create/+ and Overflow ⋮
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = OneUiDimens.TopPillTopOffset + OneUiDimens.TopPillHeight, end = OneUiDimens.TopPillEndMargin),
                    ) {
                        val splitIcon = OneUiIcons.painter(OneUiIcons.SplitView)
                        val captureIcon = OneUiIcons.painter(OneUiIcons.ScreenCapture)
                        val albumsIcon = OneUiIcons.painter(OneUiIcons.Albums)
                        val sortIcon = OneUiIcons.painter(OneUiIcons.Sort)
                        val refreshIcon = OneUiIcons.painter(OneUiIcons.Refresh)
                        val settingsIcon = OneUiIcons.painter(OneUiIcons.Settings)

                        OneUiPopupMenu(
                            expanded = showRootCreatePopup,
                            onDismissRequest = { onShowRootCreatePopup(false) },
                            items = listOf(
                                OneUiMenuItem(
                                    label = stringResource(R.string.action_collage),
                                    icon = splitIcon,
                                    onClick = onCollageClick,
                                ),
                                OneUiMenuItem(
                                    label = stringResource(R.string.action_stitch),
                                    icon = captureIcon,
                                    onClick = onStitchClick,
                                ),
                                OneUiMenuItem(
                                    label = stringResource(R.string.new_album),
                                    icon = albumsIcon,
                                    onClick = onCreateAlbumClick,
                                ),
                            ),
                            hazeState = hazeState,
                            alignment = Alignment.TopEnd,
                        )

                        val overflowItems = buildList {
                            add(
                                OneUiMenuItem(
                                    label = stringResource(R.string.menu_view_mode) + " & " + stringResource(R.string.menu_sort_order),
                                    icon = sortIcon,
                                    onClick = onDisplaySortClick,
                                )
                            )
                            if (currentRoute != "albums") {
                                add(
                                    OneUiMenuItem(
                                        label = "Refresh library",
                                        icon = refreshIcon,
                                        onClick = onRefreshClick,
                                    )
                                )
                            }
                            add(
                                OneUiMenuItem(
                                    label = stringResource(R.string.settings_title),
                                    icon = settingsIcon,
                                    onClick = onSettingsClick,
                                )
                            )
                        }

                        OneUiPopupMenu(
                            expanded = showRootOverflowPopup,
                            onDismissRequest = { onShowRootOverflowPopup(false) },
                            items = overflowItems,
                            hazeState = hazeState,
                            alignment = Alignment.TopEnd,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun resolveFriendlyAlbumTitle(albumNameArg: String?): String = when {
    albumNameArg == BucketNames.SEARCH_TEXT -> stringResource(R.string.album_title_search_results)
    albumNameArg == BucketNames.SEARCH_SMART -> stringResource(R.string.album_title_semantic_matches)
    albumNameArg == BucketNames.MEDIA_TYPE_RAW -> stringResource(R.string.mode_raw)
    albumNameArg == BucketNames.MEDIA_TYPE_PANORAMAS -> stringResource(R.string.mode_panoramas)
    albumNameArg == BucketNames.MEDIA_TYPE_SLOW_MO -> stringResource(R.string.mode_slow_mo)
    albumNameArg == BucketNames.MEDIA_TYPE_ANIMATIONS -> stringResource(R.string.mode_animations)
    albumNameArg == BucketNames.MEDIA_TYPE_NIGHT -> stringResource(R.string.mode_night)
    albumNameArg == BucketNames.MEDIA_TYPE_PHOTO_SPHERE -> stringResource(R.string.mode_photo_sphere)
    albumNameArg == BucketNames.MEDIA_TYPE_PORTRAIT -> stringResource(R.string.mode_portrait)
    albumNameArg == BucketNames.MEDIA_TYPE_MACRO -> stringResource(R.string.mode_macro)
    albumNameArg == BucketNames.MEDIA_TYPE_TIMELAPSE -> stringResource(R.string.mode_timelapse)
    albumNameArg == BucketNames.MEDIA_TYPE_MOTION_PHOTOS -> stringResource(R.string.mode_motion_photos)
    albumNameArg == BucketNames.MEDIA_TYPE_BURSTS -> stringResource(R.string.mode_bursts)
    albumNameArg == BucketNames.MEDIA_TYPE_ULTRA_HDR -> stringResource(R.string.mode_ultra_hdr)
    albumNameArg == BucketNames.MEDIA_TYPE_SELFIES -> stringResource(R.string.mode_selfies)
    albumNameArg == BucketNames.MEDIA_TYPE_STICKERS -> stringResource(R.string.mode_stickers)
    albumNameArg == BucketNames.DOC_BOOKS_MAGAZINES -> stringResource(R.string.doc_books_magazines)
    albumNameArg == BucketNames.DOC_EVENTS -> stringResource(R.string.doc_events)
    albumNameArg == BucketNames.DOC_IDS -> stringResource(R.string.doc_ids)
    albumNameArg == BucketNames.DOC_NOTES -> stringResource(R.string.doc_notes)
    albumNameArg == BucketNames.DOC_PAYMENTS -> stringResource(R.string.doc_payments)
    albumNameArg == BucketNames.DOC_RECEIPTS -> stringResource(R.string.doc_receipts)
    albumNameArg == BucketNames.DOC_SOCIAL -> stringResource(R.string.doc_social)
    albumNameArg?.startsWith("place:") == true -> albumNameArg.removePrefix("place:")
    albumNameArg?.startsWith("dir:") == true -> albumNameArg.removePrefix("dir:").trimEnd('/').substringAfterLast('/').ifEmpty { albumNameArg.removePrefix("dir:") }
    else -> albumNameArg ?: stringResource(R.string.nav_album_fallback)
}

// ============================================================================
// Multi-Select Mode Floating One UI Glass Action Capsule + Move/Copy/Delete
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectionModeBottomOverlay(
    isSelectionMode: Boolean,
    selectedUris: Set<String>,
    favoriteIds: Set<String>,
    nativeTimelineItems: List<NativeTimelineItem>,
    currentRoute: String?,
    albumNameArg: String?,
    isHomeScreen: Boolean,
    photoStacksEnabled: Boolean,
    selectedFilterIndex: Int,
    photoStackIndex: com.inferno.gallery.data.PhotoStackIndex,
    hazeState: HazeState,
    viewModel: GalleryViewModel,
    onCreateCollage: (List<String>) -> Unit,
    onCreateStitch: (List<String>) -> Unit,
    onNavigateToCustomizeToolbars: (() -> Unit)?,
    showTrashRestoreConfirmDialog: Boolean,
    onShowTrashRestoreConfirmDialog: (Boolean) -> Unit,
    showTrashDeleteConfirmDialog: Boolean,
    onShowTrashDeleteConfirmDialog: (Boolean) -> Unit,
    onLaunchTrash: (List<String>, IntentSenderRequest) -> Unit,
    onLaunchRestore: (List<String>, IntentSenderRequest) -> Unit,
    onLaunchPermanentDelete: (List<String>, IntentSenderRequest) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    val c = OneUi.colors

    var showMoveSheet by remember { mutableStateOf(false) }
    var showCopySheet by remember { mutableStateOf(false) }
    var pendingVaultHideAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showMultiDeleteConfirmDialog by remember { mutableStateOf(false) }
    var moreMenuExpanded by remember { mutableStateOf(false) }

    val confirmDeleteEnabled by viewModel.settingsRepository.confirmDeleteEnabledFlow.collectAsState(initial = true)

    pendingVaultHideAction?.let { action ->
        VaultPinVerifyDialog(
            vaultAuthManager = viewModel.vaultAuthManager,
            onVerified = {
                pendingVaultHideAction = null
                action()
            },
            onDismiss = { pendingVaultHideAction = null },
        )
    }

    val arePhotoStacksCollapsed = isHomeScreen &&
        photoStacksEnabled &&
        selectedFilterIndex == 0 &&
        !photoStackIndex.isEmpty
    val selectionStackSummary = remember(selectedUris, photoStackIndex, arePhotoStacksCollapsed) {
        viewModel.summarizeSelectionForStacks(selectedUris, arePhotoStacksCollapsed)
    }

    val launchMultiDelete: (Boolean) -> Unit = { isPermanent ->
        val rawSelected = selectedUris.toList()
        if (rawSelected.isNotEmpty()) {
            coroutineScope.launch(Dispatchers.IO) {
                var resolvedTargetStrings = rawSelected
                try {
                    resolvedTargetStrings = viewModel.resolveDeletionUris(rawSelected, arePhotoStacksCollapsed)
                    val parsedUris = resolvedTargetStrings.map { Uri.parse(it) }
                    val partition = MediaUriUtils.partitionUrisForAction(context, parsedUris)
                    if (partition.ghostUris.isNotEmpty()) {
                        val ghostStrings = partition.ghostUris.flatMap {
                            listOf(it.toString(), MediaUriUtils.normalizeUriString(it.toString()))
                        }.distinct()
                        viewModel.deleteSelectedMediaFromDb(ghostStrings)
                    }
                    if (isPermanent && partition.directFileEntries.isNotEmpty()) {
                        val directDeleted = MediaUriUtils.deleteDirectEntries(context, partition.directFileEntries)
                        if (directDeleted.isNotEmpty()) {
                            viewModel.deleteSelectedMediaFromDb(directDeleted)
                        }
                    }

                    val validUris = partition.mediaStoreRequestUris
                    if (validUris.isEmpty()) {
                        withContext(Dispatchers.Main) {
                            viewModel.clearSelection()
                            Toast.makeText(context, resources.getString(R.string.toast_items_missing), Toast.LENGTH_SHORT).show()
                        }
                        return@launch
                    }

                    val dbStrings = partition.requestDbUriStrings.ifEmpty { validUris.map { it.toString() } }
                    val intentSender = if (isPermanent) {
                        MediaStore.createDeleteRequest(context.contentResolver, validUris).intentSender
                    } else {
                        MediaStore.createTrashRequest(context.contentResolver, validUris, true).intentSender
                    }
                    val request = IntentSenderRequest.Builder(intentSender).build()
                    withContext(Dispatchers.Main) {
                        if (isPermanent) {
                            onLaunchPermanentDelete(dbStrings, request)
                        } else {
                            onLaunchTrash(dbStrings, request)
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        if (e is IllegalArgumentException && e.message?.contains("Invalid Uri") == true) {
                            viewModel.deleteSelectedMediaFromDb(resolvedTargetStrings)
                            viewModel.clearSelection()
                            Toast.makeText(context, resources.getString(R.string.toast_removed_invalid_items), Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, resources.getString(R.string.toast_error_msg, e.message ?: ""), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    // Resolve media IDs for Favorite toggle in selection mode
    val selectedMediaIds = remember(selectedUris, nativeTimelineItems) {
        val uriToId = HashMap<String, String>()
        nativeTimelineItems.forEach { item ->
            if (item is NativeTimelineItem.Media) {
                uriToId[item.uriString] = item.id
            }
        }
        selectedUris.mapNotNull { uriStr ->
            uriToId[uriStr] ?: runCatching { Uri.parse(uriStr).lastPathSegment }.getOrNull()
        }
    }
    val allSelectedFavorited = selectedMediaIds.isNotEmpty() && selectedMediaIds.all { it in favoriteIds }

    val onToggleFavoriteSelected: () -> Unit = {
        if (selectedMediaIds.isNotEmpty()) {
            val idsToToggle = if (allSelectedFavorited) {
                selectedMediaIds
            } else {
                selectedMediaIds.filter { it !in favoriteIds }
            }
            idsToToggle.forEach { id -> viewModel.toggleFavorite(id) }
            val msg = if (allSelectedFavorited) {
                resources.getString(R.string.action_unfavorite)
            } else {
                resources.getString(R.string.action_favorite)
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    AnimatedVisibility(
        visible = isSelectionMode,
        enter = slideInVertically(tween(OneUiDuration.PopEnter, easing = OneUiEasing.Default)) { it } +
            fadeIn(tween(OneUiDuration.PopupAlpha, easing = LinearEasing)),
        exit = slideOutVertically(tween(OneUiDuration.PopupExit, easing = OneUiEasing.Exit)) { it } +
            fadeOut(tween(OneUiDuration.Short, easing = LinearEasing)),
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = OneUiDimens.BottomNavOffset, start = 16.dp, end = 16.dp),
    ) {
        val isTrashPage = currentRoute == "album/{bucketName}" && albumNameArg == BucketNames.TRASH

        if (isTrashPage) {
            Row(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .height(OneUiDimens.BottomNavHeight)
                    .oneUiGlass(hazeState, CircleShape)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                SelectionCapsuleSlot(
                    iconRes = OneUiIcons.Refresh,
                    label = stringResource(R.string.action_restore),
                    tint = c.onSurface,
                    onClick = { onShowTrashRestoreConfirmDialog(true) },
                    modifier = Modifier.weight(1f),
                )
                SelectionCapsuleSlot(
                    iconRes = OneUiIcons.Delete,
                    label = stringResource(R.string.action_delete),
                    tint = c.negative,
                    onClick = { onShowTrashDeleteConfirmDialog(true) },
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            val isCreateEnabled = selectedUris.size in 1..8
            val isStitchEnabled = selectedUris.size in 2..10

            val onShareSelectedAction: () -> Unit = {
                if (selectedUris.isNotEmpty()) {
                    coroutineScope.launch {
                        val strip = viewModel.settingsRepository.stripMetadataOnShareFlow.first()
                        ShareUtils.shareMedia(context, selectedUris.map { Uri.parse(it) }, strip)
                    }
                }
            }

            val onVaultSelectedAction: () -> Unit = {
                val urisSnapshot = selectedUris.mapNotNull { runCatching { Uri.parse(it) }.getOrNull() }
                val activity = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
                    .filterIsInstance<FragmentActivity>()
                    .firstOrNull()
                if (activity != null && urisSnapshot.isNotEmpty()) {
                    viewModel.vaultAuthManager.authenticateForHide(
                        activity = activity,
                        itemCount = urisSnapshot.size,
                        onAuthenticated = {
                            viewModel.hideMedia(urisSnapshot, lockAfter = true)
                            viewModel.clearSelection()
                        },
                        onRequirePinDialog = { pendingVaultHideAction = it },
                    )
                }
            }

            val onDeleteSelectedAction: () -> Unit = {
                val isSessionSkipConfirm = viewModel.sessionSkipDeleteConfirmation
                val isSessionPermanent = viewModel.sessionSkipRecycleBin
                if ((isSessionSkipConfirm || !confirmDeleteEnabled) && !selectionStackSummary.hasStacks) {
                    launchMultiDelete(isSessionPermanent)
                } else {
                    showMultiDeleteConfirmDialog = true
                }
            }

            Box {
                Row(
                    modifier = Modifier
                        .widthIn(max = 380.dp)
                        .fillMaxWidth()
                        .height(OneUiDimens.BottomNavHeight)
                        .oneUiGlass(hazeState, CircleShape)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    // 1. Share
                    SelectionCapsuleSlot(
                        iconRes = OneUiIcons.Share,
                        label = stringResource(R.string.detail_share),
                        tint = c.onSurface,
                        onClick = onShareSelectedAction,
                        modifier = Modifier.weight(1f),
                    )
                    // 2. Add to album (Move / Copy)
                    SelectionCapsuleSlot(
                        iconRes = OneUiIcons.Albums,
                        label = stringResource(R.string.nav_albums),
                        tint = c.onSurface,
                        onClick = { showCopySheet = true },
                        modifier = Modifier.weight(1f),
                    )
                    // 3. Favorite
                    SelectionCapsuleSlot(
                        iconRes = if (allSelectedFavorited) OneUiIcons.FavoriteFilled else OneUiIcons.Favorite,
                        label = stringResource(R.string.action_favorite),
                        tint = if (allSelectedFavorited) c.negative else c.onSurface,
                        onClick = onToggleFavoriteSelected,
                        modifier = Modifier.weight(1f),
                    )
                    // 4. Delete
                    SelectionCapsuleSlot(
                        iconRes = OneUiIcons.Delete,
                        label = stringResource(R.string.detail_delete),
                        tint = c.negative,
                        onClick = onDeleteSelectedAction,
                        modifier = Modifier.weight(1f),
                    )
                    // 5. More
                    SelectionCapsuleSlot(
                        iconRes = OneUiIcons.MoreVert,
                        label = stringResource(R.string.detail_more),
                        tint = c.onSurface,
                        onClick = { moreMenuExpanded = true },
                        modifier = Modifier.weight(1f),
                    )
                }

                val albumsIcon = OneUiIcons.painter(OneUiIcons.Albums)
                val lockIcon = OneUiIcons.painter(OneUiIcons.Lock)
                val splitIcon = OneUiIcons.painter(OneUiIcons.SplitView)
                val captureIcon = OneUiIcons.painter(OneUiIcons.ScreenCapture)
                val checkIcon = OneUiIcons.painter(OneUiIcons.Check)
                val settingsIcon = OneUiIcons.painter(OneUiIcons.Settings)

                val moreItems = buildList {
                    add(
                        OneUiMenuItem(
                            label = stringResource(R.string.action_move),
                            icon = albumsIcon,
                            onClick = { showMoveSheet = true },
                        )
                    )
                    add(
                        OneUiMenuItem(
                            label = stringResource(R.string.action_copy_to_album),
                            icon = albumsIcon,
                            onClick = { showCopySheet = true },
                        )
                    )
                    add(
                        OneUiMenuItem(
                            label = stringResource(R.string.action_hide),
                            icon = lockIcon,
                            onClick = onVaultSelectedAction,
                        )
                    )
                    add(
                        OneUiMenuItem(
                            label = stringResource(R.string.action_collage),
                            icon = splitIcon,
                            onClick = {
                                if (isCreateEnabled) {
                                    onCreateCollage(selectedUris.toList())
                                } else {
                                    Toast.makeText(context, resources.getString(R.string.toast_collage_max_8), Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                    )
                    add(
                        OneUiMenuItem(
                            label = stringResource(R.string.action_stitch),
                            icon = captureIcon,
                            onClick = {
                                if (isStitchEnabled) {
                                    onCreateStitch(selectedUris.toList())
                                } else {
                                    Toast.makeText(context, resources.getString(R.string.toast_stitch_range_2_10), Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                    )
                    if (selectedUris.size >= 2) {
                        add(
                            OneUiMenuItem(
                                label = stringResource(R.string.action_stack_photos),
                                icon = checkIcon,
                                onClick = {
                                    viewModel.stackSelectedUris(selectedUris.toList()) { count ->
                                        val msg = if (count >= 2) {
                                            resources.getString(R.string.stack_stacked_toast, count)
                                        } else {
                                            resources.getString(R.string.stack_need_two_photos_toast)
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                            )
                        )
                    }
                    if (onNavigateToCustomizeToolbars != null) {
                        add(
                            OneUiMenuItem(
                                label = stringResource(R.string.customize_toolbars_title),
                                icon = settingsIcon,
                                onClick = onNavigateToCustomizeToolbars,
                            )
                        )
                    }
                }

                OneUiPopupMenu(
                    expanded = moreMenuExpanded,
                    onDismissRequest = { moreMenuExpanded = false },
                    items = moreItems,
                    hazeState = hazeState,
                    alignment = Alignment.BottomEnd,
                    transformOrigin = TransformOrigin(1f, 1f),
                    offset = IntOffset(0, -180),
                )
            }
        }
    }

    // ── Move & Copy Album Picker Bottom Sheets ────────────────────────────
    if (showMoveSheet) {
        AlbumDestinationPickerSheet(
            title = stringResource(R.string.sheet_move_to_album),
            confirmPathLabel = stringResource(R.string.sheet_move_here),
            selectedCount = selectedUris.size,
            viewModel = viewModel,
            onDismiss = { showMoveSheet = false },
            onSelectAlbum = { bucketName ->
                showMoveSheet = false
                viewModel.moveSelectedMedia(bucketName)
            },
            onSelectPath = { path ->
                showMoveSheet = false
                viewModel.moveSelectedMediaToPath(path)
            },
        )
    }

    if (showCopySheet) {
        AlbumDestinationPickerSheet(
            title = stringResource(R.string.sheet_copy_to_album),
            confirmPathLabel = stringResource(R.string.sheet_copy_here),
            selectedCount = selectedUris.size,
            viewModel = viewModel,
            onDismiss = { showCopySheet = false },
            onSelectAlbum = { bucketName ->
                showCopySheet = false
                viewModel.copySelectedMedia(bucketName)
            },
            onSelectPath = { path ->
                showCopySheet = false
                viewModel.copySelectedMediaToPath(path)
            },
        )
    }

    // ── Multi-Delete Confirmation Dialog ──────────────────────────────────
    if (showMultiDeleteConfirmDialog) {
        var dialogSkipConfirm by remember { mutableStateOf(viewModel.sessionSkipDeleteConfirmation) }
        var dialogSkipRecycleBin by remember { mutableStateOf(viewModel.sessionSkipRecycleBin) }
        val isPermanent = dialogSkipRecycleBin
        val count = if (selectionStackSummary.totalPhotoCount > 0) selectionStackSummary.totalPhotoCount else selectedUris.size
        val hasStandaloneWithStacks = selectionStackSummary.standalonePhotoCount + selectionStackSummary.unparsedUriCount > 0
        val stackWarningText = if (selectionStackSummary.hasStacks) {
            when {
                selectionStackSummary.selectedStackCount == 1 && !hasStandaloneWithStacks -> stringResource(
                    if (isPermanent) R.string.stack_delete_warning_single_permanent else R.string.stack_delete_warning_single_trash,
                    selectionStackSummary.stackedPhotoCount,
                )
                selectionStackSummary.selectedStackCount == 1 -> stringResource(
                    if (isPermanent) R.string.stack_delete_warning_single_mixed_permanent else R.string.stack_delete_warning_single_mixed_trash,
                    selectionStackSummary.stackedPhotoCount,
                    count,
                )
                !hasStandaloneWithStacks -> stringResource(
                    if (isPermanent) R.string.stack_delete_warning_multi_permanent else R.string.stack_delete_warning_multi_trash,
                    selectionStackSummary.selectedStackCount,
                    selectionStackSummary.stackedPhotoCount,
                )
                else -> stringResource(
                    if (isPermanent) R.string.stack_delete_warning_multi_mixed_permanent else R.string.stack_delete_warning_multi_mixed_trash,
                    selectionStackSummary.selectedStackCount,
                    selectionStackSummary.stackedPhotoCount,
                    count,
                )
            }
        } else {
            null
        }

        PhotonDialog(
            onDismissRequest = { showMultiDeleteConfirmDialog = false },
            title = if (isPermanent) {
                if (count == 1) stringResource(R.string.dialog_delete_perm_one_title)
                else stringResource(R.string.dialog_delete_perm_many_title, count)
            } else {
                if (count == 1) stringResource(R.string.dialog_move_trash_one_title)
                else stringResource(R.string.dialog_move_trash_many_title, count)
            },
            subtitle = if (isPermanent) {
                if (count == 1) stringResource(R.string.dialog_delete_perm_one_sub)
                else stringResource(R.string.dialog_delete_perm_many_sub, count)
            } else {
                stringResource(R.string.dialog_move_trash_30d_sub)
            },
            icon = ImageVector.vectorResource(R.drawable.ic_ms_delete),
            confirmText = stringResource(
                if (isPermanent) R.string.action_delete_forever else R.string.stack_keep_best_confirm_action
            ),
            isDanger = isPermanent,
            onConfirm = {
                showMultiDeleteConfirmDialog = false
                viewModel.setTrashSessionOptions(dialogSkipConfirm, dialogSkipRecycleBin)
                if (dialogSkipConfirm) {
                    Toast.makeText(
                        context,
                        resources.getString(
                            if (dialogSkipRecycleBin) R.string.toast_session_direct_delete
                            else R.string.toast_session_quick_trash
                        ),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                launchMultiDelete(isPermanent)
            },
            dismissText = stringResource(R.string.action_cancel),
            content = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (stackWarningText != null) {
                        val warningContainer = if (isPermanent) c.negative.copy(alpha = 0.14f) else c.surfaceContainer
                        val warningContent = if (isPermanent) c.negative else c.onSurface
                        Surface(
                            shape = OneUiShapes.TileSmall,
                            color = warningContainer,
                            contentColor = warningContent,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_burst_mode),
                                    contentDescription = null,
                                    tint = warningContent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = stackWarningText,
                                    style = OneUi.type.listSecondary.copy(fontWeight = FontWeight.Medium),
                                    color = warningContent,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    TrashSessionOptions(
                        skipConfirm = dialogSkipConfirm,
                        onSkipConfirmChange = { dialogSkipConfirm = it },
                        skipRecycleBin = dialogSkipRecycleBin,
                        onSkipRecycleBinChange = { dialogSkipRecycleBin = it },
                    )
                }
            },
        )
    }

    // ── Trash Restore & Permanent Delete Dialogs ──────────────────────────
    if (showTrashRestoreConfirmDialog) {
        PhotonDialog(
            onDismissRequest = { onShowTrashRestoreConfirmDialog(false) },
            title = stringResource(R.string.dialog_restore_items_title),
            subtitle = stringResource(R.string.dialog_restore_items_msg, selectedUris.size),
            icon = ImageVector.vectorResource(R.drawable.ic_ms_refresh),
            confirmText = stringResource(R.string.action_restore),
            onConfirm = {
                onShowTrashRestoreConfirmDialog(false)
                val rawSelected = selectedUris.toList()
                val parsedUris = rawSelected.map { Uri.parse(it) }
                if (parsedUris.isNotEmpty()) {
                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            val partition = MediaUriUtils.partitionUrisForAction(context, parsedUris)
                            if (partition.ghostUris.isNotEmpty()) {
                                val ghostStrings = partition.ghostUris.flatMap {
                                    listOf(it.toString(), MediaUriUtils.normalizeUriString(it.toString()))
                                }.distinct()
                                viewModel.deleteSelectedMediaFromDb(ghostStrings)
                            }
                            val directRestored = if (partition.directFileEntries.isNotEmpty()) {
                                MediaUriUtils.restoreDirectEntries(context, partition.directFileEntries).also {
                                    if (it.isNotEmpty()) viewModel.restoreSelectedMedia(it)
                                }
                            } else {
                                emptyList()
                            }
                            val validUris = partition.mediaStoreRequestUris
                            if (validUris.isEmpty()) {
                                withContext(Dispatchers.Main) {
                                    viewModel.clearSelection()
                                    if (directRestored.isEmpty()) {
                                        Toast.makeText(context, resources.getString(R.string.toast_trash_items_missing), Toast.LENGTH_SHORT).show()
                                    }
                                }
                                return@launch
                            }
                            val dbStrings = partition.requestDbUriStrings.ifEmpty { validUris.map { it.toString() } }
                            val restoreIntent = MediaStore.createTrashRequest(context.contentResolver, validUris, false)
                            val request = IntentSenderRequest.Builder(restoreIntent.intentSender).build()
                            withContext(Dispatchers.Main) {
                                onLaunchRestore(dbStrings, request)
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, resources.getString(R.string.toast_error_restoring, e.message ?: ""), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            },
            dismissText = stringResource(R.string.action_cancel),
        )
    }

    if (showTrashDeleteConfirmDialog) {
        PhotonDialog(
            onDismissRequest = { onShowTrashDeleteConfirmDialog(false) },
            title = stringResource(R.string.dialog_delete_perm_title),
            subtitle = stringResource(R.string.dialog_delete_perm_msg, selectedUris.size),
            icon = ImageVector.vectorResource(R.drawable.ic_ms_delete),
            confirmText = stringResource(R.string.action_delete),
            isDanger = true,
            onConfirm = {
                onShowTrashDeleteConfirmDialog(false)
                val rawSelected = selectedUris.toList()
                val parsedUris = rawSelected.map { Uri.parse(it) }
                if (parsedUris.isNotEmpty()) {
                    coroutineScope.launch(Dispatchers.IO) {
                        try {
                            val partition = MediaUriUtils.partitionUrisForAction(context, parsedUris)
                            val dbCleanup = LinkedHashSet<String>()
                            for (ghost in partition.ghostUris) {
                                dbCleanup.add(ghost.toString())
                                dbCleanup.add(MediaUriUtils.normalizeUriString(ghost.toString()))
                            }
                            if (partition.directFileEntries.isNotEmpty()) {
                                dbCleanup.addAll(MediaUriUtils.deleteDirectEntries(context, partition.directFileEntries))
                                for (entry in partition.directFileEntries) {
                                    dbCleanup.add(entry.originalUri.toString())
                                    dbCleanup.add(MediaUriUtils.normalizeUriString(entry.originalUri.toString()))
                                }
                            }
                            if (dbCleanup.isNotEmpty()) {
                                viewModel.deleteSelectedMediaFromDb(dbCleanup.toList())
                            }
                            val validUris = partition.mediaStoreRequestUris
                            if (validUris.isEmpty()) {
                                val cleanedCount = partition.ghostUris.size + partition.directFileEntries.size
                                withContext(Dispatchers.Main) {
                                    viewModel.clearSelection()
                                    Toast.makeText(context, resources.getString(R.string.toast_cleaned_expired, cleanedCount), Toast.LENGTH_SHORT).show()
                                }
                                return@launch
                            }
                            val dbStrings = partition.requestDbUriStrings.ifEmpty { validUris.map { it.toString() } }
                            val deleteIntent = MediaStore.createDeleteRequest(context.contentResolver, validUris)
                            val request = IntentSenderRequest.Builder(deleteIntent.intentSender).build()
                            withContext(Dispatchers.Main) {
                                onLaunchPermanentDelete(dbStrings, request)
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                if (e is IllegalArgumentException && e.message?.contains("Invalid Uri") == true) {
                                    viewModel.deleteSelectedMediaFromDb(rawSelected)
                                    viewModel.clearSelection()
                                    Toast.makeText(context, resources.getString(R.string.toast_cleaned_invalid), Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, resources.getString(R.string.toast_unable_delete, e.message ?: ""), Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }
            },
            dismissText = stringResource(R.string.action_cancel),
        )
    }
}

@Composable
private fun SelectionCapsuleSlot(
    @DrawableRes iconRes: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = OneUiIcons.painter(iconRes),
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = OneUi.type.navLabel.copy(fontSize = 10.sp),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlbumDestinationPickerSheet(
    title: String,
    confirmPathLabel: String,
    selectedCount: Int,
    viewModel: GalleryViewModel,
    onDismiss: () -> Unit,
    onSelectAlbum: (String) -> Unit,
    onSelectPath: (String) -> Unit,
) {
    val c = OneUi.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = ShapeEdgeTop,
        containerColor = c.surface,
        tonalElevation = 0.dp,
    ) {
        var isBrowsingStorage by remember { mutableStateOf(false) }
        val albums by viewModel.allAlbums.collectAsState()

        if (!isBrowsingStorage) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = title,
                    style = OneUi.type.subpageTitle,
                    color = c.onSurface,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                val itemsText = if (selectedCount == 1) {
                    stringResource(R.string.media_count_single, 1)
                } else {
                    stringResource(R.string.media_count_multiple, selectedCount)
                }
                val albumsText = if (albums.size == 1) {
                    stringResource(R.string.album_count_one)
                } else {
                    stringResource(R.string.album_count_many, albums.size)
                }
                Text(
                    text = stringResource(R.string.album_picker_subtitle, itemsText, albumsText),
                    style = OneUi.type.listSecondary,
                    color = c.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 14.dp),
                )

                OneUiCapsuleButton(
                    text = stringResource(R.string.album_picker_browse_other),
                    onClick = { isBrowsingStorage = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                )

                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    items(albums.size) { index ->
                        val album = albums[index]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .recoilClickable(RecoilKind.List, OneUiShapes.TileSmall) {
                                    onSelectAlbum(album.bucketName)
                                }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            AsyncImage(
                                model = album.coverUri,
                                contentDescription = album.bucketName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(OneUiShapes.Thumb),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = album.bucketName,
                                    style = OneUi.type.listPrimary.copy(fontWeight = FontWeight.Medium),
                                    color = c.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (album.itemCount == 1) {
                                        stringResource(R.string.media_count_single, 1)
                                    } else {
                                        stringResource(R.string.media_count_multiple, album.itemCount)
                                    },
                                    style = OneUi.type.listSecondary,
                                    color = c.onSurfaceVariant,
                                )
                            }
                        }
                        if (index < albums.size - 1) {
                            HorizontalDivider(
                                color = c.divider,
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(start = 60.dp),
                            )
                        }
                    }
                }
            }
        } else {
            val storageRoot = remember { Environment.getExternalStorageDirectory() }
            var currentBrowsingDirectory by remember { mutableStateOf(storageRoot) }
            var subdirectories by remember { mutableStateOf<List<File>>(emptyList()) }
            var showCreateFolderDialog by remember { mutableStateOf(false) }
            var newFolderName by remember { mutableStateOf("") }
            var refreshTrigger by remember { mutableIntStateOf(0) }

            LaunchedEffect(currentBrowsingDirectory, refreshTrigger) {
                withContext(Dispatchers.IO) {
                    subdirectories = currentBrowsingDirectory.listFiles()
                        ?.filter { it.isDirectory && !it.name.startsWith(".") }
                        ?.sortedBy { it.name.lowercase() }
                        ?: emptyList()
                }
            }

            if (showCreateFolderDialog) {
                PhotonDialog(
                    onDismissRequest = {
                        showCreateFolderDialog = false
                        newFolderName = ""
                    },
                    title = stringResource(R.string.dialog_create_folder_title),
                    subtitle = currentBrowsingDirectory.name,
                    icon = ImageVector.vectorResource(R.drawable.ic_ms_create_new_folder),
                    confirmText = stringResource(R.string.action_create),
                    isConfirmEnabled = newFolderName.isNotBlank(),
                    onConfirm = {
                        if (newFolderName.isNotBlank()) {
                            val newDir = File(currentBrowsingDirectory, newFolderName.trim())
                            if (!newDir.exists()) {
                                newDir.mkdirs()
                                refreshTrigger++
                            }
                            showCreateFolderDialog = false
                            newFolderName = ""
                        }
                    },
                    dismissText = stringResource(R.string.action_cancel),
                    content = {
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = { Text(stringResource(R.string.dialog_folder_name_label)) },
                            singleLine = true,
                            shape = OneUiShapes.TileSmall,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = c.surfaceContainer,
                                unfocusedContainerColor = c.surfaceContainer,
                                focusedBorderColor = c.accent,
                                unfocusedBorderColor = c.divider,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(OneUiDimens.ActionSlot)
                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                val parent = currentBrowsingDirectory.parentFile
                                if (parent != null && parent.absolutePath.startsWith(storageRoot.absolutePath)) {
                                    currentBrowsingDirectory = parent
                                } else {
                                    isBrowsingStorage = false
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Back),
                            contentDescription = stringResource(R.string.action_back),
                            tint = c.onSurface,
                            modifier = Modifier.size(OneUiDimens.IconSize),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.browse_storage_title),
                        style = OneUi.type.subpageTitle,
                        color = c.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(OneUiDimens.ActionSlot)
                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                showCreateFolderDialog = true
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Add),
                            contentDescription = stringResource(R.string.dialog_create_folder_title),
                            tint = c.onSurface,
                            modifier = Modifier.size(OneUiDimens.IconSize),
                        )
                    }
                }

                val storageRootLabel = stringResource(R.string.internal_storage)
                val displayPath = remember(currentBrowsingDirectory, storageRootLabel) {
                    val relative = currentBrowsingDirectory.absolutePath
                        .removePrefix(storageRoot.absolutePath)
                        .removePrefix("/")
                    if (relative.isEmpty()) storageRootLabel else "$storageRootLabel > " + relative.replace("/", " > ")
                }
                Text(
                    text = displayPath,
                    style = OneUi.type.listSecondary,
                    color = c.accent,
                    modifier = Modifier.padding(vertical = 8.dp),
                )

                LazyColumn(
                    modifier = Modifier
                        .heightIn(max = 300.dp)
                        .fillMaxWidth(),
                ) {
                    if (subdirectories.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.no_subfolders_found),
                                    style = OneUi.type.body,
                                    color = c.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        items(subdirectories.size) { index ->
                            val folder = subdirectories[index]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .recoilClickable(RecoilKind.List, OneUiShapes.TileSmall) {
                                        currentBrowsingDirectory = folder
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Icon(
                                    painter = OneUiIcons.painter(OneUiIcons.Albums),
                                    contentDescription = null,
                                    tint = c.accent,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = folder.name,
                                    style = OneUi.type.listPrimary,
                                    color = c.onSurface,
                                )
                            }
                            if (index < subdirectories.size - 1) {
                                HorizontalDivider(
                                    color = c.divider,
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(start = 40.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OneUiCapsuleButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = { isBrowsingStorage = false },
                        modifier = Modifier.weight(1f),
                    )
                    OneUiAccentButton(
                        text = confirmPathLabel,
                        onClick = { onSelectPath(currentBrowsingDirectory.absolutePath) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
