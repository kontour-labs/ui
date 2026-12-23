package io.kontour.ui.components.display

import io.kontour.ui.design.design
import io.kontour.ui.design.items
import io.kontour.ui.design.entries
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * `design/fixtures/carousel.json`, which the Svelte library's tests read too:
 * its `carousel.test.ts` the sums, and its `carousel.spec.ts` where a browser
 * puts a hero's boxes.
 */
class CarouselFixtureTest {

    private val fixture = design("fixtures/carousel.json")

    private val Any?.px get() = (this as Number).toFloat()

    @Test
    fun theHeroBoxesAreWhereTheyAreInTheSvelteLibrary() {
        val cases = fixture["hero"].items<Any?>().map { it.entries() }
        assertTrue(cases.size > 10, "only ${cases.size} cases")
        for (case in cases) {
            val name = case["name"]
            val frame = case["frame"].px
            val metrics = heroMetrics(frame, case["gap"].px, case["peek"].px)
            val pages = case["pages"].items<List<Any?>?>()
            pages.forEachIndexed { page, expected ->
                val d = page - case["at"].px
                val last = page == pages.lastIndex
                val box = heroBoxOf(d, frame, metrics, last)
                if (expected == null) {
                    // Rounding may leave a sliver of a hundredth of a pixel.
                    if (box != null && box.width > 0.01f) assertNull(box, "$name: page $page has a box ${box.width} wide")
                    return@forEachIndexed
                }
                assertNotNull(box, "$name: page $page has no box")
                // The slot is where the row puts it, and the shift is from there.
                val left = d * metrics.pitch + box.shift
                assertEquals(expected[0].px, left, 0.01f, "$name: where page $page starts")
                assertEquals(expected[1].px, box.width, 0.01f, "$name: how wide page $page is")
                val content = left + heroContentOffset(box, box.width, if (last) frame else metrics.hero, case["parallax"].px)
                assertEquals(expected[2].px, content, 0.01f, "$name: where page $page's picture starts")
            }
        }
    }

    @Test
    fun lettingGoGoesToTheSamePage() {
        for ((name, at, forward, velocity, page) in fixture["settles"].items<List<Any?>>()) {
            assertEquals(page.px.toInt(), settledPage(at.px, forward as Boolean, velocity.px, flick = 400f), "$name")
        }
    }

    @Test
    fun theThumbnailsAreInTheSamePlaces() {
        for (strip in fixture["strips"].items<Any?>().map { it.entries() }) {
            val first = strip["first"].px.toInt()
            val wides = strip["wide"].items<Any?>().map { it.px }
            val wide = { page: Int -> wides[page.mod(wides.size)] }
            val expected = strip["thumbnails"].items<List<Any?>>()
            val lefts = thumbLefts(first, expected.size, strip["at"].px, strip["width"].px, 28f, wide, 2f)
            expected.forEachIndexed { i, (left, width) ->
                assertEquals(left.px, lefts[i], 0.01f, "${strip["name"]}: where thumbnail ${first + i} starts")
                assertEquals(width.px, thumbWidth(first + i, strip["at"].px, 28f, wide(first + i)), 0.01f, "${strip["name"]}: how wide it is")
            }
        }
        for ((ratio, width) in fixture["widths"].items<List<Any?>>()) {
            assertEquals(width.px, currentWidth(ratio?.px, 48f, 28f, 64f, 112f), 0.01f, "a picture of $ratio")
        }
    }
}
