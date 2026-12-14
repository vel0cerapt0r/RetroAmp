package com.retroamp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

class SkinStore(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("retroamp_skins", Context.MODE_PRIVATE)
    private val importedDirectory = File(appContext.filesDir, "skins/imported").apply { mkdirs() }

    fun allSkins(): List<SkinDefinition> = SkinCatalog.builtIns + readSavedSkins()

    fun selectedSkin(): SkinDefinition {
        val id = preferences.getString(KEY_SELECTED, "classic-silver") ?: "classic-silver"
        return allSkins().firstOrNull { it.id == id } ?: SkinCatalog.builtIns.first()
    }

    fun select(id: String): SkinDefinition {
        val skin = allSkins().firstOrNull { it.id == id } ?: SkinCatalog.builtIns.first()
        preferences.edit().putString(KEY_SELECTED, skin.id).apply()
        return skin
    }

    fun createCustom(name: String, palette: SkinPalette): SkinDefinition {
        val cleanName = name.trim().take(32)
        require(cleanName.isNotBlank()) { "Skin name cannot be empty" }
        val skin = SkinDefinition(
            id = "custom-" + cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-') +
                "-" + System.currentTimeMillis().toString().takeLast(5),
            name = cleanName,
            description = "User-created RetroAmp theme",
            palette = palette
        )
        val saved = readSavedSkins().toMutableList().apply { add(skin) }
        writeSavedSkins(saved)
        preferences.edit().putString(KEY_SELECTED, skin.id).apply()
        return skin
    }

    @Throws(IllegalArgumentException::class)
    fun importWsz(displayName: String, input: InputStream): SkinDefinition {
        val safeName = displayName.substringAfterLast('/').substringAfterLast('\\')
            .removeSuffix(".wsz").removeSuffix(".WSZ").take(48).ifBlank { "Imported skin" }
        val target = File(importedDirectory, "skin-${System.currentTimeMillis()}.wsz")
        var total = 0L
        target.outputStream().use { output ->
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_ARCHIVE_BYTES) { "Skin archive is too large (max 16 MB)" }
                output.write(buffer, 0, count)
            }
        }

        val entries = mutableSetOf<String>()
        var expandedBytes = 0L
        var entryCount = 0
        try {
            ZipInputStream(target.inputStream()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    entryCount += 1
                    require(entryCount <= MAX_ENTRIES) { "Skin archive contains too many files" }
                    val normalized = entry.name.replace('\\', '/')
                    require(!normalized.startsWith("/") && normalized.split('/').none { it == ".." }) {
                        "Unsafe path in skin archive"
                    }
                    if (!entry.isDirectory) {
                        entries.add(normalized.substringAfterLast('/').lowercase())
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = zip.read(buffer)
                            if (count < 0) break
                            expandedBytes += count
                            require(expandedBytes <= MAX_EXPANDED_BYTES) { "Expanded skin archive is too large" }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        } catch (error: Exception) {
            target.delete()
            if (error is IllegalArgumentException) throw error
            throw IllegalArgumentException("This is not a valid .wsz ZIP skin archive", error)
        }

        require(entries.isNotEmpty()) { "The skin archive is empty" }
        require(entries.any { it.endsWith(".bmp") || it.endsWith(".png") || it.endsWith(".txt") }) {
            "The archive does not contain recognizable classic skin assets"
        }

        val skin = SkinDefinition(
            id = "wsz-" + target.nameWithoutExtension,
            name = safeName,
            description = "Imported .wsz package · classic palette preview",
            palette = SkinCatalog.builtIns.first().palette,
            imported = true
        )
        writeSavedSkins(readSavedSkins() + skin)
        preferences.edit().putString(KEY_SELECTED, skin.id).apply()
        return skin
    }

    private fun readSavedSkins(): List<SkinDefinition> {
        val raw = preferences.getString(KEY_CUSTOM, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val p = item.optJSONObject("palette") ?: return@mapNotNull null
                SkinDefinition(
                    id = item.getString("id"),
                    name = item.getString("name"),
                    description = item.optString("description", "User theme"),
                    palette = SkinPalette(
                        p.getInt("background"), p.getInt("panel"), p.getInt("accent"),
                        p.getInt("text"), p.getInt("row"), p.getInt("muted"),
                        p.optInt("display", 0xFF14283F.toInt()), p.optInt("displayText", 0xFF9DE5FF.toInt())
                    ),
                    imported = item.optBoolean("imported", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeSavedSkins(skins: List<SkinDefinition>) {
        val array = JSONArray()
        skins.forEach { skin ->
            val p = skin.palette
            val palette = JSONObject()
                .put("background", p.background).put("panel", p.panel)
                .put("accent", p.accent).put("text", p.text)
                .put("row", p.row).put("muted", p.muted)
                .put("display", p.display).put("displayText", p.displayText)
            array.put(JSONObject()
                .put("id", skin.id).put("name", skin.name)
                .put("description", skin.description)
                .put("imported", skin.imported).put("palette", palette))
        }
        preferences.edit().putString(KEY_CUSTOM, array.toString()).apply()
    }

    companion object {
        private const val KEY_SELECTED = "selected_skin"
        private const val KEY_CUSTOM = "custom_skins"
        private const val MAX_ARCHIVE_BYTES = 16L * 1024 * 1024
        private const val MAX_EXPANDED_BYTES = 32L * 1024 * 1024
        private const val MAX_ENTRIES = 256
    }
}
