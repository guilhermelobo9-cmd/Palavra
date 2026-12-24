package br.com.palavra.data.local.entity

import androidx.room.*

enum class Avaliacao { ACERTEI, QUASE, ERREI }
enum class EstadoCartao { PENDENTE, REVELADO, RESPONDIDO, ADIADO, EXPIRADO }

@Entity(tableName = "Deck")
data class Deck(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String, val idiomaOrigem: String, val idiomaDestino: String,
    val isPremium: Boolean = false, val isImportado: Boolean = false
)

@Entity(tableName = "Word", foreignKeys = [ForeignKey(entity = Deck::class,
    parentColumns = ["id"], childColumns = ["deckId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("deckId")])
data class Word(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckId: Long, val termo: String, val traducao: String,
    val exemplo: String? = null, val classeGramatical: String? = null,
    val tags: List<String> = emptyList()
)

@Entity(tableName = "ReviewState", foreignKeys = [ForeignKey(entity = Word::class,
    parentColumns = ["id"], childColumns = ["wordId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("proximaRevisao")])
data class ReviewState(
    @PrimaryKey val wordId: Long,
    val intervaloDias: Int = 0, val fatorFacilidade: Double = 2.5,
    val proximaRevisao: Long, val ultimaAvaliacao: Avaliacao? = null,
    val contadorAcertos: Int = 0, val contadorErros: Int = 0,
    val isDificil: Boolean = false
)

@Entity(tableName = "Session", foreignKeys = [ForeignKey(entity = Deck::class,
    parentColumns = ["id"], childColumns = ["deckId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index("deckId"), Index(value = ["cicloId"], unique = true), Index("encerradaEm")])
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val iniciadaEm: Long, val cartoesRespondidos: Int = 0, val acertos: Int = 0,
    val deckId: Long, val cicloId: String, val encerradaEm: Long? = null
)

@Entity(tableName = "SessionCard", foreignKeys = [
    ForeignKey(entity = Session::class, parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE),
    ForeignKey(entity = Word::class, parentColumns = ["id"], childColumns = ["wordId"], onDelete = ForeignKey.RESTRICT)],
    indices = [Index(value = ["sessionId", "posicao"], unique = true),
        Index(value = ["sessionId", "wordId"], unique = true), Index("wordId"), Index("respondidoEm")])
data class SessionCard(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long, val wordId: Long, val posicao: Int,
    val reveladoEm: Long? = null, val respondidoEm: Long? = null,
    val avaliacao: Avaliacao? = null, val estado: EstadoCartao = EstadoCartao.PENDENTE
)

// Projeções: estímulo não contém tradução; resposta exige revelação persistida.
data class Stimulus(val cardId: Long, val termo: String, val exemplo: String?, val classeGramatical: String?)
data class RevealedAnswer(val cardId: Long, val termo: String, val traducao: String)
data class ReviewTotals(val total: Int, val acertos: Int)
data class LearningTotals(val aprendendo: Int, val dominadas: Int)
