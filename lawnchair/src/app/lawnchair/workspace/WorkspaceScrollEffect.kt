package app.lawnchair.workspace

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import app.lawnchair.ui.preferences.components.controls.ListPreferenceEntry
import com.android.launcher3.R

/** How home screen pages are drawn while swiping between them. */
enum class WorkspaceScrollEffect(
    val value: String,
    @StringRes val labelRes: Int,
) {
    NONE("none", R.string.scroll_effect_none),
    SOFT_FADE("soft_fade", R.string.scroll_effect_soft_fade),
    BOX_TURN("box_turn", R.string.scroll_effect_box_turn),
    SLIDE_OVER("slide_over", R.string.scroll_effect_slide_over),
    ;

    companion object {
        fun fromValue(value: String) = entries.find { it.value == value } ?: NONE

        fun preferenceEntries(): List<ListPreferenceEntry<WorkspaceScrollEffect>> = entries.map {
            ListPreferenceEntry(value = it) { stringResource(id = it.labelRes) }
        }
    }
}
