package br.com.palavra

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.ui.practice.addPersonalWord
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LobinhoIntegrationTest {
    @Test fun personalWordsAreAtomicAndPrivate() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, PalavraDatabase::class.java).build()
        try {
            val id = addPersonalWord(db, "pt-BR", "en-US", "harbor", "porto", "We reached the harbor.")
            check(db.decks().get(id)?.isImportado == true)
            check(addPersonalWord(db, "pt-BR", "en-US", "shore", "margem", "") == id)
            val before = db.words().practiceWords(id, false)
            check(before.size == 2)
            check(before.all { db.reviews().get(it.id)?.intervaloDias == 0 })
            check(runCatching { addPersonalWord(db, "pt-BR", "en-US", " HARBOR ", "porto", "") }.isFailure)
            check(db.words().practiceWords(id, false) == before)
            check(db.words().practiceWords(id, true).isEmpty())
            check(db.sessions().openSessions().isEmpty())
        } finally { db.close() }
    }
}
