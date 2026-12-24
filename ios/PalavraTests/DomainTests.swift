import XCTest
@testable import Palavra

final class DomainTests: XCTestCase {
    func testAllSM2Transitions() throws {
        let now: Int64 = 1_800_000_000_000
        let day: Int64 = 86_400_000
        let ladder = [0, 1, 3, 7, 21, 60, 120]
        let hits = [1, 3, 7, 21, 60, 120, 120]
        for (index, days) in ladder.enumerated() {
            for difficult in [false, true] {
                for rating in Rating.allCases {
                    let before = ReviewState(wordId: 42, intervalDays: days, ease: 2.7, nextReview: now - day, lastRating: nil, hits: 4, misses: 2, difficult: difficult)
                    let after = try SimplifiedSM2.next(before, rating: rating, now: now)
                    let expected: Int
                    switch rating {
                    case .acertei: expected = hits[index]
                    case .quase: expected = max(1, days)
                    case .errei: expected = 1
                    }
                    let expectedDifficult: Bool
                    switch rating {
                    case .acertei: expectedDifficult = difficult && expected < 7
                    case .quase: expectedDifficult = difficult
                    case .errei: expectedDifficult = true
                    }
                    XCTAssertEqual(after.intervalDays, expected)
                    XCTAssertEqual(after.nextReview, now + Int64(expected) * day)
                    XCTAssertEqual(after.hits, 4 + (rating == .acertei ? 1 : 0))
                    XCTAssertEqual(after.misses, 2 + (rating == .errei ? 1 : 0))
                    XCTAssertEqual(after.difficult, expectedDifficult)
                    XCTAssertEqual(before.intervalDays, days)
                }
            }
        }
    }

    func testScheduleBoundaries() {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "America/Sao_Paulo")!
        func at(_ time: String) -> Date {
            let formatter = ISO8601DateFormatter()
            formatter.formatOptions = [.withInternetDateTime]
            formatter.timeZone = TimeZone(identifier: "America/Sao_Paulo")
            return formatter.date(from: "2026-12-16T\(time)-03:00")!
        }
        XCTAssertNil(CycleSchedule.current(now: at("07:59:59"), start: 480, end: 1320, frequency: 120, calendar: calendar))
        XCTAssertEqual(CycleSchedule.current(now: at("08:00:00"), start: 480, end: 1320, frequency: 120, calendar: calendar)?.id, "palavra:2026-12-16T08:00")
        XCTAssertEqual(CycleSchedule.current(now: at("21:59:59"), start: 480, end: 1320, frequency: 120, calendar: calendar)?.expiresInMillis, 1000)
        XCTAssertNil(CycleSchedule.current(now: at("22:00:00"), start: 480, end: 1320, frequency: 120, calendar: calendar))
    }

    func testCSVBasics() throws {
        let words = try CsvDeckParser.parse("termo,traducao,exemplo,tags\nachieve,alcançar,,\n")
        XCTAssertEqual(words.single?.term, "achieve")
        XCTAssertNil(words.single?.example)
        let quoted = try CsvDeckParser.parse("termo,traducao,exemplo,tags\nword,\"palavra, termo\",\"He said \"\"word\"\".\",\"x,y\"")
        XCTAssertEqual(quoted.single?.translation, "palavra, termo")
        XCTAssertEqual(quoted.single?.example, "He said \"word\".")
    }

    func testEmptyStatisticsAreNotZeroPercent() {
        let stats = StatisticsCalculator.calculate(vocabulary: VocabularyTotals(learning: 118, mastered: 2, newWords: 100), events: [], now: 1_800_000_000_000)
        XCTAssertNil(stats.accuracy)
        XCTAssertEqual(stats.history.count, 7)
        XCTAssertEqual(stats.activeStreak, 0)
    }

    func testPracticeBlank() {
        XCTAssertEqual(PracticePolicy.blank(term: "book", example: "I read a book."), "I read a _____.")
        XCTAssertNil(PracticePolicy.blank(term: "book", example: "No match here."))
    }
}

private extension Array {
    var single: Element? { count == 1 ? first : nil }
}
