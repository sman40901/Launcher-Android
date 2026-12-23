package app.lawnchair.homestrip

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat

/** Reports the battery level while the phone is charging or the battery is low. */
class HomeStripBattery(private val context: Context, private val onChange: (Level?) -> Unit) {

    data class Level(val percent: Int, val isCharging: Boolean)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = onChange(intent.toLevel())
    }

    fun start() {
        // Android keeps the last value, so this also reports the current level
        ContextCompat.registerReceiver(
            context,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    fun stop() = context.unregisterReceiver(receiver)

    private fun Intent.toLevel(): Level? {
        val level = getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val max = getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || max <= 0) return null
        val percent = level * 100 / max
        val status = getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val isPluggedIn = getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL && isPluggedIn
        return if (isCharging || percent <= LOW_PERCENT) Level(percent, isCharging) else null
    }

    private companion object {
        const val LOW_PERCENT = 15
    }
}
