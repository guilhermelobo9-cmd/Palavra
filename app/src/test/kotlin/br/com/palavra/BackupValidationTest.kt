package br.com.palavra

import br.com.palavra.data.backup.BackupDocument
import br.com.palavra.data.local.entity.*
import br.com.palavra.data.preferences.Preferencias
import org.junit.Test

class BackupValidationTest {
    private val deck=Deck(1,"Minhas palavras","pt-BR","en-US",isImportado=true)
    private val word=Word(2,1,"hello","olá")
    private val state=ReviewState(2,1,2.5,86400010,Avaliacao.ACERTEI,1,0,false)
    private val session=Session(3,5,1,1,1,"cycle",10)
    private val card=SessionCard(4,3,2,0,6,10,Avaliacao.ACERTEI,EstadoCartao.RESPONDIDO)
    private val valid=BackupDocument(listOf(deck),listOf(word),listOf(state),listOf(session),listOf(card),Preferencias(deckId=1),setOf(2))
    private fun rejected(d: BackupDocument) { check(runCatching { d.validate() }.isFailure) }
    @Test fun completeDocument() { valid.validate(); BackupDocument(emptyList(),emptyList(),emptyList(),emptyList(),emptyList(),Preferencias(),emptySet()).validate() }
    @Test fun invalidReference() { rejected(valid.copy(words=listOf(word.copy(deckId=5)))); rejected(valid.copy(states=emptyList())); rejected(valid.copy(cards=listOf(card.copy(wordId=9)))) }
    @Test fun duplicateIdAndCycle() { rejected(valid.copy(words=listOf(word,word))); rejected(valid.copy(sessions=listOf(session,session.copy(id=9)))) }
    @Test fun invalidReview() { rejected(valid.copy(states=listOf(state.copy(intervaloDias=2)))); rejected(valid.copy(states=listOf(state.copy(fatorFacilidade=Double.NaN)))); rejected(valid.copy(states=listOf(state.copy(contadorErros=-1)))) }
    @Test fun invalidCardState() { rejected(valid.copy(cards=listOf(card.copy(reveladoEm=null)))); rejected(valid.copy(cards=listOf(card.copy(respondidoEm=4)))); rejected(valid.copy(cards=listOf(card.copy(estado=EstadoCartao.PENDENTE)))) }
    @Test fun invalidSessionCounts() { rejected(valid.copy(sessions=listOf(session.copy(acertos=0)))); rejected(valid.copy(sessions=listOf(session.copy(cartoesRespondidos=2)))) }
    @Test fun invalidPreferences() { rejected(valid.copy(preferences=valid.preferences.copy(deckId=8))); rejected(valid.copy(preferences=valid.preferences.copy(idiomaDestino="fr-FR"))); rejected(valid.copy(preferences=valid.preferences.copy(inicioMinutos=-1))) }
    @Test fun invalidFavorite() { rejected(valid.copy(favorites=setOf(99))) }
    @Test fun openSessionValid() { valid.copy(sessions=listOf(session.copy(encerradaEm=null,cartoesRespondidos=0,acertos=0)),cards=listOf(card.copy(reveladoEm=null,respondidoEm=null,avaliacao=null,estado=EstadoCartao.PENDENTE))).validate() }
    @Test fun nativePortugueseDeckIsValid() {
        val nativeDeck = Deck(1,"Português — Concursos","pt-BR","pt-BR")
        valid.copy(decks=listOf(nativeDeck), preferences=Preferencias(idiomaOrigem="pt-BR", idiomaDestino="pt-BR", deckId=1, deckIds=listOf(1))).validate()
    }
}
