package com.retroamp

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private lateinit var musicLibrary: MusicLibrary
    private lateinit var audioPlayer: AudioPlayer
    private lateinit var skinStore: SkinStore

    private var tracks by mutableStateOf<List<Track>>(emptyList())
    private var selectedTrack by mutableStateOf<Track?>(null)
    private var playing by mutableStateOf(false)
    private var skins by mutableStateOf<List<SkinDefinition>>(emptyList())
    private var selectedSkin by mutableStateOf(SkinCatalog.builtIns.first())

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) loadMusic()
        }

    private val skinPickerLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) importSkin(uri)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        musicLibrary = MusicLibrary(contentResolver)
        audioPlayer = AudioPlayer(this)
        skinStore = SkinStore(this)
        skins = skinStore.allSkins()
        selectedSkin = skinStore.selectedSkin()

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(selectedSkin.palette.background)) {
                    RetroAmpScreen(
                        tracks = tracks,
                        selectedTrack = selectedTrack,
                        playing = playing,
                        skins = skins,
                        selectedSkin = selectedSkin,
                        onTrackSelected = ::playTrack,
                        onPlayPause = ::togglePlayback,
                        onPrevious = ::previousTrack,
                        onNext = ::nextTrack,
                        onStop = ::stopPlayback,
                        onRescan = ::requestMusicPermission,
                        onSelectSkin = ::selectSkin,
                        onCreateSkin = ::createSkin,
                        onImportSkin = ::openSkinPicker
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

    private fun selectSkin(id: String) {
        selectedSkin = skinStore.select(id)
        skins = skinStore.allSkins()
    }

    private fun createSkin(name: String, palette: SkinPalette) {
        try {
            selectedSkin = skinStore.createCustom(name, palette)
            skins = skinStore.allSkins()
            Toast.makeText(this, "Theme saved", Toast.LENGTH_SHORT).show()
        } catch (error: Exception) {
            Toast.makeText(this, error.message ?: "Could not save theme", Toast.LENGTH_LONG).show()
        }
    }

    private fun openSkinPicker() {
        skinPickerLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
    }

    private fun importSkin(uri: Uri) {
        try {
            val name = uri.lastPathSegment?.substringAfterLast(':') ?: "Imported skin"
            val stream = contentResolver.openInputStream(uri)
                ?: throw IllegalArgumentException("Cannot read selected file")
            stream.use { selectedSkin = skinStore.importWsz(name, it) }
            skins = skinStore.allSkins()
            Toast.makeText(this, "Skin package imported. Classic palette preview applied.", Toast.LENGTH_LONG).show()
        } catch (error: Exception) {
            Toast.makeText(this, error.message ?: "Skin import failed", Toast.LENGTH_LONG).show()
        }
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
    skins: List<SkinDefinition>,
    selectedSkin: SkinDefinition,
    onTrackSelected: (Track) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onStop: () -> Unit,
    onRescan: () -> Unit,
    onSelectSkin: (String) -> Unit,
    onCreateSkin: (String, SkinPalette) -> Unit,
    onImportSkin: () -> Unit
) {
    var showSkins by remember { mutableStateOf(false) }
    var showCreateSkin by remember { mutableStateOf(false) }
    val palette = selectedSkin.palette

    Column(
        modifier = Modifier.fillMaxSize().background(Color(palette.background)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("RETROAMP", color = Color(palette.text), fontSize = 14.sp)
                Text(selectedSkin.name, color = Color(palette.accent), fontSize = 11.sp)
            }
            OutlinedButton(onClick = { showSkins = true }) {
                Text("SKINS", color = Color(palette.accent))
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().background(Color(palette.panel), RoundedCornerShape(8.dp)).padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("RETROAMP PLAYER", color = Color(palette.text), fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier.fillMaxWidth().background(Color(palette.display), RoundedCornerShape(4.dp)).padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(selectedTrack?.title ?: "NO TRACK SELECTED", color = Color(palette.displayText), fontSize = 16.sp, maxLines = 1)
                Text(selectedTrack?.artist ?: "Select music from your library", color = Color(palette.displayText).copy(alpha = 0.78f), fontSize = 12.sp, maxLines = 1)
            }
            Row(
                modifier = Modifier.padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerButton("⏮", palette, onPrevious)
                PlayerButton(if (playing) "Ⅱ" else "▶", palette, onPlayPause)
                PlayerButton("⏹", palette, onStop)
                PlayerButton("⏭", palette, onNext)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("PLAYLIST · ${tracks.size} TRACKS", color = Color(palette.accent), fontSize = 12.sp)
            Text("RESCAN", color = Color(palette.accent), fontSize = 12.sp, modifier = Modifier.clickable(onClick = onRescan))
        }

        if (tracks.isEmpty()) {
            Text("No audio files found. Allow music access or add audio files to your device.", color = Color(palette.muted), fontSize = 13.sp)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                itemsIndexed(tracks) { index, track ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .background(Color(if (track.id == selectedTrack?.id) palette.panel else palette.row), RoundedCornerShape(4.dp))
                            .clickable { onTrackSelected(track) }.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("%02d".format(index + 1), color = Color(palette.muted), fontSize = 12.sp)
                        Column {
                            Text(track.title, color = Color(palette.text), fontSize = 13.sp, maxLines = 1)
                            Text(track.artist, color = Color(palette.muted), fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showSkins) {
        AlertDialog(
            onDismissRequest = { showSkins = false },
            containerColor = Color(palette.panel),
            title = { Text("Choose a skin", color = Color(palette.text)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    skins.forEach { skin ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .background(Color(skin.palette.background), RoundedCornerShape(6.dp))
                                .clickable {
                                    onSelectSkin(skin.id)
                                    showSkins = false
                                }.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(skin.name, color = Color(skin.palette.text))
                                Text(skin.description, color = Color(skin.palette.muted), fontSize = 10.sp, maxLines = 2)
                            }
                            if (skin.id == selectedSkin.id) Text("✓", color = Color(skin.palette.accent))
                        }
                    }
                }
            },
            confirmButton = {
                Column {
                    TextButton(onClick = { showSkins = false; showCreateSkin = true }) {
                        Text("CREATE MY SKIN", color = Color(palette.accent))
                    }
                    TextButton(onClick = { showSkins = false; onImportSkin() }) {
                        Text("IMPORT .WSZ", color = Color(palette.accent))
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showSkins = false }) { Text("CLOSE") } }
        )
    }

    if (showCreateSkin) {
        CreateSkinDialog(
            current = selectedSkin.palette,
            onDismiss = { showCreateSkin = false },
            onSave = { name, colors ->
                onCreateSkin(name, colors)
                showCreateSkin = false
            }
        )
    }
}

@Composable
private fun CreateSkinDialog(
    current: SkinPalette,
    onDismiss: () -> Unit,
    onSave: (String, SkinPalette) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var backgroundHex by remember { mutableStateOf("#%06X".format(0xFFFFFF and current.background)) }
    var panelHex by remember { mutableStateOf("#%06X".format(0xFFFFFF and current.panel)) }
    var accentHex by remember { mutableStateOf("#%06X".format(0xFFFFFF and current.accent)) }
    var textHex by remember { mutableStateOf("#%06X".format(0xFFFFFF and current.text)) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create a skin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(value = name, onValueChange = { name = it.take(32) }, label = { Text("Skin name") }, singleLine = true)
                Text("Enter colors in HEX format")
                TextField(value = backgroundHex, onValueChange = { backgroundHex = it }, label = { Text("Background") }, singleLine = true)
                TextField(value = panelHex, onValueChange = { panelHex = it }, label = { Text("Player panel") }, singleLine = true)
                TextField(value = accentHex, onValueChange = { accentHex = it }, label = { Text("Accent") }, singleLine = true)
                TextField(value = textHex, onValueChange = { textHex = it }, label = { Text("Text") }, singleLine = true)
                error?.let { Text(it, color = Color(0xFFB3261E), fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(onClick = {
                try {
                    val palette = SkinPalette.fromHex(backgroundHex, panelHex, accentHex, textHex)
                    onSave(name, palette)
                } catch (_: IllegalArgumentException) {
                    error = "Use valid #RRGGBB color values."
                }
            }, enabled = name.isNotBlank()) {
                Text("SAVE")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } }
    )
}

@Composable
private fun PlayerButton(label: String, palette: SkinPalette, onClick: () -> Unit) {
    Text(label, color = Color(palette.text), fontSize = 23.sp, modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 4.dp))
}
