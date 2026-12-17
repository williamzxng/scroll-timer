package dev.scrolltimer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import kotlin.math.roundToInt

/** Preview and overlay draw the same fixed eight slots. No layout passes on timer ticks. */
class TimerPill(context: Context, initial: TimerStyle) : View(context) {
    constructor(context: Context) : this(context, TimerStyle())

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textAlign = Paint.Align.CENTER
        fontFeatureSettings = "tnum"
    }
    private var current: TimerStyle? = null
    private lateinit var geometry: PillGeometry
    private var baseline = 0f

    var label = "00:00:00"
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        applyStyle(initial)
    }

    fun applyStyle(style: TimerStyle) {
        val old = current
        if (old == style) return
        if (old?.size != style.size || old.font != style.font) {
            val em = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, style.size.toFloat(), resources.displayMetrics
            )
            ink.typeface = Typeface.create(style.font.family, Typeface.NORMAL)
            // Measure at one reference size so rounding cannot change the proportions.
            ink.textSize = 100f
            val widths = FloatArray(11)
            ink.getTextWidths("0123456789:", widths)
            val bounds = Rect()
            ink.getTextBounds("0123456789", 0, 10, bounds)
            geometry = PillGeometry(em, (0..9).maxOf { widths[it] } / 100f, widths[10] / 100f)
            baseline = -bounds.exactCenterY() * em / 100f
            ink.textSize = em
            requestLayout()
        }
        val shadow = 150 * minOf(style.numbers, 85) / 85
        ink.setShadowLayer(ink.textSize / 16f, 0f, 0f, Color.argb(shadow, 0, 0, 0))
        ink.color = Color.argb(style.textAlpha, 255, 255, 255)
        fill.color = Color.argb(style.backgroundAlpha, 48, 48, 48)
        current = style
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(
            resolveSize(geometry.width.roundToInt(), widthMeasureSpec),
            resolveSize(geometry.height.roundToInt(), heightMeasureSpec)
        )
    }

    override fun onDraw(canvas: Canvas) {
        val g = geometry
        val scale = minOf(1f, width / g.width, height / g.height)
        canvas.save()
        canvas.translate(width / 2f, height / 2f)
        canvas.scale(scale, scale)
        val half = g.height / 2f
        canvas.drawRoundRect(-g.width / 2f, -half, g.width / 2f, half, half, half, fill)
        var x = -g.width / 2f + g.side
        for (i in label.indices) {
            val advance = if (label[i] == ':') g.separator else g.digit
            canvas.drawText(label, i, i + 1, x + advance / 2f, baseline, ink)
            x += advance
        }
        canvas.restore()
    }
}
