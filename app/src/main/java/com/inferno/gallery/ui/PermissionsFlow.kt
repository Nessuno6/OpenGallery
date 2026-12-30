package com.inferno.gallery.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.inferno.gallery.R
import com.inferno.gallery.data.si.SystemIntelligenceClient
import com.inferno.gallery.ui.oneui.OneUi
import com.inferno.gallery.ui.oneui.OneUiAccentButton
import com.inferno.gallery.ui.oneui.OneUiCardGroup
import com.inferno.gallery.ui.oneui.OneUiIcons
import com.inferno.gallery.ui.oneui.OneUiListRow
import com.inferno.gallery.ui.oneui.OneUiTextButton

/**
 * Checks whether storage/media permissions required by the current Android SDK level are granted.
 */
fun hasStoragePermissions(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        if (Environment.isExternalStorageManager()) {
            return true
        }
    }
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val readImages = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_IMAGES,
        ) == PackageManager.PERMISSION_GRANTED
        val readVideos = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_VIDEO,
        ) == PackageManager.PERMISSION_GRANTED
        val partialMedia = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            false
        }
        (readImages && readVideos) || readImages || partialMedia
    } else {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_EXTERNAL_STORAGE,
        ) == PackageManager.PERMISSION_GRANTED
    }
}

/**
 * Minimal Samsung One UI 9 single-screen permission prompt.
 *
 * Only shown when required Android media permissions are missing; if media permissions
 * are already granted, immediately invokes [onContinueClick] to enter the Gallery.
 */
@Composable
fun PermissionOnboardingScreen(
    photosGranted: Boolean,
    videosGranted: Boolean,
    allFilesGranted: Boolean,
    onGrantMediaClick: () -> Unit,
    onGrantAllFilesClick: () -> Unit,
    onContinueClick: () -> Unit,
    settingsViewModel: SettingsViewModel? = null,
    initialStep: Int = 0,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val c = OneUi.colors

    val hasMediaPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        photosGranted && videosGranted
    } else {
        photosGranted
    }

    // If media permissions are already granted, proceed straight into the Gallery.
    LaunchedEffect(hasMediaPermissions) {
        if (hasMediaPermissions) {
            onContinueClick()
        }
    }
    if (hasMediaPermissions) {
        Box(modifier = modifier.fillMaxSize().background(c.background))
        return
    }

    val siClient = remember(context) { SystemIntelligenceClient.getInstance(context) }
    val siInstalled = remember(siClient) { siClient.isInstalled() }
    var siPermGranted by remember(siClient) { mutableStateOf(siClient.hasRuntimePermission()) }

    val siPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        siPermGranted = granted || siClient.hasRuntimePermission()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // App glyph in a clean flat circular surface
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(c.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = OneUiIcons.painter(OneUiIcons.Pictures),
                    contentDescription = null,
                    tint = c.accent,
                    modifier = Modifier.size(32.dp),
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = OneUi.type.hero,
                color = c.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Allow access to view and organize your photos and videos.",
                style = OneUi.type.heroSubtitle,
                color = c.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
            )

            Spacer(Modifier.height(28.dp))

            // Single flat 26dp One UI card group
            OneUiCardGroup {
                OneUiListRow(
                    title = "Photos and videos",
                    summary = "Required to browse your gallery library",
                    leadingIcon = OneUiIcons.painter(OneUiIcons.Pictures),
                    showDivider = siInstalled,
                    trailing = {
                        if (hasMediaPermissions) {
                            Icon(
                                painter = OneUiIcons.painter(OneUiIcons.Check),
                                contentDescription = null,
                                tint = c.positive,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Text(
                                text = "Required",
                                style = OneUi.type.sectionLabel.copy(fontWeight = FontWeight.SemiBold),
                                color = c.accent,
                            )
                        }
                    },
                    onClick = onGrantMediaClick,
                )

                if (siInstalled) {
                    OneUiListRow(
                        title = "System Intelligence",
                        summary = if (siPermGranted) {
                            "Optional · Connected for instant search & People"
                        } else {
                            "Optional · Instant on-device search & People"
                        },
                        leadingIcon = OneUiIcons.painter(OneUiIcons.SparkleAi),
                        showDivider = false,
                        trailing = {
                            if (siPermGranted) {
                                Icon(
                                    painter = OneUiIcons.painter(OneUiIcons.Check),
                                    contentDescription = null,
                                    tint = c.positive,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                OneUiTextButton(
                                    text = "Allow",
                                    onClick = {
                                        siPermLauncher.launch(SystemIntelligenceClient.PERMISSION_ACCESS_INDEXED_FILES)
                                    },
                                )
                            }
                        },
                        onClick = {
                            if (!siPermGranted) {
                                siPermLauncher.launch(SystemIntelligenceClient.PERMISSION_ACCESS_INDEXED_FILES)
                            } else {
                                siClient.openSystemIntelligenceSettings(context)
                            }
                        },
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // Compact centered One UI capsule CTA (never stretched wall-to-wall on tablet)
            OneUiAccentButton(
                text = "Allow access",
                onClick = onGrantMediaClick,
                modifier = Modifier.widthIn(min = 200.dp),
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !allFilesGranted) {
                Spacer(Modifier.height(8.dp))
                OneUiTextButton(
                    text = "Manage all files (optional)",
                    onClick = onGrantAllFilesClick,
                )
            }
        }
    }
}
