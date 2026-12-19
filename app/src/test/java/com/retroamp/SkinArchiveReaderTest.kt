package com.retroamp

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkinArchiveReaderTest {
    private fun archive(vararg entries: Pair<String, String>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, value) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(value.toByteArray())
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    @Test
    fun readsClassicWinampAssetsCaseInsensitively() {
        val skin = SkinArchiveReader.read(ByteArrayInputStream(archive("MAIN.BMP" to "main", "PLEDIT.TXT" to "playlist")))
        assertTrue(skin.hasAsset("main.bmp"))
        assertEquals("playlist", String(skin.asset("pledit.txt")!!))
    }

    @Test
    fun findsAssetsInsideFolders() {
        val skin = SkinArchiveReader.read(ByteArrayInputStream(archive("classic/" to "", "classic/main.bmp" to "main")))
        assertTrue(skin.hasAsset("main.bmp"))
        assertTrue(skin.isClassicSkin())
    }

    @Test
    fun rejectsPathTraversalEntries() {
        val failure = runCatching { SkinArchiveReader.read(ByteArrayInputStream(archive("../main.bmp" to "unsafe"))) }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
    }

    @Test
    fun rejectsArchivesWithoutClassicMainBitmap() {
        val skin = SkinArchiveReader.read(ByteArrayInputStream(archive("readme.txt" to "hello", "other.bmp" to "image")))
        assertFalse(skin.isClassicSkin())
        assertTrue(skin.assets.keys.any { it.endsWith("other.bmp") })
    }

    @Test
    fun reportsMissingAssetsWithoutInventingThem() {
        val skin = SkinArchiveReader.read(ByteArrayInputStream(archive("readme.txt" to "hello")))
        assertFalse(skin.hasAsset("main.bmp"))
        assertEquals(null, skin.asset("main.bmp"))
    }
}
