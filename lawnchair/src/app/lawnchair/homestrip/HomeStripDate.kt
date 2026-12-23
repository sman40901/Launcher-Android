package app.lawnchair.homestrip

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Today's date in the way that is common for the language of the phone. */
class HomeStripDate(private val context: Context, private val onChange: (String) -> Unit) {

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = onChange(today())
    }

    fun today(): String {
        val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
        val pattern = DateFormat.getBestDateTimePattern(locale, DATE_PARTS)
        return SimpleDateFormat(pattern, locale).format(Date())
    }

    fun start() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onChange(today())
    }

    fun stop() = context.unregisterReceiver(receiver)

    private companion object {
        /** Short weekday, day and month. The order depends on the language. */
        const val DATE_PARTS = "EEEdMMMM"
    }
}
