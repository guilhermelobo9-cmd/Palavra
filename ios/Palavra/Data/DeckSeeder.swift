import Foundation

enum DeckSeeder {
    static func installAll(store: PalavraStore, bundle: Bundle = .main, now: Int64 = Clock.nowMillis()) throws {
        try install(store: store, name: FreeStudyCatalog.exams.name, source: FreeStudyCatalog.source, target: FreeStudyCatalog.target, asset: FreeStudyCatalog.exams.asset, count: FreeStudyCatalog.exams.count, premium: false, bundle: bundle, now: now)
        for spec in FreeStudyCatalog.all.dropFirst() {
            try install(store: store, name: spec.name, source: FreeStudyCatalog.source, target: FreeStudyCatalog.target, asset: spec.asset, count: spec.count, premium: false, bundle: bundle, now: now)
        }
        for spec in WorldCatalog.all {
            try install(store: store, name: spec.name, source: WorldCatalog.source, target: spec.target, asset: spec.asset, count: spec.count, premium: false, bundle: bundle, now: now)
        }
    }

    static func installPremium(_ product: PremiumProduct, store: PalavraStore, bundle: Bundle = .main, now: Int64 = Clock.nowMillis()) throws -> Int64 {
        if let existing = try store.decks().first(where: { $0.premium && !$0.imported && $0.name == product.name && $0.source == product.source && $0.target == product.target }) {
            return existing.id
        }
        let text = try load(asset: product.asset, bundle: bundle)
        let words = try PremiumCatalog.parse(product, text: text)
        return try store.createDeck(Deck(id: 0, name: product.name, source: product.source, target: product.target, premium: true, imported: false), words: words, now: now)
    }

    private static func install(store: PalavraStore, name: String, source: String, target: String, asset: String, count: Int, premium: Bool, bundle: Bundle, now: Int64) throws {
        let existing = try store.findBundled(name: name, source: source, target: target)
        if existing.count > 1 { throw PalavraError.message("Baralho embarcado duplicado; progresso preservado.") }
        if let deck = existing.first {
            guard try store.wordCount(deckId: deck.id) == count else { throw PalavraError.message("Baralho embarcado incompleto; progresso preservado.") }
            return
        }
        let words = try BundledDeckParser.parse(try load(asset: asset, bundle: bundle), expectedCount: count)
        _ = try store.createDeck(Deck(id: 0, name: name, source: source, target: target, premium: premium, imported: false), words: words, now: now)
    }

    static func load(asset: String, bundle: Bundle) throws -> String {
        let url = bundle.url(forResource: asset, withExtension: "tsv", subdirectory: "decks")
            ?? bundle.url(forResource: asset, withExtension: "tsv")
        guard let url, let text = try? String(contentsOf: url, encoding: .utf8) else {
            throw PalavraError.message("Baralho \(asset) não encontrado no aparelho.")
        }
        return text
    }
}
