package com.retroamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class EqualizerPresetsTest {
    @Test
    fun exposesSeventeenOriginalWinampPresetsPlusFlat() {
        assertEquals(18, EqualizerPresets.all.size)
        assertEquals(
            listOf(
                "Classical", "Club", "Dance", "Flat", "Laptop speakers/headphones",
                "Large hall", "Party", "Pop", "Reggae", "Rock", "Soft", "Ska",
                "Full Bass", "Soft Rock", "Full Treble", "Full Bass & Treble", "Live", "Techno"
            ).toSet(),
            EqualizerPresets.all.map { it.name }.toSet()
        )
    }

    @Test
    fun flatPresetHasZeroGainOnEveryBandAndPreamp() {
        val flat = EqualizerPresets.find("Flat")
        assertNotNull(flat)
        assertEquals(List(10) { 0f }, flat!!.bandGainsDb)
        assertEquals(0f, flat.preampDb, 0f)
    }

    @Test
    fun convertsOriginalWinampEqfStepsToDecibels() {
        val fullBass = EqualizerPresets.find("Full Bass")!!
        assertEquals(5.625f, fullBass.bandGainsDb[0], 0.0001f)
        assertEquals(-7.125f, fullBass.bandGainsDb[8], 0.0001f)
        val classical = EqualizerPresets.find("Classical")!!
        assertEquals(-4.875f, classical.bandGainsDb[6], 0.0001f)
        assertEquals(-6.375f, classical.bandGainsDb[9], 0.0001f)
    }

    @Test
    fun everyPresetFitsTheTenBandDspRange() {
        EqualizerPresets.all.forEach { preset ->
            assertEquals(10, preset.bandGainsDb.size)
            preset.bandGainsDb.forEach { assertEquals(it, it.coerceIn(-12f, 12f), 0f) }
            assertEquals(preset.preampDb, preset.preampDb.coerceIn(-12f, 12f), 0f)
        }
    }

    @Test
    fun matchingDetectsPresetAndReturnsNullForCustomCurve() {
        val rock = EqualizerPresets.find("Rock")!!
        assertEquals("Rock", EqualizerPresets.match(rock.bandGainsDb, rock.preampDb)?.name)
        assertNull(EqualizerPresets.match(rock.bandGainsDb.mapIndexed { i, v -> if (i == 0) v + 1f else v }, rock.preampDb))
    }
}
