package br.com.palavra

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.*
import br.com.palavra.data.repository.*
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class ReviewEngineIntegrationTest {
    private lateinit var db: PalavraDatabase
    private lateinit var repo: PalavraRepository
    private val now = 1_800_000_000_000L
    private val day = 86_400_000L
    private val zone = ZoneId.of("America/Sao_Paulo")

    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,
            PalavraDatabase::class.java).build()
        repo = PalavraRepository(db)
    }
    @After fun cleanup() { db.close() }
    private suspend fun deck(n: Int) = repo.createDeck(Deck(nome = "Teste", idiomaOrigem = "pt-BR", idiomaDestino = "en-US"),
        (1..n).map { NewWord("word$it", "tradução$it") }, now)

    @Test fun defaultEnginePersistsAllRatingsAndHistory() = runBlocking {
        val deck = deck(3)
        val session = repo.openCycle(deck, "first", now, zone, 12)!!
        for (rating in Avaliacao.values()) {
            val card = repo.stimulus(session)!!
            assertFalse(repo.rate(session, card.cardId, rating, now, zone, 12))
            assertNotNull(repo.reveal(session, card.cardId, now))
            assertTrue(repo.rate(session, card.cardId, rating, now, zone, 12))
            assertFalse(repo.rate(session, card.cardId, rating, now, zone, 12))
            val history = db.cards().get(card.cardId)!!
            val state = db.reviews().get(history.wordId)!!
            assertEquals(EstadoCartao.RESPONDIDO, history.estado)
            assertEquals(rating, history.avaliacao)
            assertEquals(now, history.respondidoEm!!)
            assertEquals(rating, state.ultimaAvaliacao)
            assertEquals(1, state.intervaloDias)
            assertEquals(now + day, state.proximaRevisao)
            assertEquals(rating == Avaliacao.ERREI, state.isDificil)
            assertEquals(if (rating == Avaliacao.ACERTEI) 1 else 0, state.contadorAcertos)
            assertEquals(if (rating == Avaliacao.ERREI) 1 else 0, state.contadorErros)
        }
        val finished = db.sessions().get(session)!!
        assertEquals(3, finished.cartoesRespondidos)
        assertEquals(1, finished.acertos)
        assertNotNull(finished.encerradaEm)
        assertNull(repo.openCycle(deck, "first", now, zone, 12))
    }

    @Test fun difficultWordReturnsFirstOnlyWhenDueAndRecovers() = runBlocking {
        val deck = deck(5)
        val session = repo.openCycle(deck, "first", now, zone, 12)!!
        val card = repo.stimulus(session)!!
        val id = db.cards().get(card.cardId)!!.wordId
        // Simulate a previously mastered word due today; error must reset it.
        val previous = db.reviews().get(id)!!
        db.reviews().update(previous.copy(intervaloDias = 120, contadorAcertos = 6))
        repo.reveal(session, card.cardId, now)
        assertTrue(repo.rate(session, card.cardId, Avaliacao.ERREI, now, zone, 12))
        assertFalse(db.reviews().dueIds(deck, now + day - 1, 10).contains(id))
        assertEquals(id, db.reviews().dueIds(deck, now + day, 3).first())
        val next = repo.openCycle(deck, "second", now + day, zone, 12)!!
        val c = repo.stimulus(next)!!
        assertEquals(id, db.cards().get(c.cardId)!!.wordId)
        repo.reveal(next, c.cardId, now + day)
        assertTrue(repo.rate(next, c.cardId, Avaliacao.QUASE, now + day, zone, 12))
        assertTrue(db.reviews().get(id)!!.isDificil)
        var time = now + 2 * day
        for ((i, expected) in listOf(3, 7).withIndex()) {
            val s = repo.openCycle(deck, "recovery$i", time, zone, 12)!!
            val stimulus = repo.stimulus(s)!!
            assertEquals(id, db.cards().get(stimulus.cardId)!!.wordId)
            repo.reveal(s, stimulus.cardId, time)
            assertTrue(repo.rate(s, stimulus.cardId, Avaliacao.ACERTEI, time, zone, 12))
            val updated = db.reviews().get(id)!!
            assertEquals(expected, updated.intervaloDias)
            assertEquals(expected < 7, updated.isDificil)
            time = updated.proximaRevisao
        }
    }

    @Test fun simultaneousRealRatingsAreAppliedOnce() = runBlocking {
        val session = repo.openCycle(deck(1), "first", now, zone, 12)!!
        val card = repo.stimulus(session)!!
        repo.reveal(session, card.cardId, now)
        val a = async { repo.rate(session, card.cardId, Avaliacao.ACERTEI, now, zone, 12) }
        val b = async { repo.rate(session, card.cardId, Avaliacao.ACERTEI, now, zone, 12) }
        assertEquals(1, listOf(a.await(), b.await()).count { it })
        val state = db.reviews().get(db.cards().get(card.cardId)!!.wordId)!!
        assertEquals(1, state.contadorAcertos)
        assertEquals(1, state.intervaloDias)
    }
}
