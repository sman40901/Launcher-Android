package app.lawnchair.theme.daylight

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import androidx.annotation.MainThread
import app.lawnchair.preferences.PreferenceChangeListener
import app.lawnchair.preferences.PreferenceManager
import app.lawnchair.ui.preferences.components.ThemeChoice
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Tells whether the theme that follows sunrise and sunset is currently dark, and when that changes.
 *
 * The result is calculated when it is needed, and remembered until the next change. While there are
 * listeners, an alarm tells them about the change. The alarm doesn't wake up the device: it goes off
 * right after the device wakes up for another reason.
 */
class DaylightTheme private constructor(private val context: Context) {

    fun interface Listener {
        /** The theme may have become light or dark, or the user may have chosen another theme. */
        fun onDaylightChanged()
    }

    private class State(
        val schedule: DaylightSchedule,
        val location: CoarseLocation?,
        val isDay: Boolean,
        val start: Instant,
        val end: Instant,
    )

    private val prefs = PreferenceManager.getInstance(context)
    private val locationSource = CoarseLocationSource(context)
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val handler = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArraySet<Listener>()

    private var state: State? = null
    private var isWatching = false

    private val onAlarm = AlarmManager.OnAlarmListener { update() }
    private val onPreferenceChange = PreferenceChangeListener { update() }
    private val onClockChange = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = update()
    }

    private val isSelected get() = prefs.launcherTheme.get() == ThemeChoice.DAYLIGHT

    val isDark: Boolean get() = !currentState().isDay

    /** The place that is used to calculate sunrise and sunset, or null if the fixed hours are used. */
    val location: CoarseLocation? get() = currentState().location

    /** The next time that the theme changes, or null if it doesn't change within a day. */
    val nextChange: Instant?
        get() {
            val state = currentState()
            return state.end.takeIf { state.schedule.isDay(it) != state.isDay }
        }

    @MainThread
    fun addListener(listener: Listener) {
        listeners.add(listener)
        if (!isWatching) {
            isWatching = true
            preferences.forEach { it.addListener(onPreferenceChange) }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            context.registerReceiver(onClockChange, filter)
            setAlarm()
        }
    }

    @MainThread
    fun removeListener(listener: Listener) {
        listeners.remove(listener)
        if (isWatching && listeners.isEmpty()) {
            isWatching = false
            preferences.forEach { it.removeListener(onPreferenceChange) }
            context.unregisterReceiver(onClockChange)
            alarmManager.cancel(onAlarm)
        }
    }

    /** Checks the location and the time again, and tells the listeners. */
    @MainThread
    fun update() {
        synchronized(this) { state = null }
        if (!isSelected || !prefs.daylightUseLocation.get()) {
            locationSource.forget()
        }
        if (isWatching) setAlarm()
        listeners.forEach { it.onDaylightChanged() }
    }

    /** Checks everything again if this theme is used, because the location can be read now. */
    @MainThread
    fun onForeground() {
        if (isSelected) update()
    }

    private val preferences
        get() = listOf(prefs.launcherTheme, prefs.daylightUseLocation, prefs.daylightDayStart, prefs.daylightNightStart)

    private fun setAlarm() {
        alarmManager.cancel(onAlarm)
        if (isSelected) {
            // Alarms with a listener may be exact without any permission.
            alarmManager.setExact(AlarmManager.RTC, currentState().end.toEpochMilli(), "daylight_theme", onAlarm, handler)
        }
    }

    @Synchronized
    private fun currentState(): State {
        val now = Instant.now()
        state?.let { if (now >= it.start && now < it.end) return it }

        val location = if (prefs.daylightUseLocation.get()) locationSource.get() else null
        val schedule = if (location != null) {
            SunSchedule(location.latitude, location.longitude)
        } else {
            FixedHoursSchedule(prefs.daylightDayStart.get(), prefs.daylightNightStart.get(), ZoneId.systemDefault())
        }
        return State(schedule, location, schedule.isDay(now), now, schedule.nextCheck(now)).also { state = it }
    }

    companion object {
        @Volatile
        private var instance: DaylightTheme? = null

        @JvmStatic
        fun getInstance(context: Context): DaylightTheme = instance ?: synchronized(this) {
            instance ?: DaylightTheme(context.applicationContext).also { instance = it }
        }
    }
}
