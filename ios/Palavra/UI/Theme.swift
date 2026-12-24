import SwiftUI

struct PalavraTheme {
    var background: Color
    var surface: Color
    var text: Color
    var secondary: Color
    var accent: Color
    var card: Color

    static func resolve(_ theme: String, scheme: ColorScheme) -> PalavraTheme {
        switch theme {
        case "CLARO": return parchment(light: true)
        case "ESCURO": return forestDark()
        case "FLORESTA":
            return PalavraTheme(background: Color(red: 0.09, green: 0.15, blue: 0.12), surface: Color(red: 0.14, green: 0.22, blue: 0.17), text: Color(red: 0.96, green: 0.93, blue: 0.85), secondary: Color(red: 0.82, green: 0.80, blue: 0.73), accent: Color(red: 0.82, green: 0.85, blue: 0.67), card: Color(red: 0.21, green: 0.28, blue: 0.19))
        case "PERGAMINHO":
            return PalavraTheme(background: Color(red: 0.91, green: 0.87, blue: 0.77), surface: Color(red: 0.97, green: 0.94, blue: 0.87), text: Color(red: 0.20, green: 0.22, blue: 0.17), secondary: Color(red: 0.33, green: 0.36, blue: 0.29), accent: Color(red: 0.31, green: 0.36, blue: 0.22), card: Color(red: 0.93, green: 0.90, blue: 0.83))
        case "CHUVA":
            return PalavraTheme(background: Color(red: 0.15, green: 0.21, blue: 0.22), surface: Color(red: 0.22, green: 0.31, blue: 0.33), text: Color(red: 0.87, green: 0.90, blue: 0.86), secondary: Color(red: 0.75, green: 0.80, blue: 0.78), accent: Color(red: 0.65, green: 0.75, blue: 0.73), card: Color(red: 0.25, green: 0.34, blue: 0.36))
        case "MEIANOITE":
            return PalavraTheme(background: Color(red: 0.09, green: 0.12, blue: 0.19), surface: Color(red: 0.18, green: 0.22, blue: 0.31), text: Color(red: 0.89, green: 0.89, blue: 0.85), secondary: Color(red: 0.75, green: 0.76, blue: 0.80), accent: Color(red: 0.71, green: 0.76, blue: 0.87), card: Color(red: 0.22, green: 0.27, blue: 0.36))
        case "OUTONO":
            return PalavraTheme(background: Color(red: 0.22, green: 0.16, blue: 0.12), surface: Color(red: 0.38, green: 0.28, blue: 0.20), text: Color(red: 0.96, green: 0.89, blue: 0.80), secondary: Color(red: 0.86, green: 0.76, blue: 0.64), accent: Color(red: 0.82, green: 0.63, blue: 0.43), card: Color(red: 0.42, green: 0.31, blue: 0.22))
        default:
            return scheme == .dark ? forestDark() : parchment(light: true)
        }
    }

    private static func parchment(light: Bool) -> PalavraTheme {
        PalavraTheme(background: Color(red: 0.98, green: 0.96, blue: 0.92), surface: Color(red: 0.98, green: 0.96, blue: 0.92), text: Color(red: 0.20, green: 0.22, blue: 0.17), secondary: Color(red: 0.33, green: 0.36, blue: 0.29), accent: Color(red: 0.31, green: 0.36, blue: 0.22), card: Color(red: 0.93, green: 0.90, blue: 0.83))
    }

    private static func forestDark() -> PalavraTheme {
        PalavraTheme(background: Color(red: 0.11, green: 0.15, blue: 0.12), surface: Color(red: 0.14, green: 0.18, blue: 0.15), text: Color(red: 0.96, green: 0.93, blue: 0.85), secondary: Color(red: 0.82, green: 0.80, blue: 0.73), accent: Color(red: 0.82, green: 0.85, blue: 0.67), card: Color(red: 0.20, green: 0.25, blue: 0.21))
    }
}

struct PalavraBackground: ViewModifier {
    var theme: PalavraTheme
    func body(content: Content) -> some View {
        content
            .foregroundStyle(theme.text)
            .background(theme.background.ignoresSafeArea())
    }
}
