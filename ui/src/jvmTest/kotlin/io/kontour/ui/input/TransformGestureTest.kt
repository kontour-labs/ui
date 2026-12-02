package io.kontour.ui.input

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMultiModalInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.theme.KontourTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A pinch, a twist and a two-finger pan reach a [transformGesture] from a
 * touchscreen, from a scroll with Ctrl held, and from the platform's own
 * trackpad gestures, which land on the innermost node under the pointer.
 *
 * On the desktop beside the other input tests: CI runs this package's tests
 * on Android's host as well, where a composition cannot be set up.
 */
@OptIn(ExperimentalTestApi::class)
class TransformGestureTest {

    @Test
    fun twoFingersMovingApartAndRoundScaleAndTurn() = runComposeUiTest {
        val seen = mutableListOf<TransformGestureValue>()
        var ended: TransformGestureValue? = null
        setContent {
            KontourTheme(reduceMotion = true) {
                Box(Modifier.size(400.dp).testTag("map").transformGesture(onEnded = { ended = it }) { seen += it })
            }
        }
        onNodeWithTag("map").performTouchInput {
            down(0, center - Offset(50f, 0f))
            down(1, center + Offset(50f, 0f))
            // Apart, to twice the distance, and a quarter turn clockwise.
            repeat(10) { step ->
                val t = (step + 1) / 10f
                val angle = t * Math.PI / 2
                val radius = 50f * (1f + t)
                val arm = Offset((radius * Math.cos(angle)).toFloat(), (radius * Math.sin(angle)).toFloat())
                moveTo(0, center - arm)
                moveTo(1, center + arm)
            }
            up(0)
            up(1)
        }
        assertTrue(seen.isNotEmpty(), "two fingers moving apart reported nothing")
        assertEquals(GesturePhase.Began, seen.first().phase)
        assertEquals(GestureDevice.Touch, seen.first().device)
        val end = requireNotNull(ended) { "the gesture never ended" }
        assertEquals(GesturePhase.Ended, end.phase)
        // The slop is spent before the first report, so a little less than the whole.
        assertTrue(end.magnification in 1.6f..2.05f, "twice the distance scaled by ${end.magnification}")
        assertTrue(end.rotation in 70f..91f, "a quarter turn clockwise turned by ${end.rotation}")
    }

    @Test
    fun oneFingerIsLeftAlone() = runComposeUiTest {
        var seen = 0
        setContent {
            KontourTheme(reduceMotion = true) {
                Box(Modifier.size(400.dp).testTag("map").transformGesture { seen++ })
            }
        }
        onNodeWithTag("map").performTouchInput {
            down(center)
            moveBy(Offset(0f, 150f))
            up()
        }
        assertEquals(0, seen, "one finger's drag was reported as a transform")
    }

    @Test
    fun aMagnifyGestureLeavesATwistAlone() = runComposeUiTest {
        var seen = 0
        setContent {
            KontourTheme(reduceMotion = true) {
                Box(Modifier.size(400.dp).testTag("map").magnifyGesture { seen++ })
            }
        }
        onNodeWithTag("map").performTouchInput {
            down(0, center - Offset(60f, 0f))
            down(1, center + Offset(60f, 0f))
            // Round, at the same distance.
            repeat(10) { step ->
                val angle = (step + 1) / 10f * Math.PI / 2
                val arm = Offset((60 * Math.cos(angle)).toFloat(), (60 * Math.sin(angle)).toFloat())
                moveTo(0, center - arm)
                moveTo(1, center + arm)
            }
            up(0)
            up(1)
        }
        assertEquals(0, seen, "a twist at the same distance was reported to a pinch alone")
    }

    @Test
    fun aScrollWithCtrlHeldScalesAndEndsWhenItStops() = runComposeUiTest {
        val seen = mutableListOf<TransformGestureValue>()
        var ended: TransformGestureValue? = null
        setContent {
            KontourTheme(reduceMotion = true) {
                Box(Modifier.size(400.dp).testTag("map").transformGesture(onEnded = { ended = it }) { seen += it })
            }
        }
        onNodeWithTag("map").performMultiModalInput {
            mouse { moveTo(center) }
            key { keyDown(Key.CtrlLeft) }
            // Toward the user, which is in.
            mouse {
                scroll(-1f)
                scroll(-1f)
            }
            key { keyUp(Key.CtrlLeft) }
        }
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        assertEquals(2, seen.size, "two notches with Ctrl held were not two changes")
        assertEquals(GestureDevice.Wheel, seen.first().device)
        assertTrue(seen.last().magnification > 1.2f, "two notches in scaled by ${seen.last().magnification}")
        assertTrue(ended != null, "the wheel's gesture never ended once the wheel stopped")
    }

    @Test
    fun aPlatformPinchLandsOnTheInnermostNodeUnderThePointer() = runComposeUiTest {
        var outer = 0
        var inner = 0
        var innerTotal = 1f
        setContent {
            KontourTheme(reduceMotion = true) {
                Box(Modifier.size(400.dp).testTag("outer").transformGesture { outer++ }) {
                    Box(
                        Modifier.size(100.dp).align(Alignment.Center).testTag("inner")
                            .transformGesture(onEnded = { innerTotal = it.magnification }) { inner++ },
                    )
                }
            }
        }
        // The pointer comes to rest over the inner node, as a hand on a trackpad leaves it.
        onNodeWithTag("inner").performMultiModalInput { mouse { moveTo(center) } }
        val gestures = PlatformGestures
        runOnIdle {
            gestures.change(zoom = 1.25f, turn = 0f)
            gestures.change(zoom = 1.25f, turn = 0f)
            gestures.end()
        }
        assertEquals(0, outer, "the outer node took a pinch made over the inner one")
        assertEquals(2, inner, "the inner node did not hear the platform's pinch")
        assertTrue(abs(innerTotal - 1.5625f) < 0.001f, "two changes of a quarter came to $innerTotal")
    }
}
