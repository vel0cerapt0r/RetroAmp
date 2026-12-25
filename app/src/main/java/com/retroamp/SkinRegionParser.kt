package com.retroamp

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

internal data class SkinPoint(val x: Int, val y: Int)
internal data class SkinPolygon(val points: List<SkinPoint>)

/** Parser for Winamp REGION.TXT polygon masks. */
internal object SkinRegionParser {
    private const val MAX_TEXT_LENGTH = 64 * 1024
    private const val MAX_SECTIONS = 16
    private const val MAX_POLYGON_POINTS = 1024

    fun parse(bytes: ByteArray): Map<String, List<SkinPolygon>> =
        parse(bytes.toString(Charsets.UTF_8))

    fun parse(text: String): Map<String, List<SkinPolygon>> {
        if (text.isBlank() || text.length > MAX_TEXT_LENGTH) return emptyMap()

        val sections = linkedMapOf<String, MutableMap<String, String>>()
        var currentSection: String? = null

        text.lineSequence().forEach { rawLine ->
            val line = rawLine.substringBefore(';').substringBefore("//").trim()
            if (line.isBlank()) return@forEach

            if (line.startsWith('[') && line.endsWith(']')) {
                val name = line.substring(1, line.length - 1).trim().lowercase()
                if (name.isNotBlank() && (sections.containsKey(name) || sections.size < MAX_SECTIONS)) {
                    currentSection = name
                    sections.getOrPut(name) { linkedMapOf() }
                } else {
                    currentSection = null
                }
                return@forEach
            }

            val section = currentSection ?: return@forEach
            val separator = line.indexOf('=')
            if (separator <= 0) return@forEach
            val key = line.substring(0, separator).trim().lowercase()
            if (key == "numpoints" || key == "pointlist") {
                sections.getValue(section)[key] = line.substring(separator + 1).trim()
            }
        }

        val result = linkedMapOf<String, List<SkinPolygon>>()
        sections.forEach { (sectionName, values) ->
            val pointCounts = parseIntegers(values["numpoints"] ?: return@forEach) ?: return@forEach
            val coordinates = parseIntegers(values["pointlist"] ?: return@forEach) ?: return@forEach
            if (pointCounts.isEmpty() || coordinates.size % 2 != 0 ||
                pointCounts.sumOf { it.coerceAtLeast(0).toLong() } > MAX_POLYGON_POINTS
            ) return@forEach

            val polygons = mutableListOf<SkinPolygon>()
            var pointIndex = 0
            pointCounts.forEach { count ->
                if (count < 3) {
                    pointIndex += count.coerceAtLeast(0)
                    return@forEach
                }
                if (count > MAX_POLYGON_POINTS || pointIndex + count > coordinates.size / 2) {
                    pointIndex = coordinates.size / 2
                    return@forEach
                }

                val points = (0 until count).map { index ->
                    val coordinateIndex = (pointIndex + index) * 2
                    SkinPoint(coordinates[coordinateIndex], coordinates[coordinateIndex + 1])
                }
                pointIndex += count

                if (points.all { it.x in 0..275 && it.y in 0..116 }) {
                    polygons += SkinPolygon(points)
                }
            }
            if (polygons.isNotEmpty()) result[sectionName] = polygons
        }
        return result
    }

    private fun parseIntegers(value: String): List<Int>? {
        val tokens = value.split(Regex("[,\\s]+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        val numbers = tokens.map { it.toIntOrNull() ?: return null }
        return numbers.takeIf { it.size <= MAX_POLYGON_POINTS * 2 }
    }
}

/** Scales REGION.TXT's 275x116 coordinates with the window while preserving its polygon edges. */
internal class WinampSkinRegionShape(
    private val polygons: List<SkinPolygon>
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path().apply { fillType = PathFillType.NonZero }
        val scaleX = size.width / 275f
        val scaleY = size.height / 116f

        polygons.forEach { polygon ->
            val points = polygon.points
            if (points.size < 3) return@forEach
            path.moveTo(points.first().x * scaleX, points.first().y * scaleY)
            points.drop(1).forEach { point ->
                path.lineTo(point.x * scaleX, point.y * scaleY)
            }
            path.close()
        }
        return Outline.Generic(path)
    }
}
