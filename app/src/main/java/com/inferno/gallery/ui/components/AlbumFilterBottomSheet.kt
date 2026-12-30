package com.inferno.gallery.ui.components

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import com.inferno.gallery.R
import com.inferno.gallery.data.AlbumMediaFilter
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

/**
 * One UI 9 bottom sheet for filtering album media (All / Photos / Videos / Favorites).
 *
 * - 28dp top corners, 32×4dp capsule drag handle, flat surface (tonalElevation = 0.dp).
 * - Grouped 26dp One UI card with radio rows and recoil press feedback.
 * - Max height <= 60% when window height < 480dp.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumFilterBottomSheet(
    selectedFilter: AlbumMediaFilter,
    onFilterSelected: (AlbumMediaFilter) -> Unit,
    onDismissRequest: () -> Unit
) {
    val c = OneUi.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val maxSheetHeight = if (screenHeightDp < 480) (screenHeightDp * 0.60f).dp else (screenHeightDp * 0.85f).dp

    val filterOptions = listOf(
        Triple(AlbumMediaFilter.ALL, stringResource(R.string.filter_all_media), R.drawable.ic_ms_photo_album),
        Triple(AlbumMediaFilter.PHOTOS, stringResource(R.string.filter_photos_only), R.drawable.ic_ms_image),
        Triple(AlbumMediaFilter.VIDEOS, stringResource(R.string.filter_videos_only), R.drawable.ic_ms_videocam),
        Triple(AlbumMediaFilter.FAVORITES, stringResource(R.string.filter_favorites_only), R.drawable.ic_ms_star_filled)
    )

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = c.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.42f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 32.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(c.onSurfaceVariant.copy(alpha = 0.35f))
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .heightIn(max = maxSheetHeight)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = OneUiDimens.PageMargin)
                .padding(bottom = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Filter),
                        contentDescription = null,
                        tint = c.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = stringResource(R.string.action_filter_album),
                        style = OneUi.type.subpageTitle,
                        color = c.onSurface
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainer)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onDismissRequest),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Close),
                        contentDescription = stringResource(R.string.action_close),
                        tint = c.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OneUiCardGroup {
                filterOptions.forEachIndexed { idx, (filter, title, iconRes) ->
                    OneUiSheetRadioRow(
                        label = title,
                        selected = filter == selectedFilter,
                        showDivider = idx < filterOptions.lastIndex,
                        leadingIcon = ImageVector.vectorResource(iconRes), // ONEUI-FALLBACK: filter_option
                        onClick = {
                            onFilterSelected(filter)
                            onDismissRequest()
                        }
                    )
                }
            }
        }
    }
}
