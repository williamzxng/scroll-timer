package dev.scrolltimer

/** All dimensions use the resolved font size, including the space around the digits. */
class PillGeometry(em: Float, digitEm: Float, separatorEm: Float) {
    val digit = em * digitEm
    val separator = em * separatorEm
    val side = em * (10f / 16f)
    val width = 2 * side + 6 * digit + 2 * separator
    val height = em * (27f / 16f)
}
