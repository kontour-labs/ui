package io.kontour.ui.components.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.MouseButton
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/** [ScrollArrows], by where a mouse finds its arrows, which are in no semantics. */
@OptIn(ExperimentalTestApi::class)
class ScrollArrowsTest {

    private lateinit var row: LazyListState
    private val pressed = mutableListOf<Int>()

    /** A row 400dp wide of twenty items of 100dp: 60dp of picture and 40dp of words. */
    private fun ComposeUiTest.row(direction: LayoutDirection = LayoutDirection.Ltr, padding: PaddingValues = PaddingValues(0.dp)) {
        setContent {
            KontourTheme(darkTheme = false) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    row = rememberLazyListState()
                    ScrollArrows(state = row, modifier = Modifier.width(400.dp).testTag("row"), contentPadding = padding) {
                        LazyRow(state = row, contentPadding = padding) {
                            items(20) {
                                Column(Modifier.size(100.dp).clickable { pressed += it }) {
                                    Box(Modifier.scrollArrowAnchor().width(100.dp).height(60.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.at(x: Float, y: Float): Offset = with(density) { Offset(x.dp.toPx(), y.dp.toPx()) }

    private fun ComposeUiTest.click(x: Float, y: Float, times: Int = 1) {
        val to = at(x, y)
        onNodeWithTag("row").performMouseInput { moveTo(to) }
        waitForIdle()
        repeat(times) {
            onNodeWithTag("row").performMouseInput { press(MouseButton.Primary); advanceEventTime(50); release(MouseButton.Primary) }
            waitForIdle()
        }
    }

    private fun ComposeUiTest.along() = with(density) { (row.firstVisibleItemIndex * 100.dp.toPx() + row.firstVisibleItemScrollOffset).toDp().value }

    @Test
    fun theArrowAtTheEndMovesItOnMostOfItsWidthAndTheOneAtTheStartBack() = runComposeUiTest {
        row()
        // Level with the picture, whose middle is 30dp down. At the start there is nothing before, so the item has it.
        click(16f, 30f)
        assertEquals(listOf(0), pressed)
        click(384f, 30f)
        assertEquals(280f, along(), 1f)
        click(16f, 30f)
        assertEquals(0f, along(), 1f)
        assertEquals(listOf(0), pressed, "a press on an arrow went to what is under it")
    }

    @Test
    fun rightToLeftItStartsAtTheRight() = runComposeUiTest {
        row(LayoutDirection.Rtl)
        click(16f, 30f)
        assertEquals(280f, along(), 1f)
        click(384f, 30f)
        assertEquals(0f, along(), 1f)
        assertEquals(emptyList(), pressed)
    }

    @Test
    fun itBeginsWhereTheRowsOwnPaddingEnds() = runComposeUiTest {
        row(padding = PaddingValues(horizontal = 40.dp, vertical = 20.dp))
        click(344f, 50f)
        assertEquals(280f, along(), 1f)
        assertEquals(emptyList(), pressed)
    }

    @Test
    fun atTheEndItTakesTheRestOfTheClicksForAMomentAndThenIsGone() = runComposeUiTest {
        row()
        click(384f, 30f, times = 9)
        assertEquals(1600f, along(), 1f)
        assertEquals(emptyList(), pressed, "a press past the end opened what the arrow had covered")
        mainClock.advanceTimeBy(700)
        click(384f, 30f)
        assertEquals(listOf(19), pressed, "the arrow still takes presses after the clicking has stopped")
    }

    @Test
    fun anArrowFadesAsTheRowNearsItsEndAndWithThePointer() = runComposeUiTest {
        row()
        val spot = at(200f, 90f)
        val dark = {
            // Any darker than the white page, within the arrow at the end: its chevron.
            val pixels = onNodeWithTag("row").captureToImage().toPixelMap()
            val (from, to) = with(density) { 372.dp.roundToPx() to 396.dp.roundToPx() }
            (from until to).minOf { x -> (0 until with(density) { 60.dp.roundToPx() }).minOf { y -> pixels[x, y].run { if (alpha < 0.05f) 1f else 1f - alpha * (1f - red) } } }
        }
        val none = dark()
        onNodeWithTag("row").performMouseInput { moveTo(spot) }
        waitForIdle()
        val whole = dark()
        assertTrue(whole < 0.4f && none > 0.95f, "$none without the pointer and $whole with it")
        // 6dp from the end of 24.
        runBlocking { row.scrollToItem(19) }
        waitForIdle()
        runBlocking { row.scrollBy(-with(density) { 6.dp.toPx() }) }
        waitForIdle()
        val near = dark()
        assertTrue(near in 0.6f..0.95f, "$near near the end, and $whole away from it")
        runBlocking { row.scrollToItem(3) }
        onNodeWithTag("row").performMouseInput { exit(at(200f, -20f)) }
        waitForIdle()
        assertEquals(none, dark(), 0.01f)
    }

    @Test
    fun aFingerSendsAwayTheArrowsAMouseBrought() = runComposeUiTest {
        row()
        val spot = at(200f, 90f)
        onNodeWithTag("row").performMouseInput { moveTo(spot) }
        waitForIdle()
        onNodeWithTag("row").performTouchInput { down(spot); advanceEventTime(50); up() }
        waitForIdle()
        assertEquals(listOf(2), pressed)
        val end = at(384f, 30f)
        onNodeWithTag("row").performTouchInput { down(end); advanceEventTime(50); up() }
        waitForIdle()
        assertEquals(0f, along(), 1f)
        assertEquals(listOf(2, 3), pressed)
    }

    @Test
    fun aMouseDragsItAndTheEndOfThatPressesNothing() = runComposeUiTest {
        row()
        val from = at(250f, 80f)
        val by = at(-20f, 0f)
        onNodeWithTag("row").performMouseInput {
            moveTo(from)
            press(MouseButton.Primary)
            // A pixel up first, as a hand does.
            moveBy(Offset(0f, -1f))
            repeat(10) { moveBy(by) }
            release(MouseButton.Primary)
        }
        waitForIdle()
        assertEquals(200f, along(), 1f)
        assertEquals(emptyList(), pressed)
        click(250f, 80f)
        assertEquals(listOf(4), pressed)
    }

    @Test
    fun aFingerSeesNoArrowAndScrollsItAsEver() = runComposeUiTest {
        row()
        onNodeWithTag("row").performTouchInput { swipeLeft() }
        waitForIdle()
        assertTrue(along() > 100f)
        runBlocking { row.scrollToItem(3) }
        waitForIdle()
        val end = at(384f, 30f)
        onNodeWithTag("row").performTouchInput { down(end); advanceEventTime(50); up() }
        waitForIdle()
        assertEquals(listOf(6), pressed)
    }
}
