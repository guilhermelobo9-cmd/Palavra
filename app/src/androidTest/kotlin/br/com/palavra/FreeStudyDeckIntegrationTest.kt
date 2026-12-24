package br.com.palavra

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.palavra.data.content.BundledDeckSeeder
import br.com.palavra.data.content.FreeStudyCatalog
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.Avaliacao
import br.com.palavra.data.repository.PalavraRepository
import java.time.ZoneId
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FreeStudyDeckIntegrationTest {
    @Test fun additionalDecksAreIdempotentAndPreserveExistingProgress() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, PalavraDatabase::class.java).build()
        try {
            val seeder = BundledDeckSeeder(db, context)
            val exams = seeder.ensureInstalled(1000)
            val old = checkNotNull(db.reviews().get(db.reviews().dueIds(exams,1000,1).single()))
            val reviewed = old.copy(intervaloDias = 7, proximaRevisao = 50000, ultimaAvaliacao = Avaliacao.ACERTEI, contadorAcertos = 3)
            db.reviews().update(reviewed)
            val both = coroutineScope { listOf(async { seeder.ensureAdditionalInstalled(2000) }, async { seeder.ensureAdditionalInstalled(2000) }).map { it.await() } }
            assertEquals(both.first(), both.last())
            assertEquals(FreeStudyCatalog.all.size, db.decks().listFree().size)
            assertEquals(120, db.words().count(exams))
            assertEquals(reviewed, db.reviews().get(old.wordId))
            val slang = both.first()[FreeStudyCatalog.additions.indexOf(FreeStudyCatalog.slang)]
            assertEquals(FreeStudyCatalog.slang.name, db.decks().get(slang)?.nome)
            assertEquals(100, db.words().count(slang))
            val repo = PalavraRepository(db)
            val zone = ZoneId.of("UTC")
            val session = checkNotNull(repo.openCycle(slang, "test-cycle", 2000, zone, 12))
            val card = checkNotNull(repo.stimulus(session))
            assertNull(db.cards().answer(card.cardId))
            assertNotNull(repo.reveal(session, card.cardId, 2001))
            assertTrue(repo.rate(session, card.cardId, Avaliacao.ACERTEI, 2002, zone, 12))
            assertEquals(both.first(), seeder.ensureAdditionalInstalled(3000))
            assertEquals(1, db.sessions().get(session)?.cartoesRespondidos)
            assertEquals(99, db.reviews().dueIds(slang,3000,101).size)
            assertNull(repo.openCycle(exams, "test-cycle", 3000, zone, 12))
        } finally { db.close() }
    }
}
