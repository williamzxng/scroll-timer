package dev.scrolltimer

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyTimerTest {
    private val zone = ZoneId.of("Australia/Sydney")
    private val start = ZonedDateTime.of(2026, 12, 17, 10, 0, 0, 0, zone)
    private val day = start.toLocalDate().toEpochDay()
    private val timer = DailyTimer(DayTotal(day, 0))
    private fun at(ms: Long) = Moment(start.plusNanos(ms * 1_000_000), ms)

    @Test fun pausedTimeNeverCountsAndFractionsCarryOver() {
        timer.update(at(1000), true)
        timer.update(at(1600), false)
        timer.update(at(90_000), false)
        timer.update(at(95_000), true)
        assertEquals(1050L, timer.update(at(95_450), false).millis)
    }

    @Test fun duplicateEventsAndDelayedUpdatesDoNotChangeSpeed() {
        timer.update(at(0), true)
        timer.update(at(0), true)
        timer.update(at(350), true)
        assertEquals(12_123L, timer.update(at(12_123)).millis)
        assertEquals(877L, timer.nextTickMillis(at(12_123)))
    }

    @Test fun movingTheWallClockWithinTodayDoesNotChangeDuration() {
        timer.update(at(0), true)
        timer.update(Moment(start.minusHours(1), 2000))
        assertEquals(3100L, timer.update(Moment(start.plusHours(5), 3100)).millis)
    }

    @Test fun lockPauseAndUnlockResumeExcludeSleep() {
        timer.update(at(0), true)
        timer.update(at(1000), false)
        timer.update(at(3_601_000), true)
        assertEquals(2000L, timer.update(at(3_602_000)).millis)
    }

    @Test fun rebootRestoresOnlySavedMilliseconds() {
        timer.update(at(100), true)
        val saved = timer.update(at(7500))
        val restored = DailyTimer(saved)
        assertFalse(restored.running)
        assertEquals(7400L, restored.update(Moment(start.plusHours(1), 4)).millis)
        restored.update(Moment(start.plusHours(1), 5), true)
        assertEquals(8400L, restored.update(Moment(start.plusHours(1).plusSeconds(1), 1005)).millis)
    }

    @Test fun coldStartOnAnotherDayClearsTheOldTotal() {
        val restored = DailyTimer(DayTotal(day, 91_000))
        assertEquals(DayTotal(day + 1, 0), restored.update(Moment(start.plusDays(1), 12)))
    }

    @Test fun pauseAcrossMidnightDoesNotCountTimeBeforeResume() {
        timer.update(at(0), true)
        timer.update(at(300), false)
        val tomorrow = Moment(start.plusDays(1), 86_400_000)
        assertEquals(0L, timer.update(tomorrow, true).millis)
    }

    @Test fun activeSessionSplitsAtSydneyMidnightEvenWhenCallbackIsLate() {
        val midnight = start.plusDays(1).toLocalDate().atStartOfDay(zone)
        val before = Moment(midnight.minusNanos(250_000_000), 1000)
        timer.update(before, true)
        assertEquals(250L, timer.nextTickMillis(before))
        val after = Moment(midnight.plusNanos(375_000_000), 1625)
        assertEquals(DayTotal(day + 1, 375), timer.update(after))
        assertTrue(timer.running)
        assertEquals(625L, timer.nextTickMillis(after))
        assertEquals(1375L, timer.update(Moment(after.local.plusSeconds(1), 2625), false).millis)
    }

    @Test fun dateChangeAtExactMidnightResetsAndKeepsRunning() {
        val midnight = start.plusDays(1).toLocalDate().atStartOfDay(zone)
        timer.update(at(0), true)
        assertEquals(0L, timer.update(Moment(midnight, 50_400_000)).millis)
        assertTrue(timer.running)
    }

    @Test fun daylightSavingDaysUseActualLocalMidnights() {
        val shorter = ZonedDateTime.of(2026, 10, 4, 0, 0, 0, 0, zone)
        val longer = ZonedDateTime.of(2026, 4, 5, 0, 0, 0, 0, zone)
        assertEquals(23 * 3_600_000L, Moment(shorter, 0).untilMidnight())
        assertEquals(25 * 3_600_000L, Moment(longer, 0).untilMidnight())
        assertEquals(4 * 3_600_000L, Moment(longer.plusHours(4), 0).sinceMidnight())
    }

    @Test fun localDateChangeAfterTravelDoesNotImportYesterday() {
        timer.update(at(0), true)
        timer.update(at(1000), false)
        val yesterday = start.withZoneSameInstant(ZoneId.of("America/Los_Angeles"))
        assertEquals(DayTotal(day - 1, 0), timer.update(Moment(yesterday, 2000)))
    }

    @Test fun formatIsFixedWidthAndDoesNotWrapAt24Hours() {
        assertEquals("00:00:00", formatTime(999))
        assertEquals("00:37:42", formatTime(2_262_900))
        assertEquals("01:00:01", formatTime(3_601_200))
        assertEquals("24:00:00", formatTime(86_400_000))
    }
}
