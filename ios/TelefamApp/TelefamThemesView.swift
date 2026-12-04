import SwiftUI
import TelefamShared

struct TelefamThemesView: View {
    let appearance: TelefamAppearanceSettingsDto
    let isDark: Bool
    let palette: TelefamPalette
    let onBack: () -> Void
    let onSelectTheme: (String) -> Void
    let onSelectBubbleColor: (String) -> Void

    @Environment(\.horizontalSizeClass) private var horizontalSizeClass
    @State private var selectedCategory: TelefamThemeCategory? = nil

    var body: some View {
        let activeTheme = TelefamThemesCatalog.resolveTheme(appearance.themeId)
        let activeBubble = TelefamThemesCatalog.resolveBubble(appearance.bubbleColorId)
        let filteredThemes: [TelefamWallpaperTheme] = if let selectedCategory {
            TelefamThemesCatalog.themes.filter { $0.category == selectedCategory }
        } else {
            TelefamThemesCatalog.themes
        }
        let pageBg = isDark ? Color(hex: 0x0E0E11) : Color(hex: 0xF6F6F9)

        VStack(spacing: 0) {
            TelefamWaveOverlayHeader(
                title: TelefamL10n.string("telefam_themes_title"),
                rightIcon: .palette,
                rightContentDescription: TelefamL10n.string("telefam_themes_title"),
                palette: palette,
                onBack: onBack
            )

            GeometryReader { proxy in
                let colCount: Int = if proxy.size.width >= 820 {
                    5
                } else if proxy.size.width >= 580 || horizontalSizeClass == .regular {
                    4
                } else {
                    3
                }
                let gridColumns = Array(
                    repeating: GridItem(.flexible(), spacing: 9),
                    count: colCount
                )

                ScrollView(showsIndicators: false) {
                    VStack(alignment: .leading, spacing: 14) {
                        TelefamLiveThemeBubblePreview(
                            theme: activeTheme,
                            bubble: activeBubble,
                            isDark: isDark
                        )
                        .padding(.horizontal, 14)
                        .padding(.top, 6)

                        Text(TelefamL10n.string("telefam_themes_bubble_colours"))
                            .font(.system(size: 15.5, weight: .bold, design: .rounded))
                            .foregroundStyle(palette.textPrimary)
                            .padding(.horizontal, 16)

                        ScrollView(.horizontal, showsIndicators: false) {
                            LazyHStack(spacing: 10) {
                                ForEach(TelefamThemesCatalog.bubbles) { style in
                                    TelefamBubblePreviewSwatchCard(
                                        style: style,
                                        selected: style.id == activeBubble.id,
                                        isDark: isDark,
                                        palette: palette,
                                        onTap: { onSelectBubbleColor(style.id) }
                                    )
                                }
                            }
                            .padding(.horizontal, 14)
                        }

                        Text(TelefamL10n.string("telefam_themes_wallpapers"))
                            .font(.system(size: 15.5, weight: .bold, design: .rounded))
                            .foregroundStyle(palette.textPrimary)
                            .padding(.horizontal, 16)

                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                categoryChip(
                                    label: TelefamL10n.string("telefam_theme_cat_all"),
                                    selected: selectedCategory == nil,
                                    onTap: { selectedCategory = nil }
                                )
                                ForEach(TelefamThemeCategory.allCases) { category in
                                    categoryChip(
                                        label: categoryLabel(category),
                                        selected: selectedCategory == category,
                                        onTap: { selectedCategory = category }
                                    )
                                }
                            }
                            .padding(.horizontal, 14)
                        }

                        LazyVGrid(columns: gridColumns, spacing: 9) {
                            ForEach(filteredThemes) { theme in
                                TelefamThemeGalleryTile(
                                    theme: theme,
                                    selected: theme.id == activeTheme.id,
                                    palette: palette,
                                    onTap: { onSelectTheme(theme.id) }
                                )
                            }
                        }
                        .padding(.horizontal, 12)
                        .padding(.bottom, 28)
                    }
                    .frame(maxWidth: 860)
                    .frame(maxWidth: .infinity)
                }
            }
        }
        .background(pageBg.ignoresSafeArea())
    }

    private func categoryLabel(_ category: TelefamThemeCategory) -> String {
        switch category {
        case .classic: return TelefamL10n.string("telefam_theme_cat_classic")
        case .architecture: return TelefamL10n.string("telefam_theme_cat_architecture")
        case .cityscapes: return TelefamL10n.string("telefam_theme_cat_cityscapes")
        case .wildlife: return TelefamL10n.string("telefam_theme_cat_wildlife")
        case .landscapes: return TelefamL10n.string("telefam_theme_cat_landscapes")
        }
    }

    private func categoryChip(label: String, selected: Bool, onTap: @escaping () -> Void) -> some View {
        Button(action: onTap) {
            Text(label)
                .font(.system(size: 12.5, weight: selected ? .semibold : .medium, design: .rounded))
                .foregroundStyle(selected ? .white : palette.textSecondary)
                .padding(.horizontal, 14)
                .padding(.vertical, 7)
                .background(
                    Capsule()
                        .fill(selected ? palette.brandCrimson : (isDark ? Color(hex: 0x191B22) : Color.white))
                )
                .overlay(
                    Capsule()
                        .stroke(
                            selected ? palette.brandCrimson : palette.dividerColor.opacity(0.5),
                            lineWidth: 1
                        )
                )
        }
        .buttonStyle(.plain)
    }
}

private struct TelefamLiveThemeBubblePreview: View {
    let theme: TelefamWallpaperTheme
    let bubble: TelefamBubbleStyle
    let isDark: Bool

    var body: some View {
        let incomingBg = (isDark ? Color(hex: 0x1F2330) : Color.white).opacity(isDark ? 0.88 : 0.92)
        let incomingText = isDark ? Color(hex: 0xF3F5FA) : Color(hex: 0x1A2233)

        ZStack {
            TelefamThemeWallpaperLayer(theme: theme, isDark: isDark)

            VStack(alignment: .leading, spacing: 12) {
                HStack(alignment: .bottom, spacing: 8) {
                    Text(TelefamL10n.string("telefam_themes_preview_incoming"))
                        .font(.system(size: 13, weight: .regular, design: .rounded))
                        .foregroundStyle(incomingText)
                    Text("09:40")
                        .font(.system(size: 10, weight: .regular, design: .rounded))
                        .foregroundStyle(incomingText.opacity(0.6))
                }
                .padding(.horizontal, 13)
                .padding(.vertical, 9)
                .background(
                    TelefamChatBubbleShape(isOutgoing: false)
                        .fill(incomingBg)
                        .shadow(color: Color.black.opacity(0.14), radius: 3, x: 0, y: 1)
                )

                Spacer(minLength: 0)

                HStack {
                    Spacer(minLength: 0)
                    TelefamDecoratedBubble(style: bubble, isOutgoing: true) {
                        HStack(alignment: .bottom, spacing: 6) {
                            Text(TelefamL10n.string("telefam_themes_preview_outgoing"))
                                .font(.system(size: 13, weight: .medium, design: .rounded))
                                .foregroundStyle(Color(hex: bubble.textHex))
                            Text("09:41")
                                .font(.system(size: 10, weight: .regular, design: .rounded))
                                .foregroundStyle(Color(hex: bubble.textHex).opacity(0.8))
                            TelefamLucideIconView(
                                kind: .checkCheck,
                                color: Color(hex: bubble.textHex).opacity(0.9),
                                lineWidth: 2.0
                            )
                            .frame(width: 13, height: 13)
                        }
                        .padding(.horizontal, 14)
                        .padding(.vertical, 10)
                    }
                }
            }
            .padding(14)
        }
        .frame(height: 172)
        .clipShape(RoundedRectangle(cornerRadius: 22, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 22, style: .continuous)
                .stroke(Color.white.opacity(isDark ? 0.14 : 0.35), lineWidth: 1)
        )
    }
}

private struct TelefamBubblePreviewSwatchCard: View {
    let style: TelefamBubbleStyle
    let selected: Bool
    let isDark: Bool
    let palette: TelefamPalette
    let onTap: () -> Void

    var body: some View {
        let cardBg = isDark ? Color(hex: 0x17181E) : Color.white
        let borderColor = selected ? Color(hex: style.startHex) : (isDark ? Color(hex: 0x282B36) : Color(hex: 0xE5E7EB))

        Button(action: onTap) {
            VStack(spacing: 7) {
                ZStack {
                    RoundedRectangle(cornerRadius: 11, style: .continuous)
                        .fill(isDark ? Color(hex: 0x101218) : Color(hex: 0xF3F4F6))

                    VStack(alignment: .leading, spacing: 5) {
                        HStack {
                            TelefamChatBubbleShape(isOutgoing: false)
                                .fill(isDark ? Color(hex: 0x2B303E) : Color.white)
                                .frame(width: 34, height: 12)
                            Spacer()
                        }

                        HStack {
                            Spacer()
                            TelefamDecoratedBubble(style: style, isOutgoing: true) {
                                HStack(spacing: 4) {
                                    Capsule()
                                        .fill(Color(hex: style.textHex).opacity(0.85))
                                        .frame(width: 28, height: 3.5)
                                    TelefamLucideIconView(
                                        kind: .checkCheck,
                                        color: Color(hex: style.textHex).opacity(0.9),
                                        lineWidth: 2.0
                                    )
                                    .frame(width: 9, height: 9)
                                }
                                .padding(.horizontal, 6)
                                .frame(width: 62, height: 21)
                            }
                        }
                    }
                    .padding(6)
                }
                .frame(height: 48)

                HStack(spacing: 4) {
                    Text(style.name)
                        .font(.system(size: 12, weight: selected ? .bold : .medium, design: .rounded))
                        .foregroundStyle(palette.textPrimary)
                        .lineLimit(1)
                    if selected {
                        TelefamLucideIconView(kind: .checkCircle2, color: Color(hex: style.startHex))
                            .frame(width: 13, height: 13)
                    }
                }
            }
            .padding(.horizontal, 8)
            .padding(.vertical, 10)
            .frame(width: 108)
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(cardBg)
                    .shadow(color: Color.black.opacity(selected ? 0.14 : 0.04), radius: selected ? 4 : 1.5, x: 0, y: 1.5)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .stroke(borderColor, lineWidth: selected ? 2 : 1)
            )
        }
        .buttonStyle(.plain)
        .accessibilityLabel(style.name)
    }
}

struct TelefamDecoratedBubble<Content: View>: View {
    let style: TelefamBubbleStyle
    var isOutgoing: Bool = true
    @ViewBuilder let content: () -> Content

    var body: some View {
        let shape = TelefamChatBubbleShape(isOutgoing: isOutgoing)
        let decoColor = Color(hex: style.decorationHex)

        content()
            .background(
                ZStack {
                    shape
                        .fill(
                            LinearGradient(
                                colors: [Color(hex: style.startHex), Color(hex: style.endHex)],
                                startPoint: .topLeading,
                                endPoint: .bottomTrailing
                            )
                        )

                    Canvas { context, size in
                        drawBubbleDecoration(context: context, size: size, decoration: style.decoration, decoColor: decoColor)
                    }
                    .clipShape(shape)
                }
            )
            .overlay(
                shape
                    .stroke(Color(hex: style.borderHex).opacity(0.55), lineWidth: 1)
            )
    }

    private func drawBubbleDecoration(
        context: GraphicsContext,
        size: CGSize,
        decoration: TelefamBubbleDecoration,
        decoColor: Color
    ) {
        let w = size.width
        let h = size.height

        switch decoration {
        case .glossyClassic:
            let oval = Path(ellipseIn: CGRect(x: w * 0.05, y: -h * 0.45, width: w * 0.9, height: h * 0.85))
            context.fill(oval, with: .color(decoColor.opacity(0.16)))

        case .frostedGlass:
            let r = h * 0.72
            let circle = Path(ellipseIn: CGRect(x: w * 0.88 - r, y: h * 0.15 - r, width: r * 2, height: r * 2))
            context.fill(circle, with: .color(decoColor.opacity(0.18)))
            var line = Path()
            line.move(to: CGPoint(x: 0, y: h * 0.12))
            line.addLine(to: CGPoint(x: w, y: h * 0.12))
            context.stroke(line, with: .color(decoColor.opacity(0.25)), lineWidth: 1.5)

        case .silkPinstripes:
            var x = -h
            var stripes = Path()
            while x < w + h {
                stripes.move(to: CGPoint(x: x, y: h))
                stripes.addLine(to: CGPoint(x: x + h * 0.7, y: 0))
                x += 12
            }
            context.stroke(stripes, with: .color(decoColor.opacity(0.14)), lineWidth: 1.6)

        case .starlightSparkle:
            let points: [(CGFloat, CGFloat, CGFloat)] = [
                (0.18, 0.28, 2.2),
                (0.48, 0.22, 1.5),
                (0.76, 0.34, 2.2),
                (0.34, 0.72, 1.5),
                (0.86, 0.75, 2.2)
            ]
            for (fx, fy, r) in points {
                let dot = Path(ellipseIn: CGRect(x: w * fx - r, y: h * fy - r, width: r * 2, height: r * 2))
                context.fill(dot, with: .color(decoColor.opacity(0.38)))
            }

        case .horizonRim:
            let topBand = Path(CGRect(x: 0, y: 0, width: w, height: h * 0.45))
            context.fill(
                topBand,
                with: .linearGradient(
                    Gradient(colors: [decoColor.opacity(0.24), Color.clear]),
                    startPoint: CGPoint(x: w * 0.5, y: 0),
                    endPoint: CGPoint(x: w * 0.5, y: h * 0.45)
                )
            )
            let r = h * 0.55
            let glow = Path(ellipseIn: CGRect(x: w * 0.15 - r, y: h * 0.9 - r, width: r * 2, height: r * 2))
            context.fill(glow, with: .color(decoColor.opacity(0.15)))

        case .carbonTech:
            let step: CGFloat = 10
            var x: CGFloat = 0
            while x < w {
                var y: CGFloat = 0
                while y < h {
                    let dot = Path(ellipseIn: CGRect(x: x - 0.9, y: y - 0.9, width: 1.8, height: 1.8))
                    context.fill(dot, with: .color(Color.white.opacity(0.09)))
                    y += step
                }
                x += step
            }
            var accent = Path()
            accent.move(to: CGPoint(x: w * 0.06, y: 2.5))
            accent.addLine(to: CGPoint(x: w * 0.36, y: 2.5))
            context.stroke(accent, with: .color(decoColor.opacity(0.68)), lineWidth: 2.2)

        case .petalWave:
            var wave = Path()
            wave.move(to: CGPoint(x: 0, y: h * 0.72))
            wave.addCurve(
                to: CGPoint(x: w, y: h * 0.38),
                control1: CGPoint(x: w * 0.3, y: h * 0.25),
                control2: CGPoint(x: w * 0.65, y: h * 0.95)
            )
            wave.addLine(to: CGPoint(x: w, y: h))
            wave.addLine(to: CGPoint(x: 0, y: h))
            wave.closeSubpath()
            context.fill(wave, with: .color(decoColor.opacity(0.18)))

        case .arcticLattice:
            let step: CGFloat = 14
            var x = -h
            var grid = Path()
            while x < w + h {
                grid.move(to: CGPoint(x: x, y: 0))
                grid.addLine(to: CGPoint(x: x + h, y: h))
                grid.move(to: CGPoint(x: x + h, y: 0))
                grid.addLine(to: CGPoint(x: x, y: h))
                x += step
            }
            context.stroke(grid, with: .color(decoColor.opacity(0.14)), lineWidth: 1.1)

        case .botanicalContour:
            for (scale, alpha, width): (CGFloat, Double, CGFloat) in [(0.7, 0.16, 1.8), (1.05, 0.12, 1.4)] {
                let r = h * scale
                let ring = Path(ellipseIn: CGRect(x: w * 0.9 - r, y: h * 0.85 - r, width: r * 2, height: r * 2))
                context.stroke(ring, with: .color(decoColor.opacity(alpha)), lineWidth: width)
            }

        case .auroraRibbon:
            var ribbon = Path()
            ribbon.move(to: CGPoint(x: 0, y: h * 0.22))
            ribbon.addCurve(
                to: CGPoint(x: w, y: h * 0.56),
                control1: CGPoint(x: w * 0.35, y: h * 0.78),
                control2: CGPoint(x: w * 0.72, y: -h * 0.1)
            )
            ribbon.addLine(to: CGPoint(x: w, y: h * 0.82))
            ribbon.addCurve(
                to: CGPoint(x: 0, y: h * 0.48),
                control1: CGPoint(x: w * 0.68, y: h * 0.22),
                control2: CGPoint(x: w * 0.32, y: h * 1.02)
            )
            ribbon.closeSubpath()
            context.fill(ribbon, with: .color(decoColor.opacity(0.22)))
        }
    }
}

struct TelefamChatBubbleShape: Shape {
    let isOutgoing: Bool

    func path(in rect: CGRect) -> Path {
        let radii = RectangleCornerRadii(
            topLeading: 16,
            bottomLeading: isOutgoing ? 16 : 4,
            bottomTrailing: isOutgoing ? 4 : 16,
            topTrailing: 16
        )
        return Path(roundedRect: rect, cornerRadii: radii, style: .continuous)
    }
}

private struct TelefamThemeGalleryTile: View {
    let theme: TelefamWallpaperTheme
    let selected: Bool
    let palette: TelefamPalette
    let onTap: () -> Void

    var body: some View {
        Button(action: onTap) {
            ZStack(alignment: .topTrailing) {
                TelefamThemeWallpaperLayer(theme: theme, isDark: false)
                    .aspectRatio(0.68, contentMode: .fit)
                    .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))

                if selected {
                    Circle()
                        .fill(palette.brandCrimson)
                        .frame(width: 22, height: 22)
                        .overlay(
                            TelefamLucideIconView(kind: .check, color: .white, lineWidth: 2.3)
                                .frame(width: 12, height: 12)
                        )
                        .padding(7)
                }
            }
            .overlay(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .stroke(
                        selected ? palette.brandCrimson : Color.black.opacity(0.08),
                        lineWidth: selected ? 3 : 0.6
                    )
            )
        }
        .buttonStyle(.plain)
        .accessibilityLabel(theme.title)
    }
}

struct TelefamThemeWallpaperLayer: View {
    let theme: TelefamWallpaperTheme
    let isDark: Bool

    var body: some View {
        ZStack {
            if let assetName = theme.assetName {
                Image(assetName)
                    .resizable()
                    .scaledToFill()
            } else {
                let colors = theme.gradientHexes.map { Color(hex: $0) }
                Canvas { context, size in
                    context.fill(
                        Path(CGRect(origin: .zero, size: size)),
                        with: .linearGradient(
                            Gradient(colors: colors),
                            startPoint: CGPoint(x: size.width * 0.5, y: 0),
                            endPoint: CGPoint(x: size.width * 0.5, y: size.height)
                        )
                    )
                    drawSceneIllustration(context: context, size: size, kind: theme.sceneKind, colors: colors)
                }
            }

            if isDark || theme.scrimAlpha > 0 {
                let overlayAlpha = isDark ? max(theme.scrimAlpha, 0.28) : theme.scrimAlpha
                Color.black.opacity(overlayAlpha)
            }
        }
        .clipped()
    }

    private func drawSceneIllustration(
        context: GraphicsContext,
        size: CGSize,
        kind: TelefamThemeSceneKind,
        colors: [Color]
    ) {
        let w = size.width
        let h = size.height

        switch kind {
        case .archSpiral:
            let topOval = Path(ellipseIn: CGRect(x: w * 0.2, y: h * 0.08, width: w * 0.6, height: h * 0.42))
            context.fill(topOval, with: .color(Color.white.opacity(0.22)))
            var arc = Path()
            arc.addArc(
                center: CGPoint(x: w * 0.5, y: h * 0.58),
                radius: w * 0.42,
                startAngle: .degrees(140),
                endAngle: .degrees(360),
                clockwise: false
            )
            context.stroke(arc, with: .color(Color.black.opacity(0.26)), lineWidth: w * 0.14)

        case .archAtrium:
            var beam = Path()
            beam.move(to: CGPoint(x: w * 0.15, y: h * 0.05))
            beam.addLine(to: CGPoint(x: w * 0.78, y: h * 0.18))
            beam.addLine(to: CGPoint(x: w * 0.55, y: h * 0.56))
            beam.addLine(to: CGPoint(x: w * 0.08, y: h * 0.42))
            beam.closeSubpath()
            context.fill(beam, with: .color(Color(hex: 0xE0F2FE).opacity(0.75)))
            context.fill(
                Path(CGRect(x: w * 0.62, y: 0, width: w * 0.22, height: h)),
                with: .color(Color.black.opacity(0.22))
            )

        case .archRotunda:
            for i in 1...6 {
                let r = w * CGFloat(i) * 0.13
                let ring = Path(ellipseIn: CGRect(x: w * 0.58 - r, y: h * 0.34 - r, width: r * 2, height: r * 2))
                context.stroke(ring, with: .color(Color.white.opacity(0.18)), lineWidth: 2.2)
            }

        case .archLattice, .archObsidianGrid:
            let cols = 6
            var grid = Path()
            for i in -cols...cols {
                let x = w * (CGFloat(i) / CGFloat(cols))
                grid.move(to: CGPoint(x: x, y: 0))
                grid.addLine(to: CGPoint(x: x + w * 0.45, y: h))
                grid.move(to: CGPoint(x: x + w * 0.45, y: 0))
                grid.addLine(to: CGPoint(x: x, y: h))
            }
            context.stroke(grid, with: .color(Color.white.opacity(0.18)), lineWidth: 1.8)

        case .archTerrace, .archCourtyard:
            for row in 0...5 {
                let y = h * (0.38 + CGFloat(row) * 0.11)
                var curve = Path()
                curve.move(to: CGPoint(x: 0, y: y))
                curve.addCurve(
                    to: CGPoint(x: w, y: y - h * 0.02),
                    control1: CGPoint(x: w * 0.35, y: y - h * 0.06),
                    control2: CGPoint(x: w * 0.65, y: y + h * 0.06)
                )
                curve.addLine(to: CGPoint(x: w, y: y + h * 0.08))
                curve.addLine(to: CGPoint(x: 0, y: y + h * 0.08))
                curve.closeSubpath()
                context.fill(curve, with: .color(Color.white.opacity(0.12 + Double(row) * 0.02)))
            }

        case .archColonnade:
            let count = 4
            let archW = w / CGFloat(count)
            for i in 0..<count {
                let ox = CGFloat(i) * archW
                var arch = Path()
                arch.addArc(
                    center: CGPoint(x: ox + archW * 0.425, y: h * 0.66),
                    radius: archW * 0.425,
                    startAngle: .degrees(180),
                    endAngle: .degrees(0),
                    clockwise: false
                )
                arch.closeSubpath()
                context.fill(arch, with: .color(Color(hex: 0x8C5A1E)))
                context.fill(
                    Path(CGRect(x: ox, y: h * 0.66, width: archW * 0.22, height: h * 0.34)),
                    with: .color(Color(hex: 0x714614))
                )
            }

        case .cityCanyonSun, .cityNeonNight, .cityTowersDusk:
            let heights: [CGFloat] = [0.55, 0.72, 0.42, 0.82, 0.64]
            let bw = w / CGFloat(heights.count)
            for (idx, hf) in heights.enumerated() {
                let rect = CGRect(x: CGFloat(idx) * bw + 2, y: h * (1 - hf), width: max(2, bw - 4), height: h * hf)
                context.fill(Path(rect), with: .color(Color.black.opacity(0.38)))
            }
            if kind == .cityNeonNight {
                let sign = Path(CGRect(x: w * 0.42, y: h * 0.32, width: w * 0.14, height: h * 0.34))
                context.fill(sign, with: .color(Color(hex: 0xFF2E55).opacity(0.85)))
            }

        case .citySnowStreet, .citySignalMist, .cityRainPuddle:
            context.fill(
                Path(CGRect(x: 0, y: h * 0.5, width: w, height: h * 0.5)),
                with: .linearGradient(
                    Gradient(colors: [Color.clear, Color.white.opacity(0.32)]),
                    startPoint: CGPoint(x: w * 0.5, y: h * 0.5),
                    endPoint: CGPoint(x: w * 0.5, y: h)
                )
            )
            var tracks = Path()
            tracks.move(to: CGPoint(x: w * 0.15, y: h))
            tracks.addLine(to: CGPoint(x: w * 0.45, y: h * 0.48))
            tracks.move(to: CGPoint(x: w * 0.85, y: h))
            tracks.addLine(to: CGPoint(x: w * 0.55, y: h * 0.48))
            context.stroke(tracks, with: .color(Color.black.opacity(0.22)), lineWidth: 3.5)

        case .cityPastelHill, .cityCrimsonTower:
            var spire = Path()
            spire.move(to: CGPoint(x: w * 0.34, y: h * 0.12))
            spire.addLine(to: CGPoint(x: w * 0.54, y: h * 0.92))
            spire.addLine(to: CGPoint(x: w * 0.16, y: h * 0.92))
            spire.closeSubpath()
            let spireColor = (colors.count > 1 ? colors[1] : Color.red).opacity(0.65)
            context.fill(spire, with: .color(spireColor))

        case .wildGoldenLight, .wildMeadowDawn, .wildBlossomField:
            let r = w * 0.32
            let sun = Path(ellipseIn: CGRect(x: w * 0.72 - r, y: h * 0.22 - r, width: r * 2, height: r * 2))
            context.fill(sun, with: .color(Color(hex: 0xFDE68A).opacity(0.42)))
            var hill = Path()
            hill.move(to: CGPoint(x: 0, y: h * 0.72))
            hill.addCurve(
                to: CGPoint(x: w, y: h * 0.65),
                control1: CGPoint(x: w * 0.35, y: h * 0.56),
                control2: CGPoint(x: w * 0.68, y: h * 0.84)
            )
            hill.addLine(to: CGPoint(x: w, y: h))
            hill.addLine(to: CGPoint(x: 0, y: h))
            hill.closeSubpath()
            context.fill(hill, with: .color(Color.black.opacity(0.22)))

        case .wildEmeraldRipple, .wildLagoonCoral:
            for i in 1...4 {
                let fi = CGFloat(i)
                let oval = Path(ellipseIn: CGRect(
                    x: w * (0.45 - fi * 0.1),
                    y: h * (0.55 - fi * 0.04),
                    width: w * fi * 0.2,
                    height: h * fi * 0.08
                ))
                context.stroke(oval, with: .color(Color.white.opacity(0.18)), lineWidth: 1.8)
            }

        case .wildPineRidge, .wildCanopyLeaf, .wildVelvetWings:
            var rays = Path()
            for a in 0...5 {
                let angle = Double(a) * 30.0 * (.pi / 180.0)
                rays.move(to: CGPoint(x: w * 0.2, y: h))
                rays.addLine(to: CGPoint(x: w * 0.2 + cos(angle) * w * 0.8, y: h - sin(angle) * h * 0.7))
            }
            context.stroke(rays, with: .color(Color.white.opacity(0.14)), lineWidth: 2.2)

        case .landDolomitePeaks, .landGlacierBay, .landBasaltGorge:
            var peak1 = Path()
            peak1.move(to: CGPoint(x: 0, y: h * 0.72))
            peak1.addLine(to: CGPoint(x: w * 0.42, y: h * 0.22))
            peak1.addLine(to: CGPoint(x: w * 0.85, y: h * 0.72))
            peak1.closeSubpath()
            context.fill(peak1, with: .color(Color.black.opacity(0.26)))

            var peak2 = Path()
            peak2.move(to: CGPoint(x: w * 0.35, y: h * 0.78))
            peak2.addLine(to: CGPoint(x: w * 0.76, y: h * 0.34))
            peak2.addLine(to: CGPoint(x: w, y: h * 0.78))
            peak2.closeSubpath()
            context.fill(peak2, with: .color(Color.black.opacity(0.2)))

        case .landAutumnValley, .landCoastalCliffs, .landTurquoiseIsle, .landMeadowSky:
            var river = Path()
            river.move(to: CGPoint(x: w * 0.62, y: h * 0.25))
            river.addCurve(
                to: CGPoint(x: w * 0.32, y: h),
                control1: CGPoint(x: w * 0.25, y: h * 0.45),
                control2: CGPoint(x: w * 0.85, y: h * 0.68)
            )
            river.addLine(to: CGPoint(x: w * 0.52, y: h))
            river.addCurve(
                to: CGPoint(x: w * 0.72, y: h * 0.25),
                control1: CGPoint(x: w * 0.96, y: h * 0.68),
                control2: CGPoint(x: w * 0.42, y: h * 0.45)
            )
            river.closeSubpath()
            context.fill(river, with: .color(Color.white.opacity(0.28)))

        case .landRedwoodMist:
            let trunks: [CGFloat] = [0.12, 0.28, 0.48, 0.66, 0.84]
            for tx in trunks {
                var tree = Path()
                tree.move(to: CGPoint(x: w * tx, y: h))
                tree.addLine(to: CGPoint(x: w * (0.5 + (tx - 0.5) * 0.45), y: 0))
                context.stroke(tree, with: .color(Color(hex: 0x1F1209).opacity(0.75)), lineWidth: w * 0.06)
            }

        case .classicCrimson, .classicObsidian, .classicEmerald:
            let r1 = w * 0.55
            let c1 = Path(ellipseIn: CGRect(x: w * 0.85 - r1, y: h * 0.15 - r1, width: r1 * 2, height: r1 * 2))
            context.fill(c1, with: .color(Color.white.opacity(0.08)))
            let r2 = w * 0.45
            let c2 = Path(ellipseIn: CGRect(x: w * 0.15 - r2, y: h * 0.85 - r2, width: r2 * 2, height: r2 * 2))
            context.fill(c2, with: .color(Color.white.opacity(0.06)))

        case .photoAsset:
            break
        }
    }
}
