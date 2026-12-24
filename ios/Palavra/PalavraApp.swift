import SwiftUI

@main
struct PalavraApp: App {
    @StateObject private var model = AppModel()
    @Environment(\.colorScheme) private var scheme

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(model)
                .onAppear { model.start() }
        }
    }
}
