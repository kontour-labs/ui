package io.kontour.ui.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import io.kontour.ui.overlay.OverlayAlignment
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * A sheet that is open at the top of the screen from its first frame squares its
 * top corners there, and rounds them again as a finger pulls it down: the same as
 * one that was dragged up to the top. Read off the pixels, at the corner and at
 * the middle of the sheet's top edge.
 *
 * Asked about for 0.5.11, from a web app whose sheet starts open: *"as i drag it
 * down, the corners don't round."* It was the app's own shape, with its top
 * corners square at every height (see [fullHeightAtTheSide]); the library did
 * as 0.5.10 meant. Kept so it goes on doing so for a sheet open from the start.
 */
@OptIn(ExperimentalTestApi::class)
class SheetTopCornersDragTest {

    private lateinit var state: SheetState

    /** Where the sheet's left edge is, in px: found under the corners, where the page behind stops. */
    private var sheetLeft = 0

    private fun ComposeUiTest.openAtTheTop() {
        setContent {
            KontourTheme(reduceMotion = false) {
                OverlayHost(Modifier.size(400.dp, 800.dp)) {
                    Box(Modifier.fillMaxSize().background(Color.Red))
                    val sheet = rememberSheetState(
                        detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Full),
                        initialDetent = SheetDetent.Full,
                    )
                    state = sheet
                    ModalBottomSheet(visible = true, onDismissRequest = {}, state = sheet) { _ ->
                        Box(Modifier.fillMaxWidth().height(2000.dp))
                    }
                }
            }
        }
        waitForIdle()
    }

    /**
     * As the app that asked has it: a modal at the side of a wide web page, given
     * a full-height detent so it stands the page's height whatever its content.
     * That app squared the corners with a shape of its own, which no position
     * can round again; with the library's shape they square and round here.
     */
    private fun ComposeUiTest.fullHeightAtTheSide() {
        setContent {
            KontourTheme(reduceMotion = false) {
                OverlayHost(Modifier.size(1000.dp, 768.dp)) {
                    Box(Modifier.fillMaxSize().background(Color.Red))
                    val sheet = rememberSheetState(
                        detents = listOf(SheetDetent.Hidden, SheetDetent.Full),
                        initialDetent = SheetDetent.Full,
                    )
                    state = sheet
                    ModalBottomSheet(
                        visible = true,
                        onDismissRequest = {},
                        state = sheet,
                        recedes = false,
                        alignment = OverlayAlignment.Start,
                    ) { _ ->
                        Box(Modifier.fillMaxWidth().height(300.dp))
                    }
                }
            }
        }
        waitForIdle()
    }

    /** Whether the pixel just inside the sheet's top-left corner is the sheet's own. */
    private fun ComposeUiTest.cornerIsSquare(): Boolean {
        val top = state.offset.toInt()
        val pixels = onRoot().captureToImage().toPixelMap()
        val inset = 2
        val below = top + 60
        val page = pixels[pixels.width - 1, below]
        sheetLeft = (0 until pixels.width).firstOrNull { pixels[it, below] != page } ?: 0
        val middle = pixels[sheetLeft + 60, top + inset]
        return pixels[sheetLeft + inset, top + inset] == middle
    }

    @Test
    fun openFromTheStartItIsSquareAtTheTopAndRoundsAsItIsPulledDown() = runComposeUiTest {
        openAtTheTop()
        pullDown()
    }

    @Test
    fun aFullHeightSheetAtTheSideOfAWidePageDoesTheSame() = runComposeUiTest {
        fullHeightAtTheSide()
        pullDown()
    }

    private fun ComposeUiTest.pullDown() {
        assertEquals(0f, state.offset, 0.5f, "the sheet did not open at the top")
        assertEquals(true, cornerIsSquare(), "at the top, its corners were round")

        mainClock.autoAdvance = false
        onRoot().performTouchInput { down(Offset(sheetLeft + 100f, 300f)) }
        mainClock.advanceTimeByFrame()
        val step = with(density) { 10.dp.toPx() }
        repeat(12) {
            onRoot().performTouchInput { moveBy(Offset(0f, step)) }
            mainClock.advanceTimeByFrame()
        }
        mainClock.advanceTimeByFrame()
        assertNotEquals(0f, state.offset, "the sheet did not follow the finger")
        assertEquals(
            false, cornerIsSquare(),
            "pulled ${state.offset}px down from the top, its corners were still square",
        )
        onRoot().performTouchInput { up() }
        mainClock.autoAdvance = true
    }
}
