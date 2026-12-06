package `in`.satishyadav.ragaradio.player

import android.media.audiofx.Equalizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * 10-band graphic equalizer controller that attaches Android's [Equalizer] AudioEffect
 * to ExoPlayer's audioSessionId, smoothly mapping the 10 UI bands onto whatever physical
 * frequency bands the device audio hardware supports, and persisting settings in DataStore.
 */
class RadioEqualizerManager(
    private val prefsRepository: EqualizerPreferencesRepository,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    private var hardwareEqualizer: Equalizer? = null
    private var attachedSessionId: Int = 0

    init {
        scope.launch {
            val saved = prefsRepository.equalizerState.first()
            _state.update {
                saved.copy(isHardwareAttached = hardwareEqualizer != null)
            }
            applyToHardware()
        }
    }

    @Synchronized
    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        if (attachedSessionId == audioSessionId && hardwareEqualizer != null) {
            applyToHardware()
            return
        }

        releaseHardware()
        val created = runCatching {
            Equalizer(0, audioSessionId)
        }.getOrNull()

        if (created != null) {
            hardwareEqualizer = created
            attachedSessionId = audioSessionId
            _state.update { it.copy(isHardwareAttached = true) }
            applyToHardware()
        } else {
            attachedSessionId = 0
            _state.update { it.copy(isHardwareAttached = false) }
        }
    }

    fun setEnabled(enabled: Boolean) {
        val current = _state.value
        _state.update { it.copy(enabled = enabled) }
        applyToHardware()
        persistState(enabled, current.selectedPreset, current.bandGainsDb)
    }

    fun selectPreset(preset: EqualizerPreset) {
        val gains = preset.gainsDb
        val enabled = true
        _state.update {
            it.copy(
                enabled = enabled,
                selectedPreset = preset,
                bandGainsDb = gains
            )
        }
        applyToHardware()
        persistState(enabled, preset, gains)
    }

    fun setBandGain(bandIndex: Int, gainDb: Float) {
        if (bandIndex !in 0 until EqualizerPreferencesRepository.BAND_COUNT) return
        val clamped = gainDb.coerceIn(
            EqualizerPreferencesRepository.MIN_GAIN_DB,
            EqualizerPreferencesRepository.MAX_GAIN_DB
        )
        val updatedBands = _state.value.bandGainsDb.toMutableList().apply {
            this[bandIndex] = clamped
        }
        val enabled = _state.value.enabled
        _state.update {
            it.copy(
                selectedPreset = null,
                bandGainsDb = updatedBands
            )
        }
        applyToHardware()
        persistState(enabled, null, updatedBands)
    }

    private fun persistState(enabled: Boolean, preset: EqualizerPreset?, bands: List<Float>) {
        scope.launch {
            prefsRepository.save(enabled, preset, bands)
        }
    }

    @Synchronized
    private fun applyToHardware() {
        val eq = hardwareEqualizer ?: return
        val current = _state.value
        runCatching {
            eq.enabled = current.enabled
            val numBands = eq.numberOfBands.toInt()
            if (numBands <= 0) return

            val range = eq.bandLevelRange
            val minMb = range[0].toInt()
            val maxMb = range[1].toInt()
            val centerFreqsHz = (0 until numBands).map { band ->
                eq.getCenterFreq(band.toShort()) / 1000.0
            }

            val mappedMillibels = if (current.enabled) {
                mapUiBandsToHardwareMillibels(
                    uiGainsDb = current.bandGainsDb,
                    hardwareCenterFreqsHz = centerFreqsHz,
                    minHardwareMb = minMb,
                    maxHardwareMb = maxMb
                )
            } else {
                List(numBands) { 0.toShort() }
            }

            mappedMillibels.forEachIndexed { index, levelMb ->
                eq.setBandLevel(index.toShort(), levelMb)
            }
        }
    }

    @Synchronized
    fun release() {
        releaseHardware()
        _state.update { it.copy(isHardwareAttached = false) }
    }

    private fun releaseHardware() {
        runCatching { hardwareEqualizer?.release() }
        hardwareEqualizer = null
        attachedSessionId = 0
    }

    companion object {
        val UI_BAND_FREQUENCIES_HZ: List<Double> = listOf(
            31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0
        )

        val UI_BAND_LABELS: List<String> = listOf(
            "31 Hz", "62 Hz", "125 Hz", "250 Hz", "500 Hz",
            "1 kHz", "2 kHz", "4 kHz", "8 kHz", "16 kHz"
        )

        /**
         * Smoothly maps 10 logarithmic UI EQ bands (-12 dB .. +12 dB) onto arbitrary
         * hardware equalizer band center frequencies using inverse-distance weighting
         * in log2 frequency space, clamped to [minHardwareMb, maxHardwareMb].
         */
        fun mapUiBandsToHardwareMillibels(
            uiGainsDb: List<Float>,
            hardwareCenterFreqsHz: List<Double>,
            minHardwareMb: Int,
            maxHardwareMb: Int
        ): List<Short> {
            val uiFreqs = UI_BAND_FREQUENCIES_HZ
            return hardwareCenterFreqsHz.map { targetHz ->
                val safeTarget = targetHz.coerceAtLeast(1.0)
                val targetLog = ln(safeTarget) / ln(2.0)

                var weightedSum = 0.0
                var totalWeight = 0.0

                uiFreqs.forEachIndexed { idx, uiHz ->
                    val gainDb = uiGainsDb.getOrElse(idx) { 0f }.toDouble()
                    val uiLog = ln(uiHz) / ln(2.0)
                    val octaveDist = abs(targetLog - uiLog)
                    // Triangular kernel with 1.5-octave radius for smooth crossover across hardware bands
                    val weight = (1.5 - octaveDist).coerceAtLeast(0.0)
                    if (weight > 0.0) {
                        weightedSum += gainDb * weight
                        totalWeight += weight
                    }
                }

                val interpolatedDb = if (totalWeight > 0.0) {
                    weightedSum / totalWeight
                } else {
                    // Edge band outside 1.5 octaves: pick nearest UI band
                    val nearestIdx = uiFreqs.indices.minByOrNull { idx ->
                        abs((ln(uiFreqs[idx]) / ln(2.0)) - targetLog)
                    } ?: 0
                    uiGainsDb.getOrElse(nearestIdx) { 0f }.toDouble()
                }

                val millibels = (interpolatedDb * 100.0).roundToInt()
                    .coerceIn(minHardwareMb, maxHardwareMb)
                millibels.toShort()
            }
        }
    }
}
