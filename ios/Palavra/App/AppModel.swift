import Foundation
import SwiftUI
import WidgetKit

@MainActor
final class AppModel: ObservableObject {
    @Published var preferences = Preferences()
    @Published var decks: [DeckOption] = []
    @Published var ready = false
    @Published var loading = true
    @Published var error: String?
    @Published var exposure: Word?
    @Published var exposureDeck = ""
    @Published var sessionId: Int64?
    @Published var stimulus: Stimulus?
    @Published var answer: RevealedAnswer?
    @Published var favorites: [Int64] = []
    @Published var speechMessage: String?

    let speech = SpeechPlayer()
    private var store: PalavraStore?
    private let preferencesStore = PreferencesStore(directory: PreferencesStore.directory())

    init() {
        speech.onMessage = { [weak self] message in
            Task { @MainActor in self?.speechMessage = message }
        }
    }

    var selectedDeck: DeckOption? {
        decks.first { $0.id == preferences.deckId }
    }

    func start() {
        loading = true
        error = nil
        do {
            let store = try PalavraStore(url: PalavraStore.defaultURL())
            self.store = store
            try DeckSeeder.installAll(store: store)
            preferences = preferencesStore.load()
            favorites = preferencesStore.favorites()
            decks = try store.options()
            ready = preferences.deckId != nil && decks.contains { $0.id == preferences.deckId }
            try refreshHome()
            loading = false
            Task { await NotificationScheduler.refresh(store: store, preferences: preferences) }
        } catch {
            loading = false
            self.error = error.localizedDescription
        }
    }

    func savePreferences(_ next: Preferences) {
        do {
            try preferencesStore.save(next)
            preferences = next
            ready = next.deckId != nil
            try refreshHome()
            if let store {
                Task { await NotificationScheduler.refresh(store: store, preferences: next) }
            }
        } catch {
            self.error = error.localizedDescription
        }
    }

    func selectDeck(_ id: Int64) {
        guard let deck = decks.first(where: { $0.id == id }) else { return }
        var next = preferences
        next.deckId = id
        next.source = deck.source
        next.target = deck.target
        savePreferences(next)
    }

    func refreshHome() throws {
        guard let store, let deckId = preferences.deckId, let deck = try store.deck(deckId) else {
            exposure = nil
            return
        }
        let words = try store.practiceWords(deckId: deckId, difficultOnly: false)
        if words.isEmpty {
            exposure = nil
            return
        }
        let slot = ExposurePolicy.latest(now: Date(), start: preferences.startMinutes, end: preferences.endMinutes, frequency: preferences.frequencyMinutes, limit: preferences.dailyLimit)
        let word = words[ExposurePolicy.index(slot: slot, count: words.count)]
        exposure = word
        exposureDeck = deck.name
        let importedPrivate = deck.imported || deck.premium
        AppGroup.write(WidgetSnapshot(
            deckName: deck.name,
            term: word.term,
            translation: word.translation,
            example: word.example,
            grammar: word.grammar,
            language: deck.target,
            exposureMode: preferences.exposureMode,
            showMascot: preferences.widgetMascot,
            palette: preferences.widgetPalette,
            protectedOnly: importedPrivate || !preferences.exposureMode,
            updatedAt: Date()
        ))
        WidgetCenter.shared.reloadAllTimelines()
        if let open = try store.openSession() {
            sessionId = open.id
            stimulus = try store.stimulus(sessionId: open.id)
            if let card = try store.currentCard(sessionId: open.id), card.state == .revealed {
                answer = try store.reveal(sessionId: open.id, cardId: card.id, now: Clock.nowMillis())
            } else {
                answer = nil
            }
        } else {
            sessionId = nil
            stimulus = nil
            answer = nil
        }
    }

    func beginReview() {
        guard let store, let deckId = preferences.deckId else { return }
        do {
            let now = Date()
            guard let slot = CycleSchedule.current(now: now, start: preferences.startMinutes, end: preferences.endMinutes, frequency: preferences.frequencyMinutes) else {
                error = "Fora da janela de estudo. Ajuste a rotina ou volte no horário escolhido."
                return
            }
            if let id = try store.openCycle(deckId: deckId, cycleId: slot.id, now: Clock.nowMillis(), dailyLimit: preferences.dailyLimit) {
                sessionId = id
                stimulus = try store.stimulus(sessionId: id)
                answer = nil
                error = nil
            } else if let open = try store.openSession() {
                sessionId = open.id
                stimulus = try store.stimulus(sessionId: open.id)
            } else {
                error = "Não há cartões elegíveis neste ciclo, ou o limite diário já foi atingido."
            }
        } catch {
            self.error = error.localizedDescription
        }
    }

    func revealCurrent() {
        guard let store, let sessionId, let stimulus else { return }
        do {
            answer = try store.reveal(sessionId: sessionId, cardId: stimulus.cardId, now: Clock.nowMillis())
        } catch {
            self.error = error.localizedDescription
        }
    }

    func rate(_ rating: Rating) {
        guard let store, let sessionId, let stimulus else { return }
        do {
            _ = try store.rate(sessionId: sessionId, cardId: stimulus.cardId, rating: rating, now: Clock.nowMillis(), dailyLimit: preferences.dailyLimit)
            try refreshHome()
        } catch {
            self.error = error.localizedDescription
        }
    }

    func postpone() {
        guard let store, let sessionId else { return }
        do {
            _ = try store.postpone(sessionId: sessionId, now: Clock.nowMillis())
            try refreshHome()
        } catch {
            self.error = error.localizedDescription
        }
    }

    func speakCurrentTerm() {
        guard let term = stimulus?.term ?? exposure?.term else { return }
        speech.speak(term, language: selectedDeck?.target ?? preferences.target)
    }

    func statistics() -> StudyStatistics? {
        guard let store, let deckId = preferences.deckId else { return nil }
        do {
            return StatisticsCalculator.calculate(vocabulary: try store.vocabulary(deckId: deckId), events: try store.events(deckId: deckId, now: Clock.nowMillis()), now: Clock.nowMillis())
        } catch {
            self.error = error.localizedDescription
            return nil
        }
    }

    func libraryWords() -> [Word] {
        guard let store, let deckId = preferences.deckId else { return [] }
        return (try? store.words(deckId: deckId)) ?? []
    }

    func notebook() -> [(Word, String, Int)] {
        (try? store?.notebook()) ?? []
    }

    func importCSV(name: String, source: String, target: String, data: Data) throws -> Int64 {
        guard let store else { throw PalavraError.message("Banco indisponível.") }
        if let message = ImportDeckRules.error(name: name, source: source, target: target) {
            throw PalavraError.message(message)
        }
        let words = try CsvDeckParser.parseBytes(data).map {
            NewWord(term: $0.term, translation: $0.translation, example: $0.example, grammar: nil, tags: $0.tags)
        }
        let id = try store.createDeck(
            Deck(id: 0, name: name.trimmingCharacters(in: .whitespacesAndNewlines), source: LanguageTag.canonical(source) ?? source, target: LanguageTag.canonical(target) ?? target, premium: false, imported: true),
            words: words,
            now: Clock.nowMillis()
        )
        decks = try store.options()
        return id
    }

    func unlockPremium(_ product: PremiumProduct) throws -> Int64 {
        guard let store else { throw PalavraError.message("Banco indisponível.") }
        let id = try DeckSeeder.installPremium(product, store: store)
        decks = try store.options()
        return id
    }

    func addPersonalWord(term: String, translation: String, example: String) throws {
        guard let store else { throw PalavraError.message("Banco indisponível.") }
        let name = "Minhas palavras"
        let existing = try store.decks().first { $0.name == name && $0.source == preferences.source && $0.target == preferences.target && $0.imported }
        if let existing {
            try store.db.transaction {
                try store.db.run(
                    "INSERT INTO Word (deckId, termo, traducao, exemplo, classeGramatical, tags) VALUES (?, ?, ?, ?, ?, ?)",
                    [.int(existing.id), .text(term), .text(translation), example.isEmpty ? .null : .text(example), .null, .text("[]")]
                )
                let wordId = store.db.lastInsertId()
                try store.db.run("INSERT INTO ReviewState (wordId, proximaRevisao) VALUES (?, ?)", [.int(wordId), .int(Clock.nowMillis())])
            }
        } else {
            _ = try store.createDeck(
                Deck(id: 0, name: name, source: preferences.source, target: preferences.target, premium: false, imported: true),
                words: [NewWord(term: term, translation: translation, example: example.isEmpty ? nil : example, grammar: nil, tags: [])],
                now: Clock.nowMillis()
            )
        }
        decks = try store.options()
    }

    func toggleFavorite(_ id: Int64) {
        do { favorites = try preferencesStore.toggleFavorite(id) }
        catch { self.error = error.localizedDescription }
    }

    func exportBackup() throws -> Data {
        guard let store else { throw PalavraError.message("Banco indisponível.") }
        return try store.exportBackup(preferences: preferences, favorites: favorites)
    }

    func restoreBackup(_ data: Data) throws {
        guard let store else { throw PalavraError.message("Banco indisponível.") }
        let restored = try store.restoreBackup(data)
        try preferencesStore.save(restored.0)
        try preferencesStore.saveFavorites(restored.1)
        preferences = restored.0
        favorites = restored.1
        decks = try store.options()
        ready = preferences.deckId != nil
        try refreshHome()
    }

    func practiceWords(difficultOnly: Bool) -> [Word] {
        guard let store, let deckId = preferences.deckId else { return [] }
        return (try? store.practiceWords(deckId: deckId, difficultOnly: difficultOnly)) ?? []
    }
}
