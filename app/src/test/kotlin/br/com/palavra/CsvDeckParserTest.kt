package br.com.palavra

import br.com.palavra.data.content.*
import org.junit.Test
import java.io.ByteArrayInputStream

class CsvDeckParserTest {
    private val header = "termo,traducao,exemplo,tags\n"
    private fun invalid(text: String): List<CsvIssue> = try {
        CsvDeckParser.parse(text); error("Expected rejection")
    } catch (e: CsvInvalid) { e.issues }
    @Test fun commaAndEmptyOptionalFields() {
        val w = CsvDeckParser.parse(header + "achieve,alcançar,,\n").words.single()
        check(w.term == "achieve" && w.translation == "alcançar" && w.example == null && w.tags.isEmpty())
    }
    @Test fun semicolonBomAndCrLf() {
        val w = CsvDeckParser.parse("\uFEFFtermo;traducao;exemplo;tags\r\n猫;gato;\"猫, 犬\";\"animais;substantivo\"\r\n").words.single()
        check(w.term == "猫" && w.example == "猫, 犬" && w.tags == listOf("animais", "substantivo"))
    }
    @Test fun quotesCommaAndEscapedQuotes() {
        val w = CsvDeckParser.parse(header + "word,\"palavra, termo\",\"He said \"\"word\"\".\",\"x,y\"").words.single()
        check(w.translation == "palavra, termo" && w.example == "He said \"word\"." && w.tags == listOf("x","y"))
    }
    @Test fun multilineAndPhysicalLineNumbers() {
        val csv = header + "one,um,\"first\nsecond\",a\n\ntwo,dois,,b\nthree,,,c"
        check(invalid(csv).single().line == 6)
        val valid = CsvDeckParser.parse(csv.substringBefore("three")).words
        check(valid.map { it.line } == listOf(2,5) && valid.first().example == "first\nsecond")
    }
    @Test fun reorderedHeader() {
        val w = CsvDeckParser.parse("tags,exemplo,traducao,termo\na,,livro,book").words.single()
        check(w.term == "book" && w.translation == "livro")
    }
    @Test fun badHeaders() {
        listOf("", "term,translation,example,tags", "termo,traducao,tags,tags", "termo;traducao,exemplo;tags", "termo,traducao,exemplo,tags,extra").forEach {
            check(invalid(it + "\na,b,c,d").single().line == 1)
        }
    }
    @Test fun missingFieldsAndBadColumnCounts() {
        val issues = invalid(header + ",um,,\nword,,,\nwrong,dois\nextra,a,b,c,d")
        check(issues.map { it.line } == listOf(2,3,4,5))
        check(issues[0].reason.contains("Termo") && issues[1].reason.contains("Tradução"))
    }
    @Test fun duplicatesCaseWhitespaceAndUnicode() {
        val issues = invalid(header + "École,escola,,\n e\u0301cole ,escola,,\nBOOK,livro,,\nbook,livro,,")
        check(issues.map { it.line } == listOf(3,5) && issues[0].reason.contains("linha 2"))
        check(issues.none { it.reason.contains("escola") })
    }
    @Test fun malformedQuotes() {
        check(invalid(header + "a,b,\"not closed,").single().line == 2)
        check(invalid(header + "a,b,\"quoted\"x,").single().line == 2)
        check(invalid(header + "a,b,not\"quoted,").single().line == 2)
    }
    @Test fun emptyAndBlankLines() {
        check(invalid(header + "\n\n").single().reason.contains("Nenhuma"))
        check(CsvDeckParser.parse(header + "\na,b,,\n\n").words.size == 1)
    }
    @Test fun strictUtf8AndLine() {
        val bytes = (header + "a,b,,\n").toByteArray() + byteArrayOf(0xC3.toByte(),0x28)
        val issue = try { CsvDeckParser.parseBytes(bytes); error("Expected rejection") } catch(e: CsvInvalid) { e.issues.single() }
        check(issue.line == 3 && issue.reason.contains("UTF-8"))
        check(CsvDeckParser.read(ByteArrayInputStream((header + "été,verão,,").toByteArray())).words.single().term == "été")
    }
    @Test fun limitsAndControls() {
        check(invalid(header + "a".repeat(201) + ",b,,").single().reason.contains("200"))
        check(invalid(header + "a,b,\u0000,").single().reason.contains("controle"))
        check(invalid(header + (1..5001).joinToString("\n") { "word$it,b,," }).single().line == 5002)
        check(runCatching { CsvDeckParser.read(ByteArrayInputStream(ByteArray(CsvDeckParser.MAX_BYTES+1))) }.exceptionOrNull() is CsvInvalid)
    }
    @Test fun tagsDeduplicated() {
        check(CsvDeckParser.parse(header + "a,b,,\"One|one;Two,three\"").words.single().tags == listOf("One","Two","three"))
    }
    @Test fun languageAndName() {
        check(ImportDeckRules.language("PT-br") == "pt-BR")
        check(ImportDeckRules.error("Meu baralho","pt-BR","ja-JP") == null)
        check(ImportDeckRules.error("x","pt-br","PT-BR") == null)
        check(ImportDeckRules.error("Vocabulário","pt-BR","pt-BR") == null)
        check(ImportDeckRules.error("x","pt_BR","en-US") != null)
        check(ImportDeckRules.error("","pt-BR","en-US") != null)
        check(ImportDeckRules.error("x","und","en-US") != null)
    }
}
