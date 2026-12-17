package dev.scrolltimer

import dev.scrolltimer.ViewerContinuity.Action
import org.junit.Assert.assertEquals
import org.junit.Test

class ViewerContinuityTest {
    private val tracker = ViewerContinuity()
    private val gap = Verdict.INSUFFICIENT_EVIDENCE

    @Test fun partialScreenCannotStartTiming() {
        assertEquals(Action.HIDE, tracker.observe(gap, false, 0))
        assertEquals(Action.SHOW, tracker.observe(Verdict.VIEWER, false, 10))
    }

    @Test fun temporaryMissingControlsDoNotBlinkOrRestartTheDeadline() {
        repeat(6) {
            val start = 790L * it
            assertEquals(Action.RECHECK, tracker.observe(gap, true, start))
            assertEquals(Action.WAIT, tracker.observe(gap, true, start + 80))
            assertEquals(Action.SHOW, tracker.observe(Verdict.VIEWER, true, start + 145))
        }
    }

    @Test fun persistentMissingControlsStopAfterOneConfirmation() {
        assertEquals(Action.RECHECK, tracker.observe(gap, true, 0))
        for (t in 1L until ViewerContinuity.GAP_MS) {
            assertEquals(Action.WAIT, tracker.observe(gap, true, t))
        }
        assertEquals(Action.HIDE, tracker.observe(gap, true, ViewerContinuity.GAP_MS))
        assertEquals(Action.HIDE, tracker.observe(gap, false, 900))
    }

    @Test fun otherScreensAndLossOfInstagramBypassTheWait() {
        for (exit in listOf(Verdict.OTHER_SCREEN, null)) {
            assertEquals(Action.RECHECK, tracker.observe(gap, true, 0))
            assertEquals(Action.HIDE, tracker.observe(exit, true, 20))
            assertEquals(Action.HIDE, tracker.observe(gap, false, 40))
        }
    }

    @Test fun lockOrManualStopForgetsAnOutstandingCheck() {
        assertEquals(Action.RECHECK, tracker.observe(gap, true, 0))
        tracker.reset()
        assertEquals(Action.RECHECK, tracker.observe(gap, true, 500))
        assertEquals(Action.SHOW, tracker.observe(Verdict.VIEWER_CONTROLS, true, 800))
    }
}
