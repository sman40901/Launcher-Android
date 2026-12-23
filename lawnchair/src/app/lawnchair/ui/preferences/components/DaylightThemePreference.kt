package app.lawnchair.ui.preferences.components

import android.Manifest
import android.text.format.DateFormat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.lawnchair.preferences.PreferenceAdapter
import app.lawnchair.preferences.getAdapter
import app.lawnchair.preferences.preferenceManager
import app.lawnchair.theme.daylight.DaylightTheme
import app.lawnchair.ui.preferences.components.controls.ClickablePreference
import app.lawnchair.ui.preferences.components.controls.SwitchPreference
import app.lawnchair.ui.preferences.components.layout.DividerColumn
import app.lawnchair.ui.preferences.components.layout.ExpandAndShrink
import app.lawnchair.util.openAppPermissionSettings
import com.android.launcher3.R
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionState
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import java.util.Date
import java.util.GregorianCalendar

/** Returns the current [DaylightTheme], and recomposes when it becomes light or dark. */
@Composable
fun rememberDaylightTheme(): DaylightTheme {
    val daylightTheme = DaylightTheme.getInstance(LocalContext.current)
    var changes by remember { mutableIntStateOf(0) }
    DisposableEffect(daylightTheme) {
        val listener = DaylightTheme.Listener { changes++ }
        daylightTheme.addListener(listener)
        onDispose { daylightTheme.removeListener(listener) }
    }
    // Reading the counter makes the caller recompose when it changes.
    return changes.let { daylightTheme }
}

/** Remembers the location permission, and uses the location once the user allows it. */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun rememberDaylightPermission(): PermissionState {
    val prefs = preferenceManager()
    return rememberPermissionState(Manifest.permission.ACCESS_COARSE_LOCATION) { isGranted ->
        prefs.daylightUseLocation.set(isGranted)
    }
}

/** Describes the theme that follows sunrise and sunset, and when it changes next. */
@Composable
fun daylightThemeDescription(): String {
    val daylightTheme = rememberDaylightTheme()
    val context = LocalContext.current
    val nextChange = daylightTheme.nextChange?.let {
        DateFormat.getTimeFormat(context).format(Date.from(it))
    }
    return when {
        nextChange == null && daylightTheme.isDark -> stringResource(id = R.string.theme_daylight_dark_all_day)
        nextChange == null -> stringResource(id = R.string.theme_daylight_light_all_day)
        daylightTheme.isDark -> stringResource(id = R.string.theme_daylight_dark_until, nextChange)
        else -> stringResource(id = R.string.theme_daylight_light_until, nextChange)
    }
}

/** Settings for the theme that follows sunrise and sunset. */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun DaylightThemeSettings(permission: PermissionState) {
    val prefs = preferenceManager()
    val context = LocalContext.current
    val useLocationAdapter = prefs.daylightUseLocation.getAdapter()
    val useLocation = useLocationAdapter.state.value && permission.status.isGranted
    val hasLocation = rememberDaylightTheme().location != null
    var hasAsked by remember { mutableStateOf(false) }

    DividerColumn {
        SwitchPreference(
            checked = useLocation,
            onCheckedChange = { newValue ->
                when {
                    !newValue || permission.status.isGranted -> useLocationAdapter.onChange(newValue)

                    // Android doesn't show the question again after the user declined it twice.
                    hasAsked && !permission.status.shouldShowRationale -> context.openAppPermissionSettings()

                    else -> {
                        hasAsked = true
                        permission.launchPermissionRequest()
                    }
                }
            },
            label = stringResource(id = R.string.theme_daylight_use_location),
            description = stringResource(
                id = if (useLocation && !hasLocation) {
                    R.string.theme_daylight_location_unknown
                } else {
                    R.string.theme_daylight_use_location_description
                },
            ),
        )
        ExpandAndShrink(visible = !useLocation || !hasLocation) {
            DividerColumn {
                TimePreference(
                    adapter = prefs.daylightDayStart.getAdapter(),
                    label = stringResource(id = R.string.theme_daylight_day_start),
                )
                TimePreference(
                    adapter = prefs.daylightNightStart.getAdapter(),
                    label = stringResource(id = R.string.theme_daylight_night_start),
                )
            }
        }
    }
}

/** Lets the user choose a time of the day, which is saved in minutes after midnight. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePreference(
    adapter: PreferenceAdapter<Int>,
    label: String,
) {
    val context = LocalContext.current
    val minutes = adapter.state.value
    var isChoosing by remember { mutableStateOf(false) }

    ClickablePreference(
        label = label,
        subtitle = DateFormat.getTimeFormat(context)
            .format(GregorianCalendar(2000, 0, 1, minutes / 60, minutes % 60).time),
        onClick = { isChoosing = true },
    )

    if (isChoosing) {
        val state = rememberTimePickerState(
            initialHour = minutes / 60,
            initialMinute = minutes % 60,
            is24Hour = DateFormat.is24HourFormat(context),
        )
        AlertDialog(
            onDismissRequest = { isChoosing = false },
            title = { Text(text = label) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(
                    onClick = {
                        adapter.onChange(state.hour * 60 + state.minute)
                        isChoosing = false
                    },
                ) {
                    Text(text = stringResource(id = android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { isChoosing = false }) {
                    Text(text = stringResource(id = android.R.string.cancel))
                }
            },
        )
    }
}
