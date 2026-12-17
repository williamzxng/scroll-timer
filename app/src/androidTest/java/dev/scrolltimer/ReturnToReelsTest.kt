package dev.scrolltimer

import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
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

    @Test fun customViewerNeedsPageActionsAndOnlySmallNonEditableControlsSupplyRoles() = runBlocking {
        suspend fun read(
            bounds: Rect, action: AccessibilityAction? = null, label: String? = null,
            selected: Boolean = false, editable: Boolean = false
        ): UiNode {
            @Suppress("DEPRECATION")
            val node = AccessibilityNodeInfo.obtain().apply {
                packageName = INSTAGRAM
                isVisibleToUser = true
                isClickable = label != null
                isSelected = selected
                isEditable = editable
                isScrollable = action != null
                contentDescription = label
                setBoundsInScreen(bounds)
                if (action != null) addAction(action)
            }
            return WindowReader.read(node, display, checkTabFirst = false, diagnostic = false).single()
        }
        for (action in listOf(AccessibilityAction.ACTION_PAGE_UP, AccessibilityAction.ACTION_PAGE_DOWN)) {
            assertEquals(Kind.PAGER, read(display, action).kind)
        }
        assertEquals(Kind.OTHER, read(display, AccessibilityAction.ACTION_SCROLL_DOWN).kind)
        val left = Rect(40, 1000, 180, 1140)
        val top = Rect(420, 135, 630, 245)
        assertEquals(Control.LIKE, read(left, label = "Like").control)
        assertEquals(Control.NONE, read(left, label = "Like", editable = true).control)
        assertEquals(Control.NONE, read(display, label = "Like").control)
        assertEquals(Control.REELS_TAB, read(top, label = "Reels", selected = true).control)
        assertEquals(Control.OTHER_TAB, read(top, label = "Home", selected = true).control)
    }
}
