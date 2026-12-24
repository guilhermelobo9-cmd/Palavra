package br.com.palavra.domain.schedule

import java.time.ZonedDateTime
import java.time.LocalDateTime

/** The last scheduled word stays visible even after the study window closes. */
data class ExposureSlot(val id: String, val ordinal: Long, val start: LocalDateTime)
object ExposurePolicy {
    fun latest(now: ZonedDateTime, start: Int, end: Int, frequency: Int, limit: Int): ExposureSlot {
        require(start in 0..1439 && end in 0..1439 && start != end && frequency in 15..1440 && limit > 0)
        val length = (end - start + 1440) % 1440
        val slots = (length + frequency - 1) / frequency
        val date = now.toLocalDate()
        val local = now.toLocalDateTime()
        // Include the previous two anchors for overnight schedules and early mornings.
        val candidates = (-2L..0L).flatMap { offset ->
            val anchor = date.plusDays(offset)
            (0 until slots).map { i ->
                val at = anchor.atStartOfDay().plusMinutes((start + i * frequency).toLong())
                ExposureSlot("palavra:$at", anchor.toEpochDay() * slots + i, at)
            }
        }.sortedBy { it.start }
        return candidates.groupBy { it.start.toLocalDate() }.values.flatMap { day ->
            day.take(limit).mapIndexed { i, slot ->
                slot.copy(ordinal = slot.start.toLocalDate().toEpochDay() * minOf(limit, slots) + i)
            }
        }.last { it.start <= local }
    }
    fun index(slot: ExposureSlot, count: Int): Int {
        require(count > 0)
        return Math.floorMod(slot.ordinal, count.toLong()).toInt()
    }
}
