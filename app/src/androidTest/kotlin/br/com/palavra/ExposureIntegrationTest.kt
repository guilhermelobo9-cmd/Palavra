package br.com.palavra

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.Deck
import br.com.palavra.data.preferences.Preferencias
import br.com.palavra.data.repository.NewWord
import br.com.palavra.data.repository.PalavraRepository
import br.com.palavra.widget.SharedReview
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
class ExposureIntegrationTest {
    @Test fun readOnlyExposureIsStableAndProtected() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PalavraDatabase::class.java).build()
        try {
            var now = ZonedDateTime.parse("2026-12-17T10:00:00-03:00[America/Sao_Paulo]")
            val deck = PalavraRepository(db).createDeck(Deck(nome="Test",idiomaOrigem="pt-BR",idiomaDestino="en-US"),
                (1..6).map { NewWord("term $it", "tradução $it") }, now.toInstant().toEpochMilli())
            val p = Preferencias(deckId=deck, exposureMode=true)
            val shared = SharedReview(context,db,{now},{p},{})
            val first = checkNotNull(shared.snapshot().exposure)
            check(first.word.traducao.isNotBlank())
            check(shared.snapshot().card == null)
            check(shared.protectedSnapshot().card == null)
            now = now.plusMinutes(15)
            check(shared.snapshot().exposure == first)
            now = now.plusHours(2)
            check(shared.snapshot().exposure?.word?.id != first.word.id)
            check(db.sessions().openSessions().isEmpty())
            check(db.reviews().get(first.word.id)?.intervaloDias == 0)
        } finally { db.close() }
    }
}
