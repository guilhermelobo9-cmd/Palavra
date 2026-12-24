package br.com.palavra

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.Deck
import br.com.palavra.data.preferences.Preferencias
import br.com.palavra.data.repository.NewWord
import br.com.palavra.data.repository.PalavraRepository
import br.com.palavra.domain.schedule.CycleSchedule
import br.com.palavra.widget.*
import kotlinx.coroutines.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
class WidgetIntegrationTest {
    @Test fun sameCycleAndAnswerAcrossChannels() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PalavraDatabase::class.java).build()
        try {
            val repo = PalavraRepository(db)
            var now = ZonedDateTime.parse("2026-12-16T10:00:00-03:00[America/Sao_Paulo]")
            val time = now.toInstant().toEpochMilli()
            val deck = repo.createDeck(Deck(nome="Test", idiomaOrigem="pt-BR", idiomaDestino="en-US"),
                (1..6).map { NewWord("term $it", "tradução $it") }, time)
            var p = Preferencias(deckId=deck, limiteDiario=4, exposureMode=false)
            val slot = checkNotNull(CycleSchedule.current(now,p.inicioMinutos,p.fimMinutos,p.frequenciaMinutos))
            val ids = coroutineScope { List(2) { async { repo.openCycle(deck,slot.id,time,now.zone,p.limiteDiario) } }.awaitAll() }
            check(ids[0] != null && ids[0] == ids[1])
            val sid = checkNotNull(ids[0]); check(db.cards().countForSession(sid) == 3)
            val first = SharedReview(context,db,{ now },{ p },{})
            val second = SharedReview(context,db,{ now },{ p },{})
            val initial = checkNotNull(first.snapshot().card)
            val cid = initial.stimulus.cardId
            check(initial.answer == null && second.snapshot().card?.answer == null)
            check(!first.act(sid,cid,WidgetCommand.ACERTEI))
            check(first.act(sid,cid,WidgetCommand.REVEAL))
            check(second.snapshot().card?.answer?.cardId == cid)
            val results = coroutineScope { listOf(async { first.act(sid,cid,WidgetCommand.ACERTEI) },async { second.act(sid,cid,WidgetCommand.ERREI) }).awaitAll() }
            check(results.count { it } == 1)
            check(!first.act(sid,cid,WidgetCommand.LATER))
            val next = checkNotNull(second.snapshot().card); check(next.answer == null && next.stimulus.cardId != cid)
            repeat(2) {
                val c = checkNotNull(first.snapshot().card); check(first.act(sid,c.stimulus.cardId,WidgetCommand.REVEAL)); check(second.act(sid,c.stimulus.cardId,WidgetCommand.QUASE))
            }
            check(first.snapshot().card == null); check(repo.openCycle(deck,slot.id,time,now.zone,4) == null)
            now = now.plusHours(2)
            val nextSlot = checkNotNull(CycleSchedule.current(now,p.inicioMinutos,p.fimMinutos,p.frequenciaMinutos))
            val newSession = checkNotNull(repo.openCycle(deck,nextSlot.id,now.toInstant().toEpochMilli(),now.zone,p.limiteDiario))
            check(db.cards().countForSession(newSession) == 1)
            val c = checkNotNull(first.snapshot().card)
            check(!first.act(sid,cid,WidgetCommand.REVEAL)); check(first.act(newSession,c.stimulus.cardId,WidgetCommand.LATER))
            check(second.snapshot().card == null)
        } finally { db.close() }
    }
}
