@file:OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalMaterial3Api::class,
)

package com.inferno.gallery.ui.people

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.inferno.gallery.R
import com.inferno.gallery.data.db.CoreMediaEntity
import com.inferno.gallery.data.db.PersonEntity
import com.inferno.gallery.ui.GalleryViewModel
import com.inferno.gallery.ui.components.AlbumPickerSheet
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiBottomEdgeVeil
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiDialog
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGoToTop
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiMenuItem
import com.inferno.gallery.ui.oneui.OneUiPopupMenu
import com.inferno.gallery.ui.oneui.OneUiTextButton
import com.inferno.gallery.ui.oneui.OneUiTopEdgeVeil
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.oneUiGlass
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.utils.ShareUtils
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PersonDetailScreen(
    personId: Long,
    onBack: () -> Unit,
    onMediaClick: (CoreMediaEntity) -> Unit,
    viewModel: PeopleViewModel = viewModel(),
    galleryViewModel: GalleryViewModel = viewModel(),
    onCreateCollage: ((List<String>) -> Unit)? = null,
    onCreateStitch: ((List<String>) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    val context = LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val coroutineScope = rememberCoroutineScope()
    val person by viewModel.observePerson(personId).collectAsState(initial = null)
    val mediaList by viewModel.observeMediaForPerson(personId).collectAsState(initial = emptyList())
    val allPeople by viewModel.allPersons.collectAsState()
    val isUsingSiPeople by viewModel.isUsingSystemIntelligencePeople.collectAsState()
    val haptic = LocalHapticFeedback.current

    var selectedMediaIds by remember { mutableStateOf(setOf<Long>()) }
    val isSelectionMode = selectedMediaIds.isNotEmpty()
    val selectedMedia = remember(selectedMediaIds, mediaList) {
        mediaList.filter { it.id in selectedMediaIds }
    }

    val screenWidthDp = com.inferno.gallery.ui.utils.rememberScreenWidthDp()
    val savedGridCols by viewModel.personDetailGridCellsCount.collectAsState()
    var gridCols by rememberSaveable(savedGridCols) { mutableIntStateOf(savedGridCols) }
    LaunchedEffect(savedGridCols) {
        gridCols = savedGridCols
    }
    val effectiveGridCols = remember(gridCols, screenWidthDp) {
        com.inferno.gallery.ui.utils.ResponsiveLayoutHelper.adaptiveMediaGridColumns(gridCols, screenWidthDp)
    }
    val personDetailColumnBoost = effectiveGridCols - gridCols
    var isPinching by remember { mutableStateOf(false) }
    val livePinchScaleAnim = remember { Animatable(1f) }
    val pinchScaleScope = rememberCoroutineScope()

    var showMultiDeleteConfirmDialog by remember { mutableStateOf(false) }
    val confirmDeleteEnabled by viewModel.settingsRepository.confirmDeleteEnabledFlow.collectAsState(initial = true)
    var showCopySheet by remember { mutableStateOf(false) }
    var showMoveSheet by remember { mutableStateOf(false) }
    var pendingVaultHideAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    pendingVaultHideAction?.let { action ->
        com.inferno.gallery.ui.vault.VaultPinVerifyDialog(
            vaultAuthManager = galleryViewModel.vaultAuthManager,
            onVerified = {
                pendingVaultHideAction = null
                action()
            },
            onDismiss = { pendingVaultHideAction = null },
        )
    }
    var createMenuExpanded by remember { mutableStateOf(false) }
    var moreMenuExpanded by remember { mutableStateOf(false) }

    val trashLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            selectedMediaIds = emptySet()
        }
    }

    val performTrash: () -> Unit = {
        val uris = selectedMedia.map { com.inferno.gallery.data.MediaUriUtils.normalizeMediaUri(Uri.parse(it.uriString)) }
        if (uris.isNotEmpty()) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val trashIntent = android.provider.MediaStore.createTrashRequest(
                        context.contentResolver,
                        uris,
                        true,
                    )
                    val request = androidx.activity.result.IntentSenderRequest.Builder(trashIntent.intentSender).build()
                    withContext(Dispatchers.Main) {
                        trashLauncher.launch(request)
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, resources.getString(R.string.toast_error_msg, e.message ?: ""), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    BackHandler(enabled = isSelectionMode) {
        selectedMediaIds = emptySet()
    }

    var showMenu by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }
    var showMergePicker by remember { mutableStateOf(false) }
    var showFeaturePhotoPicker by remember { mutableStateOf(false) }
    var showMovePhotosPicker by remember { mutableStateOf(false) }
    var showRemovePhotosDialog by remember { mutableStateOf(false) }
    var showNotFaceClusterDialog by remember { mutableStateOf(false) }
    var mergeCandidate by remember { mutableStateOf<PersonEntity?>(null) }
    var collisionTarget by remember { mutableStateOf<PersonEntity?>(null) }
    var isMerging by remember { mutableStateOf(false) }

    val hazeState = remember { HazeState() }
    val gridState = rememberLazyGridState()
    val showGoTop by remember { derivedStateOf { gridState.firstVisibleItemIndex > 12 } }

    if (showFeaturePhotoPicker && person != null) {
        FeaturePhotoPickerSheet(
            person = person!!,
            photos = mediaList,
            onDismissRequest = { showFeaturePhotoPicker = false },
            onPhotoSelected = { media ->
                viewModel.setMediaAsCover(personId, media.id)
                Toast.makeText(context, resources.getString(R.string.toast_feature_photo_updated), Toast.LENGTH_SHORT).show()
                showFeaturePhotoPicker = false
            },
        )
    }

    if (showNameDialog && person != null) {
        NamePersonDialog(
            initialName = person?.name,
            onDismissRequest = { showNameDialog = false },
            onConfirm = { newName ->
                coroutineScope.launch {
                    val collision = viewModel.checkNameCollision(personId, newName)
                    if (collision != null) {
                        collisionTarget = collision
                    } else {
                        viewModel.setPersonName(personId, newName)
                    }
                    showNameDialog = false
                }
            },
        )
    }

    if (isMerging) {
        OneUiDialog(
            onDismissRequest = { /* prevent cancel while merging */ },
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = c.accent,
                    strokeWidth = 3.dp,
                )
                Text(
                    text = stringResource(R.string.people_merging_groups),
                    style = OneUi.type.listPrimary,
                    color = c.onSurface,
                )
            }
        }
    }

    val currentCollision = collisionTarget
    if (currentCollision != null) {
        val targetName = currentCollision.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed)
        SamePersonCollisionDialog(
            existingPersonName = targetName,
            onDismissRequest = { if (!isMerging) collisionTarget = null },
            onConfirmMerge = {
                isMerging = true
                viewModel.mergePersons(sourcePersonId = personId, targetPersonId = currentCollision.id) { success ->
                    isMerging = false
                    collisionTarget = null
                    if (success) {
                        Toast.makeText(context, resources.getString(R.string.toast_merged_into, targetName), Toast.LENGTH_SHORT).show()
                        onBack()
                    } else {
                        Toast.makeText(context, resources.getString(R.string.toast_merge_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    if (showMergePicker) {
        var similarityScores by remember(personId) { mutableStateOf<Map<Long, Float>>(emptyMap()) }
        LaunchedEffect(personId) {
            similarityScores = viewModel.getSimilarityScoresForPerson(personId)
        }
        MergePersonPickerSheet(
            people = allPeople,
            currentPersonId = personId,
            similarityScores = similarityScores,
            onDismissRequest = { showMergePicker = false },
            onSelectTargetPerson = { target ->
                showMergePicker = false
                mergeCandidate = target
            },
        )
    }

    val currentCandidate = mergeCandidate
    if (currentCandidate != null) {
        val sourceName = person?.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed)
        val targetName = currentCandidate.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed)
        MergePersonDialog(
            sourceName = sourceName,
            targetName = targetName,
            onDismissRequest = { if (!isMerging) mergeCandidate = null },
            onConfirm = {
                isMerging = true
                viewModel.mergePersons(sourcePersonId = personId, targetPersonId = currentCandidate.id) { success ->
                    isMerging = false
                    mergeCandidate = null
                    if (success) {
                        Toast.makeText(context, resources.getString(R.string.toast_merged_into, targetName), Toast.LENGTH_SHORT).show()
                        onBack()
                    } else {
                        Toast.makeText(context, resources.getString(R.string.toast_merge_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    if (showMovePhotosPicker) {
        MergePersonPickerSheet(
            people = allPeople,
            currentPersonId = personId,
            title = stringResource(R.string.people_move_photos_title),
            subtitle = stringResource(R.string.people_move_photos_desc, selectedMediaIds.size),
            onDismissRequest = { showMovePhotosPicker = false },
            onSelectTargetPerson = { target ->
                showMovePhotosPicker = false
                val count = selectedMediaIds.size
                val targetName = target.name?.takeIf { it.isNotBlank() } ?: resources.getString(R.string.people_unnamed)
                viewModel.moveMediaToPerson(
                    sourcePersonId = personId,
                    targetPersonId = target.id,
                    mediaIds = selectedMediaIds.toList(),
                ) { success ->
                    if (success) {
                        val msg = if (count == 1) {
                            resources.getString(R.string.toast_moved_photos_to_person_one, targetName)
                        } else {
                            resources.getString(R.string.toast_moved_photos_to_person_many, count, targetName)
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        selectedMediaIds = emptySet()
                    } else {
                        Toast.makeText(context, resources.getString(R.string.toast_move_photos_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onCreateNewPerson = { newName ->
                showMovePhotosPicker = false
                val count = selectedMediaIds.size
                viewModel.createPersonAndMoveMedia(
                    sourcePersonId = personId,
                    name = newName,
                    mediaIds = selectedMediaIds.toList(),
                ) { success ->
                    if (success) {
                        val msg = if (count == 1) {
                            resources.getString(R.string.toast_moved_photos_to_person_one, newName)
                        } else {
                            resources.getString(R.string.toast_moved_photos_to_person_many, count, newName)
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        selectedMediaIds = emptySet()
                    } else {
                        Toast.makeText(context, resources.getString(R.string.toast_move_photos_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    if (showMultiDeleteConfirmDialog) {
        OneUiDialog(
            onDismissRequest = { showMultiDeleteConfirmDialog = false },
            title = stringResource(R.string.dialog_move_to_trash_title),
            buttons = {
                OneUiTextButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { showMultiDeleteConfirmDialog = false },
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.negative)
                        .recoilClickable(RecoilKind.Button, CircleShape) {
                            showMultiDeleteConfirmDialog = false
                            performTrash()
                        }
                        .padding(horizontal = 20.dp, vertical = 11.dp),
                ) {
                    Text(
                        text = stringResource(R.string.dialog_move_to_trash_confirm),
                        style = OneUi.type.button,
                        color = OneUiGray.G01,
                    )
                }
            },
        ) {
            Text(
                text = stringResource(R.string.dialog_multi_trash_msg, selectedMediaIds.size),
                style = OneUi.type.body.copy(fontFeatureSettings = "tnum"),
                color = c.onSurfaceVariant,
            )
        }
    }

    if (showRemovePhotosDialog && selectedMediaIds.isNotEmpty()) {
        val idsSnapshot = selectedMediaIds.toList()
        val count = idsSnapshot.size
        OneUiDialog(
            onDismissRequest = { showRemovePhotosDialog = false },
            title = stringResource(R.string.person_remove_photos_title, count),
            buttons = {
                OneUiTextButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { showRemovePhotosDialog = false },
                )
            },
        ) {
            OneUiCardGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .recoilClickable(RecoilKind.List, RectangleShape) {
                            showRemovePhotosDialog = false
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.dismissMediaAsNotFaces(personId, idsSnapshot) { removed, stillExists ->
                                selectedMediaIds = emptySet()
                                if (removed > 0) {
                                    Toast.makeText(
                                        context,
                                        resources.getString(R.string.person_removed_not_a_face_toast, removed),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                                if (!stillExists) onBack()
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Delete),
                        contentDescription = null,
                        tint = c.negative,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.person_remove_not_a_face_title),
                            style = OneUi.type.listPrimary.copy(fontSize = 15.sp),
                            color = c.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.person_remove_not_a_face_sub),
                            style = OneUi.type.listSecondary,
                            color = c.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(start = 48.dp, end = 16.dp),
                    thickness = 0.5.dp,
                    color = c.divider,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .recoilClickable(RecoilKind.List, RectangleShape) {
                            showRemovePhotosDialog = false
                            viewModel.removeMediaFromPerson(personId, idsSnapshot)
                            val msg = if (count == 1) {
                                resources.getString(R.string.toast_removed_from_cluster_one)
                            } else {
                                resources.getString(R.string.toast_removed_from_cluster_many, count)
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            selectedMediaIds = emptySet()
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Close),
                        contentDescription = null,
                        tint = c.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.person_remove_wrong_person_title),
                            style = OneUi.type.listPrimary.copy(fontSize = 15.sp),
                            color = c.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.person_remove_wrong_person_sub),
                            style = OneUi.type.listSecondary,
                            color = c.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showNotFaceClusterDialog) {
        OneUiDialog(
            onDismissRequest = { showNotFaceClusterDialog = false },
            title = stringResource(R.string.people_not_a_face_confirm_title_one),
            buttons = {
                OneUiTextButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { showNotFaceClusterDialog = false },
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.negative)
                        .recoilClickable(RecoilKind.Button, CircleShape) {
                            showNotFaceClusterDialog = false
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.dismissPersonsAsNotFaces(listOf(personId)) { removed ->
                                if (removed > 0) {
                                    Toast.makeText(
                                        context,
                                        resources.getString(R.string.people_removed_not_faces_toast_one),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    onBack()
                                }
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 11.dp),
                ) {
                    Text(
                        text = stringResource(R.string.people_not_a_face_confirm_action),
                        style = OneUi.type.button,
                        color = OneUiGray.G01,
                    )
                }
            },
        ) {
            Text(
                text = stringResource(R.string.people_not_a_face_confirm_body),
                style = OneUi.type.body,
                color = c.onSurfaceVariant,
            )
        }
    }

    if (showCopySheet && selectedMedia.isNotEmpty()) {
        val allAlbumsList by galleryViewModel.allAlbums.collectAsState()
        val uris = remember(selectedMedia) { selectedMedia.map { Uri.parse(it.uriString) } }
        AlbumPickerSheet(
            title = stringResource(R.string.sheet_copy_to_album),
            itemCount = uris.size,
            albums = allAlbumsList,
            showPrivateSpaceOption = false,
            confirmPathButtonText = stringResource(R.string.sheet_copy_here),
            onDismissRequest = { showCopySheet = false },
            onSelectAlbum = { bucket ->
                showCopySheet = false
                galleryViewModel.copyMedia(uris, bucket) {
                    selectedMediaIds = emptySet()
                }
            },
            onSelectPath = { path ->
                showCopySheet = false
                galleryViewModel.copyMediaToPath(uris, path) {
                    selectedMediaIds = emptySet()
                }
            },
        )
    }

    if (showMoveSheet && selectedMedia.isNotEmpty()) {
        val allAlbumsList by galleryViewModel.allAlbums.collectAsState()
        val uris = remember(selectedMedia) { selectedMedia.map { Uri.parse(it.uriString) } }
        AlbumPickerSheet(
            title = stringResource(R.string.sheet_move_to_album),
            itemCount = uris.size,
            albums = allAlbumsList,
            showPrivateSpaceOption = false,
            confirmPathButtonText = stringResource(R.string.sheet_move_here),
            onDismissRequest = { showMoveSheet = false },
            onSelectAlbum = { bucket ->
                showMoveSheet = false
                galleryViewModel.moveMedia(uris, bucket) {
                    selectedMediaIds = emptySet()
                }
            },
            onSelectPath = { path ->
                showMoveSheet = false
                galleryViewModel.moveMediaToPath(uris, path) {
                    selectedMediaIds = emptySet()
                }
            },
            onSelectPrivateSpace = {
                showMoveSheet = false
                val activity = context as? androidx.fragment.app.FragmentActivity
                if (activity != null) {
                    galleryViewModel.vaultAuthManager.authenticateForHide(
                        activity = activity,
                        itemCount = uris.size,
                        onAuthenticated = {
                            galleryViewModel.hideMedia(uris, lockAfter = true)
                            selectedMediaIds = emptySet()
                        },
                        onRequirePinDialog = { pendingVaultHideAction = it },
                    )
                }
            },
        )
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.background)
            .peopleGridPinchZoom(
                gridCellsCount = effectiveGridCols,
                onGridCountChange = { newCols ->
                    val clamped = (newCols - personDetailColumnBoost).coerceIn(2, 5)
                    gridCols = clamped
                    viewModel.updatePersonDetailGridCellsCount(clamped)
                },
                isSelectionMode = isSelectionMode,
                haptic = haptic,
                onPinchScaleChange = { scale ->
                    isPinching = true
                    pinchScaleScope.launch {
                        livePinchScaleAnim.snapTo(scale.coerceIn(0.75f, 1.30f))
                    }
                },
                onPinchEnd = {
                    pinchScaleScope.launch {
                        livePinchScaleAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        )
                        isPinching = false
                    }
                },
            ),
    ) {
        val visibleCellBounds = remember { mutableMapOf<String, androidx.compose.ui.geometry.Rect>() }
        val onCellBoundsChanged = remember {
            { key: String, rect: androidx.compose.ui.geometry.Rect ->
                visibleCellBounds[key] = rect
            }
        }
        val onCellBoundsDisposed = remember {
            { key: String ->
                visibleCellBounds.remove(key)
                Unit
            }
        }
        DisposableEffect(Unit) {
            val resolver: (String) -> androidx.compose.ui.geometry.Rect? = { key -> visibleCellBounds[key] }
            com.inferno.gallery.ui.components.MediaTransitionRegistry.registerResolver(resolver)
            onDispose {
                com.inferno.gallery.ui.components.MediaTransitionRegistry.unregisterResolver(resolver)
            }
        }

        // Full-bleed photo grid with hazeSource for edge veils & floating chrome
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(effectiveGridCols),
            contentPadding = PaddingValues(
                start = 0.dp,
                end = 0.dp,
                top = statusBarTop + OneUiDimens.ToolbarHeight,
                bottom = navBottom + if (isSelectionMode) 96.dp else 48.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .graphicsLayer {
                    scaleX = livePinchScaleAnim.value
                    scaleY = livePinchScaleAnim.value
                },
        ) {
            // Compact Person Hero Row
            item(span = { GridItemSpan(effectiveGridCols) }) {
                val photoCountText = if (mediaList.size == 1) {
                    stringResource(R.string.photo_count_single, mediaList.size)
                } else {
                    stringResource(R.string.photo_count_multiple, mediaList.size)
                }
                val folderSummary = remember(mediaList) {
                    mediaList.asSequence()
                        .map { it.bucketName }
                        .filter { it.isNotBlank() }
                        .distinct()
                        .take(2)
                        .joinToString(" & ")
                }
                val subtitleText = if (folderSummary.isNotBlank()) {
                    "$photoCountText · $folderSummary"
                } else {
                    photoCountText
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(c.surfaceContainer)
                            .recoilClickable(RecoilKind.Card, RoundedCornerShape(20.dp)) {
                                if (!isUsingSiPeople) showFeaturePhotoPicker = true
                            },
                    ) {
                        PersonAvatarImage(
                            coverCropPath = person?.coverCropPath,
                            personName = person?.name,
                            contentDescription = person?.name ?: stringResource(R.string.person_fallback),
                            fallbackIconSize = 32.dp,
                            requestSizePx = 256,
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (!person?.name.isNullOrBlank()) {
                            Text(
                                text = person!!.name!!,
                                style = OneUi.type.subpageTitle,
                                color = c.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { showNameDialog = true },
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .recoilClickable(RecoilKind.Button, CircleShape) { showNameDialog = true }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.people_add_name),
                                    style = OneUi.type.subpageTitle,
                                    color = c.accent,
                                )
                                Icon(
                                    painter = OneUiIcons.painter(OneUiIcons.Edit),
                                    contentDescription = null,
                                    tint = c.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        Text(
                            text = subtitleText,
                            style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                            color = c.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Full-bleed media grid
            items(
                items = mediaList,
                key = { "person_media_${it.id}" },
            ) { media ->
                val isSelected = selectedMediaIds.contains(media.id)
                PersonMediaTile(
                    media = media,
                    isSelected = isSelected,
                    isSelectionMode = isSelectionMode,
                    onBoundsChanged = onCellBoundsChanged,
                    onBoundsDisposed = onCellBoundsDisposed,
                    onClick = { rect ->
                        if (isSelectionMode) {
                            selectedMediaIds = if (isSelected) selectedMediaIds - media.id else selectedMediaIds + media.id
                        } else {
                            if (rect != null && rect.width > 0f && rect.height > 0f) {
                                com.inferno.gallery.ui.components.MediaTransitionRegistry.setLaunchBounds(
                                    mediaKey = media.uriString,
                                    rect = rect,
                                    cornerRadiusDp = 0f,
                                )
                            }
                            onMediaClick(media)
                        }
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedMediaIds = if (isSelected) selectedMediaIds - media.id else selectedMediaIds + media.id
                    },
                )
            }
        }

        // Top & Bottom Progressive Edge Veils
        OneUiTopEdgeVeil(hazeState, Modifier.align(Alignment.TopCenter))
        OneUiBottomEdgeVeil(hazeState, Modifier.align(Alignment.BottomCenter))

        // Clean 64dp One UI Sub-Page Header
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .height(OneUiDimens.ToolbarHeight)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .recoilClickable(RecoilKind.Button, CircleShape) {
                        if (isSelectionMode) selectedMediaIds = emptySet() else onBack()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = OneUiIcons.painter(if (isSelectionMode) OneUiIcons.Close else OneUiIcons.Back),
                    contentDescription = stringResource(
                        if (isSelectionMode) R.string.cd_clear_selection else R.string.cd_back,
                    ),
                    tint = c.onSurface,
                    modifier = Modifier.size(OneUiDimens.IconSize),
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = if (isSelectionMode) {
                    stringResource(R.string.selected_count, selectedMediaIds.size)
                } else {
                    person?.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed)
                },
                style = OneUi.type.subpageTitle.copy(fontFeatureSettings = "tnum"),
                color = c.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            if (isSelectionMode) {
                if (!isUsingSiPeople) {
                    Box(
                        modifier = Modifier
                            .size(OneUiDimens.ActionSlot)
                            .recoilClickable(RecoilKind.Button, CircleShape) { showMovePhotosPicker = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_swap_horiz), // ONEUI-FALLBACK: swap_horiz
                            contentDescription = stringResource(R.string.people_cd_move_cluster),
                            tint = c.onSurface,
                            modifier = Modifier.size(OneUiDimens.IconSize),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(OneUiDimens.ActionSlot)
                            .recoilClickable(RecoilKind.Button, CircleShape) { showRemovePhotosDialog = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_remove), // ONEUI-FALLBACK: remove
                            contentDescription = stringResource(R.string.people_cd_remove_cluster),
                            tint = c.onSurface,
                            modifier = Modifier.size(OneUiDimens.IconSize),
                        )
                    }
                }
                val allSelected = mediaList.isNotEmpty() && selectedMediaIds.size == mediaList.size
                OneUiTextButton(
                    text = stringResource(if (allSelected) R.string.action_deselect_all else R.string.action_select_all),
                    onClick = {
                        selectedMediaIds = if (allSelected) emptySet() else mediaList.map { it.id }.toSet()
                    },
                )
            } else {
                person?.let { p ->
                    Box(
                        modifier = Modifier
                            .size(OneUiDimens.ActionSlot)
                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.toggleFavorite(p)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(
                                if (p.isFavorite) OneUiIcons.CollectionsFilled else OneUiIcons.Collections,
                            ),
                            contentDescription = stringResource(
                                if (p.isFavorite) R.string.people_cd_remove_favorite else R.string.people_cd_add_favorite,
                            ),
                            tint = if (p.isFavorite) c.accent else c.onSurface,
                            modifier = Modifier.size(OneUiDimens.IconSize),
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(OneUiDimens.ActionSlot)
                                .recoilClickable(RecoilKind.Button, CircleShape) { showMenu = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = OneUiIcons.painter(OneUiIcons.MoreVert),
                                contentDescription = stringResource(R.string.cd_more_options),
                                tint = c.onSurface,
                                modifier = Modifier.size(OneUiDimens.IconSize),
                            )
                        }

                        val editIcon = OneUiIcons.painter(OneUiIcons.Edit)
                        val cameraIcon = OneUiIcons.painter(OneUiIcons.Camera)
                        val peopleIcon = OneUiIcons.painter(OneUiIcons.People)
                        val deleteIcon = OneUiIcons.painter(OneUiIcons.Delete)
                        val detailMenuItems = buildList {
                            add(
                                OneUiMenuItem(
                                    label = stringResource(
                                        if (p.name.isNullOrBlank()) R.string.people_add_name else R.string.people_rename,
                                    ),
                                    icon = editIcon,
                                    onClick = { showNameDialog = true },
                                ),
                            )
                            if (!isUsingSiPeople) {
                                add(
                                    OneUiMenuItem(
                                        label = stringResource(R.string.people_change_feature_photo),
                                        icon = cameraIcon,
                                        onClick = { showFeaturePhotoPicker = true },
                                    ),
                                )
                            }
                            add(
                                OneUiMenuItem(
                                    label = stringResource(R.string.people_merge_with_another),
                                    icon = peopleIcon,
                                    onClick = { showMergePicker = true },
                                ),
                            )
                            add(
                                OneUiMenuItem(
                                    label = stringResource(R.string.people_hide_from_people),
                                    icon = peopleIcon,
                                    onClick = {
                                        viewModel.hidePerson(personId)
                                        onBack()
                                    },
                                ),
                            )
                            if (!isUsingSiPeople) {
                                add(
                                    OneUiMenuItem(
                                        label = stringResource(R.string.people_not_a_face),
                                        icon = deleteIcon,
                                        destructive = true,
                                        onClick = { showNotFaceClusterDialog = true },
                                    ),
                                )
                            }
                        }
                        OneUiPopupMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            items = detailMenuItems,
                            hazeState = hazeState,
                        )
                    }
                }
            }
        }

        // Go-To-Top glass circle
        OneUiGoToTop(
            visible = showGoTop && !isSelectionMode,
            icon = OneUiIcons.painter(OneUiIcons.GoToTop),
            hazeState = hazeState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBottom + 16.dp),
            onClick = { coroutineScope.launch { gridState.animateScrollToItem(0) } },
        )

        // Pinch columns badge
        AnimatedVisibility(
            visible = isPinching,
            enter = fadeIn(tween(OneUiDuration.Short)) + scaleIn(tween(OneUiDuration.Short, easing = OneUiEasing.Default), 0.9f),
            exit = fadeOut(tween(OneUiDuration.Short)) + scaleOut(tween(OneUiDuration.Short), 0.9f),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 64.dp),
        ) {
            Box(
                modifier = Modifier
                    .oneUiGlass(hazeState, CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = stringResource(R.string.columns_count, gridCols),
                    style = OneUi.type.chip.copy(fontFeatureSettings = "tnum"),
                    color = c.onSurface,
                )
            }
        }

        // Floating glass selection dock
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = slideInVertically(tween(OneUiDuration.Default, easing = OneUiEasing.Default)) { it } +
                fadeIn(tween(OneUiDuration.Short)),
            exit = slideOutVertically(tween(OneUiDuration.PopupExit, easing = OneUiEasing.Exit)) { it } +
                fadeOut(tween(OneUiDuration.Short)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBottom + 12.dp),
        ) {
            val isCreateEnabled = selectedMediaIds.size in 1..8
            val isStitchEnabled = selectedMediaIds.size in 2..10

            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .height(OneUiDimens.BottomNavHeight)
                    .oneUiGlass(hazeState, CircleShape)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .recoilClickable(RecoilKind.Button, CircleShape) {
                            if (selectedMedia.isNotEmpty()) {
                                coroutineScope.launch {
                                    val strip = viewModel.settingsRepository.stripMetadataOnShareFlow.first()
                                    val uris = selectedMedia.map { Uri.parse(it.uriString) }
                                    ShareUtils.shareMedia(context, uris, strip)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Share),
                        contentDescription = stringResource(R.string.action_share),
                        tint = c.onSurface,
                        modifier = Modifier.size(OneUiDimens.IconSize),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .recoilClickable(RecoilKind.Button, CircleShape) { showCopySheet = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_ms_content_copy), // ONEUI-FALLBACK: content_copy
                        contentDescription = stringResource(R.string.action_copy),
                        tint = c.onSurface,
                        modifier = Modifier.size(OneUiDimens.IconSize),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .recoilClickable(RecoilKind.Button, CircleShape) { showMoveSheet = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_ms_drive_file_move), // ONEUI-FALLBACK: drive_file_move
                        contentDescription = stringResource(R.string.action_move),
                        tint = c.onSurface,
                        modifier = Modifier.size(OneUiDimens.IconSize),
                    )
                }

                Box {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .recoilClickable(RecoilKind.Button, CircleShape) { createMenuExpanded = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Add),
                            contentDescription = stringResource(R.string.action_create),
                            tint = c.onSurface,
                            modifier = Modifier.size(OneUiDimens.IconSize),
                        )
                    }
                    OneUiPopupMenu(
                        expanded = createMenuExpanded,
                        onDismissRequest = { createMenuExpanded = false },
                        hazeState = hazeState,
                        items = listOf(
                            OneUiMenuItem(
                                label = stringResource(R.string.action_collage),
                                onClick = {
                                    if (isCreateEnabled) {
                                        onCreateCollage?.invoke(selectedMedia.map { it.uriString })
                                    } else {
                                        Toast.makeText(context, resources.getString(R.string.toast_collage_max_8), Toast.LENGTH_SHORT).show()
                                    }
                                },
                            ),
                            OneUiMenuItem(
                                label = stringResource(R.string.action_stitch),
                                onClick = {
                                    if (isStitchEnabled) {
                                        onCreateStitch?.invoke(selectedMedia.map { it.uriString })
                                    } else {
                                        Toast.makeText(context, resources.getString(R.string.toast_stitch_range_2_10), Toast.LENGTH_SHORT).show()
                                    }
                                },
                            ),
                        ),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .recoilClickable(RecoilKind.Button, CircleShape) {
                            if (confirmDeleteEnabled) showMultiDeleteConfirmDialog = true else performTrash()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Delete),
                        contentDescription = stringResource(R.string.action_delete),
                        tint = c.negative,
                        modifier = Modifier.size(OneUiDimens.IconSize),
                    )
                }

                Box {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .recoilClickable(RecoilKind.Button, CircleShape) { moreMenuExpanded = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.MoreVert),
                            contentDescription = stringResource(R.string.cd_more),
                            tint = c.onSurface,
                            modifier = Modifier.size(OneUiDimens.IconSize),
                        )
                    }
                    OneUiPopupMenu(
                        expanded = moreMenuExpanded,
                        onDismissRequest = { moreMenuExpanded = false },
                        hazeState = hazeState,
                        items = listOf(
                            OneUiMenuItem(
                                label = stringResource(R.string.action_hide),
                                icon = OneUiIcons.painter(OneUiIcons.Lock),
                                onClick = {
                                    val urisSnapshot = selectedMedia.map { Uri.parse(it.uriString) }
                                    val activity = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
                                        .filterIsInstance<androidx.fragment.app.FragmentActivity>()
                                        .firstOrNull()
                                    if (activity != null && urisSnapshot.isNotEmpty()) {
                                        galleryViewModel.vaultAuthManager.authenticateForHide(
                                            activity = activity,
                                            itemCount = urisSnapshot.size,
                                            onAuthenticated = {
                                                galleryViewModel.hideMedia(urisSnapshot, lockAfter = true)
                                                selectedMediaIds = emptySet()
                                            },
                                            onRequirePinDialog = { pendingVaultHideAction = it },
                                        )
                                    }
                                },
                            ),
                        ),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PersonMediaTile(
    media: CoreMediaEntity,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onBoundsChanged: (String, androidx.compose.ui.geometry.Rect) -> Unit,
    onBoundsDisposed: (String) -> Unit,
    onClick: (androidx.compose.ui.geometry.Rect?) -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    var tileRect by remember(media.uriString) { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    DisposableEffect(media.uriString) {
        onDispose {
            onBoundsDisposed(media.uriString)
        }
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .background(c.surfaceContainer)
            .onGloballyPositioned { coords ->
                val rect = coords.boundsInWindow()
                if (rect.width > 0f && rect.height > 0f) {
                    tileRect = rect
                    onBoundsChanged(media.uriString, rect)
                }
            }
            .combinedClickable(
                onClick = { onClick(tileRect) },
                onLongClick = onLongClick,
            ),
    ) {
        AsyncImage(
            model = Uri.parse(media.uriString),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.30f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(c.accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Check),
                    contentDescription = stringResource(R.string.cd_selected),
                    tint = OneUiGray.G01,
                    modifier = Modifier.size(13.dp),
                )
            }
        } else if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.30f))
                    .border(1.5.dp, OneUiGray.G01.copy(alpha = 0.85f), CircleShape),
            )
        }

        if (media.isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_play_arrow), // ONEUI-FALLBACK: play_arrow
                    contentDescription = stringResource(R.string.cd_video),
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}
