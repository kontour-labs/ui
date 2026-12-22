package io.kontour.ui.foundation

import io.kontour.ui.design.design
import io.kontour.ui.design.entries
import io.kontour.ui.design.items
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * `design/fixtures/colour-spaces.json`, which the Svelte library's
 * `colour-spaces.test.ts` reads too: a colour picked in one is written the same,
 * and read back the same, in the other.
 */
class ColourSpacesFixtureTest {

    private val fixture = design("fixtures/colour-spaces.json")

    @Test
    fun everyColourInBothSpacesAndBack() {
        val cases = fixture["colours"].items<Any?>().map { it.entries() }
        assertTrue(cases.size > 5, "only ${cases.size} cases were read")
        for (case in cases) {
            val hex = case["hex"] as String
            val colour = assertNotNull(colourFromHex(hex), hex)
            val hsv = colour.toHsv()
            val hsl = colour.toHsl()
            near(case["hsv"], listOf(hsv.hue, hsv.saturation, hsv.value), "$hex as HSV")
            near(case["hsl"], listOf(hsl.hue, hsl.saturation, hsl.lightness), "$hex as HSL")
            assertEquals(hex, hsv.toColour().toHex(), "$hex back from HSV")
            assertEquals(hex, hsl.toColour().toHex(), "$hex back from HSL")
        }
    }

    @Test
    fun whatIsTypedAndWhatIsNotAColour() {
        for (case in fixture["reads"].items<Any?>().map { it.entries() }) {
            val hex = case["hex"] as String
            assertEquals(hex, colourFromHex(case["text"] as String)?.toHex(includeAlpha = hex.length > 7), "\"${case["text"]}\"")
        }
        for (text in fixture["refuses"].items<String>()) assertNull(colourFromHex(text), "\"$text\"")
    }

    private fun near(wanted: Any?, measured: List<Float>, name: String) {
        // A hue is in degrees and the rest are from 0 to 1.
        wanted.items<Double>().zip(measured).forEachIndexed { at, (want, have) ->
            assertTrue(abs(want.toFloat() - have) < if (at == 0) 0.05f else 0.0005f, "$name is $measured, and the fixture says $wanted")
        }
    }
}
