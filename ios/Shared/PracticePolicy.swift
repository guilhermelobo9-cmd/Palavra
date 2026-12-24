import Foundation

enum PracticeMode: String, CaseIterable, Identifiable {
    case meaning = "Significado"
    case reverse = "Tradução inversa"
    case writing = "Escrita"
    case context = "Completar frase"
    case listen = "Escuta"
    var id: String { rawValue }
}

enum PracticePolicy {
    static func blank(term: String, example: String?) -> String? {
        guard !term.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty, let example, !example.isEmpty else { return nil }
        let escaped = NSRegularExpression.escapedPattern(for: term)
        let pattern = "(?<![\\p{L}\\p{N}])\(escaped)(?![\\p{L}\\p{N}])"
        guard let regex = try? NSRegularExpression(pattern: pattern, options: [.caseInsensitive]) else { return nil }
        let range = NSRange(example.startIndex..<example.endIndex, in: example)
        guard regex.firstMatch(in: example, options: [], range: range) != nil else { return nil }
        let masked = regex.stringByReplacingMatches(in: example, options: [], range: range, withTemplate: "_____")
        if masked.range(of: term, options: [.caseInsensitive, .diacriticInsensitive]) != nil { return nil }
        return masked
    }

    static func feedback(_ rating: String) -> String {
        switch rating {
        case "Acertei": return "Muito bem! Uma palavra de cada vez."
        case "Quase": return "Você está chegando lá."
        default: return "Errar também é aprender."
        }
    }
}
