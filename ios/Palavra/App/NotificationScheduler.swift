import Foundation
import UserNotifications

enum NotificationScheduler {
    static func requestPermission() async -> Bool {
        let center = UNUserNotificationCenter.current()
        return (try? await center.requestAuthorization(options: [.alert, .sound, .badge])) ?? false
    }

    static func refresh(store: PalavraStore, preferences: Preferences) async {
        let center = UNUserNotificationCenter.current()
        center.removeAllPendingNotificationRequests()
        guard !preferences.notificationsPaused, let deckId = preferences.deckId else { return }
        let settings = await center.notificationSettings()
        guard settings.authorizationStatus == .authorized || settings.authorizationStatus == .provisional else { return }
        guard let words = try? store.practiceWords(deckId: deckId, difficultOnly: false), !words.isEmpty else { return }
        let starts = CycleSchedule.upcomingStarts(
            from: Date(),
            start: preferences.startMinutes,
            end: preferences.endMinutes,
            frequency: preferences.frequencyMinutes,
            days: 2
        ).prefix(48)
        for (offset, date) in starts.enumerated() {
            let slot = ExposurePolicy.latest(
                now: date,
                start: preferences.startMinutes,
                end: preferences.endMinutes,
                frequency: preferences.frequencyMinutes,
                limit: preferences.dailyLimit
            )
            let word = words[ExposurePolicy.index(slot: slot, count: words.count)]
            let content = UNMutableNotificationContent()
            content.sound = nil
            content.interruptionLevel = .passive
            if preferences.exposureMode {
                content.title = word.term
                content.body = [word.translation, word.example].compactMap { $0 }.joined(separator: " · ")
            } else {
                content.title = word.term
                content.body = word.example ?? "Toque para revisar. A tradução aparece só depois de revelar."
            }
            content.userInfo = ["wordId": word.id, "exposure": preferences.exposureMode]
            let parts = Calendar.current.dateComponents([.year, .month, .day, .hour, .minute], from: date)
            let trigger = UNCalendarNotificationTrigger(dateMatching: parts, repeats: false)
            let request = UNNotificationRequest(identifier: "palavra-\(offset)-\(slot.id)", content: content, trigger: trigger)
            try? await center.add(request)
        }
    }
}
