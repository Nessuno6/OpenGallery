@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.inferno.gallery.ui.people

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.inferno.gallery.R
import com.inferno.gallery.data.db.CoreMediaEntity
import com.inferno.gallery.data.db.MergeSuggestionWithPersons
import com.inferno.gallery.data.db.PersonEntity
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiSectionLabel
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable
import java.io.File

/**
 * Resolves a person's `coverCropPath` to a Coil-loadable model.
 * Supports Option A System Intelligence `content://` avatar URIs directly via [Uri.parse]
 * (without wrapping in [File] or checking `File.exists()`), while preserving local file paths.
 */
fun resolvePersonAvatarModel(coverCropPath: String?): Any? {
    val trimmed = coverCropPath?.trim()
    if (trimmed.isNullOrEmpty()) return null
    if (trimmed.startsWith("content://", ignoreCase = true) ||
        trimmed.startsWith("file://", ignoreCase = true) ||
        trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        return Uri.parse(trimmed)
    }
    val file = File(trimmed)
    return if (file.exists()) file else null
}

/**
 * Renders a person avatar from either a System Intelligence `content://` URI or a local file path,
 * with a clean One UI fallback monogram or icon when no avatar is available.
 */
@Composable
fun PersonAvatarImage(
    coverCropPath: String?,
    personName: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fallbackIconSize: Dp = 24.dp,
    requestSizePx: Int? = null,
) {
    val context = LocalContext.current
    val c = OneUi.colors
    val avatarModel = remember(coverCropPath) { resolvePersonAvatarModel(coverCropPath) }

    if (avatarModel != null) {
        val request = remember(avatarModel, requestSizePx) {
            ImageRequest.Builder(context)
                .data(avatarModel)
                .apply {
                    if (requestSizePx != null) size(requestSizePx)
                }
                .crossfade(true)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize(),
        )
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(c.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (!personName.isNullOrBlank()) {
                Text(
                    text = personName.trim().take(1).uppercase(),
                    style = OneUi.type.sectionHeader,
                    color = c.accent,
                )
            } else {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.People),
                    contentDescription = null,
                    tint = c.onSurfaceVariant,
                    modifier = Modifier.size(fallbackIconSize),
                )
            }
        }
    }
}

@Composable
internal fun OneUiSheetHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 32.dp, height = 4.dp)
                .clip(CircleShape)
                .background(OneUi.colors.onSurfaceTertiary.copy(alpha = 0.45f)),
        )
    }
}

@Composable
private fun SheetHeaderRow(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
) {
    val c = OneUi.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = OneUi.type.subpageTitle,
                color = c.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = OneUi.type.listSecondary,
                    color = c.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(c.surfaceContainer)
                .recoilClickable(RecoilKind.Button, CircleShape, onClick = onDismiss),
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
}

@Composable
private fun PeopleSheetSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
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
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = OneUi.type.body.copy(color = c.onSurface),
            cursorBrush = SolidColor(c.accent),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = placeholder,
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
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .recoilClickable(RecoilKind.Button, CircleShape) { onQueryChange("") },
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

/**
 * Bottom sheet to pick another person to merge into.
 */
@Composable
fun MergePersonPickerSheet(
    people: List<PersonEntity>,
    currentPersonId: Long,
    title: String = stringResource(R.string.people_merge_into_title),
    subtitle: String = stringResource(R.string.people_merge_into_sub),
    similarityScores: Map<Long, Float> = emptyMap(),
    onDismissRequest: () -> Unit,
    onSelectTargetPerson: (PersonEntity) -> Unit,
    onCreateNewPerson: ((String) -> Unit)? = null,
) {
    val c = OneUi.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var showCreateNewDialog by remember { mutableStateOf(false) }
    val unnamedLabel = stringResource(R.string.people_unnamed)

    val candidatePeople = remember(people, currentPersonId, searchQuery, similarityScores, unnamedLabel) {
        val base = people.filter { it.id != currentPersonId }
            .filter { person ->
                if (searchQuery.isBlank()) true
                else {
                    val display = person.name?.takeIf { it.isNotBlank() } ?: unnamedLabel
                    display.contains(searchQuery, ignoreCase = true)
                }
            }
        if (searchQuery.isNotBlank() && similarityScores.isNotEmpty()) {
            base.sortedByDescending { similarityScores[it.id] ?: -1f }
        } else {
            base
        }
    }

    val (closestMatches, otherPeople) = remember(candidatePeople, searchQuery, similarityScores) {
        if (searchQuery.isNotBlank() || similarityScores.isEmpty()) {
            emptyList<PersonEntity>() to candidatePeople
        } else {
            com.inferno.gallery.data.ai.FaceClusteringManager.partitionCandidatesBySimilarity(
                candidates = candidatePeople,
                idSelector = { it.id },
                similarityScores = similarityScores,
            )
        }
    }

    if (showCreateNewDialog) {
        NamePersonDialog(
            initialName = if (searchQuery.isNotBlank() && candidatePeople.none { it.name.equals(searchQuery, ignoreCase = true) }) searchQuery else null,
            onDismissRequest = { showCreateNewDialog = false },
            onConfirm = { newName ->
                showCreateNewDialog = false
                onCreateNewPerson?.invoke(newName)
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = c.background,
        dragHandle = { OneUiSheetHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SheetHeaderRow(
                    title = title,
                    subtitle = subtitle,
                    onDismiss = onDismissRequest,
                )

                PeopleSheetSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = stringResource(R.string.people_search_hint),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (onCreateNewPerson != null) {
                    item(key = "create_new_person_tile") {
                        OneUiCardGroup {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .recoilClickable(RecoilKind.List, RectangleShape) { showCreateNewDialog = true }
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(c.accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = OneUiIcons.painter(OneUiIcons.Add),
                                        contentDescription = stringResource(R.string.people_new_person_cd),
                                        tint = c.accent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.people_new_person),
                                        style = OneUi.type.listPrimary.copy(fontWeight = FontWeight.SemiBold),
                                        color = c.accent,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = stringResource(R.string.people_new_person_sub),
                                        style = OneUi.type.listSecondary,
                                        color = c.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                if (closestMatches.isNotEmpty()) {
                    item(key = "header_closest_matches") {
                        OneUiSectionLabel(text = stringResource(R.string.people_closest_matches))
                    }
                    item(key = "card_closest_matches") {
                        OneUiCardGroup {
                            closestMatches.forEachIndexed { index, person ->
                                MergePickerPersonRow(
                                    person = person,
                                    similarity = similarityScores[person.id],
                                    showDivider = index < closestMatches.lastIndex,
                                    onClick = { onSelectTargetPerson(person) },
                                )
                            }
                        }
                    }
                    if (otherPeople.isNotEmpty()) {
                        item(key = "header_other_people") {
                            OneUiSectionLabel(text = stringResource(R.string.people_other_people))
                        }
                    }
                }

                if (otherPeople.isNotEmpty()) {
                    item(key = "card_other_people") {
                        OneUiCardGroup {
                            otherPeople.forEachIndexed { index, person ->
                                MergePickerPersonRow(
                                    person = person,
                                    similarity = null,
                                    showDivider = index < otherPeople.lastIndex,
                                    onClick = { onSelectTargetPerson(person) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MergePickerPersonRow(
    person: PersonEntity,
    similarity: Float?,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val c = OneUi.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .recoilClickable(RecoilKind.List, RectangleShape, onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape),
            ) {
                PersonAvatarImage(
                    coverCropPath = person.coverCropPath,
                    personName = person.name,
                    contentDescription = person.name,
                    fallbackIconSize = 20.dp,
                    requestSizePx = 128,
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = person.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed),
                    style = OneUi.type.listPrimary,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (person.faceCount == 1) {
                        stringResource(R.string.photo_count_single, person.faceCount)
                    } else {
                        stringResource(R.string.photo_count_multiple, person.faceCount)
                    },
                    style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                    color = c.onSurfaceVariant,
                )
            }

            if (similarity != null) {
                Text(
                    text = "${(similarity * 100).toInt()}%",
                    style = OneUi.type.chip.copy(fontFeatureSettings = "tnum"),
                    color = c.accent,
                )
            }

            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_ms_merge), // ONEUI-FALLBACK: merge
                contentDescription = null,
                tint = c.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                thickness = 0.5.dp,
                color = c.divider,
            )
        }
    }
}

/**
 * Bottom sheet to show & hide faces across the gallery.
 */
@Composable
fun HideShowFacesSheet(
    people: List<PersonEntity>,
    onDismissRequest: () -> Unit,
    onToggleVisibility: (personId: Long, isCurrentlyHidden: Boolean) -> Unit,
) {
    val c = OneUi.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    val unnamedLabel = stringResource(R.string.people_unnamed)

    val filteredPeople = remember(people, searchQuery, unnamedLabel) {
        if (searchQuery.isBlank()) people
        else people.filter {
            val display = it.name?.takeIf { n -> n.isNotBlank() } ?: unnamedLabel
            display.contains(searchQuery, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = c.background,
        dragHandle = { OneUiSheetHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SheetHeaderRow(
                    title = stringResource(R.string.people_hide_show_faces),
                    subtitle = stringResource(R.string.people_hide_faces_sub),
                    onDismiss = onDismissRequest,
                )

                PeopleSheetSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = stringResource(R.string.people_search_hint),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                if (filteredPeople.isNotEmpty()) {
                    item(key = "hide_show_card") {
                        OneUiCardGroup {
                            filteredPeople.forEachIndexed { index, person ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .recoilClickable(RecoilKind.List, RectangleShape) {
                                                onToggleVisibility(person.id, person.isHidden)
                                            }
                                            .padding(horizontal = 18.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .graphicsLayer { alpha = if (person.isHidden) 0.45f else 1f },
                                        ) {
                                            PersonAvatarImage(
                                                coverCropPath = person.coverCropPath,
                                                personName = person.name,
                                                contentDescription = person.name,
                                                fallbackIconSize = 20.dp,
                                                requestSizePx = 128,
                                            )
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = person.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed),
                                                style = OneUi.type.listPrimary,
                                                color = if (person.isHidden) c.onSurfaceVariant else c.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = when {
                                                    person.isHidden && person.faceCount == 1 -> stringResource(R.string.people_hidden_photos_count_one)
                                                    person.isHidden -> stringResource(R.string.people_hidden_photos_count_many, person.faceCount)
                                                    person.faceCount == 1 -> stringResource(R.string.photo_count_single, person.faceCount)
                                                    else -> stringResource(R.string.photo_count_multiple, person.faceCount)
                                                },
                                                style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                                                color = c.onSurfaceVariant,
                                            )
                                        }

                                        Icon(
                                            imageVector = ImageVector.vectorResource(
                                                if (person.isHidden) R.drawable.ic_ms_visibility_off else R.drawable.ic_ms_visibility, // ONEUI-FALLBACK: visibility
                                            ),
                                            contentDescription = stringResource(
                                                if (person.isHidden) R.string.people_cd_unhide_face else R.string.people_cd_hide_face,
                                            ),
                                            tint = if (person.isHidden) c.onSurfaceVariant else c.onSurface,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    if (index < filteredPeople.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 76.dp, end = 20.dp),
                                            thickness = 0.5.dp,
                                            color = c.divider,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hero card displayed at the top of PeopleScreen proposing proactive cluster merges.
 */
@Composable
fun MergeSuggestionHeroCard(
    suggestions: List<MergeSuggestionWithPersons>,
    onMerge: (MergeSuggestionWithPersons) -> Unit,
    onDismiss: (MergeSuggestionWithPersons) -> Unit,
    onCloseCard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (suggestions.isEmpty()) return

    val c = OneUi.colors
    var currentIndex by rememberSaveable(suggestions.size) { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, suggestions.lastIndex)
    val currentSuggestion = suggestions[safeIndex]
    val personA = currentSuggestion.personA
    val personB = currentSuggestion.personB

    OneUiCardGroup(
        modifier = modifier.padding(vertical = 6.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_merge), // ONEUI-FALLBACK: merge
                    contentDescription = null,
                    tint = c.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.people_same_person_title),
                    style = OneUi.type.sectionHeader.copy(fontSize = 17.sp),
                    color = c.onSurface,
                )
                Spacer(modifier = Modifier.weight(1f))

                if (suggestions.size > 1) {
                    Text(
                        text = stringResource(R.string.people_suggestion_counter, safeIndex + 1, suggestions.size),
                        style = OneUi.type.caption.copy(fontFeatureSettings = "tnum"),
                        color = c.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .recoilClickable(RecoilKind.Button, CircleShape, enabled = safeIndex > 0) {
                                if (safeIndex > 0) currentIndex = safeIndex - 1
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.ChevronRight),
                            contentDescription = stringResource(R.string.people_cd_prev_suggestion),
                            tint = if (safeIndex > 0) c.onSurface else c.onSurface.copy(alpha = 0.35f),
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = 180f },
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .recoilClickable(RecoilKind.Button, CircleShape, enabled = safeIndex < suggestions.lastIndex) {
                                if (safeIndex < suggestions.lastIndex) currentIndex = safeIndex + 1
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.ChevronRight),
                            contentDescription = stringResource(R.string.people_cd_next_suggestion),
                            tint = if (safeIndex < suggestions.lastIndex) c.onSurface else c.onSurface.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onCloseCard),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Close),
                        contentDescription = stringResource(R.string.people_cd_close_suggestions),
                        tint = c.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                PersonAvatarColumn(
                    person = personA,
                    modifier = Modifier.weight(1f),
                )

                val similarityPct = ((currentSuggestion.suggestion.similarity) * 100).toInt()
                Text(
                    text = stringResource(R.string.people_similarity_match, similarityPct),
                    style = OneUi.type.chip.copy(fontFeatureSettings = "tnum"),
                    color = c.accent,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )

                PersonAvatarColumn(
                    person = personB,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OneUiCapsuleButton(
                    text = stringResource(R.string.people_suggestion_different),
                    onClick = { onDismiss(currentSuggestion) },
                    modifier = Modifier.weight(1f),
                )
                OneUiAccentButton(
                    text = stringResource(R.string.people_suggestion_merge),
                    onClick = { onMerge(currentSuggestion) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

internal fun computePersonGridSpacingDp(gridCols: Int): Pair<Float, Float> = when {
    gridCols <= 3 -> 16f to 12f
    gridCols == 4 -> 12f to 8f
    else -> 8f to 6f
}

internal fun initialPhotoCountFontSp(gridCols: Int): Float = when {
    gridCols <= 2 -> 12f
    gridCols == 3 -> 11.5f
    gridCols == 4 -> 10.5f
    else -> 9.5f
}

internal fun nextFittedPhotoCountFontSp(
    currentSp: Float,
    didOverflowWidth: Boolean,
    minFontSp: Float = 8.0f,
): Float {
    if (!didOverflowWidth || currentSp <= minFontSp) return currentSp
    return (currentSp - 0.5f).coerceAtLeast(minFontSp)
}

/**
 * Single-line photo count subtitle for person cluster cards.
 */
@Composable
internal fun PersonPhotoCountText(
    count: Int,
    baseFontSizeSp: Float = 11.5f,
    minFontSizeSp: Float = 8.0f,
    color: Color = OneUi.colors.onSurfaceVariant,
    modifier: Modifier = Modifier,
) {
    val label = if (count == 1) {
        stringResource(R.string.photo_count_single, 1)
    } else {
        stringResource(R.string.photo_count_multiple, count)
    }
    var fontSizeSp by remember(label, baseFontSizeSp) { mutableFloatStateOf(baseFontSizeSp) }

    Text(
        text = label,
        style = OneUi.type.caption.copy(
            fontWeight = FontWeight.Normal,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp + 3f).sp,
            fontFeatureSettings = "tnum",
        ),
        color = color,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        onTextLayout = { layoutResult ->
            val nextSp = nextFittedPhotoCountFontSp(fontSizeSp, layoutResult.didOverflowWidth, minFontSizeSp)
            if (nextSp != fontSizeSp) {
                fontSizeSp = nextSp
            }
        },
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun PersonAvatarColumn(
    person: PersonEntity,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(20.dp)),
        ) {
            PersonAvatarImage(
                coverCropPath = person.coverCropPath,
                personName = person.name,
                contentDescription = person.name,
                fallbackIconSize = 28.dp,
                requestSizePx = 192,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = person.name?.takeIf { it.isNotBlank() } ?: stringResource(R.string.people_unnamed),
            style = OneUi.type.body.copy(fontWeight = FontWeight.Medium),
            color = c.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        PersonPhotoCountText(
            count = person.faceCount,
            baseFontSizeSp = 11.5f,
        )
    }
}

/**
 * Bottom sheet allowing the user to select one of this person's photos to be used as their feature/cover photo.
 */
@Composable
fun FeaturePhotoPickerSheet(
    person: PersonEntity,
    photos: List<CoreMediaEntity>,
    onDismissRequest: () -> Unit,
    onPhotoSelected: (CoreMediaEntity) -> Unit,
) {
    val c = OneUi.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val haptic = LocalHapticFeedback.current

    val currentCoverMediaId = remember(person.coverCropPath) {
        person.coverCropPath?.let { path ->
            val filename = path.substringAfterLast('/')
            Regex("""face_(\d+)_""").find(filename)?.groupValues?.getOrNull(1)?.toLongOrNull()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = c.background,
        dragHandle = { OneUiSheetHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                SheetHeaderRow(
                    title = stringResource(R.string.people_change_feature_photo),
                    subtitle = if (!person.name.isNullOrBlank()) {
                        stringResource(R.string.people_choose_feature_named, person.name)
                    } else {
                        stringResource(R.string.people_choose_feature_unnamed)
                    },
                    onDismiss = onDismissRequest,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (photos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.people_no_photos_for_person),
                        style = OneUi.type.body,
                        color = c.onSurfaceVariant,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .padding(horizontal = 10.dp)
                        .clip(OneUiShapes.TileSmall),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(
                        count = photos.size,
                        key = { photos[it].id },
                    ) { index ->
                        val media = photos[index]
                        val isCurrent = currentCoverMediaId == media.id
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .background(c.surfaceContainer)
                                .then(
                                    if (isCurrent) Modifier.border(BorderStroke(2.dp, c.accent), RectangleShape)
                                    else Modifier,
                                )
                                .recoilClickable(RecoilKind.Card, RectangleShape) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onPhotoSelected(media)
                                },
                        ) {
                            AsyncImage(
                                model = Uri.parse(media.uriString),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )

                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(22.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(c.accent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = OneUiIcons.painter(OneUiIcons.Check),
                                        contentDescription = stringResource(R.string.people_cd_current_feature),
                                        tint = OneUiGray.G01,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }

                            if (media.isVideo) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.62f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = ImageVector.vectorResource(R.drawable.ic_ms_play_arrow), // ONEUI-FALLBACK: play_arrow
                                        contentDescription = stringResource(R.string.cd_video),
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
