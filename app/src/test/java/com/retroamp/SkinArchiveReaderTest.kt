package com.retroamp

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkinArchiveReaderTest {
    private fun bmpHeader(): ByteArray = ByteBuffer.allocate(58).order(ByteOrder.LITTLE_ENDIAN).apply {
        put(byteArrayOf(0x42, 0x4D))
        putInt(58)
        putInt(0)
        putInt(54)
        putInt(40)
        putInt(1)
        putInt(1)
        putShort(1)
        putShort(24)
        putInt(0)
        putInt(4)
        putInt(0)
        putInt(0)
        putInt(0)
        putInt(0)
    }.array()

    private fun pngChunk(type: String, data: ByteArray = byteArrayOf()): ByteArray {
        val typeBytes = type.toByteArray(Charsets.US_ASCII)
        val crc = java.util.zip.CRC32().apply {
            update(typeBytes)
            update(data)
        }
        return ByteBuffer.allocate(12 + data.size).order(ByteOrder.BIG_ENDIAN).apply {
            putInt(data.size)
            put(typeBytes)
            put(data)
            putInt(crc.value.toInt())
        }.array()
    }

    private fun archive(vararg entries: Pair<String, ByteArray>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, value) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(value)
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    @Test
    fun importedArchiveCacheLoadsOnceForSameSkin() {
        val cache = SkinArchiveCache()
        val archive = SkinArchive(mapOf("main.bmp" to byteArrayOf(1, 2, 3)))
        var loads = 0
        val first = cache.get("skin-a") { loads++; archive }
        val second = cache.get("skin-a") { loads++; null }
        assertEquals(1, loads)
        assertTrue(first === second)
    }

    @Test
    fun importedArchiveCacheReloadsWhenSkinChanges() {
        val cache = SkinArchiveCache()
        val first = SkinArchive(mapOf("main.bmp" to byteArrayOf(1)))
        val second = SkinArchive(mapOf("main.bmp" to byteArrayOf(2)))
        assertTrue(cache.get("skin-a") { first } === first)
        assertTrue(cache.get("skin-b") { second } === second)
    }

    @Test
    fun readsClassicWinampAssetsCaseInsensitively() {
        val skin = SkinArchiveReader.read(ByteArrayInputStream(archive("MAIN.BMP" to bmpHeader(), "PLEDIT.TXT" to "playlist".toByteArray())))
        assertTrue(skin.hasAsset("main.bmp"))
        assertEquals("playlist", String(skin.asset("pledit.txt")!!))
    }

    @Test
    fun findsAssetsInsideFolders() {
        val skin = SkinArchiveReader.read(ByteArrayInputStream(archive("classic/" to ByteArray(0), "classic/main.bmp" to bmpHeader())))
        assertTrue(skin.hasAsset("main.bmp"))
        assertTrue(skin.isClassicSkin())
    }

    @Test
    fun rejectsPathTraversalEntries() {
        val failure = runCatching { SkinArchiveReader.read(ByteArrayInputStream(archive("../main.bmp" to bmpHeader()))) }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun rejectsWindowsPathTraversalEntries() {
        val failure = runCatching {
            SkinArchiveReader.read(ByteArrayInputStream(archive("..\\\\main.bmp" to bmpHeader())))
        }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun rejectsAbsoluteWindowsArchivePaths() {
        val failure = runCatching {
            SkinArchiveReader.read(ByteArrayInputStream(archive("C:\\\\skins\\\\main.bmp" to bmpHeader())))
        }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun rejectsArchivesWithMoreThanMaximumEntries() {
        val entries = (0..256).map { "asset-$it.txt" to byteArrayOf(it.toByte()) }.toTypedArray()
        val failure = runCatching {
            SkinArchiveReader.read(ByteArrayInputStream(archive(*entries)))
        }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun rootAssetTakesPrecedenceOverNestedDuplicate() {
        val nested = bmpHeader().also { it[54] = 1 }
        val root = bmpHeader().also { it[54] = 2 }
        val skin = SkinArchiveReader.read(ByteArrayInputStream(
            archive("folder/main.bmp" to nested, "main.bmp" to root)
        ))
        assertEquals(2, skin.asset("main.bmp")!![54].toInt())
    }

    @Test
    fun rejectsArchivesWithoutClassicMainBitmap() {
        val skin = SkinArchiveReader.read(ByteArrayInputStream(archive("readme.txt" to "hello".toByteArray(), "other.bmp" to "image".toByteArray())))
        assertFalse(skin.isClassicSkin())
        assertTrue(skin.assets.keys.any { it.endsWith("other.bmp") })
    }

    @Test
    fun rejectsTruncatedBmpHeader() {
        val truncated = byteArrayOf(0x42, 0x4D) + ByteArray(24)
        assertFalse(SkinArchive(mapOf("main.bmp" to truncated)).isClassicSkin())
    }

    @Test
    fun acceptsValidPngImageHeader() {
        val png = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/iZk9HQAAAABJRU5ErkJggg=="
        )
        assertTrue(SkinArchive(mapOf("main.bmp" to png)).isClassicSkin())
    }

    @Test
    fun rejectsPngWithInvalidIhdrCrc() {
        val malformed = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/iZk9HQAAAABJRU5ErkJggg=="
        ).also { it[32] = (it[32].toInt() xor 1).toByte() }
        assertFalse(SkinArchive(mapOf("main.bmp" to malformed)).isClassicSkin())
    }

    @Test
    fun rejectsPngWithInvalidIdatCrc() {
        val malformed = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/iZk9HQAAAABJRU5ErkJggg=="
        ).also { it[53] = (it[53].toInt() xor 1).toByte() }
        assertFalse(SkinArchive(mapOf("main.bmp" to malformed)).isClassicSkin())
    }

    @Test
    fun rejectsPngChunkNamesWithInvalidCharactersOrReservedBit() {
        val signature = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        )
        val header = pngChunk("IHDR", pngHeader(8, 6))
        val dataAndEnd = pngChunk("IDAT", byteArrayOf(1)) + pngChunk("IEND")
        val invalidCharacter = signature + header + pngChunk("tE1t", "x".toByteArray()) + dataAndEnd
        val invalidReservedBit = signature + header + pngChunk("tEat", "x".toByteArray()) + dataAndEnd
        assertFalse(SkinArchive(mapOf("main.bmp" to invalidCharacter)).isClassicSkin())
        assertFalse(SkinArchive(mapOf("main.bmp" to invalidReservedBit)).isClassicSkin())
    }

    @Test
    fun rejectsUnknownCriticalPngChunk() {
        val valid = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/iZk9HQAAAABJRU5ErkJggg=="
        )
        val malformed = valid.copyOfRange(0, 33) + pngChunk("ABCD") + valid.copyOfRange(33, valid.size)
        assertFalse(SkinArchive(mapOf("main.bmp" to malformed)).isClassicSkin())
    }

    @Test
    fun rejectsPngWithUnsupportedBitDepthAndColorType() {
        val malformed = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/iZk9HQAAAABJRU5ErkJggg=="
        ).also { it[24] = 3 }
        assertFalse(SkinArchive(mapOf("main.bmp" to malformed)).isClassicSkin())
    }


    private fun pngHeader(bitDepth: Int, colorType: Int): ByteArray = ByteBuffer.allocate(13)
        .order(ByteOrder.BIG_ENDIAN).apply {
            putInt(1)
            putInt(1)
            put(bitDepth.toByte())
            put(colorType.toByte())
            put(0)
            put(0)
            put(0)
        }.array()

    @Test
    fun rejectsPngWithNonConsecutiveIdatChunks() {
        val png = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        ) + pngChunk("IHDR", pngHeader(8, 6)) +
            pngChunk("IDAT", byteArrayOf(1)) +
            pngChunk("tEXt", "key=value".toByteArray()) +
            pngChunk("IDAT", byteArrayOf(2)) + pngChunk("IEND")
        assertFalse(SkinArchive(mapOf("main.bmp" to png)).isClassicSkin())
    }

    @Test
    fun rejectsIndexedPngWithoutPalette() {
        val png = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        ) + pngChunk("IHDR", pngHeader(1, 3)) +
            pngChunk("IDAT", byteArrayOf(1)) + pngChunk("IEND")
        assertFalse(SkinArchive(mapOf("main.bmp" to png)).isClassicSkin())
    }

    @Test
    fun acceptsIndexedPngWithValidPalette() {
        val png = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
        ) + pngChunk("IHDR", pngHeader(1, 3)) +
            pngChunk("PLTE", byteArrayOf(0, 0, 0, -1, -1, -1)) +
            pngChunk("IDAT", byteArrayOf(1)) + pngChunk("IEND")
        assertTrue(SkinArchive(mapOf("main.bmp" to png)).isClassicSkin())
    }

    @Test
    fun rejectsPngWithOnlySignature() {
        val signature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        assertFalse(SkinArchive(mapOf("main.bmp" to signature)).isClassicSkin())
    }

    @Test
    fun rejectsPngWithIhdrButNoImageData() {
        val png = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/iZk9HQAAAABJRU5ErkJggg=="
        ).copyOf(33)
        assertFalse(SkinArchive(mapOf("main.bmp" to png)).isClassicSkin())
    }

    @Test
    fun rejectsPngWithTruncatedFinalChunk() {
        val png = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/iZk9HQAAAABJRU5ErkJggg=="
        ).copyOf(67)
        assertFalse(SkinArchive(mapOf("main.bmp" to png)).isClassicSkin())
    }

    @Test
    fun rejectsPngWithTrailingBytesAfterIend() {
        val png = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/iZk9HQAAAABJRU5ErkJggg=="
        ) + byteArrayOf(1)
        assertFalse(SkinArchive(mapOf("main.bmp" to png)).isClassicSkin())
    }

    @Test
    fun acceptsStructurallyValidBmpHeader() {
        assertTrue(SkinArchive(mapOf("main.bmp" to bmpHeader())).isClassicSkin())
    }

    @Test
    fun rejectsBmpWhoseDeclaredFileSizeExceedsPayload() {
        val malformed = bmpHeader().also {
            it[2] = 0x7F
            it[3] = 0x7F
            it[4] = 0x7F
            it[5] = 0x7F
        }
        assertFalse(SkinArchive(mapOf("main.bmp" to malformed)).isClassicSkin())
    }

    private fun indexedBmpHeader(includePalette: Boolean): ByteArray {
        val pixelOffset = if (includePalette) 58 else 54
        val fileSize = pixelOffset + 4
        return ByteBuffer.allocate(fileSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            put(byteArrayOf(0x42, 0x4D))
            putInt(fileSize)
            putInt(0)
            putInt(pixelOffset)
            putInt(40)
            putInt(1)
            putInt(1)
            putShort(1)
            putShort(8)
            putInt(0)
            putInt(4)
            putInt(0)
            putInt(0)
            putInt(if (includePalette) 1 else 0)
            putInt(0)
            if (includePalette) putInt(0x00FFFFFF)
        }.array()
    }

    @Test
    fun rejectsIndexedBmpWithoutColorTableBeforePixelData() {
        assertFalse(SkinArchive(mapOf("main.bmp" to indexedBmpHeader(false))).isClassicSkin())
    }

    @Test
    fun acceptsIndexedBmpWithDeclaredColorTable() {
        assertTrue(SkinArchive(mapOf("main.bmp" to indexedBmpHeader(true))).isClassicSkin())
    }

    @Test
    fun rejectsBmpWithUnsupportedBitDepth() {
        val malformed = bmpHeader().also { it[28] = 2 }
        assertFalse(SkinArchive(mapOf("main.bmp" to malformed)).isClassicSkin())
    }

    @Test
    fun rejectsPngWithZeroDimensions() {
        val malformed = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR4nGP4z8DwHwAFAAH/iZk9HQAAAABJRU5ErkJggg=="
        ).also {
            it[19] = 0
            it[23] = 0
        }
        assertFalse(SkinArchive(mapOf("main.bmp" to malformed)).isClassicSkin())
    }

    @Test
    fun rejectsMainBmpEntryThatIsNotAnImage() {
        val skin = SkinArchiveReader.read(ByteArrayInputStream(archive("main.bmp" to "not an image".toByteArray())))
        assertFalse(skin.isClassicSkin())
    }

    @Test
    fun reportsMissingAssetsWithoutInventingThem() {
        val skin = SkinArchiveReader.read(ByteArrayInputStream(archive("readme.txt" to "hello".toByteArray())))
        assertFalse(skin.hasAsset("main.bmp"))
        assertEquals(null, skin.asset("main.bmp"))
    }
}
