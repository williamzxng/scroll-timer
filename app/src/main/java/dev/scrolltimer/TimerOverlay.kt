package dev.scrolltimer

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import kotlin.math.roundToInt

class TimerOverlay(private val service: AccessibilityService) {
    private val manager = service.getSystemService(WindowManager::class.java)
    private var pill: TimerPill? = null
    private fun dp(value: Int) = (value * service.resources.displayMetrics.density).roundToInt()

    private fun layout() = LayoutParams(
        LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT,
        LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCHABLE,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        // Let WindowManager fit the safe area once, including in immersive mode.
        fitInsetsTypes = WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
        setFitInsetsIgnoringVisibility(true)
        y = dp(6)
        windowAnimations = 0
    }

    fun show(millis: Long, style: TimerStyle) {
        val label = formatTime(millis)
        pill?.let {
            it.applyStyle(style)
            if (!label.contentEquals(it.text)) it.text = label
            return
        }
        val view = TimerPill(service).apply {
            applyStyle(style)
            text = label
        }
        try {
            manager.addView(view, layout())
            pill = view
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
}
