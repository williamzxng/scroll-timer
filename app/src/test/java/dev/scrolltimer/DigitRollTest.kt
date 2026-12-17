package dev.scrolltimer

import org.junit.Assert.assertEquals
import org.junit.Test

class DigitRollTest {
    @Test fun aNormalTickMovesOnlyTheLastDigit() {
        assertEquals(1 shl 7, rollingDigits("00:00:02", "00:00:03"))
    }

    @Test fun compactDigitsRollButChangingTheNumberOfSlotsIsInstant() {
        assertEquals(1 shl 4, rollingDigits("00:02", "00:03"))
        assertEquals(0b11011, rollingDigits("09:59", "10:00"))
        assertEquals(0, rollingDigits("59:59", "01:00:00"))
        assertEquals(0, rollingDigits("23:59:59", "00:00"))
        assertEquals(0, rollingDigits("00:00:01", "00:01"))
    }

    @Test fun carriesMoveTogetherAndSeparatorsStayStill() {
        assertEquals(0b11010000, rollingDigits("00:00:59", "00:01:00"))
        assertEquals(0b11011011, rollingDigits("09:59:59", "10:00:00"))
    }

    @Test fun firstDisplayRepeatAndMidnightDoNotRoll() {
        assertEquals(0, rollingDigits("", "00:37:42"))
        assertEquals(0, rollingDigits("00:37:42", "00:37:42"))
        assertEquals(0, rollingDigits("00:37:42", "00:00:00"))
    }
}
