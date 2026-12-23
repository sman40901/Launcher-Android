package app.lawnchair.theme.daylight

import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/** Decides when it is day, for the theme that is light by day and dark by night. */
interface DaylightSchedule {

    fun isDay(time: Instant): Boolean

    /**
     * When [isDay] has to be checked again: the next moment that it changes, or an earlier time if
     * it doesn't change soon.
     */
    fun nextCheck(time: Instant): Instant
}

/** Day between two times of the day that the user chose, in minutes after midnight. */
class FixedHoursSchedule(
    dayStartMinutes: Int,
    nightStartMinutes: Int,
    private val zone: ZoneId,
) : DaylightSchedule {
    private val dayStart = timeOf(dayStartMinutes)
    private val nightStart = timeOf(nightStartMinutes)

    override fun isDay(time: Instant): Boolean {
        val now = time.atZone(zone).toLocalTime()
        return when {
            // There is no night if both start at the same time.
            dayStart == nightStart -> true

            dayStart < nightStart -> now >= dayStart && now < nightStart

            else -> now >= dayStart || now < nightStart
        }
    }

    override fun nextCheck(time: Instant): Instant {
        val today = time.atZone(zone).toLocalDate()
        return (0L..2L).asSequence()
            .flatMap { days -> sequenceOf(dayStart, nightStart).map { today.plusDays(days).atTime(it) } }
            .map { it.atZone(zone).toInstant() }
            .filter { it > time }
            .min()
    }

    private fun timeOf(minutes: Int) = LocalTime.MIDNIGHT.plusMinutes(minutes.toLong())
}

/** Day while the sun is up at a place. */
class SunSchedule(
    private val latitude: Double,
    private val longitude: Double,
) : DaylightSchedule {

    override fun isDay(time: Instant) = SunPosition.isUp(time, latitude, longitude)

    override fun nextCheck(time: Instant): Instant = nextChange(time, time.plus(MAX_CHECK_INTERVAL)) ?: time.plus(MAX_CHECK_INTERVAL)

    /**
     * Returns the next sunrise or sunset before [end], or null if there is none, which happens in
     * the polar summer and winter.
     */
    fun nextChange(start: Instant, end: Instant): Instant? {
        val startsWithDay = isDay(start)
        var before = start
        while (before < end) {
            val after = minOf(before.plus(SEARCH_STEP), end)
            if (isDay(after) != startsWithDay) {
                return findChange(before, after, startsWithDay)
            }
            before = after
        }
        return null
    }

    /** Narrows down a change between two times to the first second after it. */
    private fun findChange(start: Instant, end: Instant, startsWithDay: Boolean): Instant {
        var before = start.epochSecond
        var after = end.epochSecond
        while (after - before > 1) {
            val middle = (before + after) / 2
            if (isDay(Instant.ofEpochSecond(middle)) == startsWithDay) {
                before = middle
            } else {
                after = middle
            }
        }
        return Instant.ofEpochSecond(after)
    }

    private companion object {
        val SEARCH_STEP: Duration = Duration.ofMinutes(5)
        val MAX_CHECK_INTERVAL: Duration = Duration.ofHours(24)
    }
}
