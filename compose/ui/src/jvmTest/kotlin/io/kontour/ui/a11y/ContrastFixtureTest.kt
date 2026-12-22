package io.kontour.ui.a11y

import androidx.compose.ui.graphics.Color
import io.kontour.ui.design.design
import io.kontour.ui.design.entries
import io.kontour.ui.design.items
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * `design/fixtures/contrast.json`, which the Svelte library's `contrast.test.ts`
 * reads too: the two measure contrast alike, and so put the same words on the
 * same colour.
 */
class ContrastFixtureTest {

    private val fixture = design("fixtures/contrast.json")

    @Test
    fun ratios() {
        val cases = fixture["ratios"].items<Any?>().map { it.entries() }
        assertTrue(cases.size > 5, "only ${cases.size} cases were read")
        for (case in cases) {
            val foreground = colour(case["foreground"])
            val background = colour(case["background"])
            val wanted = (case["ratio"] as Double).toFloat()
            val measured = contrastRatio(foreground, background)
            val name = "${case["foreground"]} on ${case["background"]}"
            assertTrue(abs(measured - wanted) < 0.005f, "$name is $measured, and the fixture says $wanted")
            assertEquals(case["bodyText"], meetsContrast(foreground, background), "$name for body text")
        }
    }

    @Test
    fun content() {
        for (case in fixture["content"].items<Any?>().map { it.entries() }) {
            val light = case["light"]?.let(::colour) ?: Color.White
            val dark = case["dark"]?.let(::colour) ?: Color(0xFF121212)
            val chosen = if ("light" in case) {
                contentColourFor(colour(case["background"]), light, dark)
            } else {
                contentColourFor(colour(case["background"]))
            }
            assertEquals(if (case["reads"] == "light") light else dark, chosen, "on ${case["background"]}")
        }
    }

    @Test
    fun thresholds() {
        assertEquals(
            fixture["thresholds"].entries().mapValues { (it.value as Double).toFloat() },
            mapOf(
                "bodyText" to ContrastThreshold.BodyText,
                "largeText" to ContrastThreshold.LargeText,
                "nonText" to ContrastThreshold.NonText,
                "bodyTextEnhanced" to ContrastThreshold.BodyTextEnhanced,
                "largeTextEnhanced" to ContrastThreshold.LargeTextEnhanced,
            ),
        )
    }

    /** `#rrggbb` or `#rrggbbaa`: CSS puts the alpha last, and Compose first. */
    private fun colour(css: Any?): Color {
        val digits = (css as String).removePrefix("#")
        return Color((digits.drop(6).ifEmpty { "ff" } + digits.take(6)).toLong(16))
    }
}
