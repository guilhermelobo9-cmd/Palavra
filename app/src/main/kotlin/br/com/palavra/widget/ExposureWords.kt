package br.com.palavra.widget

import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.Word
import br.com.palavra.data.preferences.Preferencias
import br.com.palavra.data.preferences.PreferencesRepository
import br.com.palavra.domain.schedule.ExposurePolicy
import br.com.palavra.domain.schedule.ExposureRotation
import br.com.palavra.domain.schedule.ExposureSlot
import java.time.ZonedDateTime

internal data class ExposureWord(
    val slot: ExposureSlot, val word: Word, val deckName: String,
    val sourceLanguage: String, val targetLanguage: String, val favorite: Boolean = false
)
internal object ExposureWords {
    suspend fun current(db: PalavraDatabase, p: Preferencias, now: ZonedDateTime,
        prefs: PreferencesRepository? = null, favorites: Set<Long> = emptySet()): ExposureWord? {
        val ids = p.activeDeckIds()
        if (ids.isEmpty()) return null
        val words = db.words().exposureCandidates(ids)
        if (words.isEmpty()) return null
        val slot = ExposurePolicy.latest(now, p.inicioMinutos, p.fimMinutos, p.frequenciaMinutos, p.limiteDiario)
        val offset = prefs?.exposureSkip(slot.id) ?: 0
        val word = words[ExposureRotation.index(slot, words.size, offset)]
        val deck = db.decks().get(word.deckId) ?: return null
        prefs?.recordExposure(word.id, now.toInstant().toEpochMilli())
        return ExposureWord(slot, word, deck.nome, deck.idiomaOrigem, deck.idiomaDestino, word.id in favorites)
    }
}
