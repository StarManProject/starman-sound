package com.starman.sound.ui.screens.equalizer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import com.starman.sound.audio.AudioParams
import com.starman.sound.ui.components.BandSlider
import com.starman.sound.ui.theme.GoldAccent
import com.starman.sound.ui.theme.NebulaSurface

@Composable
fun EqualizerScreen(viewModel: EqualizerViewModel = hiltViewModel()) {
    val params by viewModel.params.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(16.dp)
    ) {
        Text(
            "12-Band Equalizer",
            style = MaterialTheme.typography.displayMedium,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(viewModel.presets) { (name, values) ->
                AssistChip(
                    onClick = { viewModel.applyPreset(values) },
                    label = { Text(name) }
                )
            }
            item {
                AssistChip(
                    onClick = { viewModel.reset() },
                    label = { Text("Reset") }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(NebulaSurface.copy(alpha = 0.6f))
                .padding(horizontal = 4.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until AudioParams.EQ_BAND_COUNT) {
                    BandSlider(
                        label = AudioParams.EQ_BAND_LABELS[i],
                        valueDb = params.eqBandsDb.getOrElse(i) { 0f },
                        onChange = { viewModel.setBand(i, it) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            "Pre-amp: %+.1f dB".format(params.eqPreampDb),
            color = GoldAccent,
            style = MaterialTheme.typography.titleMedium
        )
        Slider(
            value = params.eqPreampDb,
            onValueChange = { viewModel.setPreamp(it) },
            valueRange = -6f..6f,
            steps = 23,
            colors = SliderDefaults.colors(
                thumbColor = GoldAccent,
                activeTrackColor = GoldAccent
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            "Drag the sliders to shape your sound. Tap a preset to start.",
            color = Color.White.copy(alpha = 0.6f),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
