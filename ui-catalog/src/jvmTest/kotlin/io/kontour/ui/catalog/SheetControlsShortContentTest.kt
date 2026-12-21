package io.kontour.ui.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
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
import io.kontour.ui.sheet.SheetState
import io.kontour.ui.sheet.floatingControlsRoom
import io.kontour.ui.sheet.rememberSheetState
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The room a `Top` control makes collapses only under content that scrolls,
 * for 0.5.18.
 *
 * Reported from Anyways on 0.5.17: on a trip whose stops fit with space to
 * spare, the last of a fling that lifted the sheet to its top collapsed the
 * room, and the page and its status jumped up into it; at the top, a touch
 * drifting up and back nudged everything a few pixels and back. Content that
 * fits has nothing to bring up from below, so now nothing moves.
 */
class SheetControlsShortContentTest {

    private class Seen {
        var status = Float.NaN
        var header = Float.NaN
        lateinit var sheet: SheetState
    }

    @Composable
    private fun ShortTrip(seen: Seen, initial: SheetDetent) {
        OverlayHost(Modifier.fillMaxSize()) {
            val state = rememberSheetState(
                detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Expanded),
                initialDetent = initial,
            )
            seen.sheet = state
            BottomSheet(
                state = state,
                windowInsets = WindowInsets(top = 40.dp, bottom = 24.dp),
                floatingControls = {
                    Row(Modifier.weight(1f).atFullHeight(FloatingControlPlacement.Top)) {
                        Box(Modifier.size(140.dp, 28.dp).onGloballyPositioned { seen.status = it.positionInRoot().y }) { Text("Live") }
                    }
                    Spacer(Modifier.size(1.dp))
                },
            ) { padding ->
                LazyColumn(Modifier.fillMaxSize().floatingControlsRoom(), contentPadding = padding) {
                    item { Box(Modifier.size(390.dp, 64.dp).onGloballyPositioned { seen.header = it.positionInRoot().y }) }
                    items(3) { ListItem { +"Stop ${it + 1}" } }
                }
            }
        }
    }

    @Test
    fun aDriftUpAtTheTopMovesNothing() {
        val seen = Seen()
        Scene(width = 390 * D, height = 844 * D, density = D.toFloat()) { ShortTrip(seen, SheetDetent.Expanded) }.use { scene ->
            scene.frames(60)
            val status = seen.status
            val header = seen.header
            assertTrue(status + 28 * D <= header, "the status isn't in the top of the sheet: $status, $header")
            val x = 195f * D
            var y = 500f * D
            scene.press(Offset(x, y)); scene.frame()
            // How far either went up on the way up. The way back down
            // drags the sheet down, as a drag at the content's top always
            // does, and the room shrinks as it leaves the top: that isn't
            // the bounce.
            var worst = 0f
            repeat(15) {
                y -= 2f; scene.move(Offset(x, y)); scene.frame()
                worst = maxOf(worst, abs(header - seen.header), abs(status - seen.status))
            }
            assertTrue(worst <= 0.5f, "a drift up over content that fits moved it by $worst px")
            repeat(15) { y += 2f; scene.move(Offset(x, y)); scene.frame() }
            scene.release(Offset(x, y))
            scene.frames(60)
            assertEquals(header, seen.header, 0.5f, "the content didn't come back to rest where it was")
        }
    }

    @Test
    fun aFlingOntoTheTopLeavesTheRoomWhole() {
        // Where the content rests at the top with the room whole: in the
        // same sheet opened there.
        val opened = Seen()
        Scene(width = 390 * D, height = 844 * D, density = D.toFloat()) { ShortTrip(opened, SheetDetent.Expanded) }.use { it.frames(60) }
        val seen = Seen()
        Scene(width = 390 * D, height = 844 * D, density = D.toFloat()) { ShortTrip(seen, SheetDetent.Half) }.use { scene ->
            scene.frames(60)
            val x = 195f * D
            var y = 800f * D
            scene.press(Offset(x, y)); scene.frame()
            // A quick throw upwards on the content, which goes on past the
            // sheet reaching its top.
            repeat(20) { y -= 30f * D; scene.move(Offset(x, y)); scene.frame() }
            scene.release(Offset(x, y))
            val seenAtTop = mutableListOf<Pair<Float, Float>>()
            repeat(90) {
                scene.frame()
                seenAtTop += seen.sheet.offset to seen.header
            }
            assertEquals(SheetDetent.Expanded, seen.sheet.currentDetent, "the throw didn't reach the top")
            val top = seen.sheet.offset
            val rest = seen.header
            assertEquals(opened.header, rest, 0.5f, "the room collapsed under the fling")
            assertEquals(opened.status, seen.status, 0.5f, "the status went up under the fling")
            val moved = seenAtTop.filter { abs(it.first - top) < 0.5f }.maxOfOrNull { abs(it.second - rest) } ?: 0f
            assertTrue(moved <= 0.5f, "at the top, the content moved by $moved px after the sheet stopped")
        }
    }

    private companion object {
        const val D = 2
    }
}
