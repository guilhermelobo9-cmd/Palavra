package br.com.palavra.data.billing

import android.content.Context
import androidx.room.withTransaction
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.Deck
import br.com.palavra.data.repository.NewWord
import br.com.palavra.data.repository.PalavraRepository
import br.com.palavra.domain.billing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** No payment provider. No entitlement is created until the user explicitly confirms simulation. */
class PremiumRepository(private val db: PalavraDatabase, context: Context) {
    private val assets = context.applicationContext.assets
    private fun matches(p: PremiumProduct, d: Deck) = PremiumCatalog.matches(p, d.nome, d.idiomaOrigem, d.idiomaDestino, d.isPremium, d.isImportado)
    suspend fun availableDecks(): List<Deck> = db.withTransaction {
        val decks = db.decks().listAll()
        val ids = unlocked().values.toSet()
        decks.filter { !it.isPremium || it.id in ids }
    }
    suspend fun unlocked(): Map<String, Long> = db.withTransaction {
        val decks = db.decks().listAll()
        PremiumCatalog.products.mapNotNull { product ->
            decks.singleOrNull { matches(product, it) }?.takeIf { db.words().count(it.id) == product.count }?.let { product.sku to it.id }
        }.toMap()
    }
    suspend fun simulatePurchase(sku: String, now: Long = System.currentTimeMillis()): Long = withContext(Dispatchers.IO) {
        val p = requireNotNull(PremiumCatalog.product(sku)) { "Produto desconhecido." }
        val words = assets.open(p.asset).bufferedReader(Charsets.UTF_8).use { PremiumCatalog.parse(p, it.readText()) }
        db.withTransaction {
            val existing = db.decks().listAll().filter { matches(p, it) }
            check(existing.size <= 1)
            existing.singleOrNull()?.let {
                check(db.words().count(it.id) == p.count) { "Baralho incompleto; dados preservados." }
                return@withTransaction it.id
            }
            PalavraRepository(db).createDeck(Deck(nome = p.name, idiomaOrigem = p.source, idiomaDestino = p.target, isPremium = true),
                words.map { NewWord(it.term, it.translation, it.example, it.grammar, listOf("premium", p.sku)) }, now)
        }
    }
}
