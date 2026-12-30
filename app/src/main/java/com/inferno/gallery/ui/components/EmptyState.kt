// One UI 9 empty state component (references/07 §17).
package com.inferno.gallery.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGray

/**
 * Samsung One UI 9 empty-state view: clean circular icon container (neutral surface, gray_40/accent glyph),
 * 19sp Bold title, 15sp gray body, optional capsule CTA, decelerate entrance (no M3E clover/bounce).
 */
@Composable
fun PhotonEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    @Suppress("UNUSED_PARAMETER") shape: Shape = CircleShape,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
) {
    val c = OneUi.colors
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val iconScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.85f,
        animationSpec = tween(OneUiDuration.PopupEnter, easing = OneUiEasing.Default),
        label = "emptyIconScale",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(OneUiDuration.PopupAlpha, easing = LinearEasing),
        label = "emptyContentAlpha",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(80.dp)
                .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
                .clip(CircleShape)
                .background(c.surface, CircleShape),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OneUiGray.G40,
                modifier = Modifier.size(40.dp),
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = title,
            style = OneUi.type.subpageTitle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
            color = c.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.alpha(contentAlpha),
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = subtitle,
            style = OneUi.type.body,
            color = c.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.alpha(contentAlpha),
        )

        if (action != null) {
            Spacer(Modifier.height(24.dp))
            Box(modifier = Modifier.alpha(contentAlpha)) {
                action()
            }
        }
    }
}
