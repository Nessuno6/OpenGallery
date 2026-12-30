@file:OptIn(ExperimentalTextApi::class)

package com.inferno.gallery.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.inferno.gallery.ui.oneui.OneUiTypography
import com.inferno.gallery.ui.oneui.SamsungOneUiSansFontFamily

/**
 * Legacy helper retained for binary/source compatibility across screens.
 * Routes to Samsung's system One UI Sans variable font (`/system/fonts/OneUISans-VF.ttf`,
 * fallback `sec` → `FontFamily.Default`).
 */
@Suppress("UNUSED_PARAMETER")
fun googleSansFlex(
    weight: Int = 400,
    width: Float = 100f,
    opticalSize: Float = 14f,
    roundness: Float = 0f,
    grade: Float = 0f,
    slant: Float = 0f,
): FontFamily = SamsungOneUiSansFontFamily

@Composable
fun mainScreenTitleStyle(): TextStyle {
    val base = MaterialTheme.typography.headlineLarge
    return remember(base) {
        base.copy(
            fontFamily = SamsungOneUiSansFontFamily,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
        )
    }
}

/** One UI 9 hero/section punchy headline (One UI Sans Bold 28sp). */
val EditorialPunchyHeadline = TextStyle(
    fontFamily = SamsungOneUiSansFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 28.sp,
    lineHeight = 34.sp,
    letterSpacing = (-0.2).sp,
)

/** Timeline date group header style (One UI Sans SemiBold 15sp). */
val TimelineDateHeaderStyle = TextStyle(
    fontFamily = SamsungOneUiSansFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 15.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp,
)

/** EXIF parameter value style (One UI Sans Medium 14sp). */
val TechnicalParamValueStyle = TextStyle(
    fontFamily = SamsungOneUiSansFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.sp,
    fontFeatureSettings = "tnum",
)

/** EXIF parameter label style (One UI Sans Regular 12sp). */
val TechnicalParamLabelStyle = TextStyle(
    fontFamily = SamsungOneUiSansFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.sp,
)

/** Section Header Title Style (One UI Sans Bold 18sp). */
val SectionHeaderTitleStyle = OneUiTypography.sectionHeader

/** Floating Navigation Pill Label Style (One UI Sans 10sp, DECODED). */
val NavDockLabelStyle = OneUiTypography.navLabel

/**
 * Maps Material 3 [Typography] slots to One UI 9 typography using [SamsungOneUiSansFontFamily]
 * (`/system/fonts/OneUISans-VF.ttf`, weights 300–700, fallback `sec` → `FontFamily.Default`).
 */
@Suppress("UNUSED_PARAMETER")
fun appTypography(useSystemFont: Boolean, isDark: Boolean = false): Typography {
    val family = if (useSystemFont) FontFamily.Default else SamsungOneUiSansFontFamily

    return Typography(
        displayLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Light,
            fontSize = 44.sp,
            lineHeight = 48.sp,
            letterSpacing = (-0.3).sp,
        ),
        displayMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 40.sp,
            lineHeight = 44.sp,
            letterSpacing = (-0.25).sp,
        ),
        displaySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            letterSpacing = (-0.2).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            letterSpacing = (-0.2).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = (-0.1).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = 0.sp,
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = 0.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.sp,
        ),
    )
}
