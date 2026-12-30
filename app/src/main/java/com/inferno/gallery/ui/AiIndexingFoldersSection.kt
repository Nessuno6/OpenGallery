package com.inferno.gallery.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.inferno.gallery.R
import com.inferno.gallery.data.ai.AiFolderScopeMode
import com.inferno.gallery.data.ai.AiIndexingFeature
import com.inferno.gallery.data.ai.AiIndexingFolderConfig
import com.inferno.gallery.data.ai.ExcludedAiDataSummary
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiChip
import com.inferno.gallery.ui.oneui.OneUiDialog
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiSwitch
import com.inferno.gallery.ui.oneui.OneUiTextButton
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable
import java.text.NumberFormat

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiIndexingFoldersSection(
    allFolders: List<String>,
    imageBucketCounts: Map<String, Int>,
    galleryExcluded: Set<String>,
    aiConfig: AiIndexingFolderConfig,
    excludedDataSummary: ExcludedAiDataSummary,
    onSetRespectGalleryExcluded: (Boolean) -> Unit,
    onSetAutoScanNewFolders: (Boolean, List<String>) -> Unit,
    onSetAllFoldersSelection: (Boolean) -> Unit,
    onSetFolderIncluded: (AiIndexingFeature?, String, Boolean) -> Unit,
    onPurgeExcludedData: () -> Unit
) {
    val c = OneUi.colors
    var expandedFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortByCount by rememberSaveable { mutableStateOf(true) }
    var showPurgeConfirmDialog by rememberSaveable { mutableStateOf(false) }

    val numberFormat = remember { NumberFormat.getIntegerInstance() }
    val mergedFolders = remember(allFolders, imageBucketCounts) {
        (allFolders + imageBucketCounts.keys)
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "Trash" }
            .distinct()
    }

    val displayedFolders = remember(mergedFolders, imageBucketCounts, searchQuery, sortByCount) {
        val filtered = if (searchQuery.isBlank()) {
            mergedFolders
        } else {
            val q = searchQuery.trim()
            mergedFolders.filter { it.contains(q, ignoreCase = true) }
        }
        if (sortByCount) {
            filtered.sortedWith(
                compareByDescending<String> { imageBucketCounts[it] ?: 0 }
                    .thenBy { it.lowercase() }
            )
        } else {
            filtered.sortedBy { it.lowercase() }
        }
    }

    val totalItemsInLibrary = remember(imageBucketCounts) {
        imageBucketCounts.values.sum()
    }
    val coveredPhotos = remember(mergedFolders, imageBucketCounts, aiConfig, galleryExcluded) {
        mergedFolders.sumOf { folder ->
            val anyEligible = AiIndexingFeature.entries.any { aiConfig.isBucketEligible(it, folder, galleryExcluded) }
            if (anyEligible) (imageBucketCounts[folder] ?: 0) else 0
        }
    }
    val activeFolderCount = remember(mergedFolders, aiConfig, galleryExcluded) {
        mergedFolders.count { folder ->
            AiIndexingFeature.entries.any { aiConfig.isBucketEligible(it, folder, galleryExcluded) }
        }
    }
    val smartEligiblePhotos = remember(aiConfig, imageBucketCounts, galleryExcluded) {
        aiConfig.countEligiblePhotos(AiIndexingFeature.SMART_SEARCH, imageBucketCounts, galleryExcluded)
    }
    val faceEligiblePhotos = remember(aiConfig, imageBucketCounts, galleryExcluded) {
        aiConfig.countEligiblePhotos(AiIndexingFeature.FACE_RECOGNITION, imageBucketCounts, galleryExcluded)
    }
    val ocrEligiblePhotos = remember(aiConfig, imageBucketCounts, galleryExcluded) {
        aiConfig.countEligiblePhotos(AiIndexingFeature.OCR_TEXT, imageBucketCounts, galleryExcluded)
    }

    val autoScanNewFolders = remember(aiConfig) {
        aiConfig.ruleFor(AiIndexingFeature.SMART_SEARCH).mode == AiFolderScopeMode.EXCLUDE_SELECTED
    }

    if (showPurgeConfirmDialog) {
        OneUiDialog(
            onDismissRequest = { showPurgeConfirmDialog = false },
            title = stringResource(R.string.ai_folders_delete_dialog_title),
            buttons = {
                OneUiTextButton(
                    text = stringResource(R.string.action_cancel),
                    onClick = { showPurgeConfirmDialog = false }
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .recoilClickable(RecoilKind.Button, CircleShape) {
                            showPurgeConfirmDialog = false
                            onPurgeExcludedData()
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.ai_folders_delete_confirm),
                        style = OneUi.type.button,
                        color = c.negative
                    )
                }
            }
        ) {
            Text(
                text = stringResource(R.string.ai_folders_delete_dialog_msg, excludedDataSummary.totalCount),
                style = OneUi.type.body,
                color = c.onSurfaceVariant
            )
        }
    }

    // ── Card 1: Coverage Summary Card (OneUiCardGroup) ───────────────────────
    val coverageFraction = if (totalItemsInLibrary > 0) {
        (coveredPhotos.toFloat() / totalItemsInLibrary.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val coveragePct = (coverageFraction * 100f).toInt()
    val hasPerEngineSplit = smartEligiblePhotos != faceEligiblePhotos || faceEligiblePhotos != ocrEligiblePhotos

    SettingsGroupCard(
        items = listOf(
            {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.ai_folders_coverage_items,
                                numberFormat.format(coveredPhotos),
                                numberFormat.format(totalItemsInLibrary)
                            ),
                            style = OneUi.type.listPrimary.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = c.onSurface
                        )
                        Text(
                            text = stringResource(
                                R.string.ai_folders_coverage_count_pct,
                                activeFolderCount,
                                mergedFolders.size,
                                coveragePct
                            ),
                            style = OneUi.type.listSecondary.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = c.accent
                        )
                    }

                    LinearProgressIndicator(
                        progress = { coverageFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = c.accent,
                        trackColor = c.surfaceContainer,
                        strokeCap = StrokeCap.Round
                    )

                    Text(
                        text = if (hasPerEngineSplit) {
                            "${stringResource(R.string.ai_folders_chip_text)}: ${numberFormat.format(ocrEligiblePhotos)} · " +
                                "${stringResource(R.string.ai_folders_chip_faces)}: ${numberFormat.format(faceEligiblePhotos)} · " +
                                "${stringResource(R.string.ai_folders_chip_visual)}: ${numberFormat.format(smartEligiblePhotos)}"
                        } else {
                            stringResource(R.string.ai_folders_customize_hint)
                        },
                        style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                        color = c.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        )
    )

    // ── Single-Line Search + Sort Capsules ───────────────────────────────────
    if (mergedFolders.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = OneUiDimens.PageMargin, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(c.surface)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Search),
                    contentDescription = null,
                    tint = c.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.ai_folders_search_short),
                            style = OneUi.type.body,
                            color = c.onSurfaceVariant.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = OneUi.type.body.copy(color = c.onSurface),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .recoilClickable(RecoilKind.Button, CircleShape) { searchQuery = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Close),
                            contentDescription = stringResource(R.string.ai_folders_clear_cd),
                            tint = c.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .height(42.dp)
                    .clip(CircleShape)
                    .background(c.surface)
                    .recoilClickable(RecoilKind.Button, CircleShape) { sortByCount = !sortByCount }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Sort),
                    contentDescription = null,
                    tint = c.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(
                        if (sortByCount) R.string.ai_folders_sort_most_short
                        else R.string.ai_folders_sort_az
                    ),
                    style = OneUi.type.chip,
                    color = c.onSurface
                )
            }
        }
    }

    // ── Folder List Card (OneUiCardGroup) ────────────────────────────────────
    if (mergedFolders.isEmpty()) {
        SettingsGroupCard(
            items = listOf(
                {
                    SettingsRow(
                        title = stringResource(R.string.setting_no_folders_found),
                        subtitle = stringResource(R.string.setting_no_folders_found_sub)
                    )
                }
            )
        )
    } else if (displayedFolders.isEmpty()) {
        SettingsGroupCard(
            items = listOf(
                {
                    SettingsRow(
                        title = stringResource(R.string.ai_folders_empty_title),
                        subtitle = stringResource(R.string.ai_folders_empty_sub)
                    )
                }
            )
        )
    } else {
        val statusHiddenText = stringResource(R.string.ai_folders_status_hidden)
        val statusSkippedText = stringResource(R.string.ai_folders_status_skipped)
        val chipTextLabel = stringResource(R.string.ai_folders_chip_text)
        val chipFacesLabel = stringResource(R.string.ai_folders_chip_faces)
        val chipVisualLabel = stringResource(R.string.ai_folders_chip_visual)

        val folderItems = displayedFolders.map<String, @Composable () -> Unit> { folderName ->
            {
                val photoCount = imageBucketCounts[folderName] ?: 0
                val hiddenByGallery = aiConfig.respectGalleryExcluded && folderName in galleryExcluded
                val smartOn = aiConfig.isBucketEligible(AiIndexingFeature.SMART_SEARCH, folderName, galleryExcluded)
                val faceOn = aiConfig.isBucketEligible(AiIndexingFeature.FACE_RECOGNITION, folderName, galleryExcluded)
                val ocrOn = aiConfig.isBucketEligible(AiIndexingFeature.OCR_TEXT, folderName, galleryExcluded)
                val anyOn = smartOn || faceOn || ocrOn
                val allOn = smartOn && faceOn && ocrOn
                val isExpanded = expandedFolder == folderName && !hiddenByGallery
                val isEnabled = !hiddenByGallery
                val countFormatted = numberFormat.format(photoCount)

                val subLineText = when {
                    hiddenByGallery -> stringResource(R.string.ai_folders_items_with_status, countFormatted, statusHiddenText)
                    !anyOn -> stringResource(R.string.ai_folders_items_with_status, countFormatted, statusSkippedText)
                    !allOn -> {
                        val enabledLabels = buildList {
                            if (ocrOn) add(chipTextLabel)
                            if (faceOn) add(chipFacesLabel)
                            if (smartOn) add(chipVisualLabel)
                        }.joinToString(", ")
                        stringResource(R.string.ai_folders_items_with_status, countFormatted, enabledLabels)
                    }
                    else -> stringResource(R.string.ai_folders_items_only, countFormatted)
                }
                val subLineColor = if (!allOn && anyOn) c.accent else c.onSurfaceVariant

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (anyOn) Modifier else Modifier.alpha(0.68f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isEnabled) {
                                    Modifier.recoilClickable(RecoilKind.List, RectangleShape) {
                                        expandedFolder = if (isExpanded) null else folderName
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(OneUiShapes.Thumb)
                                .background(
                                    if (anyOn) c.accent.copy(alpha = 0.14f) else c.surfaceContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource(
                                    if (anyOn) R.drawable.ic_ms_folder else R.drawable.ic_ms_folder_off
                                ),
                                contentDescription = null,
                                tint = if (anyOn) c.accent else c.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = folderName,
                                    style = OneUi.type.listPrimary,
                                    color = c.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isEnabled) {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(
                                            if (isExpanded) R.drawable.ic_ms_keyboard_arrow_up else R.drawable.ic_ms_keyboard_arrow_down
                                        ),
                                        contentDescription = stringResource(
                                            if (isExpanded) R.string.ai_folders_collapse_cd
                                            else R.string.ai_folders_expand_cd
                                        ),
                                        tint = c.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = subLineText,
                                style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                                color = subLineColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        OneUiSwitch(
                            checked = anyOn,
                            onCheckedChange = if (isEnabled) {
                                { newValue -> onSetFolderIncluded(null, folderName, newValue) }
                            } else null,
                            enabled = isEnabled
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 70.dp, end = 20.dp, bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OneUiChip(
                                text = chipTextLabel,
                                selected = ocrOn,
                                onClick = {
                                    onSetFolderIncluded(AiIndexingFeature.OCR_TEXT, folderName, !ocrOn)
                                }
                            )
                            OneUiChip(
                                text = chipFacesLabel,
                                selected = faceOn,
                                onClick = {
                                    onSetFolderIncluded(AiIndexingFeature.FACE_RECOGNITION, folderName, !faceOn)
                                }
                            )
                            OneUiChip(
                                text = chipVisualLabel,
                                selected = smartOn,
                                onClick = {
                                    onSetFolderIncluded(AiIndexingFeature.SMART_SEARCH, folderName, !smartOn)
                                }
                            )
                        }
                    }
                }
            }
        }

        SettingsGroupCard(items = folderItems)
    }

    // ── Bottom Behavior Rules & Cleanup Card ─────────────────────────────────
    val footerItems = mutableListOf<@Composable () -> Unit>()

    footerItems.add {
        BehaviorToggleRow(
            title = stringResource(R.string.ai_folders_auto_scan_title),
            subtitle = stringResource(R.string.ai_folders_auto_scan_short_sub),
            icon = ImageVector.vectorResource(R.drawable.ic_ms_create_new_folder),
            checked = autoScanNewFolders,
            onCheckedChange = { enabled -> onSetAutoScanNewFolders(enabled, mergedFolders) }
        )
    }

    footerItems.add {
        val galleryHiddenSub = when (galleryExcluded.size) {
            0 -> stringResource(R.string.ai_folders_skip_hidden_sub_zero)
            1 -> stringResource(R.string.ai_folders_skip_hidden_sub_one_v2)
            else -> stringResource(R.string.ai_folders_skip_hidden_sub_many_v2, galleryExcluded.size)
        }
        BehaviorToggleRow(
            title = stringResource(R.string.ai_folders_skip_hidden_title_v2),
            subtitle = galleryHiddenSub,
            icon = ImageVector.vectorResource(R.drawable.ic_ms_folder_off),
            checked = aiConfig.respectGalleryExcluded,
            onCheckedChange = onSetRespectGalleryExcluded
        )
    }

    if (excludedDataSummary.totalCount > 0) {
        footerItems.add {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .recoilClickable(RecoilKind.List, RectangleShape) { showPurgeConfirmDialog = true }
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.negative.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Delete),
                        contentDescription = null,
                        tint = c.negative,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ai_folders_delete_skipped_title, excludedDataSummary.totalCount),
                        style = OneUi.type.listPrimary.copy(fontFeatureSettings = "tnum"),
                        color = c.negative
                    )
                    Text(
                        text = stringResource(R.string.ai_folders_delete_skipped_sub),
                        style = OneUi.type.listSecondary,
                        color = c.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    SettingsGroupCard(
        title = stringResource(R.string.ai_folders_behavior_title),
        items = footerItems
    )
}

@Composable
private fun BehaviorToggleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val c = OneUi.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .recoilClickable(RecoilKind.List, RectangleShape) { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(c.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = c.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = OneUi.type.listPrimary,
                color = c.onSurface
            )
            Text(
                text = subtitle,
                style = OneUi.type.listSecondary,
                color = c.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        OneUiSwitch(
            checked = checked,
            onCheckedChange = null
        )
    }
}
