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
import io.kontour.ui.sheet.sheetPeekAnchor
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A drag on the content follows the finger through the room's stretch, with
 * a peek and a page that takes the room, for 0.5.19.
 *
 * Measured on a phone in Anyways on 0.5.18: the detail sheet's peek anchor
 * stands beside its page's list, and the list takes the room with
 * `floatingControlsRoom()`. The peek was measured as if the room were above
 * it, so it shrank as the room grew, the anchors were rebuilt every frame,
 * and the drag was put back to the top each time: offset 25, 72, 40, 36, 19,
 * 40 while the finger went steadily down.
 */
class SheetPeekUnderRoomTest {

    private enum class Anchor { Beside, Inside }

    @Composable
    private fun Detail(box: Array<SheetState?>, anchor: Anchor) {
        OverlayHost(Modifier.fillMaxSize()) {
            val state = rememberSheetState(
                detents = listOf(SheetDetent.Hidden, SheetDetent.peek(140.dp), SheetDetent.Half, SheetDetent.Expanded),
                initialDetent = SheetDetent.Expanded,
            )
            box[0] = state
            BottomSheet(
                state = state,
                windowInsets = WindowInsets(top = 40.dp, bottom = 24.dp),
                floatingControls = {
                    Row(Modifier.weight(1f).atFullHeight(FloatingControlPlacement.Top)) { Box(Modifier.size(140.dp, 28.dp)) { Text("Live") } }
                    Spacer(Modifier.size(1.dp))
                },
            ) { padding ->
                Box {
                    if (anchor == Anchor.Beside) Spacer(Modifier.size(390.dp, 120.dp).sheetPeekAnchor())
                    LazyColumn(Modifier.fillMaxSize().floatingControlsRoom(), contentPadding = padding) {
                        item { Box(Modifier.size(390.dp, 64.dp).then(if (anchor == Anchor.Inside) Modifier.sheetPeekAnchor() else Modifier)) }
                        items(3) { ListItem { +"Stop ${it + 1}" } }
                    }
                }
            }
        }
    }

    @Test
    fun aDragDownFromTheTopFollowsTheFinger() {
        for (anchor in Anchor.entries) {
            val box = arrayOfNulls<SheetState>(1)
            Scene(width = 390 * D, height = 844 * D, density = D.toFloat()) { Detail(box, anchor) }.use { scene ->
                scene.frames(60)
                val x = 195f * D
                var y = 450f * D
                scene.press(Offset(x, y)); scene.frame()
                val offsets = mutableListOf<Float>()
                repeat(40) { y += 6f; scene.move(Offset(x, y)); scene.frame(); offsets += box[0]!!.offset }
                scene.release(Offset(x, y))
                val back = offsets.zipWithNext().maxOf { (a, b) -> a - b }
                assertTrue(back <= 0.5f, "$anchor: the sheet went back up by $back px under a finger going down: $offsets")
                assertTrue(offsets.last() > 150f, "$anchor: the sheet didn't follow the finger: $offsets")
            }
        }
    }

    private companion object {
        const val D = 2
    }
}
