package dev.scrolltimer

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.math.roundToInt

/** One bounded walk of the active Instagram window. No node or event is retained. */
object WindowReader {
    private const val LIMIT = 350
    private const val MAX_DEPTH = 32

    fun read(root: AccessibilityNodeInfo, screen: Rect, checkTabFirst: Boolean = false): List<UiNode> {
        val nodes = ArrayList<UiNode>()
        var visited = 0
        fun walk(node: AccessibilityNodeInfo, parent: Int, depth: Int, descend: Boolean = true) {
            try {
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
                }
                if (!descend || depth >= MAX_DEPTH) return
                for (i in 0 until node.childCount) {
                    if (++visited >= LIMIT) break
                    node.getChild(i)?.let { walk(it, index, depth + 1) }
                }
            } finally {
                @Suppress("DEPRECATION")
                node.recycle() // Required on Android 12, a no-op on newer releases.
            }
        }
        // On entry only, ask Android for the two specific controls before walking
        // the whole window. The settling pass and diagnostics always use the full tree.
        if (checkTabFirst) {
            fun collectById(id: String) {
                root.findAccessibilityNodeInfosByViewId("$INSTAGRAM:id/$id").forEach {
                    walk(it, -1, 0, descend = false)
                }
            }
            collectById(ReelsDetector.REELS_TAB)
            if (nodes.any { it.selected }) collectById(ReelsDetector.VIEWER_PAGER)
            if (ReelsDetector.confirmedTab(nodes)) {
                @Suppress("DEPRECATION")
                root.recycle()
                return nodes
            }
            nodes.clear()
        }
        walk(root, -1, 0)
        return nodes
    }
}
