package io.kontour.ui.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.foundation.Text
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.sheet.BottomSheet
import io.kontour.ui.sheet.FloatingControlPlacement
import io.kontour.ui.sheet.SheetDetent
import io.kontour.ui.sheet.floatingControlsRoom
import io.kontour.ui.sheet.rememberSheetState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The room a `Top` control makes belongs to the page that takes it, with
 * `Modifier.floatingControlsRoom()`, for 0.5.17.
 *
 * Asked for from an app with a navigation in its sheet: in a predictive back
 * from a list with nothing at the top to home, which puts its controls there,
 * the list dropped by the controls' room as home came into view, because the
 * room was one space above every page. Here two pages stand side by side, as
 * two do during a transition: the one that takes the room moves down as the
 * control comes in, and the other stays where it was.
 */
class SheetControlsRoomInPagesTest {

    private class Seen {
        var status = Float.NaN
        var taker = Float.NaN
        var other = Float.NaN
        var shown by mutableStateOf(false)
    }

    @Composable
    private fun TwoPages(seen: Seen, scrolling: Boolean = false) {
        OverlayHost(Modifier.fillMaxSize()) {
            val state = rememberSheetState(
                detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Expanded),
                initialDetent = SheetDetent.Expanded,
            )
            BottomSheet(
                state = state,
                windowInsets = WindowInsets(top = 40.dp, bottom = 24.dp),
                floatingControls = {
                    if (seen.shown) {
                        Row(Modifier.weight(1f).atFullHeight(FloatingControlPlacement.Top)) {
                            Box(Modifier.size(140.dp, 28.dp).onGloballyPositioned { seen.status = it.positionInRoot().y }) { Text("Live") }
                        }
                    }
                    Spacer(Modifier.size(1.dp))
                },
            ) { padding ->
                Row(Modifier.fillMaxSize()) {
                    Column(Modifier.weight(1f).fillMaxHeight().floatingControlsRoom()) {
                        if (scrolling) {
                            LazyColumn(contentPadding = padding) {
                                item { Box(Modifier.size(190.dp, 64.dp).onGloballyPositioned { seen.taker = it.positionInRoot().y }) }
                                items(40) { ListItem { +"Stop ${it + 1}" } }
                            }
                        } else {
                            Box(Modifier.size(190.dp, 64.dp).onGloballyPositioned { seen.taker = it.positionInRoot().y })
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        Box(Modifier.size(190.dp, 64.dp).onGloballyPositioned { seen.other = it.positionInRoot().y })
                    }
                }
            }
        }
    }

    @Test
    fun onlyThePageThatTakesTheRoomMoves() {
        val seen = Seen()
        Scene(width = 390 * D, height = 844 * D, density = D.toFloat()) { TwoPages(seen) }.use { scene ->
            scene.frames(60)
            val taker = seen.taker
            val other = seen.other
            assertEquals(taker, other, 1f, "the pages don't start level")
            seen.shown = true
            scene.frames(30)
            assertEquals(other, seen.other, 1f, "the page without the room moved as the control came in")
            assertTrue(seen.taker - taker >= 28f * D, "the page with the room didn't make room for the control: $taker to ${seen.taker}")
            assertTrue(seen.status + 28 * D <= seen.taker, "the control isn't above the page that made room for it: ${seen.status}, ${seen.taker}")
            seen.shown = false
            scene.frames(30)
            assertEquals(taker, seen.taker, 1f, "the page with the room didn't go back as the control left")
            assertEquals(other, seen.other, 1f, "the page without the room moved as the control left")
        }
    }

    @Test
    fun theRoomStillCollapsesUnderThePagesScroll() {
        val seen = Seen().apply { shown = true }
        Scene(width = 390 * D, height = 844 * D, density = D.toFloat()) { TwoPages(seen, scrolling = true) }.use { scene ->
            scene.frames(60)
            val other = seen.other
            val x = 100f * D
            var y = 600f * D
            scene.press(Offset(x, y)); scene.frame()
            // Past the touch slop: the first scroll up goes to the content,
            // which says it scrolls on, and the room collapses from the next.
            repeat(5) { y -= 4f; scene.move(Offset(x, y)); scene.frame() }
            val status = seen.status
            val taker = seen.taker
            repeat(6) { y -= 4f; scene.move(Offset(x, y)); scene.frame() }
            assertTrue(status - seen.status > 15f, "the status didn't go up with the page's content: $status to ${seen.status}")
            assertEquals(taker - seen.taker, status - seen.status, 1f, "the page's content and the status didn't move together")
            scene.release(Offset(x, y))
            scene.frames(10)
            assertEquals(other, seen.other, 1f, "the page without the room moved under the other's scroll")
        }
    }

    private companion object {
        const val D = 2
    }
}
