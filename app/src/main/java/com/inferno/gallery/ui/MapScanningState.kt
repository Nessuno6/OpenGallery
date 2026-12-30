package com.inferno.gallery.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.inferno.gallery.R
import com.inferno.gallery.ui.components.PhotonEmptyState
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

@Composable
private fun OneUiMapSubpageHeader(
    title: String,
    onBackClick: () -> Unit,
) {
    val c = OneUi.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(OneUiDimens.ToolbarHeight)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(OneUiDimens.ActionSlot)
                .recoilClickable(RecoilKind.Button, CircleShape, onClick = onBackClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = OneUiIcons.painter(OneUiIcons.Back),
                contentDescription = stringResource(R.string.action_back),
                tint = c.onSurface,
                modifier = Modifier.size(OneUiDimens.IconSize),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = OneUi.type.subpageTitle,
            color = c.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
fun GpsScanningAnimation(
    scanState: GalleryViewModel.GpsScanState,
    onBackClick: () -> Unit
) {
    val c = OneUi.colors
    val state = scanState as? GalleryViewModel.GpsScanState.Scanning
    val total = state?.total ?: 0
    val processed = state?.processed ?: 0
    val progress = if (total > 0) (processed.toFloat() / total).coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Default),
        label = "gpsProgress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
    ) {
        OneUiMapSubpageHeader(
            title = stringResource(R.string.map_title),
            onBackClick = onBackClick,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = OneUiDimens.PageMargin),
            contentAlignment = Alignment.Center
        ) {
            OneUiCardGroup(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(c.accent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.5.dp,
                            color = c.accent,
                            trackColor = c.surfaceContainer,
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = stringResource(R.string.map_scanning_gps),
                        style = OneUi.type.sectionHeader.copy(fontWeight = FontWeight.SemiBold),
                        color = c.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(6.dp))

                    if (total > 0) {
                        Text(
                            text = stringResource(R.string.map_scanning_progress, processed, total),
                            style = OneUi.type.listSecondary.copy(fontFeatureSettings = "tnum"),
                            color = c.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = c.accent,
                            trackColor = c.surfaceContainer,
                            strokeCap = StrokeCap.Round,
                            drawStopIndicator = {},
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.map_preparing_index),
                            style = OneUi.type.listSecondary,
                            color = c.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NoGeotaggedPhotosState(onBackClick: () -> Unit) {
    val c = OneUi.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
    ) {
        OneUiMapSubpageHeader(
            title = stringResource(R.string.map_title),
            onBackClick = onBackClick,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            PhotonEmptyState(
                icon = ImageVector.vectorResource(OneUiIcons.Location),
                title = stringResource(R.string.map_no_location_title),
                subtitle = stringResource(R.string.map_no_location_desc),
                shape = OneUiShapes.Card
            )
        }
    }
}
