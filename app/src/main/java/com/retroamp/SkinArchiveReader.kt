package com.retroamp

import java.io.InputStream
import java.util.LinkedHashMap
import java.util.zip.ZipInputStream

data class SkinArchive internal constructor(val assets: Map<String, ByteArray>) {
    fun hasAsset(name: String): Boolean = asset(name) != null

    fun isClassicSkin(): Boolean {
        val bytes = asset("main.bmp") ?: return false
        val isBmp = bytes.size >= 26 && bytes[0] == 0x42.toByte() && bytes[1] == 0x4D.toByte()
        val pngSignature = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        )
        val isPng = bytes.size >= pngSignature.size &&
            pngSignature.indices.all { bytes[it] == pngSignature[it] }
        return isBmp || isPng
    }

    fun asset(name: String): ByteArray? {
        val wanted = name.substringAfterLast('/').lowercase()
        return assets[wanted] ?: assets.entries.firstOrNull { it.key.endsWith("/$wanted") }?.value
    }
}

object SkinArchiveReader {
    private const val MAX_ENTRIES = 256
    private const val MAX_EXPANDED_BYTES = 32L * 1024 * 1024

    fun read(input: InputStream): SkinArchive {
        val assets = LinkedHashMap<String, ByteArray>()
        var expandedBytes = 0L
        var entryCount = 0

        ZipInputStream(input).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entryCount += 1
                require(entryCount <= MAX_ENTRIES) { "Skin archive contains too many files" }

                val normalized = entry.name.replace('\\', '/')
                require(!normalized.startsWith("/") && normalized.split('/').none { it == ".." }) {
                    "Unsafe path in skin archive"
                }

                if (!entry.isDirectory) {
                    val bytes = zip.readBytesBounded(MAX_EXPANDED_BYTES - expandedBytes)
                    expandedBytes += bytes.size
                    val key = normalized.trimEnd('/').lowercase()
                    if (key.isNotBlank()) assets.putIfAbsent(key, bytes)
                }
                zip.closeEntry()
            }
        }
        require(assets.isNotEmpty()) { "The skin archive is empty" }
        return SkinArchive(assets)
    }

    private fun InputStream.readBytesBounded(remaining: Long): ByteArray {
        require(remaining >= 0) { "Expanded skin archive is too large" }
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            require(total <= remaining) { "Expanded skin archive is too large" }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }
}

internal class SkinArchiveCache {
    private var cachedSkinId: String? = null
    private var cachedArchive: SkinArchive? = null

    @Synchronized
    fun get(skinId: String, load: () -> SkinArchive?): SkinArchive? {
        if (cachedSkinId == skinId) return cachedArchive
        val archive = load()
        cachedSkinId = skinId
        cachedArchive = archive
        return archive
    }
}
