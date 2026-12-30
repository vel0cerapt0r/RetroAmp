package com.retroamp

import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

@UnstableApi
class PlaybackService : MediaSessionService() {
    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private val balanceProcessor = StereoBalanceAudioProcessor()
    private val equalizerProcessor = TenBandEqualizerAudioProcessor()

    override fun onCreate() {
        super.onCreate()
        val renderersFactory = RetroAmpRenderersFactory(this, balanceProcessor, equalizerProcessor)
        val playbackPlayer = ExoPlayer.Builder(this, renderersFactory).build()
        player = playbackPlayer
        mediaSession = MediaSession.Builder(this, playbackPlayer).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        super.onDestroy()
    }
}
