package com.inferno.gallery.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.inferno.gallery.BuildConfig
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiDimens
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiListRow
import com.inferno.gallery.ui.oneui.OneUiSectionLabel
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiSwitch
import com.inferno.gallery.ui.utils.tick
import com.inferno.gallery.update.UpdateManager
import com.inferno.gallery.update.UpdateState

private const val OPEN_GALLERY_REPO_URL = "https://github.com/Nessuno6/OpenGallery"
private const val OPEN_GALLERY_ISSUES_URL = "https://github.com/Nessuno6/OpenGallery/issues"
private const val UPSTREAM_PHOTON_REPO_URL = "https://github.com/Bn5prS/Photon_Gallery"

/**
 * One UI 9 About & Updates content for Open Gallery.
 * Preserves upstream Photon Gallery attribution & open-source licenses.
 */
@Composable
fun AboutScreenContent(
    autoCheckUpdates: Boolean,
    updateState: UpdateState = UpdateState.Idle,
    onAutoCheckUpdatesChange: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateLog: () -> Unit = {},
    onOpenLicenses: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = OneUi.colors
    val uriHandler = LocalUriHandler.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = OneUiDimens.PageMargin, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── 1. Hero App Brand Card ───────────────────────────────────────────
        OneUiCardGroup {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(OneUiShapes.TileSmall)
                        .background(c.accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_launcher_monochrome),
                        contentDescription = "Open Gallery Logo",
                        tint = c.accent,
                        modifier = Modifier
                            .size(88.dp)
                            .graphicsLayer(scaleX = 1.55f, scaleY = 1.55f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Open Gallery",
                    style = OneUi.type.sectionHeader.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                    color = c.onSurface,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "One UI 9 fork of Photon Gallery by Nessuno6",
                    style = OneUi.type.listSecondary,
                    color = c.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(c.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} · Build ${BuildConfig.VERSION_CODE}",
                        style = OneUi.type.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = c.accent
                    )
                }

                when (updateState) {
                    is UpdateState.UpdateAvailable -> {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.update_status_available, updateState.info.latestVersion),
                            style = OneUi.type.listSecondary.copy(fontWeight = FontWeight.SemiBold),
                            color = c.accent,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OneUiAccentButton(
                            text = "Download v${updateState.info.latestVersion}",
                            onClick = {
                                haptic.tick()
                                UpdateManager.downloadAndInstall(context, updateState.info, scope)
                            }
                        )
                    }
                    is UpdateState.Downloading -> {
                        Spacer(modifier = Modifier.height(16.dp))
                        val pct = (updateState.progress * 100f).toInt().coerceIn(0, 100)
                        Text(
                            text = "Downloading v${updateState.info.latestVersion} · $pct%",
                            style = OneUi.type.listSecondary,
                            color = c.accent
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { updateState.progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = c.accent,
                            trackColor = c.surfaceContainer,
                            strokeCap = StrokeCap.Round
                        )
                    }
                    is UpdateState.ReadyToInstall -> {
                        Spacer(modifier = Modifier.height(16.dp))
                        OneUiAccentButton(
                            text = "Install v${updateState.info.latestVersion}",
                            onClick = {
                                haptic.tick()
                                UpdateManager.installApk(context, updateState.apkFile)
                            }
                        )
                    }
                    else -> Unit
                }
            }
        }

        // ── 2. Updates & Delivery Card ───────────────────────────────────────
        Column(modifier = Modifier.fillMaxWidth()) {
            OneUiSectionLabel(text = stringResource(R.string.about_updates_delivery))
            OneUiCardGroup {
                val isAccentStatus = updateState is UpdateState.UpdateAvailable ||
                    updateState is UpdateState.ReadyToInstall ||
                    updateState is UpdateState.Checking ||
                    updateState is UpdateState.UpToDate
                val updateSubtitle = when (updateState) {
                    is UpdateState.Checking -> stringResource(R.string.update_status_checking)
                    is UpdateState.UpdateAvailable -> stringResource(R.string.update_status_available, updateState.info.latestVersion)
                    is UpdateState.Downloading -> "Downloading v${updateState.info.latestVersion} (${(updateState.progress * 100).toInt()}%)"
                    is UpdateState.UpToDate -> stringResource(R.string.update_status_uptodate, BuildConfig.VERSION_NAME)
                    is UpdateState.ReadyToInstall -> stringResource(R.string.update_status_downloaded, updateState.info.latestVersion)
                    is UpdateState.Error -> updateState.message
                    is UpdateState.Idle -> stringResource(R.string.update_status_build, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)
                }

                OneUiListRow(
                    title = stringResource(R.string.about_check_updates),
                    value = if (isAccentStatus) updateSubtitle else null,
                    summary = if (!isAccentStatus) updateSubtitle else null,
                    leadingIcon = OneUiIcons.painter(OneUiIcons.Refresh),
                    showDivider = true,
                    onClick = {
                        haptic.tick()
                        onCheckForUpdates()
                    }
                )
                OneUiListRow(
                    title = "Release notes / Changelog",
                    summary = stringResource(R.string.about_update_log_sub),
                    leadingIcon = OneUiIcons.painter(OneUiIcons.Info),
                    showDivider = true,
                    onClick = {
                        haptic.tick()
                        onOpenUpdateLog()
                    }
                )
                OneUiListRow(
                    title = stringResource(R.string.about_auto_check),
                    summary = "Checks GitHub Releases automatically every 24 hours",
                    leadingIcon = OneUiIcons.painter(OneUiIcons.Download),
                    showDivider = false,
                    trailing = {
                        OneUiSwitch(
                            checked = autoCheckUpdates,
                            onCheckedChange = null
                        )
                    },
                    onClick = {
                        haptic.tick()
                        onAutoCheckUpdatesChange(!autoCheckUpdates)
                    }
                )
            }
        }

        // ── 3. Project, Repository & Attribution Card ────────────────────────
        Column(modifier = Modifier.fillMaxWidth()) {
            OneUiSectionLabel(text = stringResource(R.string.about_project_opensource))
            OneUiCardGroup {
                OneUiListRow(
                    title = "Open Gallery on GitHub",
                    value = "github.com/Nessuno6/OpenGallery",
                    leadingIcon = OneUiIcons.painter(R.drawable.ic_github),
                    showDivider = true,
                    onClick = {
                        haptic.tick()
                        uriHandler.openUri(OPEN_GALLERY_REPO_URL)
                    }
                )
                OneUiListRow(
                    title = stringResource(R.string.setting_report_bug),
                    summary = "github.com/Nessuno6/OpenGallery/issues",
                    leadingIcon = OneUiIcons.painter(R.drawable.ic_ms_bug_report),
                    showDivider = true,
                    onClick = {
                        haptic.tick()
                        uriHandler.openUri(OPEN_GALLERY_ISSUES_URL)
                    }
                )
                OneUiListRow(
                    title = "Upstream: Photon Gallery",
                    summary = "Originally created by Bn5prS · Open-source attribution preserved",
                    leadingIcon = OneUiIcons.painter(OneUiIcons.Collections),
                    showDivider = true,
                    onClick = {
                        haptic.tick()
                        uriHandler.openUri(UPSTREAM_PHOTON_REPO_URL)
                    }
                )
                OneUiListRow(
                    title = stringResource(R.string.about_licenses),
                    summary = stringResource(R.string.about_licenses_sub),
                    leadingIcon = OneUiIcons.painter(R.drawable.ic_ms_description),
                    showDivider = true,
                    onClick = {
                        haptic.tick()
                        onOpenLicenses()
                    }
                )
                OneUiListRow(
                    title = stringResource(R.string.setting_privacy_policy),
                    summary = stringResource(R.string.setting_privacy_policy_sub),
                    leadingIcon = OneUiIcons.painter(OneUiIcons.Lock),
                    showDivider = false,
                    onClick = {
                        haptic.tick()
                        onOpenPrivacy()
                    }
                )
            }
        }

        // ── 4. Quick Links Capsule Row ───────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OneUiCapsuleButton(
                text = "GitHub Repo",
                modifier = Modifier.weight(1f),
                onClick = {
                    haptic.tick()
                    uriHandler.openUri(OPEN_GALLERY_REPO_URL)
                }
            )
            OneUiCapsuleButton(
                text = "Upstream",
                modifier = Modifier.weight(1f),
                onClick = {
                    haptic.tick()
                    uriHandler.openUri(UPSTREAM_PHOTON_REPO_URL)
                }
            )
        }

        // ── 5. Clean Footer Attribution ──────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Open Gallery · One UI 9 Fork of Photon Gallery",
                style = OneUi.type.caption,
                color = c.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Maintained by Nessuno6 · Based on Photon Gallery by Bn5prS",
                style = OneUi.type.caption,
                color = c.onSurfaceTertiary,
                textAlign = TextAlign.Center
            )
        }
    }
}
