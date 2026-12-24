package br.com.palavra.ui.onboarding

import br.com.palavra.data.local.entity.Deck
import br.com.palavra.data.preferences.Preferencias
import java.util.Locale

data class DeckOption(val id: Long, val name: String, val source: String, val target: String, val count: Int, val premium: Boolean = false, val imported: Boolean = false)
fun Deck.toOption(count: Int) = DeckOption(id, nome, idiomaOrigem, idiomaDestino, count, isPremium, isImportado)

private val known = linkedMapOf("pt-BR" to "Português (Brasil)", "en-US" to "Inglês (EUA)",
    "es-ES" to "Espanhol", "fr-FR" to "Francês", "de-DE" to "Alemão", "it-IT" to "Italiano", "ja-JP" to "Japonês")
fun languageName(tag: String): String = known[tag] ?: Locale.forLanguageTag(tag).getDisplayName(Locale.forLanguageTag("pt-BR")).ifBlank { tag }
fun languageOptions(decks: List<DeckOption>, extra: String): List<String> =
    (known.keys + decks.flatMap { listOf(it.source, it.target) } + extra).distinct()
fun matchingDecks(decks: List<DeckOption>, source: String, target: String) = decks.filter { it.source == source && it.target == target && it.count > 0 }
fun formatMinutes(minutes: Int) = "%02d:%02d".format(Locale.ROOT, minutes / 60, minutes % 60)
fun parseMinutes(value: String): Int? {
    if (!Regex("[0-9]{2}:[0-9]{2}").matches(value)) return null
    val hour = value.substring(0, 2).toInt(); val minute = value.substring(3).toInt()
    return if (hour in 0..23 && minute in 0..59) hour * 60 + minute else null
}

data class Draft(val source: String = "pt-BR", val target: String = "en-US", val deckId: Long? = null,
    val start: String = "08:00", val end: String = "22:00", val frequency: String = "120", val limit: String = "12", val theme: String = "SISTEMA",
    val deckIds: List<Long> = emptyList()) {
    fun routineError(): String? {
        val from = parseMinutes(start) ?: return "Informe o início no formato HH:MM (00:00 a 23:59)."
        val to = parseMinutes(end) ?: return "Informe o fim no formato HH:MM (00:00 a 23:59)."
        if (from == to) return "O início e o fim precisam ser diferentes."
        if ((frequency.toIntOrNull() ?: -1) !in 15..1440) return "A frequência deve estar entre 15 e 1440 minutos."
        if ((limit.toIntOrNull() ?: 0) <= 0) return "O limite diário deve ser um número inteiro positivo."
        return null
    }
    fun applyTo(previous: Preferencias): Preferencias {
        require(deckId != null && routineError() == null)
        val ids = br.com.palavra.domain.schedule.DeckSelection.active(deckId, deckIds)
        return previous.copy(idiomaOrigem = source, idiomaDestino = target, deckId = deckId, deckIds = ids,
            inicioMinutos = checkNotNull(parseMinutes(start)), fimMinutos = checkNotNull(parseMinutes(end)),
            frequenciaMinutos = frequency.toInt(), limiteDiario = limit.toInt(), tema = theme).also { it.validate() }
    }
    companion object {
        fun from(p: Preferencias) = Draft(p.idiomaOrigem, p.idiomaDestino, p.deckId, formatMinutes(p.inicioMinutos),
            formatMinutes(p.fimMinutos), p.frequenciaMinutos.toString(), p.limiteDiario.toString(), p.tema, p.activeDeckIds())
    }
}
