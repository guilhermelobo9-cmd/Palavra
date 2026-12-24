import SwiftUI

struct HomeView: View {
    @EnvironmentObject private var model: AppModel
    var onEdit: () -> Void
    @State private var showWorldDecks = false

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                HStack {
                    Image("Mascot").resizable().scaledToFit().frame(width: 72, height: 72)
                    VStack(alignment: .leading) {
                        Text("Seu cantinho do saber").font(.title2.bold())
                        Text("Uma palavra de cada vez. Escolha como quer aprender hoje.")
                    }
                }
                if let deck = model.selectedDeck {
                    VStack(alignment: .leading, spacing: 6) {
                        Text("\(LanguageTag.name(deck.source)) → \(LanguageTag.name(deck.target))").font(.headline)
                        Text(deck.name)
                        Text("\(TimeText.format(minutes: model.preferences.startMinutes))–\(TimeText.format(minutes: model.preferences.endMinutes)) · a cada \(model.preferences.frequencyMinutes) min")
                        Text("Até \(model.preferences.dailyLimit) cartões por dia")
                    }
                    .padding()
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 18))
                }
                if let word = model.exposure {
                    VStack(alignment: .leading, spacing: 8) {
                        Text(model.preferences.exposureMode ? "Exposição diária" : "Palavra do ciclo").font(.caption.weight(.semibold))
                        Text(word.term).font(.largeTitle.bold())
                        if let grammar = word.grammar { Text(grammar).font(.subheadline) }
                        if model.preferences.exposureMode {
                            Text(word.translation).font(.title3)
                            if let example = word.example { Text(example).italic() }
                        } else if let example = word.example {
                            Text(example)
                            Text("A tradução aparece depois de revelar.").font(.footnote)
                        }
                        HStack {
                            Button("Ouvir pronúncia · offline") { model.speakCurrentTerm() }
                            if model.preferences.exposureMode == false {
                                NavigationLink("Revisar") { ReviewView() }
                            }
                        }
                        if let speech = model.speechMessage { Text(speech).font(.footnote) }
                    }
                    .padding()
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 18))
                }
                Toggle("Exposição diária", isOn: Binding(
                    get: { model.preferences.exposureMode },
                    set: { value in
                        var next = model.preferences
                        next.exposureMode = value
                        model.savePreferences(next)
                    }
                ))
                Toggle("Pausar notificações", isOn: Binding(
                    get: { model.preferences.notificationsPaused },
                    set: { value in
                        var next = model.preferences
                        next.notificationsPaused = value
                        model.savePreferences(next)
                    }
                ))
                Button("Começar revisão deste ciclo") {
                    model.beginReview()
                }
                .buttonStyle(.borderedProminent)
                NavigationLink("Abrir revisão") { ReviewView() }
                if let error = model.error { Text(error).foregroundStyle(.red) }

                Text("Explore quando quiser").font(.title3.bold())
                NavigationLink("Casa do Lobinho") { WorldView() }
                NavigationLink("Treino livre") { PracticeView() }
                NavigationLink("Minha biblioteca") { LibraryView() }
                NavigationLink("Minhas palavras") { PersonalWordView() }
                NavigationLink("Histórias do Lobinho") { StoriesView() }
                NavigationLink("Ver meu aprendizado") { StatisticsView() }
                NavigationLink("Importar baralho CSV") { ImportView() }
                NavigationLink("Baralhos adicionais · simulação") { CatalogView() }
                NavigationLink("Cópia de segurança") { BackupView() }

                Text("Modos de estudo").font(.title3.bold())
                ForEach(FreeStudyCatalog.all, id: \.name) { spec in
                    if let deck = model.decks.first(where: { $0.name == spec.name && $0.source == "pt-BR" && $0.target == "en-US" && !$0.premium && !$0.imported }) {
                        Button {
                            model.selectDeck(deck.id)
                        } label: {
                            VStack(alignment: .leading) {
                                Text(spec.name)
                                Text(deck.id == model.preferences.deckId ? "Modo atual · \(spec.count) cartões" : "\(spec.count) cartões · \(spec.description)")
                                    .font(.footnote)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                        }
                        .disabled(deck.id == model.preferences.deckId)
                    }
                }
                Button(showWorldDecks ? "Ocultar novos baralhos" : "Explorar novos idiomas e categorias") { showWorldDecks.toggle() }
                if showWorldDecks {
                    ForEach(WorldCatalog.all, id: \.name) { spec in
                        if let deck = model.decks.first(where: { $0.name == spec.name && $0.target == spec.target && !$0.premium && !$0.imported }) {
                            Button("\(spec.name) · \(spec.count) cartões") { model.selectDeck(deck.id) }
                                .disabled(deck.id == model.preferences.deckId)
                        }
                    }
                }
                Button("Alterar idiomas, baralho e rotina", action: onEdit)
                Text("Adicione o widget Palavra à tela inicial ou à tela bloqueada. No bloqueio, a tradução fica oculta até você abrir o app.")
                    .font(.footnote)
            }
            .padding(20)
        }
        .navigationTitle("Palavra")
        .onAppear { try? model.refreshHome() }
    }
}
