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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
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
    private var skins by mutableStateOf<List<SkinDefinition>>(emptyList())
    private var selectedSkin by mutableStateOf(SkinCatalog.builtIns.first())
    private var mainSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var transportSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var positionSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var volumeSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var balanceSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var numbersSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var shuffleRepeatSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var equalizerToggleSkinArtwork by mutableStateOf<ByteArray?>(null)
    private var playlistToggleSkinArtwork by mutableStateOf<ByteArray?>(null)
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
                        skins = skins,
                        selectedSkin = selectedSkin,
                        mainSkinArtwork = mainSkinArtwork,
                        transportSkinArtwork = transportSkinArtwork,
                        positionSkinArtwork = positionSkinArtwork,
                        volumeSkinArtwork = volumeSkinArtwork,
                        balanceSkinArtwork = balanceSkinArtwork,
                        balanceLevel = playbackBalance,
                        numbersSkinArtwork = numbersSkinArtwork,
                        shuffleRepeatSkinArtwork = shuffleRepeatSkinArtwork,
                        equalizerToggleSkinArtwork = equalizerToggleSkinArtwork,
                        playlistToggleSkinArtwork = playlistToggleSkinArtwork,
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
                        onSortTracks = ::sortTracksAlphabetically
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
        persistPlaybackQueue()
        persistPlaybackSession()
    }

    private fun togglePlayback() {
        audioPlayer.toggle()
        playing = audioPlayer.isPlaying()
        persistPlaybackSession()
    }

    private fun resumePlayback() {
        audioPlayer.resume()
        playing = audioPlayer.isPlaying()
        persistPlaybackSession()
    }

    private fun pausePlayback() {
        audioPlayer.pause()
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
        transportSkinArtwork = skinStore.skinAsset(selectedSkin.id, "cbuttons.bmp")
        positionSkinArtwork = skinStore.skinAsset(selectedSkin.id, "posbar.bmp")
        volumeSkinArtwork = skinStore.skinAsset(selectedSkin.id, "volume.bmp")
        balanceSkinArtwork = skinStore.skinAsset(selectedSkin.id, "balance.bmp") ?: skinStore.skinAsset(selectedSkin.id, "volume.bmp")
        numbersSkinArtwork = skinStore.skinAsset(selectedSkin.id, "numbers.bmp")
        shuffleRepeatSkinArtwork = skinStore.skinAsset(selectedSkin.id, "shufrep.bmp")
        equalizerToggleSkinArtwork = skinStore.skinAsset(selectedSkin.id, "eqmain.bmp")
        playlistToggleSkinArtwork = skinStore.skinAsset(selectedSkin.id, "pledit.bmp")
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
        val uniqueIndices = indices.distinct()
        uniqueIndices.sortedDescending().forEach { index -> removeTrack(index) }
        toast("Removed ${' {
        if (tracks.size < 2) return
        val currentId = audioPlayer.currentMediaId()
        val current = tracks.firstOrNull { it.id.toString() == currentId } ?: selectedTrack
        val position = audioPlayer.currentPosition()
        val wasPlaying = audioPlayer.isPlaying()
        tracks = PlaylistRules.sortTracks(tracks) { it.title }
        persistPlaybackQueue()
        if (current != null && tracks.any { it.uri == current.uri }) {
            audioPlayer.replaceQueue(tracks, current, position, wasPlaying)
            selectedTrack = current
        }
        persistPlaybackSession()
        toast("Playlist sorted by title")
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
    tracks: List<Track>, libraryTracks: List<Track>, selectedTrack: Track?, playing: Boolean,
    skins: List<SkinDefinition>, selectedSkin: SkinDefinition, mainSkinArtwork: ByteArray?, transportSkinArtwork: ByteArray?,
    positionSkinArtwork: ByteArray?, positionProgress: Float,
    volumeSkinArtwork: ByteArray?, volumeLevel: Float, balanceSkinArtwork: ByteArray?, balanceLevel: Float, numbersSkinArtwork: ByteArray?, playbackTimeSeconds: Long, playbackDurationSeconds: Long,
    shuffleRepeatSkinArtwork: ByteArray?, equalizerToggleSkinArtwork: ByteArray?, playlistToggleSkinArtwork: ByteArray?,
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
    onSortTracks: () -> Unit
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
                        ClassicPlayerWindow(Modifier.fillMaxWidth(), palette, selectedTrack, playing, mainSkinArtwork, transportSkinArtwork, positionSkinArtwork, positionProgress, volumeSkinArtwork, volumeLevel, balanceSkinArtwork, balanceLevel, numbersSkinArtwork, playbackTimeSeconds, playbackDurationSeconds, shuffleRepeatSkinArtwork, equalizerToggleSkinArtwork, playlistToggleSkinArtwork, shuffleEnabled, repeatEnabled, showEqualizerWindow, showPlaylistWindow,
                            onPlayPause, onResumePlayback, onPausePlayback, onPrevious, onNext, onStop, onSeekTo, onVolumeChange, onBalanceChange, onToggleShuffle, onToggleRepeat,
                            { showEqualizerWindow = !showEqualizerWindow }, { showPlaylistWindow = !showPlaylistWindow })
                        if (showEqualizerWindow) ClassicEqualizerWindow(Modifier.weight(1f).fillMaxWidth(), palette, equalizerToggleSkinArtwork)
                    }
                    if (showPlaylistWindow) ClassicPlaylistWindow(
                        Modifier.weight(1.08f).fillMaxHeight(), palette, tracks, selectedTrack,
                        onTrackSelected, onAddFolder, onAddFiles, onRescan, onMoveTrack, onRemoveTrack, onRemoveTracks, onSortTracks, playlistToggleSkinArtwork
                    ) {
                        createAsLibrary = false
                        showCreateCollection = true
                    }
                }
            } else {
                ClassicPlayerWindow(Modifier.fillMaxWidth().padding(top = 5.dp), palette, selectedTrack,
                    playing, mainSkinArtwork, transportSkinArtwork, positionSkinArtwork, positionProgress, volumeSkinArtwork, volumeLevel, balanceSkinArtwork, balanceLevel, numbersSkinArtwork, playbackTimeSeconds, playbackDurationSeconds, shuffleRepeatSkinArtwork, equalizerToggleSkinArtwork, playlistToggleSkinArtwork, shuffleEnabled, repeatEnabled, if (desktop) showEqualizerWindow else activeWindow == RetroAmpWindow.EQUALIZER, if (desktop) showPlaylistWindow else activeWindow == RetroAmpWindow.PLAYLIST, onPlayPause, onResumePlayback, onPausePlayback, onPrevious, onNext, onStop, onSeekTo, onVolumeChange, onBalanceChange, onToggleShuffle, onToggleRepeat,
                    { activeWindow = if (activeWindow == RetroAmpWindow.EQUALIZER) RetroAmpWindow.MAIN else RetroAmpWindow.EQUALIZER },
                    { activeWindow = if (activeWindow == RetroAmpWindow.PLAYLIST) RetroAmpWindow.MAIN else RetroAmpWindow.PLAYLIST })
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = 5.dp)) {
                    when (activeWindow) {
                        RetroAmpWindow.MAIN, RetroAmpWindow.LIBRARY ->
                            ClassicLibraryWindow(palette, libraryTracks, selectedTrack, collections, folderCount, fileCount,
                                onTrackSelected, onSelectCollection, { pendingDeleteCollection = it }, { pendingRenameCollection = it; renameText = it.name }, onRescan)
                        RetroAmpWindow.EQUALIZER -> ClassicEqualizerWindow(Modifier.fillMaxSize(), palette, equalizerToggleSkinArtwork)
                        RetroAmpWindow.PLAYLIST -> ClassicPlaylistWindow(
                            Modifier.fillMaxSize(), palette, tracks, selectedTrack, onTrackSelected,
                            onAddFolder, onAddFiles, onRescan, onMoveTrack, onRemoveTrack, playlistToggleSkinArtwork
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
    titleTextOverlay: Boolean = false,
    contentArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    content: @Composable () -> Unit
) {
    Column(modifier.background(Color(0xFF8A929A)).border(1.dp, Color(0xFFE0E5EA))
        .padding(2.dp).background(Color(0xFF111820)).border(1.dp, Color(0xFF05080B))) {
        Box(Modifier.fillMaxWidth().height(titleBarHeight)) {
            if (titleArtwork != null) Image(titleArtwork, contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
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
            .border(1.dp, Color(0xFF05090E)).padding(2.dp)) {
            if (contentArtwork != null) Image(contentArtwork, contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            content()
        }
    }
}


private fun decodeClassicPlaylistHeader(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap? {
    val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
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
    val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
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
    val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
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
    if (!ClassicSkinRegions.hasCompletePlaylistSpriteSheet(options.outWidth, options.outHeight)) {
        return null
    }
    return decodeClassicSkinRegion(bytes, region)
}

private fun decodeClassicSkinRegion(
    bytes: ByteArray,
    region: ClassicSkinRegion
): androidx.compose.ui.graphics.ImageBitmap? {
    val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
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
    modifier: Modifier, palette: SkinPalette, selectedTrack: Track?, playing: Boolean, mainSkinArtwork: ByteArray?, transportSkinArtwork: ByteArray?, positionSkinArtwork: ByteArray?, positionProgress: Float, volumeSkinArtwork: ByteArray?, volumeLevel: Float, balanceSkinArtwork: ByteArray?, balanceLevel: Float, numbersSkinArtwork: ByteArray?, playbackTimeSeconds: Long, playbackDurationSeconds: Long,
    shuffleRepeatSkinArtwork: ByteArray?, equalizerToggleSkinArtwork: ByteArray?, playlistToggleSkinArtwork: ByteArray?, shuffleEnabled: Boolean, repeatEnabled: Boolean,
    equalizerVisible: Boolean, playlistVisible: Boolean,
    onPlayPause: () -> Unit, onResumePlayback: () -> Unit, onPausePlayback: () -> Unit,
    onPrevious: () -> Unit, onNext: () -> Unit, onStop: () -> Unit, onSeekTo: (Float) -> Unit, onVolumeChange: (Float) -> Unit, onBalanceChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit, onToggleRepeat: () -> Unit, onToggleEqualizer: () -> Unit, onTogglePlaylist: () -> Unit
) {
    val skinBitmap = remember(mainSkinArtwork) { mainSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val transportBitmap = remember(transportSkinArtwork) { transportSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val positionBitmap = remember(positionSkinArtwork) { positionSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val volumeBitmap = remember(volumeSkinArtwork) { volumeSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val balanceBitmap = remember(balanceSkinArtwork) { balanceSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val numbersBitmap = remember(numbersSkinArtwork) { numbersSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val shuffleRepeatBitmap = remember(shuffleRepeatSkinArtwork) { shuffleRepeatSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val equalizerToggleBitmap = remember(equalizerToggleSkinArtwork) { equalizerToggleSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val playlistToggleBitmap = remember(playlistToggleSkinArtwork) { playlistToggleSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val spectrumLevels = PlaybackSpectrum.levels()
    var remainingTime by remember { mutableStateOf(false) }
    var waveformMode by remember { mutableStateOf(false) }
    val waveformPoints = PlaybackSpectrum.waveform()
    if (skinBitmap != null) {
        BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(275f / 116f).background(Color.Black)) {
            val scale = maxWidth / 275f
            Image(bitmap = skinBitmap, contentDescription = "Classic player skin background", modifier = Modifier.fillMaxSize())
            Text(selectedTrack?.title ?: "WINAMP", color = Color(0xFFB8F4FF), fontSize = 10.sp,
                maxLines = 1, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.offset(x = 8.dp, y = 5.dp).fillMaxWidth()
                    .padding(end = 16.dp).basicMarquee(iterations = Int.MAX_VALUE))
            Canvas(
                Modifier.offset(x = scale * 24f, y = scale * 35f)
                    .size(width = scale * 78f, height = scale * 15f)
                    .clickable { waveformMode = !waveformMode }
            ) {
                drawRect(Color(0xFF06130A))
                if (waveformMode) {
                    val centerY = size.height / 2f
                    drawLine(Color(0xFF176B31),
                        androidx.compose.ui.geometry.Offset(0f, centerY),
                        androidx.compose.ui.geometry.Offset(size.width, centerY), 1f)
                    val points = waveformPoints
                    for (index in 0 until points.lastIndex) {
                        val x1 = size.width * index / (points.size - 1)
                        val x2 = size.width * (index + 1) / (points.size - 1)
                        val y1 = centerY - points[index].coerceIn(-1f, 1f) * size.height * 0.46f
                        val y2 = centerY - points[index + 1].coerceIn(-1f, 1f) * size.height * 0.46f
                        drawLine(Color(0xFF24E65A),
                            androidx.compose.ui.geometry.Offset(x1, y1),
                            androidx.compose.ui.geometry.Offset(x2, y2), 1.4f)
                    }
                } else {
                    val gap = size.width * 0.012f
                    val barWidth = (size.width - gap * (spectrumLevels.size - 1)) / spectrumLevels.size
                    spectrumLevels.forEachIndexed { index, level ->
                        val barHeight = (size.height * level.coerceIn(0f, 1f)).coerceAtLeast(1f)
                        val x = index * (barWidth + gap)
                        drawRect(
                            color = Color(0xFF24E65A),
                            topLeft = androidx.compose.ui.geometry.Offset(x, size.height - barHeight),
                            size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
                        )
                    }
                }
            }
            if (numbersBitmap != null) {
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
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    }
                }
                Box(
                    Modifier.offset(x = scale * 35f, y = scale * 24f)
                        .size(width = scale * 68f, height = scale * 18f)
                        .clickable { remainingTime = !remainingTime },
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (timeDisplay.negative) {
                        Text("−", color = Color(0xFF00FF00), fontSize = 8.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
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
                            detectDragGestures(onDragStart = { point -> onSeekTo((point.x / size.width).coerceIn(0f, 1f)) }) { change, _ ->
                                onSeekTo((change.position.x / size.width).coerceIn(0f, 1f))
                            }
                        }
                ) {
                    drawImage(positionBitmap, srcOffset = IntOffset(seek.trackSource.x, seek.trackSource.y),
                        srcSize = IntSize(seek.trackSource.width, seek.trackSource.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    val thumb = seek.thumbLeft(positionProgress)
                    drawImage(positionBitmap, srcOffset = IntOffset(seek.thumbSource.x, seek.thumbSource.y),
                        srcSize = IntSize(seek.thumbSource.width, seek.thumbSource.height),
                        dstOffset = IntOffset((thumb.toFloat() * size.width / seek.target.width).toInt(), 0),
                        dstSize = IntSize((seek.thumbSource.width.toFloat() * size.width / seek.target.width).toInt(), size.height.toInt()))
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
                            detectDragGestures(onDragStart = { point -> onVolumeChange((point.x / size.width).coerceIn(0f, 1f)) }) { change, _ ->
                                onVolumeChange((change.position.x / size.width).coerceIn(0f, 1f))
                            }
                        }
                ) {
                    val frame = volume.frameSource(volumeLevel)
                    drawImage(volumeBitmap, srcOffset = IntOffset(frame.x, frame.y), srcSize = IntSize(frame.width, frame.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    val thumb = volume.thumbLeft(volumeLevel)
                    drawImage(volumeBitmap, srcOffset = IntOffset(volume.thumbSource.x, volume.thumbSource.y),
                        srcSize = IntSize(volume.thumbSource.width, volume.thumbSource.height),
                        dstOffset = IntOffset((thumb.toFloat() * size.width / volume.target.width).toInt(), 0),
                        dstSize = IntSize((volume.thumbSource.width.toFloat() * size.width / volume.target.width).toInt(), size.height.toInt()))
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
                            detectDragGestures(onDragStart = { point ->
                                onBalanceChange(((point.x / size.width) * 2f - 1f).coerceIn(-1f, 1f))
                            }) { change, _ ->
                                onBalanceChange(((change.position.x / size.width) * 2f - 1f).coerceIn(-1f, 1f))
                            }
                        }
                ) {
                    val frame = balance.frameSource(balanceLevel)
                    drawImage(balanceBitmap, srcOffset = IntOffset(frame.x, frame.y),
                        srcSize = IntSize(frame.width, frame.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    val thumb = balance.thumbLeft(balanceLevel)
                    drawImage(balanceBitmap, srcOffset = IntOffset(balance.thumbSource.x, balance.thumbSource.y),
                        srcSize = IntSize(balance.thumbSource.width, balance.thumbSource.height),
                        dstOffset = IntOffset((thumb.toFloat() * size.width / balance.target.width).toInt(), 0),
                        dstSize = IntSize((balance.thumbSource.width.toFloat() * size.width / balance.target.width).toInt(), size.height.toInt()))
                }
            }
            if (shuffleRepeatBitmap != null) {
                val toggles = listOf(
                    WinampToggleSprites.shuffle to shuffleEnabled to onToggleShuffle,
                    WinampToggleSprites.repeat to repeatEnabled to onToggleRepeat
                )
                toggles.forEach { (toggleState, action) ->
                    val (sprite, enabled) = toggleState
                    val source = sprite.source(enabled)
                    Canvas(
                        Modifier.offset(x = scale * sprite.target.x.toFloat(), y = scale * sprite.target.y.toFloat())
                            .size(width = scale * sprite.target.width.toFloat(), height = scale * sprite.target.height.toFloat())
                            .clickable(onClick = action)
                    ) {
                        drawImage(shuffleRepeatBitmap, srcOffset = IntOffset(source.x, source.y),
                            srcSize = IntSize(source.width, source.height),
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    }
                }
            }
            if (equalizerToggleBitmap != null) {
                val sprite = WinampToggleSprites.equalizer
                val source = sprite.source(equalizerVisible)
                Canvas(
                    Modifier.offset(x = scale * sprite.target.x.toFloat(), y = scale * sprite.target.y.toFloat())
                        .size(width = scale * sprite.target.width.toFloat(), height = scale * sprite.target.height.toFloat())
                        .clickable(onClick = onToggleEqualizer)
                ) {
                    drawImage(equalizerToggleBitmap, srcOffset = IntOffset(source.x, source.y),
                        srcSize = IntSize(source.width, source.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                }
            }
            if (playlistToggleBitmap != null) {
                val sprite = WinampToggleSprites.playlist
                val source = sprite.source(playlistVisible)
                Canvas(
                    Modifier.offset(x = scale * sprite.target.x.toFloat(), y = scale * sprite.target.y.toFloat())
                        .size(width = scale * sprite.target.width.toFloat(), height = scale * sprite.target.height.toFloat())
                        .clickable(onClick = onTogglePlaylist)
                ) {                    drawImage(playlistToggleBitmap, srcOffset = IntOffset(source.x, source.y),
                        srcSize = IntSize(source.width, source.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()))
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
                            dstSize = IntSize(size.width.toInt(), size.height.toInt())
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
private fun ClassicEqualizerWindow(modifier: Modifier, palette: SkinPalette, artwork: ByteArray?) {
    val titleArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.equalizerTitlebar) } }
    val backgroundArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.equalizerBackground) } }
    val preampTrackArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.equalizerPreampTrack) } }
    val bandTrackArtworks = remember(artwork) {
        artwork?.let { bytes -> ClassicSkinRegions.equalizerBandTracks.map { decodeClassicSkinRegion(bytes, it) } }
            ?: emptyList()
    }
    val sliderThumbArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.equalizerSliderThumb) } }
    val pressedSliderThumbArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.equalizerSliderThumbPressed) } }
    val context = LocalContext.current
    var gains by remember { mutableStateOf(EqualizerSettings.gains().toList()) }
    var enabled by remember { mutableStateOf(EqualizerSettings.enabled) }
    var preampDb by remember { mutableStateOf(EqualizerSettings.preampDb) }
    val labels = listOf("60", "170", "310", "600", "1K", "3K", "6K", "12K", "14K", "16K")
    ClassicWindowFrame("WINAMP EQUALIZER", palette, modifier,
        titleArtwork = titleArtwork, titleBarHeight = 14.dp, titleTextOverlay = true,
        contentArtwork = backgroundArtwork) {
        Column(Modifier.fillMaxSize().background(if (backgroundArtwork == null) Color(0xFF17232F) else Color.Transparent).padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ClassicTool(if (enabled) "ON" else "OFF", palette) {
                    enabled = !enabled
                    EqualizerSettings.enabled = enabled
                    EqualizerSettingsStore(context).save()
                }
                Text(if (enabled) "DSP ACTIVE" else "BYPASSED",
                    color = Color(if (enabled) 0xFF91D6A0 else 0xFF8997A5),
                    fontSize = 7.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("PREAMP", color = Color(0xFFAAB9C8), fontSize = 7.sp)
                Text("%+.1f dB".format(preampDb), color = Color(0xFFE0E8F0), fontSize = 7.sp)
                ClassicTool("RESET", palette) {
                    EqualizerSettings.reset()
                    gains = EqualizerSettings.gains().toList()
                    preampDb = EqualizerSettings.preampDb
                    EqualizerSettingsStore(context).save()
                }
            }
            Canvas(Modifier.fillMaxWidth().height(34.dp).background(Color(0xFF080F16))
                .border(1.dp, Color(0xFF46596B))) {
                val grid = Color(0xFF304354)
                for (line in 0..2) {
                    val y = size.height * line / 2f
                    drawLine(grid, androidx.compose.ui.geometry.Offset(0f, y),
                        androidx.compose.ui.geometry.Offset(size.width, y), 1f)
                }
                for (line in 0..9) {
                    val x = size.width * line / 9f
                    drawLine(grid.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset(x, 0f),
                        androidx.compose.ui.geometry.Offset(x, size.height), 1f)
                }
                val points = EqualizerUiMath.curvePositions(gains)
                for (index in 0 until points.lastIndex) {
                    val start = androidx.compose.ui.geometry.Offset(
                        size.width * index / (points.size - 1),
                        size.height * points[index]
                    )
                    val end = androidx.compose.ui.geometry.Offset(
                        size.width * (index + 1) / (points.size - 1),
                        size.height * points[index + 1]
                    )
                    drawLine(Color(palette.accent).copy(alpha = if (enabled) 1f else 0.35f), start, end, 2f)
                }
                points.forEachIndexed { index, y ->
                    drawCircle(Color(0xFFE0EAF2).copy(alpha = if (enabled) 1f else 0.4f),
                        radius = 2f,
                        center = androidx.compose.ui.geometry.Offset(
                            size.width * index / (points.size - 1), size.height * y
                        )
                    )
                }
            }
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Column(Modifier.weight(1.12f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    ClassicEqualizerSlider("PRE", preampDb, palette, Modifier.weight(1f),
                        trackArtwork = preampTrackArtwork, thumbArtwork = sliderThumbArtwork,
                        pressedThumbArtwork = pressedSliderThumbArtwork) { next ->
                        preampDb = next
                        EqualizerSettings.preampDb = next
                        EqualizerSettingsStore(context).save()
                    }
                }
                labels.forEachIndexed { index, label ->
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        ClassicEqualizerSlider(label, gains[index], palette, Modifier.weight(1f),
                            trackArtwork = bandTrackArtworks.getOrNull(index), thumbArtwork = sliderThumbArtwork,
                            pressedThumbArtwork = pressedSliderThumbArtwork) { next ->
                            EqualizerSettings.setBandGain(index, next)
                            EqualizerSettingsStore(context).save()
                            gains = gains.toMutableList().also { it[index] = next }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("+12", color = Color(0xFF9BAFC2), fontSize = 7.sp)
                Text("0 dB", color = Color(0xFF9BAFC2), fontSize = 7.sp)
                Text("−12", color = Color(0xFF9BAFC2), fontSize = 7.sp)
            }
        }
    }
}

@Composable
private fun ClassicEqualizerSlider(
    label: String,
    gainDb: Float,
    palette: SkinPalette,
    modifier: Modifier = Modifier,
    trackArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    thumbArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    pressedThumbArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    onGainChange: (Float) -> Unit
) {
    var dragging by remember(label) { mutableStateOf(false) }
    val latestGainDb = rememberUpdatedState(gainDb)
    val latestOnGainChange = rememberUpdatedState(onGainChange)
    Column(
        modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Text("%+.0f".format(gainDb), color = Color(0xFFD4DCE4), fontSize = 7.sp, maxLines = 1)
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 3.dp)
                .background(Color(0xFF0A1118))
                .border(1.dp, Color(0xFF596674))
                .pointerInput(label) {
                    detectDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false }
                    ) { change, drag ->
                        change.consume()
                        latestOnGainChange.value(
                            EqualizerUiMath.gainAfterDrag(
                                latestGainDb.value, drag.y, size.height.toFloat()
                            )
                        )
                    }
                }
                .pointerInput(label) {
                    detectTapGestures { offset ->
                        latestOnGainChange.value(
                            EqualizerUiMath.gainAtPosition(offset.y, size.height.toFloat())
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (trackArtwork != null) {
                Image(
                    bitmap = trackArtwork,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Canvas(Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val centerY = size.height / 2f
                val knobY = (1f - EqualizerUiMath.levelFraction(gainDb)) * size.height
                if (trackArtwork == null) {
                    drawLine(
                        Color(0xFF536171),
                        androidx.compose.ui.geometry.Offset(centerX, 2f),
                        androidx.compose.ui.geometry.Offset(centerX, size.height - 2f),
                        3f
                    )
                    drawLine(
                        Color(0xFF8A98A7),
                        androidx.compose.ui.geometry.Offset(1f, centerY),
                        androidx.compose.ui.geometry.Offset(size.width - 1f, centerY),
                        1f
                    )
                    drawLine(
                        Color(palette.accent),
                        androidx.compose.ui.geometry.Offset(centerX, centerY),
                        androidx.compose.ui.geometry.Offset(centerX, knobY),
                        3f
                    )
                }
                if (thumbArtwork == null) {
                    drawRect(
                        Color(0xFFB8C2CC),
                        topLeft = androidx.compose.ui.geometry.Offset(size.width * .12f, knobY - 3f),
                        size = androidx.compose.ui.geometry.Size(size.width * .76f, 6f)
                    )
                    drawLine(
                        Color.White,
                        androidx.compose.ui.geometry.Offset(size.width * .12f, knobY - 3f),
                        androidx.compose.ui.geometry.Offset(size.width * .88f, knobY - 3f),
                        1f
                    )
                }
            }
            val visibleThumbArtwork = if (dragging) pressedThumbArtwork ?: thumbArtwork else thumbArtwork
            if (visibleThumbArtwork != null) {
                Image(
                    bitmap = visibleThumbArtwork,
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = maxHeight * (1f - EqualizerUiMath.levelFraction(gainDb)) - 5.5.dp)
                        .size(11.dp)
                )
            }
        }
        Text(label, color = Color(palette.muted), fontSize = 7.sp, maxLines = 1)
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
        val tileHeight = ClassicSkinRegions.playlistSideRailTileHeight.dp.toPx()
        val tileWidth = size.width.toInt().coerceAtLeast(1)
        var y = 0f
        while (y < size.height) {
            drawImage(
                tileArtwork,
                dstOffset = IntOffset(0, y.toInt()),
                dstSize = IntSize(tileWidth, tileHeight.toInt().coerceAtLeast(1))
            )
            y += tileHeight
        }
        val activeThumb = if (dragging) pressedThumbArtwork ?: thumbArtwork else thumbArtwork
        if (activeThumb != null && size.height > 0f) {
            val thumbWidth = activeThumb.width.dp.toPx()
            val thumbHeight = activeThumb.height.dp.toPx()
            val thumbX = 5.dp.toPx()
            val thumbY = (size.height - thumbHeight).coerceAtLeast(0f) * scrollFraction.coerceIn(0f, 1f)
            drawImage(
                activeThumb,
                dstOffset = IntOffset(thumbX.toInt(), thumbY.toInt()),
                dstSize = IntSize(thumbWidth.toInt(), thumbHeight.toInt())
            )
        }
    }
}

@Composable
private fun ClassicPlaylistWindow(
    modifier: Modifier, palette: SkinPalette, tracks: List<Track>, selectedTrack: Track?,
    onTrackSelected: (Track) -> Unit, onAddFolder: () -> Unit, onAddFiles: () -> Unit,
    onRescan: () -> Unit, onMoveTrack: (Int, Int) -> Unit, onRemoveTrack: (Int) -> Unit,
    onRemoveTracks: (List<Int>) -> Unit, onSortTracks: () -> Unit, artwork: ByteArray?, onNewPlaylist: () -> Unit
) {
    val titleArtwork = remember(artwork) { artwork?.let(::decodeClassicPlaylistHeader) }
    val bottomBarArtwork = remember(artwork) { artwork?.let(::decodeClassicPlaylistBottomBar) }
    val leftBorderArtwork = remember(artwork) { artwork?.let { decodeClassicPlaylistSpriteRegion(it, ClassicSkinRegions.playlistLeftBorder) } }
    val rightRailArtwork = remember(artwork) { artwork?.let(::decodeClassicPlaylistRightRail) }
    val scrollbarThumbArtwork = remember(artwork) { artwork?.let { decodeClassicPlaylistSpriteRegion(it, ClassicSkinRegions.playlistScrollbarThumb) } }
    val scrollbarThumbPressedArtwork = remember(artwork) { artwork?.let { decodeClassicPlaylistSpriteRegion(it, ClassicSkinRegions.playlistScrollbarThumbPressed) } }
    val addButtonArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistAddButton) } }
    val removeButtonArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistRemoveButton) } }
    val miscButtonArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistMiscButton) } }
    val selectionButtonArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistSelectionButton) } }
    var selectionMode by remember { mutableStateOf(false) }
    val selectedUris = remember { mutableStateListOf<String>() }
    val selectedIndices = PlaylistRules.selectedIndices(tracks, selectedUris) { it.uri.toString() }
    val playlistState = rememberLazyListState()
    val playlistScrollScope = rememberCoroutineScope()
    val playingIndex = tracks.indexOfFirst { it.uri == selectedTrack?.uri }
    val totalDuration = PlaylistDurationDisplay.format(tracks.sumOf { it.durationMs.coerceAtLeast(0L) })
    LaunchedEffect(selectedTrack?.uri, tracks) {
        if (playingIndex >= 0) playlistState.animateScrollToItem(playingIndex)
    }
    ClassicWindowFrame("WINAMP PLAYLIST EDITOR", palette, modifier, titleArtwork = titleArtwork) {
        Box(Modifier.fillMaxSize().background(Color(0xFF111A24))) {
            if (bottomBarArtwork != null) {
                Image(
                    bitmap = bottomBarArtwork,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxWidth().height(ClassicSkinRegions.playlistBottomBarHeight.dp)
                        .align(Alignment.BottomCenter)
                )
            }
            Column(Modifier.fillMaxSize().padding(4.dp)) {
            Row(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(Color(0xFF304B68), Color(0xFF1B3047))))
                .padding(horizontal = 5.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(" #    TITLE", color = Color(0xFFE2EAF2), fontSize = 8.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                Text("${tracks.size} ITEMS", color = Color(0xFFB8D0E6), fontSize = 8.sp)
            }
            Row(Modifier.fillMaxWidth().background(Color(0xFF0B1118)).padding(horizontal = 5.dp, vertical = 3.dp)) {
                Text("FILE", color = Color(0xFF8398AC), fontSize = 7.sp, modifier = Modifier.weight(1f))
                Text("LENGTH", color = Color(0xFF8398AC), fontSize = 7.sp)
            }
            if (tracks.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF080D13)),
                    contentAlignment = Alignment.Center) {
                    Text("ADD MUSIC FILES OR FOLDERS", color = Color(0xFF8294A6), fontSize = 9.sp)
                }
            } else {
                Row(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF080D13))
                    .border(1.dp, Color(0xFF344657))) {
                    if (leftBorderArtwork != null) {
                        ClassicPlaylistSideRail(leftBorderArtwork, Modifier.width(12.dp))
                    }
                    LazyColumn(state = playlistState, modifier = Modifier.weight(1f).fillMaxHeight()) {
                    itemsIndexed(tracks, key = { _, track -> track.uri.toString() }) { index, track ->
                        val current = track.uri == selectedTrack?.uri
                        val selected = track.uri.toString() in selectedUris
                        Row(Modifier.fillMaxWidth()
                            .background(if (selected) Color(0xFF36536B) else if (current) Color(0xFF263D52) else if (index % 2 == 0) Color(0xFF0C141D) else Color(0xFF101A25))
                            .clickable(role = Role.Button) {
                                if (selectionMode) {
                                    val updated = PlaylistRules.toggleSelection(selectedUris.toList(), track.uri.toString())
                                    selectedUris.clear(); selectedUris.addAll(updated)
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
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(if (current) "▶" else "%02d.".format(index + 1),
                                color = if (current) Color(0xFF8FE5A0) else Color(0xFF8A9BAD),
                                fontSize = 8.sp, modifier = Modifier.width(28.dp))
                            Text(track.title + if (track.artist.isNotBlank()) "  —  " + track.artist else "",
                                color = if (current) Color(0xFFE3F4E7) else Color(0xFFD0DCE7),
                                fontSize = 8.sp, maxLines = 1,
                                modifier = Modifier.weight(1f).basicMarquee(iterations = Int.MAX_VALUE))
                            val seconds = (track.durationMs / 1000L).coerceAtLeast(0L)
                            Text("%d:%02d".format(seconds / 60L, seconds % 60L),
                                color = Color(0xFF9AAABD), fontSize = 8.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                PlaylistRowButton("▲", enabled = index > 0, palette = palette) {
                                    onMoveTrack(index, index - 1)
                                }
                                PlaylistRowButton("▼", enabled = index < tracks.lastIndex, palette = palette) {
                                    onMoveTrack(index, index + 1)
                                }
                                PlaylistRowButton("×", enabled = true, destructive = true, palette = palette, iconArtwork = removeButtonArtwork) {
                                    onRemoveTrack(index)
                                }
                            }
                        }
                    }
                    }
                    if (rightRailArtwork != null) {
                        ClassicPlaylistSideRail(
                            rightRailArtwork,
                            Modifier.width(ClassicSkinRegions.playlistRightRailWidth.dp),
                            thumbArtwork = scrollbarThumbArtwork,
                            pressedThumbArtwork = scrollbarThumbPressedArtwork,
                            scrollFraction = PlaylistScrollMath.fraction(
                                playlistState.firstVisibleItemIndex, tracks.size
                            ),
                            itemCount = tracks.size,
                            onScrollToFraction = { fraction ->
                                playlistScrollScope.launch {
                                    playlistState.scrollToItem(
                                        PlaylistScrollMath.targetIndex(fraction, tracks.size)
                                    )
                                }
                            }
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                ClassicTool("ADD", palette, iconArtwork = addButtonArtwork, onClick = onAddFiles)
                ClassicTool(
                    "REM", palette, iconArtwork = removeButtonArtwork,
                    enabled = if (selectionMode) selectedIndices.isNotEmpty() else playingIndex >= 0,
                    onClick = {
                        if (selectionMode) {
                            onRemoveTracks(selectedIndices)
                            selectedUris.clear()
                            selectionMode = false
                        } else if (playingIndex >= 0) onRemoveTrack(playingIndex)
                    }
                )
                ClassicTool(
                    if (selectionMode) "DONE" else "SEL", palette,
                    iconArtwork = selectionButtonArtwork,
                    enabled = tracks.isNotEmpty(),
                    onClick = {
                        if (selectionMode) { selectionMode = false; selectedUris.clear() }
                        else selectionMode = true
                    }
                )
                ClassicTool("DIR", palette, onClick = onAddFolder)
                ClassicTool("SCAN", palette, onClick = onRescan)
                ClassicTool("SORT", palette, iconArtwork = miscButtonArtwork, enabled = tracks.size > 1, onClick = onSortTracks)
                Spacer(Modifier.weight(1f))
                ClassicTool("NEW", palette, onClick = onNewPlaylist)
            }
            Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (selectionMode) "${selectedIndices.size} SELECTED / ${tracks.size} TRACKS" else "${tracks.size} TRACKS  •  TOTAL $totalDuration", color = Color(0xFF8398AC), fontSize = 7.sp)
                Text(if (playingIndex >= 0) "▶ PLAYING ${playingIndex + 1}/${tracks.size}" else "STOPPED",
                    color = Color(0xFF91CBA0), fontSize = 7.sp)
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
private fun PlaylistRowButton(
    label: String,
    enabled: Boolean,
    palette: SkinPalette,
    destructive: Boolean = false,
    iconArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    onClick: () -> Unit
) {
    val foreground = when {
        !enabled -> Color(0xFF536171)
        destructive -> Color(0xFFFFB0A8)
        else -> Color(0xFFD8E5F0)
    }
    Box(
        Modifier.size(width = 23.dp, height = 20.dp)
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF405A70), Color(0xFF172635))
                )
            )
            .border(1.dp, if (enabled) Color(palette.muted) else Color(0xFF293541))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = when (label) {
                    "▲" -> "Move track up"
                    "▼" -> "Move track down"
                    "×" -> "Remove track"
                    else -> label
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (iconArtwork != null) Image(iconArtwork, contentDescription = null,
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        else Text(label, color = foreground, fontSize = 9.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
    }
}

@Composable
private fun ClassicTool(
    label: String, palette: SkinPalette,
    iconArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val foreground = if (enabled) Color(palette.accent) else Color(0xFF657586)
    Box(
        Modifier
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF354B60), Color(0xFF172635))
                )
            )
            .border(1.dp, Color(palette.muted).copy(alpha = if (enabled) .85f else .35f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = when (label) {
                "ADD" -> "Add audio files"
                "REM" -> "Remove selected tracks"
                "SEL" -> "Enter multi-select mode"
                "DONE" -> "Exit multi-select mode"
                "DIR" -> "Add music folder"
                "SCAN" -> "Rescan music library"
                "SORT" -> "Sort playlist by title"
                "NEW" -> "Create playlist"
                else -> label
            } }
            .padding(horizontal = 7.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (iconArtwork != null) Image(iconArtwork, contentDescription = null,
                modifier = Modifier.size(22.dp, 18.dp), contentScale = ContentScale.FillBounds)
            Text(
                label,
                color = foreground,
                fontSize = 8.sp,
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
}}{uniqueIndices.size} tracks")
    }

    private fun sortTracksAlphabetically() {
        if (tracks.size < 2) return
        val currentId = audioPlayer.currentMediaId()
        val current = tracks.firstOrNull { it.id.toString() == currentId } ?: selectedTrack
        val position = audioPlayer.currentPosition()
        val wasPlaying = audioPlayer.isPlaying()
        tracks = PlaylistRules.sortTracks(tracks) { it.title }
        persistPlaybackQueue()
        if (current != null && tracks.any { it.uri == current.uri }) {
            audioPlayer.replaceQueue(tracks, current, position, wasPlaying)
            selectedTrack = current
        }
        persistPlaybackSession()
        toast("Playlist sorted by title")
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
    tracks: List<Track>, libraryTracks: List<Track>, selectedTrack: Track?, playing: Boolean,
    skins: List<SkinDefinition>, selectedSkin: SkinDefinition, mainSkinArtwork: ByteArray?, transportSkinArtwork: ByteArray?,
    positionSkinArtwork: ByteArray?, positionProgress: Float,
    volumeSkinArtwork: ByteArray?, volumeLevel: Float, balanceSkinArtwork: ByteArray?, balanceLevel: Float, numbersSkinArtwork: ByteArray?, playbackTimeSeconds: Long, playbackDurationSeconds: Long,
    shuffleRepeatSkinArtwork: ByteArray?, equalizerToggleSkinArtwork: ByteArray?, playlistToggleSkinArtwork: ByteArray?,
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
    onSortTracks: () -> Unit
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
                        ClassicPlayerWindow(Modifier.fillMaxWidth(), palette, selectedTrack, playing, mainSkinArtwork, transportSkinArtwork, positionSkinArtwork, positionProgress, volumeSkinArtwork, volumeLevel, balanceSkinArtwork, balanceLevel, numbersSkinArtwork, playbackTimeSeconds, playbackDurationSeconds, shuffleRepeatSkinArtwork, equalizerToggleSkinArtwork, playlistToggleSkinArtwork, shuffleEnabled, repeatEnabled, showEqualizerWindow, showPlaylistWindow,
                            onPlayPause, onResumePlayback, onPausePlayback, onPrevious, onNext, onStop, onSeekTo, onVolumeChange, onBalanceChange, onToggleShuffle, onToggleRepeat,
                            { showEqualizerWindow = !showEqualizerWindow }, { showPlaylistWindow = !showPlaylistWindow })
                        if (showEqualizerWindow) ClassicEqualizerWindow(Modifier.weight(1f).fillMaxWidth(), palette, equalizerToggleSkinArtwork)
                    }
                    if (showPlaylistWindow) ClassicPlaylistWindow(
                        Modifier.weight(1.08f).fillMaxHeight(), palette, tracks, selectedTrack,
                        onTrackSelected, onAddFolder, onAddFiles, onRescan, onMoveTrack, onRemoveTrack, onSortTracks, playlistToggleSkinArtwork
                    ) {
                        createAsLibrary = false
                        showCreateCollection = true
                    }
                }
            } else {
                ClassicPlayerWindow(Modifier.fillMaxWidth().padding(top = 5.dp), palette, selectedTrack,
                    playing, mainSkinArtwork, transportSkinArtwork, positionSkinArtwork, positionProgress, volumeSkinArtwork, volumeLevel, balanceSkinArtwork, balanceLevel, numbersSkinArtwork, playbackTimeSeconds, playbackDurationSeconds, shuffleRepeatSkinArtwork, equalizerToggleSkinArtwork, playlistToggleSkinArtwork, shuffleEnabled, repeatEnabled, if (desktop) showEqualizerWindow else activeWindow == RetroAmpWindow.EQUALIZER, if (desktop) showPlaylistWindow else activeWindow == RetroAmpWindow.PLAYLIST, onPlayPause, onResumePlayback, onPausePlayback, onPrevious, onNext, onStop, onSeekTo, onVolumeChange, onBalanceChange, onToggleShuffle, onToggleRepeat,
                    { activeWindow = if (activeWindow == RetroAmpWindow.EQUALIZER) RetroAmpWindow.MAIN else RetroAmpWindow.EQUALIZER },
                    { activeWindow = if (activeWindow == RetroAmpWindow.PLAYLIST) RetroAmpWindow.MAIN else RetroAmpWindow.PLAYLIST })
                Box(Modifier.weight(1f).fillMaxWidth().padding(top = 5.dp)) {
                    when (activeWindow) {
                        RetroAmpWindow.MAIN, RetroAmpWindow.LIBRARY ->
                            ClassicLibraryWindow(palette, libraryTracks, selectedTrack, collections, folderCount, fileCount,
                                onTrackSelected, onSelectCollection, { pendingDeleteCollection = it }, { pendingRenameCollection = it; renameText = it.name }, onRescan)
                        RetroAmpWindow.EQUALIZER -> ClassicEqualizerWindow(Modifier.fillMaxSize(), palette, equalizerToggleSkinArtwork)
                        RetroAmpWindow.PLAYLIST -> ClassicPlaylistWindow(
                            Modifier.fillMaxSize(), palette, tracks, selectedTrack, onTrackSelected,
                            onAddFolder, onAddFiles, onRescan, onMoveTrack, onRemoveTrack, playlistToggleSkinArtwork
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
    titleTextOverlay: Boolean = false,
    contentArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    content: @Composable () -> Unit
) {
    Column(modifier.background(Color(0xFF8A929A)).border(1.dp, Color(0xFFE0E5EA))
        .padding(2.dp).background(Color(0xFF111820)).border(1.dp, Color(0xFF05080B))) {
        Box(Modifier.fillMaxWidth().height(titleBarHeight)) {
            if (titleArtwork != null) Image(titleArtwork, contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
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
            .border(1.dp, Color(0xFF05090E)).padding(2.dp)) {
            if (contentArtwork != null) Image(contentArtwork, contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            content()
        }
    }
}


private fun decodeClassicPlaylistHeader(bytes: ByteArray): androidx.compose.ui.graphics.ImageBitmap? {
    val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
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
    val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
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
    val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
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
    if (!ClassicSkinRegions.hasCompletePlaylistSpriteSheet(options.outWidth, options.outHeight)) {
        return null
    }
    return decodeClassicSkinRegion(bytes, region)
}

private fun decodeClassicSkinRegion(
    bytes: ByteArray,
    region: ClassicSkinRegion
): androidx.compose.ui.graphics.ImageBitmap? {
    val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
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
    modifier: Modifier, palette: SkinPalette, selectedTrack: Track?, playing: Boolean, mainSkinArtwork: ByteArray?, transportSkinArtwork: ByteArray?, positionSkinArtwork: ByteArray?, positionProgress: Float, volumeSkinArtwork: ByteArray?, volumeLevel: Float, balanceSkinArtwork: ByteArray?, balanceLevel: Float, numbersSkinArtwork: ByteArray?, playbackTimeSeconds: Long, playbackDurationSeconds: Long,
    shuffleRepeatSkinArtwork: ByteArray?, equalizerToggleSkinArtwork: ByteArray?, playlistToggleSkinArtwork: ByteArray?, shuffleEnabled: Boolean, repeatEnabled: Boolean,
    equalizerVisible: Boolean, playlistVisible: Boolean,
    onPlayPause: () -> Unit, onResumePlayback: () -> Unit, onPausePlayback: () -> Unit,
    onPrevious: () -> Unit, onNext: () -> Unit, onStop: () -> Unit, onSeekTo: (Float) -> Unit, onVolumeChange: (Float) -> Unit, onBalanceChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit, onToggleRepeat: () -> Unit, onToggleEqualizer: () -> Unit, onTogglePlaylist: () -> Unit
) {
    val skinBitmap = remember(mainSkinArtwork) { mainSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val transportBitmap = remember(transportSkinArtwork) { transportSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val positionBitmap = remember(positionSkinArtwork) { positionSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val volumeBitmap = remember(volumeSkinArtwork) { volumeSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val balanceBitmap = remember(balanceSkinArtwork) { balanceSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val numbersBitmap = remember(numbersSkinArtwork) { numbersSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val shuffleRepeatBitmap = remember(shuffleRepeatSkinArtwork) { shuffleRepeatSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val equalizerToggleBitmap = remember(equalizerToggleSkinArtwork) { equalizerToggleSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val playlistToggleBitmap = remember(playlistToggleSkinArtwork) { playlistToggleSkinArtwork?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val spectrumLevels = PlaybackSpectrum.levels()
    var remainingTime by remember { mutableStateOf(false) }
    var waveformMode by remember { mutableStateOf(false) }
    val waveformPoints = PlaybackSpectrum.waveform()
    if (skinBitmap != null) {
        BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(275f / 116f).background(Color.Black)) {
            val scale = maxWidth / 275f
            Image(bitmap = skinBitmap, contentDescription = "Classic player skin background", modifier = Modifier.fillMaxSize())
            Text(selectedTrack?.title ?: "WINAMP", color = Color(0xFFB8F4FF), fontSize = 10.sp,
                maxLines = 1, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                modifier = Modifier.offset(x = 8.dp, y = 5.dp).fillMaxWidth()
                    .padding(end = 16.dp).basicMarquee(iterations = Int.MAX_VALUE))
            Canvas(
                Modifier.offset(x = scale * 24f, y = scale * 35f)
                    .size(width = scale * 78f, height = scale * 15f)
                    .clickable { waveformMode = !waveformMode }
            ) {
                drawRect(Color(0xFF06130A))
                if (waveformMode) {
                    val centerY = size.height / 2f
                    drawLine(Color(0xFF176B31),
                        androidx.compose.ui.geometry.Offset(0f, centerY),
                        androidx.compose.ui.geometry.Offset(size.width, centerY), 1f)
                    val points = waveformPoints
                    for (index in 0 until points.lastIndex) {
                        val x1 = size.width * index / (points.size - 1)
                        val x2 = size.width * (index + 1) / (points.size - 1)
                        val y1 = centerY - points[index].coerceIn(-1f, 1f) * size.height * 0.46f
                        val y2 = centerY - points[index + 1].coerceIn(-1f, 1f) * size.height * 0.46f
                        drawLine(Color(0xFF24E65A),
                            androidx.compose.ui.geometry.Offset(x1, y1),
                            androidx.compose.ui.geometry.Offset(x2, y2), 1.4f)
                    }
                } else {
                    val gap = size.width * 0.012f
                    val barWidth = (size.width - gap * (spectrumLevels.size - 1)) / spectrumLevels.size
                    spectrumLevels.forEachIndexed { index, level ->
                        val barHeight = (size.height * level.coerceIn(0f, 1f)).coerceAtLeast(1f)
                        val x = index * (barWidth + gap)
                        drawRect(
                            color = Color(0xFF24E65A),
                            topLeft = androidx.compose.ui.geometry.Offset(x, size.height - barHeight),
                            size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
                        )
                    }
                }
            }
            if (numbersBitmap != null) {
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
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    }
                }
                Box(
                    Modifier.offset(x = scale * 35f, y = scale * 24f)
                        .size(width = scale * 68f, height = scale * 18f)
                        .clickable { remainingTime = !remainingTime },
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (timeDisplay.negative) {
                        Text("−", color = Color(0xFF00FF00), fontSize = 8.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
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
                            detectDragGestures(onDragStart = { point -> onSeekTo((point.x / size.width).coerceIn(0f, 1f)) }) { change, _ ->
                                onSeekTo((change.position.x / size.width).coerceIn(0f, 1f))
                            }
                        }
                ) {
                    drawImage(positionBitmap, srcOffset = IntOffset(seek.trackSource.x, seek.trackSource.y),
                        srcSize = IntSize(seek.trackSource.width, seek.trackSource.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    val thumb = seek.thumbLeft(positionProgress)
                    drawImage(positionBitmap, srcOffset = IntOffset(seek.thumbSource.x, seek.thumbSource.y),
                        srcSize = IntSize(seek.thumbSource.width, seek.thumbSource.height),
                        dstOffset = IntOffset((thumb.toFloat() * size.width / seek.target.width).toInt(), 0),
                        dstSize = IntSize((seek.thumbSource.width.toFloat() * size.width / seek.target.width).toInt(), size.height.toInt()))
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
                            detectDragGestures(onDragStart = { point -> onVolumeChange((point.x / size.width).coerceIn(0f, 1f)) }) { change, _ ->
                                onVolumeChange((change.position.x / size.width).coerceIn(0f, 1f))
                            }
                        }
                ) {
                    val frame = volume.frameSource(volumeLevel)
                    drawImage(volumeBitmap, srcOffset = IntOffset(frame.x, frame.y), srcSize = IntSize(frame.width, frame.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    val thumb = volume.thumbLeft(volumeLevel)
                    drawImage(volumeBitmap, srcOffset = IntOffset(volume.thumbSource.x, volume.thumbSource.y),
                        srcSize = IntSize(volume.thumbSource.width, volume.thumbSource.height),
                        dstOffset = IntOffset((thumb.toFloat() * size.width / volume.target.width).toInt(), 0),
                        dstSize = IntSize((volume.thumbSource.width.toFloat() * size.width / volume.target.width).toInt(), size.height.toInt()))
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
                            detectDragGestures(onDragStart = { point ->
                                onBalanceChange(((point.x / size.width) * 2f - 1f).coerceIn(-1f, 1f))
                            }) { change, _ ->
                                onBalanceChange(((change.position.x / size.width) * 2f - 1f).coerceIn(-1f, 1f))
                            }
                        }
                ) {
                    val frame = balance.frameSource(balanceLevel)
                    drawImage(balanceBitmap, srcOffset = IntOffset(frame.x, frame.y),
                        srcSize = IntSize(frame.width, frame.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    val thumb = balance.thumbLeft(balanceLevel)
                    drawImage(balanceBitmap, srcOffset = IntOffset(balance.thumbSource.x, balance.thumbSource.y),
                        srcSize = IntSize(balance.thumbSource.width, balance.thumbSource.height),
                        dstOffset = IntOffset((thumb.toFloat() * size.width / balance.target.width).toInt(), 0),
                        dstSize = IntSize((balance.thumbSource.width.toFloat() * size.width / balance.target.width).toInt(), size.height.toInt()))
                }
            }
            if (shuffleRepeatBitmap != null) {
                val toggles = listOf(
                    WinampToggleSprites.shuffle to shuffleEnabled to onToggleShuffle,
                    WinampToggleSprites.repeat to repeatEnabled to onToggleRepeat
                )
                toggles.forEach { (toggleState, action) ->
                    val (sprite, enabled) = toggleState
                    val source = sprite.source(enabled)
                    Canvas(
                        Modifier.offset(x = scale * sprite.target.x.toFloat(), y = scale * sprite.target.y.toFloat())
                            .size(width = scale * sprite.target.width.toFloat(), height = scale * sprite.target.height.toFloat())
                            .clickable(onClick = action)
                    ) {
                        drawImage(shuffleRepeatBitmap, srcOffset = IntOffset(source.x, source.y),
                            srcSize = IntSize(source.width, source.height),
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    }
                }
            }
            if (equalizerToggleBitmap != null) {
                val sprite = WinampToggleSprites.equalizer
                val source = sprite.source(equalizerVisible)
                Canvas(
                    Modifier.offset(x = scale * sprite.target.x.toFloat(), y = scale * sprite.target.y.toFloat())
                        .size(width = scale * sprite.target.width.toFloat(), height = scale * sprite.target.height.toFloat())
                        .clickable(onClick = onToggleEqualizer)
                ) {
                    drawImage(equalizerToggleBitmap, srcOffset = IntOffset(source.x, source.y),
                        srcSize = IntSize(source.width, source.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                }
            }
            if (playlistToggleBitmap != null) {
                val sprite = WinampToggleSprites.playlist
                val source = sprite.source(playlistVisible)
                Canvas(
                    Modifier.offset(x = scale * sprite.target.x.toFloat(), y = scale * sprite.target.y.toFloat())
                        .size(width = scale * sprite.target.width.toFloat(), height = scale * sprite.target.height.toFloat())
                        .clickable(onClick = onTogglePlaylist)
                ) {                    drawImage(playlistToggleBitmap, srcOffset = IntOffset(source.x, source.y),
                        srcSize = IntSize(source.width, source.height),
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()))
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
                            dstSize = IntSize(size.width.toInt(), size.height.toInt())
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
private fun ClassicEqualizerWindow(modifier: Modifier, palette: SkinPalette, artwork: ByteArray?) {
    val titleArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.equalizerTitlebar) } }
    val backgroundArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.equalizerBackground) } }
    val preampTrackArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.equalizerPreampTrack) } }
    val bandTrackArtworks = remember(artwork) {
        artwork?.let { bytes -> ClassicSkinRegions.equalizerBandTracks.map { decodeClassicSkinRegion(bytes, it) } }
            ?: emptyList()
    }
    val sliderThumbArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.equalizerSliderThumb) } }
    val pressedSliderThumbArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.equalizerSliderThumbPressed) } }
    val context = LocalContext.current
    var gains by remember { mutableStateOf(EqualizerSettings.gains().toList()) }
    var enabled by remember { mutableStateOf(EqualizerSettings.enabled) }
    var preampDb by remember { mutableStateOf(EqualizerSettings.preampDb) }
    val labels = listOf("60", "170", "310", "600", "1K", "3K", "6K", "12K", "14K", "16K")
    ClassicWindowFrame("WINAMP EQUALIZER", palette, modifier,
        titleArtwork = titleArtwork, titleBarHeight = 14.dp, titleTextOverlay = true,
        contentArtwork = backgroundArtwork) {
        Column(Modifier.fillMaxSize().background(if (backgroundArtwork == null) Color(0xFF17232F) else Color.Transparent).padding(5.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ClassicTool(if (enabled) "ON" else "OFF", palette) {
                    enabled = !enabled
                    EqualizerSettings.enabled = enabled
                    EqualizerSettingsStore(context).save()
                }
                Text(if (enabled) "DSP ACTIVE" else "BYPASSED",
                    color = Color(if (enabled) 0xFF91D6A0 else 0xFF8997A5),
                    fontSize = 7.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("PREAMP", color = Color(0xFFAAB9C8), fontSize = 7.sp)
                Text("%+.1f dB".format(preampDb), color = Color(0xFFE0E8F0), fontSize = 7.sp)
                ClassicTool("RESET", palette) {
                    EqualizerSettings.reset()
                    gains = EqualizerSettings.gains().toList()
                    preampDb = EqualizerSettings.preampDb
                    EqualizerSettingsStore(context).save()
                }
            }
            Canvas(Modifier.fillMaxWidth().height(34.dp).background(Color(0xFF080F16))
                .border(1.dp, Color(0xFF46596B))) {
                val grid = Color(0xFF304354)
                for (line in 0..2) {
                    val y = size.height * line / 2f
                    drawLine(grid, androidx.compose.ui.geometry.Offset(0f, y),
                        androidx.compose.ui.geometry.Offset(size.width, y), 1f)
                }
                for (line in 0..9) {
                    val x = size.width * line / 9f
                    drawLine(grid.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset(x, 0f),
                        androidx.compose.ui.geometry.Offset(x, size.height), 1f)
                }
                val points = EqualizerUiMath.curvePositions(gains)
                for (index in 0 until points.lastIndex) {
                    val start = androidx.compose.ui.geometry.Offset(
                        size.width * index / (points.size - 1),
                        size.height * points[index]
                    )
                    val end = androidx.compose.ui.geometry.Offset(
                        size.width * (index + 1) / (points.size - 1),
                        size.height * points[index + 1]
                    )
                    drawLine(Color(palette.accent).copy(alpha = if (enabled) 1f else 0.35f), start, end, 2f)
                }
                points.forEachIndexed { index, y ->
                    drawCircle(Color(0xFFE0EAF2).copy(alpha = if (enabled) 1f else 0.4f),
                        radius = 2f,
                        center = androidx.compose.ui.geometry.Offset(
                            size.width * index / (points.size - 1), size.height * y
                        )
                    )
                }
            }
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Column(Modifier.weight(1.12f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    ClassicEqualizerSlider("PRE", preampDb, palette, Modifier.weight(1f),
                        trackArtwork = preampTrackArtwork, thumbArtwork = sliderThumbArtwork,
                        pressedThumbArtwork = pressedSliderThumbArtwork) { next ->
                        preampDb = next
                        EqualizerSettings.preampDb = next
                        EqualizerSettingsStore(context).save()
                    }
                }
                labels.forEachIndexed { index, label ->
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        ClassicEqualizerSlider(label, gains[index], palette, Modifier.weight(1f),
                            trackArtwork = bandTrackArtworks.getOrNull(index), thumbArtwork = sliderThumbArtwork,
                            pressedThumbArtwork = pressedSliderThumbArtwork) { next ->
                            EqualizerSettings.setBandGain(index, next)
                            EqualizerSettingsStore(context).save()
                            gains = gains.toMutableList().also { it[index] = next }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("+12", color = Color(0xFF9BAFC2), fontSize = 7.sp)
                Text("0 dB", color = Color(0xFF9BAFC2), fontSize = 7.sp)
                Text("−12", color = Color(0xFF9BAFC2), fontSize = 7.sp)
            }
        }
    }
}

@Composable
private fun ClassicEqualizerSlider(
    label: String,
    gainDb: Float,
    palette: SkinPalette,
    modifier: Modifier = Modifier,
    trackArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    thumbArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    pressedThumbArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    onGainChange: (Float) -> Unit
) {
    var dragging by remember(label) { mutableStateOf(false) }
    val latestGainDb = rememberUpdatedState(gainDb)
    val latestOnGainChange = rememberUpdatedState(onGainChange)
    Column(
        modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Text("%+.0f".format(gainDb), color = Color(0xFFD4DCE4), fontSize = 7.sp, maxLines = 1)
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 3.dp)
                .background(Color(0xFF0A1118))
                .border(1.dp, Color(0xFF596674))
                .pointerInput(label) {
                    detectDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = { dragging = false },
                        onDragCancel = { dragging = false }
                    ) { change, drag ->
                        change.consume()
                        latestOnGainChange.value(
                            EqualizerUiMath.gainAfterDrag(
                                latestGainDb.value, drag.y, size.height.toFloat()
                            )
                        )
                    }
                }
                .pointerInput(label) {
                    detectTapGestures { offset ->
                        latestOnGainChange.value(
                            EqualizerUiMath.gainAtPosition(offset.y, size.height.toFloat())
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (trackArtwork != null) {
                Image(
                    bitmap = trackArtwork,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Canvas(Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val centerY = size.height / 2f
                val knobY = (1f - EqualizerUiMath.levelFraction(gainDb)) * size.height
                if (trackArtwork == null) {
                    drawLine(
                        Color(0xFF536171),
                        androidx.compose.ui.geometry.Offset(centerX, 2f),
                        androidx.compose.ui.geometry.Offset(centerX, size.height - 2f),
                        3f
                    )
                    drawLine(
                        Color(0xFF8A98A7),
                        androidx.compose.ui.geometry.Offset(1f, centerY),
                        androidx.compose.ui.geometry.Offset(size.width - 1f, centerY),
                        1f
                    )
                    drawLine(
                        Color(palette.accent),
                        androidx.compose.ui.geometry.Offset(centerX, centerY),
                        androidx.compose.ui.geometry.Offset(centerX, knobY),
                        3f
                    )
                }
                if (thumbArtwork == null) {
                    drawRect(
                        Color(0xFFB8C2CC),
                        topLeft = androidx.compose.ui.geometry.Offset(size.width * .12f, knobY - 3f),
                        size = androidx.compose.ui.geometry.Size(size.width * .76f, 6f)
                    )
                    drawLine(
                        Color.White,
                        androidx.compose.ui.geometry.Offset(size.width * .12f, knobY - 3f),
                        androidx.compose.ui.geometry.Offset(size.width * .88f, knobY - 3f),
                        1f
                    )
                }
            }
            val visibleThumbArtwork = if (dragging) pressedThumbArtwork ?: thumbArtwork else thumbArtwork
            if (visibleThumbArtwork != null) {
                Image(
                    bitmap = visibleThumbArtwork,
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = maxHeight * (1f - EqualizerUiMath.levelFraction(gainDb)) - 5.5.dp)
                        .size(11.dp)
                )
            }
        }
        Text(label, color = Color(palette.muted), fontSize = 7.sp, maxLines = 1)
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
        val tileHeight = ClassicSkinRegions.playlistSideRailTileHeight.dp.toPx()
        val tileWidth = size.width.toInt().coerceAtLeast(1)
        var y = 0f
        while (y < size.height) {
            drawImage(
                tileArtwork,
                dstOffset = IntOffset(0, y.toInt()),
                dstSize = IntSize(tileWidth, tileHeight.toInt().coerceAtLeast(1))
            )
            y += tileHeight
        }
        val activeThumb = if (dragging) pressedThumbArtwork ?: thumbArtwork else thumbArtwork
        if (activeThumb != null && size.height > 0f) {
            val thumbWidth = activeThumb.width.dp.toPx()
            val thumbHeight = activeThumb.height.dp.toPx()
            val thumbX = 5.dp.toPx()
            val thumbY = (size.height - thumbHeight).coerceAtLeast(0f) * scrollFraction.coerceIn(0f, 1f)
            drawImage(
                activeThumb,
                dstOffset = IntOffset(thumbX.toInt(), thumbY.toInt()),
                dstSize = IntSize(thumbWidth.toInt(), thumbHeight.toInt())
            )
        }
    }
}

@Composable
private fun ClassicPlaylistWindow(
    modifier: Modifier, palette: SkinPalette, tracks: List<Track>, selectedTrack: Track?,
    onTrackSelected: (Track) -> Unit, onAddFolder: () -> Unit, onAddFiles: () -> Unit,
    onRescan: () -> Unit, onMoveTrack: (Int, Int) -> Unit, onRemoveTrack: (Int) -> Unit,
    onSortTracks: () -> Unit, artwork: ByteArray?, onNewPlaylist: () -> Unit
) {
    val titleArtwork = remember(artwork) { artwork?.let(::decodeClassicPlaylistHeader) }
    val bottomBarArtwork = remember(artwork) { artwork?.let(::decodeClassicPlaylistBottomBar) }
    val leftBorderArtwork = remember(artwork) { artwork?.let { decodeClassicPlaylistSpriteRegion(it, ClassicSkinRegions.playlistLeftBorder) } }
    val rightRailArtwork = remember(artwork) { artwork?.let(::decodeClassicPlaylistRightRail) }
    val scrollbarThumbArtwork = remember(artwork) { artwork?.let { decodeClassicPlaylistSpriteRegion(it, ClassicSkinRegions.playlistScrollbarThumb) } }
    val scrollbarThumbPressedArtwork = remember(artwork) { artwork?.let { decodeClassicPlaylistSpriteRegion(it, ClassicSkinRegions.playlistScrollbarThumbPressed) } }
    val addButtonArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistAddButton) } }
    val removeButtonArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistRemoveButton) } }
    val miscButtonArtwork = remember(artwork) { artwork?.let { decodeClassicSkinRegion(it, ClassicSkinRegions.playlistMiscButton) } }
    val playlistState = rememberLazyListState()
    val playlistScrollScope = rememberCoroutineScope()
    val playingIndex = tracks.indexOfFirst { it.uri == selectedTrack?.uri }
    val totalDuration = PlaylistDurationDisplay.format(tracks.sumOf { it.durationMs.coerceAtLeast(0L) })
    LaunchedEffect(selectedTrack?.uri, tracks) {
        if (playingIndex >= 0) playlistState.animateScrollToItem(playingIndex)
    }
    ClassicWindowFrame("WINAMP PLAYLIST EDITOR", palette, modifier, titleArtwork = titleArtwork) {
        Box(Modifier.fillMaxSize().background(Color(0xFF111A24))) {
            if (bottomBarArtwork != null) {
                Image(
                    bitmap = bottomBarArtwork,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxWidth().height(ClassicSkinRegions.playlistBottomBarHeight.dp)
                        .align(Alignment.BottomCenter)
                )
            }
            Column(Modifier.fillMaxSize().padding(4.dp)) {
            Row(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.verticalGradient(
                listOf(Color(0xFF304B68), Color(0xFF1B3047))))
                .padding(horizontal = 5.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(" #    TITLE", color = Color(0xFFE2EAF2), fontSize = 8.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                Text("${tracks.size} ITEMS", color = Color(0xFFB8D0E6), fontSize = 8.sp)
            }
            Row(Modifier.fillMaxWidth().background(Color(0xFF0B1118)).padding(horizontal = 5.dp, vertical = 3.dp)) {
                Text("FILE", color = Color(0xFF8398AC), fontSize = 7.sp, modifier = Modifier.weight(1f))
                Text("LENGTH", color = Color(0xFF8398AC), fontSize = 7.sp)
            }
            if (tracks.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF080D13)),
                    contentAlignment = Alignment.Center) {
                    Text("ADD MUSIC FILES OR FOLDERS", color = Color(0xFF8294A6), fontSize = 9.sp)
                }
            } else {
                Row(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF080D13))
                    .border(1.dp, Color(0xFF344657))) {
                    if (leftBorderArtwork != null) {
                        ClassicPlaylistSideRail(leftBorderArtwork, Modifier.width(12.dp))
                    }
                    LazyColumn(state = playlistState, modifier = Modifier.weight(1f).fillMaxHeight()) {
                    itemsIndexed(tracks, key = { _, track -> track.uri.toString() }) { index, track ->
                        val current = track.uri == selectedTrack?.uri
                        Row(Modifier.fillMaxWidth()
                            .background(if (current) Color(0xFF263D52) else if (index % 2 == 0) Color(0xFF0C141D) else Color(0xFF101A25))
                            .clickable(role = Role.Button) { onTrackSelected(track) }
                            .semantics {
                                contentDescription = buildString {
                                    append(track.title)
                                    if (track.artist.isNotBlank()) append(", by ${track.artist}")
                                    append(", ${PlaylistDurationDisplay.format(track.durationMs)}")
                                    if (current) append(", currently playing")
                                }
                            }
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text(if (current) "▶" else "%02d.".format(index + 1),
                                color = if (current) Color(0xFF8FE5A0) else Color(0xFF8A9BAD),
                                fontSize = 8.sp, modifier = Modifier.width(28.dp))
                            Text(track.title + if (track.artist.isNotBlank()) "  —  " + track.artist else "",
                                color = if (current) Color(0xFFE3F4E7) else Color(0xFFD0DCE7),
                                fontSize = 8.sp, maxLines = 1,
                                modifier = Modifier.weight(1f).basicMarquee(iterations = Int.MAX_VALUE))
                            val seconds = (track.durationMs / 1000L).coerceAtLeast(0L)
                            Text("%d:%02d".format(seconds / 60L, seconds % 60L),
                                color = Color(0xFF9AAABD), fontSize = 8.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                PlaylistRowButton("▲", enabled = index > 0, palette = palette) {
                                    onMoveTrack(index, index - 1)
                                }
                                PlaylistRowButton("▼", enabled = index < tracks.lastIndex, palette = palette) {
                                    onMoveTrack(index, index + 1)
                                }
                                PlaylistRowButton("×", enabled = true, destructive = true, palette = palette, iconArtwork = removeButtonArtwork) {
                                    onRemoveTrack(index)
                                }
                            }
                        }
                    }
                    }
                    if (rightRailArtwork != null) {
                        ClassicPlaylistSideRail(
                            rightRailArtwork,
                            Modifier.width(ClassicSkinRegions.playlistRightRailWidth.dp),
                            thumbArtwork = scrollbarThumbArtwork,
                            pressedThumbArtwork = scrollbarThumbPressedArtwork,
                            scrollFraction = PlaylistScrollMath.fraction(
                                playlistState.firstVisibleItemIndex, tracks.size
                            ),
                            itemCount = tracks.size,
                            onScrollToFraction = { fraction ->
                                playlistScrollScope.launch {
                                    playlistState.scrollToItem(
                                        PlaylistScrollMath.targetIndex(fraction, tracks.size)
                                    )
                                }
                            }
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                ClassicTool("ADD", palette, iconArtwork = addButtonArtwork, onClick = onAddFiles)
                ClassicTool(
                    "REM", palette, iconArtwork = removeButtonArtwork,
                    enabled = playingIndex >= 0,
                    onClick = { if (playingIndex >= 0) onRemoveTrack(playingIndex) }
                )
                ClassicTool("DIR", palette, onClick = onAddFolder)
                ClassicTool("SCAN", palette, onClick = onRescan)
                ClassicTool("SORT", palette, iconArtwork = miscButtonArtwork, enabled = tracks.size > 1, onClick = onSortTracks)
                Spacer(Modifier.weight(1f))
                ClassicTool("NEW", palette, onClick = onNewPlaylist)
            }
            Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${tracks.size} TRACKS  •  TOTAL $totalDuration", color = Color(0xFF8398AC), fontSize = 7.sp)
                Text(if (playingIndex >= 0) "▶ PLAYING ${playingIndex + 1}/${tracks.size}" else "STOPPED",
                    color = Color(0xFF91CBA0), fontSize = 7.sp)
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
private fun PlaylistRowButton(
    label: String,
    enabled: Boolean,
    palette: SkinPalette,
    destructive: Boolean = false,
    iconArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    onClick: () -> Unit
) {
    val foreground = when {
        !enabled -> Color(0xFF536171)
        destructive -> Color(0xFFFFB0A8)
        else -> Color(0xFFD8E5F0)
    }
    Box(
        Modifier.size(width = 23.dp, height = 20.dp)
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF405A70), Color(0xFF172635))
                )
            )
            .border(1.dp, if (enabled) Color(palette.muted) else Color(0xFF293541))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = when (label) {
                    "▲" -> "Move track up"
                    "▼" -> "Move track down"
                    "×" -> "Remove track"
                    else -> label
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (iconArtwork != null) Image(iconArtwork, contentDescription = null,
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        else Text(label, color = foreground, fontSize = 9.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
    }
}

@Composable
private fun ClassicTool(
    label: String, palette: SkinPalette,
    iconArtwork: androidx.compose.ui.graphics.ImageBitmap? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val foreground = if (enabled) Color(palette.accent) else Color(0xFF657586)
    Box(
        Modifier
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFF354B60), Color(0xFF172635))
                )
            )
            .border(1.dp, Color(palette.muted).copy(alpha = if (enabled) .85f else .35f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = when (label) {
                "ADD" -> "Add audio files"
                "REM" -> "Remove selected track"
                "DIR" -> "Add music folder"
                "SCAN" -> "Rescan music library"
                "SORT" -> "Sort playlist by title"
                "NEW" -> "Create playlist"
                else -> label
            } }
            .padding(horizontal = 7.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (iconArtwork != null) Image(iconArtwork, contentDescription = null,
                modifier = Modifier.size(22.dp, 18.dp), contentScale = ContentScale.FillBounds)
            Text(
                label,
                color = foreground,
                fontSize = 8.sp,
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