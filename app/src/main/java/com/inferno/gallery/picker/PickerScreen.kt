package com.inferno.gallery.picker

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.inferno.gallery.R
import com.inferno.gallery.data.ExcludedFolderMatcher
import com.inferno.gallery.data.ExcludedPathRule
import com.inferno.gallery.data.LocalMediaRepository
import com.inferno.gallery.data.MediaUriUtils
import com.inferno.gallery.data.SettingsRepository
import com.inferno.gallery.data.db.DatabaseProvider
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiBottomEdgeVeil
import com.inferno.gallery.ui.oneui.OneUiChip
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiTopEdgeVeil
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.oneUiGlass
import com.inferno.gallery.ui.oneui.recoilClickable
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class PickerMediaItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val bucketName: String,
    val isVideo: Boolean,
    val durationMs: Long?,
    val path: String = "",
)

internal fun filterPickerMediaItems(
    items: List<PickerMediaItem>,
    mimeType: String,
    filterIndex: Int,
    excludedFolders: Set<String>,
    vaultOriginalUris: Set<String>,
    vaultOriginalPaths: Set<String>,
    excludedPaths: List<ExcludedPathRule> = emptyList(),
): List<PickerMediaItem> {
    val isVideoOnly = mimeType.startsWith("video/", ignoreCase = true)
    val isImageOnly = mimeType.startsWith("image/", ignoreCase = true)
    return items.filter { item ->
        if (item.bucketName == "Trash") return@filter false
        if (item.bucketName in excludedFolders) return@filter false
        if (ExcludedFolderMatcher.matchesFilePath(item.path, excludedPaths)) return@filter false
        val uriStr = item.uri.toString()
        val normUri = MediaUriUtils.normalizeUriString(uriStr)
        if (uriStr in vaultOriginalUris || normUri in vaultOriginalUris) return@filter false
        if (item.path.isNotBlank() && item.path in vaultOriginalPaths) return@filter false
        when {
            isVideoOnly -> item.isVideo
            isImageOnly -> !item.isVideo
            filterIndex == 1 -> !item.isVideo
            filterIndex == 2 -> item.isVideo
            else -> true
        }
    }
}

@Composable
fun PickerScreen(
    allowMultiple: Boolean,
    mimeType: String,
    onMediaSelected: (List<Uri>) -> Unit,
    onCancel: () -> Unit,
) {
    BackHandler(onBack = onCancel)

    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val database = remember { DatabaseProvider.getDatabase(context) }
    val settingsRepository = remember { SettingsRepository.getInstance(context) }
    val hazeState = remember { HazeState() }
    val c = OneUi.colors

    val allMedia by remember { database.mediaDao().observeAllMedia() }.collectAsState(initial = emptyList())
    val vaultItems by remember { database.vaultDao().observeAll() }.collectAsState(initial = emptyList())
    val excludedFolders by remember { settingsRepository.excludedFoldersFlow }.collectAsState(initial = emptySet())
    val isVideoOnly = mimeType.startsWith("video/", ignoreCase = true)
    val isImageOnly = mimeType.startsWith("image/", ignoreCase = true)
    val selectedUris = remember { mutableStateListOf<Uri>() }

    var directMediaStoreItems by remember { mutableStateOf<List<PickerMediaItem>>(emptyList()) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val repo = LocalMediaRepository(context.contentResolver)
            val items = repo.getImagesListForSync()
            directMediaStoreItems = items.map {
                PickerMediaItem(
                    id = it.id,
                    uri = it.uri,
                    name = it.name,
                    bucketName = it.bucketName,
                    isVideo = it.isVideo,
                    durationMs = it.durationMs,
                    path = it.path,
                )
            }
        }
    }

    var filterIndex by remember { mutableIntStateOf(0) }

    val vaultOriginalUris = remember(vaultItems) {
        buildSet(vaultItems.size * 2) {
            for (v in vaultItems) {
                if (v.originalUri.isNotBlank()) {
                    add(v.originalUri)
                    add(MediaUriUtils.normalizeUriString(v.originalUri))
                }
            }
        }
    }
    val vaultOriginalPaths = remember(vaultItems) {
        vaultItems.mapNotNull { it.originalPath.takeIf { p -> p.isNotBlank() } }.toSet()
    }

    val sourceItems = remember(allMedia, directMediaStoreItems) {
        if (allMedia.isNotEmpty()) {
            allMedia.map {
                PickerMediaItem(
                    id = it.id,
                    uri = Uri.parse(it.uriString),
                    name = it.name,
                    bucketName = it.bucketName,
                    isVideo = it.isVideo,
                    durationMs = it.durationMs,
                    path = it.filePath,
                )
            }
        } else {
            directMediaStoreItems
        }
    }

    val excludedPathRules by remember { settingsRepository.excludedPathRulesFlow }.collectAsState(initial = emptyList())
    val filteredMedia = remember(sourceItems, mimeType, filterIndex, excludedFolders, excludedPathRules, vaultOriginalUris, vaultOriginalPaths) {
        filterPickerMediaItems(
            items = sourceItems,
            mimeType = mimeType,
            filterIndex = filterIndex,
            excludedFolders = excludedFolders,
            vaultOriginalUris = vaultOriginalUris,
            vaultOriginalPaths = vaultOriginalPaths,
            excludedPaths = excludedPathRules,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background),
    ) {
        // Full-bleed scrolling picker grid
        Column(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(hazeState)
                .statusBarsPadding(),
        ) {
            // 64dp One UI sub-page header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(OneUiDimens.ToolbarHeight)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(OneUiDimens.ActionSlot)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onCancel),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Close),
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = c.onSurface,
                        modifier = Modifier.size(OneUiDimens.IconSize),
                    )
                }

                Spacer(Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (allowMultiple) stringResource(R.string.picker_select_media) else stringResource(R.string.picker_choose_item),
                        style = OneUi.type.subpageTitle,
                        color = c.onSurface,
                    )
                    if (allowMultiple) {
                        Text(
                            text = stringResource(R.string.selected_count, selectedUris.size),
                            style = OneUi.type.listSecondary,
                            color = c.onSurfaceVariant,
                        )
                    }
                }
            }

            // One UI segmented capsule filter chips
            if (!isVideoOnly && !isImageOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OneUiChip(
                        text = stringResource(R.string.picker_tab_all),
                        selected = filterIndex == 0,
                        onClick = { filterIndex = 0 },
                    )
                    OneUiChip(
                        text = stringResource(R.string.nav_photos),
                        selected = filterIndex == 1,
                        onClick = { filterIndex = 1 },
                    )
                    OneUiChip(
                        text = stringResource(R.string.album_videos),
                        selected = filterIndex == 2,
                        onClick = { filterIndex = 2 },
                    )
                }
            }

            // Edge-to-edge photo grid
            if (filteredMedia.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.picker_no_media),
                        style = OneUi.type.body,
                        color = c.onSurfaceVariant,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 100.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 108.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(filteredMedia, key = { it.id }) { item ->
                        val isSelected = selectedUris.contains(item.uri)
                        PickerGridTile(
                            item = item,
                            isSelected = isSelected,
                            allowMultiple = allowMultiple,
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (allowMultiple) {
                                    if (isSelected) selectedUris.remove(item.uri)
                                    else selectedUris.add(item.uri)
                                } else {
                                    onMediaSelected(listOf(item.uri))
                                }
                            },
                        )
                    }
                }
            }
        }

        // Progressive edge veils
        OneUiTopEdgeVeil(hazeState = hazeState, modifier = Modifier.align(Alignment.TopCenter))
        if (allowMultiple && selectedUris.isNotEmpty()) {
            OneUiBottomEdgeVeil(hazeState = hazeState, modifier = Modifier.align(Alignment.BottomCenter))
        }

        // Floating One UI glass confirmation capsule
        AnimatedVisibility(
            visible = allowMultiple && selectedUris.isNotEmpty(),
            enter = slideInVertically(tween(OneUiDuration.PopEnter, easing = OneUiEasing.Default)) { it } +
                fadeIn(tween(OneUiDuration.PopupAlpha, easing = LinearEasing)),
            exit = slideOutVertically(tween(OneUiDuration.PopupExit, easing = OneUiEasing.Exit)) { it } +
                fadeOut(tween(OneUiDuration.Short, easing = LinearEasing)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = OneUiDimens.BottomNavOffset, start = 16.dp, end = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .height(OneUiDimens.BottomNavHeight)
                    .oneUiGlass(hazeState, CircleShape)
                    .padding(start = 20.dp, end = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.selected_count, selectedUris.size),
                    style = OneUi.type.listPrimary.copy(fontWeight = FontWeight.SemiBold),
                    color = c.onSurface,
                )

                OneUiAccentButton(
                    text = stringResource(R.string.action_done),
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        onMediaSelected(selectedUris.toList())
                    },
                )
            }
        }
    }
}

@Composable
private fun PickerGridTile(
    item: PickerMediaItem,
    isSelected: Boolean,
    allowMultiple: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val c = OneUi.colors

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(c.surfaceContainer)
            .recoilClickable(RecoilKind.Card, RectangleShape, onClick = onClick),
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(item.uri)
                .size(384, 384)
                .crossfade(false)
                .build(),
            contentDescription = item.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(c.accent.copy(alpha = 0.22f))
                    .border(2.dp, c.accent, RectangleShape),
            )
        }

        // Bottom-left dark video duration badge
        if (item.isVideo) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp)
                    .clip(OneUiShapes.Mini)
                    .background(Color.Black.copy(alpha = 0.56f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Video),
                    contentDescription = stringResource(R.string.cd_video),
                    tint = Color.White,
                    modifier = Modifier.size(11.dp),
                )
                if (item.durationMs != null && item.durationMs > 0L) {
                    Text(
                        text = formatDuration(item.durationMs),
                        style = OneUi.type.navLabel.copy(fontSize = 10.sp, fontWeight = FontWeight.Medium),
                        color = OneUiGray.G01,
                    )
                }
            }
        }

        // Multi-select circular check indicator
        if (allowMultiple) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .then(
                        if (isSelected) {
                            Modifier.background(c.accent, CircleShape)
                        } else {
                            Modifier
                                .background(Color.Black.copy(alpha = 0.30f), CircleShape)
                                .border(1.5.dp, OneUiGray.G01.copy(alpha = 0.85f), CircleShape)
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Check),
                        contentDescription = stringResource(R.string.cd_selected),
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
