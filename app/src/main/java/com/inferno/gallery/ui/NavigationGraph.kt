package com.inferno.gallery.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.inferno.gallery.ui.editor.PhotonEditorScreen
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiNavTransitions
import com.inferno.gallery.ui.utils.decodeNavUriList
import com.inferno.gallery.ui.utils.encodeNavUriList
import com.inferno.gallery.ui.utils.popBackStackSafely

/**
 * Top-level navigation graph for Open Gallery.
 *
 * Uses One UI 9 [OneUiNavTransitions] (450ms Push `(0.22,0.5,0,1)` with old page −33% + 150ms fade;
 * 400ms Pop `(0.22,0.25,0,1)`) inside a [SharedTransitionLayout] so seamless photo detail
 * shared-element overlays continue to work cleanly.
 */
private data class DetailOverlayArgs(
    val mediaId: String,
    val bucketName: String?,
    val highlightText: String?,
)

@OptIn(ExperimentalSharedTransitionApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun NavigationGraph(
    isLoading: Boolean,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val startDest = "gallery"

    if (isLoading) {
        Box(modifier = modifier.fillMaxSize().background(OneUi.colors.background))
        return
    }

    val galleryViewModel: GalleryViewModel = viewModel()
    val pendingVaultHideDelete by galleryViewModel.pendingVaultHideDelete.collectAsState()
    val vaultHideDeleteLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        galleryViewModel.resolvePendingVaultHideDelete(result.resultCode == android.app.Activity.RESULT_OK)
    }
    LaunchedEffect(pendingVaultHideDelete) {
        val pending = pendingVaultHideDelete
        if (pending != null) {
            vaultHideDeleteLauncher.launch(
                androidx.activity.result.IntentSenderRequest.Builder(pending.intentSender).build()
            )
        }
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val mainActivity = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
        .filterIsInstance<com.inferno.gallery.MainActivity>()
        .firstOrNull()
    val viewIntentUri by mainActivity?.viewIntentUri?.collectAsState() ?: remember { mutableStateOf(null) }
    val isEditIntent by mainActivity?.isEditIntent?.collectAsState() ?: remember { mutableStateOf(false) }

    SharedTransitionLayout(modifier = modifier) {
        var detailOverlay by remember {
            mutableStateOf<DetailOverlayArgs?>(null)
        }

        LaunchedEffect(viewIntentUri, isLoading) {
            val uri = viewIntentUri
            if (uri != null && !isLoading) {
                val editMode = isEditIntent
                val encoded = android.net.Uri.encode(uri.toString())
                detailOverlay = null
                com.inferno.gallery.ui.components.MediaTransitionRegistry.clear()
                navController.popBackStack("gallery", inclusive = false)
                if (editMode) {
                    navController.navigate("editor?uri=$encoded")
                } else {
                    navController.navigate("detail/$encoded?bucket=External")
                }
                mainActivity?.consumeViewIntentUri()
                mainActivity?.consumeEditIntent()
            }
        }

        NavHost(
            navController = navController,
            startDestination = startDest,
            enterTransition = OneUiNavTransitions.enter,
            exitTransition = OneUiNavTransitions.exit,
            popEnterTransition = OneUiNavTransitions.popEnter,
            popExitTransition = OneUiNavTransitions.popExit,
        ) {
            composable(
                route = "gallery",
                enterTransition = { fadeIn(tween(OneUiDuration.Short, easing = LinearEasing)) },
                exitTransition = {
                    if (com.inferno.gallery.ui.components.MediaTransitionRegistry.activeLaunchBounds != null) {
                        ExitTransition.None
                    } else {
                        OneUiNavTransitions.exit(this)
                    }
                },
                popEnterTransition = {
                    if (com.inferno.gallery.ui.components.MediaTransitionRegistry.activeLaunchBounds != null) {
                        EnterTransition.None
                    } else {
                        OneUiNavTransitions.popEnter(this)
                    }
                },
                popExitTransition = OneUiNavTransitions.popExit,
            ) {
                MainAppLayout(
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable,
                    onPhotoClick = { mediaId, bucket, query ->
                        val highlight = if (bucket == "search_text" || bucket == "search_smart") query else null
                        detailOverlay = DetailOverlayArgs(
                            mediaId = mediaId,
                            bucketName = bucket,
                            highlightText = highlight,
                        )
                    },
                    onCreateCollage = { uriStrings ->
                        val encoded = encodeNavUriList(uriStrings)
                        navController.navigate("collage?uris=$encoded")
                    },
                    onCreateStitch = { uriStrings ->
                        val encoded = encodeNavUriList(uriStrings)
                        navController.navigate("stitch?uris=$encoded")
                    },
                    onOpenEditor = { uri ->
                        val encoded = android.net.Uri.encode(uri)
                        navController.navigate("editor?uri=$encoded")
                    },
                    onNavigateToVault = { navController.navigate("vault") },
                    onNavigateToCustomizeToolbars = { navController.navigate("customize_toolbars?target=selection") },
                    viewModel = galleryViewModel,
                )
            }

            composable(
                route = "detail/{mediaId}?bucket={bucketName}&highlight={highlightText}",
                arguments = listOf(
                    navArgument("mediaId") { type = NavType.StringType },
                    navArgument("bucketName") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("highlightText") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
                enterTransition = {
                    if (com.inferno.gallery.ui.components.MediaTransitionRegistry.activeLaunchBounds != null) {
                        EnterTransition.None
                    } else {
                        fadeIn(tween(OneUiDuration.Short, easing = OneUiEasing.Default))
                    }
                },
                exitTransition = OneUiNavTransitions.exit,
                popEnterTransition = OneUiNavTransitions.popEnter,
                popExitTransition = {
                    if (com.inferno.gallery.ui.components.MediaTransitionRegistry.activeLaunchBounds != null) {
                        ExitTransition.None
                    } else {
                        fadeOut(tween(OneUiDuration.Short, easing = OneUiEasing.Exit))
                    }
                },
            ) { backStackEntry ->
                val rawMediaId = backStackEntry.arguments?.getString("mediaId") ?: return@composable
                val mediaId = if (rawMediaId.contains("://")) {
                    rawMediaId
                } else {
                    try { android.net.Uri.decode(rawMediaId) } catch (_: Exception) { rawMediaId }
                }
                val bucketName = backStackEntry.arguments?.getString("bucketName")
                val highlightText = backStackEntry.arguments?.getString("highlightText")

                LaunchedEffect(mediaId, bucketName) {
                    galleryViewModel.loadDetailMedia(mediaId, bucketName)
                }

                val useFullScreen by settingsViewModel.useFullScreen.collectAsState()
                DetailScreen(
                    mediaId = mediaId,
                    bucketName = bucketName,
                    highlightText = highlightText,
                    useFullScreenGlobal = useFullScreen,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable,
                    onBack = { navController.popBackStackSafely(backStackEntry) },
                    onNavigateToEditor = { editUri ->
                        val encoded = android.net.Uri.encode(editUri.toString())
                        navController.navigate("editor?uri=$encoded")
                    },
                    onNavigateToFrameExtractor = { videoUri ->
                        val encoded = android.net.Uri.encode(videoUri.toString())
                        navController.navigate("frame_extractor?uri=$encoded")
                    },
                    onNavigateToVideoTrimmer = { videoUri ->
                        val encoded = android.net.Uri.encode(videoUri.toString())
                        navController.navigate("video_trimmer?uri=$encoded")
                    },
                    onNavigateToPerson = { personId ->
                        navController.navigate("person/$personId")
                    },
                    onNavigateToCustomizeToolbars = { navController.navigate("customize_toolbars?target=viewer") },
                    viewModel = galleryViewModel,
                )
            }

            composable(
                route = "collage?uris={uris}",
                arguments = listOf(navArgument("uris") { type = NavType.StringType }),
            ) { backStackEntry ->
                val uris = decodeNavUriList(backStackEntry.arguments?.getString("uris"))
                CollageScreen(
                    initialUris = uris,
                    onBack = { navController.popBackStackSafely(backStackEntry) },
                )
            }

            composable(
                route = "stitch?uris={uris}",
                arguments = listOf(navArgument("uris") { type = NavType.StringType }),
            ) { backStackEntry ->
                val uris = decodeNavUriList(backStackEntry.arguments?.getString("uris"))
                StitchScreen(
                    initialUris = uris,
                    onBack = { navController.popBackStackSafely(backStackEntry) },
                )
            }

            composable(
                route = "editor?uri={uri}",
                arguments = listOf(navArgument("uri") { type = NavType.StringType }),
                enterTransition = {
                    slideInVertically(
                        animationSpec = tween(OneUiDuration.Dialog, easing = OneUiEasing.Default),
                        initialOffsetY = { it / 5 },
                    ) + fadeIn(tween(OneUiDuration.Short, easing = LinearEasing))
                },
                exitTransition = {
                    slideOutVertically(
                        animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Exit),
                        targetOffsetY = { it / 5 },
                    ) + fadeOut(tween(OneUiDuration.Short, easing = LinearEasing))
                },
                popEnterTransition = { fadeIn(tween(OneUiDuration.Short, easing = LinearEasing)) },
                popExitTransition = {
                    slideOutVertically(
                        animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Exit),
                        targetOffsetY = { it / 5 },
                    ) + fadeOut(tween(OneUiDuration.Short, easing = LinearEasing))
                },
            ) { backStackEntry ->
                val uriString = backStackEntry.arguments?.getString("uri") ?: ""
                val uri = android.net.Uri.parse(android.net.Uri.decode(uriString))
                PhotonEditorScreen(
                    imageUri = uri,
                    onBack = { navController.popBackStackSafely(backStackEntry) },
                    onSaved = { savedUri ->
                        galleryViewModel.notifyMediaItemEdited(savedUri, isOverwrite = (savedUri == uri))
                    },
                )
            }

            composable(
                route = "frame_extractor?uri={uri}",
                arguments = listOf(navArgument("uri") { type = NavType.StringType }),
                enterTransition = {
                    slideInVertically(
                        animationSpec = tween(OneUiDuration.Dialog, easing = OneUiEasing.Default),
                        initialOffsetY = { it / 5 },
                    ) + fadeIn(tween(OneUiDuration.Short, easing = LinearEasing))
                },
                exitTransition = {
                    slideOutVertically(
                        animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Exit),
                        targetOffsetY = { it / 5 },
                    ) + fadeOut(tween(OneUiDuration.Short, easing = LinearEasing))
                },
                popEnterTransition = { fadeIn(tween(OneUiDuration.Short, easing = LinearEasing)) },
                popExitTransition = {
                    slideOutVertically(
                        animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Exit),
                        targetOffsetY = { it / 5 },
                    ) + fadeOut(tween(OneUiDuration.Short, easing = LinearEasing))
                },
            ) { backStackEntry ->
                val uriString = backStackEntry.arguments?.getString("uri") ?: ""
                val uri = android.net.Uri.parse(android.net.Uri.decode(uriString))
                VideoFrameExtractorScreen(
                    videoUri = uri,
                    onBack = { navController.popBackStackSafely(backStackEntry) },
                )
            }

            composable(
                route = "video_trimmer?uri={uri}",
                arguments = listOf(navArgument("uri") { type = NavType.StringType }),
                enterTransition = {
                    slideInVertically(
                        animationSpec = tween(OneUiDuration.Dialog, easing = OneUiEasing.Default),
                        initialOffsetY = { it / 5 },
                    ) + fadeIn(tween(OneUiDuration.Short, easing = LinearEasing))
                },
                exitTransition = {
                    slideOutVertically(
                        animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Exit),
                        targetOffsetY = { it / 5 },
                    ) + fadeOut(tween(OneUiDuration.Short, easing = LinearEasing))
                },
                popEnterTransition = { fadeIn(tween(OneUiDuration.Short, easing = LinearEasing)) },
                popExitTransition = {
                    slideOutVertically(
                        animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Exit),
                        targetOffsetY = { it / 5 },
                    ) + fadeOut(tween(OneUiDuration.Short, easing = LinearEasing))
                },
            ) { backStackEntry ->
                val uriString = backStackEntry.arguments?.getString("uri") ?: ""
                val uri = android.net.Uri.parse(android.net.Uri.decode(uriString))
                VideoTrimmerScreen(
                    videoUri = uri,
                    onBack = { navController.popBackStackSafely(backStackEntry) },
                    onSaved = { savedUri, isOverwrite ->
                        galleryViewModel.notifyMediaItemEdited(savedUri, isOverwrite = isOverwrite)
                    },
                )
            }

            composable("vault") {
                com.inferno.gallery.ui.vault.PrivateSpaceScreen(
                    viewModel = galleryViewModel,
                    onNavigateBack = { navController.popBackStackSafely() },
                )
            }

            composable("people") {
                com.inferno.gallery.ui.people.PeopleScreen(
                    onBack = { navController.popBackStackSafely() },
                    onPersonClick = { personId -> navController.navigate("person/$personId") },
                    onStartScan = { settingsViewModel.startFaceIndexing() },
                    onNavigateToSettings = { navController.navigate("settings") },
                )
            }

            composable(
                route = "person/{personId}",
                arguments = listOf(navArgument("personId") { type = NavType.LongType }),
            ) { backStackEntry ->
                val personId = backStackEntry.arguments?.getLong("personId") ?: return@composable
                com.inferno.gallery.ui.people.PersonDetailScreen(
                    personId = personId,
                    onBack = { navController.popBackStackSafely(backStackEntry) },
                    onMediaClick = { media ->
                        val uri = android.net.Uri.parse(media.uriString)
                        val bucket = "person:$personId"
                        galleryViewModel.setInitialDetailItem(
                            GalleryItem(
                                id = media.id.toString(),
                                uri = uri,
                                bucketName = media.bucketName,
                                dateAdded = media.dateAdded,
                                size = media.size,
                                name = media.name,
                                dateModified = media.dateModified,
                                path = media.filePath,
                                isVideo = media.isVideo,
                                durationMs = media.durationMs,
                                localExists = true,
                                resolvedUri = uri,
                                latitude = media.latitude,
                                longitude = media.longitude,
                            ),
                            bucket,
                        )
                        detailOverlay = DetailOverlayArgs(
                            mediaId = media.id.toString(),
                            bucketName = bucket,
                            highlightText = null,
                        )
                    },
                    onCreateCollage = { uris ->
                        val encoded = encodeNavUriList(uris)
                        navController.navigate("collage?uris=$encoded")
                    },
                    onCreateStitch = { uris ->
                        val encoded = encodeNavUriList(uris)
                        navController.navigate("stitch?uris=$encoded")
                    },
                )
            }

            composable(
                route = "customize_toolbars?target={target}",
                arguments = listOf(
                    navArgument("target") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = "viewer"
                    }
                ),
            ) { backStackEntry ->
                val targetArg = backStackEntry.arguments?.getString("target") ?: "viewer"
                val initialTarget = if (targetArg.equals("selection", ignoreCase = true)) {
                    com.inferno.gallery.ui.settings.ToolbarCustomizationTarget.SELECTION_DOCK
                } else {
                    com.inferno.gallery.ui.settings.ToolbarCustomizationTarget.VIEWER
                }
                com.inferno.gallery.ui.settings.CustomizeToolbarsScreen(
                    onBackClick = { navController.popBackStackSafely(backStackEntry) },
                    settingsViewModel = settingsViewModel,
                    initialTarget = initialTarget,
                    showTopBar = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(OneUi.colors.background)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState()),
                )
            }
        }

        AnimatedVisibility(
            visible = detailOverlay != null,
            enter = if (com.inferno.gallery.ui.components.MediaTransitionRegistry.activeLaunchBounds != null) {
                EnterTransition.None
            } else {
                fadeIn(tween(OneUiDuration.Short, easing = OneUiEasing.Default))
            },
            exit = if (com.inferno.gallery.ui.components.MediaTransitionRegistry.activeLaunchBounds != null) {
                ExitTransition.None
            } else {
                fadeOut(tween(OneUiDuration.Short, easing = OneUiEasing.Exit))
            },
        ) {
            val args = detailOverlay
            if (args != null) {
                key(args.mediaId, args.bucketName, args.highlightText) {
                    LaunchedEffect(args.mediaId, args.bucketName) {
                        galleryViewModel.loadDetailMedia(args.mediaId, args.bucketName)
                    }
                    val useFullScreen by settingsViewModel.useFullScreen.collectAsState()
                    DetailScreen(
                        mediaId = args.mediaId,
                        bucketName = args.bucketName,
                        highlightText = args.highlightText,
                        useFullScreenGlobal = useFullScreen,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this@AnimatedVisibility,
                        onBack = { detailOverlay = null },
                        onNavigateToEditor = { editUri ->
                            detailOverlay = null
                            val encoded = android.net.Uri.encode(editUri.toString())
                            navController.navigate("editor?uri=$encoded")
                        },
                        onNavigateToFrameExtractor = { videoUri ->
                            detailOverlay = null
                            val encoded = android.net.Uri.encode(videoUri.toString())
                            navController.navigate("frame_extractor?uri=$encoded")
                        },
                        onNavigateToVideoTrimmer = { videoUri ->
                            detailOverlay = null
                            val encoded = android.net.Uri.encode(videoUri.toString())
                            navController.navigate("video_trimmer?uri=$encoded")
                        },
                        onNavigateToPerson = { personId ->
                            detailOverlay = null
                            navController.navigate("person/$personId")
                        },
                        onNavigateToCustomizeToolbars = {
                            detailOverlay = null
                            navController.navigate("customize_toolbars?target=viewer")
                        },
                        viewModel = galleryViewModel,
                    )
                }
            }
        }
    }
}
