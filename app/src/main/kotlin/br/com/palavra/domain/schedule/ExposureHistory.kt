package br.com.palavra.domain.schedule

data class RecentExposure(val wordId: Long, val seenAt: Long)

/** Recent widget exposures: newest first, unique by word, capped. */
object ExposureHistory {
    const val MAX = 200
    fun record(current: List<RecentExposure>, wordId: Long, seenAt: Long): List<RecentExposure> {
        require(wordId > 0 && seenAt >= 0)
        val without = current.filter { it.wordId != wordId && it.wordId > 0 && it.seenAt >= 0 }
        return (listOf(RecentExposure(wordId, seenAt)) + without).take(MAX)
    }
    fun encode(entries: List<RecentExposure>): String =
        entries.filter { it.wordId > 0 && it.seenAt >= 0 }.take(MAX).joinToString(";") { "${it.wordId}:${it.seenAt}" }
    fun decode(raw: String?): List<RecentExposure> = raw.orEmpty().split(';').mapNotNull { token ->
        val parts = token.split(':')
        if (parts.size != 2) return@mapNotNull null
        val id = parts[0].toLongOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
        val at = parts[1].toLongOrNull()?.takeIf { it >= 0 } ?: return@mapNotNull null
        RecentExposure(id, at)
    }.distinctBy { it.wordId }.take(MAX)
    fun matches(query: String, term: String, meaning: String, example: String?, deck: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        return listOf(term, meaning, example.orEmpty(), deck).any { it.contains(q, ignoreCase = true) }
    }
}
