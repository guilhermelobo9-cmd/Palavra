package br.com.palavra.data.content

import br.com.palavra.data.repository.NewWord
import java.util.Locale

/** Internal asset format, not the public CSV importer of stage 8. */
object BundledDeckParser {
    const val COUNT = 120
    private val header = listOf("termo", "traducao", "exemplo", "classeGramatical", "tags")
    private val classes = setOf("verbo", "substantivo", "adjetivo", "advérbio", "conjunção", "preposição", "expressão", "expressão informal", "expressão idiomática",
        "locução verbal", "locução verbal informal", "gíria / verbo", "gíria / substantivo", "gíria / adjetivo",
        "gíria / advérbio", "gíria / expressão", "gíria / interjeição", "gíria / locução verbal",
        "adjetivo informal", "substantivo informal", "verbo informal", "abreviação informal")
    fun parse(text: String, expectedCount: Int = COUNT): List<NewWord> {
        require(expectedCount > 0)
        val lines = text.removePrefix("\uFEFF").lineSequence().toList().dropLastWhile { it.isEmpty() }
        require(lines.firstOrNull()?.split('\t') == header) { "Cabeçalho inválido no baralho embarcado." }
        val seen = mutableSetOf<String>()
        val words = lines.drop(1).mapIndexed { index, line ->
            val n = index + 2
            val fields = line.split('\t').map { it.trim() }
            require(fields.size == 5 && fields.all { it.isNotBlank() }) { "Linha $n: cinco campos obrigatórios." }
            val (term, translation, example, grammar, tags) = fields
            require(seen.add(term.lowercase(Locale.ROOT))) { "Linha $n: termo duplicado." }
            require(grammar in classes) { "Linha $n: classe gramatical inválida." }
            val tagList = tags.split('|').map { it.trim() }
            require(tagList.all { it.isNotBlank() }) { "Linha $n: tag vazia." }
            NewWord(term, translation, example, grammar, tagList)
        }
        require(words.size == expectedCount) { "Esperadas $expectedCount palavras; encontradas ${words.size}." }
        return words
    }
}
