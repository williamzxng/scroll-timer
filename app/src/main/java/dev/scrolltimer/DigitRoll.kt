package dev.scrolltimer

/** A bit per changed position. The initial display and the local day reset snap into place. */
internal fun rollingDigits(before: String, after: String): Int {
    if (after.length != before.length || (after.length != 5 && after.length != 8) || after <= before) return 0
    var mask = 0
    for (index in after.indices) {
        if (before[index] != after[index] && after[index] in '0'..'9') {
            mask = mask or (1 shl index)
        }
    }
    return mask
}
