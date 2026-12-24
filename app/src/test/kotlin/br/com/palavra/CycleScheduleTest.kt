package br.com.palavra

import br.com.palavra.domain.schedule.CycleSchedule
import br.com.palavra.domain.schedule.DeliveryPolicy
import java.time.ZonedDateTime
import org.junit.Test

class CycleScheduleTest {
    private fun at(time: String) = ZonedDateTime.parse("2026-12-16T${time}-03:00[America/Sao_Paulo]")
    private fun slot(time: String, start: Int = 480, end: Int = 1320, frequency: Int = 120) = CycleSchedule.current(at(time), start, end, frequency)
    @Test fun boundaries() {
        check(slot("07:59:59") == null)
        check(slot("08:00:00")?.id == "palavra:2026-12-16T08:00")
        check(slot("21:59:59")?.expiresInMillis == 1000L)
        check(slot("22:00:00") == null)
    }
    @Test fun duplicateTicksShareIdAndLateTicksDoNotCatchUp() {
        check(slot("08:00:00")?.id == slot("09:59:59")?.id)
        check(slot("10:00:00")?.id == "palavra:2026-12-16T10:00")
        check(slot("17:44:00")?.id == "palavra:2026-12-16T16:00")
    }
    @Test fun overnightAnchorAndExpiry() {
        val before = CycleSchedule.current(ZonedDateTime.parse("2026-12-15T23:50:00-03:00[America/Sao_Paulo]"), 1380, 120, 120)
        val after = slot("00:50:00", 1380, 120, 120)
        check(before?.id == "palavra:2026-12-15T23:00" && before.id == after?.id)
        check(after?.expiresInMillis == 10 * 60_000L)
        check(slot("01:00:00", 1380, 120, 120)?.id == "palavra:2026-12-16T01:00")
        check(slot("02:00:00", 1380, 120, 120) == null)
    }
    @Test fun truncatedFinalSlot() {
        check(slot("09:15:00", 480, 570, 120)?.expiresInMillis == 15 * 60_000L)
        check(slot("09:30:00", 480, 570, 120) == null)
    }
    @Test fun repeatedDstHourHasSameId() {
        val first = ZonedDateTime.parse("2026-11-01T01:15:00-04:00[America/New_York]")
        val second = ZonedDateTime.parse("2026-11-01T01:15:00-05:00[America/New_York]")
        check(CycleSchedule.current(first, 0, 240, 60)?.id == CycleSchedule.current(second, 0, 240, 60)?.id)
    }
    @Test fun gapDoesNotInventMissedSlots() {
        val actual = ZonedDateTime.parse("2026-03-08T03:05:00-04:00[America/New_York]")
        check(CycleSchedule.current(actual, 0, 240, 60)?.id == "palavra:2026-03-08T03:00")
    }
    @Test fun everyMinuteMatchesWindowForAllRoutineShapes() {
        for ((start, end, freq) in listOf(Triple(480,1320,120), Triple(1380,120,30), Triple(0,1,15), Triple(480,481,1440), Triple(0,1439,15))) {
            val day = at("00:00:00")
            for (minute in 0..1439) {
                val now = day.plusMinutes(minute.toLong())
                val expected = if (start < end) minute in start until end else minute >= start || minute < end
                val slot = CycleSchedule.current(now, start, end, freq)
                check((slot != null) == expected)
                if (slot != null) check(slot.expiresInMillis in 1..freq*60_000L)
            }
        }
    }
    @Test fun rejectsInvalidSettings() {
        for ((start,end,freq) in listOf(Triple(480,480,120), Triple(-1,480,120), Triple(0,1440,120), Triple(0,480,14))) {
            check(runCatching { slot("08:00:00",start,end,freq) }.exceptionOrNull() is IllegalArgumentException)
        }
    }
    @Test fun all16DeliveryCombinations() {
        for (mask in 0..15) {
            val flags = (0..3).map { mask and (1 shl it) != 0 }
            check(DeliveryPolicy.mayPublish(flags[0],flags[1],flags[2],flags[3]) == (mask == 15))
        }
    }
}
