import SwiftUI
import WidgetKit

struct PalavraEntry: TimelineEntry {
    let date: Date
    let snapshot: WidgetSnapshot
}

struct PalavraProvider: TimelineProvider {
    func placeholder(in context: Context) -> PalavraEntry {
        PalavraEntry(date: Date(), snapshot: .placeholder)
    }

    func getSnapshot(in context: Context, completion: @escaping (PalavraEntry) -> Void) {
        completion(PalavraEntry(date: Date(), snapshot: AppGroup.read() ?? .placeholder))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<PalavraEntry>) -> Void) {
        let snapshot = AppGroup.read() ?? .placeholder
        let entry = PalavraEntry(date: Date(), snapshot: snapshot)
        let next = Calendar.current.date(byAdding: .minute, value: 15, to: Date()) ?? Date().addingTimeInterval(900)
        completion(Timeline(entries: [entry], policy: .after(next)))
    }
}

struct PalavraWidgetView: View {
    var entry: PalavraEntry
    @Environment(\.widgetFamily) private var family

    var body: some View {
        let locked = family == .accessoryRectangular || family == .accessoryInline || family == .accessoryCircular || entry.snapshot.protectedOnly
        VStack(alignment: .leading, spacing: 4) {
            Text(entry.snapshot.deckName).font(.caption2).foregroundStyle(.secondary)
            Text(entry.snapshot.term).font(.headline).minimumScaleFactor(0.7)
            if family == .accessoryInline {
                Text(entry.snapshot.term)
            } else if !locked && entry.snapshot.exposureMode {
                Text(entry.snapshot.translation).font(.subheadline)
                if family != .systemSmall, let example = entry.snapshot.example {
                    Text(example).font(.caption).lineLimit(2)
                }
            } else if family != .accessoryCircular {
                Text("Abra para revelar").font(.caption)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        .containerBackground(for: .widget) {
            Color(red: 0.98, green: 0.96, blue: 0.92)
        }
    }
}

struct PalavraHomeWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "PalavraHomeWidget", provider: PalavraProvider()) { entry in
            PalavraWidgetView(entry: entry)
        }
        .configurationDisplayName("Palavra")
        .description("A palavra do ciclo, com tradução na exposição diária.")
        .supportedFamilies([.systemSmall, .systemMedium, .systemLarge, .accessoryRectangular, .accessoryInline, .accessoryCircular])
    }
}

@main
struct PalavraWidgetBundle: WidgetBundle {
    var body: some Widget {
        PalavraHomeWidget()
    }
}
