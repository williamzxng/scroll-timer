package dev.scrolltimer

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.widget.TextView
import kotlin.math.roundToInt

/** Render the preview and the real overlay with exactly the same dimensions and paint. */
class TimerPill(context: Context) : TextView(context) {
    private val fill = GradientDrawable().apply { cornerRadius = dp(100).toFloat() }
    private var current: TimerStyle? = null

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        fontFeatureSettings = "tnum"
        includeFontPadding = false
        setSingleLine()
        setPadding(dp(10), dp(4), dp(10), dp(4))
        background = fill
    }

    fun applyStyle(style: TimerStyle) {
        if (current == style) return
        current = style
        setTextSize(TypedValue.COMPLEX_UNIT_SP, style.size.toFloat())
        setTextColor(Color.argb(style.textAlpha, 255, 255, 255))
        // Fade the shadow too, so low opacity numbers don't leave a dark outline.
        val shadow = 150 * minOf(style.numbers, 85) / 85
        setShadowLayer(dp(1).toFloat(), 0f, 0f, Color.argb(shadow, 0, 0, 0))
        fill.setColor(Color.argb(style.backgroundAlpha, 48, 48, 48))
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
}
