package com.starman.sound.ui.screens.equalizer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.starman.sound.audio.AudioParams
import com.starman.sound.audio.EqPresets
import com.starman.sound.settings.AudioSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    private val settings: AudioSettings
) : ViewModel() {

    val params: StateFlow<AudioParams> =
        settings.flow.stateIn(viewModelScope, SharingStarted.Eagerly, AudioParams())

    val presets = EqPresets.all

    fun setBand(index: Int, db: Float) {
        viewModelScope.launch { settings.setBand(index, db.coerceIn(-12f, 12f)) }
    }

    fun setPreamp(db: Float) { viewModelScope.launch { settings.setPreamp(db.coerceIn(-6f, 6f)) } }

    fun applyPreset(values: FloatArray) {
        viewModelScope.launch { settings.setAllBands(values) }
    }

    fun reset() { viewModelScope.launch { settings.setAllBands(EqPresets.Flat) } }
}
