package com.starman.sound.audio.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh

/**
 * Direct-form-1 biquad filter. Coefficients computed via the RBJ Audio EQ Cookbook.
 * Per-channel state is held in [BiquadState]. One [Biquad] coefficient set can drive
 * many channels.
 */
class Biquad {
    var b0 = 1.0; private set
    var b1 = 0.0; private set
    var b2 = 0.0; private set
    var a1 = 0.0; private set
    var a2 = 0.0; private set

    fun setPeaking(sampleRate: Int, freq: Double, q: Double, gainDb: Double) {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq / sampleRate
        val cosw0 = cos(w0)
        val alpha = sin(w0) / (2.0 * q)

        val b0n = 1.0 + alpha * a
        val b1n = -2.0 * cosw0
        val b2n = 1.0 - alpha * a
        val a0 = 1.0 + alpha / a
        val a1n = -2.0 * cosw0
        val a2n = 1.0 - alpha / a

        b0 = b0n / a0; b1 = b1n / a0; b2 = b2n / a0
        a1 = a1n / a0; a2 = a2n / a0
    }

    fun setLowShelf(sampleRate: Int, freq: Double, slope: Double, gainDb: Double) {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freq / sampleRate
        val cosw0 = cos(w0)
        val sinw0 = sin(w0)
        val alpha = sinw0 / 2.0 *
            kotlin.math.sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
        val twoSqrtAalpha = 2.0 * kotlin.math.sqrt(a) * alpha

        val b0n = a * ((a + 1) - (a - 1) * cosw0 + twoSqrtAalpha)
        val b1n = 2 * a * ((a - 1) - (a + 1) * cosw0)
        val b2n = a * ((a + 1) - (a - 1) * cosw0 - twoSqrtAalpha)
        val a0 = (a + 1) + (a - 1) * cosw0 + twoSqrtAalpha
        val a1n = -2 * ((a - 1) + (a + 1) * cosw0)
        val a2n = (a + 1) + (a - 1) * cosw0 - twoSqrtAalpha

        b0 = b0n / a0; b1 = b1n / a0; b2 = b2n / a0
        a1 = a1n / a0; a2 = a2n / a0
    }

    fun setIdentity() { b0 = 1.0; b1 = 0.0; b2 = 0.0; a1 = 0.0; a2 = 0.0 }
}

/** Per-channel state for a [Biquad]. Direct-form 1. */
class BiquadState {
    private var x1 = 0.0
    private var x2 = 0.0
    private var y1 = 0.0
    private var y2 = 0.0

    fun reset() { x1 = 0.0; x2 = 0.0; y1 = 0.0; y2 = 0.0 }

    fun process(b: Biquad, input: Float): Float {
        val x0 = input.toDouble()
        val y0 = b.b0 * x0 + b.b1 * x1 + b.b2 * x2 - b.a1 * y1 - b.a2 * y2
        x2 = x1; x1 = x0
        y2 = y1; y1 = y0
        return y0.toFloat()
    }
}
