package dev.scrolltimer

enum class TimerFont(val key: String, val family: String) {
    SYSTEM("system", "sans-serif-medium"),
    CONDENSED("condensed", "sans-serif-condensed-medium"),
    MONO("mono", "monospace"),
    SERIF("serif", "serif"),
    BOLD("bold", "sans-serif-black");

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

/** Sizes are in sp. The two opacity values are independent percentages. */
data class TimerStyle(
    val size: Int = 16,
    val numbers: Int = 85,
    val background: Int = 55,
    val font: TimerFont = TimerFont.SYSTEM
) {
    val textAlpha get() = alpha(numbers)
    val backgroundAlpha get() = alpha(background)

    fun bounded() = copy(
        size = size.coerceIn(SIZES),
        numbers = numbers.coerceIn(NUMBERS),
        background = background.coerceIn(BACKGROUNDS)
    )

    companion object {
        val SIZES = 12..24
        val NUMBERS = 10..100
        val BACKGROUNDS = 0..100
        private fun alpha(percent: Int) = (percent * 255 + 50) / 100
    }
}
