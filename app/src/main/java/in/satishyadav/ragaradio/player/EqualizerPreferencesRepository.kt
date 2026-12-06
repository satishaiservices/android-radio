package `in`.satishyadav.ragaradio.player

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.equalizerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "raga_radio_equalizer"
)

enum class EqualizerPreset(
    val displayName: String,
    val gainsDb: List<Float>
) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
    ROCK("Rock", listOf(5f, 4f, 2f, -1f, -2f, 0f, 2f, 4f, 5f, 5f)),
    POP("Pop", listOf(-1f, 1f, 3f, 4f, 3f, 0f, -1f, 1f, 2f, 3f)),
    JAZZ("Jazz", listOf(3f, 2f, 1f, 2f, -1f, -1f, 1f, 2f, 3f, 4f)),
    CLASSICAL("Classical", listOf(4f, 3f, 2f, 1f, -1f, -1f, 1f, 2f, 4f, 5f)),
    BASS_BOOST("Bass Boost", listOf(8f, 7f, 5f, 3f, 1f, 0f, 0f, 0f, 0f, 0f)),
    TREBLE_BOOST("Treble Boost", listOf(0f, 0f, 0f, 0f, 0f, 1f, 3f, 5f, 7f, 8f)),
    VOCAL("Vocal", listOf(-3f, -2f, -1f, 2f, 4f, 5f, 4f, 2f, 0f, -1f)),
    ELECTRONIC("Electronic", listOf(6f, 5f, 2f, 0f, -2f, 1f, 2f, 4f, 5f, 6f)),
    ACOUSTIC("Acoustic", listOf(3f, 2f, 1f, 1f, 2f, 2f, 3f, 2f, 2f, 1f));

    companion object {
        fun fromStorageName(raw: String?): EqualizerPreset? =
            entries.firstOrNull { it.name == raw }
    }
}

data class EqualizerState(
    val enabled: Boolean = false,
    val selectedPreset: EqualizerPreset? = EqualizerPreset.FLAT,
    val bandGainsDb: List<Float> = EqualizerPreset.FLAT.gainsDb,
    val isHardwareAttached: Boolean = false
)

class EqualizerPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.applicationContext.equalizerDataStore)

    val equalizerState: Flow<EqualizerState> = dataStore.data.map { prefs ->
        val enabled = prefs[KEY_EQ_ENABLED] ?: false
        val presetName = prefs[KEY_EQ_PRESET]
        val preset = if (presetName == CUSTOM_PRESET_KEY) {
            null
        } else {
            EqualizerPreset.fromStorageName(presetName) ?: EqualizerPreset.FLAT
        }
        val bands = parseBands(prefs[KEY_EQ_BANDS]) ?: (preset?.gainsDb ?: EqualizerPreset.FLAT.gainsDb)
        EqualizerState(
            enabled = enabled,
            selectedPreset = preset,
            bandGainsDb = bands
        )
    }

    suspend fun save(enabled: Boolean, preset: EqualizerPreset?, bandGainsDb: List<Float>) {
        val clamped = bandGainsDb
            .take(BAND_COUNT)
            .let { list ->
                if (list.size == BAND_COUNT) list else list + List(BAND_COUNT - list.size) { 0f }
            }
            .map { it.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB) }

        dataStore.edit { prefs ->
            prefs[KEY_EQ_ENABLED] = enabled
            prefs[KEY_EQ_PRESET] = preset?.name ?: CUSTOM_PRESET_KEY
            prefs[KEY_EQ_BANDS] = clamped.joinToString(",")
        }
    }

    private fun parseBands(raw: String?): List<Float>? {
        if (raw.isNullOrBlank()) return null
        val parsed = raw.split(",").mapNotNull { it.trim().toFloatOrNull()?.coerceIn(MIN_GAIN_DB, MAX_GAIN_DB) }
        return parsed.takeIf { it.size == BAND_COUNT }
    }

    companion object {
        const val BAND_COUNT = 10
        const val MIN_GAIN_DB = -12f
        const val MAX_GAIN_DB = 12f
        private const val CUSTOM_PRESET_KEY = "CUSTOM"

        private val KEY_EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        private val KEY_EQ_PRESET = stringPreferencesKey("eq_preset")
        private val KEY_EQ_BANDS = stringPreferencesKey("eq_bands")
    }
}
