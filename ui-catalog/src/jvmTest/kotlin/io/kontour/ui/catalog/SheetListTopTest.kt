package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.sheet.BottomSheet
import io.kontour.ui.sheet.SheetDetent
import io.kontour.ui.sheet.SheetPresentation
import io.kontour.ui.sheet.SheetState
import io.kontour.ui.sheet.rememberSheetState
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A drag that scrolls a sheet's list back to its top stops there, and a drag
 * that starts at the top moves the sheet.
 *
 * Reported from Anyways for 0.5.7: *"the user tries to scroll up a list, and
 * it just drags the sheet down"*. The rest of a long swipe back to the top of a
 * list went on to drag the sheet, or shut it, in the same movement.
 */
class SheetListTopTest {

    private companion object {
        const val Width = 390
        const val Height = 760
        const val Density = 2f
    }

    @Composable
    private fun Harness(onState: (SheetState, LazyListState) -> Unit) {
        Box(Modifier.fillMaxSize().background(Color.White)) {
            OverlayHost(Modifier.fillMaxSize()) {
                val state = rememberSheetState(
                    detents = listOf(SheetDetent.Half, SheetDetent.Expanded),
                    initialDetent = SheetDetent.Expanded,
                )
                val list = rememberLazyListState(initialFirstVisibleItemIndex = 6)
                onState(state, list)
                BottomSheet(
                    state = state,
                    presentation = SheetPresentation.Edge,
                    windowInsets = WindowInsets(top = 47.dp, bottom = 34.dp),
                ) { padding: PaddingValues ->
                    LazyColumn(state = list, contentPadding = padding) {
                        items(40) { ListItem(onClick = {}) { +"Stop $it" } }
                    }
                }
            }
        }
    }

    @Test
    fun aDragBackToTheListsTopStopsThereAndTheNextOneMovesTheSheet() {
        var sheet: SheetState? = null
        var list: LazyListState? = null
        Scene(width = Width * 2, height = Height * 2, density = Density, reduceMotion = true) {
            Harness { s, l -> sheet = s; list = l }
        }.use { scene ->
            scene.frames(40)
            val state = requireNotNull(sheet)
            val rows = requireNotNull(list)
            assertTrue(rows.firstVisibleItemIndex > 0, "the list did not open scrolled down, so this measures nothing")
            val resting = state.offset

            // Down the whole height of the window in one movement: far more
            // than the six rows above take, so the rest of it is left over.
            val from = Offset(Width.toFloat(), resting + 300f)
            val to = from + Offset(0f, 900f)
            scene.drag(from, to, steps = 30, release = false)
            assertEquals(0, rows.firstVisibleItemIndex, "the drag did not bring the list back to its top")
            assertTrue(
                abs(state.offset - resting) < 2f,
                "a drag that scrolled the list to its top went on to move the sheet ${state.offset - resting}px",
            )
            scene.release(to)
            scene.frames(40)
            assertTrue(abs(state.offset - resting) < 2f, "letting go moved the sheet ${state.offset - resting}px")

            // A new drag, with the list at its top: the sheet's.
            scene.drag(from, from + Offset(0f, 200f), steps = 20, release = false)
            assertTrue(
                state.offset - resting > 100f,
                "a drag down from a list at its top moved the sheet only ${state.offset - resting}px",
            )
            scene.release(from + Offset(0f, 200f))
        }
    }
}
