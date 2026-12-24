import Foundation
import SQLite3

final class SQLiteStore {
    private var db: OpaquePointer?
    let url: URL

    init(url: URL) throws {
        self.url = url
        try FileManager.default.createDirectory(at: url.deletingLastPathComponent(), withIntermediateDirectories: true)
        if sqlite3_open_v2(url.path, &db, SQLITE_OPEN_CREATE | SQLITE_OPEN_READWRITE | SQLITE_OPEN_FULLMUTEX, nil) != SQLITE_OK {
            throw PalavraError.message("Não foi possível abrir o banco local.")
        }
        try exec("PRAGMA foreign_keys = ON;")
        try migrate()
    }

    deinit { sqlite3_close(db) }

    func transaction<T>(_ body: () throws -> T) throws -> T {
        try exec("BEGIN IMMEDIATE;")
        do {
            let value = try body()
            try exec("COMMIT;")
            return value
        } catch {
            try? exec("ROLLBACK;")
            throw error
        }
    }

    func exec(_ sql: String) throws {
        var error: UnsafeMutablePointer<CChar>?
        if sqlite3_exec(db, sql, nil, nil, &error) != SQLITE_OK {
            let message = error.map { String(cString: $0) } ?? "erro SQLite"
            sqlite3_free(error)
            throw PalavraError.message(message)
        }
    }

    func run(_ sql: String, _ values: [SQLValue] = []) throws {
        let statement = try prepare(sql, values)
        defer { sqlite3_finalize(statement) }
        let code = sqlite3_step(statement)
        guard code == SQLITE_DONE || code == SQLITE_ROW else { throw lastError() }
    }

    func query(_ sql: String, _ values: [SQLValue] = []) throws -> [[String: SQLValue]] {
        let statement = try prepare(sql, values)
        defer { sqlite3_finalize(statement) }
        var rows: [[String: SQLValue]] = []
        while sqlite3_step(statement) == SQLITE_ROW {
            var row: [String: SQLValue] = [:]
            for index in 0..<sqlite3_column_count(statement) {
                let name = String(cString: sqlite3_column_name(statement, index))
                row[name] = column(statement, index)
            }
            rows.append(row)
        }
        return rows
    }

    func lastInsertId() -> Int64 { sqlite3_last_insert_rowid(db) }

    private func migrate() throws {
        try exec("""
        CREATE TABLE IF NOT EXISTS Deck (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          nome TEXT NOT NULL,
          idiomaOrigem TEXT NOT NULL,
          idiomaDestino TEXT NOT NULL,
          isPremium INTEGER NOT NULL DEFAULT 0,
          isImportado INTEGER NOT NULL DEFAULT 0
        );
        CREATE TABLE IF NOT EXISTS Word (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          deckId INTEGER NOT NULL REFERENCES Deck(id),
          termo TEXT NOT NULL,
          traducao TEXT NOT NULL,
          exemplo TEXT,
          classeGramatical TEXT,
          tags TEXT NOT NULL DEFAULT '[]'
        );
        CREATE INDEX IF NOT EXISTS idx_word_deck ON Word(deckId);
        CREATE TABLE IF NOT EXISTS ReviewState (
          wordId INTEGER PRIMARY KEY REFERENCES Word(id) ON DELETE CASCADE,
          intervaloDias INTEGER NOT NULL DEFAULT 0,
          fatorFacilidade REAL NOT NULL DEFAULT 2.5,
          proximaRevisao INTEGER NOT NULL,
          ultimaAvaliacao TEXT,
          contadorAcertos INTEGER NOT NULL DEFAULT 0,
          contadorErros INTEGER NOT NULL DEFAULT 0,
          isDificil INTEGER NOT NULL DEFAULT 0
        );
        CREATE INDEX IF NOT EXISTS idx_review_next ON ReviewState(proximaRevisao);
        CREATE TABLE IF NOT EXISTS Session (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          iniciadaEm INTEGER NOT NULL,
          cartoesRespondidos INTEGER NOT NULL DEFAULT 0,
          acertos INTEGER NOT NULL DEFAULT 0,
          deckId INTEGER NOT NULL REFERENCES Deck(id),
          cicloId TEXT NOT NULL UNIQUE,
          encerradaEm INTEGER
        );
        CREATE TABLE IF NOT EXISTS SessionCard (
          id INTEGER PRIMARY KEY AUTOINCREMENT,
          sessionId INTEGER NOT NULL REFERENCES Session(id) ON DELETE CASCADE,
          wordId INTEGER NOT NULL REFERENCES Word(id),
          posicao INTEGER NOT NULL,
          reveladoEm INTEGER,
          respondidoEm INTEGER,
          avaliacao TEXT,
          estado TEXT NOT NULL DEFAULT 'PENDENTE',
          UNIQUE(sessionId, posicao),
          UNIQUE(sessionId, wordId)
        );
        """)
    }

    private func prepare(_ sql: String, _ values: [SQLValue]) throws -> OpaquePointer? {
        var statement: OpaquePointer?
        guard sqlite3_prepare_v2(db, sql, -1, &statement, nil) == SQLITE_OK else { throw lastError() }
        for (offset, value) in values.enumerated() {
            let index = Int32(offset + 1)
            switch value {
            case .null: sqlite3_bind_null(statement, index)
            case .int(let number): sqlite3_bind_int64(statement, index, number)
            case .double(let number): sqlite3_bind_double(statement, index, number)
            case .text(let text): sqlite3_bind_text(statement, index, text, -1, unsafeBitCast(-1, to: sqlite3_destructor_type.self))
            }
        }
        return statement
    }

    private func column(_ statement: OpaquePointer?, _ index: Int32) -> SQLValue {
        switch sqlite3_column_type(statement, index) {
        case SQLITE_INTEGER: return .int(sqlite3_column_int64(statement, index))
        case SQLITE_FLOAT: return .double(sqlite3_column_double(statement, index))
        case SQLITE_TEXT: return .text(String(cString: sqlite3_column_text(statement, index)))
        default: return .null
        }
    }

    private func lastError() -> PalavraError {
        PalavraError.message(String(cString: sqlite3_errmsg(db)))
    }
}

enum SQLValue {
    case null
    case int(Int64)
    case double(Double)
    case text(String)

    var int: Int64 {
        switch self {
        case .int(let value): return value
        case .double(let value): return Int64(value)
        default: return 0
        }
    }

    var double: Double {
        switch self {
        case .double(let value): return value
        case .int(let value): return Double(value)
        default: return 0
        }
    }

    var text: String? {
        if case .text(let value) = self { return value }
        return nil
    }

    var isNull: Bool {
        if case .null = self { return true }
        return false
    }
}
