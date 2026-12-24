package br.com.palavra.widget

/** Actual host size, not a fixed grid assumption. Compact cards open the full review. */
internal object WidgetLayoutPolicy {
    fun fullReviewOnly(width: Float, height: Float, fontScale: Float, revealed: Boolean): Boolean =
        fontScale > 1.3f || width < 225f || height < (if (revealed) 300f else 205f)
    const val HORIZONTAL_LOGO_ASPECT = 960f / 453f
    /** Keep the full wordmark proportional; text-only on very small widgets. */
    fun exposureLogoHeight(width: Float, height: Float, fontScale: Float, mascot: Boolean): Int = when {
        !mascot || fontScale > 1.3f || width < 205f || height < 190f -> 0
        height >= 260f -> 68
        height >= 225f -> 52
        else -> 42
    }
    fun largeArt(width: Float, height: Float): Boolean = width >= 245f && height >= 230f
    fun exposureActionHeight(compact: Boolean): Int = if (compact) 36 else 42
    fun exposureShowExample(height: Float, compact: Boolean): Boolean = !compact && height >= 250f
    fun contextLines(height: Float, revealed: Boolean): Int = when {
        height < 250f || (revealed && height < 340f) -> 1
        height >= 350f -> 3
        else -> 2
    }
}
