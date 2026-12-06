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
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PlaybackUiState(
    val currentStation: RadioStation? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val icyTitle: String? = null,
    val errorMessage: String? = null
)

sealed interface StreamErrorAction {
    data class RetryPrimaryUrl(val fallbackUrl: String) : StreamErrorAction
    data class ResetToIdle(val userMessage: String) : StreamErrorAction
}

class RadioPlayerController(
    context: Context,
    private val sleepTimerController: SleepTimerController,
    private val onReleaseWakeLock: () -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    val sleepTimerState: StateFlow<SleepTimerState> = sleepTimerController.state

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var pendingStation: RadioStation? = null
    private var activeUrl: String? = null
    private var hasAttemptedFallback: Boolean = false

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
            val station = _state.value.currentStation
            val action = resolveErrorAction(
                station = station,
                currentPlayingUrl = activeUrl,
                hasAttemptedFallback = hasAttemptedFallback
            )

            when (action) {
                is StreamErrorAction.RetryPrimaryUrl -> {
                    hasAttemptedFallback = true
                    _state.update { it.copy(isBuffering = true, errorMessage = null) }
                    mediaController?.let { controller ->
                        if (station != null) {
                            startPlayback(controller, station, overrideUrl = action.fallbackUrl)
                        }
                    }
                }
                is StreamErrorAction.ResetToIdle -> {
                    mediaController?.stop()
                    mediaController?.clearMediaItems()
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            icyTitle = null,
                            errorMessage = action.userMessage
                        )
                    }
                    _snackbarEvents.tryEmit(action.userMessage)
                }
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
        val primaryCandidate = station.streamUrl.trim()
        val targetUrl = when {
            isValidStreamUrl(primaryCandidate) -> primaryCandidate
            isValidStreamUrl(station.primaryUrl) -> station.primaryUrl.trim()
            else -> null
        }

        if (targetUrl == null) {
            mediaController?.stop()
            mediaController?.clearMediaItems()
            hasAttemptedFallback = true
            _state.update {
                it.copy(
                    currentStation = station,
                    isPlaying = false,
                    isBuffering = false,
                    icyTitle = null,
                    errorMessage = MALFORMED_URL_MESSAGE
                )
            }
            _snackbarEvents.tryEmit(MALFORMED_URL_MESSAGE)
            return
        }

        val normalizedStation = if (targetUrl == station.streamUrl) {
            station
        } else {
            station.copy(streamUrl = targetUrl)
        }

        hasAttemptedFallback = false
        _state.update {
            it.copy(
                currentStation = normalizedStation,
                isBuffering = true,
                icyTitle = null,
                errorMessage = null
            )
        }
        val controller = mediaController
        if (controller == null) {
            pendingStation = normalizedStation
            connect()
        } else {
            startPlayback(controller, normalizedStation)
        }
    }

    private fun startPlayback(
        controller: MediaController,
        station: RadioStation,
        overrideUrl: String? = null
    ) {
        val targetUrl = (overrideUrl ?: station.streamUrl).trim()
        activeUrl = targetUrl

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
            .setUri(targetUrl)
            .setMediaMetadata(metadata)

        if (station.isHls || targetUrl.contains(".m3u8", ignoreCase = true)) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }

        controller.volume = sleepTimerController.state.value.volumeFactor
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
            controller.volume = 1.0f
            controller.prepare()
            controller.play()
        } else if (current != null) {
            playStation(current)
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
        sleepTimerController.startMinutes(
            minutes = minutes,
            onVolumeChanged = { factor ->
                mediaController?.volume = factor
            },
            onTimerExpired = {
                mediaController?.pause()
                onReleaseWakeLock()
            }
        )
    }

    fun cancelSleepTimer() {
        sleepTimerController.cancel { factor ->
            mediaController?.volume = factor
        }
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

    companion object {
        const val OFFLINE_ERROR_MESSAGE =
            "Station stream is currently offline or unreachable. Try another station."
        const val MALFORMED_URL_MESSAGE =
            "Station stream URL is empty or invalid. Try another station."

        fun isValidStreamUrl(url: String?): Boolean {
            val trimmed = url?.trim().orEmpty()
            if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return false
            val lower = trimmed.lowercase()
            if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
            val withoutScheme = trimmed.substringAfter("://")
            val authority = withoutScheme.substringBefore("/").substringBefore("?").substringBefore("#")
            val host = authority.substringBefore(":")
            return host.isNotBlank() && !host.startsWith(".")
        }

        fun resolveErrorAction(
            station: RadioStation?,
            currentPlayingUrl: String?,
            hasAttemptedFallback: Boolean
        ): StreamErrorAction {
            if (station != null && !hasAttemptedFallback) {
                val primary = station.primaryUrl.trim()
                if (isValidStreamUrl(primary) && !primary.equals(currentPlayingUrl, ignoreCase = false)) {
                    return StreamErrorAction.RetryPrimaryUrl(primary)
                }
            }
            return StreamErrorAction.ResetToIdle(OFFLINE_ERROR_MESSAGE)
        }
    }
}
