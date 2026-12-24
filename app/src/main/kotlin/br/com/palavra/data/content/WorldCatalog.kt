package br.com.palavra.data.content

data class WorldDeck(val name: String, val target: String, val asset: String, val count: Int)
object WorldCatalog {
    const val SOURCE = "pt-BR"
    val all = listOf(
        WorldDeck("Inglês — Natural e memes", "en-US", "decks/world-natural-v1.tsv", 24),
        WorldDeck("Inglês — Falsos cognatos", "en-US", "decks/world-false-friends-v1.tsv", 26),
        WorldDeck("Inglês — Palavras confundíveis", "en-US", "decks/world-confusables-v1.tsv", 19),
        WorldDeck("Inglês — Phrasal verbs", "en-US", "decks/world-phrasals-v1.tsv", 28),
        WorldDeck("Espanhol — Primeiros passos", "es-ES", "decks/world-es-basic-v1.tsv", 20),
        WorldDeck("Francês — Primeiros passos", "fr-FR", "decks/world-fr-basic-v1.tsv", 20),
        WorldDeck("Alemão — Primeiros passos", "de-DE", "decks/world-de-basic-v1.tsv", 20),
        WorldDeck("Italiano — Primeiros passos", "it-IT", "decks/world-it-basic-v1.tsv", 20),
        WorldDeck("Japonês — Primeiros passos", "ja-JP", "decks/world-ja-basic-v1.tsv", 20),
        WorldDeck("Coreano — Primeiros passos", "ko-KR", "decks/world-ko-basic-v1.tsv", 20) ,
        WorldDeck("Inglês — Casa e objetos", "en-US", "decks/village-casa-v1.tsv", 53),
        WorldDeck("Inglês — Natureza e paisagem", "en-US", "decks/village-natureza-v1.tsv", 57),
        WorldDeck("Inglês — Ações e habilidades", "en-US", "decks/village-acoes-v1.tsv", 54)
    )
}
