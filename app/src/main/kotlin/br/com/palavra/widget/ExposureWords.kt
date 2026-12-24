package br.com.palavra.widget

import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.Word
import br.com.palavra.data.preferences.Preferencias
import br.com.palavra.domain.schedule.ExposurePolicy
import br.com.palavra.domain.schedule.ExposureSlot
import java.time.ZonedDateTime

internal data class ExposureWord(val slot: ExposureSlot, val word: Word, val deckName: String)
internal object ExposureWords {
    suspend fun current(db: PalavraDatabase, p: Preferencias, now: ZonedDateTime): ExposureWord? {
        val deck = p.deckId?.let { db.decks().get(it) } ?: return null
        val words = db.words().practiceWords(deck.id, false)
        if (words.isEmpty()) return null
        val slot = ExposurePolicy.latest(now, p.inicioMinutos, p.fimMinutos, p.frequenciaMinutos, p.limiteDiario)
        return ExposureWord(slot, words[ExposurePolicy.index(slot, words.size)], deck.nome)
    }
}
