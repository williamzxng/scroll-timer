package dev.scrolltimer

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import android.view.animation.PathInterpolator
import kotlin.math.roundToInt

internal fun TimerFont.typeface(context: Context): Typeface = when (this) {
    TimerFont.SYSTEM -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
    TimerFont.CONDENSED -> Typeface.create("sans-serif-condensed-medium", Typeface.NORMAL)
    TimerFont.SORA -> context.resources.getFont(R.font.sora_medium)
    TimerFont.OUTFIT -> context.resources.getFont(R.font.outfit_medium)
    TimerFont.BOLD -> Typeface.create("sans-serif-black", Typeface.NORMAL)
}

/** Preview and overlay share fixed digit widths, with or without the hours pair. */
class TimerPill(context: Context, initial: TimerStyle) : View(context) {
    constructor(context: Context) : this(context, TimerStyle())

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        textAlign = Paint.Align.CENTER
        fontFeatureSettings = "tnum"
    }
    private val outgoing by lazy { Paint() }
    private val incoming by lazy { Paint() }
    private var current: TimerStyle? = null
    private lateinit var geometry: PillGeometry
    private var baseline = 0f
    private var previous = ""
    private var changing = 0
    private var fraction = 1f
    private var animator: ValueAnimator? = null

    var label = "00:00:00"
        set(value) {
            finishRoll()
            if (field.length != value.length) requestLayout()
            field = value
            invalidate()
        }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        applyStyle(initial)
    }

    fun showTime(value: String) {
        if (value == label) return
        val old = label
        label = value
        if (current?.animated != true || !isShown || !ValueAnimator.areAnimatorsEnabled()) return
        changing = rollingDigits(old, value)
        if (changing == 0) return
        previous = old
        fraction = 0f
        if (animator == null) {
            animator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 240L
                interpolator = PathInterpolator(.42f, 0f, .34f, 1f)
                addUpdateListener {
                    fraction = it.animatedFraction
                    if (fraction >= 1f) changing = 0
                    invalidate()
                }
            }
        }
        animator?.start()
    }

    private fun finishRoll() {
        animator?.cancel()
        changing = 0
        fraction = 1f
    }

    override fun onDetachedFromWindow() {
        finishRoll()
        super.onDetachedFromWindow()
    }

    fun applyStyle(style: TimerStyle) {
        val old = current
        if (old == style) return
        if (!style.animated) finishRoll()
        if (old?.size != style.size || old.font != style.font) {
            val em = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, style.size.toFloat(), resources.displayMetrics
            )
            ink.typeface = style.font.typeface(context)
            // Measure the adjusted digits against a 100 px reference. The pill's
            // height and side padding still use the selected size for every face.
            ink.textScaleX = style.font.widthScale
            ink.textSize = 100f * style.font.sizeScale
            val widths = FloatArray(11)
            ink.getTextWidths("0123456789:", widths)
            val bounds = Rect()
            ink.getTextBounds("0123456789", 0, 10, bounds)
            geometry = PillGeometry(em, (0..9).maxOf { widths[it] } / 100f, widths[10] / 100f)
            baseline = -bounds.exactCenterY() * em / 100f
            ink.textSize = em * style.font.sizeScale
            requestLayout()
        }
        ink.setDigitOpacity(style, 1f)
        fill.color = Color.argb(style.backgroundAlpha, 48, 48, 48)
        current = style
        invalidate()
    }

    // The two sliders are independent, but a rolling digit and its shadow fade together.
    private fun Paint.setDigitOpacity(style: TimerStyle, progress: Float) {
        color = Color.argb((style.textAlpha * progress).roundToInt(), 255, 255, 255)
        val shade = (style.shadowAlpha * progress).roundToInt()
        if (shade == 0) clearShadowLayer()
        else setShadowLayer(textSize * .12f, 0f, textSize * .055f, Color.argb(shade, 0, 0, 0))
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(
            resolveSize(geometry.widthFor(label).roundToInt(), widthMeasureSpec),
            resolveSize(geometry.height.roundToInt(), heightMeasureSpec)
        )
    }

    override fun onDraw(canvas: Canvas) {
        val g = geometry
        val pillWidth = g.widthFor(label)
        canvas.save()
        canvas.translate(width / 2f, height / 2f)
        if (width < pillWidth.roundToInt() || height < g.height.roundToInt()) {
            val scale = minOf(width / pillWidth, height / g.height)
            canvas.scale(scale, scale)
        }
        val half = g.height / 2f
        if (fill.alpha != 0) {
            canvas.drawRoundRect(-pillWidth / 2f, -half, pillWidth / 2f, half, half, half, fill)
        }
        if (changing != 0) {
            val style = checkNotNull(current)
            outgoing.set(ink)
            incoming.set(ink)
            outgoing.setDigitOpacity(style, 1f - fraction)
            incoming.setDigitOpacity(style, fraction)
        }
        val travel = ink.textSize * .94f
        var x = -pillWidth / 2f + g.side
        for (i in label.indices) {
            val advance = if (label[i] == ':') g.separator else g.digit
            val center = x + advance / 2f
            if (changing and (1 shl i) == 0) {
                canvas.drawText(label, i, i + 1, center, baseline, ink)
            } else {
                canvas.save()
                canvas.clipRect(-pillWidth / 2f, -travel * .55f, pillWidth / 2f, travel * .55f)
                canvas.drawText(previous, i, i + 1, center, baseline - travel * fraction, outgoing)
                canvas.drawText(label, i, i + 1, center, baseline + travel * (1 - fraction), incoming)
                canvas.restore()
            }
            x += advance
        }
        canvas.restore()
    }
}
