package app.lawnchair.animation

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import app.lawnchair.ui.preferences.components.controls.ListPreferenceEntry
import com.android.launcher3.R

/** How long the animations of the launcher take, compared to their normal duration. */
enum class AnimationSpeed(
    val value: String,
    @StringRes val labelRes: Int,
    val durationScale: Float,
) {
    SLOWER("slower", R.string.animation_speed_slower, 1.5f),
    NORMAL("normal", R.string.animation_speed_normal, 1f),
    FASTER("faster", R.string.animation_speed_faster, 0.75f),
    FASTEST("fastest", R.string.animation_speed_fastest, 0.5f),
    OFF("off", R.string.animation_speed_off, 0f),
    ;

    companion object {
        fun fromValue(value: String) = entries.find { it.value == value } ?: NORMAL

        fun preferenceEntries(): List<ListPreferenceEntry<AnimationSpeed>> = entries.map {
            ListPreferenceEntry(value = it) { stringResource(id = it.labelRes) }
        }
    }
}
