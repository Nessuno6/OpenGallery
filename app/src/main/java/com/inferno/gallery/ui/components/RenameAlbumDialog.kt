// One UI 9 Rename Album dialog (26dp card + 3-tier OneUiWindowBlur).
package com.inferno.gallery.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDialog
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiTextButton

@Composable
fun RenameAlbumDialog(
    currentName: String,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val c = OneUi.colors
    var text by remember(currentName) { mutableStateOf(currentName) }
    val trimmed = text.trim()
    val isChanged = trimmed.isNotEmpty() && trimmed != currentName

    OneUiDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.dialog_rename_album_title),
        buttons = {
            OneUiTextButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismissRequest,
            )
            OneUiTextButton(
                text = stringResource(R.string.action_save),
                enabled = isChanged,
                onClick = {
                    if (isChanged) onConfirm(trimmed)
                    onDismissRequest()
                },
            )
        },
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(R.string.dialog_rename_album_label), style = OneUi.type.listSecondary) },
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
        )
    }
}
