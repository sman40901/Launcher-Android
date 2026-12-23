package app.lawnchair.theme.daylight

import java.time.Instant
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Calculates where the sun is in the sky, with the usual low precision formulas for the position of
 * the sun. They are accurate to about 0.01 degrees for the years 1950 to 2050.
 */
object SunPosition {

    /**
     * Height of the center of the sun at sunrise and sunset. It is below the horizon, because of
     * the size of the sun and because the atmosphere bends its light.
     */
    private const val HORIZON_DEGREES = -0.833

    private const val EPOCH_SECONDS_J2000 = 946_728_000L
    private const val SECONDS_PER_DAY = 86_400.0

    fun isUp(time: Instant, latitude: Double, longitude: Double) = heightDegrees(time, latitude, longitude) > HORIZON_DEGREES

    /** Returns the angle between the center of the sun and the horizon. */
    fun heightDegrees(time: Instant, latitude: Double, longitude: Double): Double {
        val days = (time.epochSecond - EPOCH_SECONDS_J2000) / SECONDS_PER_DAY

        // Position on the ecliptic
        val meanLongitude = 280.460 + 0.9856474 * days
        val meanAnomaly = Math.toRadians(357.528 + 0.9856003 * days)
        val eclipticLongitude =
            Math.toRadians(meanLongitude + 1.915 * sin(meanAnomaly) + 0.020 * sin(2 * meanAnomaly))
        val obliquity = Math.toRadians(23.439 - 0.0000004 * days)

        // Position relative to the equator
        val rightAscension = atan2(cos(obliquity) * sin(eclipticLongitude), cos(eclipticLongitude))
        val declination = asin(sin(obliquity) * sin(eclipticLongitude))

        // Position relative to the horizon
        val siderealTime = Math.toRadians(280.46062 + 360.98564737 * days + longitude)
        val hourAngle = siderealTime - rightAscension
        val latitudeRadians = Math.toRadians(latitude)
        return Math.toDegrees(
            asin(
                sin(latitudeRadians) * sin(declination) +
                    cos(latitudeRadians) * cos(declination) * cos(hourAngle),
            ),
        )
    }
}
