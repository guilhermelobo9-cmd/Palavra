package br.com.palavra.data.backup

import br.com.palavra.data.local.entity.*
import br.com.palavra.data.preferences.Preferencias
import java.util.Locale

/** Version 1 logical backup: only known fields, strict types, no SQL from the input. */
internal data class BackupDocument(
    val decks: List<Deck>, val words: List<Word>, val states: List<ReviewState>,
    val sessions: List<Session>, val cards: List<SessionCard>, val preferences: Preferencias,
    val favorites: Set<Long>
) {
    fun validate() {
        fun <T> unique(values: List<T>) = require(values.size == values.toSet().size) { "Identificador ou ciclo duplicado." }
        unique(decks.map { it.id }); unique(words.map { it.id }); unique(states.map { it.wordId }); unique(sessions.map { it.id }); unique(cards.map { it.id }); unique(sessions.map { it.cicloId })
        val ds = decks.associateBy { it.id }; val ws = words.associateBy { it.id }; val ss = sessions.associateBy { it.id }
        require(words.all { it.deckId in ds } && states.map { it.wordId }.toSet() == ws.keys) { "Palavras ou estados sem vínculo." }
        require(decks.all { it.id > 0 && it.nome.isNotBlank() && it.idiomaOrigem != it.idiomaDestino && validLanguage(it.idiomaOrigem) && validLanguage(it.idiomaDestino) && !(it.isPremium && it.isImportado) }) { "Baralho inválido." }
        require(words.all { it.id > 0 && it.termo.isNotBlank() && it.traducao.isNotBlank() && it.tags.all { tag -> tag.isNotBlank() } }) { "Palavra inválida." }
        require(states.all { it.intervaloDias in setOf(0,1,3,7,21,60,120) && it.fatorFacilidade.isFinite() && it.fatorFacilidade > 0 && it.proximaRevisao >= 0 && it.contadorAcertos >= 0 && it.contadorErros >= 0 }) { "Estado de revisão inválido." }
        require(sessions.all { it.id > 0 && it.deckId in ds && it.cicloId.isNotBlank() && it.iniciadaEm >= 0 && it.cartoesRespondidos in 0..3 && it.acertos in 0..it.cartoesRespondidos && (it.encerradaEm == null || it.encerradaEm >= it.iniciadaEm) }) { "Sessão inválida." }
        require(cards.all { c ->
            val s = ss[c.sessionId]; val w = ws[c.wordId]
            c.id > 0 && s != null && w != null && s.deckId == w.deckId && c.posicao in 0..2 &&
                (c.reveladoEm == null || c.reveladoEm >= s.iniciadaEm) &&
                when(c.estado) {
                    EstadoCartao.RESPONDIDO -> c.reveladoEm != null && c.respondidoEm != null && c.respondidoEm >= c.reveladoEm && c.avaliacao != null && (s.encerradaEm == null || c.respondidoEm <= s.encerradaEm)
                    EstadoCartao.PENDENTE -> c.reveladoEm == null && c.respondidoEm == null && c.avaliacao == null && s.encerradaEm == null
                    EstadoCartao.REVELADO -> c.reveladoEm != null && c.respondidoEm == null && c.avaliacao == null && s.encerradaEm == null
                    EstadoCartao.ADIADO, EstadoCartao.EXPIRADO -> c.respondidoEm == null && c.avaliacao == null
                }
        }) { "Cartão ou avaliação inconsistente." }
        val groups = cards.groupBy { it.sessionId }
        sessions.forEach { s -> val group = groups[s.id].orEmpty(); val answered = group.filter { it.estado == EstadoCartao.RESPONDIDO }
            require(group.size <= 3 && group.map { it.posicao }.toSet().size == group.size && group.map { it.wordId }.toSet().size == group.size && answered.size == s.cartoesRespondidos && answered.count { it.avaliacao == Avaliacao.ACERTEI } == s.acertos) { "Contagem de sessão inconsistente." }
        }
        require(sessions.count { it.encerradaEm == null } <= 1) { "Há sessões simultâneas no arquivo." }
        preferences.validate()
        preferences.deckId?.let { id -> val deck = ds[id]; require(deck != null && deck.idiomaOrigem == preferences.idiomaOrigem && deck.idiomaDestino == preferences.idiomaDestino) { "Baralho selecionado incompatível." } }
        require(favorites.size <= 10000 && favorites.all { it in ws }) { "Favoritos sem vínculo." }
    }
    companion object { private fun validLanguage(tag: String) = runCatching { Locale.Builder().setLanguageTag(tag).build().language.isNotBlank() }.getOrDefault(false) }
}
