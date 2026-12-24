package br.com.palavra.data.content

import android.content.Context
import androidx.room.withTransaction
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.Deck
import br.com.palavra.data.repository.PalavraRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Stable v1 identity uses approved fields; no schema change or destructive reseed. */
class BundledDeckSeeder(private val db: PalavraDatabase, context: Context) {
    private val assets = context.applicationContext.assets
    companion object {
        const val NAME = "Inglês para provas e concursos"
        const val SOURCE = "pt-BR"
        const val TARGET = "en-US"
        const val ASSET = "decks/en-us-exams-v1.tsv"
    }
    suspend fun ensureInstalled(now: Long = System.currentTimeMillis()): Long = withContext(Dispatchers.IO) {
        val words = assets.open(ASSET).bufferedReader(Charsets.UTF_8).use { BundledDeckParser.parse(it.readText()) }
        db.withTransaction {
            val existing = db.decks().findBundled(NAME, SOURCE, TARGET)
            check(existing.size <= 1) { "Baralho embarcado duplicado; progresso preservado." }
            val deck = existing.singleOrNull()
            if (deck != null) {
                check(db.words().count(deck.id) == BundledDeckParser.COUNT) { "Baralho embarcado incompleto; progresso preservado." }
                deck.id
            } else {
                // Nested Room transaction shares the outer transaction: lookup and insert are atomic.
                PalavraRepository(db).createDeck(Deck(nome = NAME, idiomaOrigem = SOURCE, idiomaDestino = TARGET), words, now)
            }
        }
    }
    /** Install only missing additional decks; never change IDs, words or review states of existing decks. */
    suspend fun ensureAdditionalInstalled(now: Long = System.currentTimeMillis()): List<Long> = withContext(Dispatchers.IO) {
        val validated = FreeStudyCatalog.additions.map { spec ->
            spec to assets.open(spec.asset).bufferedReader(Charsets.UTF_8).use { BundledDeckParser.parse(it.readText(), spec.count) }
        }
        db.withTransaction {
            validated.map { (spec, words) ->
                val existing = db.decks().findBundled(spec.name, SOURCE, TARGET)
                check(existing.size <= 1) { "Baralho embarcado duplicado; progresso preservado." }
                existing.singleOrNull()?.let {
                    check(db.words().count(it.id) == spec.count) { "Baralho incompleto; progresso preservado." }
                    it.id
                } ?: PalavraRepository(db).createDeck(Deck(nome = spec.name, idiomaOrigem = SOURCE, idiomaDestino = TARGET), words, now)
            }
        }
    }

    suspend fun ensureWorldInstalled(now: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        val validated = WorldCatalog.all.map { spec ->
            spec to assets.open(spec.asset).bufferedReader(Charsets.UTF_8).use { BundledDeckParser.parse(it.readText(), spec.count) }
        }
        db.withTransaction {
            validated.map { (spec, words) ->
                val existing = db.decks().findBundled(spec.name, WorldCatalog.SOURCE, spec.target)
                check(existing.size <= 1)
                existing.singleOrNull()?.let { check(db.words().count(it.id) == spec.count); it.id }
                    ?: PalavraRepository(db).createDeck(Deck(nome = spec.name, idiomaOrigem = WorldCatalog.SOURCE, idiomaDestino = spec.target), words, now)
            }
        }
    }

    suspend fun ensurePortugueseInstalled(now: Long = System.currentTimeMillis()) = withContext(Dispatchers.IO) {
        val validated = PortugueseCatalog.all.map { spec ->
            spec to assets.open(spec.asset).bufferedReader(Charsets.UTF_8).use { BundledDeckParser.parse(it.readText(), spec.count) }
        }
        db.withTransaction {
            validated.map { (spec, words) ->
                val existing = db.decks().findBundled(spec.name, PortugueseCatalog.SOURCE, PortugueseCatalog.TARGET)
                check(existing.size <= 1) { "Baralho embarcado duplicado; progresso preservado." }
                existing.singleOrNull()?.let { check(db.words().count(it.id) == spec.count) { "Baralho incompleto; progresso preservado." }; it.id }
                    ?: PalavraRepository(db).createDeck(Deck(nome = spec.name, idiomaOrigem = PortugueseCatalog.SOURCE, idiomaDestino = PortugueseCatalog.TARGET), words, now)
            }
        }
    }
}
