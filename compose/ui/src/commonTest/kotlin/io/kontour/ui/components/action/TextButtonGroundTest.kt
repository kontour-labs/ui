package io.kontour.ui.components.action

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.foundation.Text
import io.kontour.ui.theme.KontourTheme
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

/** The tint behind a pressed [TextButton] has room round the words, and takes none from what is beside it. */
@OptIn(ExperimentalTestApi::class)
class TextButtonGroundTest {
    @Test
    fun theGroundIsLargerThanTheSpaceTheButtonTakes() = runComposeUiTest {
        val presses = MutableInteractionSource()
        setContent {
            KontourTheme(darkTheme = false, reduceMotion = true) {
                Column(Modifier.testTag("page").background(Color.White).padding(30.dp)) {
                    Box(Modifier.testTag("button")) {
                        TextButton(onClick = {}, shape = RectangleShape, interactionSource = presses) { +"Buses to the city" }
                    }
                    // The same words with the 2dp each side that a button takes.
                    Box(Modifier.testTag("words").padding(horizontal = 2.dp)) { Text("Buses to the city", colour = Color.Transparent) }
                }
            }
        }
        waitForIdle()
        val width = { tag: String -> onNodeWithTag(tag).fetchSemanticsNode().size.width }
        assertEquals(width("words"), width("button"))

        runOnIdle { presses.tryEmit(PressInteraction.Press(Offset.Zero)) }
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        val pixels = onNodeWithTag("page").captureToImage().toPixelMap()
        val tinted = (0 until pixels.width).filter { x -> (0 until pixels.height).any { y -> pixels[x, y].green < 0.97f } }
        with(density) {
            assertEquals((30.dp - 4.dp).toPx().roundToInt(), tinted.first())
            assertEquals(width("button") + 8.dp.roundToPx(), tinted.size)
        }
    }
}
