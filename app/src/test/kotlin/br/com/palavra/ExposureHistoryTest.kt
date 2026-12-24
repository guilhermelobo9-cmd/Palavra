package br.com.palavra

import br.com.palavra.domain.schedule.ExposureHistory
import br.com.palavra.domain.schedule.RecentExposure
import org.junit.Test

class ExposureHistoryTest {
    @Test fun recordMovesWordToFrontAndCaps() {
        val first = ExposureHistory.record(emptyList(), 4, 10)
        val second = ExposureHistory.record(first, 5, 20)
        val again = ExposureHistory.record(second, 4, 30)
        check(again.map { it.wordId } == listOf(4L, 5L))
        check(again.first().seenAt == 30L)
        val many = (1L..210L).fold(emptyList<RecentExposure>()) { acc, id -> ExposureHistory.record(acc, id, id) }
        check(many.size == ExposureHistory.MAX)
        check(many.first().wordId == 210L)
    }
    @Test fun encodeDecodeAndSearch() {
        val entries = listOf(RecentExposure(2, 9), RecentExposure(3, 8))
        check(ExposureHistory.decode(ExposureHistory.encode(entries)) == entries)
        check(ExposureHistory.decode("bad;4:1;0:2").map { it.wordId } == listOf(4L))
        check(ExposureHistory.matches("rat", "ratificar × retificar", "confirmar × corrigir", "O juiz deve ratificar.", "Parônimos"))
        check(!ExposureHistory.matches("xyz", "ratificar", "confirmar", null, "Parônimos"))
        check(ExposureHistory.matches("  ", "a", "b", null, "c"))
    }
}
