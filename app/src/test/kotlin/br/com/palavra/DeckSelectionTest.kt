package br.com.palavra

import br.com.palavra.domain.schedule.DeckSelection
import org.junit.Test

class DeckSelectionTest {
    @Test fun legacyDeckIdRemainsActiveWhenListIsEmpty() {
        check(DeckSelection.active(7, emptyList()) == listOf(7L))
        check(DeckSelection.active(null, emptyList()).isEmpty())
    }
    @Test fun explicitListOverridesLegacyId() {
        check(DeckSelection.active(1, listOf(3, 5, 3, 0, -1)) == listOf(3L, 5L))
    }
    @Test fun encodeDecodeRoundTrip() {
        val ids = listOf(2L, 9L, 4L)
        check(DeckSelection.decode(DeckSelection.encode(ids)) == ids)
        check(DeckSelection.decode(null).isEmpty())
        check(DeckSelection.decode("2, x, 2, 8") == listOf(2L, 8L))
    }
    @Test fun toggleAddsAndRemovesWithoutDroppingLastRequirement() {
        check(DeckSelection.toggle(listOf(1, 2), 3) == listOf(1L, 2L, 3L))
        check(DeckSelection.toggle(listOf(1, 2), 1) == listOf(2L))
        check(DeckSelection.primary(listOf(4, 5), 1) == 4L)
        check(DeckSelection.primary(emptyList(), 9) == 9L)
    }
}
