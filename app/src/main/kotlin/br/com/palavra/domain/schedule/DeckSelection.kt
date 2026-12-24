package br.com.palavra.domain.schedule

/** Multi-deck widget rotation that stays compatible with the legacy single deckId. */
object DeckSelection {
    const val MAX = 40
    fun active(deckId: Long?, deckIds: List<Long>): List<Long> {
        val extra = deckIds.filter { it > 0 }.distinct()
        if (extra.isNotEmpty()) return extra
        return listOfNotNull(deckId?.takeIf { it > 0 })
    }
    fun encode(ids: List<Long>): String = ids.filter { it > 0 }.distinct().joinToString(",")
    fun decode(raw: String?): List<Long> = raw.orEmpty().split(',')
        .mapNotNull { it.trim().toLongOrNull()?.takeIf { id -> id > 0 } }
        .distinct()
        .take(MAX)
    fun toggle(current: List<Long>, id: Long): List<Long> {
        require(id > 0)
        val next = if (id in current) current.filter { it != id } else (current + id).distinct()
        require(next.size <= MAX)
        return next
    }
    fun primary(ids: List<Long>, fallback: Long?): Long? = ids.firstOrNull() ?: fallback
}
