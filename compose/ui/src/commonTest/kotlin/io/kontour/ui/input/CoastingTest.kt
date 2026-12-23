package io.kontour.ui.input

import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A trackpad left to coast, told from fingers. */
class CoastingTest {

    private fun heard(deltas: List<Float>): Boolean {
        val coasting = Coasting()
        return deltas.map { coasting.hear(it) }.any { it }
    }

    @Test
    fun aTrackpadLeftToCoastIsKnownForIt() {
        assertTrue(heard(List(12) { 40f * 0.94f.pow(it) }))
        // Two frames at once now and then, as a busy page is given them.
        assertTrue(heard(listOf(40f, 38f, 35f, 33f, 31f, 57f, 27f, 25f, 24f, 22f, 21f, 20f)))
    }

    @Test
    fun fingersThatPushOnSpeedUpOrTurnRoundAreNotCoasting() {
        assertFalse(heard(List(30) { 20f }))
        assertFalse(heard(List(30) { 5f + it }))
        assertFalse(heard(listOf(20f, 20f, 20f, 20f, 12f, 5f, 1f, -4f, -12f, -20f, -20f, -20f)))
    }
}
