package br.com.palavra.domain.schedule

/** Combines slot rotation with a user skip offset from the widget's Próxima action. */
object ExposureRotation {
    fun index(slot: ExposureSlot, count: Int, offset: Int): Int {
        require(count > 0)
        return Math.floorMod(ExposurePolicy.index(slot, count).toLong() + offset.toLong(), count.toLong()).toInt()
    }
    fun nextOffset(offset: Int): Int = if (offset == Int.MAX_VALUE) 0 else offset + 1
    fun offsetForSlot(storedSlot: String?, currentSlot: String, storedOffset: Int): Int =
        if (storedSlot == currentSlot) storedOffset.coerceAtLeast(0) else 0
}
