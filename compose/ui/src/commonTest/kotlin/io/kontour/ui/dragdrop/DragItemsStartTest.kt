package io.kontour.ui.dragdrop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * `dragItems(state, start = DragStart.LongPress)`: a mouse holds before it picks
 * an item up, as `Modifier.dragSource` could already be told to. Asked for
 * 0.5.10, for a sidebar whose rows are clicked: a mouse otherwise picks a row
 * up as soon as it moves, so a click with a little movement in it moved one.
 */
@OptIn(ExperimentalTestApi::class)
class DragItemsStartTest {

    private class Probe {
        val items = mutableStateListOf("A", "B", "C", "D")
        val clicked = mutableListOf<String>()
    }

    private fun ComposeUiTest.list(start: DragStart): Probe {
        val probe = Probe()
        setContent {
            KontourTheme(reduceMotion = true) {
                OverlayHost(Modifier.fillMaxSize()) {
                    val scroll = rememberLazyListState()
                    val state = rememberDropListState(
                        listState = scroll, type = Row, items = probe.items, key = { it }, label = "Sidebar", itemLabel = { it },
                        onDrop = { drop -> probe.items.add(drop.index, probe.items.removeAt(drop.fromIndex!!)) },
                    )
                    LazyColumn(state = scroll, modifier = Modifier.fillMaxSize().dropList(state)) {
                        dragItems(state, start = start) { _, item ->
                            Box(Modifier.fillMaxWidth().height(72.dp).clickable { probe.clicked += item }.testTag(item))
                        }
                    }
                }
            }
        }
        waitForIdle()
        return probe
    }

    @Test
    fun aClickWithMovementInItIsAClick() = runComposeUiTest {
        val probe = list(DragStart.LongPress)
        onNodeWithTag("B").performMouseInput {
            moveTo(center)
            press()
            repeat(3) {
                advanceEventTime(30)
                moveBy(Offset(0f, 4f))
            }
            release()
        }
        waitForIdle()
        assertEquals(listOf("B"), probe.clicked, "a click with 12px of movement in it did not click")
        assertEquals(listOf("A", "B", "C", "D"), probe.items.toList(), "a click moved the row")
    }

    @Test
    fun aMouseThatDragsStraightAwayMovesNothing() = runComposeUiTest {
        val probe = list(DragStart.LongPress)
        onNodeWithTag("A").performMouseInput {
            moveTo(center)
            press()
            repeat(12) {
                advanceEventTime(16)
                moveBy(Offset(0f, 14f))
            }
            release()
        }
        waitForIdle()
        assertEquals(listOf("A", "B", "C", "D"), probe.items.toList(), "a mouse dragged without holding moved an item that holds")
    }

    @Test
    fun aMouseHeldStillThenDraggedCarriesTheItem() = runComposeUiTest {
        val probe = list(DragStart.LongPress)
        onNodeWithTag("A").performMouseInput {
            moveTo(center)
            press()
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100)
            repeat(12) {
                advanceEventTime(16)
                moveBy(Offset(0f, 14f))
            }
            release()
        }
        waitForIdle()
        assertEquals("A", probe.items[2], "a mouse held and dragged down two rows left the list at ${probe.items}")
        assertEquals(emptyList<String>(), probe.clicked, "a carry clicked")
    }

    private companion object {
        val Row = DragType<String>("row")
    }
}
