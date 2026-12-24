package br.com.palavra.domain.schedule

import java.time.ZonedDateTime
import java.time.Duration

/** Local wall-clock slots, start inclusive/end exclusive; midnight keeps the original anchor. */
data class CycleSlot(val id: String, val expiresInMillis: Long)
object CycleSchedule {
    fun current(now: ZonedDateTime, start: Int, end: Int, frequency: Int): CycleSlot? {
        require(start in 0..1439 && end in 0..1439 && start != end && frequency in 15..1440)
        val minute = now.hour * 60 + now.minute
        val length = (end - start + 1440) % 1440
        val elapsed = (minute - start + 1440) % 1440
        if (elapsed >= length) return null
        val anchor = if (minute < start) now.toLocalDate().minusDays(1) else now.toLocalDate()
        val offset = elapsed / frequency * frequency
        val localStart = anchor.atStartOfDay().plusMinutes((start + offset).toLong())
        val localEnd = anchor.atStartOfDay().plusMinutes((start + minOf(offset + frequency, length)).toLong())
        // Repeated wall-clock slots at DST fall-back share one ID. Prefer current offset for end.
        val endInstant = localEnd.atZone(now.zone).withLaterOffsetAtOverlap().toInstant()
        val remaining = Duration.between(now.toInstant(), endInstant).toMillis()
        return CycleSlot("palavra:$localStart", remaining.coerceAtLeast(1))
    }
}

/** Conservative: unknown interruption state suppresses delivery, just like active DND. */
object DeliveryPolicy {
    fun mayPublish(permission: Boolean, channelEnabled: Boolean, interruptionsAllowed: Boolean, inWindow: Boolean): Boolean =
        permission && channelEnabled && interruptionsAllowed && inWindow
}
