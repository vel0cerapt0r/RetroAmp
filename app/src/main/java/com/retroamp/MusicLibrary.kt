package com.retroamp

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns

class MusicLibrary(
    private val resolver: ContentResolver,
    private val context: Context
) {
    fun loadTracks(folderUris: List<Uri> = emptyList(), fileUris: List<Uri> = emptyList()): List<Track> {
        val result = linkedMapOf<String, Track>()
        loadMediaStore().forEach { result[it.uri.toString()] = it }
        folderUris.forEach { folder -> runCatching { loadFolder(folder, result, 0) } }
        fileUris.forEach { uri -> createTrack(uri)?.let { result[uri.toString()] = it } }
        return result.values.sortedBy { it.title.lowercase() }
    }

    private fun loadMediaStore(): List<Track> {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val result = mutableListOf<Track>()
        resolver.query(collection, projection, selection, null, "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC")?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val uri = ContentUris.withAppendedId(collection, id)
                result += Track(
                    id = uri.toString().hashCode().toLong(),
                    title = cursor.getString(titleColumn) ?: "Unknown title",
                    artist = cursor.getString(artistColumn) ?: "Unknown artist",
                    album = cursor.getString(albumColumn) ?: "Unknown album",
                    uri = uri,
                    durationMs = cursor.getLong(durationColumn)
                )
            }
        }
        return result
    }

    private fun loadFolder(treeUri: Uri, output: MutableMap<String, Track>, depth: Int) {
        if (depth > 8 || output.size >= MAX_TRACKS) return
        val documentId = DocumentsContract.getTreeDocumentId(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val mimeColumn = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext() && output.size < MAX_TRACKS) {
                val id = cursor.getString(idColumn)
                val mime = cursor.getString(mimeColumn)
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    loadFolder(DocumentsContract.buildTreeDocumentUri(treeUri.authority, id), output, depth + 1)
                } else if (mime.startsWith("audio/")) {
                    val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                    createTrack(uri)?.let { output[uri.toString()] = it }
                }
            }
        }
    }

    private fun createTrack(uri: Uri): Track? {
        var title = "Unknown title"
        var artist = "Unknown artist"
        var album = "Unknown album"
        var duration = 0L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) title = cursor.getString(0)?.substringBeforeLast('.') ?: title
        }
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: title
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: artist
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM) ?: album
            duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            // Some document providers do not expose metadata; the file name remains usable.
        } finally {
            runCatching { retriever.release() }
        }
        return Track(uri.toString().hashCode().toLong(), title, artist, album, uri, duration)
    }

    companion object {
        private const val MAX_TRACKS = 10_000
    }
}
