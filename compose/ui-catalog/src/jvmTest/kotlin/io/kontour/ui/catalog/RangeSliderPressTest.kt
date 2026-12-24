package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.selection.RangeSlider
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A press on a range slider brings the nearer thumb to it at once.
 *
 * Reported as *"if you click and hold in the middle of the line, it selects the
 * closest head, but it doesn't move it. contrast that with the regular slider,
 * which moves the head straight away"*. It used to wait for the finger to move or
 * lift, so that a press near the midpoint didn't send off a thumb that wasn't
 * the one meant. That is now the price of answering at once, and the finger
 * can bring the thumb back.
 */
class RangeSliderPressTest {

    private fun pressed(
        from: ClosedFloatingPointRange<Float>,
        at: Float,
        minDistance: Float = 0f,
        then: Float? = null,
        lift: Boolean = false,
    ): ClosedFloatingPointRange<Float> {
        var value by mutableStateOf(from)
        var bounds = Rect.Zero
        Scene(width = 700, height = 200, density = 2f) {
            Box(Modifier.fillMaxSize().background(Color.White).padding(20.dp)) {
                RangeSlider(
                    value = value,
                    onValueChange = { value = it },
                    minDistance = minDistance,
                    modifier = Modifier.reportBounds { bounds = it },
                )
            }
        }.use { scene ->
            scene.frames(3)
            // `SliderThumbReach`, by which the track is held in from each end.
            val inset = 36f
            fun on(fraction: Float) = Offset(bounds.left + inset + (bounds.width - inset * 2f) * fraction, bounds.center.y)
            scene.press(on(at))
            scene.frames(3)
            if (then != null) {
                for (step in 1..6) {
                    scene.move(on(at) + (on(then) - on(at)) * (step / 6f))
                    scene.frame()
                }
            }
            if (lift) {
                scene.release(on(then ?: at))
                scene.frames(3)
            }
            // Before the scene closes, which lets go of a finger still down.
            return value
        }
    }

    private fun assertRange(start: Float, end: Float, actual: ClosedFloatingPointRange<Float>, message: String) {
        assertEquals(start, actual.start, 0.01f, "$message: $actual")
        assertEquals(end, actual.endInclusive, 0.01f, "$message: $actual")
    }

    @Test
    fun thePressMovesTheNearerThumbBeforeTheFingerDoes() {
        assertRange(0.4f, 0.8f, pressed(0.2f..0.8f, at = 0.4f), "held nearer the start")
        assertRange(0.2f, 0.6f, pressed(0.2f..0.8f, at = 0.6f), "held nearer the end")
        assertRange(0.2f, 0.95f, pressed(0.2f..0.8f, at = 0.95f), "held past the end thumb")
    }

    @Test
    fun aPressHalfwayMovesOneOfThemToo() {
        val now = pressed(0.2f..0.8f, at = 0.5f)
        val moved = listOf(now.start, now.endInclusive).count { abs(it - 0.5f) < 0.01f }
        assertEquals(1, moved, "held halfway between them: $now")
    }

    @Test
    fun aPressOffTwoThumbsTogetherMovesTheOneOnThatSide() {
        assertRange(0.5f, 0.8f, pressed(0.5f..0.5f, at = 0.8f), "past them both")
        assertRange(0.2f, 0.5f, pressed(0.5f..0.5f, at = 0.2f), "before them both")
    }

    @Test
    fun aPressOnTwoThumbsTogetherWaitsForADirection() {
        assertRange(0.5f, 0.5f, pressed(0.5f..0.5f, at = 0.5f), "held on both")
        assertRange(0.2f, 0.5f, pressed(0.5f..0.5f, at = 0.5f, then = 0.2f), "dragged back")
        assertRange(0.5f, 0.8f, pressed(0.5f..0.5f, at = 0.5f, then = 0.8f), "dragged on")
    }

    @Test
    fun thePressPushesTheOtherThumbToKeepTheLeastDistance() =
        // Pressed just outside the start thumb's end of a range as narrow as it may be.
        assertRange(0.49f, 0.69f, pressed(0.4f..0.6f, at = 0.49f, minDistance = 0.2f), "held between two thumbs as near as they may be")

    @Test
    fun theDragGoesOnFromThePress() =
        assertRange(0.3f, 0.8f, pressed(0.2f..0.8f, at = 0.4f, then = 0.3f, lift = true), "pressed at 0.4, dragged to 0.3")
}
