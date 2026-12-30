@file:OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
)

package com.inferno.gallery.ui.people

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inferno.gallery.R
import com.inferno.gallery.data.db.PersonEntity
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiAction
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiDialog
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiHeroScaffold
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiMenuItem
import com.inferno.gallery.ui.oneui.OneUiPopupMenu
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiTextButton
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.oneUiGlass
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.oneui.rememberRecoilScale
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch

@Composable
fun PeopleScreen(
    onBack: () -> Unit,
    onPersonClick: (Long) -> Unit,
    onStartScan: () -> Unit,
    onNavigateToSettings: (() -> Unit)? = null,
    viewModel: PeopleViewModel = run {
        val context = androidx.compose.ui.platform.LocalContext.current
        var cur = context
        while (cur is android.content.ContextWrapper) {
            if (cur is androidx.lifecycle.ViewModelStoreOwner) break
            cur = cur.baseContext
        }
        androidx.lifecycle.viewmodel.compose.viewModel(
            viewModelStoreOwner = cur as androidx.lifecycle.ViewModelStoreOwner,
        )
    },
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    val context = LocalContext.current
    val requestNotificationPermission =
        com.inferno.gallery.ui.components.rememberNotificationPermissionRequest()
    val resources = androidx.compose.ui.platform.LocalResources.current
    val allPeople by viewModel.allPersons.collectAsState()
    val isInitialLoading by viewModel.isInitialLoading.collectAsState()
    val pendingSuggestions by viewModel.pendingMergeSuggestions.collectAsState()
    val faceProgressState by viewModel.faceProgress.collectAsState()
    val faceIndexWorkInfo by viewModel.faceIndexWorkInfo.collectAsState()
    val unindexedFacesCount by viewModel.unindexedFacesCount.collectAsState()
    val totalPhotosCount by viewModel.totalPhotosCount.collectAsState()
    val isUsingSiPeople by viewModel.isUsingSystemIntelligencePeople.collectAsState()

    val isWorkRunning = faceIndexWorkInfo?.state == androidx.work.WorkInfo.State.RUNNING
    val isWorkQueued = faceIndexWorkInfo?.state == androidx.work.WorkInfo.State.ENQUEUED
    val isWorkTerminal = faceIndexWorkInfo?.state == androidx.work.WorkInfo.State.FAILED ||
        faceIndexWorkInfo?.state == androidx.work.WorkInfo.State.CANCELLED ||
        faceIndexWorkInfo?.state == androidx.work.WorkInfo.State.SUCCEEDED
    val isScanningActive = !isUsingSiPeople && (isWorkRunning || (faceProgressState.isIndexing && !isWorkTerminal))
    val isScanQueued = !isUsingSiPeople && !isScanningActive && isWorkQueued
    val isScanning = isScanningActive || isScanQueued

    val scanTotal = if (isScanningActive && faceProgressState.total > 0) {
        faceProgressState.total
    } else {
        totalPhotosCount
    }
    val scanProcessed = if (isScanningActive && faceProgressState.total > 0) {
        faceProgressState.progress.coerceAtMost(scanTotal)
    } else {
        (totalPhotosCount - unindexedFacesCount).coerceAtLeast(0)
    }
    val scanPending = if (isScanningActive) {
        (scanTotal - scanProcessed).coerceAtLeast(0)
    } else {
        unindexedFacesCount.coerceAtLeast(0)
    }
    val scanProgressFloat = if (scanTotal > 0) (scanProcessed.toFloat() / scanTotal.toFloat()).coerceIn(0f, 1f) else 0f

    val isModelDownloaded by viewModel.isFaceModelDownloaded.collectAsState()
    val faceModelDownloadWorkInfo by viewModel.faceModelDownloadWorkInfo.collectAsState()
    val isDownloadingModel = !isUsingSiPeople && (
        faceModelDownloadWorkInfo?.state == androidx.work.WorkInfo.State.RUNNING ||
            faceModelDownloadWorkInfo?.state == androidx.work.WorkInfo.State.ENQUEUED
        )
    val modelDownloadProgress = faceModelDownloadWorkInfo?.progress?.getInt("progress", 0) ?: 0
    var wasDownloading by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isDownloadingModel, isModelDownloaded) {
        if (isDownloadingModel) {
            wasDownloading = true
        } else if (wasDownloading && isModelDownloaded) {
            wasDownloading = false
            onStartScan()
        }
    }

    var minPhotosThreshold by rememberSaveable { mutableIntStateOf(1) }
    var showFilterSheet by remember { mutableStateOf(false) }
    val isFindingMoreMatches by viewModel.isFindingMoreMatches.collectAsState()

    val displayPeople = remember(allPeople, minPhotosThreshold) {
        allPeople.filter { person ->
            person.faceCount > 0 && (
                minPhotosThreshold <= 1 ||
                    person.faceCount >= minPhotosThreshold ||
                    !person.name.isNullOrBlank() ||
                    person.isFavorite
                )
        }
    }

    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedIds by viewModel.selectedPersonIds.collectAsState()
    val isSelectionMode by viewModel.isSelectionMode.collectAsState()
    val ignoredFacesCount by viewModel.ignoredFacesCount.collectAsState()
    val allPersonsIncludingHidden by viewModel.allPersonsIncludingHidden.collectAsState()
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    var mergeDialogPair by remember { mutableStateOf<Pair<PersonEntity, PersonEntity>?>(null) }
    var batchMergeList by remember { mutableStateOf<List<PersonEntity>?>(null) }
    var namingPerson by remember { mutableStateOf<PersonEntity?>(null) }
    var collisionPair by remember { mutableStateOf<Pair<PersonEntity, PersonEntity>?>(null) }
    var showHideShowSheet by remember { mutableStateOf(false) }
    var showNotFaceConfirmDialog by remember { mutableStateOf(false) }
    var showResetIgnoredDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val isMergeCardDismissedByUser by viewModel.isMergeCardDismissed.collectAsState()

    val screenWidthDp = com.inferno.gallery.ui.utils.rememberScreenWidthDp()
    val savedGridCols by viewModel.peopleGridCellsCount.collectAsState()
    var gridCols by rememberSaveable(savedGridCols) { mutableIntStateOf(savedGridCols) }
    LaunchedEffect(savedGridCols) {
        gridCols = savedGridCols
    }
    val effectiveGridCols = remember(gridCols, screenWidthDp) {
        if (screenWidthDp >= 840) 7
        else com.inferno.gallery.ui.utils.ResponsiveLayoutHelper.adaptivePeopleGridColumns(gridCols, screenWidthDp)
    }
    val isTabletLayout = screenWidthDp >= 600
    val siInstalled = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(
                com.inferno.gallery.data.si.SystemIntelligenceClient.SI_PACKAGE,
                0,
            )
        }.isSuccess
    }
    val peopleColumnBoost = effectiveGridCols - gridCols
    var isPinching by remember { mutableStateOf(false) }
    val livePinchScaleAnim = remember { Animatable(1f) }
    val pinchScaleScope = rememberCoroutineScope()

    val hazeState = remember { HazeState() }
    val listState = rememberLazyListState()

    BackHandler(enabled = isSelectionMode) {
        viewModel.clearSelection()
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.updateSearchQuery("")
            viewModel.clearSelection()
        }
    }

    if (namingPerson != null) {
        val target = namingPerson!!
        NamePersonDialog(
            initialName = target.name,
            onDismissRequest = { namingPerson = null },
            onConfirm = { newName ->
                coroutineScope.launch {
                    val collision = viewModel.checkNameCollision(target.id, newName)
                    if (collision != null) {
                        collisionPair = Pair(target, collision)
                    } else {
                        viewModel.setPersonName(target.id, newName)
                    }
                    namingPerson = null
                }
            },
        )
    }

    if (collisionPair != null) {
        val (source, target) = collisionPair!!
        val targetName = target.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed)
        SamePersonCollisionDialog(
            existingPersonName = targetName,
            onDismissRequest = { collisionPair = null },
            onConfirmMerge = {
                viewModel.mergePersons(sourcePersonId = source.id, targetPersonId = target.id) { success ->
                    if (success) {
                        Toast.makeText(context, resources.getString(R.string.toast_merged_into, targetName), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, resources.getString(R.string.toast_merge_failed), Toast.LENGTH_SHORT).show()
                    }
                }
                collisionPair = null
            },
        )
    }

    if (mergeDialogPair != null) {
        val (p1, p2) = mergeDialogPair!!
        val (target, source) = if (!p1.name.isNullOrBlank() || p1.faceCount >= p2.faceCount) {
            Pair(p1, p2)
        } else {
            Pair(p2, p1)
        }
        val sourceName = source.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed)
        val targetName = target.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed)
        MergePersonDialog(
            sourceName = sourceName,
            targetName = targetName,
            onDismissRequest = { mergeDialogPair = null },
            onConfirm = {
                viewModel.mergePersons(sourcePersonId = source.id, targetPersonId = target.id) { success ->
                    if (success) {
                        Toast.makeText(context, resources.getString(R.string.toast_merged_into, targetName), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, resources.getString(R.string.toast_merge_failed), Toast.LENGTH_SHORT).show()
                    }
                }
                mergeDialogPair = null
            },
        )
    }

    if (batchMergeList != null) {
        val list = batchMergeList!!
        val target = list.firstOrNull { !it.name.isNullOrBlank() }
            ?: list.maxByOrNull { it.faceCount }
            ?: list[0]
        val sources = list.filter { it.id != target.id }
        val targetName = target.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed)

        BatchMergePersonDialog(
            selectedCount = list.size,
            targetName = targetName,
            onDismissRequest = { batchMergeList = null },
            onConfirm = {
                viewModel.mergeMultiplePersons(sourcePersonIds = sources.map { it.id }, targetPersonId = target.id) { success ->
                    if (success) {
                        Toast.makeText(context, resources.getString(R.string.toast_merged_into, targetName), Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, resources.getString(R.string.toast_merge_failed), Toast.LENGTH_SHORT).show()
                    }
                }
                batchMergeList = null
            },
        )
    }

    if (showFilterSheet) {
        FilterCountSheet(
            currentThreshold = minPhotosThreshold,
            allPeople = allPeople,
            onDismissRequest = { showFilterSheet = false },
            onApplyThreshold = { newThreshold ->
                minPhotosThreshold = newThreshold
            },
        )
    }

    if (showHideShowSheet) {
        HideShowFacesSheet(
            people = allPersonsIncludingHidden,
            onDismissRequest = { showHideShowSheet = false },
            onToggleVisibility = { personId, isHidden ->
                if (isHidden) viewModel.unhidePerson(personId)
                else viewModel.hidePerson(personId)
            },
        )
    }

    if (showNotFaceConfirmDialog && selectedIds.isNotEmpty()) {
        val idsSnapshot = selectedIds.toList()
        val count = idsSnapshot.size
        OneUiDialog(
            onDismissRequest = { showNotFaceConfirmDialog = false },
            title = if (count == 1) {
                stringResource(R.string.people_not_a_face_confirm_title_one)
            } else {
                stringResource(R.string.people_not_a_face_confirm_title_many, count)
            },
            buttons = {
                OneUiTextButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { showNotFaceConfirmDialog = false },
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.negative)
                        .recoilClickable(RecoilKind.Button, CircleShape) {
                            showNotFaceConfirmDialog = false
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.dismissPersonsAsNotFaces(idsSnapshot) { removed ->
                                if (removed > 0) {
                                    val msg = if (removed == 1) {
                                        resources.getString(R.string.people_removed_not_faces_toast_one)
                                    } else {
                                        resources.getString(R.string.people_removed_not_faces_toast_many, removed)
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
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

    if (showResetIgnoredDialog && ignoredFacesCount > 0) {
        val currentIgnoredCount = ignoredFacesCount
        OneUiDialog(
            onDismissRequest = { showResetIgnoredDialog = false },
            title = stringResource(R.string.people_reset_ignored_title),
            buttons = {
                OneUiTextButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { showResetIgnoredDialog = false },
                )
                OneUiAccentButton(
                    text = stringResource(R.string.people_reset_ignored_confirm),
                    onClick = {
                        showResetIgnoredDialog = false
                        viewModel.clearIgnoredFaces {
                            Toast.makeText(
                                context,
                                resources.getString(R.string.people_reset_ignored_toast),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )
            },
        ) {
            Text(
                text = stringResource(R.string.people_reset_ignored_body, currentIgnoredCount),
                style = OneUi.type.body.copy(fontFeatureSettings = "tnum"),
                color = c.onSurfaceVariant,
            )
        }
    }

    val heroTitle = when {
        isSelectionMode && selectedIds.isEmpty() -> stringResource(R.string.people_select_title)
        isSelectionMode -> stringResource(R.string.selected_count, selectedIds.size)
        else -> "People and pets"
    }
    val heroSubtitle = when {
        isSelectionMode -> null
        displayPeople.isNotEmpty() -> if (displayPeople.size == 1) {
            stringResource(R.string.people_count_one)
        } else {
            stringResource(R.string.people_count_many, displayPeople.size)
        }
        else -> null
    }

    val refreshIcon = OneUiIcons.painter(OneUiIcons.Refresh)
    val moreIcon = OneUiIcons.painter(OneUiIcons.MoreVert)
    val checkIcon = OneUiIcons.painter(OneUiIcons.Check)
    val heroActions = buildList {
        if (isSelectionMode) {
            if (displayPeople.isNotEmpty()) {
                val allSelected = displayPeople.all { selectedIds.contains(it.id) }
                add(
                    OneUiAction(
                        icon = checkIcon,
                        label = stringResource(
                            if (allSelected) R.string.action_deselect_all else R.string.action_select_all,
                        ),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (allSelected) viewModel.clearSelection()
                            else viewModel.selectPeople(displayPeople.map { it.id })
                        },
                    ),
                )
            }
        } else {
            if (isUsingSiPeople) {
                add(
                    OneUiAction(
                        icon = refreshIcon,
                        label = "Refresh",
                        onClick = { viewModel.refreshSiPeople() },
                    ),
                )
            }
            add(
                OneUiAction(
                    icon = moreIcon,
                    label = stringResource(R.string.cd_more_options),
                    onClick = { showMenu = true },
                ),
            )
        }
    }

    val peopleRows = remember(displayPeople, effectiveGridCols) {
        displayPeople.chunked(effectiveGridCols.coerceAtLeast(1))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .peopleGridPinchZoom(
                gridCellsCount = effectiveGridCols,
                onGridCountChange = { newCols ->
                    val clamped = (newCols - peopleColumnBoost).coerceIn(2, 5)
                    gridCols = clamped
                    viewModel.updatePeopleGridCellsCount(clamped)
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
        OneUiHeroScaffold(
            title = heroTitle,
            subtitle = heroSubtitle,
            actions = heroActions,
            upIcon = OneUiIcons.painter(OneUiIcons.GoToTop),
            hazeState = hazeState,
            listState = listState,
            compactHeader = isTabletLayout,
            navigationIcon = if (isTabletLayout) {
                {
                    Box(
                        modifier = Modifier
                            .size(OneUiDimens.ActionSlot)
                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                if (isSelectionMode) viewModel.clearSelection() else onBack()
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
                    Spacer(Modifier.width(4.dp))
                }
            } else {
                null
            },
        ) {
            if (isUsingSiPeople && !isSelectionMode) {
                item(key = "si_powered_chip") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.surface)
                                .border(1.dp, Color(0xFF8A5CFF).copy(alpha = 0.28f), CircleShape)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                painter = OneUiIcons.painter(OneUiIcons.SparkleAi),
                                contentDescription = null,
                                tint = c.accent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Powered by System Intelligence",
                                style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = c.onSurface,
                            )
                        }
                    }
                }
            }

            if (displayPeople.isNotEmpty() || searchQuery.isNotBlank()) {
                item(key = "people_search_bar") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .height(46.dp)
                            .clip(CircleShape)
                            .background(c.surface)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Search),
                            contentDescription = null,
                            tint = c.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.updateSearchQuery(it) },
                            singleLine = true,
                            textStyle = OneUi.type.body.copy(color = c.onSurface),
                            cursorBrush = SolidColor(c.accent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.people_search_by_name_hint),
                                            style = OneUi.type.body,
                                            color = c.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                        if (searchQuery.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .recoilClickable(RecoilKind.Button, CircleShape) {
                                        viewModel.updateSearchQuery("")
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = OneUiIcons.painter(OneUiIcons.Close),
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                    tint = c.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (pendingSuggestions.isNotEmpty() && !isSelectionMode && !isMergeCardDismissedByUser) {
                item(key = "merge_suggestions") {
                    MergeSuggestionHeroCard(
                        suggestions = pendingSuggestions,
                        onMerge = { suggestion -> viewModel.acceptMergeSuggestion(suggestion) },
                        onDismiss = { suggestion -> viewModel.dismissMergeSuggestion(suggestion) },
                        onCloseCard = { viewModel.setMergeCardDismissed(true) },
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }

            if (isFindingMoreMatches && !isSelectionMode) {
                item(key = "finding_matches") {
                    OneUiCardGroup(modifier = Modifier.padding(bottom = 10.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = c.accent,
                            )
                            Text(
                                text = stringResource(R.string.people_finding_more_matches),
                                style = OneUi.type.listSecondary,
                                color = c.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (isInitialLoading && displayPeople.isEmpty()) {
                item(key = "people_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(36.dp),
                            strokeWidth = 3.dp,
                            color = c.accent,
                        )
                    }
                }
            } else if (displayPeople.isEmpty() && isScanning) {
                item(key = "people_scanning") {
                    OneUiCardGroup(modifier = Modifier.padding(vertical = 12.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    if (isScanningActive) R.string.people_scanning_title else R.string.people_scan_scheduled_title,
                                ),
                                style = OneUi.type.sectionHeader,
                                color = c.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            val scanSub = if (isScanningActive) {
                                if (scanTotal > 0) {
                                    stringResource(R.string.people_scanning_sub_counts, scanProcessed, scanTotal, scanPending)
                                } else {
                                    stringResource(R.string.people_scanning_sub_idle)
                                }
                            } else {
                                stringResource(R.string.people_scan_scheduled_sub, scanPending)
                            }
                            Text(
                                text = scanSub,
                                style = OneUi.type.body,
                                color = c.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            LinearProgressIndicator(
                                progress = { scanProgressFloat },
                                modifier = Modifier
                                    .fillMaxWidth(0.8f)
                                    .height(6.dp),
                                color = c.accent,
                                trackColor = c.surfaceContainer,
                                strokeCap = StrokeCap.Round,
                            )
                            if (!isScanningActive) {
                                OneUiCapsuleButton(
                                    text = stringResource(R.string.ai_btn_scan_faces_now),
                                    onClick = {
                                        requestNotificationPermission()
                                        viewModel.startFaceIndexing(forceRescan = false)
                                    },
                                )
                            }
                        }
                    }
                }
            } else if (displayPeople.isEmpty() && searchQuery.isBlank() && !isScanning) {
                item(key = "people_empty") {
                    OneUiCardGroup(modifier = Modifier.padding(vertical = 12.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            when {
                                allPeople.isNotEmpty() && minPhotosThreshold > 1 -> {
                                    Text(
                                        text = stringResource(R.string.people_no_threshold_title, minPhotosThreshold),
                                        style = OneUi.type.sectionHeader,
                                        color = c.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = stringResource(R.string.people_no_threshold_sub, allPeople.size, minPhotosThreshold),
                                        style = OneUi.type.body,
                                        color = c.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    OneUiCapsuleButton(
                                        text = stringResource(R.string.people_show_all_faces, allPeople.size),
                                        onClick = { minPhotosThreshold = 1 },
                                    )
                                }
                                !isUsingSiPeople && siInstalled -> {
                                    Icon(
                                        painter = OneUiIcons.painter(OneUiIcons.SparkleAi),
                                        contentDescription = null,
                                        tint = c.accent,
                                        modifier = Modifier.size(44.dp),
                                    )
                                    Text(
                                        text = "Connect System Intelligence",
                                        style = OneUi.type.sectionHeader,
                                        color = c.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "Approve Open Gallery in System Intelligence Connected Apps to show all your named people and pets instantly.",
                                        style = OneUi.type.body,
                                        color = c.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    OneUiAccentButton(
                                        text = "Open System Intelligence",
                                        onClick = {
                                            com.inferno.gallery.data.si.SystemIntelligenceClient.openSystemIntelligenceSettings(context)
                                        },
                                    )
                                    OneUiTextButton(
                                        text = "Refresh",
                                        onClick = { viewModel.refreshSiPeople() },
                                    )
                                }
                                !isUsingSiPeople && !isModelDownloaded -> {
                                    if (isDownloadingModel) {
                                        Text(
                                            text = stringResource(R.string.people_downloading_model_title),
                                            style = OneUi.type.sectionHeader,
                                            color = c.onSurface,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text(
                                            text = "$modelDownloadProgress%",
                                            style = OneUi.type.chip,
                                            color = c.accent,
                                        )
                                        OneUiTextButton(
                                            text = stringResource(R.string.action_cancel),
                                            onClick = { viewModel.cancelFaceModelDownload() },
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.people_model_required_title),
                                            style = OneUi.type.sectionHeader,
                                            color = c.onSurface,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text(
                                            text = stringResource(R.string.people_model_required_sub),
                                            style = OneUi.type.body,
                                            color = c.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                        OneUiAccentButton(
                                            text = stringResource(R.string.onboarding_face_download_btn),
                                            onClick = { viewModel.startFaceModelDownload() },
                                        )
                                        if (onNavigateToSettings != null) {
                                            OneUiTextButton(
                                                text = stringResource(R.string.people_download_in_settings),
                                                onClick = onNavigateToSettings,
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    Icon(
                                        painter = OneUiIcons.painter(OneUiIcons.People),
                                        contentDescription = null,
                                        tint = c.accent,
                                        modifier = Modifier.size(48.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.people_empty_title),
                                        style = OneUi.type.sectionHeader,
                                        color = c.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = stringResource(R.string.people_empty_sub),
                                        style = OneUi.type.body,
                                        color = c.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                    )
                                    if (isUsingSiPeople) {
                                        OneUiCapsuleButton(
                                            text = "Refresh",
                                            onClick = { viewModel.refreshSiPeople() },
                                        )
                                    } else {
                                        OneUiCapsuleButton(
                                            text = stringResource(R.string.ai_btn_scan_faces_now),
                                            onClick = {
                                                requestNotificationPermission()
                                                onStartScan()
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val (_, colGapF) = computePersonGridSpacingDp(effectiveGridCols)
                val colGap = colGapF.dp
                items(
                    items = peopleRows,
                    key = { row -> "people_row_${row.first().id}" },
                ) { rowPeople ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = colGap)
                            .graphicsLayer {
                                scaleX = livePinchScaleAnim.value
                                scaleY = livePinchScaleAnim.value
                                transformOrigin = TransformOrigin.Center
                            },
                        horizontalArrangement = Arrangement.spacedBy(colGap),
                    ) {
                        rowPeople.forEach { person ->
                            val isSelected = selectedIds.contains(person.id)
                            PersonGridCard(
                                person = person,
                                gridCols = effectiveGridCols,
                                isSelected = isSelected,
                                isSelectionMode = isSelectionMode,
                                onClick = {
                                    if (isSelectionMode) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.toggleSelectPerson(person.id)
                                    } else {
                                        onPersonClick(person.id)
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.toggleSelectPerson(person.id)
                                },
                                onAddName = { namingPerson = person },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(effectiveGridCols - rowPeople.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Top-Start floating glass back / cancel-selection button (phone hero layout; tablet uses inline toolbar back)
        if (!isTabletLayout) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(top = OneUiDimens.TopPillTopOffset, start = OneUiDimens.TopPillEndMargin)
                    .size(OneUiDimens.TopPillHeight)
                    .oneUiGlass(hazeState, CircleShape)
                    .recoilClickable(RecoilKind.Button, CircleShape) {
                        if (isSelectionMode) viewModel.clearSelection() else onBack()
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
        }

        // Overflow menu anchored top-end
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = OneUiDimens.TopPillTopOffset + OneUiDimens.TopPillHeight + 4.dp, end = OneUiDimens.TopPillEndMargin),
        ) {
            val selectIcon = OneUiIcons.painter(OneUiIcons.Check)
            val filterIcon = OneUiIcons.painter(OneUiIcons.Filter)
            val peopleIcon = OneUiIcons.painter(OneUiIcons.People)
            val refreshMenuIcon = OneUiIcons.painter(OneUiIcons.Refresh)
            val menuItems = buildList {
                if (displayPeople.isNotEmpty()) {
                    add(
                        OneUiMenuItem(
                            label = stringResource(R.string.people_select_action),
                            icon = selectIcon,
                            onClick = { viewModel.enterSelectionMode() },
                        ),
                    )
                }
                if (pendingSuggestions.isNotEmpty()) {
                    add(
                        OneUiMenuItem(
                            label = if (isMergeCardDismissedByUser) {
                                stringResource(R.string.people_menu_show_suggestions, pendingSuggestions.size)
                            } else {
                                stringResource(R.string.people_menu_hide_suggestions)
                            },
                            icon = peopleIcon,
                            onClick = { viewModel.setMergeCardDismissed(!isMergeCardDismissedByUser) },
                        ),
                    )
                }
                if (!isUsingSiPeople) {
                    add(
                        OneUiMenuItem(
                            label = stringResource(R.string.people_find_more_matches),
                            icon = refreshMenuIcon,
                            enabled = !isFindingMoreMatches,
                            onClick = {
                                viewModel.findMoreMergeSuggestions { addedCount ->
                                    val message = if (addedCount > 0) {
                                        resources.getString(R.string.people_more_matches_found, addedCount)
                                    } else {
                                        resources.getString(R.string.people_no_more_matches)
                                    }
                                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                }
                            },
                        ),
                    )
                }
                add(
                    OneUiMenuItem(
                        label = if (minPhotosThreshold > 1) {
                            stringResource(R.string.people_filter_count_active, minPhotosThreshold)
                        } else {
                            stringResource(R.string.people_filter_count)
                        },
                        icon = filterIcon,
                        onClick = { showFilterSheet = true },
                    ),
                )
                add(
                    OneUiMenuItem(
                        label = stringResource(R.string.people_hide_show_faces),
                        icon = peopleIcon,
                        onClick = { showHideShowSheet = true },
                    ),
                )
                if (ignoredFacesCount > 0 && !isUsingSiPeople) {
                    add(
                        OneUiMenuItem(
                            label = stringResource(R.string.people_reset_ignored_menu, ignoredFacesCount),
                            icon = refreshMenuIcon,
                            onClick = { showResetIgnoredDialog = true },
                        ),
                    )
                }
            }
            OneUiPopupMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                items = menuItems,
                hazeState = hazeState,
            )
        }

        // Floating glass multi-select action pill
        val selectedPeopleList = remember(displayPeople, selectedIds) {
            displayPeople.filter { selectedIds.contains(it.id) }
        }
        AnimatedVisibility(
            visible = isSelectionMode && selectedPeopleList.isNotEmpty(),
            enter = slideInVertically(tween(OneUiDuration.Default, easing = OneUiEasing.Default)) { it } +
                fadeIn(tween(OneUiDuration.Short)),
            exit = slideOutVertically(tween(OneUiDuration.PopupExit, easing = OneUiEasing.Exit)) { it } +
                fadeOut(tween(OneUiDuration.Short)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 12.dp),
        ) {
            val canMerge = selectedPeopleList.size >= 2
            val anyNotFav = selectedPeopleList.any { !it.isFavorite }

            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .oneUiGlass(hazeState, CircleShape)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PeopleSelectionDockAction(
                    iconRes = R.drawable.ic_ms_merge,
                    label = stringResource(R.string.people_merge_action),
                    enabled = canMerge,
                    tint = if (canMerge) c.accent else c.onSurfaceVariant.copy(alpha = 0.4f),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (selectedPeopleList.size == 2) {
                            mergeDialogPair = Pair(selectedPeopleList[0], selectedPeopleList[1])
                        } else if (selectedPeopleList.size > 2) {
                            batchMergeList = selectedPeopleList
                        }
                    },
                    modifier = Modifier.weight(1f),
                )

                PeopleSelectionDockAction(
                    iconRes = if (anyNotFav) R.drawable.ic_ms_star else R.drawable.ic_ms_star_filled,
                    label = stringResource(
                        if (anyNotFav) R.string.people_favorite_action else R.string.people_unfavorite_action,
                    ),
                    tint = if (!anyNotFav) c.accent else c.onSurface,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedPeopleList.forEach { p ->
                            if (p.isFavorite != anyNotFav) {
                                viewModel.toggleFavorite(p)
                            }
                        }
                        viewModel.clearSelection()
                    },
                    modifier = Modifier.weight(1f),
                )

                PeopleSelectionDockAction(
                    iconRes = R.drawable.ic_ms_visibility_off,
                    label = stringResource(R.string.people_hide_action),
                    tint = c.onSurface,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedIds.forEach { viewModel.hidePerson(it) }
                        viewModel.clearSelection()
                    },
                    modifier = Modifier.weight(1f),
                )

                if (!isUsingSiPeople) {
                    PeopleSelectionDockAction(
                        iconRes = R.drawable.ic_ms_delete,
                        label = stringResource(R.string.people_not_a_face),
                        tint = c.negative,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showNotFaceConfirmDialog = true
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PeopleSelectionDockAction(
    iconRes: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Column(
        modifier = modifier
            .clip(CircleShape)
            .recoilClickable(RecoilKind.Button, CircleShape, enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(iconRes), // ONEUI-FALLBACK: people_dock
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = OneUi.type.navLabel.copy(fontWeight = FontWeight.Medium),
            color = tint,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PersonGridCard(
    person: PersonEntity,
    gridCols: Int,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAddName: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    val cardShape = RoundedCornerShape(20.dp)
    val interactionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is androidx.compose.foundation.interaction.PressInteraction.Press -> isPressed = true
                is androidx.compose.foundation.interaction.PressInteraction.Release,
                is androidx.compose.foundation.interaction.PressInteraction.Cancel,
                -> isPressed = false
            }
        }
    }
    val recoilScale = rememberRecoilScale(pressed = isPressed, kind = RecoilKind.Card)
    val selectedScale by animateFloatAsState(
        targetValue = if (isSelected) 0.95f else 1f,
        animationSpec = tween(OneUiDuration.Short, easing = OneUiEasing.Default),
        label = "personCardScale",
    )

    Box(
        modifier = modifier
            .aspectRatio(86f / 104f)
            .graphicsLayer {
                val combined = recoilScale * selectedScale
                scaleX = combined
                scaleY = combined
            }
            .clip(cardShape)
            .background(c.surfaceContainer)
            .then(
                if (isSelected) Modifier.border(BorderStroke(2.5.dp, c.accent), cardShape)
                else Modifier,
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        PersonAvatarImage(
            coverCropPath = person.coverCropPath,
            personName = person.name,
            contentDescription = person.name ?: stringResource(R.string.person_fallback),
            fallbackIconSize = if (gridCols <= 3) 34.dp else 26.dp,
            requestSizePx = 320,
        )

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.24f)),
            )
        }

        // Soft bottom scrim + centered name & count (Samsung Gallery portrait card style)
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
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!person.name.isNullOrBlank()) {
                    Text(
                        text = person.name,
                        style = OneUi.type.caption.copy(
                            fontSize = if (gridCols <= 3) 13.sp else 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = OneUiGray.G01,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                            .clickable {
                                if (isSelectionMode) onClick() else onAddName()
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.people_name_short),
                            style = OneUi.type.navLabel.copy(fontWeight = FontWeight.SemiBold),
                            color = OneUiGray.G01,
                            maxLines = 1,
                        )
                    }
                }
                PersonPhotoCountText(
                    count = person.faceCount,
                    baseFontSizeSp = initialPhotoCountFontSp(gridCols),
                    color = OneUiGray.G01.copy(alpha = 0.82f),
                )
            }
        }

        // Top-end favorite star badge
        if (person.isFavorite && !isSelectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.CollectionsFilled),
                    contentDescription = stringResource(R.string.cd_favorite),
                    tint = c.accent,
                    modifier = Modifier.size(13.dp),
                )
            }
        }

        // Top-end selection check badge
        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) c.accent else Color.Black.copy(alpha = 0.4f))
                    .border(1.5.dp, OneUiGray.G01, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Check),
                        contentDescription = stringResource(R.string.cd_selected),
                        tint = OneUiGray.G01,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

/**
 * Smooth two-finger pinch-to-zoom gesture detector for People grid.
 */
internal fun Modifier.peopleGridPinchZoom(
    gridCellsCount: Int,
    onGridCountChange: (Int) -> Unit,
    isSelectionMode: Boolean,
    haptic: HapticFeedback,
    onPinchScaleChange: (scale: Float) -> Unit,
    onPinchEnd: () -> Unit,
): Modifier = composed {
    val currentGridCount by rememberUpdatedState(gridCellsCount)
    val currentOnGridCountChange by rememberUpdatedState(onGridCountChange)
    val currentIsSelectionMode by rememberUpdatedState(isSelectionMode)
    val currentOnPinchScaleChange by rememberUpdatedState(onPinchScaleChange)
    val currentOnPinchEnd by rememberUpdatedState(onPinchEnd)

    Modifier.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)

            if (currentIsSelectionMode) return@awaitEachGesture

            var pinchActive = false
            var accumulatedScale = 1.0f
            var lastChangeTime = 0L

            try {
                do {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val pressedChanges = event.changes.filter { it.pressed }

                    if (pressedChanges.size >= 2) {
                        pinchActive = true
                        event.changes.forEach { it.consume() }

                        val p1 = pressedChanges[0]
                        val p2 = pressedChanges[1]

                        if (p1.previousPressed && p2.previousPressed) {
                            val currDist = kotlin.math.hypot(p1.position.x - p2.position.x, p1.position.y - p2.position.y)
                            val prevDist = kotlin.math.hypot(p1.previousPosition.x - p2.previousPosition.x, p1.previousPosition.y - p2.previousPosition.y)

                            if (prevDist > 1f && currDist > 1f) {
                                val zoomDelta = currDist / prevDist
                                if (zoomDelta in 0.6f..1.6f) {
                                    accumulatedScale *= zoomDelta
                                    currentOnPinchScaleChange(accumulatedScale)

                                    val now = System.currentTimeMillis()
                                    if (accumulatedScale >= 1.15f && now - lastChangeTime > 240L) {
                                        val currentCols = currentGridCount
                                        if (currentCols > 2) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            currentOnGridCountChange(currentCols - 1)
                                            lastChangeTime = now
                                            accumulatedScale = 1.0f
                                            currentOnPinchScaleChange(1.0f)
                                        }
                                    } else if (accumulatedScale <= 0.85f && now - lastChangeTime > 240L) {
                                        val currentCols = currentGridCount
                                        if (currentCols < 5) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            currentOnGridCountChange(currentCols + 1)
                                            lastChangeTime = now
                                            accumulatedScale = 1.0f
                                            currentOnPinchScaleChange(1.0f)
                                        }
                                    }
                                }
                            }
                        }
                    } else if (pinchActive) {
                        event.changes.forEach { it.consume() }
                    }
                } while (event.changes.any { it.pressed })
            } finally {
                if (pinchActive) {
                    currentOnPinchEnd()
                }
            }
        }
    }
}

@Composable
private fun FilterCountSheet(
    currentThreshold: Int,
    allPeople: List<PersonEntity>,
    onDismissRequest: () -> Unit,
    onApplyThreshold: (Int) -> Unit,
) {
    val c = OneUi.colors
    val presets = listOf(1, 2, 3, 5, 10)
    var tempThreshold by remember { mutableIntStateOf(currentThreshold) }
    val matchedCount = remember(allPeople, tempThreshold) {
        allPeople.count {
            it.faceCount > 0 && (
                tempThreshold <= 1 ||
                    it.faceCount >= tempThreshold ||
                    !it.name.isNullOrBlank() ||
                    it.isFavorite
                )
        }
    }
    val hiddenCount = (allPeople.size - matchedCount).coerceAtLeast(0)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = c.background,
        dragHandle = { OneUiSheetHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.people_filter_sheet_title),
                        style = OneUi.type.subpageTitle,
                        color = c.onSurface,
                    )
                    Text(
                        text = if (tempThreshold <= 1) {
                            stringResource(R.string.people_filter_showing_all, allPeople.size)
                        } else {
                            stringResource(R.string.people_filter_showing_matched, matchedCount, hiddenCount)
                        },
                        style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                        color = c.onSurfaceVariant,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainer)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onDismissRequest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Close),
                        contentDescription = stringResource(R.string.cd_close),
                        tint = c.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { preset ->
                    val selected = tempThreshold == preset
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(if (selected) c.accent else c.surface)
                            .recoilClickable(RecoilKind.Button, CircleShape) { tempThreshold = preset },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (preset == 1) {
                                stringResource(R.string.people_filter_preset_all)
                            } else {
                                stringResource(R.string.people_filter_preset_n, preset)
                            },
                            style = OneUi.type.chip.copy(fontFeatureSettings = "tnum"),
                            color = if (selected) OneUiGray.G01 else c.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.people_filter_named_hint),
                style = OneUi.type.listSecondary,
                color = c.onSurfaceVariant,
            )

            OneUiAccentButton(
                text = if (tempThreshold <= 1) {
                    stringResource(R.string.people_show_all_faces, allPeople.size)
                } else {
                    stringResource(R.string.people_filter_apply_n, tempThreshold, matchedCount)
                },
                onClick = {
                    onApplyThreshold(tempThreshold)
                    onDismissRequest()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
