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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.satishyadav.ragaradio.player.SleepTimerController
import `in`.satishyadav.ragaradio.ui.RadioViewModel
import `in`.satishyadav.ragaradio.ui.components.AboutDialog
import `in`.satishyadav.ragaradio.ui.components.AddCustomStationDialog
import `in`.satishyadav.ragaradio.ui.components.EqualizerDialog
import `in`.satishyadav.ragaradio.ui.components.NowPlayingBar
import `in`.satishyadav.ragaradio.ui.components.NowPlayingSheet
import `in`.satishyadav.ragaradio.ui.screens.DiscoverScreen
import `in`.satishyadav.ragaradio.ui.screens.FavoritesScreen
import `in`.satishyadav.ragaradio.ui.theme.RagaRadioTheme
import `in`.satishyadav.ragaradio.ui.theme.ThemePickerDialog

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
    val discoverState by viewModel.discoverState.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val favoritesQuery by viewModel.favoritesQuery.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val sleepTimerState by viewModel.sleepTimerState.collectAsStateWithLifecycle()
    val equalizerState by viewModel.equalizerState.collectAsStateWithLifecycle()
    val themeState by viewModel.themeState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showSleepMenu by remember { mutableStateOf(false) }
    var showEqualizerDialog by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showAddCustomDialog by remember { mutableStateOf(false) }
    var showNowPlayingSheet by remember { mutableStateOf(false) }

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

    val currentStation = playbackState.currentStation
    val isCurrentFavorite = currentStation != null && favorites.any { it.uuid == currentStation.uuid }

    val statusSubtitle = when {
        playbackState.isBuffering && currentStation != null -> "Connecting: ${currentStation.name}"
        playbackState.isPlaying && !playbackState.icyTitle.isNullOrBlank() -> playbackState.icyTitle!!
        playbackState.isPlaying && currentStation != null -> "Live: ${currentStation.name}"
        currentStation != null -> "Paused: ${currentStation.name}"
        else -> "${themeState.family.displayName} • ${themeState.family.activeVariantName(themeState.isDaylight)}"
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
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = statusSubtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    // Sleep Timer IconButton + Active Countdown Badge
                    Box {
                        if (sleepTimerState.isActive) {
                            Surface(
                                onClick = { showSleepMenu = true },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bedtime,
                                        contentDescription = "Sleep Timer",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = sleepTimerState.formattedRemaining,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        } else {
                            IconButton(
                                onClick = { showSleepMenu = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = "Sleep Timer",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showSleepMenu,
                            onDismissRequest = { showSleepMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Off") },
                                onClick = {
                                    showSleepMenu = false
                                    viewModel.setSleepTimer(null)
                                }
                            )
                            SleepTimerController.PRESET_MINUTES.forEach { mins ->
                                DropdownMenuItem(
                                    text = { Text("$mins min") },
                                    onClick = {
                                        showSleepMenu = false
                                        viewModel.setSleepTimer(mins)
                                    }
                                )
                            }
                        }
                    }

                    // 10-Band Equalizer IconButton
                    IconButton(
                        onClick = { showEqualizerDialog = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = "10-Band Equalizer",
                            tint = if (equalizerState.enabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    // Theme Palette Picker
                    IconButton(
                        onClick = { showThemePicker = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Theme Palette",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Instant Day/Night Toggle
                    IconButton(
                        onClick = { viewModel.toggleDayNightManual() },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (themeState.isDaylight) {
                                Icons.Rounded.DarkMode
                            } else {
                                Icons.Rounded.LightMode
                            },
                            contentDescription = "Toggle Day/Night",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Info / About IconButton
                    IconButton(
                        onClick = { showAboutDialog = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "About Raga Radio",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        bottomBar = {
            NowPlayingBar(
                playbackState = playbackState,
                sleepTimerState = sleepTimerState,
                isFavorite = isCurrentFavorite,
                onExpand = { showNowPlayingSheet = true },
                onTogglePlayPause = viewModel::togglePlayPause,
                onToggleFavorite = {
                    currentStation?.let { viewModel.toggleFavorite(it) }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.background
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Discover") }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = {
                        val favLabel = if (favorites.isNotEmpty()) {
                            "Favorites (${favorites.size})"
                        } else {
                            "Favorites"
                        }
                        Text(favLabel)
                    }
                )
            }

            if (selectedTabIndex == 0) {
                DiscoverScreen(
                    state = discoverState,
                    currentStationUuid = currentStation?.uuid,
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
            } else {
                FavoritesScreen(
                    stations = favorites,
                    searchQuery = favoritesQuery,
                    onSearchQueryChange = viewModel::onFavoritesQueryChanged,
                    currentStationUuid = currentStation?.uuid,
                    isPlaying = playbackState.isPlaying,
                    onStationPlay = viewModel::playStation,
                    onStationFavoriteToggle = viewModel::toggleFavorite
                )
            }
        }
    }

    if (showNowPlayingSheet && currentStation != null) {
        NowPlayingSheet(
            playbackState = playbackState,
            sleepTimerState = sleepTimerState,
            equalizerEnabled = equalizerState.enabled,
            isFavorite = isCurrentFavorite,
            onTogglePlayPause = viewModel::togglePlayPause,
            onStop = viewModel::stopPlayback,
            onToggleFavorite = { viewModel.toggleFavorite(currentStation) },
            onSetSleepTimer = viewModel::setSleepTimer,
            onOpenEqualizer = { showEqualizerDialog = true },
            onDismiss = { showNowPlayingSheet = false }
        )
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

    if (showAboutDialog) {
        AboutDialog(onDismiss = { showAboutDialog = false })
    }
}
