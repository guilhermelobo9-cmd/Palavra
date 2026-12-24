package br.com.palavra

import br.com.palavra.data.local.entity.Avaliacao
import br.com.palavra.data.local.entity.ReviewState
import br.com.palavra.domain.review.SimplifiedSm2
import org.junit.Test

class SimplifiedSm2Test {
    private val now = 1_800_000_000_000L
    private val day = 86_400_000L
    private val ladder = listOf(0, 1, 3, 7, 21, 60, 120)
    private fun state(days: Int = 0, difficult: Boolean = false) = ReviewState(
        wordId = 42, intervaloDias = days, proximaRevisao = now - day,
        fatorFacilidade = 2.7, contadorAcertos = 4, contadorErros = 2, isDificil = difficult)

    @Test fun all42Transitions() {
        val hits = listOf(1, 3, 7, 21, 60, 120, 120)
        for ((i, days) in ladder.withIndex()) for (difficult in listOf(false, true)) {
            for (rating in Avaliacao.values()) {
                val before = state(days, difficult)
                val after = SimplifiedSm2.next(before, rating, now)
                val expected = when (rating) {
                    Avaliacao.ACERTEI -> hits[i]
                    Avaliacao.QUASE -> maxOf(1, days)
                    Avaliacao.ERREI -> 1
                }
                val expectedDifficult = when (rating) {
                    Avaliacao.ACERTEI -> difficult && expected < 7
                    Avaliacao.QUASE -> difficult
                    Avaliacao.ERREI -> true
                }
                check(after == before.copy(intervaloDias = expected, proximaRevisao = now + expected * day,
                    ultimaAvaliacao = rating, contadorAcertos = 4 + (if (rating == Avaliacao.ACERTEI) 1 else 0),
                    contadorErros = 2 + (if (rating == Avaliacao.ERREI) 1 else 0),
                    isDificil = expectedDifficult)) { "$days/$rating/$difficult: $after" }
                check(before == state(days, difficult))
            }
        }
    }
    @Test fun sixHitsReachMasteryAndSeventhKeepsIt() {
        var s = state().copy(contadorAcertos = 0, contadorErros = 0)
        var time = now
        for (expected in listOf(1, 3, 7, 21, 60, 120, 120)) {
            s = SimplifiedSm2.next(s, Avaliacao.ACERTEI, time)
            check(s.intervaloDias == expected && s.proximaRevisao == time + expected * day)
            time = s.proximaRevisao
        }
        check(s.contadorAcertos == 7 && s.contadorErros == 0)
    }
    @Test fun errorAfterMasteryThenRecovery() {
        val failed = SimplifiedSm2.next(state(120), Avaliacao.ERREI, now)
        check(failed.intervaloDias == 1 && failed.isDificil && failed.contadorErros == 3)
        val almost = SimplifiedSm2.next(failed, Avaliacao.QUASE, failed.proximaRevisao)
        check(almost.intervaloDias == 1 && almost.isDificil && almost.contadorErros == 3)
        val first = SimplifiedSm2.next(almost, Avaliacao.ACERTEI, almost.proximaRevisao)
        check(first.intervaloDias == 3 && first.isDificil)
        val second = SimplifiedSm2.next(first, Avaliacao.ACERTEI, first.proximaRevisao)
        check(second.intervaloDias == 7 && !second.isDificil)
        check(second.contadorAcertos == 6 && second.contadorErros == 3)
    }
    @Test fun almostOnNewCardDoesNotCountAsHitOrMiss() {
        val fresh = state().copy(contadorAcertos = 0, contadorErros = 0, ultimaAvaliacao = null)
        val next = SimplifiedSm2.next(fresh, Avaliacao.QUASE, now)
        check(next.intervaloDias == 1 && next.proximaRevisao == now + day)
        check(next.contadorAcertos == 0 && next.contadorErros == 0 && !next.isDificil)
    }
    @Test fun lateReviewUsesActualAnswerTimeAndIsDeterministic() {
        val old = state(7).copy(proximaRevisao = now - 10 * day)
        val next = SimplifiedSm2.next(old, Avaliacao.ACERTEI, now)
        check(next.proximaRevisao == now + 21 * day)
        check(next == SimplifiedSm2.next(old, Avaliacao.ACERTEI, now))
    }
    @Test fun invalidIntervalsAndCountersAreRejected() {
        for (invalid in listOf(-1, 2, 8, 121, Int.MAX_VALUE)) {
            check(runCatching { SimplifiedSm2.next(state(invalid), Avaliacao.ACERTEI, now) }.exceptionOrNull() is IllegalArgumentException)
        }
        for (invalid in listOf(state().copy(contadorAcertos = -1), state().copy(contadorErros = -1))) {
            check(runCatching { SimplifiedSm2.next(invalid, Avaliacao.QUASE, now) }.exceptionOrNull() is IllegalArgumentException)
        }
    }
    @Test fun overflowCannotWrapDatesOrCounters() {
        check(runCatching { SimplifiedSm2.next(state(), Avaliacao.QUASE, Long.MAX_VALUE) }.exceptionOrNull() is ArithmeticException)
        check(runCatching { SimplifiedSm2.next(state().copy(contadorAcertos = Int.MAX_VALUE), Avaliacao.ACERTEI, now) }.exceptionOrNull() is ArithmeticException)
        check(runCatching { SimplifiedSm2.next(state().copy(contadorErros = Int.MAX_VALUE), Avaliacao.ERREI, now) }.exceptionOrNull() is ArithmeticException)
    }
    @Test fun exact24HourIntervalsAcrossDaylightSaving() {
        val time = java.time.Instant.parse("2025-03-08T17:00:00Z").toEpochMilli()
        val next = SimplifiedSm2.next(state(), Avaliacao.ACERTEI, time)
        check(next.proximaRevisao == java.time.Instant.parse("2025-03-09T17:00:00Z").toEpochMilli())
    }
}
