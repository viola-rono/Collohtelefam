import CoreGraphics
import CryptoKit
import Foundation
import ImageIO
import UniformTypeIdentifiers

public struct TelefamProcessedUploadImage: Sendable {
    public let jpegBytes: Data
    public let sha256Hex: String
    public let width: Int
    public let height: Int

    public init(jpegBytes: Data, sha256Hex: String, width: Int, height: Int) {
        self.jpegBytes = jpegBytes
        self.sha256Hex = sha256Hex
        self.width = width
        self.height = height
    }
}

public enum TelefamImageProcessor {
    private static let maxDecodeEdge: Int = 2048
    private static let avatarTargetSize: Int = 720
    private static let bgTargetWidth: Int = 1440
    private static let bgTargetHeight: Int = 810
    private static let maxAvatarBytes: Int = 380_000
    private static let maxBgBytes: Int = 780_000

    public static func loadBoundedCGImage(from data: Data) -> CGImage? {
        guard !data.isEmpty, data.count <= 15_000_000 else { return nil }
        guard let source = CGImageSourceCreateWithData(data as CFData, nil) else { return nil }
        guard let props = CGImageSourceCopyPropertiesAtIndex(source, 0, nil) as? [CFString: Any],
              let w = props[kCGImagePropertyPixelWidth] as? Int,
              let h = props[kCGImagePropertyPixelHeight] as? Int,
              w >= 16, h >= 16, w <= 12_000, h <= 12_000 else {
            return nil
        }

        let options: [CFString: Any] = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceShouldCacheImmediately: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceThumbnailMaxPixelSize: maxDecodeEdge
        ]
        return CGImageSourceCreateThumbnailAtIndex(source, 0, options as CFDictionary)
    }

    public static func cropAndCompress(
        source: CGImage,
        isAvatar: Bool,
        zoom: Double,
        panFractionX: Double,
        panFractionY: Double
    ) -> TelefamProcessedUploadImage? {
        let dstW = isAvatar ? avatarTargetSize : bgTargetWidth
        let dstH = isAvatar ? avatarTargetSize : bgTargetHeight
        let maxBytes = isAvatar ? maxAvatarBytes : maxBgBytes

        let colorSpace = CGColorSpaceCreateDeviceRGB()
        guard let ctx = CGContext(
            data: nil,
            width: dstW,
            height: dstH,
            bitsPerComponent: 8,
            bytesPerRow: dstW * 4,
            space: colorSpace,
            bitmapInfo: CGImageAlphaInfo.noneSkipFirst.rawValue
        ) else {
            return nil
        }

        ctx.interpolationQuality = .high
        ctx.setFillColor(CGColor(red: 1, green: 1, blue: 1, alpha: 1))
        ctx.fill(CGRect(x: 0, y: 0, width: dstW, height: dstH))

        let srcW = Double(source.width)
        let srcH = Double(source.height)
        guard srcW > 0, srcH > 0 else { return nil }

        let dstWf = Double(dstW)
        let dstHf = Double(dstH)
        let baseScale = max(dstWf / srcW, dstHf / srcH)
        let clampedZoom = min(max(zoom, 1.0), 4.0)
        let totalScale = baseScale * clampedZoom

        let scaledW = srcW * totalScale
        let scaledH = srcH * totalScale
        let maxOffsetX = max(0.0, (scaledW - dstWf) / 2.0)
        let maxOffsetY = max(0.0, (scaledH - dstHf) / 2.0)

        let clampedPanX = min(max(panFractionX, -1.0), 1.0)
        let clampedPanY = min(max(panFractionY, -1.0), 1.0)
        let tx = (dstWf - scaledW) / 2.0 + (clampedPanX * maxOffsetX)
        let tyCG = (dstHf - scaledH) / 2.0 - (clampedPanY * maxOffsetY)

        ctx.draw(source, in: CGRect(x: tx, y: tyCG, width: scaledW, height: scaledH))

        guard let rendered = ctx.makeImage(),
              let jpegData = compressWithinLimit(rendered, maxBytes: maxBytes) else {
            return nil
        }

        let digest = SHA256.hash(data: jpegData)
        let shaHex = digest.map { String(format: "%02x", $0) }.joined()
        return TelefamProcessedUploadImage(
            jpegBytes: jpegData,
            sha256Hex: shaHex,
            width: dstW,
            height: dstH
        )
    }

    private static func compressWithinLimit(_ image: CGImage, maxBytes: Int) -> Data? {
        var quality = 0.88
        while quality >= 0.38 {
            let outData = NSMutableData()
            guard let dest = CGImageDestinationCreateWithData(
                outData,
                UTType.jpeg.identifier as CFString,
                1,
                nil
            ) else {
                return nil
            }
            let props: [CFString: Any] = [
                kCGImageDestinationLossyCompressionQuality: quality
            ]
            CGImageDestinationAddImage(dest, image, props as CFDictionary)
            if CGImageDestinationFinalize(dest) {
                let data = outData as Data
                if data.count <= maxBytes {
                    return data
                }
            }
            quality -= 0.10
        }
        return nil
    }
}
