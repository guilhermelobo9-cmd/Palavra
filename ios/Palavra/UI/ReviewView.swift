import SwiftUI

struct ReviewView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("Revisão").font(.largeTitle.bold())
                if let stimulus = model.stimulus {
                    Text(stimulus.term).font(.largeTitle.bold())
                    if let grammar = stimulus.grammar { Text(grammar) }
                    if let example = stimulus.example { Text(example).italic() }
                    Button("Ouvir pronúncia · offline") { model.speakCurrentTerm() }
                    if let answer = model.answer {
                        Text(answer.translation).font(.title2)
                        HStack {
                            ForEach(Rating.allCases, id: \.self) { rating in
                                Button(rating.title) { model.rate(rating) }
                                    .buttonStyle(.borderedProminent)
                            }
                        }
                    } else {
                        Button("Revelar") { model.revealCurrent() }
                            .buttonStyle(.borderedProminent)
                    }
                    Button("Depois") { model.postpone() }
                } else {
                    Text("Nenhum cartão aberto. Comece a revisão dentro da janela de estudo.")
                    Button("Começar revisão deste ciclo") { model.beginReview() }
                        .buttonStyle(.borderedProminent)
                }
                if let error = model.error { Text(error).foregroundStyle(.red) }
                if let speech = model.speechMessage { Text(speech).font(.footnote) }
            }
            .padding(24)
        }
        .navigationTitle("Revisão")
        .onAppear {
            if model.stimulus == nil { model.beginReview() }
        }
        .onDisappear { model.speech.stop() }
    }
}
