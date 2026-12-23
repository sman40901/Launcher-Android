package app.lawnchair.hotseat

import android.content.Context
import androidx.annotation.StringRes
import app.lawnchair.preferences2.PreferenceManager2
import com.android.launcher3.R
import com.patrykmichalik.opto.core.firstBlocking

/** Where the search bar of the home screen goes. */
enum class SearchBarPosition(@StringRes val label: Int) {
    BELOW_DOCK_ICONS(R.string.search_bar_position_below_dock_icons),
    ABOVE_DOCK_ICONS(R.string.search_bar_position_above_dock_icons),
    TOP_OF_HOME_SCREEN(R.string.search_bar_position_top),
    HIDDEN(R.string.search_bar_position_hidden),
    ;

    companion object {
        val Default = BELOW_DOCK_ICONS

        fun fromString(value: String) = entries.firstOrNull { it.name == value } ?: Default

        /** The position in use. There is no search bar without a dock or with the bar turned off. */
        @JvmStatic
        fun current(context: Context): SearchBarPosition {
            val prefs = PreferenceManager2.getInstance(context)
            val hidden = !prefs.isHotseatEnabled.firstBlocking() ||
                prefs.hotseatMode.firstBlocking() == DisabledHotseat
            return if (hidden) HIDDEN else prefs.searchBarPosition.firstBlocking()
        }
    }

    val isInDock get() = this == BELOW_DOCK_ICONS || this == ABOVE_DOCK_ICONS
}
