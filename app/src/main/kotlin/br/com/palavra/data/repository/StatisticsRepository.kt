package br.com.palavra.data.repository

import androidx.room.withTransaction
import br.com.palavra.data.local.PalavraDatabase
import br.com.palavra.domain.statistics.StatisticsCalculator
import br.com.palavra.domain.statistics.StudyStatistics
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

class StatisticsRepository(private val db: PalavraDatabase) {
    suspend fun snapshot(deckId: Long, now: Long, zone: ZoneId): StudyStatistics {
        val (vocabulary, events) = db.withTransaction {
            db.statistics().vocabulary(deckId) to db.statistics().events(deckId, now)
        }
        return StatisticsCalculator.calculate(vocabulary, events, now, zone)
    }

    // Re-read time and timezone when observed, on changes in Room, and every minute.
    // No background worker: lifecycle-aware collection stops when the screen is not active.
    fun observe(deckId: Long): Flow<StudyStatistics> = combine(
        db.invalidationTracker.createFlow("ReviewState", "Word", "SessionCard", "Session"),
        flow { while (true) { emit(Unit); delay(60_000L) } }
    ) { _, _ -> snapshot(deckId, System.currentTimeMillis(), ZoneId.systemDefault()) }
        .flowOn(Dispatchers.Default)
}
