package io.kontour.ui.input

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ScrollWheel
import androidx.compose.ui.test.performMouseInput
import kotlinx.coroutines.runBlocking
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import javax.swing.SwingUtilities
import androidx.compose.ui.unit.Density
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.scene.ComposeScenePointer
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.ExperimentalComposeUiApi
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
    fun aScrollPansOnlyWhereItIsAskedTo() = runComposeUiTest {
        val seen = mutableListOf<TransformGestureValue>()
        var ended = 0
        var asked by mutableStateOf(false)
        setContent {
            KontourTheme(reduceMotion = true) {
                Box(Modifier.size(400.dp).testTag("map").transformGesture(scrollPans = asked, onEnded = { ended++ }) { seen += it })
            }
        }
        fun turn() {
            onNodeWithTag("map").performMouseInput {
                moveTo(center)
                scroll(1f)
                scroll(2f, ScrollWheel.Horizontal)
            }
            mainClock.advanceTimeBy(1_000)
            waitForIdle()
        }
        turn()
        assertEquals(0, seen.size, "a scroll was taken without being asked for")

        asked = true
        waitForIdle()
        turn()
        assertEquals(listOf(GesturePhase.Began, GesturePhase.Changed), seen.map { it.phase })
        val notch = with(density) { 64.dp.toPx() }
        assertEquals(Offset(-2 * notch, -notch), seen.last().translation, "down and to the end, the content goes up and back")
        assertEquals(1f, seen.last().magnification)
        assertEquals(1, ended, "it ends once the wheel stops")
    }

    /** A scroll in the middle of a trackpad's pinch was dropped, and one just before it kept the pinch from ever landing. */
    @Test
    fun twoFingersThatMoveInTheMiddleOfAPlatformPinchTakeItAlong() {
        for (scrollPans in listOf(false, true)) runComposeUiTest {
            val seen = mutableListOf<TransformGestureValue>()
            val ended = mutableListOf<TransformGestureValue>()
            setContent {
                KontourTheme(reduceMotion = true) {
                    Box(Modifier.size(400.dp).testTag("map").transformGesture(scrollPans = scrollPans, onEnded = { ended += it }) { seen += it })
                }
            }
            onNodeWithTag("map").performMouseInput { moveTo(center); scroll(1f) }
            runOnIdle {
                assertTrue(PlatformGestures.wouldTake(), "just after a scroll, a pinch was the page's")
                PlatformGestures.change(zoom = 1.5f, turn = 0f)
            }
            onNodeWithTag("map").performMouseInput { scroll(1f) }
            // As long as a scroll takes to be over, which the pinch is not.
            mainClock.advanceTimeBy(1_000)
            runOnIdle {
                PlatformGestures.change(zoom = 2f, turn = 0f, pan = Offset(5f, 0f))
                PlatformGestures.end()
            }
            val pinch = seen.filter { it.device == GestureDevice.Trackpad }
            assertEquals(listOf(GesturePhase.Began, GesturePhase.Changed, GesturePhase.Changed), pinch.map { it.phase })
            val end = ended.last()
            assertEquals(3f, end.magnification, 0.001f)
            assertEquals(Offset(5f, -with(density) { 64.dp.toPx() }), end.translation, "scrollPans $scrollPans")
            assertEquals(if (scrollPans) 2 else 1, ended.size)
        }
    }

    @Test
    fun aListInsideScrollsBeforeAScrollPans() = runComposeUiTest {
        var seen = 0
        val list = ScrollState(0)
        setContent {
            KontourTheme(reduceMotion = true) {
                Box(Modifier.size(400.dp).transformGesture(scrollPans = true) { seen++ }) {
                    Column(Modifier.size(200.dp).testTag("list").verticalScroll(list)) { Box(Modifier.size(200.dp, 300.dp)) }
                }
            }
        }
        onNodeWithTag("list").performMouseInput { moveTo(center); scroll(1f) }
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        assertTrue(list.value > 0, "the list didn't scroll")
        assertEquals(0, seen, "the scroll was taken from the list")
        runOnIdle { runBlocking { list.scrollTo(list.maxValue) } }
        onNodeWithTag("list").performMouseInput { scroll(1f) }
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        assertTrue(seen > 0, "at the list's end the scroll went nowhere")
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

    /**
     * Fingers and a scroll with Ctrl held go to the innermost node that takes
     * them, as a trackpad's pinch does: a map in a page that zooms.
     */
    @Test
    fun fingersAndAWheelLandOnTheInnermostNodeToo() = runComposeUiTest {
        var outer = 0
        var inner = 0
        setContent {
            KontourTheme(reduceMotion = true) {
                Box(Modifier.size(400.dp).transformGesture { outer++ }) {
                    Box(Modifier.size(200.dp).align(Alignment.Center).testTag("inner").transformGesture { inner++ })
                }
            }
        }
        onNodeWithTag("inner").performTouchInput {
            down(0, center - Offset(20f, 0f))
            down(1, center + Offset(20f, 0f))
            repeat(10) { step ->
                moveTo(0, center - Offset(20f + step * 6f, 0f))
                moveTo(1, center + Offset(20f + step * 6f, 0f))
            }
            up(0)
            up(1)
        }
        assertEquals(0, outer, "the outer node took a pinch made on the inner one")
        assertTrue(inner > 0, "the inner node did not hear the fingers")
        inner = 0
        onNodeWithTag("inner").performMultiModalInput {
            mouse { moveTo(center) }
            key { keyDown(Key.CtrlLeft) }
            mouse { scroll(-1f) }
            key { keyUp(Key.CtrlLeft) }
        }
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        assertEquals(0, outer, "the outer node took a Ctrl and scroll made over the inner one")
        assertEquals(1, inner, "the inner node did not hear the wheel")
    }

    /** A pinch-only node inside one that also turns hands the twist on to it, and keeps the pinch. */
    @Test
    fun aTwistOnAPinchOnlyNodeIsTheOneRoundIts() = runComposeUiTest {
        var outer = 0
        var inner = 0
        setContent {
            KontourTheme(reduceMotion = true) {
                Box(Modifier.size(400.dp).transformGesture { outer++ }) {
                    Box(Modifier.size(200.dp).align(Alignment.Center).testTag("inner").magnifyGesture { inner++ })
                }
            }
        }
        onNodeWithTag("inner").performTouchInput {
            down(0, center - Offset(60f, 0f))
            down(1, center + Offset(60f, 0f))
            repeat(10) { step ->
                val angle = (step + 1) / 10f * Math.PI / 2
                val arm = Offset((60 * Math.cos(angle)).toFloat(), (60 * Math.sin(angle)).toFloat())
                updatePointerTo(0, center - arm)
                updatePointerTo(1, center + arm)
                move()
            }
            up(0)
            up(1)
        }
        assertEquals(0, inner, "the pinch-only node took a twist")
        assertTrue(outer > 0, "the node round it did not hear the twist")
    }

    /** In a browser, whose notch is a hundred pixels, a notch scales as much as it does anywhere else. */
    @Test
    fun aNotchInPixelsIsANotch() {
        assertEquals(wheelZoom(1f, inPixels = false), wheelZoom(100f, inPixels = true))
        assertEquals(wheelZoom(-1f, inPixels = false), wheelZoom(-120f, inPixels = true))
        assertTrue(abs(wheelZoom(-4f, inPixels = true) - 1.0408f) < 0.001f, "a trackpad's own four pixels are a twenty-fifth")
    }

    /**
     * Once the pointer has left the node, a platform pinch is not its: in
     * Safari that is a pinch the page's own zoom gets.
     */
    @Test
    fun aPlatformPinchAwayFromTheNodeIsLeftToThePage() = runComposeUiTest {
        var seen = 0
        setContent {
            KontourTheme(reduceMotion = true) {
                Box(Modifier.size(400.dp).testTag("page")) {
                    Box(Modifier.size(100.dp).align(Alignment.TopStart).testTag("map").transformGesture { seen++ })
                }
            }
        }
        val gestures = PlatformGestures
        runOnIdle { assertTrue(!gestures.wouldTake(), "before the pointer had been anywhere, a pinch would have been taken") }
        onNodeWithTag("map").performMultiModalInput { mouse { moveTo(center) } }
        runOnIdle { assertTrue(gestures.wouldTake(), "over the map, a pinch would not have been taken") }
        onNodeWithTag("page").performMultiModalInput { mouse { moveTo(center + Offset(100f, 100f)) } }
        runOnIdle {
            assertTrue(!gestures.wouldTake(), "off the map, a pinch would still have been kept from the page")
            gestures.change(zoom = 1.25f, turn = 0f)
            gestures.end()
        }
        assertEquals(0, seen, "a pinch made off the map moved the map")
    }

    /**
     * A trackpad's pinch reported as the pointer's own, as Android's touchpad
     * and an iPad's since Compose 1.13 report it, goes to the innermost node
     * under the pointer; and a platform twist made during it joins it, as an
     * iPad's does, without ending it.
     *
     * On a scene of its own, since the test rule cannot send a scale event,
     * and on the AWT thread, where Compose posts the scene's work.
     */
    @OptIn(InternalComposeUiApi::class, ExperimentalComposeUiApi::class)
    @Test
    fun aPointerPinchGoesInnermostAndATwistJoinsIt() {
        var outer = 0
        val inner = mutableListOf<TransformGestureValue>()
        var innerEnded = 0
        lateinit var scene: ImageComposeScene
        var time = 0L
        fun send(type: PointerEventType, factor: Float = 1f) = SwingUtilities.invokeAndWait {
            time += 16
            scene.sendPointerEvent(
                eventType = type,
                pointers = listOf(ComposeScenePointer(id = PointerId(0), position = Offset(200f, 200f), pressed = false, type = PointerType.Mouse)),
                timeMillis = time,
                scaleGestureFactor = factor,
            )
            scene.render(time * 1_000_000L)
        }
        SwingUtilities.invokeAndWait {
            scene = ImageComposeScene(width = 400, height = 400, density = Density(1f)) {
                KontourTheme(reduceMotion = true) {
                    Box(Modifier.size(400.dp).transformGesture { outer++ }) {
                        Box(
                            Modifier.size(100.dp).align(Alignment.Center)
                                .transformGesture(onEnded = { innerEnded++ }) { inner += it },
                        )
                    }
                }
            }
            scene.render(0)
        }
        try {
            // The pointer at rest over the inner node, then a pinch with a twist in it.
            send(PointerEventType.Move)
            send(PointerEventType.ScaleStart)
            send(PointerEventType.ScaleChange, 1.2f)
            SwingUtilities.invokeAndWait {
                PlatformGestures.change(zoom = 1f, turn = 10f)
                PlatformGestures.end()
            }
            assertEquals(0, innerEnded, "the twist ending ended the pinch still under way")
            send(PointerEventType.ScaleEnd)
            assertEquals(0, outer, "the outer node took a pinch made over the inner one")
            assertTrue(inner.isNotEmpty(), "the inner node did not hear the pinch")
            assertTrue(abs(inner.last().magnification - 1.2f) < 0.01f, "the pinch scaled by ${inner.last().magnification}")
            assertTrue(abs(inner.last().rotation - 10f) < 0.01f, "the twist did not join the pinch: turned ${inner.last().rotation}")
            assertEquals(1, innerEnded, "the pinch did not end once")
        } finally {
            SwingUtilities.invokeAndWait { scene.close() }
        }
    }
}
