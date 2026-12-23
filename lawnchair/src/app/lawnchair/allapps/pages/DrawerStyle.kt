package app.lawnchair.allapps.pages

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import app.lawnchair.ui.preferences.components.controls.ListPreferenceEntry
import com.android.launcher3.R

/** How the apps in the app drawer are laid out. */
enum class DrawerStyle(
    val value: String,
    @StringRes val labelRes: Int,
) {
    VERTICAL("vertical", R.string.drawer_style_vertical),
    HORIZONTAL("horizontal", R.string.drawer_style_horizontal),
    ;

    companion object {
        fun fromValue(value: String) = entries.find { it.value == value } ?: VERTICAL

        fun preferenceEntries(): List<ListPreferenceEntry<DrawerStyle>> = entries.map {
            ListPreferenceEntry(value = it) { stringResource(id = it.labelRes) }
        }
    }
}
