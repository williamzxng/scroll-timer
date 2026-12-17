package dev.scrolltimer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerStyleTest {
    @Test fun sizeScalesDigitsPillAndPaddingTogether() {
        val base = PillGeometry(16f, .57f, .26f)
        for (sp in TimerStyle.SIZES) {
            val factor = sp / 16f
            val pill = PillGeometry(sp.toFloat(), .57f, .26f)
            assertEquals(base.width * factor, pill.width, .001f)
            assertEquals(base.height * factor, pill.height, .001f)
            assertEquals(base.side * factor, pill.side, .001f)
            assertEquals(base.digit * factor, pill.digit, .001f)
            assertEquals(base.separator * factor, pill.separator, .001f)
        }
    }

    @Test fun fontRoundTripsAndSurvivesSliderChanges() {
        assertEquals(5, TimerFont.entries.size)
        for (choice in TimerFont.entries) {
            val restored = TimerStyle(font = TimerFont.fromKey(choice.key))
            assertEquals(choice, restored.copy(size = 20, numbers = 35, background = 0).bounded().font)
        }
        assertEquals(TimerFont.SYSTEM, TimerFont.fromKey(null))
        assertEquals(TimerFont.SYSTEM, TimerFont.fromKey("unknown"))
    }

    @Test fun oldFontSelectionsUpgradeInPlace() {
        assertEquals(TimerFont.INTER, TimerFont.fromKey("mono"))
        assertEquals(TimerFont.OUTFIT, TimerFont.fromKey("serif"))
    }

    @Test fun motionIsOptInAndSurvivesOtherStyleChanges() {
        assertFalse(TimerStyle().animated)
        val style = TimerStyle(animated = true)
        assertTrue(style.copy(size = 12, font = TimerFont.BOLD, background = 0).bounded().animated)
    }

    @Test fun resetRestoresOriginalSizeAndOpacity() {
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
