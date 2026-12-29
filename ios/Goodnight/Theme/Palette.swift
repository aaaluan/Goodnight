import SwiftUI

struct Palette {
    let backgroundTop: Color
    let backgroundBottom: Color
    let card: Color
    let textPrimary: Color
    let textSecondary: Color
    let accent: Color
    let success: Color
    let stroke: Color

    static func of(_ scheme: ColorScheme) -> Palette {
        if scheme == .dark {
            return Palette(
                backgroundTop: Color(red: 0.09, green: 0.08, blue: 0.07),
                backgroundBottom: Color(red: 0.15, green: 0.13, blue: 0.11),
                card: Color.white.opacity(0.07),
                textPrimary: Color(red: 0.95, green: 0.92, blue: 0.88),
                textSecondary: Color(red: 0.72, green: 0.67, blue: 0.60),
                accent: Color(red: 0.87, green: 0.75, blue: 0.62),
                success: Color(red: 0.56, green: 0.78, blue: 0.62),
                stroke: Color.white.opacity(0.10)
            )
        }
        return Palette(
            backgroundTop: Color(red: 0.98, green: 0.96, blue: 0.93),
            backgroundBottom: Color(red: 0.94, green: 0.90, blue: 0.84),
            card: Color.white.opacity(0.72),
            textPrimary: Color(red: 0.23, green: 0.18, blue: 0.14),
            textSecondary: Color(red: 0.48, green: 0.42, blue: 0.36),
            accent: Color(red: 0.69, green: 0.54, blue: 0.41),
            success: Color(red: 0.36, green: 0.62, blue: 0.45),
            stroke: Color.white.opacity(0.65)
        )
    }
}

extension ThemeMode {
    var colorScheme: ColorScheme? {
        switch self {
        case .system: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }
}
