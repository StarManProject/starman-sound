package com.starman.sound.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.starman.sound.audio.ReverbPreset
import com.starman.sound.audio.WidenerMode
import com.starman.sound.ui.theme.GoldAccent
import com.starman.sound.ui.theme.NebulaSurface
import com.starman.sound.ui.theme.NebulaTeal

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val params by viewModel.params.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(scroll)
            .padding(16.dp)
    ) {
        Text("Sound Settings", style = MaterialTheme.typography.displayMedium, color = Color.White)

        Spacer(Modifier.height(16.dp))

        SettingsCard {
            val pct = (params.masterGain * 100f).toInt()
            Text("Master Gain - $pct%", color = GoldAccent,
                style = MaterialTheme.typography.titleMedium)
            Text(
                "Up to 150% with built-in limiter (no clipping).",
                color = Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = params.masterGain,
                onValueChange = viewModel::setGain,
                valueRange = 0.5f..1.5f,
                colors = SliderDefaults.colors(
                    thumbColor = GoldAccent,
                    activeTrackColor = GoldAccent
                )
            )
        }

        Spacer(Modifier.height(12.dp))

        SettingsCard {
            Text("Bass Boost - %.1f dB".format(params.bassBoostDb),
                color = NebulaTeal, style = MaterialTheme.typography.titleMedium)
            Slider(
                value = params.bassBoostDb,
                onValueChange = viewModel::setBass,
                valueRange = 0f..15f,
                colors = SliderDefaults.colors(
                    thumbColor = NebulaTeal,
                    activeTrackColor = NebulaTeal
                )
            )
        }

        Spacer(Modifier.height(12.dp))

        SettingsCard {
            Text("Reverb", color = GoldAccent, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReverbPreset.entries.forEach { p ->
                    FilterChip(
                        selected = params.reverbPreset == p,
                        onClick = { viewModel.setReverb(p) },
                        label = { Text(p.displayName) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Wet mix - %d%%".format((params.reverbWet * 100f).toInt()),
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = params.reverbWet,
                onValueChange = viewModel::setReverbWet,
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = GoldAccent, activeTrackColor = GoldAccent)
            )
        }

        Spacer(Modifier.height(12.dp))

        SettingsCard {
            Text("Stereo Imaging", color = GoldAccent, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Wide expands the stereo field; 3D Immersive adds a Haas delay for headphone depth.",
                color = Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidenerMode.entries.forEach { m ->
                    FilterChip(
                        selected = params.widenerMode == m,
                        onClick = { viewModel.setWidener(m) },
                        label = { Text(m.displayName) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Mono (combine L+R)", color = Color.White, modifier = Modifier.weight(1f))
                Switch(
                    checked = params.mono,
                    onCheckedChange = viewModel::setMono,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = GoldAccent,
                        checkedThumbColor = Color.White
                    )
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        SettingsCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Visualizer", color = GoldAccent,
                        style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Pulsing starfield synced to playback.",
                        color = Color.White.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Switch(
                    checked = params.visualizerEnabled,
                    onCheckedChange = viewModel::setVisualizer,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = GoldAccent,
                        checkedThumbColor = Color.White
                    )
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            "Starman Sound - personal build",
            color = Color.White.copy(alpha = 0.4f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(NebulaSurface.copy(alpha = 0.7f))
            .padding(16.dp)
    ) {
        Column { content() }
    }
}
