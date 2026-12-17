package dev.scrolltimer

import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import kotlin.math.roundToInt
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** One bounded walk of the active Instagram window. No node or event is retained. */
object WindowReader {
    private const val LIMIT = 350
    private const val MAX_DEPTH = 32

    suspend fun read(
        root: AccessibilityNodeInfo, display: Rect, checkTabFirst: Boolean, diagnostic: Boolean
    ): List<UiNode> {
        val context = currentCoroutineContext()
        // During app switches the entire Instagram window can be translated off
        // the display. Clipping screen coordinates then shrinks a full-size Reel.
        // Keep the display dimensions so small previews still fail the size test.
        val local = Rect(0, 0, display.width(), display.height())
        // Android 12–13 and some virtual controls expose only screen coordinates.
        val bounds = Rect()
        root.getBoundsInScreen(bounds)
        val translated = Rect(display).apply {
            offsetTo(
                if (bounds.width() == width()) bounds.left else left,
                if (bounds.height() == height()) bounds.top else top
            )
        }
        val nodes = ArrayList<UiNode>()
        var visited = 0
        var excluded = false
        fun walk(node: AccessibilityNodeInfo, parent: Int, depth: Int, descend: Boolean = true) {
            try {
                context.ensureActive()
                if (!INSTAGRAM.contentEquals(node.packageName) || node.isPassword) return
                var index = parent
                val rect = Rect()
                if (Build.VERSION.SDK_INT >= 34) node.getBoundsInWindow(rect)
                val frame = if (!rect.isEmpty) local else {
                    node.getBoundsInScreen(rect)
                    translated
                }
                if (node.isVisibleToUser && rect.intersect(frame)) {
                    fun x(value: Int) = ((value - frame.left) * 100f / frame.width()).roundToInt()
                    fun y(value: Int) = ((value - frame.top) * 100f / frame.height()).roundToInt()
                    val kind = when (node.className) {
                        "android.widget.Button", "android.widget.ImageButton" -> Kind.BUTTON
                        "android.widget.ImageView" -> Kind.IMAGE
                        "android.widget.EditText" -> Kind.INPUT
                        "android.widget.TextView" -> Kind.TEXT
                        "androidx.viewpager.widget.ViewPager", "androidx.viewpager2.widget.ViewPager2" -> Kind.PAGER
                        "android.widget.ListView", "androidx.recyclerview.widget.RecyclerView" -> Kind.LIST
                        else -> Kind.OTHER
                    }
                    val item = UiNode(
                        safeResourceId(node.viewIdResourceName), kind, parent,
                        x(rect.left), y(rect.top), x(rect.right), y(rect.bottom),
                        node.isSelected, node.isScrollable, node.isClickable
                    )
                    index = nodes.size
                    nodes.add(when {
                        // Some custom viewers expose paging actions without a
                        // ViewPager class. Ordinary up/down scrolling doesn't qualify.
                        item.large && kind != Kind.PAGER && node.actionList.any {
                            it.id == AccessibilityAction.ACTION_PAGE_UP.id ||
                                it.id == AccessibilityAction.ACTION_PAGE_DOWN.id
                        } -> item.copy(kind = Kind.PAGER)
                        // Compare only fixed, short accessibility labels on
                        // navigation and small side controls. Never read node text.
                        (item.navigation || (item.clickable && item.compact && item.nearSide)) &&
                            !node.isEditable -> {
                            val role = buttonRole(node.contentDescription)
                            if (role == Control.NONE) item else item.copy(control = role)
                        }
                        else -> item
                    })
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
