package br.com.palavra

import br.com.palavra.domain.schedule.ExposurePolicy
import br.com.palavra.domain.schedule.ExposureRotation
import org.junit.Test
import java.time.ZonedDateTime

class ExposureRotationTest {
    private val slot = ExposurePolicy.latest(
        ZonedDateTime.parse("2026-12-17T10:00:00-03:00[America/Sao_Paulo]"), 480, 1320, 120, 12)
    @Test fun offsetAdvancesWithoutLeavingTheDeck() {
        val base = ExposureRotation.index(slot, 5, 0)
        check(ExposureRotation.index(slot, 5, 1) == (base + 1) % 5)
        check(ExposureRotation.index(slot, 5, 5) == base)
    }
    @Test fun slotChangeResetsSkipOffset() {
        check(ExposureRotation.offsetForSlot(slot.id, slot.id, 3) == 3)
        check(ExposureRotation.offsetForSlot("other", slot.id, 3) == 0)
        check(ExposureRotation.offsetForSlot(null, slot.id, 3) == 0)
        check(ExposureRotation.nextOffset(0) == 1)
    }
}
