package br.com.palavra

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.palavra.data.content.BundledDeckSeeder
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.Avaliacao
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BundledDeckTest {
    @Test fun seedIsAtomicAndRepeatDoesNotResetProgress() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, PalavraDatabase::class.java).build()
        try {
            val seeder = BundledDeckSeeder(db, context)
            val ids = coroutineScope { listOf(async { seeder.ensureInstalled(1000) }, async { seeder.ensureInstalled(1000) }).map { it.await() } }
            val id = ids.first()
            assertEquals(id, ids.last())
            assertEquals(1, db.decks().listFree().size)
            assertEquals(120, db.words().count(id))
            val due = db.reviews().dueIds(id, 1000, 121)
            assertEquals(120, due.size)
            val before = checkNotNull(db.reviews().get(due.first()))
            val reviewed = before.copy(intervaloDias = 7, proximaRevisao = 50000, ultimaAvaliacao = Avaliacao.ACERTEI, contadorAcertos = 3)
            assertEquals(1, db.reviews().update(reviewed))
            assertEquals(id, seeder.ensureInstalled(2000))
            assertEquals(reviewed, db.reviews().get(before.wordId))
            assertEquals(119, db.reviews().dueIds(id, 2000, 121).size)
        } finally { db.close() }
    }
}
