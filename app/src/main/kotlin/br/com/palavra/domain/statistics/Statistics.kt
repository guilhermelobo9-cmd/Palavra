package br.com.palavra.domain.statistics

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Projections only, not Room entities: no schema migration.
data class VocabularyTotals(val aprendendo: Int, val dominadas: Int, val novas: Int)
data class ReviewEvent(val timestamp: Long, val rating: String)
data class DayActivity(val date: LocalDate, val total: Int, val hits: Int)
data class StudyStatistics(
    val vocabulary: VocabularyTotals,
    val history: List<DayActivity>,
    val activeStreak: Int
) {
    val reviews: Int get() = history.sumOf { it.total }
    val hits: Int get() = history.sumOf { it.hits }
    val accuracy: Double? get() = if (reviews == 0) null else 100.0 * hits / reviews
}

object StatisticsCalculator {
    /** Seven local civil dates, including today; only completed ratings at or before now. */
    fun calculate(vocabulary: VocabularyTotals, events: List<ReviewEvent>, now: Long, zone: ZoneId): StudyStatistics {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val first = today.minusDays(6)
        val counts = mutableMapOf<LocalDate, Pair<Int, Int>>()
        val validRatings = setOf("ACERTEI", "QUASE", "ERREI")
        for (event in events) {
            if (event.timestamp > now || event.rating !in validRatings) continue
            val date = Instant.ofEpochMilli(event.timestamp).atZone(zone).toLocalDate()
            val old = counts[date] ?: (0 to 0)
            counts[date] = old.first + 1 to old.second + if (event.rating == "ACERTEI") 1 else 0
        }
        val history = (0L..6L).map { offset ->
            val date = first.plusDays(offset)
            val (total, hits) = counts[date] ?: (0 to 0)
            DayActivity(date, total, hits)
        }
        var day = if (today in counts) today else today.minusDays(1)
        var streak = 0
        while (day in counts) {
            streak++
            day = day.minusDays(1)
        }
        return StudyStatistics(vocabulary, history, streak)
    }
}
