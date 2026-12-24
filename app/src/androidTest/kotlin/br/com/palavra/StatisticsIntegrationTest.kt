package br.com.palavra

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.*
import br.com.palavra.data.repository.*
import br.com.palavra.domain.statistics.VocabularyTotals
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.runner.RunWith
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class StatisticsIntegrationTest {
    private lateinit var db: PalavraDatabase
    private lateinit var reviews: PalavraRepository
    private lateinit var stats: StatisticsRepository
    private val zone = ZoneId.of("America/Sao_Paulo")
    private val now = 1_800_000_000_000L

    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext,
            PalavraDatabase::class.java).build()
        reviews = PalavraRepository(db)
        stats = StatisticsRepository(db)
    }
    @After fun cleanup() { db.close() }
    private suspend fun deck(n: Int, time: Long = now) = reviews.createDeck(Deck(nome = "Teste", idiomaOrigem = "pt-BR", idiomaDestino = "en-US"),
        (1..n).map { NewWord("word$it", "tradução$it") }, time)
    private suspend fun answer(session: Long, rating: Avaliacao, time: Long) {
        val card = checkNotNull(reviews.stimulus(session))
        checkNotNull(reviews.reveal(session, card.cardId, time))
        check(reviews.rate(session, card.cardId, rating, time, zone, 100))
    }

    @Test fun realRatingsAndMasteryAreScopedToSelectedDeck() = runBlocking {
        val selected = deck(4)
        val other = deck(1)
        val initial = stats.snapshot(selected, now, zone)
        check(initial.vocabulary == VocabularyTotals(4, 0, 4) && initial.accuracy == null)
        val session = checkNotNull(reviews.openCycle(selected, "first", now, zone, 100))
        val first = checkNotNull(reviews.stimulus(session))
        val id = checkNotNull(db.cards().get(first.cardId)).wordId
        val old = checkNotNull(db.reviews().get(id))
        db.reviews().update(old.copy(intervaloDias = 60, contadorAcertos = 5, ultimaAvaliacao = Avaliacao.ACERTEI))
        answer(session, Avaliacao.ACERTEI, now)
        answer(session, Avaliacao.QUASE, now)
        answer(session, Avaliacao.ERREI, now)
        val otherSession = checkNotNull(reviews.openCycle(other, "other", now + 1, zone, 100))
        answer(otherSession, Avaliacao.ACERTEI, now + 1)
        val result = stats.snapshot(selected, now + 1, zone)
        check(result.vocabulary == VocabularyTotals(3, 1, 1))
        check(result.reviews == 3 && result.hits == 1 && result.activeStreak == 1)
        check(kotlin.math.abs(checkNotNull(result.accuracy) - 100.0 / 3) < 1e-9)
        check(stats.snapshot(other, now + 1, zone).reviews == 1)
        val due = checkNotNull(db.reviews().get(id)).proximaRevisao
        // Ensure only the mastered word is eligible in this test fixture.
        for (word in db.reviews().dueIds(selected, due, 100).filter { it != id }) {
            val state = checkNotNull(db.reviews().get(word))
            db.reviews().update(state.copy(proximaRevisao = due + 1))
        }
        val reset = checkNotNull(reviews.openCycle(selected, "reset", due, zone, 100))
        check(checkNotNull(db.cards().get(checkNotNull(reviews.stimulus(reset)).cardId)).wordId == id)
        answer(reset, Avaliacao.ERREI, due)
        check(stats.snapshot(selected, due, zone).vocabulary.dominadas == 0)
    }

    @Test fun revealedAndPostponedDoNotCountAsActivity() = runBlocking {
        val selected = deck(3)
        val session = checkNotNull(reviews.openCycle(selected, "skip", now, zone, 100))
        val card = checkNotNull(reviews.stimulus(session))
        checkNotNull(reviews.reveal(session, card.cardId, now))
        check(stats.snapshot(selected, now, zone).reviews == 0)
        check(reviews.postpone(session, now))
        val result = stats.snapshot(selected, now, zone)
        check(result.reviews == 0 && result.activeStreak == 0 && result.accuracy == null)
        check(result.vocabulary == VocabularyTotals(3, 0, 3))
    }

    @Test fun observedStatisticsRefreshAfterReviewTransaction() = runBlocking {
        val time = System.currentTimeMillis() - 1000L
        val selected = deck(1, time)
        val session = checkNotNull(reviews.openCycle(selected, "live", time, zone, 100))
        val initial = CompletableDeferred<Unit>()
        val update = async {
            withTimeout(10_000) {
                stats.observe(selected).first {
                    if (it.reviews == 0) initial.complete(Unit)
                    it.reviews == 1
                }
            }
        }
        withTimeout(10_000) { initial.await() }
        answer(session, Avaliacao.ACERTEI, time)
        check(update.await().accuracy == 100.0)
    }
}
