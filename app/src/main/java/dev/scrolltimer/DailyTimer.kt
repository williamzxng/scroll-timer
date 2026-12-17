package dev.scrolltimer

import java.time.ZonedDateTime
import java.util.Locale

data class DayTotal(val day: Long, val millis: Long)

/** Wall time selects the local day. Only the monotonic clock measures a session. */
data class Moment(val local: ZonedDateTime, val uptimeMillis: Long) {
    val day: Long get() = local.toLocalDate().toEpochDay()

    fun sinceMidnight(): Long {
        val midnight = local.toLocalDate().atStartOfDay(local.zone)
        return local.toInstant().toEpochMilli() - midnight.toInstant().toEpochMilli()
    }

    fun untilMidnight(): Long {
        val midnight = local.toLocalDate().plusDays(1).atStartOfDay(local.zone)
        return midnight.toInstant().toEpochMilli() - local.toInstant().toEpochMilli()
    }
}

class DailyTimer(saved: DayTotal) {
    var total = saved
        private set
    private var lastSample: Long? = null
    val running: Boolean get() = lastSample != null

    // Always restore paused. Neither a reboot nor downtime is evidence of viewing.
    fun update(now: Moment, viewing: Boolean = running): DayTotal {
        val delta = lastSample?.let { (now.uptimeMillis - it).coerceAtLeast(0) } ?: 0L
        total = if (now.day == total.day) {
            DayTotal(now.day, total.millis + delta)
        } else {
            // The first tick after midnight can be late. Keep only the part after midnight.
            DayTotal(now.day, minOf(delta, now.sinceMidnight()))
        }
        lastSample = if (viewing) now.uptimeMillis else null
        return total
    }

    fun nextTickMillis(now: Moment): Long =
        minOf(1000 - total.millis % 1000, now.untilMidnight()).coerceAtLeast(1)
}

fun formatTime(millis: Long, hideZeroHours: Boolean = false): String {
    val seconds = millis / 1000
    if (hideZeroHours && seconds < 3600) {
        return String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60)
    }
    return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
}
