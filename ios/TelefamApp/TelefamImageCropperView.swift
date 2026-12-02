import CoreGraphics
import SwiftUI
import TelefamShared

struct TelefamImageCropperView: View {
    let sourceImage: CGImage
    let isAvatar: Bool
    let onCropped: (TelefamProcessedUploadImage) -> Unit
    let onDismiss: () -> Unit

    @State private var zoom: Double = 1.0
    @State private var lastGestureZoom: Double = 1.0
    @State private var panFractionX: Double = 0.0
    @State private var panFractionY: Double = 0.0
    @State private var dragStartPanX: Double = 0.0
    @State private var dragStartPanY: Double = 0.0
    @State private var isDragging: Bool = false
    @State private var isProcessing: Bool = false

    var body: some View {
        ZStack {
            Color(hex: 0x0A0B0E).ignoresSafeArea()

            VStack(spacing: 16) {
                HStack {
                    Button {
                        if !isProcessing { onDismiss() }
                    } label: {
                        TelefamLucideIconView(kind: .x, color: .white)
                            .frame(width: 22, height: 22)
                            .frame(width: 48, height: 48)
                    }
                    .accessibilityLabel(TelefamL10n.string("telefam_cancel"))

                    Spacer()

                    Text(TelefamL10n.string("telefam_crop_photo"))
                        .font(.system(size: 17, weight: .semibold, design: .rounded))
                        .foregroundStyle(.white)

                    Spacer()

                    Button {
                        guard !isProcessing else { return }
                        isProcessing = true
                        let z = zoom
                        let px = panFractionX
                        let py = panFractionY
                        let img = sourceImage
                        let avatar = isAvatar
                        Task.detached(priority: .userInitiated) {
                            let processed = TelefamImageProcessor.cropAndCompress(
                                source: img,
                                isAvatar: avatar,
                                zoom: z,
                                panFractionX: px,
                                panFractionY: py
                            )
                            await MainActor.run {
                                isProcessing = false
                                if let processed {
                                    onCropped(processed)
                                }
                            }
                        }
                    } label: {
                        if isProcessing {
                            ProgressView()
                                .tint(.white)
                                .frame(width: 48, height: 48)
                        } else {
                            TelefamLucideIconView(kind: .check, color: .white, lineWidth: 2.3)
                                .frame(width: 22, height: 22)
                                .frame(width: 48, height: 48)
                        }
                    }
                    .accessibilityLabel(TelefamL10n.string("telefam_apply_crop"))
                }
                .padding(.horizontal, 10)

                Spacer()

                GeometryReader { geo in
                    let vpW = max(geo.size.width, 1.0)
                    let vpH = max(geo.size.height, 1.0)
                    let srcW = max(Double(sourceImage.width), 1.0)
                    let srcH = max(Double(sourceImage.height), 1.0)
                    let baseScale = max(vpW / srcW, vpH / srcH)
                    let scaledW = srcW * baseScale * zoom
                    let scaledH = srcH * baseScale * zoom
                    let maxOffX = max((scaledW - vpW) / 2.0, 1.0)
                    let maxOffY = max((scaledH - vpH) / 2.0, 1.0)

                    ZStack {
                        Image(decorative: sourceImage, scale: 1.0)
                            .resizable()
                            .scaledToFill()
                            .frame(width: vpW, height: vpH)
                            .scaleEffect(zoom)
                            .offset(
                                x: panFractionX * max((scaledW - vpW) / 2.0, 0.0),
                                y: panFractionY * max((scaledH - vpH) / 2.0, 0.0)
                            )

                        if isAvatar {
                            Canvas { ctx, size in
                                let r = min(size.width, size.height) / 2.0
                                var mask = Path()
                                mask.addRect(CGRect(origin: .zero, size: size))
                                mask.addEllipse(in: CGRect(
                                    x: (size.width / 2.0) - r,
                                    y: (size.height / 2.0) - r,
                                    width: r * 2.0,
                                    height: r * 2.0
                                ))
                                ctx.fill(mask, with: .color(.black.opacity(0.56)), style: FillStyle(eoFill: true))
                                let ring = Path(ellipseIn: CGRect(
                                    x: (size.width / 2.0) - r + 1,
                                    y: (size.height / 2.0) - r + 1,
                                    width: r * 2.0 - 2,
                                    height: r * 2.0 - 2
                                ))
                                ctx.stroke(ring, with: .color(.white.opacity(0.92)), lineWidth: 2)
                            }
                            .allowsHitTesting(false)
                        } else {
                            RoundedRectangle(cornerRadius: 16, style: .continuous)
                                .stroke(Color.white.opacity(0.9), lineWidth: 2)
                                .allowsHitTesting(false)
                        }
                    }
                    .frame(width: vpW, height: vpH)
                    .background(Color(hex: 0x14161C))
                    .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                    .contentShape(Rectangle())
                    .gesture(
                        DragGesture()
                            .onChanged { val in
                                if !isDragging {
                                    isDragging = true
                                    dragStartPanX = panFractionX
                                    dragStartPanY = panFractionY
                                }
                                let nextX = ((dragStartPanX * maxOffX) + val.translation.width) / maxOffX
                                let nextY = ((dragStartPanY * maxOffY) + val.translation.height) / maxOffY
                                panFractionX = min(max(nextX, -1.0), 1.0)
                                panFractionY = min(max(nextY, -1.0), 1.0)
                            }
                            .onEnded { _ in
                                isDragging = false
                            }
                    )
                    .simultaneousGesture(
                        MagnificationGesture()
                            .onChanged { val in
                                let delta = val / lastGestureZoom
                                lastGestureZoom = val
                                zoom = min(max(zoom * delta, 1.0), 4.0)
                            }
                            .onEnded { _ in
                                lastGestureZoom = 1.0
                            }
                    )
                }
                .aspectRatio(isAvatar ? 1.0 : (16.0 / 9.0), contentMode: .fit)
                .frame(maxWidth: 520)
                .padding(.horizontal, 20)

                Spacer()

                Slider(value: $zoom, in: 1.0...4.0)
                    .tint(Color(hex: 0xD90416))
                    .frame(maxWidth: 360)
                    .padding(.horizontal, 28)
                    .padding(.bottom, 18)
            }
        }
    }
}
