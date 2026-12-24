package br.com.palavra.data.local.dao

import androidx.room.*
import br.com.palavra.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DeckDao {
    @Query("SELECT * FROM Deck ORDER BY nome, id")
    suspend fun listAll(): List<Deck>
    @Query("SELECT * FROM Deck WHERE isPremium = 0 ORDER BY nome, id")
    suspend fun listFree(): List<Deck>
    @Query("SELECT * FROM Deck WHERE nome = :name AND idiomaOrigem = :source AND idiomaDestino = :target AND isPremium = 0 AND isImportado = 0")
    suspend fun findBundled(name: String, source: String, target: String): List<Deck>
    @Insert suspend fun insert(deck: Deck): Long
    @Query("SELECT * FROM Deck WHERE id = :id") suspend fun get(id: Long): Deck?
    @Query("SELECT * FROM Deck WHERE idiomaOrigem = :origem AND idiomaDestino = :destino ORDER BY nome, id")
    fun observePair(origem: String, destino: String): Flow<List<Deck>>
}

@Dao
interface WordDao {
    @Query("SELECT w.* FROM Word w JOIN ReviewState r ON r.wordId = w.id WHERE w.deckId = :deckId AND (:difficult = 0 OR r.isDificil = 1) ORDER BY w.id")
    suspend fun practiceWords(deckId: Long, difficult: Boolean): List<Word>

    @Insert suspend fun insertAll(words: List<Word>): List<Long>
    @Query("SELECT COUNT(*) FROM Word WHERE deckId = :deckId") suspend fun count(deckId: Long): Int
    @Query("SELECT * FROM Word WHERE id = :id") suspend fun get(id: Long): Word?
    @Query("""SELECT w.* FROM Word w JOIN ReviewState r ON r.wordId = w.id
        WHERE w.deckId IN (:deckIds) AND r.intervaloDias < 120 ORDER BY w.deckId, w.id""")
    suspend fun exposureCandidates(deckIds: List<Long>): List<Word>
}

@Dao
interface ReviewStateDao {
    @Insert suspend fun insertAll(states: List<ReviewState>)
    @Query("SELECT * FROM ReviewState WHERE wordId = :wordId") suspend fun get(wordId: Long): ReviewState?
    @Update suspend fun update(state: ReviewState): Int
    @Query("""SELECT r.wordId FROM ReviewState r JOIN Word w ON w.id = r.wordId
        WHERE w.deckId = :deckId AND r.proximaRevisao <= :now
        ORDER BY r.isDificil DESC, r.proximaRevisao ASC, r.wordId ASC LIMIT :limit""")
    suspend fun dueIds(deckId: Long, now: Long, limit: Int): List<Long>
    @Query("""SELECT COALESCE(SUM(CASE WHEN r.intervaloDias < 120 THEN 1 ELSE 0 END), 0) AS aprendendo,
        COALESCE(SUM(CASE WHEN r.intervaloDias >= 120 THEN 1 ELSE 0 END), 0) AS dominadas
        FROM ReviewState r JOIN Word w ON w.id = r.wordId WHERE w.deckId = :deckId""")
    fun observeLearning(deckId: Long): Flow<LearningTotals>
}

@Dao
interface SessionDao {
    @Insert suspend fun insert(session: Session): Long
    @Query("SELECT * FROM Session WHERE cicloId = :cycle") suspend fun byCycle(cycle: String): Session?
    @Query("SELECT * FROM Session WHERE id = :id") suspend fun get(id: Long): Session?
    @Query("SELECT MAX(iniciadaEm) FROM Session") suspend fun latestStart(): Long?
    @Query("SELECT * FROM Session WHERE encerradaEm IS NULL") suspend fun openSessions(): List<Session>
    @Query("UPDATE Session SET encerradaEm = :now WHERE id = :id AND encerradaEm IS NULL") suspend fun close(id: Long, now: Long): Int
    @Query("""UPDATE Session SET cartoesRespondidos = cartoesRespondidos + 1, acertos = acertos + :hit
        WHERE id = :id AND encerradaEm IS NULL AND cartoesRespondidos < 3""")
    suspend fun countAnswer(id: Long, hit: Int): Int
}

@Dao
interface SessionCardDao {
    @Query("SELECT COUNT(*) FROM SessionCard WHERE sessionId = :sessionId") suspend fun countForSession(sessionId: Long): Int
    @Insert suspend fun insertAll(cards: List<SessionCard>)
    @Query("SELECT * FROM SessionCard WHERE id = :id") suspend fun get(id: Long): SessionCard?
    @Query("""SELECT * FROM SessionCard WHERE sessionId = :sessionId AND estado IN ('PENDENTE','REVELADO')
        ORDER BY posicao LIMIT 1""") suspend fun next(sessionId: Long): SessionCard?
    @Query("""SELECT c.id AS cardId, w.termo, w.exemplo, w.classeGramatical FROM SessionCard c
        JOIN Word w ON w.id = c.wordId JOIN Session s ON s.id = c.sessionId
        WHERE s.id = :sessionId AND s.encerradaEm IS NULL AND c.estado IN ('PENDENTE','REVELADO')
        ORDER BY c.posicao LIMIT 1""")
    suspend fun stimulus(sessionId: Long): Stimulus?
    @Query("""SELECT c.id AS cardId, w.termo, w.traducao FROM SessionCard c
        JOIN Word w ON w.id = c.wordId JOIN Session s ON s.id = c.sessionId
        WHERE c.id = :id AND c.estado = 'REVELADO' AND c.reveladoEm IS NOT NULL AND s.encerradaEm IS NULL""")
    suspend fun answer(id: Long): RevealedAnswer?
    @Query("UPDATE SessionCard SET estado = 'REVELADO', reveladoEm = :now WHERE id = :id AND estado = 'PENDENTE'")
    suspend fun reveal(id: Long, now: Long): Int
    @Query("""UPDATE SessionCard SET estado = 'RESPONDIDO', respondidoEm = :now, avaliacao = :rating
        WHERE id = :id AND estado = 'REVELADO' AND reveladoEm IS NOT NULL""")
    suspend fun rate(id: Long, rating: Avaliacao, now: Long): Int
    @Query("UPDATE SessionCard SET estado = :state WHERE sessionId = :sessionId AND estado IN ('PENDENTE','REVELADO')")
    suspend fun finishPending(sessionId: Long, state: EstadoCartao): Int
    @Query("SELECT COUNT(*) FROM SessionCard WHERE estado = 'RESPONDIDO' AND respondidoEm >= :from AND respondidoEm < :until")
    suspend fun countBetween(from: Long, until: Long): Int
    @Query("""SELECT COUNT(*) AS total, COALESCE(SUM(CASE WHEN avaliacao = 'ACERTEI' THEN 1 ELSE 0 END),0) AS acertos
        FROM SessionCard WHERE estado = 'RESPONDIDO' AND respondidoEm >= :from AND respondidoEm < :until""")
    fun observeTotals(from: Long, until: Long): Flow<ReviewTotals>
    @Query("SELECT respondidoEm FROM SessionCard WHERE estado = 'RESPONDIDO' AND respondidoEm IS NOT NULL ORDER BY respondidoEm DESC")
    suspend fun activityTimes(): List<Long>
}

/** Read-only statistics projections; no new tables, indices or columns. */
@Dao
interface StatisticsDao {
    @Query("""SELECT COALESCE(SUM(CASE WHEN r.intervaloDias < 120 THEN 1 ELSE 0 END), 0) AS aprendendo,
        COALESCE(SUM(CASE WHEN r.intervaloDias >= 120 THEN 1 ELSE 0 END), 0) AS dominadas,
        COALESCE(SUM(CASE WHEN r.intervaloDias = 0 THEN 1 ELSE 0 END), 0) AS novas
        FROM ReviewState r JOIN Word w ON w.id = r.wordId WHERE w.deckId = :deckId""")
    suspend fun vocabulary(deckId: Long): br.com.palavra.domain.statistics.VocabularyTotals

    @Query("""SELECT c.respondidoEm AS timestamp, c.avaliacao AS rating FROM SessionCard c
        JOIN Session s ON s.id = c.sessionId JOIN Word w ON w.id = c.wordId
        WHERE s.deckId = :deckId AND w.deckId = :deckId AND c.estado = 'RESPONDIDO'
        AND c.respondidoEm IS NOT NULL AND c.respondidoEm <= :now
        AND c.avaliacao IN ('ACERTEI', 'QUASE', 'ERREI')
        ORDER BY c.respondidoEm DESC""")
    suspend fun events(deckId: Long, now: Long): List<br.com.palavra.domain.statistics.ReviewEvent>
}
