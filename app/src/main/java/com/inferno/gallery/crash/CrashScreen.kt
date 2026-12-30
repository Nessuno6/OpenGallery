package com.inferno.gallery.crash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiTextButton
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable

/**
 * Samsung One UI 9 crash recovery screen.
 * Flat 26dp cards, neutral One UI surfaces, capsule CTAs, and centered max-560dp adaptive width.
 */
@Composable
fun CrashScreen(
    crashReport: String,
    onShareLog: () -> Unit,
    onCreateIssue: () -> Unit,
    onRestartApp: () -> Unit,
    onCopyLog: () -> Unit,
) {
    val c = OneUi.colors
    val unknownErrorText = stringResource(R.string.crash_unknown_error)
    val unexpectedErrorText = stringResource(R.string.crash_unexpected_message)

    val exceptionType = remember(crashReport, unknownErrorText) {
        crashReport.lines()
            .firstOrNull { it.trimStart().startsWith("Type") }
            ?.substringAfter(": ")
            ?.substringAfterLast(".")
            ?: unknownErrorText
    }
    val exceptionMessage = remember(crashReport, unexpectedErrorText) {
        crashReport.lines()
            .firstOrNull { it.trimStart().startsWith("Message") }
            ?.substringAfter(": ")
            ?: unexpectedErrorText
    }

    var showFullLog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(c.negative.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Info),
                    contentDescription = null,
                    tint = c.negative,
                    modifier = Modifier.size(30.dp),
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.crash_title),
                style = OneUi.type.hero,
                color = c.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.crash_subtitle),
                style = OneUi.type.heroSubtitle,
                color = c.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
            )

            Spacer(Modifier.height(24.dp))

            // Flat 26dp One UI crash details card
            OneUiCardGroup {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = exceptionType,
                        style = OneUi.type.listPrimary.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = c.negative,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = exceptionMessage,
                        style = OneUi.type.listSecondary.copy(fontFamily = FontFamily.Monospace),
                        color = c.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    thickness = 0.5.dp,
                    color = c.divider,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .recoilClickable(RecoilKind.List, OneUiShapes.Mini) {
                            showFullLog = !showFullLog
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(if (showFullLog) R.string.crash_hide_log else R.string.crash_view_log),
                        style = OneUi.type.button,
                        color = c.accent,
                    )
                    OneUiTextButton(
                        text = stringResource(R.string.action_copy),
                        onClick = onCopyLog,
                    )
                }

                AnimatedVisibility(
                    visible = showFullLog,
                    enter = expandVertically(tween(OneUiDuration.Dialog, easing = OneUiEasing.Default)) +
                        fadeIn(tween(OneUiDuration.Short)),
                    exit = shrinkVertically(tween(OneUiDuration.Default, easing = OneUiEasing.Exit)) +
                        fadeOut(tween(OneUiDuration.Short)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                            .clip(OneUiShapes.TileSmall)
                            .background(c.background)
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp),
                    ) {
                        Text(
                            text = crashReport,
                            style = OneUi.type.caption.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                            ),
                            color = c.onSurface,
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Primary centered capsule CTA
            OneUiAccentButton(
                text = stringResource(R.string.crash_restart_app),
                onClick = onRestartApp,
                modifier = Modifier.widthIn(min = 220.dp),
            )

            Spacer(Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OneUiCapsuleButton(
                    text = stringResource(R.string.crash_create_issue),
                    onClick = onCreateIssue,
                )
                OneUiCapsuleButton(
                    text = stringResource(R.string.crash_share_log),
                    onClick = onShareLog,
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.crash_footer_hint),
                style = OneUi.type.caption,
                color = c.onSurfaceTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}
