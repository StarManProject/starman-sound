package com.starman.sound.audio.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Radix-2 in-place Cooley-Tukey FFT with a precomputed Hann window and
 * bit-reversal table. [size] must be a power of two.
 *
 * The visualizer only needs magnitudes, so [magnitudeSpectrum] returns a
 * length-[size]/2 array of bin magnitudes after windowing.
 */
class Fft(private val size: Int) {
    init { require(size > 0 && (size and (size - 1)) == 0) { "size must be power of 2" } }

    private val bitsLog2 = Integer.numberOfTrailingZeros(size)
    private val cosTable = DoubleArray(size / 2)
    private val sinTable = DoubleArray(size / 2)
    private val hann = DoubleArray(size)
    private val reverse = IntArray(size)

    private val re = DoubleArray(size)
    private val im = DoubleArray(size)
    private val mag = FloatArray(size / 2)

    init {
        for (i in 0 until size / 2) {
            cosTable[i] = cos(-2.0 * PI * i / size)
            sinTable[i] = sin(-2.0 * PI * i / size)
        }
        for (i in 0 until size) hann[i] = 0.5 - 0.5 * cos(2.0 * PI * i / (size - 1))
        for (i in 0 until size) {
            var j = 0
            var k = i
            for (b in 0 until bitsLog2) {
                j = (j shl 1) or (k and 1)
                k = k shr 1
            }
            reverse[i] = j
        }
    }

    /** Compute magnitudes for the given window of real samples. Returns a shared array. */
    fun magnitudeSpectrum(samples: FloatArray, offset: Int = 0): FloatArray {
        for (i in 0 until size) {
            val src = samples[offset + i].toDouble() * hann[i]
            re[reverse[i]] = src
            im[reverse[i]] = 0.0
        }
        var len = 2
        while (len <= size) {
            val half = len shr 1
            val step = size / len
            var i = 0
            while (i < size) {
                var k = 0
                for (j in i until i + half) {
                    val tre = cosTable[k] * re[j + half] - sinTable[k] * im[j + half]
                    val tim = sinTable[k] * re[j + half] + cosTable[k] * im[j + half]
                    re[j + half] = re[j] - tre
                    im[j + half] = im[j] - tim
                    re[j] = re[j] + tre
                    im[j] = im[j] + tim
                    k += step
                }
                i += len
            }
            len = len shl 1
        }
        for (i in 0 until size / 2) {
            mag[i] = sqrt(re[i] * re[i] + im[i] * im[i]).toFloat() / size
        }
        return mag
    }
}
