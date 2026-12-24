package br.com.palavra.data.content

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.text.Normalizer
import java.util.Locale
import java.util.IllformedLocaleException
import java.io.InputStream
import java.io.ByteArrayOutputStream

/** Physical, 1-based line number; never includes user content or translations in errors. */
data class CsvIssue(val line: Int, val reason: String)
class CsvInvalid(val issues: List<CsvIssue>) : IllegalArgumentException("CSV inválido")
data class CsvWord(val line: Int, val term: String, val translation: String, val example: String?, val tags: List<String>)
class ValidatedCsv internal constructor(val words: List<CsvWord>)

object CsvDeckParser {
    const val MAX_BYTES = 2 * 1024 * 1024
    const val MAX_WORDS = 5000
    private val columns = listOf("termo", "traducao", "exemplo", "tags")
    private data class Row(val line: Int, val cells: List<String>)
    internal fun key(value: String): String = Normalizer.normalize(value.trim(), Normalizer.Form.NFC).lowercase(Locale.ROOT)
    private fun fail(line: Int, reason: String): Nothing = throw CsvInvalid(listOf(CsvIssue(line, reason)))

    fun read(input: InputStream): ValidatedCsv {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            if (out.size() + n > MAX_BYTES) fail(1, "Arquivo maior que 2 MB.")
            out.write(buffer, 0, n)
        }
        return parseBytes(out.toByteArray())
    }
    fun parseBytes(bytes: ByteArray): ValidatedCsv {
        if (bytes.size > MAX_BYTES) fail(1, "Arquivo maior que 2 MB.")
        val input = ByteBuffer.wrap(bytes)
        val decoded = try {
            Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(input).toString()
        } catch (_: java.nio.charset.CharacterCodingException) {
            val prefix = String(bytes, 0, input.position(), Charsets.UTF_8)
            fail(prefix.replace("\r\n", "\n").replace('\r', '\n').count { it == '\n' } + 1,
                "Codificação inválida. Salve o arquivo como UTF-8.")
        }
        return parse(decoded)
    }
    fun parse(text: String): ValidatedCsv {
        val normalized = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        // The header names contain neither separator, so a valid parsed header uniquely determines it.
        val first = normalized.substringBefore('\n')
        val delimiter = when {
            first.contains(';') && !first.contains(',') -> ';'
            first.contains(',') && !first.contains(';') -> ','
            else -> fail(1, "Cabeçalho inválido. Use termo, traducao, exemplo, tags com um único separador.")
        }
        val rows = scan(normalized, delimiter)
        val header = rows.firstOrNull() ?: fail(1, "Arquivo vazio.")
        val names = header.cells.map(::key)
        if (names.size != 4 || names.toSet() != columns.toSet()) fail(header.line, "Cabeçalho deve conter exatamente termo, traducao, exemplo e tags, sem repetição.")
        val order = columns.map { names.indexOf(it) }
        val issues = mutableListOf<CsvIssue>()
        val words = mutableListOf<CsvWord>()
        val seen = mutableMapOf<String, Int>()
        val records = rows.drop(1)
        if (records.size > MAX_WORDS) fail(records[MAX_WORDS].line, "Limite de 5.000 palavras por arquivo.")
        for (r in records) {
            if (r.cells.size != 4) { issues += CsvIssue(r.line, "Esperadas 4 colunas; encontradas ${r.cells.size}."); continue }
            val (term, translation, example, tags) = order.map { r.cells[it].trim() }
            val reasons = mutableListOf<String>()
            if (term.isBlank()) reasons += "Termo obrigatório."
            if (translation.isBlank()) reasons += "Tradução obrigatória."
            if (term.length > 200) reasons += "Termo excede 200 caracteres."
            if (translation.length > 1000) reasons += "Tradução excede 1.000 caracteres."
            if (example.length > 2000) reasons += "Exemplo excede 2.000 caracteres."
            if (tags.length > 500) reasons += "Tags excedem 500 caracteres."
            if (r.cells.any { cell -> cell.any { it.isISOControl() && it != '\n' && it != '\t' } }) reasons += "Caractere de controle inválido."
            if (term.isNotBlank()) seen.putIfAbsent(key(term), r.line)?.let { reasons += "Termo duplicado (primeira ocorrência na linha $it)." }
            if (reasons.isNotEmpty()) issues += CsvIssue(r.line, reasons.joinToString(" "))
            else words += CsvWord(r.line, term, translation, example.ifBlank { null }, tags.split('|', ',', ';').map { it.trim() }.filter { it.isNotBlank() }.distinctBy(::key))
        }
        if (issues.isNotEmpty()) throw CsvInvalid(issues)
        if (words.isEmpty()) fail(header.line + 1, "Nenhuma palavra para importar.")
        return ValidatedCsv(words.toList())
    }

    // Strict CSV state machine: quoted separators/newlines and doubled quotes are supported.
    private fun scan(text: String, delimiter: Char): List<Row> {
        val rows = mutableListOf<Row>(); val cells = mutableListOf<String>(); val field = StringBuilder()
        var line = 1; var rowLine = 1; var state = 0; var i = 0; var touched = false
        // state: 0 start, 1 bare, 2 quoted, 3 after closing quote
        fun finishField() { cells += field.toString(); field.setLength(0); state = 0 }
        fun finishRow() {
            if (touched) {
                if (rows.size >= MAX_WORDS + 1) fail(rowLine, "Limite de 5.000 palavras por arquivo.")
                finishField(); rows += Row(rowLine, cells.toList())
            }
            cells.clear(); field.setLength(0); state = 0; touched = false
        }
        while (i < text.length) {
            val c = text[i++]
            when {
                state == 2 -> {
                    if (c == '"') {
                        if (i < text.length && text[i] == '"') { field.append('"'); i++ } else state = 3
                    } else { field.append(c); if (c == '\n') line++ }
                }
                c == '\n' -> { finishRow(); line++; rowLine = line }
                c == delimiter -> { touched = true; finishField() }
                state == 3 -> fail(line, "Caractere inesperado após aspas de fechamento.")
                c == '"' -> { if (state != 0) fail(line, "Aspas dentro de campo não delimitado."); touched = true; state = 2 }
                else -> { touched = true; state = 1; field.append(c) }
            }
        }
        if (state == 2) fail(rowLine, "Campo entre aspas não foi fechado.")
        finishRow()
        return rows
    }
}

object ImportDeckRules {
    fun language(raw: String): String? = try {
        Locale.Builder().setLanguageTag(raw.trim()).build().takeIf { it.language.isNotBlank() && it.language != "und" }?.toLanguageTag()
    } catch (_: IllformedLocaleException) { null }
    fun error(name: String, source: String, target: String): String? {
        if (name.isBlank() || name.trim().length > 100 || name.any { it.isISOControl() }) return "Informe um nome de baralho de 1 a 100 caracteres."
        val a = language(source); val b = language(target)
        if (a == null || b == null) return "Informe códigos de idioma válidos, como pt-BR, en-US ou es-ES."
        if (a == b) return "Escolha idiomas diferentes."
        return null
    }
}
