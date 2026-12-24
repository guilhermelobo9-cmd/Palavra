package br.com.palavra

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.palavra.data.content.BundledDeckSeeder
import br.com.palavra.data.content.WorldCatalog
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.entity.Avaliacao
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorldDeckIntegrationTest {
    @Test fun installationIsIdempotentAndPreservesHistory() = runBlocking {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val db=Room.inMemoryDatabaseBuilder(context,PalavraDatabase::class.java).build()
        try {
            val seeder=BundledDeckSeeder(db,context)
            val exams=seeder.ensureInstalled(1000)
            seeder.ensureAdditionalInstalled(1000)
            val word=db.reviews().dueIds(exams,1000,1).single()
            val saved=checkNotNull(db.reviews().get(word)).copy(intervaloDias=7,proximaRevisao=100000,ultimaAvaliacao=Avaliacao.ACERTEI,contadorAcertos=3)
            db.reviews().update(saved)
            val installed=coroutineScope { listOf(async { seeder.ensureWorldInstalled(2000) },async { seeder.ensureWorldInstalled(3000) }).map { it.await() } }
            assertEquals(installed.first(),installed.last())
            assertEquals(23,db.decks().listFree().size)
            assertEquals(737,db.decks().listFree().sumOf { db.words().count(it.id) })
            assertEquals(saved,db.reviews().get(word))
            WorldCatalog.all.zip(installed.first()).forEach { (spec,id) -> assertEquals(spec.target,db.decks().get(id)?.idiomaDestino);assertEquals(spec.count,db.words().count(id)) }
        } finally { db.close() }
    }
}
