import Foundation

struct ExposureSlot: Equatable {
    var id: String
    var ordinal: Int64
    var start: Date
}

enum ExposurePolicy {
    static func latest(now: Date, start: Int, end: Int, frequency: Int, limit: Int, calendar: Calendar = .current) -> ExposureSlot {
        precondition((0...1439).contains(start) && (0...1439).contains(end) && start != end && (15...1440).contains(frequency) && limit > 0)
        let length = (end - start + 1440) % 1440
        let slots = (length + frequency - 1) / frequency
        let today = calendar.startOfDay(for: now)
        var candidates: [ExposureSlot] = []
        for offset in -2...0 {
            guard let anchor = calendar.date(byAdding: .day, value: offset, to: today) else { continue }
            let epochDay = Int64(calendar.ordinality(of: .day, in: .era, for: anchor) ?? 0)
            for index in 0..<slots {
                guard let at = calendar.date(byAdding: .minute, value: start + index * frequency, to: anchor) else { continue }
                candidates.append(ExposureSlot(id: "palavra:\(CycleSchedule.stamp(at, calendar: calendar))", ordinal: epochDay * Int64(slots) + Int64(index), start: at))
            }
        }
        candidates.sort { $0.start < $1.start }
        let grouped = Dictionary(grouping: candidates) { calendar.startOfDay(for: $0.start) }
        let limited = grouped.values.flatMap { day -> [ExposureSlot] in
            let kept = Array(day.prefix(limit))
            let dayStart = calendar.startOfDay(for: kept.first?.start ?? today)
            let epochDay = Int64(calendar.ordinality(of: .day, in: .era, for: dayStart) ?? 0)
            return kept.enumerated().map { index, slot in
                var copy = slot
                copy.ordinal = epochDay * Int64(min(limit, slots)) + Int64(index)
                return copy
            }
        }.sorted { $0.start < $1.start }
        return limited.last { $0.start <= now } ?? limited[0]
    }

    static func index(slot: ExposureSlot, count: Int) -> Int {
        precondition(count > 0)
        let mod = slot.ordinal % Int64(count)
        return Int(mod >= 0 ? mod : mod + Int64(count))
    }
}
