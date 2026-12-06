package `in`.satishyadav.ragaradio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.satishyadav.ragaradio.data.model.RadioStation
import `in`.satishyadav.ragaradio.data.model.countryFlagEmoji
import `in`.satishyadav.ragaradio.ui.DiscoverUiState
import `in`.satishyadav.ragaradio.ui.components.CountryPickerBottomSheet
import `in`.satishyadav.ragaradio.ui.components.StationCard

@Composable
fun DiscoverScreen(
    state: DiscoverUiState,
    currentStationUuid: String?,
    isPlaying: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onGenreSelect: (String) -> Unit,
    onCountrySelect: (String?) -> Unit,
    onRefresh: () -> Unit,
    onAddCustomClick: () -> Unit,
    onStationPlay: (RadioStation) -> Unit,
    onStationFavoriteToggle: (RadioStation) -> Unit
) {
    var showCountrySheet by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search station, tag, or country...") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = "Search")
                },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onRefresh) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh stations")
            }
            OutlinedButton(
                onClick = onAddCustomClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add custom stream",
                    modifier = Modifier.size(18.dp)
                )
                Text("URL")
            }
        }

        // Country selector chip + Quick Genre/Tag chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "country_picker") {
                val activeCountry = state.countries.firstOrNull {
                    it.countryCode == state.selectedCountryCode
                }
                val countryLabel = if (activeCountry != null) {
                    "${countryFlagEmoji(activeCountry.countryCode)} ${activeCountry.countryCode}"
                } else {
                    "Country"
                }
                FilterChip(
                    selected = state.selectedCountryCode != null,
                    onClick = { showCountrySheet = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = "Filter by country",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(countryLabel) }
                )
            }

            items(state.genreFilters, key = { it.first }) { (tag, label) ->
                FilterChip(
                    selected = state.selectedGenre == tag,
                    onClick = { onGenreSelect(tag) },
                    label = { Text(label) }
                )
            }
        }

        if (state.isLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            )
        }

        state.statusNote?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.stations, key = { it.uuid }) { station ->
                StationCard(
                    station = station,
                    isCurrentStation = station.uuid == currentStationUuid,
                    isPlaying = isPlaying,
                    onPlayClick = { onStationPlay(station) },
                    onFavoriteClick = { onStationFavoriteToggle(station) }
                )
            }
        }
    }

    if (showCountrySheet) {
        CountryPickerBottomSheet(
            countries = state.countries,
            selectedCountryCode = state.selectedCountryCode,
            onSelectCountry = onCountrySelect,
            onDismiss = { showCountrySheet = false }
        )
    }
}

@Composable
fun FavoritesScreen(
    stations: List<RadioStation>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    currentStationUuid: String?,
    isPlaying: Boolean,
    onStationPlay: (RadioStation) -> Unit,
    onStationFavoriteToggle: (RadioStation) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Filter saved favorites...") },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = "Filter favorites")
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "Clear filter")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        if (stations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.StarOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "No favorites match \"$searchQuery\""
                        } else {
                            "No favorite stations yet"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap the star on any station in Discover to save it locally for instant offline access.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(stations, key = { it.uuid }) { station ->
                    StationCard(
                        station = station,
                        isCurrentStation = station.uuid == currentStationUuid,
                        isPlaying = isPlaying,
                        onPlayClick = { onStationPlay(station) },
                        onFavoriteClick = { onStationFavoriteToggle(station) }
                    )
                }
            }
        }
    }
}
