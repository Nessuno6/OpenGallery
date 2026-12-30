// One UI 9 adaptive left navigation drawer / rail for >=600dp windows (references/09 §2).
package com.inferno.gallery.ui.oneui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

/**
 * One UI 9 adaptive left navigation drawer ↔ icon rail for windows ≥600dp wide (references/09 §2).
 *
 * - Width animates smoothly between [OneUiDimens.DrawerWidth] (280dp) and [OneUiDimens.RailWidth] (72dp).
 * - Background = page background ([OneUi.colors.background]), separated by space, never borders.
 * - Top row: ☰ collapse toggle and optional ⚙ settings icon (24dp glyphs, 16dp padding).
 * - Rows: 48dp tall, 24dp icon + 16sp label, 16dp rounded-rectangle selection pill ([OneUiShapes.TileSmall])
 *   with [OneUi.colors.selectedCapsule], 8dp horizontal inset from drawer edges, recoil + semantic icon motion.
 */
@Composable
fun OneUiAdaptiveNavDrawer(
    items: List<OneUiNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    menuIcon: Painter,
    modifier: Modifier = Modifier,
    settingsIcon: Painter? = null,
    onSettingsClick: (() -> Unit)? = null,
) {
    val c = OneUi.colors
    val drawerWidth by animateDpAsState(
        targetValue = if (expanded) OneUiDimens.DrawerWidth else OneUiDimens.RailWidth,
        animationSpec = tween(OneUiDuration.RecoilRelease, easing = OneUiEasing.Default),
        label = "oneUiDrawerWidth",
    )

    val prevIndexRef = remember { mutableIntStateOf(selectedIndex) }
    val travelDirRef = remember { mutableFloatStateOf(0f) }
    val switchTick = remember { mutableIntStateOf(0) }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex != prevIndexRef.intValue) {
            travelDirRef.floatValue = if (selectedIndex > prevIndexRef.intValue) 1f else -1f
            prevIndexRef.intValue = selectedIndex
            switchTick.intValue++
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(drawerWidth)
            .background(c.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(top = 8.dp, bottom = 12.dp),
    ) {
        // Top utility row: ☰ (collapse/expand) and ⚙ (settings)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = if (expanded) Arrangement.SpaceBetween else Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(OneUiDimens.ActionSlot)
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onToggleExpanded),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = menuIcon,
                    contentDescription = if (expanded) "Collapse navigation" else "Expand navigation",
                    tint = c.onSurface,
                    modifier = Modifier.size(OneUiDimens.IconSize),
                )
            }
            if (expanded && settingsIcon != null && onSettingsClick != null) {
                Box(
                    modifier = Modifier
                        .size(OneUiDimens.ActionSlot)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onSettingsClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = settingsIcon,
                        contentDescription = "Settings",
                        tint = c.onSurface,
                        modifier = Modifier.size(OneUiDimens.IconSize),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Navigation destination rows
        items.forEachIndexed { i, item ->
            val selected = i == selectedIndex
            val pulse = remember { Animatable(0f) }
            val iconAnim = remember { Animatable(1f) }
            val itemDir = remember { mutableFloatStateOf(0f) }

            LaunchedEffect(selected) {
                if (selected) {
                    pulse.snapTo(1f)
                    pulse.animateTo(0f, tween(OneUiDuration.RecoilRelease, easing = OneUiEasing.Default))
                }
            }
            LaunchedEffect(switchTick.intValue) {
                if (selected && switchTick.intValue > 0) {
                    itemDir.floatValue = travelDirRef.floatValue
                    iconAnim.snapTo(0f)
                    val easing = if (item.iconMotion == OneUiNavIconMotion.Pop) OneUiEasing.Overshoot else OneUiEasing.Default
                    iconAnim.animateTo(1f, tween(OneUiDuration.NavIconAnim, easing = easing))
                } else if (!selected) {
                    iconAnim.snapTo(1f)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .height(48.dp)
                    .clip(OneUiShapes.TileSmall)
                    .recoilClickable(RecoilKind.Button, OneUiShapes.TileSmall, role = Role.Tab) { onSelect(i) },
                contentAlignment = if (expanded) Alignment.CenterStart else Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .graphicsLayer { val s = 1f - 0.03f * pulse.value; scaleX = s; scaleY = s }
                            .background(
                                c.selectedCapsule.copy(alpha = c.selectedCapsule.alpha * (1f + 1.4f * pulse.value)),
                                OneUiShapes.TileSmall,
                            )
                    )
                }
                Row(
                    modifier = Modifier.padding(horizontal = if (expanded) 16.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center,
                ) {
                    Icon(
                        painter = if (selected) item.selectedIcon else item.icon,
                        contentDescription = if (expanded) null else item.label,
                        tint = c.onSurface,
                        modifier = Modifier
                            .size(OneUiDimens.IconSize)
                            .graphicsLayer {
                                val t = iconAnim.value
                                if (t == 1f) return@graphicsLayer
                                when (item.iconMotion) {
                                    OneUiNavIconMotion.Rotate -> rotationZ = -60f * (1f - t)
                                    OneUiNavIconMotion.Ring -> {
                                        transformOrigin = TransformOrigin(0.5f, 0.15f)
                                        rotationZ = sin(t.coerceIn(0f, 1f) * 3f * PI.toFloat()) * (1f - t.coerceIn(0f, 1f)) * -16f
                                    }
                                    OneUiNavIconMotion.Pop -> {
                                        val s = 0.88f + 0.12f * t
                                        scaleX = s
                                        scaleY = s
                                        translationY = -2.dp.toPx() * sin(t.coerceIn(0f, 1f) * PI.toFloat())
                                    }
                                    OneUiNavIconMotion.Tilt -> {
                                        val arch = sin(t.coerceIn(0f, 1f) * PI.toFloat())
                                        rotationZ = -12f * arch
                                        val s = 1f + 0.05f * arch
                                        scaleX = s
                                        scaleY = s
                                    }
                                    OneUiNavIconMotion.DirectionalNudge -> {
                                        translationY = -itemDir.floatValue * 3.dp.toPx() * (1f - t)
                                        val s = 0.90f + 0.10f * t
                                        scaleX = s
                                        scaleY = s
                                    }
                                }
                            },
                    )
                    AnimatedVisibility(
                        visible = expanded,
                        enter = fadeIn(tween(OneUiDuration.Short)),
                        exit = fadeOut(tween(OneUiDuration.RecoilPress)),
                    ) {
                        Row {
                            Spacer(Modifier.width(16.dp))
                            Text(
                                text = item.label,
                                style = OneUi.type.listPrimary.copy(
                                    fontSize = 16.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = c.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Settings button at bottom of collapsed rail for quick access
        if (!expanded && settingsIcon != null && onSettingsClick != null) {
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(OneUiDimens.ActionSlot)
                    .recoilClickable(RecoilKind.Button, CircleShape, onClick = onSettingsClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = settingsIcon,
                    contentDescription = "Settings",
                    tint = c.onSurface,
                    modifier = Modifier.size(OneUiDimens.IconSize),
                )
            }
        }
    }
}
