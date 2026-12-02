import Foundation

public enum TelefamThemeCategory: String, CaseIterable, Sendable, Identifiable {
    case classic
    case architecture
    case cityscapes
    case wildlife
    case landscapes

    public var id: String { rawValue }
}

public enum TelefamThemeSceneKind: String, Sendable {
    case photoAsset
    case archSpiral
    case archAtrium
    case archRotunda
    case archLattice
    case archTerrace
    case archCourtyard
    case archObsidianGrid
    case archColonnade
    case cityCanyonSun
    case cityNeonNight
    case cityTowersDusk
    case citySnowStreet
    case citySignalMist
    case cityRainPuddle
    case cityPastelHill
    case cityCrimsonTower
    case wildGoldenLight
    case wildPineRidge
    case wildEmeraldRipple
    case wildCanopyLeaf
    case wildMeadowDawn
    case wildLagoonCoral
    case wildBlossomField
    case wildVelvetWings
    case landDolomitePeaks
    case landGlacierBay
    case landAutumnValley
    case landBasaltGorge
    case landRedwoodMist
    case landCoastalCliffs
    case landTurquoiseIsle
    case landMeadowSky
    case classicCrimson
    case classicObsidian
    case classicEmerald
}

public struct TelefamWallpaperTheme: Sendable, Identifiable, Equatable {
    public let id: String
    public let title: String
    public let category: TelefamThemeCategory
    public let sceneKind: TelefamThemeSceneKind
    public let assetName: String?
    public let gradientHexes: [UInt32]
    public let accentHex: UInt32
    public let scrimAlpha: Double
    public let isDarkPreferred: Bool

    public init(
        id: String,
        title: String,
        category: TelefamThemeCategory,
        sceneKind: TelefamThemeSceneKind,
        assetName: String? = nil,
        gradientHexes: [UInt32],
        accentHex: UInt32,
        scrimAlpha: Double = 0.24,
        isDarkPreferred: Bool = false
    ) {
        self.id = id
        self.title = title
        self.category = category
        self.sceneKind = sceneKind
        self.assetName = assetName
        self.gradientHexes = gradientHexes
        self.accentHex = accentHex
        self.scrimAlpha = scrimAlpha
        self.isDarkPreferred = isDarkPreferred
    }
}

public enum TelefamBubbleDecoration: String, Sendable {
    case glossyClassic
    case frostedGlass
    case silkPinstripes
    case starlightSparkle
    case horizonRim
    case carbonTech
    case petalWave
    case arcticLattice
    case botanicalContour
    case auroraRibbon
}

public struct TelefamBubbleStyle: Sendable, Identifiable, Equatable {
    public let id: String
    public let name: String
    public let startHex: UInt32
    public let endHex: UInt32
    public let borderHex: UInt32
    public let decorationHex: UInt32
    public let textHex: UInt32
    public let decoration: TelefamBubbleDecoration
}

public enum TelefamThemesCatalog {
    public static let bubbles: [TelefamBubbleStyle] = [
        TelefamBubbleStyle(
            id: "crimson_classic",
            name: "Crimson",
            startHex: 0xE60B17,
            endHex: 0xB0000B,
            borderHex: 0xFF6B76,
            decorationHex: 0xFFFFFF,
            textHex: 0xFFFFFF,
            decoration: .glossyClassic
        ),
        TelefamBubbleStyle(
            id: "ocean_glass",
            name: "Ocean",
            startHex: 0x0077E6,
            endHex: 0x00B4D8,
            borderHex: 0x90E0EF,
            decorationHex: 0xE0F7FA,
            textHex: 0xFFFFFF,
            decoration: .frostedGlass
        ),
        TelefamBubbleStyle(
            id: "emerald_silk",
            name: "Emerald",
            startHex: 0x0B8E4E,
            endHex: 0x18C96E,
            borderHex: 0x86EFAC,
            decorationHex: 0xD1FAE5,
            textHex: 0xFFFFFF,
            decoration: .silkPinstripes
        ),
        TelefamBubbleStyle(
            id: "royal_amethyst",
            name: "Amethyst",
            startHex: 0x6D28D9,
            endHex: 0xA855F7,
            borderHex: 0xE9D5FF,
            decorationHex: 0xFAF5FF,
            textHex: 0xFFFFFF,
            decoration: .starlightSparkle
        ),
        TelefamBubbleStyle(
            id: "sunset_amber",
            name: "Amber",
            startHex: 0xEA580C,
            endHex: 0xF59E0B,
            borderHex: 0xFDE68A,
            decorationHex: 0xFFFBEB,
            textHex: 0xFFFFFF,
            decoration: .horizonRim
        ),
        TelefamBubbleStyle(
            id: "midnight_carbon",
            name: "Carbon",
            startHex: 0x1E293B,
            endHex: 0x0F172A,
            borderHex: 0xEF4444,
            decorationHex: 0xF87171,
            textHex: 0xF8FAFC,
            decoration: .carbonTech
        ),
        TelefamBubbleStyle(
            id: "rose_quartz",
            name: "Rose",
            startHex: 0xEC4899,
            endHex: 0xF43F5E,
            borderHex: 0xFBCFE8,
            decorationHex: 0xFFF1F2,
            textHex: 0xFFFFFF,
            decoration: .petalWave
        ),
        TelefamBubbleStyle(
            id: "arctic_frost",
            name: "Arctic",
            startHex: 0x0284C7,
            endHex: 0x6366F1,
            borderHex: 0xBAE6FD,
            decorationHex: 0xE0F2FE,
            textHex: 0xFFFFFF,
            decoration: .arcticLattice
        ),
        TelefamBubbleStyle(
            id: "forest_moss",
            name: "Moss",
            startHex: 0x15803D,
            endHex: 0x4D7C0F,
            borderHex: 0xBEF264,
            decorationHex: 0xECFCCB,
            textHex: 0xFFFFFF,
            decoration: .botanicalContour
        ),
        TelefamBubbleStyle(
            id: "aurora_teal",
            name: "Aurora",
            startHex: 0x0D9488,
            endHex: 0x4F46E5,
            borderHex: 0x5EEAD4,
            decorationHex: 0xCCFBF1,
            textHex: 0xFFFFFF,
            decoration: .auroraRibbon
        )
    ]

    public static let themes: [TelefamWallpaperTheme] = [
        // Classic (3)
        TelefamWallpaperTheme(id: "classic_crimson", title: "Telefam", category: .classic, sceneKind: .classicCrimson, gradientHexes: [0xD90416, 0x8C000A], accentHex: 0xD90416, scrimAlpha: 0.0),
        TelefamWallpaperTheme(id: "classic_obsidian", title: "Obsidian", category: .classic, sceneKind: .classicObsidian, gradientHexes: [0x141821, 0x0A0D12], accentHex: 0xE11D48, scrimAlpha: 0.16, isDarkPreferred: true),
        TelefamWallpaperTheme(id: "classic_emerald", title: "Shield", category: .classic, sceneKind: .classicEmerald, gradientHexes: [0x065F46, 0x022C22], accentHex: 0x10B981, scrimAlpha: 0.18, isDarkPreferred: true),

        // Architecture (9)
        TelefamWallpaperTheme(id: "arch_vaulted_stair", title: "Vaulted Arch", category: .architecture, sceneKind: .photoAsset, assetName: "ThemeArchitecture", gradientHexes: [0xC29053, 0x6B4721], accentHex: 0xC88A3B, scrimAlpha: 0.25),
        TelefamWallpaperTheme(id: "arch_golden_spiral", title: "Golden Spiral", category: .architecture, sceneKind: .archSpiral, gradientHexes: [0xD4A054, 0x8C531E, 0x3E2209], accentHex: 0xD4A054, scrimAlpha: 0.24),
        TelefamWallpaperTheme(id: "arch_concrete_atrium", title: "Sun Atrium", category: .architecture, sceneKind: .archAtrium, gradientHexes: [0xE7DFC8, 0x9E947B, 0x474135], accentHex: 0xA58D5B, scrimAlpha: 0.18),
        TelefamWallpaperTheme(id: "arch_rotunda_dome", title: "Rotunda Dome", category: .architecture, sceneKind: .archRotunda, gradientHexes: [0xC4BEA8, 0x716D5E, 0x282722], accentHex: 0x7D7867, scrimAlpha: 0.22),
        TelefamWallpaperTheme(id: "arch_glass_lattice", title: "Glass Canopy", category: .architecture, sceneKind: .archLattice, gradientHexes: [0x93C5FD, 0x475569, 0x1E293B], accentHex: 0x3B82F6, scrimAlpha: 0.22),
        TelefamWallpaperTheme(id: "arch_serpentine_pool", title: "Stone Curve", category: .architecture, sceneKind: .archTerrace, gradientHexes: [0x94A3B8, 0x475569, 0x1E293B], accentHex: 0x64748B, scrimAlpha: 0.24),
        TelefamWallpaperTheme(id: "arch_amber_stairwell", title: "Warm Steps", category: .architecture, sceneKind: .archCourtyard, gradientHexes: [0xE5D8C5, 0xB87033, 0x543016], accentHex: 0xC46D29, scrimAlpha: 0.2),
        TelefamWallpaperTheme(id: "arch_obsidian_grid", title: "Gold Facade", category: .architecture, sceneKind: .archObsidianGrid, gradientHexes: [0x0F172A, 0x475569, 0xD4A359], accentHex: 0xD4A359, scrimAlpha: 0.25, isDarkPreferred: true),
        TelefamWallpaperTheme(id: "arch_azure_colonnade", title: "Azure Arches", category: .architecture, sceneKind: .archColonnade, gradientHexes: [0x38BDF8, 0x0284C7, 0xB4813A], accentHex: 0x0284C7, scrimAlpha: 0.2),

        // Cityscapes (9)
        TelefamWallpaperTheme(id: "city_twilight_skyline", title: "River Skyline", category: .cityscapes, sceneKind: .photoAsset, assetName: "ThemeCityscapes", gradientHexes: [0x0E4D64, 0xE68A3E, 0x111827], accentHex: 0x0E7490, scrimAlpha: 0.28, isDarkPreferred: true),
        TelefamWallpaperTheme(id: "city_canyon_sunbeam", title: "Avenue Beams", category: .cityscapes, sceneKind: .cityCanyonSun, gradientHexes: [0x374151, 0x92400E, 0x111827], accentHex: 0xD97706, scrimAlpha: 0.28, isDarkPreferred: true),
        TelefamWallpaperTheme(id: "city_neon_marquee", title: "Neon Marquee", category: .cityscapes, sceneKind: .cityNeonNight, gradientHexes: [0x0F3D3E, 0x091E24, 0xE11D48], accentHex: 0xE11D48, scrimAlpha: 0.30, isDarkPreferred: true),
        TelefamWallpaperTheme(id: "city_midnight_towers", title: "Night Towers", category: .cityscapes, sceneKind: .cityTowersDusk, gradientHexes: [0x0A192F, 0x172A45, 0xEA580C], accentHex: 0x2563EB, scrimAlpha: 0.30, isDarkPreferred: true),
        TelefamWallpaperTheme(id: "city_snowy_avenue", title: "Snow Street", category: .cityscapes, sceneKind: .citySnowStreet, gradientHexes: [0xE2E8F0, 0x94A3B8, 0x334155], accentHex: 0x475569, scrimAlpha: 0.18),
        TelefamWallpaperTheme(id: "city_signal_crosswalk", title: "Metro Mist", category: .cityscapes, sceneKind: .citySignalMist, gradientHexes: [0xCBD5E1, 0x64748B, 0x1E293B], accentHex: 0x3B82F6, scrimAlpha: 0.2),
        TelefamWallpaperTheme(id: "city_rain_reflection", title: "Rain Mirror", category: .cityscapes, sceneKind: .cityRainPuddle, gradientHexes: [0x0F172A, 0x38BDF8, 0x020617], accentHex: 0x0284C7, scrimAlpha: 0.28, isDarkPreferred: true),
        TelefamWallpaperTheme(id: "city_pastel_hillstreet", title: "Pastel Hill", category: .cityscapes, sceneKind: .cityPastelHill, gradientHexes: [0xE5D4C8, 0xB08D79, 0x4A5568], accentHex: 0xC05621, scrimAlpha: 0.2),
        TelefamWallpaperTheme(id: "city_crimson_tower", title: "Crimson Spire", category: .cityscapes, sceneKind: .cityCrimsonTower, gradientHexes: [0xF59E0B, 0xDC2626, 0x334155], accentHex: 0xDC2626, scrimAlpha: 0.22),

        // Wildlife (9)
        TelefamWallpaperTheme(id: "wild_alpine_horses", title: "Alpine Herd", category: .wildlife, sceneKind: .photoAsset, assetName: "ThemeWildlife", gradientHexes: [0x4D7C0F, 0x0F766E, 0x1E3A8A], accentHex: 0x15803D, scrimAlpha: 0.22),
        TelefamWallpaperTheme(id: "wild_golden_macaque", title: "Golden Dusk", category: .wildlife, sceneKind: .wildGoldenLight, gradientHexes: [0xFBBF24, 0xB45309, 0x451A03], accentHex: 0xD97706, scrimAlpha: 0.22),
        TelefamWallpaperTheme(id: "wild_pine_eagle", title: "Pine Eagle", category: .wildlife, sceneKind: .wildPineRidge, gradientHexes: [0x86EFAC, 0x166534, 0x052E16], accentHex: 0x15803D, scrimAlpha: 0.24),
        TelefamWallpaperTheme(id: "wild_emerald_swan", title: "Emerald Lake", category: .wildlife, sceneKind: .wildEmeraldRipple, gradientHexes: [0x0D9488, 0x065F46, 0x042F2E], accentHex: 0x0D9488, scrimAlpha: 0.24, isDarkPreferred: true),
        TelefamWallpaperTheme(id: "wild_canopy_toucan", title: "Forest Canopy", category: .wildlife, sceneKind: .wildCanopyLeaf, gradientHexes: [0x65A30D, 0x365314, 0x1A2E05], accentHex: 0x65A30D, scrimAlpha: 0.24),
        TelefamWallpaperTheme(id: "wild_meadow_sparrow", title: "Meadow Sun", category: .wildlife, sceneKind: .wildMeadowDawn, gradientHexes: [0x84CC16, 0x4D7C0F, 0x3F6212], accentHex: 0x65A30D, scrimAlpha: 0.2),
        TelefamWallpaperTheme(id: "wild_lagoon_flamingo", title: "Coral Lagoon", category: .wildlife, sceneKind: .wildLagoonCoral, gradientHexes: [0xFB7185, 0x15803D, 0x064E3B], accentHex: 0xF43F5E, scrimAlpha: 0.22),
        TelefamWallpaperTheme(id: "wild_azure_honeybee", title: "Azure Bloom", category: .wildlife, sceneKind: .wildBlossomField, gradientHexes: [0x3B82F6, 0x1D4ED8, 0x15803D], accentHex: 0x2563EB, scrimAlpha: 0.22),
        TelefamWallpaperTheme(id: "wild_owl_butterfly", title: "Velvet Wing", category: .wildlife, sceneKind: .wildVelvetWings, gradientHexes: [0xA8A29E, 0x57534E, 0x292524], accentHex: 0x78716C, scrimAlpha: 0.24, isDarkPreferred: true),

        // Landscapes (9)
        TelefamWallpaperTheme(id: "land_slot_canyon_lake", title: "Slot Canyon", category: .landscapes, sceneKind: .photoAsset, assetName: "ThemeLandscapes", gradientHexes: [0xC2410C, 0x0D9488, 0x1E3A8A], accentHex: 0xEA580C, scrimAlpha: 0.24),
        TelefamWallpaperTheme(id: "land_dolomite_peaks", title: "Dolomites", category: .landscapes, sceneKind: .landDolomitePeaks, gradientHexes: [0x60A5FA, 0x94A3B8, 0x1E293B], accentHex: 0x3B82F6, scrimAlpha: 0.2),
        TelefamWallpaperTheme(id: "land_glacier_bay", title: "Glacier Bay", category: .landscapes, sceneKind: .landGlacierBay, gradientHexes: [0xE0F2FE, 0x64748B, 0x334155], accentHex: 0x0284C7, scrimAlpha: 0.18),
        TelefamWallpaperTheme(id: "land_autumn_river", title: "Autumn Bend", category: .landscapes, sceneKind: .landAutumnValley, gradientHexes: [0x0284C7, 0xEAB308, 0x92400E], accentHex: 0xD97706, scrimAlpha: 0.22),
        TelefamWallpaperTheme(id: "land_basalt_gorge", title: "Basalt Gorge", category: .landscapes, sceneKind: .landBasaltGorge, gradientHexes: [0x475569, 0x0D9488, 0x7C2D12], accentHex: 0x0D9488, scrimAlpha: 0.24),
        TelefamWallpaperTheme(id: "land_redwood_canopy", title: "Redwoods", category: .landscapes, sceneKind: .landRedwoodMist, gradientHexes: [0x84CC16, 0x3F6212, 0x27170C], accentHex: 0x4D7C0F, scrimAlpha: 0.26, isDarkPreferred: true),
        TelefamWallpaperTheme(id: "land_pacific_cliffs", title: "Pacific Surf", category: .landscapes, sceneKind: .landCoastalCliffs, gradientHexes: [0x1E3A8A, 0x0284C7, 0xC2410C], accentHex: 0x0369A1, scrimAlpha: 0.24),
        TelefamWallpaperTheme(id: "land_turquoise_cove", title: "Emerald Cove", category: .landscapes, sceneKind: .landTurquoiseIsle, gradientHexes: [0x15803D, 0x0D9488, 0x0369A1], accentHex: 0x0D9488, scrimAlpha: 0.22),
        TelefamWallpaperTheme(id: "land_lone_meadow_tree", title: "Meadow Sky", category: .landscapes, sceneKind: .landMeadowSky, gradientHexes: [0xE0F2FE, 0xBAE6FD, 0x4D7C0F], accentHex: 0x4D7C0F, scrimAlpha: 0.16)
    ]

    public static let allowedThemeIds: Set<String> = Set(themes.map(\.id))
    public static let allowedBubbleColorIds: Set<String> = Set(bubbles.map(\.id))

    public static func resolveTheme(_ id: String?) -> TelefamWallpaperTheme {
        themes.first { $0.id == id } ?? themes[0]
    }

    public static func resolveBubble(_ id: String?) -> TelefamBubbleStyle {
        bubbles.first { $0.id == id } ?? bubbles[0]
    }
}
