package `in`.satishyadav.ragaradio

import android.app.Application
import `in`.satishyadav.ragaradio.data.local.RagaRadioDatabase
import `in`.satishyadav.ragaradio.data.remote.NetworkModule
import `in`.satishyadav.ragaradio.data.repository.RadioRepository
import `in`.satishyadav.ragaradio.player.RadioPlayerController
import `in`.satishyadav.ragaradio.ui.theme.ThemePreferencesRepository

class RagaRadioApplication : Application() {

    val database: RagaRadioDatabase by lazy {
        RagaRadioDatabase.getInstance(this)
    }

    val radioRepository: RadioRepository by lazy {
        RadioRepository(
            stationDao = database.stationDao(),
            api = NetworkModule.createRadioBrowserApi()
        )
    }

    val themePreferencesRepository: ThemePreferencesRepository by lazy {
        ThemePreferencesRepository(this)
    }

    val playerController: RadioPlayerController by lazy {
        RadioPlayerController(this)
    }
}
