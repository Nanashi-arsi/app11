import SwiftUI

func swiftColorFromArgb(_ argb: Int64) -> Color {
    let u = UInt64(bitPattern: argb)
    let r = Double((u >> 16) & 0xFF) / 255.0
    let g = Double((u >> 8) & 0xFF) / 255.0
    let b = Double(u & 0xFF) / 255.0
    return Color(red: r, green: g, blue: b)
}

func argbFromSwiftColor(_ color: Color, fallback: Int64) -> Int64 {
    #if canImport(UIKit)
    var r: CGFloat = 0
    var g: CGFloat = 0
    var b: CGFloat = 0
    var a: CGFloat = 0
    let uiColor = UIColor(color)
    guard uiColor.getRed(&r, green: &g, blue: &b, alpha: &a) else { return fallback }
    let ri = Int64((r * 255.0).rounded()) & 0xFF
    let gi = Int64((g * 255.0).rounded()) & 0xFF
    let bi = Int64((b * 255.0).rounded()) & 0xFF
    return Int64(bitPattern: 0xFF000000) | (ri << 16) | (gi << 8) | bi
    #else
    return fallback
    #endif
}

private func avatarGlowSwiftColor(_ id: String) -> Color {
    switch id {
    case "amber": return Color(red: 1.0, green: 0.69, blue: 0.0)
    case "green": return Color(red: 0.30, green: 0.69, blue: 0.31)
    case "purple": return Color(red: 0.71, green: 0.42, blue: 1.0)
    case "none": return .clear
    default: return Color(red: 0.49, green: 0.83, blue: 0.99)
    }
}

private func frameShapePath(shape: String, rect: CGRect) -> Path {
    switch shape {
    case "rounded_square":
        return Path(roundedRect: rect, cornerRadius: rect.width * 0.24)
    case "hexagon":
        let cx = rect.midX, cy = rect.midY, r = min(rect.width, rect.height) / 2
        var path = Path()
        for i in 0..<6 {
            let angle = CGFloat(i) * .pi / 3.0 - .pi / 2.0
            let pt = CGPoint(x: cx + r * cos(angle), y: cy + r * sin(angle))
            if i == 0 { path.move(to: pt) } else { path.addLine(to: pt) }
        }
        path.closeSubpath()
        return path
    case "capsule":
        return Path(roundedRect: rect.insetBy(dx: rect.width * 0.08, dy: 0), cornerRadius: rect.width * 0.42)
    default:
        return Path(ellipseIn: rect)
    }
}

/// SwiftUI Canvas avatar renderer supporting 10 hairstyles, 9 outfits, and 8 accessories.
struct AvatarViewSwift: View {
    let draft: AvatarDraft
    var size: CGFloat = 96

    var body: some View {
        let skin = swiftColorFromArgb(draft.skinColor)
        let hair = swiftColorFromArgb(draft.hairColor)
        let outfit = swiftColorFromArgb(draft.outfitColor)
        let ink = Color(red: 0.11, green: 0.11, blue: 0.11)
        let accent = Color(red: 0.18, green: 0.44, blue: 0.93)
        let gold = Color(red: 1.0, green: 0.82, blue: 0.40)
        let maskColor = Color(red: 0.72, green: 0.78, blue: 0.85)
        let isFemale = draft.gender == "female"
        let safeHair = (0...9).contains(draft.hairStyle) ? draft.hairStyle : 0
        let safeAcc = (0...7).contains(draft.accessory) ? draft.accessory : 0
        let wearingHeadwear = safeAcc == 3 || safeAcc == 7

        Canvas { ctx, sz in
            let w = sz.width
            let h = sz.height
            let cx = w / 2
            let cy = h / 2
            let framePad = draft.glowColor == "none" ? w * 0.03 : w * 0.07
            let frameRect = CGRect(x: framePad, y: framePad, width: w - framePad * 2, height: h - framePad * 2)
            let framePath = frameShapePath(shape: draft.frameShape, rect: frameRect)

            if draft.glowColor != "none" {
                let glow = avatarGlowSwiftColor(draft.glowColor)
                ctx.fill(
                    Path(ellipseIn: CGRect(origin: .zero, size: sz)),
                    with: .radialGradient(
                        Gradient(colors: [glow.opacity(0.32), glow.opacity(0)]),
                        center: CGPoint(x: cx, y: cy),
                        startRadius: w * 0.1,
                        endRadius: w * 0.5
                    )
                )
            }

            ctx.drawLayer { layer in
                layer.clip(to: framePath)
                layer.fill(framePath, with: .color(Color.white.opacity(0.10)))

                let headY = h * 0.41
                let headRx = isFemale ? w * 0.155 : w * 0.175
                let headRy = isFemale ? h * 0.170 : h * 0.165
                let shoulderW = isFemale ? w * 0.46 : w * 0.58
                let shoulderTop = h * 0.635
                let eyeY = h * 0.435
                let eyeDx = isFemale ? w * 0.060 : w * 0.068
                let mouthY = h * 0.506
                let hairTopY = headY - h * 0.068
                let capR = isFemale ? w * 0.174 : w * 0.192
                let neckW = isFemale ? w * 0.092 : w * 0.125
                let earOffsetX = headRx + w * 0.002
                let earR = isFemale ? w * 0.029 : w * 0.035

                // Layer 1: Back hair
                switch safeHair {
                case 1:
                    layer.fill(Path(roundedRect: CGRect(x: cx - w * 0.22, y: headY - headRy, width: w * 0.44, height: h * 0.50), cornerRadius: w * 0.16), with: .color(hair))
                case 2:
                    layer.fill(Path(roundedRect: CGRect(x: cx - w * 0.21, y: headY - headRy, width: w * 0.42, height: h * 0.34), cornerRadius: w * 0.14), with: .color(hair))
                case 3:
                    for deg in stride(from: -165.0, through: 165.0, by: 30.0) {
                        if wearingHeadwear && deg < 0 { continue }
                        let rad = deg * .pi / 180.0
                        let rx = cx + headRx * 1.04 * cos(rad)
                        let ry = hairTopY + headRy * 0.88 * sin(rad)
                        let r = w * 0.064
                        layer.fill(Path(ellipseIn: CGRect(x: rx - r, y: ry - r, width: r * 2, height: r * 2)), with: .color(hair))
                    }
                case 5:
                    var tail = Path()
                    let tx = cx + headRx * 0.90
                    let ty = wearingHeadwear ? headY + h * 0.02 : hairTopY + h * 0.01
                    tail.move(to: CGPoint(x: tx, y: ty))
                    tail.addQuadCurve(to: CGPoint(x: cx + headRx * 1.48, y: headY + h * 0.25), control: CGPoint(x: cx + headRx * 1.72, y: ty + h * 0.04))
                    tail.addQuadCurve(to: CGPoint(x: cx + headRx * 0.96, y: headY + h * 0.16), control: CGPoint(x: cx + headRx * 1.12, y: headY + h * 0.27))
                    tail.closeSubpath()
                    layer.fill(tail, with: .color(hair))
                    layer.fill(Path(ellipseIn: CGRect(x: tx - w * 0.025, y: ty - w * 0.02, width: w * 0.05, height: w * 0.05)), with: .color(accent))
                case 6:
                    if !wearingHeadwear {
                        let br = isFemale ? w * 0.092 : w * 0.080
                        let by = hairTopY - capR * 0.92
                        layer.fill(Path(ellipseIn: CGRect(x: cx - br, y: by - br, width: br * 2, height: br * 2)), with: .color(hair))
                        layer.fill(Path(roundedRect: CGRect(x: cx - br * 0.68, y: by + br * 0.56, width: br * 1.36, height: h * 0.022), cornerRadius: 4), with: .color(accent))
                    }
                case 7:
                    layer.fill(Path(roundedRect: CGRect(x: cx - w * 0.22, y: headY - headRy, width: w * 0.44, height: h * 0.44), cornerRadius: w * 0.14), with: .color(hair))
                    for dy in [0.06, 0.16, 0.26] {
                        let r = w * 0.054
                        layer.fill(Path(ellipseIn: CGRect(x: cx - w * 0.22 - r * 0.5, y: headY + h * dy - r, width: r * 2, height: r * 2)), with: .color(hair))
                        layer.fill(Path(ellipseIn: CGRect(x: cx + w * 0.22 - r * 1.5, y: headY + h * dy - r, width: r * 2, height: r * 2)), with: .color(hair))
                    }
                default:
                    if isFemale && safeHair == 0 {
                        layer.fill(Path(roundedRect: CGRect(x: cx - w * 0.20, y: headY - headRy * 0.92, width: w * 0.40, height: h * 0.26), cornerRadius: w * 0.14), with: .color(hair))
                    }
                }

                // Layer 2: Outfits (9 silhouettes)
                let bodyRect = CGRect(x: cx - shoulderW / 2, y: shoulderTop, width: shoulderW, height: h * 0.39)
                switch draft.outfitType {
                case "tank":
                    layer.fill(Path(roundedRect: bodyRect, cornerRadius: w * 0.14), with: .color(skin))
                    let innerW = shoulderW * 0.66
                    layer.fill(Path(roundedRect: CGRect(x: cx - innerW / 2, y: shoulderTop + h * 0.05, width: innerW, height: h * 0.34), cornerRadius: w * 0.05), with: .color(outfit))
                    let strapW = w * 0.048
                    layer.fill(Path(roundedRect: CGRect(x: cx - innerW / 2, y: shoulderTop, width: strapW, height: h * 0.09), cornerRadius: strapW / 2), with: .color(outfit))
                    layer.fill(Path(roundedRect: CGRect(x: cx + innerW / 2 - strapW, y: shoulderTop, width: strapW, height: h * 0.09), cornerRadius: strapW / 2), with: .color(outfit))
                case "hoodie":
                    layer.fill(Path(roundedRect: bodyRect.insetBy(dx: -w * 0.015, dy: -2), cornerRadius: w * 0.16), with: .color(outfit))
                    layer.fill(Path(roundedRect: CGRect(x: cx - neckW * 1.15, y: shoulderTop - h * 0.02, width: neckW * 2.30, height: h * 0.09), cornerRadius: w * 0.06), with: .color(Color.black.opacity(0.24)))
                    var lStr = Path(); lStr.move(to: CGPoint(x: cx - w * 0.03, y: shoulderTop + h * 0.05)); lStr.addLine(to: CGPoint(x: cx - w * 0.03, y: shoulderTop + h * 0.15))
                    var rStr = Path(); rStr.move(to: CGPoint(x: cx + w * 0.03, y: shoulderTop + h * 0.05)); rStr.addLine(to: CGPoint(x: cx + w * 0.03, y: shoulderTop + h * 0.14))
                    layer.stroke(lStr, with: .color(.white.opacity(0.8)), lineWidth: max(1.2, w * 0.011))
                    layer.stroke(rStr, with: .color(.white.opacity(0.8)), lineWidth: max(1.2, w * 0.011))
                case "shirt":
                    layer.fill(Path(roundedRect: bodyRect, cornerRadius: w * 0.12), with: .color(outfit))
                    var seam = Path(); seam.move(to: CGPoint(x: cx, y: shoulderTop + h * 0.04)); seam.addLine(to: CGPoint(x: cx, y: shoulderTop + h * 0.36))
                    layer.stroke(seam, with: .color(Color.black.opacity(0.28)), lineWidth: max(1.2, w * 0.012))
                    var vNeck = Path()
                    vNeck.move(to: CGPoint(x: cx - w * 0.06, y: shoulderTop))
                    vNeck.addLine(to: CGPoint(x: cx + w * 0.06, y: shoulderTop))
                    vNeck.addLine(to: CGPoint(x: cx, y: shoulderTop + h * 0.07))
                    vNeck.closeSubpath()
                    layer.fill(vNeck, with: .color(skin))
                case "sweater":
                    layer.fill(Path(roundedRect: bodyRect, cornerRadius: w * 0.16), with: .color(outfit))
                    layer.fill(Path(roundedRect: CGRect(x: cx - w * 0.09, y: shoulderTop - h * 0.015, width: w * 0.18, height: h * 0.065), cornerRadius: w * 0.04), with: .color(Color.black.opacity(0.22)))
                case "jacket":
                    layer.fill(Path(roundedRect: bodyRect.insetBy(dx: -w * 0.018, dy: 0), cornerRadius: w * 0.12), with: .color(outfit))
                    layer.fill(Path(roundedRect: CGRect(x: cx - neckW * 0.48, y: shoulderTop, width: neckW * 0.96, height: h * 0.38), cornerRadius: 4), with: .color(Color(red: 0.91, green: 0.93, blue: 0.95)))
                    layer.fill(Path(ellipseIn: CGRect(x: cx - neckW * 0.6, y: shoulderTop - h * 0.02, width: neckW * 1.2, height: h * 0.065)), with: .color(skin))
                case "suit":
                    layer.fill(Path(roundedRect: bodyRect.insetBy(dx: -w * 0.012, dy: 0), cornerRadius: w * 0.10), with: .color(outfit))
                    var shirtV = Path()
                    shirtV.move(to: CGPoint(x: cx - w * 0.075, y: shoulderTop))
                    shirtV.addLine(to: CGPoint(x: cx + w * 0.075, y: shoulderTop))
                    shirtV.addLine(to: CGPoint(x: cx, y: shoulderTop + h * 0.24))
                    shirtV.closeSubpath()
                    layer.fill(shirtV, with: .color(Color(red: 0.95, green: 0.96, blue: 0.97)))
                    if !isFemale {
                        var tie = Path()
                        tie.move(to: CGPoint(x: cx - w * 0.015, y: shoulderTop + h * 0.03))
                        tie.addLine(to: CGPoint(x: cx + w * 0.015, y: shoulderTop + h * 0.03))
                        tie.addLine(to: CGPoint(x: cx + w * 0.022, y: shoulderTop + h * 0.19))
                        tie.addLine(to: CGPoint(x: cx, y: shoulderTop + h * 0.22))
                        tie.addLine(to: CGPoint(x: cx - w * 0.022, y: shoulderTop + h * 0.19))
                        tie.closeSubpath()
                        layer.fill(tie, with: .color(accent))
                    }
                case "dress":
                    layer.fill(Path(roundedRect: CGRect(x: cx - shoulderW / 2, y: shoulderTop, width: shoulderW, height: h * 0.20), cornerRadius: w * 0.14), with: .color(skin))
                    var dress = Path()
                    dress.move(to: CGPoint(x: cx - shoulderW * 0.36, y: shoulderTop + h * 0.03))
                    dress.addLine(to: CGPoint(x: cx + shoulderW * 0.36, y: shoulderTop + h * 0.03))
                    dress.addLine(to: CGPoint(x: cx + shoulderW * 0.31, y: shoulderTop + h * 0.20))
                    dress.addLine(to: CGPoint(x: cx + shoulderW * 0.48, y: shoulderTop + h * 0.39))
                    dress.addLine(to: CGPoint(x: cx - shoulderW * 0.48, y: shoulderTop + h * 0.39))
                    dress.addLine(to: CGPoint(x: cx - shoulderW * 0.31, y: shoulderTop + h * 0.20))
                    dress.closeSubpath()
                    layer.fill(dress, with: .color(outfit))
                    layer.fill(Path(roundedRect: CGRect(x: cx - shoulderW * 0.31, y: shoulderTop + h * 0.19, width: shoulderW * 0.62, height: h * 0.026), cornerRadius: 4), with: .color(Color.black.opacity(0.24)))
                case "sport":
                    layer.fill(Path(roundedRect: bodyRect, cornerRadius: w * 0.12), with: .color(outfit))
                    var stripe = Path()
                    stripe.move(to: CGPoint(x: cx - shoulderW * 0.25, y: shoulderTop + h * 0.14))
                    stripe.addLine(to: CGPoint(x: cx + shoulderW * 0.25, y: shoulderTop + h * 0.14))
                    layer.stroke(stripe, with: .color(.white.opacity(0.75)), lineWidth: max(1.5, w * 0.018))
                    var vNeck = Path()
                    vNeck.move(to: CGPoint(x: cx - w * 0.065, y: shoulderTop))
                    vNeck.addLine(to: CGPoint(x: cx + w * 0.065, y: shoulderTop))
                    vNeck.addLine(to: CGPoint(x: cx, y: shoulderTop + h * 0.07))
                    vNeck.closeSubpath()
                    layer.fill(vNeck, with: .color(skin))
                default:
                    layer.fill(Path(roundedRect: bodyRect, cornerRadius: w * 0.14), with: .color(outfit))
                    layer.fill(Path(roundedRect: CGRect(x: cx - w * 0.07, y: shoulderTop - h * 0.01, width: w * 0.14, height: h * 0.055), cornerRadius: w * 0.03), with: .color(skin))
                }

                // Layer 3: Neck, ears, head
                layer.fill(Path(CGRect(x: cx - neckW / 2, y: h * 0.515, width: neckW, height: h * 0.145)), with: .color(skin))
                layer.fill(Path(ellipseIn: CGRect(x: cx - earOffsetX - earR, y: eyeY - earR, width: earR * 2, height: earR * 2)), with: .color(skin))
                layer.fill(Path(ellipseIn: CGRect(x: cx + earOffsetX - earR, y: eyeY - earR, width: earR * 2, height: earR * 2)), with: .color(skin))
                layer.fill(Path(ellipseIn: CGRect(x: cx - headRx, y: headY - headRy, width: headRx * 2, height: headRy * 2)), with: .color(skin))

                // Layer 4: Top hair (tucked under Cap/Hat)
                if !wearingHeadwear {
                    switch safeHair {
                    case 9:
                        layer.fill(Path(ellipseIn: CGRect(x: cx - capR * 0.92, y: hairTopY - capR * 0.85, width: capR * 1.84, height: capR * 1.5)), with: .color(hair.opacity(0.28)))
                        var crest = Path()
                        crest.move(to: CGPoint(x: cx - w * 0.07, y: hairTopY))
                        crest.addLine(to: CGPoint(x: cx - w * 0.06, y: hairTopY - capR * 1.15))
                        crest.addLine(to: CGPoint(x: cx, y: hairTopY - capR * 1.32))
                        crest.addLine(to: CGPoint(x: cx + w * 0.06, y: hairTopY - capR * 1.15))
                        crest.addLine(to: CGPoint(x: cx + w * 0.07, y: hairTopY))
                        crest.closeSubpath()
                        layer.fill(crest, with: .color(hair))
                    default:
                        var top = Path()
                        top.addArc(center: CGPoint(x: cx, y: hairTopY), radius: capR * (safeHair == 4 ? 0.94 : 1.0), startAngle: .degrees(180), endAngle: .degrees(0), clockwise: false)
                        top.closeSubpath()
                        layer.fill(top, with: .color(hair))
                        if safeHair != 4 && safeHair != 5 && safeHair != 6 {
                            let fringeW = safeHair == 8 ? headRx * 1.55 : headRx * 1.82
                            layer.fill(Path(roundedRect: CGRect(x: cx - fringeW / 2, y: hairTopY - h * 0.015, width: fringeW, height: h * 0.036), cornerRadius: w * 0.02), with: .color(hair))
                        }
                    }
                }

                // Layer 5: Eyes
                let eyeR = w * 0.018
                for x in [cx - eyeDx, cx + eyeDx] {
                    if draft.eyeStyle == 2 || (draft.eyeStyle == 3 && x > cx) {
                        var line = Path(); line.move(to: CGPoint(x: x - w * 0.028, y: eyeY)); line.addLine(to: CGPoint(x: x + w * 0.028, y: eyeY))
                        layer.stroke(line, with: .color(ink), lineWidth: max(1.2, w * 0.012))
                    } else if draft.eyeStyle == 1 {
                        var arc = Path(); arc.addArc(center: CGPoint(x: x, y: eyeY + h * 0.01), radius: w * 0.024, startAngle: .degrees(200), endAngle: .degrees(340), clockwise: false)
                        layer.stroke(arc, with: .color(ink), lineWidth: max(1.2, w * 0.012))
                    } else if draft.eyeStyle == 4 {
                        layer.stroke(Path(ellipseIn: CGRect(x: x - w * 0.026, y: eyeY - w * 0.026, width: w * 0.052, height: w * 0.052)), with: .color(ink), lineWidth: max(1.0, w * 0.01))
                        layer.fill(Path(ellipseIn: CGRect(x: x - w * 0.011, y: eyeY - w * 0.011, width: w * 0.022, height: w * 0.022)), with: .color(ink))
                    } else {
                        layer.fill(Path(ellipseIn: CGRect(x: x - eyeR, y: eyeY - eyeR, width: eyeR * 2, height: eyeR * 2)), with: .color(ink))
                    }
                }

                // Layer 6: Mouth
                switch draft.mouthStyle {
                case 1:
                    var m = Path(); m.move(to: CGPoint(x: cx - w * 0.04, y: mouthY)); m.addLine(to: CGPoint(x: cx + w * 0.04, y: mouthY))
                    layer.stroke(m, with: .color(ink), lineWidth: max(1.2, w * 0.012))
                case 2:
                    var m = Path(); m.addArc(center: CGPoint(x: cx + w * 0.01, y: mouthY - h * 0.01), radius: w * 0.036, startAngle: .degrees(0), endAngle: .degrees(100), clockwise: false)
                    layer.stroke(m, with: .color(ink), lineWidth: max(1.2, w * 0.012))
                case 3:
                    layer.fill(Path(ellipseIn: CGRect(x: cx - w * 0.028, y: mouthY - h * 0.018, width: w * 0.056, height: h * 0.038)), with: .color(ink))
                default:
                    var m = Path(); m.addArc(center: CGPoint(x: cx, y: mouthY - h * 0.014), radius: w * 0.046, startAngle: .degrees(20), endAngle: .degrees(160), clockwise: false)
                    layer.stroke(m, with: .color(ink), lineWidth: max(1.2, w * 0.012))
                }

                // Layer 7: Accessories (8 total)
                switch safeAcc {
                case 1:
                    let r = w * 0.042
                    layer.stroke(Path(ellipseIn: CGRect(x: cx - eyeDx - r, y: eyeY - r, width: r * 2, height: r * 2)), with: .color(ink), lineWidth: max(1.1, w * 0.01))
                    layer.stroke(Path(ellipseIn: CGRect(x: cx + eyeDx - r, y: eyeY - r, width: r * 2, height: r * 2)), with: .color(ink), lineWidth: max(1.1, w * 0.01))
                    var bridge = Path(); bridge.move(to: CGPoint(x: cx - eyeDx + r, y: eyeY)); bridge.addLine(to: CGPoint(x: cx + eyeDx - r, y: eyeY))
                    layer.stroke(bridge, with: .color(ink), lineWidth: max(1.1, w * 0.01))
                case 2:
                    let hpR = max(headRx + w * 0.045, capR + w * 0.02)
                    var band = Path(); band.addArc(center: CGPoint(x: cx, y: hairTopY + h * 0.02), radius: hpR, startAngle: .degrees(180), endAngle: .degrees(0), clockwise: false)
                    layer.stroke(band, with: .color(accent), lineWidth: max(2.2, w * 0.026))
                    layer.fill(Path(roundedRect: CGRect(x: cx - earOffsetX - w * 0.036, y: eyeY - h * 0.038, width: w * 0.05, height: h * 0.105), cornerRadius: w * 0.02), with: .color(accent))
                    layer.fill(Path(roundedRect: CGRect(x: cx + earOffsetX - w * 0.014, y: eyeY - h * 0.038, width: w * 0.05, height: h * 0.105), cornerRadius: w * 0.02), with: .color(accent))
                case 3:
                    let capW = capR * 2.15
                    var dome = Path(); dome.addArc(center: CGPoint(x: cx, y: hairTopY + h * 0.008), radius: capW / 2, startAngle: .degrees(180), endAngle: .degrees(0), clockwise: false); dome.closeSubpath()
                    layer.fill(dome, with: .color(accent))
                    layer.fill(Path(roundedRect: CGRect(x: cx - capW * 0.54, y: hairTopY - h * 0.012, width: capW * 1.08, height: h * 0.032), cornerRadius: w * 0.015), with: .color(accent))
                case 4:
                    let er = w * 0.017
                    layer.fill(Path(ellipseIn: CGRect(x: cx - earOffsetX - w * 0.018, y: eyeY + h * 0.04, width: er * 2, height: er * 2)), with: .color(gold))
                    layer.fill(Path(ellipseIn: CGRect(x: cx + earOffsetX - w * 0.004, y: eyeY + h * 0.04, width: er * 2, height: er * 2)), with: .color(gold))
                case 5:
                    layer.fill(Path(roundedRect: CGRect(x: cx - w * 0.125, y: mouthY - h * 0.042, width: w * 0.25, height: h * 0.092), cornerRadius: w * 0.03), with: .color(maskColor))
                case 6:
                    let scarfColor = Color(red: 0.85, green: 0.39, blue: 0.35)
                    let scarfShade = Color(red: 0.68, green: 0.27, blue: 0.24)
                    layer.fill(Path(roundedRect: CGRect(x: cx + w * 0.035, y: shoulderTop + h * 0.01, width: w * 0.072, height: h * 0.20), cornerRadius: w * 0.02), with: .color(scarfShade))
                    layer.fill(Path(roundedRect: CGRect(x: cx - shoulderW * 0.25, y: shoulderTop - h * 0.03, width: shoulderW * 0.50, height: h * 0.088), cornerRadius: w * 0.045), with: .color(scarfColor))
                case 7:
                    let hatColor = Color(red: 0.23, green: 0.21, blue: 0.26)
                    let crownW = capR * 1.92
                    let brimY = hairTopY - h * 0.005
                    layer.fill(Path(ellipseIn: CGRect(x: cx - crownW * 0.80, y: brimY - h * 0.018, width: crownW * 1.60, height: h * 0.068)), with: .color(hatColor))
                    layer.fill(Path(roundedRect: CGRect(x: cx - crownW / 2, y: brimY - h * 0.155, width: crownW, height: h * 0.165), cornerRadius: w * 0.07), with: .color(hatColor))
                    layer.fill(Path(roundedRect: CGRect(x: cx - crownW / 2, y: brimY - h * 0.036, width: crownW, height: h * 0.028), cornerRadius: 3), with: .color(gold))
                default:
                    break
                }
            }

            // Frame stroke
            let strokeColor = draft.glowColor == "none" ? Color.white.opacity(0.45) : avatarGlowSwiftColor(draft.glowColor)
            ctx.stroke(framePath, with: .color(strokeColor), lineWidth: max(1.8, w * 0.018))
            if draft.frameStyle == "double" {
                ctx.stroke(frameShapePath(shape: draft.frameShape, rect: frameRect.insetBy(dx: 4, dy: 4)), with: .color(strokeColor.opacity(0.6)), lineWidth: 1.2)
            }
        }
        .frame(width: size, height: size)
    }
}
