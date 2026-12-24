import Foundation

struct WidgetSnapshot: Codable, Equatable {
    var deckName: String
    var term: String
    var translation: String
    var example: String?
    var grammar: String?
    var language: String
    var exposureMode: Bool
    var showMascot: Bool
    var palette: String
    var protectedOnly: Bool
    var updatedAt: Date

    static let placeholder = WidgetSnapshot(
        deckName: "Palavra",
        term: "Abra o Palavra",
        translation: "A palavra do ciclo aparece aqui.",
        example: nil,
        grammar: nil,
        language: "en-US",
        exposureMode: true,
        showMascot: true,
        palette: "PADRAO",
        protectedOnly: false,
        updatedAt: Date()
    )
}

enum AppGroup {
    static let id = "group.br.com.palavra"
    static let snapshotName = "widget-snapshot.json"

    static var container: URL? {
        FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: id)
    }

    static func write(_ snapshot: WidgetSnapshot) {
        guard let container else { return }
        let url = container.appendingPathComponent(snapshotName)
        if let data = try? JSONEncoder().encode(snapshot) {
            try? data.write(to: url, options: .atomic)
        }
    }

    static func read() -> WidgetSnapshot? {
        guard let container else { return nil }
        let url = container.appendingPathComponent(snapshotName)
        guard let data = try? Data(contentsOf: url) else { return nil }
        return try? JSONDecoder().decode(WidgetSnapshot.self, from: data)
    }
}
