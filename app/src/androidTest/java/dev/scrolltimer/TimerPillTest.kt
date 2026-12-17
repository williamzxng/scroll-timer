package dev.scrolltimer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerPillTest {
    @Test fun shadowStrengthDarkensWhiteBackgroundAndCanBeRemoved() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            // Draw just the timer into an empty bitmap. White digits on white
            // leave only the shadow visible, even at low number opacity.
            val style = TimerStyle()
            val pill = TimerPill(instrumentation.targetContext, style)
            pill.label = "12:34"
            pill.measure(0, 0)
            pill.layout(0, 0, pill.measuredWidth, pill.measuredHeight)
            val bitmap = Bitmap.createBitmap(pill.width, pill.height, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(pill.width * pill.height)
            fun darkness(strength: Int): Int {
                pill.applyStyle(style.copy(shadowStrength = strength))
                bitmap.eraseColor(Color.WHITE)
                pill.draw(Canvas(bitmap))
                bitmap.getPixels(pixels, 0, pill.width, 0, 0, pill.width, pill.height)
                return pixels.sumOf { 255 - Color.red(it) }
            }
            val soft = darkness(25)
            val strong = darkness(95)
            assertTrue(soft > 0)
            assertTrue(strong > soft)
            assertTrue(darkness(100) > strong)
            assertEquals(0, darkness(0))
            assertEquals(soft, darkness(25))
        }
    }
}
