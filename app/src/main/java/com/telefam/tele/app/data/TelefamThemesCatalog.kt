package com.telefam.tele.app.data

import androidx.annotation.DrawableRes
import com.telefam.tele.app.R

enum class TelefamThemeCategory(val id: String) {
    CLASSIC("classic"),
    ARCHITECTURE("architecture"),
    CITYSCAPES("cityscapes"),
    WILDLIFE("wildlife"),
    LANDSCAPES("landscapes")
}

enum class TelefamThemeSceneKind {
    PHOTO_DRAWABLE,
    ARCH_SPIRAL,
    ARCH_ATRIUM,
    ARCH_ROTUNDA,
    ARCH_LATTICE,
    ARCH_TERRACE,
    ARCH_COURTYARD,
    ARCH_OBSIDIAN_GRID,
    ARCH_COLONNADE,
    CITY_CANYON_SUN,
    CITY_NEON_NIGHT,
    CITY_TOWERS_DUSK,
    CITY_SNOW_STREET,
    CITY_SIGNAL_MIST,
    CITY_RAIN_PUDDLE,
    CITY_PASTEL_HILL,
    CITY_CRIMSON_TOWER,
    WILD_GOLDEN_LIGHT,
    WILD_PINE_RIDGE,
    WILD_EMERALD_RIPPLE,
    WILD_CANOPY_LEAF,
    WILD_MEADOW_DAWN,
    WILD_LAGOON_CORAL,
    WILD_BLOSSOM_FIELD,
    WILD_VELVET_WINGS,
    LAND_DOLOMITE_PEAKS,
    LAND_GLACIER_BAY,
    LAND_AUTUMN_VALLEY,
    LAND_BASALT_GORGE,
    LAND_REDWOOD_MIST,
    LAND_COASTAL_CLIFFS,
    LAND_TURQUOISE_ISLE,
    LAND_MEADOW_SKY,
    CLASSIC_CRIMSON,
    CLASSIC_OBSIDIAN,
    CLASSIC_EMERALD
}

data class TelefamWallpaperTheme(
    val id: String,
    val title: String,
    val category: TelefamThemeCategory,
    val sceneKind: TelefamThemeSceneKind,
    @DrawableRes val drawableRes: Int? = null,
    val gradientColors: List<Long>,
    val accentHex: Long,
    val scrimAlpha: Float = 0.24f,
    val isDarkPreferred: Boolean = false
)

enum class TelefamBubbleDecoration {
    GLOSSY_CLASSIC,
    FROSTED_GLASS,
    SILK_PINSTRIPES,
    STARLIGHT_SPARKLE,
    HORIZON_RIM,
    CARBON_TECH,
    PETAL_WAVE,
    ARCTIC_LATTICE,
    BOTANICAL_CONTOUR,
    AURORA_RIBBON
}

data class TelefamBubbleStyle(
    val id: String,
    val name: String,
    val startHex: Long,
    val endHex: Long,
    val borderHex: Long,
    val decorationHex: Long,
    val textHex: Long,
    val decoration: TelefamBubbleDecoration
)

object TelefamThemesCatalog {
    val bubbles: List<TelefamBubbleStyle> = listOf(
        TelefamBubbleStyle(
            id = "crimson_classic",
            name = "Crimson",
            startHex = 0xFFE60B17,
            endHex = 0xFFB0000B,
            borderHex = 0xFFFF6B76,
            decorationHex = 0xFFFFFFFF,
            textHex = 0xFFFFFFFF,
            decoration = TelefamBubbleDecoration.GLOSSY_CLASSIC
        ),
        TelefamBubbleStyle(
            id = "ocean_glass",
            name = "Ocean",
            startHex = 0xFF0077E6,
            endHex = 0xFF00B4D8,
            borderHex = 0xFF90E0EF,
            decorationHex = 0xFFE0F7FA,
            textHex = 0xFFFFFFFF,
            decoration = TelefamBubbleDecoration.FROSTED_GLASS
        ),
        TelefamBubbleStyle(
            id = "emerald_silk",
            name = "Emerald",
            startHex = 0xFF0B8E4E,
            endHex = 0xFF18C96E,
            borderHex = 0xFF86EFAC,
            decorationHex = 0xFFD1FAE5,
            textHex = 0xFFFFFFFF,
            decoration = TelefamBubbleDecoration.SILK_PINSTRIPES
        ),
        TelefamBubbleStyle(
            id = "royal_amethyst",
            name = "Amethyst",
            startHex = 0xFF6D28D9,
            endHex = 0xFFA855F7,
            borderHex = 0xFFE9D5FF,
            decorationHex = 0xFFFAF5FF,
            textHex = 0xFFFFFFFF,
            decoration = TelefamBubbleDecoration.STARLIGHT_SPARKLE
        ),
        TelefamBubbleStyle(
            id = "sunset_amber",
            name = "Amber",
            startHex = 0xFFEA580C,
            endHex = 0xFFF59E0B,
            borderHex = 0xFFFDE68A,
            decorationHex = 0xFFFFFBEB,
            textHex = 0xFFFFFFFF,
            decoration = TelefamBubbleDecoration.HORIZON_RIM
        ),
        TelefamBubbleStyle(
            id = "midnight_carbon",
            name = "Carbon",
            startHex = 0xFF1E293B,
            endHex = 0xFF0F172A,
            borderHex = 0xFFEF4444,
            decorationHex = 0xFFF87171,
            textHex = 0xFFF8FAFC,
            decoration = TelefamBubbleDecoration.CARBON_TECH
        ),
        TelefamBubbleStyle(
            id = "rose_quartz",
            name = "Rose",
            startHex = 0xFFEC4899,
            endHex = 0xFFF43F5E,
            borderHex = 0xFFFBCFE8,
            decorationHex = 0xFFFFF1F2,
            textHex = 0xFFFFFFFF,
            decoration = TelefamBubbleDecoration.PETAL_WAVE
        ),
        TelefamBubbleStyle(
            id = "arctic_frost",
            name = "Arctic",
            startHex = 0xFF0284C7,
            endHex = 0xFF6366F1,
            borderHex = 0xFFBAE6FD,
            decorationHex = 0xFFE0F2FE,
            textHex = 0xFFFFFFFF,
            decoration = TelefamBubbleDecoration.ARCTIC_LATTICE
        ),
        TelefamBubbleStyle(
            id = "forest_moss",
            name = "Moss",
            startHex = 0xFF15803D,
            endHex = 0xFF4D7C0F,
            borderHex = 0xFFBEF264,
            decorationHex = 0xFFECFCCB,
            textHex = 0xFFFFFFFF,
            decoration = TelefamBubbleDecoration.BOTANICAL_CONTOUR
        ),
        TelefamBubbleStyle(
            id = "aurora_teal",
            name = "Aurora",
            startHex = 0xFF0D9488,
            endHex = 0xFF4F46E5,
            borderHex = 0xFF5EEAD4,
            decorationHex = 0xFFCCFBF1,
            textHex = 0xFFFFFFFF,
            decoration = TelefamBubbleDecoration.AURORA_RIBBON
        )
    )

    val themes: List<TelefamWallpaperTheme> = listOf(
        // Classic (3)
        TelefamWallpaperTheme(
            id = "classic_crimson",
            title = "Telefam",
            category = TelefamThemeCategory.CLASSIC,
            sceneKind = TelefamThemeSceneKind.CLASSIC_CRIMSON,
            gradientColors = listOf(0xFFD90416, 0xFF8C000A),
            accentHex = 0xFFD90416,
            scrimAlpha = 0.0f
        ),
        TelefamWallpaperTheme(
            id = "classic_obsidian",
            title = "Obsidian",
            category = TelefamThemeCategory.CLASSIC,
            sceneKind = TelefamThemeSceneKind.CLASSIC_OBSIDIAN,
            gradientColors = listOf(0xFF141821, 0xFF0A0D12),
            accentHex = 0xFFE11D48,
            scrimAlpha = 0.16f,
            isDarkPreferred = true
        ),
        TelefamWallpaperTheme(
            id = "classic_emerald",
            title = "Shield",
            category = TelefamThemeCategory.CLASSIC,
            sceneKind = TelefamThemeSceneKind.CLASSIC_EMERALD,
            gradientColors = listOf(0xFF065F46, 0xFF022C22),
            accentHex = 0xFF10B981,
            scrimAlpha = 0.18f,
            isDarkPreferred = true
        ),

        // Architecture (9 - matching Image 2)
        TelefamWallpaperTheme(
            id = "arch_vaulted_stair",
            title = "Vaulted Arch",
            category = TelefamThemeCategory.ARCHITECTURE,
            sceneKind = TelefamThemeSceneKind.PHOTO_DRAWABLE,
            drawableRes = R.drawable.img_theme_architecture_1796202342340,
            gradientColors = listOf(0xFFC29053, 0xFF6B4721),
            accentHex = 0xFFC88A3B,
            scrimAlpha = 0.25f
        ),
        TelefamWallpaperTheme(
            id = "arch_golden_spiral",
            title = "Golden Spiral",
            category = TelefamThemeCategory.ARCHITECTURE,
            sceneKind = TelefamThemeSceneKind.ARCH_SPIRAL,
            gradientColors = listOf(0xFFD4A054, 0xFF8C531E, 0xFF3E2209),
            accentHex = 0xFFD4A054,
            scrimAlpha = 0.24f
        ),
        TelefamWallpaperTheme(
            id = "arch_concrete_atrium",
            title = "Sun Atrium",
            category = TelefamThemeCategory.ARCHITECTURE,
            sceneKind = TelefamThemeSceneKind.ARCH_ATRIUM,
            gradientColors = listOf(0xFFE7DFC8, 0xFF9E947B, 0xFF474135),
            accentHex = 0xFFA58D5B,
            scrimAlpha = 0.18f
        ),
        TelefamWallpaperTheme(
            id = "arch_rotunda_dome",
            title = "Rotunda Dome",
            category = TelefamThemeCategory.ARCHITECTURE,
            sceneKind = TelefamThemeSceneKind.ARCH_ROTUNDA,
            gradientColors = listOf(0xFFC4BEA8, 0xFF716D5E, 0xFF282722),
            accentHex = 0xFF7D7867,
            scrimAlpha = 0.22f
        ),
        TelefamWallpaperTheme(
            id = "arch_glass_lattice",
            title = "Glass Canopy",
            category = TelefamThemeCategory.ARCHITECTURE,
            sceneKind = TelefamThemeSceneKind.ARCH_LATTICE,
            gradientColors = listOf(0xFF93C5FD, 0xFF475569, 0xFF1E293B),
            accentHex = 0xFF3B82F6,
            scrimAlpha = 0.22f
        ),
        TelefamWallpaperTheme(
            id = "arch_serpentine_pool",
            title = "Stone Curve",
            category = TelefamThemeCategory.ARCHITECTURE,
            sceneKind = TelefamThemeSceneKind.ARCH_TERRACE,
            gradientColors = listOf(0xFF94A3B8, 0xFF475569, 0xFF1E293B),
            accentHex = 0xFF64748B,
            scrimAlpha = 0.24f
        ),
        TelefamWallpaperTheme(
            id = "arch_amber_stairwell",
            title = "Warm Steps",
            category = TelefamThemeCategory.ARCHITECTURE,
            sceneKind = TelefamThemeSceneKind.ARCH_COURTYARD,
            gradientColors = listOf(0xFFE5D8C5, 0xFFB87033, 0xFF543016),
            accentHex = 0xFFC46D29,
            scrimAlpha = 0.2f
        ),
        TelefamWallpaperTheme(
            id = "arch_obsidian_grid",
            title = "Gold Facade",
            category = TelefamThemeCategory.ARCHITECTURE,
            sceneKind = TelefamThemeSceneKind.ARCH_OBSIDIAN_GRID,
            gradientColors = listOf(0xFF0F172A, 0xFF475569, 0xFFD4A359),
            accentHex = 0xFFD4A359,
            scrimAlpha = 0.25f,
            isDarkPreferred = true
        ),
        TelefamWallpaperTheme(
            id = "arch_azure_colonnade",
            title = "Azure Arches",
            category = TelefamThemeCategory.ARCHITECTURE,
            sceneKind = TelefamThemeSceneKind.ARCH_COLONNADE,
            gradientColors = listOf(0xFF38BDF8, 0xFF0284C7, 0xFFB4813A),
            accentHex = 0xFF0284C7,
            scrimAlpha = 0.2f
        ),

        // Cityscapes (9 - matching Image 3)
        TelefamWallpaperTheme(
            id = "city_twilight_skyline",
            title = "River Skyline",
            category = TelefamThemeCategory.CITYSCAPES,
            sceneKind = TelefamThemeSceneKind.PHOTO_DRAWABLE,
            drawableRes = R.drawable.img_theme_cityscapes_1796202344571,
            gradientColors = listOf(0xFF0E4D64, 0xFFE68A3E, 0xFF111827),
            accentHex = 0xFF0E7490,
            scrimAlpha = 0.28f,
            isDarkPreferred = true
        ),
        TelefamWallpaperTheme(
            id = "city_canyon_sunbeam",
            title = "Avenue Beams",
            category = TelefamThemeCategory.CITYSCAPES,
            sceneKind = TelefamThemeSceneKind.CITY_CANYON_SUN,
            gradientColors = listOf(0xFF374151, 0xFF92400E, 0xFF111827),
            accentHex = 0xFFD97706,
            scrimAlpha = 0.28f,
            isDarkPreferred = true
        ),
        TelefamWallpaperTheme(
            id = "city_neon_marquee",
            title = "Neon Marquee",
            category = TelefamThemeCategory.CITYSCAPES,
            sceneKind = TelefamThemeSceneKind.CITY_NEON_NIGHT,
            gradientColors = listOf(0xFF0F3D3E, 0xFF091E24, 0xFFE11D48),
            accentHex = 0xFFE11D48,
            scrimAlpha = 0.30f,
            isDarkPreferred = true
        ),
        TelefamWallpaperTheme(
            id = "city_midnight_towers",
            title = "Night Towers",
            category = TelefamThemeCategory.CITYSCAPES,
            sceneKind = TelefamThemeSceneKind.CITY_TOWERS_DUSK,
            gradientColors = listOf(0xFF0A192F, 0xFF172A45, 0xFFEA580C),
            accentHex = 0xFF2563EB,
            scrimAlpha = 0.30f,
            isDarkPreferred = true
        ),
        TelefamWallpaperTheme(
            id = "city_snowy_avenue",
            title = "Snow Street",
            category = TelefamThemeCategory.CITYSCAPES,
            sceneKind = TelefamThemeSceneKind.CITY_SNOW_STREET,
            gradientColors = listOf(0xFFE2E8F0, 0xFF94A3B8, 0xFF334155),
            accentHex = 0xFF475569,
            scrimAlpha = 0.18f
        ),
        TelefamWallpaperTheme(
            id = "city_signal_crosswalk",
            title = "Metro Mist",
            category = TelefamThemeCategory.CITYSCAPES,
            sceneKind = TelefamThemeSceneKind.CITY_SIGNAL_MIST,
            gradientColors = listOf(0xFFCBD5E1, 0xFF64748B, 0xFF1E293B),
            accentHex = 0xFF3B82F6,
            scrimAlpha = 0.2f
        ),
        TelefamWallpaperTheme(
            id = "city_rain_reflection",
            title = "Rain Mirror",
            category = TelefamThemeCategory.CITYSCAPES,
            sceneKind = TelefamThemeSceneKind.CITY_RAIN_PUDDLE,
            gradientColors = listOf(0xFF0F172A, 0xFF38BDF8, 0xFF020617),
            accentHex = 0xFF0284C7,
            scrimAlpha = 0.28f,
            isDarkPreferred = true
        ),
        TelefamWallpaperTheme(
            id = "city_pastel_hillstreet",
            title = "Pastel Hill",
            category = TelefamThemeCategory.CITYSCAPES,
            sceneKind = TelefamThemeSceneKind.CITY_PASTEL_HILL,
            gradientColors = listOf(0xFFE5D4C8, 0xFFB08D79, 0xFF4A5568),
            accentHex = 0xFFC05621,
            scrimAlpha = 0.2f
        ),
        TelefamWallpaperTheme(
            id = "city_crimson_tower",
            title = "Crimson Spire",
            category = TelefamThemeCategory.CITYSCAPES,
            sceneKind = TelefamThemeSceneKind.CITY_CRIMSON_TOWER,
            gradientColors = listOf(0xFFF59E0B, 0xFFDC2626, 0xFF334155),
            accentHex = 0xFFDC2626,
            scrimAlpha = 0.22f
        ),

        // Wildlife (9 - matching Image 4)
        TelefamWallpaperTheme(
            id = "wild_alpine_horses",
            title = "Alpine Herd",
            category = TelefamThemeCategory.WILDLIFE,
            sceneKind = TelefamThemeSceneKind.PHOTO_DRAWABLE,
            drawableRes = R.drawable.img_theme_wildlife_1796202343914,
            gradientColors = listOf(0xFF4D7C0F, 0xFF0F766E, 0xFF1E3A8A),
            accentHex = 0xFF15803D,
            scrimAlpha = 0.22f
        ),
        TelefamWallpaperTheme(
            id = "wild_golden_macaque",
            title = "Golden Dusk",
            category = TelefamThemeCategory.WILDLIFE,
            sceneKind = TelefamThemeSceneKind.WILD_GOLDEN_LIGHT,
            gradientColors = listOf(0xFFFBBF24, 0xFFB45309, 0xFF451A03),
            accentHex = 0xFFD97706,
            scrimAlpha = 0.22f
        ),
        TelefamWallpaperTheme(
            id = "wild_pine_eagle",
            title = "Pine Eagle",
            category = TelefamThemeCategory.WILDLIFE,
            sceneKind = TelefamThemeSceneKind.WILD_PINE_RIDGE,
            gradientColors = listOf(0xFF86EFAC, 0xFF166534, 0xFF052E16),
            accentHex = 0xFF15803D,
            scrimAlpha = 0.24f
        ),
        TelefamWallpaperTheme(
            id = "wild_emerald_swan",
            title = "Emerald Lake",
            category = TelefamThemeCategory.WILDLIFE,
            sceneKind = TelefamThemeSceneKind.WILD_EMERALD_RIPPLE,
            gradientColors = listOf(0xFF0D9488, 0xFF065F46, 0xFF042F2E),
            accentHex = 0xFF0D9488,
            scrimAlpha = 0.24f,
            isDarkPreferred = true
        ),
        TelefamWallpaperTheme(
            id = "wild_canopy_toucan",
            title = "Forest Canopy",
            category = TelefamThemeCategory.WILDLIFE,
            sceneKind = TelefamThemeSceneKind.WILD_CANOPY_LEAF,
            gradientColors = listOf(0xFF65A30D, 0xFF365314, 0xFF1A2E05),
            accentHex = 0xFF65A30D,
            scrimAlpha = 0.24f
        ),
        TelefamWallpaperTheme(
            id = "wild_meadow_sparrow",
            title = "Meadow Sun",
            category = TelefamThemeCategory.WILDLIFE,
            sceneKind = TelefamThemeSceneKind.WILD_MEADOW_DAWN,
            gradientColors = listOf(0xFF84CC16, 0xFF4D7C0F, 0xFF3F6212),
            accentHex = 0xFF65A30D,
            scrimAlpha = 0.2f
        ),
        TelefamWallpaperTheme(
            id = "wild_lagoon_flamingo",
            title = "Coral Lagoon",
            category = TelefamThemeCategory.WILDLIFE,
            sceneKind = TelefamThemeSceneKind.WILD_LAGOON_CORAL,
            gradientColors = listOf(0xFFFB7185, 0xFF15803D, 0xFF064E3B),
            accentHex = 0xFFF43F5E,
            scrimAlpha = 0.22f
        ),
        TelefamWallpaperTheme(
            id = "wild_azure_honeybee",
            title = "Azure Bloom",
            category = TelefamThemeCategory.WILDLIFE,
            sceneKind = TelefamThemeSceneKind.WILD_BLOSSOM_FIELD,
            gradientColors = listOf(0xFF3B82F6, 0xFF1D4ED8, 0xFF15803D),
            accentHex = 0xFF2563EB,
            scrimAlpha = 0.22f
        ),
        TelefamWallpaperTheme(
            id = "wild_owl_butterfly",
            title = "Velvet Wing",
            category = TelefamThemeCategory.WILDLIFE,
            sceneKind = TelefamThemeSceneKind.WILD_VELVET_WINGS,
            gradientColors = listOf(0xFFA8A29E, 0xFF57534E, 0xFF292524),
            accentHex = 0xFF78716C,
            scrimAlpha = 0.24f,
            isDarkPreferred = true
        ),

        // Landscapes (9 - matching Image 5)
        TelefamWallpaperTheme(
            id = "land_slot_canyon_lake",
            title = "Slot Canyon",
            category = TelefamThemeCategory.LANDSCAPES,
            sceneKind = TelefamThemeSceneKind.PHOTO_DRAWABLE,
            drawableRes = R.drawable.img_theme_landscapes_1796202344321,
            gradientColors = listOf(0xFFC2410C, 0xFF0D9488, 0xFF1E3A8A),
            accentHex = 0xFFEA580C,
            scrimAlpha = 0.24f
        ),
        TelefamWallpaperTheme(
            id = "land_dolomite_peaks",
            title = "Dolomites",
            category = TelefamThemeCategory.LANDSCAPES,
            sceneKind = TelefamThemeSceneKind.LAND_DOLOMITE_PEAKS,
            gradientColors = listOf(0xFF60A5FA, 0xFF94A3B8, 0xFF1E293B),
            accentHex = 0xFF3B82F6,
            scrimAlpha = 0.2f
        ),
        TelefamWallpaperTheme(
            id = "land_glacier_bay",
            title = "Glacier Bay",
            category = TelefamThemeCategory.LANDSCAPES,
            sceneKind = TelefamThemeSceneKind.LAND_GLACIER_BAY,
            gradientColors = listOf(0xFFE0F2FE, 0xFF64748B, 0xFF334155),
            accentHex = 0xFF0284C7,
            scrimAlpha = 0.18f
        ),
        TelefamWallpaperTheme(
            id = "land_autumn_river",
            title = "Autumn Bend",
            category = TelefamThemeCategory.LANDSCAPES,
            sceneKind = TelefamThemeSceneKind.LAND_AUTUMN_VALLEY,
            gradientColors = listOf(0xFF0284C7, 0xFFEAB308, 0xFF92400E),
            accentHex = 0xFFD97706,
            scrimAlpha = 0.22f
        ),
        TelefamWallpaperTheme(
            id = "land_basalt_gorge",
            title = "Basalt Gorge",
            category = TelefamThemeCategory.LANDSCAPES,
            sceneKind = TelefamThemeSceneKind.LAND_BASALT_GORGE,
            gradientColors = listOf(0xFF475569, 0xFF0D9488, 0xFF7C2D12),
            accentHex = 0xFF0D9488,
            scrimAlpha = 0.24f
        ),
        TelefamWallpaperTheme(
            id = "land_redwood_canopy",
            title = "Redwoods",
            category = TelefamThemeCategory.LANDSCAPES,
            sceneKind = TelefamThemeSceneKind.LAND_REDWOOD_MIST,
            gradientColors = listOf(0xFF84CC16, 0xFF3F6212, 0xFF27170C),
            accentHex = 0xFF4D7C0F,
            scrimAlpha = 0.26f,
            isDarkPreferred = true
        ),
        TelefamWallpaperTheme(
            id = "land_pacific_cliffs",
            title = "Pacific Surf",
            category = TelefamThemeCategory.LANDSCAPES,
            sceneKind = TelefamThemeSceneKind.LAND_COASTAL_CLIFFS,
            gradientColors = listOf(0xFF1E3A8A, 0xFF0284C7, 0xFFC2410C),
            accentHex = 0xFF0369A1,
            scrimAlpha = 0.24f
        ),
        TelefamWallpaperTheme(
            id = "land_turquoise_cove",
            title = "Emerald Cove",
            category = TelefamThemeCategory.LANDSCAPES,
            sceneKind = TelefamThemeSceneKind.LAND_TURQUOISE_ISLE,
            gradientColors = listOf(0xFF15803D, 0xFF0D9488, 0xFF0369A1),
            accentHex = 0xFF0D9488,
            scrimAlpha = 0.22f
        ),
        TelefamWallpaperTheme(
            id = "land_lone_meadow_tree",
            title = "Meadow Sky",
            category = TelefamThemeCategory.LANDSCAPES,
            sceneKind = TelefamThemeSceneKind.LAND_MEADOW_SKY,
            gradientColors = listOf(0xFFE0F2FE, 0xFFBAE6FD, 0xFF4D7C0F),
            accentHex = 0xFF4D7C0F,
            scrimAlpha = 0.16f
        )
    )

    fun findTheme(id: String?): TelefamWallpaperTheme? =
        themes.firstOrNull { it.id == id }

    fun findBubble(id: String?): TelefamBubbleStyle? =
        bubbles.firstOrNull { it.id == id }

    fun resolveTheme(id: String?): TelefamWallpaperTheme =
        findTheme(id) ?: themes.first()

    fun resolveBubble(id: String?): TelefamBubbleStyle =
        findBubble(id) ?: bubbles.first()
}
