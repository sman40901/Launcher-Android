package app.lawnchair.ui.preferences.destinations

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import app.lawnchair.preferences.getAdapter
import app.lawnchair.preferences2.preferenceManager2
import app.lawnchair.ui.preferences.LocalIsExpandedScreen
import app.lawnchair.ui.preferences.components.NotificationAccessConfirmation
import app.lawnchair.ui.preferences.components.controls.MainSwitchPreference
import app.lawnchair.ui.preferences.components.controls.SwitchPreference
import app.lawnchair.ui.preferences.components.layout.PreferenceGroup
import app.lawnchair.ui.preferences.components.layout.PreferenceLayout
import app.lawnchair.ui.preferences.components.notificationServiceEnabled
import com.android.launcher3.R

@Composable
fun HomeStripPreferences(modifier: Modifier = Modifier) {
    val prefs2 = preferenceManager2()
    PreferenceLayout(
        label = stringResource(id = R.string.home_strip),
        backArrowVisible = !LocalIsExpandedScreen.current,
        modifier = modifier,
    ) {
        MainSwitchPreference(
            adapter = prefs2.showHomeStrip.getAdapter(),
            label = stringResource(id = R.string.home_strip_show),
            description = stringResource(id = R.string.home_strip_show_description),
        ) {
            PreferenceGroup(heading = stringResource(id = R.string.home_strip_parts)) {
                SwitchPreference(
                    adapter = prefs2.homeStripDate.getAdapter(),
                    label = stringResource(id = R.string.home_strip_date),
                )
                SwitchPreference(
                    adapter = prefs2.homeStripBattery.getAdapter(),
                    label = stringResource(id = R.string.home_strip_battery),
                    description = stringResource(id = R.string.home_strip_battery_description),
                )
                MusicPreference()
            }
        }
    }
}

/** Off until the user has allowed notification access, which Android requires to see the title. */
@Composable
private fun MusicPreference() {
    val adapter = preferenceManager2().homeStripMusic.getAdapter()
    val hasAccess = notificationServiceEnabled()
    var isAskingForAccess by remember { mutableStateOf(false) }

    SwitchPreference(
        checked = adapter.state.value && hasAccess,
        onCheckedChange = { isOn ->
            adapter.onChange(isOn)
            if (isOn && !hasAccess) isAskingForAccess = true
        },
        label = stringResource(id = R.string.home_strip_music),
        description = stringResource(
            id = if (hasAccess) R.string.home_strip_music_description else R.string.home_strip_music_needs_access,
        ),
    )
    if (isAskingForAccess) {
        NotificationAccessConfirmation(
            text = stringResource(
                id = R.string.home_strip_music_access_request,
                stringResource(id = R.string.derived_app_name),
            ),
            onDismissRequest = { isAskingForAccess = false },
        )
    }
}
