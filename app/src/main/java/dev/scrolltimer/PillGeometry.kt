package dev.scrolltimer

import kotlin.math.roundToInt

/** Distance below the safe top edge. Leave room for the complete pill on short screens. */
internal fun topOffsetPixels(offsetDp: Int, density: Float, safeHeight: Int, pillHeight: Int): Int {
    val requested = (offsetDp.coerceIn(TimerStyle.TOP_OFFSETS) * density).roundToInt()
    return requested.coerceAtMost((safeHeight - pillHeight).coerceAtLeast(0))
}

/** All dimensions use the resolved font size, including the space around the digits. */
class PillGeometry(em: Float, digitEm: Float, separatorEm: Float) {
    val digit = em * digitEm
    val separator = em * separatorEm
    val side = em * (10f / 16f)
    val width = 2 * side + 6 * digit + 2 * separator
    private val compactWidth = 2 * side + 4 * digit + separator
    val height = em * (27f / 16f)

    fun widthFor(label: String) = if (label.length == 5) compactWidth else width
}
