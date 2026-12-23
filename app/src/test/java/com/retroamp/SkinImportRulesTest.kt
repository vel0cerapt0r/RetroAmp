package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Test

class SkinImportRulesTest {
    @Test
    fun stripsWszExtensionWithoutCaseSensitivity() {
        assertEquals("Classic Silver", SkinImportRules.displayName("Classic Silver.Wsz"))
        assertEquals("Classic Silver", SkinImportRules.displayName("Classic Silver.WSZ"))
    }

    @Test
    fun stripsPathComponentsBeforeUsingDisplayName() {
        assertEquals("Retro", SkinImportRules.displayName("C:\\skins\\Retro.wsz"))
        assertEquals("Retro", SkinImportRules.displayName("folder/Retro.WsZ"))
    }

    @Test
    fun trimsAndLimitsImportedSkinName() {
        assertEquals("Retro", SkinImportRules.displayName("  Retro.wsz  "))
        assertEquals(48, SkinImportRules.displayName("A".repeat(60) + ".wsz").length)
    }

    @Test
    fun usesFallbackForBlankImportedSkinName() {
        assertEquals("Imported skin", SkinImportRules.displayName("   .wsz"))
    }
}
