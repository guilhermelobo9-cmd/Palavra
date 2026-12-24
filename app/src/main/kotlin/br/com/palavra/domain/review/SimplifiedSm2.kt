package br.com.palavra.domain.review

import br.com.palavra.data.local.entity.Avaliacao
import br.com.palavra.data.local.entity.ReviewState

/** Fixed-interval SM-2 variant: deterministic, no clock or database access. */
object SimplifiedSm2 {
    private val intervals = listOf(1, 3, 7, 21, 60, 120)
    private const val MILLIS_PER_DAY = 86_400_000L

    fun next(current: ReviewState, rating: Avaliacao, now: Long): ReviewState {
        val index = intervals.indexOf(current.intervaloDias)
        require(current.intervaloDias == 0 || index >= 0) { "Intervalo de revisão inválido" }
        require(current.contadorAcertos >= 0 && current.contadorErros >= 0) { "Contador inválido" }
        val days = when (rating) {
            Avaliacao.ACERTEI -> intervals[(index + 1).coerceAtMost(intervals.lastIndex)]
            Avaliacao.QUASE -> intervals[index.coerceAtLeast(0)]
            Avaliacao.ERREI -> intervals.first()
        }
        val difficult = when (rating) {
            Avaliacao.ERREI -> true
            Avaliacao.QUASE -> current.isDificil
            Avaliacao.ACERTEI -> current.isDificil && days < 7
        }
        return current.copy(
            intervaloDias = days,
            proximaRevisao = Math.addExact(now, days * MILLIS_PER_DAY),
            ultimaAvaliacao = rating,
            contadorAcertos = Math.addExact(current.contadorAcertos, if (rating == Avaliacao.ACERTEI) 1 else 0),
            contadorErros = Math.addExact(current.contadorErros, if (rating == Avaliacao.ERREI) 1 else 0),
            isDificil = difficult
        )
    }
}
