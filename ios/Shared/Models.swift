import Foundation

enum Rating: String, Codable, CaseIterable {
    case acertei = "ACERTEI"
    case quase = "QUASE"
    case errei = "ERREI"

    var title: String {
        switch self {
        case .acertei: return "Acertei"
        case .quase: return "Quase"
        case .errei: return "Errei"
        }
    }
}

enum CardState: String, Codable {
    case pending = "PENDENTE"
    case revealed = "REVELADO"
    case answered = "RESPONDIDO"
    case postponed = "ADIADO"
    case expired = "EXPIRADO"
}

struct Deck: Identifiable, Equatable {
    var id: Int64
    var name: String
    var source: String
    var target: String
    var premium: Bool
    var imported: Bool
}

struct Word: Identifiable, Equatable {
    var id: Int64
    var deckId: Int64
    var term: String
    var translation: String
    var example: String?
    var grammar: String?
    var tags: [String]
}

struct ReviewState: Equatable {
    var wordId: Int64
    var intervalDays: Int
    var ease: Double
    var nextReview: Int64
    var lastRating: Rating?
    var hits: Int
    var misses: Int
    var difficult: Bool
}

struct Session: Equatable {
    var id: Int64
    var startedAt: Int64
    var answered: Int
    var hits: Int
    var deckId: Int64
    var cycleId: String
    var endedAt: Int64?
}

struct SessionCard: Equatable {
    var id: Int64
    var sessionId: Int64
    var wordId: Int64
    var position: Int
    var revealedAt: Int64?
    var answeredAt: Int64?
    var rating: Rating?
    var state: CardState
}

struct Stimulus: Equatable {
    var cardId: Int64
    var term: String
    var example: String?
    var grammar: String?
}

struct RevealedAnswer: Equatable {
    var cardId: Int64
    var term: String
    var translation: String
}

struct NewWord: Equatable {
    var term: String
    var translation: String
    var example: String?
    var grammar: String?
    var tags: [String]
}

struct DeckOption: Identifiable, Equatable {
    var id: Int64
    var name: String
    var source: String
    var target: String
    var count: Int
    var premium: Bool
    var imported: Bool
}

struct Preferences: Equatable, Codable {
    var source: String = "pt-BR"
    var target: String = "en-US"
    var deckId: Int64? = nil
    var startMinutes: Int = 480
    var endMinutes: Int = 1320
    var frequencyMinutes: Int = 120
    var dailyLimit: Int = 12
    var automaticAudio: Bool = false
    var theme: String = "SISTEMA"
    var widgetPalette: String = "PADRAO"
    var widgetMascot: Bool = true
    var notificationsPaused: Bool = false
    var widgetQuestion: String = "SIGNIFICADO"
    var exposureMode: Bool = true

    static let themes = ["SISTEMA", "CLARO", "ESCURO", "FLORESTA", "PERGAMINHO", "CHUVA", "MEIANOITE", "OUTONO"]
    static let palettes = ["PADRAO", "FLORESTA", "PERGAMINHO", "MEIANOITE", "MINIMALISTA"]

    func validate() throws {
        guard !source.isEmpty, !target.isEmpty else { throw PalavraError.message("Informe os dois idiomas.") }
        guard LanguageTag.isValid(source), LanguageTag.isValid(target), source != target else {
            throw PalavraError.message("Escolha idiomas diferentes e válidos.")
        }
        if let deckId, deckId <= 0 { throw PalavraError.message("Baralho inválido.") }
        guard (0...1439).contains(startMinutes), (0...1439).contains(endMinutes), startMinutes != endMinutes else {
            throw PalavraError.message("O início e o fim precisam ser diferentes.")
        }
        guard (15...1440).contains(frequencyMinutes), dailyLimit > 0 else {
            throw PalavraError.message("A frequência deve estar entre 15 e 1440 minutos.")
        }
        guard Self.themes.contains(theme) else { throw PalavraError.message("Tema inválido.") }
        guard ["SIGNIFICADO", "CONTEXTO"].contains(widgetQuestion) else { throw PalavraError.message("Pergunta do widget inválida.") }
        guard Self.palettes.contains(widgetPalette) else { throw PalavraError.message("Paleta inválida.") }
    }
}

enum PalavraError: Error, LocalizedError, Equatable {
    case message(String)
    var errorDescription: String? {
        switch self {
        case .message(let text): return text
        }
    }
}

enum LanguageTag {
    static let known: [(String, String)] = [
        ("pt-BR", "Português (Brasil)"),
        ("en-US", "Inglês (EUA)"),
        ("es-ES", "Espanhol"),
        ("fr-FR", "Francês"),
        ("de-DE", "Alemão"),
        ("it-IT", "Italiano"),
        ("ja-JP", "Japonês"),
        ("ko-KR", "Coreano")
    ]

    static func name(_ tag: String) -> String {
        known.first { $0.0 == tag }?.1 ?? tag
    }

    static func isValid(_ raw: String) -> Bool {
        canonical(raw) != nil
    }

    static func canonical(_ raw: String) -> String? {
        let trimmed = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return nil }
        let locale = Locale(identifier: trimmed.replacingOccurrences(of: "_", with: "-"))
        guard let language = locale.language.languageCode?.identifier, !language.isEmpty, language != "und" else { return nil }
        if let region = locale.region?.identifier, !region.isEmpty {
            return "\(language)-\(region)"
        }
        return language
    }
}

enum Clock {
    static func nowMillis() -> Int64 {
        Int64((Date().timeIntervalSince1970 * 1000.0).rounded())
    }

    static func date(millis: Int64) -> Date {
        Date(timeIntervalSince1970: TimeInterval(millis) / 1000.0)
    }
}

enum TimeText {
    static func format(minutes: Int) -> String {
        String(format: "%02d:%02d", minutes / 60, minutes % 60)
    }

    static func parse(_ value: String) -> Int? {
        let pattern = #"^[0-9]{2}:[0-9]{2}$"#
        guard value.range(of: pattern, options: .regularExpression) != nil else { return nil }
        let hour = Int(value.prefix(2)) ?? -1
        let minute = Int(value.suffix(2)) ?? -1
        guard (0...23).contains(hour), (0...59).contains(minute) else { return nil }
        return hour * 60 + minute
    }
}
