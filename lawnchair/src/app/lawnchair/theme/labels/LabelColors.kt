package app.lawnchair.theme.labels

import android.content.Context
import app.lawnchair.preferences2.PreferenceManager2
import app.lawnchair.theme.color.ColorOption
import com.android.launcher3.BubbleTextView
import com.android.launcher3.R
import com.android.launcher3.Utilities
import com.android.launcher3.util.Themes
import com.patrykmichalik.opto.core.firstBlocking

/** Applies the colors that the user chose for the names of apps, folders and shortcuts. */
object LabelColors {

    /**
     * Sets the color of a label. Labels with the default color aren't changed.
     *
     * @param display where the label is shown: one of the `DISPLAY` constants of [BubbleTextView].
     */
    @JvmStatic
    fun apply(label: BubbleTextView, display: Int) {
        val context = label.context
        val prefs = PreferenceManager2.getInstance(context)
        val (preference, isOnDarkBackground) = when (display) {
            BubbleTextView.DISPLAY_WORKSPACE ->
                prefs.workspaceLabelColor to !Themes.getAttrBoolean(context, R.attr.isWorkspaceDarkText)

            BubbleTextView.DISPLAY_ALL_APPS,
            BubbleTextView.DISPLAY_PREDICTION_ROW,
            BubbleTextView.DISPLAY_SEARCH_RESULT_APP_ROW,
            -> prefs.drawerLabelColor to Utilities.isDarkTheme(context)

            BubbleTextView.DISPLAY_FOLDER,
            BubbleTextView.DISPLAY_DRAWER_FOLDER,
            -> prefs.folderLabelColor to Utilities.isDarkTheme(context)

            else -> return
        }
        val color = preference.firstBlocking().resolve(context, isOnDarkBackground) ?: return
        label.setTextColor(color)
    }

    /** The color for text next to the icons on the home screen, or null for the automatic color. */
    fun onHomeScreen(context: Context): Int? = PreferenceManager2.getInstance(context)
        .workspaceLabelColor.firstBlocking()
        .resolve(context, isOnDarkBackground = !Themes.getAttrBoolean(context, R.attr.isWorkspaceDarkText))

    /** Colors from the wallpaper or system have a variant for each background, custom ones don't. */
    private fun ColorOption.resolve(context: Context, isOnDarkBackground: Boolean): Int? = when (this) {
        is ColorOption.Default -> null
        is ColorOption.CustomColor -> color
        else -> with(colorPreferenceEntry) { if (isOnDarkBackground) darkColor(context) else lightColor(context) }
    }
}
