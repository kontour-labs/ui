package io.kontour.ui.sheet

import io.kontour.ui.design.design
import io.kontour.ui.design.entries
import io.kontour.ui.design.items
import kotlin.math.sign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** `design/fixtures/sheet-wheel.json`, which the Svelte library's `sheet-wheel.test.ts` reads too. */
class SheetTurnsFixtureTest {

    private val fixture = design("fixtures/sheet-wheel.json")

    private val Any?.count get() = (this as Number).toInt()

    @Test
    fun aWheelDoesWhatItDoesInTheSvelteLibrary() {
        val cases = fixture["cases"].items<Any?>()
        assertTrue(cases.size > 20, "only ${cases.size} cases")
        for (case in cases) {
            val each = fixture["defaults"].entries() + case.entries()
            val name = each["name"]
            val turns = SheetTurns()
            var now = 0L
            var at = each["at"].count
            var scrolled = each["content"].count
            var lands = Long.MIN_VALUE
            for (row in each["turns"].items<List<Any?>>()) repeat(row.getOrNull(2)?.count ?: 1) {
                val by = row[1].count
                now += row[0].count
                val to = at + by.sign
                var turn = turns.turn(now, by.toFloat(), busy = now < lands, canStep = to in 0..2, landing = now < lands && at == 2 && by > 0)
                if (turn == SheetTurn.Ask) {
                    turn = when {
                        each["owned"] == true || (by < 0 && scrolled > 0) -> SheetTurn.Content.also { turns.leave() }
                        turns.claim() -> SheetTurn.Step
                        else -> SheetTurn.Hold
                    }
                }
                if (turn == SheetTurn.Content) scrolled = (scrolled + by).coerceAtLeast(0)
                if (turn == SheetTurn.Step) {
                    at = to
                    lands = now + each["moves"].count
                }
            }
            assertEquals(each["ends"].count, at, "$name: where the sheet is")
            if (each["scrolled"] == true) assertTrue(scrolled > 0, "$name: the list never scrolled") else {
                assertEquals(each["scrolled"].count, scrolled, "$name: how far the list is")
            }
        }
    }
}
