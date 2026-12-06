package `in`.satishyadav.ragaradio

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import `in`.satishyadav.ragaradio.ui.RadioViewModel
import `in`.satishyadav.ragaradio.ui.components.AddCustomStationDialog
import `in`.satishyadav.ragaradio.ui.components.EqualizerDialog
import `in`.satishyadav.ragaradio.ui.components.NowPlayingBar
import `in`.satishyadav.ragaradio.ui.screens.DiscoverScreen
import `in`.satishyadav.ragaradio.ui.screens.StationCollectionScreen
import `in`.satishyadav.ragaradio.ui.theme.RagaRadioTheme
import `in`.satishyadav.ragaradio.ui.theme.ThemePickerDialog

private enum class RadioTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    DISCOVER("discover", "Discover", Icons.Rounded.Explore),
    FAVORITES("favorites", "Favorites", Icons.Rounded.Favorite),
    RECENT("recent", "Recent", Icons.Rounded.History)
}

class MainActivity : ComponentActivity() {

    private val viewModel: RadioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeState by viewModel.themeState.collectAsStateWithLifecycle()

            RagaRadioTheme(
                themeFamily = themeState.family,
                isDaylight = themeState.isDaylight
            ) {
                RagaRadioAppScreen(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RagaRadioAppScreen(viewModel: RadioViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: RadioTab.DISCOVER.route

    val discoverState by viewModel.discoverState.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val favoritesQuery by viewModel.favoritesQuery.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
    val equalizerState by viewModel.equalizerState.collectAsStateWithLifecycle()
    val themeState by viewModel.themeState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showThemePicker by remember { mutableStateOf(false) }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    var showEqualizerDialog by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
            onResult = {}
        )
        LaunchedEffect(Unit) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Column {
                        Text(
                            text = "Raga Radio",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${themeState.family.displayName} • ${themeState.family.activeVariantName(themeState.isDaylight)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    if (sleepTimerState.isActive) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = "Active sleep timer",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = sleepTimerState.formattedRemaining,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    IconButton(onClick = { showEqualizerDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = "Audio Equalizer",
                            tint = if (equalizerState.enabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(onClick = { viewModel.toggleDayNightManual() }) {
                        Icon(
                            imageVector = if (themeState.isDaylight) {
                                Icons.Rounded.DarkMode
                            } else {
                                Icons.Rounded.LightMode
                            },
                            contentDescription = if (themeState.isDaylight) {
                                "Switch to Night theme"
                            } else {
                                "Switch to Daylight theme"
                            },
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { showThemePicker = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Choose Theme Palette",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column {
                NowPlayingBar(
                    playbackState = playbackState,
                    sleepTimerState = sleepTimerState,
                    equalizerEnabled = equalizerState.enabled,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onStop = viewModel::stopPlayback,
                    onSetSleepTimer = viewModel::setSleepTimer,
                    onOpenEqualizer = { showEqualizerDialog = true }
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    RadioTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(imageVector = tab.icon, contentDescription = tab.label)
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = RadioTab.DISCOVER.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(RadioTab.DISCOVER.route) {
                DiscoverScreen(
                    state = discoverState,
                    currentStationUuid = playbackState.currentStation?.uuid,
                    isPlaying = playbackState.isPlaying,
                    onSearchQueryChange = viewModel::onSearchQueryChanged,
                    onSearchSubmit = viewModel::refreshDiscover,
                    onGenreSelect = viewModel::onGenreSelected,
                    onCountrySelect = viewModel::onCountrySelected,
                    onRefresh = viewModel::refreshDiscover,
                    onAddCustomClick = { showAddCustomDialog = true },
                    onStationPlay = viewModel::playStation,
                    onStationFavoriteToggle = viewModel::toggleFavorite
                )
            }
            composable(RadioTab.FAVORITES.route) {
                StationCollectionScreen(
                    stations = favorites,
                    emptyTitle = "No favorite stations yet",
                    emptySubtitle = "Tap the heart on any Raga or world station to save it here.",
                    isFavoritesTab = true,
                    searchQuery = favoritesQuery,
                    onSearchQueryChange = viewModel::onFavoritesQueryChanged,
                    currentStationUuid = playbackState.currentStation?.uuid,
                    isPlaying = playbackState.isPlaying,
                    onStationPlay = viewModel::playStation,
                    onStationFavoriteToggle = viewModel::toggleFavorite
                )
            }
            composable(RadioTab.RECENT.route) {
                StationCollectionScreen(
                    stations = recentlyPlayed,
                    emptyTitle = "No recent stations yet",
                    emptySubtitle = "Stations you listen to will appear here for quick resuming.",
                    isFavoritesTab = false,
                    currentStationUuid = playbackState.currentStation?.uuid,
                    isPlaying = playbackState.isPlaying,
                    onStationPlay = viewModel::playStation,
                    onStationFavoriteToggle = viewModel::toggleFavorite
                )
            }
        }
    }

    if (showThemePicker) {
        ThemePickerDialog(
            selectedFamily = themeState.family,
            selectedMode = themeState.mode,
            effectiveDaylight = themeState.isDaylight,
            onSelectFamily = viewModel::selectThemeFamily,
            onSelectMode = viewModel::selectThemeMode,
            onDismiss = { showThemePicker = false }
        )
    }

    if (showAddCustomDialog) {
        AddCustomStationDialog(
            onAdd = viewModel::addCustomStation,
            onDismiss = { showAddCustomDialog = false }
        )
    }

    if (showEqualizerDialog) {
        EqualizerDialog(
            state = equalizerState,
            onToggleEnabled = viewModel::setEqualizerEnabled,
            onSelectPreset = viewModel::selectEqualizerPreset,
            onBandChange = viewModel::setEqualizerBandGain,
            onDismiss = { showEqualizerDialog = false }
        )
    }
}
