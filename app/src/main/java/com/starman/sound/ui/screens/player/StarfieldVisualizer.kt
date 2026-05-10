package com.starman.sound.ui.screens.player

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
import androidx.compose.ui.graphics.Color
import com.starman.sound.ui.theme.GoldAccent
import com.starman.sound.ui.theme.NebulaPink
import com.starman.sound.ui.theme.NebulaPurple
import com.starman.sound.ui.theme.NebulaTeal
import com.starman.sound.ui.theme.StarWhite
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private data class Star(
    var x: Float,
    var y: Float,
    var z: Float,
    val seed: Float,
    val freqBin: Int,
    val baseTint: Color
)

private data class Sparkle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val tint: Color
)

/**
 * Pulsing starfield visualizer driven by live FFT magnitudes. Each star is assigned a
 * frequency bin; bass bins drive a global pulse, mid bins modulate twinkle frequency,
 * treble bins spawn short-lived sparkle particles.
 */
@Composable
fun StarfieldVisualizer(
    fftMagnitudes: FloatArray,
    modifier: Modifier = Modifier,
    starCount: Int = 600,
    intensity: Float = 1.0f
) {
    val rng = remember { Random(0xCAFEFEEDL) }
    val stars = remember(starCount) {
        Array(starCount) {
            val z = 0.05f + rng.nextFloat() * 0.95f
            val tint = when (rng.nextInt(10)) {
                0 -> NebulaPurple
                1 -> NebulaTeal
                2 -> NebulaPink
                3 -> GoldAccent
                else -> StarWhite
            }
            Star(
                x = rng.nextFloat() * 2f - 1f,
                y = rng.nextFloat() * 2f - 1f,
                z = z,
                seed = rng.nextFloat() * 6.283f,
                freqBin = 1 + rng.nextInt(255),
                baseTint = tint
            )
        }
    }

    val sparkles = remember { ArrayDeque<Sparkle>() }

    var frameTime by remember { mutableStateOf(0f) }
    var bassEnergy by remember { mutableStateOf(0f) }
    var midEnergy by remember { mutableStateOf(0f) }
    var trebleEnergy by remember { mutableStateOf(0f) }
    var smoothedBass by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else (now - last) / 1_000_000_000f
                last = now
                frameTime += dt

                val mags = fftMagnitudes
                if (mags.isNotEmpty()) {
                    val n = mags.size
                    var bass = 0f
                    val bassEnd = (n * 0.06f).toInt().coerceAtLeast(8)
                    for (i in 1 until bassEnd) bass += mags[i]
                    bass /= bassEnd

                    var mid = 0f
                    val midStart = bassEnd
                    val midEnd = (n * 0.30f).toInt()
                    for (i in midStart until midEnd) mid += mags[i]
                    mid /= max(1, midEnd - midStart)

                    var treble = 0f
                    val trebStart = midEnd
                    for (i in trebStart until n) treble += mags[i]
                    treble /= max(1, n - trebStart)

                    bassEnergy = bass * 18f
                    midEnergy = mid * 22f
                    trebleEnergy = treble * 25f
                    smoothedBass = smoothedBass * 0.85f + bassEnergy * 0.15f
                }

                val zSpeed = 0.06f + smoothedBass * 0.6f
                for (s in stars) {
                    s.z -= zSpeed * dt
                    if (s.z <= 0.02f) {
                        s.z = 1.0f
                        s.x = rng.nextFloat() * 2f - 1f
                        s.y = rng.nextFloat() * 2f - 1f
                    }
                }

                if (trebleEnergy > 0.6f && sparkles.size < 80) {
                    val toAdd = (trebleEnergy * 6f).toInt().coerceAtMost(8)
                    repeat(toAdd) {
                        val ang = rng.nextFloat() * 6.283f
                        val sp = rng.nextFloat() * 220f + 60f
                        sparkles += Sparkle(
                            x = rng.nextFloat() * 2f - 1f,
                            y = rng.nextFloat() * 2f - 1f,
                            vx = cos(ang) * sp,
                            vy = sin(ang) * sp,
                            life = 0.6f + rng.nextFloat() * 0.4f,
                            tint = listOf(StarWhite, GoldAccent, NebulaTeal, NebulaPink)[rng.nextInt(4)]
                        )
                    }
                }
                val it = sparkles.iterator()
                while (it.hasNext()) {
                    val sp = it.next()
                    sp.life -= dt
                    if (sp.life <= 0f) it.remove()
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val pulse = 1f + smoothedBass * 0.55f * intensity

        for (s in stars) {
            val perspective = 1f / s.z
            val px = cx + s.x * cx * perspective
            val py = cy + s.y * cy * perspective
            if (px < 0f || px > w || py < 0f || py > h) continue

            val mag = if (fftMagnitudes.isNotEmpty()) {
                fftMagnitudes[(s.freqBin % fftMagnitudes.size)]
            } else 0f
            val twinkle = 0.65f + 0.35f * sin(frameTime * (1.5f + midEnergy * 4f) + s.seed)

            val baseRadius = (0.6f + (1f - s.z) * 2.6f) * pulse
            val freqBoost = 1f + mag * 14f
            val r = baseRadius * twinkle * freqBoost

            val alpha = (0.35f + 0.55f * twinkle + mag * 4f).coerceIn(0f, 1f)
            drawCircle(
                color = s.baseTint.copy(alpha = alpha),
                radius = r * intensity,
                center = Offset(px, py)
            )
            if (smoothedBass > 0.4f && (1f - s.z) > 0.55f) {
                drawCircle(
                    color = NebulaPurple.copy(alpha = 0.18f * smoothedBass),
                    radius = r * 4.5f,
                    center = Offset(px, py)
                )
            }
        }

        for (sp in sparkles) {
            val a = (sp.life * 1.6f).coerceIn(0f, 1f)
            sp.x += sp.vx * 0.0006f
            sp.y += sp.vy * 0.0006f
            val px = cx + sp.x * cx
            val py = cy + sp.y * cy
            drawCircle(
                color = sp.tint.copy(alpha = a),
                radius = 1.4f + a * 1.6f,
                center = Offset(px, py)
            )
        }
    }
}
