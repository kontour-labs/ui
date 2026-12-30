package io.kontour.ui.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.kontour.ui.foundation.Text
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * A `scrollExpands = false` sheet on its way open leaves a finger on its list
 * to the list, and [atVisibleFoot] keeps a button at the foot
 * of what the sheet shows while it moves.
 *
 * Both asked for 2026-12-06 for 0.5.8 from Anyways' stop board: a list over a
 * map that opens partway down, with a button floating at its foot. Swiped open
 * from its list, the board could not be scrolled until it had landed, because
 * a finger on a moving sheet was always a catch; and the button, placed with
 * the content's padding, sat where the foot had been until the sheet settled,
 * then jumped.
 *
 * With motion on, unlike [SheetScrollsInPlaceTest]: under reduced motion the
 * sheet fades rather than slides, and there is no landing to catch.
 */
@OptIn(ExperimentalTestApi::class)
class SheetLandingTest {

    private class Rig(val state: SheetState, val list: LazyListState, val scope: CoroutineScope) {
        lateinit var peek: SheetDetent
        val paddingsSeen = mutableListOf<Dp>()
    }

    private fun ComposeUiTest.sheet(scrollExpands: Boolean, initial: (SheetDetent) -> SheetDetent): Rig {
        lateinit var rig: Rig
        mainClock.autoAdvance = false
        setContent {
            KontourTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize().background(Color.White)) {
                    OverlayHost(Modifier.fillMaxSize()) {
                        val peek = SheetDetent.peek(140.dp)
                        val state = rememberSheetState(
                            detents = listOf(peek, SheetDetent.Half, SheetDetent.Expanded),
                            initialDetent = initial(peek),
                        )
                        val list = rememberLazyListState()
                        val scope = rememberCoroutineScope()
                        rig = Rig(state, list, scope).also { it.peek = peek }
                        BottomSheet(state = state, presentation = SheetPresentation.Edge, scrollExpands = scrollExpands) { padding ->
                            rig.paddingsSeen += padding.calculateBottomPadding()
                            Box(Modifier.fillMaxSize()) {
                                LazyColumn(state = list, contentPadding = padding, modifier = Modifier.fillMaxSize()) {
                                    items(60) { Text("Stop $it", Modifier.fillMaxWidth().height(56.dp).testTag("row$it")) }
                                }
                                Box(
                                    Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(bottom = padding.calculateBottomPadding())
                                        .atVisibleFoot(state)
                                        .size(40.dp)
                                        .testTag("fab"),
                                )
                            }
                        }
                    }
                }
            }
        }
        settle()
        return rig
    }

    /** One sheet for a test that asks more than one thing of it: a test's content is set once. */
    private var rig: Rig? = null

    private fun ComposeUiTest.settle() = repeat(120) { mainClock.advanceTimeByFrame() }

    private fun ComposeUiTest.window() = onRoot().fetchSemanticsNode().size

    /** Sends the sheet to [detent] in code, and lets it get [frames] frames along the way. */
    private fun ComposeUiTest.sendTo(rig: Rig, detent: SheetDetent, frames: Int = 4) {
        runOnUiThread { rig.scope.launch { rig.state.animateTo(detent) } }
        repeat(frames) { mainClock.advanceTimeByFrame() }
    }

    /** A drag from [from] by [by] pixels over [steps] frames, held still, then let go. */
    private fun ComposeUiTest.drag(from: Offset, by: Float, steps: Int = 12, each: () -> Unit = {}) {
        var at = from
        onRoot().performTouchInput { down(at) }
        mainClock.advanceTimeByFrame()
        repeat(steps) {
            at += Offset(0f, by / steps)
            onRoot().performTouchInput { moveTo(at) }
            mainClock.advanceTimeByFrame()
            each()
        }
        mainClock.advanceTimeBy(200)
        onRoot().performTouchInput { up() }
    }

    /** Low on the screen, in the list, at the side away from the button. */
    private fun ComposeUiTest.onTheList() = Offset(window().width * 0.3f, window().height - 60f)

    private fun scrolled(list: LazyListState) = list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 40

    @Test
    fun aListTakesADragWhileTheSheetLandsOpen() = runComposeUiTest {
        val rig = sheet(scrollExpands = false) { it }
        sendTo(rig, SheetDetent.Half)
        assertTrue(rig.state.isMoving, "the sheet should be on its way")
        drag(from = onTheList(), by = -240f)
        settle()
        assertTrue(scrolled(rig.list), "the list did not scroll while the sheet was landing")
        assertEquals(SheetDetent.Half, rig.state.currentDetent, "the sheet did not go on to where it was going")
    }

    @Test
    fun theSheetGoesOnLandingUnderAStillFingerOnTheList() = runComposeUiTest {
        val rig = sheet(scrollExpands = false) { it }
        sendTo(rig, SheetDetent.Half)
        onRoot().performTouchInput { down(onTheList()) }
        val before = rig.state.offset
        repeat(3) { mainClock.advanceTimeByFrame() }
        assertTrue(abs(rig.state.offset - before) > 1f, "a finger on the list stopped the sheet")
        onRoot().performTouchInput { up() }
        settle()
        assertEquals(SheetDetent.Half, rig.state.currentDetent)
    }

    @Test
    fun theHandleStillCatchesIt() = runComposeUiTest {
        val rig = sheet(scrollExpands = false) { it }
        sendTo(rig, SheetDetent.Half)
        onRoot().performTouchInput { down(Offset(window().width / 2f, rig.state.offset + 6f)) }
        mainClock.advanceTimeByFrame()
        val held = rig.state.offset
        repeat(3) { mainClock.advanceTimeByFrame() }
        assertTrue(abs(rig.state.offset - held) < 1f, "a finger on the handle did not hold the sheet: $held to ${rig.state.offset}")
        onRoot().performTouchInput { up() }
        settle()
    }

    @Test
    fun withScrollExpandsAFingerOnTheListStillCatches() = runComposeUiTest {
        val rig = sheet(scrollExpands = true) { it }
        sendTo(rig, SheetDetent.Half)
        drag(from = onTheList(), by = -240f)
        settle()
        assertEquals(0, rig.list.firstVisibleItemIndex, "the list scrolled; the sheet should have had the drag")
    }

    /** Reported from Anyways, 2026-12-30: swiped to full from its list, a second swipe did nothing until the spring's slow tail was over. */
    @Test
    fun onItsWayToItsTopAListTakesADragUpWithScrollExpandsToo() = runComposeUiTest {
        for (frames in listOf(4, 14)) {
            val rig = rig ?: sheet(scrollExpands = true) { SheetDetent.Half }.also { rig = it }
            sendTo(rig, SheetDetent.Half, frames = 120)
            runOnUiThread { rig.scope.launch { rig.list.scrollToItem(0) } }
            sendTo(rig, SheetDetent.Expanded, frames)
            assertTrue(rig.state.isMoving, "the sheet should be on its way after $frames frames")
            drag(from = onTheList(), by = -240f)
            settle()
            assertTrue(scrolled(rig.list), "the list did not scroll while the sheet was landing, $frames frames in")
            assertEquals(SheetDetent.Expanded, rig.state.currentDetent)
        }
    }

    /** Up by [by] and let go at speed, with no rest first. */
    private fun ComposeUiTest.flick(from: Offset, by: Float, steps: Int = 6) {
        var at = from
        onRoot().performTouchInput { down(at) }
        mainClock.advanceTimeByFrame()
        repeat(steps) {
            at += Offset(0f, by / steps)
            onRoot().performTouchInput { moveTo(at) }
            mainClock.advanceTimeByFrame()
        }
        onRoot().performTouchInput { up() }
    }

    private fun assertAtItsStart(list: LazyListState, what: String) =
        assertEquals(0 to 0, list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset, "$what scrolled the list")

    /**
     * Reported from a Pixel, 2026-12-30: a hard flick that took the sheet to its top went
     * straight on to scroll its list. *"it shouldn't start the scroll unless i do a second
     * gesture after the first one. i.e. lifting finger and putting back down"*.
     */
    @Test
    fun aGestureThatOpensTheSheetScrollsNothing() = runComposeUiTest {
        for (thrown in listOf(true, false)) {
            val rig = rig ?: sheet(scrollExpands = true) { SheetDetent.Half }.also { rig = it }
            sendTo(rig, SheetDetent.Half, frames = 120)
            val by = -(rig.state.offset + 200f)
            if (thrown) flick(onTheList(), by) else drag(onTheList(), by)
            settle()
            assertEquals(SheetDetent.Expanded, rig.state.currentDetent)
            assertAtItsStart(rig.list, if (thrown) "the flick that opened the sheet" else "the drag that opened the sheet")
        }
        // The next finger is the list's.
        flick(onTheList(), -300f)
        settle()
        assertTrue(scrolled(rig!!.list), "a second flick, on the open sheet, scrolled nothing")
    }

    /** Down off its top and back up past it is the sheet's throughout, however it is let go. */
    @Test
    fun aSheetPulledDownAndBackUpScrollsNothing() = runComposeUiTest {
        val rig = sheet(scrollExpands = true) { SheetDetent.Expanded }
        var at = Offset(onTheList().x, window().height * 0.6f)
        onRoot().performTouchInput { down(at) }
        for (by in List(8) { 20f } + List(8) { -50f }) {
            at += Offset(0f, by)
            onRoot().performTouchInput { moveTo(at) }
            mainClock.advanceTimeByFrame()
        }
        onRoot().performTouchInput { up() }
        settle()
        assertEquals(SheetDetent.Expanded, rig.state.currentDetent)
        assertAtItsStart(rig.list, "pulling the sheet down and back up")
    }

    /** With the list at its top there is nothing else a pull down could be for. */
    @Test
    fun onItsWayToItsTopAPullDownStillCatchesIt() = runComposeUiTest {
        val rig = sheet(scrollExpands = true) { SheetDetent.Half }
        sendTo(rig, SheetDetent.Expanded)
        val from = rig.state.offset
        drag(from = Offset(onTheList().x, window().height * 0.6f), by = window().height * 0.3f)
        settle()
        assertTrue(rig.state.currentDetent != SheetDetent.Expanded, "pulled down from $from, the sheet went on to its top")
        assertEquals(0, rig.list.firstVisibleItemIndex)
    }

    @Test
    fun onItsWayDownToItsLowestAFingerStillCatches() = runComposeUiTest {
        val rig = sheet(scrollExpands = false) { SheetDetent.Half }
        sendTo(rig, rig.peek)
        drag(from = onTheList(), by = -240f)
        settle()
        assertEquals(0, rig.list.firstVisibleItemIndex, "the list scrolled; the sheet should have had the drag")
    }

    /** The button's foot against the foot of what the sheet shows, which for an edge sheet is the window's. */
    private fun ComposeUiTest.footMissedBy(): Float {
        val fab = onNodeWithTag("fab").fetchSemanticsNode().boundsInRoot
        return fab.bottom - window().height
    }

    private fun ComposeUiTest.assertAtTheFoot(what: String) {
        val off = footMissedBy()
        assertTrue(abs(off) < 1.5f, "$what: the button is ${off}px from the visible foot")
    }

    @Test
    fun theButtonStaysAtTheFootWhileTheSheetMovesInCode() = runComposeUiTest {
        sheet(scrollExpands = false) { SheetDetent.Half }.let { rig ->
            assertAtTheFoot("at rest")
            runOnUiThread { rig.scope.launch { rig.state.animateTo(SheetDetent.Expanded) } }
            repeat(30) {
                mainClock.advanceTimeByFrame()
                assertAtTheFoot("frame $it of a move in code")
            }
            settle()
            assertAtTheFoot("landed")
        }
    }

    @Test
    fun theButtonStaysAtTheFootWhileTheHandleIsDraggedAndThrown() = runComposeUiTest {
        val rig = sheet(scrollExpands = false) { SheetDetent.Half }
        drag(from = Offset(window().width / 2f, rig.state.offset + 6f), by = -160f, steps = 10) { assertAtTheFoot("dragged by the handle") }
        repeat(30) {
            mainClock.advanceTimeByFrame()
            assertAtTheFoot("frame $it after the release")
        }
    }

    @Test
    fun theButtonStaysAtTheFootWhileTheListPullsTheSheetAndThePaddingWaits() = runComposeUiTest {
        val rig = sheet(scrollExpands = false) { SheetDetent.Half }
        rig.paddingsSeen.clear()
        var pulled = false
        // At the list's top, a pull down moves the sheet through its content.
        drag(from = onTheList().copy(y = window().height - 200f), by = 160f, steps = 10) {
            pulled = pulled || rig.state.movedByContent
            assertAtTheFoot("pulled by the list")
        }
        assertTrue(pulled, "the list never pulled the sheet")
        assertTrue(rig.paddingsSeen.distinct().size <= 1, "the padding followed the sheet while the list pulled it: ${rig.paddingsSeen.distinct()}")
        settle()
        assertAtTheFoot("landed")
    }
}
