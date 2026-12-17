package dev.scrolltimer

const val INSTAGRAM = "com.instagram.android"

// A deliberately small, content-free representation of a visible control.
// Coordinates are percentages of the screen. Parent is an index in the same sample.
enum class Control { REELS_TAB, OTHER_TAB, LIKE, COMMENT, SHARE, NONE }
enum class Kind { BUTTON, IMAGE, LIST, PAGER, TEXT, INPUT, OTHER }

data class UiNode(
    val id: String,
    val kind: Kind,
    val parent: Int,
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
    val selected: Boolean = false,
    val scrollable: Boolean = false,
    val clickable: Boolean = false,
    val control: Control = Control.NONE
) {
    val large get() = right - left >= 75 && bottom - top >= 60
    val onRail get() = (left + right) / 2 >= 80 && right - left <= 25 && bottom - top <= 18
    val compact get() = right - left in 1..30 && bottom - top in 1..18
    val nearSide get() = (left + right) / 2 !in 31..69
    val navigation get() = selected && compact &&
        (top >= 75 || bottom <= 25 || right <= 20 || left >= 80)
    val largeScroller get() = large && (scrollable || kind == Kind.PAGER)
}

enum class Verdict(val viewing: Boolean) {
    OTHER_SCREEN(false), INSUFFICIENT_EVIDENCE(false),
    VIEWER(true), VIEWER_CONTROLS(true), REELS_TAB_WITH_CONTROLS(true), VIEWER_LAYOUT(true)
}

/**
 * Candidate selectors only. Check each against the on-device samples before treating
 * it as a reliable signal. A feed video, the word "Reels" or a tab alone never qualifies.
 */
object ReelsDetector {
    // Verified together in the Instagram 459 Reels tab. Other entry points use evaluate().
    const val VIEWER_PAGER = "clips_viewer_view_pager"
    const val REELS_TAB = "clips_tab"

    fun confirmedTab(nodes: List<UiNode>) =
        nodes.any { it.id == REELS_TAB && it.selected && it.top >= 75 } &&
            nodes.any { it.id == VIEWER_PAGER && it.large && it.scrollable }

    // The buttons are visible on Reels too. Only a tap or selection signals an exit.
    private val exitTabs = setOf("feed_tab", "direct_tab", "search_tab", "profile_tab")
    fun isExitTab(id: String) = id in exitTabs
    fun rulesOutViewer(node: UiNode) = node.id in blockingIds ||
        (node.selected && node.top >= 75 && isExitTab(node.id)) ||
        (node.navigation && (isExitTab(node.id) || node.control == Control.OTHER_TAB))

    private val viewerIds = setOf(
        VIEWER_PAGER, "clips_viewer_pager", "clips_viewer_container",
        "clips_viewer_root", "clips_viewer_video_container", "clips_viewer_media_container",
        "clips_viewer_video_layout", "clips_viewer_recycler_view", "reels_viewer_pager"
    )
    private val tabIds = setOf(REELS_TAB, "reels_tab", "tab_clips", "tab_reels")
    private val blockingIds = setOf(
        "direct_inbox", "direct_inbox_recycler_view", "direct_thread_layout",
        "direct_thread_recycler_view", "direct_thread_composer", "reel_viewer_container",
        "reel_viewer_view_pager", "stories_viewer", "story_viewer", "profile_header",
        "profile_header_container", "explore_grid", "feed_tab_fragment",
        "feed_recycler_view", "main_feed_recycler_view"
    )
    private val viewerActions = mapOf(
        "clips_viewer_like_button" to Control.LIKE,
        "clips_viewer_comment_button" to Control.COMMENT,
        "clips_viewer_comments_button" to Control.COMMENT,
        "clips_viewer_send_button" to Control.SHARE,
        "clips_viewer_share_button" to Control.SHARE
    )

    fun evaluate(nodes: List<UiNode>): Verdict {
        if (nodes.any(::rulesOutViewer)) return Verdict.OTHER_SCREEN
        if (nodes.any { it.large && it.id in viewerIds }) return Verdict.VIEWER

        if (nodes.none { it.largeScroller }) return Verdict.INSUFFICIENT_EVIDENCE
        val rail = nodes.filter { it.onRail }
        val specific = rail.mapNotNull { viewerActions[it.id] }.toSet()
        if (specific.size >= 2) return Verdict.VIEWER_CONTROLS

        val tab = nodes.firstOrNull {
            it.navigation && (it.id in tabIds || it.control == Control.REELS_TAB)
        } ?: return Verdict.INSUFFICIENT_EVIDENCE

        val actions = nodes.indices.filter { nodes[it].isAction() }
        if (actions.size != 3) return Verdict.INSUFFICIENT_EVIDENCE
        val buttons = actions.map { nodes[it] }
        if (!hasActionColumn(buttons)) return Verdict.INSUFFICIENT_EVIDENCE

        val owner = scrollingParent(nodes, actions.first())
        if (actions.any { scrollingParent(nodes, it) != owner }) return Verdict.INSUFFICIENT_EVIDENCE
        // Instagram can put the familiar right-hand controls above the video
        // as siblings. Keep supporting this layout with the bottom tab.
        if (tab.top >= 75 && buttons.all { it.onRail }) return Verdict.REELS_TAB_WITH_CONTROLS

        // In a changed layout, a normal list is ambiguous. Require the
        // controls to be children of the same full-screen page viewer.
        return if (owner >= 0 && nodes[owner].kind == Kind.PAGER) Verdict.VIEWER_LAYOUT
        else Verdict.INSUFFICIENT_EVIDENCE
    }

    private fun scrollingParent(nodes: List<UiNode>, index: Int): Int {
        // The reader visits parents before children. Ignore invalid links.
        var child = index
        while (nodes[child].parent in 0 until child) {
            child = nodes[child].parent
            if (nodes[child].largeScroller) return child
        }
        return -1
    }

    private fun UiNode.action() = viewerActions[id] ?: control
    private fun UiNode.isAction() = clickable && compact && when (action()) {
        Control.LIKE, Control.COMMENT, Control.SHARE -> true
        else -> false
    }

    // Infer the side and order from this window. A row of feed buttons or
    // actions scattered across several cards cannot establish a viewer.
    private fun hasActionColumn(buttons: List<UiNode>): Boolean {
        if (buttons.map { it.action() }.distinct().size != 3) return false
        val centres = buttons.map { (it.left + it.right) / 2 }
        if (!buttons.all { it.nearSide } || centres.max() - centres.min() > 6) return false
        return buttons.sortedBy { it.top }.zipWithNext().all { (above, below) ->
            below.top >= above.bottom && below.top - above.bottom <= 15
        }
    }
}

private val resourceName = Regex("[a-zA-Z_][a-zA-Z_0-9]{0,79}")

fun safeResourceId(qualified: String?): String {
    val prefix = "$INSTAGRAM:id/"
    if (qualified == null || !qualified.startsWith(prefix)) return ""
    return qualified.substring(prefix.length).takeIf(resourceName::matches) ?: ""
}

// Only compare short, fixed UI labels. The actual label is never returned or recorded.
fun buttonRole(label: CharSequence?): Control {
    if (label == null || label.length > 12) return Control.NONE
    return when {
        "Reels".contentEquals(label, ignoreCase = true) -> Control.REELS_TAB
        "Home".contentEquals(label, ignoreCase = true) ||
            "Messages".contentEquals(label, ignoreCase = true) ||
            "Search".contentEquals(label, ignoreCase = true) ||
            "Explore".contentEquals(label, ignoreCase = true) ||
            "Profile".contentEquals(label, ignoreCase = true) ||
            "Stories".contentEquals(label, ignoreCase = true) -> Control.OTHER_TAB
        "Like".contentEquals(label, ignoreCase = true) ||
            "Unlike".contentEquals(label, ignoreCase = true) -> Control.LIKE
        "Comment".contentEquals(label, ignoreCase = true) ||
            "Comments".contentEquals(label, ignoreCase = true) -> Control.COMMENT
        "Share".contentEquals(label, ignoreCase = true) ||
            "Send".contentEquals(label, ignoreCase = true) -> Control.SHARE
        else -> Control.NONE
    }
}
