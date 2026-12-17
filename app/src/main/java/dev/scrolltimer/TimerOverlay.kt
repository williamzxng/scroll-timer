package dev.scrolltimer

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.view.WindowManager.LayoutParams

class TimerOverlay(private val service: AccessibilityService) {
    private val manager = service.getSystemService(WindowManager::class.java)
    private var pill: TimerPill? = null
    private val safeTypes = WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
    private var placedStyle: TimerStyle? = null

    private fun layout(view: TimerPill, style: TimerStyle) = LayoutParams(
        LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT,
        LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCHABLE,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        // Some overlay windows ignore the fitted status bar in landscape. Use screen
        // coordinates and apply the union of bars and cutouts ourselves, exactly once.
        fitInsetsTypes = 0
        layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        val metrics = manager.currentWindowMetrics
        val insets = metrics.windowInsets.getInsetsIgnoringVisibility(safeTypes)
        val safeHeight = metrics.bounds.height() - insets.top - insets.bottom
        val safeWidth = metrics.bounds.width() - insets.left - insets.right
        view.measure(0, 0)
        width = view.measuredWidth.coerceAtMost(safeWidth.coerceAtLeast(1))
        height = view.measuredHeight.coerceAtMost(safeHeight.coerceAtLeast(1))
        x = (insets.left - insets.right) / 2
        y = insets.top + topOffsetPixels(
            style.topOffsetDp, service.resources.displayMetrics.density, safeHeight, height
        )
        windowAnimations = 0
    }

    fun show(millis: Long, style: TimerStyle) {
        val time = style.overlayTime(millis)
        val existing = pill
        val view = existing ?: TimerPill(service, style).apply { label = time }
        try {
            if (existing == null) {
                manager.addView(view, layout(view, style))
                pill = view
            } else {
                val resize = placedStyle != style || view.label.length != time.length
                if (placedStyle != style) view.applyStyle(style)
                view.showTime(time)
                // At one hour and midnight the new label must be measured before
                // WindowManager centres it. Keep the same window attached.
                if (resize) manager.updateViewLayout(view, layout(view, style))
            }
            placedStyle = style
        } catch (_: WindowManager.BadTokenException) {
            // The system may unbind the service while its last event is in flight.
        } catch (_: WindowManager.InvalidDisplayException) {
            // A display was disconnected.
        }
    }

    fun hide() {
        pill?.let { manager.removeViewImmediate(it) }
        pill = null
    }

    fun confirmPosition() {
        val view = pill ?: return
        if (!view.isAttachedToWindow) return
        val next = layout(view, placedStyle ?: return)
        val old = view.layoutParams as LayoutParams
        if (old.x != next.x || old.y != next.y || old.width != next.width || old.height != next.height) {
            manager.updateViewLayout(view, next)
        }
    }
}
