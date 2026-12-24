import Foundation

enum SimplifiedSM2 {
    static let intervals = [1, 3, 7, 21, 60, 120]
    static let millisPerDay: Int64 = 86_400_000

    static func next(_ current: ReviewState, rating: Rating, now: Int64) throws -> ReviewState {
        let index = intervals.firstIndex(of: current.intervalDays)
        guard current.intervalDays == 0 || index != nil else {
            throw PalavraError.message("Intervalo de revisão inválido")
        }
        guard current.hits >= 0, current.misses >= 0 else {
            throw PalavraError.message("Contador inválido")
        }
        let resolved = index ?? -1
        let days: Int
        switch rating {
        case .acertei:
            days = intervals[min(resolved + 1, intervals.count - 1)]
        case .quase:
            days = intervals[max(resolved, 0)]
        case .errei:
            days = intervals[0]
        }
        let difficult: Bool
        switch rating {
        case .errei: difficult = true
        case .quase: difficult = current.difficult
        case .acertei: difficult = current.difficult && days < 7
        }
        let nextReview = now + Int64(days) * millisPerDay
        return ReviewState(
            wordId: current.wordId,
            intervalDays: days,
            ease: current.ease,
            nextReview: nextReview,
            lastRating: rating,
            hits: current.hits + (rating == .acertei ? 1 : 0),
            misses: current.misses + (rating == .errei ? 1 : 0),
            difficult: difficult
        )
    }
}
