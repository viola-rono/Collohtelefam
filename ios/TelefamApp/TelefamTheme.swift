import SwiftUI

struct TelefamPalette {
    let canvasBackground: Color
    let cardBackground: Color
    let inputSurface: Color
    let headingCrimson: Color
    let brandCrimson: Color
    let waveTopStart: Color
    let waveTopEnd: Color
    let buttonGradientTop: Color
    let buttonGradientBottom: Color
    let emeraldGlow: Color
    let emeraldBezelLight: Color
    let emeraldBezelMid: Color
    let emeraldBezelDark: Color
    let inputGreenBorder: Color
    let textPrimary: Color
    let textSecondary: Color
    let textHint: Color
    let dividerColor: Color
    let appleButtonSurface: Color
    let appleButtonBorder: Color
    let errorSurface: Color
    let errorText: Color
    let homeHeaderCrimson: Color
    let homeBodySurface: Color
    let homeSearchPillSurface: Color
    let homeSearchText: Color
    let homeThemePillSurface: Color
    let homeThemePillBorder: Color
    let homeThemePillText: Color
    let homeThemePillIcon: Color
    let homeBottomBarSurface: Color
    let homeNavInactive: Color
    let homeIconBadgeBg: Color
    let homeMutedText: Color

    static func resolve(for colorScheme: ColorScheme) -> TelefamPalette {
        if colorScheme == .dark {
            return TelefamPalette(
                canvasBackground: Color(hex: 0x0D1016),
                cardBackground: Color(hex: 0x161B24),
                inputSurface: Color(hex: 0x1D232E),
                headingCrimson: Color(hex: 0xFF3B49),
                brandCrimson: Color(hex: 0xFF3B49),
                waveTopStart: Color(hex: 0xC90614),
                waveTopEnd: Color(hex: 0x8C000A),
                buttonGradientTop: Color(hex: 0xE0121E),
                buttonGradientBottom: Color(hex: 0x9C000B),
                emeraldGlow: Color(hex: 0x19F04B),
                emeraldBezelLight: Color(hex: 0x31FA59),
                emeraldBezelMid: Color(hex: 0x00A826),
                emeraldBezelDark: Color(hex: 0x004710),
                inputGreenBorder: Color(hex: 0x2FBF4B),
                textPrimary: Color(hex: 0xF3F5FA),
                textSecondary: Color(hex: 0xBCC4D4),
                textHint: Color(hex: 0x7D8799),
                dividerColor: Color(hex: 0x2D3545),
                appleButtonSurface: Color(hex: 0x1F2532),
                appleButtonBorder: Color(hex: 0x384256),
                errorSurface: Color(hex: 0x3A1318),
                errorText: Color(hex: 0xFF8A93),
                homeHeaderCrimson: Color(hex: 0xD10415),
                homeBodySurface: Color(hex: 0x0E0E10),
                homeSearchPillSurface: Color(hex: 0x1B1B1E),
                homeSearchText: Color(hex: 0x9DA3AF),
                homeThemePillSurface: Color(hex: 0x1D1A1C),
                homeThemePillBorder: Color(hex: 0x624F53),
                homeThemePillText: Color(hex: 0xF3F4F6),
                homeThemePillIcon: Color(hex: 0xD91424),
                homeBottomBarSurface: Color(hex: 0x17171A),
                homeNavInactive: Color(hex: 0xA0A5B1),
                homeIconBadgeBg: Color(hex: 0x2B1215),
                homeMutedText: Color(hex: 0x9EA3AE)
            )
        } else {
            return TelefamPalette(
                canvasBackground: Color(hex: 0xFFFFFF),
                cardBackground: Color(hex: 0xFFFFFF),
                inputSurface: Color(hex: 0xFFFFFF),
                headingCrimson: Color(hex: 0xD50014),
                brandCrimson: Color(hex: 0xD90416),
                waveTopStart: Color(hex: 0xE60B17),
                waveTopEnd: Color(hex: 0xC2000E),
                buttonGradientTop: Color(hex: 0xE60B17),
                buttonGradientBottom: Color(hex: 0xB0000B),
                emeraldGlow: Color(hex: 0x00E640),
                emeraldBezelLight: Color(hex: 0x28F04D),
                emeraldBezelMid: Color(hex: 0x00B82B),
                emeraldBezelDark: Color(hex: 0x005C14),
                inputGreenBorder: Color(hex: 0x2E9E44),
                textPrimary: Color(hex: 0x1A2233),
                textSecondary: Color(hex: 0x333D4F),
                textHint: Color(hex: 0x7D8696),
                dividerColor: Color(hex: 0xD0D5DD),
                appleButtonSurface: Color(hex: 0xFFFFFF),
                appleButtonBorder: Color(hex: 0xD0D5DD),
                errorSurface: Color(hex: 0xFFECEE),
                errorText: Color(hex: 0xB30012),
                homeHeaderCrimson: Color(hex: 0xD90416),
                homeBodySurface: Color(hex: 0xFFFFFF),
                homeSearchPillSurface: Color(hex: 0xFFFFFF),
                homeSearchText: Color(hex: 0x6B7280),
                homeThemePillSurface: Color(hex: 0xFFFFFF),
                homeThemePillBorder: Color(hex: 0xE9BCC1),
                homeThemePillText: Color(hex: 0x1A2233),
                homeThemePillIcon: Color(hex: 0xD90416),
                homeBottomBarSurface: Color(hex: 0xFFFFFF),
                homeNavInactive: Color(hex: 0x667085),
                homeIconBadgeBg: Color(hex: 0xFDECEE),
                homeMutedText: Color(hex: 0x5D6575)
            )
        }
    }
}

extension Color {
    init(hex: UInt32, alpha: Double = 1.0) {
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: alpha)
    }
}
