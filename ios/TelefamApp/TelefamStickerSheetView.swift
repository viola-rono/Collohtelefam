import ImageIO
import SwiftUI
import TelefamShared
import UIKit

struct TelefamWavingFoxGreetingStickerView: View {
    let size: CGFloat
    let onTap: (() -> Void)?

    init(size: CGFloat = 152, onTap: (() -> Void)? = nil) {
        self.size = size
        self.onTap = onTap
    }

    var body: some View {
        let content = TimelineView(.animation(minimumInterval: 1.0 / 30.0)) { context in
            let t = context.date.timeIntervalSinceReferenceDate
            let waveAngle = sin(t * 4.6) * 16.0 + 2.0
            let bobOffset = CGFloat(sin(t * 2.6) * 3.5)
            let ringPulse = CGFloat(0.985 + sin(t * 2.2) * 0.045)

            Canvas { graphics, canvasSize in
                let w = canvasSize.width
                let h = canvasSize.height
                let cx = w * 0.5
                let cy = h * 0.5 + bobOffset
                let ringRadius = w * 0.42 * ringPulse

                let auraRect = CGRect(
                    x: cx - ringRadius,
                    y: h * 0.52 - ringRadius,
                    width: ringRadius * 2,
                    height: ringRadius * 2
                )
                graphics.stroke(
                    Path(ellipseIn: auraRect),
                    with: .conicGradient(
                        Gradient(colors: [
                            Color(hex: 0xFFD54F),
                            Color(hex: 0xFF9100),
                            Color(hex: 0xFFEA78),
                            Color(hex: 0xFFAB00),
                            Color(hex: 0xFFD54F)
                        ]),
                        center: CGPoint(x: cx, y: h * 0.52)
                    ),
                    lineWidth: max(2.0, w * 0.042)
                )

                let sp1 = CGRect(x: cx - ringRadius * 0.86 - w * 0.022, y: cy - ringRadius * 0.65 - w * 0.022, width: w * 0.044, height: w * 0.044)
                let sp2 = CGRect(x: cx + ringRadius * 0.88 - w * 0.018, y: cy - ringRadius * 0.58 - w * 0.018, width: w * 0.036, height: w * 0.036)
                graphics.fill(Path(ellipseIn: sp1), with: .color(Color(hex: 0xFFE082).opacity(0.88)))
                graphics.fill(Path(ellipseIn: sp2), with: .color(Color(hex: 0xFFD54F).opacity(0.92)))

                // Tail
                graphics.drawLayer { layer in
                    let pivot = CGPoint(x: cx - w * 0.14, y: cy + h * 0.18)
                    layer.translateBy(x: pivot.x, y: pivot.y)
                    layer.rotate(by: .degrees(waveAngle * 0.3))
                    layer.translateBy(x: -pivot.x, y: -pivot.y)

                    var tail = Path()
                    tail.move(to: CGPoint(x: cx - w * 0.12, y: cy + h * 0.18))
                    tail.addCurve(
                        to: CGPoint(x: cx - w * 0.24, y: cy - h * 0.05),
                        control1: CGPoint(x: cx - w * 0.34, y: cy + h * 0.24),
                        control2: CGPoint(x: cx - w * 0.38, y: cy - h * 0.02)
                    )
                    tail.addCurve(
                        to: CGPoint(x: cx - w * 0.12, y: cy + h * 0.18),
                        control1: CGPoint(x: cx - w * 0.16, y: cy - h * 0.02),
                        control2: CGPoint(x: cx - w * 0.12, y: cy + h * 0.10)
                    )
                    tail.closeSubpath()
                    layer.fill(tail, with: .color(Color(hex: 0xFF6D1F)))

                    let tipR = w * 0.055
                    layer.fill(
                        Path(ellipseIn: CGRect(x: cx - w * 0.26 - tipR, y: cy - h * 0.02 - tipR, width: tipR * 2, height: tipR * 2)),
                        with: .color(Color(hex: 0xFFF5EB))
                    )
                }

                // Torso + chest tuft
                graphics.fill(
                    Path(ellipseIn: CGRect(x: cx - w * 0.15, y: cy + h * 0.05, width: w * 0.30, height: h * 0.27)),
                    with: .color(Color(hex: 0xFF7A26))
                )
                graphics.fill(
                    Path(ellipseIn: CGRect(x: cx - w * 0.09, y: cy + h * 0.09, width: w * 0.18, height: h * 0.20)),
                    with: .color(Color(hex: 0xFFF3E6))
                )

                // Waving paw
                graphics.drawLayer { layer in
                    let pivot = CGPoint(x: cx + w * 0.12, y: cy + h * 0.08)
                    layer.translateBy(x: pivot.x, y: pivot.y)
                    layer.rotate(by: .degrees(waveAngle))
                    layer.translateBy(x: -pivot.x, y: -pivot.y)

                    let pawRect = CGRect(x: cx + w * 0.10, y: cy - h * 0.12, width: w * 0.09, height: h * 0.22)
                    layer.fill(
                        Path(roundedRect: pawRect, cornerRadius: w * 0.045),
                        with: .color(Color(hex: 0xFF7A26))
                    )
                    let pawTipR = w * 0.042
                    layer.fill(
                        Path(ellipseIn: CGRect(x: cx + w * 0.145 - pawTipR, y: cy - h * 0.12 - pawTipR, width: pawTipR * 2, height: pawTipR * 2)),
                        with: .color(Color(hex: 0x3A2418))
                    )
                }

                // Ears + Head
                let headY = cy - h * 0.07
                var leftEar = Path()
                leftEar.move(to: CGPoint(x: cx - w * 0.17, y: headY - h * 0.04))
                leftEar.addLine(to: CGPoint(x: cx - w * 0.21, y: headY - h * 0.24))
                leftEar.addLine(to: CGPoint(x: cx - w * 0.04, y: headY - h * 0.14))
                leftEar.closeSubpath()

                var rightEar = Path()
                rightEar.move(to: CGPoint(x: cx + w * 0.17, y: headY - h * 0.04))
                rightEar.addLine(to: CGPoint(x: cx + w * 0.21, y: headY - h * 0.24))
                rightEar.addLine(to: CGPoint(x: cx + w * 0.04, y: headY - h * 0.14))
                rightEar.closeSubpath()

                graphics.fill(leftEar, with: .color(Color(hex: 0xFF6D1F)))
                graphics.fill(rightEar, with: .color(Color(hex: 0xFF6D1F)))

                var innerLeftEar = Path()
                innerLeftEar.move(to: CGPoint(x: cx - w * 0.15, y: headY - h * 0.06))
                innerLeftEar.addLine(to: CGPoint(x: cx - w * 0.18, y: headY - h * 0.19))
                innerLeftEar.addLine(to: CGPoint(x: cx - w * 0.07, y: headY - h * 0.12))
                innerLeftEar.closeSubpath()

                var innerRightEar = Path()
                innerRightEar.move(to: CGPoint(x: cx + w * 0.15, y: headY - h * 0.06))
                innerRightEar.addLine(to: CGPoint(x: cx + w * 0.18, y: headY - h * 0.19))
                innerRightEar.addLine(to: CGPoint(x: cx + w * 0.07, y: headY - h * 0.12))
                innerRightEar.closeSubpath()

                graphics.fill(innerLeftEar, with: .color(Color(hex: 0xFFDFC4)))
                graphics.fill(innerRightEar, with: .color(Color(hex: 0xFFDFC4)))

                graphics.fill(
                    Path(ellipseIn: CGRect(x: cx - w * 0.20, y: headY - h * 0.16, width: w * 0.40, height: h * 0.28)),
                    with: .color(Color(hex: 0xFF7A26))
                )
                graphics.fill(
                    Path(ellipseIn: CGRect(x: cx - w * 0.19, y: headY - h * 0.02, width: w * 0.19, height: h * 0.14)),
                    with: .color(Color(hex: 0xFFF7EE))
                )
                graphics.fill(
                    Path(ellipseIn: CGRect(x: cx, y: headY - h * 0.02, width: w * 0.19, height: h * 0.14)),
                    with: .color(Color(hex: 0xFFF7EE))
                )

                // Eyes & highlights
                let eyeR = w * 0.024
                let glintR = w * 0.008
                graphics.fill(Path(ellipseIn: CGRect(x: cx - w * 0.08 - eyeR, y: headY - h * 0.04 - eyeR, width: eyeR * 2, height: eyeR * 2)), with: .color(Color(hex: 0x1F1612)))
                graphics.fill(Path(ellipseIn: CGRect(x: cx + w * 0.08 - eyeR, y: headY - h * 0.04 - eyeR, width: eyeR * 2, height: eyeR * 2)), with: .color(Color(hex: 0x1F1612)))
                graphics.fill(Path(ellipseIn: CGRect(x: cx - w * 0.088 - glintR, y: headY - h * 0.048 - glintR, width: glintR * 2, height: glintR * 2)), with: .color(.white))
                graphics.fill(Path(ellipseIn: CGRect(x: cx + w * 0.072 - glintR, y: headY - h * 0.048 - glintR, width: glintR * 2, height: glintR * 2)), with: .color(.white))

                // Nose & smile
                let noseR = w * 0.022
                graphics.fill(Path(ellipseIn: CGRect(x: cx - noseR, y: headY + h * 0.03 - noseR, width: noseR * 2, height: noseR * 2)), with: .color(Color(hex: 0x231814)))
                var smile = Path()
                smile.addArc(
                    center: CGPoint(x: cx, y: headY + h * 0.045),
                    radius: w * 0.045,
                    startAngle: .degrees(20),
                    endAngle: .degrees(160),
                    clockwise: false
                )
                graphics.stroke(smile, with: .color(Color(hex: 0x3E2723)), style: StrokeStyle(lineWidth: max(1.8, w * 0.022), lineCap: .round))
            }
            .frame(width: size, height: size)
        }

        if let onTap {
            Button(action: onTap) {
                content
                    .contentShape(Circle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(TelefamL10n.string("telefam_cd_greeting_sticker"))
        } else {
            content
        }
    }
}

private struct TelefamDecodedAnimationFrames {
    let frames: [UIImage]
    let totalDuration: Double
    let cumulativeDelays: [Double]

    static func decode(from data: Data?) -> TelefamDecodedAnimationFrames? {
        guard let data, !data.isEmpty,
              let source = CGImageSourceCreateWithData(data as CFData, nil) else {
            return nil
        }
        let count = CGImageSourceGetCount(source)
        guard count > 0 else { return nil }

        var images: [UIImage] = []
        var cumulative: [Double] = []
        var running = 0.0

        for i in 0..<min(count, 60) {
            guard let cgImg = CGImageSourceCreateImageAtIndex(source, i, nil) else { continue }
            var delay = 0.08
            if let props = CGImageSourceCopyPropertiesAtIndex(source, i, nil) as? [CFString: Any] {
                if let gif = props[kCGImagePropertyGIFDictionary] as? [CFString: Any] {
                    if let unclamped = gif[kCGImagePropertyGIFUnclampedDelayTime] as? Double, unclamped > 0.01 {
                        delay = unclamped
                    } else if let clamped = gif[kCGImagePropertyGIFDelayTime] as? Double, clamped > 0.01 {
                        delay = clamped
                    }
                } else if #available(iOS 14.0, *),
                          let webp = props[kCGImagePropertyWebPDictionary] as? [CFString: Any] {
                    if let unclamped = webp[kCGImagePropertyWebPUnclampedDelayTime] as? Double, unclamped > 0.01 {
                        delay = unclamped
                    } else if let clamped = webp[kCGImagePropertyWebPDelayTime] as? Double, clamped > 0.01 {
                        delay = clamped
                    }
                }
            }
            images.append(UIImage(cgImage: cgImg))
            running += delay
            cumulative.append(running)
        }

        guard !images.isEmpty else { return nil }
        return TelefamDecodedAnimationFrames(
            frames: images,
            totalDuration: max(0.1, running),
            cumulativeDelays: cumulative
        )
    }

    func frame(at date: Date) -> UIImage? {
        guard !frames.isEmpty else { return nil }
        if frames.count == 1 { return frames[0] }
        let mod = date.timeIntervalSinceReferenceDate.truncatingRemainder(dividingBy: totalDuration)
        let pos = mod >= 0 ? mod : (mod + totalDuration)
        for (idx, cutoff) in cumulativeDelays.enumerated() where pos <= cutoff {
            return frames[idx]
        }
        return frames.last
    }
}

struct TelefamAnimatedStickerArtworkView: View {
    let stickerId: String?
    let category: String
    let title: String
    let emoji: String?
    let cachedBytes: Data?
    var size: CGFloat = 128

    @State private var decoded: TelefamDecodedAnimationFrames?

    var body: some View {
        Group {
            if stickerId == "stk_fox_wave" {
                TelefamWavingFoxGreetingStickerView(size: size)
            } else if let decoded, decoded.frames.count > 1 {
                TimelineView(.animation(minimumInterval: 1.0 / 24.0)) { context in
                    if let frameImg = decoded.frame(at: context.date) {
                        Image(uiImage: frameImg)
                            .resizable()
                            .scaledToFit()
                            .frame(width: size, height: size)
                    }
                }
            } else if let single = decoded?.frames.first {
                Image(uiImage: single)
                    .resizable()
                    .scaledToFit()
                    .frame(width: size, height: size)
            } else {
                transparentAnimatedFallback
            }
        }
        .onAppear {
            if decoded == nil, let cachedBytes {
                decoded = TelefamDecodedAnimationFrames.decode(from: cachedBytes)
            }
        }
        .onChange(of: cachedBytes) { next in
            decoded = TelefamDecodedAnimationFrames.decode(from: next)
        }
        .accessibilityLabel(title.isEmpty ? (emoji ?? "Sticker") : title)
    }

    private var transparentAnimatedFallback: some View {
        let displayEmoji = (emoji?.isEmpty == false) ? (emoji ?? "✨") : "✨"
        let accent: Color = {
            switch category.uppercased() {
            case "GIF": return Color(hex: 0x00C2FF)
            case "CLIP": return Color(hex: 0xFF6B35)
            case "EMOJI": return Color(hex: 0xFFC300)
            default: return Color(hex: 0xFF2E63)
            }
        }()

        return TimelineView(.animation(minimumInterval: 1.0 / 24.0)) { context in
            let t = context.date.timeIntervalSinceReferenceDate
            let pulse = 1.0 + sin(t * 3.0) * 0.06
            let tilt = sin(t * 2.3) * (category.caseInsensitiveCompare("CLIP") == .orderedSame ? 3.0 : 6.0)
            let phase = t * 2.2

            ZStack {
                Canvas { graphics, canvasSize in
                    let r = min(canvasSize.width, canvasSize.height) * 0.36
                    let center = CGPoint(x: canvasSize.width * 0.5, y: canvasSize.height * 0.5)
                    let auraR = r * 1.35
                    graphics.fill(
                        Path(ellipseIn: CGRect(x: center.x - auraR, y: center.y - auraR, width: auraR * 2, height: auraR * 2)),
                        with: .radialGradient(
                            Gradient(colors: [accent.opacity(0.24), Color.clear]),
                            center: center,
                            startRadius: 0,
                            endRadius: auraR
                        )
                    )
                    for i in 0..<3 {
                        let angle = phase + Double(i) * 2.094
                        let sx = center.x + cos(angle) * r
                        let sy = center.y + sin(angle) * r
                        let dotR = min(canvasSize.width, canvasSize.height) * 0.026
                        graphics.fill(
                            Path(ellipseIn: CGRect(x: sx - dotR, y: sy - dotR, width: dotR * 2, height: dotR * 2)),
                            with: .color(accent.opacity(0.68))
                        )
                    }
                }
                Text(displayEmoji)
                    .font(.system(size: size * 0.44))
            }
            .frame(width: size, height: size)
            .scaleEffect(pulse)
            .rotationEffect(.degrees(tilt))
        }
    }
}

struct TelefamStickerPickerSheetView: View {
    @ObservedObject var viewModel: TelefamAuthViewModel
    let bubbleStyle: TelefamBubbleStyle
    let palette: TelefamPalette
    let onSendItem: (TelefamStickerItemDto) -> Void
    let onDismiss: () -> Void

    @State private var previewItem: TelefamStickerItemDto? = nil

    private let categories: [(key: String, titleKey: String)] = [
        ("STICKER", "telefam_sticker_tab_stickers"),
        ("GIF", "telefam_sticker_tab_gifs"),
        ("CLIP", "telefam_sticker_tab_clips"),
        ("EMOJI", "telefam_sticker_tab_emojis")
    ]

    var body: some View {
        let accent = Color(hex: bubbleStyle.startHex)
        let bubbleFg = Color(hex: bubbleStyle.textHex)

        ZStack {
            VStack(spacing: 12) {
                HStack(spacing: 8) {
                    TelefamLucideIconView(kind: .search, color: palette.homeMutedText)
                        .frame(width: 17, height: 17)

                    TextField(
                        TelefamL10n.string("telefam_sticker_search_hint"),
                        text: Binding(
                            get: { viewModel.stickerSearchQuery },
                            set: { viewModel.updateStickerSearchQuery($0) }
                        )
                    )
                    .font(.system(size: 14, weight: .regular, design: .rounded))
                    .foregroundStyle(palette.textPrimary)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()

                    if !viewModel.stickerSearchQuery.isEmpty {
                        Button {
                            viewModel.updateStickerSearchQuery("")
                        } label: {
                            TelefamLucideIconView(kind: .x, color: palette.homeMutedText)
                                .frame(width: 15, height: 15)
                                .frame(width: 28, height: 28)
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(TelefamL10n.string("telefam_close"))
                    }
                }
                .padding(.horizontal, 14)
                .frame(height: 44)
                .background(
                    Capsule()
                        .fill(palette.inputSurface)
                )
                .overlay(
                    Capsule()
                        .stroke(palette.dividerColor.opacity(0.6), lineWidth: 1)
                )

                HStack(spacing: 6) {
                    ForEach(categories, id: \.key) { cat in
                        let selected = viewModel.stickerCategory.caseInsensitiveCompare(cat.key) == .orderedSame
                        Button {
                            viewModel.selectStickerCategory(cat.key)
                        } label: {
                            Text(TelefamL10n.string(cat.titleKey))
                                .font(.system(size: 12.5, weight: selected ? .semibold : .medium, design: .rounded))
                                .foregroundStyle(selected ? bubbleFg : palette.textPrimary)
                                .lineLimit(1)
                                .frame(maxWidth: .infinity, minHeight: 38)
                                .background(
                                    Capsule()
                                        .fill(selected ? accent : palette.inputSurface)
                                )
                        }
                        .buttonStyle(.plain)
                    }
                }

                ScrollView {
                    let cols = Array(repeating: GridItem(.flexible(), spacing: 10), count: 4)
                    LazyVGrid(columns: cols, spacing: 12) {
                        if viewModel.isStickersLoading && viewModel.stickerItems.isEmpty {
                            ForEach(0..<12, id: \.self) { _ in
                                RoundedRectangle(cornerRadius: 16, style: .continuous)
                                    .fill(palette.dividerColor.opacity(0.32))
                                    .aspectRatio(1, contentMode: .fit)
                            }
                        } else {
                            ForEach(viewModel.stickerItems) { item in
                                Button {
                                    previewItem = item
                                    viewModel.requestStickerPreviewBytes(item)
                                } label: {
                                    TelefamAnimatedStickerArtworkView(
                                        stickerId: item.stickerId,
                                        category: item.category,
                                        title: item.title,
                                        emoji: item.emoji,
                                        cachedBytes: viewModel.stickerCachedBytesById[item.stickerId],
                                        size: 72
                                    )
                                    .frame(maxWidth: .infinity)
                                    .aspectRatio(1, contentMode: .fit)
                                    .contentShape(Rectangle())
                                }
                                .buttonStyle(.plain)
                                .onAppear {
                                    viewModel.requestStickerPreviewBytes(item)
                                    if item.stickerId == viewModel.stickerItems.last?.stickerId &&
                                        viewModel.hasMoreStickers &&
                                        !viewModel.isStickersLoadingMore {
                                        viewModel.loadMoreStickers()
                                    }
                                }
                            }
                        }
                    }
                    if viewModel.isStickersLoadingMore {
                        ProgressView()
                            .tint(accent)
                            .padding(.vertical, 12)
                    }
                }
            }
            .padding(.horizontal, 14)
            .padding(.top, 18)
            .padding(.bottom, 12)
            .background(palette.cardBackground.ignoresSafeArea())

            if let previewItem {
                Color.black.opacity(0.45)
                    .ignoresSafeArea()
                    .onTapGesture {
                        self.previewItem = nil
                    }

                VStack(spacing: 14) {
                    TelefamAnimatedStickerArtworkView(
                        stickerId: previewItem.stickerId,
                        category: previewItem.category,
                        title: previewItem.title,
                        emoji: previewItem.emoji,
                        cachedBytes: viewModel.stickerCachedBytesById[previewItem.stickerId],
                        size: 152
                    )

                    Text(previewItem.title)
                        .font(.system(size: 17, weight: .bold, design: .rounded))
                        .foregroundStyle(palette.textPrimary)
                        .lineLimit(1)

                    HStack(spacing: 10) {
                        Button {
                            self.previewItem = nil
                        } label: {
                            Text(TelefamL10n.string("telefam_cancel"))
                                .font(.system(size: 14.5, weight: .semibold, design: .rounded))
                                .foregroundStyle(palette.textPrimary)
                                .frame(maxWidth: .infinity, minHeight: 46)
                                .background(Capsule().stroke(palette.dividerColor, lineWidth: 1))
                        }
                        .buttonStyle(.plain)

                        Button {
                            let target = previewItem
                            self.previewItem = nil
                            onSendItem(target)
                            onDismiss()
                        } label: {
                            HStack(spacing: 6) {
                                TelefamLucideIconView(kind: .sendHorizontal, color: bubbleFg)
                                    .frame(width: 16, height: 16)
                                Text(TelefamL10n.string("telefam_send"))
                                    .font(.system(size: 14.5, weight: .semibold, design: .rounded))
                                    .foregroundStyle(bubbleFg)
                            }
                            .frame(maxWidth: .infinity, minHeight: 46)
                            .background(Capsule().fill(accent))
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(20)
                .frame(maxWidth: 320)
                .background(
                    RoundedRectangle(cornerRadius: 24, style: .continuous)
                        .fill(palette.cardBackground)
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 24, style: .continuous)
                        .stroke(palette.dividerColor.opacity(0.6), lineWidth: 1)
                )
                .padding(24)
            }
        }
    }
}
