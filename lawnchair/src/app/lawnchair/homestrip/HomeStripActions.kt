package app.lawnchair.homestrip

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.session.MediaController
import android.os.Build
import android.provider.CalendarContract
import android.widget.Toast
import app.lawnchair.ui.preferences.PreferenceActivity
import app.lawnchair.ui.preferences.navigation.HomeStrip
import com.android.launcher3.R

/** What happens when the parts of the strip are tapped. */
object HomeStripActions {

    /** Opens the calendar at today. This doesn't read anything from the calendar. */
    fun openCalendar(context: Context) {
        val time = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
        val today = Intent(Intent.ACTION_VIEW)
            .setData(ContentUris.appendId(time, System.currentTimeMillis()).build())
        val app = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
        if (!open(context, today) && !open(context, app)) {
            Toast.makeText(context, R.string.home_strip_no_calendar, Toast.LENGTH_SHORT).show()
        }
    }

    /** Opens the screen that the player offers for its session, or else the app. */
    fun openPlayer(context: Context, player: MediaController) {
        val screen = player.sessionActivity
        if (screen != null && send(context, screen)) return
        context.packageManager.getLaunchIntentForPackage(player.packageName)?.let { open(context, it) }
    }

    fun openSettings(context: Context) {
        open(context, PreferenceActivity.createIntent(context, HomeStrip))
    }

    private fun open(context: Context, intent: Intent) = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private fun send(context: Context, screen: PendingIntent) = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val options = ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
            )
            screen.send(context, 0, null, null, null, null, options.toBundle())
        } else {
            screen.send()
        }
        true
    } catch (_: PendingIntent.CanceledException) {
        false
    }
}
