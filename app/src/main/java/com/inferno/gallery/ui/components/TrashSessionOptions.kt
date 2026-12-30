// Samsung One UI 9 Trash session options card (flat 26dp OneUiCardGroup, OneUiSwitch, 0.5dp hairline divider).
package com.inferno.gallery.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiSwitch
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

/**
 * Samsung One UI 9 flat grouped toggle card inside the Trash confirmation dialog.
 */
@Composable
fun TrashSessionOptions(
    skipConfirm: Boolean,
    onSkipConfirmChange: (Boolean) -> Unit,
    skipRecycleBin: Boolean,
    onSkipRecycleBinChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    OneUiCardGroup(modifier = modifier) {
        TrashOptionRow(
            checked = skipConfirm,
            onCheckedChange = onSkipConfirmChange,
            title = stringResource(R.string.trash_quick_delete_title),
            subtitle = stringResource(R.string.trash_quick_delete_sub),
            isDanger = false,
        )

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp),
            thickness = 0.5.dp,
            color = c.divider,
        )

        TrashOptionRow(
            checked = skipRecycleBin,
            onCheckedChange = onSkipRecycleBinChange,
            title = stringResource(R.string.trash_skip_bin_title),
            subtitle = stringResource(R.string.trash_skip_bin_sub),
            isDanger = true,
        )
    }
}

@Composable
private fun TrashOptionRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String,
    isDanger: Boolean,
) {
    val c = OneUi.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .recoilClickable(RecoilKind.List, RectangleShape) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = OneUi.type.body.copy(fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium),
                color = if (checked && isDanger) c.negative else c.onSurface,
            )
            Text(
                text = subtitle,
                style = OneUi.type.listSecondary,
                color = c.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        OneUiSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
