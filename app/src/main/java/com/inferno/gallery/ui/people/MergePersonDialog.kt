package com.inferno.gallery.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiDialog
import com.inferno.gallery.ui.oneui.OneUiTextButton

@Composable
fun MergePersonDialog(
    sourceName: String,
    targetName: String,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val c = OneUi.colors

    OneUiDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.people_merge_single_title),
        buttons = {
            OneUiTextButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismissRequest,
            )
            OneUiAccentButton(
                text = stringResource(R.string.people_merge_action),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConfirm()
                },
            )
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.people_merge_single_msg, sourceName, targetName),
                style = OneUi.type.body,
                color = c.onSurface,
            )
            Text(
                text = stringResource(R.string.people_merge_undo_hint),
                style = OneUi.type.listSecondary,
                color = c.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun BatchMergePersonDialog(
    selectedCount: Int,
    targetName: String,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val c = OneUi.colors

    OneUiDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.people_merge_multi_title, selectedCount),
        buttons = {
            OneUiTextButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismissRequest,
            )
            OneUiAccentButton(
                text = stringResource(R.string.people_merge_action),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConfirm()
                },
            )
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.people_merge_multi_msg, selectedCount, targetName),
                style = OneUi.type.body,
                color = c.onSurface,
            )
            Text(
                text = stringResource(R.string.people_merge_undo_hint),
                style = OneUi.type.listSecondary,
                color = c.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun SamePersonCollisionDialog(
    existingPersonName: String,
    onDismissRequest: () -> Unit,
    onConfirmMerge: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val c = OneUi.colors

    OneUiDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.people_same_person_title),
        buttons = {
            OneUiTextButton(
                text = stringResource(R.string.action_cancel),
                onClick = onDismissRequest,
            )
            OneUiAccentButton(
                text = stringResource(R.string.people_merge_action),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConfirmMerge()
                },
            )
        },
    ) {
        Text(
            text = stringResource(R.string.people_same_person_msg, existingPersonName),
            style = OneUi.type.body,
            color = c.onSurface,
        )
    }
}
