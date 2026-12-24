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
class PersistenceTest {
    private lateinit var db: PalavraDatabase
    private lateinit var repo: PalavraRepository
    private val now = 1_800_000_000_000L
    private val zone = ZoneId.of("America/Sao_Paulo")
    // Stub de transição para testar persistência, não é o motor SM-2.
    private val transition = ReviewTransition { current, rating, time -> current.copy(
        intervaloDias = 1, proximaRevisao = time + 86400000, ultimaAvaliacao = rating,
        contadorAcertos = current.contadorAcertos + (if (rating == Avaliacao.ACERTEI) 1 else 0),
        contadorErros = current.contadorErros + (if (rating == Avaliacao.ERREI) 1 else 0),
        isDificil = rating == Avaliacao.ERREI) }
    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, PalavraDatabase::class.java).build()
        repo = PalavraRepository(db)
    }
    @After fun cleanup() { db.close() }
    private suspend fun deck() = repo.createDeck(Deck(nome = "Teste", idiomaOrigem = "pt-BR", idiomaDestino = "en-US"),
        (1..5).map { NewWord("word$it", "tradução$it", tags = listOf("prova")) }, now)
    @Test fun revealRequiredAndConcurrentRatingIsIdempotent() = runBlocking {
        val deck = deck()
        val session = repo.openCycle(deck, "cycle1", now, zone, 12)!!
        val card = repo.stimulus(session)!!
        assertNull(db.cards().answer(card.cardId))
        assertFalse(repo.rate(session, card.cardId, Avaliacao.ERREI, now, zone, 12, transition))
        assertNotNull(repo.reveal(session, card.cardId, now))
        val a = async { repo.rate(session, card.cardId, Avaliacao.ERREI, now, zone, 12, transition) }
        val b = async { repo.rate(session, card.cardId, Avaliacao.ERREI, now, zone, 12, transition) }
        assertEquals(1, listOf(a.await(), b.await()).count { it })
        val saved = db.cards().get(card.cardId)!!
        val state = db.reviews().get(saved.wordId)!!
        assertTrue(state.isDificil); assertEquals(1, state.contadorErros); assertEquals(1, state.intervaloDias)
        assertEquals(1, db.sessions().get(session)!!.cartoesRespondidos)
    }
    @Test fun threeCardsAndNoSecondBatchInSameCycle() = runBlocking {
        val deck = deck()
        val session = repo.openCycle(deck, "cycle1", now, zone, 12)!!
        assertEquals(session, repo.openCycle(deck, "cycle1", now, zone, 12))
        repeat(3) {
            val card = repo.stimulus(session)!!
            repo.reveal(session, card.cardId, now)
            assertTrue(repo.rate(session, card.cardId, Avaliacao.ACERTEI, now, zone, 12, transition))
        }
        assertNull(repo.stimulus(session))
        assertNull(repo.openCycle(deck, "cycle1", now, zone, 12))
        assertNotNull(repo.openCycle(deck, "cycle2", now + 1000, zone, 12))
        Unit
    }
    @Test fun postponeDoesNotPenalizeAndDailyCapIsShared() = runBlocking {
        val deck = deck()
        val session = repo.openCycle(deck, "cycle1", now, zone, 1)!!
        val card = repo.stimulus(session)!!
        assertTrue(repo.postpone(session, now))
        val saved = db.cards().get(card.cardId)!!
        assertEquals(EstadoCartao.ADIADO, saved.estado)
        assertEquals(0, db.reviews().get(saved.wordId)!!.contadorErros)
        val next = repo.openCycle(deck, "cycle2", now, zone, 1)!!
        val c = repo.stimulus(next)!!
        repo.reveal(next, c.cardId, now)
        assertTrue(repo.rate(next, c.cardId, Avaliacao.QUASE, now, zone, 1, transition))
        assertNull(repo.openCycle(deck, "cycle3", now, zone, 1))
    }
    @Test fun failedTransitionRollsBack() = runBlocking {
        val session = repo.openCycle(deck(), "cycle1", now, zone, 12)!!
        val card = repo.stimulus(session)!!
        repo.reveal(session, card.cardId, now)
        val attempt = runCatching { repo.rate(session, card.cardId, Avaliacao.ACERTEI, now, zone, 12,
            ReviewTransition { old, _, _ -> old }) }
        assertTrue(attempt.isFailure)
        assertEquals(EstadoCartao.REVELADO, db.cards().get(card.cardId)!!.estado)
        assertEquals(0, db.sessions().get(session)!!.cartoesRespondidos)
    }
}
