package br.com.palavra.domain.billing

import java.util.Locale

data class PremiumProduct(val sku: String, val name: String, val source: String, val target: String,
    val asset: String, val count: Int, val description: String)
data class PremiumWord(val term: String, val translation: String, val example: String, val grammar: String)

/** Stable, local identities: the presence of the matching installed premium Deck is the demo entitlement. */
object PremiumCatalog {
    val products = listOf(
        PremiumProduct("en-research-v1", "Inglês — pesquisa acadêmica", "pt-BR", "en-US", "decks/premium-research.tsv", 20, "Métodos, artigos científicos e interpretação de evidências."),
        PremiumProduct("es-travel-v1", "Espanhol — situações cotidianas", "pt-BR", "es-ES", "decks/premium-spanish.tsv", 20, "Deslocamento, serviços e conversas do dia a dia.")
    )
    fun product(sku: String) = products.firstOrNull { it.sku == sku }
    fun matches(product: PremiumProduct, name: String, source: String, target: String, premium: Boolean, imported: Boolean) =
        premium && !imported && name == product.name && source == product.source && target == product.target
    fun parse(product: PremiumProduct, text: String): List<PremiumWord> {
        val lines = text.removePrefix("\uFEFF").lineSequence().filter { it.isNotBlank() }.toList()
        require(lines.firstOrNull() == "termo\ttraducao\texemplo\tclasse")
        val seen = mutableSetOf<String>()
        val words = lines.drop(1).map { line ->
            val cells = line.split('\t').map(String::trim)
            require(cells.size == 4 && cells.all(String::isNotBlank))
            require(seen.add(cells[0].lowercase(Locale.ROOT)))
            PremiumWord(cells[0], cells[1], cells[2], cells[3])
        }
        require(words.size == product.count)
        return words
    }
}
