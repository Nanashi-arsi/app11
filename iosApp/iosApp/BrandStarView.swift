import SwiftUI

/// Four-petal brand star matching Android BrandStar (108-unit viewport, 62-unit span).
struct BrandStarShape: Shape {
    func path(in rect: CGRect) -> Path {
        let diameter = min(rect.width, rect.height)
        let s = diameter / 62.0
        let cx = rect.midX
        let cy = rect.midY

        func pt(_ vX: CGFloat, _ vY: CGFloat) -> CGPoint {
            CGPoint(x: cx + (vX - 54.0) * s, y: cy + (vY - 54.0) * s)
        }

        var path = Path()
        // Top petal
        path.move(to: pt(54, 23))
        path.addCurve(to: pt(54, 48), control1: pt(58, 30), control2: pt(63, 42))
        path.addCurve(to: pt(54, 23), control1: pt(45, 42), control2: pt(50, 30))
        path.closeSubpath()
        // Bottom petal
        path.move(to: pt(54, 85))
        path.addCurve(to: pt(54, 60), control1: pt(58, 78), control2: pt(63, 66))
        path.addCurve(to: pt(54, 85), control1: pt(45, 66), control2: pt(50, 78))
        path.closeSubpath()
        // Right petal
        path.move(to: pt(80, 54))
        path.addCurve(to: pt(60, 54), control1: pt(75, 51), control2: pt(66, 49))
        path.addCurve(to: pt(80, 54), control1: pt(66, 59), control2: pt(75, 57))
        path.closeSubpath()
        // Left petal
        path.move(to: pt(28, 54))
        path.addCurve(to: pt(48, 54), control1: pt(33, 51), control2: pt(42, 49))
        path.addCurve(to: pt(28, 54), control1: pt(42, 59), control2: pt(33, 57))
        path.closeSubpath()
        return path
    }
}

struct BrandStarView: View {
    let size: CGFloat
    let color: Color

    var body: some View {
        BrandStarShape()
            .fill(color)
            .frame(width: size, height: size)
    }
}
