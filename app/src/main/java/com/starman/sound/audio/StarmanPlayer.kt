package com.starman.sound.audio

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.MediaCodecAudioRenderer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import com.starman.sound.library.models.Track
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Wraps an [ExoPlayer] configured with the Starman DSP chain. Single instance shared
 * between the [MediaPlaybackService] and ViewModels, exposing UI-friendly state flows.
 */
@Singleton
class StarmanPlayer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val processor: StarmanAudioProcessor = StarmanAudioProcessor()

    val exoPlayer: ExoPlayer

    private val scope = CoroutineScope(Dispatchers.Main)

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state

    init {
        val starmanProcessor = processor
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): androidx.media3.exoplayer.audio.AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setAudioProcessors(arrayOf<AudioProcessor>(starmanProcessor))
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .build()
            }
        }.setEnableDecoderFallback(true)

        exoPlayer = ExoPlayer.Builder(context, renderersFactory)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .setSeekParameters(SeekParameters.EXACT)
            .build()

        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                _state.value = _state.value.copy(
                    currentMediaId = mediaItem?.mediaId,
                    durationMs = exoPlayer.duration.coerceAtLeast(0L),
                    title = mediaItem?.mediaMetadata?.title?.toString(),
                    artist = mediaItem?.mediaMetadata?.artist?.toString(),
                    album = mediaItem?.mediaMetadata?.albumTitle?.toString(),
                    artworkUri = mediaItem?.mediaMetadata?.artworkUri?.toString()
                )
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                _state.value = _state.value.copy(
                    durationMs = exoPlayer.duration.coerceAtLeast(0L),
                    isReady = playbackState == Player.STATE_READY
                )
            }
        })

        scope.launch {
            while (true) {
                kotlinx.coroutines.delay(50)
                _state.value = _state.value.copy(
                    positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                    bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L),
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                )
            }
        }
    }

    fun applyParams(params: AudioParams) { processor.setParams(params) }

    fun playQueue(tracks: List<Track>, startIndex: Int = 0, startPositionMs: Long = 0) {
        val items = tracks.map { it.toMediaItem() }
        exoPlayer.setMediaItems(items, startIndex, startPositionMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
    }

    fun seekTo(ms: Long) { exoPlayer.seekTo(ms) }
    fun next() { if (exoPlayer.hasNextMediaItem()) exoPlayer.seekToNextMediaItem() }
    fun previous() {
        if (exoPlayer.currentPosition > 3000) exoPlayer.seekTo(0)
        else if (exoPlayer.hasPreviousMediaItem()) exoPlayer.seekToPreviousMediaItem()
    }
    fun setShuffle(on: Boolean) { exoPlayer.shuffleModeEnabled = on }
    fun setRepeatMode(mode: Int) { exoPlayer.repeatMode = mode }
    fun setSpeed(speed: Float) { exoPlayer.playbackParameters = PlaybackParameters(speed) }

    fun release() { exoPlayer.release() }
}

data class PlayerUiState(
    val isPlaying: Boolean = false,
    val isReady: Boolean = false,
    val currentMediaId: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val artworkUri: String? = null,
    val positionMs: Long = 0,
    val bufferedMs: Long = 0,
    val durationMs: Long = 0
)

private fun Track.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id.toString())
    .setUri(uri)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(albumArtUri?.let { android.net.Uri.parse(it) })
            .setIsPlayable(true)
            .build()
    )
    .build()
