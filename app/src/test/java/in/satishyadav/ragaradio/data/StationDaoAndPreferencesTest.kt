package `in`.satishyadav.ragaradio.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.core.app.ApplicationProvider
import `in`.satishyadav.ragaradio.data.local.FavoriteStationDao
import `in`.satishyadav.ragaradio.data.local.FavoriteStationEntity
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
import org.junit.Assert.assertFalse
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
    private lateinit var favoriteDao: FavoriteStationDao
    private lateinit var stationDao: StationDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, RagaRadioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        favoriteDao = database.favoriteStationDao()
        stationDao = database.stationDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun favoriteStationDao_togglesOrdersByAddedAtAndSearchesLocally() = runTest {
        val fav1 = FavoriteStationEntity(
            stationUuid = "s1",
            name = "Darbar Raga",
            streamUrl = "http://example.com/1",
            faviconUrl = "",
            tags = "raga,hindustani",
            country = "India",
            countryCode = "IN",
            language = "Hindi",
            codec = "MP3",
            bitrate = 128,
            votes = 100,
            clickCount = 500,
            isHls = false,
            isCustom = false,
            addedAt = 1_000L
        )
        val fav2 = fav1.copy(
            stationUuid = "s2",
            name = "Carnatic Evening",
            tags = "carnatic,classical",
            language = "Tamil",
            addedAt = 2_000L
        )

        assertTrue(favoriteDao.toggleFavorite(fav1))
        assertTrue(favoriteDao.toggleFavorite(fav2))

        val allFavorites = favoriteDao.observeFavorites().first()
        assertEquals(listOf("s2", "s1"), allFavorites.map { it.stationUuid })

        val filteredByTag = favoriteDao.searchFavorites("carnatic").first()
        assertEquals(listOf("s2"), filteredByTag.map { it.stationUuid })

        val filteredByName = favoriteDao.searchFavorites("Darbar").first()
        assertEquals(listOf("s1"), filteredByName.map { it.stationUuid })

        // Duplicate stationuuid upsert prevents duplicates and updates cleanly
        favoriteDao.upsert(fav2.copy(name = "Carnatic Evening HD", addedAt = 3_000L))
        val afterDuplicateUpsert = favoriteDao.observeFavorites().first()
        assertEquals(2, afterDuplicateUpsert.size)
        assertEquals("Carnatic Evening HD", afterDuplicateUpsert.first().name)

        // One-tap toggle off removes favorite
        assertFalse(favoriteDao.toggleFavorite(fav1))
        assertEquals(listOf("s2"), favoriteDao.observeFavorites().first().map { it.stationUuid })
    }

    @Test
    fun stationDao_persistsRecentlyPlayedOrderAndWalDatabaseBuilds() = runTest {
        val s1 = StationEntity(
            stationUuid = "s1",
            name = "Darbar Raga",
            streamUrl = "http://example.com/1",
            faviconUrl = "",
            country = "India",
            countryCode = "IN",
            language = "Hindi",
            tags = "raga",
            codec = "MP3",
            bitrate = 128,
            votes = 10,
            clickCount = 20,
            isHls = false,
            isCustom = false,
            lastPlayedAt = 100L
        )
        val s2 = s1.copy(
            stationUuid = "s2",
            name = "Carnatic Evening",
            lastPlayedAt = 200L
        )

        stationDao.upsertStations(listOf(s1, s2))

        val recent = stationDao.observeRecentlyPlayed().first()
        assertEquals(listOf("s2", "s1"), recent.map { it.stationUuid })

        val context = ApplicationProvider.getApplicationContext<Context>()
        val walDb = RagaRadioDatabase.getInstance(context)
        assertTrue(walDb.openHelper.writableDatabase.isWriteAheadLoggingEnabled)
        assertEquals(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING, RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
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
