package dev.scrolltimer

enum class TimerFont(val key: String, val sizeScale: Float = 1f, val widthScale: Float = 1f) {
    SYSTEM("system"),
    CONDENSED("condensed"),
    // At equal sp, Sora's tabular digits are about 4% taller and 14% wider.
    SORA("sora", sizeScale = .96f, widthScale = .92f),
    OUTFIT("outfit"),
    BOLD("bold");

    companion object {
        fun fromKey(key: String?) = when (key) {
            "mono", "inter" -> SORA
            "serif" -> OUTFIT
            else -> entries.firstOrNull { it.key == key } ?: SYSTEM
        }
    }
}

/** Size is in sp. Number, background and shadow strengths are independent percentages. */
data class TimerStyle(
    val size: Int = 16,
    val numbers: Int = 35,
    val background: Int = 0,
    val font: TimerFont = TimerFont.SYSTEM,
    val animated: Boolean = false,
    val topOffsetDp: Int = 0,
    val hideZeroHours: Boolean = true,
    val shadowStrength: Int = 25
) {
    val textAlpha get() = alpha(numbers)
    val backgroundAlpha get() = alpha(background)
    // The full slider now covers the old 0–50% range. Keep the blur and offset fixed.
    val shadowAlpha get() = alpha(shadowStrength, maxAlpha = 128)

    /** The daily total always includes hours. Only the overlay and preview can be short. */
    fun overlayTime(millis: Long) = formatTime(millis, hideZeroHours)

    fun bounded() = copy(
        size = size.coerceIn(SIZES),
        numbers = numbers.coerceIn(NUMBERS),
        background = background.coerceIn(BACKGROUNDS),
        shadowStrength = shadowStrength.coerceIn(SHADOWS),
        topOffsetDp = topOffsetDp.coerceIn(TOP_OFFSETS)
    )

    companion object {
        val SIZES = 12..24
        val NUMBERS = 10..100
        val BACKGROUNDS = 0..100
        val SHADOWS = 0..100
        val TOP_OFFSETS = 0..128
        private fun alpha(percent: Int, maxAlpha: Int = 255) = (percent * maxAlpha + 50) / 100
    }
}
