package dev.scrolltimer

/** Sizes are in sp. The two opacity values are independent percentages. */
data class TimerStyle(
    val size: Int = 16,
    val numbers: Int = 85,
    val background: Int = 55
) {
    val textAlpha get() = alpha(numbers)
    val backgroundAlpha get() = alpha(background)

    fun bounded() = TimerStyle(
        size.coerceIn(SIZES), numbers.coerceIn(NUMBERS), background.coerceIn(BACKGROUNDS)
    )

    companion object {
        val SIZES = 12..24
        val NUMBERS = 10..100
        val BACKGROUNDS = 0..100
        private fun alpha(percent: Int) = (percent * 255 + 50) / 100
    }
}
