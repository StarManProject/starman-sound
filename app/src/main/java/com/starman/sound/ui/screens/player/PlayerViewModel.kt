package com.starman.sound.ui.screens.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.starman.sound.audio.AudioParams
import com.starman.sound.audio.PlayerUiState
import com.starman.sound.audio.StarmanPlayer
import com.starman.sound.settings.AudioSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val player: StarmanPlayer,
    audioSettings: AudioSettings
) : ViewModel() {

    val state: StateFlow<PlayerUiState> = player.state

    val params: StateFlow<AudioParams> =
        audioSettings.flow
            .onEach { player.applyParams(it) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, AudioParams())

    val fft: StateFlow<FloatArray> = player.processor.fftMagnitudes

    fun togglePlayPause() = player.togglePlayPause()
    fun seekTo(ms: Long) = player.seekTo(ms)
    fun next() = player.next()
    fun previous() = player.previous()
}
