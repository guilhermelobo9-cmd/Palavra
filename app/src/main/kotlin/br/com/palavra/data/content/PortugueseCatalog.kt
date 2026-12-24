package br.com.palavra.data.content

/** Stable pt-BR → pt-BR identities; existing decks and review state are never overwritten. */
data class PortugueseDeck(val name: String, val asset: String, val count: Int, val description: String)
object PortugueseCatalog {
    const val SOURCE = "pt-BR"
    const val TARGET = "pt-BR"
    val cultured = PortugueseDeck("Português — Vocabulário culto e redação", "decks/pt-br-cultured-v1.tsv", 36, "Léxico formal para redação, leitura e provas.")
    val exams = PortugueseDeck("Português — Concursos (FGV, Cebraspe e FCC)", "decks/pt-br-exams-v1.tsv", 36, "Termos cobrados por FGV, Cebraspe e FCC.")
    val paronyms = PortugueseDeck("Português — Parônimos e homônimos", "decks/pt-br-paronyms-v1.tsv", 30, "Pares clássicos de concursos, com contraste de sentido.")
    val connectors = PortugueseDeck("Português — Conectivos e jurídico-administrativo", "decks/pt-br-connectors-v1.tsv", 30, "Conectivos com valor semântico e vocabulário jurídico-administrativo.")
    val all = listOf(cultured, exams, paronyms, connectors)
    fun isPublic(name: String, source: String, target: String, premium: Boolean, imported: Boolean): Boolean =
        !premium && !imported && source == SOURCE && target == TARGET && all.any { it.name == name }
}
