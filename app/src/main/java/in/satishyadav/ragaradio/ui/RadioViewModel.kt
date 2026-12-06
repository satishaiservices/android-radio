package `in`.satishyadav.ragaradio.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.satishyadav.ragaradio.RagaRadioApplication
import `in`.satishyadav.ragaradio.data.CuratedStations
import `in`.satishyadav.ragaradio.data.model.RadioCountry
import `in`.satishyadav.ragaradio.data.model.RadioStation
import `in`.satishyadav.ragaradio.data.repository.RadioRepository
import `in`.satishyadav.ragaradio.player.EqualizerPreset
import `in`.satishyadav.ragaradio.player.EqualizerState
import `in`.satishyadav.ragaradio.player.PlaybackUiState
import `in`.satishyadav.ragaradio.player.SleepTimerState
import `in`.satishyadav.ragaradio.ui.theme.DayNightScheduler
import `in`.satishyadav.ragaradio.ui.theme.ThemeFamily
import `in`.satishyadav.ragaradio.ui.theme.ThemeMode
import `in`.satishyadav.ragaradio.ui.theme.ThemePreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiscoverUiState(
    val stations: List<RadioStation> = CuratedStations.stations,
    val searchQuery: String = "",
    val selectedGenre: String = "all",
    val selectedCountryCode: String? = null,
    val countries: List<RadioCountry> = RadioRepository.DEFAULT_COUNTRIES,
    val genreFilters: List<Pair<String, String>> = RadioViewModel.DEFAULT_GENRE_FILTERS,
    val isLoading: Boolean = false,
    val statusNote: String? = null
)

data class EffectiveThemeState(
    val family: ThemeFamily = ThemeFamily.DEFAULT,
    val mode: ThemeMode = ThemeMode.AUTO,
    val isDaylight: Boolean = DayNightScheduler.isDaylight()
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class RadioViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RagaRadioApplication
    private val radioRepo = app.radioRepository
    private val themeRepo = app.themePreferencesRepository
    private val playerController = app.playerController
    private val equalizerManager = app.equalizerManager

    private val _discoverState = MutableStateFlow(DiscoverUiState())
    val discoverState: StateFlow<DiscoverUiState> = combine(
        _discoverState,
        radioRepo.observeFavoriteIds()
    ) { discover, favoriteIds ->
        discover.copy(
            stations = discover.stations.map { it.copy(isFavorite = favoriteIds.contains(it.uuid)) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DiscoverUiState())

    private val _favoritesQuery = MutableStateFlow("")
    val favoritesQuery: StateFlow<String> = _favoritesQuery.asStateFlow()

    val favorites: StateFlow<List<RadioStation>> = _favoritesQuery
        .flatMapLatest { query -> radioRepo.observeFavorites(query) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentlyPlayed: StateFlow<List<RadioStation>> = radioRepo.observeRecentlyPlayed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playbackState: StateFlow<PlaybackUiState> = playerController.state
    val sleepTimerState: StateFlow<SleepTimerState> = playerController.sleepTimerState
    val equalizerState: StateFlow<EqualizerState> = equalizerManager.state
    val snackbarEvents: SharedFlow<String> = playerController.snackbarEvents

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

    private val _searchDebounceFlow = MutableStateFlow("")

    init {
        playerController.connect()
        viewModelScope.launch {
            radioRepo.ensureSeeded()
            radioRepo.warmUpMirrors()
            launch { loadFilterMetadata() }
            refreshDiscover()
        }
        viewModelScope.launch {
            _searchDebounceFlow
                .drop(1)
                .debounce(350L)
                .distinctUntilChanged()
                .collect {
                    refreshDiscover()
                }
        }
    }

    private suspend fun loadFilterMetadata() {
        val remoteCountries = radioRepo.fetchCountries()
        val remoteTags = radioRepo.fetchTags()
        val mergedGenres = buildList {
            addAll(DEFAULT_GENRE_FILTERS)
            val existingKeys = map { it.first.lowercase() }.toSet()
            remoteTags.take(16).forEach { tag ->
                val key = tag.name.lowercase()
                if (!existingKeys.contains(key)) {
                    add(key to tag.name.replaceFirstChar { it.uppercase() })
                }
            }
        }
        _discoverState.update {
            it.copy(
                countries = remoteCountries.ifEmpty { RadioRepository.DEFAULT_COUNTRIES },
                genreFilters = mergedGenres
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        _discoverState.update { it.copy(searchQuery = query) }
        _searchDebounceFlow.value = query.trim()
    }

    fun onFavoritesQueryChanged(query: String) {
        _favoritesQuery.value = query
    }

    fun onGenreSelected(genre: String) {
        _discoverState.update { it.copy(selectedGenre = genre) }
        refreshDiscover()
    }

    fun onCountrySelected(countryCode: String?) {
        _discoverState.update { it.copy(selectedCountryCode = countryCode) }
        refreshDiscover()
    }

    fun refreshDiscover() {
        val current = _discoverState.value
        viewModelScope.launch {
            _discoverState.update { it.copy(isLoading = true, statusNote = null) }
            val result = radioRepo.discoverStations(
                query = current.searchQuery,
                countryCode = current.selectedCountryCode,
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

    fun setEqualizerEnabled(enabled: Boolean) {
        equalizerManager.setEnabled(enabled)
    }

    fun selectEqualizerPreset(preset: EqualizerPreset) {
        equalizerManager.selectPreset(preset)
    }

    fun setEqualizerBandGain(bandIndex: Int, gainDb: Float) {
        equalizerManager.setBandGain(bandIndex, gainDb)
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
        val DEFAULT_GENRE_FILTERS: List<Pair<String, String>> = listOf(
            "all" to "All",
            "classical" to "Classical",
            "jazz" to "Jazz",
            "rock" to "Rock",
            "pop" to "Pop",
            "news" to "News",
            "chill" to "Chill",
            "lofi" to "Lo-Fi",
            "electronic" to "Electronic",
            "bollywood" to "Bollywood",
            "ambient" to "Ambient"
        )
    }
}
