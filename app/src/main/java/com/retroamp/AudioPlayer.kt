package com.retroamp

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken

class AudioPlayer(
    context: Context,
    private val onStateChanged: () -> Unit = {}
) {
    private var controller: MediaController? = null
    private val pendingActions = PendingControllerActions<MediaController>()
    private val future = MediaController.Builder(
        context,
        SessionToken(context, ComponentName(context, PlaybackService::class.java))
    ).buildAsync()

    init {
        future.addListener({
            runCatching { future.get() }.onSuccess { connected ->
                controller = connected
                connected.addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) = onStateChanged()
                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = onStateChanged()
                    override fun onPlaybackStateChanged(playbackState: Int) = onStateChanged()
                })
                pendingActions.drainInto(connected)
                onStateChanged()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun withController(action: (MediaController) -> Unit) {
        val active = controller
        if (active != null) action(active) else pendingActions.enqueue(action)
    }

    fun play(queue: List<Track>, selected: Track) {
        val startIndex = PlaybackQueueRules.startIndex(queue.map { it.id.toString() }, selected.id.toString())
        val items = queue.map { track ->
            MediaItem.Builder()
                .setMediaId(track.id.toString())
                .setUri(track.uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .build()
                )
                .build()
        }
        withController {
            it.setMediaItems(items, startIndex, 0L)
            it.prepare()
            it.play()
        }
    }

    fun replaceQueue(queue: List<Track>, selected: Track, positionMs: Long, resumePlayback: Boolean) {
        if (queue.isEmpty()) return
        val startIndex = PlaybackQueueRules.startIndex(queue.map { it.id.toString() }, selected.id.toString())
        val items = queue.map { track ->
            MediaItem.Builder()
                .setMediaId(track.id.toString())
                .setUri(track.uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .build()
                )
                .build()
        }
        withController {
            val modes = PlaybackQueueRules.modeSnapshot(
                shuffleEnabled = it.shuffleModeEnabled,
                repeatAll = it.repeatMode == Player.REPEAT_MODE_ALL
            )
            it.setMediaItems(items, startIndex, positionMs.coerceAtLeast(0L))
            it.prepare()
            it.shuffleModeEnabled = modes.shuffleEnabled
            it.repeatMode = if (modes.repeatAll) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
            if (resumePlayback) it.play() else it.pause()
        }
    }

    fun toggle() = withController { if (it.isPlaying) it.pause() else it.play() }

    fun previous() = withController {
        if (it.currentPosition > 3_000L) it.seekTo(0L) else it.seekToPreviousMediaItem()
        it.play()
    }

    fun next() = withController {
        if (it.hasNextMediaItem()) {
            it.seekToNextMediaItem()
            it.play()
        }
    }

    fun resume() = withController { it.play() }

    fun pause() = withController { it.pause() }

    fun stop() = withController {
        it.pause()
        it.seekTo(0L)
    }

    fun clearQueue() = withController { it.clearMediaItems() }

    fun isControllerConnected(): Boolean = controller != null
    fun currentIndex(): Int = controller?.currentMediaItemIndex ?: 0
    fun currentMediaId(): String? = controller?.currentMediaItem?.mediaId
    fun isPlaying(): Boolean = controller?.isPlaying == true
    fun currentPosition(): Long = controller?.currentPosition?.coerceAtLeast(0L) ?: 0L
    fun duration(): Long = controller?.duration?.takeIf { it > 0L } ?: 0L
    fun seekTo(positionMs: Long) = withController {
        it.seekTo(positionMs.coerceAtLeast(0L).coerceAtMost(it.duration.takeIf { duration -> duration > 0L } ?: Long.MAX_VALUE))
    }
    fun volume(): Float = controller?.volume?.coerceIn(0f, 1f) ?: 1f
    fun setVolume(value: Float) = withController { it.volume = value.coerceIn(0f, 1f) }

    fun balance(): Float = StereoBalanceSettings.value
    fun setBalance(value: Float) {
        StereoBalanceSettings.value = value.coerceIn(-1f, 1f)
    }

    fun shuffleEnabled(): Boolean = controller?.shuffleModeEnabled == true
    fun setShuffleEnabled(enabled: Boolean) = withController { it.shuffleModeEnabled = enabled }
    fun toggleShuffle() = withController { it.shuffleModeEnabled = !it.shuffleModeEnabled }

    fun repeatEnabled(): Boolean = controller?.repeatMode == Player.REPEAT_MODE_ALL
    fun setRepeatEnabled(enabled: Boolean) = withController {
        it.repeatMode = if (enabled) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
    }
    fun toggleRepeat() = withController {
        it.repeatMode = if (it.repeatMode == Player.REPEAT_MODE_ALL) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ALL
    }

    fun release() {
        pendingActions.clear()
        val active = controller
        controller = null
        if (active != null) {
            MediaController.releaseFuture(future)
        } else {
            future.addListener({ MediaController.releaseFuture(future) }, ContextCompat.getMainExecutor(futureContext))
        }
    }

    private val futureContext: Context = context.applicationContext
}
