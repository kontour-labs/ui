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
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The room a `Top` control makes never moves the content against the sheet,
 * for 0.5.19.
 *
 * Over the last stretch of the sheet's way up, its content is held under the
 * status bar while the sheet's top goes on under it, and the room grew over
 * that same stretch: a fling to the top pushed the header down while the sheet
 * rose, and a drag down from the top lifted it, by the room's height. Measured
 * on a phone from Anyways on 0.5.18. Now the content comes up with the sheet
 * and stands still while the room grows.
 */
class SheetControlsRoomRateTest {

    private class Seen {
        var header = Float.NaN
        lateinit var sheet: SheetState
    }

    @Composable
    private fun Trip(seen: Seen, initial: SheetDetent, inPage: Boolean) {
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
                    Row(Modifier.weight(1f).atFullHeight(FloatingControlPlacement.Top)) { Box(Modifier.size(140.dp, 28.dp)) { Text("Live") } }
                    Spacer(Modifier.size(1.dp))
                },
            ) { padding ->
                LazyColumn(
                    Modifier.fillMaxSize().then(if (inPage) Modifier.floatingControlsRoom() else Modifier),
                    contentPadding = padding,
                ) {
                    item { Box(Modifier.size(390.dp, 64.dp).onGloballyPositioned { seen.header = it.positionInRoot().y }) }
                    items(3) { ListItem { +"Stop ${it + 1}" } }
                }
            }
        }
    }

    /** The most the header went the other way from the sheet in one frame, over [frames]. */
    private fun against(frames: List<Pair<Float, Float>>): Float {
        var worst = 0f
        for (k in 1 until frames.size) {
            val sheet = frames[k].first - frames[k - 1].first
            val header = frames[k].second - frames[k - 1].second
            if (sheet * header < 0f) worst = maxOf(worst, kotlin.math.abs(header))
        }
        return worst
    }

    @Test
    fun aDragDownFromTheTopNeverLiftsTheContent() {
        for (inPage in listOf(false, true)) {
            val seen = Seen()
            Scene(width = 390 * D, height = 844 * D, density = D.toFloat()) { Trip(seen, SheetDetent.Expanded, inPage) }.use { scene ->
                scene.frames(60)
                val x = 195f * D
                var y = 450f * D
                scene.press(Offset(x, y)); scene.frame()
                val frames = mutableListOf(seen.sheet.offset to seen.header)
                repeat(60) { y += 3f; scene.move(Offset(x, y)); scene.frame(); frames += seen.sheet.offset to seen.header }
                scene.release(Offset(x, y))
                assertTrue(frames.last().first > 100f, "the drag didn't move the sheet: $frames")
                assertTrue(against(frames) <= 0.5f, "inPage=$inPage: the content went up as the sheet came down: $frames")
            }
        }
    }

    @Test
    fun aFlingToTheTopNeverPushesTheContentDown() {
        for (inPage in listOf(false, true)) {
            val seen = Seen()
            Scene(width = 390 * D, height = 844 * D, density = D.toFloat()) { Trip(seen, SheetDetent.Half, inPage) }.use { scene ->
                scene.frames(60)
                val x = 195f * D
                var y = 800f * D
                scene.press(Offset(x, y)); scene.frame()
                val frames = mutableListOf(seen.sheet.offset to seen.header)
                repeat(6) { y -= 30f * D; scene.move(Offset(x, y)); scene.frame(); frames += seen.sheet.offset to seen.header }
                scene.release(Offset(x, y))
                repeat(60) { scene.frame(); frames += seen.sheet.offset to seen.header }
                assertTrue(seen.sheet.offset < 0.5f, "the fling didn't reach the top: ${seen.sheet.offset}")
                assertTrue(against(frames) <= 0.5f, "inPage=$inPage: the content went down as the sheet came up: $frames")
            }
        }
    }

    private companion object {
        const val D = 2
    }
}
