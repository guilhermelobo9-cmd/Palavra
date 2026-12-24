package br.com.palavra

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.data.local.migration.Migrations
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SchemaTest {
    @get:Rule val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), PalavraDatabase::class.java)
    @Test fun exportedV1OpensWithoutDestructiveMigration() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "schema-v1-test.db"
        context.deleteDatabase(name)
        try {
            helper.createDatabase(name, 1).close()
            val db = Room.databaseBuilder(context, PalavraDatabase::class.java, name)
                .addMigrations(*Migrations.ALL).build()
            try { db.openHelper.writableDatabase } finally { db.close() }
        } finally { context.deleteDatabase(name) }
    }
}
