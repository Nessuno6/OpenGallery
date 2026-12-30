package com.inferno.gallery.ui.editor.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.inferno.gallery.R
import com.inferno.gallery.ui.editor.model.EditorTab
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDarkColors
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

/**
 * Samsung One UI 9 Photo Editor floating capsule dock on true-black canvas.
 */
@Composable
fun EditorBottomTabs(
    selectedTab: EditorTab,
    onSelectTab: (EditorTab) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = OneUiDarkColors.accent

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(OneUiGray.G100)
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Floating One UI dark capsule container for studio tabs
            LazyRow(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(OneUiGray.G95),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(EditorTab.entries) { tab ->
                    val isSelected = tab == selectedTab
                    val containerColor by animateColorAsState(
                        targetValue = if (isSelected) accent.copy(alpha = 0.22f) else Color.Transparent,
                        animationSpec = tween(OneUiDuration.Short, easing = OneUiEasing.Default),
                        label = "editorTabBg"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) accent else OneUiGray.G40,
                        animationSpec = tween(OneUiDuration.Short, easing = OneUiEasing.Default),
                        label = "editorTabFg"
                    )

                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(containerColor)
                            .recoilClickable(RecoilKind.Button, CircleShape) { onSelectTab(tab) }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = tab.iconRes),
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        val tabLabel = when (tab) {
                            EditorTab.AUTO -> stringResource(R.string.editor_tab_suggestions)
                            EditorTab.CROP -> stringResource(R.string.editor_tab_crop)
                            EditorTab.ADJUST -> stringResource(R.string.editor_tab_adjust)
                            EditorTab.MARKUP -> stringResource(R.string.editor_tab_markup)
                            EditorTab.FILTERS -> stringResource(R.string.editor_tab_filters)
                            EditorTab.MORE -> stringResource(R.string.editor_tab_more)
                        }
                        Text(
                            text = tabLabel,
                            style = OneUi.type.chip.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip
                        )
                    }
                }
            }

            // Detached circular Tool Search capsule
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(OneUiGray.G95)
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onOpenSearch),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Search),
                    contentDescription = stringResource(R.string.editor_cd_tool_search),
                    tint = OneUiGray.G01,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
