package br.com.palavra.domain.world

/** All lessons are authored locally. Answers and explanations are rendered only on explicit reveal. */
data class Question(val prompt: String, val options: List<String>, val correct: Int, val explanation: String) {
    init { require(prompt.isNotBlank() && options.size >= 2 && options.distinct().size == options.size && correct in options.indices && explanation.isNotBlank()) }
}
data class Dialogue(val title: String, val theme: String, val turns: List<Question>)
data class Chronicle(val title: String, val passage: String, val question: Question)
data class MemoryAid(val term: String, val symbol: String, val association: String)
object WorldLessons {
    private fun q(p: String, a: String, b: String, c: String, index: Int, e: String) = Question(p, listOf(a,b,c), index,e)
    val dialogues = listOf(
        Dialogue("Cafeteria", "Barista", listOf(
            q("Hi! What can I get you?", "I am coffee.", "I'd like a coffee, please.", "I got yesterday.",1,"I'd like é um pedido educado: eu gostaria."),
            q("Would you like milk with that?", "Yes, please.", "I am milk.", "At the station.",0,"Yes, please aceita a oferta com educação."),
            q("For here or to go?", "It's Monday.", "I'm a drink.", "To go, please.",2,"To go significa para levar."))),
        Dialogue("Aeroporto", "Viajante", listOf(
            q("May I see your boarding pass?", "It rains.", "Here it is.", "I sleep.",1,"Here it is = aqui está."),
            q("Do you have any bags to check?", "Yes, one suitcase.", "My gate is happy.", "No, I am a bag.",0,"To check a bag = despachar a mala."),
            q("Your gate is B12. Boarding starts at six.", "I don't six.", "This is a suitcase.", "Thank you. Where is gate B12?",2,"Uma pergunta natural para localizar o portão."))),
        Dialogue("Hotel", "Viajante", listOf(
            q("Good evening. Do you have a reservation?", "Yes, under Silva.", "I have evening.", "At yesterday.",0,"Under Silva indica o sobrenome da reserva."),
            q("Could I see your ID?", "I am an ID.", "Of course, here you go.", "No, the room.",1,"Here you go é usado ao entregar algo."),
            q("Breakfast is served from seven to ten.", "I serve yesterday.", "The bed is food.", "Great, thank you.",2,"Great, thank you confirma de forma cordial."))),
        Dialogue("Entrevista de trabalho", "Professor", listOf(
            q("Could you tell me a little about yourself?", "I have experience working with teams.", "Yes, the clock.", "I am a tomorrow.",0,"Uma resposta adequada descreve experiência."),
            q("Why are you interested in this role?", "Role is a chair.", "I am yesterday.", "I'd like to develop my skills.",2,"Would like expressa desejo; skills = habilidades."),
            q("Do you have any questions for us?", "No, I questions.", "What does a typical day look like?", "My question is blue.",1,"Uma pergunta natural sobre a rotina da vaga."))),
        Dialogue("Equipe multiplayer", "Gamer", listOf(
            q("We're low on health. Can you cover me?", "Sure, I've got your back.", "I am the keyboard.", "Yesterday is a cover.",0,"I've got your back = estou te dando cobertura."),
            q("Should we push or fall back?", "Push is purple.", "Let's fall back and regroup.", "I am a door.",1,"Fall back = recuar; regroup = reagrupar."),
            q("Nice save!", "I save tomorrow.", "Where is a plane?", "Thanks! Good teamwork.",2,"Good teamwork elogia a cooperação."))),
        Dialogue("Consulta de saúde", "Cuidador", listOf(
            q("How have you been feeling lately?", "I've been feeling tired.", "I'm a doctor tomorrow.", "The room feels a book.",0,"I've been feeling descreve como você tem se sentido."),
            q("When did the symptoms start?", "My symptoms are a chair.", "About three days ago.", "I don't yesterday.",1,"Ago indica tempo passado: há três dias."),
            q("Is there anything else you'd like to mention?", "I am a mention.", "The wall is anything.", "Yes, I have trouble sleeping.",2,"Trouble sleeping significa dificuldade para dormir.")))
    )
    val grammar = listOf(
        q("She ___ to work every day.","go","goes","going",1,"No presente simples, he/she/it geralmente recebe -s no verbo; go vira goes."),
        q("Yesterday I ___ a book.","readed","reading","read",2,"Read é irregular; no passado mantém a grafia, com pronúncia diferente."),
        q("There ___ two chairs in the room.","are","is","am",0,"There are acompanha substantivos no plural."),
        q("I have lived here ___ 2020.","for","since","during",1,"Since marca o ponto inicial; for marca a duração."),
        q("Could you give me ___ advice?","an","many","some",2,"Advice é incontável; some advice é natural."),
        q("This book is ___ than that one.","more interesting","interestinger","most interesting",0,"Adjetivos longos geralmente usam more no comparativo."),
        q("If it rains, we ___ at home.","stayed","will stay","staying",1,"First conditional: if + presente, will + verbo na oração principal."),
        q("The letter ___ yesterday.","was sent","sent by","is send",0,"Voz passiva no passado: was/were + particípio."),
        q("I'm looking forward to ___ you.","see","saw","seeing",2,"Depois da expressão look forward to, usa-se gerúndio."),
        q("He asked me where I ___.","live I","lived","did lived",1,"Discurso indireto usa ordem afirmativa; aqui lived indica recuo temporal."),
        q("I wish I ___ more time.","had","have","having",0,"Wish + passado expressa um desejo contrário à situação presente."),
        q("Neither answer ___ correct.","are","be","is",2,"Neither answer é um sujeito singular e pede is.")
    )
    val confusions = listOf(
        q("I didn't ___ it was midnight.","realize","resume","pretend",0,"Realize = perceber; não realizar uma tarefa."),
        q("You said it was open, but ___, the office is closed.","occasionally","eventually","actually",2,"Actually = na verdade; currently = atualmente. Aqui a pessoa corrige uma informação anterior."),
        q("The lack of sleep can ___ attention.","effect","affect","except",1,"Affect é o verbo afetar; effect geralmente é substantivo."),
        q("We walked ___ the forest to reach the cabin.","though","through","thought",1,"Through indica atravessar; though = embora; thought = pensamento/passado de think."),
        q("The classroom was completely ___. Nobody spoke.","quite","quit","quiet",2,"Quiet = silencioso; quite = bastante; quit = desistir/sair."),
        q("Can I ___ your pen for a minute?", "borrow","lend","loose",0,"Borrow = pegar emprestado; lend = emprestar a alguém."),
        q("I bought the novel at a ___, not a public library.","factory","bookstore","lecture",1,"Bookstore = livraria; library = biblioteca."),
        q("This rope is too ___. Tighten it, please.","lose","loss","loose",2,"Loose é frouxo; lose é perder."),
        q("We need to buy pens and paper. Let's find a ___ shop.","stationery","stationary","station",0,"Stationery = papelaria; stationary = imóvel."),
        q("She gave me a nice ___ about my presentation.","complement","compliment","complaint",1,"Compliment = elogio; complement = algo que completa.")
    )
    val chronicles = listOf(
        Chronicle("1 · A carta perdida", "The little wolf found a dusty letter beneath an empty shelf. It described a library hidden beyond the forest. He packed a notebook and a lantern before leaving.",q("What did the wolf pack?","A guitar and a map.","A notebook and a lantern.","A blanket and a cup.",1,"Ele levou um caderno e uma lanterna.")),
        Chronicle("2 · A ponte de pedra", "A stream blocked the path. A fox offered directions to an old stone bridge. The wolf thanked her and crossed carefully.",q("Who helped the wolf?","A fox.","A bear.","An owl.",0,"A raposa indicou o caminho.")),
        Chronicle("3 · O trem das palavras", "At a small station, the wolf boarded a train. Each passenger carried a word from a different language. He listened closely to their stories.",q("What did each passenger carry?","A suitcase of coins.","A flower.","A word from a different language.",2,"Cada passageiro carregava uma palavra de um idioma diferente.")),
        Chronicle("4 · A livraria da chuva", "Rain fell as the wolf reached a village. A bookseller invited him inside and offered a warm cup of tea. Between two books, he discovered a clue to the hidden library.",q("Where did he find a clue?","Between two books.","Inside the cup.","Under a tree.",0,"A pista estava entre dois livros.")),
        Chronicle("5 · A sala silenciosa", "The library door opened to a quiet hall. The shelves were almost empty, but a note explained that every remembered word would become a new book.",q("What would become a new book?","Every lantern.","Every remembered word.","Every train ticket.",1,"Cada palavra lembrada se tornaria um livro.")),
        Chronicle("6 · Um lar para o saber", "The wolf returned home and placed the first book on a shelf. He knew the library would grow slowly, one word at a time. He smiled and went to sleep.",q("How would the library grow?","By buying coins.","All at once.","One word at a time.",2,"A biblioteca cresceria uma palavra de cada vez."))
    )
    val aids = listOf(
        MemoryAid("through","🚇","Imagine atravessar um túnel, entrando de um lado e saindo do outro."),
        MemoryAid("thought","💭","Associe a uma nuvem de pensamento: thought é o pensamento ou o passado de think."),
        MemoryAid("tough","🪨","Uma pedra dura lembra tough: resistente ou difícil."),
        MemoryAid("borrow","🤝","Você recebe algo emprestado. Para devolver depois, pense em pegar primeiro."),
        MemoryAid("lend","📚","Você estende a mão oferecendo seu livro a alguém."),
        MemoryAid("library","🏛","Visualize estantes de uma biblioteca pública, onde se empresta livros."),
        MemoryAid("bookstore","🛍","Imagine comprar um livro numa loja: book + store."),
        MemoryAid("quiet","🤫","Imagine alguém pedindo silêncio numa sala de leitura."),
        MemoryAid("loose","🪢","Uma corda frouxa; loose descreve aquilo que não está apertado."),
        MemoryAid("stationery","✏","Pense em papelaria, papel e lápis. Stationary, com a, significa imóvel.")
    )
    fun aid(term: String): MemoryAid? = aids.firstOrNull { it.term.equals(term.trim(), true) }
    fun room(hour: Int): String { require(hour in 0..23); return when(hour) { in 6..11 -> "Manhã"; in 12..17 -> "Tarde"; in 18..22 -> "Noite"; else -> "Madrugada" } }
}
