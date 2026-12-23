package app.lawnchair.theme.daylight

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SunScheduleTest {

    private fun changes(latitude: Double, longitude: Double, date: LocalDate, zone: ZoneId): List<Pair<Instant, Boolean>> {
        val schedule = SunSchedule(latitude, longitude)
        val end = date.plusDays(1).atStartOfDay(zone).toInstant()
        val result = mutableListOf<Pair<Instant, Boolean>>()
        var time = date.atStartOfDay(zone).toInstant()
        while (true) {
            time = schedule.nextChange(time, end) ?: return result
            result += time to schedule.isDay(time)
        }
    }

    private fun assertDay(latitude: Double, longitude: Double, date: String, zone: ZoneId, rise: String, set: String) {
        val day = LocalDate.parse(date)
        val (sunrise, sunset) = changes(latitude, longitude, day, zone)
        assertTrue(sunrise.second)
        assertFalse(sunset.second)
        assertNear(day.atTime(java.time.LocalTime.parse(rise)).atZone(zone).toInstant(), sunrise.first)
        assertNear(day.atTime(java.time.LocalTime.parse(set)).atZone(zone).toInstant(), sunset.first)
    }

    private fun assertNear(expected: Instant, actual: Instant) {
        val difference = abs(Duration.between(expected, actual).seconds)
        assertTrue("expected $expected, was $actual", difference <= 120)
    }

    /** At the equator, the day of an equinox lasts 12 hours plus the time that the sun needs to rise and set. */
    @Test
    fun equinoxAtEquator() {
        val (sunrise, sunset) = changes(0.0, 0.0, LocalDate.parse("2026-03-20"), ZoneOffset.UTC)
        val length = Duration.between(sunrise.first, sunset.first).seconds
        assertTrue("$length", abs(length - (12 * 3600 + 400)) <= 30)
    }

    /** Sunrise and sunset that almanacs give for Greenwich: 4:43 and 21:21 on June 21, 8:04 and 15:53 on December 21. */
    @Test
    fun solsticesInGreenwich() {
        val london = ZoneId.of("Europe/London")
        assertDay(51.48, 0.0, "2026-06-21", london, "04:43", "21:21")
        assertDay(51.48, 0.0, "2026-12-21", london, "08:04", "15:53")
    }

    /** Seasons are reversed in the south, and the UTC day changes in the middle of the local day. */
    @Test
    fun solsticeInSydney() {
        assertDay(-33.87, 151.21, "2026-12-21", ZoneId.of("Australia/Sydney"), "05:41", "20:05")
    }

    @Test
    fun polarSummerAndWinter() {
        val tromso = SunSchedule(69.65, 18.96)
        val summer = Instant.parse("2026-06-21T00:00:00Z")
        assertTrue(tromso.isDay(summer))
        assertNull(tromso.nextChange(summer, summer.plus(Duration.ofDays(3))))
        assertEquals(summer.plus(Duration.ofHours(24)), tromso.nextCheck(summer))

        val winter = Instant.parse("2026-12-21T11:00:00Z")
        assertFalse(tromso.isDay(winter))
        assertNull(tromso.nextChange(winter, winter.plus(Duration.ofDays(3))))
    }

    @Test
    fun poles() {
        assertTrue(SunSchedule(90.0, 0.0).isDay(Instant.parse("2026-06-21T00:00:00Z")))
        assertFalse(SunSchedule(-90.0, 0.0).isDay(Instant.parse("2026-06-21T00:00:00Z")))
    }

    /** Checking only at the times that the schedule gives must never miss a change. */
    @Test
    fun nextCheckNeverMissesAChange() {
        for (latitude in listOf(-65.0, 0.0, 48.0, 66.5, 69.65)) {
            val schedule = SunSchedule(latitude, 100.0)
            var time = Instant.parse("2026-01-01T00:00:00Z")
            repeat(800) {
                val next = schedule.nextCheck(time)
                assertTrue(next > time)
                val middle = time.plus(Duration.between(time, next).dividedBy(2))
                assertEquals(schedule.isDay(time), schedule.isDay(middle))
                assertEquals(schedule.isDay(time), schedule.isDay(next.minusSeconds(1)))
                time = next
            }
        }
    }
}
