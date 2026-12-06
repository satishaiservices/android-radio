package `in`.satishyadav.ragaradio

import android.app.Application
import `in`.satishyadav.ragaradio.data.local.RagaRadioDatabase
import `in`.satishyadav.ragaradio.data.remote.NetworkModule
import `in`.satishyadav.ragaradio.data.remote.RadioBrowserApi
import `in`.satishyadav.ragaradio.data.remote.RadioMirrorResolver
import `in`.satishyadav.ragaradio.data.repository.RadioRepository
import `in`.satishyadav.ragaradio.player.RadioPlayerController
import `in`.satishyadav.ragaradio.ui.theme.ThemePreferencesRepository

class RagaRadioApplication : Application() {

    val database: RagaRadioDatabase by lazy {
        RagaRadioDatabase.getInstance(this)
    }

    val mirrorResolver: RadioMirrorResolver by lazy {
        RadioMirrorResolver()
    }

    val radioBrowserApi: RadioBrowserApi by lazy {
        val okHttpClient = NetworkModule.createOkHttpClient(mirrorResolver)
        NetworkModule.createRadioBrowserApi(
            mirrorResolver = mirrorResolver,
            okHttpClient = okHttpClient
        )
    }

    val radioRepository: RadioRepository by lazy {
        RadioRepository(
            favoriteDao = database.favoriteStationDao(),
            stationDao = database.stationDao(),
            api = radioBrowserApi,
            mirrorResolver = mirrorResolver
        )
    }

    val themePreferencesRepository: ThemePreferencesRepository by lazy {
        ThemePreferencesRepository(this)
    }

    val playerController: RadioPlayerController by lazy {
        RadioPlayerController(this)
    }
}
