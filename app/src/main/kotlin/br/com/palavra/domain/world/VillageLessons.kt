package br.com.palavra.domain.world

enum class VillageKind { ORDER, CHOICE, TEXT, LISTEN, VISUAL, JOURNAL }
data class VillageLesson(val title: String, val kind: VillageKind, val prompt: String, val answer: String, val explanation: String, val choices: List<String> = emptyList(), val speech: String? = null) {
    init {
        require(title.isNotBlank() && prompt.isNotBlank() && answer.isNotBlank() && explanation.isNotBlank())
        if (kind == VillageKind.ORDER) require(choices.size >= 2 && choices.groupingBy { it }.eachCount() == answer.split(" | ").groupingBy { it }.eachCount())
        if (kind == VillageKind.CHOICE || kind == VillageKind.VISUAL) require(choices.distinct().size >= 2 && answer in choices)
        if (kind == VillageKind.LISTEN) require(!speech.isNullOrBlank())
    }
}
object VillageLessons {
    val all = listOf(
        VillageLesson("Frase embaralhada",VillageKind.ORDER,"Organize uma frase natural em inglês.","I | would | like | some | tea.","Would like é uma forma educada de pedir algo.",listOf("tea.","like","I","some","would")),
        VillageLesson("Detetive gramatical",VillageKind.CHOICE,"Qual trecho precisa mudar? She go to school every day.","go","Na terceira pessoa do presente simples, go vira goes.",listOf("She","go","every day")),
        VillageLesson("Tradução contextual",VillageKind.TEXT,"Your friend says: ‘I’m down for pizza tonight.’ O que a pessoa quis dizer?","Topo comer pizza hoje à noite.","I'm down for indica disposição para participar; não significa tristeza neste contexto."),
        VillageLesson("Escuta misteriosa",VillageKind.LISTEN,"Ouça a palavra e tente dizer o significado em português.","Lareira — fireplace","Fireplace é uma lareira. Fire = fogo; place = lugar.",speech="fireplace"),
        VillageLesson("Qual não pertence?",VillageKind.CHOICE,"Qual palavra não pertence ao grupo de instrumentos musicais?","umbrella","Umbrella é guarda-chuva; as demais são instrumentos.",listOf("guitar","violin","umbrella","flute")),
        VillageLesson("Associação de imagens",VillageKind.VISUAL,"Observe a cena da biblioteca. Qual termo significa estante de livros?","bookshelf","Bookshelf combina book (livro) e shelf (prateleira).",listOf("bookshelf","fireplace","window")),
        VillageLesson("Reconstrução de diálogos",VillageKind.ORDER,"Organize os turnos de uma conversa em uma cafeteria.","Hi! What can I get you? | A tea, please. | Here you go. | Thank you!","Cumprimento, pedido, entrega e agradecimento.",listOf("Thank you!","A tea, please.","Hi! What can I get you?","Here you go.")),
        VillageLesson("Duelo de significados",VillageKind.CHOICE,"Can I ___ your pen? Quero pegar uma caneta emprestada.","borrow","Borrow = pegar emprestado; lend = emprestar.",listOf("lend","borrow","loan")),
        VillageLesson("Ditado",VillageKind.LISTEN,"Ouça a frase e escreva exatamente o que ouviu em inglês.","The library is quiet.","Quiet significa silencioso. Compare sua escrita com a frase.",speech="The library is quiet."),
        VillageLesson("Diário em inglês",VillageKind.JOURNAL,"Escreva duas frases em inglês sobre seu dia, usando o passado.","I studied English today. I drank some tea.","Este é um exemplo, não uma resposta única. Revise o passado dos verbos e a ordem das palavras.")
    )
}
