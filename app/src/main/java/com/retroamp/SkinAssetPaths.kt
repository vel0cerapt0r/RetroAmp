package com.retroamp

internal object SkinAssetPaths {
    private val classicAssets = setOf("main.bmp")
    fun builtInPath(skinId: String, assetName: String): String? {
        val name = assetName.substringAfterLast('/').lowercase()
        return if (skinId == "classic-silver" && name in classicAssets) "skins/classic-silver/$name" else null
    }
}
