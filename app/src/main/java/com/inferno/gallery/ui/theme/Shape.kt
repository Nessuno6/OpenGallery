@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.inferno.gallery.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiShapes

/**
 * One UI 9 shape scale bridged into MaterialTheme.shapes.
 *
 * One UI 9 corner radii (references/04):
 *   None 0dp · Mini 8dp · Thumb 12dp · TileSmall 16dp · Card 26dp · Panel/Sheet 28dp · Full Capsule (999dp)
 *
 * All legacy symbol names are retained so existing screens compile cleanly while inheriting One UI 9 radii.
 */

// ── Family: None (0dp — fully square, edge-to-edge media) ────────────────────
val ShapeNone: Shape = RectangleShape

// ── Family: Mini / Extra small (8dp — compact tags, small badges) ────────────
val ShapeExtraSmall = OneUiShapes.Mini

// ── Family: Thumb / Small (12dp — thumbnails, compact controls) ──────────────
val ShapeSmall = OneUiShapes.Thumb

// ── Family: TileSmall / Medium (16dp — drawer selection pill, small tiles) ───
val ShapeMedium = OneUiShapes.TileSmall

// ── Family: Card / Large (26dp — One UI 9 standard flat card radius) ─────────
val ShapeCard = OneUiShapes.Card
val ShapeLarge = OneUiShapes.Card
val ShapeLargeIncreased = OneUiShapes.Card

// ── Family: Panel / Extra large (28dp — bottom sheets, large panels) ─────────
val ShapeExtraLarge = OneUiShapes.Panel
val ShapeExtraLargeIncreased = OneUiShapes.Panel
val ShapeExtraExtraLarge = RoundedCornerShape(46.dp) // One UI 9 large floating panel token

// ── Family: Full (100% — buttons, chips, FABs, pills) ────────────────────────
val ShapeFull: Shape = CircleShape

/** Top-only 28dp rounding — One UI 9 bottom sheets. */
val ShapeEdgeTop: Shape = RoundedCornerShape(
    topStart = 28.dp,
    topEnd = 28.dp,
    bottomStart = 0.dp,
    bottomEnd = 0.dp,
)

/**
 * Connected segmented pill geometry matching One UI 9 capsule groups.
 */
fun getSegmentShape(
    index: Int,
    total: Int,
    outerCorner: Dp = 26.dp,
    innerCorner: Dp = 8.dp,
): Shape {
    return when {
        total <= 1 -> CircleShape
        index == 0 -> RoundedCornerShape(
            topStart = outerCorner,
            bottomStart = outerCorner,
            topEnd = innerCorner,
            bottomEnd = innerCorner,
        )
        index == total - 1 -> RoundedCornerShape(
            topStart = innerCorner,
            bottomStart = innerCorner,
            topEnd = outerCorner,
            bottomEnd = outerCorner,
        )
        else -> RoundedCornerShape(innerCorner)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Spacing tokens — One UI 9 spacing scale (4/8/10/12/16/24dp)
// ─────────────────────────────────────────────────────────────────────────────
object SpacingTokens {
    val XS = 4.dp
    val S = 8.dp
    val Page = OneUiDimens.PageMargin // 10.dp
    val M = 12.dp
    val L = 16.dp
    val XL = 24.dp
    val XXL = 32.dp
}

// ─────────────────────────────────────────────────────────────────────────────
//  Icon size tokens — One UI 9 24dp baseline
// ─────────────────────────────────────────────────────────────────────────────
object IconSizeTokens {
    val S = 16.dp
    val M = 20.dp
    val L = OneUiDimens.IconSize // 24.dp
    val XL = 32.dp
    val XXL = 48.dp
}

/**
 * The [Shapes] instance consumed by [MaterialExpressiveTheme], mapping One UI 9 radii into M3 slots.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val AppShapes = Shapes(
    extraSmall = ShapeExtraSmall,
    small = ShapeSmall,
    medium = ShapeMedium,
    large = ShapeLarge,
    largeIncreased = ShapeLargeIncreased,
    extraLarge = ShapeExtraLarge,
    extraLargeIncreased = ShapeExtraLargeIncreased,
    extraExtraLarge = ShapeExtraExtraLarge,
)
