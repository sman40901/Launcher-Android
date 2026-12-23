package app.lawnchair.ui.preferences.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import app.lawnchair.preferences.getAdapter
import app.lawnchair.preferences.preferenceManager
import app.lawnchair.ui.preferences.components.controls.ListPreference
import app.lawnchair.ui.preferences.components.controls.ListPreferenceEntry
import app.lawnchair.ui.preferences.components.layout.ExpandAndShrink
import com.android.launcher3.R
import com.android.launcher3.Utilities
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted

object ThemeChoice {
    const val LIGHT = "light"
    const val DARK = "dark"
    const val SYSTEM = "system"
    const val DAYLIGHT = "sunrise_sunset"
}

val themeEntries = sequenceOf(
    ListPreferenceEntry(ThemeChoice.LIGHT) { stringResource(id = R.string.theme_light) },
    ListPreferenceEntry(ThemeChoice.DARK) { stringResource(id = R.string.theme_dark) },
    ListPreferenceEntry(ThemeChoice.SYSTEM) {
        stringResource(id = if (Utilities.ATLEAST_P) R.string.theme_system_default else R.string.theme_follow_wallpaper)
    },
    ListPreferenceEntry(ThemeChoice.DAYLIGHT) { stringResource(id = R.string.theme_daylight) },
)
    .filter {
        when (it.value) {
            ThemeChoice.SYSTEM -> Utilities.ATLEAST_O_MR1
            else -> true
        }
    }.toList()

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ThemePreference() {
    val adapter = preferenceManager().launcherTheme.getAdapter()
    val isDaylight = adapter.state.value == ThemeChoice.DAYLIGHT
    val daylightPermission = rememberDaylightPermission()
    ListPreference(
        entries = themeEntries,
        value = adapter.state.value,
        onValueChange = {
            adapter.onChange(it)
            if (it == ThemeChoice.DAYLIGHT && !daylightPermission.status.isGranted) {
                daylightPermission.launchPermissionRequest()
            }
        },
        label = stringResource(id = R.string.theme_label),
        description = if (isDaylight) daylightThemeDescription() else null,
    )
    ExpandAndShrink(visible = isDaylight) {
        DaylightThemeSettings(permission = daylightPermission)
    }
}
