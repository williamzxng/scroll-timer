package dev.scrolltimer

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogoTest {
    @Test fun headerIsTransparentAndBothMarksFollowTheTheme() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        for (night in listOf(false, true)) {
            val mode = if (night) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            val ctx = app.createConfigurationContext(Configuration().apply { uiMode = mode })
            fun draw(resource: Int): Bitmap {
                val icon = requireNotNull(ctx.getDrawable(resource))
                val side = icon.intrinsicWidth
                val image = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
                icon.setBounds(0, 0, side, side)
                icon.draw(Canvas(image))
                return image
            }
            val header = draw(R.drawable.timer_mark)
            val edge = header.width / 7
            assertEquals(0, Color.alpha(header.getPixel(edge, edge)))
            assertEquals(ctx.getColor(R.color.ink), header.getPixel(header.width / 2, header.height / 2))
            val launcher = draw(R.mipmap.ic_launcher)
            val centre = Color.red(launcher.getPixel(launcher.width / 2, launcher.height / 2))
            val surface = Color.red(launcher.getPixel(launcher.width / 2, launcher.height / 3))
            assertTrue(if (night) centre - surface > 160 else surface - centre > 160)
        }
    }
}
