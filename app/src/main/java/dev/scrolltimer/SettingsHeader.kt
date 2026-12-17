package dev.scrolltimer

import android.content.Context
import android.util.AttributeSet
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout

/** Keep the title intact when large text or a narrow window leaves too little room. */
class SettingsHeader(context: Context, attrs: AttributeSet) : LinearLayout(context, attrs) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val title = getChildAt(0)
        val toggle = getChildAt(1)
        title.measure(0, 0)
        toggle.measure(0, 0)
        val switchParams = toggle.layoutParams as LayoutParams
        val needed = title.measuredWidth + switchParams.marginStart + toggle.measuredWidth
        val stacked = needed > MeasureSpec.getSize(widthMeasureSpec)
        orientation = if (stacked) VERTICAL else HORIZONTAL
        (title.layoutParams as LayoutParams).apply {
            width = if (stacked) MATCH_PARENT else 0
            weight = if (stacked) 0f else 1f
        }
        switchParams.width = if (stacked) MATCH_PARENT else WRAP_CONTENT
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }
}
