package `in`.satishyadav.ragaradio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.satishyadav.ragaradio.player.EqualizerPreset
import `in`.satishyadav.ragaradio.player.EqualizerPreferencesRepository
import `in`.satishyadav.ragaradio.player.EqualizerState
import `in`.satishyadav.ragaradio.player.RadioEqualizerManager
import kotlin.math.roundToInt

@Composable
fun EqualizerDialog(
    state: EqualizerState,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onBandChange: (bandIndex: Int, gainDb: Float) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "10-Band Equalizer",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = when {
                            !state.enabled -> "Bypassed"
                            state.selectedPreset != null -> "Preset: ${state.selectedPreset.displayName}"
                            else -> "Custom Curve"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.enabled,
                    onCheckedChange = onToggleEnabled
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EqualizerPreset.entries, key = { it.name }) { preset ->
                        FilterChip(
                            selected = state.enabled && state.selectedPreset == preset,
                            onClick = { onSelectPreset(preset) },
                            label = { Text(preset.displayName) }
                        )
                    }
                }

                RadioEqualizerManager.UI_BAND_LABELS.forEachIndexed { index, label ->
                    val gain = state.bandGainsDb.getOrElse(index) { 0f }
                    val roundedGain = gain.roundToInt()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(52.dp)
                        )
                        Slider(
                            value = gain,
                            onValueChange = { onBandChange(index, it) },
                            valueRange = EqualizerPreferencesRepository.MIN_GAIN_DB..EqualizerPreferencesRepository.MAX_GAIN_DB,
                            enabled = state.enabled,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (roundedGain > 0) "+${roundedGain}dB" else "${roundedGain}dB",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End,
                            color = if (state.enabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.width(48.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
