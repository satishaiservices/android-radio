package `in`.satishyadav.ragaradio.ui.theme

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ragaPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "raga_radio_preferences"
)

data class ThemePreferences(
    val family: ThemeFamily = ThemeFamily.DEFAULT,
    val mode: ThemeMode = ThemeMode.AUTO
)

/**
 * Persists selected [ThemeFamily], [ThemeMode], and last played station UUID in Jetpack DataStore.
 */
class ThemePreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.applicationContext.ragaPrefsDataStore)

    val themePreferences: Flow<ThemePreferences> = dataStore.data.map { prefs ->
        ThemePreferences(
            family = ThemeFamily.fromStorageName(prefs[KEY_THEME_FAMILY]),
            mode = ThemeMode.fromStorageName(prefs[KEY_THEME_MODE])
        )
    }

    val lastStationId: Flow<String?> = dataStore.data.map { prefs ->
        prefs[KEY_LAST_STATION_ID]
    }

    suspend fun setThemeFamily(family: ThemeFamily) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_FAMILY] = family.name
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setLastStationId(stationUuid: String) {
        dataStore.edit { prefs ->
            prefs[KEY_LAST_STATION_ID] = stationUuid
        }
    }

    companion object {
        private val KEY_THEME_FAMILY = stringPreferencesKey("theme_family")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_LAST_STATION_ID = stringPreferencesKey("last_station_id")
    }
}
