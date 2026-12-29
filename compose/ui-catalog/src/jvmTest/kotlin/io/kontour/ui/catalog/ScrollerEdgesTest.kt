package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.display.Carousel
import io.kontour.ui.components.display.HorizontalTimeline
import io.kontour.ui.components.display.TimelineItem
import io.kontour.ui.components.display.rememberCarouselState
import io.kontour.ui.input.InputModality
import io.kontour.ui.input.LocalInputModality
import java.awt.image.BufferedImage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * What is drawn at the edges of the things that scroll: a carousel leaves room for
 * what its pages draw past themselves, and a timeline that scrolls has a bar to say
 * so, as it does in the Svelte library. A tooltip's bar is `TooltipWholeTest`'s.
 */
class ScrollerEdgesTest {

    /** A shadow or a focus ring goes past a page's top and foot, and is not cut off there. */
    @Test
    fun aCarouselDoesNotCutOffWhatIsAboveAndBelowItsPages() {
        val image = image(width = 400, height = 400) {
            Box(Modifier.padding(top = 50.dp).width(200.dp).height(100.dp)) {
                val carousel = rememberCarouselState { 3 }
                Carousel(carousel, contentDescription = "Photos") {
                    Box(
                        Modifier.height(100.dp).fillMaxSize().drawBehind {
                            val past = 20.dp.toPx()
                            drawRect(Color.Black, Offset(0f, -past), Size(size.width, size.height + 2 * past))
                        },
                    )
                }
            }
        }
        val ink = (0 until image.height).filter { image.dark(200, it) }
        assertEquals(60 to 339, ink.first() to ink.last(), "20dp past a page from 50dp to 150dp, at a density of 2")
    }

    /** With a mouse the bar has a strip of its own under the words; a finger's comes and goes over them. */
    @Test
    fun aTimelineAcrossShowsAMouseThatItScrolls() {
        val stages = List(8) { "Stage number $it" }
        val touch = timeline(InputModality.Touch, stages)
        val mouse = timeline(InputModality.Mouse, stages)
        assertTrue(mouse.second.height > touch.second.height, "the bar has no room: ${mouse.second} and ${touch.second}")
        val strip = touch.second.bottom.toInt() until mouse.second.bottom.toInt()
        assertTrue(strip.any { mouse.first.inked(20, it) }, "there is no bar in $strip")
        assertTrue(strip.none { mouse.first.inked(360, it) }, "the bar is not at its start in $strip")

        // One that fits has nothing to show, and is no taller.
        val short = listOf("One", "Two")
        assertEquals(timeline(InputModality.Touch, short).second.height, timeline(InputModality.Mouse, short).second.height)
    }

    private fun timeline(modality: InputModality, stages: List<String>): Pair<BufferedImage, Rect> {
        var bounds = Rect.Zero
        val image = image(width = 400, height = 300) {
            CompositionLocalProvider(LocalInputModality provides modality) {
                HorizontalTimeline(Modifier.onGloballyPositioned { bounds = it.boundsInRoot() }) {
                    stages.forEach { TimelineItem { +it } }
                }
            }
        }
        return image to bounds
    }

    private fun image(width: Int, height: Int, content: @Composable () -> Unit): BufferedImage {
        lateinit var image: BufferedImage
        Scene(width = width, height = height) {
            Box(Modifier.fillMaxSize().background(Color.White)) { content() }
        }.use { image = it.frames(40) }
        return image
    }

    private fun BufferedImage.level(x: Int, y: Int): Int = getRGB(x, y).let { ((it shr 16 and 0xFF) + (it shr 8 and 0xFF) + (it and 0xFF)) / 3 }
    private fun BufferedImage.dark(x: Int, y: Int) = level(x, y) < 40
    private fun BufferedImage.inked(x: Int, y: Int) = level(x, y) < 235
}
