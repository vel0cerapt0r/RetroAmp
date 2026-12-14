package com.retroamp

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

class AudioPlayer(context: Context) {
    private val player = ExoPlayer.Builder(context).build()

    fun play(queue: List<Track>, selected: Track) {
        val startIndex = queue.indexOfFirst { it.id == selected.id }.coerceAtLeast(0)
        player.setMediaItems(queue.map { MediaItem.fromUri(it.uri) }, startIndex, 0L)
        player.prepare()
        player.play()
    }

    fun toggle(): Boolean {
        if (player.isPlaying) player.pause() else player.play()
        return true
    }

    fun isPlaying(): Boolean = player.isPlaying

    fun release() = player.release()
}
