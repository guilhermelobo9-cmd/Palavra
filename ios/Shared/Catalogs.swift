import Foundation

struct FreeStudyDeck: Equatable {
    var name: String
    var asset: String
    var count: Int
    var description: String
}

enum FreeStudyCatalog {
    static let source = "pt-BR"
    static let target = "en-US"
    static let exams = FreeStudyDeck(name: "Inglês para provas e concursos", asset: "en-us-exams-v1", count: 120, description: "Leitura acadêmica e provas.")
    static let all: [FreeStudyDeck] = [
        exams,
        FreeStudyDeck(name: "Inglês do cotidiano", asset: "en-us-everyday-v1", count: 100, description: "Conversas, viagens, compras, casa e trabalho."),
        FreeStudyDeck(name: "Inglês — Slangs e expressões", asset: "en-us-slang-v1", count: 100, description: "Gírias, expressões idiomáticas, internet, jogos e conversas informais."),
        FreeStudyDeck(name: "Gamer English", asset: "en-us-gamer-v1", count: 20, description: "Jogos, RPG e comunicação multiplayer. · B1 (estimado)."),
        FreeStudyDeck(name: "Music English", asset: "en-us-music-v1", count: 20, description: "Música, ensaios e shows. · B1 (estimado)."),
        FreeStudyDeck(name: "Travel English", asset: "en-us-travel-v1", count: 20, description: "Aeroporto, hospedagem e transporte. · A2 (estimado)."),
        FreeStudyDeck(name: "Street English", asset: "en-us-street-v1", count: 20, description: "Inglês coloquial, com contexto de uso. · B1 (estimado)."),
        FreeStudyDeck(name: "Psychology English", asset: "en-us-psychology-v1", count: 20, description: "Psicologia e saúde mental. · B2 (estimado)."),
        FreeStudyDeck(name: "Business English", asset: "en-us-business-v1", count: 20, description: "Reuniões, projetos e trabalho. · B1 (estimado)."),
        FreeStudyDeck(name: "Cinema English", asset: "en-us-cinema-v1", count: 20, description: "Filmes, séries e produção audiovisual. · B1 (estimado)."),
        FreeStudyDeck(name: "Academic English", asset: "en-us-academic-v1", count: 20, description: "Leitura de artigos e metodologia. · B2 (estimado)."),
        FreeStudyDeck(name: "Relationship English", asset: "en-us-relationship-v1", count: 20, description: "Afetos, limites e comunicação. · B1 (estimado)."),
        FreeStudyDeck(name: "Survival English", asset: "en-us-survival-v1", count: 20, description: "Frases essenciais para pedir ajuda e se comunicar. · A1 (estimado).")
    ]
}

struct WorldDeck: Equatable {
    var name: String
    var target: String
    var asset: String
    var count: Int
}

enum WorldCatalog {
    static let source = "pt-BR"
    static let all: [WorldDeck] = [
        WorldDeck(name: "Inglês — Natural e memes", target: "en-US", asset: "world-natural-v1", count: 24),
        WorldDeck(name: "Inglês — Falsos cognatos", target: "en-US", asset: "world-false-friends-v1", count: 26),
        WorldDeck(name: "Inglês — Palavras confundíveis", target: "en-US", asset: "world-confusables-v1", count: 19),
        WorldDeck(name: "Inglês — Phrasal verbs", target: "en-US", asset: "world-phrasals-v1", count: 28),
        WorldDeck(name: "Espanhol — Primeiros passos", target: "es-ES", asset: "world-es-basic-v1", count: 20),
        WorldDeck(name: "Francês — Primeiros passos", target: "fr-FR", asset: "world-fr-basic-v1", count: 20),
        WorldDeck(name: "Alemão — Primeiros passos", target: "de-DE", asset: "world-de-basic-v1", count: 20),
        WorldDeck(name: "Italiano — Primeiros passos", target: "it-IT", asset: "world-it-basic-v1", count: 20),
        WorldDeck(name: "Japonês — Primeiros passos", target: "ja-JP", asset: "world-ja-basic-v1", count: 20),
        WorldDeck(name: "Coreano — Primeiros passos", target: "ko-KR", asset: "world-ko-basic-v1", count: 20),
        WorldDeck(name: "Inglês — Casa e objetos", target: "en-US", asset: "village-casa-v1", count: 53),
        WorldDeck(name: "Inglês — Natureza e paisagem", target: "en-US", asset: "village-natureza-v1", count: 57),
        WorldDeck(name: "Inglês — Ações e habilidades", target: "en-US", asset: "village-acoes-v1", count: 54)
    ]
}

struct PremiumProduct: Equatable, Identifiable {
    var sku: String
    var name: String
    var source: String
    var target: String
    var asset: String
    var count: Int
    var description: String
    var id: String { sku }
}

enum PremiumCatalog {
    static let products = [
        PremiumProduct(sku: "en-research-v1", name: "Inglês — pesquisa acadêmica", source: "pt-BR", target: "en-US", asset: "premium-research", count: 20, description: "Métodos, artigos científicos e interpretação de evidências."),
        PremiumProduct(sku: "es-travel-v1", name: "Espanhol — situações cotidianas", source: "pt-BR", target: "es-ES", asset: "premium-spanish", count: 20, description: "Deslocamento, serviços e conversas do dia a dia.")
    ]

    static func parse(_ product: PremiumProduct, text: String) throws -> [NewWord] {
        var lines = text.replacingOccurrences(of: "\u{FEFF}", with: "").split(whereSeparator: \.isNewline).map(String.init).filter { !$0.trimmingCharacters(in: .whitespaces).isEmpty }
        guard lines.first == "termo\ttraducao\texemplo\tclasse" else { throw PalavraError.message("Cabeçalho premium inválido.") }
        lines.removeFirst()
        var seen = Set<String>()
        let words = try lines.map { line -> NewWord in
            let cells = line.split(separator: "\t", omittingEmptySubsequences: false).map { $0.trimmingCharacters(in: .whitespaces) }
            guard cells.count == 4, cells.allSatisfy({ !$0.isEmpty }) else { throw PalavraError.message("Linha premium inválida.") }
            guard seen.insert(cells[0].lowercased()).inserted else { throw PalavraError.message("Termo premium duplicado.") }
            return NewWord(term: cells[0], translation: cells[1], example: cells[2], grammar: cells[3], tags: [])
        }
        guard words.count == product.count else { throw PalavraError.message("Baralho premium incompleto.") }
        return words
    }
}
