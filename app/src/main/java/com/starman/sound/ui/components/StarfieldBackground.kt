package com.starman.sound.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.starman.sound.ui.theme.NebulaPurple
import com.starman.sound.ui.theme.NebulaTeal
import com.starman.sound.ui.theme.SpaceBlue
import com.starman.sound.ui.theme.StarFieldBackgroundColors
import com.starman.sound.ui.theme.StarWhite
import kotlin.math.sin
import kotlin.random.Random

private data class IdleStar(
    val x: Float,
    val y: Float,
    val baseRadius: Float,
    val phase: Float,
    val frequency: Float,
    val tint: Color
)

@Composable
fun StarfieldBackground(
    modifier: Modifier = Modifier,
    starCount: Int = 220,
    intensity: Float = 1f
) {
    val random = remember { Random(0xCAFEBABEL) }
    val stars = remember(starCount) {
        List(starCount) {
            IdleStar(
                x = random.nextFloat(),
                y = random.nextFloat(),
                baseRadius = 0.4f + random.nextFloat() * 1.6f,
                phase = random.nextFloat() * (2f * Math.PI.toFloat()),
                frequency = 0.5f + random.nextFloat() * 2.5f,
                tint = when (random.nextInt(8)) {
                    0 -> NebulaPurple
                    1 -> NebulaTeal
                    else -> StarWhite
                }
            )
        }
    }

    var elapsed by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) elapsed += (now - last) / 1_000_000_000f
                last = now
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colors = StarFieldBackgroundColors,
                startY = 0f,
                endY = h
            ),
            size = Size(w, h)
        )

        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    NebulaPurple.copy(alpha = 0.18f),
                    SpaceBlue.copy(alpha = 0f)
                ),
                center = Offset(w * 0.25f, h * 0.30f),
                radius = w * 0.7f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    NebulaTeal.copy(alpha = 0.12f),
                    SpaceBlue.copy(alpha = 0f)
                ),
                center = Offset(w * 0.80f, h * 0.75f),
                radius = w * 0.6f
            )
        )

        for (s in stars) {
            val twinkle = 0.55f + 0.45f * sin(elapsed * s.frequency + s.phase)
            val r = s.baseRadius * (0.85f + 0.15f * twinkle) * intensity
            val alpha = (0.35f + 0.65f * twinkle).coerceIn(0f, 1f)
            drawCircle(
                color = s.tint.copy(alpha = alpha),
                radius = r,
                center = Offset(s.x * w, s.y * h)
            )
        }
    }
}
