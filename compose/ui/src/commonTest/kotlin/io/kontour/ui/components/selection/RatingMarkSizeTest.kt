package io.kontour.ui.components.selection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * `markSize` sizes the mark, and not only the room round it.
 *
 * The glyph was always an icon's medium size, so a rating at 48dp was five 20dp
 * stars a long way apart, and the default ones were smaller than they said.
 */
@OptIn(ExperimentalTestApi::class)
class RatingMarkSizeTest {

    @Test
    fun aMarkIsDrawnAtItsSize() {
        for (size in listOf(24, 48)) runComposeUiTest {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f, 1f)) {
                    KontourTheme(reduceMotion = true) {
                        Box(Modifier.background(Color.White).testTag("rating")) {
                            Rating(
                                value = 1f,
                                onValueChange = null,
                                contentDescription = "Score",
                                count = 1,
                                markSize = size.dp,
                                colours = RatingDefaults.colours(filled = Color.Black),
                            )
                        }
                    }
                }
            }
            val pixels = onNodeWithTag("rating").captureToImage().toPixelMap()
            val inked = (0 until pixels.width).filter { x -> (0 until pixels.height).any { y -> pixels[x, y].red < 0.5f } }
            val across = inked.last() - inked.first() + 1
            // A star is a little narrower than its box.
            assertTrue(across > size * 0.75f, "a ${size}dp mark is a star ${across}dp across")
        }
    }
}
