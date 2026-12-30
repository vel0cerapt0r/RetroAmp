package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkinRegionParserTest {
    @Test
    fun parsesMultiplePolygonsPerSectionAndNormalizesSectionNames() {
        val source = """
            [Normal]
            NumPoints=4, 3
            PointList=0,0, 275,0, 275,116, 0,116, 10,10, 20,10, 15,20

            [Equalizer]
            NumPoints=4
            PointList=0,0 275,0 275,116 0,116
        """.trimIndent()
        val parsed = SkinRegionParser.parse(source)
        assertEquals(2, parsed["normal"]?.size)
        assertEquals(
            listOf(SkinPoint(0, 0), SkinPoint(275, 0), SkinPoint(275, 116), SkinPoint(0, 116)),
            parsed["normal"]?.first()?.points
        )
        assertEquals(1, parsed["equalizer"]?.size)
    }

    @Test
    fun ignoresCommentsAndIncompletePolygonDefinitions() {
        val source = """
            ; comment
            [Normal]
            NumPoints=4
            PointList=0,0, 275,0, 275,116 ; trailing comment

            [Equalizer]
            NumPoints=2
            PointList=0,0, 1,1
        """.trimIndent()
        assertTrue(SkinRegionParser.parse(source).isEmpty())
    }

    @Test
    fun rejectsOutOfBoundsAndMalformedCoordinatesWithoutCrashing() {
        val source = """
            [Normal]
            NumPoints=4
            PointList=-1,0, 275,0, 275,116, 0,116

            [Equalizer]
            NumPoints=4
            PointList=0,0, 276,0, 275,116, 0,116
        """.trimIndent()
        assertTrue(SkinRegionParser.parse(source).isEmpty())
        assertTrue(SkinRegionParser.parse("[Normal]\nNumPoints=bad\nPointList=0,0".trimIndent()).isEmpty())
    }

    @Test
    fun emptyAndCommentOnlyFilesProduceNoMasks() {
        assertTrue(SkinRegionParser.parse("").isEmpty())
        assertTrue(SkinRegionParser.parse("; only a comment\n// another comment").isEmpty())
    }
}
