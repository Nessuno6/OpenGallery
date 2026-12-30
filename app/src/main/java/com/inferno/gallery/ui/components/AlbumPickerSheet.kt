// Samsung One UI 9 Album Picker bottom sheet (28dp panel, 26dp flat card groups, recoil rows).
package com.inferno.gallery.ui.components

import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.inferno.gallery.R
import com.inferno.gallery.ui.AlbumBucket
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiDialog
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiTextButton
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.theme.ShapeEdgeTop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumPickerSheet(
    title: String,
    itemCount: Int,
    albums: List<AlbumBucket>,
    showPrivateSpaceOption: Boolean = false,
    confirmPathButtonText: String,
    onDismissRequest: () -> Unit,
    onSelectAlbum: (String) -> Unit,
    onSelectPath: (String) -> Unit,
    onSelectPrivateSpace: (() -> Unit)? = null,
) {
    val c = OneUi.colors
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        shape = ShapeEdgeTop,
        containerColor = c.background,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(width = 32.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(c.onSurfaceVariant.copy(alpha = 0.35f), CircleShape)
            )
        },
    ) {
        var isBrowsingStorage by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (!isBrowsingStorage) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .padding(horizontal = OneUiDimens.PageMargin)
                        .padding(bottom = 20.dp),
                ) {
                    Text(
                        text = title,
                        style = OneUi.type.toolbarTitle,
                        color = c.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                    val pickerItemText = if (itemCount == 1) {
                        stringResource(R.string.media_count_single, 1)
                    } else {
                        stringResource(R.string.media_count_multiple, itemCount)
                    }
                    val pickerAlbumText = if (albums.size == 1) {
                        stringResource(R.string.album_count_one)
                    } else {
                        stringResource(R.string.album_count_many, albums.size)
                    }
                    Text(
                        text = stringResource(R.string.album_picker_subtitle, pickerItemText, pickerAlbumText),
                        style = OneUi.type.listSecondary,
                        color = c.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    )

                    Spacer(Modifier.height(10.dp))

                    // One UI tonal capsule button to browse storage tree
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(c.surfaceContainer, CircleShape)
                            .recoilClickable(RecoilKind.Button, CircleShape) { isBrowsingStorage = true }
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Albums),
                            contentDescription = null,
                            tint = c.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.album_picker_browse_other),
                            style = OneUi.type.button,
                            color = c.onSurface,
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    OneUiCardGroup {
                        LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                            if (showPrivateSpaceOption && onSelectPrivateSpace != null) {
                                item(key = "private-space") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .recoilClickable(RecoilKind.List, RectangleShape) { onSelectPrivateSpace() }
                                            .padding(horizontal = 20.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(OneUiShapes.Thumb)
                                                .background(c.surfaceContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                painter = OneUiIcons.painter(OneUiIcons.Lock),
                                                contentDescription = null,
                                                tint = c.accent,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.album_vault),
                                                style = OneUi.type.listPrimary,
                                                color = c.onSurface,
                                            )
                                            Text(
                                                text = stringResource(R.string.vault_picker_sub),
                                                style = OneUi.type.listSecondary,
                                                color = c.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    if (albums.isNotEmpty()) {
                                        HorizontalDivider(
                                            color = c.divider,
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                        )
                                    }
                                }
                            }

                            items(albums.size) { index ->
                                val album = albums[index]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .recoilClickable(RecoilKind.List, RectangleShape) {
                                            if (album.directoryPath.isNotEmpty()) {
                                                onSelectPath(album.directoryPath)
                                            } else {
                                                onSelectAlbum(album.bucketName)
                                            }
                                        }
                                        .padding(horizontal = 20.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    AsyncImage(
                                        model = album.coverUri,
                                        contentDescription = album.bucketName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(OneUiShapes.Thumb),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = album.bucketName,
                                            style = OneUi.type.listPrimary,
                                            color = c.onSurface,
                                        )
                                        val countLabel = if (album.itemCount == 1) {
                                            stringResource(R.string.media_count_single, 1)
                                        } else {
                                            stringResource(R.string.media_count_multiple, album.itemCount)
                                        }
                                        val subtitleText = if (!album.parentLabel.isNullOrBlank()) {
                                            "${album.parentLabel} • $countLabel"
                                        } else {
                                            countLabel
                                        }
                                        Text(
                                            text = subtitleText,
                                            style = OneUi.type.listSecondary,
                                            color = c.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (index < albums.size - 1) {
                                    HorizontalDivider(
                                        color = c.divider,
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Storage Folder Tree Browser
                Column(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .padding(horizontal = OneUiDimens.PageMargin)
                        .padding(bottom = 20.dp),
                ) {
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
                        OneUiDialog(
                            onDismissRequest = {
                                showCreateFolderDialog = false
                                newFolderName = ""
                            },
                            title = stringResource(R.string.dialog_create_folder_title),
                            buttons = {
                                OneUiTextButton(
                                    text = stringResource(R.string.action_cancel),
                                    onClick = {
                                        showCreateFolderDialog = false
                                        newFolderName = ""
                                    },
                                )
                                OneUiTextButton(
                                    text = stringResource(R.string.action_create),
                                    enabled = newFolderName.isNotBlank(),
                                    onClick = {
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
                                )
                            },
                        ) {
                            OutlinedTextField(
                                value = newFolderName,
                                onValueChange = { newFolderName = it },
                                label = { Text(stringResource(R.string.dialog_folder_name_label), style = OneUi.type.listSecondary) },
                                singleLine = true,
                                textStyle = OneUi.type.listPrimary.copy(color = c.onSurface),
                                shape = OneUiShapes.TileSmall,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = c.surfaceContainer,
                                    unfocusedContainerColor = c.surfaceContainer,
                                    focusedBorderColor = c.accent,
                                    unfocusedBorderColor = c.divider,
                                    focusedTextColor = c.onSurface,
                                    unfocusedTextColor = c.onSurface,
                                    focusedLabelColor = c.accent,
                                    unfocusedLabelColor = c.onSurfaceVariant,
                                    cursorColor = c.accent,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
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
                        Text(
                            text = stringResource(R.string.browse_storage_title),
                            style = OneUi.type.toolbarTitle,
                            color = c.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 6.dp),
                        )
                        Box(
                            modifier = Modifier
                                .size(OneUiDimens.ActionSlot)
                                .recoilClickable(RecoilKind.Button, CircleShape) { showCreateFolderDialog = true },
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

                    val internalStorageLabel = stringResource(R.string.internal_storage)
                    val displayPath = remember(currentBrowsingDirectory, internalStorageLabel) {
                        val relative = currentBrowsingDirectory.absolutePath
                            .removePrefix(storageRoot.absolutePath)
                            .removePrefix("/")
                        if (relative.isEmpty()) internalStorageLabel else "$internalStorageLabel > " + relative.replace("/", " > ")
                    }
                    Text(
                        text = displayPath,
                        style = OneUi.type.listSecondary,
                        color = c.accent,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )

                    OneUiCardGroup {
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
                                            .recoilClickable(RecoilKind.List, RectangleShape) {
                                                currentBrowsingDirectory = folder
                                            }
                                            .padding(horizontal = 20.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        Icon(
                                            painter = OneUiIcons.painter(OneUiIcons.Albums),
                                            contentDescription = null,
                                            tint = c.onSurface,
                                            modifier = Modifier.size(OneUiDimens.IconSize),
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
                                            modifier = Modifier.padding(start = 60.dp, end = 20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OneUiCapsuleButton(
                            text = stringResource(R.string.action_cancel),
                            modifier = Modifier.weight(1f),
                            onClick = { isBrowsingStorage = false },
                        )
                        OneUiAccentButton(
                            text = confirmPathButtonText,
                            modifier = Modifier.weight(1f),
                            onClick = { onSelectPath(currentBrowsingDirectory.absolutePath) },
                        )
                    }
                }
            }
        }
    }
}
