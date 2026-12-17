package dev.scrolltimer

const val INSTAGRAM = "com.instagram.android"

// A deliberately small, content-free representation of a visible control.
// Coordinates are percentages of the screen. Parent is an index in the same sample.
enum class Control { REELS_TAB, LIKE, COMMENT, SHARE, NONE }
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
}

enum class Verdict(val viewing: Boolean) {
    OTHER_SCREEN(false), INSUFFICIENT_EVIDENCE(false),
    VIEWER(true), VIEWER_CONTROLS(true), REELS_TAB_WITH_CONTROLS(true)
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
        (node.selected && node.top >= 75 && isExitTab(node.id))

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

        val rail = nodes.filter { it.onRail }
        val specific = rail.mapNotNull { viewerActions[it.id] }.toSet()
        val fullPager = nodes.any { it.large && (it.scrollable || it.kind == Kind.PAGER) }
        if (specific.size >= 2 && fullPager) return Verdict.VIEWER_CONTROLS

        val selectedTab = nodes.any {
            it.selected && it.top >= 75 && (it.id in tabIds || it.control == Control.REELS_TAB)
        }
        val actions = rail.map { viewerActions[it.id] ?: it.control }
        if (selectedTab && fullPager && Control.LIKE in actions &&
            Control.COMMENT in actions && Control.SHARE in actions
        ) return Verdict.REELS_TAB_WITH_CONTROLS

        return Verdict.INSUFFICIENT_EVIDENCE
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
        "Like".contentEquals(label, ignoreCase = true) ||
            "Unlike".contentEquals(label, ignoreCase = true) -> Control.LIKE
        "Comment".contentEquals(label, ignoreCase = true) ||
            "Comments".contentEquals(label, ignoreCase = true) -> Control.COMMENT
        "Share".contentEquals(label, ignoreCase = true) ||
            "Send".contentEquals(label, ignoreCase = true) -> Control.SHARE
        else -> Control.NONE
    }
}
