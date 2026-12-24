package br.com.palavra

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.palavra.data.billing.PremiumRepository
import br.com.palavra.data.content.BundledDeckSeeder
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.repository.PalavraRepository
import br.com.palavra.domain.billing.PremiumCatalog
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneId
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class PremiumIntegrationTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun db() = Room.inMemoryDatabaseBuilder(context, PalavraDatabase::class.java).build()
    @Test fun lockedThenUnlockedAndReviewableWithoutReset() = runBlocking {
        val db = db()
        try {
            val free = BundledDeckSeeder(db, context).ensureInstalled(1)
            val store = PremiumRepository(db, context)
            val product = PremiumCatalog.products.first()
            assertTrue(store.unlocked().isEmpty()); assertEquals(listOf(free), store.availableDecks().map { it.id })
            assertTrue(runCatching { store.simulatePurchase("unknown") }.isFailure)
            val ids = coroutineScope { List(2) { async { store.simulatePurchase(product.sku, 1) } }.map { it.await() } }
            assertEquals(ids[0], ids[1]); val id = ids.first()
            assertEquals(product.count, db.words().count(id)); assertTrue(db.decks().get(id)!!.isPremium)
            val repo = PalavraRepository(db)
            val session = repo.openCycle(id,"premium-test",1,ZoneId.of("UTC"),12)!!
            val card = repo.stimulus(session)!!
            assertNull(db.cards().answer(card.cardId)); assertNotNull(repo.reveal(session,card.cardId,2))
            val word = db.cards().get(card.cardId)!!.wordId
            assertTrue(repo.rate(session,card.cardId,br.com.palavra.data.local.entity.Avaliacao.ACERTEI,3,ZoneId.of("UTC"),12))
            val progress = db.reviews().get(word)
            assertEquals(id,store.simulatePurchase(product.sku,10)); assertEquals(progress,db.reviews().get(word))
            assertEquals(120,db.words().count(free)); assertEquals(id,store.unlocked()[product.sku]); assertEquals(2,db.decks().listAll().size)
        } finally { db.close() }
    }
    @Test fun failedInstallRollsBackEntitlement() = runBlocking {
        val db = db()
        try {
            val store = PremiumRepository(db, context)
            db.openHelper.writableDatabase.execSQL("CREATE TRIGGER fail_review BEFORE INSERT ON ReviewState BEGIN SELECT RAISE(ABORT, 'test failure'); END")
            assertTrue(runCatching { store.simulatePurchase(PremiumCatalog.products.first().sku) }.isFailure)
            assertTrue(store.unlocked().isEmpty()); assertTrue(db.decks().listAll().isEmpty())
            db.openHelper.writableDatabase.query("SELECT COUNT(*) FROM Word").use { assertTrue(it.moveToFirst()); assertEquals(0,it.getInt(0)) }
        } finally { db.close() }
    }
    @Test fun entitlementPersistsAfterDatabaseReopen() = runBlocking {
        val name = "premium-test-${UUID.randomUUID()}.db"
        val p = PremiumCatalog.products.last()
        try {
            val first = Room.databaseBuilder(context, PalavraDatabase::class.java, name).build()
            val id = try { PremiumRepository(first,context).simulatePurchase(p.sku) } finally { first.close() }
            val second = Room.databaseBuilder(context, PalavraDatabase::class.java, name).build()
            try { assertEquals(id,PremiumRepository(second,context).unlocked()[p.sku]); assertEquals(p.count,second.words().count(id)) } finally { second.close() }
        } finally { context.deleteDatabase(name) }
    }
}
