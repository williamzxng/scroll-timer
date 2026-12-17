package dev.scrolltimer

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.math.roundToInt
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** One bounded walk of the active Instagram window. No node or event is retained. */
object WindowReader {
    private const val LIMIT = 350
    private const val MAX_DEPTH = 32

    suspend fun read(
        root: AccessibilityNodeInfo, screen: Rect, checkTabFirst: Boolean, diagnostic: Boolean
    ): List<UiNode> {
        val context = currentCoroutineContext()
        val nodes = ArrayList<UiNode>()
        var visited = 0
        var excluded = false
        fun walk(node: AccessibilityNodeInfo, parent: Int, depth: Int, descend: Boolean = true) {
            try {
                context.ensureActive()
                if (!INSTAGRAM.contentEquals(node.packageName) || node.isPassword) return
                var index = parent
                val rect = Rect()
                node.getBoundsInScreen(rect)
                if (node.isVisibleToUser && rect.intersect(screen)) {
                    fun x(value: Int) = ((value - screen.left) * 100f / screen.width()).roundToInt()
                    fun y(value: Int) = ((value - screen.top) * 100f / screen.height()).roundToInt()
                    val kind = when (node.className) {
                        "android.widget.Button", "android.widget.ImageButton" -> Kind.BUTTON
                        "android.widget.ImageView" -> Kind.IMAGE
                        "android.widget.EditText" -> Kind.INPUT
                        "android.widget.TextView" -> Kind.TEXT
                        "androidx.viewpager.widget.ViewPager", "androidx.viewpager2.widget.ViewPager2" -> Kind.PAGER
                        "android.widget.ListView", "androidx.recyclerview.widget.RecyclerView" -> Kind.LIST
                        else -> Kind.OTHER
                    }
                    val role = if ((node.isClickable || node.isSelected) && !node.isEditable &&
                        (x(rect.left) >= 65 || y(rect.top) >= 75)
                    ) buttonRole(node.contentDescription) else Control.NONE
                    index = nodes.size
                    nodes.add(
                        UiNode(
                            safeResourceId(node.viewIdResourceName), kind, parent,
                            x(rect.left), y(rect.top), x(rect.right), y(rect.bottom),
                            node.isSelected, node.isScrollable, node.isClickable, role
                        )
                    )
                    if (!diagnostic && ReelsDetector.rulesOutViewer(nodes.last())) {
                        excluded = true
                        return
                    }
                }
                if (!descend || depth >= MAX_DEPTH) return
                for (i in 0 until node.childCount) {
                    if (excluded || ++visited >= LIMIT) break
                    context.ensureActive()
                    node.getChild(i)?.let { walk(it, index, depth + 1) }
                }
            } finally {
                @Suppress("DEPRECATION")
                node.recycle() // Required on Android 12, a no-op on newer releases.
            }
        }
        // On navigation, check the active tab before walking the page. Never
        // descend into an inbox once an exit signal is confirmed.
        if (checkTabFirst) {
            fun collectById(id: String) {
                root.findAccessibilityNodeInfosByViewId("$INSTAGRAM:id/$id").forEach {
                    walk(it, -1, 0, descend = false)
                }
            }
            var done = true
            try {
                collectById(ReelsDetector.REELS_TAB)
                if (nodes.any { it.selected }) {
                    collectById(ReelsDetector.VIEWER_PAGER)
                } else if (nodes.isNotEmpty()) {
                    collectById("direct_tab")
                }
                if (excluded || ReelsDetector.confirmedTab(nodes)) return nodes
                done = false
            } finally {
                @Suppress("DEPRECATION")
                if (done) root.recycle()
            }
            nodes.clear()
        }
        walk(root, -1, 0)
        return nodes
    }
}
