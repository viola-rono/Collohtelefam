import SwiftUI

public enum TelefamLucideIconKind: Sendable {
    case search
    case moon
    case sun
    case bell
    case bellOff
    case ellipsisVertical
    case messagesSquare
    case messageSquare
    case messageSquareFilled
    case messageSquarePlus
    case users
    case user
    case plus
    case feedsStack
    case circleUser
    case logOut
    case camera
    case pencil
    case settings
    case share2
    case layoutGrid
    case repeat2
    case lock
    case bookmark
    case check
    case x
    case userPlus
    case userCheck
    case messageCircle
    case crown
    case chevronLeft
    case tag
    case link2
    case ban
    case flag
    case checkCircle2
    case chevronDown
    case checkCheck
    case forward
    case copy
    case download
    case mail
    case phone
    case palette
    case archive
    case shield
    case shieldCheck
    case messageSquareMore
    case sendHorizontal
    case smile
    case paperclip
    case mic
    case gift
    case alertCircle
    case clock
    case timer
    case volumeX
    case volume2
    case fileText
    case film
    case sparkles
    case refreshCw
    case arrowUp
    case reply
    case info
    case imageIcon
    case chevronRight
    case trash2
    case heart
    case circleHelp
    case qrCode
    case keyRound
    case slidersHorizontal
    case userMinus
    case arrowRightLeft
    case globe
    case eye
    case eyeOff
    case fileCheck2
}

public struct TelefamAppleMarkView: View {
    public let color: Color

    public init(color: Color) {
        self.color = color
    }

    public var body: some View {
        Canvas { context, size in
            let w = size.width
            let h = size.height

            var leaf = Path()
            leaf.move(to: CGPoint(x: w * 0.56, y: h * 0.24))
            leaf.addCurve(
                to: CGPoint(x: w * 0.72, y: h * 0.04),
                control1: CGPoint(x: w * 0.56, y: h * 0.12),
                control2: CGPoint(x: w * 0.63, y: h * 0.06)
            )
            leaf.addCurve(
                to: CGPoint(x: w * 0.54, y: h * 0.24),
                control1: CGPoint(x: w * 0.74, y: h * 0.14),
                control2: CGPoint(x: w * 0.65, y: h * 0.23)
            )
            leaf.closeSubpath()
            context.fill(leaf, with: .color(color))

            var apple = Path()
            apple.move(to: CGPoint(x: w * 0.50, y: h * 0.30))
            apple.addCurve(
                to: CGPoint(x: w * 0.85, y: h * 0.37),
                control1: CGPoint(x: w * 0.64, y: h * 0.26),
                control2: CGPoint(x: w * 0.78, y: h * 0.28)
            )
            apple.addCurve(
                to: CGPoint(x: w * 0.76, y: h * 0.62),
                control1: CGPoint(x: w * 0.74, y: h * 0.43),
                control2: CGPoint(x: w * 0.73, y: h * 0.54)
            )
            apple.addCurve(
                to: CGPoint(x: w * 0.89, y: h * 0.69),
                control1: CGPoint(x: w * 0.82, y: h * 0.66),
                control2: CGPoint(x: w * 0.88, y: h * 0.67)
            )
            apple.addCurve(
                to: CGPoint(x: w * 0.66, y: h * 0.96),
                control1: CGPoint(x: w * 0.85, y: h * 0.83),
                control2: CGPoint(x: w * 0.75, y: h * 0.96)
            )
            apple.addCurve(
                to: CGPoint(x: w * 0.50, y: h * 0.92),
                control1: CGPoint(x: w * 0.59, y: h * 0.96),
                control2: CGPoint(x: w * 0.55, y: h * 0.92)
            )
            apple.addCurve(
                to: CGPoint(x: w * 0.34, y: h * 0.96),
                control1: CGPoint(x: w * 0.45, y: h * 0.92),
                control2: CGPoint(x: w * 0.41, y: h * 0.96)
            )
            apple.addCurve(
                to: CGPoint(x: w * 0.13, y: h * 0.54),
                control1: CGPoint(x: w * 0.21, y: h * 0.96),
                control2: CGPoint(x: w * 0.12, y: h * 0.74)
            )
            apple.addCurve(
                to: CGPoint(x: w * 0.50, y: h * 0.30),
                control1: CGPoint(x: w * 0.14, y: h * 0.34),
                control2: CGPoint(x: w * 0.36, y: h * 0.25)
            )
            apple.closeSubpath()
            context.fill(apple, with: .color(color))
        }
    }
}

public struct TelefamLucideIconView: View {
    public let kind: TelefamLucideIconKind
    public let color: Color
    public var lineWidth: CGFloat = 2.0

    public init(kind: TelefamLucideIconKind, color: Color, lineWidth: CGFloat = 2.0) {
        self.kind = kind
        self.color = color
        self.lineWidth = lineWidth
    }

    public var body: some View {
        Canvas { context, size in
            let sx = size.width / 24.0
            let sy = size.height / 24.0
            func pt(_ x: CGFloat, _ y: CGFloat) -> CGPoint {
                CGPoint(x: x * sx, y: y * sy)
            }
            let stroke = StrokeStyle(
                lineWidth: lineWidth * min(sx, sy),
                lineCap: .round,
                lineJoin: .round
            )

            switch kind {
            case .search:
                var p = Path()
                p.addEllipse(in: CGRect(x: 3 * sx, y: 3 * sy, width: 16 * sx, height: 16 * sy))
                p.move(to: pt(21, 21))
                p.addLine(to: pt(16.7, 16.7))
                context.stroke(p, with: .color(color), style: stroke)

            case .moon:
                var p = Path()
                p.move(to: pt(12, 3))
                p.addCurve(to: pt(21, 12), control1: pt(10.5, 8.8), control2: pt(15.2, 13.5))
                p.addCurve(to: pt(12, 21), control1: pt(21, 16.97), control2: pt(16.97, 21))
                p.addCurve(to: pt(3, 12), control1: pt(7.03, 21), control2: pt(3, 16.97))
                p.addCurve(to: pt(12, 3), control1: pt(3, 7.03), control2: pt(7.03, 3))
                p.closeSubpath()
                context.stroke(p, with: .color(color), style: stroke)

            case .sun:
                var p = Path()
                p.addEllipse(in: CGRect(x: 8 * sx, y: 8 * sy, width: 8 * sx, height: 8 * sy))
                for (a, b) in [
                    (pt(12, 2), pt(12, 4)), (pt(12, 20), pt(12, 22)),
                    (pt(2, 12), pt(4, 12)), (pt(20, 12), pt(22, 12)),
                    (pt(4.93, 4.93), pt(6.34, 6.34)), (pt(17.66, 17.66), pt(19.07, 19.07)),
                    (pt(6.34, 17.66), pt(4.93, 19.07)), (pt(19.07, 4.93), pt(17.66, 6.34))
                ] {
                    p.move(to: a)
                    p.addLine(to: b)
                }
                context.stroke(p, with: .color(color), style: stroke)

            case .bell:
                var p = Path()
                p.move(to: pt(6, 8))
                p.addCurve(to: pt(18, 8), control1: pt(6, 4.7), control2: pt(18, 4.7))
                p.addCurve(to: pt(21, 17), control1: pt(18, 15), control2: pt(21, 17))
                p.addLine(to: pt(3, 17))
                p.addCurve(to: pt(6, 8), control1: pt(3, 17), control2: pt(6, 15))
                p.move(to: pt(10.3, 21))
                p.addCurve(to: pt(13.7, 21), control1: pt(11.1, 22.1), control2: pt(12.9, 22.1))
                context.stroke(p, with: .color(color), style: stroke)

            case .bellOff:
                var p = Path()
                p.move(to: pt(8.7, 3.6))
                p.addCurve(to: pt(18, 8), control1: pt(12.5, 2.2), control2: pt(18, 4.5))
                p.addCurve(to: pt(19.3, 13.8), control1: pt(18, 10.5), control2: pt(18.6, 12.4))
                p.move(to: pt(17, 17))
                p.addLine(to: pt(3, 17))
                p.addCurve(to: pt(6, 8), control1: pt(3, 17), control2: pt(6, 14.5))
                p.move(to: pt(10.3, 21))
                p.addCurve(to: pt(13.7, 21), control1: pt(11.1, 22.1), control2: pt(12.9, 22.1))
                p.move(to: pt(2, 2))
                p.addLine(to: pt(22, 22))
                context.stroke(p, with: .color(color), style: stroke)

            case .ellipsisVertical:
                for cy in [5.0, 12.0, 19.0] {
                    let dot = Path(ellipseIn: CGRect(x: 10.6 * sx, y: (cy - 1.4) * sy, width: 2.8 * sx, height: 2.8 * sy))
                    context.fill(dot, with: .color(color))
                }

            case .messagesSquare:
                var p = Path()
                p.addRoundedRect(in: CGRect(x: 2 * sx, y: 2 * sy, width: 12 * sx, height: 9 * sy), cornerSize: CGSize(width: 2 * sx, height: 2 * sy))
                p.move(to: pt(2, 11))
                p.addLine(to: pt(2, 15))
                p.addLine(to: pt(6, 11))
                p.move(to: pt(18, 9))
                p.addLine(to: pt(20, 9))
                p.addCurve(to: pt(22, 11), control1: pt(21.1, 9), control2: pt(22, 9.9))
                p.addLine(to: pt(22, 22))
                p.addLine(to: pt(18, 18))
                p.addLine(to: pt(12, 18))
                p.addCurve(to: pt(10, 16), control1: pt(10.9, 18), control2: pt(10, 17.1))
                p.addLine(to: pt(10, 15))
                context.stroke(p, with: .color(color), style: stroke)

            case .messageSquare:
                var p = Path()
                p.move(to: pt(21, 15))
                p.addCurve(to: pt(19, 17), control1: pt(21, 16.1), control2: pt(20.1, 17))
                p.addLine(to: pt(7, 17))
                p.addLine(to: pt(3, 21))
                p.addLine(to: pt(3, 5))
                p.addCurve(to: pt(5, 3), control1: pt(3, 3.9), control2: pt(3.9, 3))
                p.addLine(to: pt(19, 3))
                p.addCurve(to: pt(21, 5), control1: pt(20.1, 3), control2: pt(21, 3.9))
                p.closeSubpath()
                context.stroke(p, with: .color(color), style: stroke)

            case .messageSquareFilled:
                var p = Path()
                p.move(to: pt(21, 15))
                p.addCurve(to: pt(19, 17), control1: pt(21, 16.1), control2: pt(20.1, 17))
                p.addLine(to: pt(7, 17))
                p.addLine(to: pt(3, 21))
                p.addLine(to: pt(3, 5))
                p.addCurve(to: pt(5, 3), control1: pt(3, 3.9), control2: pt(3.9, 3))
                p.addLine(to: pt(19, 3))
                p.addCurve(to: pt(21, 5), control1: pt(20.1, 3), control2: pt(21, 3.9))
                p.closeSubpath()
                context.fill(p, with: .color(color))

            case .messageSquarePlus:
                var p = Path()
                p.move(to: pt(21, 15))
                p.addCurve(to: pt(19, 17), control1: pt(21, 16.1), control2: pt(20.1, 17))
                p.addLine(to: pt(7, 17))
                p.addLine(to: pt(3, 21))
                p.addLine(to: pt(3, 5))
                p.addCurve(to: pt(5, 3), control1: pt(3, 3.9), control2: pt(3.9, 3))
                p.addLine(to: pt(19, 3))
                p.addCurve(to: pt(21, 5), control1: pt(20.1, 3), control2: pt(21, 3.9))
                p.closeSubpath()
                p.move(to: pt(12, 7))
                p.addLine(to: pt(12, 13))
                p.move(to: pt(9, 10))
                p.addLine(to: pt(15, 10))
                context.stroke(p, with: .color(color), style: stroke)

            case .users:
                var p = Path()
                p.addEllipse(in: CGRect(x: 5 * sx, y: 3 * sy, width: 8 * sx, height: 8 * sy))
                p.move(to: pt(2, 21))
                p.addLine(to: pt(2, 19))
                p.addCurve(to: pt(6, 15), control1: pt(2, 16.8), control2: pt(3.8, 15))
                p.addLine(to: pt(12, 15))
                p.addCurve(to: pt(16, 19), control1: pt(14.2, 15), control2: pt(16, 16.8))
                p.addLine(to: pt(16, 21))
                p.move(to: pt(16, 3.2))
                p.addCurve(to: pt(16, 10.8), control1: pt(19.5, 4.2), control2: pt(19.5, 9.8))
                p.move(to: pt(22, 21))
                p.addLine(to: pt(22, 19))
                p.addCurve(to: pt(19, 15.2), control1: pt(22, 17.1), control2: pt(20.7, 15.6))
                context.stroke(p, with: .color(color), style: stroke)

            case .user:
                var p = Path()
                p.addEllipse(in: CGRect(x: 8 * sx, y: 3 * sy, width: 8 * sx, height: 8 * sy))
                p.move(to: pt(5, 21))
                p.addLine(to: pt(5, 19))
                p.addCurve(to: pt(9, 15), control1: pt(5, 16.8), control2: pt(6.8, 15))
                p.addLine(to: pt(15, 15))
                p.addCurve(to: pt(19, 19), control1: pt(17.2, 15), control2: pt(19, 16.8))
                p.addLine(to: pt(19, 21))
                context.stroke(p, with: .color(color), style: stroke)

            case .plus:
                var p = Path()
                p.move(to: pt(5, 12))
                p.addLine(to: pt(19, 12))
                p.move(to: pt(12, 5))
                p.addLine(to: pt(12, 19))
                context.stroke(p, with: .color(color), style: stroke)

            case .feedsStack:
                var p = Path()
                p.move(to: pt(3, 10))
                p.addLine(to: pt(7.5, 5.5))
                p.addLine(to: pt(15, 5.5))
                p.addLine(to: pt(15, 13))
                p.addLine(to: pt(3, 13))
                p.closeSubpath()
                p.move(to: pt(9, 17))
                p.addLine(to: pt(17, 17))
                p.addCurve(to: pt(19, 15), control1: pt(18.1, 17), control2: pt(19, 16.1))
                p.addLine(to: pt(19, 7))
                p.move(to: pt(13, 21))
                p.addLine(to: pt(19, 21))
                p.addCurve(to: pt(21, 19), control1: pt(20.1, 21), control2: pt(21, 20.1))
                p.addLine(to: pt(21, 11))
                context.stroke(p, with: .color(color), style: stroke)

            case .circleUser:
                var p = Path()
                p.addEllipse(in: CGRect(x: 2 * sx, y: 2 * sy, width: 20 * sx, height: 20 * sy))
                p.addEllipse(in: CGRect(x: 9 * sx, y: 7 * sy, width: 6 * sx, height: 6 * sy))
                p.move(to: pt(7, 20.4))
                p.addLine(to: pt(7, 18.8))
                p.addCurve(to: pt(9, 17), control1: pt(7, 17.8), control2: pt(7.9, 17))
                p.addLine(to: pt(15, 17))
                p.addCurve(to: pt(17, 18.8), control1: pt(16.1, 17), control2: pt(17, 17.8))
                p.addLine(to: pt(17, 20.4))
                context.stroke(p, with: .color(color), style: stroke)

            case .logOut:
                var p = Path()
                p.move(to: pt(9, 21))
                p.addLine(to: pt(5, 21))
                p.addCurve(to: pt(3, 19), control1: pt(3.9, 21), control2: pt(3, 20.1))
                p.addLine(to: pt(3, 5))
                p.addCurve(to: pt(5, 3), control1: pt(3, 3.9), control2: pt(3.9, 3))
                p.addLine(to: pt(9, 3))
                p.move(to: pt(16, 17))
                p.addLine(to: pt(21, 12))
                p.addLine(to: pt(16, 7))
                p.move(to: pt(21, 12))
                p.addLine(to: pt(9, 12))
                context.stroke(p, with: .color(color), style: stroke)

            case .camera:
                var p = Path()
                p.move(to: pt(14.5, 4))
                p.addLine(to: pt(9.5, 4))
                p.addLine(to: pt(7, 7))
                p.addLine(to: pt(4, 7))
                p.addCurve(to: pt(2, 9), control1: pt(2.9, 7), control2: pt(2, 7.9))
                p.addLine(to: pt(2, 18))
                p.addCurve(to: pt(4, 20), control1: pt(2, 19.1), control2: pt(2.9, 20))
                p.addLine(to: pt(20, 20))
                p.addCurve(to: pt(22, 18), control1: pt(21.1, 20), control2: pt(22, 19.1))
                p.addLine(to: pt(22, 9))
                p.addCurve(to: pt(20, 7), control1: pt(22, 7.9), control2: pt(21.1, 7))
                p.addLine(to: pt(17, 7))
                p.closeSubpath()
                p.addEllipse(in: CGRect(x: 9 * sx, y: 10 * sy, width: 6 * sx, height: 6 * sy))
                context.stroke(p, with: .color(color), style: stroke)

            case .pencil:
                var p = Path()
                p.move(to: pt(17, 3))
                p.addCurve(to: pt(21, 7), control1: pt(18.5, 1.5), control2: pt(22.5, 5.5))
                p.addLine(to: pt(7.5, 20.5))
                p.addLine(to: pt(2, 22))
                p.addLine(to: pt(3.5, 16.5))
                p.closeSubpath()
                p.move(to: pt(15, 5))
                p.addLine(to: pt(19, 9))
                context.stroke(p, with: .color(color), style: stroke)

            case .settings:
                var p = Path()
                p.addEllipse(in: CGRect(x: 9 * sx, y: 9 * sy, width: 6 * sx, height: 6 * sy))
                let outerRadius: CGFloat = 8.8
                let innerRadius: CGFloat = 6.9
                for i in 0..<16 {
                    let angle = (Double(i) / 16.0) * (2.0 * .pi)
                    let r = (i % 2 == 0) ? outerRadius : innerRadius
                    let x = 12.0 + r * cos(angle)
                    let y = 12.0 + r * sin(angle)
                    if i == 0 {
                        p.move(to: pt(x, y))
                    } else {
                        p.addLine(to: pt(x, y))
                    }
                }
                p.closeSubpath()
                context.stroke(p, with: .color(color), style: stroke)

            case .share2:
                var p = Path()
                p.addEllipse(in: CGRect(x: 15 * sx, y: 2 * sy, width: 6 * sx, height: 6 * sy))
                p.addEllipse(in: CGRect(x: 3 * sx, y: 9 * sy, width: 6 * sx, height: 6 * sy))
                p.addEllipse(in: CGRect(x: 15 * sx, y: 16 * sy, width: 6 * sx, height: 6 * sy))
                p.move(to: pt(8.59, 13.51))
                p.addLine(to: pt(15.42, 17.49))
                p.move(to: pt(15.41, 6.51))
                p.addLine(to: pt(8.59, 10.49))
                context.stroke(p, with: .color(color), style: stroke)

            case .layoutGrid:
                var p = Path()
                let corner = CGSize(width: 1.5 * sx, height: 1.5 * sy)
                p.addRoundedRect(in: CGRect(x: 3 * sx, y: 3 * sy, width: 7 * sx, height: 7 * sy), cornerSize: corner)
                p.addRoundedRect(in: CGRect(x: 14 * sx, y: 3 * sy, width: 7 * sx, height: 7 * sy), cornerSize: corner)
                p.addRoundedRect(in: CGRect(x: 14 * sx, y: 14 * sy, width: 7 * sx, height: 7 * sy), cornerSize: corner)
                p.addRoundedRect(in: CGRect(x: 3 * sx, y: 14 * sy, width: 7 * sx, height: 7 * sy), cornerSize: corner)
                context.stroke(p, with: .color(color), style: stroke)

            case .repeat2:
                var p = Path()
                p.move(to: pt(2, 9))
                p.addLine(to: pt(5, 6))
                p.addLine(to: pt(8, 9))
                p.move(to: pt(13, 18))
                p.addLine(to: pt(7, 18))
                p.addCurve(to: pt(5, 16), control1: pt(5.9, 18), control2: pt(5, 17.1))
                p.addLine(to: pt(5, 6))
                p.move(to: pt(22, 15))
                p.addLine(to: pt(19, 18))
                p.addLine(to: pt(16, 15))
                p.move(to: pt(11, 6))
                p.addLine(to: pt(17, 6))
                p.addCurve(to: pt(19, 8), control1: pt(18.1, 6), control2: pt(19, 6.9))
                p.addLine(to: pt(19, 18))
                context.stroke(p, with: .color(color), style: stroke)

            case .lock:
                var p = Path()
                p.addRoundedRect(in: CGRect(x: 3 * sx, y: 11 * sy, width: 18 * sx, height: 11 * sy), cornerSize: CGSize(width: 2 * sx, height: 2 * sy))
                p.move(to: pt(7, 11))
                p.addLine(to: pt(7, 7))
                p.addCurve(to: pt(17, 7), control1: pt(7, 2.5), control2: pt(17, 2.5))
                p.addLine(to: pt(17, 11))
                context.stroke(p, with: .color(color), style: stroke)

            case .bookmark:
                var p = Path()
                p.move(to: pt(19, 21))
                p.addLine(to: pt(12, 17))
                p.addLine(to: pt(5, 21))
                p.addLine(to: pt(5, 5))
                p.addCurve(to: pt(7, 3), control1: pt(5, 3.9), control2: pt(5.9, 3))
                p.addLine(to: pt(17, 3))
                p.addCurve(to: pt(19, 5), control1: pt(18.1, 3), control2: pt(19, 3.9))
                p.closeSubpath()
                context.stroke(p, with: .color(color), style: stroke)

            case .check:
                var p = Path()
                p.move(to: pt(20, 6))
                p.addLine(to: pt(9, 17))
                p.addLine(to: pt(4, 12))
                context.stroke(p, with: .color(color), style: stroke)

            case .x:
                var p = Path()
                p.move(to: pt(18, 6))
                p.addLine(to: pt(6, 18))
                p.move(to: pt(6, 6))
                p.addLine(to: pt(18, 18))
                context.stroke(p, with: .color(color), style: stroke)

            case .userPlus:
                var p = Path()
                p.addEllipse(in: CGRect(x: 5 * sx, y: 3 * sy, width: 8 * sx, height: 8 * sy))
                p.move(to: pt(2, 21))
                p.addLine(to: pt(2, 19))
                p.addCurve(to: pt(6, 15), control1: pt(2, 16.8), control2: pt(3.8, 15))
                p.addLine(to: pt(12, 15))
                p.addCurve(to: pt(16, 19), control1: pt(14.2, 15), control2: pt(16, 16.8))
                p.addLine(to: pt(16, 21))
                p.move(to: pt(19, 8))
                p.addLine(to: pt(19, 14))
                p.move(to: pt(16, 11))
                p.addLine(to: pt(22, 11))
                context.stroke(p, with: .color(color), style: stroke)

            case .userCheck:
                var p = Path()
                p.addEllipse(in: CGRect(x: 5 * sx, y: 3 * sy, width: 8 * sx, height: 8 * sy))
                p.move(to: pt(2, 21))
                p.addLine(to: pt(2, 19))
                p.addCurve(to: pt(6, 15), control1: pt(2, 16.8), control2: pt(3.8, 15))
                p.addLine(to: pt(12, 15))
                p.addCurve(to: pt(16, 19), control1: pt(14.2, 15), control2: pt(16, 16.8))
                p.addLine(to: pt(16, 21))
                p.move(to: pt(16, 11))
                p.addLine(to: pt(18, 13))
                p.addLine(to: pt(22, 9))
                context.stroke(p, with: .color(color), style: stroke)

            case .messageCircle:
                var p = Path()
                p.move(to: pt(7.9, 20))
                p.addCurve(to: pt(19.6, 16.4), control1: pt(12.2, 21.6), control2: pt(17.1, 20.1))
                p.addCurve(to: pt(18.4, 5.6), control1: pt(22.1, 12.7), control2: pt(21.5, 8.2))
                p.addCurve(to: pt(5.6, 5.6), control1: pt(14.8, 2.5), control2: pt(9.2, 2.5))
                p.addCurve(to: pt(4, 16.1), control1: pt(2.6, 8.5), control2: pt(2.1, 12.9))
                p.addLine(to: pt(2, 21.5))
                p.closeSubpath()
                context.stroke(p, with: .color(color), style: stroke)

            case .crown:
                var p = Path()
                p.move(to: pt(2, 17))
                p.addLine(to: pt(3.5, 6.5))
                p.addLine(to: pt(8, 11))
                p.addLine(to: pt(12, 4.5))
                p.addLine(to: pt(16, 11))
                p.addLine(to: pt(20.5, 6.5))
                p.addLine(to: pt(22, 17))
                p.closeSubpath()
                p.move(to: pt(3, 20))
                p.addLine(to: pt(21, 20))
                context.stroke(p, with: .color(color), style: stroke)

            case .chevronLeft:
                var p = Path()
                p.move(to: pt(15, 18))
                p.addLine(to: pt(9, 12))
                p.addLine(to: pt(15, 6))
                context.stroke(p, with: .color(color), style: stroke)

            case .tag:
                var p = Path()
                p.move(to: pt(12.58, 2.58))
                p.addLine(to: pt(4.5, 2.58))
                p.addCurve(to: pt(2.5, 4.58), control1: pt(3.4, 2.58), control2: pt(2.5, 3.48))
                p.addLine(to: pt(2.5, 12.58))
                p.addLine(to: pt(11.4, 21.48))
                p.addCurve(to: pt(14.2, 21.48), control1: pt(12.2, 22.28), control2: pt(13.4, 22.28))
                p.addLine(to: pt(21.4, 14.28))
                p.addCurve(to: pt(21.4, 11.48), control1: pt(22.2, 13.48), control2: pt(22.2, 12.28))
                p.closeSubpath()
                p.addEllipse(in: CGRect(x: 6.2 * sx, y: 6.2 * sy, width: 2.6 * sx, height: 2.6 * sy))
                context.stroke(p, with: .color(color), style: stroke)

            case .link2:
                var p = Path()
                p.move(to: pt(9, 17))
                p.addLine(to: pt(7, 17))
                p.addCurve(to: pt(7, 7), control1: pt(1, 17), control2: pt(1, 7))
                p.addLine(to: pt(9, 7))
                p.move(to: pt(15, 7))
                p.addLine(to: pt(17, 7))
                p.addCurve(to: pt(17, 17), control1: pt(23, 7), control2: pt(23, 17))
                p.addLine(to: pt(15, 17))
                p.move(to: pt(8, 12))
                p.addLine(to: pt(16, 12))
                context.stroke(p, with: .color(color), style: stroke)

            case .ban:
                var p = Path()
                p.addEllipse(in: CGRect(x: 2 * sx, y: 2 * sy, width: 20 * sx, height: 20 * sy))
                p.move(to: pt(4.93, 4.93))
                p.addLine(to: pt(19.07, 19.07))
                context.stroke(p, with: .color(color), style: stroke)

            case .flag:
                var p = Path()
                p.move(to: pt(4, 22))
                p.addLine(to: pt(4, 3))
                p.addCurve(to: pt(12, 4), control1: pt(7, 2), control2: pt(9, 5))
                p.addCurve(to: pt(20, 4), control1: pt(15, 3), control2: pt(17, 5))
                p.addLine(to: pt(20, 15))
                p.addCurve(to: pt(12, 15), control1: pt(17, 16), control2: pt(15, 14))
                p.addCurve(to: pt(4, 15), control1: pt(9, 16), control2: pt(7, 14))
                context.stroke(p, with: .color(color), style: stroke)

            case .checkCircle2:
                var p = Path()
                p.addEllipse(in: CGRect(x: 2 * sx, y: 2 * sy, width: 20 * sx, height: 20 * sy))
                p.move(to: pt(9, 12))
                p.addLine(to: pt(11, 14))
                p.addLine(to: pt(15, 10))
                context.stroke(p, with: .color(color), style: stroke)

            case .chevronDown:
                var p = Path()
                p.move(to: pt(6, 9))
                p.addLine(to: pt(12, 15))
                p.addLine(to: pt(18, 9))
                context.stroke(p, with: .color(color), style: stroke)

            case .checkCheck:
                var p = Path()
                p.move(to: pt(18, 6))
                p.addLine(to: pt(7, 17))
                p.addLine(to: pt(2, 12))
                p.move(to: pt(22, 10))
                p.addLine(to: pt(14.5, 17.5))
                p.addLine(to: pt(13, 16))
                context.stroke(p, with: .color(color), style: stroke)

            case .forward:
                var p = Path()
                p.move(to: pt(15, 17))
                p.addLine(to: pt(20, 12))
                p.addLine(to: pt(15, 7))
                p.move(to: pt(4, 18))
                p.addLine(to: pt(4, 16))
                p.addCurve(to: pt(8, 12), control1: pt(4, 13.8), control2: pt(5.8, 12))
                p.addLine(to: pt(20, 12))
                context.stroke(p, with: .color(color), style: stroke)

            case .copy:
                var p = Path()
                p.addRoundedRect(in: CGRect(x: 8 * sx, y: 8 * sy, width: 14 * sx, height: 14 * sy), cornerSize: CGSize(width: 2 * sx, height: 2 * sy))
                p.move(to: pt(4, 16))
                p.addCurve(to: pt(2, 14), control1: pt(2.9, 16), control2: pt(2, 15.1))
                p.addLine(to: pt(2, 4))
                p.addCurve(to: pt(4, 2), control1: pt(2, 2.9), control2: pt(2.9, 2))
                p.addLine(to: pt(14, 2))
                p.addCurve(to: pt(16, 4), control1: pt(15.1, 2), control2: pt(16, 2.9))
                context.stroke(p, with: .color(color), style: stroke)

            case .download:
                var p = Path()
                p.move(to: pt(21, 15))
                p.addLine(to: pt(21, 19))
                p.addCurve(to: pt(19, 21), control1: pt(21, 20.1), control2: pt(20.1, 21))
                p.addLine(to: pt(5, 21))
                p.addCurve(to: pt(3, 19), control1: pt(3.9, 21), control2: pt(3, 20.1))
                p.addLine(to: pt(3, 15))
                p.move(to: pt(7, 10))
                p.addLine(to: pt(12, 15))
                p.addLine(to: pt(17, 10))
                p.move(to: pt(12, 15))
                p.addLine(to: pt(12, 3))
                context.stroke(p, with: .color(color), style: stroke)

            case .mail:
                var p = Path()
                p.addRoundedRect(in: CGRect(x: 2 * sx, y: 4 * sy, width: 20 * sx, height: 16 * sy), cornerSize: CGSize(width: 2 * sx, height: 2 * sy))
                p.move(to: pt(2, 7))
                p.addLine(to: pt(10.8, 12.7))
                p.addCurve(to: pt(13.2, 12.7), control1: pt(11.5, 13.1), control2: pt(12.5, 13.1))
                p.addLine(to: pt(22, 7))
                context.stroke(p, with: .color(color), style: stroke)

            case .phone:
                var p = Path()
                p.move(to: pt(5, 3))
                p.addLine(to: pt(8.2, 3))
                p.addCurve(to: pt(9.8, 4.4), control1: pt(9.1, 3), control2: pt(9.7, 3.6))
                p.addLine(to: pt(10.4, 7.6))
                p.addCurve(to: pt(9.7, 9.4), control1: pt(10.5, 8.3), control2: pt(10.2, 9.0))
                p.addLine(to: pt(8.1, 10.6))
                p.addCurve(to: pt(13.4, 15.9), control1: pt(9.2, 12.8), control2: pt(11.2, 14.8))
                p.addLine(to: pt(14.6, 14.3))
                p.addCurve(to: pt(16.4, 13.6), control1: pt(15.0, 13.8), control2: pt(15.7, 13.5))
                p.addLine(to: pt(19.6, 14.2))
                p.addCurve(to: pt(21, 15.8), control1: pt(20.4, 14.3), control2: pt(21, 14.9))
                p.addLine(to: pt(21, 19))
                p.addCurve(to: pt(18.8, 21), control1: pt(21, 20.2), control2: pt(20, 21.1))
                p.addCurve(to: pt(3, 5.2), control1: pt(9.8, 20.3), control2: pt(3.7, 14.2))
                p.addCurve(to: pt(5, 3), control1: pt(2.9, 4.0), control2: pt(3.8, 3))
                p.closeSubpath()
                context.stroke(p, with: .color(color), style: stroke)

            case .palette:
                var p = Path()
                p.move(to: pt(12, 2))
                p.addCurve(to: pt(22, 12), control1: pt(17.5, 2), control2: pt(22, 6.5))
                p.addCurve(to: pt(17.5, 16.5), control1: pt(22, 14.5), control2: pt(20, 16.5))
                p.addLine(to: pt(15.5, 16.5))
                p.addCurve(to: pt(14, 18.2), control1: pt(14.6, 16.5), control2: pt(14, 17.2))
                p.addCurve(to: pt(12, 22), control1: pt(14, 20.5), control2: pt(13.2, 22))
                p.addCurve(to: pt(2, 12), control1: pt(6.5, 22), control2: pt(2, 17.5))
                p.addCurve(to: pt(12, 2), control1: pt(2, 6.5), control2: pt(6.5, 2))
                p.closeSubpath()
                context.stroke(p, with: .color(color), style: stroke)
                for (dx, dy) in [(7.5, 10.5), (10.5, 7.5), (15.0, 8.5)] {
                    let dot = Path(ellipseIn: CGRect(x: (dx - 1.1) * sx, y: (dy - 1.1) * sy, width: 2.2 * sx, height: 2.2 * sy))
                    context.fill(dot, with: .color(color))
                }

            case .archive:
                var p = Path()
                p.addRoundedRect(in: CGRect(x: 2 * sx, y: 3 * sy, width: 20 * sx, height: 5 * sy), cornerSize: CGSize(width: 1 * sx, height: 1 * sy))
                p.move(to: pt(4, 8))
                p.addLine(to: pt(4, 19))
                p.addCurve(to: pt(6, 21), control1: pt(4, 20.1), control2: pt(4.9, 21))
                p.addLine(to: pt(18, 21))
                p.addCurve(to: pt(20, 19), control1: pt(19.1, 21), control2: pt(20, 20.1))
                p.addLine(to: pt(20, 8))
                p.move(to: pt(10, 12))
                p.addLine(to: pt(14, 12))
                context.stroke(p, with: .color(color), style: stroke)

            case .shield:
                var p = Path()
                p.move(to: pt(12, 2))
                p.addLine(to: pt(20, 5.5))
                p.addLine(to: pt(20, 11.5))
                p.addCurve(to: pt(12, 22), control1: pt(20, 16.8), control2: pt(16.6, 20.4))
                p.addCurve(to: pt(4, 11.5), control1: pt(7.4, 20.4), control2: pt(4, 16.8))
                p.addLine(to: pt(4, 5.5))
                p.closeSubpath()
                context.stroke(p, with: .color(color), style: stroke)

            case .shieldCheck:
                var p = Path()
                p.move(to: pt(12, 2))
                p.addLine(to: pt(20, 5.5))
                p.addLine(to: pt(20, 11.5))
                p.addCurve(to: pt(12, 22), control1: pt(20, 16.8), control2: pt(16.6, 20.4))
                p.addCurve(to: pt(4, 11.5), control1: pt(7.4, 20.4), control2: pt(4, 16.8))
                p.addLine(to: pt(4, 5.5))
                p.closeSubpath()
                p.move(to: pt(9, 12))
                p.addLine(to: pt(11, 14))
                p.addLine(to: pt(15, 10))
                context.stroke(p, with: .color(color), style: stroke)

            case .messageSquareMore:
                var p = Path()
                p.move(to: pt(21, 15))
                p.addCurve(to: pt(19, 17), control1: pt(21, 16.1), control2: pt(20.1, 17))
                p.addLine(to: pt(7, 17))
                p.addLine(to: pt(3, 21))
                p.addLine(to: pt(3, 5))
                p.addCurve(to: pt(5, 3), control1: pt(3, 3.9), control2: pt(3.9, 3))
                p.addLine(to: pt(19, 3))
                p.addCurve(to: pt(21, 5), control1: pt(20.1, 3), control2: pt(21, 3.9))
                p.closeSubpath()
                context.stroke(p, with: .color(color), style: stroke)
                for dx in [8.0, 12.0, 16.0] {
                    let dot = Path(ellipseIn: CGRect(x: (dx - 1.0) * sx, y: 9.0 * sy, width: 2.0 * sx, height: 2.0 * sy))
                    context.fill(dot, with: .color(color))
                }

            case .sendHorizontal:
                var p = Path()
                p.move(to: pt(3, 3))
                p.addLine(to: pt(21, 12))
                p.addLine(to: pt(3, 21))
                p.addLine(to: pt(6.2, 12))
                p.closeSubpath()
                p.move(to: pt(6.2, 12))
                p.addLine(to: pt(21, 12))
                context.stroke(p, with: .color(color), style: stroke)

            case .smile:
                var p = Path()
                p.addEllipse(in: CGRect(x: 2 * sx, y: 2 * sy, width: 20 * sx, height: 20 * sy))
                p.move(to: pt(8, 14))
                p.addCurve(to: pt(16, 14), control1: pt(10, 17), control2: pt(14, 17))
                context.stroke(p, with: .color(color), style: stroke)
                for ex in [9.0, 15.0] {
                    let dot = Path(ellipseIn: CGRect(x: (ex - 1.0) * sx, y: 8.5 * sy, width: 2.0 * sx, height: 2.0 * sy))
                    context.fill(dot, with: .color(color))
                }

            case .paperclip:
                var p = Path()
                p.move(to: pt(21.4, 11.1))
                p.addLine(to: pt(12.2, 20.3))
                p.addCurve(to: pt(5.1, 13.2), control1: pt(10.2, 22.3), control2: pt(7.0, 19.3))
                p.addLine(to: pt(14.3, 4.0))
                p.addCurve(to: pt(18.5, 8.2), control1: pt(15.5, 2.8), control2: pt(17.4, 4.7))
                p.addLine(to: pt(9.4, 17.3))
                p.addCurve(to: pt(7.9, 15.8), control1: pt(8.8, 17.9), control2: pt(7.4, 16.4))
                p.addLine(to: pt(16.4, 7.3))
                context.stroke(p, with: .color(color), style: stroke)

            case .mic:
                var p = Path()
                p.addRoundedRect(in: CGRect(x: 9 * sx, y: 2 * sy, width: 6 * sx, height: 11 * sy), cornerSize: CGSize(width: 3 * sx, height: 3 * sy))
                p.move(to: pt(5, 10))
                p.addCurve(to: pt(12, 17), control1: pt(5, 14), control2: pt(8.1, 17))
                p.addCurve(to: pt(19, 10), control1: pt(15.9, 17), control2: pt(19, 14))
                p.move(to: pt(12, 17))
                p.addLine(to: pt(12, 22))
                p.move(to: pt(8, 22))
                p.addLine(to: pt(16, 22))
                context.stroke(p, with: .color(color), style: stroke)

            case .gift:
                var p = Path()
                p.addRoundedRect(in: CGRect(x: 3 * sx, y: 8 * sy, width: 18 * sx, height: 4 * sy), cornerSize: CGSize(width: 1 * sx, height: 1 * sy))
                p.move(to: pt(5, 12))
                p.addLine(to: pt(5, 21))
                p.addLine(to: pt(19, 21))
                p.addLine(to: pt(19, 12))
                p.move(to: pt(12, 8))
                p.addLine(to: pt(12, 21))
                p.move(to: pt(12, 8))
                p.addCurve(to: pt(7.5, 4), control1: pt(8.5, 8), control2: pt(6.5, 5.5))
                p.addCurve(to: pt(12, 8), control1: pt(8.8, 2.5), control2: pt(12, 5.5))
                p.addCurve(to: pt(16.5, 4), control1: pt(15.5, 8), control2: pt(17.5, 5.5))
                p.addCurve(to: pt(12, 8), control1: pt(15.2, 2.5), control2: pt(12, 5.5))
                context.stroke(p, with: .color(color), style: stroke)

            case .alertCircle:
                var p = Path()
                p.addEllipse(in: CGRect(x: 2 * sx, y: 2 * sy, width: 20 * sx, height: 20 * sy))
                p.move(to: pt(12, 8))
                p.addLine(to: pt(12, 13))
                context.stroke(p, with: .color(color), style: stroke)
                let dot = Path(ellipseIn: CGRect(x: 11 * sx, y: 15.5 * sy, width: 2 * sx, height: 2 * sy))
                context.fill(dot, with: .color(color))

            case .clock:
                var p = Path()
                p.addEllipse(in: CGRect(x: 2 * sx, y: 2 * sy, width: 20 * sx, height: 20 * sy))
                p.move(to: pt(12, 6))
                p.addLine(to: pt(12, 12))
                p.addLine(to: pt(16, 14))
                context.stroke(p, with: .color(color), style: stroke)

            case .timer:
                var p = Path()
                p.move(to: pt(10, 2))
                p.addLine(to: pt(14, 2))
                p.addEllipse(in: CGRect(x: 4 * sx, y: 5 * sy, width: 16 * sx, height: 16 * sy))
                p.move(to: pt(12, 13))
                p.addLine(to: pt(15.5, 9.5))
                context.stroke(p, with: .color(color), style: stroke)

            case .volumeX:
                var p = Path()
                p.move(to: pt(11, 5))
                p.addLine(to: pt(6, 9))
                p.addLine(to: pt(2, 9))
                p.addLine(to: pt(2, 15))
                p.addLine(to: pt(6, 15))
                p.addLine(to: pt(11, 19))
                p.closeSubpath()
                p.move(to: pt(22, 9))
                p.addLine(to: pt(16, 15))
                p.move(to: pt(16, 9))
                p.addLine(to: pt(22, 15))
                context.stroke(p, with: .color(color), style: stroke)

            case .volume2:
                var p = Path()
                p.move(to: pt(11, 5))
                p.addLine(to: pt(6, 9))
                p.addLine(to: pt(2, 9))
                p.addLine(to: pt(2, 15))
                p.addLine(to: pt(6, 15))
                p.addLine(to: pt(11, 19))
                p.closeSubpath()
                p.move(to: pt(15.5, 8.5))
                p.addCurve(to: pt(15.5, 15.5), control1: pt(17.5, 10.5), control2: pt(17.5, 13.5))
                p.move(to: pt(18.8, 5.8))
                p.addCurve(to: pt(18.8, 18.2), control1: pt(22.2, 9.5), control2: pt(22.2, 14.5))
                context.stroke(p, with: .color(color), style: stroke)

            case .fileText:
                var p = Path()
                p.move(to: pt(14, 2))
                p.addLine(to: pt(6, 2))
                p.addCurve(to: pt(4, 4), control1: pt(4.9, 2), control2: pt(4, 2.9))
                p.addLine(to: pt(4, 20))
                p.addCurve(to: pt(6, 22), control1: pt(4, 21.1), control2: pt(4.9, 22))
                p.addLine(to: pt(18, 22))
                p.addCurve(to: pt(20, 20), control1: pt(19.1, 22), control2: pt(20, 21.1))
                p.addLine(to: pt(20, 8))
                p.closeSubpath()
                p.move(to: pt(14, 2))
                p.addLine(to: pt(14, 8))
                p.addLine(to: pt(20, 8))
                p.move(to: pt(8, 13))
                p.addLine(to: pt(16, 13))
                p.move(to: pt(8, 17))
                p.addLine(to: pt(14, 17))
                context.stroke(p, with: .color(color), style: stroke)

            case .film:
                var p = Path()
                p.addRoundedRect(in: CGRect(x: 2 * sx, y: 3 * sy, width: 20 * sx, height: 18 * sy), cornerSize: CGSize(width: 2 * sx, height: 2 * sy))
                p.move(to: pt(7, 3))
                p.addLine(to: pt(7, 21))
                p.move(to: pt(17, 3))
                p.addLine(to: pt(17, 21))
                p.move(to: pt(2, 12))
                p.addLine(to: pt(22, 12))
                p.move(to: pt(2, 7.5))
                p.addLine(to: pt(7, 7.5))
                p.move(to: pt(17, 7.5))
                p.addLine(to: pt(22, 7.5))
                p.move(to: pt(2, 16.5))
                p.addLine(to: pt(7, 16.5))
                p.move(to: pt(17, 16.5))
                p.addLine(to: pt(22, 16.5))
                context.stroke(p, with: .color(color), style: stroke)

            case .sparkles:
                var p = Path()
                p.move(to: pt(12, 3))
                p.addLine(to: pt(13.8, 8.2))
                p.addLine(to: pt(19, 10))
                p.addLine(to: pt(13.8, 11.8))
                p.addLine(to: pt(12, 17))
                p.addLine(to: pt(10.2, 11.8))
                p.addLine(to: pt(5, 10))
                p.addLine(to: pt(10.2, 8.2))
                p.closeSubpath()
                p.move(to: pt(19, 16))
                p.addLine(to: pt(19, 20))
                p.move(to: pt(17, 18))
                p.addLine(to: pt(21, 18))
                context.stroke(p, with: .color(color), style: stroke)

            case .refreshCw:
                var p = Path()
                p.move(to: pt(21, 12))
                p.addCurve(to: pt(6.3, 6.3), control1: pt(21, 5.5), control2: pt(12.2, 2.2))
                p.addLine(to: pt(3, 9.5))
                p.move(to: pt(3, 4))
                p.addLine(to: pt(3, 9.5))
                p.addLine(to: pt(8.5, 9.5))
                p.move(to: pt(3, 12))
                p.addCurve(to: pt(17.7, 17.7), control1: pt(3, 18.5), control2: pt(11.8, 21.8))
                p.addLine(to: pt(21, 14.5))
                p.move(to: pt(21, 20))
                p.addLine(to: pt(21, 14.5))
                p.addLine(to: pt(15.5, 14.5))
                context.stroke(p, with: .color(color), style: stroke)

            case .arrowUp:
                var p = Path()
                p.move(to: pt(12, 19))
                p.addLine(to: pt(12, 5))
                p.move(to: pt(5, 12))
                p.addLine(to: pt(12, 5))
                p.addLine(to: pt(19, 12))
                context.stroke(p, with: .color(color), style: stroke)

            case .reply:
                var p = Path()
                p.move(to: pt(9, 17))
                p.addLine(to: pt(4, 12))
                p.addLine(to: pt(9, 7))
                p.move(to: pt(20, 18))
                p.addLine(to: pt(20, 16))
                p.addCurve(to: pt(16, 12), control1: pt(20, 13.8), control2: pt(18.2, 12))
                p.addLine(to: pt(4, 12))
                context.stroke(p, with: .color(color), style: stroke)

            case .info:
                var p = Path()
                p.addEllipse(in: CGRect(x: 2 * sx, y: 2 * sy, width: 20 * sx, height: 20 * sy))
                p.move(to: pt(12, 16))
                p.addLine(to: pt(12, 12))
                context.stroke(p, with: .color(color), style: stroke)
                let dot = Path(ellipseIn: CGRect(x: 11 * sx, y: 7.2 * sy, width: 2 * sx, height: 2 * sy))
                context.fill(dot, with: .color(color))

            case .imageIcon:
                var p = Path()
                p.addRoundedRect(in: CGRect(x: 3 * sx, y: 3 * sy, width: 18 * sx, height: 18 * sy), cornerSize: CGSize(width: 2 * sx, height: 2 * sy))
                p.addEllipse(in: CGRect(x: 7 * sx, y: 7 * sy, width: 3 * sx, height: 3 * sy))
                p.move(to: pt(21, 15))
                p.addLine(to: pt(16, 10))
                p.addLine(to: pt(5, 21))
                context.stroke(p, with: .color(color), style: stroke)

            case .chevronRight:
                var p = Path()
                p.move(to: pt(9, 18))
                p.addLine(to: pt(15, 12))
                p.addLine(to: pt(9, 6))
                context.stroke(p, with: .color(color), style: stroke)

            case .trash2:
                var p = Path()
                p.move(to: pt(3, 6))
                p.addLine(to: pt(21, 6))
                p.move(to: pt(8, 6))
                p.addLine(to: pt(8, 4))
                p.addCurve(to: pt(10, 2), control1: pt(8, 2.9), control2: pt(8.9, 2))
                p.addLine(to: pt(14, 2))
                p.addCurve(to: pt(16, 4), control1: pt(15.1, 2), control2: pt(16, 2.9))
                p.addLine(to: pt(16, 6))
                p.move(to: pt(19, 6))
                p.addLine(to: pt(19, 20))
                p.addCurve(to: pt(17, 22), control1: pt(19, 21.1), control2: pt(18.1, 22))
                p.addLine(to: pt(7, 22))
                p.addCurve(to: pt(5, 20), control1: pt(5.9, 22), control2: pt(5, 21.1))
                p.addLine(to: pt(5, 6))
                p.move(to: pt(10, 11))
                p.addLine(to: pt(10, 17))
                p.move(to: pt(14, 11))
                p.addLine(to: pt(14, 17))
                context.stroke(p, with: .color(color), style: stroke)

            case .heart:
                var p = Path()
                p.move(to: pt(12, 20.5))
                p.addCurve(to: pt(2.5, 9.5), control1: pt(6.5, 16.5), control2: pt(2.5, 13.5))
                p.addCurve(to: pt(7.2, 4), control1: pt(2.5, 6.2), control2: pt(4.6, 4))
                p.addCurve(to: pt(12, 6.8), control1: pt(9.2, 4), control2: pt(10.8, 5.1))
                p.addCurve(to: pt(16.8, 4), control1: pt(13.2, 5.1), control2: pt(14.8, 4))
                p.addCurve(to: pt(21.5, 9.5), control1: pt(19.4, 4), control2: pt(21.5, 6.2))
                p.addCurve(to: pt(12, 20.5), control1: pt(21.5, 13.5), control2: pt(17.5, 16.5))
                p.closeSubpath()
                context.stroke(p, with: .color(color), style: stroke)

            case .circleHelp:
                var p = Path()
                p.addEllipse(in: CGRect(x: 2 * sx, y: 2 * sy, width: 20 * sx, height: 20 * sy))
                p.move(to: pt(9.1, 9))
                p.addCurve(to: pt(14.8, 9.8), control1: pt(9.7, 6.5), control2: pt(14.8, 6.8))
                p.addCurve(to: pt(12, 13.5), control1: pt(14.8, 11.6), control2: pt(12, 12.1))
                context.stroke(p, with: .color(color), style: stroke)
                let dot = Path(ellipseIn: CGRect(x: 11 * sx, y: 16 * sy, width: 2 * sx, height: 2 * sy))
                context.fill(dot, with: .color(color))

            case .qrCode:
                var p = Path()
                p.addRoundedRect(in: CGRect(x: 3 * sx, y: 3 * sy, width: 6 * sx, height: 6 * sy), cornerSize: CGSize(width: 1 * sx, height: 1 * sy))
                p.addRoundedRect(in: CGRect(x: 15 * sx, y: 3 * sy, width: 6 * sx, height: 6 * sy), cornerSize: CGSize(width: 1 * sx, height: 1 * sy))
                p.addRoundedRect(in: CGRect(x: 3 * sx, y: 15 * sy, width: 6 * sx, height: 6 * sy), cornerSize: CGSize(width: 1 * sx, height: 1 * sy))
                p.move(to: pt(15, 15))
                p.addLine(to: pt(21, 15))
                p.move(to: pt(15, 21))
                p.addLine(to: pt(21, 21))
                p.move(to: pt(15, 18))
                p.addLine(to: pt(18, 18))
                p.move(to: pt(21, 18))
                p.addLine(to: pt(21, 18.2))
                context.stroke(p, with: .color(color), style: stroke)

            case .keyRound:
                var p = Path()
                p.addEllipse(in: CGRect(x: 2.5 * sx, y: 11.5 * sy, width: 8 * sx, height: 8 * sy))
                p.move(to: pt(9.5, 12.5))
                p.addLine(to: pt(20, 4))
                p.move(to: pt(17, 6.5))
                p.addLine(to: pt(20, 9.5))
                p.move(to: pt(14.5, 8.5))
                p.addLine(to: pt(17, 11))
                context.stroke(p, with: .color(color), style: stroke)

            case .slidersHorizontal:
                var p = Path()
                p.move(to: pt(4, 6))
                p.addLine(to: pt(10, 6))
                p.move(to: pt(14, 6))
                p.addLine(to: pt(20, 6))
                p.move(to: pt(12, 4))
                p.addLine(to: pt(12, 8))
                p.move(to: pt(4, 12))
                p.addLine(to: pt(7, 12))
                p.move(to: pt(11, 12))
                p.addLine(to: pt(20, 12))
                p.move(to: pt(9, 10))
                p.addLine(to: pt(9, 14))
                p.move(to: pt(4, 18))
                p.addLine(to: pt(15, 18))
                p.move(to: pt(19, 18))
                p.addLine(to: pt(20, 18))
                p.move(to: pt(17, 16))
                p.addLine(to: pt(17, 20))
                context.stroke(p, with: .color(color), style: stroke)

            case .userMinus:
                var p = Path()
                p.addEllipse(in: CGRect(x: 5 * sx, y: 3 * sy, width: 8 * sx, height: 8 * sy))
                p.move(to: pt(2, 21))
                p.addLine(to: pt(2, 19))
                p.addCurve(to: pt(6, 15), control1: pt(2, 16.8), control2: pt(3.8, 15))
                p.addLine(to: pt(12, 15))
                p.addCurve(to: pt(16, 19), control1: pt(14.2, 15), control2: pt(16, 16.8))
                p.addLine(to: pt(16, 21))
                p.move(to: pt(16, 11))
                p.addLine(to: pt(22, 11))
                context.stroke(p, with: .color(color), style: stroke)

            case .arrowRightLeft:
                var p = Path()
                p.move(to: pt(16, 3))
                p.addLine(to: pt(20, 7))
                p.addLine(to: pt(16, 11))
                p.move(to: pt(4, 7))
                p.addLine(to: pt(20, 7))
                p.move(to: pt(8, 21))
                p.addLine(to: pt(4, 17))
                p.addLine(to: pt(8, 13))
                p.move(to: pt(4, 17))
                p.addLine(to: pt(20, 17))
                context.stroke(p, with: .color(color), style: stroke)

            case .globe:
                var p = Path()
                p.addEllipse(in: CGRect(x: 2 * sx, y: 2 * sy, width: 20 * sx, height: 20 * sy))
                p.addEllipse(in: CGRect(x: 8 * sx, y: 2 * sy, width: 8 * sx, height: 20 * sy))
                p.move(to: pt(2, 12))
                p.addLine(to: pt(22, 12))
                context.stroke(p, with: .color(color), style: stroke)

            case .eye:
                var p = Path()
                p.move(to: pt(2, 12))
                p.addCurve(to: pt(22, 12), control1: pt(6, 5), control2: pt(18, 5))
                p.addCurve(to: pt(2, 12), control1: pt(18, 19), control2: pt(6, 19))
                p.closeSubpath()
                p.addEllipse(in: CGRect(x: 9.5 * sx, y: 9.5 * sy, width: 5 * sx, height: 5 * sy))
                context.stroke(p, with: .color(color), style: stroke)

            case .eyeOff:
                var p = Path()
                p.move(to: pt(2, 12))
                p.addCurve(to: pt(22, 12), control1: pt(6, 5), control2: pt(18, 5))
                p.addCurve(to: pt(2, 12), control1: pt(18, 19), control2: pt(6, 19))
                p.closeSubpath()
                p.move(to: pt(3, 3))
                p.addLine(to: pt(21, 21))
                context.stroke(p, with: .color(color), style: stroke)

            case .fileCheck2:
                var p = Path()
                p.move(to: pt(14, 2))
                p.addLine(to: pt(6, 2))
                p.addCurve(to: pt(4, 4), control1: pt(4.9, 2), control2: pt(4, 2.9))
                p.addLine(to: pt(4, 12))
                p.move(to: pt(12, 22))
                p.addLine(to: pt(18, 22))
                p.addCurve(to: pt(20, 20), control1: pt(19.1, 22), control2: pt(20, 21.1))
                p.addLine(to: pt(20, 8))
                p.addLine(to: pt(14, 2))
                p.move(to: pt(14, 2))
                p.addLine(to: pt(14, 8))
                p.addLine(to: pt(20, 8))
                p.move(to: pt(3, 18))
                p.addLine(to: pt(5.5, 20.5))
                p.addLine(to: pt(10, 16))
                context.stroke(p, with: .color(color), style: stroke)
            }
        }
    }
}
