import SwiftUI
import TelefamShared

struct TelefamTopWaveShape: Shape {
    func path(in rect: CGRect) -> Path {
        let w = rect.width
        let h = rect.height
        var path = Path()
        path.move(to: CGPoint(x: 0, y: 0))
        path.addLine(to: CGPoint(x: 0, y: h * 0.88))
        path.addCurve(
            to: CGPoint(x: w * 0.56, y: h * 0.28),
            control1: CGPoint(x: w * 0.14, y: h * 1.02),
            control2: CGPoint(x: w * 0.34, y: h * 0.32)
        )
        path.addCurve(
            to: CGPoint(x: w, y: h * 0.86),
            control1: CGPoint(x: w * 0.74, y: h * 0.25),
            control2: CGPoint(x: w * 0.88, y: h * 0.96)
        )
        path.addLine(to: CGPoint(x: w, y: 0))
        path.closeSubpath()
        return path
    }
}

struct TelefamBottomWaveShape: Shape {
    func path(in rect: CGRect) -> Path {
        let w = rect.width
        let h = rect.height
        var path = Path()
        path.move(to: CGPoint(x: 0, y: h))
        path.addLine(to: CGPoint(x: 0, y: h * 0.28))
        path.addCurve(
            to: CGPoint(x: w * 0.54, y: h * 0.42),
            control1: CGPoint(x: w * 0.16, y: h * 0.02),
            control2: CGPoint(x: w * 0.34, y: h * 0.14)
        )
        path.addCurve(
            to: CGPoint(x: w, y: h * 0.26),
            control1: CGPoint(x: w * 0.72, y: h * 0.66),
            control2: CGPoint(x: w * 0.86, y: h * 0.18)
        )
        path.addLine(to: CGPoint(x: w, y: h))
        path.closeSubpath()
        return path
    }
}

struct TelefamPaperPlaneGlyph: View {
    var color: Color = .white

    var body: some View {
        Canvas { context, size in
            let w = size.width
            let h = size.height

            var plane = Path()
            plane.move(to: CGPoint(x: w * 0.94, y: h * 0.08))
            plane.addLine(to: CGPoint(x: w * 0.05, y: h * 0.44))
            plane.addLine(to: CGPoint(x: w * 0.36, y: h * 0.58))
            plane.addLine(to: CGPoint(x: w * 0.82, y: h * 0.20))
            plane.addLine(to: CGPoint(x: w * 0.46, y: h * 0.66))
            plane.addLine(to: CGPoint(x: w * 0.74, y: h * 0.90))
            plane.closeSubpath()
            context.fill(plane, with: .color(color))

            var fold = Path()
            fold.move(to: CGPoint(x: w * 0.36, y: h * 0.58))
            fold.addLine(to: CGPoint(x: w * 0.41, y: h * 0.88))
            fold.addLine(to: CGPoint(x: w * 0.55, y: h * 0.72))
            fold.addLine(to: CGPoint(x: w * 0.46, y: h * 0.66))
            fold.closeSubpath()
            context.fill(fold, with: .color(color.opacity(0.86)))
        }
    }
}

struct TelefamPaperPlaneLogo: View {
    let palette: TelefamPalette

    var body: some View {
        ZStack {
            Circle()
                .fill(
                    LinearGradient(
                        colors: [palette.buttonGradientTop, palette.buttonGradientBottom],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
                .frame(width: 74, height: 74)
                .shadow(color: palette.brandCrimson.opacity(0.42), radius: 10, x: 0, y: 5)

            TelefamPaperPlaneGlyph(color: .white)
                .frame(width: 40, height: 40)
        }
        .accessibilityLabel(TelefamL10n.string("telefam_cd_logo"))
    }
}

struct TelefamShieldBadge: View {
    let palette: TelefamPalette

    var body: some View {
        Canvas { context, size in
            let w = size.width
            let h = size.height

            var shield = Path()
            shield.move(to: CGPoint(x: w * 0.50, y: h * 0.05))
            shield.addLine(to: CGPoint(x: w * 0.92, y: h * 0.20))
            shield.addCurve(
                to: CGPoint(x: w * 0.50, y: h * 0.95),
                control1: CGPoint(x: w * 0.92, y: h * 0.56),
                control2: CGPoint(x: w * 0.78, y: h * 0.80)
            )
            shield.addCurve(
                to: CGPoint(x: w * 0.08, y: h * 0.20),
                control1: CGPoint(x: w * 0.22, y: h * 0.80),
                control2: CGPoint(x: w * 0.08, y: h * 0.56)
            )
            shield.closeSubpath()

            context.stroke(
                shield,
                with: .color(palette.emeraldGlow.opacity(0.35)),
                style: StrokeStyle(lineWidth: 5)
            )
            context.fill(
                shield,
                with: .linearGradient(
                    Gradient(colors: [
                        palette.emeraldBezelLight,
                        palette.emeraldBezelMid,
                        palette.emeraldBezelDark
                    ]),
                    startPoint: CGPoint(x: w * 0.5, y: 0),
                    endPoint: CGPoint(x: w * 0.5, y: h)
                )
            )
            context.stroke(
                shield,
                with: .color(palette.emeraldBezelLight),
                style: StrokeStyle(lineWidth: 1.5, lineJoin: .round)
            )

            var check = Path()
            check.move(to: CGPoint(x: w * 0.30, y: h * 0.50))
            check.addLine(to: CGPoint(x: w * 0.45, y: h * 0.65))
            check.addLine(to: CGPoint(x: w * 0.72, y: h * 0.36))
            context.stroke(
                check,
                with: .color(.white),
                style: StrokeStyle(lineWidth: w * 0.11, lineCap: .round, lineJoin: .round)
            )
        }
        .frame(width: 48, height: 52)
        .accessibilityLabel(TelefamL10n.string("telefam_cd_shield"))
    }
}

struct TelefamEmeraldFrameCard<Content: View>: View {
    let palette: TelefamPalette
    @ViewBuilder let content: Content

    var body: some View {
        ZStack(alignment: .top) {
            ZStack {
                RoundedRectangle(cornerRadius: 26, style: .continuous)
                    .fill(
                        LinearGradient(
                            colors: [
                                palette.emeraldBezelDark,
                                palette.emeraldBezelLight,
                                palette.emeraldBezelMid,
                                palette.emeraldBezelLight,
                                palette.emeraldBezelDark
                            ],
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 26, style: .continuous)
                            .stroke(
                                LinearGradient(
                                    colors: [
                                        palette.emeraldBezelLight,
                                        palette.emeraldBezelDark,
                                        palette.emeraldBezelLight
                                    ],
                                    startPoint: .top,
                                    endPoint: .bottom
                                ),
                                lineWidth: 1.5
                            )
                    )
                    .shadow(color: palette.emeraldGlow.opacity(0.32), radius: 14, x: 0, y: 0)
                    .shadow(color: palette.emeraldGlow.opacity(0.20), radius: 24, x: 0, y: 0)

                content
                    .padding(.horizontal, 20)
                    .padding(.vertical, 26)
                    .frame(maxWidth: .infinity)
                    .background(
                        RoundedRectangle(cornerRadius: 19, style: .continuous)
                            .fill(palette.cardBackground)
                            .shadow(color: Color.black.opacity(0.18), radius: 4, x: 0, y: 2)
                    )
                    .padding(9)
            }
            .padding(.top, 24)

            TelefamShieldBadge(palette: palette)
        }
    }
}

struct TelefamPrimaryButton: View {
    let title: String
    let isLoading: Bool
    let isEnabled: Bool
    let palette: TelefamPalette
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            ZStack {
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(
                        LinearGradient(
                            colors: [
                                palette.buttonGradientTop.opacity(isEnabled || isLoading ? 1.0 : 0.55),
                                palette.buttonGradientBottom.opacity(isEnabled || isLoading ? 1.0 : 0.55)
                            ],
                            startPoint: .top,
                            endPoint: .bottom
                        )
                    )
                    .frame(height: 52)
                    .shadow(
                        color: isEnabled ? palette.brandCrimson.opacity(0.42) : .clear,
                        radius: 6,
                        x: 0,
                        y: 3
                    )

                if isLoading {
                    ProgressView()
                        .tint(.white)
                } else {
                    HStack(spacing: 8) {
                        Text(title)
                            .font(.system(size: 17, weight: .bold, design: .rounded))
                            .foregroundStyle(.white)
                        TelefamPaperPlaneGlyph(color: .white)
                            .frame(width: 18, height: 18)
                            .accessibilityHidden(true)
                    }
                }
            }
        }
        .buttonStyle(.plain)
        .disabled(!isEnabled || isLoading)
    }
}

struct TelefamAppleButton: View {
    let title: String
    let isLoading: Bool
    let palette: TelefamPalette
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 12) {
                Image(systemName: "apple.logo")
                    .font(.system(size: 20, weight: .semibold))
                    .foregroundStyle(palette.textPrimary)
                    .accessibilityHidden(true)
                Text(title)
                    .font(.system(size: 15, weight: .semibold, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
            }
            .frame(maxWidth: .infinity)
            .frame(height: 50)
            .background(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(palette.appleButtonSurface)
                    .shadow(color: Color.black.opacity(0.08), radius: 2, x: 0, y: 1)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .stroke(palette.appleButtonBorder, lineWidth: 1)
            )
        }
        .buttonStyle(.plain)
        .disabled(isLoading)
    }
}
