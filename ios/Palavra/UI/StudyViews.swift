import SwiftUI
import UniformTypeIdentifiers

struct StatisticsView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        let stats = model.statistics()
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text(model.selectedDeck?.name ?? "Baralho selecionado").font(.title2.bold())
                if let stats {
                    Text("Em aprendizado: \(stats.vocabulary.learning)")
                    Text("Dominadas: \(stats.vocabulary.mastered)")
                    Text("Novas: \(stats.vocabulary.newWords)")
                    Text(stats.accuracy == nil ? "Taxa de acerto: Sem dados" : String(format: "Taxa de acerto: %.0f%%", stats.accuracy!))
                    Text("Sequência: \(stats.activeStreak) dia(s)")
                    ForEach(stats.history, id: \.date) { day in
                        HStack {
                            Text(day.date, style: .date)
                            Spacer()
                            Text("\(day.hits)/\(day.total)")
                        }
                    }
                } else {
                    Text("Sem dados")
                }
            }
            .padding(24)
        }
        .navigationTitle("Aprendizado")
    }
}

struct LibraryView: View {
    @EnvironmentObject private var model: AppModel
    @State private var query = ""

    var body: some View {
        let words = model.libraryWords().filter { query.isEmpty || $0.term.localizedCaseInsensitiveContains(query) || $0.translation.localizedCaseInsensitiveContains(query) }
        List(words) { word in
            VStack(alignment: .leading) {
                Text(word.term).font(.headline)
                Text(word.translation)
                if let example = word.example { Text(example).font(.footnote) }
            }
            .swipeActions {
                Button(model.favorites.contains(word.id) ? "Desfavoritar" : "Favoritar") { model.toggleFavorite(word.id) }
            }
        }
        .searchable(text: $query)
        .navigationTitle("Biblioteca")
    }
}

struct PracticeView: View {
    @EnvironmentObject private var model: AppModel
    @State private var mode: PracticeMode = .meaning
    @State private var index = 0
    @State private var revealed = false
    @State private var typed = ""
    @State private var feedback = ""

    var body: some View {
        let words = model.practiceWords(difficultOnly: false)
        let word = words.isEmpty ? nil : words[index % words.count]
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Picker("Modo", selection: $mode) {
                    ForEach(PracticeMode.allCases) { Text($0.rawValue).tag($0) }
                }
                .pickerStyle(.menu)
                Text("O treino livre não altera os ciclos nem o progresso.").font(.footnote)
                if let word {
                    switch mode {
                    case .meaning:
                        Text(word.term).font(.largeTitle.bold())
                    case .reverse:
                        Text(word.translation).font(.largeTitle.bold())
                    case .writing:
                        Text(word.translation).font(.title.bold())
                        TextField("Escreva o termo", text: $typed).textFieldStyle(.roundedBorder)
                    case .context:
                        Text(PracticePolicy.blank(term: word.term, example: word.example) ?? word.example ?? word.term).font(.title3)
                    case .listen:
                        Text("Ouça e tente lembrar o significado.").font(.title3)
                        Button("Ouvir") { model.speech.speak(word.term, language: model.selectedDeck?.target ?? "en-US") }
                    }
                    if revealed {
                        Text(mode == .reverse || mode == .writing ? word.term : word.translation).font(.title2)
                        if let example = word.example { Text(example).italic() }
                        Text(feedback)
                        HStack {
                            ForEach(["Acertei", "Quase", "Errei"], id: \.self) { rating in
                                Button(rating) {
                                    feedback = PracticePolicy.feedback(rating)
                                    revealed = false
                                    typed = ""
                                    index += 1
                                }
                            }
                        }
                    } else {
                        Button("Revelar") {
                            if mode == .writing && typed.trimmingCharacters(in: .whitespacesAndNewlines).localizedCaseInsensitiveCompare(word.term) != .orderedSame {
                                feedback = "Ainda não. A resposta era \(word.term)."
                            }
                            revealed = true
                        }
                        .buttonStyle(.borderedProminent)
                    }
                } else {
                    Text("Este baralho ainda não tem palavras.")
                }
            }
            .padding(24)
        }
        .navigationTitle("Treino livre")
    }
}

struct PersonalWordView: View {
    @EnvironmentObject private var model: AppModel
    @State private var term = ""
    @State private var translation = ""
    @State private var example = ""
    @State private var message: String?

    var body: some View {
        Form {
            TextField("Termo", text: $term)
            TextField("Tradução", text: $translation)
            TextField("Exemplo", text: $example)
            Button("Guardar palavra") {
                do {
                    try model.addPersonalWord(term: term.trimmingCharacters(in: .whitespacesAndNewlines), translation: translation.trimmingCharacters(in: .whitespacesAndNewlines), example: example)
                    message = "Palavra guardada neste aparelho."
                    term = ""; translation = ""; example = ""
                } catch {
                    message = error.localizedDescription
                }
            }
            if let message { Text(message) }
        }
        .navigationTitle("Minhas palavras")
    }
}

struct StoriesView: View {
    @State private var index = 0
    @State private var revealed = false

    var body: some View {
        let story = WorldLessons.stories[index % WorldLessons.stories.count]
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text(story.title).font(.title.bold())
                Text(story.text)
                Text(story.question).font(.headline)
                if revealed {
                    Text(story.answer)
                    Button("Próxima história") { index += 1; revealed = false }
                } else {
                    Button("Revelar") { revealed = true }.buttonStyle(.borderedProminent)
                }
            }
            .padding(24)
        }
        .navigationTitle("Histórias")
    }
}

struct ImportView: View {
    @EnvironmentObject private var model: AppModel
    @State private var name = "Meu baralho"
    @State private var source = "pt-BR"
    @State private var target = "en-US"
    @State private var preview: [CsvWord] = []
    @State private var issues: [CsvIssue] = []
    @State private var fileData: Data?
    @State private var showImporter = false
    @State private var message: String?
    @State private var revealed = false

    var body: some View {
        Form {
            TextField("Nome", text: $name)
            TextField("Idioma de origem", text: $source)
            TextField("Idioma estudado", text: $target)
            Button("Escolher arquivo CSV") { showImporter = true }
            if !issues.isEmpty {
                ForEach(issues, id: \.line) { issue in
                    Text("Linha \(issue.line): \(issue.reason)").foregroundStyle(.red)
                }
            }
            if let word = preview.first {
                Text(word.term).font(.headline)
                if revealed { Text(word.translation) } else { Button("Revelar prévia") { revealed = true } }
            }
            Button("Importar") {
                guard let fileData else { message = "Escolha um arquivo."; return }
                do {
                    let id = try model.importCSV(name: name, source: source, target: target, data: fileData)
                    model.selectDeck(id)
                    message = "Baralho importado."
                } catch let invalid as CsvInvalid {
                    issues = invalid.issues
                } catch {
                    message = error.localizedDescription
                }
            }
            if let message { Text(message) }
        }
        .navigationTitle("Importar CSV")
        .fileImporter(isPresented: $showImporter, allowedContentTypes: [.commaSeparatedText, .plainText, .data]) { result in
            do {
                let url = try result.get()
                guard url.startAccessingSecurityScopedResource() else { throw PalavraError.message("Não foi possível ler o arquivo.") }
                defer { url.stopAccessingSecurityScopedResource() }
                let data = try Data(contentsOf: url)
                fileData = data
                preview = try CsvDeckParser.parseBytes(data)
                issues = []
                revealed = false
            } catch let invalid as CsvInvalid {
                issues = invalid.issues
                preview = []
            } catch {
                message = error.localizedDescription
            }
        }
    }
}

struct CatalogView: View {
    @EnvironmentObject private var model: AppModel
    @State private var message: String?

    var body: some View {
        List(PremiumCatalog.products) { product in
            VStack(alignment: .leading, spacing: 8) {
                Text(product.name).font(.headline)
                Text(product.description)
                Text("Simulação local · sem cobrança").font(.footnote)
                Button("Simular compra única") {
                    do {
                        let id = try model.unlockPremium(product)
                        model.selectDeck(id)
                        message = "Baralho disponível neste aparelho."
                    } catch {
                        message = error.localizedDescription
                    }
                }
            }
        }
        .navigationTitle("Baralhos adicionais")
        .safeAreaInset(edge: .bottom) {
            if let message { Text(message).padding() }
        }
    }
}

struct BackupView: View {
    @EnvironmentObject private var model: AppModel
    @State private var exportURL: URL?
    @State private var showImporter = false
    @State private var message: String?

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("A cópia fica neste iPhone. O arquivo usa o mesmo formato lógico do Palavra Android.")
            Button("Preparar cópia") {
                do {
                    let data = try model.exportBackup()
                    let url = FileManager.default.temporaryDirectory.appendingPathComponent("palavra-backup.json")
                    try data.write(to: url)
                    exportURL = url
                    message = "Cópia pronta para compartilhar."
                } catch {
                    message = error.localizedDescription
                }
            }
            if let exportURL {
                ShareLink(item: exportURL) { Text("Compartilhar cópia") }
            }
            Button("Restaurar cópia") { showImporter = true }
            if let message { Text(message) }
            Spacer()
        }
        .padding(24)
        .navigationTitle("Cópia de segurança")
        .fileImporter(isPresented: $showImporter, allowedContentTypes: [.json, .data]) { result in
            do {
                let url = try result.get()
                guard url.startAccessingSecurityScopedResource() else { throw PalavraError.message("Não foi possível ler o arquivo.") }
                defer { url.stopAccessingSecurityScopedResource() }
                try model.restoreBackup(Data(contentsOf: url))
                message = "Cópia restaurada."
            } catch {
                message = error.localizedDescription
            }
        }
    }
}

struct WorldView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Image("Village").resizable().scaledToFit().clipShape(RoundedRectangle(cornerRadius: 18))
                Text("A Casa do Saber").font(.largeTitle.bold())
                Text("Um pequeno refúgio na floresta, cheio de descobertas.")
                NavigationLink("Diálogos") { QuizListView(title: "Diálogos", questions: WorldLessons.dialogues.flatMap(\.turns)) }
                NavigationLink("Gramática") { QuizListView(title: "Gramática", questions: WorldLessons.grammar) }
                NavigationLink("Palavras confundíveis") { QuizListView(title: "Confusões", questions: WorldLessons.confusions) }
                NavigationLink("Crônicas") { ChronicleView() }
                NavigationLink("Exercícios da vila") { VillageExerciseView() }
                NavigationLink("Caderno") { NotebookView() }
            }
            .padding(20)
        }
        .navigationTitle("Casa do Lobinho")
    }
}

struct QuizListView: View {
    var title: String
    var questions: [QuizQuestion]
    @State private var index = 0
    @State private var chosen: Int?
    @State private var revealed = false

    var body: some View {
        let question = questions[index % max(questions.count, 1)]
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text(question.prompt).font(.title3.bold())
                ForEach(question.options.indices, id: \.self) { option in
                    Button(question.options[option]) { chosen = option }
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                if revealed, let chosen {
                    Text(chosen == question.correct ? "Certo." : "Quase. A resposta era \(question.options[question.correct]).")
                    Text(question.explanation)
                    Button("Próxima") { index += 1; self.chosen = nil; revealed = false }
                } else {
                    Button("Revelar") { revealed = true }.disabled(chosen == nil).buttonStyle(.borderedProminent)
                }
            }
            .padding(24)
        }
        .navigationTitle(title)
    }
}

struct ChronicleView: View {
    @State private var index = 0
    @State private var revealed = false
    @State private var chosen: Int?

    var body: some View {
        let item = WorldLessons.chronicles[index % WorldLessons.chronicles.count]
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text(item.title).font(.title.bold())
                Text(item.passage)
                Text(item.question.prompt).font(.headline)
                ForEach(item.question.options.indices, id: \.self) { option in
                    Button(item.question.options[option]) { chosen = option }
                }
                if revealed, let chosen {
                    Text(chosen == item.question.correct ? "Certo." : item.question.explanation)
                    Button("Próxima crônica") { index += 1; revealed = false; self.chosen = nil }
                } else {
                    Button("Revelar") { revealed = true }.disabled(chosen == nil)
                }
            }
            .padding(24)
        }
        .navigationTitle("Crônicas")
    }
}

struct VillageExerciseView: View {
    @EnvironmentObject private var model: AppModel
    @State private var index = 0
    @State private var revealed = false
    @State private var typed = ""

    var body: some View {
        let lesson = WorldLessons.village[index % WorldLessons.village.count]
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text(lesson.title).font(.title.bold())
                Text(lesson.prompt)
                if lesson.kind == .listen, let speech = lesson.speech {
                    Button("Ouvir") { model.speech.speak(speech, language: "en-US") }
                }
                if lesson.kind == .text || lesson.kind == .journal || lesson.kind == .listen || lesson.kind == .order {
                    TextField("Sua resposta", text: $typed).textFieldStyle(.roundedBorder)
                }
                if revealed {
                    Text(lesson.answer).font(.headline)
                    Text(lesson.explanation)
                    Button("Próximo exercício") { index += 1; revealed = false; typed = "" }
                } else {
                    Button("Revelar") { revealed = true }.buttonStyle(.borderedProminent)
                }
            }
            .padding(24)
        }
        .navigationTitle("Vila")
    }
}

struct NotebookView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        List(model.notebook(), id: \.0.id) { item in
            VStack(alignment: .leading) {
                Text(item.0.term).font(.headline)
                Text(item.0.translation)
                Text("\(item.1) · erros \(item.2)").font(.footnote)
            }
        }
        .navigationTitle("Caderno")
    }
}
