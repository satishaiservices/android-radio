package `in`.satishyadav.ragaradio.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.satishyadav.ragaradio.RagaRadioApplication
import `in`.satishyadav.ragaradio.data.CuratedStations
import `in`.satishyadav.ragaradio.data.model.RadioStation
import `in`.satishyadav.ragaradio.player.PlaybackUiState
import `in`.satishyadav.ragaradio.ui.theme.DayNightScheduler
import `in`.satishyadav.ragaradio.ui.theme.ThemeFamily
import `in`.satishyadav.ragaradio.ui.theme.ThemeMode
import `in`.satishyadav.ragaradio.ui.theme.ThemePreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiscoverUiState(
    val stations: List<RadioStation> = CuratedStations.stations,
    val searchQuery: String = "",
    val selectedGenre: String = "indian",
    val isLoading: Boolean = false,
    val statusNote: String? = null
)

data class EffectiveThemeState(
    val family: ThemeFamily = ThemeFamily.DEFAULT,
    val mode: ThemeMode = ThemeMode.AUTO,
    val isDaylight: Boolean = DayNightScheduler.isDaylight()
)

class RadioViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RagaRadioApplication
    private val radioRepo = app.radioRepository
    private val themeRepo = app.themePreferencesRepository
    private val playerController = app.playerController

    private val _discoverState = MutableStateFlow(DiscoverUiState())
    val discoverState: StateFlow<DiscoverUiState> = combine(
        _discoverState,
        radioRepo.observeFavorites()
    ) { discover, favorites ->
        val favoriteIds = favorites.map { it.uuid }.toSet()
        discover.copy(
            stations = discover.stations.map { it.copy(isFavorite = favoriteIds.contains(it.uuid)) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DiscoverUiState())

    val favorites: StateFlow<List<RadioStation>> = radioRepo.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentlyPlayed: StateFlow<List<RadioStation>> = radioRepo.observeRecentlyPlayed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playbackState: StateFlow<PlaybackUiState> = playerController.state

    val themeState: StateFlow<EffectiveThemeState> = combine(
        themeRepo.themePreferences,
        DayNightScheduler.observeDaylight(app)
    ) { prefs: ThemePreferences, scheduledDaylight: Boolean ->
        val effectiveDaylight = when (prefs.mode) {
            ThemeMode.AUTO -> scheduledDaylight
            ThemeMode.DAY -> true
            ThemeMode.NIGHT -> false
        }
        EffectiveThemeState(
            family = prefs.family,
            mode = prefs.mode,
            isDaylight = effectiveDaylight
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        EffectiveThemeState()
    )

    init {
        playerController.connect()
        viewModelScope.launch {
            radioRepo.ensureSeeded()
            refreshDiscover()
        }
    }

    fun onSearchQueryChanged(query: String) {
        _discoverState.update { it.copy(searchQuery = query) }
    }

    fun onGenreSelected(genre: String) {
        _discoverState.update { it.copy(selectedGenre = genre) }
        refreshDiscover()
    }

    fun refreshDiscover() {
        val current = _discoverState.value
        viewModelScope.launch {
            _discoverState.update { it.copy(isLoading = true, statusNote = null) }
            val result = radioRepo.discoverStations(
                query = current.searchQuery,
                genreTag = current.selectedGenre
            )
            result.onSuccess { list ->
                _discoverState.update {
                    it.copy(
                        stations = list,
                        isLoading = false,
                        statusNote = if (list.isEmpty()) "No matching stations found" else null
                    )
                }
            }.onFailure { err ->
                _discoverState.update {
                    it.copy(
                        isLoading = false,
                        statusNote = err.localizedMessage ?: "Offline mode — showing curated stations"
                    )
                }
            }
        }
    }

    fun playStation(station: RadioStation) {
        playerController.playStation(station)
        viewModelScope.launch {
            radioRepo.markPlayed(station)
            themeRepo.setLastStationId(station.uuid)
        }
    }

    fun togglePlayPause() {
        playerController.togglePlayPause()
    }

    fun stopPlayback() {
        playerController.stop()
    }

    fun setSleepTimer(minutes: Int?) {
        playerController.setSleepTimer(minutes)
    }

    fun clearPlayerError() {
        playerController.clearError()
    }

    fun toggleFavorite(station: RadioStation) {
        viewModelScope.launch {
            radioRepo.toggleFavorite(station)
        }
    }

    fun addCustomStation(name: String, streamUrl: String, tags: String) {
        viewModelScope.launch {
            val added = radioRepo.addCustomStation(name, streamUrl, tags)
            playStation(added)
        }
    }

    fun toggleDayNightManual() {
        val currentlyDaylight = themeState.value.isDaylight
        val nextMode = if (currentlyDaylight) ThemeMode.NIGHT else ThemeMode.DAY
        viewModelScope.launch {
            themeRepo.setThemeMode(nextMode)
        }
    }

    fun selectThemeFamily(family: ThemeFamily) {
        viewModelScope.launch {
            themeRepo.setThemeFamily(family)
        }
    }

    fun selectThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            themeRepo.setThemeMode(mode)
        }
    }

    override fun onCleared() {
        playerController.release()
        super.onCleared()
    }

    companion object {
        val GENRE_FILTERS: List<Pair<String, String>> = listOf(
            "indian" to "Indian",
            "raga" to "Raga",
            "carnatic" to "Carnatic",
            "classical" to "Classical",
            "ambient" to "Ambient",
            "jazz" to "Jazz",
            "world" to "World",
            "all" to "Top Global"
        )
    }
}
