package com.starman.sound.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.starman.sound.audio.AudioParams
import com.starman.sound.audio.ReverbPreset
import com.starman.sound.audio.WidenerMode
import com.starman.sound.settings.AudioSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: AudioSettings
) : ViewModel() {

    val params: StateFlow<AudioParams> =
        settings.flow.stateIn(viewModelScope, SharingStarted.Eagerly, AudioParams())

    fun setGain(g: Float) { viewModelScope.launch { settings.setGain(g.coerceIn(0.5f, 1.5f)) } }
    fun setBass(db: Float) { viewModelScope.launch { settings.setBass(db.coerceIn(0f, 15f)) } }
    fun setReverb(p: ReverbPreset) { viewModelScope.launch { settings.setReverbPreset(p) } }
    fun setReverbWet(v: Float) { viewModelScope.launch { settings.setReverbWet(v.coerceIn(0f, 1f)) } }
    fun setWidener(m: WidenerMode) { viewModelScope.launch { settings.setWidener(m) } }
    fun setMono(b: Boolean) { viewModelScope.launch { settings.setMono(b) } }
    fun setVisualizer(b: Boolean) { viewModelScope.launch { settings.setVisualizer(b) } }
}
