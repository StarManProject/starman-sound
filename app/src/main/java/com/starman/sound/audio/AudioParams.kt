package com.starman.sound.audio

/** Snapshot of all live DSP parameters consumed by the audio thread. Immutable; swapped atomically. */
data class AudioParams(
    val eqBandsDb: FloatArray = FloatArray(EQ_BAND_COUNT),
    val eqPreampDb: Float = 0f,
    val bassBoostDb: Float = 0f,
    val reverbPreset: ReverbPreset = ReverbPreset.OFF,
    val reverbWet: Float = 0.25f,
    val widenerMode: WidenerMode = WidenerMode.OFF,
    val mono: Boolean = false,
    val masterGain: Float = 1.0f,
    val visualizerEnabled: Boolean = true
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AudioParams) return false
        return eqBandsDb.contentEquals(other.eqBandsDb) &&
            eqPreampDb == other.eqPreampDb &&
            bassBoostDb == other.bassBoostDb &&
            reverbPreset == other.reverbPreset &&
            reverbWet == other.reverbWet &&
            widenerMode == other.widenerMode &&
            mono == other.mono &&
            masterGain == other.masterGain &&
            visualizerEnabled == other.visualizerEnabled
    }

    override fun hashCode(): Int {
        var result = eqBandsDb.contentHashCode()
        result = 31 * result + eqPreampDb.hashCode()
        result = 31 * result + bassBoostDb.hashCode()
        result = 31 * result + reverbPreset.hashCode()
        result = 31 * result + reverbWet.hashCode()
        result = 31 * result + widenerMode.hashCode()
        result = 31 * result + mono.hashCode()
        result = 31 * result + masterGain.hashCode()
        result = 31 * result + visualizerEnabled.hashCode()
        return result
    }

    companion object {
        const val EQ_BAND_COUNT = 12
        val EQ_CENTER_FREQS = floatArrayOf(
            32f, 64f, 125f, 250f, 500f, 1000f,
            2000f, 4000f, 6300f, 8000f, 12500f, 16000f
        )
        val EQ_BAND_LABELS = arrayOf(
            "32", "64", "125", "250", "500", "1k",
            "2k", "4k", "6.3k", "8k", "12.5k", "16k"
        )
    }
}

enum class ReverbPreset(
    val roomSize: Float,
    val damping: Float,
    val displayName: String
) {
    OFF(0f, 0f, "Off"),
    ROOM(0.55f, 0.55f, "Room"),
    HALL(0.78f, 0.30f, "Hall"),
    CATHEDRAL(0.92f, 0.20f, "Cathedral");
}

enum class WidenerMode(val displayName: String) {
    OFF("Off"),
    WIDE("Wide"),
    IMMERSIVE("3D Immersive");
}

object EqPresets {
    val Flat = FloatArray(AudioParams.EQ_BAND_COUNT) { 0f }
    val BassBoost = floatArrayOf(6f, 5.5f, 5f, 4f, 2.5f, 1f, 0f, 0f, 0f, 0f, 0f, 0f)
    val Vocal = floatArrayOf(-2f, -2f, -1f, 0f, 1f, 3f, 4.5f, 4f, 2.5f, 1f, 0f, -1f)
    val Rock = floatArrayOf(5f, 4.5f, 3.5f, 2f, -1f, -1.5f, 0f, 2f, 3.5f, 4f, 4.5f, 5f)
    val Electronic = floatArrayOf(5f, 4f, 2f, 0f, -1f, -1.5f, 0f, 1f, 2f, 3.5f, 5f, 5.5f)

    val all = listOf(
        "Flat" to Flat,
        "Bass Boost" to BassBoost,
        "Vocal" to Vocal,
        "Rock" to Rock,
        "Electronic" to Electronic
    )
}
