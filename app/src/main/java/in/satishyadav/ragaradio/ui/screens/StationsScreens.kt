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
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import `in`.satishyadav.ragaradio.ui.DiscoverUiState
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
    var showCountryMenu by remember { mutableStateOf(false) }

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
                placeholder = { Text("Search raga, station...") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = "Search")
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
                Text("Stream")
            }
        }

        // Country + Genre/Tag Filter Bar
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "country_picker") {
                Box {
                    val activeCountry = state.countries.firstOrNull {
                        it.countryCode == state.selectedCountryCode
                    }
                    FilterChip(
                        selected = state.selectedCountryCode != null,
                        onClick = { showCountryMenu = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = "Filter by country",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(activeCountry?.countryCode ?: "All Countries")
                        }
                    )
                    DropdownMenu(
                        expanded = showCountryMenu,
                        onDismissRequest = { showCountryMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Countries") },
                            onClick = {
                                showCountryMenu = false
                                onCountrySelect(null)
                            }
                        )
                        state.countries.forEach { country ->
                            DropdownMenuItem(
                                text = {
                                    val countLabel = if (country.stationCount > 0) {
                                        " (${country.stationCount})"
                                    } else {
                                        ""
                                    }
                                    Text("${country.name} (${country.countryCode})$countLabel")
                                },
                                onClick = {
                                    showCountryMenu = false
                                    onCountrySelect(country.countryCode)
                                }
                            )
                        }
                    }
                }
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
            contentPadding = PaddingValues(16.dp),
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
}

@Composable
fun StationCollectionScreen(
    stations: List<RadioStation>,
    emptyTitle: String,
    emptySubtitle: String,
    isFavoritesTab: Boolean,
    searchQuery: String = "",
    onSearchQueryChange: ((String) -> Unit)? = null,
    currentStationUuid: String?,
    isPlaying: Boolean,
    onStationPlay: (RadioStation) -> Unit,
    onStationFavoriteToggle: (RadioStation) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (isFavoritesTab && onSearchQueryChange != null) {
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
        }

        if (stations.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = if (isFavoritesTab) Icons.Rounded.FavoriteBorder else Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isFavoritesTab && searchQuery.isNotBlank()) {
                            "No favorites match \"$searchQuery\""
                        } else {
                            emptyTitle
                        },
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = emptySubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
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
