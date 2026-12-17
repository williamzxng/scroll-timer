package dev.scrolltimer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerPillTest {
    @Test fun soraFitsTheOtherFontsAndSwitchingBackRestoresTheOriginalSize() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val pill = TimerPill(instrumentation.targetContext)
            for (size in TimerStyle.SIZES) {
                for (time in listOf("08:58", "00:37:42")) {
                    pill.label = time
                    fun measure(font: TimerFont): Pair<Int, Int> {
                        pill.applyStyle(TimerStyle(size = size, font = font))
                        pill.measure(0, 0)
                        return pill.measuredWidth to pill.measuredHeight
                    }
                    // Both typefaces are bundled, so this also works on devices
                    // whose system fonts have different metrics.
                    val outfit = measure(TimerFont.OUTFIT)
                    val sora = measure(TimerFont.SORA)
                    assertEquals(outfit.second, sora.second)
                    assertEquals(outfit.first.toFloat(), sora.first.toFloat(), outfit.first * .04f)
                    assertEquals(outfit, measure(TimerFont.OUTFIT))
                }
            }
        }
    }

    @Test fun soraSupportsTabularTimeAndStaysCentredAcrossTicks() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            val context = instrumentation.targetContext
            val paint = Paint().apply {
                typeface = TimerFont.SORA.typeface(context)
                fontFeatureSettings = "tnum"
                textSize = 100f
            }
            for (digit in "0123456789") {
                assertTrue(paint.hasGlyph(digit.toString()))
                assertEquals(paint.measureText("0"), paint.measureText(digit.toString()), 0.1f)
            }
            assertTrue(paint.hasGlyph(":"))
            val pill = TimerPill(context)
            fun width(time: String): Int {
                pill.label = time
                pill.measure(0, 0)
                return pill.measuredWidth
            }
            for (size in TimerStyle.SIZES) {
                pill.applyStyle(TimerStyle(size = size, font = TimerFont.SORA))
                assertEquals(width("11:11:11"), width("00:38:59"))
                assertEquals(width("11:11"), width("00:38"))
                assertTrue(width("00:38") < width("00:38:59"))
            }
        }
    }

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
