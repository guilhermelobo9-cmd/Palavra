import Foundation

struct VocabularyTotals: Equatable {
    var learning: Int
    var mastered: Int
    var newWords: Int
}

struct ReviewEvent: Equatable {
    var timestamp: Int64
    var rating: String
}

struct DayActivity: Equatable {
    var date: Date
    var total: Int
    var hits: Int
}

struct StudyStatistics: Equatable {
    var vocabulary: VocabularyTotals
    var history: [DayActivity]
    var activeStreak: Int

    var reviews: Int { history.reduce(0) { $0 + $1.total } }
    var hits: Int { history.reduce(0) { $0 + $1.hits } }
    var accuracy: Double? { reviews == 0 ? nil : 100.0 * Double(hits) / Double(reviews) }
}

enum StatisticsCalculator {
    static func calculate(vocabulary: VocabularyTotals, events: [ReviewEvent], now: Int64, calendar: Calendar = .current) -> StudyStatistics {
        let nowDate = Clock.date(millis: now)
        let today = calendar.startOfDay(for: nowDate)
        let first = calendar.date(byAdding: .day, value: -6, to: today)!
        var counts: [Date: (Int, Int)] = [:]
        let valid: Set<String> = ["ACERTEI", "QUASE", "ERREI"]
        for event in events {
            if event.timestamp > now || !valid.contains(event.rating) { continue }
            let date = calendar.startOfDay(for: Clock.date(millis: event.timestamp))
            let old = counts[date] ?? (0, 0)
            counts[date] = (old.0 + 1, old.1 + (event.rating == "ACERTEI" ? 1 : 0))
        }
        let history = (0...6).map { offset -> DayActivity in
            let date = calendar.date(byAdding: .day, value: offset, to: first)!
            let pair = counts[date] ?? (0, 0)
            return DayActivity(date: date, total: pair.0, hits: pair.1)
        }
        var day = counts[today] != nil ? today : calendar.date(byAdding: .day, value: -1, to: today)!
        var streak = 0
        while counts[day] != nil {
            streak += 1
            day = calendar.date(byAdding: .day, value: -1, to: day)!
        }
        return StudyStatistics(vocabulary: vocabulary, history: history, activeStreak: streak)
    }
}
