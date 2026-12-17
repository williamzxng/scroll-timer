package dev.scrolltimer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerStyleTest {
    @Test fun upgradeAndResetKeepOriginalRendering() {
        val style = TimerStyle()
        assertEquals(16, style.size)
        assertEquals(217, style.textAlpha)
        assertEquals(140, style.backgroundAlpha)
    }

    @Test fun backgroundAndNumbersCanBeChangedIndependently() {
        val clear = TimerStyle(background = 0)
        assertEquals(0, clear.backgroundAlpha)
        assertEquals(217, clear.textAlpha)
        val opaque = clear.copy(numbers = 100, size = 24)
        assertEquals(255, opaque.textAlpha)
        assertEquals(0, opaque.backgroundAlpha)
        assertEquals(128, opaque.copy(background = 50).backgroundAlpha)
    }

    @Test fun invalidPreferencesDoNotMakeTheTimerInvisibleOrOversized() {
        assertEquals(TimerStyle(12, 10, 100), TimerStyle(-1, 0, 200).bounded())
        assertEquals(TimerStyle(24, 100, 0), TimerStyle(200, 200, -5).bounded())
    }

    @Test fun onlyConfirmedNavigationAwayIsAnImmediateExit() {
        for (tab in listOf("feed_tab", "direct_tab", "profile_tab", "search_tab")) {
            assertTrue(ReelsDetector.isExitTab(tab))
        }
        for (other in listOf("clips_tab", "like_button", "direct_share_button", "", "unknown_tab")) {
            assertFalse(ReelsDetector.isExitTab(other))
        }
    }
}
