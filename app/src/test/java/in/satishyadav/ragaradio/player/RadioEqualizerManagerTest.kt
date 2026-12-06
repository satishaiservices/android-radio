package `in`.satishyadav.ragaradio.player

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RadioEqualizerManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun presets_coverAllTenNamedProfilesWithTenBandsInRange() {
        assertEquals(10, EqualizerPreset.entries.size)
        EqualizerPreset.entries.forEach { preset ->
            assertEquals(10, preset.gainsDb.size)
            assertTrue(preset.gainsDb.all { it in -12f..12f })
        }
        assertEquals(10, RadioEqualizerManager.UI_BAND_LABELS.size)
    }

    @Test
    fun mapUiBandsToHardwareMillibels_maps10BandsSmoothlyTo5HardwareBands() {
        val bassBoost = EqualizerPreset.BASS_BOOST.gainsDb
        val hardwareFreqsHz = listOf(60.0, 230.0, 910.0, 3600.0, 14000.0)

        val mapped = RadioEqualizerManager.mapUiBandsToHardwareMillibels(
            uiGainsDb = bassBoost,
            hardwareCenterFreqsHz = hardwareFreqsHz,
            minHardwareMb = -1500,
            maxHardwareMb = 1500
        )

        assertEquals(5, mapped.size)
        // Low bands boosted strongly, high bands near zero
        assertTrue(mapped[0] > mapped[2])
        assertTrue(mapped[1] > mapped[3])
        assertEquals(0.toShort(), mapped[4])
    }

    @Test
    fun equalizerPreferencesRepository_persistsEnabledPresetAndCustomCurve() = runTest {
        val file = tempFolder.newFile("eq_prefs.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { file })
        val repo = EqualizerPreferencesRepository(dataStore)

        val initial = repo.equalizerState.first()
        assertEquals(false, initial.enabled)
        assertEquals(EqualizerPreset.FLAT, initial.selectedPreset)

        repo.save(
            enabled = true,
            preset = EqualizerPreset.CLASSICAL,
            bandGainsDb = EqualizerPreset.CLASSICAL.gainsDb
        )
        val savedPreset = repo.equalizerState.first()
        assertTrue(savedPreset.enabled)
        assertEquals(EqualizerPreset.CLASSICAL, savedPreset.selectedPreset)
        assertEquals(EqualizerPreset.CLASSICAL.gainsDb, savedPreset.bandGainsDb)

        val customCurve = listOf(6f, 4f, 2f, 0f, -2f, 0f, 3f, 5f, 4f, 2f)
        repo.save(enabled = true, preset = null, bandGainsDb = customCurve)
        val savedCustom = repo.equalizerState.first()
        assertNull(savedCustom.selectedPreset)
        assertEquals(customCurve, savedCustom.bandGainsDb)
    }
}
