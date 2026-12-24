package br.com.palavra.data.content

/** Stable identities; the original exam deck and review state are never overwritten. */
data class FreeStudyDeck(val name: String, val asset: String, val count: Int, val description: String)
object FreeStudyCatalog {
    const val SOURCE = "pt-BR"
    const val TARGET = "en-US"
    val exams = FreeStudyDeck("Inglês para provas e concursos", "decks/en-us-exams-v1.tsv", 120, "Leitura acadêmica e provas.")
    val everyday = FreeStudyDeck("Inglês do cotidiano", "decks/en-us-everyday-v1.tsv", 100, "Conversas, viagens, compras, casa e trabalho.")
    val slang = FreeStudyDeck("Inglês — Slangs e expressões", "decks/en-us-slang-v1.tsv", 100, "Gírias, expressões idiomáticas, internet, jogos e conversas informais.")
    val gamer = FreeStudyDeck("Gamer English", "decks/en-us-gamer-v1.tsv", 20, "Jogos, RPG e comunicação multiplayer. · B1 (estimado).")
    val music = FreeStudyDeck("Music English", "decks/en-us-music-v1.tsv", 20, "Música, ensaios e shows. · B1 (estimado).")
    val travel = FreeStudyDeck("Travel English", "decks/en-us-travel-v1.tsv", 20, "Aeroporto, hospedagem e transporte. · A2 (estimado).")
    val street = FreeStudyDeck("Street English", "decks/en-us-street-v1.tsv", 20, "Inglês coloquial, com contexto de uso. · B1 (estimado).")
    val psychology = FreeStudyDeck("Psychology English", "decks/en-us-psychology-v1.tsv", 20, "Psicologia e saúde mental. · B2 (estimado).")
    val business = FreeStudyDeck("Business English", "decks/en-us-business-v1.tsv", 20, "Reuniões, projetos e trabalho. · B1 (estimado).")
    val cinema = FreeStudyDeck("Cinema English", "decks/en-us-cinema-v1.tsv", 20, "Filmes, séries e produção audiovisual. · B1 (estimado).")
    val academic = FreeStudyDeck("Academic English", "decks/en-us-academic-v1.tsv", 20, "Leitura de artigos e metodologia. · B2 (estimado).")
    val relationship = FreeStudyDeck("Relationship English", "decks/en-us-relationship-v1.tsv", 20, "Afetos, limites e comunicação. · B1 (estimado).")
    val survival = FreeStudyDeck("Survival English", "decks/en-us-survival-v1.tsv", 20, "Frases essenciais para pedir ajuda e se comunicar. · A1 (estimado).")
    val all = listOf(exams, everyday, slang, gamer, music, travel, street, psychology, business, cinema, academic, relationship, survival)
    val additions = all.drop(1)
    fun isPublic(name: String, source: String, target: String, premium: Boolean, imported: Boolean): Boolean =
        !premium && !imported && source == SOURCE && target == TARGET && all.any { it.name == name }
}
