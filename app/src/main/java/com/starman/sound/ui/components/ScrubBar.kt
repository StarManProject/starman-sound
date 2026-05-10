package com.starman.sound.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import com.starman.sound.ui.theme.GoldAccent
import com.starman.sound.ui.theme.NebulaSurfaceVariant
import com.starman.sound.ui.theme.NebulaTeal
import kotlin.math.roundToInt

/**
 * Accurate scrub bar: live-updates the displayed position as the user drags but only
 * fires [onSeek] once on release. The provided [positionMs] is ignored while a drag is
 * in progress so the thumb doesn't jitter from poll updates.
 */
@Composable
fun ScrubBar(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragging by remember { mutableStateOf(false) }
    var dragMs by remember { mutableStateOf(0L) }
    val effectiveMs = if (dragging) dragMs else positionMs
    val safeDuration = durationMs.coerceAtLeast(1L)

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            dragging = true
                            dragMs = ((offset.x / size.width) * safeDuration)
                                .toLong().coerceIn(0L, safeDuration)
                        },
                        onHorizontalDrag = { change, _ ->
                            dragMs = ((change.position.x / size.width) * safeDuration)
                                .toLong().coerceIn(0L, safeDuration)
                            change.consume()
                        },
                        onDragEnd = { dragging = false; onSeek(dragMs) },
                        onDragCancel = { dragging = false }
                    )
                }
        ) {
            val w = size.width
            val cy = size.height / 2f
            val trackHeight = 4f
            drawRect(
                color = NebulaSurfaceVariant,
                topLeft = Offset(0f, cy - trackHeight / 2f),
                size = Size(w, trackHeight)
            )
            val bufFrac = (bufferedMs.toFloat() / safeDuration).coerceIn(0f, 1f)
            drawRect(
                color = NebulaTeal.copy(alpha = 0.5f),
                topLeft = Offset(0f, cy - trackHeight / 2f),
                size = Size(w * bufFrac, trackHeight)
            )
            val posFrac = (effectiveMs.toFloat() / safeDuration).coerceIn(0f, 1f)
            drawRect(
                color = GoldAccent,
                topLeft = Offset(0f, cy - trackHeight / 2f),
                size = Size(w * posFrac, trackHeight)
            )
            drawCircle(
                color = GoldAccent,
                radius = if (dragging) 9f else 6f,
                center = Offset(w * posFrac, cy)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                formatTime(effectiveMs),
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                formatTime(durationMs),
                color = Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSec = (ms / 1000).toInt()
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}
