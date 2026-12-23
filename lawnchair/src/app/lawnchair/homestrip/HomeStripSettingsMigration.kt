package app.lawnchair.homestrip

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey

/**
 * Takes over the choices that users made for the date, battery and music on the home screen in
 * versions before the strip. This also covers backups from those versions.
 */
class HomeStripSettingsMigration : DataMigration<Preferences> {

    private val newNames = mapOf(
        "enable_smartspace" to "show_home_strip",
        "smartspace_show_date" to "home_strip_date",
        "enable_smartspace_battery_status" to "home_strip_battery",
        "enable_smartspace_now_playing" to "home_strip_music",
    )

    override suspend fun shouldMigrate(currentData: Preferences) =
        newNames.keys.any { currentData.contains(booleanPreferencesKey(it)) }

    override suspend fun migrate(currentData: Preferences) = currentData.toMutablePreferences().apply {
        newNames.forEach { (oldName, newName) ->
            val oldValue = this[booleanPreferencesKey(oldName)] ?: return@forEach
            val newKey = booleanPreferencesKey(newName)
            if (this[newKey] == null) this[newKey] = oldValue
            remove(booleanPreferencesKey(oldName))
        }
    }.toPreferences()

    override suspend fun cleanUp() = Unit
}
