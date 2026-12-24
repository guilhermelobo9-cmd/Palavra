package br.com.palavra

import br.com.palavra.domain.statistics.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Test

class StatisticsCalculatorTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    private val today = LocalDate.of(2026, 12, 16)
    private val now = today.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
    private val vocabulary = VocabularyTotals(118, 2, 100)
    private fun event(daysAgo: Long, rating: String = "ACERTEI") = ReviewEvent(
        today.minusDays(daysAgo).atStartOfDay(zone).toInstant().toEpochMilli(), rating)
    private fun result(vararg events: ReviewEvent) = StatisticsCalculator.calculate(vocabulary, events.toList(), now, zone)

    @Test fun emptyHistoryIsNotZeroPercent() {
        val r = result()
        check(r.accuracy == null && r.reviews == 0 && r.activeStreak == 0)
        check(r.history.size == 7 && r.history.all { it.total == 0 && it.hits == 0 })
        check(r.vocabulary == vocabulary)
    }
    @Test fun allRatingsCountButOnlyCorrectIsHit() {
        val r = result(event(0), event(0, "QUASE"), event(0, "ERREI"), event(2))
        check(r.reviews == 4 && r.hits == 2 && r.accuracy == 50.0)
        check(r.history.last().total == 3 && r.history.last().hits == 1)
    }
    @Test fun zeroAndFullAccuracyAreValid() {
        check(result(event(0, "QUASE"), event(0, "ERREI")).accuracy == 0.0)
        check(result(event(0), event(1)).accuracy == 100.0)
    }
    @Test fun sevenCivilDatesIncludeFirstMidnightButNotPreviousDay() {
        val start = event(6).timestamp
        val r = result(event(6), ReviewEvent(start - 1, "ACERTEI"), ReviewEvent(now, "ERREI"))
        check(r.history.first().date == today.minusDays(6) && r.history.first().total == 1)
        check(r.history.last().date == today && r.reviews == 2)
    }
    @Test fun futureAndInvalidEventsExcluded() {
        val r = result(ReviewEvent(now + 1, "ACERTEI"), event(0, "ADIADO"), event(1, "QUASE"))
        check(r.reviews == 1 && r.hits == 0 && r.activeStreak == 1)
    }
    @Test fun streakCanStartYesterdayAndExceedSevenDays() {
        val events = (1L..15L).map { event(it, "ERREI") }.toTypedArray()
        val r = result(*events, event(1))
        check(r.activeStreak == 15 && r.reviews == 7)
        check(result(*events, event(0)).activeStreak == 16)
    }
    @Test fun gapEndsStreakWithoutErasingHistory() {
        check(result(event(0), event(2), event(3)).activeStreak == 1)
        val r = result(event(2), event(3))
        check(r.activeStreak == 0 && r.reviews == 2)
    }
    @Test fun timeZoneControlsCivilDate() {
        val event = ReviewEvent(Instant.parse("2026-12-16T01:00:00Z").toEpochMilli(), "ACERTEI")
        check(result(event).history[5].total == 1)
        val utc = StatisticsCalculator.calculate(vocabulary, listOf(event), now, ZoneId.of("UTC"))
        check(utc.history.last().total == 1)
    }
    @Test fun daylightSavingUsesCivilDaysNot24HourBuckets() {
        val ny = ZoneId.of("America/New_York")
        for (date in listOf(LocalDate.of(2026,3,8), LocalDate.of(2026,11,1))) {
            val times = (0L..6L).map { ReviewEvent(date.minusDays(it).atStartOfDay(ny).toInstant().toEpochMilli(), "ACERTEI") }
            val r = StatisticsCalculator.calculate(vocabulary, times, date.atTime(23,0).atZone(ny).toInstant().toEpochMilli(), ny)
            check(r.activeStreak == 7 && r.history.all { it.total == 1 })
        }
    }
    @Test fun orderDoesNotAffectDailyCounts() {
        val events = listOf(event(0), event(1, "QUASE"), event(1), event(6, "ERREI"))
        check(result(*events.toTypedArray()) == result(*events.reversed().toTypedArray()))
    }
}
