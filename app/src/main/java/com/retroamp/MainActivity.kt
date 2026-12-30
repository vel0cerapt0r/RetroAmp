package com.retroamp

import android.Manifest
import android.graphics.BitmapFactory
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private lateinit var musicLibrary: MusicLibrary
    private lateinit var audioPlayer: AudioPlayer
    private lateinit var skinStore: SkinStore
    private lateinit var sourceStore: MusicSourceStore
    private lateinit var collectionStore: MusicCollectionStore
    private lateinit var playbackSettingsStore: PlaybackSettingsStore
    private lateinit var playbackSessionStore: PlaybackSessionStore
    private lateinit var playlistQueueStore: PlaylistQueueStore
    private var sessionRestoreAttempted = false
    private var lastSessionSaveElapsed = 0L

    private var allTracks by mutableStateOf<List<Track>>(emptyList())
    private var tracks by mutableStateOf<List<Track>>(emptyList())
    private var selectedTrack by mutableStateOf<Track?>(null)
    private var playing by mutableStateOf(false)
    private var playbackPaused by mutableStateOf(false)
    private var skins by mutableStateOf<List<SkinDefinition>>(emptyList())
    private var selectedSkin by mutableStateOf(SkinCatalog.builtIns.first())
    private var mainSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var titlebarSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var textSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var monoStereoSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var playPauseSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var visualizerColors by mutableStateOf(SkinVisualColors.defaults)
    private var skinRegionMasks by mutableStateOf<Map<String, List<SkinPolygon>>>(emptyMap())
    private var playlistSkinColors by mutableStateOf(PlaylistSkinColors())
    private var transportSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var positionSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var volumeSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var balanceSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var numbersSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var shuffleRepeatSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var equalizerToggleSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var playlistToggleSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var equalizerWindowSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var playlistWindowSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var shuffleEnabled by mutableStateOf(false)
    private var repeatEnabled by mutableStateOf(false)
    private var playbackVolume by mutableStateOf(1f)
    private var playbackBalance by mutableStateOf(0f)
    private var playbackPositionMs by mutableStateOf(0L)
    private var playbackDurationMs by mutableStateOf(0L)
    private val positionHandler = Handler(Looper.getMainLooper())
    private val positionTicker = object : Runnable {
        override fun run() {
            if (!::audioPlayer.isInitialized) return
            playbackPositionMs = audioPlayer.currentPosition()
            playbackDurationMs = audioPlayer.duration()
            if (playing) {
                val now = SystemClock.elapsedRealtime()
                if (now - lastSessionSaveElapsed >= 1_000L) {
                    persistPlaybackSession()
                    lastSessionSaveElapsed = now
                }
                positionHandler.postDelayed(this, 250L)
            }
        }
    }
    private var collections by mutableStateOf<List<MusicCollection>>(emptyList())

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) loadMusic()
        }

    private val skinPickerLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) importSkin(uri)
        }

    private val folderPickerLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
            if (uri != null) {
                runCatching {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    sourceStore.addFolder(uri)
                    loadMusic()
                    toast("Folder added to music sources")
                }.onFailure { toast(it.message ?: "Could not add folder") }
            }
        }

    private val filesPickerLauncher =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
            if (uris.isNotEmpty()) {
                uris.forEach { uri ->
                    runCatching {
                        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }
                sourceStore.addFiles(uris)
                loadMusic()
                toast("${uris.size} audio file(s) added")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        EqualizerSettingsStore(this).load()
        playbackSettingsStore = PlaybackSettingsStore(this)
        playbackSessionStore = PlaybackSessionStore(this)
        playlistQueueStore = PlaylistQueueStore(this)
        val savedPlayback = playbackSettingsStore.load()
        playbackVolume = savedPlayback.volume
        playbackBalance = savedPlayback.balance
        shuffleEnabled = savedPlayback.shuffleEnabled
        repeatEnabled = savedPlayback.repeatEnabled
        musicLibrary = MusicLibrary(contentResolver, this)
        audioPlayer = AudioPlayer(this) {
            runOnUiThread {
                playing = audioPlayer.isPlaying()
                if (playing) playbackPaused = false
                playbackVolume = audioPlayer.volume()
                playbackBalance = audioPlayer.balance()
                shuffleEnabled = audioPlayer.shuffleEnabled()
                repeatEnabled = audioPlayer.repeatEnabled()
                selectedTrack = tracks.getOrNull(PlaybackQueueRules.currentTrackIndex(tracks.map { it.id.toString() }, audioPlayer.currentMediaId())) ?: selectedTrack
                persistPlaybackSession()
                positionHandler.removeCallbacks(positionTicker)
                positionTicker.run()
            }
        }
        audioPlayer.setVolume(playbackVolume)
        audioPlayer.setBalance(playbackBalance)
        audioPlayer.setShuffleEnabled(shuffleEnabled)
        audioPlayer.setRepeatEnabled(repeatEnabled)
        skinStore = SkinStore(this)
        sourceStore = MusicSourceStore(this)
        collectionStore = MusicCollectionStore(this)
        skins = skinStore.allSkins()
        selectedSkin = skinStore.selectedSkin()
        refreshSkinArtwork()
        collections = collectionStore.all()

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(selectedSkin.palette.background)) {
                    RetroAmpScreen(
                        tracks = tracks,
                        libraryTracks = allTracks,
                        selectedTrack = selectedTrack,
                        playing = playing,
                        playbackPaused = playbackPaused,
                        skins = skins,
                        selectedSkin = selectedSkin,
                        mainSkinArtwork = mainSkinArtwork,
                        titlebarSkinArtwork = titlebarSkinArtwork,
                        textSkinArtwork = textSkinArtwork,
                        monoStereoSkinArtwork = monoStereoSkinArtwork,
                        playPauseSkinArtwork = playPauseSkinArtwork,
                        visualizerColors = visualizerColors,
                        skinRegionMasks = skinRegionMasks,
                        playlistSkinColors = playlistSkinColors,
                        transportSkinArtwork = transportSkinArtwork,
                        positionSkinArtwork = positionSkinArtwork,
                        volumeSkinArtwork = volumeSkinArtwork,
                        balanceSkinArtwork = balanceSkinArtwork,
                        balanceLevel = playbackBalance,
                        numbersSkinArtwork = numbersSkinArtwork,
                        shuffleRepeatSkinArtwork = shuffleRepeatSkinArtwork,
                        equalizerToggleSkinArtwork = equalizerToggleSkinArtwork,
                        playlistToggleSkinArtwork = playlistToggleSkinArtwork,
                        equalizerWindowSkinArtwork = equalizerWindowSkinArtwork,
                        playlistWindowSkinArtwork = playlistWindowSkinArtwork,
                        shuffleEnabled = shuffleEnabled,
                        repeatEnabled = repeatEnabled,
                        playbackTimeSeconds = playbackPositionMs / 1000L,
                        playbackDurationSeconds = playbackDurationMs / 1000L,
                        volumeLevel = playbackVolume,
                        positionProgress = if (playbackDurationMs > 0L) (playbackPositionMs.toFloat() / playbackDurationMs).coerceIn(0f, 1f) else 0f,
                        collections = collections,
                        folderCount = sourceStore.folders().size,
                        fileCount = sourceStore.files().size,
                        onTrackSelected = ::playTrack,
                        onPlayPause = ::togglePlayback,
                        onResumePlayback = ::resumePlayback,
                        onPausePlayback = ::pausePlayback,
                        onPrevious = ::previousTrack,
                        onNext = ::nextTrack,
                        onStop = ::stopPlayback,
                        onSeekTo = { fraction -> audioPlayer.seekTo((playbackDurationMs * fraction.coerceIn(0f, 1f)).toLong()) },
                        onVolumeChange = { value -> playbackVolume = value.coerceIn(0f, 1f); audioPlayer.setVolume(playbackVolume); persistPlaybackSettings() },
                        onBalanceChange = { value -> playbackBalance = value.coerceIn(-1f, 1f); audioPlayer.setBalance(playbackBalance); persistPlaybackSettings() },
                        onToggleShuffle = { shuffleEnabled = !shuffleEnabled; audioPlayer.setShuffleEnabled(shuffleEnabled); persistPlaybackSettings() },
                        onToggleRepeat = { repeatEnabled = !repeatEnabled; audioPlayer.setRepeatEnabled(repeatEnabled); persistPlaybackSettings() },
                        onRescan = ::requestMusicPermission,
                        onAddFolder = { folderPickerLauncher.launch(null) },
                        onAddFiles = { filesPickerLauncher.launch(arrayOf("audio/*")) },
                        onSelectSkin = ::selectSkin,
                        onCreateSkin = ::createSkin,
                        onImportSkin = ::openSkinPicker,
                        onCreateCollection = ::createCollection,
                        onSelectCollection = ::selectCollection,
                        onDeleteCollection = ::deleteCollection,
                        onRenameCollection = ::renameCollection,
                        onMoveTrack = ::moveTrack,
                        onRemoveTrack = ::removeTrack,
                        onRemoveTracks = ::removeTracks,
                        onMoveSelectedTracks = ::moveSelectedTracks,
                        onSortTracks = ::sortTracks
                    )
                }
            }
        }
        requestMusicPermission()
    }

    private fun persistPlaybackQueue() {
        playlistQueueStore.save(tracks)
    }

    private fun persistPlaybackSettings() {
        playbackSettingsStore.save(PlaybackSettings(playbackVolume, playbackBalance, shuffleEnabled, repeatEnabled))
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun requestMusicPermission() {        val permission = if (Build.VERSION.SDK_INT >= 33) {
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
        allTracks = musicLibrary.loadTracks(sourceStore.folders(), sourceStore.files())
        val savedQueue = playlistQueueStore.load()
        tracks = savedQueue?.trackUris?.mapNotNull { uri -> allTracks.firstOrNull { it.uri.toString() == uri } } ?: allTracks
        collections = collectionStore.all()
        restorePlaybackSessionIfAvailable()
    }

    private fun restorePlaybackSessionIfAvailable() {
        if (sessionRestoreAttempted) return
        val snapshot = playbackSessionStore.load()
        val uri = snapshot.mediaUri ?: run { sessionRestoreAttempted = true; return }
        val track = tracks.firstOrNull { it.uri.toString() == uri } ?: return
        sessionRestoreAttempted = true
        selectedTrack = track
        audioPlayer.play(tracks, track)
        audioPlayer.seekTo(snapshot.positionMs)
        if (!snapshot.wasPlaying) audioPlayer.pause()
        playing = snapshot.wasPlaying
        playbackPositionMs = snapshot.positionMs
    }

    private fun persistPlaybackSession() {
        if (!audioPlayer.isControllerConnected()) return
        val uri = selectedTrack?.uri?.toString() ?: return
        playbackSessionStore.save(PlaybackSessionSnapshot(uri, audioPlayer.currentPosition(), audioPlayer.isPlaying()))
    }

    private fun playTrack(track: Track) {
        selectedTrack = track
        audioPlayer.play(tracks, track)
        playing = true
        playbackPaused = false
        persistPlaybackQueue()
        persistPlaybackSession()
    }

    private fun togglePlayback() {
        playbackPaused = playing
        audioPlayer.toggle()
        playing = audioPlayer.isPlaying()
        persistPlaybackSession()
    }

    private fun resumePlayback() {
        playbackPaused = false
        audioPlayer.resume()
        playing = audioPlayer.isPlaying()
        persistPlaybackSession()
    }

    private fun pausePlayback() {
        audioPlayer.pause()
        playbackPaused = true
        playing = false
        persistPlaybackSession()
    }

    private fun previousTrack() {
        audioPlayer.previous()
        selectedTrack = tracks.getOrNull(PlaybackQueueRules.currentTrackIndex(tracks.map { it.id.toString() }, audioPlayer.currentMediaId()))
        playing = audioPlayer.isPlaying()
        persistPlaybackSession()
    }

    private fun nextTrack() {
        audioPlayer.next()
        selectedTrack = tracks.getOrNull(PlaybackQueueRules.currentTrackIndex(tracks.map { it.id.toString() }, audioPlayer.currentMediaId()))
        playing = audioPlayer.isPlaying()
        persistPlaybackSession()
    }

    private fun stopPlayback() {
        audioPlayer.stop()
        playbackPaused = false
        playing = false
        persistPlaybackSession()
    }

    private fun selectSkin(id: String) {
        selectedSkin = skinStore.select(id)
        refreshSkinArtwork()
        skins = skinStore.allSkins()
    }

    private fun refreshSkinArtwork() {
        mainSkinArtwork = skinStore.skinAsset(selectedSkin.id, "main.bmp")
        titlebarSkinArtwork = skinStore.skinAsset(selectedSkin.id, "titlebar.bmp")
        textSkinArtwork = skinStore.skinAsset(selectedSkin.id, "text.bmp")
        monoStereoSkinArtwork = skinStore.skinAsset(selectedSkin.id, "monoster.bmp")
        playPauseSkinArtwork = skinStore.skinAsset(selectedSkin.id, "playpaus.bmp")
        visualizerColors = skinStore.skinAsset(selectedSkin.id, "viscolor.txt")
            ?.let(SkinVisualColors::parse) ?: SkinVisualColors.defaults
        skinRegionMasks = skinStore.skinAsset(selectedSkin.id, "region.txt")
            ?.let(SkinRegionParser::parse) ?: emptyMap()
        playlistSkinColors = skinStore.skinAsset(selectedSkin.id, "pledit.txt")
            ?.let(PlaylistSkinColorParser::parse) ?: PlaylistSkinColors()
        transportSkinArtwork = skinStore.skinAsset(selectedSkin.id, "cbuttons.bmp")
        positionSkinArtwork = skinStore.skinAsset(selectedSkin.id, "posbar.bmp")
        volumeSkinArtwork = skinStore.skinAsset(selectedSkin.id, "volume.bmp")
        balanceSkinArtwork = skinStore.skinAsset(selectedSkin.id, "balance.bmp")
        numbersSkinArtwork = skinStore.skinAsset(selectedSkin.id, "numbers.bmp")
        shuffleRepeatSkinArtwork = skinStore.skinAsset(selectedSkin.id, "shufrep.bmp")
        // EQ and Playlist toggle sprites both live in SHUFREP.BMP, not EQMAIN/PLEDIT.
        equalizerToggleSkinArtwork = skinStore.skinAsset(selectedSkin.id, "shufrep.bmp")
        playlistToggleSkinArtwork = skinStore.skinAsset(selectedSkin.id, "shufrep.bmp")
        equalizerWindowSkinArtwork = skinStore.skinAsset(selectedSkin.id, "eqmain.bmp")
        playlistWindowSkinArtwork = skinStore.skinAsset(selectedSkin.id, "pledit.bmp")
    }

    private fun createSkin(name: String, palette: SkinPalette) {
        try {
            selectedSkin = skinStore.createCustom(name, palette)
            refreshSkinArtwork()
            skins = skinStore.allSkins()
            toast("Theme saved")
        } catch (error: Exception) {
            toast(error.message ?: "Could not save theme")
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
            refreshSkinArtwork()
            skins = skinStore.allSkins()
            toast("Skin package imported")
        } catch (error: Exception) {
            toast(error.message ?: "Skin import failed")
        }
    }

    private fun createCollection(name: String, isLibrary: Boolean) {
        try {
            collectionStore.create(name, tracks, isLibrary)
            collections = collectionStore.all()
            toast(if (isLibrary) "Music library saved" else "Playlist saved")
        } catch (error: Exception) {
            toast(error.message ?: "Could not save collection")
        }
    }

    private fun deleteCollection(collection: MusicCollection) {
        if (collectionStore.remove(collection.id)) {
            collections = collectionStore.all()
            toast("Playlist deleted")
        }
    }

    private fun renameCollection(collection: MusicCollection, name: String) {
        if (collectionStore.rename(collection.id, name)) {
            collections = collectionStore.all()
            toast("Playlist renamed")
        } else {
            toast("Enter a valid playlist name")
        }
    }

    private fun selectCollection(collection: MusicCollection) {
        val currentId = audioPlayer.currentMediaId()
        val currentUri = tracks.firstOrNull { it.id.toString() == currentId }?.uri?.toString()
            ?: selectedTrack?.uri?.toString()
        val position = audioPlayer.currentPosition()
        val wasPlaying = audioPlayer.isPlaying()
        val nextQueue = collectionStore.tracks(collection, allTracks)
        val retainedTrack = PlaylistRules.currentTrackInQueue(nextQueue, currentUri) { it.uri.toString() }

        tracks = nextQueue
        persistPlaybackQueue()
        if (retainedTrack != null) {
            selectedTrack = retainedTrack
            audioPlayer.replaceQueue(tracks, retainedTrack, position, wasPlaying)
            playing = wasPlaying
        } else {
            audioPlayer.clearQueue()
            selectedTrack = null
            playing = false
            playbackPositionMs = 0L
            playbackDurationMs = 0L
            playbackSessionStore.clear()
        }
        toast("${collection.name}: ${tracks.size} tracks")
    }

    private fun moveTrack(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in tracks.indices || toIndex !in tracks.indices || fromIndex == toIndex) return
        val currentId = audioPlayer.currentMediaId()
        val current = tracks.firstOrNull { it.id.toString() == currentId } ?: selectedTrack
        val position = audioPlayer.currentPosition()
        val wasPlaying = audioPlayer.isPlaying()
        tracks = PlaylistRules.moveTrack(tracks, fromIndex, toIndex)
        persistPlaybackQueue()
        if (current != null && tracks.any { it.uri == current.uri }) {
            audioPlayer.replaceQueue(tracks, current, position, wasPlaying)
            selectedTrack = current
        }
        persistPlaybackSession()
    }

    private fun moveSelectedTracks(direction: Int, selectedUris: List<String>) {
        val reordered = PlaylistRules.moveSelectedOneStep(tracks, selectedUris, direction) { it.uri.toString() }
        if (reordered == tracks) return
        val currentId = audioPlayer.currentMediaId()
        val current = tracks.firstOrNull { it.id.toString() == currentId } ?: selectedTrack
        val position = audioPlayer.currentPosition()
        val wasPlaying = audioPlayer.isPlaying()
        tracks = reordered
        persistPlaybackQueue()
        if (current != null && tracks.any { it.uri == current.uri }) {
            audioPlayer.replaceQueue(tracks, current, position, wasPlaying)
            selectedTrack = current
        }
        persistPlaybackSession()
    }

    private fun removeTrack(index: Int) {
        val removed = tracks.getOrNull(index) ?: return
        val currentId = audioPlayer.currentMediaId()
        val current = tracks.firstOrNull { it.id.toString() == currentId } ?: selectedTrack
        val position = audioPlayer.currentPosition()
        val wasPlaying = audioPlayer.isPlaying()
        tracks = PlaylistRules.removeTrack(tracks, index)
        persistPlaybackQueue()

        if (tracks.isEmpty()) {
            audioPlayer.clearQueue()
            selectedTrack = null
            playing = false
            playbackPositionMs = 0L
            playbackDurationMs = 0L
            playbackSessionStore.clear()
        } else if (current?.uri == removed.uri) {
            val next = tracks[index.coerceAtMost(tracks.lastIndex)]
            selectedTrack = next
            audioPlayer.play(tracks, next)
            playing = true
        } else if (current != null && tracks.any { it.uri == current.uri }) {
            audioPlayer.replaceQueue(tracks, current, position, wasPlaying)
            selectedTrack = current
        }
        persistPlaybackSession()
    }

    private fun removeTracks(indices: List<Int>) {
        val validIndices = indices.distinct().filter { it in tracks.indices }
        if (validIndices.isEmpty()) return
        val removedUris = validIndices.map { tracks[it].uri }.toSet()
        val currentId = audioPlayer.currentMediaId()
        val current = tracks.firstOrNull { it.id.toString() == currentId } ?: selectedTrack
        val position = audioPlayer.currentPosition()
        val wasPlaying = audioPlayer.isPlaying()
        val nextTracks = PlaylistRules.removeTracks(tracks, validIndices)
        tracks = nextTracks
        persistPlaybackQueue()

        if (nextTracks.isEmpty()) {
            audioPlayer.clearQueue()
            selectedTrack = null
            playing = false
            playbackPositionMs = 0L
            playbackDurationMs = 0L
            playbackSessionStore.clear()
        } else if (current != null && current.uri !in removedUris) {
            audioPlayer.replaceQueue(nextTracks, current, position, wasPlaying)
            selectedTrack = current
        } else {
            val nextIndex = validIndices.min().coerceAtMost(nextTracks.lastIndex)
            val next = nextTracks[nextIndex]
            selectedTrack = next
            audioPlayer.play(nextTracks, next)
            playing = true
        }
        persistPlaybackSession()
        toast("Removed ${validIndices.size} tracks")
    }

    private fun sortTracks(mode: PlaylistSortMode) {
        if (tracks.size < 2) return
        val currentId = audioPlayer.currentMediaId()
        val current = tracks.firstOrNull { it.id.toString() == currentId } ?: selectedTrack
        val position = audioPlayer.currentPosition()
        val wasPlaying = audioPlayer.isPlaying()
        tracks = PlaylistRules.sortTracks(tracks, mode, { it.title }, { it.artist }, { it.durationMs })
        persistPlaybackQueue()
        if (current != null && tracks.any { it.uri == current.uri }) {
            audioPlayer.replaceQueue(tracks, current, position, wasPlaying)
            selectedTrack = current
        }
        persistPlaybackSession()
        toast("Playlist sorted by " + mode.name.lowercase())
    }

    override fun onPause() {
        persistPlaybackSession()
        super.onPause()
    }

    override fun onDestroy() {
        positionHandler.removeCallbacks(positionTicker)
        persistPlaybackSession()
        audioPlayer.release()
        super.onDestroy()
    }
}

private enum class RetroAmpWindow { MAIN, EQUALIZER, PLAYLIST, LIBRARY }

@Composable
private fun RetroAmpScreen(
    tracks: List<Track>, libraryTracks: List<Track>, selectedTrack: Track?, playing: Boolean, playbackPaused: Boolean,
    skins: List<SkinDefinition>, selectedSkin: SkinDefinition, mainSkinArtwork: ByteArray?,
    titlebarSkinArtwork: ByteArray?, textSkinArtwork: ByteArray?,
    monoStereoSkinArtwork: ByteArray?, playPauseSkinArtwork: ByteArray?,
    visualizerColors: List<Int>, skinRegionMasks: Map<String, List<SkinPolygon>>,
    playlistSkinColors: PlaylistSkinColors, transportSkinArtwork: ByteArray?,
    positionSkinArtwork: ByteArray?, positionProgress: Float,
    volumeSkinArtwork: ByteArray?, volumeLevel: Float, balanceSkinArtwork: ByteArray?, balanceLevel: Float, numbersSkinArtwork: ByteArray?, playbackTimeSeconds: Long, playbackDurationSeconds: Long,
    shuffleRepeatSkinArtwork: ByteArray?, equalizerToggleSkinArtwork: ByteArray?, playlistToggleSkinArtwork: ByteArray?,
    equalizerWindowSkinArtwork: ByteArray?, playlistWindowSkinArtwork: ByteArray?,
    shuffleEnabled: Boolean, repeatEnabled: Boolean,
    collections: List<MusicCollection>, folderCount: Int, fileCount: Int,
    onTrackSelected: (Track) -> Unit, onPlayPause: () -> Unit,
    onResumePlayback: () -> Unit, onPausePlayback: () -> Unit,
    onPrevious: () -> Unit, onNext: () -> Unit, onStop: () -> Unit, onSeekTo: (Float) -> Unit, onVolumeChange: (Float) -> Unit, onBalanceChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit, onToggleRepeat: () -> Unit,
    onRescan: () -> Unit, onAddFolder: () -> Unit, onAddFiles: () -> Unit,
    onSelectSkin: (String) -> Unit, onCreateSkin: (String, SkinPalette) -> Unit,
    onImportSkin: () -> Unit, onCreateCollection: (String, Boolean) -> Unit,
    onSelectCollection: (MusicCollection) -> Unit,
    onDeleteCollection: (MusicCollection) -> Unit,
    onRenameCollection: (MusicCollection, String) -> Unit,
    onMoveTrack: (Int, Int) -> Unit,
    onRemoveTrack: (Int) -> Unit,
    onRemoveTracks: (List<Int>) -> Unit,
    onMoveSelectedTracks: (Int, List<String>) -> Unit,
    onSortTracks: (PlaylistSortMode) -> Unit
) {
    var activeWindow by remember { mutableStateOf(RetroAmpWindow.PLAYLIST) }
    var showEqualizerWindow by remember { mutableStateOf(true) }
    var showPlaylistWindow by remember { mutableStateOf(true) }
    var showSkins by remember { mutableStateOf(false) }
    var showCreateSkin by remember { mutableStateOf(false) }
    var showCreateCollection by remember { mutableStateOf(false) }
    var pendingDeleteCollection by remember { mutableStateOf<MusicCollection?>(null) }
    var pendingRenameCollection by remember { mutableStateOf<MusicCollection?>(null) }
    var renameText by remember { mutableStateOf("") }
    var createAsLibrary by remember { mutableStateOf(false) }
    val palette = selectedSkin.palette

    BoxWithConstraints(Modifier.fillMaxSize().background(Color(palette.background))) {
        val desktop = RetroAmpLayout.mode(maxWidth.value, maxHeight.value) == RetroAmpLayoutMode.LANDSCAPE
        Column(Modifier.fillMaxSize().padding(if (desktop) 5.dp else 7.dp)) {
            ClassicMenuBar(palette, onAddFiles, onPlayPause, { showSkins = true },
                { activeWindow = RetroAmpWindow.LIBRARY }, { activeWindow = RetroAmpWindow.MAIN })

            if (desktop) {
                Row(Modifier.fillMaxSize().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Column(Modifier.weight(.92f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        ClassicPlayerWindow(Modifier.fillMaxWidth(), palette, selectedTrack, playing, playbackPaused, mainSkinArtwork, titlebarSkinArtwork, textSkinArtwork, monoStereoSkinArtwork, playPauseSkinArtwork, visualizerColors, skinRegionMasks["normal"], transportSkinArtwork, positionSkinArtwork, positionProgress, volumeSkinArtwork, volumeLevel, balanceSkinArtwork, balanceLevel, numbersSkinArtwork, playbackTimeSeconds, playbackDurationSeconds, shuffleRepeatSkinArtwork, equalizerToggleSkinArtwork, playlistToggleSkinArtwork, shuffleEnabled, repeatEnabled, showEqualizerWindow, showPlaylistWindow,
                            onPlayPause, onResumePlayback, onPausePlayback, onPrevious, onNext, onStop, onSeekTo, onVolumeChange, onBalanceChange, onToggleShuffle, onToggleRepeat,
                            { showEqualizerWindow = !showEqualizerWindow }, { showPlaylistWindow = !showPlaylistWindow })
                        if (showEqualizerWindow) ClassicEqualizerWindow(Modifier.weight(1f).fillMaxWidth(), palette, equalizerWindowSkinArtwork, skinRegionMasks["equalizer"])
                    }
                    if (showPlaylistWindow) ClassicPlaylistWindow(
                        Modifier.weight(1.08f).fillMaxHeight(), palette, playlistSkinColors, tracks, selectedTrack,
                        onTrackSelected, onAddFolder, onAddFiles, onRescan, onRemoveTrack, onRemoveTracks, onMoveSelectedTracks, onSortTracks, playlistWindowSkinArtwork
                    ) {
                        createAsLibrary = false
                        showCreateCollection = true
                    }
                }
            } else {
                ClassicPlayerWindow(Modifier.fillMaxWidth().padding(top = 5.dp), palette, selectedTrack,
                    playing, playbackPaused, mainSkinArtwork, titlebarSkinArtwork, textSkinArtwork, monoStereoSkinArtwork, playPauseSkinArtwork, visualizerColors, skinRegionMasks["normal"], transportSkinArtwork, positionSkinArtwork, positionProgress, volumeSkinArtwork, volumeLevel, balanceSkinArtwork, balanceLevel, numbersSkinArtwork, playbackTimeSeconds, playbackDurationSeconds, shuffleRepeatSkinArtwork, equalizerToggleSkinArtwork, playlistToggleSkinArtwork, shuffleEnabled, repeatEnabled, if (desktop) showEqualizerWindow else activeWindow == RetroAmpWindow.EQUALIZER, if (desktop) showPlaylistWindow else activeWindow == RetroAmpWindow.PLAYLIST, onPlayPause, onResumePlayback, onPausePlayback, onPrevious, onNext, onStop, onSeekTo, onVolumeChange, onBalanceChange, onToggleShuffle, onToggleRepeat,
                    { activeWindow = if (activeWindow == RetroAmpWindow.EQUALIZER) RetroAmpWindow.MAIN else RetroAmpWindow.EQUALIZER },
                    { activeWindow = if (activeWindow == RetroAmpWindow.PLAYLIST) RetroAmpWindow.MAIN else RetroAmpWindow.PLAYLIST })
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = 5.dp)) {
                    when (activeWindow) {
                        RetroAmpWindow.MAIN, RetroAmpWindow.LIBRARY ->
                            ClassicLibraryWindow(palette, libraryTracks, selectedTrack, collections, folderCount, fileCount,
                                onTrackSelected, onSelectCollection, { pendingDeleteCollection = it }, { pendingRenameCollection = it; renameText = it.name }, onRescan)
                        RetroAmpWindow.EQUALIZER -> ClassicEqualizerWindow(Modifier.fillMaxWidth(), palette, equalizerWindowSkinArtwork, skinRegionMasks["equalizer"])
                        RetroAmpWindow.PLAYLIST -> ClassicPlaylistWindow(
                            Modifier.fillMaxSize(), palette, playlistSkinColors, tracks, selectedTrack, onTrackSelected,
                            onAddFolder, onAddFiles, onRescan, onRemoveTrack, onRemoveTracks, onMoveSelectedTracks, onSortTracks, playlistWindowSkinArtwork
                        ) {
                            createAsLibrary = false
                            showCreateCollection = true
                        }
                    }
                }
                ClassicWindowTabs(palette, activeWindow, { activeWindow = it }) {
                    createAsLibrary = true
                    showCreateCollection = true
                }
            }
        }
    }

    if (showSkins) {
        AlertDialog(
            onDismissRequest = { showSkins = false }, containerColor = Color(palette.panel),
            title = { Text("WINAMP SKINS", color = Color(palette.text)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    skins.forEach { skin ->
                        Row(Modifier.fillMaxWidth().background(Color(skin.palette.background))
                            .clickable { onSelectSkin(skin.id); showSkins = false }.padding(9.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(skin.name, color = Color(skin.palette.text))
                                Text(skin.description, color = Color(skin.palette.muted), fontSize = 10.sp)
                            }
                            if (skin.id == selectedSkin.id) Text("●", color = Color(skin.palette.accent))
                        }
                    }
                }
            },
            confirmButton = {
                Column {
                    TextButton(onClick = { showSkins = false; showCreateSkin = true }) { Text("CREATE SKIN") }
                    TextButton(onClick = { showSkins = false; onImportSkin() }) { Text("IMPORT .WSZ") }
                }            },
            dismissButton = { TextButton(onClick = { showSkins = false }) { Text("CLOSE") } }
        )
    }
    if (showCreateSkin) CreateSkinDialog(selectedSkin.palette, { showCreateSkin = false }) { name, colors ->
        onCreateSkin(name, colors); showCreateSkin = false
    }
    pendingRenameCollection?.let { collection ->
        AlertDialog(
            onDismissRequest = { pendingRenameCollection = null },
            title = { Text("Rename playlist") },
            text = { TextField(value = renameText, onValueChange = { renameText = it }, singleLine = true, label = { Text("Playlist name") }) },
            confirmButton = {
                TextButton(onClick = { onRenameCollection(collection, renameText); pendingRenameCollection = null }) { Text("SAVE") }
            },
            dismissButton = { TextButton(onClick = { pendingRenameCollection = null }) { Text("CANCEL") } }
        )
    }
    pendingDeleteCollection?.let { collection ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCollection = null },
            title = { Text("Delete playlist?") },
            text = { Text("${collection.name} will be removed. Your music files will not be deleted.") },
            confirmButton = {
                TextButton(onClick = { onDeleteCollection(collection); pendingDeleteCollection = null }) { Text("DELETE") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteCollection = null }) { Text("CANCEL") } }
        )
    }
    if (showCreateCollection) CreateCollectionDialog(createAsLibrary, { showCreateCollection = false }) { name ->
        onCreateCollection(name, createAsLibrary); showCreateCollection = false
    }
}

@Composable
private fun ClassicMenuBar(
    palette: SkinPalette, onFile: () -> Unit, onPlay: () -> Unit,
    onOptions: () -> Unit, onView: () -> Unit, onHelp: () -> Unit
) {
    Row(Modifier.fillMaxWidth().background(Color(palette.panel))
        .border(1.dp, Color(palette.muted).copy(alpha = .65f)).padding(horizontal = 5.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(15.dp)) {
        listOf("FILE" to onFile, "PLAY" to onPlay, "OPTIONS" to onOptions,
            "VIEW" to onView, "HELP" to onHelp).forEach { (label, action) ->
            Text(label, color = Color(palette.text), fontSize = 10.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.clickable(onClick = action).padding(vertical = 3.dp))
        }
    }
}

@Composable
private fun ClassicWindowFrame(
    title: String, palette: SkinPalette, modifier: Modifier = Modifier,
    titleArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    titleBarHeight: androidx.compose.ui.unit.Dp = 20.dp,
    frameScale: Float = 1f,
    titleTextOverlay: Boolean = false,
    contentArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    content: @Composable () -> Unit
) {
    Column(modifier.background(Color(0xFF8A929A)).border(1.dp * frameScale, Color(0xFFE0E5EA))
        .padding(2.dp * frameScale).background(Color(0xFF111820)).border(1.dp * frameScale, Color(0xFF05080B))) {
        Box(Modifier.fillMaxWidth().height(titleBarHeight)) {
            if (titleArtwork != null) Image(titleArtwork, contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds,
filterQuality = FilterQuality.None,
)
            if (titleArtwork == null || titleTextOverlay) Row(Modifier.fillMaxSize()
            .background(if (titleArtwork == null) androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(Color(0xFF526D8A), Color(0xFF263D58), Color(0xFF17283B))) else androidx.compose.ui.graphics.SolidColor(Color.Transparent))
            .border(1.dp, Color(0xFF7890A8)).padding(start = 5.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("◆", color = Color(0xFFB8D7F2), fontSize = 7.sp, modifier = Modifier.padding(end = 4.dp))
            Text(title.uppercase(), color = Color(0xFFE5EDF5), fontSize = 8.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, maxLines = 1)
            Spacer(Modifier.weight(1f))
            }
        }
        Box(Modifier.fillMaxWidth().background(Color(0xFF18222D))
            .border(1.dp * frameScale, Color(0xFF05090E)).padding(2.dp * frameScale)) {
            if (contentArtwork != null) Image(contentArtwork, contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit,
filterQuality = FilterQuality.None,
)
            content()
        }
    }
}


private fun decodeSkinBitmap(bytes: ByteArray): android.graphics.Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (!SkinBitmapDecodePolicy.isSafeToDecode(bounds.outWidth, bounds.outHeight)) return null
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
}

private fun decodeClassicPlaylistHeader(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap? {
    val source = decodeSkinBitmap(bytes) ?: return null
    val regions = listOf(
        ClassicSkinRegions.playlistTopLeftActive,
        ClassicSkinRegions.playlistTitlebar,
        ClassicSkinRegions.playlistTopFillerActive,
        ClassicSkinRegions.playlistTopRightActive
    )
    if (regions.any { !it.fits(source.width, source.height) }) {
        source.recycle()
        return null
    }
    val header = android.graphics.Bitmap.createBitmap(
        ClassicSkinRegions.playlistHeaderWidth,
        ClassicSkinRegions.playlistHeaderHeight,
        android.graphics.Bitmap.Config.ARGB_8888
    )
    val canvas = android.graphics.Canvas(header)
    fun drawRegion(region: ClassicSkinRegion, destinationX: Int) {
        val sourceRect = android.graphics.Rect(region.x, region.y, region.x + region.width, region.y + region.height)
        val destinationRect = android.graphics.Rect(
            destinationX, 0, destinationX + region.width, ClassicSkinRegions.playlistHeaderHeight
        )
        canvas.drawBitmap(source, sourceRect, destinationRect, null)
    }
    fun tileFiller(startX: Int, endX: Int) {
        val region = ClassicSkinRegions.playlistTopFillerActive
        var x = startX
        while (x < endX) {
            canvas.save()
            canvas.clipRect(x, 0, endX, ClassicSkinRegions.playlistHeaderHeight)
            drawRegion(region, x)
            canvas.restore()
            x += region.width
        }
    }
    drawRegion(ClassicSkinRegions.playlistTopLeftActive, 0)
    tileFiller(25, ClassicSkinRegions.playlistTitlebarDisplayX)
    drawRegion(ClassicSkinRegions.playlistTitlebar, ClassicSkinRegions.playlistTitlebarDisplayX)
    tileFiller(
        ClassicSkinRegions.playlistTitlebarDisplayX + ClassicSkinRegions.playlistTitlebar.width,
        ClassicSkinRegions.playlistHeaderWidth - ClassicSkinRegions.playlistTopRightActive.width
    )
    drawRegion(
        ClassicSkinRegions.playlistTopRightActive,
        ClassicSkinRegions.playlistHeaderWidth - ClassicSkinRegions.playlistTopRightActive.width
    )
    source.recycle()
    return header.asImageBitmap()
}

 
private fun decodeClassicPlaylistBottomBar(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap? {
    val source = decodeSkinBitmap(bytes) ?: return null
    val left = ClassicSkinRegions.playlistBottomLeft
    val right = ClassicSkinRegions.playlistBottomRight
    if (!left.fits(source.width, source.height) || !right.fits(source.width, source.height)) {
        source.recycle()
        return null
    }
    val result = android.graphics.Bitmap.createBitmap(
        ClassicSkinRegions.playlistBottomBarWidth,
        ClassicSkinRegions.playlistBottomBarHeight,
        android.graphics.Bitmap.Config.ARGB_8888
    )
    val canvas = android.graphics.Canvas(result)
    canvas.drawBitmap(
        source,
        android.graphics.Rect(left.x, left.y, left.x + left.width, left.y + left.height),
        android.graphics.Rect(0, 0, left.width, left.height),
        null
    )
    canvas.drawBitmap(
        source,
        android.graphics.Rect(right.x, right.y, right.x + right.width, right.y + right.height),
        android.graphics.Rect(left.width + 1, 0, left.width + 1 + right.width, right.height),
        null
    )
    source.recycle()
    return result.asImageBitmap()
}

private fun decodeClassicPlaylistRightRail(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap? {
    val source = decodeSkinBitmap(bytes) ?: return null
    val pieces = listOf(
        ClassicSkinRegions.playlistRightFiller,
        ClassicSkinRegions.playlistScrollbarGroove,
        ClassicSkinRegions.playlistRightBorder
    )
    if (!ClassicSkinRegions.hasCompletePlaylistSpriteSheet(source.width, source.height) ||
        pieces.any { !it.fits(source.width, source.height) }) {
        source.recycle()
        return null
    }
    val result = android.graphics.Bitmap.createBitmap(
        ClassicSkinRegions.playlistRightRailWidth,
        ClassicSkinRegions.playlistSideRailTileHeight,
        android.graphics.Bitmap.Config.ARGB_8888
    )
    val canvas = android.graphics.Canvas(result)
    var destinationX = 0
    pieces.forEach { region ->
        canvas.drawBitmap(
            source,
            android.graphics.Rect(region.x, region.y, region.x + region.width, region.y + region.height),
            android.graphics.Rect(destinationX, 0, destinationX + region.width, region.height),
            null
        )
        destinationX += region.width
    }
    source.recycle()
    return result.asImageBitmap()
}

private fun decodeClassicPlaylistSpriteRegion(
    bytes: ByteArray,
    region: ClassicSkinRegion
): androidx.compose.ui.graphics.ImageBitmap? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    if (!SkinBitmapDecodePolicy.isSafeToDecode(options.outWidth, options.outHeight) ||
        !ClassicSkinRegions.hasCompletePlaylistSpriteSheet(options.outWidth, options.outHeight)) {
        return null
    }
    return decodeClassicSkinRegion(bytes, region)
}

private fun decodeClassicSkinRegion(
    bytes: ByteArray,
    region: ClassicSkinRegion
): androidx.compose.ui.graphics.ImageBitmap? {
    val source = decodeSkinBitmap(bytes) ?: return null
    if (!region.fits(source.width, source.height)) {
        source.recycle()
        return null
    }
    val cropped = android.graphics.Bitmap.createBitmap(source, region.x, region.y, region.width, region.height)
    if (cropped !== source) source.recycle()
    return cropped.asImageBitmap()
}

@Composable
private fun ClassicPlayerWindow(
    modifier: Modifier, palette: SkinPalette, selectedTrack: Track?, playing: Boolean, playbackPaused: Boolean, mainSkinArtwork: ByteArray?,
    titlebarSkinArtwork: ByteArray?, textSkinArtwork: ByteArray?,
    monoStereoSkinArtwork: ByteArray?, playPauseSkinArtwork: ByteArray?, visualizerColors: List<Int>,
    regionMask: List<SkinPolygon>?, transportSkinArtwork: ByteArray?, positionSkinArtwork: ByteArray?, positionProgress: Float, volumeSkinArtwork: ByteArray?, volumeLevel: Float, balanceSkinArtwork: ByteArray?, balanceLevel: Float, numbersSkinArtwork: ByteArray?, playbackTimeSeconds: Long, playbackDurationSeconds: Long,
    shuffleRepeatSkinArtwork: ByteArray?, equalizerToggleSkinArtwork: ByteArray?, playlistToggleSkinArtwork: ByteArray?, shuffleEnabled: Boolean, repeatEnabled: Boolean,
    equalizerVisible: Boolean, playlistVisible: Boolean,
    onPlayPause: () -> Unit, onResumePlayback: () -> Unit, onPausePlayback: () -> Unit,
    onPrevious: () -> Unit, onNext: () -> Unit, onStop: () -> Unit, onSeekTo: (Float) -> Unit, onVolumeChange: (Float) -> Unit, onBalanceChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit, onToggleRepeat: () -> Unit, onToggleEqualizer: () -> Unit, onTogglePlaylist: () -> Unit
) {
    val skinBitmap = remember(mainSkinArtwork) { mainSkinArtwork?.let { decodeSkinBitmap(it)?.asImageBitmap() } }
    val titlebarBitmap = remember(titlebarSkinArtwork) { titlebarSkinArtwork?.let { decodeSkinBitmap(it)?.asImageBitmap() } }
    val textBitmap = remember(textSkinArtwork) { textSkinArtwork?.let { decodeSkinBitmap(it)?.asImageBitmap() } }
    val monoStereoBitmap = remember(monoStereoSkinArtwork) { monoStereoSkinArtwork?.let { decodeSkinBitmap(it)?.asImageBitmap() } }
    val playPauseBitmap = remember(playPauseSkinArtwork) { playPauseSkinArtwork?.let { decodeSkinBitmap(it)?.asImageBitmap() } }
    val transportBitmap = remember(transportSkinArtwork) { transportSkinArtwork?.let { decodeSkinBitmap(it)?.asImageBitmap() } }
    val positionBitmap = remember(positionSkinArtwork) { positionSkinArtwork?.let { decodeSkinBitmap(it)?.asImageBitmap() } }
    val volumeBitmap = remember(volumeSkinArtwork) { volumeSkinArtwork?.let { decodeSkinBitmap(it)?.asImageBitmap() } }
    val balanceBitmap = remember(balanceSkinArtwork) { balanceSkinArtwork?.let { decodeSkinBitmap(it)?.asImageBitmap() } }
    val numbersBitmap = remember(numbersSkinArtwork) { numbersSkinArtwork?.let { decodeSkinBitmap(it)?.asImageBitmap() } }
    val shuffleRepeatBitmap = remember(shuffleRepeatSkinArtwork) { shuffleRepeatSkinArtwork?.let { decodeSkinBitmap(it)?.asImageBitmap() } }
    val equalizerToggleBitmap = remember(equalizerToggleSkinArtwork) { equalizerToggleSkinArtwork?.let { decodeSkinBitmap(it)?.asImageBitmap() } }
    val playlistToggleBitmap = remember(playlistToggleSkinArtwork) { playlistToggleSkinArtwork?.let { decodeSkinBitmap(it)?.asImageBitmap() } }
    val spectrumLevels = PlaybackSpectrum.levels()
    var remainingTime by remember { mutableStateOf(false) }
    var waveformMode by remember { mutableStateOf(false) }
    var seekDragging by remember { mutableStateOf(false) }
    var volumeDragging by remember { mutableStateOf(false) }
    var balanceDragging by remember { mutableStateOf(false) }
    val waveformPoints = PlaybackSpectrum.waveform()
    if (skinBitmap != null) {
        val regionClip = regionMask?.let { Modifier.clip(WinampSkinRegionShape(it)) } ?: Modifier
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(275f / 116f).then(regionClip).background(Color.Black)) {
            val scale = maxWidth / 275f
            Image(bitmap = skinBitmap, contentDescription = "Classic player skin background", modifier = Modifier.fillMaxSize(),
filterQuality = FilterQuality.None,
)

            if (titlebarBitmap != null) {
                Canvas(Modifier.fillMaxWidth().height(scale * 14f)) {
                    val source = WinampTitlebarSprites.selectedBackground
                    if (source.fits(titlebarBitmap.width, titlebarBitmap.height)) {
                        drawImage(
                            titlebarBitmap,
                            srcOffset = IntOffset(source.x, source.y),
                            srcSize = IntSize(source.width, source.height),
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,

                        )
                    }
                }
                listOf(
                    WinampTitlebarSprites.options,
                    WinampTitlebarSprites.minimize,
                    WinampTitlebarSprites.shade,
                    WinampTitlebarSprites.close
                ).zip(WinampTitlebarSprites.targets).forEach { (source, target) ->
                    Canvas(
                        Modifier.offset(x = scale * target.x.toFloat(), y = scale * target.y.toFloat())
                            .size(width = scale * target.width.toFloat(), height = scale * target.height.toFloat())
                    ) {
                        if (source.fits(titlebarBitmap.width, titlebarBitmap.height)) {
                            drawImage(
                                titlebarBitmap,
                                srcOffset = IntOffset(source.x, source.y),
                                srcSize = IntSize(source.width, source.height),
                                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,

                            )
                        }
                    }
                }
            }

            val marqueeText = selectedTrack?.let { track ->
                if (track.artist.isBlank()) track.title else "${track.artist} - ${track.title}"
            } ?: "RETROAMP"
            if (textBitmap != null) {
                Canvas(
                    Modifier.offset(x = scale * 111f, y = scale * 27f)
                        .size(width = scale * 154f, height = scale * 6f)
                ) {
                    val glyphWidth = size.height * WinampBitmapFont.GLYPH_WIDTH / WinampBitmapFont.GLYPH_HEIGHT
                    val maxGlyphs = (size.width / glyphWidth).toInt().coerceAtLeast(0)
                    marqueeText.take(maxGlyphs).forEachIndexed { index, character ->
                        val source = WinampBitmapFont.glyph(character) ?: return@forEachIndexed
                        if (source.fits(textBitmap.width, textBitmap.height)) {
                            drawImage(
                                textBitmap,
                                srcOffset = IntOffset(source.x, source.y),
                                srcSize = IntSize(source.width, source.height),
                                dstOffset = IntOffset((index * glyphWidth).toInt(), 0),
                                dstSize = IntSize(glyphWidth.toInt().coerceAtLeast(1), size.height.toInt()),
filterQuality = FilterQuality.None,

                            )
                        }
                    }
                }
            } else {
                Text(
                    marqueeText,
                    color = Color(0xFF35F05A),
                    fontSize = 6.sp,
                    maxLines = 1,
                    modifier = Modifier.offset(x = scale * 111f, y = scale * 24f).width(scale * 154f)
                )
            }

            if (playPauseBitmap != null) {
                val indicator = when {
                    playing -> WinampPlaybackSprites.playing
                    playbackPaused -> WinampPlaybackSprites.paused
                    else -> WinampPlaybackSprites.stopped
                }
                Canvas(Modifier.offset(x = scale * WinampPlaybackSprites.mainIndicatorOffsetX, y = scale * WinampPlaybackSprites.mainIndicatorOffsetY).size(scale * 9f)) {
                    if (indicator.fits(playPauseBitmap.width, playPauseBitmap.height)) {
                        drawImage(
                            playPauseBitmap,
                            srcOffset = IntOffset(indicator.x, indicator.y),
                            srcSize = IntSize(indicator.width, indicator.height),
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                            filterQuality = FilterQuality.None
                        )
                    }
                }
                if (playing) {
                    val loadedIndicator = WinampPlaybackSprites.loaded
                    Canvas(Modifier.offset(x = scale * WinampPlaybackSprites.loadedIndicatorOffsetX, y = scale * WinampPlaybackSprites.mainIndicatorOffsetY).size(scale * 3f, scale * 9f)) {
                        if (loadedIndicator.fits(playPauseBitmap.width, playPauseBitmap.height)) {
                            drawImage(
                                playPauseBitmap,
                                srcOffset = IntOffset(loadedIndicator.x, loadedIndicator.y),
                                srcSize = IntSize(loadedIndicator.width, loadedIndicator.height),
                                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                                filterQuality = FilterQuality.None
                            )
                        }
                    }
                }
            }

            if (monoStereoBitmap != null) {
                val mono = SpriteRect(29, 12, 27, 12)
                val stereo = SpriteRect(0, 0, 29, 12)
                Canvas(Modifier.offset(x = scale * 212f, y = scale * 41f).size(scale * 27f, scale * 12f)) {
                    if (mono.fits(monoStereoBitmap.width, monoStereoBitmap.height)) {
                        drawImage(monoStereoBitmap, srcOffset = IntOffset(mono.x, mono.y),
                            srcSize = IntSize(mono.width, mono.height),
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,
)
                    }
                }
                Canvas(Modifier.offset(x = scale * 239f, y = scale * 41f).size(scale * 29f, scale * 12f)) {
                    if (stereo.fits(monoStereoBitmap.width, monoStereoBitmap.height)) {
                        drawImage(monoStereoBitmap, srcOffset = IntOffset(stereo.x, stereo.y),
                            srcSize = IntSize(stereo.width, stereo.height),
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,
)
                    }
                }
            }

            Canvas(
                Modifier.offset(x = scale * 24f, y = scale * 43f)
                    .size(width = scale * 78f, height = scale * 15f)
                    .clickable { waveformMode = !waveformMode }
            ) {
                drawRect(Color(visualizerColors.getOrElse(0) { 0xFF000000.toInt() }))
                if (waveformMode) {
                    val centerY = size.height / 2f
                    drawLine(Color(visualizerColors.getOrElse(19) { 0xFFD6D6DE.toInt() }).copy(alpha = 0.55f),
                        androidx.compose.ui.geometry.Offset(0f, centerY),
                        androidx.compose.ui.geometry.Offset(size.width, centerY), 1f)
                    val points = waveformPoints
                    for (index in 0 until points.lastIndex) {
                        val x1 = size.width * index / (points.size - 1)
                        val x2 = size.width * (index + 1) / (points.size - 1)
                        val y1 = centerY - points[index].coerceIn(-1f, 1f) * size.height * 0.46f
                        val y2 = centerY - points[index + 1].coerceIn(-1f, 1f) * size.height * 0.46f
                        drawLine(Color(visualizerColors.getOrElse(18) { 0xFFFFFFFF.toInt() }),
                            androidx.compose.ui.geometry.Offset(x1, y1),
                            androidx.compose.ui.geometry.Offset(x2, y2), 1.4f)
                    }
                } else {
                    val gap = size.width * 0.012f
                    val barWidth = (size.width - gap * (spectrumLevels.size - 1)) / spectrumLevels.size
                    spectrumLevels.forEachIndexed { index, level ->
                        val normalized = level.coerceIn(0f, 1f)
                        val x = index * (barWidth + gap)
                        val segments = 8
                        val segmentGap = size.height * 0.035f
                        val segmentHeight = (size.height - segmentGap * (segments - 1)) / segments
                        val activeSegments = (normalized * segments).roundToInt().coerceIn(0, segments)
                        for (segment in 0 until activeSegments) {
                            val colorIndex = 17 - (segment * 15f / (segments - 1)).roundToInt()
                            val top = size.height - (segment + 1) * segmentHeight - segment * segmentGap
                            drawRect(
                                color = Color(visualizerColors.getOrElse(colorIndex) { 0xFF24E65A.toInt() }),
                                topLeft = androidx.compose.ui.geometry.Offset(x, top),
                                size = androidx.compose.ui.geometry.Size(barWidth, segmentHeight)
                            )
                        }
                        if (activeSegments > 0) {
                            val peakTop = size.height - normalized * size.height
                            drawRect(
                                color = Color(visualizerColors.getOrElse(23) { 0xFF969696.toInt() }),
                                topLeft = androidx.compose.ui.geometry.Offset(x, peakTop),
                                size = androidx.compose.ui.geometry.Size(barWidth, 1f)
                            )
                        }
                    }
                }
            }
            if (numbersBitmap != null && WinampTimeDisplay.isVisible(playing, playbackPaused)) {
                val time = WinampMainSprites.time
                val timeDisplay = WinampTimeDisplay.from(
                    positionMs = playbackTimeSeconds * 1_000L,
                    durationMs = playbackDurationSeconds * 1_000L,
                    remaining = remainingTime
                )
                val digits = timeDisplay.digits
                digits.forEachIndexed { index, digit ->
                    val target = time.targets[index]
                    val source = time.digitSource(digit)
                    Canvas(
                        Modifier.offset(x = scale * target.x.toFloat(), y = scale * target.y.toFloat())
                            .size(width = scale * target.width.toFloat(), height = scale * target.height.toFloat())
                    ) {
                        drawImage(numbersBitmap, srcOffset = IntOffset(source.x, source.y),
                            srcSize = IntSize(source.width, source.height),
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,
)
                    }
                }
                Box(
                    Modifier.offset(x = scale * 39f, y = scale * 26f)
                        .size(width = scale * 59f, height = scale * 13f)
                        .clickable { remainingTime = !remainingTime },
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (timeDisplay.negative) {
                        Canvas(Modifier.size(width = scale * 5f, height = scale * 1f)) {
                            val minus = SpriteRect(20, 6, 5, 1)
                            if (minus.fits(numbersBitmap.width, numbersBitmap.height)) {
                                drawImage(numbersBitmap, srcOffset = IntOffset(minus.x, minus.y),
                                    srcSize = IntSize(minus.width, minus.height),
                                    dstSize = IntSize(size.width.toInt(), size.height.toInt().coerceAtLeast(1)),
filterQuality = FilterQuality.None,
)
                            }
                        }
                    }
                }
            }
            if (positionBitmap != null) {
                val seek = WinampMainSprites.position
                Canvas(
                    Modifier.offset(x = scale * seek.target.x.toFloat(), y = scale * seek.target.y.toFloat())
                        .size(width = scale * seek.target.width.toFloat(), height = scale * seek.target.height.toFloat())
                        .pointerInput(Unit) {
                            detectTapGestures { point -> onSeekTo((point.x / size.width).coerceIn(0f, 1f)) }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { point ->
                                    seekDragging = true
                                    onSeekTo((point.x / size.width).coerceIn(0f, 1f))
                                },
                                onDragEnd = { seekDragging = false },
                                onDragCancel = { seekDragging = false }
                            ) { change, _ ->
                                onSeekTo((change.position.x / size.width).coerceIn(0f, 1f))
                            }
                        }
                ) {
                    drawImage(positionBitmap, srcOffset = IntOffset(seek.trackSource.x, seek.trackSource.y),
                        srcSize = IntSize(seek.trackSource.width, seek.trackSource.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,
)
                    val thumb = seek.thumbLeft(positionProgress)
                    val thumbSource = if (seekDragging) seek.pressedThumbSource else seek.thumbSource
                    drawImage(positionBitmap, srcOffset = IntOffset(thumbSource.x, thumbSource.y),
                        srcSize = IntSize(thumbSource.width, thumbSource.height),
                        dstOffset = IntOffset((thumb.toFloat() * size.width / seek.target.width).toInt(), 0),
                        dstSize = IntSize((thumbSource.width.toFloat() * size.width / seek.target.width).toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,
)
                }
            }
            if (volumeBitmap != null) {
                val volume = WinampMainSprites.volume
                Canvas(
                    Modifier.offset(x = scale * volume.target.x.toFloat(), y = scale * volume.target.y.toFloat())
                        .size(width = scale * volume.target.width.toFloat(), height = scale * volume.target.height.toFloat())
                        .pointerInput(Unit) {
                            detectTapGestures { point -> onVolumeChange((point.x / size.width).coerceIn(0f, 1f)) }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { point ->
                                    volumeDragging = true
                                    onVolumeChange((point.x / size.width).coerceIn(0f, 1f))
                                },
                                onDragEnd = { volumeDragging = false },
                                onDragCancel = { volumeDragging = false }
                            ) { change, _ ->
                                onVolumeChange((change.position.x / size.width).coerceIn(0f, 1f))
                            }
                        }
                ) {
                    val frame = volume.frameSource(volumeLevel)
                    drawImage(volumeBitmap, srcOffset = IntOffset(frame.x, frame.y), srcSize = IntSize(frame.width, frame.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,
)
                    val thumb = volume.thumbLeft(volumeLevel)
                    val thumbSource = if (volumeDragging) volume.pressedThumbSource else volume.thumbSource
                    drawImage(volumeBitmap, srcOffset = IntOffset(thumbSource.x, thumbSource.y),
                        srcSize = IntSize(thumbSource.width, thumbSource.height),
                        dstOffset = IntOffset((thumb.toFloat() * size.width / volume.target.width).toInt(), 0),
                        dstSize = IntSize((thumbSource.width.toFloat() * size.width / volume.target.width).toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,
)
                }
            }
            if (balanceBitmap != null) {
                val balance = WinampMainSprites.balance
                Canvas(
                    Modifier.offset(x = scale * balance.target.x.toFloat(), y = scale * balance.target.y.toFloat())
                        .size(width = scale * balance.target.width.toFloat(), height = scale * balance.target.height.toFloat())
                        .pointerInput(Unit) {
                            detectTapGestures { point ->
                                onBalanceChange(((point.x / size.width) * 2f - 1f).coerceIn(-1f, 1f))
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { point ->
                                    balanceDragging = true
                                    onBalanceChange(((point.x / size.width) * 2f - 1f).coerceIn(-1f, 1f))
                                },
                                onDragEnd = { balanceDragging = false },
                                onDragCancel = { balanceDragging = false }
                            ) { change, _ ->
                                onBalanceChange(((change.position.x / size.width) * 2f - 1f).coerceIn(-1f, 1f))
                            }
                        }
                ) {
                    val frame = balance.frameSource(balanceLevel)
                    drawImage(balanceBitmap, srcOffset = IntOffset(frame.x, frame.y),
                        srcSize = IntSize(frame.width, frame.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,
)
                    val thumb = balance.thumbLeft(balanceLevel)
                    val thumbSource = if (balanceDragging) balance.pressedThumbSource else balance.thumbSource
                    drawImage(balanceBitmap, srcOffset = IntOffset(thumbSource.x, thumbSource.y),
                        srcSize = IntSize(thumbSource.width, thumbSource.height),
                        dstOffset = IntOffset((thumb.toFloat() * size.width / balance.target.width).toInt(), 0),
                        dstSize = IntSize((thumbSource.width.toFloat() * size.width / balance.target.width).toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,
)
                }
            }
            if (shuffleRepeatBitmap != null) {
                val toggles = listOf(
                    WinampToggleSprites.shuffle to shuffleEnabled to onToggleShuffle,
                    WinampToggleSprites.repeat to repeatEnabled to onToggleRepeat
                )
                toggles.forEach { (toggleState, action) ->
                    val (sprite, enabled) = toggleState
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val source = sprite.source(enabled, pressed)
                    Canvas(
                        Modifier.offset(x = scale * sprite.target.x.toFloat(), y = scale * sprite.target.y.toFloat())
                            .size(width = scale * sprite.target.width.toFloat(), height = scale * sprite.target.height.toFloat())
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = action
                            )
                    ) {
                        drawImage(shuffleRepeatBitmap, srcOffset = IntOffset(source.x, source.y),
                            srcSize = IntSize(source.width, source.height),
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,
)
                    }
                }
            }
            if (equalizerToggleBitmap != null) {
                val sprite = WinampToggleSprites.equalizer
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val source = sprite.source(equalizerVisible, pressed)
                Canvas(
                    Modifier.offset(x = scale * sprite.target.x.toFloat(), y = scale * sprite.target.y.toFloat())
                        .size(width = scale * sprite.target.width.toFloat(), height = scale * sprite.target.height.toFloat())
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onToggleEqualizer
                        )
                ) {
                    drawImage(equalizerToggleBitmap, srcOffset = IntOffset(source.x, source.y),
                        srcSize = IntSize(source.width, source.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,
)
                }
            }
            if (playlistToggleBitmap != null) {
                val sprite = WinampToggleSprites.playlist
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val source = sprite.source(playlistVisible, pressed)
                Canvas(
                    Modifier.offset(x = scale * sprite.target.x.toFloat(), y = scale * sprite.target.y.toFloat())
                        .size(width = scale * sprite.target.width.toFloat(), height = scale * sprite.target.height.toFloat())
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onTogglePlaylist
                        )
                ) {
                    drawImage(playlistToggleBitmap, srcOffset = IntOffset(source.x, source.y),
                        srcSize = IntSize(source.width, source.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,
)
                }
            }
            if (transportBitmap != null) {
                val spriteButtons = WinampTransportSprites.buttons
                val visibleButtons = spriteButtons.zip(WinampTransportActions.buttons).map { (sprite, action) ->
                    sprite to when (action) {
                        WinampTransportAction.PREVIOUS -> onPrevious
                        WinampTransportAction.PLAY -> onResumePlayback
                        WinampTransportAction.PAUSE -> onPausePlayback
                        WinampTransportAction.STOP -> onStop
                        WinampTransportAction.NEXT -> onNext
                    }
                }
                visibleButtons.forEach { (sprite, action) ->
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val source = if (pressed) sprite.pressedSource else sprite.normalSource
                    Canvas(
                        Modifier.offset(x = scale * sprite.target.x.toFloat(), y = scale * sprite.target.y.toFloat())
                            .size(width = scale * sprite.target.width.toFloat(), height = scale * sprite.target.height.toFloat())
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = action
                            )
                    ) {
                        drawImage(
                            image = transportBitmap,
                            srcOffset = IntOffset(source.x, source.y),
                            srcSize = IntSize(source.width, source.height),
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,

                        )
                    }
                }
            } else {
                Row(Modifier.fillMaxSize().padding(bottom = 5.dp), horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom) {
                    ClassicTransportButton("◀◀", palette, onPrevious)
                    ClassicTransportButton(if (playing) "Ⅱ" else "▶", palette, onPlayPause, true)
                    ClassicTransportButton("■", palette, onStop)
                    ClassicTransportButton("▶▶", palette, onNext)
                }
            }
        }
    } else ClassicWindowFrame("RETROAMP  •  MAIN PLAYER", palette, modifier) {
        Column(Modifier.fillMaxWidth().padding(7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth().background(Color(palette.display)).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(selectedTrack?.title ?: "RETROAMP", color = Color(palette.displayText),
                        fontSize = 13.sp, maxLines = 1,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    Text(selectedTrack?.artist ?: "CLASSIC AUDIO PLAYER",
                        color = Color(palette.displayText).copy(alpha = .8f), fontSize = 9.sp, maxLines = 1)
                }
                Text(if (playing) "▶" else "■", color = Color(palette.displayText), fontSize = 15.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    WinampTimeDisplay.from(
                        positionMs = playbackTimeSeconds * 1_000L,
                        durationMs = playbackDurationSeconds * 1_000L,
                        remaining = remainingTime
                    ).label,
                    color = Color(palette.accent), fontSize = 10.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    modifier = Modifier.clickable { remainingTime = !remainingTime }
                )
                Text(if (shuffleEnabled) "SHUFFLE" else "IN ORDER",
                    color = Color(palette.muted), fontSize = 8.sp)
                Text(if (repeatEnabled) "REPEAT ON" else "REPEAT OFF",
                    color = Color(palette.accent), fontSize = 8.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically) {
                ClassicTransportButton("◀◀", palette, onPrevious)
                ClassicTransportButton(if (playing) "Ⅱ" else "▶", palette, onPlayPause, true)
                ClassicTransportButton("■", palette, onStop)
                ClassicTransportButton("▶▶", palette, onNext)
            }
        }
    }
}

@Composable
private fun ClassicTransportButton(label: String, palette: SkinPalette,
    onClick: () -> Unit, highlighted: Boolean = false) {
    Text(label, color = if (highlighted) Color(palette.accent) else Color(palette.text),
        fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
        modifier = Modifier.clickable(onClick = onClick).background(Color(palette.row))
            .border(1.dp, Color(palette.muted).copy(alpha = .7f)).padding(horizontal = 10.dp, vertical = 3.dp))
}

@Composable
private fun ClassicEqualizerWindow(
    modifier: Modifier,
    palette: SkinPalette,
    artwork: ByteArray?,
    regionMask: List<SkinPolygon>?
) {
    val equalizerBitmap = remember(artwork) {
        artwork?.let { decodeSkinBitmap(it)?.asImageBitmap() }
    }
    val graphLinePalette = remember(equalizerBitmap) {
        val bitmap = equalizerBitmap
        val region = ClassicSkinRegions.equalizerGraphLineColors
        if (bitmap == null || !region.fits(bitmap.width, bitmap.height)) {
            emptyList()
        } else {
            val pixels = bitmap.toPixelMap()
            List(region.height) { index -> pixels[region.x, region.y + index] }
        }
    }
    val context = LocalContext.current
    var gains by remember { mutableStateOf(EqualizerSettings.gains().toList()) }
    var enabled by remember { mutableStateOf(EqualizerSettings.enabled) }
    var preampDb by remember { mutableStateOf(EqualizerSettings.preampDb) }
    var presetsExpanded by remember { mutableStateOf(false) }
    val selectedPresetName = EqualizerPresets.match(gains, preampDb)?.name
    val onInteractionSource = remember { MutableInteractionSource() }
    val onPressed by onInteractionSource.collectIsPressedAsState()
    val presetsInteractionSource = remember { MutableInteractionSource() }
    val presetsPressed by presetsInteractionSource.collectIsPressedAsState()

    val regionClip = regionMask?.let { Modifier.clip(WinampSkinRegionShape(it)) } ?: Modifier
    BoxWithConstraints(modifier.aspectRatio(275f / 116f).then(regionClip)) {
        val unit = maxWidth / 275f
        val backgroundRegion = ClassicSkinRegions.equalizerBackground
        val titleRegion = ClassicSkinRegions.equalizerTitlebarSelected
        val onRegion = when {
            enabled && onPressed -> ClassicSkinRegions.equalizerOnButtonSelectedPressed
            enabled -> ClassicSkinRegions.equalizerOnButtonSelected
            onPressed -> ClassicSkinRegions.equalizerOnButtonPressed
            else -> ClassicSkinRegions.equalizerOnButton
        }
        val graphRegion = ClassicSkinRegions.equalizerGraphBackground
        val presetsRegion = if (presetsPressed) ClassicSkinRegions.equalizerPresetsButtonPressed
            else ClassicSkinRegions.equalizerPresetsButton

        Canvas(Modifier.fillMaxSize()) {
            val bitmap = equalizerBitmap
            if (bitmap != null && backgroundRegion.fits(bitmap.width, bitmap.height)) {
                drawImage(
                    bitmap,
                    srcOffset = IntOffset(backgroundRegion.x, backgroundRegion.y),
                    srcSize = IntSize(backgroundRegion.width, backgroundRegion.height),
                    dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,

                )
                if (titleRegion.fits(bitmap.width, bitmap.height)) {
                    drawImage(
                        bitmap,
                        srcOffset = IntOffset(titleRegion.x, titleRegion.y),
                        srcSize = IntSize(titleRegion.width, titleRegion.height),
                        dstSize = IntSize((size.width * 275f / 275f).toInt(), (size.height * 14f / 116f).toInt()),
filterQuality = FilterQuality.None,

                    )
                }
                if (onRegion.fits(bitmap.width, bitmap.height)) {
                    drawImage(bitmap, srcOffset = IntOffset(onRegion.x, onRegion.y),
                        srcSize = IntSize(onRegion.width, onRegion.height),
                        dstOffset = IntOffset((size.width * 14f / 275f).toInt(), (size.height * 18f / 116f).toInt()),
                        dstSize = IntSize((size.width * 26f / 275f).toInt(), (size.height * 12f / 116f).toInt()),
filterQuality = FilterQuality.None,
)
                }
                if (ClassicSkinRegions.equalizerAutoButton.fits(bitmap.width, bitmap.height)) {
                    val region = ClassicSkinRegions.equalizerAutoButton
                    drawImage(bitmap, srcOffset = IntOffset(region.x, region.y),
                        srcSize = IntSize(region.width, region.height),
                        dstOffset = IntOffset((size.width * 40f / 275f).toInt(), (size.height * 18f / 116f).toInt()),
                        dstSize = IntSize((size.width * 32f / 275f).toInt(), (size.height * 12f / 116f).toInt()),
filterQuality = FilterQuality.None,
)
                }
                if (presetsRegion.fits(bitmap.width, bitmap.height)) {
                    drawImage(bitmap, srcOffset = IntOffset(presetsRegion.x, presetsRegion.y),
                        srcSize = IntSize(presetsRegion.width, presetsRegion.height),
                        dstOffset = IntOffset((size.width * 217f / 275f).toInt(), (size.height * 18f / 116f).toInt()),
                        dstSize = IntSize((size.width * 44f / 275f).toInt(), (size.height * 12f / 116f).toInt()),
filterQuality = FilterQuality.None,
)
                }
                if (graphRegion.fits(bitmap.width, bitmap.height)) {
                    drawImage(bitmap, srcOffset = IntOffset(graphRegion.x, graphRegion.y),
                        srcSize = IntSize(graphRegion.width, graphRegion.height),
                        dstOffset = IntOffset((size.width * 86f / 275f).toInt(), (size.height * 17f / 116f).toInt()),
                        dstSize = IntSize((size.width * 113f / 275f).toInt(), (size.height * 19f / 116f).toInt()),
filterQuality = FilterQuality.None,
)
                }
            } else {
                drawRect(Color(0xFF17232F))
                drawRect(Color(0xFF304354), size = androidx.compose.ui.geometry.Size(size.width, size.height * 14f / 116f))
            }

            val graphLeft = size.width * 86f / 275f
            val graphTop = size.height * 17f / 116f
            val graphWidth = size.width * 113f / 275f
            val graphHeight = size.height * 19f / 116f
            val points = EqualizerUiMath.curvePositions(gains)
            for (index in 0 until points.lastIndex) {
                val segmentY = (points[index] + points[index + 1]) / 2f
                val skinColor = graphLinePalette.getOrNull(
                    EqualizerUiMath.graphColorIndex(segmentY, graphLinePalette.size)
                ) ?: Color(0xFF43D66B)
                drawLine(
                    color = skinColor.copy(alpha = if (enabled) 0.95f else 0.35f),
                    start = androidx.compose.ui.geometry.Offset(
                        graphLeft + graphWidth * index / (points.size - 1),
                        graphTop + graphHeight * points[index]
                    ),
                    end = androidx.compose.ui.geometry.Offset(
                        graphLeft + graphWidth * (index + 1) / (points.size - 1),
                        graphTop + graphHeight * points[index + 1]
                    ),
                    strokeWidth = (size.width / 275f).coerceAtLeast(1f)
                )
            }
        }

        Box(
            Modifier.offset(x = unit * 14f, y = unit * 18f)
                .size(width = unit * 26f, height = unit * 12f)
                .clickable(
                    interactionSource = onInteractionSource,
                    indication = null
                ) {
                    enabled = !enabled
                    EqualizerSettings.enabled = enabled
                    EqualizerSettingsStore(context).save()
                }
        )

        Box(
            Modifier.offset(x = unit * 217f, y = unit * 18f)
                .size(width = unit * 44f, height = unit * 12f)
        ) {
            Box(
                Modifier.fillMaxSize().clickable(
                    interactionSource = presetsInteractionSource,
                    indication = null
                ) { presetsExpanded = true }
            )
            DropdownMenu(
                expanded = presetsExpanded,
                onDismissRequest = { presetsExpanded = false },
                modifier = Modifier
                    .background(Color(0xFF101A26))
                    .border(1.dp, Color(0xFF71879A))
            ) {
                EqualizerPresets.all.forEach { preset ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                (if (preset.name == selectedPresetName) "▶ " else "  ") + preset.name,
                                color = Color(if (preset.name == selectedPresetName) 0xFFFFD66B else 0xFFD5E0EA),
                                fontSize = 10.sp,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                        },
                        onClick = {
                            EqualizerSettings.setGains(preset.bandGainsDb.toFloatArray())
                            EqualizerSettings.preampDb = preset.preampDb
                            gains = preset.bandGainsDb
                            preampDb = preset.preampDb
                            EqualizerSettingsStore(context).save()
                            presetsExpanded = false
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Box(
            Modifier.offset(x = unit * 45f, y = unit * 36f)
                .size(width = unit * 22f, height = unit * 8f)
                .clickable {
                    val next = List(10) { 12f }
                    EqualizerSettings.setGains(next.toFloatArray())
                    gains = next
                    EqualizerSettingsStore(context).save()
                }
        )
        Box(
            Modifier.offset(x = unit * 45f, y = unit * 64f)
                .size(width = unit * 22f, height = unit * 8f)
                .clickable {
                    val next = List(10) { 0f }
                    EqualizerSettings.setGains(next.toFloatArray())
                    gains = next
                    EqualizerSettingsStore(context).save()
                }
        )
        Box(
            Modifier.offset(x = unit * 45f, y = unit * 95f)
                .size(width = unit * 22f, height = unit * 8f)
                .clickable {
                    val next = List(10) { -12f }
                    EqualizerSettings.setGains(next.toFloatArray())
                    gains = next
                    EqualizerSettingsStore(context).save()
                }
        )

        ClassicEqualizerSlider(
            label = "PRE",
            gainDb = preampDb,
            artwork = equalizerBitmap,
            modifier = Modifier.offset(x = unit * 21f, y = unit * 38f)
                .size(width = unit * 14f, height = unit * 63f)
        ) { next ->
            preampDb = next
            EqualizerSettings.preampDb = next
            EqualizerSettingsStore(context).save()
        }

        ClassicSkinRegions.equalizerBandPositions.forEachIndexed { index, x ->
            ClassicEqualizerSlider(
                label = EqualizerSettings.frequenciesHz[index].toInt().toString(),
                gainDb = gains[index],
                artwork = equalizerBitmap,
                modifier = Modifier.offset(x = unit * x.toFloat(), y = unit * 38f)
                    .size(width = unit * 14f, height = unit * 63f)
            ) { next ->
                EqualizerSettings.setBandGain(index, next)
                gains = gains.toMutableList().also { it[index] = next }
                EqualizerSettingsStore(context).save()
            }
        }
    }
}

@Composable
private fun ClassicEqualizerSlider(
    label: String,
    gainDb: Float,
    artwork: androidx.compose.ui.graphics.ImageBitmap?,
    modifier: Modifier,
    onGainChange: (Float) -> Unit
) {
    var dragging by remember(label) { mutableStateOf(false) }
    val latestGainDb = rememberUpdatedState(gainDb)
    val latestOnGainChange = rememberUpdatedState(onGainChange)

    Box(
        modifier
            .pointerInput(label) {
                detectDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false }
                ) { change, drag ->
                    change.consume()
                    latestOnGainChange.value(
                        EqualizerUiMath.gainAfterDrag(
                            latestGainDb.value,
                            drag.y,
                            size.height * 62f / 63f,
                            size.height * 11f / 63f
                        )
                    )
                }
            }
            .pointerInput(label) {
                detectTapGestures { point ->
                    latestOnGainChange.value(
                        EqualizerUiMath.gainAtPosition(
                            point.y,
                            size.height * 62f / 63f,
                            size.height * 11f / 63f
                        )
                    )
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val track = ClassicSkinRegions.equalizerTrack(gainDb)
            if (artwork != null && track.fits(artwork.width, artwork.height)) {
                drawImage(
                    artwork,
                    srcOffset = IntOffset(track.x, track.y),
                    srcSize = IntSize(track.width, track.height),
                    dstSize = IntSize(size.width.toInt(), size.height.toInt()),
filterQuality = FilterQuality.None,

                )
            } else {
                drawLine(
                    Color(0xFF536171),
                    androidx.compose.ui.geometry.Offset(size.width / 2f, 0f),
                    androidx.compose.ui.geometry.Offset(size.width / 2f, size.height),
                    strokeWidth = (size.width * 0.22f).coerceAtLeast(1f)
                )
            }

            val thumbHeight = size.height * 11f / 63f
            val thumbWidth = size.width * 11f / 14f
            val sliderTravel = (size.height * 62f / 63f - thumbHeight).coerceAtLeast(0f)
            val thumbTop = (1f - EqualizerUiMath.levelFraction(gainDb)) * sliderTravel
            val thumbLeft = (size.width - thumbWidth) / 2f
            val thumbRegion = if (dragging) ClassicSkinRegions.equalizerSliderThumbPressed
                else ClassicSkinRegions.equalizerSliderThumb
            if (artwork != null && thumbRegion.fits(artwork.width, artwork.height)) {
                drawImage(
                    artwork,
                    srcOffset = IntOffset(thumbRegion.x, thumbRegion.y),
                    srcSize = IntSize(thumbRegion.width, thumbRegion.height),
                    dstOffset = IntOffset(thumbLeft.toInt(), thumbTop.toInt()),
                    dstSize = IntSize(thumbWidth.toInt().coerceAtLeast(1), thumbHeight.toInt().coerceAtLeast(1)),
filterQuality = FilterQuality.None,

                )
            } else {
                drawRect(
                    Color(0xFFB8C2CC),
                    topLeft = androidx.compose.ui.geometry.Offset(thumbLeft, thumbTop),
                    size = androidx.compose.ui.geometry.Size(thumbWidth, thumbHeight)
                )
            }
        }
    }
}

@Composable
private fun ClassicPlaylistSideRail(
    tileArtwork: androidx.compose.ui.graphics.ImageBitmap,
    modifier: Modifier = Modifier,
    thumbArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    pressedThumbArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    scrollFraction: Float = 0f,
    itemCount: Int = 0,
    scale: Float = 1f,
    onScrollToFraction: (Float) -> Unit = {}
) {
    var dragging by remember { mutableStateOf(false) }
    val updateScroll by rememberUpdatedState(onScrollToFraction)
    Canvas(modifier.fillMaxHeight()
        .pointerInput(itemCount) {
            detectTapGestures { point ->
                updateScroll((point.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f))
            }
        }
        .pointerInput(itemCount) {
            detectDragGestures(
                onDragStart = { point ->
                    dragging = true
                    updateScroll((point.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f))
                },
                onDragEnd = { dragging = false },
                onDragCancel = { dragging = false }
            ) { change, _ ->
                updateScroll((change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f))
                change.consume()
            }
        }) {
        val tileHeight = (ClassicSkinRegions.playlistSideRailTileHeight.dp * scale).toPx()
        val tileWidth = size.width.toInt().coerceAtLeast(1)
        var y = 0f
        while (y < size.height) {
            drawImage(
                tileArtwork,
                dstOffset = IntOffset(0, y.toInt()),
                dstSize = IntSize(tileWidth, tileHeight.toInt().coerceAtLeast(1)),
filterQuality = FilterQuality.None,

            )
            y += tileHeight
        }
        val activeThumb = if (dragging) pressedThumbArtwork ?: thumbArtwork else thumbArtwork
        if (activeThumb != null && size.height > 0f) {
            val thumbWidth = (activeThumb.width.dp * scale).toPx()
            val thumbHeight = (activeThumb.height.dp * scale).toPx()
            val thumbX = (5.dp * scale).toPx()
            val thumbY = (size.height - thumbHeight).coerceAtLeast(0f) * scrollFraction.coerceIn(0f, 1f)
            drawImage(
                activeThumb,
                dstOffset = IntOffset(thumbX.toInt(), thumbY.toInt()),
                dstSize = IntSize(thumbWidth.toInt(), thumbHeight.toInt()),
filterQuality = FilterQuality.None,

            )
        }
    }
}

@Composable
private fun ClassicPlaylistWindow(
    modifier: Modifier, palette: SkinPalette, playlistSkinColors: PlaylistSkinColors,
    tracks: List<Track>, selectedTrack: Track?,
    onTrackSelected: (Track) -> Unit, onAddFolder: () -> Unit, onAddFiles: () -> Unit,
    onRescan: () -> Unit, onRemoveTrack: (Int) -> Unit,
    onRemoveTracks: (List<Int>) -> Unit, onMoveSelectedTracks: (Int, List<String>) -> Unit,
    onSortTracks: (PlaylistSortMode) -> Unit, artwork: ByteArray?, onNewPlaylist: () -> Unit
) {
    val titleArtwork = remember(artwork) { artwork?.let(::decodeClassicPlaylistHeader) }
    val bottomBarArtwork = remember(artwork) { artwork?.let(::decodeClassicPlaylistBottomBar) }
    val leftBorderArtwork = remember(artwork) { artwork?.let { decodeClassicPlaylistSpriteRegion(it, ClassicSkinRegions.playlistLeftBorder) } }
    val rightRailArtwork = remember(artwork) { artwork?.let(::decodeClassicPlaylistRightRail) }
    val scrollbarThumbArtwork = remember(artwork) { artwork?.let { decodeClassicPlaylistSpriteRegion(it, ClassicSkinRegions.playlistScrollbarThumb) } }
    val scrollbarThumbPressedArtwork = remember(artwork) { artwork?.let { decodeClassicPlaylistSpriteRegion(it, ClassicSkinRegions.playlistScrollbarThumbPressed) } }
    val addButtonArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistAddButton) } }
    val addButtonPressedArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistAddButtonPressed) } }
    val removeButtonArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistRemoveButton) } }
    val removeButtonPressedArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistRemoveButtonPressed) } }
    val sortButtonArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistSortButton) } }
    val sortButtonPressedArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistSortButtonPressed) } }
    val selectionButtonArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistSelectionButton) } }
    val selectionButtonPressedArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistSelectionButtonPressed) } }
    var selectionMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(PlaylistSortMode.TITLE) }
    val selectedUris = remember { mutableStateListOf<String>() }
    val selectedIndices = PlaylistRules.selectedIndices(tracks, selectedUris) { it.uri.toString() }
    LaunchedEffect(tracks) {
        val availableUris = tracks.map { it.uri.toString() }.toSet()
        selectedUris.retainAll(availableUris)
        if (tracks.isEmpty()) selectionMode = false
    }
    val playlistState = rememberLazyListState()
    val playlistScrollScope = rememberCoroutineScope()
    val playingIndex = tracks.indexOfFirst { it.uri == selectedTrack?.uri }
    val visibleTracks = PlaylistRules.filterTracks(tracks, searchQuery) { "${it.title} ${it.artist}" }
    val visibleSelectedCount = visibleTracks.count { it.uri.toString() in selectedUris }
    val visibleSelectedUris = visibleTracks.map { it.uri.toString() }.filter { it in selectedUris }
    val visibleSelectedIndices = PlaylistRules.selectedVisibleIndices(
        tracks, visibleTracks, selectedUris.toList()
    ) { it.uri.toString() }
    val visiblePlayingIndex = visibleTracks.indexOfFirst { it.uri == selectedTrack?.uri }
    val totalDuration = PlaylistDurationDisplay.format(tracks.sumOf { it.durationMs.coerceAtLeast(0L) })
    LaunchedEffect(selectedTrack?.uri, visibleTracks) {
        if (visiblePlayingIndex >= 0) playlistState.animateScrollToItem(visiblePlayingIndex)
        else playlistState.scrollToItem(0)
    }
    BoxWithConstraints(modifier) {
        val scale = ClassicSkinRegions.playlistScaleForWidth(maxWidth.value)
        ClassicWindowFrame("WINAMP PLAYLIST EDITOR", palette, Modifier.fillMaxSize(), titleArtwork = titleArtwork,
            titleBarHeight = (ClassicSkinRegions.playlistHeaderHeight * scale).dp,
            frameScale = scale) {
        Box(Modifier.fillMaxSize().background(Color(playlistSkinColors.normalBackground))) {
            if (bottomBarArtwork != null) {
                Image(
                    bitmap = bottomBarArtwork,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxWidth().height(ClassicSkinRegions.playlistBottomBarHeight.dp * scale)
                        .align(Alignment.BottomCenter),
filterQuality = FilterQuality.None,

                )
            }
            Column(Modifier.fillMaxSize().padding(4.dp * scale)) {
            Row(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(Color(playlistSkinColors.normalBackground), Color(playlistSkinColors.normalBackground))))
                .padding(horizontal = 5.dp * scale, vertical = 4.dp * scale), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(" #    TITLE", color = Color(playlistSkinColors.normalText), fontSize = 8.sp * scale,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                Text(if (searchQuery.isBlank()) "${tracks.size} ITEMS" else "${visibleTracks.size}/${tracks.size} ITEMS", color = Color(playlistSkinColors.normalText), fontSize = 8.sp * scale)
            }
            BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().height(34.dp * scale)
                    .background(Color(playlistSkinColors.normalBackground), RoundedCornerShape(2.dp * scale))
                    .border(1.dp * scale, Color(playlistSkinColors.normalText).copy(alpha = 0.55f), RoundedCornerShape(2.dp * scale))
                    .padding(horizontal = 7.dp * scale, vertical = 7.dp * scale),
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 9.sp * scale, color = Color(playlistSkinColors.normalText),
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                ),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(Color(playlistSkinColors.normalText)),
                decorationBox = { innerTextField ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text("SEARCH TITLE / ARTIST", fontSize = 8.sp * scale,
                                    color = Color(playlistSkinColors.normalText).copy(alpha = 0.55f),
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                            }
                            innerTextField()
                        }
                        if (searchQuery.isNotEmpty()) {
                            Text("×", color = Color(playlistSkinColors.normalText), fontSize = 15.sp * scale,
                                modifier = Modifier.clickable { searchQuery = "" }
                                    .padding(start = 8.dp * scale))
                        }
                    }
                }
            )
            Row(Modifier.fillMaxWidth().background(Color(playlistSkinColors.normalBackground)).padding(horizontal = 5.dp * scale, vertical = 3.dp * scale)) {
                Text("FILE", color = Color(playlistSkinColors.normalText), fontSize = 7.sp * scale, modifier = Modifier.weight(1f))
                Text("LENGTH", color = Color(playlistSkinColors.normalText), fontSize = 7.sp * scale)
            }
            if (tracks.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth().background(Color(playlistSkinColors.normalBackground)),
                    contentAlignment = Alignment.Center) {
                    Text("ADD MUSIC FILES OR FOLDERS", color = Color(playlistSkinColors.normalText), fontSize = 9.sp * scale)
                }
            } else {
                Row(Modifier.weight(1f).fillMaxWidth().background(Color(playlistSkinColors.normalBackground))
                    .border(1.dp * scale, Color(playlistSkinColors.normalText).copy(alpha = 0.45f))) {
                    if (leftBorderArtwork != null) {
                        ClassicPlaylistSideRail(leftBorderArtwork, Modifier.width(12.dp * scale), scale = scale)
                    }
                    if (visibleTracks.isEmpty()) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("NO MATCHING TRACKS", color = Color(playlistSkinColors.normalText), fontSize = 9.sp * scale)
                        }
                    } else LazyColumn(state = playlistState, modifier = Modifier.weight(1f).fillMaxHeight()) {
                    itemsIndexed(visibleTracks, key = { _, track -> track.uri.toString() }) { visibleIndex, track ->
                        val index = tracks.indexOfFirst { it.uri == track.uri }
                        val current = track.uri == selectedTrack?.uri
                        val selected = track.uri.toString() in selectedUris
                        Row(Modifier.fillMaxWidth()
                            .background(if (selected) Color(playlistSkinColors.selectedBackground) else Color(playlistSkinColors.normalBackground))
                            .clickable(role = Role.Button) {
                                if (selectionMode) {
                                    val updated = PlaylistRules.toggleSelection(selectedUris.toList(), track.uri.toString())
                                    selectedUris.clear()
                                    selectedUris.addAll(updated)
                                } else onTrackSelected(track)
                            }
                            .semantics {
                                contentDescription = buildString {
                                    append(track.title)
                                    if (track.artist.isNotBlank()) append(", by ${track.artist}")
                                    append(", ${PlaylistDurationDisplay.format(track.durationMs)}")
                                    if (current) append(", currently playing")
                                    if (selected) append(", selected")
                                }
                            }
                            .padding(horizontal = 5.dp * scale, vertical = 3.dp * scale),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(if (current) "▶" else "%02d.".format(index + 1),
                                color = if (current) Color(playlistSkinColors.currentText) else Color(playlistSkinColors.normalText),
                                fontSize = 8.sp * scale, modifier = Modifier.width(28.dp * scale))
                            Text(track.title + if (track.artist.isNotBlank()) "  —  " + track.artist else "",
                                color = if (current) Color(playlistSkinColors.currentText) else Color(playlistSkinColors.normalText),
                                fontSize = 8.sp * scale, maxLines = 1,
                                modifier = Modifier.weight(1f).basicMarquee(iterations = Int.MAX_VALUE))
                            val seconds = (track.durationMs / 1000L).coerceAtLeast(0L)
                            Text("%d:%02d".format(seconds / 60L, seconds % 60L),
                                color = Color(playlistSkinColors.normalText), fontSize = 8.sp * scale)                        }
                    }
                    }
                    if (rightRailArtwork != null) {
                        ClassicPlaylistSideRail(
                            rightRailArtwork,
                            Modifier.width(ClassicSkinRegions.playlistRightRailWidth.dp * scale),
                            scale = scale,
                            thumbArtwork = scrollbarThumbArtwork,
                            pressedThumbArtwork = scrollbarThumbPressedArtwork,
                            scrollFraction = PlaylistScrollMath.fraction(
                                playlistState.firstVisibleItemIndex, visibleTracks.size
                            ),
                            itemCount = visibleTracks.size,
                            onScrollToFraction = { fraction ->
                                playlistScrollScope.launch {
                                    playlistState.scrollToItem(
                                        PlaylistScrollMath.targetIndex(fraction, visibleTracks.size)
                                    )
                                }
                            }
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp * scale), horizontalArrangement = Arrangement.spacedBy(3.dp * scale)) {
                ClassicTool("ADD", palette, scale = scale, iconArtwork = addButtonArtwork, pressedIconArtwork = addButtonPressedArtwork, onClick = onAddFiles)
                ClassicTool(
                    "REM", palette, scale = scale, iconArtwork = removeButtonArtwork, pressedIconArtwork = removeButtonPressedArtwork,
                    enabled = if (selectionMode) visibleSelectedIndices.isNotEmpty() else playingIndex >= 0,
                    onClick = {
                        if (selectionMode) {
                            onRemoveTracks(visibleSelectedIndices)
                            selectedUris.clear()
                            selectionMode = false
                        } else if (playingIndex >= 0) onRemoveTrack(playingIndex)
                    }
                )
                if (selectionMode) {
                    ClassicTool("UP", palette, scale = scale, enabled = visibleSelectedIndices.any { it > 0 && tracks[it - 1].uri.toString() !in selectedUris }) {
                        onMoveSelectedTracks(-1, visibleSelectedUris)
                    }
                    ClassicTool("DOWN", palette, scale = scale, enabled = visibleSelectedIndices.any { it < tracks.lastIndex && tracks[it + 1].uri.toString() !in selectedUris }) {
                        onMoveSelectedTracks(1, visibleSelectedUris)
                    }
                    ClassicTool(
                        if (visibleTracks.isNotEmpty() && visibleSelectedCount == visibleTracks.size) "NONE" else "ALL",
                        palette,
                        scale = scale,
                        iconArtwork = selectionButtonArtwork,
                        pressedIconArtwork = selectionButtonPressedArtwork,
                        enabled = visibleTracks.isNotEmpty(),
                        onClick = {
                            val updated = PlaylistRules.toggleSelectAll(
                                selectedUris.toList(), visibleTracks.map { it.uri.toString() }
                            )
                            selectedUris.clear()
                            selectedUris.addAll(updated)
                        }
                    )
                }
                ClassicTool(
                    if (selectionMode) "DONE" else "SEL", palette, scale = scale,
                    enabled = tracks.isNotEmpty(),
                    onClick = {
                        if (selectionMode) {
                            selectionMode = false
                            selectedUris.clear()
                        } else selectionMode = true
                    }
                )
                ClassicTool("DIR", palette, scale = scale, onClick = onAddFolder)
                ClassicTool("SCAN", palette, scale = scale, onClick = onRescan)
                ClassicTool(sortMode.name, palette, scale = scale, iconArtwork = sortButtonArtwork, pressedIconArtwork = sortButtonPressedArtwork, enabled = tracks.size > 1) { sortMode = PlaylistSortMode.values()[(sortMode.ordinal + 1) % PlaylistSortMode.values().size]; onSortTracks(sortMode) }
                Spacer(Modifier.weight(1f))
                ClassicTool("NEW", palette, scale = scale, onClick = onNewPlaylist)
            }
            Row(Modifier.fillMaxWidth().padding(top = 3.dp * scale), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (selectionMode) "${selectedIndices.size} SELECTED / ${tracks.size} TRACKS" else "${tracks.size} TRACKS  •  TOTAL $totalDuration", color = Color(playlistSkinColors.normalText), fontSize = 7.sp * scale)
                Text(if (playingIndex >= 0) "▶ PLAYING ${playingIndex + 1}/${tracks.size}" else "STOPPED",
                    color = Color(0xFF91CBA0), fontSize = 7.sp * scale)
            }
            }
        }
    }
    }
}

@Composable
private fun ClassicLibraryWindow(
    palette: SkinPalette, tracks: List<Track>, selectedTrack: Track?, collections: List<MusicCollection>,
    folderCount: Int, fileCount: Int, onTrackSelected: (Track) -> Unit,
    onSelectCollection: (MusicCollection) -> Unit, onDeleteCollection: (MusicCollection) -> Unit,
    onRenameCollection: (MusicCollection) -> Unit, onRescan: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filteredTracks = remember(tracks, query) {
        tracks.filter { track -> TrackSearch.matches(query, track.title, track.artist, track.album) }
    }
    ClassicWindowFrame("MEDIA LIBRARY", palette, Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().background(Color(0xFF111A24)).padding(6.dp)) {
            Row(Modifier.fillMaxWidth()
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF304B68), Color(0xFF1B3047))))
                .border(1.dp, Color(0xFF526D85)).padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("LOCAL MUSIC DATABASE", color = Color(0xFFE2EAF2), fontSize = 9.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                Spacer(Modifier.weight(1f))
                Text("${tracks.size} TRACKS", color = Color(0xFFB8D0E6), fontSize = 8.sp)
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("$folderCount FOLDERS", color = Color(0xFF91A5B8), fontSize = 8.sp)
                Text("$fileCount FILES", color = Color(0xFF91A5B8), fontSize = 8.sp)
                Text("${filteredTracks.size} MATCHES", color = Color(palette.accent), fontSize = 8.sp)
            }
            TextField(value = query, onValueChange = { query = it }, singleLine = true,
                label = { Text("Search title, artist or album") },
                modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFF40566B)))
            Row(Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 3.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("PLAYLISTS & LIBRARIES", color = Color(palette.accent), fontSize = 8.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                ClassicTool("RESCAN", palette, onClick = onRescan)
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth()
                .background(Color(0xFF080D13)).border(1.dp, Color(0xFF344657))) {
                itemsIndexed(collections, key = { _, item -> item.id }) { index, collection ->
                    Row(Modifier.fillMaxWidth()
                        .background(if (index % 2 == 0) Color(0xFF172431) else Color(0xFF101B26))
                        .clickable { onSelectCollection(collection) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(if (collection.isLibrary) "▣" else "♫",
                            color = Color(palette.accent), fontSize = 10.sp,
                            modifier = Modifier.width(20.dp))
                        Text(collection.name, color = Color(0xFFD5E0EA), fontSize = 9.sp,
                            modifier = Modifier.weight(1f), maxLines = 1)
                        Text("${collection.trackUris.size}", color = Color(0xFF9BB1C5), fontSize = 8.sp)
                        if (!collection.isLibrary) {
                            TextButton(
                                onClick = { onRenameCollection(collection) },
                                modifier = Modifier.width(34.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) { Text("✎", color = Color(0xFFB8D0E6), fontSize = 11.sp) }
                            TextButton(
                                onClick = { onDeleteCollection(collection) },
                                modifier = Modifier.width(34.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) { Text("×", color = Color(0xFFE59A9A), fontSize = 14.sp) }
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth()
                        .background(androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(Color(0xFF304B68), Color(0xFF1B3047))))
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TRACKS", color = Color(0xFFE2EAF2), fontSize = 8.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        Text("${filteredTracks.size} / ${tracks.size}", color = Color(0xFFB8D0E6), fontSize = 8.sp)
                    }
                }
                itemsIndexed(filteredTracks, key = { _, track -> "library-" + track.uri }) { index, track ->
                    val current = track.uri == selectedTrack?.uri
                    Row(
                        Modifier.fillMaxWidth()
                            .background(if (current) Color(0xFF29445B) else if (index % 2 == 0)
                                Color(0xFF0C141D) else Color(0xFF101A25))
                            .clickable(role = Role.Button) { onTrackSelected(track) }
                            .semantics {
                                contentDescription = buildString {
                                    append(track.title)
                                    if (track.artist.isNotBlank()) append(", by ${track.artist}")
                                    if (track.album.isNotBlank()) append(", album ${track.album}")
                                    append(", ${PlaylistDurationDisplay.format(track.durationMs)}")
                                    if (current) append(", currently playing")
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (current) "▶" else "%02d".format(index + 1),
                            color = Color(if (current) 0xFF8FE5A0 else 0xFF8297AA),
                            fontSize = 8.sp, modifier = Modifier.width(23.dp))
                        Column(Modifier.weight(1f)) {
                            Text(track.title, color = Color(if (current) 0xFFE3F4E7 else 0xFFD0DCE7),
                                fontSize = 9.sp, maxLines = 1)
                            if (track.artist.isNotBlank()) {
                                Text(track.artist, color = Color(if (current) 0xFFB9DCC0 else 0xFF8294A6),
                                    fontSize = 7.sp, maxLines = 1)
                            }
                        }
                        val seconds = (track.durationMs / 1000L).coerceAtLeast(0L)
                        Text("%d:%02d".format(seconds / 60L, seconds % 60L),
                            color = Color(0xFF9AAABD), fontSize = 8.sp)
                    }
                }
                if (filteredTracks.isEmpty()) {
                    item { Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                        Text("NO MATCHING TRACKS", color = Color(0xFF8294A6), fontSize = 9.sp)
                    } }
                }
            }
        }
    }
}

@Composable
private fun ClassicTool(
    label: String, palette: SkinPalette,
    iconArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    pressedIconArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    scale: Float = 1f,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val foreground = if (enabled) Color(palette.accent) else Color(0xFF657586)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Box(
        Modifier
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF354B60), Color(0xFF172635))
                )
            )
            .border(1.dp * scale, Color(palette.muted).copy(alpha = if (enabled) .85f else .35f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = when (label) {
                "ADD" -> "Add audio files"
                "REM" -> "Remove selected tracks"
                "SEL" -> "Enter multi-select mode"
                "DONE" -> "Exit multi-select mode"
                "ALL" -> "Select all playlist tracks"
                "NONE" -> "Clear playlist selection"
                "DIR" -> "Add music folder"
                "SCAN" -> "Rescan music library"
                "SORT" -> "Sort playlist"
                "TITLE" -> "Sort playlist by title"
                "ARTIST" -> "Sort playlist by artist"
                "DURATION" -> "Sort playlist by duration"
                "NEW" -> "Create playlist"
                else -> label
            } }
            .padding(horizontal = 7.dp * scale, vertical = 5.dp * scale),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp * scale)) {
            if (iconArtwork != null) Image(
                if (pressed) pressedIconArtwork ?: iconArtwork else iconArtwork,
                contentDescription = null,
                modifier = Modifier.size(22.dp * scale, 18.dp * scale),
                contentScale = ContentScale.FillBounds,
filterQuality = FilterQuality.None,

            )
            Text(
                label,
                color = foreground,
                fontSize = 8.sp * scale,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun ClassicWindowTabs(
    palette: SkinPalette, selected: RetroAmpWindow, onSelect: (RetroAmpWindow) -> Unit,
    onCreateLibrary: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth()
            .background(Color(0xFF111A24))
            .border(1.dp, Color(palette.muted))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        listOf(
            RetroAmpWindow.MAIN to "MAIN",
            RetroAmpWindow.EQUALIZER to "EQ",
            RetroAmpWindow.PLAYLIST to "PLAYLIST",
            RetroAmpWindow.LIBRARY to "LIBRARY"
        ).forEach { (window, label) ->
            val active = selected == window
            Box(
                Modifier.weight(1f)
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            if (active) listOf(Color(0xFF42617D), Color(0xFF20364B))
                            else listOf(Color(0xFF344657), Color(0xFF1A2937))
                        )
                    )
                    .border(1.dp, if (active) Color(palette.accent) else Color(0xFF536475))
                    .clickable(role = Role.Tab) { onSelect(window) }
                    .semantics { this.selected = active }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = Color(if (active) 0xFFFFFFFF.toInt() else palette.text),
                    fontSize = 9.sp,
                    fontWeight = if (active) androidx.compose.ui.text.font.FontWeight.Bold
                        else androidx.compose.ui.text.font.FontWeight.Normal,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun CreateCollectionDialog(
    isLibrary: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isLibrary) "Create music library" else "Create playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(value = name, onValueChange = { name = it.take(48) }, label = { Text("Name") }, singleLine = true)
                Text("Tracks currently shown in the player will be saved in this collection.", fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name) }, enabled = name.isNotBlank()) { Text("SAVE") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } }
    )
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
                    onSave(name, SkinPalette.fromHex(backgroundHex, panelHex, accentHex, textHex))
                } catch (_: IllegalArgumentException) {
                    error = "Use valid #RRGGBB color values."
                }
            }, enabled = name.isNotBlank()) { Text("SAVE") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } }
    )
}

@Composable
private fun PlayerButton(label: String, palette: SkinPalette, onClick: () -> Unit) {
    Text(label, color = Color(palette.text), fontSize = 23.sp, modifier = Modifier.clickable(onClick = onClick).padding(horizontal = 4.dp))
}