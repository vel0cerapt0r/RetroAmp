package com.retroamp

internal object SkinImportRules {
    fun displayName(displayName: String): String {
        val fileName = displayName.substringAfterLast('/').substringAfterLast('\\').trim()
        val withoutExtension = if (fileName.endsWith(".wsz", ignoreCase = true)) {
            fileName.dropLast(4)
        } else {
            fileName
        }
        return withoutExtension.trim().take(48).ifBlank { "Imported skin" }
    }
}
