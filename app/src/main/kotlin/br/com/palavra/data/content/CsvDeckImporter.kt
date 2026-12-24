package br.com.palavra.data.content

import androidx.room.withTransaction
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.Deck
import br.com.palavra.data.repository.NewWord
import br.com.palavra.data.repository.PalavraRepository

class ImportRejected(message: String) : IllegalArgumentException(message)
class CsvDeckImporter(private val db: PalavraDatabase) {
    suspend fun importDeck(name: String, source: String, target: String, csv: ValidatedCsv,
        now: Long = System.currentTimeMillis()): Long {
        ImportDeckRules.error(name, source, target)?.let { throw ImportRejected(it) }
        val a = checkNotNull(ImportDeckRules.language(source)); val b = checkNotNull(ImportDeckRules.language(target))
        return db.withTransaction {
            if (db.decks().listFree().any { it.idiomaOrigem == a && it.idiomaDestino == b && CsvDeckParser.key(it.nome) == CsvDeckParser.key(name) })
                throw ImportRejected("Já existe um baralho gratuito com esse nome e par de idiomas. Escolha outro nome.")
            PalavraRepository(db).createDeck(Deck(nome = name.trim(), idiomaOrigem = a, idiomaDestino = b, isImportado = true),
                csv.words.map { NewWord(it.term, it.translation, it.example, null, it.tags) }, now)
        }
    }
}
