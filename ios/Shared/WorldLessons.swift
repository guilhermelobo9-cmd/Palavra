import Foundation

struct QuizQuestion: Equatable, Identifiable {
    var prompt: String
    var options: [String]
    var correct: Int
    var explanation: String
    var id: String { prompt }
}

struct DialogueLesson: Equatable, Identifiable {
    var title: String
    var theme: String
    var turns: [QuizQuestion]
    var id: String { title }
}

struct ChronicleLesson: Equatable, Identifiable {
    var title: String
    var passage: String
    var question: QuizQuestion
    var id: String { title }
}

struct StoryLesson: Equatable, Identifiable {
    var title: String
    var text: String
    var question: String
    var answer: String
    var id: String { title }
}

enum VillageKind: String {
    case order, choice, text, listen, visual, journal
}

struct VillageLesson: Equatable, Identifiable {
    var title: String
    var kind: VillageKind
    var prompt: String
    var answer: String
    var explanation: String
    var choices: [String]
    var speech: String?
    var id: String { title }
}

enum WorldLessons {
    static let dialogues: [DialogueLesson] = [
        DialogueLesson(title: "Cafeteria", theme: "Barista", turns: [
            QuizQuestion(prompt: "Hi! What can I get you?", options: ["I am coffee.", "I'd like a coffee, please.", "I got yesterday."], correct: 1, explanation: "I'd like é um pedido educado: eu gostaria."),
            QuizQuestion(prompt: "Would you like milk with that?", options: ["Yes, please.", "I am milk.", "At the station."], correct: 0, explanation: "Yes, please aceita a oferta com educação."),
            QuizQuestion(prompt: "For here or to go?", options: ["It's Monday.", "I'm a drink.", "To go, please."], correct: 2, explanation: "To go significa para levar.")
        ]),
        DialogueLesson(title: "Aeroporto", theme: "Viajante", turns: [
            QuizQuestion(prompt: "May I see your boarding pass?", options: ["It rains.", "Here it is.", "I sleep."], correct: 1, explanation: "Here it is = aqui está."),
            QuizQuestion(prompt: "Do you have any bags to check?", options: ["Yes, one suitcase.", "My gate is happy.", "No, I am a bag."], correct: 0, explanation: "To check a bag = despachar a mala."),
            QuizQuestion(prompt: "Your gate is B12. Boarding starts at six.", options: ["I don't six.", "This is a suitcase.", "Thank you. Where is gate B12?"], correct: 2, explanation: "Uma pergunta natural para localizar o portão.")
        ]),
        DialogueLesson(title: "Hotel", theme: "Viajante", turns: [
            QuizQuestion(prompt: "Good evening. Do you have a reservation?", options: ["Yes, under Silva.", "I have evening.", "At yesterday."], correct: 0, explanation: "Under Silva indica o sobrenome da reserva."),
            QuizQuestion(prompt: "Could I see your ID?", options: ["I am an ID.", "Of course, here you go.", "No, the room."], correct: 1, explanation: "Here you go é usado ao entregar algo."),
            QuizQuestion(prompt: "Breakfast is served from seven to ten.", options: ["I serve yesterday.", "The bed is food.", "Great, thank you."], correct: 2, explanation: "Great, thank you confirma de forma cordial.")
        ])
    ]

    static let grammar: [QuizQuestion] = [
        QuizQuestion(prompt: "She ___ to work every day.", options: ["go", "goes", "going"], correct: 1, explanation: "No presente simples, he/she/it geralmente recebe -s no verbo; go vira goes."),
        QuizQuestion(prompt: "Yesterday I ___ a book.", options: ["readed", "reading", "read"], correct: 2, explanation: "Read é irregular; no passado mantém a grafia, com pronúncia diferente."),
        QuizQuestion(prompt: "There ___ two chairs in the room.", options: ["are", "is", "am"], correct: 0, explanation: "There are acompanha substantivos no plural."),
        QuizQuestion(prompt: "I have lived here ___ 2020.", options: ["for", "since", "during"], correct: 1, explanation: "Since marca o ponto inicial; for marca a duração."),
        QuizQuestion(prompt: "Could you give me ___ advice?", options: ["an", "many", "some"], correct: 2, explanation: "Advice é incontável; some advice é natural.")
    ]

    static let confusions: [QuizQuestion] = [
        QuizQuestion(prompt: "I didn't ___ it was midnight.", options: ["realize", "resume", "pretend"], correct: 0, explanation: "Realize = perceber; não realizar uma tarefa."),
        QuizQuestion(prompt: "The lack of sleep can ___ attention.", options: ["effect", "affect", "except"], correct: 1, explanation: "Affect é o verbo afetar; effect geralmente é substantivo."),
        QuizQuestion(prompt: "The classroom was completely ___. Nobody spoke.", options: ["quite", "quit", "quiet"], correct: 2, explanation: "Quiet = silencioso; quite = bastante; quit = desistir/sair."),
        QuizQuestion(prompt: "Can I ___ your pen for a minute?", options: ["borrow", "lend", "loose"], correct: 0, explanation: "Borrow = pegar emprestado; lend = emprestar a alguém.")
    ]

    static let chronicles: [ChronicleLesson] = [
        ChronicleLesson(title: "1 · A carta perdida", passage: "The little wolf found a dusty letter beneath an empty shelf. It described a library hidden beyond the forest. He packed a notebook and a lantern before leaving.", question: QuizQuestion(prompt: "What did the wolf pack?", options: ["A guitar and a map.", "A notebook and a lantern.", "A blanket and a cup."], correct: 1, explanation: "Ele levou um caderno e uma lanterna.")),
        ChronicleLesson(title: "2 · A ponte de pedra", passage: "A stream blocked the path. A fox offered directions to an old stone bridge. The wolf thanked her and crossed carefully.", question: QuizQuestion(prompt: "Who helped the wolf?", options: ["A fox.", "A bear.", "An owl."], correct: 0, explanation: "A raposa indicou o caminho.")),
        ChronicleLesson(title: "6 · Um lar para o saber", passage: "The wolf returned home and placed the first book on a shelf. He knew the library would grow slowly, one word at a time. He smiled and went to sleep.", question: QuizQuestion(prompt: "How would the library grow?", options: ["By buying coins.", "All at once.", "One word at a time."], correct: 2, explanation: "A biblioteca cresceria uma palavra de cada vez."))
    ]

    static let stories: [StoryLesson] = [
        StoryLesson(title: "A delayed train", text: "Mia arrived at the station at seven. Her train was delayed, so she bought a cup of tea and read a book while she waited.", question: "What did Mia do while waiting?", answer: "She bought tea and read a book. (Comprou chá e leu um livro.)"),
        StoryLesson(title: "A quiet library", text: "Leo wanted to finish his homework. His apartment was noisy, so he went to the library, where he found a quiet desk near the window.", question: "Why did Leo go to the library?", answer: "Because his apartment was noisy. (Porque seu apartamento estava barulhento.)"),
        StoryLesson(title: "The concert", text: "Nora and Sam planned to see their favorite band. The opening act started early, but they arrived in time for the headliner.", question: "Which performance did they arrive in time for?", answer: "The headliner. (A atração principal.)")
    ]

    static let village: [VillageLesson] = [
        VillageLesson(title: "Frase embaralhada", kind: .order, prompt: "Organize uma frase natural em inglês.", answer: "I | would | like | some | tea.", explanation: "Would like é uma forma educada de pedir algo.", choices: ["tea.", "like", "I", "some", "would"], speech: nil),
        VillageLesson(title: "Detetive gramatical", kind: .choice, prompt: "Qual trecho precisa mudar? She go to school every day.", answer: "go", explanation: "Na terceira pessoa do presente simples, go vira goes.", choices: ["She", "go", "every day"], speech: nil),
        VillageLesson(title: "Tradução contextual", kind: .text, prompt: "Your friend says: ‘I’m down for pizza tonight.’ O que a pessoa quis dizer?", answer: "Topo comer pizza hoje à noite.", explanation: "I'm down for indica disposição para participar; não significa tristeza neste contexto.", choices: [], speech: nil),
        VillageLesson(title: "Escuta misteriosa", kind: .listen, prompt: "Ouça a palavra e tente dizer o significado em português.", answer: "Lareira — fireplace", explanation: "Fireplace é uma lareira. Fire = fogo; place = lugar.", choices: [], speech: "fireplace"),
        VillageLesson(title: "Qual não pertence?", kind: .choice, prompt: "Qual palavra não pertence ao grupo de instrumentos musicais?", answer: "umbrella", explanation: "Umbrella é guarda-chuva; as demais são instrumentos.", choices: ["guitar", "violin", "umbrella", "flute"], speech: nil),
        VillageLesson(title: "Diário em inglês", kind: .journal, prompt: "Escreva duas frases em inglês sobre seu dia, usando o passado.", answer: "I studied English today. I drank some tea.", explanation: "Este é um exemplo, não uma resposta única. Revise o passado dos verbos e a ordem das palavras.", choices: [], speech: nil)
    ]
}
