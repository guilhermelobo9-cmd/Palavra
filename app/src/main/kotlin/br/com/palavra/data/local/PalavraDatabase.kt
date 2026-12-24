package br.com.palavra.data.local

import android.content.Context
import androidx.room.*
import br.com.palavra.data.local.dao.*
import br.com.palavra.data.local.entity.*
import br.com.palavra.data.local.migration.Migrations

@Database(entities = [Deck::class, Word::class, ReviewState::class, Session::class, SessionCard::class],
    version = Migrations.VERSION, exportSchema = true)
@TypeConverters(Converters::class)
abstract class PalavraDatabase : RoomDatabase() {
    abstract fun decks(): DeckDao
    abstract fun words(): WordDao
    abstract fun reviews(): ReviewStateDao
    abstract fun sessions(): SessionDao
    abstract fun cards(): SessionCardDao
    abstract fun statistics(): StatisticsDao

    companion object {
        @Volatile private var instance: PalavraDatabase? = null
        fun get(context: Context): PalavraDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, PalavraDatabase::class.java, "palavra.db")
                .addMigrations(*Migrations.ALL)
                .build().also { instance = it }
        }
    }
}
