package com.starman.sound.audio

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.starman.sound.MainActivity
import com.starman.sound.settings.AudioSettings
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground media session service: keeps playback alive when the activity is gone and
 * exposes the session for the system notification, lockscreen, Bluetooth, and Wear.
 */
@AndroidEntryPoint
class MediaPlaybackService : MediaSessionService() {

    @Inject lateinit var player: StarmanPlayer
    @Inject lateinit var audioSettings: AudioSettings

    private var session: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()

        val activityIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, activityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        session = MediaSession.Builder(this, player.exoPlayer)
            .setSessionActivity(pendingIntent)
            .build()

        scope.launch {
            audioSettings.flow.collectLatest { params -> player.applyParams(params) }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.exoPlayer.isPlaying) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        session?.run { release(); session = null }
        super.onDestroy()
    }
}
