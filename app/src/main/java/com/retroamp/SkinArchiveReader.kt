package com.retroamp

import java.io.InputStream
import java.util.LinkedHashMap
import java.util.zip.ZipInputStream

data class SkinArchive internal constructor(val assets: Map<String, ByteArray>) {
    fun hasAsset(name: String): Boolean = asset(name) != null

    fun isClassicSkin(): Boolean {
        val bytes = asset("main.bmp") ?: return false
        return isValidBmp(bytes) || isValidPng(bytes)
    }

    private fun isValidBmp(bytes: ByteArray): Boolean = runCatching {
        if (bytes.size < 54 || bytes[0] != 0x42.toByte() || bytes[1] != 0x4D.toByte()) {
            return@runCatching false
        }
        val header = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        val fileSize = header.getInt(2).toLong() and 0xFFFF_FFFFL
        val pixelOffset = header.getInt(10).toLong() and 0xFFFF_FFFFL
        val dibSize = header.getInt(14).toLong() and 0xFFFF_FFFFL
        if (dibSize < 40 || dibSize > bytes.size - 14L) return@runCatching false

        val width = header.getInt(18).toLong()
        val signedHeight = header.getInt(22).toLong()
        val planes = header.getShort(26).toInt() and 0xFFFF
        val bitsPerPixel = header.getShort(28).toInt() and 0xFFFF
        val compression = header.getInt(30).toLong() and 0xFFFF_FFFFL
        val colorsUsed = header.getInt(46).toLong() and 0xFFFF_FFFFL
        if (width !in 1L..16_384L || signedHeight == 0L ||
            signedHeight == Int.MIN_VALUE.toLong() || kotlin.math.abs(signedHeight) > 16_384L ||
            planes != 1 || bitsPerPixel !in setOf(1, 4, 8, 16, 24, 32)
        ) return@runCatching false
        if (compression !in setOf(0L, 3L, 6L) ||
            (compression != 0L && bitsPerPixel !in setOf(16, 32))
        ) return@runCatching false

        val height = kotlin.math.abs(signedHeight)
        val paletteEntries = if (bitsPerPixel <= 8) {
            if (colorsUsed == 0L) 1L shl bitsPerPixel else colorsUsed
        } else 0L
        if (paletteEntries > (1L shl bitsPerPixel) ||
            pixelOffset < 14L + dibSize + paletteEntries * 4L
        ) return@runCatching false

        val rowBits = width * bitsPerPixel
        val rowBytes = ((rowBits + 31L) / 32L) * 4L
        val pixelBytes = rowBytes * height
        val minimumPixelOffset = 14L + dibSize
        val requiredEnd = pixelOffset + pixelBytes
        fileSize in requiredEnd..bytes.size.toLong() &&
            pixelOffset >= minimumPixelOffset &&
            pixelOffset <= fileSize &&
            requiredEnd <= fileSize
    }.getOrDefault(false)

    private fun isValidPng(bytes: ByteArray): Boolean = runCatching {
        val signature = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        )
        if (bytes.size < 8 || !signature.indices.all { bytes[it] == signature[it] }) {
            return@runCatching false
        }

        var offset = 8
        var chunkCount = 0
        var hasHeader = false
        var hasImageData = false
        var imageDataEnded = false
        var hasPalette = false
        var bitDepth = 0
        var colorType = -1
        val crc = java.util.zip.CRC32()
        while (offset <= bytes.size - 12) {
            chunkCount += 1
            if (chunkCount > 4_096) return@runCatching false

            val header = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.BIG_ENDIAN)
            val chunkLength = header.getInt(offset).toLong() and 0xFFFF_FFFFL
            if (chunkLength > Int.MAX_VALUE) return@runCatching false
            val chunkEnd = offset.toLong() + 12L + chunkLength
            if (chunkEnd > bytes.size.toLong()) return@runCatching false

            val length = chunkLength.toInt()
            val typeBytes = bytes.copyOfRange(offset + 4, offset + 8)
            if (typeBytes.any { value ->
                    val character = value.toInt() and 0xFF
                    character !in 65..90 && character !in 97..122
                } || (typeBytes[2].toInt() and 0x20) != 0
            ) return@runCatching false
            val type = String(typeBytes, Charsets.US_ASCII)
            val storedCrc = header.getInt(offset + 8 + length).toLong() and 0xFFFF_FFFFL
            crc.reset()
            crc.update(bytes, offset + 4, length + 4)
            if (crc.value != storedCrc) return@runCatching false

            when (type) {
                "IHDR" -> {
                    if (hasHeader || offset != 8 || length != 13) return@runCatching false
                    val ihdr = java.nio.ByteBuffer.wrap(bytes, offset + 8, 13)
                        .order(java.nio.ByteOrder.BIG_ENDIAN)
                    val width = ihdr.int.toLong() and 0xFFFF_FFFFL
                    val height = ihdr.int.toLong() and 0xFFFF_FFFFL
                    bitDepth = ihdr.get().toInt() and 0xFF
                    colorType = ihdr.get().toInt() and 0xFF
                    val compression = ihdr.get().toInt() and 0xFF
                    val filter = ihdr.get().toInt() and 0xFF
                    val interlace = ihdr.get().toInt() and 0xFF
                    val validDepth = when (colorType) {
                        0 -> bitDepth in setOf(1, 2, 4, 8, 16)
                        2, 4, 6 -> bitDepth in setOf(8, 16)
                        3 -> bitDepth in setOf(1, 2, 4, 8)
                        else -> false
                    }
                    if (width !in 1L..16_384L || height !in 1L..16_384L ||
                        !validDepth || compression != 0 || filter != 0 || interlace !in 0..1
                    ) return@runCatching false
                    hasHeader = true
                }
                "PLTE" -> {
                    if (!hasHeader || hasPalette || hasImageData ||
                        colorType == 0 || colorType == 4 ||
                        length !in 3..768 || length % 3 != 0
                    ) return@runCatching false
                    if (colorType == 3 && length / 3 > (1 shl bitDepth)) {
                        return@runCatching false
                    }
                    hasPalette = true
                }
                "IDAT" -> {
                    if (!hasHeader || imageDataEnded ||
                        (colorType == 3 && !hasPalette)
                    ) return@runCatching false
                    hasImageData = true
                }
                "IEND" -> {
                    if (!hasHeader || !hasImageData || length != 0 ||
                        (colorType == 3 && !hasPalette) ||
                        chunkEnd != bytes.size.toLong()
                    ) return@runCatching false
                    return@runCatching true
                }
                else -> {
                    if (!hasHeader || type.first().isUpperCase()) {
                        return@runCatching false
                    }
                }
            }
            if (hasImageData && type != "IDAT" && type != "IEND") {
                imageDataEnded = true
            }
            offset = chunkEnd.toInt()
        }
        false
    }.getOrDefault(false)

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
                val hasWindowsDrivePrefix = normalized.length >= 3 &&
                    normalized[0].isLetter() && normalized[1] == ':' && normalized[2] == '/'
                require(!normalized.startsWith("/") && !hasWindowsDrivePrefix &&
                    normalized.split('/').none { it == ".." }) {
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
