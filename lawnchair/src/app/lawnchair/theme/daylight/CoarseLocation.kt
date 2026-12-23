package app.lawnchair.theme.daylight

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import java.io.File
import kotlin.math.roundToInt

/** A place, rounded so that it is only known to within tens of kilometers. */
data class CoarseLocation(val latitude: Double, val longitude: Double)

/**
 * Finds the approximate location of the device.
 *
 * It only uses the last location that the device already knows. That isn't available after a
 * restart, or while the launcher is in the background, so a rounded copy is kept in a file. The
 * file is never backed up.
 */
class CoarseLocationSource(private val context: Context) {
    private val file = File(context.noBackupFilesDir, "daylight_location")

    val isAllowed: Boolean
        get() = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun get(): CoarseLocation? {
        if (!isAllowed) {
            forget()
            return null
        }
        return lastKnown()?.also(::save) ?: saved()
    }

    fun forget() {
        file.delete()
    }

    @SuppressLint("MissingPermission")
    private fun lastKnown(): CoarseLocation? = runCatching {
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        manager.getProviders(true)
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            // Unlike the time, this is still right after the clock was changed.
            .maxByOrNull { it.elapsedRealtimeNanos }
            ?.let { CoarseLocation(round(it.latitude), round(it.longitude)) }
    }.getOrNull()

    private fun save(location: CoarseLocation) {
        if (location == saved()) return
        runCatching { file.writeText("${location.latitude},${location.longitude}") }
    }

    private fun saved(): CoarseLocation? = runCatching {
        val (latitude, longitude) = file.readText().split(",").map { it.toDouble() }
        CoarseLocation(latitude, longitude)
    }.getOrNull()

    /** Rounds to half a degree, which moves sunrise and sunset by a minute or two in most places. */
    private fun round(degrees: Double) = (degrees * 2).roundToInt() / 2.0
}
