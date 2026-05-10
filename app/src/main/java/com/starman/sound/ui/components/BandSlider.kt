package com.starman.sound.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.starman.sound.ui.theme.GoldAccent
import com.starman.sound.ui.theme.NebulaSurfaceVariant
import com.starman.sound.ui.theme.NebulaTeal

/**
 * Vertical EQ band slider. Range is symmetric around 0 (center). Reports drag updates
 * continuously via [onChange] - parent decides whether to debounce/persist.
 */
@Composable
fun BandSlider(
    label: String,
    valueDb: Float,
    minDb: Float = -12f,
    maxDb: Float = 12f,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayValue = "%+.0f".format(valueDb)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            displayValue,
            style = MaterialTheme.typography.labelSmall,
            color = if (valueDb >= 0f) GoldAccent else NebulaTeal,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .pointerInput(minDb, maxDb) {
                    detectDragGestures(
                        onDrag = { change, _ ->
                            change.consume()
                            val frac = (1f - (change.position.y / size.height)).coerceIn(0f, 1f)
                            onChange(minDb + frac * (maxDb - minDb))
                        }
                    )
                }
                .pointerInput(minDb, maxDb) {
                    detectTapGestures(onTap = { off ->
                        val frac = (1f - (off.y / size.height)).coerceIn(0f, 1f)
                        onChange(minDb + frac * (maxDb - minDb))
                    })
                }
        ) {
            Canvas(modifier = Modifier.fillMaxHeight().width(28.dp).align(Alignment.Center)) {
                val w = size.width
                val centerY = size.height / 2f
                drawRect(
                    color = NebulaSurfaceVariant,
                    topLeft = Offset(w / 2f - 2f, 0f),
                    size = Size(4f, size.height)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.25f),
                    radius = 2f,
                    center = Offset(w / 2f, centerY)
                )
                val frac = ((valueDb - minDb) / (maxDb - minDb)).coerceIn(0f, 1f)
                val knobY = (1f - frac) * size.height
                if (valueDb >= 0f) {
                    drawRect(
                        color = GoldAccent.copy(alpha = 0.45f),
                        topLeft = Offset(w / 2f - 3f, knobY),
                        size = Size(6f, centerY - knobY)
                    )
                } else {
                    drawRect(
                        color = NebulaTeal.copy(alpha = 0.45f),
                        topLeft = Offset(w / 2f - 3f, centerY),
                        size = Size(6f, knobY - centerY)
                    )
                }
                drawCircle(
                    color = if (valueDb >= 0f) GoldAccent else NebulaTeal,
                    radius = 9f,
                    center = Offset(w / 2f, knobY)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f),
            textAlign = TextAlign.Center
        )
    }
}
