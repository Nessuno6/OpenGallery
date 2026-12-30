package com.inferno.gallery.ui.editor.markup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiDarkColors
import com.inferno.gallery.ui.oneui.OneUiDialog
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiTextButton
import com.inferno.gallery.ui.oneui.OneUiTheme
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

/**
 * Samsung One UI 9 darkroom Markup Text Editor built on [OneUiDialog].
 */
@Composable
fun MarkupTextEditorDialog(
    initialText: MarkupText?,
    onDismissRequest: () -> Unit,
    onConfirm: (MarkupText) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    var textValue by remember { mutableStateOf(initialText?.text ?: "") }
    var selectedColor by remember { mutableStateOf(initialText?.color ?: OneUiGray.G01) }
    var hasBackgroundBox by remember { mutableStateOf(initialText?.hasBackgroundBox ?: true) }
    var textAlign by remember { mutableStateOf(initialText?.textAlign ?: TextAlign.Center) }
    val focusRequester = remember { FocusRequester() }
    val isEditing = initialText != null

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    OneUiTheme(darkTheme = true) {
        val accent = OneUiDarkColors.accent
        val negative = OneUiDarkColors.negative

        OneUiDialog(
            onDismissRequest = onDismissRequest,
            title = stringResource(R.string.editor_markup_text),
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(horizontal = 8.dp),
            buttons = {
                if (isEditing && onDelete != null) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(negative.copy(alpha = 0.16f))
                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDelete(initialText.id)
                                onDismissRequest()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Delete),
                            contentDescription = stringResource(R.string.action_delete),
                            tint = negative,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
                OneUiTextButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismissRequest()
                    }
                )
                OneUiAccentButton(
                    text = stringResource(R.string.action_done),
                    onClick = {
                        val trimmed = textValue.trim()
                        if (trimmed.isNotEmpty()) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val textItem = initialText?.copy(
                                text = trimmed,
                                color = selectedColor,
                                hasBackgroundBox = hasBackgroundBox,
                                textAlign = textAlign
                            ) ?: MarkupText(
                                text = trimmed,
                                position = Offset(0.5f, 0.45f),
                                color = selectedColor,
                                scale = 1.0f,
                                rotation = 0f,
                                hasBackgroundBox = hasBackgroundBox,
                                textAlign = textAlign
                            )
                            onConfirm(textItem)
                        } else if (initialText != null && onDelete != null) {
                            onDelete(initialText.id)
                            onDismissRequest()
                        } else {
                            onDismissRequest()
                        }
                    }
                )
            }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live styled text preview field
                val isDarkInk = (0.299 * selectedColor.red + 0.587 * selectedColor.green + 0.114 * selectedColor.blue) < 0.5
                val boxBg = if (isDarkInk) OneUiGray.G01.copy(alpha = 0.94f) else OneUiGray.G100.copy(alpha = 0.88f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp)
                        .clip(OneUiShapes.TileSmall)
                        .background(OneUiGray.G100)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .wrapContentSize()
                            .then(
                                if (hasBackgroundBox) {
                                    Modifier
                                        .clip(OneUiShapes.Thumb)
                                        .background(boxBg)
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                } else {
                                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicTextField(
                            value = textValue,
                            onValueChange = { textValue = it },
                            textStyle = TextStyle(
                                color = selectedColor,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = textAlign
                            ),
                            cursorBrush = SolidColor(selectedColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                            decorationBox = { innerTextField ->
                                Box(contentAlignment = Alignment.Center) {
                                    if (textValue.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.markup_text_hint),
                                            style = TextStyle(
                                                color = if (hasBackgroundBox) selectedColor.copy(alpha = 0.45f) else OneUiGray.G40,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Medium,
                                                textAlign = textAlign
                                            )
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }
                }

                // Alignment + Background box capsule controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(OneUiGray.G90)
                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                textAlign = when (textAlign) {
                                    TextAlign.Left -> TextAlign.Center
                                    TextAlign.Center -> TextAlign.Right
                                    else -> TextAlign.Left
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(
                                when (textAlign) {
                                    TextAlign.Left -> R.drawable.ic_ms_thin_format_align_left
                                    TextAlign.Right -> R.drawable.ic_ms_thin_format_align_right
                                    else -> R.drawable.ic_ms_thin_format_align_center
                                }
                            ),
                            contentDescription = stringResource(R.string.markup_text_alignment_cd),
                            tint = OneUiGray.G01,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when (textAlign) {
                                TextAlign.Left -> stringResource(R.string.markup_align_left)
                                TextAlign.Right -> stringResource(R.string.markup_align_right)
                                else -> stringResource(R.string.markup_align_center)
                            },
                            style = OneUi.type.chip,
                            color = OneUiGray.G01
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (hasBackgroundBox) accent.copy(alpha = 0.22f) else OneUiGray.G90)
                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                hasBackgroundBox = !hasBackgroundBox
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_thin_border_all),
                            contentDescription = stringResource(R.string.markup_bg_box_cd),
                            tint = if (hasBackgroundBox) accent else OneUiGray.G01,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(if (hasBackgroundBox) R.string.markup_box_fill else R.string.markup_box_none),
                            style = OneUi.type.chip,
                            color = if (hasBackgroundBox) accent else OneUiGray.G01
                        )
                    }
                }

                // Horizontal color palette
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(MarkupPalette.COLORS) { color ->
                        val isSelected = color == selectedColor
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) accent else OneUiGray.G70,
                                    shape = CircleShape
                                )
                                .recoilClickable(RecoilKind.Button, CircleShape) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedColor = color
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                val checkTint = if (color == Color.White || color == Color(0xFFFFD600)) Color.Black else Color.White // ONEUI-OK: palette contrast check
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_thin_check),
                                    contentDescription = null,
                                    tint = checkTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
