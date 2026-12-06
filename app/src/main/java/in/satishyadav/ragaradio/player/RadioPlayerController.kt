package `in`.satishyadav.ragaradio.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import `in`.satishyadav.ragaradio.data.model.RadioStation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val currentStation: RadioStation? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val icyTitle: String? = null,
    val errorMessage: String? = null,
    val sleepTimerMinutesRemaining: Int? = null
)

class RadioPlayerController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var pendingStation: RadioStation? = null
    private var sleepTimerJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update { current ->
                current.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    isPlaying = mediaController?.isPlaying ?: current.isPlaying
                )
            }
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            val rawTitle = mediaMetadata.title?.toString()?.trim()
                ?: mediaMetadata.displayTitle?.toString()?.trim()
            val stationName = _state.value.currentStation?.name
            val resolvedIcy = rawTitle?.takeIf { it.isNotBlank() && it != stationName }
            if (resolvedIcy != null) {
                _state.update { it.copy(icyTitle = resolvedIcy) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = error.localizedMessage ?: "Unable to play stream"
                )
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(
            appContext,
            ComponentName(appContext, RadioPlaybackService::class.java)
        )
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                    _state.update {
                        it.copy(
                            isPlaying = controller.isPlaying,
                            isBuffering = controller.playbackState == Player.STATE_BUFFERING
                        )
                    }
                    pendingStation?.let { station ->
                        pendingStation = null
                        startPlayback(controller, station)
                    }
                }.onFailure { err ->
                    _state.update {
                        it.copy(errorMessage = err.localizedMessage ?: "Player connection failed")
                    }
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    fun playStation(station: RadioStation) {
        _state.update {
            it.copy(
                currentStation = station,
                isBuffering = true,
                icyTitle = null,
                errorMessage = null
            )
        }
        val controller = mediaController
        if (controller == null) {
            pendingStation = station
            connect()
        } else {
            startPlayback(controller, station)
        }
    }

    private fun startPlayback(controller: MediaController, station: RadioStation) {
        val metadata = MediaMetadata.Builder()
            .setTitle(station.name)
            .setArtist(station.primaryGenre)
            .apply {
                if (station.faviconUrl.isNotBlank()) {
                    setArtworkUri(Uri.parse(station.faviconUrl))
                }
            }
            .build()

        val mediaItemBuilder = MediaItem.Builder()
            .setMediaId(station.uuid)
            .setUri(station.streamUrl)
            .setMediaMetadata(metadata)

        if (station.isHls || station.streamUrl.contains(".m3u8", ignoreCase = true)) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }

        controller.setMediaItem(mediaItemBuilder.build())
        controller.prepare()
        controller.play()
    }

    fun togglePlayPause() {
        val controller = mediaController
        val current = _state.value.currentStation
        if (controller == null) {
            if (current != null) playStation(current)
            return
        }
        if (controller.isPlaying) {
            controller.pause()
        } else if (controller.mediaItemCount > 0) {
            controller.prepare()
            controller.play()
        } else if (current != null) {
            startPlayback(controller, current)
        }
    }

    fun stop() {
        cancelSleepTimer()
        mediaController?.stop()
        mediaController?.clearMediaItems()
        _state.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                icyTitle = null,
                errorMessage = null
            )
        }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerMinutesRemaining = null) }
            return
        }
        sleepTimerJob = scope.launch {
            for (remaining in minutes downTo 1) {
                _state.update { it.copy(sleepTimerMinutesRemaining = remaining) }
                delay(60_000L)
            }
            _state.update { it.copy(sleepTimerMinutesRemaining = null) }
            stop()
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _state.update { it.copy(sleepTimerMinutesRemaining = null) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun release() {
        cancelSleepTimer()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }
}
