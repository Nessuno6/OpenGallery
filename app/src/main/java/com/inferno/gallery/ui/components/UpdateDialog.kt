package com.inferno.gallery.ui.components

import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiCapsuleButton
import com.inferno.gallery.ui.oneui.OneUiDialog
import com.inferno.gallery.ui.oneui.OneUiDuration
import com.inferno.gallery.ui.oneui.OneUiEasing
import com.inferno.gallery.ui.oneui.OneUiGray
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiShapes
import com.inferno.gallery.ui.oneui.OneUiTextButton
import com.inferno.gallery.ui.oneui.RecoilKind
import com.inferno.gallery.ui.oneui.recoilClickable
import com.inferno.gallery.ui.theme.OfficialM3Shapes
import com.inferno.gallery.update.UpdateManager
import com.inferno.gallery.update.UpdateState

data class ChangelogSection(
    val title: String,
    val iconRes: Int,
    val shape: Shape = OfficialM3Shapes.Clover4Leaf,
    val items: List<String>
)

private val EMOJI_AND_SYMBOLS_REGEX = Regex(
    """[\p{So}\p{Sk}\uFE0F\u200D\u20E3]|[\uD83C-\uDBFF\uDC00-\uDFFF]|[\u2600-\u27BF]"""
)

internal fun stripEmojis(text: String): String {
    return text.replace(EMOJI_AND_SYMBOLS_REGEX, "")
        .replace(Regex("""\s+"""), " ")
        .trim()
}

internal fun resolveSectionIconAndShape(title: String): Pair<Int, Shape> {
    val t = title.lowercase()
    return when {
        t.contains("people") || t.contains("face") || t.contains("person") ->
            R.drawable.ic_ms_person to OfficialM3Shapes.Cookie12Sided

        t.contains("edit") || t.contains("markup") || t.contains("paint") || t.contains("draw") || t.contains("annotation") ->
            R.drawable.ic_ms_edit to OfficialM3Shapes.Burst

        t.contains("notification") || t.contains("alert") || t.contains("schedule") ->
            R.drawable.ic_ms_schedule to OfficialM3Shapes.Sunny

        t.contains("fix") || t.contains("bug") || t.contains("crash") || t.contains("stability") || t.contains("issue") ->
            R.drawable.ic_ms_bug_report to OfficialM3Shapes.Cookie7Sided

        t.contains("privacy") || t.contains("vault") || t.contains("secure") || t.contains("safety") || t.contains("lock") ->
            R.drawable.ic_ms_shield_lock to OfficialM3Shapes.Clover4Leaf

        t.contains("perf") || t.contains("speed") || t.contains("fast") || t.contains("search") || t.contains("index") ->
            R.drawable.ic_ms_bolt to OfficialM3Shapes.Boom

        t.contains("album") || t.contains("pin") || t.contains("folder") ->
            R.drawable.ic_ms_photo_album to OfficialM3Shapes.Cookie9Sided

        t.contains("view") || t.contains("fullscreen") || t.contains("player") ->
            R.drawable.ic_ms_visibility to OfficialM3Shapes.SoftBurst

        t.contains("font") || t.contains("type") ->
            R.drawable.ic_ms_text_fields to OfficialM3Shapes.SoftBoom

        t.contains("layout") || t.contains("grid") || t.contains("mosaic") ->
            R.drawable.ic_ms_grid_view to OfficialM3Shapes.PuffyDiamond

        t.contains("favorite") ->
            R.drawable.ic_ms_favorite_filled to OfficialM3Shapes.Heart

        else ->
            R.drawable.ic_ms_auto_fix_high to OfficialM3Shapes.Clover8Leaf
    }
}

internal fun parseChangelog(raw: String): List<ChangelogSection> {
    if (raw.isBlank()) return emptyList()

    val lines = raw.lines().map { it.trim() }.filter { it.isNotBlank() }
    val hasSectionHeaders = lines.any { it.startsWith("#") || it.startsWith("**Features") || it.startsWith("**Bug Fixes") }

    if (hasSectionHeaders) {
        val sections = mutableListOf<ChangelogSection>()
        var currentTitle: String? = null
        val currentItems = mutableListOf<String>()

        fun flushSection() {
            val title = currentTitle ?: return
            val lowerTitle = title.lowercase()
            if (lowerTitle.contains("apk") || lowerTitle.contains("download") || lowerTitle.contains("checksum") || lowerTitle.contains("asset")) {
                currentItems.clear()
                return
            }
            if (currentItems.isNotEmpty()) {
                val (iconRes, shape) = resolveSectionIconAndShape(title)
                sections.add(ChangelogSection(title, iconRes, shape, currentItems.toList()))
                currentItems.clear()
            }
        }

        for (line in lines) {
            val isHeader = line.startsWith("#") || (line.startsWith("**") && line.endsWith("**") && line.length < 50)
            if (isHeader) {
                flushSection()
                val rawTitle = line.trim('#', '*', ' ').replace("**", "").trim()
                currentTitle = stripEmojis(rawTitle)
            } else {
                val cleaned = cleanChangelogItem(line)
                if (cleaned.isNotBlank() && !isIgnoredLine(cleaned)) {
                    currentItems.add(cleaned)
                }
            }
        }
        flushSection()
        val isGenericTitle = { t: String ->
            val lower = t.lowercase()
            lower.contains("what's changed") || lower.contains("whats changed") || lower.contains("release note") ||
                lower.contains("changelog") || lower.contains("highlights") || lower.contains("what’s new") || lower.contains("whats new")
        }
        if (sections.isNotEmpty() && !sections.all { isGenericTitle(it.title) }) {
            return sections
        }
    }

    val features = mutableListOf<String>()
    val fixes = mutableListOf<String>()
    val other = mutableListOf<String>()

    for (line in lines) {
        if (line.startsWith("#") || (line.startsWith("**") && line.endsWith("**") && line.length < 50)) continue
        val cleaned = cleanChangelogItem(line)
        if (cleaned.isBlank() || isIgnoredLine(cleaned)) continue

        val lower = cleaned.lowercase()
        when {
            lower.startsWith("fix") || lower.contains("bug") || lower.contains("crash") ||
                lower.contains("resolve") || lower.contains("issue") || lower.contains("error") -> {
                fixes.add(cleaned)
            }
            lower.startsWith("feat") || lower.startsWith("add") || lower.startsWith("new") ||
                lower.contains("redesign") || lower.contains("support") || lower.contains("implement") -> {
                features.add(cleaned)
            }
            else -> {
                other.add(cleaned)
            }
        }
    }

    val result = mutableListOf<ChangelogSection>()
    if (features.isNotEmpty()) {
        result.add(
            ChangelogSection(
                title = "Features & Enhancements",
                iconRes = R.drawable.ic_ms_auto_fix_high,
                shape = OfficialM3Shapes.Clover8Leaf,
                items = features
            )
        )
    }
    if (fixes.isNotEmpty()) {
        result.add(
            ChangelogSection(
                title = "Fixes & Improvements",
                iconRes = R.drawable.ic_ms_bug_report,
                shape = OfficialM3Shapes.Cookie7Sided,
                items = fixes
            )
        )
    }
    if (other.isNotEmpty()) {
        val title = if (result.isEmpty()) "What's New" else "Other Changes"
        val icon = if (result.isEmpty()) R.drawable.ic_ms_auto_fix_high else R.drawable.ic_ms_description
        val shape = if (result.isEmpty()) OfficialM3Shapes.Clover8Leaf else OfficialM3Shapes.Clover4Leaf
        result.add(ChangelogSection(title, icon, shape, other))
    }

    return result
}

internal fun cleanChangelogItem(line: String): String {
    var s = line.trim()
    s = s.replace(Regex("""^[\*\-\+•]\s*"""), "")
    s = s.replace("**", "")
    s = stripEmojis(s)
    s = s.replace(Regex("""\s+by\s+@[\w\-]+(\s+in\s+#\d+)?""", RegexOption.IGNORE_CASE), "")
    return s.trim()
}

internal fun isIgnoredLine(line: String): Boolean {
    val l = line.trim().lowercase()
    if (l.isEmpty() || l.all { it == '-' || it == '=' || it == '*' || it == '_' }) return true
    return l.contains("full changelog") ||
        l.contains("/compare/") ||
        l.startsWith("https://github.com/") ||
        l.startsWith("http://") ||
        l.contains(".apk") ||
        l.contains("apk download") ||
        l.contains("checksum") ||
        l.contains("sha256") ||
        l.contains("recommended for") ||
        l.contains("standalone build") ||
        l.contains("legacy support") ||
        l.contains("emulators and devices")
}

/**
 * One UI 9 in-app auto-update dialog built on [OneUiDialog] (26dp card, 24dp padding,
 * 3-tier OneUiWindowBlur backdrop, 300ms sine_out_80 enter, divider-free capsule buttons).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdateDialog(
    featurePreview: (@Composable () -> Unit)? = null
) {
    val updateState by UpdateManager.state.collectAsState()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()
    val c = OneUi.colors

    if (updateState is UpdateState.Idle) return
    if (updateState is UpdateState.Checking && !(updateState as UpdateState.Checking).manual) return

    OneUiDialog(
        onDismissRequest = {
            if (updateState !is UpdateState.Downloading) {
                UpdateManager.dismiss()
            }
        },
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .widthIn(max = 440.dp),
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        when (val state = updateState) {
            is UpdateState.Checking -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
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
                            color = c.accent,
                            trackColor = c.surfaceContainer,
                            strokeWidth = 3.dp
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.update_dialog_checking),
                        style = OneUi.type.subpageTitle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                        color = c.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.update_dialog_connecting),
                        style = OneUi.type.body,
                        color = c.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is UpdateState.UpdateAvailable -> {
                val info = state.info
                val sections = remember(info.changelog) { parseChangelog(info.changelog) }
                val changelogItems = remember(sections) { sections.flatMap { it.items } }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header row: icon badge + title + version/size pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(c.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = OneUiIcons.painter(OneUiIcons.Download),
                                contentDescription = null,
                                tint = c.accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.update_dialog_available),
                                style = OneUi.type.subpageTitle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                                color = c.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${info.currentVersion} → ${info.latestVersion}",
                                style = OneUi.type.listSecondary,
                                color = c.onSurfaceVariant
                            )
                        }
                        if (info.releasePageUrl.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(c.surfaceContainer)
                                    .recoilClickable(RecoilKind.Button, CircleShape) {
                                        uriHandler.openUri(info.releasePageUrl)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = ImageVector.vectorResource(R.drawable.ic_ms_open_in_new), // ONEUI-FALLBACK: open_in_new
                                    contentDescription = stringResource(R.string.update_dialog_open_release_cd),
                                    tint = c.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(c.accent.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = info.latestVersion,
                                style = OneUi.type.sectionLabel.copy(fontFamily = FontFamily.Monospace),
                                color = c.accent
                            )
                        }
                        if (info.apkSizeBytes > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.surfaceContainer)
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = Formatter.formatShortFileSize(context, info.apkSizeBytes),
                                    style = OneUi.type.sectionLabel,
                                    color = c.onSurfaceVariant
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = featurePreview != null,
                        enter = fadeIn(tween(OneUiDuration.Short)) +
                            expandVertically(tween(OneUiDuration.Dialog, easing = OneUiEasing.Default)),
                        exit = fadeOut(tween(OneUiDuration.Short)) +
                            shrinkVertically(tween(OneUiDuration.Default, easing = OneUiEasing.Exit))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(OneUiShapes.TileSmall)
                                .background(c.surfaceContainer)
                                .padding(12.dp)
                        ) {
                            featurePreview?.invoke()
                        }
                    }

                    if (changelogItems.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .clip(OneUiShapes.TileSmall)
                                .background(c.background)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.update_dialog_whats_new),
                                style = OneUi.type.body.copy(fontWeight = FontWeight.Bold),
                                color = c.onSurface
                            )
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(changelogItems) { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 8.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(c.accent)
                                        )
                                        Text(
                                            text = item,
                                            style = OneUi.type.body,
                                            color = c.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OneUiCapsuleButton(
                            text = stringResource(R.string.update_dialog_later),
                            onClick = { UpdateManager.dismiss() },
                            modifier = Modifier.weight(0.9f)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 44.dp)
                                .clip(CircleShape)
                                .background(c.accent)
                                .recoilClickable(RecoilKind.Button, CircleShape) {
                                    UpdateManager.downloadAndInstall(context, info, coroutineScope)
                                }
                                .padding(horizontal = 18.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = OneUiIcons.painter(OneUiIcons.Download),
                                    contentDescription = null,
                                    tint = OneUiGray.G01,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.update_dialog_update_now),
                                    style = OneUi.type.button,
                                    color = OneUiGray.G01
                                )
                            }
                        }
                    }
                }
            }

            is UpdateState.Downloading -> {
                val animatedProgress by animateFloatAsState(
                    targetValue = state.progress.coerceIn(0f, 1f),
                    animationSpec = tween(OneUiDuration.Default, easing = OneUiEasing.Default),
                    label = "oneUiDownloadProgress"
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(c.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Download),
                            contentDescription = null,
                            tint = c.accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.update_dialog_downloading),
                        style = OneUi.type.subpageTitle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                        color = c.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${(state.progress * 100).toInt()}%",
                            style = OneUi.type.body.copy(fontWeight = FontWeight.Bold),
                            color = c.accent
                        )
                        Text(
                            text = "•",
                            style = OneUi.type.listSecondary,
                            color = c.onSurfaceVariant
                        )
                        Text(
                            text = "${Formatter.formatShortFileSize(context, state.downloadedBytes)} / ${Formatter.formatShortFileSize(context, state.totalBytes)}",
                            style = OneUi.type.listSecondary,
                            color = c.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    // One UI 6dp rounded progress bar (references/07 §16)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(c.surfaceContainer)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedProgress)
                                .clip(CircleShape)
                                .background(c.accent)
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    OneUiTextButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = { UpdateManager.dismiss() }
                    )
                }
            }

            is UpdateState.ReadyToInstall -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(c.positive.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Check),
                            contentDescription = null,
                            tint = c.positive,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.update_dialog_ready),
                        style = OneUi.type.subpageTitle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                        color = c.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.update_dialog_ready_sub),
                        style = OneUi.type.body,
                        color = c.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OneUiCapsuleButton(
                            text = stringResource(R.string.update_dialog_later),
                            onClick = { UpdateManager.dismiss() },
                            modifier = Modifier.weight(1f)
                        )
                        OneUiAccentButton(
                            text = stringResource(R.string.update_dialog_install_now),
                            onClick = { UpdateManager.installApk(context, state.apkFile) },
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                }
            }

            is UpdateState.UpToDate -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(c.positive.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Check),
                            contentDescription = null,
                            tint = c.positive,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.update_dialog_uptodate_title),
                        style = OneUi.type.subpageTitle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                        color = c.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.update_dialog_uptodate_sub, state.currentVersion),
                        style = OneUi.type.body,
                        color = c.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    OneUiCapsuleButton(
                        text = stringResource(R.string.update_dialog_ok),
                        onClick = { UpdateManager.dismiss() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            is UpdateState.Error -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(c.negative.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = OneUiIcons.painter(OneUiIcons.Info),
                            contentDescription = null,
                            tint = c.negative,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.update_dialog_error_title),
                        style = OneUi.type.subpageTitle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold),
                        color = c.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = state.message,
                        style = OneUi.type.body,
                        color = c.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    OneUiCapsuleButton(
                        text = stringResource(R.string.update_dialog_dismiss),
                        onClick = { UpdateManager.dismiss() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            else -> Unit
        }
    }
}
