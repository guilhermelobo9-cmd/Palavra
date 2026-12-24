import SwiftUI

struct OnboardingView: View {
    @EnvironmentObject private var model: AppModel
    var editing: Bool
    var onDone: () -> Void

    @State private var step = 1
    @State private var source = "pt-BR"
    @State private var target = "en-US"
    @State private var deckId: Int64?
    @State private var start = "08:00"
    @State private var end = "22:00"
    @State private var frequency = "120"
    @State private var limit = "12"
    @State private var theme = "SISTEMA"
    @State private var message: String?

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Image("Logo").resizable().scaledToFit().frame(maxWidth: 210).frame(maxWidth: .infinity)
                Text("Configuração · etapa \(step) de 3").font(.subheadline.weight(.semibold))
                ProgressView(value: Double(step), total: 3)
                if step == 1 { languages }
                if step == 2 { decks }
                if step == 3 { routine }
                if let message { Text(message).foregroundStyle(.red) }
                if editing {
                    Button("Cancelar alterações") { onDone() }
                }
            }
            .padding(24)
        }
        .onAppear {
            source = model.preferences.source
            target = model.preferences.target
            deckId = model.preferences.deckId
            start = TimeText.format(minutes: model.preferences.startMinutes)
            end = TimeText.format(minutes: model.preferences.endMinutes)
            frequency = String(model.preferences.frequencyMinutes)
            limit = String(model.preferences.dailyLimit)
            theme = model.preferences.theme
        }
        .navigationTitle("Palavra")
    }

    private var languages: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Quais idiomas você quer usar?").font(.title2.bold())
            Text("Aprenda em pequenos intervalos, sem precisar ficar com o aplicativo aberto.")
            Picker("Meu idioma", selection: $source) {
                ForEach(languageChoices, id: \.self) { Text(LanguageTag.name($0)).tag($0) }
            }
            Picker("Quero aprender", selection: $target) {
                ForEach(languageChoices, id: \.self) { Text(LanguageTag.name($0)).tag($0) }
            }
            if source == target {
                Text("Escolha idiomas diferentes.").foregroundStyle(.red)
            } else if matching.isEmpty {
                Text("Ainda não há baralho disponível para este par. Importe um CSV ou consulte os baralhos adicionais.")
            }
            Button("Continuar") { step = 2 }
                .buttonStyle(.borderedProminent)
                .disabled(source == target || matching.isEmpty)
            NavigationLink("Importar baralho CSV") { ImportView() }
            NavigationLink("Baralhos adicionais · simulação") { CatalogView() }
        }
    }

    private var decks: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Qual modo você quer estudar?").font(.title2.bold())
            Text("\(LanguageTag.name(source)) → \(LanguageTag.name(target))")
            ForEach(matching) { deck in
                Button {
                    deckId = deck.id
                } label: {
                    VStack(alignment: .leading) {
                        Text(deck.name).font(.headline)
                        Text("\(deck.count) cartões · \(deck.premium ? "premium desbloqueado (simulação)" : "gratuito") · offline")
                            .font(.footnote)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding()
                    .background(deckId == deck.id ? Color.accentColor.opacity(0.18) : Color.clear)
                    .overlay(RoundedRectangle(cornerRadius: 14).stroke(Color.secondary.opacity(0.3)))
                }
                .buttonStyle(.plain)
            }
            Text("Palavras, exemplos e classes gramaticais já estão no aparelho. A tradução só será exibida após revelar durante as revisões.")
                .font(.footnote)
            Button("Continuar") { step = 3 }.buttonStyle(.borderedProminent).disabled(deckId == nil)
            Button("Voltar") { step = 1 }
        }
    }

    private var routine: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Quando você quer estudar?").font(.title2.bold())
            Text("Escolha uma rotina leve. Na exposição diária, uma palavra por ciclo; na revisão ativa, até três cartões por ciclo.")
            TextField("Horário inicial (HH:MM)", text: $start).textFieldStyle(.roundedBorder)
            TextField("Horário final (HH:MM)", text: $end).textFieldStyle(.roundedBorder)
            Text("Uma janela que termina antes do início atravessa a meia-noite.").font(.footnote)
            TextField("Frequência em minutos", text: $frequency).keyboardType(.numberPad).textFieldStyle(.roundedBorder)
            TextField("Limite diário de cartões", text: $limit).keyboardType(.numberPad).textFieldStyle(.roundedBorder)
            Picker("Aparência", selection: $theme) {
                Text("Igual ao aparelho").tag("SISTEMA")
                Text("Claro").tag("CLARO")
                Text("Escuro").tag("ESCURO")
                Text("Floresta").tag("FLORESTA")
                Text("Pergaminho").tag("PERGAMINHO")
                Text("Chuva").tag("CHUVA")
                Text("Meia-noite").tag("MEIANOITE")
                Text("Outono").tag("OUTONO")
            }
            Button("Salvar configuração") { save() }.buttonStyle(.borderedProminent)
            Button("Voltar") { step = 2 }
        }
    }

    private var languageChoices: [String] {
        Array(Set(LanguageTag.known.map(\.0) + model.decks.flatMap { [$0.source, $0.target] } + [source, target])).sorted()
    }

    private var matching: [DeckOption] {
        model.decks.filter { $0.source == source && $0.target == target && $0.count > 0 }
    }

    private func save() {
        guard let from = TimeText.parse(start) else { message = "Informe o início no formato HH:MM (00:00 a 23:59)."; return }
        guard let to = TimeText.parse(end) else { message = "Informe o fim no formato HH:MM (00:00 a 23:59)."; return }
        guard from != to else { message = "O início e o fim precisam ser diferentes."; return }
        guard let freq = Int(frequency), (15...1440).contains(freq) else { message = "A frequência deve estar entre 15 e 1440 minutos."; return }
        guard let daily = Int(limit), daily > 0 else { message = "O limite diário deve ser um número inteiro positivo."; return }
        guard let deckId else { message = "Escolha um baralho."; return }
        var next = model.preferences
        next.source = source
        next.target = target
        next.deckId = deckId
        next.startMinutes = from
        next.endMinutes = to
        next.frequencyMinutes = freq
        next.dailyLimit = daily
        next.theme = theme
        model.savePreferences(next)
        Task { _ = await NotificationScheduler.requestPermission() }
        onDone()
    }
}
