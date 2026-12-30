package io.kontour.ui.sheet

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.foundation.Text
import io.kontour.ui.nav.TopBar
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/**
 * A bar or a header drags the sheet it heads, even stuck to the top of a list in it.
 *
 * Asked for from Anyways' web, 2026-12-30: by mouse a `TopBar` there kept the
 * press to itself, and by finger the drag went to the list once that was scrolled.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalFoundationApi::class)
class SheetHeaderDragTest {

    private lateinit var state: SheetState
    private lateinit var list: LazyListState

    private fun ComposeUiTest.page(topBar: Boolean, initial: SheetDetent, scrollExpands: Boolean = true) {
        setContent {
            KontourTheme(darkTheme = false) {
                OverlayHost(Modifier.fillMaxSize()) {
                    state = rememberSheetState(
                        detents = listOf(SheetDetent.Half, SheetDetent.Expanded),
                        initialDetent = initial,
                    )
                    list = rememberLazyListState()
                    BottomSheet(state = state, presentation = SheetPresentation.Edge, scrollExpands = scrollExpands) { padding ->
                        LazyColumn(state = list, contentPadding = padding, modifier = Modifier.fillMaxSize()) {
                            stickyHeader {
                                Box(Modifier.testTag("header")) {
                                    if (topBar) TopBar { +"Perth depot" } else SheetHeader { +"Perth depot" }
                                }
                            }
                            items(60) { Text("Bus $it", Modifier.fillMaxWidth().height(56.dp)) }
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    /** Beside the title, where there is nothing. */
    private fun ComposeUiTest.onTheHeader(): Offset {
        val bounds = onNodeWithTag("header").getBoundsInRoot()
        return with(density) { Offset(bounds.right.toPx() * 0.7f, ((bounds.top + bounds.bottom) / 2).toPx()) }
    }

    private fun ComposeUiTest.pull(by: Float) {
        val from = onTheHeader()
        onRoot().performTouchInput {
            down(from)
            repeat(20) { moveBy(Offset(0f, by / 20)) }
            advanceEventTime(200)
            up()
        }
        waitForIdle()
    }

    private fun ComposeUiTest.height() = onRoot().fetchSemanticsNode().size.height

    private fun mouseDrags(topBar: Boolean) = runComposeUiTest {
        page(topBar, SheetDetent.Half)
        val from = onTheHeader()
        onRoot().performMouseInput {
            moveTo(from)
            press(MouseButton.Primary)
            repeat(12) { moveBy(Offset(0f, -height * 0.4f / 12)) }
            advanceEventTime(200)
            release(MouseButton.Primary)
        }
        waitForIdle()
        assertEquals(SheetDetent.Expanded, state.currentDetent)
    }

    private fun fingerLowers(topBar: Boolean) = runComposeUiTest {
        page(topBar, SheetDetent.Expanded)
        runBlocking { list.scrollToItem(20) }
        waitForIdle()
        pull(height() * 0.4f)
        assertEquals(SheetDetent.Half, state.currentDetent, "the header did not lower the sheet")
        assertEquals(20, list.firstVisibleItemIndex, "the list scrolled instead")
    }

    @Test fun aMouseDragsItByATopBar() = mouseDrags(topBar = true)

    @Test fun aMouseDragsItByAHeader() = mouseDrags(topBar = false)

    @Test fun aFingerLowersItByATopBarOverAScrolledList() = fingerLowers(topBar = true)

    @Test fun aFingerLowersItByAHeaderOverAScrolledList() = fingerLowers(topBar = false)

    /** There is no more of the sheet to draw up, so the swipe is worth more to the list. */
    @Test
    fun atItsTopAHeaderPulledUpScrollsTheList() = runComposeUiTest {
        page(topBar = true, SheetDetent.Expanded)
        pull(-200f)
        assertTrue(list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 60, "the list did not scroll")
        assertEquals(SheetDetent.Expanded, state.currentDetent)
    }

    @Test
    fun withTheListScrollingInPlaceTheHeaderStillOpensIt() = runComposeUiTest {
        page(topBar = true, SheetDetent.Half, scrollExpands = false)
        pull(-height() * 0.4f)
        assertEquals(SheetDetent.Expanded, state.currentDetent)
        assertEquals(0, list.firstVisibleItemIndex)
    }
}
