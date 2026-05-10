package com.starman.sound.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.UnhandledAudioFormatException
import androidx.media3.common.audio.BaseAudioProcessor
import com.starman.sound.audio.dsp.Biquad
import com.starman.sound.audio.dsp.BiquadState
import com.starman.sound.audio.dsp.Fft
import com.starman.sound.audio.dsp.Limiter
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.PI
import kotlin.math.sin

/**
 * Single Media3 [AudioProcessor] that runs the entire Starman Sound DSP chain in one pass:
 * 16-bit input -> float -> [12-band biquad EQ] -> bass low-shelf -> Freeverb -> M/S widener
 * -> master gain -> brick-wall limiter -> FFT tap -> 16-bit output.
 *
 * Parameters can be updated from any thread via [setParams]; the audio thread reads the
 * latest snapshot via the [AtomicReference]. Reconfigures filter coefficients lazily whenever
 * the param snapshot changes.
 */
class StarmanAudioProcessor : BaseAudioProcessor() {

    private val paramsRef = AtomicReference(AudioParams())
    private var lastAppliedParams: AudioParams = AudioParams()

    private var sampleRate = 44100
    private var channelCount = 2

    private val biquads = Array(AudioParams.EQ_BAND_COUNT) { Biquad() }
    private val biquadStateL = Array(AudioParams.EQ_BAND_COUNT) { BiquadState() }
    private val biquadStateR = Array(AudioParams.EQ_BAND_COUNT) { BiquadState() }
    private val bassShelf = Biquad()
    private val bassStateL = BiquadState()
    private val bassStateR = BiquadState()

    private var preampLinear = 1f
    private var masterGainLinear = 1f

    private var reverb: Freeverb = Freeverb(44100)
    private var widener: Widener = Widener(44100)
    private var limiter: Limiter = Limiter(44100)

    private val fftSize = 1024
    private val fft = Fft(fftSize)
    private val fftRingL = FloatArray(fftSize)
    private val fftRingR = FloatArray(fftSize)
    private var fftWriteIdx = 0
    private var fftSamplesSinceLast = 0
    private val fftWindowSamples = (44100 * 0.020).toInt()

    private val _fftMagnitudes = MutableStateFlow(FloatArray(fftSize / 2))
    val fftMagnitudes: StateFlow<FloatArray> = _fftMagnitudes

    private val limOut = FloatArray(2)

    fun setParams(params: AudioParams) { paramsRef.set(params) }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        if (inputAudioFormat.channelCount != 1 && inputAudioFormat.channelCount != 2) {
            throw UnhandledAudioFormatException(inputAudioFormat)
        }
        sampleRate = inputAudioFormat.sampleRate
        channelCount = inputAudioFormat.channelCount

        reverb = Freeverb(sampleRate)
        widener = Widener(sampleRate)
        limiter = Limiter(sampleRate)

        rebuildAll(force = true)
        return AudioFormat(sampleRate, /* channelCount = */ 2, C.ENCODING_PCM_16BIT)
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val params = paramsRef.get()
        if (params != lastAppliedParams) rebuildAll(force = false)

        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val bytesPerInputFrame = 2 * channelCount
        val frames = remaining / bytesPerInputFrame
        val output = replaceOutputBuffer(frames * 4)

        val inLE = inputBuffer.order(java.nio.ByteOrder.LITTLE_ENDIAN)
        val outLE = output.order(java.nio.ByteOrder.LITTLE_ENDIAN)

        repeat(frames) {
            var l: Float
            var r: Float
            if (channelCount == 2) {
                l = inLE.short.toFloat() / 32768f
                r = inLE.short.toFloat() / 32768f
            } else {
                val s = inLE.short.toFloat() / 32768f
                l = s; r = s
            }

            l *= preampLinear; r *= preampLinear

            for (i in 0 until AudioParams.EQ_BAND_COUNT) {
                l = biquadStateL[i].process(biquads[i], l)
                r = biquadStateR[i].process(biquads[i], r)
            }

            l = bassStateL.process(bassShelf, l)
            r = bassStateR.process(bassShelf, r)

            if (params.reverbPreset != ReverbPreset.OFF) {
                val out = reverb.processFrame(l, r)
                l = out[0]; r = out[1]
            }

            if (params.mono) {
                val m = (l + r) * 0.5f
                l = m; r = m
            } else if (params.widenerMode != WidenerMode.OFF) {
                val out = widener.processFrame(l, r)
                l = out[0]; r = out[1]
            }

            l *= masterGainLinear
            r *= masterGainLinear

            limiter.processInto(l, r, limOut)
            l = limOut[0]; r = limOut[1]

            if (params.visualizerEnabled) {
                fftRingL[fftWriteIdx] = l
                fftRingR[fftWriteIdx] = r
                fftWriteIdx = (fftWriteIdx + 1) % fftSize
                fftSamplesSinceLast++
                if (fftSamplesSinceLast >= fftWindowSamples) {
                    fftSamplesSinceLast = 0
                    publishFft()
                }
            }

            outLE.putShort((l.coerceIn(-1f, 1f) * 32767f).toInt().toShort())
            outLE.putShort((r.coerceIn(-1f, 1f) * 32767f).toInt().toShort())
        }

        output.flip()
    }

    override fun onFlush() {
        for (s in biquadStateL) s.reset()
        for (s in biquadStateR) s.reset()
        bassStateL.reset(); bassStateR.reset()
        reverb.reset()
        widener.reset()
        limiter.reset()
        fftRingL.fill(0f); fftRingR.fill(0f)
        fftWriteIdx = 0; fftSamplesSinceLast = 0
    }

    override fun onReset() = onFlush()

    private fun rebuildAll(force: Boolean) {
        val p = paramsRef.get()
        if (!force && p == lastAppliedParams) return
        lastAppliedParams = p

        for (i in 0 until AudioParams.EQ_BAND_COUNT) {
            val gain = (p.eqBandsDb[i]).coerceIn(-12f, 12f).toDouble()
            val freq = AudioParams.EQ_CENTER_FREQS[i].toDouble().coerceAtMost(sampleRate / 2.2)
            biquads[i].setPeaking(sampleRate, freq, q = 1.4, gainDb = gain)
        }

        val bassDb = p.bassBoostDb.coerceIn(0f, 15f).toDouble()
        if (bassDb > 0.01) bassShelf.setLowShelf(sampleRate, freq = 120.0, slope = 0.7, gainDb = bassDb)
        else bassShelf.setIdentity()

        preampLinear = Math.pow(10.0, p.eqPreampDb.toDouble() / 20.0).toFloat()
        masterGainLinear = p.masterGain.coerceIn(0.5f, 1.5f)

        reverb.configure(p.reverbPreset, p.reverbWet)
        widener.configure(p.widenerMode)
    }

    private fun publishFft() {
        val mags = fft.magnitudeSpectrum(buildContiguous())
        _fftMagnitudes.value = mags.copyOf()
    }

    private val contiguous = FloatArray(fftSize)
    private fun buildContiguous(): FloatArray {
        val start = fftWriteIdx
        for (i in 0 until fftSize) {
            val idx = (start + i) % fftSize
            contiguous[i] = (fftRingL[idx] + fftRingR[idx]) * 0.5f
        }
        return contiguous
    }
}

/**
 * Stripped Freeverb (Schroeder reverberator): 8 lowpass-feedback comb filters
 * per channel in parallel + 4 allpass filters in series. Stereo decorrelation via
 * different-length combs/allpasses on each channel.
 */
private class Freeverb(private val sampleRate: Int) {

    private val combL: Array<LBCF>
    private val combR: Array<LBCF>
    private val allL: Array<Allpass>
    private val allR: Array<Allpass>
    private var roomSize = 0.5f
    private var damping = 0.5f
    private var wet = 0.25f
    private val tmp = FloatArray(2)

    init {
        val scale = sampleRate / 44100.0
        val combTunings = intArrayOf(1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617)
        val combOffset = 23
        val allTunings = intArrayOf(556, 441, 341, 225)
        val allOffset = 23

        combL = Array(combTunings.size) { LBCF((combTunings[it] * scale).toInt()) }
        combR = Array(combTunings.size) { LBCF(((combTunings[it] + combOffset) * scale).toInt()) }
        allL = Array(allTunings.size) { Allpass((allTunings[it] * scale).toInt()) }
        allR = Array(allTunings.size) { Allpass(((allTunings[it] + allOffset) * scale).toInt()) }
    }

    fun configure(preset: ReverbPreset, wetAmount: Float) {
        roomSize = 0.7f * preset.roomSize + 0.28f
        damping = preset.damping
        wet = if (preset == ReverbPreset.OFF) 0f else wetAmount.coerceIn(0f, 1f)
        for (c in combL) c.configure(roomSize, damping)
        for (c in combR) c.configure(roomSize, damping)
        for (a in allL) a.feedback = 0.5f
        for (a in allR) a.feedback = 0.5f
    }

    fun reset() {
        for (c in combL) c.reset()
        for (c in combR) c.reset()
        for (a in allL) a.reset()
        for (a in allR) a.reset()
    }

    fun processFrame(inL: Float, inR: Float): FloatArray {
        if (wet < 0.001f) { tmp[0] = inL; tmp[1] = inR; return tmp }
        val mono = (inL + inR) * 0.5f * 0.015f
        var l = 0f; var r = 0f
        for (c in combL) l += c.process(mono)
        for (c in combR) r += c.process(mono)
        for (a in allL) l = a.process(l)
        for (a in allR) r = a.process(r)
        val dry = 1f - 0.4f * wet
        tmp[0] = inL * dry + l * wet
        tmp[1] = inR * dry + r * wet
        return tmp
    }

    private class LBCF(size: Int) {
        private val buf = FloatArray(size)
        private var idx = 0
        private var lp = 0f
        private var feedback = 0.5f
        private var damp1 = 0.5f
        private var damp2 = 0.5f

        fun configure(roomSize: Float, damping: Float) {
            feedback = roomSize
            damp1 = damping
            damp2 = 1f - damping
        }

        fun reset() { buf.fill(0f); lp = 0f; idx = 0 }

        fun process(input: Float): Float {
            val out = buf[idx]
            lp = out * damp2 + lp * damp1
            buf[idx] = input + lp * feedback
            idx = if (idx + 1 >= buf.size) 0 else idx + 1
            return out
        }
    }

    private class Allpass(size: Int) {
        private val buf = FloatArray(size)
        private var idx = 0
        var feedback = 0.5f

        fun reset() { buf.fill(0f); idx = 0 }

        fun process(input: Float): Float {
            val bufout = buf[idx]
            val out = -input + bufout
            buf[idx] = input + bufout * feedback
            idx = if (idx + 1 >= buf.size) 0 else idx + 1
            return out
        }
    }
}

/** M/S widener with optional Haas delay on the side channel for headphone "3D" feel. */
private class Widener(sampleRate: Int) {
    private val maxDelay = (sampleRate * 0.025).toInt()
    private val delayBuf = FloatArray(maxDelay)
    private var writeIdx = 0
    private var sideGain = 1f
    private var haasSamples = 0
    private val tmp = FloatArray(2)

    fun configure(mode: WidenerMode) {
        when (mode) {
            WidenerMode.OFF -> { sideGain = 1f; haasSamples = 0 }
            WidenerMode.WIDE -> { sideGain = 1.6f; haasSamples = 0 }
            WidenerMode.IMMERSIVE -> { sideGain = 1.9f; haasSamples = (delayBuf.size * 0.48).toInt() }
        }
    }

    fun reset() { delayBuf.fill(0f); writeIdx = 0 }

    fun processFrame(inL: Float, inR: Float): FloatArray {
        val mid = (inL + inR) * 0.5f
        var side = (inL - inR) * 0.5f * sideGain
        if (haasSamples > 0) {
            delayBuf[writeIdx] = side
            val readIdx = (writeIdx - haasSamples + delayBuf.size) % delayBuf.size
            side = delayBuf[readIdx]
            writeIdx = (writeIdx + 1) % delayBuf.size
        }
        tmp[0] = mid + side
        tmp[1] = mid - side
        return tmp
    }
}
