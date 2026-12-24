package br.com.palavra

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.palavra.data.content.*
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.repository.PalavraRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class CsvImportIntegrationTest {
    private fun database() = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, PalavraDatabase::class.java).build()
    private val header = "termo,traducao,exemplo,tags\n"
    private val valid get() = CsvDeckParser.parse(header + "hola,olá,Hola amigo,saudação\nadiós,adeus,,saudação")
    @Test fun importIsAvailableToSharedReview() = runBlocking {
        val db = database()
        try {
            val id = CsvDeckImporter(db).importDeck("Espanhol", "pt-BR", "es-ES", valid, 1000)
            val deck = checkNotNull(db.decks().get(id))
            assertTrue(deck.isImportado); assertFalse(deck.isPremium)
            assertEquals("es-ES", deck.idiomaDestino); assertEquals(2, db.words().count(id))
            assertEquals(2, db.reviews().dueIds(id, 1000, 3).size)
            val repo = PalavraRepository(db)
            val session = checkNotNull(repo.openCycle(id, "csv-test", 1000, ZoneId.of("UTC"), 12))
            val stimulus = checkNotNull(repo.stimulus(session))
            assertEquals("hola", stimulus.termo)
            assertNull(db.cards().answer(stimulus.cardId))
            assertEquals("olá", repo.reveal(session, stimulus.cardId, 1001)?.traducao)
        } finally { db.close() }
    }
    @Test fun invalidCsvAndConcurrentDuplicateNeverAddPartialDeck() = runBlocking {
        val db = database()
        try {
            val importer = CsvDeckImporter(db)
            try { importer.importDeck("Inválido", "pt-BR", "es-ES", CsvDeckParser.parse(header + "hola,olá,,\ninvalid,,,")); fail("Expected invalid CSV") }
            catch (_: CsvInvalid) { }
            assertTrue(db.decks().listFree().isEmpty())
            val outcomes = coroutineScope {
                listOf(async { runCatching { importer.importDeck("Meu baralho", "pt-BR", "es-ES", valid) } },
                    async { runCatching { importer.importDeck(" MEU BARALHO ", "PT-br", "ES-es", valid) } }).map { it.await() }
            }
            assertEquals(1, outcomes.count { it.isSuccess }); assertTrue(outcomes.single { it.isFailure }.exceptionOrNull() is ImportRejected)
            assertEquals(1, db.decks().listFree().size)
            assertEquals(2, db.words().count(db.decks().listFree().single().id))
        } finally { db.close() }
    }
    @Test fun failureAfterWordInsertionRollsBackAllTables() = runBlocking {
        val db = database()
        try {
            val importer = CsvDeckImporter(db)
            val existing = importer.importDeck("Existing", "pt-BR", "es-ES", valid, 10)
            val oldWord = db.reviews().dueIds(existing, 10, 2).first()
            val old = checkNotNull(db.reviews().get(oldWord)).copy(intervaloDias = 7, contadorAcertos = 3)
            db.reviews().update(old)
            db.openHelper.writableDatabase.execSQL("CREATE TRIGGER fail_review BEFORE INSERT ON ReviewState BEGIN SELECT RAISE(ABORT, 'test failure'); END")
            assertTrue(runCatching { importer.importDeck("Failure", "pt-BR", "es-ES", valid) }.isFailure)
            assertEquals(listOf(existing), db.decks().listFree().map { it.id })
            assertEquals(2, db.words().count(existing)); assertEquals(old, db.reviews().get(oldWord))
            db.openHelper.writableDatabase.query("SELECT COUNT(*) FROM Word").use { assertTrue(it.moveToFirst()); assertEquals(2, it.getInt(0)) }
            db.openHelper.writableDatabase.query("SELECT COUNT(*) FROM ReviewState").use { assertTrue(it.moveToFirst()); assertEquals(2, it.getInt(0)) }
        } finally { db.close() }
    }
}
