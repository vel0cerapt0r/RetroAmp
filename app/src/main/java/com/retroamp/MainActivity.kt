package com.retroamp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private lateinit var musicLibrary: MusicLibrary
    private lateinit var audioPlayer: AudioPlayer
    private var tracks by mutableStateOf<List<Track>>(emptyList())
    private var selectedTrack by mutableStateOf<Track?>(null)
    private var playing by mutableStateOf(false)

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) loadMusic()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        musicLibrary = MusicLibrary(contentResolver)
        audioPlayer = AudioPlayer(this)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF17191F)
                ) {
                    RetroAmpScreen(
                        tracks = tracks,
                        selectedTrack = selectedTrack,
                        playing = playing,
                        onTrackSelected = ::playTrack,
                        onPlayPause = ::togglePlayback,
                        onPrevious = ::previousTrack,
                        onNext = ::nextTrack,
                        onStop = ::stopPlayback,
                        onRescan = ::requestMusicPermission
                    )
                }
            }
        }
        requestMusicPermission()
    }

    private fun requestMusicPermission() {
        val permission = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            loadMusic()
        } else {
            permissionLauncher.launch(permission)
        }
    }

    private fun loadMusic() {
        tracks = musicLibrary.loadTracks()
    }

    private fun playTrack(track: Track) {
        selectedTrack = track
        audioPlayer.play(tracks, track)
        playing = true
    }

    private fun togglePlayback() {
        audioPlayer.toggle()
        playing = audioPlayer.isPlaying()
    }

    private fun previousTrack() {
        audioPlayer.previous()
        selectedTrack = tracks.getOrNull(audioPlayer.currentIndex())
        playing = audioPlayer.isPlaying()
    }

    private fun nextTrack() {
        audioPlayer.next()
        selectedTrack = tracks.getOrNull(audioPlayer.currentIndex())
        playing = audioPlayer.isPlaying()
    }

    private fun stopPlayback() {
        audioPlayer.stop()
        playing = false
    }

    override fun onDestroy() {
        audioPlayer.release()
        super.onDestroy()
    }
}

@Composable
private fun RetroAmpScreen(
    tracks: List<Track>,
    selectedTrack: Track?,
    playing: Boolean,
    onTrackSelected: (Track) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
    onRescan: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF17191F))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF303A50))
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("RETROAMP", color = Color(0xFFE5EAF4), fontSize = 13.sp)
            Text(
                selectedTrack?.title ?: "NO TRACK SELECTED",
                color = Color(0xFF9DE5FF),
                fontSize = 16.sp,
                maxLines = 1
            )
            Text(
                selectedTrack?.artist ?: "Select music from your library",
                color = Color(0xFFCAD3E0),
                fontSize = 12.sp,
                maxLines = 1
            )
            Row(
                modifier = Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerButton("⏮", onPrevious)
                PlayerButton(if (playing) "Ⅱ" else "▶", onPlayPause)
                PlayerButton("⏹", onStop)
                PlayerButton("⏭", onNext)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("PLAYLIST · ${tracks.size} TRACKS", color = Color(0xFF9DE5FF), fontSize = 12.sp)
            Text("RESCAN", color = Color(0xFFFFC66D), fontSize = 12.sp,
                modifier = Modifier.clickable(onClick = onRescan))
        }

        if (tracks.isEmpty()) {
            Text(
                "No audio files found. Allow music access or add audio files to your device.",
                color = Color.LightGray,
                fontSize = 13.sp
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                itemsIndexed(tracks) { index, track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (track.id == selectedTrack?.id) Color(0xFF344A62) else Color(0xFF242832))
                            .clickable { onTrackSelected(track) }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("%02d".format(index + 1), color = Color(0xFF8F9BAE), fontSize = 12.sp)
                        Column {
                            Text(track.title, color = Color.White, fontSize = 13.sp, maxLines = 1)
                            Text(track.artist, color = Color(0xFF9DA9BA), fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerButton(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = Color(0xFFEAF2FF),
        fontSize = 23.sp,
        modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 4.dp)
    )
}
