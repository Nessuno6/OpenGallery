// One UI content components: card group, list row, section label, capsule buttons, chips, search pill,
// suggestion card, stat tile, switch. (references/07)
package com.inferno.gallery.ui.oneui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

/** Grouped card: surface colour, 26dp radius, no shadow/border. Put OneUiListRow()s inside. */
@Composable
fun OneUiCardGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(OneUiShapes.Card).background(OneUi.colors.surface), content = content)
}

/** Section label between cards: 13sp medium/semibold gray, 24dp start inset (minus the 10dp page margin = 14dp). */
@Composable
fun OneUiSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = OneUi.type.sectionLabel,
        color = OneUi.colors.onSurfaceVariant,
        modifier = modifier.padding(start = 14.dp, top = 16.dp, bottom = 8.dp),
    )
}

/**
 * List row. leadingCircleColor != null → Settings-style 28dp coloured circle with a white glyph.
 * value → shown in accent blue under the title; summary → gray. No trailing chevron (One UI omits it).
 */
@Composable
fun OneUiListRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    value: String? = null,
    leadingIcon: Painter? = null,
    leadingCircleColor: Color? = null,
    showDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = OneUi.colors
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = if (summary != null || value != null) OneUiDimens.ListRowDouble else OneUiDimens.ListRowSingle)
                .then(if (onClick != null) Modifier.recoilClickable(RecoilKind.List, RectangleShape, onClick = onClick) else Modifier)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                if (leadingCircleColor != null) {
                    Box(Modifier.size(28.dp).background(leadingCircleColor, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(leadingIcon, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Icon(leadingIcon, null, tint = c.onSurface, modifier = Modifier.size(OneUiDimens.IconSize))
                }
                Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = OneUi.type.listPrimary, color = c.onSurface)
                if (value != null) Text(value, style = OneUi.type.listSecondary, color = c.accent)
                if (summary != null) Text(summary, style = OneUi.type.listSecondary, color = c.onSurfaceVariant)
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            }
        }
        if (showDivider) {
            // Hairline inset to the text start (20 + 28/24 + 16), never full width.
            HorizontalDivider(
                Modifier.padding(start = if (leadingIcon != null) 64.dp else 20.dp, end = 20.dp),
                thickness = 0.5.dp,
                color = c.divider,
            )
        }
    }
}

/**
 * One UI 9 switch (references/07 §10):
 * Solid 44×24dp pill track (CircleShape) with a solid 20dp #FCFCFF circular thumb inset 2dp (2dp OFF → 22dp ON).
 * OFF track = solid #A3A3A7 (light) / #4D4D52 (dark); ON track = solid #387AFF (light) / #528BFF (dark).
 * No hollow outline ring. Thumb travel 250ms OneUiEasing.Default.
 */
@Composable
fun OneUiSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = OneUi.colors
    val offTrack = if (c.isDark) OneUiGray.G70 else OneUiGray.G40
    val trackColor by animateColorAsState(
        targetValue = if (checked) c.accent else offTrack,
        animationSpec = tween(OneUiDuration.Switch, easing = OneUiEasing.Default),
        label = "oneUiSwitchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = tween(OneUiDuration.Switch, easing = OneUiEasing.Default),
        label = "oneUiSwitchThumb",
    )
    val interactiveMod = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .size(width = 44.dp, height = 24.dp)
            .clip(CircleShape)
            .background(trackColor, CircleShape)
            .then(interactiveMod),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(OneUiGray.G01, CircleShape)
        )
    }
}

/** Default tonal capsule button ("Set goal", "Merge", "Close all"). */
@Composable
fun OneUiCapsuleButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val c = OneUi.colors
    Box(
        modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .background(c.surfaceContainer)
            .recoilClickable(RecoilKind.Button, CircleShape, enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = OneUi.type.button, color = c.onSurface.copy(alpha = if (enabled) 1f else 0.4f))
    }
}

/** Primary accent capsule button (e.g. primary confirm in dialogs/onboarding). */
@Composable
fun OneUiAccentButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val c = OneUi.colors
    Box(
        modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .background(c.accent.copy(alpha = if (enabled) 1f else 0.4f))
            .recoilClickable(RecoilKind.Button, CircleShape, enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = OneUi.type.button, color = OneUiGray.G01)
    }
}

/** Accent text button ("Check now", "Focus mode"). */
@Composable
fun OneUiTextButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier
            .clip(CircleShape)
            .recoilClickable(RecoilKind.Button, CircleShape, enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(text, style = OneUi.type.button, color = OneUi.colors.accent.copy(alpha = if (enabled) 1f else 0.4f))
    }
}

/** Filter / segment chip: selected = gray capsule, unselected = text only. */
@Composable
fun OneUiChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = OneUi.colors
    Box(
        modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(if (selected) c.selectedCapsule else Color.Transparent)
            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = OneUi.type.chip, color = if (selected) c.onSurface else c.onSurfaceVariant)
    }
}

/** Bottom search / quick-add pill: ≈64% width × 46dp, glass, 8dp above safe bottom. */
@Composable
fun OneUiSearchPill(
    placeholder: String,
    searchIcon: Painter,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    trailingIcon: Painter? = null,
    onTrailing: () -> Unit = {},
    onClick: () -> Unit,
) {
    val c = OneUi.colors
    Row(
        modifier
            .fillMaxWidth(OneUiDimens.InputPillWidthFraction)
            .height(OneUiDimens.InputPillHeight)
            .oneUiGlass(hazeState, CircleShape)
            .recoilClickable(RecoilKind.Button, CircleShape, onClick = onClick)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(searchIcon, null, tint = c.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            placeholder,
            style = OneUi.type.listPrimary.copy(fontSize = OneUi.type.listPrimary.fontSize * 0.94f),
            color = c.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (trailingIcon != null) {
            Box(
                Modifier.size(OneUiDimens.ActionSlot).recoilClickable(RecoilKind.Button, CircleShape, onClick = onTrailing),
                contentAlignment = Alignment.Center,
            ) {
                Icon(trailingIcon, null, tint = c.onSurface, modifier = Modifier.size(OneUiDimens.IconSize))
            }
        }
    }
}

/** Dismissible suggestion card: ✕ top-end, centred bold title, gray body, tonal capsule CTA. */
@Composable
fun OneUiSuggestionCard(
    title: String,
    body: String?,
    cta: String,
    closeIcon: Painter,
    onCta: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    Box(modifier.fillMaxWidth().clip(OneUiShapes.Card).background(c.surface).padding(20.dp)) {
        Box(
            Modifier.align(Alignment.TopEnd).size(28.dp).recoilClickable(RecoilKind.Button, CircleShape, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Icon(closeIcon, "Dismiss", tint = c.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        Column(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, style = OneUi.type.body.copy(fontWeight = FontWeight.Bold), color = c.onSurface, textAlign = TextAlign.Center)
            if (body != null) Text(body, style = OneUi.type.listSecondary, color = c.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            OneUiCapsuleButton(cta, onClick = onCta)
        }
    }
}

/** Dashboard stat tile: caption, big numeral, status word. */
@Composable
fun OneUiStatTile(
    caption: String,
    value: String,
    status: String? = null,
    statusColor: Color = OneUi.colors.positive,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val c = OneUi.colors
    Column(
        modifier
            .clip(OneUiShapes.Card)
            .background(c.surface)
            .then(if (onClick != null) Modifier.recoilClickable(RecoilKind.Card, OneUiShapes.Card, onClick = onClick) else Modifier)
            .padding(18.dp),
    ) {
        Text(caption, style = OneUi.type.sectionLabel, color = c.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        Text(value, style = OneUi.type.displayBold, color = c.onSurface)
        if (status != null) Text(status, style = OneUi.type.listSecondary, color = statusColor)
    }
}
