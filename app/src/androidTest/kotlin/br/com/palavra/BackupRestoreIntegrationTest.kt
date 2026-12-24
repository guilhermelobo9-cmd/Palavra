package br.com.palavra

import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.palavra.data.backup.*
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.*
import br.com.palavra.data.preferences.Preferencias
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupRestoreIntegrationTest {
    private val context=InstrumentationRegistry.getInstrumentation().targetContext
    private val json="""{"format":"palavra-logical-backup","version":1,"databaseSchema":1,"tables":{"Deck":[{"id":1,"nome":"Minhas palavras","idiomaOrigem":"pt-BR","idiomaDestino":"en-US","isPremium":0,"isImportado":1}],"Word":[{"id":2,"deckId":1,"termo":"hello","traducao":"olá","exemplo":null,"classeGramatical":null,"tags":"[]"}],"ReviewState":[{"wordId":2,"intervaloDias":1,"fatorFacilidade":2.5,"proximaRevisao":86400010,"ultimaAvaliacao":"ACERTEI","contadorAcertos":1,"contadorErros":0,"isDificil":0}],"Session":[{"id":3,"iniciadaEm":5,"cartoesRespondidos":1,"acertos":1,"deckId":1,"cicloId":"cycle","encerradaEm":10}],"SessionCard":[{"id":4,"sessionId":3,"wordId":2,"posicao":0,"reveladoEm":6,"respondidoEm":10,"avaliacao":"ACERTEI","estado":"RESPONDIDO"}]},"preferences":{"idiomaOrigem":"pt-BR","idiomaDestino":"en-US","deckId":1,"inicioMinutos":480,"fimMinutos":1320,"frequenciaMinutos":120,"limiteDiario":12,"audioAutomatico":false,"tema":"SISTEMA"},"favorites":[2]}"""
    @Test fun decodeAndRestore() = runBlocking {
        val db=Room.inMemoryDatabaseBuilder(context,PalavraDatabase::class.java).build()
        try { val doc=BackupCodec.parse(json);db.withTransaction{LocalBackup.writeRows(db,doc,true)}
            check(db.decks().get(1)?.isImportado==true);check(db.words().count(1)==1);check(db.reviews().get(2)?.contadorAcertos==1);check(db.cards().get(4)?.avaliacao==Avaliacao.ACERTEI);check(doc.favorites==setOf(2L));check(doc.preferences.widgetPalette=="PADRAO")
        } finally { db.close() };Unit
    }
    @Test fun brokenInputRejectedBeforeWriting() {
        check(runCatching{BackupCodec.parse(json.replace("\"wordId\":2","\"wordId\":99"))}.isFailure)
        check(runCatching{BackupCodec.parse(json.replace("\"version\":1","\"version\":2"))}.isFailure)
        check(runCatching{BackupCodec.parse(json.replace("\"id\":2","\"id\":2.5"))}.isFailure)
        check(runCatching{BackupCodec.parse(json.dropLast(15))}.isFailure)
    }
    @Test fun rollbackOnFailureAndExpireOpenSession() = runBlocking {
        val db=Room.inMemoryDatabaseBuilder(context,PalavraDatabase::class.java).build()
        try { val doc=BackupCodec.parse(json);db.withTransaction{LocalBackup.writeRows(db,doc,true)}
            val newDoc=doc.copy(decks=doc.decks.map{it.copy(nome="Outro nome")})
            check(runCatching{db.withTransaction{LocalBackup.writeRows(db,newDoc,true);error("forced rollback")}}.isFailure)
            check(db.decks().get(1)?.nome=="Minhas palavras")
            val open=doc.copy(sessions=doc.sessions.map{it.copy(cartoesRespondidos=0,acertos=0,encerradaEm=null)},cards=doc.cards.map{it.copy(reveladoEm=null,respondidoEm=null,avaliacao=null,estado=EstadoCartao.PENDENTE)})
            open.validate();db.withTransaction{LocalBackup.writeRows(db,open,true)}
            check(db.sessions().get(3)?.encerradaEm!=null);check(db.cards().get(4)?.estado==EstadoCartao.EXPIRADO)
        } finally { db.close() };Unit
    }
}
