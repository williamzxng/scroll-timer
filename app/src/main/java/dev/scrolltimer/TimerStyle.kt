package dev.scrolltimer

enum class TimerFont(val key: String) {
    SYSTEM("system"), CONDENSED("condensed"), INTER("inter"), OUTFIT("outfit"), BOLD("bold");

    companion object {
        fun fromKey(key: String?) = when (key) {
            "mono" -> INTER
            "serif" -> OUTFIT
            else -> entries.firstOrNull { it.key == key } ?: SYSTEM
        }
    }
}

/** Sizes are in sp. The two opacity values are independent percentages. */
data class TimerStyle(
    val size: Int = 16,
    val numbers: Int = 85,
    val background: Int = 55,
    val font: TimerFont = TimerFont.SYSTEM,
    val animated: Boolean = false,
    val topOffsetDp: Int = 64
) {
    val textAlpha get() = alpha(numbers)
    val backgroundAlpha get() = alpha(background)

    fun bounded() = copy(
        size = size.coerceIn(SIZES),
        numbers = numbers.coerceIn(NUMBERS),
        background = background.coerceIn(BACKGROUNDS),
        topOffsetDp = topOffsetDp.coerceIn(TOP_OFFSETS)
    )

    companion object {
        val SIZES = 12..24
        val NUMBERS = 10..100
        val BACKGROUNDS = 0..100
        val TOP_OFFSETS = 0..128
        private fun alpha(percent: Int) = (percent * 255 + 50) / 100
    }
}
