package dev.scrolltimer

import android.app.Activity
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.SeekBar
import android.widget.TextView

/** Preview every movement, but save only on release, reset or a keyboard/accessibility change. */
class StyleControls(private val activity: Activity, private val save: (TimerStyle) -> Unit) {
    private val pill = TimerPill(activity)
    private val reset = activity.findViewById<View>(R.id.reset)
    private val size = activity.findViewById<SeekBar>(R.id.size)
    private val numbers = activity.findViewById<SeekBar>(R.id.number_opacity)
    private val background = activity.findViewById<SeekBar>(R.id.background_opacity)
    private var dragging: SeekBar? = null
    private var displayed: TimerStyle? = null

    init {
        pill.setText(R.string.sample)
        activity.findViewById<FrameLayout>(R.id.preview).apply {
            clipToOutline = true
            addView(pill, FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
        }
        setup(size, TimerStyle.SIZES, 1)
        setup(numbers, TimerStyle.NUMBERS, 5)
        setup(background, TimerStyle.BACKGROUNDS, 5)
        reset.setOnClickListener {
            val defaults = TimerStyle()
            show(defaults)
            save(defaults)
        }
    }

    private fun setup(bar: SeekBar, range: IntRange, step: Int) {
        bar.min = range.first / step
        bar.max = range.last / step
        bar.keyProgressIncrement = 1
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(view: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val style = TimerStyle(size.progress, numbers.progress * 5, background.progress * 5)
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
        numbers.progress = style.numbers / 5
        background.progress = style.background / 5
        size.isEnabled = true
        numbers.isEnabled = true
        background.isEnabled = true
        reset.isEnabled = true
        render(style)
    }

    private fun render(style: TimerStyle) {
        displayed = style
        pill.applyStyle(style)
        fun value(bar: SeekBar, id: Int, format: Int, amount: Int) {
            val label = activity.getString(format, amount)
            activity.findViewById<TextView>(id).text = label
            bar.stateDescription = label
        }
        value(size, R.id.size_value, R.string.size_value, style.size)
        value(numbers, R.id.number_opacity_value, R.string.percent_value, style.numbers)
        value(background, R.id.background_opacity_value, R.string.percent_value, style.background)
    }
}
