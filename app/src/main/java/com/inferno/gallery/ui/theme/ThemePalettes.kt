package com.inferno.gallery.ui.theme

import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.inferno.gallery.R
import com.inferno.gallery.ui.oneui.OneUiLightColors

/**
 * Curated accent palettes for Open Gallery.
 * Neutral surfaces always remain strictly Samsung One UI 9 grays (#F3F3F5/#FCFCFF light,
 * #010102/#17171A dark); palettes only customize the accent slot.
 */
data class PresetThemePalette(
    val id: String,
    val name: String,
    @param:StringRes val nameRes: Int,
    val quadrantColors: List<Color>,
    val lightColorScheme: ColorScheme,
    val darkColorScheme: ColorScheme,
    val seedColor: Color = quadrantColors[0],
) {
    init {
        require(quadrantColors.size == 4) { "Palette $id must have exactly 4 quadrant colors" }
    }

    @Suppress("UNUSED_PARAMETER")
    fun getScheme(darkTheme: Boolean, useAmoledBlack: Boolean): ColorScheme =
        if (darkTheme) darkColorScheme else lightColorScheme
}

private fun createPresetPalette(
    id: String,
    name: String,
    @StringRes nameRes: Int,
    seedColor: Color,
    quadrantColors: List<Color>,
): PresetThemePalette {
    val light = buildOneUiM3ColorScheme(darkTheme = false, accentColor = seedColor)
    val dark = buildOneUiM3ColorScheme(darkTheme = true, accentColor = seedColor)
    return PresetThemePalette(
        id = id,
        name = name,
        nameRes = nameRes,
        quadrantColors = quadrantColors,
        lightColorScheme = light,
        darkColorScheme = dark,
        seedColor = seedColor,
    )
}

object ThemePalettes {

    // ── Row 1 ──
    val DefaultPhotonBlue = createPresetPalette(
        id = "default_blue",
        name = "One UI Blue",
        nameRes = R.string.palette_photon_blue,
        seedColor = OneUiLightColors.accent,
        quadrantColors = listOf(
            Color(0xFF387AFF), // ONEUI-OK: swatch preview
            Color(0xFF528BFF), // ONEUI-OK: swatch preview
            Color(0xFF3E6BFF), // ONEUI-OK: swatch preview
            Color(0xFF2FC6F5), // ONEUI-OK: swatch preview
        ),
    )

    val PrussianCyanotype = createPresetPalette(
        id = "prussian_cyanotype",
        name = "Prussian Cyanotype",
        nameRes = R.string.palette_prussian_cyanotype,
        seedColor = Color(0xFF2C5E7A), // ONEUI-OK: curated accent swatch
        quadrantColors = listOf(
            Color(0xFF79AEC4), // ONEUI-OK: swatch preview
            Color(0xFFF3EFE4), // ONEUI-OK: swatch preview
            Color(0xFFB8986E), // ONEUI-OK: swatch preview
            Color(0xFF193A4F), // ONEUI-OK: swatch preview
        ),
    )

    val ObsidianSaffron = createPresetPalette(
        id = "obsidian_saffron",
        name = "Obsidian Saffron",
        nameRes = R.string.palette_obsidian_saffron,
        seedColor = Color(0xFFC8922D), // ONEUI-OK: curated accent swatch
        quadrantColors = listOf(
            Color(0xFFE2B154), // ONEUI-OK: swatch preview
            Color(0xFFF5F0E4), // ONEUI-OK: swatch preview
            Color(0xFFC88A28), // ONEUI-OK: swatch preview
            Color(0xFF2B3036), // ONEUI-OK: swatch preview
        ),
    )

    val FigSage = createPresetPalette(
        id = "fig_sage",
        name = "Fig & Sage",
        nameRes = R.string.palette_fig_sage,
        seedColor = Color(0xFF74475E), // ONEUI-OK: curated accent swatch
        quadrantColors = listOf(
            Color(0xFFB68BA3), // ONEUI-OK: swatch preview
            Color(0xFFF4EEF1), // ONEUI-OK: swatch preview
            Color(0xFF8BA88E), // ONEUI-OK: swatch preview
            Color(0xFF4A2B3D), // ONEUI-OK: swatch preview
        ),
    )

    // ── Row 2 ──
    val RichGold = createPresetPalette(
        id = "rich_gold",
        name = "Rich Gold",
        nameRes = R.string.palette_rich_gold,
        seedColor = Color(0xFFD4AF37), // ONEUI-OK: curated accent swatch
        quadrantColors = listOf(
            Color(0xFFFFE082), // ONEUI-OK: swatch preview
            Color(0xFFFFF8E1), // ONEUI-OK: swatch preview
            Color(0xFFFFD54F), // ONEUI-OK: swatch preview
            Color(0xFF7F6000), // ONEUI-OK: swatch preview
        ),
    )

    val SeaGlassMist = createPresetPalette(
        id = "glacier_seaglass",
        name = "Sea-Glass Mist",
        nameRes = R.string.palette_glacier_seaglass,
        seedColor = Color(0xFF4F8C84), // ONEUI-OK: curated accent swatch
        quadrantColors = listOf(
            Color(0xFF89C2B8), // ONEUI-OK: swatch preview
            Color(0xFFEFF5F3), // ONEUI-OK: swatch preview
            Color(0xFFD9B29C), // ONEUI-OK: swatch preview
            Color(0xFF254E48), // ONEUI-OK: swatch preview
        ),
    )

    val CrimsonRuby = createPresetPalette(
        id = "crimson_ruby",
        name = "Crimson Ruby",
        nameRes = R.string.palette_crimson_ruby,
        seedColor = Color(0xFFE8453C),
        quadrantColors = listOf(
            Color(0xFFFF6B61), // ONEUI-OK: swatch preview
            Color(0xFFFFCDD2), // ONEUI-OK: swatch preview
            Color(0xFFE8453C), // ONEUI-OK: swatch preview
            Color(0xFF7F0000), // ONEUI-OK: swatch preview
        ),
    )

    val VeronaClay = createPresetPalette(
        id = "verona_terracotta",
        name = "Verona Clay",
        nameRes = R.string.palette_verona_terracotta,
        seedColor = Color(0xFFB5533C), // ONEUI-OK: curated accent swatch
        quadrantColors = listOf(
            Color(0xFFDF8A74), // ONEUI-OK: swatch preview
            Color(0xFFF7EFEA), // ONEUI-OK: swatch preview
            Color(0xFF5C7880), // ONEUI-OK: swatch preview
            Color(0xFF6B2E21), // ONEUI-OK: swatch preview
        ),
    )

    // ── Row 3 ──
    val RoyalAmethyst = createPresetPalette(
        id = "royal_amethyst",
        name = "Royal Amethyst",
        nameRes = R.string.palette_royal_amethyst,
        seedColor = Color(0xFF8A5CFF),
        quadrantColors = listOf(
            Color(0xFFB388FF), // ONEUI-OK: swatch preview
            Color(0xFFEDE7F6), // ONEUI-OK: swatch preview
            Color(0xFF8A5CFF), // ONEUI-OK: swatch preview
            Color(0xFF311B92), // ONEUI-OK: swatch preview
        ),
    )

    val AquaTurquoise = createPresetPalette(
        id = "aqua_turquoise",
        name = "Aqua Turquoise",
        nameRes = R.string.palette_aqua_turquoise,
        seedColor = Color(0xFF2FC6F5),
        quadrantColors = listOf(
            Color(0xFF84FFFF), // ONEUI-OK: swatch preview
            Color(0xFFE0F7FA), // ONEUI-OK: swatch preview
            Color(0xFF2FC6F5), // ONEUI-OK: swatch preview
            Color(0xFF006064), // ONEUI-OK: swatch preview
        ),
    )

    val MatchaPersimmon = createPresetPalette(
        id = "matcha_persimmon",
        name = "Matcha Persimmon",
        nameRes = R.string.palette_matcha_persimmon,
        seedColor = Color(0xFF5A7D56), // ONEUI-OK: curated accent swatch
        quadrantColors = listOf(
            Color(0xFF8DB584), // ONEUI-OK: swatch preview
            Color(0xFFF4EFE2), // ONEUI-OK: swatch preview
            Color(0xFFD9724B), // ONEUI-OK: swatch preview
            Color(0xFF2D472D), // ONEUI-OK: swatch preview
        ),
    )

    val BubblegumPink = createPresetPalette(
        id = "bubblegum_pink",
        name = "Bubblegum Pink",
        nameRes = R.string.palette_bubblegum_pink,
        seedColor = Color(0xFFF06292), // ONEUI-OK: curated accent swatch
        quadrantColors = listOf(
            Color(0xFFFF80AB), // ONEUI-OK: swatch preview
            Color(0xFFFCE4EC), // ONEUI-OK: swatch preview
            Color(0xFFF06292), // ONEUI-OK: swatch preview
            Color(0xFF880E4F), // ONEUI-OK: swatch preview
        ),
    )

    // ── Row 4 ──
    val DesertPeach = createPresetPalette(
        id = "desert_peach",
        name = "Desert Peach",
        nameRes = R.string.palette_desert_peach,
        seedColor = Color(0xFFE07A5F), // ONEUI-OK: curated accent swatch
        quadrantColors = listOf(
            Color(0xFFFFB4A8), // ONEUI-OK: swatch preview
            Color(0xFFFBE9E7), // ONEUI-OK: swatch preview
            Color(0xFFE07A5F), // ONEUI-OK: swatch preview
            Color(0xFF642823), // ONEUI-OK: swatch preview
        ),
    )

    val SageForest = createPresetPalette(
        id = "sage_forest",
        name = "Sage Forest",
        nameRes = R.string.palette_sage_forest,
        seedColor = Color(0xFF25B871),
        quadrantColors = listOf(
            Color(0xFFA2D59E), // ONEUI-OK: swatch preview
            Color(0xFFE8F5E9), // ONEUI-OK: swatch preview
            Color(0xFF25B871), // ONEUI-OK: swatch preview
            Color(0xFF197E70), // ONEUI-OK: swatch preview
        ),
    )

    val MidnightIndigo = createPresetPalette(
        id = "midnight_indigo",
        name = "Midnight Indigo",
        nameRes = R.string.palette_midnight_indigo,
        seedColor = Color(0xFF3E6BFF),
        quadrantColors = listOf(
            Color(0xFF9FA8DA), // ONEUI-OK: swatch preview
            Color(0xFFE8EAF6), // ONEUI-OK: swatch preview
            Color(0xFF3E6BFF), // ONEUI-OK: swatch preview
            Color(0xFF1A237E), // ONEUI-OK: swatch preview
        ),
    )

    val SilverSlate = createPresetPalette(
        id = "silver_slate",
        name = "Silver Slate",
        nameRes = R.string.palette_silver_slate,
        seedColor = Color(0xFF636368),
        quadrantColors = listOf(
            Color(0xFFE9E9EC),
            Color(0xFFCCCCCE),
            Color(0xFF848487),
            Color(0xFF3A3A3D),
        ),
    )

    val allPalettes: List<PresetThemePalette> = listOf(
        DefaultPhotonBlue,
        PrussianCyanotype,
        ObsidianSaffron,
        FigSage,
        RichGold,
        SeaGlassMist,
        CrimsonRuby,
        VeronaClay,
        RoyalAmethyst,
        AquaTurquoise,
        MatchaPersimmon,
        BubblegumPink,
        DesertPeach,
        SageForest,
        MidnightIndigo,
        SilverSlate,
    )

    private val paletteMap: Map<String, PresetThemePalette> = allPalettes.associateBy { it.id }

    fun getById(id: String): PresetThemePalette {
        return paletteMap[id] ?: when (id) {
            "sky_blue", "ocean_periwinkle", "electric_cyan" -> PrussianCyanotype
            "sunny_yellow", "sunlit_ochre", "warm_amber" -> ObsidianSaffron
            "purple_pink", "lavender_plum" -> FigSage
            "emerald_mint" -> SeaGlassMist
            "sunset_orange" -> VeronaClay
            "electric_lime", "citrus_olive" -> MatchaPersimmon
            "flamingo_terracotta" -> DesertPeach
            "dusty_rose" -> BubblegumPink
            "twilight_iris" -> RoyalAmethyst
            "aqua_marine" -> AquaTurquoise
            else -> DefaultPhotonBlue
        }
    }
}
