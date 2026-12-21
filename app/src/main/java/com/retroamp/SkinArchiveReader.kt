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
        if (width !in 1L..16_384L || signedHeight == 0L ||
            signedHeight == Int.MIN_VALUE.toLong() || kotlin.math.abs(signedHeight) > 16_384L ||
            planes != 1 || bitsPerPixel !in setOf(1, 4, 8, 16, 24, 32)
        ) return@runCatching false
        if (compression !in setOf(0L, 3L, 6L) ||
            (compression != 0L && bitsPerPixel !in setOf(16, 32))
        ) return@runCatching false

        val height = kotlin.math.abs(signedHeight)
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
        if (bytes.size < 33 || !signature.indices.all { bytes[it] == signature[it] }) {
            return@runCatching false
        }
        val header = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.BIG_ENDIAN)
        val ihdrLength = header.getInt(8)
        val isIhdr = bytes[12] == 0x49.toByte() && bytes[13] == 0x48.toByte() &&
            bytes[14] == 0x44.toByte() && bytes[15] == 0x52.toByte()
        val width = header.getInt(16).toLong() and 0xFFFF_FFFFL
        val height = header.getInt(20).toLong() and 0xFFFF_FFFFL
        val bitDepth = bytes[24].toInt() and 0xFF
        val colorType = bytes[25].toInt() and 0xFF
        val compression = bytes[26].toInt() and 0xFF
        val filter = bytes[27].toInt() and 0xFF
        val interlace = bytes[28].toInt() and 0xFF
        val validDepth = when (colorType) {
            0 -> bitDepth in setOf(1, 2, 4, 8, 16)
            2, 4, 6 -> bitDepth in setOf(8, 16)
            3 -> bitDepth in setOf(1, 2, 4, 8)
            else -> false
        }
        val crc = java.util.zip.CRC32().apply { update(bytes, 12, 17) }.value
        val storedCrc = header.getInt(29).toLong() and 0xFFFF_FFFFL
        ihdrLength == 13 && isIhdr &&
            width in 1L..16_384L && height in 1L..16_384L &&
            validDepth && compression == 0 && filter == 0 && interlace in 0..1 &&
            crc == storedCrc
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
