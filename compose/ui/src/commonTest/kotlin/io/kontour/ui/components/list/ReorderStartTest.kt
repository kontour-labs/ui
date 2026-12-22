package io.kontour.ui.components.list

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.dragdrop.DragStart
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * `ReorderableItem(start = DragStart.LongPress)`: a mouse on a row that is also
 * clicked holds before it lifts the row, so a click with some movement in it
 * never moves one. Asked for 0.5.10, for a sidebar's rows: a mouse otherwise
 * picks a row up a few dp into any press.
 */
@OptIn(ExperimentalTestApi::class)
class ReorderStartTest {

    private class Probe {
        val order = mutableStateListOf("A", "B", "C", "D")
        val clicked = mutableListOf<String>()
    }

    private fun ComposeUiTest.list(start: DragStart): Probe {
        val probe = Probe()
        setContent {
            KontourTheme(reduceMotion = true) {
                OverlayHost(Modifier.fillMaxSize()) {
                    val list = rememberLazyListState()
                    val reorder = rememberReorderableState(list) { from, to -> probe.order.add(to, probe.order.removeAt(from)) }
                    LazyColumn(Modifier.fillMaxSize(), state = list) {
                        itemsIndexed(probe.order, key = { _, it -> it }) { index, name ->
                            ReorderableItem(state = reorder, index = index, itemCount = probe.order.size, start = start) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(72.dp)
                                        .background(Color.White)
                                        .clickable { probe.clicked += name }
                                        .testTag(name),
                                )
                            }
                        }
                    }
                }
            }
        }
        waitForIdle()
        return probe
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
        assertEquals(listOf("A", "B", "C", "D"), probe.order.toList(), "a mouse dragged without holding moved a row that holds")
    }

    @Test
    fun aClickWithMovementInItIsAClick() = runComposeUiTest {
        val probe = list(DragStart.LongPress)
        onNodeWithTag("B").performMouseInput {
            moveTo(center)
            press()
            advanceEventTime(30)
            moveBy(Offset(0f, 6f))
            advanceEventTime(30)
            release()
        }
        waitForIdle()
        assertEquals(listOf("B"), probe.clicked, "a click with 6px of movement in it did not click")
        assertEquals(listOf("A", "B", "C", "D"), probe.order.toList(), "a click moved the row")
    }

    @Test
    fun aMouseHeldStillThenDraggedCarriesTheRow() = runComposeUiTest {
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
        assertEquals("A", probe.order[2], "a mouse held and dragged down two rows left the list at ${probe.order}")
        assertEquals(emptyList<String>(), probe.clicked, "a carry clicked")
    }

    @Test
    fun byDefaultAMouseStillCarriesWithoutHolding() = runComposeUiTest {
        val probe = list(DragStart.Auto)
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
        assertEquals("A", probe.order[2], "a mouse dragged down two rows left the list at ${probe.order}")
    }
}
