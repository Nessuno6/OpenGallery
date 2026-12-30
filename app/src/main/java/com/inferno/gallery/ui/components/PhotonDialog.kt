package com.inferno.gallery.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiDialog
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

/**
 * One UI 9 shared dialog component.
 *
 * Uses [OneUiDialog] (26dp flat card, 24dp padding, 3-tier OneUiWindowBlur backdrop,
 * 300ms sine_out_80 enter, divider-free capsule action row) while preserving the
 * existing [PhotonDialog] signature for all callers.
 */
@Composable
fun PhotonDialog(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    confirmText: String,
    onConfirm: () -> Unit,
    dismissText: String = stringResource(R.string.action_cancel),
    onDismiss: () -> Unit = onDismissRequest,
    isConfirmEnabled: Boolean = true,
    isDanger: Boolean = false,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    val c = OneUi.colors
    val iconContainer = if (isDanger) c.negative.copy(alpha = 0.14f) else c.accent.copy(alpha = 0.14f)
    val iconTint = if (isDanger) c.negative else c.accent

    OneUiDialog(
        onDismissRequest = onDismissRequest,
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .widthIn(max = 420.dp),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        buttons = {
            OneUiCapsuleButton(
                text = dismissText,
                onClick = onDismiss
            )
            if (isDanger) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(CircleShape)
                        .background(c.negative.copy(alpha = if (isConfirmEnabled) 1f else 0.4f))
                        .recoilClickable(
                            kind = RecoilKind.Button,
                            shape = CircleShape,
                            enabled = isConfirmEnabled,
                            onClick = onConfirm
                        )
                        .padding(horizontal = 22.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = confirmText,
                        style = OneUi.type.button,
                        color = OneUiGray.G01
                    )
                }
            } else {
                OneUiAccentButton(
                    text = confirmText,
                    enabled = isConfirmEnabled,
                    onClick = onConfirm
                )
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = OneUi.type.subpageTitle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                    color = c.onSurface
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = OneUi.type.body,
                        color = c.onSurfaceVariant
                    )
                }
            }
        }

        if (content != null) {
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}
