package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.kontour.ui.motion.PageTransition
import io.kontour.ui.motion.sharedBounds
import io.kontour.ui.theme.Theme
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A card that is white on both pages is white all the way between them.
 *
 * Reported 2026-12-23 as *"the page transition looks a bit clunky"*. The card landed
 * while its page was still fading in, and went from solid to see-through and back;
 * and on the way there the two copies of it, each at half, let the page through.
 */
class SharedBoundsSolidTest {

    @Test
    fun aCardIsAsSolidOnTheWayAsItIsAtEitherEnd() {
        for (opening in listOf(true, false)) {
            var open by mutableStateOf(!opening)
            Scene(width = 400, height = 400) {
                PageTransition(target = open, modifier = Modifier.fillMaxSize().background(Color.Black)) { detail ->
                    Column(Modifier.fillMaxSize().padding(16.dp)) {
                        Box(
                            Modifier.fillMaxWidth().height(if (detail) 140.dp else 48.dp)
                                .sharedBounds("card", Theme.shapes.container).background(Color.White),
                        )
                    }
                }
            }.use { scene ->
                scene.frames(4)
                open = opening
                val seen = List(60) { (scene.frame().getRGB(200, 60) and 0xff) / 255f }
                assertTrue(seen.min() >= 0.97f, "opening=$opening, the card's own white went to $seen")
            }
        }
    }
}
