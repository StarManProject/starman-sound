package com.starman.sound.audio.dsp

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max

/**
 * Look-ahead brick-wall limiter. Samples enter a delay line equal to [lookaheadSamples]
 * long; we scan that window for the loudest peak, smooth it via attack/release envelope,
 * then divide all delayed samples by that gain so nothing exceeds [ceilingLinear].
 *
 * Stereo-linked: peak across both channels drives a shared gain so the stereo image stays put.
 */
class Limiter(
    sampleRate: Int,
    private val lookaheadSamples: Int = (sampleRate * 0.004).toInt().coerceAtLeast(8),
    attackMs: Double = 1.0,
    releaseMs: Double = 80.0,
    ceilingDb: Double = -0.3
) {
    private val ceilingLinear = Math.pow(10.0, ceilingDb / 20.0)
    private val attack = exp(-1.0 / (attackMs * 0.001 * sampleRate))
    private val release = exp(-1.0 / (releaseMs * 0.001 * sampleRate))

    private val delayL = FloatArray(lookaheadSamples)
    private val delayR = FloatArray(lookaheadSamples)
    private var writeIdx = 0
    private var envelope = 1.0

    fun reset() {
        delayL.fill(0f); delayR.fill(0f)
        writeIdx = 0
        envelope = 1.0
    }

    /** Process a single stereo sample; mutates the inputs in place via the return pair. */
    fun process(inL: Float, inR: Float): FloatArray {
        val peak = max(abs(inL.toDouble()), abs(inR.toDouble()))
        val target = if (peak > ceilingLinear) ceilingLinear / peak else 1.0
        envelope = if (target < envelope) {
            attack * envelope + (1.0 - attack) * target
        } else {
            release * envelope + (1.0 - release) * target
        }

        val outL = delayL[writeIdx]
        val outR = delayR[writeIdx]
        delayL[writeIdx] = inL
        delayR[writeIdx] = inR
        writeIdx = (writeIdx + 1) % lookaheadSamples

        return floatArrayOf(
            (outL * envelope).toFloat(),
            (outR * envelope).toFloat()
        )
    }

    /** Avoids allocation when caller wants both samples written into provided slots. */
    fun processInto(inL: Float, inR: Float, out: FloatArray) {
        val peak = max(abs(inL.toDouble()), abs(inR.toDouble()))
        val target = if (peak > ceilingLinear) ceilingLinear / peak else 1.0
        envelope = if (target < envelope) {
            attack * envelope + (1.0 - attack) * target
        } else {
            release * envelope + (1.0 - release) * target
        }

        val outL = delayL[writeIdx]
        val outR = delayR[writeIdx]
        delayL[writeIdx] = inL
        delayR[writeIdx] = inR
        writeIdx = (writeIdx + 1) % lookaheadSamples

        out[0] = (outL * envelope).toFloat()
        out[1] = (outR * envelope).toFloat()
    }
}
