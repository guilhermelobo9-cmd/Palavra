import Foundation

final class PreferencesStore {
    private let url: URL
    private let favoritesURL: URL

    init(directory: URL) {
        url = directory.appendingPathComponent("preferences.json")
        favoritesURL = directory.appendingPathComponent("favorites.json")
    }

    static func directory() -> URL {
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first!
        let directory = base.appendingPathComponent("Palavra", isDirectory: true)
        try? FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        return directory
    }

    func load() -> Preferences {
        guard let data = try? Data(contentsOf: url), let value = try? JSONDecoder().decode(Preferences.self, from: data) else {
            return Preferences()
        }
        return value
    }

    func save(_ preferences: Preferences) throws {
        try preferences.validate()
        let data = try JSONEncoder().encode(preferences)
        try data.write(to: url, options: .atomic)
    }

    func favorites() -> [Int64] {
        guard let data = try? Data(contentsOf: favoritesURL), let value = try? JSONDecoder().decode([Int64].self, from: data) else { return [] }
        return value
    }

    func saveFavorites(_ ids: [Int64]) throws {
        let data = try JSONEncoder().encode(ids)
        try data.write(to: favoritesURL, options: .atomic)
    }

    func toggleFavorite(_ id: Int64) throws -> [Int64] {
        var ids = favorites()
        if let index = ids.firstIndex(of: id) { ids.remove(at: index) }
        else {
            guard ids.count < 10_000 else { throw PalavraError.message("Limite de favoritos atingido.") }
            ids.append(id)
        }
        try saveFavorites(ids)
        return ids
    }
}
