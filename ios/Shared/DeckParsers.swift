import Foundation

enum BundledDeckParser {
    static let header = ["termo", "traducao", "exemplo", "classeGramatical", "tags"]
    static let classes: Set<String> = [
        "verbo", "substantivo", "adjetivo", "advérbio", "conjunção", "preposição", "expressão", "expressão informal", "expressão idiomática",
        "locução verbal", "locução verbal informal", "gíria / verbo", "gíria / substantivo", "gíria / adjetivo",
        "gíria / advérbio", "gíria / expressão", "gíria / interjeição", "gíria / locução verbal",
        "adjetivo informal", "substantivo informal", "verbo informal", "abreviação informal"
    ]

    static func parse(_ text: String, expectedCount: Int) throws -> [NewWord] {
        guard expectedCount > 0 else { throw PalavraError.message("Contagem inválida.") }
        var lines = text.replacingOccurrences(of: "\u{FEFF}", with: "").split(separator: "\n", omittingEmptySubsequences: false).map(String.init)
        while lines.last?.isEmpty == true { lines.removeLast() }
        guard lines.first?.split(separator: "\t", omittingEmptySubsequences: false).map(String.init) == header else {
            throw PalavraError.message("Cabeçalho inválido no baralho embarcado.")
        }
        var seen = Set<String>()
        var words: [NewWord] = []
        for (index, line) in lines.dropFirst().enumerated() {
            let n = index + 2
            let fields = line.split(separator: "\t", omittingEmptySubsequences: false).map { $0.trimmingCharacters(in: .whitespaces) }
            guard fields.count == 5, fields.allSatisfy({ !$0.isEmpty }) else {
                throw PalavraError.message("Linha \(n): cinco campos obrigatórios.")
            }
            let term = fields[0]
            guard seen.insert(term.lowercased()).inserted else {
                throw PalavraError.message("Linha \(n): termo duplicado.")
            }
            guard classes.contains(fields[3]) else {
                throw PalavraError.message("Linha \(n): classe gramatical inválida.")
            }
            let tags = fields[4].split(separator: "|").map { $0.trimmingCharacters(in: .whitespaces) }
            guard tags.allSatisfy({ !$0.isEmpty }) else {
                throw PalavraError.message("Linha \(n): tag vazia.")
            }
            words.append(NewWord(term: term, translation: fields[1], example: fields[2], grammar: fields[3], tags: tags))
        }
        guard words.count == expectedCount else {
            throw PalavraError.message("Esperadas \(expectedCount) palavras; encontradas \(words.count).")
        }
        return words
    }
}

struct CsvIssue: Equatable {
    var line: Int
    var reason: String
}

struct CsvInvalid: Error {
    var issues: [CsvIssue]
}

struct CsvWord: Equatable {
    var line: Int
    var term: String
    var translation: String
    var example: String?
    var tags: [String]
}

enum CsvDeckParser {
    static let maxBytes = 2 * 1024 * 1024
    static let maxWords = 5000
    private static let columns = ["termo", "traducao", "exemplo", "tags"]

    static func parseBytes(_ data: Data) throws -> [CsvWord] {
        if data.count > maxBytes { throw CsvInvalid(issues: [CsvIssue(line: 1, reason: "Arquivo maior que 2 MB.")]) }
        guard let text = String(data: data, encoding: .utf8) else {
            throw CsvInvalid(issues: [CsvIssue(line: 1, reason: "Codificação inválida. Salve o arquivo como UTF-8.")])
        }
        return try parse(text)
    }

    static func parse(_ text: String) throws -> [CsvWord] {
        let normalized = text.replacingOccurrences(of: "\u{FEFF}", with: "")
            .replacingOccurrences(of: "\r\n", with: "\n")
            .replacingOccurrences(of: "\r", with: "\n")
        let first = normalized.split(separator: "\n", maxSplits: 1, omittingEmptySubsequences: false).first.map(String.init) ?? ""
        let delimiter: Character
        if first.contains(";") && !first.contains(",") { delimiter = ";" }
        else if first.contains(",") && !first.contains(";") { delimiter = "," }
        else { throw CsvInvalid(issues: [CsvIssue(line: 1, reason: "Cabeçalho inválido. Use termo, traducao, exemplo, tags com um único separador.")]) }
        let rows = try scan(normalized, delimiter: delimiter)
        guard let header = rows.first else { throw CsvInvalid(issues: [CsvIssue(line: 1, reason: "Arquivo vazio.")]) }
        let names = header.cells.map(key)
        if names.count != 4 || Set(names) != Set(columns) {
            throw CsvInvalid(issues: [CsvIssue(line: header.line, reason: "Cabeçalho deve conter exatamente termo, traducao, exemplo e tags, sem repetição.")])
        }
        let order = columns.map { names.firstIndex(of: $0)! }
        var issues: [CsvIssue] = []
        var words: [CsvWord] = []
        var seen: [String: Int] = [:]
        let records = Array(rows.dropFirst())
        if records.count > maxWords {
            throw CsvInvalid(issues: [CsvIssue(line: records[maxWords].line, reason: "Limite de 5.000 palavras por arquivo.")])
        }
        for row in records {
            if row.cells.count != 4 {
                issues.append(CsvIssue(line: row.line, reason: "Esperadas 4 colunas; encontradas \(row.cells.count)."))
                continue
            }
            let values = order.map { row.cells[$0].trimmingCharacters(in: .whitespacesAndNewlines) }
            let term = values[0], translation = values[1], example = values[2], tags = values[3]
            var reasons: [String] = []
            if term.isEmpty { reasons.append("Termo obrigatório.") }
            if translation.isEmpty { reasons.append("Tradução obrigatória.") }
            if term.count > 200 { reasons.append("Termo excede 200 caracteres.") }
            if translation.count > 1000 { reasons.append("Tradução excede 1.000 caracteres.") }
            if example.count > 2000 { reasons.append("Exemplo excede 2.000 caracteres.") }
            if tags.count > 500 { reasons.append("Tags excedem 500 caracteres.") }
            if row.cells.contains(where: { $0.unicodeScalars.contains(where: { CharacterSet.controlCharacters.contains($0) && $0 != "\n" && $0 != "\t" }) }) {
                reasons.append("Caractere de controle inválido.")
            }
            if !term.isEmpty {
                let k = key(term)
                if let firstLine = seen[k] { reasons.append("Termo duplicado (primeira ocorrência na linha \(firstLine)).") }
                else { seen[k] = row.line }
            }
            if !reasons.isEmpty {
                issues.append(CsvIssue(line: row.line, reason: reasons.joined(separator: " ")))
            } else {
                let tagList = tags.split(whereSeparator: { $0 == "|" || $0 == "," || $0 == ";" }).map { $0.trimmingCharacters(in: .whitespaces) }.filter { !$0.isEmpty }
                var unique: [String] = []
                var seenTags = Set<String>()
                for tag in tagList where seenTags.insert(key(tag)).inserted { unique.append(tag) }
                words.append(CsvWord(line: row.line, term: term, translation: translation, example: example.isEmpty ? nil : example, tags: unique))
            }
        }
        if !issues.isEmpty { throw CsvInvalid(issues: issues) }
        if words.isEmpty { throw CsvInvalid(issues: [CsvIssue(line: header.line + 1, reason: "Nenhuma palavra para importar.")]) }
        return words
    }

    static func key(_ value: String) -> String {
        value.trimmingCharacters(in: .whitespacesAndNewlines).precomposedStringWithCanonicalMapping.lowercased()
    }

    private struct Row {
        var line: Int
        var cells: [String]
    }

    private static func scan(_ text: String, delimiter: Character) throws -> [Row] {
        var rows: [Row] = []
        var cells: [String] = []
        var field = ""
        var line = 1
        var rowLine = 1
        var state = 0
        var touched = false
        let chars = Array(text)
        var i = 0
        func finishField() {
            cells.append(field)
            field = ""
            state = 0
        }
        func finishRow() throws {
            if touched {
                if rows.count >= maxWords + 1 {
                    throw CsvInvalid(issues: [CsvIssue(line: rowLine, reason: "Limite de 5.000 palavras por arquivo.")])
                }
                finishField()
                rows.append(Row(line: rowLine, cells: cells))
            }
            cells.removeAll()
            field = ""
            state = 0
            touched = false
        }
        while i < chars.count {
            let c = chars[i]
            i += 1
            if state == 2 {
                if c == "\"" {
                    if i < chars.count && chars[i] == "\"" { field.append("\""); i += 1 }
                    else { state = 3 }
                } else {
                    field.append(c)
                    if c == "\n" { line += 1 }
                }
                continue
            }
            if c == "\n" {
                try finishRow()
                line += 1
                rowLine = line
            } else if c == delimiter {
                touched = true
                finishField()
            } else if state == 3 {
                throw CsvInvalid(issues: [CsvIssue(line: line, reason: "Caractere inesperado após aspas de fechamento.")])
            } else if c == "\"" {
                if state != 0 { throw CsvInvalid(issues: [CsvIssue(line: line, reason: "Aspas dentro de campo não delimitado.")]) }
                touched = true
                state = 2
            } else {
                touched = true
                state = 1
                field.append(c)
            }
        }
        if state == 2 { throw CsvInvalid(issues: [CsvIssue(line: rowLine, reason: "Campo entre aspas não foi fechado.")]) }
        try finishRow()
        return rows
    }
}

enum ImportDeckRules {
    static func error(name: String, source: String, target: String) -> String? {
        let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty || trimmed.count > 100 || trimmed.unicodeScalars.contains(where: { CharacterSet.controlCharacters.contains($0) }) {
            return "Informe um nome de baralho de 1 a 100 caracteres."
        }
        guard let a = LanguageTag.canonical(source), let b = LanguageTag.canonical(target) else {
            return "Informe códigos de idioma válidos, como pt-BR, en-US ou es-ES."
        }
        if a == b { return "Escolha idiomas diferentes." }
        return nil
    }
}
