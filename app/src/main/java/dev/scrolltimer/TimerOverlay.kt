package dev.scrolltimer

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.widget.TextView
import kotlin.math.roundToInt

class TimerOverlay(private val service: AccessibilityService) {
    private val manager = service.getSystemService(WindowManager::class.java)
    private var pill: TextView? = null
    private fun dp(value: Int) = (value * service.resources.displayMetrics.density).roundToInt()

    private fun createPill() = TextView(service).apply {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        setTextColor(Color.argb(217, 255, 255, 255)) // White at 85% opacity.
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        // Keep the white digits legible on bright frames without darkening the whole pill.
        setShadowLayer(dp(1).toFloat(), 0f, 0f, Color.argb(150, 0, 0, 0))
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        fontFeatureSettings = "tnum"
        includeFontPadding = false
        setSingleLine()
        setPadding(dp(10), dp(4), dp(10), dp(4))
        background = GradientDrawable().apply {
            setColor(Color.argb(140, 48, 48, 48)) // Charcoal at 55% opacity.
            cornerRadius = dp(100).toFloat()
        }
    }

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

    fun show(millis: Long) {
        val label = formatTime(millis)
        pill?.let {
            if (!label.contentEquals(it.text)) it.text = label
            return
        }
        val view = createPill().apply { text = label }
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
