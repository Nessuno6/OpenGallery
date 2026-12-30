package com.inferno.gallery.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inferno.gallery.R
import com.inferno.gallery.data.PillLabelMode
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiFloatingBottomBar
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiNavIconMotion
import com.inferno.gallery.ui.oneui.OneUiNavItem
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.oneUiGlassFallback
import com.inferno.gallery.ui.oneui.recoilClickable
import dev.chrisbanes.haze.HazeState

/**
 * Samsung Gallery One UI 9 compact (<600dp) floating bottom navigation pill.
 *
 * Exact 4 tabs matching `VISUAL_SPEC.md` §2:
 *  1. Pictures (`OneUiNavIconMotion.Pop`) -> `photos`
 *  2. Albums (`OneUiNavIconMotion.DirectionalNudge`) -> `albums`
 *  3. Collections (`OneUiNavIconMotion.DirectionalNudge`) -> `collections`
 *  4. Menu (`OneUiNavIconMotion.Rotate`) -> opens `OneUiMenuSheet` without replacing active tab
 */
@Composable
fun OneUiGalleryBottomBar(
    currentRoute: String?,
    hazeState: HazeState,
    onNavigateToPictures: () -> Unit,
    onNavigateToAlbums: () -> Unit,
    onNavigateToCollections: () -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedIndex = when {
        currentRoute == "photos" || currentRoute == null -> 0
        currentRoute == "albums" || currentRoute.startsWith("album/") -> 1
        currentRoute == "collections" -> 2
        else -> 0
    }

    val picturesIcon = OneUiIcons.painter(OneUiIcons.Pictures)
    val albumsIcon = OneUiIcons.painter(OneUiIcons.Albums)
    val collectionsIcon = OneUiIcons.painter(OneUiIcons.Collections)
    val collectionsFilledIcon = OneUiIcons.painter(OneUiIcons.CollectionsFilled)
    val menuIcon = OneUiIcons.painter(OneUiIcons.Menu)

    val items = listOf(
        OneUiNavItem(
            label = "Pictures",
            icon = picturesIcon,
            selectedIcon = picturesIcon,
            iconMotion = OneUiNavIconMotion.Pop,
        ),
        OneUiNavItem(
            label = stringResource(R.string.nav_albums),
            icon = albumsIcon,
            selectedIcon = albumsIcon,
            iconMotion = OneUiNavIconMotion.DirectionalNudge,
        ),
        OneUiNavItem(
            label = stringResource(R.string.nav_collections),
            icon = collectionsIcon,
            selectedIcon = collectionsFilledIcon,
            iconMotion = OneUiNavIconMotion.DirectionalNudge,
        ),
        OneUiNavItem(
            label = "Menu",
            icon = menuIcon,
            selectedIcon = menuIcon,
            iconMotion = OneUiNavIconMotion.Rotate,
        ),
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Fit cleanly down to 300dp split-screen while targeting Samsung's measured 307dp width on phones
        val availablePerItem = ((maxWidth - 28.dp) / items.size).coerceIn(
            OneUiDimens.BottomNavItemMin,
            OneUiDimens.BottomNavItemTypical,
        )
        OneUiFloatingBottomBar(
            items = items,
            selectedIndex = selectedIndex,
            onSelect = { index ->
                when (index) {
                    0 -> onNavigateToPictures()
                    1 -> onNavigateToAlbums()
                    2 -> onNavigateToCollections()
                    3 -> onOpenMenu()
                }
            },
            hazeState = hazeState,
            itemWidth = availablePerItem,
        )
    }
}

/**
 * Backward-compatible One UI 9 floating navigation pill (used by Settings preview).
 * Delegates directly to [OneUiFloatingBottomBar] with One UI glass, recoil, and semantic icon motion.
 */
@Composable
fun FloatingNavigationPill(
    currentRoute: String?,
    onNavigateToPhotos: () -> Unit,
    onNavigateToAlbums: () -> Unit,
    onNavigateToCollections: () -> Unit,
    onNavigateToSearch: () -> Unit,
    showVideosTab: Boolean = false,
    showLabels: Boolean = false,
    labelMode: PillLabelMode = if (showLabels) PillLabelMode.ALL_LABELS else PillLabelMode.ICONS_ONLY,
    pillAlignment: Alignment = Alignment.Center,
    onNavigateToVideos: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    // Settings preview sits inside an ancestor hazeSource; never attach a live hazeEffect here
    // (doing so forms a cyclic RenderNode graph and overflows RenderThread stack on HWUI).
    val previewHazeState = remember { HazeState() }
    val selectedIndex = when {
        currentRoute == "photos" || currentRoute == null -> 0
        currentRoute == "albums" || currentRoute.startsWith("album") -> 1
        currentRoute == "collections" -> 2
        else -> 0
    }
    val picturesIcon = OneUiIcons.painter(OneUiIcons.Pictures)
    val albumsIcon = OneUiIcons.painter(OneUiIcons.Albums)
    val collectionsIcon = OneUiIcons.painter(OneUiIcons.Collections)
    val collectionsFilled = OneUiIcons.painter(OneUiIcons.CollectionsFilled)
    val menuIcon = OneUiIcons.painter(OneUiIcons.Menu)

    val items = listOf(
        OneUiNavItem("Pictures", picturesIcon, picturesIcon, OneUiNavIconMotion.Pop),
        OneUiNavItem(stringResource(R.string.nav_albums), albumsIcon, albumsIcon, OneUiNavIconMotion.DirectionalNudge),
        OneUiNavItem(stringResource(R.string.nav_collections), collectionsIcon, collectionsFilled, OneUiNavIconMotion.DirectionalNudge),
        OneUiNavItem("Menu", menuIcon, menuIcon, OneUiNavIconMotion.Rotate),
    )

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = pillAlignment,
    ) {
        OneUiFloatingBottomBar(
            items = items,
            selectedIndex = selectedIndex,
            onSelect = { idx ->
                when (idx) {
                    0 -> onNavigateToPhotos()
                    1 -> onNavigateToAlbums()
                    2 -> onNavigateToCollections()
                    3 -> onNavigateToSearch()
                }
            },
            hazeState = previewHazeState,
            iconOnly = labelMode == PillLabelMode.ICONS_ONLY,
            useBlurFallback = true,
        )
    }
}

/**
 * Backward-compatible One UI preview bar (used only by Settings dock style preview).
 * Styled as a detached One UI 9 floating glass capsule (never a full-width M3 bar).
 */
@Composable
fun FullWidthNavigationBar(
    currentRoute: String?,
    onNavigateToPhotos: () -> Unit,
    onNavigateToAlbums: () -> Unit,
    onNavigateToCollections: () -> Unit,
    onNavigateToSearch: () -> Unit,
    showVideosTab: Boolean = false,
    onNavigateToVideos: () -> Unit = {},
    modifier: Modifier = Modifier,
    barHeight: Dp = OneUiDimens.BottomNavHeight,
    applyNavigationInsets: Boolean = true,
) {
    val c = OneUi.colors
    val selectedIndex = when {
        currentRoute == "photos" || currentRoute == null -> 0
        currentRoute == "albums" || currentRoute.startsWith("album") -> 1
        currentRoute == "collections" -> 2
        else -> 0
    }
    val items = listOf(
        Triple("Pictures", OneUiIcons.Pictures, onNavigateToPhotos),
        Triple(stringResource(R.string.nav_albums), OneUiIcons.Albums, onNavigateToAlbums),
        Triple(stringResource(R.string.nav_collections), OneUiIcons.Collections, onNavigateToCollections),
        Triple("Menu", OneUiIcons.Menu, onNavigateToSearch),
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyNavigationInsets) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = OneUiDimens.BottomNavMaxWidth)
                .fillMaxWidth()
                .height(barHeight)
                .oneUiGlassFallback(CircleShape)
                .padding(horizontal = OneUiDimens.BottomNavPadding),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { idx, (label, iconRes, onClick) ->
                val selected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(barHeight - OneUiDimens.SelectedInset * 2)
                        .clip(CircleShape)
                        .then(if (selected) Modifier.background(c.selectedCapsule, CircleShape) else Modifier)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = OneUiIcons.painter(iconRes),
                            contentDescription = label,
                            tint = c.onSurface,
                            modifier = Modifier.size(OneUiDimens.IconSize),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = OneUi.type.navLabel.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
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
}

fun getMainTabRouteIndex(route: String?): Int {
    if (route == null) return -1
    val base = route.substringBefore('?').substringBefore('/')
    return when (base) {
        "photos" -> 0
        "videos" -> 1
        "albums" -> 2
        "collections" -> 3
        "search" -> 4
        else -> -1
    }
}

/**
 * One UI 9 tab content swap (references/06 §1):
 * Outgoing content cuts out fast (<=150ms linear fade); incoming fades and gently settles with OneUiEasing.Default.
 */
fun getEnterTransition(initialRoute: String?, targetRoute: String?): EnterTransition {
    val fromIdx = getMainTabRouteIndex(initialRoute)
    val toIdx = getMainTabRouteIndex(targetRoute)
    return when {
        fromIdx != -1 && toIdx != -1 && toIdx > fromIdx -> {
            slideInHorizontally(
                animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Default),
                initialOffsetX = { it / 16 },
            ) + fadeIn(tween(OneUiDuration.Default, easing = OneUiEasing.Default))
        }
        fromIdx != -1 && toIdx != -1 && toIdx < fromIdx -> {
            slideInHorizontally(
                animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Default),
                initialOffsetX = { -it / 16 },
            ) + fadeIn(tween(OneUiDuration.Default, easing = OneUiEasing.Default))
        }
        else -> fadeIn(tween(OneUiDuration.Short, easing = OneUiEasing.Default))
    }
}

fun getExitTransition(initialRoute: String?, targetRoute: String?): ExitTransition {
    return fadeOut(tween(OneUiDuration.Short, easing = LinearEasing))
}

/**
 * One UI 9 page push / pop transitions (`sesl_fragment_open/close_*`, references/08 §2).
 */
fun subScreenEnterTransition(): EnterTransition {
    return slideInHorizontally(
        animationSpec = tween(OneUiDuration.PushEnter, easing = OneUiEasing.Push),
        initialOffsetX = { full -> full },
    )
}

fun subScreenExitTransition(): ExitTransition {
    return slideOutHorizontally(
        animationSpec = tween(OneUiDuration.PushEnter, easing = OneUiEasing.Push),
        targetOffsetX = { full -> -full / 3 },
    ) + fadeOut(tween(OneUiDuration.PushExitFade, easing = LinearEasing))
}

fun subScreenPopEnterTransition(): EnterTransition {
    return slideInHorizontally(
        animationSpec = tween(OneUiDuration.PopEnter, easing = OneUiEasing.Default),
        initialOffsetX = { full -> -full / 3 },
    ) + fadeIn(tween(OneUiDuration.PushExitFade, easing = LinearEasing))
}

fun subScreenPopExitTransition(): ExitTransition {
    return slideOutHorizontally(
        animationSpec = tween(OneUiDuration.PopExit, easing = OneUiEasing.Default),
        targetOffsetX = { full -> full },
    )
}

fun albumOpenEnterTransition(): EnterTransition = subScreenEnterTransition()
fun albumOpenExitTransition(): ExitTransition = subScreenExitTransition()
fun albumClosePopEnterTransition(): EnterTransition = subScreenPopEnterTransition()
fun albumClosePopExitTransition(): ExitTransition = subScreenPopExitTransition()

fun collectionsSubScreenEnterTransition(): EnterTransition = subScreenEnterTransition()
fun collectionsSubScreenExitTransition(): ExitTransition = subScreenExitTransition()
fun collectionsSubScreenPopEnterTransition(): EnterTransition = subScreenPopEnterTransition()
fun collectionsSubScreenPopExitTransition(): ExitTransition = subScreenPopExitTransition()
