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
    fun rejectsArchivesWithoutClassicMainBitmap() {
        val skin = SkinArchiveReader.read(ByteArrayInputStream(archive("readme.txt" to "hello".toByteArray(), "other.bmp" to "image".toByteArray())))
        assertFalse(skin.isClassicSkin())
        assertTrue(skin.assets.keys.any { it.endsWith("other.bmp") })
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
