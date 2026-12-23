package app.lawnchair.theme.daylight

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FixedHoursScheduleTest {
    private val berlin = ZoneId.of("Europe/Berlin")

    private fun at(time: String): Instant = LocalDateTime.parse(time).atZone(berlin).toInstant()

    @Test
    fun defaultHours() {
        val schedule = FixedHoursSchedule(7 * 60, 19 * 60, berlin)
        assertFalse(schedule.isDay(at("2026-12-23T06:59:59")))
        assertTrue(schedule.isDay(at("2026-12-23T07:00:00")))
        assertTrue(schedule.isDay(at("2026-12-23T18:59:59")))
        assertFalse(schedule.isDay(at("2026-12-23T19:00:00")))
        assertEquals(at("2026-12-23T07:00:00"), schedule.nextCheck(at("2026-12-23T03:00:00")))
        assertEquals(at("2026-12-23T19:00:00"), schedule.nextCheck(at("2026-12-23T07:00:00")))
        assertEquals(at("2026-12-24T07:00:00"), schedule.nextCheck(at("2026-12-23T19:00:00")))
    }

    @Test
    fun dayThatEndsAfterMidnight() {
        val schedule = FixedHoursSchedule(10 * 60, 2 * 60, berlin)
        assertTrue(schedule.isDay(at("2026-12-23T23:00:00")))
        assertTrue(schedule.isDay(at("2026-12-23T01:00:00")))
        assertFalse(schedule.isDay(at("2026-12-23T02:00:00")))
        assertEquals(at("2026-12-24T02:00:00"), schedule.nextCheck(at("2026-12-23T23:00:00")))
    }

    @Test
    fun sameTimeIsAlwaysDay() {
        val schedule = FixedHoursSchedule(420, 420, berlin)
        assertTrue(schedule.isDay(at("2026-12-23T07:00:00")))
        assertTrue(schedule.isDay(at("2026-12-23T00:00:00")))
        assertTrue(schedule.nextCheck(at("2026-12-23T07:00:00")) > at("2026-12-23T07:00:00"))
    }

    /** The clock skips from 2:00 to 3:00 on March 29, 2026. */
    @Test
    fun clockChange() {
        val schedule = FixedHoursSchedule(2 * 60 + 30, 19 * 60, berlin)
        val next = schedule.nextCheck(at("2026-03-28T20:00:00"))
        assertFalse(schedule.isDay(next.minusSeconds(3600)))
        assertTrue(schedule.isDay(next))
    }
}
