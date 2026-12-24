import Foundation

struct CycleSlot: Equatable {
    var id: String
    var expiresInMillis: Int64
}

enum CycleSchedule {
    static func current(now: Date, start: Int, end: Int, frequency: Int, calendar: Calendar = .current) -> CycleSlot? {
        precondition((0...1439).contains(start) && (0...1439).contains(end) && start != end && (15...1440).contains(frequency))
        let parts = calendar.dateComponents([.year, .month, .day, .hour, .minute, .second], from: now)
        let minute = (parts.hour ?? 0) * 60 + (parts.minute ?? 0)
        let length = (end - start + 1440) % 1440
        let elapsed = (minute - start + 1440) % 1440
        if elapsed >= length { return nil }
        let day = calendar.startOfDay(for: now)
        let anchor = minute < start ? calendar.date(byAdding: .day, value: -1, to: day)! : day
        let offset = elapsed / frequency * frequency
        let localStart = calendar.date(byAdding: .minute, value: start + offset, to: anchor)!
        let localEnd = calendar.date(byAdding: .minute, value: start + min(offset + frequency, length), to: anchor)!
        let remaining = Int64((localEnd.timeIntervalSince(now) * 1000.0).rounded())
        return CycleSlot(id: "palavra:\(stamp(localStart, calendar: calendar))", expiresInMillis: max(remaining, 1))
    }

    static func upcomingStarts(from now: Date, start: Int, end: Int, frequency: Int, days: Int, calendar: Calendar = .current) -> [Date] {
        let length = (end - start + 1440) % 1440
        let slots = (length + frequency - 1) / frequency
        var dates: [Date] = []
        let today = calendar.startOfDay(for: now)
        for dayOffset in 0..<days {
            guard let anchor = calendar.date(byAdding: .day, value: dayOffset, to: today) else { continue }
            for index in 0..<slots {
                guard let at = calendar.date(byAdding: .minute, value: start + index * frequency, to: anchor) else { continue }
                if at > now { dates.append(at) }
            }
        }
        return dates
    }

    static func stamp(_ date: Date, calendar: Calendar) -> String {
        let c = calendar.dateComponents([.year, .month, .day, .hour, .minute], from: date)
        return String(format: "%04d-%02d-%02dT%02d:%02d", c.year ?? 0, c.month ?? 0, c.day ?? 0, c.hour ?? 0, c.minute ?? 0)
    }
}

enum DeliveryPolicy {
    static func mayPublish(permission: Bool, interruptionsAllowed: Bool, inWindow: Bool, paused: Bool) -> Bool {
        permission && interruptionsAllowed && inWindow && !paused
    }
}
