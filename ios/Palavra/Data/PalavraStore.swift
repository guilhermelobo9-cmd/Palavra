import Foundation

final class PalavraStore {
    let db: SQLiteStore

    init(url: URL) throws {
        db = try SQLiteStore(url: url)
    }

    static func defaultURL() -> URL {
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first!
        return base.appendingPathComponent("Palavra/palavra.sqlite")
    }

    func decks() throws -> [Deck] {
        try db.query("SELECT * FROM Deck ORDER BY id").map(Self.deck)
    }

    func deck(_ id: Int64) throws -> Deck? {
        try db.query("SELECT * FROM Deck WHERE id = ?", [.int(id)]).first.map(Self.deck)
    }

    func findBundled(name: String, source: String, target: String) throws -> [Deck] {
        try db.query(
            "SELECT * FROM Deck WHERE nome = ? AND idiomaOrigem = ? AND idiomaDestino = ? AND isPremium = 0 AND isImportado = 0",
            [.text(name), .text(source), .text(target)]
        ).map(Self.deck)
    }

    func wordCount(deckId: Int64) throws -> Int {
        Int(try db.query("SELECT COUNT(*) AS n FROM Word WHERE deckId = ?", [.int(deckId)]).first?["n"]?.int ?? 0)
    }

    func options() throws -> [DeckOption] {
        try decks().map { deck in
            DeckOption(id: deck.id, name: deck.name, source: deck.source, target: deck.target, count: try wordCount(deckId: deck.id), premium: deck.premium, imported: deck.imported)
        }
    }

    func practiceWords(deckId: Int64, difficultOnly: Bool) throws -> [Word] {
        try db.query(
            """
            SELECT w.* FROM Word w JOIN ReviewState r ON r.wordId = w.id
            WHERE w.deckId = ? AND (? = 0 OR r.isDificil = 1) ORDER BY w.id
            """,
            [.int(deckId), .int(difficultOnly ? 1 : 0)]
        ).map(Self.word)
    }

    func words(deckId: Int64) throws -> [Word] {
        try db.query("SELECT * FROM Word WHERE deckId = ? ORDER BY id", [.int(deckId)]).map(Self.word)
    }

    func createDeck(_ deck: Deck, words: [NewWord], now: Int64) throws -> Int64 {
        try db.transaction {
            guard deck.id == 0, !deck.name.isEmpty, deck.source != deck.target, !words.isEmpty else {
                throw PalavraError.message("Baralho inválido.")
            }
            try db.run(
                "INSERT INTO Deck (nome, idiomaOrigem, idiomaDestino, isPremium, isImportado) VALUES (?, ?, ?, ?, ?)",
                [.text(deck.name), .text(deck.source), .text(deck.target), .int(deck.premium ? 1 : 0), .int(deck.imported ? 1 : 0)]
            )
            let deckId = db.lastInsertId()
            for word in words {
                try db.run(
                    "INSERT INTO Word (deckId, termo, traducao, exemplo, classeGramatical, tags) VALUES (?, ?, ?, ?, ?, ?)",
                    [.int(deckId), .text(word.term.trimmingCharacters(in: .whitespacesAndNewlines)), .text(word.translation.trimmingCharacters(in: .whitespacesAndNewlines)), word.example.map(SQLValue.text) ?? .null, word.grammar.map(SQLValue.text) ?? .null, .text(Self.encodeTags(word.tags))]
                )
                let wordId = db.lastInsertId()
                try db.run("INSERT INTO ReviewState (wordId, proximaRevisao) VALUES (?, ?)", [.int(wordId), .int(now)])
            }
            return deckId
        }
    }

    func openCycle(deckId: Int64, cycleId: String, now: Int64, dailyLimit: Int, calendar: Calendar = .current) throws -> Int64? {
        try db.transaction {
            guard !cycleId.isEmpty, dailyLimit > 0, try deck(deckId) != nil else { throw PalavraError.message("Ciclo inválido.") }
            if let existing = try session(cycleId: cycleId) {
                return existing.endedAt == nil && existing.deckId == deckId ? existing.id : nil
            }
            if let latest = try db.query("SELECT MAX(iniciadaEm) AS t FROM Session").first?["t"], !latest.isNull, latest.int > now {
                return nil
            }
            for open in try db.query("SELECT id FROM Session WHERE encerradaEm IS NULL") {
                let id = open["id"]!.int
                try db.run("UPDATE SessionCard SET estado = 'EXPIRADO' WHERE sessionId = ? AND estado IN ('PENDENTE','REVELADO')", [.int(id)])
                try db.run("UPDATE Session SET encerradaEm = ? WHERE id = ?", [.int(now), .int(id)])
            }
            let bounds = Self.dayBounds(now: now, calendar: calendar)
            let done = try answeredCount(from: bounds.0, until: bounds.1)
            let remaining = min(3, max(0, dailyLimit - done))
            let ids = remaining > 0 ? try dueIds(deckId: deckId, now: now, limit: remaining) : []
            try db.run(
                "INSERT INTO Session (iniciadaEm, deckId, cicloId, encerradaEm) VALUES (?, ?, ?, ?)",
                [.int(now), .int(deckId), .text(cycleId), ids.isEmpty ? .int(now) : .null]
            )
            let sessionId = db.lastInsertId()
            if ids.isEmpty { return nil }
            for (index, wordId) in ids.enumerated() {
                try db.run("INSERT INTO SessionCard (sessionId, wordId, posicao) VALUES (?, ?, ?)", [.int(sessionId), .int(wordId), .int(Int64(index))])
            }
            return sessionId
        }
    }

    func openSession() throws -> Session? {
        try db.query("SELECT * FROM Session WHERE encerradaEm IS NULL ORDER BY id DESC LIMIT 1").first.map(Self.session)
    }

    func stimulus(sessionId: Int64) throws -> Stimulus? {
        try db.query(
            """
            SELECT c.id AS cardId, w.termo, w.exemplo, w.classeGramatical FROM SessionCard c
            JOIN Word w ON w.id = c.wordId JOIN Session s ON s.id = c.sessionId
            WHERE s.id = ? AND s.encerradaEm IS NULL AND c.estado IN ('PENDENTE','REVELADO')
            ORDER BY c.posicao LIMIT 1
            """,
            [.int(sessionId)]
        ).first.map {
            Stimulus(cardId: $0["cardId"]!.int, term: $0["termo"]!.text ?? "", example: $0["exemplo"]?.text, grammar: $0["classeGramatical"]?.text)
        }
    }

    func currentCard(sessionId: Int64) throws -> SessionCard? {
        try db.query(
            "SELECT * FROM SessionCard WHERE sessionId = ? AND estado IN ('PENDENTE','REVELADO') ORDER BY posicao LIMIT 1",
            [.int(sessionId)]
        ).first.map(Self.card)
    }

    func reveal(sessionId: Int64, cardId: Int64, now: Int64) throws -> RevealedAnswer? {
        try db.transaction {
            guard let session = try session(id: sessionId), session.endedAt == nil, now >= session.startedAt else { return nil }
            guard let card = try currentCard(sessionId: sessionId), card.id == cardId else { return nil }
            if card.state == .pending {
                try db.run("UPDATE SessionCard SET estado = 'REVELADO', reveladoEm = ? WHERE id = ? AND estado = 'PENDENTE'", [.int(now), .int(cardId)])
            }
            return try answer(cardId: cardId)
        }
    }

    func rate(sessionId: Int64, cardId: Int64, rating: Rating, now: Int64, dailyLimit: Int, calendar: Calendar = .current) throws -> Bool {
        try db.transaction {
            guard let session = try session(id: sessionId), session.endedAt == nil, session.answered < 3 else { return false }
            guard let card = try currentCard(sessionId: sessionId), card.id == cardId, card.state == .revealed, let revealed = card.revealedAt, now >= revealed else { return false }
            let bounds = Self.dayBounds(now: now, calendar: calendar)
            if try answeredCount(from: bounds.0, until: bounds.1) >= dailyLimit {
                try db.run("UPDATE SessionCard SET estado = 'EXPIRADO' WHERE sessionId = ? AND estado IN ('PENDENTE','REVELADO')", [.int(sessionId)])
                try db.run("UPDATE Session SET encerradaEm = ? WHERE id = ?", [.int(now), .int(sessionId)])
                return false
            }
            guard let current = try review(wordId: card.wordId) else { throw PalavraError.message("Estado ausente.") }
            let updated = try SimplifiedSM2.next(current, rating: rating, now: now)
            try db.run(
                "UPDATE SessionCard SET estado = 'RESPONDIDO', respondidoEm = ?, avaliacao = ? WHERE id = ? AND estado = 'REVELADO'",
                [.int(now), .text(rating.rawValue), .int(cardId)]
            )
            try db.run(
                """
                UPDATE ReviewState SET intervaloDias = ?, proximaRevisao = ?, ultimaAvaliacao = ?, contadorAcertos = ?, contadorErros = ?, isDificil = ?
                WHERE wordId = ?
                """,
                [.int(Int64(updated.intervalDays)), .int(updated.nextReview), .text(rating.rawValue), .int(Int64(updated.hits)), .int(Int64(updated.misses)), .int(updated.difficult ? 1 : 0), .int(updated.wordId)]
            )
            try db.run(
                "UPDATE Session SET cartoesRespondidos = cartoesRespondidos + 1, acertos = acertos + ? WHERE id = ?",
                [.int(rating == .acertei ? 1 : 0), .int(sessionId)]
            )
            if try currentCard(sessionId: sessionId) == nil {
                try db.run("UPDATE Session SET encerradaEm = ? WHERE id = ?", [.int(now), .int(sessionId)])
            }
            return true
        }
    }

    func postpone(sessionId: Int64, now: Int64) throws -> Bool {
        try db.transaction {
            guard let session = try session(id: sessionId), session.endedAt == nil, now >= session.startedAt else { return false }
            try db.run("UPDATE SessionCard SET estado = 'ADIADO' WHERE sessionId = ? AND estado IN ('PENDENTE','REVELADO')", [.int(sessionId)])
            try db.run("UPDATE Session SET encerradaEm = ? WHERE id = ?", [.int(now), .int(sessionId)])
            return true
        }
    }

    func vocabulary(deckId: Int64) throws -> VocabularyTotals {
        let row = try db.query(
            """
            SELECT COALESCE(SUM(CASE WHEN r.intervaloDias < 120 THEN 1 ELSE 0 END), 0) AS aprendendo,
                   COALESCE(SUM(CASE WHEN r.intervaloDias >= 120 THEN 1 ELSE 0 END), 0) AS dominadas,
                   COALESCE(SUM(CASE WHEN r.intervaloDias = 0 THEN 1 ELSE 0 END), 0) AS novas
            FROM ReviewState r JOIN Word w ON w.id = r.wordId WHERE w.deckId = ?
            """,
            [.int(deckId)]
        ).first
        return VocabularyTotals(learning: Int(row?["aprendendo"]?.int ?? 0), mastered: Int(row?["dominadas"]?.int ?? 0), newWords: Int(row?["novas"]?.int ?? 0))
    }

    func events(deckId: Int64, now: Int64) throws -> [ReviewEvent] {
        try db.query(
            """
            SELECT c.respondidoEm AS timestamp, c.avaliacao AS rating FROM SessionCard c
            JOIN Session s ON s.id = c.sessionId JOIN Word w ON w.id = c.wordId
            WHERE s.deckId = ? AND w.deckId = ? AND c.estado = 'RESPONDIDO'
            AND c.respondidoEm IS NOT NULL AND c.respondidoEm <= ?
            AND c.avaliacao IN ('ACERTEI', 'QUASE', 'ERREI')
            ORDER BY c.respondidoEm DESC
            """,
            [.int(deckId), .int(deckId), .int(now)]
        ).map { ReviewEvent(timestamp: $0["timestamp"]!.int, rating: $0["rating"]?.text ?? "") }
    }

    func notebook() throws -> [(Word, String, Int)] {
        try db.query(
            """
            SELECT w.*, d.nome AS deckName, r.contadorErros AS mistakes
            FROM Word w JOIN Deck d ON d.id = w.deckId JOIN ReviewState r ON r.wordId = w.id
            ORDER BY r.contadorErros DESC, w.id LIMIT 80
            """
        ).map { (Self.word($0), $0["deckName"]?.text ?? "", Int($0["mistakes"]?.int ?? 0)) }
    }

    func exportBackup(preferences: Preferences, favorites: [Int64]) throws -> Data {
        let decks = try db.query("SELECT * FROM Deck ORDER BY id")
        let words = try db.query("SELECT * FROM Word ORDER BY id")
        let states = try db.query("SELECT * FROM ReviewState ORDER BY wordId")
        let sessions = try db.query("SELECT * FROM Session ORDER BY id")
        let cards = try db.query("SELECT * FROM SessionCard ORDER BY id")
        let payload: [String: Any] = [
            "format": "palavra-logical-backup",
            "version": 1,
            "databaseSchema": 1,
            "tables": [
                "Deck": decks.map(Self.jsonDeck),
                "Word": words.map(Self.jsonWord),
                "ReviewState": states.map(Self.jsonState),
                "Session": sessions.map(Self.jsonSession),
                "SessionCard": cards.map(Self.jsonCard)
            ],
            "preferences": [
                "idiomaOrigem": preferences.source,
                "idiomaDestino": preferences.target,
                "deckId": preferences.deckId as Any? ?? NSNull(),
                "inicioMinutos": preferences.startMinutes,
                "fimMinutos": preferences.endMinutes,
                "frequenciaMinutos": preferences.frequencyMinutes,
                "limiteDiario": preferences.dailyLimit,
                "audioAutomatico": preferences.automaticAudio,
                "tema": preferences.theme,
                "widgetPalette": preferences.widgetPalette,
                "widgetMascot": preferences.widgetMascot,
                "notificationsPaused": preferences.notificationsPaused,
                "widgetQuestion": preferences.widgetQuestion,
                "exposureMode": preferences.exposureMode
            ],
            "favorites": favorites
        ]
        return try JSONSerialization.data(withJSONObject: payload, options: [.prettyPrinted, .sortedKeys])
    }

    func restoreBackup(_ data: Data) throws -> (Preferences, [Int64]) {
        guard data.count <= 32 * 1024 * 1024 else { throw PalavraError.message("Backup maior que 32 MB.") }
        guard let root = try JSONSerialization.jsonObject(with: data) as? [String: Any],
              root["format"] as? String == "palavra-logical-backup",
              (root["version"] as? Int) == 1,
              (root["databaseSchema"] as? Int) == 1,
              let tables = root["tables"] as? [String: Any],
              let prefsObject = root["preferences"] as? [String: Any] else {
            throw PalavraError.message("Formato ou versão de backup não suportados.")
        }
        let preferences = try Self.preferences(from: prefsObject)
        let favorites = (root["favorites"] as? [Any] ?? []).compactMap { Self.int64($0) }
        try db.transaction {
            try db.exec("DELETE FROM SessionCard; DELETE FROM Session; DELETE FROM ReviewState; DELETE FROM Word; DELETE FROM Deck;")
            for row in tables["Deck"] as? [[String: Any]] ?? [] {
                try db.run(
                    "INSERT INTO Deck (id, nome, idiomaOrigem, idiomaDestino, isPremium, isImportado) VALUES (?, ?, ?, ?, ?, ?)",
                    [.int(Self.int64(row["id"]) ?? 0), .text(row["nome"] as? String ?? ""), .text(row["idiomaOrigem"] as? String ?? ""), .text(row["idiomaDestino"] as? String ?? ""), .int(Self.flag(row["isPremium"])), .int(Self.flag(row["isImportado"]))]
                )
            }
            for row in tables["Word"] as? [[String: Any]] ?? [] {
                let tags = row["tags"] as? String ?? "[]"
                try db.run(
                    "INSERT INTO Word (id, deckId, termo, traducao, exemplo, classeGramatical, tags) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    [.int(Self.int64(row["id"]) ?? 0), .int(Self.int64(row["deckId"]) ?? 0), .text(row["termo"] as? String ?? ""), .text(row["traducao"] as? String ?? ""), (row["exemplo"] as? String).map(SQLValue.text) ?? .null, (row["classeGramatical"] as? String).map(SQLValue.text) ?? .null, .text(tags)]
                )
            }
            for row in tables["ReviewState"] as? [[String: Any]] ?? [] {
                try db.run(
                    "INSERT INTO ReviewState (wordId, intervaloDias, fatorFacilidade, proximaRevisao, ultimaAvaliacao, contadorAcertos, contadorErros, isDificil) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    [.int(Self.int64(row["wordId"]) ?? 0), .int(Self.int64(row["intervaloDias"]) ?? 0), .double((row["fatorFacilidade"] as? NSNumber)?.doubleValue ?? 2.5), .int(Self.int64(row["proximaRevisao"]) ?? 0), (row["ultimaAvaliacao"] as? String).map(SQLValue.text) ?? .null, .int(Self.int64(row["contadorAcertos"]) ?? 0), .int(Self.int64(row["contadorErros"]) ?? 0), .int(Self.flag(row["isDificil"]))]
                )
            }
            for row in tables["Session"] as? [[String: Any]] ?? [] {
                try db.run(
                    "INSERT INTO Session (id, iniciadaEm, cartoesRespondidos, acertos, deckId, cicloId, encerradaEm) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    [.int(Self.int64(row["id"]) ?? 0), .int(Self.int64(row["iniciadaEm"]) ?? 0), .int(Self.int64(row["cartoesRespondidos"]) ?? 0), .int(Self.int64(row["acertos"]) ?? 0), .int(Self.int64(row["deckId"]) ?? 0), .text(row["cicloId"] as? String ?? ""), Self.int64(row["encerradaEm"]).map(SQLValue.int) ?? .null]
                )
            }
            for row in tables["SessionCard"] as? [[String: Any]] ?? [] {
                try db.run(
                    "INSERT INTO SessionCard (id, sessionId, wordId, posicao, reveladoEm, respondidoEm, avaliacao, estado) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    [.int(Self.int64(row["id"]) ?? 0), .int(Self.int64(row["sessionId"]) ?? 0), .int(Self.int64(row["wordId"]) ?? 0), .int(Self.int64(row["posicao"]) ?? 0), Self.int64(row["reveladoEm"]).map(SQLValue.int) ?? .null, Self.int64(row["respondidoEm"]).map(SQLValue.int) ?? .null, (row["avaliacao"] as? String).map(SQLValue.text) ?? .null, .text(row["estado"] as? String ?? "PENDENTE")]
                )
            }
        }
        return (preferences, favorites)
    }

    private func dueIds(deckId: Int64, now: Int64, limit: Int) throws -> [Int64] {
        try db.query(
            """
            SELECT r.wordId FROM ReviewState r JOIN Word w ON w.id = r.wordId
            WHERE w.deckId = ? AND r.proximaRevisao <= ?
            ORDER BY r.isDificil DESC, r.proximaRevisao ASC, r.wordId ASC LIMIT ?
            """,
            [.int(deckId), .int(now), .int(Int64(limit))]
        ).map { $0["wordId"]!.int }
    }

    private func answeredCount(from: Int64, until: Int64) throws -> Int {
        Int(try db.query(
            "SELECT COUNT(*) AS n FROM SessionCard WHERE estado = 'RESPONDIDO' AND respondidoEm >= ? AND respondidoEm < ?",
            [.int(from), .int(until)]
        ).first?["n"]?.int ?? 0)
    }

    private func session(id: Int64) throws -> Session? {
        try db.query("SELECT * FROM Session WHERE id = ?", [.int(id)]).first.map(Self.session)
    }

    private func session(cycleId: String) throws -> Session? {
        try db.query("SELECT * FROM Session WHERE cicloId = ?", [.text(cycleId)]).first.map(Self.session)
    }

    private func review(wordId: Int64) throws -> ReviewState? {
        try db.query("SELECT * FROM ReviewState WHERE wordId = ?", [.int(wordId)]).first.map(Self.state)
    }

    private func answer(cardId: Int64) throws -> RevealedAnswer? {
        try db.query(
            """
            SELECT c.id AS cardId, w.termo, w.traducao FROM SessionCard c
            JOIN Word w ON w.id = c.wordId JOIN Session s ON s.id = c.sessionId
            WHERE c.id = ? AND c.estado = 'REVELADO' AND c.reveladoEm IS NOT NULL AND s.encerradaEm IS NULL
            """,
            [.int(cardId)]
        ).first.map { RevealedAnswer(cardId: $0["cardId"]!.int, term: $0["termo"]!.text ?? "", translation: $0["traducao"]!.text ?? "") }
    }

    static func dayBounds(now: Int64, calendar: Calendar) -> (Int64, Int64) {
        let date = Clock.date(millis: now)
        let start = calendar.startOfDay(for: date)
        let end = calendar.date(byAdding: .day, value: 1, to: start)!
        return (Int64(start.timeIntervalSince1970 * 1000), Int64(end.timeIntervalSince1970 * 1000))
    }

    private static func deck(_ row: [String: SQLValue]) -> Deck {
        Deck(id: row["id"]!.int, name: row["nome"]?.text ?? "", source: row["idiomaOrigem"]?.text ?? "", target: row["idiomaDestino"]?.text ?? "", premium: row["isPremium"]?.int == 1, imported: row["isImportado"]?.int == 1)
    }

    private static func word(_ row: [String: SQLValue]) -> Word {
        Word(id: row["id"]!.int, deckId: row["deckId"]!.int, term: row["termo"]?.text ?? "", translation: row["traducao"]?.text ?? "", example: row["exemplo"]?.text, grammar: row["classeGramatical"]?.text, tags: decodeTags(row["tags"]?.text ?? "[]"))
    }

    private static func state(_ row: [String: SQLValue]) -> ReviewState {
        ReviewState(wordId: row["wordId"]!.int, intervalDays: Int(row["intervaloDias"]?.int ?? 0), ease: row["fatorFacilidade"]?.double ?? 2.5, nextReview: row["proximaRevisao"]?.int ?? 0, lastRating: row["ultimaAvaliacao"]?.text.flatMap(Rating.init(rawValue:)), hits: Int(row["contadorAcertos"]?.int ?? 0), misses: Int(row["contadorErros"]?.int ?? 0), difficult: row["isDificil"]?.int == 1)
    }

    private static func session(_ row: [String: SQLValue]) -> Session {
        Session(id: row["id"]!.int, startedAt: row["iniciadaEm"]!.int, answered: Int(row["cartoesRespondidos"]?.int ?? 0), hits: Int(row["acertos"]?.int ?? 0), deckId: row["deckId"]!.int, cycleId: row["cicloId"]?.text ?? "", endedAt: row["encerradaEm"]?.isNull == false ? row["encerradaEm"]?.int : nil)
    }

    private static func card(_ row: [String: SQLValue]) -> SessionCard {
        SessionCard(id: row["id"]!.int, sessionId: row["sessionId"]!.int, wordId: row["wordId"]!.int, position: Int(row["posicao"]?.int ?? 0), revealedAt: row["reveladoEm"]?.isNull == false ? row["reveladoEm"]?.int : nil, answeredAt: row["respondidoEm"]?.isNull == false ? row["respondidoEm"]?.int : nil, rating: row["avaliacao"]?.text.flatMap(Rating.init(rawValue:)), state: CardState(rawValue: row["estado"]?.text ?? "") ?? .pending)
    }

    private static func encodeTags(_ tags: [String]) -> String {
        let data = try? JSONSerialization.data(withJSONObject: tags)
        return data.flatMap { String(data: $0, encoding: .utf8) } ?? "[]"
    }

    private static func decodeTags(_ text: String) -> [String] {
        guard let data = text.data(using: .utf8), let tags = try? JSONSerialization.jsonObject(with: data) as? [String] else { return [] }
        return tags
    }

    private static func jsonDeck(_ row: [String: SQLValue]) -> [String: Any] {
        ["id": row["id"]!.int, "nome": row["nome"]?.text ?? "", "idiomaOrigem": row["idiomaOrigem"]?.text ?? "", "idiomaDestino": row["idiomaDestino"]?.text ?? "", "isPremium": row["isPremium"]?.int ?? 0, "isImportado": row["isImportado"]?.int ?? 0]
    }

    private static func jsonWord(_ row: [String: SQLValue]) -> [String: Any] {
        ["id": row["id"]!.int, "deckId": row["deckId"]!.int, "termo": row["termo"]?.text ?? "", "traducao": row["traducao"]?.text ?? "", "exemplo": row["exemplo"]?.text as Any? ?? NSNull(), "classeGramatical": row["classeGramatical"]?.text as Any? ?? NSNull(), "tags": row["tags"]?.text ?? "[]"]
    }

    private static func jsonState(_ row: [String: SQLValue]) -> [String: Any] {
        ["wordId": row["wordId"]!.int, "intervaloDias": row["intervaloDias"]?.int ?? 0, "fatorFacilidade": row["fatorFacilidade"]?.double ?? 2.5, "proximaRevisao": row["proximaRevisao"]?.int ?? 0, "ultimaAvaliacao": row["ultimaAvaliacao"]?.text as Any? ?? NSNull(), "contadorAcertos": row["contadorAcertos"]?.int ?? 0, "contadorErros": row["contadorErros"]?.int ?? 0, "isDificil": row["isDificil"]?.int ?? 0]
    }

    private static func jsonSession(_ row: [String: SQLValue]) -> [String: Any] {
        ["id": row["id"]!.int, "iniciadaEm": row["iniciadaEm"]!.int, "cartoesRespondidos": row["cartoesRespondidos"]?.int ?? 0, "acertos": row["acertos"]?.int ?? 0, "deckId": row["deckId"]!.int, "cicloId": row["cicloId"]?.text ?? "", "encerradaEm": row["encerradaEm"]?.isNull == false ? row["encerradaEm"]!.int : NSNull()]
    }

    private static func jsonCard(_ row: [String: SQLValue]) -> [String: Any] {
        ["id": row["id"]!.int, "sessionId": row["sessionId"]!.int, "wordId": row["wordId"]!.int, "posicao": row["posicao"]?.int ?? 0, "reveladoEm": row["reveladoEm"]?.isNull == false ? row["reveladoEm"]!.int : NSNull(), "respondidoEm": row["respondidoEm"]?.isNull == false ? row["respondidoEm"]!.int : NSNull(), "avaliacao": row["avaliacao"]?.text as Any? ?? NSNull(), "estado": row["estado"]?.text ?? "PENDENTE"]
    }

    private static func preferences(from object: [String: Any]) throws -> Preferences {
        var preferences = Preferences()
        preferences.source = object["idiomaOrigem"] as? String ?? "pt-BR"
        preferences.target = object["idiomaDestino"] as? String ?? "en-US"
        preferences.deckId = int64(object["deckId"])
        preferences.startMinutes = Int(int64(object["inicioMinutos"]) ?? 480)
        preferences.endMinutes = Int(int64(object["fimMinutos"]) ?? 1320)
        preferences.frequencyMinutes = Int(int64(object["frequenciaMinutos"]) ?? 120)
        preferences.dailyLimit = Int(int64(object["limiteDiario"]) ?? 12)
        preferences.automaticAudio = object["audioAutomatico"] as? Bool ?? false
        preferences.theme = object["tema"] as? String ?? "SISTEMA"
        preferences.widgetPalette = object["widgetPalette"] as? String ?? "PADRAO"
        preferences.widgetMascot = object["widgetMascot"] as? Bool ?? true
        preferences.notificationsPaused = object["notificationsPaused"] as? Bool ?? false
        preferences.widgetQuestion = object["widgetQuestion"] as? String ?? "SIGNIFICADO"
        preferences.exposureMode = object["exposureMode"] as? Bool ?? true
        try preferences.validate()
        return preferences
    }

    private static func int64(_ value: Any?) -> Int64? {
        if value is NSNull || value == nil { return nil }
        if let number = value as? NSNumber { return number.int64Value }
        if let number = value as? Int { return Int64(number) }
        if let number = value as? Int64 { return number }
        return nil
    }

    private static func flag(_ value: Any?) -> Int64 {
        if let number = int64(value) { return number == 0 ? 0 : 1 }
        if let flag = value as? Bool { return flag ? 1 : 0 }
        return 0
    }
}
