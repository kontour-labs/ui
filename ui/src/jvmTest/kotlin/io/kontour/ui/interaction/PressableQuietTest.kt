package io.kontour.ui.interaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.Theme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * `pressable(showsPress = false)` shows nothing under a press, and keeps the
 * rest of what pressing something in the library is. Asked for by Anyways for
 * 0.5.13, which kept a `quietTap` of its own: a `clickable` with no indication
 * and the focus ring, the pointer and the role put back by hand.
 */
@OptIn(ExperimentalTestApi::class)
class PressableQuietTest {

    /** Whether the tile looks different held down from at rest. */
    private fun pressShows(showsPress: Boolean): Boolean {
        var shows = false
        runComposeUiTest {
            mainClock.autoAdvance = false
            var clicks = 0
            setContent {
                KontourTheme {
                    Box(Modifier.testTag("frame").padding(24.dp)) {
                        Box(
                            Modifier
                                .testTag("tile")
                                .pressable(onClick = { clicks++ }, showsPress = showsPress)
                                .size(96.dp)
                                .background(Theme.colours.surfaceSunken),
                        )
                    }
                }
            }
            mainClock.advanceTimeBy(1_000)
            val rest = onNodeWithTag("frame").captureToImage().toPixelMap()
            onNodeWithTag("tile").performTouchInput { down(center) }
            mainClock.advanceTimeBy(400)
            val held = onNodeWithTag("frame").captureToImage().toPixelMap()
            onNodeWithTag("tile").performTouchInput { up() }
            mainClock.advanceTimeBy(1_000)
            var differs = false
            for (y in 0 until rest.height) for (x in 0 until rest.width) if (rest[x, y] != held[x, y]) differs = true
            shows = differs
            onNodeWithTag("tile")
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .performClick()
            mainClock.advanceTimeBy(1_000)
            assertEquals(2, clicks, "the tap and the click should both have reached it")
        }
        return shows
    }

    @Test
    fun aQuietPressShowsNothingAndStillClicks() {
        assertTrue(pressShows(showsPress = true), "the ordinary press should show, or this test proves nothing")
        assertFalse(pressShows(showsPress = false), "showsPress = false still showed the press")
    }
}
