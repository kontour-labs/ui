package io.kontour.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerType
import io.kontour.ui.components.list.ListItem
import io.kontour.ui.components.list.ReorderableItem
import io.kontour.ui.components.list.rememberReorderableState
import io.kontour.ui.dragdrop.DragType
import io.kontour.ui.dragdrop.dragItems
import io.kontour.ui.dragdrop.dropList
import io.kontour.ui.dragdrop.rememberDropListState
import io.kontour.ui.overlay.OverlayHost
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A row carried along a list that has been scrolled stays under the mouse, and
 * the list stays where it was until the row asks it to move.
 *
 * Reported for 0.5.9: draggable items *"stop following the mouse properly when
 * dragging in a scrolling list. they also do a bit of jumping and lagging"*.
 * Four causes, each held here:
 *
 * - A lazy list keeps its scroll on its first visible item's **key**. Picked up
 *   from the top of a scrolled list, that item is the one moving, so the list
 *   scrolled after it, which moved the place under the pointer on again: a
 *   card carried 320px down a drop list at row 10 took the list to row 31.
 * - A reorderable row read the pointer inside its own 2% lift, so it fell 2%
 *   behind: 6px over 320.
 * - A reorderable row was held as an offset from its place, so a wheel turned
 *   under it carried it off with the list, and nothing scrolled a reorderable
 *   list at its ends at all.
 * - A reorderable row was drawn from the list's layout a frame late, a whole
 *   place low on every frame it crossed another.
 */
class DragScrolledListTest {

    @Test
    fun aRowCarriedDownAScrolledDropListLeavesTheListWhereItWas() {
        val items = mutableStateListOf<String>().also { list -> repeat(40) { list += "D$it" } }
        val bounds = mutableMapOf<String, Rect>()
        var scroll: LazyListState? = null
        Scene(width = 400, height = 800) {
            OverlayHost {
                val list = rememberLazyListState(initialFirstVisibleItemIndex = 10, initialFirstVisibleItemScrollOffset = 30)
                scroll = list
                val state = rememberDropListState(
                    listState = list, type = Card, items = items, key = { it }, label = "List", itemLabel = { it },
                    onDrop = { drop -> items.add(drop.index, items.removeAt(drop.fromIndex!!)) },
                )
                LazyColumn(state = list, modifier = Modifier.fillMaxSize().background(Color.White).dropList(state)) {
                    dragItems(state) { _, item -> ListItem(modifier = Modifier.reportBounds { bounds[item] = it }) { +item } }
                }
            }
        }.use { scene ->
            scene.frames(6)
            val list = scroll!!
            // The first row on the screen: the one the list keeps its scroll on.
            val carried = items[list.firstVisibleItemIndex]
            val rowHeight = bounds.getValue(carried).height
            val grab = bounds.getValue(carried).center
            scene.press(grab, PointerType.Mouse)
            scene.frame()
            for (step in 1..40) {
                scene.move(grab + Offset(0f, step * 8f), PointerType.Mouse)
                scene.frame()
                assertEquals(10, list.firstVisibleItemIndex, "the list moved under a row carried along it, at step $step")
                assertEquals(30, list.firstVisibleItemScrollOffset, "the list moved under a row carried along it, at step $step")
            }
            scene.release(grab + Offset(0f, 320f), PointerType.Mouse)
            scene.frames(40)
            val places = (320f / rowHeight + 0.5f).toInt()
            assertEquals(10 + places, items.indexOf(carried), "let go $places rows down, it should land $places rows down")
        }
    }

    @Test
    fun aReorderableRowStaysUnderTheMouseAsItsListScrolls() {
        val items = mutableStateListOf<String>().also { list -> repeat(40) { list += "R$it" } }
        val bounds = mutableMapOf<String, Rect>()
        var scroll: LazyListState? = null
        Scene(width = 400, height = 800) {
            val list = rememberLazyListState(initialFirstVisibleItemIndex = 10, initialFirstVisibleItemScrollOffset = 30)
            scroll = list
            val reorder = rememberReorderableState(list) { from, to -> items.add(to, items.removeAt(from)) }
            LazyColumn(state = list, modifier = Modifier.fillMaxSize().background(Color.White)) {
                itemsIndexed(items, key = { _, it -> it }) { index, item ->
                    ReorderableItem(reorder, index, itemCount = items.size) {
                        ListItem(modifier = Modifier.reportBounds { bounds[item] = it }) { +item }
                    }
                }
            }
        }.use { scene ->
            scene.frames(6)
            val list = scroll!!
            val carried = items[list.firstVisibleItemIndex]
            val grab = bounds.getValue(carried).center
            val held = grab.y - bounds.getValue(carried).top
            // How far the row is from where it was taken hold of. Under a pixel
            // and the same every frame: the lift grows the row by 2% about its
            // middle, which moves its top edge and not its middle.
            fun drift(pointer: Offset) = bounds.getValue(carried).top + held - pointer.y
            val lifted = 0.02f * bounds.getValue(carried).height / 2f + 0.5f

            scene.press(grab, PointerType.Mouse)
            scene.frame()
            var at = grab
            for (step in 1..40) {
                at = grab + Offset(0f, step * 8f)
                scene.move(at, PointerType.Mouse)
                scene.frame()
                assertTrue(abs(drift(at)) < lifted, "the row is ${drift(at)}px from the mouse at step $step")
            }
            assertEquals(10, list.firstVisibleItemIndex, "the list moved under a row carried along it")

            scene.scroll(at, Offset(0f, 1f))
            scene.frames(3)
            assertTrue(list.firstVisibleItemScrollOffset != 30, "the wheel should have scrolled the list")
            assertTrue(abs(drift(at)) < lifted, "a wheel turned under the row took it ${drift(at)}px off the mouse")

            // Held in the bottom edge, the list scrolls and the row goes with it,
            // on every frame.
            val edge = Offset(grab.x, 780f)
            scene.move(edge, PointerType.Mouse)
            scene.frame()
            repeat(40) {
                scene.frame()
                assertTrue(abs(drift(edge)) < lifted, "carried along a scrolling list, the row was ${drift(edge)}px from the mouse")
            }
            assertTrue(list.firstVisibleItemIndex > 15, "held at its end for 40 frames, the list is only at ${list.firstVisibleItemIndex}")
            scene.release(edge, PointerType.Mouse)
            scene.frames(20)
            assertTrue(items.indexOf(carried) > 20, "it should land well past where it started, at ${items.indexOf(carried)}")
        }
    }

    private companion object {
        val Card = DragType<String>("card")
    }
}
