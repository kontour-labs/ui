package io.kontour.ui.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.components.list.ReorderableItem
import io.kontour.ui.components.list.rememberReorderableState
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What is in a sheet and has a say in it: a row a mouse carries, and a pinned part that
 * takes another's place. Both went wrong in Svelte's, found by Anyways' web on
 * 2026-12-29, and neither here, which this keeps so.
 */
@OptIn(ExperimentalTestApi::class)
class SheetReorderTest {

    @Test
    fun aMouseThatCarriesARowLeavesTheSheetWhereItIs() = runComposeUiTest {
        val order = mutableStateListOf("A", "B", "C")
        lateinit var state: SheetState
        setContent {
            KontourTheme(reduceMotion = true) {
                OverlayHost(Modifier.fillMaxSize()) {
                    state = rememberSheetState(detents = listOf(SheetDetent.Half, SheetDetent.Expanded), initialDetent = SheetDetent.Half)
                    BottomSheet(state = state) {
                        val list = rememberLazyListState()
                        val reorder = rememberReorderableState(list) { from, to -> order.add(to, order.removeAt(from)) }
                        LazyColumn(state = list) {
                            itemsIndexed(order, key = { _, it -> it }) { index, name ->
                                ReorderableItem(reorder, index, itemCount = order.size) {
                                    Box(Modifier.fillMaxWidth().height(72.dp).testTag(name))
                                }
                            }
                        }
                    }
                }
            }
        }
        waitForIdle()
        val before = state.offset
        onNodeWithTag("B").performMouseInput {
            moveTo(center)
            press()
            repeat(12) { moveBy(Offset(0f, -8f * density)) }
        }
        waitForIdle()
        assertEquals(before, state.offset, "the sheet went with the row")
        onNodeWithTag("B").performMouseInput { release() }
        waitForIdle()
        assertEquals(listOf("B", "A", "C"), order.toList())
        assertEquals(before, state.offset, "the sheet moved as the row was let go of")
    }

    @Test
    fun aPinnedPartTakesThePlaceOfAnotherInOneGo() = runComposeUiTest {
        var searching by mutableStateOf(false)
        setContent {
            KontourTheme(reduceMotion = true) {
                OverlayHost(Modifier.fillMaxSize()) {
                    BottomSheet(state = rememberSheetState(detents = listOf(SheetDetent.Half), initialDetent = SheetDetent.Half)) {
                        if (searching) {
                            part(pin = SheetPartPin.Bottom) { Box(Modifier.fillMaxWidth().height(40.dp).testTag("search")) }
                        } else {
                            part(pin = SheetPartPin.Bottom) { Box(Modifier.fillMaxWidth().height(40.dp).testTag("home")) }
                        }
                    }
                }
            }
        }
        for ((comes, goes) in listOf("home" to "search", "search" to "home", "home" to "search")) {
            searching = comes == "search"
            waitForIdle()
            onAllNodesWithTag(comes).assertCountEquals(1)
            onAllNodesWithTag(goes).assertCountEquals(0)
        }
    }
}
