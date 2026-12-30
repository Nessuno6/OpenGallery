package com.inferno.gallery.ui.editor.markup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDarkColors
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable
import kotlin.math.roundToInt

/**
 * Samsung One UI 9 flat 26dp darkroom markup dock.
 */
@Composable
fun MarkupBottomDock(
    activeTool: MarkupTool,
    selectedColor: Color,
    penStrokeWidth: Float,
    highlighterStrokeWidth: Float,
    arrowStrokeWidth: Float,
    eraserRadius: Float,
    selectedText: MarkupText? = null,
    onToolSelected: (MarkupTool) -> Unit,
    onColorSelected: (Color) -> Unit,
    onPenStrokeWidthChanged: (Float) -> Unit,
    onHighlighterStrokeWidthChanged: (Float) -> Unit,
    onArrowStrokeWidthChanged: (Float) -> Unit,
    onEraserRadiusChanged: (Float) -> Unit,
    onClearAllClick: () -> Unit = {},
    onAddTextClick: () -> Unit = {},
    onRotateTextClick: () -> Unit = {},
    onDeleteTextClick: () -> Unit = {},
    onEditTextClick: () -> Unit = {},
    onToggleBoxClick: () -> Unit = {},
    onTextScaleChanged: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val accent = OneUiDarkColors.accent
    var showThicknessSlider by remember { mutableStateOf(false) }
    var showSizeSlider by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = OneUiDimens.PageMargin, vertical = 8.dp)
            .clip(OneUiShapes.Card)
            .background(OneUiGray.G95)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ── Expandable Stroke Thickness Row for Pen, Highlighter, Arrow ──
        val isDrawingTool = activeTool == MarkupTool.PEN || activeTool == MarkupTool.HIGHLIGHTER || activeTool == MarkupTool.ARROW
        AnimatedVisibility(
            visible = showThicknessSlider && isDrawingTool,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val (currentWidth, onWidthChange, range, presets) = when (activeTool) {
                MarkupTool.PEN -> Quadruple(
                    penStrokeWidth,
                    onPenStrokeWidthChanged,
                    0.004f..0.030f,
                    listOf(
                        stringResource(R.string.markup_size_fine) to 0.006f,
                        stringResource(R.string.markup_size_normal) to 0.010f,
                        stringResource(R.string.markup_size_bold) to 0.018f,
                        stringResource(R.string.markup_size_heavy) to 0.026f
                    )
                )
                MarkupTool.HIGHLIGHTER -> Quadruple(
                    highlighterStrokeWidth,
                    onHighlighterStrokeWidthChanged,
                    0.020f..0.080f,
                    listOf(
                        stringResource(R.string.markup_size_thin) to 0.025f,
                        stringResource(R.string.markup_size_normal) to 0.040f,
                        stringResource(R.string.markup_size_wide) to 0.060f,
                        stringResource(R.string.markup_size_max) to 0.080f
                    )
                )
                MarkupTool.ARROW -> Quadruple(
                    arrowStrokeWidth,
                    onArrowStrokeWidthChanged,
                    0.006f..0.035f,
                    listOf(
                        stringResource(R.string.markup_size_fine) to 0.008f,
                        stringResource(R.string.markup_size_normal) to 0.014f,
                        stringResource(R.string.markup_size_bold) to 0.022f,
                        stringResource(R.string.markup_size_heavy) to 0.030f
                    )
                )
                else -> Quadruple(penStrokeWidth, onPenStrokeWidthChanged, 0.004f..0.030f, emptyList())
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (activeTool) {
                            MarkupTool.PEN -> stringResource(R.string.markup_pen_thickness)
                            MarkupTool.HIGHLIGHTER -> stringResource(R.string.markup_highlighter_width)
                            MarkupTool.ARROW -> stringResource(R.string.markup_arrow_thickness)
                            else -> stringResource(R.string.markup_thickness)
                        },
                        style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = OneUiGray.G40
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height((currentWidth * 600f).coerceIn(4f, 22f).dp)
                            .clip(CircleShape)
                            .background(if (activeTool == MarkupTool.HIGHLIGHTER) selectedColor.copy(alpha = 0.40f) else selectedColor)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for ((name, value) in presets) {
                        val isPresetSelected = kotlin.math.abs(currentWidth - value) < 0.0025f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (isPresetSelected) accent.copy(alpha = 0.22f) else OneUiGray.G90)
                                .recoilClickable(RecoilKind.Button, CircleShape) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onWidthChange(value)
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = name,
                                style = OneUi.type.caption.copy(
                                    fontWeight = if (isPresetSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isPresetSelected) accent else OneUiGray.G40
                            )
                        }
                    }
                }

                Slider(
                    value = currentWidth,
                    onValueChange = onWidthChange,
                    valueRange = range,
                    colors = SliderDefaults.colors(
                        thumbColor = selectedColor,
                        activeTrackColor = selectedColor,
                        inactiveTrackColor = OneUiGray.G80
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // ── Expandable Text Size Slider (Text Tool) ──
        AnimatedVisibility(
            visible = showSizeSlider && activeTool == MarkupTool.TEXT && selectedText != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.markup_size_pct, ((selectedText?.scale ?: 1.0f) * 100).roundToInt()),
                    style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = OneUiGray.G40,
                    modifier = Modifier.width(76.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = selectedText?.scale ?: 1.0f,
                    onValueChange = onTextScaleChanged,
                    valueRange = 0.5f..3.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = OneUiGray.G80
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // ── Eraser Dedicated Control Row ──
        if (activeTool == MarkupTool.ERASER) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.markup_size_colon),
                    style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = OneUiGray.G40
                )

                val eraserPresets = listOf(
                    stringResource(R.string.markup_size_small) to 0.025f,
                    stringResource(R.string.markup_size_medium) to 0.045f,
                    stringResource(R.string.markup_size_large) to 0.080f
                )
                for ((label, sizeVal) in eraserPresets) {
                    val isSelected = kotlin.math.abs(eraserRadius - sizeVal) < 0.008f
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isSelected) accent.copy(alpha = 0.22f) else OneUiGray.G90)
                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onEraserRadiusChanged(sizeVal)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            style = OneUi.type.caption.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) accent else OneUiGray.G40
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                MarkupActionChip(
                    label = stringResource(R.string.action_clear_all),
                    iconRes = R.drawable.ic_ms_thin_delete,
                    isSelected = false,
                    isDestructive = true,
                    onClick = onClearAllClick
                )
            }
        }

        // ── Contextual Text Actions Row (When in TEXT mode) ──
        if (activeTool == MarkupTool.TEXT) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    MarkupActionChip(
                        label = stringResource(R.string.action_add),
                        iconRes = R.drawable.ic_ms_thin_add,
                        isSelected = false,
                        onClick = onAddTextClick
                    )
                }

                if (selectedText != null) {
                    item {
                        MarkupActionChip(
                            label = stringResource(R.string.markup_size_label),
                            iconRes = R.drawable.ic_ms_thin_open_in_full,
                            isSelected = showSizeSlider,
                            onClick = { showSizeSlider = !showSizeSlider }
                        )
                    }

                    item {
                        MarkupActionChip(
                            label = "+45°",
                            iconRes = R.drawable.ic_ms_thin_rotate_right,
                            isSelected = false,
                            onClick = onRotateTextClick
                        )
                    }

                    item {
                        MarkupActionChip(
                            label = stringResource(if (selectedText.hasBackgroundBox) R.string.markup_box_on else R.string.markup_box_off),
                            iconRes = R.drawable.ic_ms_thin_border_all,
                            isSelected = selectedText.hasBackgroundBox,
                            onClick = onToggleBoxClick
                        )
                    }

                    item {
                        MarkupActionChip(
                            label = stringResource(R.string.action_edit),
                            iconRes = R.drawable.ic_ms_thin_edit,
                            isSelected = false,
                            onClick = onEditTextClick
                        )
                    }

                    item {
                        MarkupActionChip(
                            label = stringResource(R.string.action_delete),
                            iconRes = R.drawable.ic_ms_thin_delete,
                            isSelected = false,
                            isDestructive = true,
                            onClick = onDeleteTextClick
                        )
                    }
                }
            }
        }

        // ── Primary Tool Mode Row ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MarkupToolItem(
                label = stringResource(R.string.editor_markup_pen),
                iconRes = R.drawable.ic_ms_thin_edit,
                isSelected = activeTool == MarkupTool.PEN,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToolSelected(MarkupTool.PEN)
                }
            )

            MarkupToolItem(
                label = stringResource(R.string.editor_markup_highlighter),
                iconRes = R.drawable.ic_ms_thin_auto_fix_high,
                isSelected = activeTool == MarkupTool.HIGHLIGHTER,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToolSelected(MarkupTool.HIGHLIGHTER)
                }
            )

            MarkupToolItem(
                label = stringResource(R.string.editor_markup_arrow),
                iconRes = R.drawable.ic_ms_thin_north_west,
                isSelected = activeTool == MarkupTool.ARROW,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToolSelected(MarkupTool.ARROW)
                }
            )

            MarkupToolItem(
                label = stringResource(R.string.editor_markup_eraser),
                iconRes = R.drawable.ic_ms_thin_ink_eraser,
                isSelected = activeTool == MarkupTool.ERASER,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToolSelected(MarkupTool.ERASER)
                }
            )

            MarkupToolItem(
                label = stringResource(R.string.editor_markup_text),
                iconRes = R.drawable.ic_ms_thin_text_fields,
                isSelected = activeTool == MarkupTool.TEXT,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToolSelected(MarkupTool.TEXT)
                }
            )
        }

        // ── Color Palette Row ──
        if (activeTool != MarkupTool.ERASER) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isDrawingTool) {
                    val activeThickness = when (activeTool) {
                        MarkupTool.HIGHLIGHTER -> highlighterStrokeWidth
                        MarkupTool.ARROW -> arrowStrokeWidth
                        else -> penStrokeWidth
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (showThicknessSlider) accent.copy(alpha = 0.22f) else OneUiGray.G90)
                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showThicknessSlider = !showThicknessSlider
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size((activeThickness * 600f).coerceIn(6f, 22f).dp)
                                .clip(CircleShape)
                                .background(selectedColor)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                } else if (activeTool == MarkupTool.TEXT && selectedText != null) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (showSizeSlider) accent.copy(alpha = 0.22f) else OneUiGray.G90)
                            .recoilClickable(RecoilKind.Button, CircleShape) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showSizeSlider = !showSizeSlider
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_ms_thin_open_in_full),
                            contentDescription = stringResource(R.string.markup_size_label),
                            tint = if (showSizeSlider) accent else OneUiGray.G01,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(MarkupPalette.COLORS) { color ->
                        val isSelected = color == selectedColor
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) accent else OneUiGray.G70,
                                    shape = CircleShape
                                )
                                .recoilClickable(RecoilKind.Button, CircleShape) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onColorSelected(color)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                val checkTint = if (color == Color.White || color == Color(0xFFFFD600)) Color.Black else Color.White // ONEUI-OK: palette contrast check
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_thin_check),
                                    contentDescription = null,
                                    tint = checkTint,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
private fun MarkupActionChip(
    label: String,
    @androidx.annotation.DrawableRes iconRes: Int,
    isSelected: Boolean = false,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val accent = OneUiDarkColors.accent
    val negative = OneUiDarkColors.negative
    val containerColor = when {
        isDestructive -> negative.copy(alpha = 0.18f)
        isSelected -> accent.copy(alpha = 0.22f)
        else -> OneUiGray.G90
    }
    val contentColor = when {
        isDestructive -> negative
        isSelected -> accent
        else -> OneUiGray.G01
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(containerColor)
            .recoilClickable(RecoilKind.Button, CircleShape) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(iconRes),
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor
        )
    }
}

@Composable
private fun MarkupToolItem(
    label: String,
    @androidx.annotation.DrawableRes iconRes: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = OneUiDarkColors.accent
    Column(
        modifier = modifier
            .clip(CircleShape)
            .background(if (isSelected) accent.copy(alpha = 0.22f) else Color.Transparent)
            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(iconRes),
            contentDescription = label,
            tint = if (isSelected) accent else OneUiGray.G40,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = OneUi.type.caption.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (isSelected) accent else OneUiGray.G40
        )
    }
}
