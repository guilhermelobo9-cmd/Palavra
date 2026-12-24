package br.com.palavra

import br.com.palavra.data.content.BundledDeckParser
import br.com.palavra.data.content.PortugueseCatalog
import org.junit.Test
import java.io.File

class PortugueseCatalogTest {
    private fun asset(path: String) = listOf(File("src/main/assets/$path"), File("app/src/main/assets/$path")).first { it.isFile }.readText()
    @Test fun fourPortugueseDecksAreCompleteAndPublic() {
        val seen = mutableSetOf<String>()
        check(PortugueseCatalog.all.size == 4)
        for (spec in PortugueseCatalog.all) {
            val words = BundledDeckParser.parse(asset(spec.asset), spec.count)
            check(words.size == spec.count)
            check(words.all { it.exemplo?.isNotBlank() == true && it.classeGramatical?.isNotBlank() == true && it.tags.isNotEmpty() })
            check(words.all { seen.add(it.termo.lowercase()) })
            check(PortugueseCatalog.isPublic(spec.name, "pt-BR", "pt-BR", false, false))
            check(!PortugueseCatalog.isPublic(spec.name, "pt-BR", "en-US", false, false))
        }
        check(seen.size == PortugueseCatalog.all.sumOf { it.count })
    }
    @Test fun classicExamPairsArePresent() {
        val words = BundledDeckParser.parse(asset(PortugueseCatalog.paronyms.asset), PortugueseCatalog.paronyms.count)
        val terms = words.map { it.termo.lowercase() }.joinToString("\n")
        listOf("ratificar", "retificar", "eminente", "iminente", "descrição", "discrição", "deferir", "diferir", "flagrante", "fragrante").forEach {
            check(it in terms) { "faltou $it" }
        }
    }
}
