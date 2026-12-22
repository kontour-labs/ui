package io.kontour.ui.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.foundation.Text
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.sheet.BottomSheet
import io.kontour.ui.sheet.FloatingControlPlacement
import io.kontour.ui.sheet.SheetDetent
import io.kontour.ui.sheet.SheetState
import io.kontour.ui.sheet.rememberSheetState
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A `Top` control scrolls with the sheet's content once it is in, for 0.5.16.
 *
 * Asked for from an app whose trip page has a status in the top of the sheet:
 * it stayed where it was while the trip's header scrolled up under it. Now the
 * room it takes collapses under the content's scroll before the content
 * moves, as a collapsing top bar does, and the control goes up with it, out of
 * sight, and comes back as the content returns to its top. `top(scrolls =
 * false)` keeps the old way.
 */
@OptIn(ExperimentalTestApi::class)
class SheetControlsScrollTest {

    private class Seen {
        var status = Float.NaN
        var header = Float.NaN
        lateinit var sheet: SheetState
        lateinit var list: LazyListState
    }

    @Composable
    private fun TripSheet(seen: Seen, placement: FloatingControlPlacement = FloatingControlPlacement.Top) {
        OverlayHost(Modifier.fillMaxSize()) {
            val state = rememberSheetState(
                detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Expanded),
                initialDetent = SheetDetent.Expanded,
            )
            seen.sheet = state
            BottomSheet(
                state = state,
                windowInsets = WindowInsets(top = 40.dp, bottom = 24.dp),
                floatingControls = {
                    Row(Modifier.weight(1f).atFullHeight(placement)) {
                        Box(Modifier.size(140.dp, 28.dp).onGloballyPositioned { seen.status = it.positionInRoot().y }) { Text("Live") }
                    }
                    Spacer(Modifier.size(1.dp))
                },
            ) { padding ->
                val list = rememberLazyListState()
                seen.list = list
                LazyColumn(state = list, contentPadding = padding) {
                    item { Box(Modifier.size(390.dp, 64.dp).onGloballyPositioned { seen.header = it.positionInRoot().y }) }
                    items(40) { ListItem { +"Stop ${it + 1}" } }
                }
            }
        }
    }

    /** A finger on the list at [x], [y], moved by [by] in steps of [step], a frame each. Returns where it is. */
    private fun Scene.dragBy(x: Float, y: Float, by: Float, step: Float = 4f): Float {
        var at = y
        val steps = (kotlin.math.abs(by) / step).toInt()
        repeat(steps) { _ ->
            at += step * kotlin.math.sign(by)
            move(Offset(x, at))
            frame()
        }
        return at
    }

    @Test
    fun theControlGoesUpWithTheContentAndComesBack() {
        val seen = Seen()
        Scene(width = 390 * D, height = 844 * D, density = D.toFloat()) { TripSheet(seen) }.use { scene ->
            scene.frames(60)
            val status = seen.status
            val header = seen.header
            assertTrue(status + 28 * D <= header, "the status isn't above the header at the content's top: $status, $header")
            val x = 195f * D
            var y = 600f * D
            scene.press(Offset(x, y)); scene.frame()
            // Past the touch slop, then a measured stretch.
            y = scene.dragBy(x, y, -40f)
            val statusThen = seen.status
            val headerThen = seen.header
            y = scene.dragBy(x, y, -20f)
            assertEquals(headerThen - seen.header, statusThen - seen.status, 1f, "the status didn't move with the content: header ${headerThen - seen.header}, status ${statusThen - seen.status}")
            assertTrue(statusThen - seen.status > 15f, "the status didn't go up with the content: $statusThen to ${seen.status}")
            // On up: out of sight, and the list scrolls once the room has gone.
            y = scene.dragBy(x, y, -400f, step = 8f)
            assertTrue(seen.list.firstVisibleItemIndex > 0 || seen.list.firstVisibleItemScrollOffset > 0, "the list didn't scroll once the room had collapsed")
            // And back down to the top: the status comes back with the header.
            y = scene.dragBy(x, y, 600f, step = 8f)
            scene.release(Offset(x, y))
            scene.frames(30)
            assertEquals(header, seen.header, 1f, "the header didn't come back to its place")
            assertEquals(status, seen.status, 1f, "the status didn't come back with the content")
            // At the top, a fresh drag down moves the sheet.
            y = 600f * D
            scene.press(Offset(x, y)); scene.frame()
            y = scene.dragBy(x, y, 300f, step = 5f)
            assertTrue(seen.sheet.offset > 150f, "a drag down at the content's top didn't move the sheet: ${seen.sheet.offset}")
            scene.release(Offset(x, y))
        }
    }

    @Test
    fun onThatStaysPutTheContentScrollsUnderIt() {
        val seen = Seen()
        Scene(width = 390 * D, height = 844 * D, density = D.toFloat()) {
            TripSheet(seen, FloatingControlPlacement.top(scrolls = false))
        }.use { scene ->
            scene.frames(60)
            val status = seen.status
            val header = seen.header
            val x = 195f * D
            var y = 600f * D
            scene.press(Offset(x, y)); scene.frame()
            y = scene.dragBy(x, y, -200f)
            scene.release(Offset(x, y))
            scene.frames(10)
            assertEquals(status, seen.status, 1f, "the status moved, where it was to stay put")
            assertTrue(seen.header < header - 100f, "the content didn't scroll under it: $header to ${seen.header}")
        }
    }

    @Test
    fun aControlScrolledOutOfSightLeavesTheReadingOrder() = runComposeUiTest {
        val seen = Seen()
        setContent { KontourTheme { TripSheet(seen) } }
        waitForIdle()
        assertEquals(1, onAllNodesWithText("Live").fetchSemanticsNodes().size, "the status isn't there at the content's top")
        onRoot().performTouchInput { swipeUp(startY = bottom - 40f, endY = bottom - 640f, durationMillis = 600) }
        waitForIdle()
        assertEquals(0, onAllNodesWithText("Live").fetchSemanticsNodes().size, "a screen reader still finds the status scrolled out of sight")
        // Two, to bring the list all the way back: a drag that reaches the
        // list's top stops there, and the next moves the sheet.
        repeat(2) {
            onRoot().performTouchInput { swipeDown(startY = top + height * 0.4f, endY = top + height * 0.4f + 400f, durationMillis = 600) }
            waitForIdle()
        }
        waitForIdle()
        assertEquals(1, onAllNodesWithText("Live").fetchSemanticsNodes().size, "the status didn't come back with the content")
    }

    private companion object {
        const val D = 2
    }
}
