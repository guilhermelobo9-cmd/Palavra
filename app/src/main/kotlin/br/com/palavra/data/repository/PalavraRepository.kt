package br.com.palavra.data.repository

import androidx.room.withTransaction
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.*
import br.com.palavra.domain.review.SimplifiedSm2
import java.time.Instant
import java.time.ZoneId

/** Entrada de conteúdo validado, sem ID nem vínculo prévio. O parser CSV virá na etapa 8. */
data class NewWord(val termo: String, val traducao: String, val exemplo: String? = null,
    val classeGramatical: String? = null, val tags: List<String> = emptyList())

/** Contrato para o motor da etapa 3; chamado apenas dentro de uma transação. */
fun interface ReviewTransition {
    fun next(current: ReviewState, rating: Avaliacao, now: Long): ReviewState
}

class PalavraRepository(private val db: PalavraDatabase) {
    suspend fun createDeck(deck: Deck, words: List<NewWord>, now: Long): Long = db.withTransaction {
        require(deck.id == 0L && deck.nome.isNotBlank() && deck.idiomaOrigem.isNotBlank() && deck.idiomaDestino.isNotBlank())
        require(words.isNotEmpty())
        require(words.all { it.termo.isNotBlank() && it.traducao.isNotBlank() })
        val id = db.decks().insert(deck)
        val ids = db.words().insertAll(words.map { w -> Word(deckId = id, termo = w.termo.trim(),
            traducao = w.traducao.trim(), exemplo = w.exemplo, classeGramatical = w.classeGramatical, tags = w.tags) })
        db.reviews().insertAll(ids.map { ReviewState(wordId = it, proximaRevisao = now) })
        id
    }

    /** cycleId deve ser global, estável e fornecido pelo agendador, nunca por um widget. */
    suspend fun openCycle(deckId: Long, cycleId: String, now: Long, zone: ZoneId, dailyLimit: Int): Long? = db.withTransaction {
        require(cycleId.isNotBlank() && dailyLimit > 0)
        requireNotNull(db.decks().get(deckId))
        db.sessions().byCycle(cycleId)?.let { existing ->
            return@withTransaction existing.id.takeIf { existing.encerradaEm == null && existing.deckId == deckId }
        }
        // Uma chamada antiga não deve abrir sessão após ciclo mais recente.
        if ((db.sessions().latestStart() ?: Long.MIN_VALUE) > now) return@withTransaction null
        val active = db.sessions().openSessions()
        active.forEach {
            db.cards().finishPending(it.id, EstadoCartao.EXPIRADO)
            db.sessions().close(it.id, now)
        }
        val day = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val remaining = (dailyLimit - db.cards().countBetween(start, end)).coerceIn(0, 3)
        val ids = if (remaining > 0) db.reviews().dueIds(deckId, now, remaining) else emptyList()
        // Até ciclos vazios são registrados: uma segunda chamada não pode abrir outro lote.
        val sessionId = db.sessions().insert(Session(iniciadaEm = now, deckId = deckId, cicloId = cycleId,
            encerradaEm = now.takeIf { ids.isEmpty() }))
        if (ids.isEmpty()) return@withTransaction null
        db.cards().insertAll(ids.mapIndexed { i, id -> SessionCard(sessionId = sessionId, wordId = id, posicao = i) })
        sessionId
    }

    suspend fun stimulus(sessionId: Long): Stimulus? = db.cards().stimulus(sessionId)

    suspend fun reveal(sessionId: Long, cardId: Long, now: Long): RevealedAnswer? = db.withTransaction {
        val session = db.sessions().get(sessionId) ?: return@withTransaction null
        if (session.encerradaEm != null || now < session.iniciadaEm) return@withTransaction null
        val card = db.cards().next(sessionId) ?: return@withTransaction null
        if (card.id != cardId) return@withTransaction null
        if (card.estado == EstadoCartao.PENDENTE) check(db.cards().reveal(cardId, now) == 1)
        db.cards().answer(cardId)
    }

    suspend fun rate(sessionId: Long, cardId: Long, rating: Avaliacao, now: Long,
        zone: ZoneId, dailyLimit: Int,
        transition: ReviewTransition = ReviewTransition(SimplifiedSm2::next)): Boolean = db.withTransaction {
        require(dailyLimit > 0)
        val session = db.sessions().get(sessionId) ?: return@withTransaction false
        if (session.encerradaEm != null || session.cartoesRespondidos >= 3) return@withTransaction false
        val card = db.cards().next(sessionId) ?: return@withTransaction false
        if (card.id != cardId || card.estado != EstadoCartao.REVELADO || now < (card.reveladoEm ?: Long.MAX_VALUE))
            return@withTransaction false
        val day = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        if (db.cards().countBetween(start, end) >= dailyLimit) {
            db.cards().finishPending(sessionId, EstadoCartao.EXPIRADO)
            db.sessions().close(sessionId, now)
            return@withTransaction false
        }
        val current = checkNotNull(db.reviews().get(card.wordId))
        val updated = transition.next(current, rating, now)
        require(updated.wordId == current.wordId && updated.ultimaAvaliacao == rating)
        require(updated.intervaloDias in setOf(1, 3, 7, 21, 60, 120) && updated.proximaRevisao > now)
        require(updated.contadorAcertos == current.contadorAcertos + (if (rating == Avaliacao.ACERTEI) 1 else 0))
        require(updated.contadorErros == current.contadorErros + (if (rating == Avaliacao.ERREI) 1 else 0))
        check(db.cards().rate(cardId, rating, now) == 1)
        check(db.reviews().update(updated) == 1)
        check(db.sessions().countAnswer(sessionId, if (rating == Avaliacao.ACERTEI) 1 else 0) == 1)
        if (db.cards().next(sessionId) == null) db.sessions().close(sessionId, now)
        true
    }

    /** Adiar encerra o lote; nenhuma palavra é penalizada. */
    /** Marks a word mastered so daily exposure stops repeating it. Does not open a review cycle. */
    suspend fun markMastered(wordId: Long, now: Long): Boolean = db.withTransaction {
        require(wordId > 0 && now >= 0)
        val current = db.reviews().get(wordId) ?: return@withTransaction false
        if (current.intervaloDias >= 120) return@withTransaction true
        val updated = current.copy(intervaloDias = 120, proximaRevisao = now + 120L * 86_400_000L,
            ultimaAvaliacao = Avaliacao.ACERTEI, contadorAcertos = current.contadorAcertos + 1, isDificil = false)
        db.reviews().update(updated) == 1
    }

    suspend fun postpone(sessionId: Long, now: Long): Boolean = db.withTransaction {
        val session = db.sessions().get(sessionId) ?: return@withTransaction false
        if (session.encerradaEm != null || now < session.iniciadaEm) return@withTransaction false
        db.cards().finishPending(sessionId, EstadoCartao.ADIADO)
        db.sessions().close(sessionId, now) == 1
    }
}
