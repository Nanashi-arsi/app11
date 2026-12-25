import SwiftUI

struct AppThemePalette {
    let id: String
    let background: Color
    let surface: Color
    let surfaceVariant: Color
    let onSurface: Color
    let primary: Color
    let secondary: Color
    let error: Color
    let outline: Color
    let onPrimary: Color
    let textSecondary: Color
    let textTertiary: Color
    let isLight: Bool

    static func color(_ hex: UInt32) -> Color {
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        return Color(red: r, green: g, blue: b)
    }

    static let `default` = AppThemePalette(
        id: "DEFAULT",
        background: color(0x0F1115),
        surface: color(0x12151A),
        surfaceVariant: color(0x1B1F27),
        onSurface: color(0xF1F3F7),
        primary: color(0x82CFFF),
        secondary: color(0x5FB4E5),
        error: color(0xF28181),
        outline: color(0x8A919C),
        onPrimary: color(0x161C23),
        textSecondary: color(0xA5ADBA),
        textTertiary: color(0x8A919C),
        isLight: false
    )

    static let ocean = AppThemePalette(
        id: "OCEAN",
        background: color(0x0B141B),
        surface: color(0x0E1A21),
        surfaceVariant: color(0x142630),
        onSurface: color(0xEAF5F7),
        primary: color(0x63D7E7),
        secondary: color(0x4BB6C9),
        error: color(0xF28181),
        outline: color(0x849AA4),
        onPrimary: color(0x102027),
        textSecondary: color(0x9FB8C2),
        textTertiary: color(0x849AA4),
        isLight: false
    )

    static let sunset = AppThemePalette(
        id: "SUNSET",
        background: color(0x18131C),
        surface: color(0x1D1620),
        surfaceVariant: color(0x281F2C),
        onSurface: color(0xF7EFF3),
        primary: color(0xFF997A),
        secondary: color(0xD596CC),
        error: color(0xF28181),
        outline: color(0x9F8E9D),
        onPrimary: color(0x261B22),
        textSecondary: color(0xBDA9B9),
        textTertiary: color(0x9F8E9D),
        isLight: false
    )

    static let mono = AppThemePalette(
        id: "MONO",
        background: color(0x0D0D0E),
        surface: color(0x121213),
        surfaceVariant: color(0x1C1C1E),
        onSurface: color(0xF4F4F5),
        primary: color(0xE1E1E5),
        secondary: color(0xB5B5BC),
        error: color(0xF28181),
        outline: color(0x909095),
        onPrimary: color(0x1A1A1B),
        textSecondary: color(0xADADB3),
        textTertiary: color(0x909095),
        isLight: false
    )

    static let forest = AppThemePalette(
        id: "FOREST",
        background: color(0x101712),
        surface: color(0x131B15),
        surfaceVariant: color(0x1B2A20),
        onSurface: color(0xEBF4ED),
        primary: color(0x83CB95),
        secondary: color(0x66B37C),
        error: color(0xF28181),
        outline: color(0x899B8D),
        onPrimary: color(0x17221A),
        textSecondary: color(0xA3B8A8),
        textTertiary: color(0x899B8D),
        isLight: false
    )

    static let matrix = AppThemePalette(
        id: "MATRIX",
        background: color(0x080E0B),
        surface: color(0x0A130E),
        surfaceVariant: color(0x112019),
        onSurface: color(0xE5F5E9),
        primary: color(0x6CE69B),
        secondary: color(0x4CC67E),
        error: color(0xF28181),
        outline: color(0x7B9986),
        onPrimary: color(0x0E1B14),
        textSecondary: color(0x94B7A1),
        textTertiary: color(0x7B9986),
        isLight: false
    )

    static let amber = AppThemePalette(
        id: "AMBER",
        background: color(0x18140E),
        surface: color(0x1D1811),
        surfaceVariant: color(0x292219),
        onSurface: color(0xF7F0E4),
        primary: color(0xE9B96E),
        secondary: color(0xCFA057),
        error: color(0xF28181),
        outline: color(0xA3937C),
        onPrimary: color(0x251E14),
        textSecondary: color(0xC1AF94),
        textTertiary: color(0xA3937C),
        isLight: false
    )

    static let `super` = AppThemePalette(
        id: "SUPER",
        background: color(0xF5F5F7),
        surface: color(0xFFFFFF),
        surfaceVariant: color(0xEBEBF0),
        onSurface: color(0x1C1C1E),
        primary: color(0x0066CC),
        secondary: color(0x0056B3),
        error: color(0xC9342B),
        outline: color(0x8E8E93),
        onPrimary: color(0xFFFFFF),
        textSecondary: color(0x636366),
        textTertiary: color(0x6E6E73),
        isLight: true
    )

    static let all: [AppThemePalette] = [
        .default, .ocean, .sunset, .mono, .forest, .matrix, .amber, .super
    ]

    static func forId(_ id: String) -> AppThemePalette {
        all.first { $0.id == id } ?? .default
    }

    static func displayName(_ id: String, isRussian: Bool) -> String {
        switch id {
        case "OCEAN": return isRussian ? "Океан" : "Ocean"
        case "SUNSET": return isRussian ? "Закат" : "Sunset"
        case "MONO": return isRussian ? "Моно" : "Mono"
        case "FOREST": return isRussian ? "Лес" : "Forest"
        case "MATRIX": return isRussian ? "Матрица" : "Matrix"
        case "AMBER": return isRussian ? "Янтарь" : "Amber"
        case "SUPER": return "Super"
        default: return isRussian ? "Базовая" : "Default"
        }
    }
}
