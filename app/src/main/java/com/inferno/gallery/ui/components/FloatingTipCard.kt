// One UI 9 floating dismissible tip card (references/07 §7).
package com.inferno.gallery.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.oneUiGlassFallback
import com.inferno.gallery.ui.oneui.recoilClickable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Samsung One UI 9 one-time floating feature tip card (26dp glass fallback card, recoil capsule CTA).
 */
@Composable
fun FloatingTipCard(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    @DrawableRes iconResId: Int = OneUiIcons.SparkleAi,
    delayMillis: Long = 400L,
) {
    var isVisible by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val c = OneUi.colors

    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis)
        isVisible = true
    }

    val dismissAction: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isVisible = false
        coroutineScope.launch {
            delay(OneUiDuration.PopupExit.toLong())
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = scaleIn(tween(OneUiDuration.PopupEnter, easing = OneUiEasing.Default), initialScale = 0.8f) +
            fadeIn(tween(OneUiDuration.PopupAlpha, easing = LinearEasing)),
        exit = scaleOut(tween(OneUiDuration.PopupExit, easing = OneUiEasing.Exit), targetScale = 0.8f) +
            fadeOut(tween(OneUiDuration.PopupExit, easing = OneUiEasing.Exit)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .padding(horizontal = OneUiDimens.PageMargin)
                .oneUiGlassFallback(OneUiShapes.Card, elevation = OneUiDimens.ElevationLg)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(c.surfaceContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconResId),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = c.accent,
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title ?: stringResource(R.string.quick_tip),
                    style = OneUi.type.body.copy(fontWeight = FontWeight.Bold),
                    color = c.onSurface,
                )
                Text(
                    text = message,
                    style = OneUi.type.listSecondary,
                    color = c.onSurfaceVariant,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(c.surfaceContainer, CircleShape)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = dismissAction)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.tip_got_it),
                        style = OneUi.type.chip.copy(fontWeight = FontWeight.SemiBold),
                        color = c.onSurface,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .recoilClickable(RecoilKind.Button, CircleShape, onClick = dismissAction),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = OneUiIcons.painter(OneUiIcons.Close),
                        contentDescription = stringResource(R.string.cd_dismiss),
                        modifier = Modifier.size(16.dp),
                        tint = c.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
