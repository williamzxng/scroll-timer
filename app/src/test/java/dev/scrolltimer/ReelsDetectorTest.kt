package dev.scrolltimer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Invented fixtures to exercise rules. These are not captures of Instagram. */
class ReelsDetectorTest {
    private fun page(id: String) = UiNode(id, Kind.LIST, -1, 0, 4, 100, 93, scrollable = true)
    private val tab = UiNode("clips_tab", Kind.BUTTON, 0, 20, 91, 40, 98, selected = true)
    private fun action(id: String, control: Control, top: Int) =
        UiNode(id, Kind.BUTTON, 0, 87, top, 99, top + 6, clickable = true, control = control)
    private val controls = listOf(
        action("", Control.LIKE, 45), action("", Control.COMMENT, 54), action("", Control.SHARE, 63)
    )
    private val topTab = tab.copy(id = "", parent = -1, top = 4, bottom = 12, control = buttonRole("Reels"))
    private val pager = page("").copy(kind = Kind.PAGER, top = 13)
    private val group = UiNode("", Kind.OTHER, 0, 0, 30, 18, 80)
    private val leftButtons = controls.map { it.copy(left = 3, right = 14, parent = 1) }

    @Test fun fastEntryRequiresBothVerifiedControls() {
        val viewer = page("clips_viewer_view_pager")
        assertTrue(ReelsDetector.confirmedTab(listOf(tab, viewer)))
        for (other in listOf(viewer.copy(scrollable = false), viewer.copy(bottom = 33), page("carousel_viewpager"))) {
            assertFalse(ReelsDetector.confirmedTab(listOf(tab, other)))
        }
        assertFalse(ReelsDetector.confirmedTab(listOf(viewer, tab.copy(selected = false))))
        assertFalse(ReelsDetector.confirmedTab(listOf(viewer, tab.copy(top = 5))))
        assertFalse(ReelsDetector.confirmedTab(listOf(tab)))
        assertFalse(ReelsDetector.confirmedTab(listOf(viewer)))
    }

    @Test fun tabRequiresViewerEvidence() {
        assertFalse(ReelsDetector.evaluate(listOf(tab)).viewing)
        assertFalse(ReelsDetector.evaluate(listOf(tab, page(""))).viewing)
        assertEquals(Verdict.REELS_TAB_WITH_CONTROLS, ReelsDetector.evaluate(listOf(tab, page("")) + controls))
    }

    @Test fun rearrangedViewerWorksWithoutAnyIdsOnEitherSide() {
        for (left in listOf(2, 20, 67, 86)) {
            val reordered = leftButtons.map {
                it.copy(left = left, right = left + 10, control = when (it.control) {
                    Control.LIKE -> buttonRole("Send")
                    Control.COMMENT -> buttonRole("Unlike")
                    else -> buttonRole("Comments")
                })
            }
            val nodes = listOf(pager, group.copy(left = left, right = left + 10), topTab) + reordered.reversed()
            assertEquals(Verdict.VIEWER_LAYOUT, ReelsDetector.evaluate(nodes))
        }
    }

    @Test fun renamedIdsDoNotNeedToBeLearnedOrRemembered() {
        val nodes = listOf(pager, group, topTab) + leftButtons
        repeat(10) { version ->
            val renamed = nodes.mapIndexed { i, node -> node.copy(id = "updated_${version}_$i") }
            assertEquals(Verdict.VIEWER_LAYOUT, ReelsDetector.evaluate(renamed))
            assertFalse(ReelsDetector.evaluate(renamed.map { it.copy(selected = false) }).viewing)
        }
    }

    @Test fun changedLayoutRequiresAPagerAndASelectedReelsTab() {
        val viewer = listOf(pager, group, topTab) + leftButtons
        for (other in listOf(
            pager.copy(kind = Kind.LIST), pager.copy(right = 65), pager.copy(bottom = 41)
        )) assertFalse(ReelsDetector.evaluate(listOf(other) + viewer.drop(1)).viewing)
        for (other in listOf(
            topTab.copy(selected = false), topTab.copy(control = Control.NONE),
            topTab.copy(left = 35, right = 52, top = 45, bottom = 55)
        )) assertFalse(ReelsDetector.evaluate(listOf(pager, group, other) + leftButtons).viewing)
        assertFalse(ReelsDetector.evaluate(viewer.dropLast(1)).viewing)
    }

    @Test fun actionsMustBeDistinctAlignedAndInOneViewer() {
        val base = listOf(pager, group, topTab) + leftButtons.take(2)
        val share = leftButtons.last()
        for (other in listOf(
            share.copy(left = 86, right = 98), share.copy(top = 54, bottom = 60),
            share.copy(top = 88, bottom = 94), share.copy(control = Control.LIKE),
            share.copy(clickable = false), share.copy(parent = -1), share.copy(parent = 999)
        )) assertFalse(ReelsDetector.evaluate(base + other).viewing)
        val secondViewer = base + pager + share.copy(parent = base.size)
        assertFalse(ReelsDetector.evaluate(secondViewer).viewing)
        assertFalse(ReelsDetector.evaluate(base + share + share).viewing)
    }

    @Test fun selectedOtherNavigationWinsEvenWithRenamedIdsAndAStaleViewer() {
        val viewer = listOf(pager, group, topTab) + leftButtons
        for (name in listOf("Messages", "Home", "Explore", "Search", "Stories", "Profile")) {
            val other = topTab.copy(id = "new_destination", control = buttonRole(name))
            assertEquals(Verdict.OTHER_SCREEN, ReelsDetector.evaluate(viewer + other))
            assertEquals(Verdict.OTHER_SCREEN, ReelsDetector.evaluate(listOf(page("clips_viewer_root"), other)))
            assertTrue(ReelsDetector.evaluate(viewer + other.copy(selected = false)).viewing)
        }
        assertEquals(Control.NONE, buttonRole("My profile"))
    }

    @Test fun selectedMessagesTabOverridesAStaleViewerButItsIconAloneDoesNot() {
        val viewer = page("clips_viewer_view_pager")
        val messages = tab.copy(id = "direct_tab", left = 40, right = 60)
        assertEquals(Verdict.OTHER_SCREEN, ReelsDetector.evaluate(listOf(viewer, messages)))
        assertTrue(ReelsDetector.evaluate(listOf(viewer, tab, messages.copy(selected = false))).viewing)
        assertTrue(ReelsDetector.evaluate(listOf(viewer, messages.copy(top = 10))).viewing)
    }

    @Test fun exploreGridThenImmersiveViewerThenBack() {
        val grid = listOf(page("explore_grid"), page("clips_viewer_container").copy(bottom = 30))
        assertFalse(ReelsDetector.evaluate(grid).viewing)
        assertTrue(ReelsDetector.evaluate(listOf(page("clips_viewer_view_pager"))).viewing)
        assertFalse(ReelsDetector.evaluate(grid).viewing)
    }

    @Test fun profileReelsGridIsNotTheViewer() {
        assertFalse(ReelsDetector.evaluate(listOf(tab, page("profile_header")) + controls).viewing)
        assertTrue(ReelsDetector.evaluate(listOf(page("clips_viewer_video_container"))).viewing)
    }

    @Test fun sharedReelRequiresOpeningTheViewerOutsideThread() {
        val thread = listOf(page("direct_thread_layout"), page("clips_viewer_root"))
        val viewer = listOf(
            page("unknown_pager"),
            action("clips_viewer_like_button", Control.NONE, 35),
            action("clips_viewer_send_button", Control.NONE, 50)
        )
        assertFalse(ReelsDetector.evaluate(thread).viewing)
        assertEquals(Verdict.VIEWER_CONTROLS, ReelsDetector.evaluate(viewer))
        assertFalse(ReelsDetector.evaluate(thread).viewing)
    }

    @Test fun feedStoriesAndInboxOverrideViewerEvidence() {
        for (id in listOf("main_feed_recycler_view", "reel_viewer_container", "story_viewer", "direct_inbox")) {
            assertEquals(Verdict.OTHER_SCREEN, ReelsDetector.evaluate(listOf(page(id), page("clips_viewer_root"))))
        }
    }

    @Test fun inlineVideoOrUnselectedTabOrMissingEvidenceDoesNotCount() {
        assertFalse(ReelsDetector.evaluate(emptyList()).viewing)
        assertFalse(ReelsDetector.evaluate(listOf(page("clips_viewer_root").copy(bottom = 50))).viewing)
        assertFalse(ReelsDetector.evaluate(listOf(page(""), tab.copy(selected = false)) + controls).viewing)
        assertFalse(ReelsDetector.evaluate(listOf(page(""), tab) + controls.map { it.copy(left = 5, right = 14) }).viewing)
    }

    @Test fun onlyQualifiedStaticResourceNamesAreAccepted() {
        assertEquals("clips_tab", safeResourceId("$INSTAGRAM:id/clips_tab"))
        for (value in listOf(null, "other:id/test", "test", "$INSTAGRAM:id/hello world",
            "$INSTAGRAM:id/user@domain", "$INSTAGRAM:id/item\nmore", "$INSTAGRAM:id/" + "a".repeat(81))) {
            assertEquals("", safeResourceId(value))
        }
    }

    @Test fun buttonRolesAreExactMatchesOnly() {
        assertEquals(Control.LIKE, buttonRole("Like"))
        assertEquals(Control.NONE, buttonRole("Like this"))
        assertEquals(Control.NONE, buttonRole("Reels from a profile"))
        assertEquals(Control.NONE, buttonRole(null))
    }
}
