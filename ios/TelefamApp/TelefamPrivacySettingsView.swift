import SwiftUI
import TelefamShared
import UIKit

struct TelefamPrivacySettingsView: View {
    let settings: TelefamPrivacySettingsDto
    let isDark: Bool
    let palette: TelefamPalette
    let onBack: () -> Void
    let onUpdateSettings: (TelefamPrivacySettingsDto) -> Void

    var body: some View {
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF7F7F9)
        let rowSurface = isDark ? Color(hex: 0x17181E) : Color.white
        let rowBorder = isDark ? Color(hex: 0x282B36) : Color(hex: 0xE7E8EC)
        let heroSurface = isDark ? Color(hex: 0x241418) : Color(hex: 0xFDF0F2)
        let heroBorder = isDark ? Color(hex: 0x472329) : Color(hex: 0xF6D9DD)

        VStack(spacing: 0) {
            TelefamWaveOverlayHeader(
                title: TelefamL10n.string("telefam_menu_privacy_settings"),
                rightIcon: .lock,
                rightContentDescription: TelefamL10n.string("telefam_menu_privacy_settings"),
                palette: palette,
                onBack: onBack
            )

            ScrollView(showsIndicators: false) {
                VStack(spacing: 9) {
                    heroCard(surface: heroSurface, border: heroBorder)
                    sectionHeaderPill

                    audienceCard(
                        titleKey: "telefam_privacy_screenshot_title",
                        subtitleKey: "telefam_privacy_screenshot_desc",
                        value: settings.whoCanScreenshot,
                        surface: rowSurface,
                        border: rowBorder,
                        leading: {
                            TelefamLucideIconView(kind: .camera, color: Color(hex: 0xE00717))
                                .frame(width: 24, height: 24)
                        },
                        onSelect: { next in
                            var copy = settings
                            copy.whoCanScreenshot = next
                            onUpdateSettings(copy)
                        }
                    )

                    audienceCard(
                        titleKey: "telefam_privacy_online_title",
                        subtitleKey: "telefam_privacy_online_desc",
                        value: settings.onlineIndicators,
                        surface: rowSurface,
                        border: rowBorder,
                        leading: {
                            Circle()
                                .fill(Color(hex: 0x10C800))
                                .frame(width: 22, height: 22)
                        },
                        onSelect: { next in
                            var copy = settings
                            copy.onlineIndicators = next
                            onUpdateSettings(copy)
                        }
                    )

                    audienceCard(
                        titleKey: "telefam_privacy_typing_title",
                        subtitleKey: "telefam_privacy_typing_desc",
                        value: settings.typingIndicators,
                        surface: rowSurface,
                        border: rowBorder,
                        leading: {
                            TelefamLucideIconView(kind: .messageSquareMore, color: Color(hex: 0x0A7AFF))
                                .frame(width: 24, height: 24)
                        },
                        onSelect: { next in
                            var copy = settings
                            copy.typingIndicators = next
                            onUpdateSettings(copy)
                        }
                    )

                    toggleCard(
                        titleKey: "telefam_privacy_read_receipt_title",
                        subtitleKey: "telefam_privacy_read_receipt_desc",
                        isOn: settings.readReceipt,
                        surface: rowSurface,
                        border: rowBorder,
                        leading: {
                            TelefamLucideIconView(kind: .checkCheck, color: Color(hex: 0x0A7AFF))
                                .frame(width: 25, height: 25)
                        },
                        onToggle: { checked in
                            var copy = settings
                            copy.readReceipt = checked
                            onUpdateSettings(copy)
                        }
                    )

                    audienceCard(
                        titleKey: "telefam_privacy_forward_title",
                        subtitleKey: "telefam_privacy_forward_desc",
                        value: settings.forwardMessage,
                        surface: rowSurface,
                        border: rowBorder,
                        leading: {
                            TelefamLucideIconView(kind: .forward, color: Color(hex: 0xE00717))
                                .frame(width: 24, height: 24)
                        },
                        onSelect: { next in
                            var copy = settings
                            copy.forwardMessage = next
                            onUpdateSettings(copy)
                        }
                    )

                    audienceCard(
                        titleKey: "telefam_privacy_copy_title",
                        subtitleKey: "telefam_privacy_copy_desc",
                        value: settings.copyMessage,
                        surface: rowSurface,
                        border: rowBorder,
                        leading: {
                            TelefamLucideIconView(kind: .copy, color: Color(hex: 0x8B00E8))
                                .frame(width: 23, height: 23)
                        },
                        onSelect: { next in
                            var copy = settings
                            copy.copyMessage = next
                            onUpdateSettings(copy)
                        }
                    )

                    audienceCard(
                        titleKey: "telefam_privacy_save_media_title",
                        subtitleKey: "telefam_privacy_save_media_desc",
                        value: settings.saveMedia,
                        surface: rowSurface,
                        border: rowBorder,
                        leading: {
                            TelefamLucideIconView(kind: .download, color: Color(hex: 0x10A844))
                                .frame(width: 24, height: 24)
                        },
                        onSelect: { next in
                            var copy = settings
                            copy.saveMedia = next
                            onUpdateSettings(copy)
                        }
                    )

                    toggleCard(
                        titleKey: "telefam_privacy_message_request_title",
                        subtitleKey: "telefam_privacy_message_request_desc",
                        isOn: settings.messageRequest,
                        surface: rowSurface,
                        border: rowBorder,
                        leading: {
                            TelefamLucideIconView(kind: .mail, color: Color(hex: 0xFF7A00))
                                .frame(width: 24, height: 24)
                        },
                        onToggle: { checked in
                            var copy = settings
                            copy.messageRequest = checked
                            onUpdateSettings(copy)
                        }
                    )

                    audienceCard(
                        titleKey: "telefam_privacy_call_title",
                        subtitleKey: "telefam_privacy_call_desc",
                        value: settings.allowCalls,
                        surface: rowSurface,
                        border: rowBorder,
                        leading: {
                            TelefamLucideIconView(kind: .phone, color: Color(hex: 0x10A844))
                                .frame(width: 23, height: 23)
                        },
                        onSelect: { next in
                            var copy = settings
                            copy.allowCalls = next
                            onUpdateSettings(copy)
                        }
                    )
                }
                .padding(.horizontal, 14)
                .padding(.top, 12)
                .padding(.bottom, 28)
                .frame(maxWidth: 680)
                .frame(maxWidth: .infinity)
            }
        }
        .background(pageBg.ignoresSafeArea())
    }

    private func heroCard(surface: Color, border: Color) -> some View {
        HStack(spacing: 12) {
            TelefamPrivacyShieldHeroBadge(accentColor: palette.brandCrimson)

            VStack(alignment: .leading, spacing: 2) {
                Text(TelefamL10n.string("telefam_privacy_hero_title"))
                    .font(.system(size: 15.5, weight: .bold, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                Text(TelefamL10n.string("telefam_privacy_hero_subtitle"))
                    .font(.system(size: 12.5, weight: .regular, design: .rounded))
                    .foregroundStyle(palette.homeMutedText)
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 13)
        .frame(maxWidth: .infinity)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(surface)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .stroke(border, lineWidth: 1)
        )
    }

    private var sectionHeaderPill: some View {
        HStack {
            Text(TelefamL10n.string("telefam_privacy_section_options"))
                .font(.system(size: 14.5, weight: .semibold, design: .rounded))
                .foregroundStyle(.white)
            Spacer()
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        .background(
            RoundedRectangle(cornerRadius: 12, style: .continuous)
                .fill(
                    LinearGradient(
                        colors: [palette.waveTopStart, palette.waveTopEnd],
                        startPoint: .leading,
                        endPoint: .trailing
                    )
                )
        )
        .padding(.vertical, 2)
    }

    private func audienceCard<Leading: View>(
        titleKey: String,
        subtitleKey: String,
        value: String,
        surface: Color,
        border: Color,
        @ViewBuilder leading: () -> Leading,
        onSelect: @escaping (String) -> Void
    ) -> some View {
        let isNobody = value.caseInsensitiveCompare("NOBODY") == .orderedSame
        let pillLabel = TelefamL10n.string(isNobody ? "telefam_privacy_nobody" : "telefam_privacy_anyone")
        let pillBg: Color = if isNobody {
            isDark ? Color(hex: 0x282B36) : Color(hex: 0xECEEF3)
        } else {
            isDark ? Color(hex: 0x3A161D) : Color(hex: 0xFDECEF)
        }
        let pillTint: Color = if isNobody {
            palette.textSecondary
        } else {
            isDark ? Color(hex: 0xFF6B76) : Color(hex: 0xE00717)
        }

        return HStack(spacing: 12) {
            ZStack {
                leading()
            }
            .frame(width: 36, height: 36)

            VStack(alignment: .leading, spacing: 2) {
                Text(TelefamL10n.string(titleKey))
                    .font(.system(size: 14.5, weight: .bold, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                    .lineLimit(1)
                Text(TelefamL10n.string(subtitleKey))
                    .font(.system(size: 12, weight: .regular, design: .rounded))
                    .foregroundStyle(palette.homeMutedText)
                    .fixedSize(horizontal: false, vertical: true)
            }

            Spacer(minLength: 8)

            Menu {
                Button {
                    onSelect("ANYONE")
                } label: {
                    menuOptionLabel(
                        key: "telefam_privacy_anyone",
                        selected: !isNobody,
                        tint: palette.brandCrimson
                    )
                }
                Button {
                    onSelect("NOBODY")
                } label: {
                    menuOptionLabel(
                        key: "telefam_privacy_nobody",
                        selected: isNobody,
                        tint: palette.brandCrimson
                    )
                }
            } label: {
                HStack(spacing: 5) {
                    Text(pillLabel)
                        .font(.system(size: 13, weight: .semibold, design: .rounded))
                        .foregroundStyle(pillTint)
                    TelefamLucideIconView(kind: .chevronDown, color: pillTint)
                        .frame(width: 13, height: 13)
                }
                .padding(.horizontal, 13)
                .padding(.vertical, 7)
                .frame(minHeight: 34)
                .background(
                    Capsule()
                        .fill(pillBg)
                )
            }
            .frame(minHeight: 48)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 10)
        .background(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(surface)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .stroke(border, lineWidth: 1)
        )
    }

    private func toggleCard<Leading: View>(
        titleKey: String,
        subtitleKey: String,
        isOn: Bool,
        surface: Color,
        border: Color,
        @ViewBuilder leading: () -> Leading,
        onToggle: @escaping (Bool) -> Void
    ) -> some View {
        HStack(spacing: 12) {
            ZStack {
                leading()
            }
            .frame(width: 36, height: 36)

            VStack(alignment: .leading, spacing: 2) {
                Text(TelefamL10n.string(titleKey))
                    .font(.system(size: 14.5, weight: .bold, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                    .lineLimit(1)
                Text(TelefamL10n.string(subtitleKey))
                    .font(.system(size: 12, weight: .regular, design: .rounded))
                    .foregroundStyle(palette.homeMutedText)
                    .fixedSize(horizontal: false, vertical: true)
            }

            Spacer(minLength: 8)

            TelefamCrimsonPillSwitch(
                isOn: isOn,
                isDark: isDark,
                accessibilityTitle: TelefamL10n.string(titleKey),
                onToggle: { onToggle(!isOn) }
            )
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 10)
        .background(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .fill(surface)
        )
        .overlay(
            RoundedRectangle(cornerRadius: 14, style: .continuous)
                .stroke(border, lineWidth: 1)
        )
    }

    @MainActor
    @ViewBuilder
    private func menuOptionLabel(key: String, selected: Bool, tint: Color) -> some View {
        if selected,
           let uiImg = ImageRenderer(
               content: TelefamLucideIconView(kind: .check, color: tint)
                   .frame(width: 16, height: 16)
           ).uiImage {
            Label {
                Text(TelefamL10n.string(key))
            } icon: {
                Image(uiImage: uiImg)
            }
        } else {
            Text(TelefamL10n.string(key))
        }
    }
}

struct TelefamWaveOverlayHeader: View {
    let title: String
    let rightIcon: TelefamLucideIconKind
    let rightContentDescription: String
    let palette: TelefamPalette
    let onBack: () -> Void

    var body: some View {
        HStack(spacing: 8) {
            Button(action: onBack) {
                Circle()
                    .fill(Color.black.opacity(0.24))
                    .frame(width: 38, height: 38)
                    .overlay(
                        TelefamLucideIconView(kind: .chevronLeft, color: .white)
                            .frame(width: 21, height: 21)
                    )
                    .frame(width: 48, height: 48)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(TelefamL10n.string("telefam_cd_back"))

            Text(title)
                .font(.system(size: 20, weight: .bold, design: .rounded))
                .foregroundStyle(.white)
                .lineLimit(1)
                .frame(maxWidth: .infinity)

            Circle()
                .fill(Color.black.opacity(0.24))
                .frame(width: 38, height: 38)
                .overlay(
                    TelefamLucideIconView(kind: rightIcon, color: .white)
                        .frame(width: 19, height: 19)
                )
                .frame(width: 48, height: 48)
                .accessibilityLabel(rightContentDescription)
        }
        .padding(.horizontal, 12)
        .padding(.top, 6)
        .padding(.bottom, 16)
        .background(
            TelefamWaveOverlayHeaderBackground(palette: palette)
                .ignoresSafeArea(edges: .top)
        )
    }
}

private struct TelefamWaveOverlayHeaderBackground: View {
    let palette: TelefamPalette

    var body: some View {
        Canvas { context, size in
            let w = size.width
            let h = size.height

            var basePath = Path()
            basePath.move(to: CGPoint(x: 0, y: 0))
            basePath.addLine(to: CGPoint(x: w, y: 0))
            basePath.addLine(to: CGPoint(x: w, y: h * 0.84))
            basePath.addCurve(
                to: CGPoint(x: 0, y: h * 0.92),
                control1: CGPoint(x: w * 0.72, y: h * 1.03),
                control2: CGPoint(x: w * 0.28, y: h * 0.74)
            )
            basePath.closeSubpath()

            context.fill(
                basePath,
                with: .linearGradient(
                    Gradient(colors: [palette.waveTopStart, palette.waveTopEnd]),
                    startPoint: CGPoint(x: 0, y: h * 0.5),
                    endPoint: CGPoint(x: w, y: h * 0.5)
                )
            )

            var accentPath = Path()
            accentPath.move(to: CGPoint(x: 0, y: h * 0.26))
            accentPath.addCurve(
                to: CGPoint(x: w, y: h * 0.38),
                control1: CGPoint(x: w * 0.34, y: h * 0.56),
                control2: CGPoint(x: w * 0.66, y: h * 0.06)
            )
            accentPath.addLine(to: CGPoint(x: w, y: h * 0.64))
            accentPath.addCurve(
                to: CGPoint(x: 0, y: h * 0.56),
                control1: CGPoint(x: w * 0.64, y: h * 0.36),
                control2: CGPoint(x: w * 0.35, y: h * 0.86)
            )
            accentPath.closeSubpath()

            context.fill(accentPath, with: .color(Color.white.opacity(0.08)))
        }
    }
}

private struct TelefamPrivacyShieldHeroBadge: View {
    let accentColor: Color

    var body: some View {
        ZStack {
            Canvas { context, size in
                let w = size.width
                let h = size.height
                var shield = Path()
                shield.move(to: CGPoint(x: w * 0.5, y: h * 0.04))
                shield.addLine(to: CGPoint(x: w * 0.92, y: h * 0.22))
                shield.addLine(to: CGPoint(x: w * 0.92, y: h * 0.52))
                shield.addCurve(
                    to: CGPoint(x: w * 0.5, y: h * 0.98),
                    control1: CGPoint(x: w * 0.92, y: h * 0.77),
                    control2: CGPoint(x: w * 0.72, y: h * 0.92)
                )
                shield.addCurve(
                    to: CGPoint(x: w * 0.08, y: h * 0.52),
                    control1: CGPoint(x: w * 0.28, y: h * 0.92),
                    control2: CGPoint(x: w * 0.08, y: h * 0.77)
                )
                shield.addLine(to: CGPoint(x: w * 0.08, y: h * 0.22))
                shield.closeSubpath()
                context.fill(shield, with: .color(accentColor))
            }
            .frame(width: 34, height: 34)

            TelefamLucideIconView(kind: .lock, color: .white)
                .frame(width: 15, height: 15)
        }
        .frame(width: 38, height: 38)
    }
}

private struct TelefamCrimsonPillSwitch: View {
    let isOn: Bool
    let isDark: Bool
    let accessibilityTitle: String
    let onToggle: () -> Void

    var body: some View {
        let trackColor: Color = if isOn {
            Color(hex: 0xE00717)
        } else {
            isDark ? Color(hex: 0x343846) : Color(hex: 0xD1D5DF)
        }

        Button {
            withAnimation(.spring(response: 0.22, dampingFraction: 0.8)) {
                onToggle()
            }
        } label: {
            ZStack(alignment: isOn ? .trailing : .leading) {
                RoundedRectangle(cornerRadius: 17, style: .continuous)
                    .fill(trackColor)
                    .frame(width: 56, height: 34)

                Circle()
                    .fill(Color.white)
                    .frame(width: 28, height: 28)
                    .padding(3)
                    .shadow(color: Color.black.opacity(0.14), radius: 1.5, x: 0, y: 1)
            }
            .frame(minWidth: 56, minHeight: 48)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(accessibilityTitle)
        .accessibilityValue(isOn ? "On" : "Off")
    }
}
