package `in`.satishyadav.ragaradio.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import `in`.satishyadav.ragaradio.data.local.RagaRadioDatabase
import `in`.satishyadav.ragaradio.data.local.StationDao
import `in`.satishyadav.ragaradio.data.local.StationEntity
import `in`.satishyadav.ragaradio.ui.theme.ThemeFamily
import `in`.satishyadav.ragaradio.ui.theme.ThemeMode
import `in`.satishyadav.ragaradio.ui.theme.ThemePreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StationDaoAndPreferencesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var database: RagaRadioDatabase
    private lateinit var stationDao: StationDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, RagaRadioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        stationDao = database.stationDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun stationDao_persistsFavoritesAndRecencyOrdering() = runTest {
        val s1 = StationEntity(
            stationUuid = "s1",
            name = "Darbar Raga",
            streamUrl = "http://example.com/1",
            faviconUrl = "",
            country = "India",
            language = "Hindi",
            tags = "raga",
            codec = "MP3",
            bitrate = 128,
            isHls = false,
            isFavorite = false,
            isCustom = false,
            lastPlayedAt = 100L
        )
        val s2 = s1.copy(
            stationUuid = "s2",
            name = "Carnatic Evening",
            isFavorite = true,
            lastPlayedAt = 200L
        )

        stationDao.upsertStations(listOf(s1, s2))
        stationDao.updateFavorite("s1", true)

        val favorites = stationDao.observeFavorites().first()
        assertEquals(2, favorites.size)
        assertTrue(favorites.any { it.stationUuid == "s1" })

        val recent = stationDao.observeRecentlyPlayed().first()
        assertEquals(listOf("s2", "s1"), recent.map { it.stationUuid })
    }

    @Test
    fun themePreferencesRepository_persistsFamilyAndMode() = runTest {
        val prefsFile = tempFolder.newFile("test_theme.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            produceFile = { prefsFile }
        )
        val repo = ThemePreferencesRepository(dataStore)

        val initial = repo.themePreferences.first()
        assertEquals(ThemeFamily.COFFEE, initial.family)
        assertEquals(ThemeMode.AUTO, initial.mode)

        repo.setThemeFamily(ThemeFamily.EMERALD_SAGE)
        repo.setThemeMode(ThemeMode.NIGHT)
        repo.setLastStationId("s2")

        val updated = repo.themePreferences.first()
        assertEquals(ThemeFamily.EMERALD_SAGE, updated.family)
        assertEquals(ThemeMode.NIGHT, updated.mode)
        assertEquals("s2", repo.lastStationId.first())
    }
}
