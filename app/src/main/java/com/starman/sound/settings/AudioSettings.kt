package com.starman.sound.settings

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.starman.sound.audio.AudioParams
import com.starman.sound.audio.ReverbPreset
import com.starman.sound.audio.WidenerMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "starman_audio")

@Singleton
class AudioSettings @Inject constructor(@ApplicationContext private val context: Context) {

    private object K {
        val EQ_PREAMP = floatPreferencesKey("eq_preamp")
        val EQ_BANDS = (0 until AudioParams.EQ_BAND_COUNT)
            .map { floatPreferencesKey("eq_band_$it") }
        val BASS = floatPreferencesKey("bass_db")
        val REVERB = stringPreferencesKey("reverb_preset")
        val REVERB_WET = floatPreferencesKey("reverb_wet")
        val WIDENER = stringPreferencesKey("widener_mode")
        val MONO = booleanPreferencesKey("mono")
        val GAIN = floatPreferencesKey("master_gain")
        val VIZ = booleanPreferencesKey("visualizer_enabled")
    }

    val flow: Flow<AudioParams> = context.dataStore.data.map { prefs -> prefs.toParams() }

    private fun Preferences.toParams(): AudioParams = AudioParams(
        eqBandsDb = FloatArray(AudioParams.EQ_BAND_COUNT) { i -> this[K.EQ_BANDS[i]] ?: 0f },
        eqPreampDb = this[K.EQ_PREAMP] ?: 0f,
        bassBoostDb = this[K.BASS] ?: 0f,
        reverbPreset = this[K.REVERB]?.let { runCatching { ReverbPreset.valueOf(it) }.getOrNull() }
            ?: ReverbPreset.OFF,
        reverbWet = this[K.REVERB_WET] ?: 0.25f,
        widenerMode = this[K.WIDENER]?.let { runCatching { WidenerMode.valueOf(it) }.getOrNull() }
            ?: WidenerMode.OFF,
        mono = this[K.MONO] ?: false,
        masterGain = this[K.GAIN] ?: 1.0f,
        visualizerEnabled = this[K.VIZ] ?: true
    )

    suspend fun setBand(index: Int, db: Float) {
        context.dataStore.edit { it[K.EQ_BANDS[index]] = db }
    }

    suspend fun setAllBands(db: FloatArray) {
        context.dataStore.edit { p -> for (i in db.indices) p[K.EQ_BANDS[i]] = db[i] }
    }

    suspend fun setPreamp(db: Float) { context.dataStore.edit { it[K.EQ_PREAMP] = db } }
    suspend fun setBass(db: Float) { context.dataStore.edit { it[K.BASS] = db } }
    suspend fun setReverbPreset(preset: ReverbPreset) {
        context.dataStore.edit { it[K.REVERB] = preset.name }
    }
    suspend fun setReverbWet(v: Float) { context.dataStore.edit { it[K.REVERB_WET] = v } }
    suspend fun setWidener(mode: WidenerMode) {
        context.dataStore.edit { it[K.WIDENER] = mode.name }
    }
    suspend fun setMono(b: Boolean) { context.dataStore.edit { it[K.MONO] = b } }
    suspend fun setGain(g: Float) { context.dataStore.edit { it[K.GAIN] = g } }
    suspend fun setVisualizer(b: Boolean) { context.dataStore.edit { it[K.VIZ] = b } }
}
