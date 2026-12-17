package dev.scrolltimer

import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** Synthetic controls only. No Instagram account or accessibility permission needed. */
class ReturnToReelsTest {
    private val display = Rect(0, 0, 1080, 2400)

    private fun detect(
        shift: Int,
        width: Int = display.width(),
        visible: Boolean = true,
        id: String = ReelsDetector.VIEWER_PAGER,
        localBounds: Boolean = true
    ): Verdict = runBlocking {
        @Suppress("DEPRECATION")
        val pager = AccessibilityNodeInfo.obtain().apply {
            packageName = INSTAGRAM
            viewIdResourceName = "$INSTAGRAM:id/$id"
            isVisibleToUser = visible
            isScrollable = true
            setBoundsInScreen(Rect(shift, 132, shift + width, 2172))
            if (localBounds && Build.VERSION.SDK_INT >= 34) {
                setBoundsInWindow(Rect(0, 132, width, 2172))
            }
        }
        ReelsDetector.evaluate(WindowReader.read(pager, display, checkTabFirst = false, diagnostic = false))
    }

    @Test fun viewerStaysRecognisableDuringTheSlide() {
        for (shift in listOf(1092, 921, 416, 121, 0, -800)) {
            assertEquals(Verdict.VIEWER, detect(shift))
        }
    }

    @Test fun screenOnlyControlsMoveWithTheWindow() {
        assertEquals(Verdict.VIEWER, detect(921, localBounds = false))
    }

    @Test fun hiddenOrNarrowControlsStillFail() {
        assertEquals(Verdict.INSUFFICIENT_EVIDENCE, detect(0, visible = false))
        assertEquals(Verdict.INSUFFICIENT_EVIDENCE, detect(416, width = 664))
        assertEquals(Verdict.INSUFFICIENT_EVIDENCE, detect(416, width = 664, localBounds = false))
    }

    @Test fun aReturningInboxIsStillExcluded() {
        assertEquals(Verdict.OTHER_SCREEN, detect(921, id = "direct_inbox"))
    }
}
