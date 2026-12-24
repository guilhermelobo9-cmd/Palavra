import SwiftUI

struct RootView: View {
    @EnvironmentObject private var model: AppModel
    @Environment(\.colorScheme) private var scheme
    @State private var editing = false

    var body: some View {
        let theme = PalavraTheme.resolve(model.preferences.theme, scheme: scheme)
        NavigationStack {
            Group {
                if model.loading {
                    VStack(spacing: 16) {
                        Image("Logo").resizable().scaledToFit().frame(maxWidth: 210)
                        ProgressView("Preparando seu baralho")
                        Text("Tudo acontece no aparelho.")
                    }
                    .padding(24)
                } else if let error = model.error, !model.ready && model.decks.isEmpty {
                    VStack(spacing: 16) {
                        Text("Podemos tentar novamente?").font(.title2.bold())
                        Text(error)
                        Button("Tentar novamente") { model.start() }
                            .buttonStyle(.borderedProminent)
                    }
                    .padding(24)
                } else if !model.ready || editing {
                    OnboardingView(editing: editing) { editing = false }
                } else {
                    HomeView(onEdit: { editing = true })
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .modifier(PalavraBackground(theme: theme))
            .tint(theme.accent)
        }
    }
}
