package dev.scrolltimer

import android.app.Activity
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

/** Preview every movement, but save only on release, reset or a keyboard/accessibility change. */
class StyleControls(private val activity: Activity, private val save: (TimerStyle) -> Unit) {
    private val preview = activity.findViewById<FrameLayout>(R.id.preview)
    private val pill = TimerPill(preview.context)
    private val fonts = activity.findViewById<RadioGroup>(R.id.fonts)
    private val fontChoices = mapOf(
        TimerFont.SYSTEM to R.id.font_system,
        TimerFont.CONDENSED to R.id.font_condensed,
        TimerFont.SORA to R.id.font_sora,
        TimerFont.OUTFIT to R.id.font_outfit,
        TimerFont.BOLD to R.id.font_bold
    )
    private val reset = activity.findViewById<View>(R.id.reset)
    private val size = activity.findViewById<SeekBar>(R.id.size)
    private val position = activity.findViewById<SeekBar>(R.id.position)
    private val numbers = activity.findViewById<SeekBar>(R.id.number_opacity)
    private val shadow = activity.findViewById<SeekBar>(R.id.shadow_strength)
    private val background = activity.findViewById<SeekBar>(R.id.background_opacity)
    private val animate = activity.findViewById<Switch>(R.id.animate_digits)
    private val hideHours = activity.findViewById<Switch>(R.id.hide_zero_hours)
    private var dragging: SeekBar? = null
    private var displayed: TimerStyle? = null

    init {
        pill.visibility = View.INVISIBLE
        pill.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> positionPreview() }
        preview.apply {
            clipToOutline = true
            addView(pill, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
        }
        for ((font, id) in fontChoices) {
            val option = activity.findViewById<RadioButton>(id)
            option.typeface = font.typeface(option.context)
            if (font == TimerFont.SORA) {
                option.fontFeatureSettings = "tnum"
                option.textScaleX = font.widthScale
                option.setTextSize(TypedValue.COMPLEX_UNIT_PX, option.textSize * font.sizeScale)
            }
            option.setOnClickListener {
                val style = displayed?.copy(font = font) ?: return@setOnClickListener
                render(style)
                save(style)
            }
        }
        setup(size, TimerStyle.SIZES, 1)
        setup(position, TimerStyle.TOP_OFFSETS, 1)
        setup(numbers, TimerStyle.NUMBERS, 5)
        setup(shadow, TimerStyle.SHADOWS, 5)
        setup(background, TimerStyle.BACKGROUNDS, 5)
        animate.setOnClickListener {
            val style = displayed?.copy(animated = animate.isChecked) ?: return@setOnClickListener
            render(style)
            save(style)
        }
        hideHours.setOnClickListener {
            val style = displayed?.copy(hideZeroHours = hideHours.isChecked) ?: return@setOnClickListener
            render(style)
            save(style)
        }
        reset.setOnClickListener {
            val defaults = TimerStyle()
            show(defaults)
            save(defaults)
        }
    }

    fun showTime(time: String) {
        if (pill.visibility != View.VISIBLE) {
            pill.label = time
            pill.visibility = View.VISIBLE
        } else {
            pill.showTime(time)
        }
    }

    private fun positionPreview() {
        val style = displayed ?: return
        val margin = 8 * preview.resources.displayMetrics.density
        val travel = (preview.height - pill.height - 2 * margin).coerceAtLeast(0f)
        pill.translationY = travel * (style.topOffsetDp.toFloat() / TimerStyle.TOP_OFFSETS.last - .5f)
    }

    private fun setup(bar: SeekBar, range: IntRange, step: Int) {
        bar.min = range.first / step
        bar.max = range.last / step
        bar.keyProgressIncrement = 1
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(view: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val style = displayed?.copy(
                    size = size.progress,
                    topOffsetDp = position.progress,
                    numbers = numbers.progress * 5,
                    shadowStrength = shadow.progress * 5,
                    background = background.progress * 5
                ) ?: return
                render(style)
                if (dragging == null) save(style)
            }

            override fun onStartTrackingTouch(view: SeekBar) { dragging = view }
            override fun onStopTrackingTouch(view: SeekBar) = finishDrag()
        })
    }

    fun finishDrag() {
        if (dragging == null) return
        dragging = null
        displayed?.let(save)
    }

    fun show(style: TimerStyle) {
        if (dragging != null || displayed == style) return
        size.progress = style.size
        position.progress = style.topOffsetDp
        numbers.progress = style.numbers / 5
        shadow.progress = style.shadowStrength / 5
        background.progress = style.background / 5
        size.isEnabled = true
        position.isEnabled = true
        numbers.isEnabled = true
        shadow.isEnabled = true
        background.isEnabled = true
        animate.isEnabled = true
        hideHours.isEnabled = true
        fontChoices.values.forEach { activity.findViewById<RadioButton>(it).isEnabled = true }
        reset.isEnabled = true
        render(style)
    }

    private fun render(style: TimerStyle) {
        if (displayed?.font != style.font) {
            val id = fontChoices.getValue(style.font)
            fonts.check(id)
            activity.findViewById<TextView>(R.id.font_value).text =
                activity.findViewById<RadioButton>(id).contentDescription
        }
        displayed = style
        animate.isChecked = style.animated
        hideHours.isChecked = style.hideZeroHours
        pill.applyStyle(style)
        positionPreview()
        fun value(bar: SeekBar, id: Int, format: Int, amount: Int) {
            val label = activity.getString(format, amount)
            activity.findViewById<TextView>(id).text = label
            bar.stateDescription = label
        }
        value(size, R.id.size_value, R.string.size_value, style.size)
        value(position, R.id.position_value, R.string.position_value, style.topOffsetDp)
        value(numbers, R.id.number_opacity_value, R.string.percent_value, style.numbers)
        value(shadow, R.id.shadow_strength_value, R.string.percent_value, style.shadowStrength)
        value(background, R.id.background_opacity_value, R.string.percent_value, style.background)
    }
}
