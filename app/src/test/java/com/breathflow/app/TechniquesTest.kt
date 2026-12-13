package com.breathflow.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the technique catalogue: timings stay sane, health copy stays
 * wellness-only, and every breath-hold technique carries its caution.
 */
class TechniquesTest {

    @Test
    fun catalogueHasThirteenUniqueTechniques() {
        assertEquals(13, allTechniques.size)
        assertEquals(allTechniques.size, allTechniques.map { it.id }.toSet().size)
    }

    @Test
    fun everyStepHasPositiveDuration() {
        allTechniques.forEach { technique ->
            assertTrue(technique.name, technique.steps.isNotEmpty())
            technique.steps.forEach { step ->
                assertTrue("${technique.id} step", step.millis > 0)
            }
        }
    }

    @Test
    fun holdTechniquesCarryCaution() {
        val holdTypes = setOf(PhaseType.HOLD_FULL, PhaseType.HOLD_EMPTY)
        allTechniques
            .filter { t -> t.steps.any { it.type in holdTypes } }
            .forEach { t ->
                assertTrue("${t.id} needs a hold caution", !t.caution.isNullOrBlank())
            }
    }

    @Test
    fun kapalabhatiKeepsItsCaution() {
        val kapala = allTechniques.first { it.id == "kapalabhati" }
        assertTrue(kapala.caution!!.contains("pregnant"))
        assertEquals(3, kapala.cycles)
    }

    @Test
    fun noDrugOrTreatmentClaims() {
        val banned = listOf(
            "tranquilliser", "tranquilizer", "sedative", "COPD",
            "treats", "cures", "beat mindfulness", "eases breathlessness"
        )
        allTechniques.forEach { t ->
            val text = (t.summary + " " + t.origin).lowercase()
            banned.forEach { word ->
                assertFalse("${t.id} must not claim '$word'", text.contains(word.lowercase()))
            }
        }
    }

    @Test
    fun disclaimerIsWellnessOnly() {
        assertTrue(WELLNESS_DISCLAIMER.contains("does not diagnose"))
        assertTrue(WELLNESS_DISCLAIMER.contains("not a substitute for medical"))
    }

    @Test
    fun knownProtocolsKeepTheirTimings() {
        val box = allTechniques.first { it.id == "box" }
        assertEquals(listOf(4000L, 4000L, 4000L, 4000L), box.steps.map { it.millis })

        val relax = allTechniques.first { it.id == "478" }
        assertEquals(listOf(4000L, 7000L, 8000L), relax.steps.map { it.millis })
        assertEquals(4, relax.cycles)

        val sigh = allTechniques.first { it.id == "sigh" }
        assertEquals(listOf(2000L, 1000L, 7000L), sigh.steps.map { it.millis })
    }
}
