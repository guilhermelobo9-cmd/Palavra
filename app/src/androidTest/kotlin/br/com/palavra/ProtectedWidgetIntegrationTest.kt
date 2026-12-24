package br.com.palavra

import android.content.Context
import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.palavra.data.content.BundledDeckSeeder
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.Deck
import br.com.palavra.data.preferences.Preferencias
import br.com.palavra.data.repository.NewWord
import br.com.palavra.data.repository.PalavraRepository
import br.com.palavra.domain.schedule.CycleSchedule
import br.com.palavra.widget.*
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
class ProtectedWidgetIntegrationTest {
    @Test fun protectedProjectionSharesSessionButNeverExposesAnswer() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PalavraDatabase::class.java).build()
        try {
            val repo = PalavraRepository(db)
            var now = ZonedDateTime.parse("2026-12-16T10:00:00-03:00[America/Sao_Paulo]")
            val stamp = now.toInstant().toEpochMilli()
            val deck = repo.createDeck(Deck(nome=BundledDeckSeeder.NAME, idiomaOrigem=BundledDeckSeeder.SOURCE,
                idiomaDestino=BundledDeckSeeder.TARGET), (1..3).map { NewWord("term $it", "SECRET $it", "Context $it") }, stamp)
            var prefs = Preferencias(deckId=deck, limiteDiario=4, exposureMode=false)
            fun slot() = checkNotNull(CycleSchedule.current(now,prefs.inicioMinutos,prefs.fimMinutos,prefs.frequenciaMinutos))
            val id = checkNotNull(repo.openCycle(deck,slot().id,stamp,now.zone,prefs.limiteDiario))
            val shared = SharedReview(context,db,{now},{prefs},{})
            val protected = checkNotNull(shared.protectedSnapshot().card)
            check(protected.sessionId == id && protected.term == "term 1")
            check(shared.snapshot().card?.answer == null)
            check(shared.act(id,protected.cardId,WidgetCommand.REVEAL))
            check(shared.snapshot().card?.answer?.traducao == "SECRET 1")
            check(shared.protectedSnapshot().card == protected)
            check(!shared.protectedSnapshot().toString().contains("SECRET"))
            check(shared.act(id,protected.cardId,WidgetCommand.ACERTEI))
            val next = checkNotNull(shared.protectedSnapshot().card)
            check(next.cardId != protected.cardId && next.sessionId == id)
            check(!shared.act(id,protected.cardId,WidgetCommand.REVEAL))
            check(shared.snapshot().card?.answer == null)
            now = now.plusHours(2)
            val imported = repo.createDeck(Deck(nome=BundledDeckSeeder.NAME, idiomaOrigem=BundledDeckSeeder.SOURCE,
                idiomaDestino=BundledDeckSeeder.TARGET,isImportado=true),listOf(NewWord("PRIVATE TERM", "PRIVATE ANSWER", "PRIVATE EXAMPLE")),stamp)
            prefs = prefs.copy(deckId=imported)
            val privateSession = checkNotNull(repo.openCycle(imported,slot().id,now.toInstant().toEpochMilli(),now.zone,prefs.limiteDiario))
            val privateCard = checkNotNull(shared.protectedSnapshot().card)
            check(privateCard.sessionId == privateSession && privateCard.term == null && privateCard.example == null)
            check(!shared.protectedSnapshot().toString().contains("PRIVATE"))
            check(shared.snapshot().card?.stimulus?.termo == "PRIVATE TERM")
        } finally { db.close() }
    }
    @Test fun providersAreRegisteredWithoutOverlayPermission() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        @Suppress("DEPRECATION")
        val receiver = context.packageManager.getReceiverInfo(ComponentName(context, ProtectedWidgetReceiver::class.java),PackageManager.GET_META_DATA)
        check(!receiver.exported && receiver.metaData.containsKey("android.appwidget.provider"))
        check(context.checkSelfPermission("android.permission.SYSTEM_ALERT_WINDOW") != PackageManager.PERMISSION_GRANTED)
    }
}
