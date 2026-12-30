package io.kontour.ui.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/** [sheetHeaderRoom]: a header in a list is where it was, and all of it is drawn. */
@OptIn(ExperimentalTestApi::class)
class SheetHeaderRoomTest {

    private lateinit var list: LazyListState
    private var handled = 0

    private enum class Header { First, Sticky, None, BelowARow }

    private fun ComposeUiTest.page(room: Boolean, handle: Boolean = true, header: Header = Header.First) {
        setContent {
            KontourTheme(darkTheme = false) {
                OverlayHost(Modifier.fillMaxSize()) {
                    val state = rememberSheetState(detents = listOf(SheetDetent.Hidden, SheetDetent.Half), initialDetent = SheetDetent.Half)
                    list = rememberLazyListState()
                    BottomSheet(
                        state = state,
                        presentation = SheetPresentation.Edge,
                        scrollExpands = false,
                        dragHandle = if (handle) ({ Box(Modifier.testTag("handle").fillMaxWidth().height(24.dp).clickable { handled++ }) }) else null,
                    ) { padding ->
                        LazyColumn(if (room) Modifier.sheetHeaderRoom() else Modifier, state = list, contentPadding = padding) {
                            val heading = @Composable { SheetHeader(modifier = Modifier.testTag("header").background(Color.Blue), onBack = {}) { +"Perth Underground" } }
                            if (header == Header.BelowARow) item { Box(Modifier.testTag("above").fillMaxWidth().height(56.dp).background(Color.Red)) }
                            when (header) {
                                Header.None -> Unit
                                Header.Sticky -> stickyHeader { heading() }
                                else -> item { heading() }
                            }
                            items(40) { Box(Modifier.testTag("row$it").fillMaxWidth().height(56.dp).background(Color.Red)) }
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.close(): SemanticsNode = onNodeWithContentDescription("Close").fetchSemanticsNode()

    /** How much of the close button's top is cut off, in dp. */
    private fun ComposeUiTest.cutOff(): Float = close().let { with(density) { (it.boundsInRoot.top - it.positionInRoot.y).toDp().value } }

    @Test
    fun withoutItAButtonIsCutOffWhereTheListStarts() = runComposeUiTest {
        page(room = false)
        assertTrue(cutOff() > 8f, "nothing was cut off, so there is nothing to make room for")
    }

    @Test
    fun withItNothingIsAndEverythingIsWhereItWas() {
        val places = listOf(false, true).map { room ->
            var at = emptyList<Float>()
            runComposeUiTest {
                page(room)
                if (room) assertEquals(0f, cutOff(), 0.5f)
                at = listOf("handle", "row0", "row1").map { onNodeWithTag(it).getBoundsInRoot().top.value } + onNodeWithTag("header").getBoundsInRoot().bottom.value + with(density) { close().positionInRoot.y.toDp().value }
            }
            at
        }
        places[0].zip(places[1]).forEach { (without, with) -> assertEquals(without, with, 0.5f) }
    }

    @Test
    fun aListWithNoHeaderIsWhereItWas() {
        val tops = listOf(false, true).map { room ->
            var top = 0f
            runComposeUiTest {
                page(room, header = Header.None)
                top = onNodeWithTag("row0").getBoundsInRoot().let { it.top.value + it.bottom.value }
            }
            top
        }
        assertEquals(tops[0], tops[1], 0.5f)
    }

    @Test
    fun rowsStayWhereTheyAreAsTheHeaderScrollsAway() = runComposeUiTest {
        page(room = true)
        fun at() = onNodeWithTag("row3").fetchSemanticsNode().positionInRoot.y
        repeat(12) {
            val before = at()
            val moved = list.dispatchRawDelta(with(density) { 10.dp.toPx() })
            waitForIdle()
            assertEquals(before - moved, at(), 1f)
        }
        assertTrue(list.firstVisibleItemIndex > 0, "the header is still there")
    }

    @Test
    fun oneThatSticksKeepsAllOfItsButtonAndCoversTheRows() = runComposeUiTest {
        page(room = true, header = Header.Sticky)
        runBlocking { list.scrollToItem(6, with(density) { 20.dp.roundToPx() }) }
        waitForIdle()
        assertEquals(0f, cutOff(), 0.5f)
        assertNoRowUnderTheHandle("sticky")
    }

    @Test
    fun itDoesNothingInASheetWithNoHandle() {
        val tops = listOf(false, true).map { room ->
            var top = 0f
            runComposeUiTest {
                page(room, handle = false)
                top = onNodeWithTag("header").getBoundsInRoot().top.value
            }
            top
        }
        assertEquals(tops[0], tops[1], 0.5f)
    }

    @Test
    fun whatScrollsAwayIsNotDrawnUnderTheHandle() = runComposeUiTest {
        page(room = true)
        for (item in listOf(0 to 30, 0 to 60, 5 to 20)) {
            runBlocking { list.scrollToItem(item.first, with(density) { item.second.dp.roundToPx() }) }
            waitForIdle()
            assertNoRowUnderTheHandle("scrolled to $item")
        }
    }

    @Test
    fun norIsWhatIsAboveTheHeaderInTheList() = runComposeUiTest {
        page(room = true, header = Header.BelowARow)
        // All of it is there: the list has no room up in the band for it.
        assertEquals(56f, onNodeWithTag("above").getBoundsInRoot().let { it.bottom - it.top }.value, 0.5f)
        assertEquals(onNodeWithTag("handle").getBoundsInRoot().bottom.value, onNodeWithTag("above").getBoundsInRoot().top.value, 0.5f)
        assertNoRowUnderTheHandle("at rest")
        runBlocking { list.scrollToItem(0, with(density) { 20.dp.roundToPx() }) }
        waitForIdle()
        assertNoRowUnderTheHandle("scrolled")
    }

    private fun ComposeUiTest.assertNoRowUnderTheHandle(how: String) {
        val band = onNodeWithTag("handle").getBoundsInRoot()
        val pixels = onRoot().captureToImage().toPixelMap()
        val x = with(density) { 60.dp.roundToPx() }
        for (y in with(density) { band.top.roundToPx() until band.bottom.roundToPx() - 1 }) {
            assertTrue(pixels[x, y].let { it.red < 0.9f || it.green > 0.5f }, "a row is drawn at $y, under the handle: $how")
        }
    }

    @Test
    fun theHandleIsStillPressedByAllOfItsMiddle() = runComposeUiTest {
        page(room = true)
        val band = onNodeWithTag("handle").getBoundsInRoot()
        val low = with(density) { Offset(((band.left + band.right) / 2).toPx(), (band.bottom - 3.dp).toPx()) }
        onRoot().performMouseInput {
            moveTo(low)
            press()
            release()
        }
        waitForIdle()
        assertEquals(1, handled)
    }
}
