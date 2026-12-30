package com.inferno.gallery.ui.oneui

import androidx.compose.ui.graphics.Color
import com.inferno.gallery.data.network.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OneUiFoundationTest {

    @Test
    fun oneUiColors_matchDecodedSamsungSpec() {
        assertEquals(Color(0xFFF3F3F5), OneUiLightColors.background)
        assertEquals(Color(0xFFFCFCFF), OneUiLightColors.surface)
        assertEquals(Color(0xFF387AFF), OneUiLightColors.accent)
        assertEquals(Color(0xFF010102), OneUiDarkColors.background)
        assertEquals(Color(0xFF17171A), OneUiDarkColors.surface)
        assertEquals(Color(0xFF528BFF), OneUiDarkColors.accent)
    }

    @Test
    fun m3BridgeColorScheme_usesPureSamsungNeutralGraysWithZeroTonalTint() {
        val light = com.inferno.gallery.ui.theme.buildOneUiM3ColorScheme(darkTheme = false)
        assertEquals(OneUiGray.G05, light.background)
        assertEquals(OneUiGray.G05, light.surface)
        assertEquals(OneUiGray.G01, light.surfaceContainer)
        assertEquals(OneUiGray.G15, light.primaryContainer)
        assertEquals(OneUiGray.G10, light.secondaryContainer)
        assertEquals(Color.Transparent, light.surfaceTint)
        assertEquals(OneUiLightColors.accent, light.primary)

        val dark = com.inferno.gallery.ui.theme.buildOneUiM3ColorScheme(darkTheme = true)
        assertEquals(OneUiGray.G100, dark.background)
        assertEquals(OneUiGray.G100, dark.surface)
        assertEquals(OneUiGray.G95, dark.surfaceContainer)
        assertEquals(OneUiGray.G90, dark.primaryContainer)
        assertEquals(OneUiGray.G90, dark.secondaryContainer)
        assertEquals(Color.Transparent, dark.surfaceTint)
        assertEquals(OneUiDarkColors.accent, dark.primary)
    }

    @Test
    fun oneUiIcons_useAuthenticOneUiIconsForFixedSlots() {
        assertEquals(com.inferno.gallery.R.drawable.oui_close, OneUiIcons.Close)
        assertEquals(com.inferno.gallery.R.drawable.oui_info, OneUiIcons.Info)
        assertEquals(com.inferno.gallery.R.drawable.oui_ai, OneUiIcons.SparkleAi)
        assertEquals(com.inferno.gallery.R.drawable.oui_clear_outline, OneUiIcons.Clean)
    }

    @Test
    fun blurMath_selectsThreeTiersInPriorityOrder() {
        assertEquals(BlurTier.Android, BlurMath.chooseTier(crossWindowEnabled = true, samsungAvailable = true))
        assertEquals(BlurTier.Samsung, BlurMath.chooseTier(crossWindowEnabled = false, samsungAvailable = true))
        assertEquals(BlurTier.Solid, BlurMath.chooseTier(crossWindowEnabled = false, samsungAvailable = false))
        assertEquals(BlurTier.Solid, BlurMath.chooseTier(crossWindowEnabled = true, samsungAvailable = true, forced = BlurTier.Solid))
    }

    @Test
    fun blurMath_samsungRadiusNeverDropsToZero() {
        assertEquals(1, BlurMath.samsungRadius(0f, 100f, 0f))
        assertEquals(300, BlurMath.samsungRadius(100f, 100f, 1f))
        assertEquals(150, BlurMath.samsungRadius(50f, 100f, 1f))
    }

    @Test
    fun blurMath_heightFadeRampsBetween30And60Percent() {
        assertEquals(0f, BlurMath.heightFade(0.20f), 1e-4f)
        assertEquals(0f, BlurMath.heightFade(0.30f), 1e-4f)
        assertEquals(0.5f, BlurMath.heightFade(0.45f), 1e-4f)
        assertEquals(1f, BlurMath.heightFade(0.60f), 1e-4f)
        assertEquals(1f, BlurMath.heightFade(1.00f), 1e-4f)
    }

    @Test
    fun sampledPathEasing_interpolatesEndpointsAndMidpoint() {
        val linear = SampledPathEasing("M 0,0 L 1,1")
        assertEquals(0f, linear.transform(0f), 1e-4f)
        assertEquals(0.5f, linear.transform(0.5f), 1e-4f)
        assertEquals(1f, linear.transform(1f), 1e-4f)
    }

    @Test
    fun updateChecker_targetsOpenGalleryRepoAndComparesVersions() {
        assertEquals("Nessuno6/OpenGallery", UpdateChecker.GITHUB_REPO)
        assertEquals("OpenGallery-App", UpdateChecker.USER_AGENT)
        assertTrue(UpdateChecker.GITHUB_RELEASES_URL.contains("Nessuno6/OpenGallery"))
        assertTrue(UpdateChecker.GITHUB_RELEASES_PAGE_URL.contains("Nessuno6/OpenGallery"))

        assertTrue(UpdateChecker.isNewerVersion("4.4.5", "4.5.0"))
        assertTrue(UpdateChecker.isNewerVersion("4.4.5", "v5.0.0"))
        assertFalse(UpdateChecker.isNewerVersion("4.4.5", "4.4.5"))
        assertFalse(UpdateChecker.isNewerVersion("4.5.0", "4.4.5"))
    }
}
